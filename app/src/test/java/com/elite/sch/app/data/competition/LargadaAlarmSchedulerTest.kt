package com.elite.sch.app.data.competition

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LargadaAlarmSchedulerTest {
    @Test fun startWallUsesServerOffsetNotPhoneClock() {
        // Celular 5 s adiantado em relação ao servidor: a largada no relógio do celular também adianta 5 s.
        val startWall = LargadaAlarmScheduler.startWallMs(
            startsAtServerMs = 1_300_000L, serverNowMs = 1_000_000L, wallNowMs = 1_005_000L
        )
        assertEquals(1_305_000L, startWall)
    }

    @Test fun startWallFallsBackToPhoneClockWhenServerTimeUnavailable() {
        val startWall = LargadaAlarmScheduler.startWallMs(
            startsAtServerMs = 1_300_000L, serverNowMs = 0L, wallNowMs = 1_000_000L
        )
        assertEquals(1_300_000L, startWall)
    }

    @Test fun alarmFiresSixtySecondsBeforeStart() {
        val trigger = LargadaAlarmScheduler.triggerWallMs(startWallMs = 1_300_000L, wallNowMs = 1_000_000L, leadMs = ALARM_LEAD_MS)
        assertEquals(1_240_000L, trigger)
    }

    @Test fun noAlarmWhenSixtySecondsAlreadyPassed() {
        assertNull(LargadaAlarmScheduler.triggerWallMs(startWallMs = 1_300_000L, wallNowMs = 1_240_001L, leadMs = ALARM_LEAD_MS))
        assertNull(LargadaAlarmScheduler.triggerWallMs(startWallMs = 1_300_000L, wallNowMs = 1_240_000L, leadMs = ALARM_LEAD_MS))
    }

    @Test fun presenceServiceStartsTenMinutesBefore() {
        val trigger = LargadaAlarmScheduler.triggerWallMs(startWallMs = 2_000_000L, wallNowMs = 1_000_000L, leadMs = PRESENCE_SERVICE_LEAD_MS)
        assertEquals(1_400_000L, trigger)
    }

    @Test fun threeBeepsFillExactlyTheVibrationPattern() {
        assertEquals(3, LargadaBeeper.BEEP_COUNT)
        val beepsTotalMs = LargadaBeeper.BEEP_COUNT * LargadaBeeper.BEEP_MS + (LargadaBeeper.BEEP_COUNT - 1) * LargadaBeeper.GAP_MS
        assertEquals(beepsTotalMs.toLong(), LargadaBeeper.VIBRATION_PATTERN.sum())
    }

    @Test fun beepBufferHasThreeBeepsSeparatedBySilence() {
        val samples = LargadaBeeper.buildBeepSamples()
        val beep = 44_100 * LargadaBeeper.BEEP_MS / 1000
        val gap = 44_100 * LargadaBeeper.GAP_MS / 1000
        assertEquals(3 * beep + 2 * gap, samples.size)
        // meio do primeiro bip soa; meio da pausa é silêncio; meio do segundo bip soa de novo
        assertTrue(samples.slice(beep / 2 - 50 until beep / 2 + 50).any { it.toInt() != 0 })
        assertTrue(samples.slice(beep + gap / 2 - 50 until beep + gap / 2 + 50).all { it.toInt() == 0 })
        assertTrue(samples.slice(beep + gap + beep / 2 - 50 until beep + gap + beep / 2 + 50).any { it.toInt() != 0 })
    }

    @Test fun presenceWindowToleratesAtLeastFiveMissedHeartbeats() {
        assertEquals(90_000L, PRESENCE_WINDOW_MS)
        assertTrue(PRESENCE_WINDOW_MS >= 5 * PRESENCE_HEARTBEAT_MS)
    }
}
