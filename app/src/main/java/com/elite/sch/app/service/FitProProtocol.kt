package com.elite.sch.app.service

import java.time.Instant
import java.time.ZoneId

/**
 * Protocolo BLE do relógio FITPRO (Beken / Xiaofengkj).
 *
 * Diferente do HryFine:
 * - UUID com sufixo `...dcca9d` (não `...dcca9f`)
 * - Sem checksum — validação por header 0xCD e tamanho do payload
 * - BPM em 1 byte (posição 8 do payload), sem campo de data/hora
 * - Comando: CMD=21 (Sport), KEY=4 (HeartRateRecive)
 */
internal class FitProProtocol {

    private var buffered = byteArrayOf()
    private var lastBpm = 0

    fun reset() {
        buffered = byteArrayOf()
        lastBpm = 0
    }

    /**
     * Aceita um chunk de notificação BLE e extrai quadros FITPRO válidos.
     * Um quadro FITPRO: [0xCD, 0x00, len, cmd, key, valHi, valLo, payload...]
     * Retorna a lista de quadros completos (cada um com header 0xCD).
     */
    fun accept(chunk: ByteArray): List<ByteArray> {
        if (chunk.isEmpty()) return emptyList()
        if (buffered.size + chunk.size > 4096) {
            buffered = byteArrayOf()
            return emptyList()
        }
        buffered += chunk
        val frames = mutableListOf<ByteArray>()
        while (buffered.size >= 7) {
            val header = buffered[0].toInt() and 0xFF
            if (header != HEADER_DATA) {
                buffered = buffered.drop(1).toByteArray()
                continue
            }
            val version = buffered[1].toInt() and 0xFF
            if (version != 0x00) {
                buffered = buffered.drop(1).toByteArray()
                continue
            }
            val payloadLen = buffered[2].toInt() and 0xFF
            val totalLen = 3 + payloadLen // header(3) + payload
            if (payloadLen < 5 || totalLen > 4096) {
                buffered = buffered.drop(1).toByteArray()
                continue
            }
            if (buffered.size < totalLen) break
            val frame = buffered.copyOfRange(0, totalLen)
            buffered = buffered.copyOfRange(totalLen, buffered.size)
            frames += frame
        }
        return frames
    }

    /**
     * Extrai o BPM de um quadro FITPRO.
     * Quadro: [0xCD, 0x00, len, cmd, key, valHi, valLo, ...]
     * BPM está em frame[8] quando cmd=21 (Sport) e key=4 (HeartRateRecive).
     * Retorna null se não for um quadro de HR válido.
     */
    fun heartRate(frame: ByteArray): Int? {
        if (frame.size < 9) return null
        if ((frame[0].toInt() and 0xFF) != HEADER_DATA) return null
        val cmd = frame[3].toInt() and 0xFF
        val key = frame[4].toInt() and 0xFF
        // CMD=21 (Sport), KEY=4 (HeartRateRecive)
        if (cmd != CMD_SPORT || key != KEY_HEART_RATE) return null
        val bpm = frame[8].toInt() and 0xFF
        if (bpm !in 30..250) return null
        // Monotonicidade: descarta valor idêntico ao último (evita duplo processamento)
        if (bpm == lastBpm) return null
        lastBpm = bpm
        return bpm
    }

    companion object {
        const val SERVICE = "6e400001-b5a3-f393-e0a9-e50e24dcca9d"
        const val NOTIFY = "6e400003-b5a3-f393-e0a9-e50e24dcca9d"
        const val WRITE = "6e400002-b5a3-f393-e0a9-e50e24dcca9d"

        private const val HEADER_DATA = 0xCD
        private const val CMD_SPORT = 21
        private const val KEY_HEART_RATE = 4
    }
}
