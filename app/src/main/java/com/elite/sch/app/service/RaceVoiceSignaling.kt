package com.elite.sch.app.service

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

/** Exchanges connection metadata only; audio is carried by WebRTC. */
internal class RaceVoiceSignaling(
    missionId: String,
    private val uid: String,
    private val session: String,
    private val onMembers: (Map<String, String>) -> Unit,
    private val onMicrophoneCount: (Int) -> Unit,
    private val onMessage: (String, String, String, String) -> Unit,
    private val onError: (Exception) -> Unit,
) : AutoCloseable {
    private val room = FirebaseFirestore.getInstance().collection("raceVoiceRooms").document(missionId)
    private val registrations = mutableListOf<ListenerRegistration>()
    private val handled = mutableSetOf<String>()

    fun start() {
        check(registrations.isEmpty())
        registrations += room.addSnapshotListener { snapshot, error ->
            if (error != null) { onError(error); return@addSnapshotListener }
            val members = snapshot?.get("members") as? Map<*, *> ?: emptyMap<Any, Any>()
            onMicrophoneCount(members.values.count { value ->
                val details = value as? Map<*, *>
                details?.get("microphoneEnabled") == true && ((details["expiresAt"] as? Number)?.toLong() ?: 0L) > System.currentTimeMillis()
            })
            val active = members.mapNotNull { (key, value) ->
                val details = value as? Map<*, *> ?: return@mapNotNull null
                val expires = (details["expiresAt"] as? Number)?.toLong() ?: return@mapNotNull null
                val id = key as? String ?: return@mapNotNull null
                val token = details["session"] as? String ?: return@mapNotNull null
                if (id != uid && expires > System.currentTimeMillis()) id to token else null
            }.toMap()
            onMembers(active)
        }
        registrations += room.collection("inbox").document(uid).collection("messages")
            .addSnapshotListener { snapshot, error ->
                if (error != null) { onError(error); return@addSnapshotListener }
                snapshot?.documents?.forEach { doc ->
                    if (!handled.add(doc.id)) return@forEach
                    val from = doc.getString("from")
                    val fromSession = doc.getString("fromSession")
                    val kind = doc.getString("kind")
                    val body = doc.getString("body")
                    if (doc.getString("toSession") == session && from != null && fromSession != null && kind != null && body != null) {
                        onMessage(from, fromSession, kind, body)
                    }
                    doc.reference.delete().addOnFailureListener(onError)
                }
            }
    }

    fun send(recipient: String, recipientSession: String, kind: String, body: String) {
        room.collection("inbox").document(recipient).collection("messages").document()
            .set(mapOf("from" to uid, "fromSession" to session, "toSession" to recipientSession,
                "kind" to kind, "body" to body, "createdAt" to FieldValue.serverTimestamp()))
            .addOnFailureListener(onError)
    }

    override fun close() {
        registrations.forEach { it.remove() }
        registrations.clear()
        handled.clear()
    }
}
