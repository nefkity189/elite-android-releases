package com.elite.sch.app.progression

import android.content.Context
import androidx.room.withTransaction
import com.elite.sch.app.account.AccountLocalData
import com.elite.sch.app.data.cloud.CloudPlanSync
import com.elite.sch.app.data.local.DatabaseProvider
import com.elite.sch.app.data.local.entities.PlanEntity
import com.elite.sch.app.data.local.entities.WorkoutEntity
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal data class AccountProgress(val uid: String, val modes: Map<String, ModeProgress>)

/** Serialized with account switching/cloud restore; only new unlocks are written, never history. */
internal object ProgressHistoryReader {
    suspend fun read(context: Context, uid: String, now: Long): AccountProgress =
        withContext(Dispatchers.IO) {
            CloudPlanSync.mutex.withLock {
                fun checkOwner() = check(FirebaseAuth.getInstance().currentUser?.uid == uid && AccountLocalData.ready(context, uid) &&
                    !context.getSharedPreferences("cloud_plans", Context.MODE_PRIVATE).getBoolean("clearing", false)) {
                    "Aguarde o carregamento da sua conta antes de avaliar o histórico."
                }
                checkOwner()
                val cutoff = context.getSharedPreferences(ModeUnlockStore.PREFERENCES, Context.MODE_PRIVATE).getLong("ignoreBefore", 0)
                val runs = mutableListOf<ProgressRun>()
                val existing = mutableSetOf<String>()
                var completedFiveK = false
                for (mode in DatabaseProvider.allModalities) {
                    val db = DatabaseProvider.getDatabase(mode, context)
                    db.withTransaction {
                        val plans = db.planDao().getAll().filter { it.modalidade == mode && (cutoff == 0L || it.criadoEm > cutoff) }
                        val workouts = db.workoutDao().getAll()
                        if (plans.any { it.status in setOf(PlanEntity.STATUS_ATIVO, PlanEntity.STATUS_CONCLUIDO, PlanEntity.STATUS_CANCELADO) }) existing += mode
                        if (mode == DatabaseProvider.MODALIDADE_5K) completedFiveK = plans.any { plan ->
                            plan.status == PlanEntity.STATUS_CONCLUIDO ||
                                (plan.status != PlanEntity.STATUS_DRAFT && workouts.any { it.planId == plan.id } &&
                                    workouts.filter { it.planId == plan.id }.all { it.status == WorkoutEntity.STATUS_CONCLUIDO })
                        }
                        val logs = db.workoutLogDao().getAll().filter { cutoff == 0L || (it.sessionStartMillis ?: 0) > cutoff }
                        if (mode in ModeProgression.gatedModes && logs.any { it.distanciaMetros.isFinite() && it.distanciaMetros > 0 && it.duracaoSegundos > 0 }) existing += mode
                        runs += logs.map { ProgressRun(it, it.continuousRunMeters) }
                    }
                }
                checkOwner()
                val retained = ModeUnlockStore.read(context)
                val result = ModeProgression.evaluate(runs, now, retained, existing, completedFiveK)
                val unlocked = result.filterValues { it.unlocked }.keys
                if (unlocked != ModeUnlockStore.read(context)) {
                    ModeUnlockStore.replace(context, unlocked)
                    ModeCloudSync.schedule(context, uid)
                }
                checkOwner()
                AccountProgress(uid, result)
            }
        }
}
