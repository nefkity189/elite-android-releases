package com.elite.sch.app

import com.elite.sch.app.service.HeartSensorState
import com.elite.sch.app.service.WatchHeartRate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WatchHeartRateTest {
    @Test fun zonesFollowPercentOfMaxHeartRate() {
        assertEquals(1, WatchHeartRate.zoneOf(90, 190))
        assertEquals(1, WatchHeartRate.zoneOf(113, 190))
        assertEquals(2, WatchHeartRate.zoneOf(120, 190))
        assertEquals(3, WatchHeartRate.zoneOf(140, 190))
        assertEquals(4, WatchHeartRate.zoneOf(160, 190))
        assertEquals(5, WatchHeartRate.zoneOf(185, 190))
        assertEquals(5, WatchHeartRate.zoneOf(230, 190))
    }

    @Test fun knownWatchAppsGetFriendlyNames() {
        assertEquals("Garmin Connect", WatchHeartRate.sourceLabel("com.garmin.android.apps.connectmobile"))
        assertEquals("Samsung Health", WatchHeartRate.sourceLabel("com.sec.android.app.shealth"))
        assertNull(WatchHeartRate.sourceLabel("com.desconhecido.app"))
        assertNull(WatchHeartRate.sourceLabel(null))
    }

    @Test fun sensorStateStartsWithoutCompatibleDevices() {
        assertEquals(emptySet<String>(), HeartSensorState().compatible)
    }
}
