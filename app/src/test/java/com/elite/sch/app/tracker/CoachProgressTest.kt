package com.elite.sch.app.tracker

import org.junit.Assert.*
import org.junit.Test

class CoachProgressTest {
    @Test fun speaksOnlyWhenCrossingTheTwoMarks() {
        assertNotNull(coachProgressCue(299, 300, 600))
        assertNull(coachProgressCue(300, 301, 600))
        assertNotNull(coachProgressCue(539, 540, 600))
        assertNull(coachProgressCue(540, 541, 600))
        assertNull(coachProgressCue(0, 600, 0))
    }
}
