package com.elite.sch.app.ui.components

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SwipeToDeleteRowTest {
    @Test fun thresholdAcceptsEitherDirectionOnlyAfterFortyPercent() {
        assertFalse(shouldDeleteHistoryDrag(39f, 100))
        assertFalse(shouldDeleteHistoryDrag(-39f, 100))
        assertTrue(shouldDeleteHistoryDrag(40f, 100))
        assertTrue(shouldDeleteHistoryDrag(-40f, 100))
        assertFalse(shouldDeleteHistoryDrag(40f, 0))
    }
}
