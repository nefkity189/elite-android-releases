package com.elite.sch.app

import com.elite.sch.app.generator.*
import com.elite.sch.app.data.local.entities.PlanEntity
import com.elite.sch.app.data.local.entities.WorkoutEntity
import java.time.DayOfWeek.*
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class AnnualTenKPlanTest {
    private val start = LocalDate.of(2026, 12, 7)
    private val days = listOf(MONDAY, WEDNESDAY, FRIDAY)
    private val experienced = TrainingInterview(30, 15, 45, 90, TrainingFocus.SPEED)
    private fun generate(input: TrainingInterview, modality: String = "plano_10k") =
        PersonalizedPlanGenerator.generate(input, modality, start, days)
    private fun rejects(action: () -> Unit) {
        try { action(); fail("Duração inválida deveria ser recusada") } catch (_: IllegalArgumentException) { }
    }

    @Test fun tenKHasLockedMinimumForBaseAndBeginners() {
        rejects { generate(experienced.copy(weeks = 8)) }
        assertEquals(9, generate(experienced.copy(weeks = 9)).totalSemanas)
        rejects { generate(TrainingInterview(weeks = 11)) }
        rejects { generate(experienced.copy(returningFromInjury = true, weeks = 11)) }
        assertEquals(12, generate(TrainingInterview()).totalSemanas)
    }

    @Test fun annualPlanHas52WeeksWithRestAndBoundedLoad() {
        val plan = generate(experienced.copy(weeks = 52))
        assertEquals(156, plan.treinos.size)
        val shorter = generate(experienced.copy(weeks = 16))
        assertTrue(plan.treinos.filter { it.semanaIndex == 10 }.sumOf { it.duracaoTotalMinutos } <
            shorter.treinos.filter { it.semanaIndex == 10 }.sumOf { it.duracaoTotalMinutos })
        assertEquals((1..52).toList(), plan.treinos.map { it.semanaIndex }.distinct())
        assertTrue(plan.treinos.zipWithNext().all { (a, b) -> a.data.plusDays(1).isBefore(b.data) })
        assertTrue(plan.treinos.all { it.duracaoTotalMinutos <= 90 && it.steps.all { step -> step.durationSeconds > 0 } })
        assertTrue(plan.treinos.filter { it.semanaIndex % 4 == 0 && it.semanaIndex != 52 }.all { it.titulo.contains("Recuperação") })
        assertTrue(plan.treinos.filter { it.semanaIndex == 52 }.all { it.titulo.contains("Consolidação") })
        assertTrue(plan.dataFim.isBefore(start.plusYears(1)))
        rejects { generate(experienced.copy(weeks = 53)) }
    }

    @Test fun otherDistancesKeepTheirExistingBounds() {
        for (modality in listOf("plano_2_5k", "plano_5k")) {
            assertEquals(8, generate(experienced.copy(weeks = 8), modality).totalSemanas)
            rejects { generate(experienced.copy(weeks = 17), modality) }
        }
    }

    @Test fun annualPlanCanBeRescheduledWithoutLosingPersonalizedSessions() {
        val generated = generate(experienced.copy(weeks = 52))
        val plan = PlanEntity(id = 1, modalidade = "plano_10k", dataInicio = start.toString(),
            dataFim = generated.dataFim.toString(), totalSemanas = 52, diasPorSemana = 3, etapaInicial = 1)
        val workouts = generated.treinos.mapIndexed { i, w -> WorkoutEntity(id = i + 1L, planId = 1,
            semanaIndex = w.semanaIndex, treinoIndexNaSemana = w.treinoIndexNaSemana, etapaIndex = w.etapaIndex,
            data = w.data.toString(), titulo = w.titulo, resumoEtapa = w.resumoEtapa, passosJson = "steps-$i",
            duracaoMinutos = w.duracaoTotalMinutos, duracaoCorridaMinutos = w.duracaoCorridaMinutos) }
        val result = PlanRegenerator.regenerate(plan, workouts, start, generated.dataFim, days)
        assertEquals(workouts.map { it.passosJson }, result.toCreate.map { it.passosJson })
        assertEquals(52, result.novoTotalSemanas)
        rejects { PlanRegenerator.regenerate(plan, workouts, start, start.plusWeeks(53), days) }
    }
}
