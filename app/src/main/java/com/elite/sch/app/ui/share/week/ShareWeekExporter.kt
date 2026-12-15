package com.elite.sch.app.ui.share.week

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import com.elite.sch.app.data.local.DatabaseProvider
import com.elite.sch.app.ui.components.ShareCardGenerator
import com.elite.sch.app.ui.share.ShareRouteMath
import com.elite.sch.app.ui.share.video.ShareVideoEncoder
import com.elite.sch.app.ui.share.video.ShareVideoExporter
import com.elite.sch.app.ui.share.video.ShareVideoMap
import com.elite.sch.app.ui.share.video.ShareVideoPalette
import com.elite.sch.app.ui.share.video.ShareVideoRoute
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.time.LocalDate
import java.util.UUID

/**
 * Vídeo da semana: lê as corridas de TODAS as modalidades (cada uma tem o seu banco), monta os dados
 * (rota, foto escolhida ou satélite) e exporta o MP4 com o mesmo encoder do vídeo de um treino.
 */
object ShareWeekExporter {
    private const val TAG = "ShareWeekExporter"
    /** Tamanho do cartão em px (2 px por unidade do palco; cartão = 223,8 x 297,5 unidades). */
    private const val CARD_W = 448
    private const val CARD_H = 596
    private const val MAP_TIMEOUT_MS = 20_000L
    const val SHARE_URL = "elitesch.web.app"

    /** Corridas concluídas de todas as modalidades. Só abre bancos que já existem (não cria arquivo vazio). */
    suspend fun loadRuns(context: Context): List<WeekRunRef> = withContext(Dispatchers.IO) {
        val out = ArrayList<WeekRunRef>()
        for (m in DatabaseProvider.allModalities) {
            try {
                if (!context.getDatabasePath(DatabaseProvider.getDatabaseFileName(m)).exists()) continue
                val logs = DatabaseProvider.getDatabase(m, context).workoutLogDao().getRecentLogs(3000)
                logs.forEach { out += WeekRunRef(m, it.id, it.workoutId, it.finalizadoEm, it.distanciaMetros, it.duracaoSegundos, it.ritmoMedioSegundos) }
            } catch (e: CancellationException) { throw e
            } catch (e: Exception) { Log.w(TAG, "Não foi possível ler as corridas de $m", e) }
        }
        out
    }

    /** Monta tudo que o desenhista precisa. Quem chama deve chamar [recycle] depois de exportar. */
    suspend fun buildData(context: Context, week: WeekSummary, photos: Map<String, Uri>, athleteName: String?): WeekData {
        val zone = java.time.ZoneId.systemDefault()
        val runs = ArrayList<WeekRunData>()
        for (ref in ShareWeekRules.cardRuns(week)) {
            val date = ref.date(zone)
            val route = loadRoute(context, ref)
            val photo = photos[ref.key]?.let { withContext(Dispatchers.IO) { decodeCover(context, it, CARD_W, CARD_H) } }
            val map: ShareVideoMap? = if (photo == null && route != null)
                withTimeoutOrNull(MAP_TIMEOUT_MS) { withContext(Dispatchers.Main) { ShareVideoMap.renderCard(context, route, CARD_W, CARD_H) } }
            else null
            val pace = ref.paceSeconds ?: if (ref.distanceMeters > 0) ref.seconds / (ref.distanceMeters / 1000.0) else null
            runs += WeekRunData(
                dayIndex = date.dayOfWeek.value - 1, dayLabel = ShareWeekRules.dayLabel(date),
                km = ref.distanceMeters / 1000.0, timeText = ShareWeekRules.fmtDuration(ref.seconds),
                paceText = ShareWeekRules.fmtPace(pace), route = route, photo = photo, map = map,
            )
        }
        val name = athleteName?.trim().takeUnless { it.isNullOrEmpty() } ?: "Atleta ELITE"
        return WeekData(name, "SEMANA", ShareWeekRules.rangeUpper(week), IntArray(7) { week.start.plusDays(it.toLong()).dayOfMonth }, runs, SHARE_URL)
    }

    fun recycle(data: WeekData) {
        data.runs.forEach { it.photo?.recycle(); it.map?.bitmap?.recycle() }
    }

    /** Rota filtrada e SEM as pontas (início e fim ficam escondidos: o satélite mostraria onde a pessoa mora). */
    private suspend fun loadRoute(context: Context, ref: WeekRunRef): ShareVideoRoute? = withContext(Dispatchers.IO) {
        try {
            val pts = DatabaseProvider.getDatabase(ref.modality, context).routePointDao().getPointsListForWorkout(ref.workoutId)
            val clean = ShareCardGenerator.filterRoutePoints(pts)
            val shown = ShareRouteMath.trimEnds(clean)
            if (shown.size < 2) null else ShareVideoRoute(DoubleArray(shown.size) { shown[it].latitude }, DoubleArray(shown.size) { shown[it].longitude })
        } catch (e: CancellationException) { throw e
        } catch (e: Exception) { Log.w(TAG, "Sem rota para ${ref.key}", e); null }
    }

    /** Foto escolhida: respeita a rotação do EXIF e recorta no formato do cartão (cover, centralizado). */
    fun decodeCover(context: Context, uri: Uri, w: Int, h: Int): Bitmap? = try {
        val cr = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) null else {
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= w * 2 && bounds.outHeight / (sample * 2) >= h * 2) sample *= 2
            val raw = cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) }
            if (raw == null) null else {
                val rot = exifDegrees(context, uri)
                val upright = if (rot == 0) raw else Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, Matrix().apply { postRotate(rot.toFloat()) }, true).also { if (it !== raw) raw.recycle() }
                val scale = maxOf(w / upright.width.toFloat(), h / upright.height.toFloat())
                val sw = (upright.width * scale).toInt().coerceAtLeast(w); val sh = (upright.height * scale).toInt().coerceAtLeast(h)
                val scaled = Bitmap.createScaledBitmap(upright, sw, sh, true)
                if (scaled !== upright) upright.recycle()
                val out = Bitmap.createBitmap(scaled, (sw - w) / 2, (sh - h) / 2, w, h)
                if (out !== scaled) scaled.recycle()
                out
            }
        }
    } catch (e: Exception) { Log.w(TAG, "Foto inválida: $uri", e); null }

    private fun exifDegrees(context: Context, uri: Uri): Int {
        if (Build.VERSION.SDK_INT < 24) return 0
        return try {
            context.contentResolver.openInputStream(uri)?.use {
                when (android.media.ExifInterface(it).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, 1)) {
                    android.media.ExifInterface.ORIENTATION_ROTATE_90 -> 90
                    android.media.ExifInterface.ORIENTATION_ROTATE_180 -> 180
                    android.media.ExifInterface.ORIENTATION_ROTATE_270 -> 270
                    else -> 0
                }
            } ?: 0
        } catch (e: Exception) { 0 }
    }

    /** Miniatura para a lista de seleção. */
    fun decodeThumb(context: Context, uri: Uri): Bitmap? = decodeCover(context, uri, 168, 224)

    /** Tudo de uma vez: monta os dados, exporta e libera os bitmaps. */
    suspend fun generate(
        context: Context, week: WeekSummary, photos: Map<String, Uri>, athleteName: String?,
        onProgress: (Float) -> Unit, isCancelled: () -> Boolean,
    ): ShareVideoExporter.Result {
        var data: WeekData? = null
        var preview: Bitmap? = null
        return try {
            data = buildData(context, week, photos, athleteName)
            if (isCancelled()) return ShareVideoExporter.Result.Cancelled
            val palette = ShareVideoPalette.fromAccent(com.elite.sch.app.ui.theme.Olive.toArgb())
            val renderer = ShareWeekRenderer(context, data, palette)
            val tl = data.timeline
            val dir = File(context.cacheDir, "share").apply { if (!isDirectory) { delete(); mkdirs() } }
            val now = System.currentTimeMillis()
            dir.listFiles()?.filter { now - it.lastModified() > 24L * 60 * 60 * 1000 }?.forEach { it.delete() }
            val file = File(dir, "elite_semana_${UUID.randomUUID()}.mp4")
            val ok = withContext(Dispatchers.Default) {
                ShareVideoEncoder(file).encode(
                    drawFrame = { canvas, i -> renderer.draw(canvas, i / tl.fps.toFloat()) },
                    onProgress = onProgress, isCancelled = isCancelled, frameCount = tl.frameCount,
                )
            }
            if (!ok) ShareVideoExporter.Result.Cancelled else {
                preview = withContext(Dispatchers.Default) {
                    Bitmap.createBitmap(720, 1280, Bitmap.Config.ARGB_8888).also { renderer.draw(Canvas(it), tl.duration - .2f) }
                }
                val mapFailed = data.runs.any { it.photo == null && it.route != null && it.map == null }
                ShareVideoExporter.Result.Ok(FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file), file, mapFailed, preview)
            }
        } catch (e: CancellationException) {
            preview?.recycle(); throw e
        } catch (e: Exception) {
            Log.e(TAG, "Falha ao gerar o vídeo da semana", e); preview?.recycle()
            ShareVideoExporter.Result.Failed(
                if (e is android.media.MediaCodec.CodecException || e.message?.contains("EGL") == true) "Este aparelho não conseguiu gerar o vídeo."
                else e.message ?: "Não foi possível gerar o vídeo da semana."
            )
        } finally {
            data?.let { recycle(it) }
        }
    }

    fun shareText(week: WeekSummary, usesSatellite: Boolean = false): String =
        "Minha semana no Elite: ${ShareWeekRules.fmtKm(week.km)} km em ${week.runs.size} ${if (week.runs.size == 1) "corrida" else "corridas"}." +
            if (usesSatellite) " Imagens de satélite: Esri, Maxar, Earthstar Geographics." else ""
}
