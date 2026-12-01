package com.elite.sch.app.worker

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.metadata.Device
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.units.Length
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.elite.sch.app.data.local.DatabaseProvider
import java.time.Instant
import java.time.ZoneId

class HealthSyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        if (!inputData.getBoolean("authorizedWrite", false)) return Result.success()
        val preferences = applicationContext.getSharedPreferences("health_settings", Context.MODE_PRIVATE)
        if (!preferences.getBoolean("saveWorkouts", true)) return Result.success()
        val modality = inputData.getString("modality") ?: return Result.failure()
        val id = inputData.getLong("logId", -1)
        if (id < 0) return Result.failure()
        if (HealthConnectClient.getSdkStatus(applicationContext) != HealthConnectClient.SDK_AVAILABLE) return Result.failure()
        return try {
            val client = HealthConnectClient.getOrCreate(applicationContext)
            val required = setOf(HealthPermission.getWritePermission(ExerciseSessionRecord::class), HealthPermission.getWritePermission(DistanceRecord::class))
            if (!client.permissionController.getGrantedPermissions().containsAll(required)) return Result.failure()
            val log = DatabaseProvider.getDatabase(modality, applicationContext).workoutLogDao().getLogById(id) ?: return Result.failure()
            if (log.duracaoSegundos <= 0 || !log.distanciaMetros.isFinite() || log.distanciaMetros < 0) return Result.failure()
            val syncKey = "synced-$modality-${log.id}-${log.finalizadoEm}"
            if (preferences.getBoolean(syncKey, false)) return Result.success()
            val (start, end) = healthSessionTimes(log)
            val zone = ZoneId.systemDefault().rules
            val device = Device(type = Device.TYPE_PHONE)
            val prefix = "elite-$modality-${log.id}-${log.finalizadoEm}"
            val session = ExerciseSessionRecord(startTime = start, startZoneOffset = zone.getOffset(start), endTime = end, endZoneOffset = zone.getOffset(end), exerciseType = ExerciseSessionRecord.EXERCISE_TYPE_RUNNING, title = "Corrida ELITE", metadata = Metadata.activelyRecorded(clientRecordId = "$prefix-session", device = device))
            val records = mutableListOf<androidx.health.connect.client.records.Record>(session)
            if (log.distanciaMetros > 0) records.add(DistanceRecord(startTime = start, startZoneOffset = zone.getOffset(start), endTime = end, endZoneOffset = zone.getOffset(end), distance = Length.meters(log.distanciaMetros), metadata = Metadata.activelyRecorded(clientRecordId = "$prefix-distance", device = device)))
            client.insertRecords(records)
            check(preferences.edit().putBoolean(syncKey, true).commit())
            Result.success()
        } catch (e: kotlinx.coroutines.CancellationException) { throw e
        } catch (e: SecurityException) { Result.failure()
        } catch (e: IllegalArgumentException) { Result.failure()
        } catch (e: Exception) {
            android.util.Log.w("HealthSyncWorker", "Falha ao sincronizar treino", e)
            if (runAttemptCount < 4) Result.retry() else Result.failure()
        }
    }
}

internal fun healthSessionTimes(log: com.elite.sch.app.data.local.entities.WorkoutLogEntity): Pair<Instant, Instant> {
    require(log.duracaoSegundos > 0)
    val end = Instant.ofEpochMilli(log.sessionEndMillis ?: log.finalizadoEm)
    val start = log.sessionStartMillis?.let { Instant.ofEpochMilli(it) } ?: end.minusSeconds(log.duracaoSegundos)
    require(start < end) { "Invalid workout time range" }
    return start to end
}
