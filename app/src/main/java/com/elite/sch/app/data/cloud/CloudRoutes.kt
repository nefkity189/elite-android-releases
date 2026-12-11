package com.elite.sch.app.data.cloud

import android.content.Context
import androidx.room.withTransaction
import com.elite.sch.app.backup.ModalityBackup
import com.elite.sch.app.data.local.DatabaseProvider
import com.elite.sch.app.data.local.entities.RoutePointEntity
import com.elite.sch.app.data.local.entities.WorkoutLogEntity
import java.io.*
import java.security.MessageDigest
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

internal data class CloudRouteRecord(val hash: String, val bytes: ByteArray)
internal fun cloudRouteKey(log: WorkoutLogEntity) = "${log.workoutId}_${log.id}_${log.finalizadoEm}"

/** Formato próprio de rota v1; o backup JSON local e o snapshot de planos continuam compatíveis. */
internal object CloudRouteCodec {
    fun encode(log: WorkoutLogEntity, points: List<RoutePointEntity>): CloudRouteRecord {
        require(log.id > 0 && log.workoutId > 0 && log.finalizadoEm > 0 && points.size in 1..100_000)
        val raw = ByteArrayOutputStream()
        DataOutputStream(raw).use { out ->
            out.writeInt(1); out.writeLong(log.workoutId); out.writeLong(log.id); out.writeLong(log.finalizadoEm)
            out.writeInt(points.size)
            points.sortedBy { it.timestampMillis }.forEach { p ->
                validate(p); require(p.workoutId == log.workoutId)
                out.writeDouble(p.latitude); out.writeDouble(p.longitude); out.writeFloat(p.accuracy)
                out.writeLong(p.timestampMillis); out.writeBoolean(p.altitude != null)
                p.altitude?.let(out::writeDouble)
            }
        }
        val bytes = raw.toByteArray()
        val compressed = ByteArrayOutputStream()
        GZIPOutputStream(compressed).use { it.write(bytes) }
        require(compressed.size() <= CloudPlanCodec.MAX_COMPRESSED) { "Trajeto grande demais para a nuvem. Preserve o backup local." }
        return CloudRouteRecord(hash(bytes), compressed.toByteArray())
    }

    fun decode(log: WorkoutLogEntity, record: CloudRouteRecord): List<RoutePointEntity> {
        require(record.bytes.size <= CloudPlanCodec.MAX_COMPRESSED)
        val raw = GZIPInputStream(record.bytes.inputStream()).use { input ->
            val output = ByteArrayOutputStream(); val buffer = ByteArray(8192)
            while (true) {
                val n = input.read(buffer); if (n < 0) break
                require(output.size() + n <= 8_000_000) { "Trajeto inválido." }
                output.write(buffer, 0, n)
            }
            output.toByteArray()
        }
        require(hash(raw) == record.hash) { "Trajeto incompleto ou corrompido." }
        return DataInputStream(raw.inputStream()).use { input ->
            require(input.readInt() == 1 && input.readLong() == log.workoutId && input.readLong() == log.id && input.readLong() == log.finalizadoEm)
            val count = input.readInt(); require(count in 1..100_000)
            val points = List(count) {
                RoutePointEntity(workoutId = log.workoutId, latitude = input.readDouble(), longitude = input.readDouble(),
                    accuracy = input.readFloat(), timestampMillis = input.readLong(),
                    altitude = if (input.readBoolean()) input.readDouble() else null).also(::validate)
            }
            require(input.available() == 0 && points.zipWithNext().all { (a,b) -> a.timestampMillis <= b.timestampMillis })
            points
        }
    }

    private fun validate(p: RoutePointEntity) {
        require(p.latitude.isFinite() && p.latitude in -90.0..90.0 && p.longitude.isFinite() && p.longitude in -180.0..180.0)
        require(p.accuracy.isFinite() && p.accuracy >= 0 && p.timestampMillis >= 0 && (p.altitude == null || p.altitude.isFinite()))
    }
    private fun hash(bytes: ByteArray) = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
}

internal object CloudRoutes {
    private fun prefs(context: Context) = context.getSharedPreferences("cloud_plans", Context.MODE_PRIVATE)
    private fun prefix(user: String, mode: String) = "$user.$mode.gps."

    /** Guarda também IDs sem GPS: uma exclusão não pode se perder ao salvar a nova base do plano. */
    fun remember(context: Context, user: String, mode: String, logs: List<WorkoutLogEntity>) {
        val p = prefs(context); val key = prefix(user, mode) + "keys"
        val known = p.getStringSet(key, emptySet()).orEmpty() + logs.map(::cloudRouteKey)
        check(p.edit().putStringSet(key, known).commit())
    }

    suspend fun prune(context: Context, user: String, mode: String, logs: List<WorkoutLogEntity>, planHash: String,
        remote: CloudPlanRemote, valid: () -> Boolean) {
        if (!valid()) return
        val p = prefs(context); val root = prefix(user, mode); val key = root + "keys"
        val known = p.getStringSet(key, emptySet()).orEmpty().toSet()
        val removed = known - logs.map(::cloudRouteKey).toSet()
        if (removed.isEmpty()) return
        remote.deleteRoutes(user, mode, removed, planHash)
        if (!valid()) return
        val edit = p.edit().putStringSet(key, known - removed)
        removed.forEach { edit.remove(root + it).remove(root + "missing." + it) }
        check(edit.commit())
    }

    suspend fun clear(context: Context, user: String, mode: String, planHash: String?, remote: CloudPlanRemote, valid: () -> Boolean) {
        if (!valid()) return
        remote.deleteRoutes(user, mode, null, planHash)
        if (!valid()) return
        val p = prefs(context); val edit = p.edit(); val root = prefix(user, mode)
        p.all.keys.filter { it.startsWith(root) }.forEach(edit::remove)
        check(edit.commit())
    }

    suspend fun sync(context: Context, user: String, mode: String, backup: ModalityBackup, planHash: String,
        remote: CloudPlanRemote, refresh: Boolean, upload: Boolean, valid: () -> Boolean) {
        prune(context, user, mode, backup.workoutLogs, planHash, remote, valid)
        if (!valid()) return
        val p = prefs(context); val root = prefix(user, mode)
        val db = DatabaseProvider.getDatabase(mode, context)
        for (log in backup.workoutLogs) {
            if (!valid()) return
            check(db.activeRunDao().getActiveRun() == null) { "Finalize a corrida para proteger os trajetos com segurança." }
            val key = cloudRouteKey(log)
            val points = db.routePointDao().getPointsListForWorkout(log.workoutId)
            if (points.isNotEmpty()) {
                if (!upload) continue
                val route = CloudRouteCodec.encode(log, points)
                if (p.getString(root + key, null) == route.hash) continue
                remote.writeRoute(user, mode, key, planHash, route)
                if (!valid()) return
                remember(context, user, mode, listOf(log))
                check(p.edit().putString(root + key, route.hash).remove(root + "missing." + key).commit())
            } else {
                if (!refresh && p.getBoolean(root + "missing." + key, false)) continue
                val route = remote.readRoute(user, mode, key)
                if (!valid()) return
                if (route == null) {
                    check(p.edit().putBoolean(root + "missing." + key, true).commit())
                    continue
                }
                val restored = CloudRouteCodec.decode(log, route)
                val inserted = db.withTransaction {
                    if (!valid() || db.activeRunDao().getActiveRun() != null ||
                        db.workoutLogDao().getAll().none { cloudRouteKey(it) == key } ||
                        db.routePointDao().getPointsListForWorkout(log.workoutId).isNotEmpty()) false
                    else { db.routePointDao().insertAll(restored); true }
                }
                if (inserted && valid()) {
                    remember(context, user, mode, listOf(log))
                    check(p.edit().putString(root + key, route.hash).remove(root + "missing." + key).commit())
                }
            }
        }
    }
}
