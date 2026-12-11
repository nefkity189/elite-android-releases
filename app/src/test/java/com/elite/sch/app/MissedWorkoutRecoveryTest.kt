package com.elite.sch.app

import com.elite.sch.app.data.local.entities.*
import com.elite.sch.app.generator.*
import java.time.DayOfWeek.*
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class MissedWorkoutRecoveryTest {
    private val start = LocalDate.of(2026, 12, 7)
    private val today = start.plusWeeks(1)
    private val days = listOf(MONDAY, WEDNESDAY, FRIDAY)
    private val plan = PlanEntity(id = 1, status = PlanEntity.STATUS_ATIVO, acceptedAt = 1,
        dataInicio = start.toString(), dataFim = start.plusWeeks(9).toString(), totalSemanas = 9,
        diasPorSemana = 3, etapaInicial = 1)
    private fun workout(id: Long, date: LocalDate, status: String = WorkoutEntity.STATUS_PLANEJADO) =
        WorkoutEntity(id, 1, 1, id.toInt(), 1, date.toString(), "Sessão $id", "Leve", "steps-$id", 30, 20, status)
    private val workouts = listOf(workout(1, start), workout(2, start.plusDays(2), WorkoutEntity.STATUS_CONCLUIDO),
        workout(3, start.plusDays(4), WorkoutEntity.STATUS_PAUSADO), workout(4, today), workout(5, today.plusDays(2)))

    @Test fun reorganizePreservesIdsStepsAndFinishedOrPausedSessions() {
        val result = MissedWorkoutRecovery.preview(plan, workouts, days, today, RecoveryChoice.REORGANIZE)
        assertEquals(listOf(1L, 4L, 5L), result.updates.map { it.id })
        assertEquals(listOf("steps-1", "steps-4", "steps-5"), result.updates.map { it.passosJson })
        assertTrue(result.updates.all { LocalDate.parse(it.data).dayOfWeek in days && !LocalDate.parse(it.data).isBefore(today) })
        assertEquals(listOf(today, today.plusDays(2), today.plusDays(4)), result.updates.map { LocalDate.parse(it.data) })
        assertEquals(1, result.missedCount)
        assertTrue(result.updates.none { it.id == 2L || it.id == 3L })
    }

    @Test fun skippingOnlyChangesUnfinishedPastWorkouts() {
        val result = MissedWorkoutRecovery.preview(plan, workouts, days, today, RecoveryChoice.SKIP)
        assertEquals(listOf(workouts.first().copy(status = WorkoutEntity.STATUS_PULADO)), result.updates)
        assertEquals(plan, result.updatedPlan)
    }

    @Test fun completedYesterdayPreventsRunningTodayAndRecoveryDoesNotOverloadTheWeek() {
        val input = workouts.map { if (it.id == 2L) it.copy(data = today.minusDays(1).toString()) else it }
        val result = MissedWorkoutRecovery.preview(plan, input, days, today, RecoveryChoice.REORGANIZE)
        assertTrue(result.updates.all { LocalDate.parse(it.data).isAfter(today) })
        val dates = result.updates.map { LocalDate.parse(it.data) } + today.minusDays(1)
        dates.forEach { end -> assertTrue(dates.count { !it.isBefore(end.minusDays(6)) && !it.isAfter(end) } <= 3) }
    }

    @Test fun recoveryCannotOverflowAnnualTenKLimit() {
        val annual = plan.copy(modalidade = "plano_10k", totalSemanas = 52, dataFim = start.plusWeeks(52).minusDays(1).toString())
        val lastMonday = start.plusWeeks(51)
        val input = listOf(workout(1, start), workout(2, lastMonday), workout(3, lastMonday.plusDays(2)), workout(4, lastMonday.plusDays(4)))
        try {
            MissedWorkoutRecovery.preview(annual, input, days, lastMonday, RecoveryChoice.REORGANIZE)
            fail("Não deve ultrapassar o limite anual")
        } catch (_: IllegalArgumentException) { }
    }
}
