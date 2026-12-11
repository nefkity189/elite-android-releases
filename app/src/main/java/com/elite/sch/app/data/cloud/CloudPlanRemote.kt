package com.elite.sch.app.data.cloud

import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.Blob
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

internal data class CloudPlanRecord(val revision: Long, val hash: String, val bytes: ByteArray, val updatedAt: Long = 0)
internal class CloudPlanConflict : IllegalStateException("Há alterações deste plano em outro aparelho.")

internal interface CloudPlanRemote {
    suspend fun read(uid: String, modality: String): CloudPlanRecord?
    suspend fun write(uid: String, modality: String, expectedRevision: Long, snapshot: CloudPlanSnapshot): CloudPlanRecord
    suspend fun readRoute(uid: String, modality: String, key: String): CloudRouteRecord?
    suspend fun writeRoute(uid: String, modality: String, key: String, planHash: String, route: CloudRouteRecord)
    suspend fun deleteRoutes(uid: String, modality: String, keys: Set<String>?, planHash: String?)
}

internal class FirestorePlanRemote : CloudPlanRemote {
    private val db = FirebaseFirestore.getInstance()
    private fun ref(uid: String, modality: String) = db.collection("trainingBackups").document(uid).collection("modalities").document(modality)

    override suspend fun read(uid: String, modality: String) = parse(ref(uid, modality).get(Source.SERVER).cloudAwait())

    override suspend fun readRoute(uid: String, modality: String, key: String): CloudRouteRecord? {
        val doc = ref(uid, modality).collection("routes").document(key).get(Source.SERVER).cloudAwait()
        if (!doc.exists()) return null
        require(doc.getLong("format") == 1L)
        val hash = requireNotNull(doc.getString("hash")); val bytes = requireNotNull(doc.getBlob("payload")).toBytes()
        require(hash.matches(Regex("[a-f0-9]{64}")) && bytes.size <= CloudPlanCodec.MAX_COMPRESSED)
        return CloudRouteRecord(hash, bytes)
    }

    override suspend fun writeRoute(uid: String, modality: String, key: String, planHash: String, route: CloudRouteRecord) {
        val parent = ref(uid, modality); val target = parent.collection("routes").document(key)
        db.runTransaction { tx ->
            if (tx.get(parent).getString("hash") != planHash) throw CloudPlanConflict()
            if (tx.get(target).getString("hash") != route.hash) tx.set(target, mapOf(
                "format" to 1, "hash" to route.hash, "payload" to Blob.fromBytes(route.bytes),
                "planHash" to planHash, "updatedAt" to FieldValue.serverTimestamp()))
        }.cloudAwait()
    }

    override suspend fun deleteRoutes(uid: String, modality: String, keys: Set<String>?, planHash: String?) {
        val parent = ref(uid, modality); val routes = parent.collection("routes")
        suspend fun erase(ids: List<String>) {
            ids.chunked(100).forEach { chunk ->
                db.runTransaction { tx ->
                    if (tx.get(parent).getString("hash") != planHash) throw CloudPlanConflict()
                    val docs = chunk.map { tx.get(routes.document(it)) }
                    docs.filter { it.exists() }.forEach { tx.delete(it.reference) }
                }.cloudAwait()
            }
        }
        if (keys != null) erase(keys.toList())
        else while (true) {
            val page = routes.limit(100).get(Source.SERVER).cloudAwait()
            if (page.isEmpty) break
            erase(page.documents.map { it.id })
        }
    }

    override suspend fun write(uid: String, modality: String, expectedRevision: Long, snapshot: CloudPlanSnapshot): CloudPlanRecord {
        val ref = ref(uid, modality)
        return db.runTransaction { transaction ->
            val current = parse(transaction.get(ref))
            if (current?.hash == snapshot.hash) return@runTransaction current
            if ((current?.revision ?: 0L) != expectedRevision) throw CloudPlanConflict()
            val next = CloudPlanRecord(expectedRevision + 1, snapshot.hash, snapshot.bytes)
            transaction.set(ref, mapOf("format" to 1, "revision" to next.revision, "hash" to next.hash,
                "payload" to Blob.fromBytes(next.bytes), "updatedAt" to FieldValue.serverTimestamp()))
            next
        }.cloudAwait()
    }

    private fun parse(doc: DocumentSnapshot): CloudPlanRecord? {
        if (!doc.exists()) return null
        require(doc.getLong("format") == 1L) { "Atualize o ELITE para restaurar este backup." }
        val revision = requireNotNull(doc.getLong("revision"))
        val hash = requireNotNull(doc.getString("hash"))
        val bytes = requireNotNull(doc.getBlob("payload")).toBytes()
        require(revision > 0 && hash.matches(Regex("[a-f0-9]{64}")) && bytes.size <= CloudPlanCodec.MAX_COMPRESSED)
        return CloudPlanRecord(revision, hash, bytes, doc.getTimestamp("updatedAt")?.toDate()?.time ?: 0)
    }
}

internal suspend fun <T> Task<T>.cloudAwait(): T = suspendCancellableCoroutine { continuation ->
    addOnSuccessListener { if (continuation.isActive) continuation.resume(it) }
    addOnFailureListener { if (continuation.isActive) continuation.resumeWithException(it) }
    addOnCanceledListener { continuation.cancel() }
}
