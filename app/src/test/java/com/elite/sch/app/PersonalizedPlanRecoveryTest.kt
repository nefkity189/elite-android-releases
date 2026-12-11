package com.elite.sch.app

import com.elite.sch.app.data.local.WorkoutStepConverter
import com.elite.sch.app.data.local.entities.WorkoutEntity
import com.elite.sch.app.generator.PersonalizedPlanGenerator
import com.elite.sch.app.generator.PauseApplier
import com.elite.sch.app.generator.TrainingInterview
import com.elite.sch.app.model.StepType
import java.time.DayOfWeek.*
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PersonalizedPlanRecoveryTest {
    @Test fun noAdvanceIsReportedWhenThePersonalizedSessionDoesNotChange() {
        val date = LocalDate.of(2026, 12, 2)
        val workout = WorkoutEntity(planId = 1, semanaIndex = 1, treinoIndexNaSemana = 1, etapaIndex = 1,
            data = date.plusDays(2).toString(), titulo = PersonalizedPlanGenerator.TITLE_PREFIX + "Corrida leve",
            resumoEtapa = "Leve", passosJson = "[]", duracaoMinutos = 30, duracaoCorridaMinutos = 20)
        val feedbacks = listOf(2L, 1L).map { offset ->
            com.elite.sch.app.generator.TrainingFeedback(offset, date.minusDays(offset), 1, 2, 0)
        }
        val result = com.elite.sch.app.generator.AdaptiveEngine.evaluate(feedbacks, listOf(workout), date, deslocamentoAtual = -1)
        assertFalse(result.temMudancas)
    }

    @Test fun reducedPauseKeepsPersonalizedStepsWithoutIncreasingDuration() {
        val date = LocalDate.of(2026, 12, 2)
        val generated = PersonalizedPlanGenerator.generate(TrainingInterview(), "plano_5k", date,
            listOf(MONDAY, WEDNESDAY, FRIDAY)).treinos.first()
        val workout = WorkoutEntity(planId = 1, semanaIndex = 1, treinoIndexNaSemana = 1, etapaIndex = 1,
            data = date.toString(), titulo = generated.titulo, resumoEtapa = generated.resumoEtapa,
            passosJson = WorkoutStepConverter.toJson(generated.steps), duracaoMinutos = generated.duracaoTotalMinutos,
            duracaoCorridaMinutos = generated.duracaoCorridaMinutos)
        val updated = PauseApplier.applyPause(listOf(workout), date, date, "reduzido", date).single()
        val steps = WorkoutStepConverter.fromJson(updated.passosJson)
        assertEquals(generated.steps.size, steps.size)
        assertEquals(generated.steps.first(), steps.first())
        assertEquals(generated.steps.last(), steps.last())
        assertTrue(steps.filter { it.type == StepType.RUN }.sumOf { it.durationSeconds } < generated.steps.filter { it.type == StepType.RUN }.sumOf { it.durationSeconds })
        assertTrue(updated.duracaoMinutos <= workout.duracaoMinutos)
        assertEquals(workout.titulo, updated.titulo)
    }
}
