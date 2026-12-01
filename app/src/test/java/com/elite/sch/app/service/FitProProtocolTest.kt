package com.elite.sch.app.service

import org.junit.Assert.*
import org.junit.Test

class FitProProtocolTest {

    private fun frame(bpm: Int = 120): ByteArray {
        // [0xCD, 0x00, len(6), cmd(21), key(4), valHi(0), valLo(0), 0, bpm]
        return byteArrayOf(
            0xCD.toByte(), 0x00, 0x06, 21, 4, 0, 0, 0, bpm.toByte()
        )
    }

    @Test
    fun reassemblesAndParsesBpm() {
        val decoder = FitProProtocol()
        val packet = frame(135)
        assertTrue(decoder.accept(packet.copyOfRange(0, 4)).isEmpty())
        val decoded = decoder.accept(packet.copyOfRange(4, packet.size)).single()
        assertEquals(135, decoder.heartRate(decoded))
        // Deduplicação: valor idêntico consecutivo retorna null
        assertNull(decoder.heartRate(decoded))
    }

    @Test
    fun refusesInvalidFramesOrRange() {
        val decoder = FitProProtocol()
        // Header errado
        val badHeader = byteArrayOf(0xAB.toByte(), 0x00, 0x06, 21, 4, 0, 0, 0, 100)
        assertTrue(decoder.accept(badHeader).isEmpty())

        // BPM fora da faixa (< 30)
        val lowBpm = frame(20)
        val frames = decoder.accept(lowBpm)
        assertEquals(1, frames.size)
        assertNull(decoder.heartRate(frames[0]))

        // CMD ou KEY incorretos
        val wrongCmd = byteArrayOf(0xCD.toByte(), 0x00, 0x06, 18, 4, 0, 0, 0, 80)
        val f2 = decoder.accept(wrongCmd)[0]
        assertNull(decoder.heartRate(f2))
    }
}
