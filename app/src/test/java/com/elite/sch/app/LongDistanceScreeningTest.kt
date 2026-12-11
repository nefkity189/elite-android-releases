package com.elite.sch.app

import com.elite.sch.app.generator.LongDistancePlanGenerator
import com.elite.sch.app.generator.TrainingInterview
import java.time.DayOfWeek.*
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class LongDistanceScreeningTest {
    private val days = listOf(TUESDAY, THURSDAY, SATURDAY, SUNDAY)
    private val input = TrainingInterview(continuousMinutes = 30, weeklyKm = 20,
        longestMinutes = 60, sessionMinutes = 80, weeks = 20, longDay = SUNDAY,
        healthScreeningCompleted = true)

    @Test fun missingAnswerIsRejectedForEveryLongMode() {
        for (mode in listOf("plano_21k", "plano_42k", "plano_50k")) {
            val failure = runCatching { generate(input.copy(healthScreeningCompleted = false), mode) }.exceptionOrNull()
            assertTrue(failure is IllegalArgumentException)
            assertTrue(failure!!.message!!.contains("etapa de saúde"))
        }
    }

    @Test fun explicitAnswerNeverOverridesSymptoms() {
        val failure = runCatching { generate(input.copy(symptomsOrRestriction = true)) }.exceptionOrNull()
        assertTrue(failure is IllegalArgumentException)
        assertTrue(failure!!.message!!.contains("sintomas"))
    }

    @Test fun confirmationDoesNotOverrideRestRequirement() {
        assertThrows(IllegalArgumentException::class.java) {
            LongDistancePlanGenerator.generate(input.copy(longDay = SATURDAY), "plano_42k", LocalDate.of(2026, 12, 7), days)
        }
    }

    @Test fun answeredInterviewStillGeneratesPreparationWithoutChangingDays() {
        val plan = generate(input)
        assertEquals(80, plan.treinos.size)
        assertTrue(plan.treinos.all { it.data.dayOfWeek in days })
    }

    private fun generate(value: TrainingInterview, mode: String = "plano_42k") =
        LongDistancePlanGenerator.generate(value, mode, LocalDate.of(2026, 12, 7), days)
}
