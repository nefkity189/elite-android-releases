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

class HealthHistoryWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        if (!inputData.getBoolean("historyConsent", false)) return Result.success()
        if (!applicationContext.getSharedPreferences("health_settings", Context.MODE_PRIVATE).getBoolean("saveWorkouts", true)) return Result.success()
        if (HealthConnectClient.getSdkStatus(applicationContext) != HealthConnectClient.SDK_AVAILABLE) return Result.failure()
        return try {
            val required = setOf(HealthPermission.getWritePermission(ExerciseSessionRecord::class), HealthPermission.getWritePermission(DistanceRecord::class))
            if (!HealthConnectClient.getOrCreate(applicationContext).permissionController.getGrantedPermissions().containsAll(required)) return Result.failure()
            val manager = WorkManager.getInstance(applicationContext)
            listOf(DatabaseProvider.MODALIDADE_LIVRE, DatabaseProvider.MODALIDADE_2_5K, DatabaseProvider.MODALIDADE_5K, DatabaseProvider.MODALIDADE_10K).forEach { modality ->
                DatabaseProvider.getDatabase(modality, applicationContext).workoutLogDao().getAll().forEach { log ->
                    val synced = applicationContext.getSharedPreferences("health_settings", Context.MODE_PRIVATE).getBoolean("synced-$modality-${log.id}-${log.finalizadoEm}", false)
                    if (!synced && log.duracaoSegundos > 0 && log.distanciaMetros.isFinite() && log.distanciaMetros >= 0) {
                        val request = OneTimeWorkRequestBuilder<HealthSyncWorker>().setInputData(workDataOf("modality" to modality, "logId" to log.id, "authorizedWrite" to true)).build()
                        manager.enqueueUniqueWork("health-$modality-${log.id}", ExistingWorkPolicy.REPLACE, request).await()
                    }
                }
            }
            Result.success()
        } catch (e: CancellationException) { throw e } catch (e: Exception) {
            android.util.Log.w("HealthHistoryWorker", "Falha ao agendar histórico", e)
            if (runAttemptCount < 4) Result.retry() else Result.failure()
        }
    }
}

fun scheduleHealthHistory(context: Context) {
    WorkManager.getInstance(context).enqueueUniqueWork("health-history", ExistingWorkPolicy.REPLACE, OneTimeWorkRequestBuilder<HealthHistoryWorker>().setInputData(workDataOf("historyConsent" to true)).build())
}
