package com.elite.sch.app.service

import android.content.Context
import android.content.Intent
import android.media.AudioFormat
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.Executors

/** Requests on-device recognition using the existing WebRTC capture. */
internal class RaceVoiceQapRecognizer(private val context: Context, private val onQap: () -> Unit) : AutoCloseable {
    private val main = Handler(Looper.getMainLooper())
    private val queue = ArrayBlockingQueue<ByteArray>(25)
    private val writer = Executors.newSingleThreadExecutor()
    private var recognizer: SpeechRecognizer? = null
    private var input: ParcelFileDescriptor? = null
    private var output: ParcelFileDescriptor? = null
    @Volatile private var enabled = false
    @Volatile private var generation = 0
    private var lastMatch = 0L

    fun start() {
        if (enabled || Build.VERSION.SDK_INT < 33 || !SpeechRecognizer.isOnDeviceRecognitionAvailable(context)) return
        enabled = true
        val current = ++generation
        val pipe = ParcelFileDescriptor.createPipe()
        input = pipe[0]; output = pipe[1]
        val engine = SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
        recognizer = engine
        engine.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) = Unit
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit
            override fun onError(error: Int) { stop() }
            override fun onResults(results: Bundle?) { match(results) }
            override fun onPartialResults(partialResults: Bundle?) { match(partialResults) }
            override fun onEvent(eventType: Int, params: Bundle?) = Unit
            override fun onSegmentResults(segmentResults: Bundle) { match(segmentResults) }
            override fun onEndOfSegmentedSession() { stop() }
        })
        writer.execute {
            try {
                ParcelFileDescriptor.AutoCloseOutputStream(pipe[1]).use { stream ->
                    while (enabled && generation == current) { val bytes = queue.poll(500, java.util.concurrent.TimeUnit.MILLISECONDS) ?: continue; stream.write(bytes) }
                }
            } catch (_: Exception) { main.post { if (generation == current) stop() } }
        }
        engine.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
            .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE, pipe[0])
            .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_CHANNEL_COUNT, 1)
            .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_ENCODING, AudioFormat.ENCODING_PCM_16BIT)
            .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_SAMPLING_RATE, 16000)
            .putExtra(RecognizerIntent.EXTRA_SEGMENTED_SESSION, RecognizerIntent.EXTRA_AUDIO_SOURCE))
    }

    fun samples(data: ByteArray) { if (enabled) queue.offer(data) }

    private fun match(bundle: Bundle?) {
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - lastMatch >= 3000 && bundle?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.any(::containsQap) == true) {
            lastMatch = now; onQap()
        }
    }

    fun stop() {
        enabled = false
        generation++
        recognizer?.cancel(); recognizer?.destroy(); recognizer = null
        input?.close(); input = null
        output?.close(); output = null
        queue.clear()
    }

    override fun close() { stop(); writer.shutdownNow() }
}
