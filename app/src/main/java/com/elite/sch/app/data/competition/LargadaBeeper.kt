package com.elite.sch.app.data.competition

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/** 3 bips + vibração, no canal de alarme (toca com a mídia no mudo e vibra no modo silencioso). */
object LargadaBeeper {
    const val BEEP_COUNT = 3
    const val BEEP_MS = 250
    const val GAP_MS = 350
    private const val SAMPLE_RATE = 44_100
    private const val FREQUENCY_HZ = 880.0

    /** Vibra em sincronia com os bips: 250 ms ligado, 350 ms desligado. */
    val VIBRATION_PATTERN = longArrayOf(0L, 250L, 350L, 250L, 350L, 250L)

    private fun alarmAttributes(): AudioAttributes =
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

    suspend fun play(context: Context) {
        val app = context.applicationContext
        val audioManager = app.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        var focus: AudioFocusRequest? = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && audioManager != null) {
            focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(alarmAttributes())
                .build()
            runCatching { audioManager.requestAudioFocus(focus) }
        }
        vibrate(app)
        try {
            val played = playBeepsWithAudioTrack()
            if (!played) playBeepsWithToneGenerator()
        } finally {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && focus != null) {
                runCatching { audioManager?.abandonAudioFocusRequest(focus) }
            }
        }
    }

    /** Um único buffer com os 3 bips e as pausas, para o tempo ficar exato. */
    internal fun buildBeepSamples(): ShortArray {
        val beepSamples = SAMPLE_RATE * BEEP_MS / 1000
        val gapSamples = SAMPLE_RATE * GAP_MS / 1000
        val total = BEEP_COUNT * beepSamples + (BEEP_COUNT - 1) * gapSamples
        val samples = ShortArray(total)
        val fade = SAMPLE_RATE / 100 // 10 ms para evitar estalo
        repeat(BEEP_COUNT) { index ->
            val offset = index * (beepSamples + gapSamples)
            for (i in 0 until beepSamples) {
                val envelope = min(1.0, min(i, beepSamples - i).toDouble() / fade)
                val value = sin(2.0 * PI * FREQUENCY_HZ * i / SAMPLE_RATE) * Short.MAX_VALUE * 0.9 * envelope
                samples[offset + i] = value.toInt().toShort()
            }
        }
        return samples
    }

    private suspend fun playBeepsWithAudioTrack(): Boolean {
        var track: AudioTrack? = null
        return try {
            val samples = buildBeepSamples()
            track = AudioTrack.Builder()
                .setAudioAttributes(alarmAttributes())
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(samples.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(samples, 0, samples.size)
            track.play()
            delay(samples.size * 1000L / SAMPLE_RATE + 150L)
            true
        } catch (e: Exception) {
            Log.w("LargadaBeeper", "AudioTrack indisponível, usando ToneGenerator", e)
            false
        } finally {
            runCatching { track?.stop() }
            runCatching { track?.release() }
        }
    }

    private suspend fun playBeepsWithToneGenerator() {
        val tone = try {
            ToneGenerator(AudioManager.STREAM_ALARM, 100)
        } catch (e: RuntimeException) {
            Log.w("LargadaBeeper", "ToneGenerator indisponível", e)
            return
        }
        try {
            repeat(BEEP_COUNT) { index ->
                tone.startTone(ToneGenerator.TONE_PROP_BEEP, BEEP_MS)
                delay(BEEP_MS.toLong() + if (index < BEEP_COUNT - 1) GAP_MS.toLong() else 0L)
            }
        } finally {
            tone.release()
        }
    }

    @Suppress("DEPRECATION")
    private fun vibrate(context: Context) {
        try {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() != true) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = VibrationEffect.createWaveform(VIBRATION_PATTERN, -1)
                if (Build.VERSION.SDK_INT >= 33) {
                    vibrator.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM))
                } else {
                    vibrator.vibrate(effect, alarmAttributes())
                }
            } else {
                vibrator.vibrate(VIBRATION_PATTERN, -1)
            }
        } catch (e: Exception) {
            Log.w("LargadaBeeper", "Falha ao vibrar", e)
        }
    }
}
