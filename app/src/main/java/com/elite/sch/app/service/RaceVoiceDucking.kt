package com.elite.sch.app.service

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager

internal class RaceVoiceSpeechWindow {
    private var lastSpeech = Long.MIN_VALUE
    fun update(level: Double, now: Long) { if (level >= 0.02) lastSpeech = now }
    fun speaking(now: Long) = lastSpeech != Long.MIN_VALUE && now - lastSpeech in 0..1200
}

internal class RaceVoiceDucking(context: Context) : AutoCloseable {
    private val audio = context.getSystemService(AudioManager::class.java)
    private var focused = false
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
        .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
        .setOnAudioFocusChangeListener { change -> if (change < 0) focused = false }
        .build()

    fun update(speaking: Boolean) {
        if (speaking && !focused) focused = audio.requestAudioFocus(focus) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        if (!speaking && focused) { audio.abandonAudioFocusRequest(focus); focused = false }
    }

    override fun close() { audio.abandonAudioFocusRequest(focus); focused = false }
}
