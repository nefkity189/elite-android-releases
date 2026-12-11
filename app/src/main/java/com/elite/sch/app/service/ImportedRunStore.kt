package com.elite.sch.app.service

import android.content.Context
import androidx.room.withTransaction
import com.elite.sch.app.data.local.DatabaseProvider
import com.elite.sch.app.data.local.entities.WorkoutEntity
import com.elite.sch.app.data.local.entities.WorkoutLogEntity
import com.elite.sch.app.data.local.entities.RoutePointEntity
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.ZoneId

internal object ImportedRunStore {
    internal suspend fun importRun(context: Context, item: JSONObject, route: JSONArray, origin: String, sourceLabel: String?) {
        val db = DatabaseProvider.getDatabase(DatabaseProvider.MODALIDADE_LIVRE, context)
        val source = "$origin:${item.getString("id")}"
        require(Regex("(garmin|health):[a-f0-9]{64}").matches(source))
        val start = item.optLong("startTimeMillis", Math.multiplyExact(item.getLong("startTimeSeconds"), 1000L))
        val duration = item.getLong("durationSeconds")
        require(duration in 0..31536000)
        val end = item.optLong("endTimeMillis", Math.addExact(start, duration * 1000))
        require(end >= start)
        val distance = item.optDouble("distanceMeters", 0.0).let { if (it.isFinite()) it else 0.0 }
        require(distance >= 0)
        val label = sourceLabel ?: "Garmin · ${item.optString("deviceName").takeUnless { it == "null" || it.isBlank() } ?: "Garmin Connect"}"
        val date = Instant.ofEpochMilli(start).atZone(ZoneId.systemDefault()).toLocalDate().toString()
        if (origin == "health" && label.contains("Garmin")) {
            val linked = DatabaseProvider.paidModalities.flatMap { mode ->
                val planned = DatabaseProvider.getDatabase(mode, context)
                planned.workoutLogDao().getAll().filter { it.anotacoes?.contains("garmin:") == true && sameGarminRun(it, start, duration, distance) }
                    .map { planned to it }
            }
            if (linked.size == 1) {
                val (planned, log) = linked.single()
                if (route.length() > 0 && planned.routePointDao().getPointsListForWorkout(log.workoutId).isEmpty())
                    planned.routePointDao().insertPoints(points(log.workoutId, route))
                return
            }
        }
        db.withTransaction {
            var existing = db.workoutDao().getImportedWorkout(source)
            if (existing == null && label.contains("Garmin")) {
                val matching = db.workoutLogDao().getAll().filter { sameGarminRun(it, start, duration, distance) }
                    .mapNotNull { db.workoutDao().getWorkoutById(it.workoutId) }
                    .filter { it.titulo.contains("Garmin") && (it.resumoEtapa.startsWith("garmin:") || it.resumoEtapa.startsWith("health:")) }
                if (matching.size == 1) existing = matching.single()
            }
            val oldLog = existing?.let { db.workoutLogDao().getLogForWorkout(it.id).first() }
            val sources = (existing?.resumoEtapa?.split('|').orEmpty() + source).distinct().joinToString("|")
            val finalDistance = if (item.isNull("distanceMeters")) oldLog?.distanciaMetros ?: 0.0 else distance
            val title = "$label · ${item.getString("name")}" + if (item.isNull("distanceMeters") && oldLog == null) " · distância indisponível" else ""
            val workout = WorkoutEntity(id = existing?.id ?: 0, planId = 0, semanaIndex = 0, treinoIndexNaSemana = 0,
                etapaIndex = 0, data = date, titulo = title, resumoEtapa = sources,
                passosJson = "[]", duracaoMinutos = (duration / 60).toInt(), duracaoCorridaMinutos = (duration / 60).toInt(),
                status = WorkoutEntity.STATUS_CONCLUIDO, concluidoEm = end)
            val workoutId = db.workoutDao().insertWorkout(workout)
            db.workoutLogDao().insertLog(WorkoutLogEntity(id = oldLog?.id ?: 0, workoutId = workoutId,
                duracaoSegundos = duration, distanciaMetros = finalDistance,
                ritmoMedioSegundos = if (finalDistance >= 100) duration * 1000.0 / finalDistance else null,
                esforcoPercebido = oldLog?.esforcoPercebido ?: 0, finalizadoEm = end,
                anotacoes = oldLog?.anotacoes ?: "$label\n${item.getString("name")}",
                sessionStartMillis = start, sessionEndMillis = end))
            val points = points(workoutId, route)
            if (points.isNotEmpty()) {
                db.routePointDao().deletePointsForWorkout(workoutId)
                db.routePointDao().insertPoints(points)
            }
        }
    }

    internal fun points(workoutId: Long, route: JSONArray): List<RoutePointEntity> = (0 until route.length()).map { i ->
        val p = route.getJSONObject(i)
        val lat = p.getDouble("latitude"); val lon = p.getDouble("longitude")
        require(lat.isFinite() && lat in -90.0..90.0 && lon.isFinite() && lon in -180.0..180.0)
        RoutePointEntity(workoutId = workoutId, latitude = lat, longitude = lon, accuracy = 0f,
            timestampMillis = p.getLong("timestampMillis"), altitude = p.optDouble("altitude").takeIf { it.isFinite() })
    }

    internal fun sameGarminRun(log: WorkoutLogEntity, start: Long, duration: Long, distance: Double): Boolean =
        log.sessionStartMillis != null && kotlin.math.abs(log.sessionStartMillis - start) <= 2000 &&
            kotlin.math.abs(log.duracaoSegundos - duration) <= 2 && distance > 0 &&
            kotlin.math.abs(log.distanciaMetros - distance) <= maxOf(20.0, distance * 0.01)
}
