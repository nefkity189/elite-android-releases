package com.elite.sch.app.service

import android.content.Context
import androidx.room.withTransaction
import com.elite.sch.app.account.AccountLocalData
import com.elite.sch.app.data.cloud.CloudPlanSync
import com.elite.sch.app.data.local.DatabaseProvider
import com.elite.sch.app.data.local.WorkoutStepConverter
import com.elite.sch.app.data.local.entities.WorkoutEntity
import com.elite.sch.app.data.local.entities.WorkoutLogEntity
import com.elite.sch.app.data.local.entities.RoutePointEntity
import com.elite.sch.app.model.StepType
import com.elite.sch.app.model.WorkoutStep
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

internal object GarminSync {
    data class Planned(val uid: String, val modality: String, val name: String, val date: String, val payload: JSONObject)
    data class CompletionTarget(val key: String, val label: String)
    data class Review(val uid: String, val activities: List<JSONObject>, val targets: List<CompletionTarget>)

    fun payload(key: String, name: String, date: String, steps: List<WorkoutStep>): JSONObject {
        require(steps.size in 1..100) { "O treino precisa ter entre 1 e 100 etapas." }
        LocalDate.parse(date)
        return JSONObject().put("key", key).put("name", name.take(100)).put("date", date)
            .put("minutes", (steps.sumOf { it.durationSeconds } / 60.0).toInt().coerceAtLeast(1))
            .put("steps", JSONArray().apply {
                steps.forEach { step ->
                    val value = if (step.isDistanceBased) step.distanceMeters!! else step.durationSeconds
                    require(value > 0) { "Uma etapa está sem duração ou distância." }
                    put(JSONObject().put("intensity", when (step.type) {
                        StepType.WARMUP -> "WARMUP"
                        StepType.RUN -> "ACTIVE"
                        StepType.WALK -> "RECOVERY"
                        StepType.COOLDOWN -> "COOLDOWN"
                    }).put("durationType", if (step.isDistanceBased) "DISTANCE" else "TIME")
                        .put("durationValue", value).put("durationSeconds", step.durationSeconds)
                        .put("description", step.instruction.take(512)))
                }
            })
    }

    suspend fun planned(context: Context): List<Planned> = withContext(Dispatchers.IO) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: error("Entre na sua conta ELITE.")
        val longModes = com.elite.sch.app.weather.UpgradeFeatures.state.value.longModes
        val access = if (longModes) com.elite.sch.app.progression.ProgressHistoryReader.read(context, uid, System.currentTimeMillis()).modes else emptyMap()
        CloudPlanSync.mutex.withLock {
            check(AccountLocalData.ready(context, uid)) { "Aguarde a troca de conta." }
            val today = LocalDate.now().toString()
            val result = DatabaseProvider.paidModalities.filter { eligibleMode(it, longModes, access.filterValues { a -> a.unlocked }.keys) }.flatMap { modality ->
                val db = DatabaseProvider.getDatabase(modality, context)
                val plan = db.planDao().getActivePlan(modalidade = modality).first()
                if (plan == null || plan.acceptedAt <= 0) emptyList() else
                    db.workoutDao().getWorkoutsForPlanList(plan.id)
                        .filter { it.status == WorkoutEntity.STATUS_PLANEJADO && it.data >= today }
                        .map { w -> Planned(uid, modality, "${DatabaseProvider.title(modality)} · ${w.titulo}", w.data,
                            payload("$modality:${plan.criadoEm}:${w.id}", w.titulo, w.data, WorkoutStepConverter.fromJson(w.passosJson))) }
            }
            check(FirebaseAuth.getInstance().currentUser?.uid == uid) { "A conta ELITE foi alterada." }
            result.sortedBy { it.date }
        }
    }

    suspend fun automaticPlanned(context: Context): List<Planned> = withContext(Dispatchers.IO) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: error("Entre na sua conta ELITE.")
        CloudPlanSync.mutex.withLock {
            check(AccountLocalData.ready(context, uid)) { "Aguarde a troca de conta." }
            val today = LocalDate.now().toString()
            val result = DatabaseProvider.allModalities.flatMap { modality ->
                val db = DatabaseProvider.getDatabase(modality, context)
                val plan = db.planDao().getActivePlan(modalidade = modality).first()
                if (plan == null || plan.acceptedAt <= 0) emptyList() else
                    db.workoutDao().getWorkoutsForPlanList(plan.id)
                        .filter { it.status == WorkoutEntity.STATUS_PLANEJADO && it.data >= today }
                        .map { w -> Planned(uid, modality, "${DatabaseProvider.title(modality)} · ${w.titulo}", w.data,
                            payload("$modality:${plan.criadoEm}:${w.id}", w.titulo, w.data, WorkoutStepConverter.fromJson(w.passosJson))) }
            }
            check(FirebaseAuth.getInstance().currentUser?.uid == uid) { "A conta ELITE foi alterada." }
            result.sortedBy { it.date }
        }
    }

    internal fun eligibleMode(mode: String, longModes: Boolean, unlocked: Set<String>): Boolean =
        mode in DatabaseProvider.paidModalities &&
            (mode !in DatabaseProvider.longModalities || longModes) &&
            (!longModes || mode !in com.elite.sch.app.progression.ModeProgression.gatedModes || mode in unlocked)

    suspend fun importRuns(context: Context, progress: (Int) -> Unit): Int {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: error("Entre na sua conta ELITE.")
        var cursor: String? = null
        var count = 0
        do {
            val page = GarminConnect.call("ListActivities", JSONObject().apply { cursor?.let { put("cursor", it) } }, uid)
            val activities = page.getJSONArray("activities")
            for (i in 0 until activities.length()) {
                val item = activities.getJSONObject(i)
                if (!isRun(item.getString("type")) || item.optBoolean("isParent")) continue
                val route = GarminConnect.call("Route", JSONObject().put("id", item.getString("id")), uid).getJSONArray("points")
                withContext(Dispatchers.IO) {
                    CloudPlanSync.mutex.withLock {
                        check(FirebaseAuth.getInstance().currentUser?.uid == uid && AccountLocalData.ready(context, uid)) { "A conta ELITE foi alterada." }
                        if (!applyLinked(context, item, route)) ImportedRunStore.importRun(context, item, route, "garmin", null)
                    }
                }
                progress(++count)
            }
            cursor = page.optString("nextCursor").takeUnless { it.isBlank() || it == "null" }
        } while (cursor != null)
        return count
    }

    fun isRun(type: String) = type in setOf("RUNNING", "TRAIL_RUNNING", "TREADMILL_RUNNING", "INDOOR_RUNNING", "TRACK_RUNNING", "STREET_RUNNING", "ULTRA_RUN", "VIRTUAL_RUN")

    suspend fun review(context: Context): Review {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: error("Entre na sua conta ELITE.")
        val exported = GarminConnect.call("ListExports", expectedUid = uid).getJSONArray("workouts")
        val targets = withContext(Dispatchers.IO) { CloudPlanSync.mutex.withLock {
            check(FirebaseAuth.getInstance().currentUser?.uid == uid && AccountLocalData.ready(context, uid))
            (0 until exported.length()).mapNotNull { i ->
                val key = exported.getJSONObject(i).getString("key")
                val parts = key.split(':')
                if (parts.size != 3 || parts[0] !in DatabaseProvider.paidModalities) return@mapNotNull null
                val db = DatabaseProvider.getDatabase(parts[0], context)
                val w = parts[2].toLongOrNull()?.let { db.workoutDao().getWorkoutById(it) } ?: return@mapNotNull null
                val p = db.planDao().getPlanById(w.planId) ?: return@mapNotNull null
                if (p.criadoEm.toString() != parts[1] || p.acceptedAt <= 0 || p.status != "ativo" || w.status != WorkoutEntity.STATUS_PLANEJADO) return@mapNotNull null
                CompletionTarget(key, "${DatabaseProvider.title(parts[0])} · ${w.data} · ${w.titulo}")
            }
        } }
        val activities = mutableListOf<JSONObject>()
        var cursor: String? = null
        do {
            val page = GarminConnect.call("ListActivities", JSONObject().apply { cursor?.let { put("cursor", it) } }, uid)
            val list = page.getJSONArray("activities")
            for (i in 0 until list.length()) list.getJSONObject(i).let {
                if (isRun(it.getString("type")) && !it.optBoolean("isParent") && it.optString("matchedWorkoutKey").isBlank()) activities += it
            }
            cursor = page.optString("nextCursor").takeUnless { it.isBlank() || it == "null" }
        } while (cursor != null)
        return Review(uid, activities, targets)
    }

    suspend fun confirmCompletion(context: Context, review: Review, activity: JSONObject, target: CompletionTarget) {
        GarminConnect.call("LinkActivity", JSONObject().put("id", activity.getString("id")).put("key", target.key), review.uid)
        val points = GarminConnect.call("Route", JSONObject().put("id", activity.getString("id")), review.uid).getJSONArray("points")
        withContext(Dispatchers.IO) { CloudPlanSync.mutex.withLock {
            check(FirebaseAuth.getInstance().currentUser?.uid == review.uid && AccountLocalData.ready(context, review.uid))
            check(applyLinked(context, JSONObject(activity.toString()).put("matchedWorkoutKey", target.key), points)) {
                "O plano mudou. O vínculo foi salvo; importe novamente após restaurar o plano correto."
            }
        } }
    }

    internal suspend fun applyLinked(context: Context, item: JSONObject, points: JSONArray): Boolean {
        val parts = item.optString("matchedWorkoutKey").split(':')
        if (parts.size != 3 || parts[0] !in DatabaseProvider.paidModalities) return false
        val workoutId = parts[2].toLongOrNull() ?: return false
        val db = DatabaseProvider.getDatabase(parts[0], context)
        val source = "garmin:${item.getString("id")}"
        val applied = db.withTransaction {
            val w = db.workoutDao().getWorkoutById(workoutId) ?: return@withTransaction false
            val plan = db.planDao().getPlanById(w.planId) ?: return@withTransaction false
            if (plan.criadoEm.toString() != parts[1] || plan.acceptedAt <= 0 || plan.status !in setOf("ativo", "concluido")) return@withTransaction false
            val old = db.workoutLogDao().getLogForWorkout(workoutId).first()
            if (old != null && old.anotacoes?.contains(source) != true) return@withTransaction false
            val start = item.getLong("startTimeSeconds") * 1000
            val duration = item.getLong("durationSeconds")
            val end = start + duration * 1000
            val distance = item.optDouble("distanceMeters", 0.0).takeIf { it.isFinite() && it >= 0 } ?: 0.0
            db.workoutLogDao().insertLog(WorkoutLogEntity(id = old?.id ?: 0, workoutId = workoutId,
                duracaoSegundos = duration, distanciaMetros = distance,
                ritmoMedioSegundos = if (distance >= 100) duration * 1000.0 / distance else null,
                esforcoPercebido = old?.esforcoPercebido ?: 0, finalizadoEm = end,
                anotacoes = old?.anotacoes ?: "Garmin · ${item.getString("name")}\n$source",
                sessionStartMillis = start, sessionEndMillis = end))
            db.workoutDao().updateWorkoutStatus(workoutId, WorkoutEntity.STATUS_CONCLUIDO, end)
            if (points.length() > 0) {
                val route = ImportedRunStore.points(workoutId, points)
                db.routePointDao().deletePointsForWorkout(workoutId); db.routePointDao().insertPoints(route)
            }
            true
        }
        if (applied) {
            val free = DatabaseProvider.getDatabase("livre", context)
            free.withTransaction {
                free.workoutDao().getImportedWorkout(source)?.let { copy ->
                    free.routePointDao().deletePointsForWorkout(copy.id)
                    free.workoutLogDao().deleteByWorkoutIds(listOf(copy.id))
                    free.workoutDao().deleteWorkouts(listOf(copy))
                }
            }
        }
        return applied
    }

}
