package com.elite.sch.app.service

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.HealthConnectFeatures
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.*
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.elite.sch.app.account.AccountLocalData
import com.elite.sch.app.data.cloud.CloudPlanSync
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.time.Duration
import java.time.Instant

internal object HealthImport {
    val exercisePermission = HealthPermission.getReadPermission(ExerciseSessionRecord::class)
    val permissions = setOf(exercisePermission, HealthPermission.getReadPermission(DistanceRecord::class), WatchHeartRate.readPermission)
    data class PendingRoute(val uid: String, val sessionId: String, val label: String)
    data class Result(val count: Int, val routes: List<PendingRoute>, val alreadyPresent: Int)

    fun supportsHistory(client: HealthConnectClient) = client.features.getFeatureStatus(HealthConnectFeatures.FEATURE_READ_HEALTH_DATA_HISTORY) == HealthConnectFeatures.FEATURE_STATUS_AVAILABLE
    private fun owner(): String = FirebaseAuth.getInstance().currentUser?.uid ?: error("Entre na sua conta ELITE.")

    suspend fun importRuns(context: Context, progress: (Int) -> Unit): Result {
        val uid = owner()
        val client = HealthConnectClient.getOrCreate(context)
        val granted = client.permissionController.getGrantedPermissions()
        check(exercisePermission in granted) { "Permita a leitura de exercícios no Health Connect." }
        val end = Instant.now()
        val start = if (HealthPermission.PERMISSION_READ_HEALTH_DATA_HISTORY in granted) Instant.EPOCH else end.minus(Duration.ofDays(30))
        var token: String? = null
        var count = 0
        var alreadyPresent = 0
        val routes = mutableListOf<PendingRoute>()
        do {
            check(owner() == uid) { "A conta ELITE foi alterada." }
            val page = client.readRecords(ReadRecordsRequest(ExerciseSessionRecord::class, TimeRangeFilter.between(start, end), pageSize = 100, pageToken = token))
            for (session in page.records) {
                if (!isImportable(session)) continue
                if (session.metadata.dataOrigin.packageName == context.packageName && ownRunExists(context, uid, session)) {
                    alreadyPresent++; continue
                }
                save(context, client, uid, session, (session.exerciseRouteResult as? ExerciseRouteResult.Data)?.exerciseRoute)
                if (session.exerciseRouteResult is ExerciseRouteResult.ConsentRequired)
                    routes += PendingRoute(uid, session.metadata.id, "${session.startTime.atZone(java.time.ZoneId.systemDefault()).toLocalDate()} · ${session.title ?: "Corrida"}")
                progress(++count)
            }
            token = page.pageToken?.takeIf { it.isNotEmpty() }
        } while (token != null)
        return Result(count, routes, alreadyPresent)
    }

    internal fun isImportable(session: ExerciseSessionRecord): Boolean =
        session.exerciseType in setOf(
            ExerciseSessionRecord.EXERCISE_TYPE_RUNNING, ExerciseSessionRecord.EXERCISE_TYPE_RUNNING_TREADMILL)

    private suspend fun ownRunExists(context: Context, uid: String, session: ExerciseSessionRecord): Boolean = withContext(Dispatchers.IO) {
        CloudPlanSync.mutex.withLock {
            check(owner() == uid && AccountLocalData.ready(context, uid))
            val identity = Regex("elite-([a-z0-9_]+)-(\\d+)-(\\d+)-session").matchEntire(session.metadata.clientRecordId.orEmpty())
            if (identity != null && identity.groupValues[1] in com.elite.sch.app.data.local.DatabaseProvider.allModalities) {
                val db = com.elite.sch.app.data.local.DatabaseProvider.getDatabase(identity.groupValues[1], context)
                val log = identity.groupValues[2].toLongOrNull()?.let { db.workoutLogDao().getLogById(it) }
                if (log != null && log.finalizadoEm.toString() == identity.groupValues[3]) return@withLock true
            }
            com.elite.sch.app.data.local.DatabaseProvider.allModalities.any { mode ->
                com.elite.sch.app.data.local.DatabaseProvider.getDatabase(mode, context).workoutLogDao().getAll().any { log ->
                    log.sessionStartMillis == session.startTime.toEpochMilli() && log.sessionEndMillis == session.endTime.toEpochMilli()
                }
            }
        }
    }

    internal fun activeSeconds(session: ExerciseSessionRecord): Long {
        var paused = 0L
        var until = session.startTime
        session.segments.filter { it.segmentType == ExerciseSegment.EXERCISE_SEGMENT_TYPE_PAUSE }.sortedBy { it.startTime }.forEach {
            val start = maxOf(it.startTime, until, session.startTime)
            val end = minOf(it.endTime, session.endTime)
            if (end > start) paused += Duration.between(start, end).seconds
            until = maxOf(until, end)
        }
        return (Duration.between(session.startTime, session.endTime).seconds - paused).coerceAtLeast(0)
    }

    suspend fun saveRoute(context: Context, pending: PendingRoute, route: ExerciseRoute) {
        check(owner() == pending.uid) { "A conta ELITE foi alterada." }
        val client = HealthConnectClient.getOrCreate(context)
        val session = client.readRecord(ExerciseSessionRecord::class, pending.sessionId).record
        check(isImportable(session))
        save(context, client, pending.uid, session, route)
    }

    private suspend fun save(context: Context, client: HealthConnectClient, uid: String, session: ExerciseSessionRecord, route: ExerciseRoute?) {
        val granted = client.permissionController.getGrantedPermissions()
        check(exercisePermission in granted) { "A permissão de exercícios foi revogada." }
        val distance = if (HealthPermission.getReadPermission(DistanceRecord::class) in granted)
            client.aggregate(AggregateRequest(setOf(DistanceRecord.DISTANCE_TOTAL), TimeRangeFilter.between(session.startTime, session.endTime),
                dataOriginFilter = setOf(session.metadata.dataOrigin)))[DistanceRecord.DISTANCE_TOTAL]?.inMeters else null
        val origin = session.metadata.dataOrigin.packageName
        val key = MessageDigest.getInstance("SHA-256").digest("$origin:${session.metadata.id}".toByteArray()).joinToString("") { "%02x".format(it) }
        val item = JSONObject().put("id", key).put("name", session.title ?: "Corrida")
            .put("startTimeSeconds", session.startTime.epochSecond).put("startTimeMillis", session.startTime.toEpochMilli()).put("endTimeMillis", session.endTime.toEpochMilli())
            .put("durationSeconds", activeSeconds(session)).put("distanceMeters", distance ?: JSONObject.NULL)
        val points = JSONArray().apply { route?.route?.forEach { p -> put(JSONObject().put("latitude", p.latitude).put("longitude", p.longitude)
            .put("timestampMillis", p.time.toEpochMilli()).put("altitude", p.altitude?.inMeters ?: JSONObject.NULL)) } }
        val sourceName = if (origin == context.packageName) "ELITE" else WatchHeartRate.sourceLabel(origin) ?: runCatching {
            context.packageManager.getApplicationLabel(context.packageManager.getApplicationInfo(origin, 0)).toString()
        }.getOrDefault("Outro app")
        val label = "Health Connect · $sourceName" + (session.metadata.device?.model?.let { " · $it" } ?: "")
        withContext(Dispatchers.IO) {
            CloudPlanSync.mutex.withLock {
                check(owner() == uid && AccountLocalData.ready(context, uid)) { "A conta ELITE foi alterada." }
                ImportedRunStore.importRun(context, item, points, "health", label)
            }
        }
    }
}
