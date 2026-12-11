package com.elite.sch.app

import com.elite.sch.app.tracker.GpsSession
import com.elite.sch.app.tracker.RawFix
import org.junit.Assert.assertEquals
import org.junit.Test

class FastRunnerGpsTest {
    @Test fun straightRunsAroundSpeedLimit() {
        // Exact spherical northbound route, matching the production Haversine radius.
        for (pace in listOf(180, 150, 143, 142, 140, 130, 120)) {
            val session = GpsSession(0, warmupMillis = 0)
            val speed = 1000.0 / pace
            for (second in 0..120 step 2) {
                val latitude = Math.toDegrees(speed * second / 6371000.0)
                session.process(RawFix(latitude, 0.0, 3f, second * 1000L, second * 1000L))
            }
            val permitted = speed <= GpsSession.MAX_SPEED_METERS_PER_SECOND
            val expectedDistance = if (permitted) speed * 120 else 0.0
            assertEquals("pace=$pace", expectedDistance, session.totalDistanceMeters, 0.001)
            assertEquals("pace=$pace", if (permitted) 61 else 1, session.diagnostics().accepted)
            assertEquals("pace=$pace", if (permitted) 0 else 60, session.diagnostics().rejectedSpeed)
            println("pace=$pace s/km; real=${speed * 120} m; recorded=${session.totalDistanceMeters} m; speedRejected=${session.diagnostics().rejectedSpeed}")
        }
    }

    @Test fun isolatedJumpAtTwoThirtyPaceIsRejectedAndTrackingRecovers() {
        val session = GpsSession(0, warmupMillis = 0)
        for (second in 0..120 step 2) {
            val meters = (1000.0 / 150) * second + if (second == 60) 100.0 else 0.0
            session.process(RawFix(Math.toDegrees(meters / 6371000.0), 0.0, 3f, second * 1000L, second * 1000L))
        }
        assertEquals(1, session.diagnostics().rejectedSpeed)
        assertEquals(800.0, session.totalDistanceMeters, 0.001)
    }
}
