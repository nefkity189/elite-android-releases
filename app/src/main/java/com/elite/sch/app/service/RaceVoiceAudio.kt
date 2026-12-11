package com.elite.sch.app.service

import android.content.Context
import org.webrtc.AudioSource
import org.webrtc.AudioTrack
import org.webrtc.MediaConstraints
import org.webrtc.PeerConnectionFactory
import org.webrtc.audio.JavaAudioDeviceModule

/** Audio resources are owned by the channel; joining never enables the microphone. */
internal class RaceVoiceAudio(context: Context, onSamples: (ByteArray) -> Unit = {}) : AutoCloseable {
    val factory: PeerConnectionFactory
    private val source: AudioSource
    val track: AudioTrack

    init {
        PeerConnectionFactory.initialize(PeerConnectionFactory.InitializationOptions.builder(context.applicationContext).createInitializationOptions())
        val device = JavaAudioDeviceModule.builder(context.applicationContext)
            .setInputSampleRate(16000).setUseStereoInput(false)
            .setSamplesReadyCallback { samples -> onSamples(samples.data) }
            .createAudioDeviceModule()
        factory = PeerConnectionFactory.builder().setAudioDeviceModule(device).createPeerConnectionFactory()
        device.release()
        val constraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("googEchoCancellation", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("googNoiseSuppression", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("googAutoGainControl", "true"))
        }
        source = factory.createAudioSource(constraints)
        track = factory.createAudioTrack("elite-race-voice", source).apply { setEnabled(false) }
    }

    fun microphone(enabled: Boolean) { track.setEnabled(enabled) }

    override fun close() {
        track.setEnabled(false)
        track.dispose()
        source.dispose()
        factory.dispose()
    }
}
