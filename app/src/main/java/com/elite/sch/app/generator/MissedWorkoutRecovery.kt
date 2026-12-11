package com.elite.sch.app.generator

import com.elite.sch.app.data.local.entities.PlanEntity
import com.elite.sch.app.data.local.entities.WorkoutEntity
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class RecoveryChoice { REORGANIZE, SKIP }

data class MissedRecoveryPreview(
    val originalPlan: PlanEntity,
    val originalWorkouts: List<WorkoutEntity>,
    val today: LocalDate,
    val choice: RecoveryChoice,
    val missedCount: Int,
    val updates: List<WorkoutEntity>,
    val updatedPlan: PlanEntity
)

object MissedWorkoutRecovery {
    fun preview(plan: PlanEntity, workouts: List<WorkoutEntity>, days: List<DayOfWeek>, today: LocalDate,
        choice: RecoveryChoice): MissedRecoveryPreview {
        require(plan.modalidade != "livre" && plan.status == PlanEntity.STATUS_ATIVO && plan.acceptedAt > 0) { "Abra um plano de treino ativo." }
        require(workouts.all { it.planId == plan.id } && workouts.map { it.id }.distinct().size == workouts.size) { "O plano mudou. Reabra a prévia." }
        val missed = workouts.filter { it.status == WorkoutEntity.STATUS_PLANEJADO && LocalDate.parse(it.data).isBefore(today) }
        require(missed.isNotEmpty()) { "Não há treinos pendentes para reorganizar." }
        if (choice == RecoveryChoice.SKIP) return MissedRecoveryPreview(plan, workouts, today, choice, missed.size,
            missed.map { it.copy(status = WorkoutEntity.STATUS_PULADO) }, plan)
        val selectedDays = days.distinct()
        require(selectedDays.size == plan.diasPorSemana && selectedDays.size in 2..3 && selectedDays.none { it.plus(1) in selectedDays }) {
            "Confira os dias do plano: mantenha um dia de descanso entre as corridas."
        }
        val pending = workouts.filter { it.status == WorkoutEntity.STATUS_PLANEJADO }.sortedWith(compareBy({ it.data }, { it.treinoIndexNaSemana }, { it.id }))
        val preserved = workouts.filter { it.status != WorkoutEntity.STATUS_PLANEJADO }
        val occupied = preserved.map { LocalDate.parse(it.data) }
        val runningDates = preserved.filter { it.status == WorkoutEntity.STATUS_CONCLUIDO }.map { LocalDate.parse(it.data) }.toMutableList()
        val limit = PlanRegenerator.maximumEndDate(plan, today)
        val weekCounts = preserved.groupingBy { it.semanaIndex }.eachCount().toMutableMap()
        var candidate = today
        val updates = pending.map { workout ->
            while (!candidate.isAfter(limit) && (candidate.dayOfWeek !in selectedDays ||
                occupied.any { kotlin.math.abs(ChronoUnit.DAYS.between(it, candidate)) < 2 } ||
                runningDates.any { kotlin.math.abs(ChronoUnit.DAYS.between(it, candidate)) < 2 } ||
                runningDates.count { !it.isBefore(candidate.minusDays(6)) && !it.isAfter(candidate) } >= plan.diasPorSemana)) {
                candidate = candidate.plusDays(1)
            }
            require(!candidate.isAfter(limit)) { "Recuperar todos os treinos ultrapassaria o limite do ciclo. Você pode pular os pendentes ou criar um novo plano." }
            val date = candidate
            runningDates += date
            val week = (ChronoUnit.DAYS.between(LocalDate.parse(plan.dataInicio), date) / 7).toInt() + 1
            val index = (weekCounts[week] ?: 0) + 1
            weekCounts[week] = index
            candidate = candidate.plusDays(2)
            workout.copy(data = date.toString(), semanaIndex = week, treinoIndexNaSemana = index)
        }
        val end = maxOf(LocalDate.parse(plan.dataFim), updates.maxOf { LocalDate.parse(it.data) })
        val totalWeeks = maxOf(plan.totalSemanas, (ChronoUnit.DAYS.between(LocalDate.parse(plan.dataInicio), end) / 7).toInt() + 1)
        return MissedRecoveryPreview(plan, workouts, today, choice, missed.size, updates,
            plan.copy(dataFim = end.toString(), totalSemanas = totalWeeks))
    }
}
