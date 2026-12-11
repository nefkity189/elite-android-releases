package com.elite.sch.app.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RaceVoiceFloorTest {
    @Test fun priorityInterruptsAndReturnsToWaitingSpeakers() {
        val floor = RaceVoiceFloor()
        floor.start("a"); floor.start("b"); floor.start("c")
        assertEquals("a", floor.holder)
        floor.priority("c")
        assertEquals("c", floor.holder)
        floor.stop("c")
        assertEquals("a", floor.holder)
        floor.stop("a")
        assertEquals("b", floor.holder)
        floor.stop("b")
        assertNull(floor.holder)
    }

    @Test fun silentOrDisconnectedSpeakersCannotTakeTheFloor() {
        val floor = RaceVoiceFloor()
        floor.start("a"); floor.start("b"); floor.stop("b")
        floor.priority("b")
        assertEquals("a", floor.holder)
        floor.stop("a")
        assertNull(floor.holder)
    }
}
