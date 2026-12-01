package com.elite.sch.app.tracker

import org.junit.Assert.*
import org.junit.Test

class GpsSignalTrackerTest {
    private fun fix(time: Long, accuracy: Float = 5f) = RawFix(-20.0, -54.0, accuracy, time, time)
    @Test fun stationaryFixesKeepSignalWithoutAddingDistance() {
        val signal = GpsSignalTracker()
        val session = GpsSession(0, warmupMillis = 0)
        for (time in 1000L..30000L step 1000) {
            val point = fix(time)
            session.process(point)
            signal.record(point, time)
            assertTrue(signal.hasSignal(time))
        }
        assertEquals(0.0, session.totalDistanceMeters, 0.001)
    }
    @Test fun expiresWithoutUpdatesAndRecovers() {
        val signal = GpsSignalTracker()
        signal.record(fix(1000), 1000)
        assertFalse(signal.hasSignal(17000))
        signal.record(fix(18000), 18000)
        assertTrue(signal.hasSignal(18000))
        signal.record(fix(1000), 18000)
        assertTrue(signal.hasSignal(18000))
        signal.reset()
        assertFalse(signal.hasSignal(18000))
    }
    @Test fun ignoresPoorAndStaleFixes() {
        val signal = GpsSignalTracker()
        signal.record(fix(1000, 100f), 1000)
        signal.record(fix(1000), 20000)
        assertFalse(signal.hasSignal(20000))
    }
}
