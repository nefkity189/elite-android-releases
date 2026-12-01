package com.elite.sch.app.service

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** Wire format inspected in the user's HryFine: IssuedUtil, AckPackageConfigUtils and HrUtils. */
internal class HryFineProtocol {
    private var buffered = byteArrayOf()
    private var lastSampleAt = 0L

    fun reset() { buffered = byteArrayOf(); lastSampleAt = 0L }

    fun accept(chunk: ByteArray): List<ByteArray> {
        if (chunk.isEmpty()) return emptyList()
        if (buffered.size + chunk.size > 4096) { buffered = byteArrayOf(); return emptyList() }
        buffered += chunk
        val frames = mutableListOf<ByteArray>()
        while (buffered.size >= 3) {
            val header = buffered[0].toInt() and 255
            if (header != 0xdf && header != 0xfd) { buffered = buffered.drop(1).toByteArray(); continue }
            val length = ((buffered[1].toInt() and 255) shl 8) + (buffered[2].toInt() and 255) + 4
            if (length !in 9..4096) { buffered = buffered.drop(1).toByteArray(); continue }
            if (buffered.size < length) break
            val frame = buffered.copyOfRange(0, length)
            buffered = buffered.copyOfRange(length, buffered.size)
            if ((frame.indices.filter { it != 3 }.sumOf { frame[it].toInt() and 255 } and 255) == (frame[3].toInt() and 255)) frames += frame
        }
        return frames
    }

    fun heartRate(frame: ByteArray, now: Long = System.currentTimeMillis()): Int? {
        // Accept both standard HR frames (DF) and HryFine data frames
        if (frame.size < 13) return null
        val header = frame[0].toInt() and 255
        if (header != 0xdf && header != 0xfd) return null
        // For HryFine data frames: DF 00 11 XX 05 01 04 00 XX XX XX XX XX XX XX XX XX XX
        // frame[4] == 5 (command type), frame[6] == 4 (heart rate data)
        if (frame[4].toInt() != 5 || frame[6].toInt() != 4) return null
        val payloadSize = ((frame[7].toInt() and 255) shl 8) + (frame[8].toInt() and 255)
        if (payloadSize != frame.size - 9 || payloadSize < 4) return null
        val count = frame[12].toInt() and 255
        if (count == 0 || payloadSize != 4 + count * 8) return null
        val first = frame[9].toInt() and 255
        val second = frame[10].toInt() and 255
        val date = runCatching { LocalDate.of(2000 + ((first and 127) shr 1), ((first and 1) shl 3) + (second shr 5), second and 31) }.getOrNull() ?: return null
        var latestAt = lastSampleAt
        var latestBpm: Int? = null
        repeat(count) { index ->
            val start = 13 + index * 8
            val seconds = (0..3).fold(0L) { value, offset -> (value shl 8) + (frame[start + offset].toInt() and 255) }
            val bpm = frame[start + 7].toInt() and 255
            if (seconds < 86400 && bpm in 30..250) {
                val time = LocalDateTime.of(date, java.time.LocalTime.ofSecondOfDay(seconds)).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                if (time > latestAt && now - time in -10_000L..60_000L) { latestAt = time; latestBpm = bpm }
            }
        }
        if (latestBpm != null) lastSampleAt = latestAt
        return latestBpm
    }

    companion object {
        const val SERVICE = "6e400001-b5a3-f393-e0a9-e50e24dcca9f"
        const val NOTIFY = "6e400003-b5a3-f393-e0a9-e50e24dcca9f"
        const val WRITE = "6e400002-b5a3-f393-e0a9-e50e24dcca9f"

        fun startMeasurement(version: Int = 1): ByteArray = checksum(byteArrayOf(0xdf.toByte(), 0, 6, 0, 2, version.toByte(), 13, 0, 1, 1))
        fun startMeasurementFast(): ByteArray = checksum(byteArrayOf(0xdf.toByte(), 0, 6, 0, 2, 1.toByte(), 13, 0, 1, 1))
        fun acknowledge(frame: ByteArray): ByteArray = checksum(byteArrayOf(0xfd.toByte(), 0, 5, 0, frame[4], frame[6], 0, 0, 1))
        private fun checksum(frame: ByteArray): ByteArray {
            frame[3] = (frame.indices.filter { it != 3 }.sumOf { frame[it].toInt() and 255 } and 255).toByte()
            return frame
        }
    }
}
