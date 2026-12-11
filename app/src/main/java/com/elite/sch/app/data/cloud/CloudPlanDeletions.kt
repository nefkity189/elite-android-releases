package com.elite.sch.app.data.cloud

import com.elite.sch.app.backup.ModalityBackup
import com.elite.sch.app.data.local.entities.WorkoutEntity

/** Exclusões prevalecem mesmo quando outro aparelho alterou itens diferentes. */
internal fun applyCloudPlanDeletions(base: ModalityBackup, local: ModalityBackup, cloud: ModalityBackup): ModalityBackup {
    fun <T> removed(before: List<T>, after: List<T>, id: (T) -> Long) = before.map(id).toSet() - after.map(id).toSet()
    val plans = removed(base.plans, local.plans) { it.id }
    val workouts = removed(base.workouts, local.workouts) { it.id }
    val logs = removed(base.workoutLogs, local.workoutLogs) { it.id }
    val remoteWorkouts = cloud.workouts.filterNot { it.id in workouts || (it.planId in plans && it.status != WorkoutEntity.STATUS_CONCLUIDO) }
        .map { if (it.planId in plans) it.copy(planId = 0) else it }
    val ids = remoteWorkouts.map { it.id }.toSet()
    val remainingLogs = cloud.workoutLogs.filterNot { it.id in logs || it.workoutId !in ids }
    val resetWorkouts = base.workoutLogs.filter { it.id in logs }.map { it.workoutId }.toSet() - remainingLogs.map { it.workoutId }.toSet()
    return cloud.copy(
        plans = cloud.plans.filterNot { it.id in plans },
        workouts = remoteWorkouts.map { if (it.id in resetWorkouts) it.copy(status = WorkoutEntity.STATUS_PLANEJADO, concluidoEm = null) else it },
        workoutLogs = remainingLogs,
        checkins = cloud.checkins.filterNot { it.id in removed(base.checkins, local.checkins) { x -> x.id } || (it.workoutId != null && it.workoutId !in ids) },
        planAdjustments = cloud.planAdjustments.filterNot { it.id in removed(base.planAdjustments, local.planAdjustments) { x -> x.id } || it.planId in plans },
        autoAdjustments = cloud.autoAdjustments.filterNot { it.id in removed(base.autoAdjustments, local.autoAdjustments) { x -> x.id } || it.planId in plans }
    )
}
