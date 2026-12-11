package com.elite.sch.app.data.cloud

import android.content.Context
import com.elite.sch.app.backup.BackupManager
import com.elite.sch.app.backup.ModalityBackup
import com.elite.sch.app.backup.toJson
import com.elite.sch.app.data.local.BaseAppDatabase
import com.elite.sch.app.data.local.DatabaseProvider
import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.time.LocalDate
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import org.json.JSONArray
import org.json.JSONObject

internal data class CloudPlanSnapshot(val backup: ModalityBackup, val bytes: ByteArray, val hash: String) {
    val hasData: Boolean get() = backup.plans.isNotEmpty() || backup.workouts.isNotEmpty() || backup.workoutLogs.isNotEmpty()
}

internal object CloudPlanCodec {
    val modalities = DatabaseProvider.paidModalities
    const val MAX_COMPRESSED = 750_000
    private const val MAX_JSON = 8_000_000

    suspend fun capture(context: Context, db: BaseAppDatabase, modality: String): CloudPlanSnapshot {
        require(modality in modalities) { "Corrida livre não participa da sincronização." }
        return encode(BackupManager(context).exportModality(db, modality, includeRoutes = false).copy(activeRun = null))
    }

    fun encode(backup: ModalityBackup): CloudPlanSnapshot {
        validate(backup)
        val ordered = backup.copy(plans = backup.plans.sortedBy { it.id }, workouts = backup.workouts.sortedBy { it.id },
            workoutLogs = backup.workoutLogs.sortedBy { it.id }, checkins = backup.checkins.sortedBy { it.id },
            planAdjustments = backup.planAdjustments.sortedBy { it.id }, autoAdjustments = backup.autoAdjustments.sortedBy { it.id })
        val raw = canonical(ordered.toJson()).toByteArray(Charsets.UTF_8)
        require(raw.size <= MAX_JSON) { "Seu histórico excede o limite do backup na nuvem. Exporte um backup local." }
        val output = ByteArrayOutputStream()
        GZIPOutputStream(output).use { it.write(raw) }
        val bytes = output.toByteArray()
        // shortcut: uma cópia por modalidade até 750 KB, dividir por plano quando históricos atingirem esse limite.
        require(bytes.size <= MAX_COMPRESSED) { "Seu histórico excede o limite do backup na nuvem. Exporte um backup local." }
        return CloudPlanSnapshot(ordered, bytes, digest(raw))
    }

    fun decode(context: Context, modality: String, bytes: ByteArray, hash: String): CloudPlanSnapshot {
        require(modality in modalities && bytes.size <= MAX_COMPRESSED)
        val raw = GZIPInputStream(bytes.inputStream()).use { input ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            var count = input.read(buffer)
            while (count != -1) {
                require(output.size() + count <= MAX_JSON) { "Backup na nuvem inválido." }
                output.write(buffer, 0, count)
                count = input.read(buffer)
            }
            output.toByteArray()
        }
        require(digest(raw) == hash) { "Backup na nuvem incompleto ou corrompido." }
        val json = JSONObject(raw.toString(Charsets.UTF_8))
        require(json.getString("modality") == modality)
        val backup = BackupManager(context).parseModalityBackup(json)
        validate(backup)
        return CloudPlanSnapshot(backup, bytes, hash)
    }

    private fun validate(data: ModalityBackup) {
        require(data.modality in modalities && data.activeRun == null && data.routePoints.isEmpty())
        fun unique(ids: List<Long>) = ids.all { it > 0 } && ids.distinct().size == ids.size
        require(unique(data.plans.map { it.id }) && unique(data.workouts.map { it.id }) && unique(data.workoutLogs.map { it.id }))
        require(data.plans.count { it.status == "ativo" } <= 1)
        data.plans.forEach { plan ->
            require(plan.modalidade == data.modality && plan.totalSemanas in 1..104 && plan.diasPorSemana in 1..7)
            require(LocalDate.parse(plan.dataFim) >= LocalDate.parse(plan.dataInicio))
        }
        val plans = data.plans.map { it.id }.toSet()
        val workouts = data.workouts.map { it.id }.toSet()
        data.workouts.forEach { workout ->
            require(workout.planId == 0L || workout.planId in plans)
            LocalDate.parse(workout.data)
            require(workout.duracaoMinutos in 0..1440 && workout.duracaoCorridaMinutos in 0..1440)
            JSONArray(workout.passosJson)
        }
        data.workoutLogs.forEach { log ->
            require(log.workoutId in workouts && log.distanciaMetros.isFinite() && log.distanciaMetros >= 0 && log.duracaoSegundos >= 0)
        }
    }

    private fun canonical(value: Any?): String = when (value) {
        is JSONObject -> value.keys().asSequence().toList().sorted().joinToString(",", "{", "}") {
            JSONObject.quote(it) + ":" + canonical(value.get(it))
        }
        is JSONArray -> (0 until value.length()).joinToString(",", "[", "]") { canonical(value.get(it)) }
        null, JSONObject.NULL -> "null"
        is String -> JSONObject.quote(value)
        else -> value.toString()
    }

    private fun digest(bytes: ByteArray) = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
}

internal enum class CloudPlanAction { SAME, PUSH, PULL, CONFLICT }

internal fun cloudPlanAction(localHash: String, hasLocalData: Boolean, baseHash: String?, remoteHash: String?): CloudPlanAction = when {
    remoteHash == null -> if (hasLocalData) CloudPlanAction.PUSH else CloudPlanAction.SAME
    remoteHash == localHash -> CloudPlanAction.SAME
    localHash == baseHash || (baseHash == null && !hasLocalData) -> CloudPlanAction.PULL
    remoteHash == baseHash -> CloudPlanAction.PUSH
    else -> CloudPlanAction.CONFLICT
}
