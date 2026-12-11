package com.elite.sch.app

import com.elite.sch.app.data.local.entities.WorkoutLogEntity
import com.elite.sch.app.progression.ModeProgression
import com.elite.sch.app.progression.ProgressRun
import org.junit.Assert.*
import org.junit.Test

class ModeProgressionTest {
    private val now = 1_800_000_000_000L
    private val week = 7L * 24 * 60 * 60 * 1000
    private fun run(meters: Double, continuous: Double? = meters, age: Long = 1000L): ProgressRun {
        val seconds = (meters / 2.5).toLong().coerceAtLeast(1)
        return ProgressRun(WorkoutLogEntity(workoutId = 1, duracaoSegundos = seconds,
            distanciaMetros = meters, ritmoMedioSegundos = null, esforcoPercebido = 3,
            finalizadoEm = now, gpsRecebidas = 100, gpsAceitas = 90,
            sessionStartMillis = now - age - seconds * 1000, sessionEndMillis = now - age), continuous)
    }
    private fun evaluate(vararg runs: ProgressRun) = ModeProgression.evaluate(runs.toList(), now)

    @Test fun tenKRequiresAllThreeConditions() {
        val runs = listOf(run(5000.0)) + (1..5).map { run(3000.0, age = it * 86_400_000L) }
        assertTrue(ModeProgression.evaluate(runs, now).getValue("plano_10k").unlocked)
        assertFalse(ModeProgression.evaluate(runs.dropLast(1), now).getValue("plano_10k").unlocked)
        val noContinuous = runs.map { it.copy(continuousDistanceMeters = null) }
        assertFalse(ModeProgression.evaluate(noContinuous, now).getValue("plano_10k").unlocked)
    }

    @Test fun completedFiveKPlanIsAnAlternativeButDoesNotUnlockLongModes() {
        val result = ModeProgression.evaluate(emptyList(), now, completedFiveKPlan = true)
        assertTrue(result.getValue("plano_10k").unlocked)
        assertFalse(result.getValue("plano_21k").unlocked)
    }

    @Test fun twoPercentToleranceIsNotFivePercent() {
        assertTrue(evaluate(run(9800.0)).getValue("plano_21k").unlocked)
        assertFalse(evaluate(run(9500.0)).getValue("plano_21k").unlocked)
        assertTrue(evaluate(run(20580.0)).getValue("plano_42k").unlocked)
        assertTrue(evaluate(run(41160.0)).getValue("plano_50k").unlocked)
    }

    @Test fun timeWindowsUseSessionEndAndIncludeTheirBoundary() {
        assertTrue(evaluate(run(10000.0, age = 12 * week)).getValue("plano_21k").unlocked)
        assertFalse(evaluate(run(10000.0, age = 12 * week + 1)).getValue("plano_21k").unlocked)
        assertFalse(evaluate(run(21000.0, age = 16 * week + 1)).getValue("plano_42k").unlocked)
        assertFalse(evaluate(run(42000.0, age = 24 * week + 1)).getValue("plano_50k").unlocked)
    }

    @Test fun restoredCopiesAreNotAdditionalRunsOrDistance() {
        val original = run(5000.0)
        val copies = (1..6).map { original.copy(log = original.log.copy(id = it.toLong(), workoutId = it.toLong())) }
        val tenK = ModeProgression.evaluate(copies, now).getValue("plano_10k")
        assertFalse(tenK.unlocked)
        assertEquals(1.0, tenK.requirements[0].current, 0.0)
        assertEquals(5.0, tenK.requirements[1].current, 0.0)
    }

    @Test fun conflictingCopiesNeverIncreaseEvidence() {
        val original = run(10000.0)
        val unknown = original.copy(continuousDistanceMeters = null)
        assertFalse(evaluate(original, unknown).getValue("plano_21k").unlocked)
        val smaller = original.copy(log = original.log.copy(distanciaMetros = 9000.0), continuousDistanceMeters = 9000.0)
        assertFalse(evaluate(original, smaller).getValue("plano_21k").unlocked)
    }

    @Test fun invalidOrUnrecordedEvidenceDoesNotUnlockAnything() {
        val good = run(42000.0)
        val invalid = listOf(
            good.copy(log = good.log.copy(gpsAceitas = 0)),
            good.copy(log = good.log.copy(gpsRecebidas = 1)),
            good.copy(log = good.log.copy(sessionStartMillis = null)),
            good.copy(log = good.log.copy(sessionEndMillis = now + 1)),
            good.copy(log = good.log.copy(duracaoSegundos = 1)),
            good.copy(log = good.log.copy(distanciaMetros = Double.NaN)),
            good.copy(log = good.log.copy(distanciaMetros = Double.POSITIVE_INFINITY)),
            good.copy(log = good.log.copy(distanciaMetros = -1.0)))
        assertTrue(ModeProgression.evaluate(invalid, now).values.none { it.unlocked })
    }

    @Test fun totalDistanceNeverBecomesAnAssumedContinuousRun() {
        assertFalse(evaluate(run(42000.0, continuous = null)).getValue("plano_21k").unlocked)
        assertEquals(1, evaluate(run(42000.0, continuous = null)).getValue("plano_21k").requirements.single().unverifiedRuns)
        assertFalse(evaluate(run(10000.0, continuous = 42000.0)).getValue("plano_50k").unlocked)
    }

    @Test fun existingAndRetainedAccessNeverExpiresAndUnknownModesAreIgnored() {
        val result = ModeProgression.evaluate(emptyList(), now,
            retainedModes = setOf("plano_21k", "plano_ultra", "anything"), existingModes = setOf("plano_10k"))
        assertTrue(result.getValue("plano_10k").retained)
        assertTrue(result.getValue("plano_21k").unlocked)
        assertFalse(result.getValue("plano_50k").unlocked)
        assertEquals(ModeProgression.gatedModes, result.keys)
    }
}
