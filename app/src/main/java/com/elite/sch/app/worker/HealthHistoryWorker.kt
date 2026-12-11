package com.elite.sch.app.worker

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.elite.sch.app.data.local.DatabaseProvider
import kotlinx.coroutines.CancellationException
import androidx.work.await
import com.google.firebase.auth.FirebaseAuth
import com.elite.sch.app.account.AccountLocalData
import com.elite.sch.app.data.cloud.CloudPlanSync
import kotlinx.coroutines.sync.withLock

class HealthHistoryWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        if (!inputData.getBoolean("historyConsent", false)) return Result.success()
        val uid = inputData.getString("uid") ?: return Result.success()
        if (FirebaseAuth.getInstance().currentUser?.uid != uid) return Result.success()
        if (!applicationContext.getSharedPreferences("health_settings", Context.MODE_PRIVATE).getBoolean("saveWorkouts", true)) return Result.success()
        if (inputData.getBoolean("automatic", false) && !applicationContext.getSharedPreferences("health_settings", Context.MODE_PRIVATE).getBoolean("autoHealthHistory", false)) return Result.success()
        if (HealthConnectClient.getSdkStatus(applicationContext) != HealthConnectClient.SDK_AVAILABLE) return Result.failure()
        return CloudPlanSync.mutex.withLock { try {
            if (!AccountLocalData.ready(applicationContext, uid)) return@withLock Result.retry()
            if (FirebaseAuth.getInstance().currentUser?.uid != uid) return@withLock Result.success()
            val required = setOf(HealthPermission.getWritePermission(ExerciseSessionRecord::class), HealthPermission.getWritePermission(DistanceRecord::class))
            val permissions = HealthConnectClient.getOrCreate(applicationContext).permissionController.getGrantedPermissions()
            if (!permissions.containsAll(required)) return@withLock Result.failure()
            val manager = WorkManager.getInstance(applicationContext)
            DatabaseProvider.allModalities.forEach { modality ->
                DatabaseProvider.getDatabase(modality, applicationContext).workoutLogDao().getAll().forEach { log ->
                    val preferences = applicationContext.getSharedPreferences("health_settings", Context.MODE_PRIVATE)
                    val key = "synced-$modality-${log.id}-${log.finalizadoEm}"
                    val synced = preferences.getBoolean(key, false) && (HealthPermission.PERMISSION_WRITE_EXERCISE_ROUTE !in permissions || preferences.getBoolean("route-$key", false))
                    if (!synced && log.duracaoSegundos > 0 && log.distanciaMetros.isFinite() && log.distanciaMetros >= 0) {
                        val request = OneTimeWorkRequestBuilder<HealthSyncWorker>().addTag("health-sync:$uid").setInputData(workDataOf("uid" to uid, "modality" to modality, "logId" to log.id, "authorizedWrite" to true)).build()
                        manager.enqueueUniqueWork("health-$modality-${log.id}", ExistingWorkPolicy.KEEP, request).await()
                    }
                }
            }
            Result.success()
        } catch (e: CancellationException) { throw e } catch (e: Exception) {
            android.util.Log.w("HealthHistoryWorker", "Falha ao agendar histórico", e)
            Result.retry()
        } }
    }
}

fun scheduleHealthHistory(context: Context) {
    val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
    WorkManager.getInstance(context).enqueueUniqueWork("health-history", ExistingWorkPolicy.KEEP, OneTimeWorkRequestBuilder<HealthHistoryWorker>().setInputData(workDataOf("historyConsent" to true, "uid" to uid)).build())
}

fun scheduleAutomaticHealthHistory(context: Context) {
    if (!context.getSharedPreferences("health_settings", Context.MODE_PRIVATE).getBoolean("autoHealthHistory", false)) return
    val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
    val request = androidx.work.PeriodicWorkRequestBuilder<HealthHistoryWorker>(12, java.util.concurrent.TimeUnit.HOURS)
        .setInputData(workDataOf("historyConsent" to true, "uid" to uid, "automatic" to true)).build()
    WorkManager.getInstance(context).enqueueUniquePeriodicWork("health-reconcile", androidx.work.ExistingPeriodicWorkPolicy.UPDATE, request)
    WorkManager.getInstance(context).enqueueUniqueWork("health-history", ExistingWorkPolicy.KEEP,
        OneTimeWorkRequestBuilder<HealthHistoryWorker>().setInputData(workDataOf("historyConsent" to true, "uid" to uid, "automatic" to true)).build())
}
