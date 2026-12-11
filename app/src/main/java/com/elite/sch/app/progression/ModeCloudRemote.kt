package com.elite.sch.app.progression

import com.elite.sch.app.data.cloud.cloudAwait
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source

internal data class ModeCloudRecord(val epoch: String = "initial", val modes: Set<String> = emptySet(), val clearedAt: Long = 0) {
    init {
        require(epoch.matches(Regex("[A-Za-z0-9_-]{1,64}")) && clearedAt >= 0)
        require(modes.all { it in ModeProgression.gatedModes })
    }
}

internal interface ModeCloudRemote {
    suspend fun read(uid: String): ModeCloudRecord
    suspend fun merge(uid: String, epoch: String, modes: Set<String>): ModeCloudRecord
    suspend fun reset(uid: String, resetId: String, baseEpoch: String): ModeCloudRecord
}

internal class FirestoreModeRemote : ModeCloudRemote {
    private val db = FirebaseFirestore.getInstance()
    private fun ref(uid: String) = db.document("trainingBackups/$uid/progress/unlocks")
    private fun parse(doc: com.google.firebase.firestore.DocumentSnapshot): ModeCloudRecord {
        if (!doc.exists()) return ModeCloudRecord()
        require(doc.getLong("format") == 1L)
        val list = doc.get("modes") as? List<*> ?: error("Lista de modos inválida.")
        require(list.size <= 4 && list.all { it is String } && list.distinct().size == list.size)
        return ModeCloudRecord(requireNotNull(doc.getString("epoch")), list.map { it as String }.toSet(),
            requireNotNull(doc.getTimestamp("clearedAt")).toDate().time)
    }
    override suspend fun read(uid: String) = parse(ref(uid).get(Source.SERVER).cloudAwait())
    override suspend fun merge(uid: String, epoch: String, modes: Set<String>): ModeCloudRecord {
        ModeCloudRecord(epoch, modes)
        val target = ref(uid)
        return db.runTransaction { tx ->
            val current = parse(tx.get(target))
            check(current.epoch == epoch) { "Os dados foram limpos em outro aparelho. Tente novamente." }
            val merged = current.copy(modes = current.modes + modes)
            if (merged != current) tx.set(target, mapOf("format" to 1, "epoch" to epoch, "modes" to merged.modes.sorted(),
                "clearedAt" to Timestamp(java.util.Date(current.clearedAt)), "updatedAt" to FieldValue.serverTimestamp()))
            merged
        }.cloudAwait()
    }
    override suspend fun reset(uid: String, resetId: String, baseEpoch: String): ModeCloudRecord {
        ModeCloudRecord(resetId)
        val target = ref(uid)
        db.runTransaction { tx ->
            val current = parse(tx.get(target))
            // Repeated or superseded clear requests must not erase newly granted modes again.
            if (current.epoch != resetId && current.epoch == baseEpoch) tx.set(target, mapOf(
                "format" to 1, "epoch" to resetId, "modes" to emptyList<String>(),
                "clearedAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp()))
        }.cloudAwait()
        return read(uid)
    }
}
