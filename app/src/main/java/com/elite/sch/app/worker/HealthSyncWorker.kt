package com.elite.sch.app.worker

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.ExerciseRoute
import androidx.health.connect.client.records.metadata.Device
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.units.Length
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.elite.sch.app.data.local.DatabaseProvider
import java.time.Instant
import java.time.ZoneId
import com.elite.sch.app.account.AccountLocalData
import com.elite.sch.app.data.cloud.CloudPlanSync
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.sync.withLock

class HealthSyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        if (!inputData.getBoolean("authorizedWrite", false)) return Result.success()
        val uid = inputData.getString("uid") ?: return Result.success()
        if (FirebaseAuth.getInstance().currentUser?.uid != uid) return Result.success()
        val preferences = applicationContext.getSharedPreferences("health_settings", Context.MODE_PRIVATE)
        if (!preferences.getBoolean("saveWorkouts", true)) return Result.success()
        val modality = inputData.getString("modality") ?: return Result.failure()
        val id = inputData.getLong("logId", -1)
        if (id < 0) return Result.failure()
        if (HealthConnectClient.getSdkStatus(applicationContext) != HealthConnectClient.SDK_AVAILABLE) return Result.failure()
        return CloudPlanSync.mutex.withLock { try {
            if (!AccountLocalData.ready(applicationContext, uid)) return@withLock Result.retry()
            if (FirebaseAuth.getInstance().currentUser?.uid != uid) return@withLock Result.success()
            val client = HealthConnectClient.getOrCreate(applicationContext)
            val required = setOf(HealthPermission.getWritePermission(ExerciseSessionRecord::class), HealthPermission.getWritePermission(DistanceRecord::class))
            val granted = client.permissionController.getGrantedPermissions()
            if (!granted.containsAll(required)) return@withLock Result.failure(androidx.work.workDataOf("message" to "Autorize exercícios e distância no Health Connect para retomar o envio."))
            val log = DatabaseProvider.getDatabase(modality, applicationContext).workoutLogDao().getLogById(id) ?: return@withLock Result.success()
            val source = DatabaseProvider.getDatabase(modality, applicationContext).workoutDao().getWorkoutById(log.workoutId)?.resumoEtapa.orEmpty()
            if (source.startsWith("garmin:") || source.startsWith("health:") || log.anotacoes?.contains("garmin:") == true) return@withLock Result.success()
            if (log.duracaoSegundos <= 0 || !log.distanciaMetros.isFinite() || log.distanciaMetros < 0) return@withLock Result.failure()
            val syncKey = "synced-$modality-${log.id}-${log.finalizadoEm}"
            val withRoute = HealthPermission.PERMISSION_WRITE_EXERCISE_ROUTE in granted
            if (preferences.getBoolean(syncKey, false) && (!withRoute || preferences.getBoolean("route-$syncKey", false))) return@withLock Result.success()
            val (start, end) = healthSessionTimes(log)
            val zone = ZoneId.systemDefault().rules
            val device = Device(type = Device.TYPE_PHONE)
            val prefix = "elite-$modality-${log.id}-${log.finalizadoEm}"
            val routePoints = if (withRoute) DatabaseProvider.getDatabase(modality, applicationContext).routePointDao().getPointsListForWorkout(log.workoutId) else emptyList()
            val route = healthRoute(routePoints, start, end)
            val session = ExerciseSessionRecord(startTime = start, startZoneOffset = zone.getOffset(start), endTime = end, endZoneOffset = zone.getOffset(end),
                exerciseType = ExerciseSessionRecord.EXERCISE_TYPE_RUNNING, title = "Corrida ELITE", exerciseRoute = route,
                metadata = Metadata.activelyRecorded(clientRecordId = "$prefix-session", clientRecordVersion = if (route != null) 2 else 1, device = device))
            val records = mutableListOf<androidx.health.connect.client.records.Record>(session)
            if (log.distanciaMetros > 0) records.add(DistanceRecord(startTime = start, startZoneOffset = zone.getOffset(start), endTime = end, endZoneOffset = zone.getOffset(end), distance = Length.meters(log.distanciaMetros), metadata = Metadata.activelyRecorded(clientRecordId = "$prefix-distance", device = device)))
            if (FirebaseAuth.getInstance().currentUser?.uid != uid || !preferences.getBoolean("saveWorkouts", true)) return@withLock Result.success()
            client.insertRecords(records)
            check(preferences.edit().putBoolean(syncKey, true).putLong("lastHealthSyncAt", System.currentTimeMillis()).apply { if (withRoute) putBoolean("route-$syncKey", true) }.commit())
            Result.success()
        } catch (e: kotlinx.coroutines.CancellationException) { throw e
        } catch (e: SecurityException) { Result.failure(androidx.work.workDataOf("message" to "A permissão do Health Connect foi revogada. Autorize novamente para continuar."))
        } catch (e: IllegalArgumentException) { Result.failure(androidx.work.workDataOf("message" to "Uma corrida contém dados incompatíveis com o Health Connect. Ela continua salva no ELITE."))
        } catch (e: Exception) {
            android.util.Log.w("HealthSyncWorker", "Falha ao sincronizar treino", e)
            Result.retry()
        } }
    }
}

internal fun healthRoute(points: List<com.elite.sch.app.data.local.entities.RoutePointEntity>, start: Instant, end: Instant): ExerciseRoute? {
    val route = points.filter { it.latitude.isFinite() && it.latitude in -90.0..90.0 && it.longitude.isFinite() && it.longitude in -180.0..180.0 &&
        it.timestampMillis >= start.toEpochMilli() && it.timestampMillis < end.toEpochMilli() }
        .distinctBy { it.timestampMillis }.sortedBy { it.timestampMillis }.map { p ->
            ExerciseRoute.Location(time = Instant.ofEpochMilli(p.timestampMillis), latitude = p.latitude, longitude = p.longitude,
                horizontalAccuracy = p.accuracy.takeIf { it.isFinite() && it > 0 }?.let { Length.meters(it.toDouble()) },
                altitude = p.altitude?.takeIf { it.isFinite() }?.let { Length.meters(it) })
        }
    return route.takeIf { it.size >= 2 }?.let(::ExerciseRoute)
}

internal fun healthSessionTimes(log: com.elite.sch.app.data.local.entities.WorkoutLogEntity): Pair<Instant, Instant> {
    require(log.duracaoSegundos > 0)
    val end = Instant.ofEpochMilli(log.sessionEndMillis ?: log.finalizadoEm)
    val start = log.sessionStartMillis?.let { Instant.ofEpochMilli(it) } ?: end.minusSeconds(log.duracaoSegundos)
    require(start < end) { "Invalid workout time range" }
    return start to end
}
