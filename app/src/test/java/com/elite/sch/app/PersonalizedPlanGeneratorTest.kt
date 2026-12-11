package com.elite.sch.app

import com.elite.sch.app.generator.*
import com.elite.sch.app.model.StepType
import java.time.DayOfWeek.*
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class PersonalizedPlanGeneratorTest {
    private val start = LocalDate.of(2026, 12, 2)
    private val days = listOf(MONDAY, WEDNESDAY, FRIDAY)
    private fun plan(input: TrainingInterview = TrainingInterview(), modality: String = "plano_5k") =
        PersonalizedPlanGenerator.generate(input, modality, start, days)

    @Test fun allDistancesHaveRealStepsAndRespectScheduleAndTime() {
        for (modality in listOf("plano_2_5k", "plano_5k", "plano_10k")) {
            val result = plan(modality = modality)
            assertEquals(36, result.treinos.size)
            assertEquals(modality, result.modalidade)
            assertTrue(result.treinos.all { it.data.dayOfWeek in days && !it.data.isBefore(start) })
            assertTrue(result.treinos.all { it.steps.first().type == StepType.WARMUP && it.steps.last().type == StepType.COOLDOWN })
            assertTrue(result.treinos.all { it.steps.all { step -> step.durationSeconds > 0 } && it.duracaoTotalMinutos <= 40 })
            assertTrue(result.treinos.zipWithNext().all { (a, b) -> a.data.plusDays(1).isBefore(b.data) })
        }
    }

    @Test fun baselineAndGoalActuallyChangeWorkouts() {
        val experienced = TrainingInterview(30, 15, 45, 90, TrainingFocus.SPEED)
        assertNotEquals(plan().treinos.map { it.steps }, plan(experienced).treinos.map { it.steps })
        assertNotEquals(plan(experienced, "plano_2_5k").treinos.map { it.steps }, plan(experienced, "plano_10k").treinos.map { it.steps })
        assertNotEquals(plan(experienced).treinos.map { it.steps }, plan(experienced.copy(focus = TrainingFocus.CONSISTENCY)).treinos.map { it.steps })
        assertTrue(plan(experienced).treinos.any { it.titulo.contains("ritmo") })
        assertFalse(plan(experienced.copy(returningFromInjury = true)).treinos.any { it.titulo.contains("ritmo") })
    }

    @Test fun everyLoadAnswerChangesPlanAndNoIntensityForBeginners() {
        val original = TrainingInterview()
        for (changed in listOf(original.copy(continuousMinutes = 10), original.copy(longestMinutes = 30),
            original.copy(sessionMinutes = 20), original.copy(weeks = 16), original.copy(returningFromInjury = true),
            original.copy(hillyTerrain = true), original.copy(longDay = MONDAY))) {
            assertNotEquals(plan(original).treinos, plan(changed).treinos)
        }
        assertFalse(plan(original.copy(focus = TrainingFocus.SPEED)).treinos.any { it.titulo.contains("ritmo") })
    }

    @Test fun invalidHealthAndScheduleAreRejectedBeforeGenerating() {
        for (action in listOf<() -> Unit>(
            { plan(TrainingInterview(symptomsOrRestriction = true)) },
            { PersonalizedPlanGenerator.generate(TrainingInterview(), "plano_5k", start, listOf(SUNDAY, MONDAY)) },
            { plan(TrainingInterview(longDay = TUESDAY)) },
            { plan(TrainingInterview(sessionMinutes = 5)) }
        )) {
            try { action(); fail("Expected invalid interview to be rejected") } catch (_: IllegalArgumentException) { }
        }
    }

    @Test fun changingCalendarPreservesPersonalizedStepsAndCompletedWorkouts() {
        val generated = plan()
        val entity = com.elite.sch.app.data.local.entities.PlanEntity(id = 1,
            dataInicio = generated.dataInicio.toString(), dataFim = generated.dataFim.toString(),
            totalSemanas = 12, diasPorSemana = 3, etapaInicial = 1)
        val workouts = generated.treinos.mapIndexed { index, w ->
            com.elite.sch.app.data.local.entities.WorkoutEntity(id = index + 1L, planId = 1,
                semanaIndex = w.semanaIndex, treinoIndexNaSemana = w.treinoIndexNaSemana,
                etapaIndex = w.etapaIndex, data = w.data.toString(), titulo = w.titulo,
                resumoEtapa = w.resumoEtapa, passosJson = "steps-$index", duracaoMinutos = w.duracaoTotalMinutos,
                duracaoCorridaMinutos = w.duracaoCorridaMinutos,
                status = if (index == 0) "concluido" else "planejado")
        }
        val result = PlanRegenerator.regenerate(entity, workouts, start, start.plusWeeks(15), days)
        assertFalse(result.toDelete.any { it.id == 1L })
        assertEquals(workouts.drop(1).map { it.passosJson }, result.toCreate.map { it.passosJson })
        assertTrue(result.toCreate.all { it.titulo.startsWith(PersonalizedPlanGenerator.TITLE_PREFIX) })
        assertTrue(result.toCreate.zipWithNext().all { (a, b) -> LocalDate.parse(a.data).plusDays(1).isBefore(LocalDate.parse(b.data)) })
    }
}
