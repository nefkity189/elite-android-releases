package com.elite.sch.app.weather

import org.junit.Assert.*
import org.junit.Test

class WeatherAnnouncementTest {
    @Test fun dewPointAccountsForMoistureAndZeroHumidity() {
        assertEquals(21.9, WeatherReading(1, 26.7, 75.0, 1.0).dewPointC!!, 0.3)
        assertEquals(25.0, WeatherReading(1, 25.0, 100.0, 1.0).dewPointC!!, 0.01)
        assertNull(WeatherReading(1, 25.0, 0.0, 1.0).dewPointC)
        val humid = WeatherReading(1, 26.0, 85.0, 12.0)
        assertEquals("Ar úmido", WeatherAssessor.assess(humid).label)
    }
    @Test fun suggestedReductionIsConsistentAtTemperatureBoundaries() {
        assertEquals(10, weatherRunReductionPercent(31.9))
        assertEquals(15, weatherRunReductionPercent(32.0))
        assertEquals(15, weatherRunReductionPercent(33.9))
        assertEquals(25, weatherRunReductionPercent(34.0))
    }
    @Test fun hydrationReminderRequiresHotConditionsAndTwentyMinutes() {
        val reading = WeatherReading(1, 30.0, 70.0, 1.0)
        val heat = WeatherAssessor.assess(reading)
        val cold = WeatherReading(1, 2.0, 80.0, 2.0)
        assertFalse(hydrationReminderDue(heat, reading, 1199, 0))
        assertTrue(hydrationReminderDue(heat, reading, 1200, 0))
        assertFalse(hydrationReminderDue(heat, reading, 2399, 1200))
        assertTrue(hydrationReminderDue(heat, reading, 2400, 1200))
        assertFalse(hydrationReminderDue(WeatherAssessor.assess(cold), cold, 2400, 0))
        assertFalse(hydrationReminderDue(heat.copy(thunder = true), reading, 2400, 0))
        assertTrue(weatherRunAdvice(heat, reading).contains("hidratação"))
    }
    @Test fun hotHumidConditionsWarnEvenIfWindLowersApparentTemperature() {
        val reading = WeatherReading(1, 27.0, 80.0, 10.0)
        val assessment = WeatherAssessor.assess(reading)
        assertEquals(WeatherLevel.HIGH, assessment.level)
        assertEquals("Calor e umidade altos", assessment.label)
        assertTrue(weatherRunAdvice(assessment, reading).contains("umidade"))
    }
    @Test fun checkpointPreventsRepeatsAfterPauseOrProcessRestartButAllowsAHigherLevel() {
        val caution = WeatherAssessment(WeatherLevel.CAUTION, "Atenção", "Reduza")
        val high = WeatherAssessment(WeatherLevel.HIGH, "Calor forte", "Adie")
        val first = WeatherAlertGate()
        assertFalse(first.shouldAnnounce(caution, 19))
        assertTrue(first.shouldAnnounce(caution, 20))
        val restored = WeatherAlertGate(first.highest, first.thunderAnnounced, first.lastAt)
        assertFalse(restored.shouldAnnounce(caution, 620))
        assertFalse(restored.shouldAnnounce(high, 619))
        assertTrue(restored.shouldAnnounce(high, 620))
        assertFalse(restored.shouldAnnounce(caution, 1220))
    }

    @Test fun thunderAdviceDoesNotSuggestThatSlowingDownMakesItSafe() {
        val reading = WeatherReading(1, 28.0, 90.0, 2.0, symbol = "thunder")
        val text = weatherRunAdvice(WeatherAssessor.assess(reading), reading)
        assertTrue(text.contains("local fechado"))
        assertFalse(text.contains("Reduza o esforço"))
    }
}
