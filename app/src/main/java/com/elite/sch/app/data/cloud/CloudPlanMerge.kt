package com.elite.sch.app.data.cloud

import android.content.Context
import com.elite.sch.app.backup.BackupManager
import com.elite.sch.app.backup.ModalityBackup
import com.elite.sch.app.backup.toJson
import com.elite.sch.app.data.local.entities.PlanEntity
import com.elite.sch.app.data.local.entities.WorkoutEntity
import org.json.JSONArray
import org.json.JSONObject

internal data class CloudPlanMerge(val backup: ModalityBackup,
    val localWorkoutIds: Map<Long, Long>, val localLogIds: Map<Long, Long>)

/** Three-way reconciliation: independent edits coexist; known deletions win. */
internal fun mergeCloudPlans(context: Context, base: ModalityBackup?, local: ModalityBackup, cloud: ModalityBackup): CloudPlanMerge {
    require(local.modality == cloud.modality && (base == null || base.modality == local.modality))
    val left = local.toJson(); val right = cloud.toJson(); val before = base?.toJson()
    fun rows(json: JSONObject?, table: String): List<JSONObject> = json?.optJSONArray(table)?.let { a ->
        (0 until a.length()).map { a.getJSONObject(it) }
    } ?: emptyList()
    fun signature(row: JSONObject, fields: List<String>) = fields.map { row.opt(it)?.toString() }
    // SQLite IDs are device-local: never collapse independent plans/runs with the same number.
    fun rekey(table: String, identity: List<String>): Pair<Map<Long, Long>, Map<Long, Long>> {
        val remote = rows(right,table).associateBy { it.getLong("id") }
        val original = rows(before,table).associateBy { it.getLong("id") }
        var next = (rows(left,table) + remote.values + original.values).maxOfOrNull { it.getLong("id") } ?: 0
        val ids = mutableMapOf<Long,Long>(); val baseIds = mutableMapOf<Long,Long>()
        rows(left,table).forEach { row ->
            val id = row.getLong("id"); val other = remote[id]
            if (other != null && signature(row,identity) != signature(other,identity)) {
                next = Math.addExact(next,1L); ids[id] = next
                original[id]?.takeIf { signature(it,identity) == signature(row,identity) }?.let { old ->
                    old.put("id",next); baseIds[id] = next
                }
                row.put("id",next)
            }
        }
        return ids to baseIds
    }
    fun refs(table: String, field: String, ids: Map<Long,Long>, oldIds: Map<Long,Long>) {
        rows(left,table).forEach { row -> ids[row.optLong(field)]?.let { row.put(field,it) } }
        rows(before,table).forEach { row -> oldIds[row.optLong(field)]?.let { row.put(field,it) } }
    }
    val (plans,oldPlans) = rekey("plans",listOf("criadoEm"))
    listOf("workouts","planAdjustments","autoAdjustments").forEach { refs(it,"planId",plans,oldPlans) }
    val (workouts,oldWorkouts) = rekey("workouts",listOf("planId","semanaIndex","treinoIndexNaSemana"))
    listOf("workoutLogs","checkins").forEach { refs(it,"workoutId",workouts,oldWorkouts) }
    refs("autoAdjustments","workoutOrigemId",workouts,oldWorkouts)
    for ((json, ids) in listOf(left to workouts, before to oldWorkouts)) {
        rows(json,"autoAdjustments").forEach { row ->
            if (ids.isNotEmpty()) for (field in listOf("antesJson","depoisJson")) {
                val values = JSONArray(row.getString(field))
                for (i in 0 until values.length()) values.getJSONObject(i).let { item -> ids[item.optLong("id")]?.let { item.put("id",it) } }
                row.put(field,values.toString())
            }
        }
    }
    val (logs,_) = rekey("workoutLogs",listOf("workoutId","finalizadoEm"))
    rekey("checkins",listOf("workoutId","momento","criadoEm"))
    rekey("planAdjustments",listOf("planId","criadoEm"))
    rekey("autoAdjustments",listOf("planId","workoutOrigemId","criadoEm"))
    val merged = JSONObject().put("modality",local.modality)
    val newLogs = (rows(left,"workoutLogs") + rows(right,"workoutLogs")).filter { log ->
        rows(before,"workoutLogs").none { it.getLong("id") == log.getLong("id") && it.getLong("finalizadoEm") == log.getLong("finalizadoEm") }
    }.map { it.getLong("workoutId") }.toSet()
    for (table in listOf("plans","workouts","workoutLogs","checkins","planAdjustments","autoAdjustments")) {
        val b = rows(before,table).associateBy { it.getLong("id") }
        val l = rows(left,table).associateBy { it.getLong("id") }
        val r = rows(right,table).associateBy { it.getLong("id") }
        val output = JSONArray()
        (l.keys + r.keys).sorted().forEach { id ->
            val old=b[id]; val a=l[id]; val z=r[id]
            if (old != null && (a == null || z == null) && !(table == "workouts" && id in newLogs)) return@forEach
            output.put(when { a == null -> z; z == null -> a; else -> mergeFields(old,a,z) })
        }
        merged.put(table,output)
    }
    val lp=left.optJSONObject("profile"); val rp=right.optJSONObject("profile")
    merged.put("profile", when {
        before?.optJSONObject("profile") != null && (lp == null || rp == null) -> null
        lp == null -> rp; rp == null -> lp
        else -> mergeFields(before?.optJSONObject("profile"),lp,rp,lp.optLong("atualizadoEm") >= rp.optLong("atualizadoEm"))
    })
    val parsed = BackupManager(context).parseModalityBackup(merged)
    val active = parsed.plans.filter { it.status == PlanEntity.STATUS_ATIVO }
        .maxWithOrNull(compareBy<PlanEntity> { it.acceptedAt }.thenBy { it.criadoEm }.thenBy { it.id })?.id
    val allPlans = parsed.plans.map { if (it.status == PlanEntity.STATUS_ATIVO && it.id != active) it.copy(status=PlanEntity.STATUS_CANCELADO) else it }
    val planIds = allPlans.map { it.id }.toSet()
    val logged = parsed.workoutLogs.map { it.workoutId }.toSet()
    val allWorkouts = parsed.workouts.filter { it.planId == 0L || it.planId in planIds || it.id in logged }
        .map { if (it.planId != 0L && it.planId !in planIds) it.copy(planId=0) else it }
    val workoutIds = allWorkouts.map { it.id }.toSet()
    val allLogs = parsed.workoutLogs.filter { it.workoutId in workoutIds }
    val removedLogs = rows(before,"workoutLogs").filter { b -> allLogs.none { it.id == b.getLong("id") } }.map { it.getLong("workoutId") }.toSet() - allLogs.map { it.workoutId }.toSet()
    val result = parsed.copy(plans=allPlans,workouts=allWorkouts.map {
        val finished = allLogs.filter { log -> log.workoutId == it.id }.maxOfOrNull { log -> log.finalizadoEm }
        when {
            it.id in removedLogs -> it.copy(status=WorkoutEntity.STATUS_PLANEJADO,concluidoEm=null)
            finished != null -> it.copy(status=WorkoutEntity.STATUS_CONCLUIDO,concluidoEm=it.concluidoEm ?: finished)
            else -> it
        }
    }, workoutLogs=allLogs, checkins=parsed.checkins.filter { it.workoutId == null || it.workoutId in workoutIds },
        planAdjustments=parsed.planAdjustments.filter { it.planId in planIds },
        autoAdjustments=parsed.autoAdjustments.filter { it.planId in planIds && it.workoutOrigemId in workoutIds })
    CloudPlanCodec.encode(result)
    return CloudPlanMerge(result,workouts,logs)
}

private fun sameCloudValue(a: Any?, b: Any?): Boolean = when {
    (a == null || a == JSONObject.NULL) && (b == null || b == JSONObject.NULL) -> true
    a is Number && b is Number -> a.toString().toBigDecimal().compareTo(b.toString().toBigDecimal()) == 0
    a is JSONObject && b is JSONObject -> (a.keys().asSequence().toSet()+b.keys().asSequence().toSet()).all { sameCloudValue(a.opt(it),b.opt(it)) }
    a is JSONArray && b is JSONArray -> a.length()==b.length() && (0 until a.length()).all { sameCloudValue(a.opt(it),b.opt(it)) }
    else -> a == b
}

private fun mergeFields(base: JSONObject?, local: JSONObject, cloud: JSONObject, preferLocal: Boolean = true): JSONObject {
    val keys = local.keys().asSequence().toSet()+cloud.keys().asSequence().toSet()+base?.keys()?.asSequence()?.toSet().orEmpty()
    return JSONObject().apply { keys.sorted().forEach { key ->
        val b=base?.opt(key); val l=local.opt(key); val r=cloud.opt(key)
        val value=when {
            sameCloudValue(l,r) -> l
            base != null && sameCloudValue(l,b) -> r
            base != null && sameCloudValue(r,b) -> l
            base == null && (l == null || l == JSONObject.NULL) -> r
            base == null && (r == null || r == JSONObject.NULL) -> l
            l is JSONObject && r is JSONObject -> mergeFields(b as? JSONObject,l,r,preferLocal)
            preferLocal -> l
            else -> r
        }
        if (value != null && value != JSONObject.NULL) put(key,value)
    } }
}

/** An empty published snapshot is a clear-all marker, not a missing backup. */
internal fun baselineBeforeRemoteClear(local: ModalityBackup, clearedAt: Long): ModalityBackup {
    val oldPlans = local.plans.filter { it.criadoEm <= clearedAt }
    val planIds = oldPlans.map { it.id }.toSet()
    val oldLogs = local.workoutLogs.filter { it.finalizadoEm <= clearedAt }
    val oldWorkouts = oldLogs.map { it.workoutId }.toSet()
    return local.copy(plans=oldPlans,workouts=local.workouts.filter { it.planId in planIds || it.id in oldWorkouts },
        workoutLogs=oldLogs,checkins=local.checkins.filter { it.criadoEm <= clearedAt },
        planAdjustments=local.planAdjustments.filter { it.criadoEm <= clearedAt },
        autoAdjustments=local.autoAdjustments.filter { it.criadoEm <= clearedAt },
        profile=local.profile?.takeIf { it.atualizadoEm <= clearedAt })
}
