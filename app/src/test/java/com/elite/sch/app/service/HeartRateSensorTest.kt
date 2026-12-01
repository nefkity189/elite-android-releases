package com.elite.sch.app.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HeartRateSensorTest {
    @Test fun parsesEightAndSixteenBitMeasurements() {
        assertEquals(142, parseHeartRate(byteArrayOf(0, 142.toByte())))
        assertEquals(200, parseHeartRate(byteArrayOf(1, 200.toByte(), 0)))
    }
    @Test fun rejectsMissingContactAndInvalidPackets() {
        assertNull(parseHeartRate(byteArrayOf(4, 100)))
        assertNull(parseHeartRate(byteArrayOf(1, 100)))
        assertNull(parseHeartRate(byteArrayOf(0, 0)))
    }
}
