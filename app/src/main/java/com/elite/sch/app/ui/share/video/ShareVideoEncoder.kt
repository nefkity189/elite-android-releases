package com.elite.sch.app.ui.share.video

import android.graphics.Bitmap
import android.graphics.Canvas
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLExt
import android.opengl.EGLSurface
import android.opengl.GLES20
import android.opengl.GLUtils
import android.view.Surface
import com.elite.sch.app.ui.share.video.ShareVideoSpec as S
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Exporta o vídeo em MP4 (H.264, 720x1280, 30 fps, sem áudio).
 *
 * Por que EGL e não lockHardwareCanvas(): com Canvas o carimbo de tempo de cada quadro é o relógio do sistema,
 * então o vídeo só sai certo se rodar em tempo real. Com EGL, eglPresentationTimeANDROID define o tempo de cada
 * quadro e a exportação roda o mais rápido que o aparelho aguentar.
 * Padrão idêntico ao do projeto Grafika (CodecInputSurface). Rode numa corrotina em Dispatchers.Default.
 */
class ShareVideoEncoder(private val out: File) {
    private lateinit var codec: MediaCodec
    private lateinit var muxer: MediaMuxer
    private var inputSurface: Surface? = null
    private var eglDisplay: EGLDisplay = EGL14.EGL_NO_DISPLAY
    private var eglContext: EGLContext = EGL14.EGL_NO_CONTEXT
    private var eglSurface: EGLSurface = EGL14.EGL_NO_SURFACE
    private var track = -1
    private var muxerStarted = false
    private val info = MediaCodec.BufferInfo()
    private var program = 0; private var tex = 0
    private val quad = ByteBuffer.allocateDirect(16 * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
        put(floatArrayOf(-1f, -1f, 0f, 1f,  1f, -1f, 1f, 1f,  -1f, 1f, 0f, 0f,  1f, 1f, 1f, 0f)); position(0)
    }

    /**
     * @param drawFrame desenha o quadro [index] (0 até FRAME_COUNT-1) no Canvas do bitmap de 720x1280 recebido.
     * @param onProgress 0f..1f; chame a UI a cada ~10 quadros.
     * @param isCancelled consultado a cada quadro; se true, aborta e apaga o arquivo parcial.
     * @return true se o arquivo ficou completo.
     */
    fun encode(drawFrame: (Canvas, Int) -> Unit, onProgress: (Float) -> Unit, isCancelled: () -> Boolean, frameCount: Int = S.FRAME_COUNT): Boolean {
        val bitmap = Bitmap.createBitmap(S.WIDTH_PX, S.HEIGHT_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        try {
            setupCodec(); setupEgl(); setupGl()
            for (i in 0 until frameCount) {
                if (isCancelled()) { out.delete(); return false }
                bitmap.eraseColor(0); drawFrame(canvas, i)
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex)
                GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)
                GLES20.glViewport(0, 0, S.WIDTH_PX, S.HEIGHT_PX)
                GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
                EGLExt.eglPresentationTimeANDROID(eglDisplay, eglSurface, i * 1_000_000_000L / S.FPS)
                EGL14.eglSwapBuffers(eglDisplay, eglSurface)
                drain(false)
                if (i % 10 == 0) onProgress(i / frameCount.toFloat())
            }
            codec.signalEndOfInputStream(); drain(true)
            onProgress(1f)
            return true
        } catch (e: Exception) {
            out.delete(); throw e
        } finally {
            bitmap.recycle(); release()
        }
    }

    private fun setupCodec() {
        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, S.WIDTH_PX, S.HEIGHT_PX).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, ShareVideoConfig.BITRATE)
            setInteger(MediaFormat.KEY_FRAME_RATE, S.FPS)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, ShareVideoConfig.I_FRAME_INTERVAL_S)
        }
        codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        inputSurface = codec.createInputSurface(); codec.start()
        out.parentFile?.mkdirs()
        muxer = MediaMuxer(out.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
    }

    private fun setupEgl() {
        eglDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        val v = IntArray(2); check(EGL14.eglInitialize(eglDisplay, v, 0, v, 1)) { "EGL init" }
        val EGL_RECORDABLE_ANDROID = 0x3142
        val attribs = intArrayOf(EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_ALPHA_SIZE, 8,
            EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT, EGL_RECORDABLE_ANDROID, 1, EGL14.EGL_NONE)
        val configs = arrayOfNulls<EGLConfig>(1); val n = IntArray(1)
        check(EGL14.eglChooseConfig(eglDisplay, attribs, 0, configs, 0, 1, n, 0) && n[0] > 0) { "EGL config" }
        eglContext = EGL14.eglCreateContext(eglDisplay, configs[0], EGL14.EGL_NO_CONTEXT, intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE), 0)
        eglSurface = EGL14.eglCreateWindowSurface(eglDisplay, configs[0], inputSurface, intArrayOf(EGL14.EGL_NONE), 0)
        check(EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext)) { "EGL makeCurrent" }
    }

    private fun setupGl() {
        fun sh(type: Int, src: String) = GLES20.glCreateShader(type).also { GLES20.glShaderSource(it, src); GLES20.glCompileShader(it) }
        val vs = sh(GLES20.GL_VERTEX_SHADER, "attribute vec2 p;attribute vec2 t;varying vec2 v;void main(){gl_Position=vec4(p,0.,1.);v=t;}")
        val fs = sh(GLES20.GL_FRAGMENT_SHADER, "precision mediump float;varying vec2 v;uniform sampler2D s;void main(){gl_FragColor=texture2D(s,v);}")
        program = GLES20.glCreateProgram().also { GLES20.glAttachShader(it, vs); GLES20.glAttachShader(it, fs); GLES20.glLinkProgram(it) }
        GLES20.glUseProgram(program)
        val ids = IntArray(1); GLES20.glGenTextures(1, ids, 0); tex = ids[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        val pl = GLES20.glGetAttribLocation(program, "p"); val tl = GLES20.glGetAttribLocation(program, "t")
        quad.position(0); GLES20.glVertexAttribPointer(pl, 2, GLES20.GL_FLOAT, false, 16, quad); GLES20.glEnableVertexAttribArray(pl)
        quad.position(2); GLES20.glVertexAttribPointer(tl, 2, GLES20.GL_FLOAT, false, 16, quad); GLES20.glEnableVertexAttribArray(tl)
    }

    private fun drain(end: Boolean) {
        while (true) {
            val idx = codec.dequeueOutputBuffer(info, 10_000)
            when {
                idx == MediaCodec.INFO_TRY_AGAIN_LATER -> if (!end) return
                idx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> { check(!muxerStarted); track = muxer.addTrack(codec.outputFormat); muxer.start(); muxerStarted = true }
                idx >= 0 -> {
                    val buf = codec.getOutputBuffer(idx)!!
                    if (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) info.size = 0
                    if (info.size > 0 && muxerStarted) { buf.position(info.offset); buf.limit(info.offset + info.size); muxer.writeSampleData(track, buf, info) }
                    codec.releaseOutputBuffer(idx, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return
                }
            }
        }
    }

    private fun release() {
        runCatching { codec.stop(); codec.release() }
        runCatching { if (muxerStarted) muxer.stop(); muxer.release() }
        if (eglDisplay !== EGL14.EGL_NO_DISPLAY) {
            EGL14.eglMakeCurrent(eglDisplay, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
            EGL14.eglDestroySurface(eglDisplay, eglSurface); EGL14.eglDestroyContext(eglDisplay, eglContext); EGL14.eglReleaseThread(); EGL14.eglTerminate(eglDisplay)
        }
        inputSurface?.release()
    }
}
