package com.elite.sch.app.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class DeviceCompassTest {
    @Test fun turnsAcrossNorthUsingShortestDirection() {
        assertEquals(2f, headingDifference(359f, 1f), 0.001f)
        assertEquals(-2f, headingDifference(1f, 359f), 0.001f)
        assertEquals(359f, normalizeHeading(-1f), 0.001f)
    }
    @Test fun labelsPortugueseCardinalDirections() {
        assertEquals("N", cardinalHeading(359f))
        assertEquals("L", cardinalHeading(90f))
        assertEquals("S", cardinalHeading(180f))
        assertEquals("O", cardinalHeading(270f))
    }
}
