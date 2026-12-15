package com.elite.sch.app.ui.share.video

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.PointF
import android.util.Log
import kotlinx.coroutines.suspendCancellableCoroutine
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.Style
import org.maplibre.android.snapshotter.MapSnapshotter
import kotlin.coroutines.resume
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log2
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.tan

/**
 * Mapa base do vídeo: UMA imagem grande (2x2 snapshots de 1024 px, 2048 x 2048)
 * que cobre a rota inteira. O vídeo apenas recorta/amplia essa imagem (câmera 2D); não renderiza mapa por quadro.
 * Mesmo zoom nos 4 quadrantes => costura exata. Estilo: use o MESMO JSON sem rótulos do ShareMapSnapshotter
 * (exponha ShareMapSnapshotter.loadStyleWithoutLabels como internal) — ver ShareVideoConfig.MAP_STYLE.
 *
 * ATENÇÃO (verificar no aparelho): o MapLibre usa tile de 512 px (mundo = 512 * 2^zoom). Se o ponto da rota
 * cair deslocado no vídeo, troque TILE para 256 e confira com 1 ponto conhecido.
 */
class ShareVideoMap(val bitmap: Bitmap, private val originX: Double, private val originY: Double, private val zoom: Double) {

    /** lat/lon -> pixel dentro de [bitmap]. */
    fun project(lat: Double, lon: Double): PointF {
        val w = world(zoom)
        return PointF((lonToX(lon, w) - originX).toFloat(), (latToY(lat, w) - originY).toFloat())
    }

    companion object {
        private const val TAG = "ShareVideoMap"
        private const val TILE = 512.0
        const val QUAD = 1024
        /** Faixa extra no rodapé de cada snapshot, descartada (é onde o MapLibre desenha o crédito). */
        private const val MARGIN = 96
        const val SIZE = QUAD * 2
        private fun world(z: Double) = TILE * 2.0.pow(z)
        private fun lonToX(lon: Double, w: Double) = (lon + 180.0) / 360.0 * w
        private fun latToY(lat: Double, w: Double): Double {
            val s = tan(PI / 4 + Math.toRadians(lat) / 2)
            return (0.5 - ln(s) / (2 * PI)) * w
        }
        private fun xToLon(x: Double, w: Double) = x / w * 360.0 - 180.0
        private fun yToLat(y: Double, w: Double) = Math.toDegrees(2 * atan(exp((0.5 - y / w) * 2 * PI)) - PI / 2)

        internal const val SATELLITE_STYLE = """{"version":8,"sources":{"satellite":{"type":"raster","tiles":["https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}"],"tileSize":256,"attribution":"Esri, Maxar, Earthstar Geographics"}},"layers":[{"id":"satellite","type":"raster","source":"satellite"}]}"""

        suspend fun render(context: Context, route: ShareVideoRoute): ShareVideoMap? =
            renderWith(context, route, SATELLITE_STYLE)

        /**
         * Mapa de satélite de UM cartão (w x h px) com a rota enquadrada na parte de cima (o rodapé fica livre para o texto).
         * Usado no vídeo da semana quando a corrida não tem foto. Chamar de withContext(Dispatchers.Main).
         */
        suspend fun renderCard(context: Context, route: ShareVideoRoute, w: Int, h: Int): ShareVideoMap? {
            val w0 = world(0.0)
            val minLat = route.lat.min(); val maxLat = route.lat.max()
            val minLon = route.lon.min(); val maxLon = route.lon.max()
            val spanX0 = max(lonToX(maxLon, w0) - lonToX(minLon, w0), 1e-9)
            val spanY0 = max(latToY(minLat, w0) - latToY(maxLat, w0), 1e-9)
            val z = min(17.0, max(8.0, log2(min((w * 0.74) / spanX0, (h * 0.46) / spanY0))))
            val ws = world(z)
            val cx = (lonToX(minLon, ws) + lonToX(maxLon, ws)) / 2
            val cy = (latToY(minLat, ws) + latToY(maxLat, ws)) / 2
            val originX = cx - w / 2.0
            val originY = cy - h * 0.40          // a rota fica centrada a 40% da altura do cartão
            val tcx = originX + w / 2.0; val tcy = originY + h / 2.0
            val bmp = snapshot(context, SATELLITE_STYLE, yToLat(tcy + MARGIN / 2.0, ws), xToLon(tcx, ws), z, w, h) ?: return null
            return ShareVideoMap(bmp, originX, originY, z)
        }

        private suspend fun renderWith(context: Context, route: ShareVideoRoute, styleJson: String): ShareVideoMap? {
            val minLat = route.lat.min(); val maxLat = route.lat.max()
            val minLon = route.lon.min(); val maxLon = route.lon.max()
            // extensão em px de mundo a zoom 0 (TILE px)
            val w0 = world(0.0)
            val spanX0 = lonToX(maxLon, w0) - lonToX(minLon, w0)
            val spanY0 = latToY(minLat, w0) - latToY(maxLat, w0)
            val span0 = max(max(spanX0, spanY0), 1e-9)
            val z = min(17.0, kotlin.math.floor(log2((SIZE / 1.25) / span0)))   // folga de 25%
            val w = world(z)
            val cx = (lonToX(minLon, w) + lonToX(maxLon, w)) / 2
            val cy = (latToY(minLat, w) + latToY(maxLat, w)) / 2
            val originX = cx - SIZE / 2; val originY = cy - SIZE / 2
            val out = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            for (qy in 0..1) for (qx in 0..1) {
                val tcx = originX + (qx + 0.5) * QUAD; val tcy = originY + (qy + 0.5) * QUAD
                val tile = snapshot(context, styleJson, yToLat(tcy + MARGIN / 2.0, w), xToLon(tcx, w), z, QUAD, QUAD) ?: run { out.recycle(); return null }
                canvas.drawBitmap(tile, (qx * QUAD).toFloat(), (qy * QUAD).toFloat(), null)
                tile.recycle()
            }
            return ShareVideoMap(out, originX, originY, z)
        }

        // MapSnapshotter exige a thread principal (igual ao ShareMapSnapshotter existente): chame de withContext(Dispatchers.Main).
        private suspend fun snapshot(context: Context, styleJson: String, lat: Double, lon: Double, zoom: Double, wPx: Int, hPx: Int): Bitmap? =
            suspendCancellableCoroutine { cont ->
                try {
                    MapLibre.getInstance(context.applicationContext)
                    val options = MapSnapshotter.Options(wPx, hPx + MARGIN)
                        .withLogo(false)
                        .withStyleBuilder(Style.Builder().fromJson(styleJson))
                        .withCameraPosition(CameraPosition.Builder().target(LatLng(lat, lon)).zoom(zoom).build())
                        .withPixelRatio(1f)
                    val s = MapSnapshotter(context.applicationContext, options)
                    cont.invokeOnCancellation { runCatching { s.cancel() } }
                    s.start({ snap -> if (cont.isActive) {
                        // O MapLibre escreve o crédito do mapa na faixa de baixo: pedimos MARGIN px a mais e cortamos fora.
                        val full = snap.bitmap
                        cont.resume(Bitmap.createBitmap(full, 0, 0, wPx, hPx).copy(Bitmap.Config.ARGB_8888, false))
                    } },
                        { err -> Log.e(TAG, "Snapshot falhou: $err"); if (cont.isActive) cont.resume(null) })
                } catch (e: Exception) { Log.e(TAG, "Falha no snapshot", e); if (cont.isActive) cont.resume(null) }
            }
    }
}
