package com.elite.sch.app.data.competition

import org.junit.Assert.*
import org.junit.Test

class RoomExpiryTest {
    @Test fun exactStartAlarmUsesServerDelayOnMonotonicClock() {
        assertEquals(61_000L,LargadaAlarmScheduler.triggerElapsedMs(1_800_000_120_000,1_800_000_000_000,1000,60_000))
        assertNull(LargadaAlarmScheduler.triggerElapsedMs(1_800_000_060_000,1_800_000_000_000,1000,60_000))
    }
    @Test fun changingThePhonesClockDoesNotExpireARegisteredRoom() {
        val room=ActiveRoom("race","runner",1_000_000,2500,"2,5K","21:00",startsAtServerMs=1_000_000)
        assertFalse(room.expired(1_060_000,9_000_000))
        assertTrue(room.expired(1_300_001,0))
    }
}
