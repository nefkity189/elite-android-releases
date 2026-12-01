package com.elite.sch.app.service

import org.junit.Assert.*
import org.junit.Test
import java.time.ZonedDateTime

class HryFineProtocolTest {
    private val time = ZonedDateTime.now().withNano(0)
    private fun frame(bpm: Int = 142): ByteArray {
        val date = time.toLocalDate()
        val seconds = time.toLocalTime().toSecondOfDay()
        val data = byteArrayOf(0xdf.toByte(), 0, 17, 0, 5, 1, 4, 0, 12,
            (((date.year - 2000) shl 1) or (date.monthValue shr 3)).toByte(),
            (((date.monthValue and 7) shl 5) or date.dayOfMonth).toByte(), 0, 1,
            (seconds shr 24).toByte(), (seconds shr 16).toByte(), (seconds shr 8).toByte(), seconds.toByte(), 1, 0, 0, bpm.toByte())
        data[3] = data.sumOf { it.toInt() and 255 }.toByte()
        return data
    }

    @Test fun reassemblesNotificationsAndReadsFreshMeasurementOnce() {
        val decoder = HryFineProtocol()
        val packet = frame()
        assertTrue(decoder.accept(packet.copyOfRange(0, 7)).isEmpty())
        val decoded = decoder.accept(packet.copyOfRange(7, packet.size)).single()
        assertEquals(142, decoder.heartRate(decoded, time.toInstant().toEpochMilli()))
        assertNull(decoder.heartRate(decoded, time.toInstant().toEpochMilli()))
    }

    @Test fun refusesCorruptionHistoryAndOtherData() {
        val decoder = HryFineProtocol()
        val packet = frame()
        packet[20] = 100
        assertTrue(decoder.accept(packet).isEmpty())
        assertNull(decoder.heartRate(frame(), time.plusMinutes(2).toInstant().toEpochMilli()))
        assertNull(decoder.heartRate(frame().also { it[6] = 14 }, time.toInstant().toEpochMilli()))
        assertNull(decoder.heartRate(frame(0), time.toInstant().toEpochMilli()))
        assertNull(decoder.heartRate(frame().copyOf(15), time.toInstant().toEpochMilli()))
    }

    @Test fun commandAndAcknowledgementMatchInspectedWireFormat() {
        assertArrayEquals(byteArrayOf(0xdf.toByte(), 0, 6, 0xf7.toByte(), 2, 1, 13, 0, 1, 1), HryFineProtocol.startMeasurement())
        val ack = HryFineProtocol.acknowledge(frame())
        assertEquals(0xfd.toByte(), ack[0])
        assertEquals(5.toByte(), ack[4])
        assertEquals(4.toByte(), ack[5])
    }
}
