package com.elite.sch.app.progression

import android.content.Context
import androidx.work.*
import com.elite.sch.app.account.AccountLocalData
import com.elite.sch.app.data.cloud.CloudPlanSync
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.withLock
import java.util.UUID
import java.util.concurrent.TimeUnit

internal data class ModeCloudStatus(val uid: String, val message: String)

internal object ModeCloudSync {
    private val mutableStatus = MutableStateFlow<ModeCloudStatus?>(null)
    val status = mutableStatus.asStateFlow()
    private fun prefs(c: Context) = c.getSharedPreferences(ModeUnlockStore.PREFERENCES, Context.MODE_PRIVATE)
    fun onAccount(uid: String?) { mutableStatus.value = uid?.let { ModeCloudStatus(it, "Liberações de treino: aguardando sincronização.") } }
    fun schedule(c: Context, uid: String) {
        if (CloudPlanSync.uid() != uid || !AccountLocalData.ready(c, uid) || c.getSharedPreferences("cloud_plans", 0).getBoolean("clearing", false)) return
        val request = OneTimeWorkRequestBuilder<ModeCloudWorker>().setInputData(workDataOf("uid" to uid))
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setInitialDelay(3, TimeUnit.SECONDS).setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS).build()
        WorkManager.getInstance(c).enqueueUniqueWork("mode-progress-$uid", ExistingWorkPolicy.APPEND_OR_REPLACE, request)
    }
    fun markCleared(c: Context, uid: String?) {
        val editor = prefs(c).edit().clear().putStringSet("unlocked", emptySet())
        if (uid != null) {
            check(AccountLocalData.ready(c, uid)) { "A conta mudou durante a limpeza." }
            editor.putString("resetId", UUID.randomUUID().toString()).putLong("resetRequestedAt", System.currentTimeMillis())
        }
        check(editor.commit()) { "Não foi possível registrar a limpeza das liberações." }
    }
    fun pending(c: Context, uid: String) {
        if (CloudPlanSync.uid() == uid && AccountLocalData.ready(c, uid))
            mutableStatus.value = ModeCloudStatus(uid, "Liberações de treino: sincronização pendente. Os dados locais foram preservados.")
    }
    suspend fun sync(c: Context, uid: String, remote: ModeCloudRemote = FirestoreModeRemote(),
        currentUid: () -> String? = CloudPlanSync::uid) = withContext(Dispatchers.IO) {
        CloudPlanSync.mutex.withLock {
            fun valid() = currentUid() == uid && AccountLocalData.ready(c, uid) && !c.getSharedPreferences("cloud_plans", 0).getBoolean("clearing", false)
            if (!valid()) return@withLock
            val p = prefs(c)
            p.getString("resetId", null)?.let { reset ->
                val base = p.getString("resetBase", null) ?: remote.read(uid).epoch.also {
                    if (!valid()) return@withLock
                    check(p.edit().putString("resetBase", it).commit())
                }
                val cleared = remote.reset(uid, reset, base)
                if (!valid()) return@withLock
                val cutoff = if (p.getBoolean("manualRestore", false)) 0L else if (cleared.epoch == reset)
                    p.getLong("resetRequestedAt", cleared.clearedAt) else cleared.clearedAt
                check(p.edit().putString("epoch", cleared.epoch).putLong("ignoreBefore", cutoff)
                    .remove("resetId").remove("resetBase").remove("resetRequestedAt").commit())
            }
            val cloud = remote.read(uid)
            if (!valid()) return@withLock
            val local = ModeUnlockStore.read(c)
            val changedEpoch = p.getString("epoch", null) != cloud.epoch
            val explicitRestore = p.getBoolean("manualRestore", false)
            val wanted = cloud.modes + if (changedEpoch && cloud.clearedAt > 0 && !explicitRestore) emptySet() else local
            val result = if (wanted == cloud.modes) cloud else remote.merge(uid, cloud.epoch, wanted)
            if (!valid()) return@withLock
            val current = ModeUnlockStore.read(c)
            val restoredNow = p.getBoolean("manualRestore", false)
            val applied = result.modes + if (restoredNow) current else current - local
            val cutoff = if (restoredNow) 0L else if (changedEpoch) result.clearedAt else p.getLong("ignoreBefore", 0)
            check(p.edit().putStringSet("unlocked", applied.toSet()).putString("epoch", result.epoch)
                .putLong("ignoreBefore", cutoff).remove("manualRestore").commit())
            if ((applied - result.modes).isNotEmpty()) { pending(c, uid); schedule(c, uid) }
            else mutableStatus.value = ModeCloudStatus(uid, "Liberações de treino: sincronizadas.")
        }
    }
}

class ModeCloudWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val uid = inputData.getString("uid") ?: return Result.failure()
        if (CloudPlanSync.uid() != uid) return Result.success()
        return try {
            withTimeout(30_000) { ModeCloudSync.sync(applicationContext, uid) }
            Result.success()
        } catch (timeout: TimeoutCancellationException) { retryLater(uid) }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (error: Exception) {
            android.util.Log.w("ModeCloudSync", "Falha ao sincronizar liberações; dados locais preservados", error)
            ModeCloudSync.pending(applicationContext, uid)
            if (error is IllegalArgumentException || (error as? FirebaseFirestoreException)?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED)
                Result.failure() else retryLater(uid)
        }
    }
    private fun retryLater(uid: String): Result {
        ModeCloudSync.pending(applicationContext, uid)
        return if (runAttemptCount < 4) Result.retry() else Result.failure()
    }
}
