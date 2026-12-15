package com.elite.sch.app.ui.share.video

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.elite.sch.app.tracker.KmSplitsCalculator
import com.elite.sch.app.ui.components.ShareCardData
import com.elite.sch.app.ui.components.ShareCardGenerator
import kotlinx.coroutines.flow.first
import androidx.compose.ui.graphics.toArgb
import com.elite.sch.app.account.ProfileExtrasStore
import com.google.firebase.auth.FirebaseAuth
import com.elite.sch.app.ui.share.ShareRouteMath
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/**
 * Orquestra: ShareCardData -> ShareVideoData -> mapa -> MP4 -> Uri do FileProvider.
 * Reaproveita o FileProvider já declarado (authority "${applicationId}.fileprovider", cache-path "share/").
 */
object ShareVideoExporter {

    sealed interface Result {
        /** [preview] = último quadro do vídeo (para mostrar antes de compartilhar). O chamador recicla. */
        data class Ok(val uri: Uri, val file: File, val mapFailed: Boolean, val preview: Bitmap?) : Result
        data object Cancelled : Result
        data class Failed(val reason: String) : Result
    }

    /** Motivo pelo qual o vídeo não pode ser gerado, ou null se pode. Usado para desabilitar o botão. */
    fun unavailableReason(card: ShareCardData): String? {
        val pts = ShareCardGenerator.filterRoutePoints(card.routePoints)
        return when {
            pts.size < 2 -> "Este treino não tem percurso de GPS."
            card.distanceMeters < ShareVideoConfig.MIN_METERS -> "Corrida curta demais para o vídeo (mínimo 300 m)."
            else -> null
        }
    }

    /** Monta os dados do vídeo. A frequência cardíaca é null porque o app ainda não grava FC por ponto. */
    fun buildData(card: ShareCardData, hideEnds: Boolean): ShareVideoData? {
        if (unavailableReason(card) != null) return null
        val points = ShareCardGenerator.filterRoutePoints(card.routePoints)
        val shown = if (hideEnds) ShareRouteMath.trimEnds(points) else points
        if (shown.size < 2) return null
        val route = ShareVideoRoute(DoubleArray(shown.size) { shown[it].latitude }, DoubleArray(shown.size) { shown[it].longitude })
        val splits = KmSplitsCalculator.calculateSplits(points).filter { !it.isPartial }
            .take(ShareVideoConfig.MAX_KM_CHIPS).map { ShareVideoSplit(it.paceSeconds.toInt()) }
        val name = card.athleteName?.trim().takeUnless { it.isNullOrEmpty() } ?: "Atleta ELITE"
        return ShareVideoData(name, name.first().uppercase(), null, route, card.distanceMeters, card.elapsedSeconds, splits, null, null)
    }

    suspend fun export(context: Context, data: ShareVideoData, onProgress: (Float) -> Unit, isCancelled: () -> Boolean): Result {
        var map: ShareVideoMap? = null
        var preview: Bitmap? = null
        var profilePhoto: Bitmap? = null
        return try {
            val uid = FirebaseAuth.getInstance().currentUser?.uid
            val extras = ProfileExtrasStore.get(context).extras.first()
            profilePhoto = withContext(Dispatchers.IO) {
                extras.photoPath?.takeIf { uid != null && extras.photoOwnerUid == uid }
                    ?.let { android.graphics.BitmapFactory.decodeFile(it) }
            }
            val videoData = data.copy(athletePhoto = profilePhoto ?: data.athletePhoto)
            val accent = com.elite.sch.app.ui.theme.Olive.toArgb()
            val palette = ShareVideoPalette.fromAccent(accent)
            map = withContext(Dispatchers.Main) { ShareVideoMap.render(context, data.route) }
            val dir = File(context.cacheDir, "share").apply { if (!isDirectory) { delete(); mkdirs() } }
            val now = System.currentTimeMillis()
            dir.listFiles()?.filter { now - it.lastModified() > 24L * 60 * 60 * 1000 }?.forEach { it.delete() }
            val file = File(dir, "elite_${UUID.randomUUID()}.mp4")
            val renderer = ShareVideoRenderer(context, videoData, map, palette)
            val ok = withContext(Dispatchers.Default) {
                ShareVideoEncoder(file).encode(
                    drawFrame = { canvas, i -> renderer.draw(canvas, FrameParams.at(i / ShareVideoSpec.FPS.toFloat(), data.splits.size)) },
                    onProgress = onProgress, isCancelled = isCancelled
                )
            }
            if (!ok) Result.Cancelled else {
                preview = withContext(Dispatchers.Default) {
                    Bitmap.createBitmap(ShareVideoSpec.WIDTH_PX, ShareVideoSpec.HEIGHT_PX, Bitmap.Config.ARGB_8888).also {
                        renderer.draw(Canvas(it), FrameParams.at(29.9f, data.splits.size))
                    }
                }
                Result.Ok(FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file), file, map == null, preview)
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            preview?.recycle(); throw e
        } catch (e: Exception) {
            preview?.recycle()
            Result.Failed(
                if (e is android.media.MediaCodec.CodecException || e.message?.contains("EGL") == true || e.message?.contains("encoder", true) == true)
                    "Este aparelho não conseguiu gerar o vídeo."
                else e.message ?: "Não foi possível gerar o vídeo."
            )
        } finally {
            map?.bitmap?.recycle()
            profilePhoto?.recycle()
        }
    }

    /** Menu de compartilhar do Android com o MP4. */
    fun share(context: Context, uri: Uri, text: String) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"; putExtra(Intent.EXTRA_STREAM, uri); putExtra(Intent.EXTRA_TEXT, text)
            clipData = android.content.ClipData.newRawUri("Elite", uri); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, "Compartilhar vídeo").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    /** Copia o MP4 para a galeria (Movies/Elite). Android 9 ou menos exige WRITE_EXTERNAL_STORAGE (o painel pede). */
    fun saveToGallery(context: Context, file: File): Uri {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, "elite_${UUID.randomUUID()}.mp4")
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/Elite")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
        }
        val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: error("Não foi possível criar o arquivo na galeria.")
        try {
            resolver.openOutputStream(uri)?.use { out -> file.inputStream().use { it.copyTo(out) } } ?: error("Não foi possível gravar na galeria.")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                resolver.update(uri, ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) }, null, null)
            }
        } catch (e: Exception) { runCatching { resolver.delete(uri, null, null) }; throw e }
        return uri
    }
}
