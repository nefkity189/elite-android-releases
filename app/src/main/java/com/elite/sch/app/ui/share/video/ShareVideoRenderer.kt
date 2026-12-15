package com.elite.sch.app.ui.share.video

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.elite.sch.app.ui.components.ShareCardWordmark
import androidx.core.content.res.ResourcesCompat
import com.elite.sch.app.R
import com.elite.sch.app.ui.share.video.ShareVideoSpec as S
import kotlin.math.max
import kotlin.math.min

/** Fontes do vídeo (as mesmas dos cartões: Barlow Condensed nos números, Inter no texto). */
class ShareVideoFonts(val display700: Typeface, val display600: Typeface, val body500: Typeface, val body600: Typeface) {
    companion object {
        fun load(context: Context): ShareVideoFonts {
            fun f(id: Int, fb: Typeface) = try { ResourcesCompat.getFont(context, id) ?: fb } catch (e: Exception) { fb }
            val cond = Typeface.create("sans-serif-condensed", Typeface.BOLD)
            return ShareVideoFonts(
                f(R.font.barlow_condensed_bold, cond), f(R.font.barlow_condensed_semibold, cond),
                f(R.font.inter_medium, Typeface.DEFAULT), f(R.font.inter_semibold, Typeface.DEFAULT_BOLD),
            )
        }
    }
}

/** Paleta do vídeo. ELITE por padrão; LARANJA só existe para comparar com o vídeo de referência. */
data class ShareVideoPalette(val acc: Int, val accHi: Int, val accLo: Int, val onAcc: Int, val bone: Int, val red: Int) {
    companion object {
        fun fromAccent(color: Int): ShareVideoPalette = ELITE.copy(
            acc = color,
            accHi = androidx.core.graphics.ColorUtils.blendARGB(color, Color.WHITE, .25f),
            accLo = androidx.core.graphics.ColorUtils.blendARGB(color, Color.BLACK, .25f),
            onAcc = if (androidx.core.graphics.ColorUtils.calculateLuminance(color) > .35) Color.BLACK else Color.WHITE,
        )
        val ELITE = ShareVideoPalette(0xFFA3B565.toInt(), 0xFFD4E39A.toInt(), 0xFF6F8038.toInt(), 0xFF10140A.toInt(), 0xFFECE8DA.toInt(), 0xFFD12B2B.toInt())
        val LARANJA = ShareVideoPalette(0xFFF26A1B.toInt(), 0xFFFFB020.toInt(), 0xFFD93A0B.toInt(), 0xFFFFFFFF.toInt(), 0xFFECE8DA.toInt(), 0xFFD12B2B.toInt())
    }
}

/**
 * Desenha UM quadro do vídeo num Canvas de 720 x 1280 (k = 2 px por unidade).
 * Espelha a função render(t) do proto.html: se algo ficar diferente, o protótipo manda.
 * Mesma classe serve a prévia (Canvas de uma View/Compose, escala menor) e a exportação (Canvas do encoder).
 * [map] pode ser null (falha de rede): fundo liso e rota desenhada sem mapa.
 */
class ShareVideoRenderer(
    context: Context,
    private val data: ShareVideoData,
    private val map: ShareVideoMap?,
    private val palette: ShareVideoPalette = ShareVideoPalette.ELITE,
) {
    private val fonts = ShareVideoFonts.load(context)
    private val km = data.splits.size
    private val blurBg: Bitmap? = map?.bitmap?.let { Bitmap.createScaledBitmap(it, 64, 64, true) }   // "desfoque" barato: 64 px esticado com filtro
    private val route: Array<PointF> = Array(data.route.lat.size) { i -> map?.project(data.route.lat[i], data.route.lon[i]) ?: PointF(data.route.lon[i].toFloat(), -data.route.lat[i].toFloat()) }
    private val rBounds: RectF = RectF().also { b -> b.set(route[0].x, route[0].y, route[0].x, route[0].y); route.forEach { b.union(it.x, it.y) } }
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)

    private fun u(x: Float) = x * S.K

    fun draw(c: Canvas, f: FrameParams) {
        c.drawColor(0xFF0B0C09.toInt())
        drawBackground(c, f)
        if (f.t >= S.ROUTE0) drawOutroRoute(c, f)
        drawMapBox(c, f)
        drawRing(c, f)
        drawChrome(c, f)
        drawHud(c, f)
        drawOutroTexts(c, f)
    }

    // ---- fundo: mapa borrado e escurecido + degradê (como .bg + .shade)
    private fun drawBackground(c: Canvas, f: FrameParams) {
        blurBg?.let {
            val dst = RectF(u(-300f), u(-100f), u(660f), u(860f))
            p.reset(); p.isFilterBitmap = true; c.drawBitmap(it, null, dst, p)
        }
        p.reset()
        p.shader = LinearGradient(0f, 0f, 0f, u(S.UNITS_H), intArrayOf(0x8C080906.toInt(), 0xC7080906.toInt(), 0xF0060705.toInt()), floatArrayOf(0f, .4f, 1f), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, u(S.UNITS_W), u(S.UNITS_H), p)
    }

    // ---- mapa: abertura em tela cheia -> card; câmera segue o corredor
    private fun cameraScale(follow: Float): Float {
        val bw = (map?.bitmap?.width ?: ShareVideoMap.SIZE).toFloat()
        val sIntro = max(S.UNITS_W / bw, S.UNITS_H / bw)                 // cobre a tela
        val sFollow = min((S.CARD_W - 48f) / rBounds.width().coerceAtLeast(1f), (S.CARD_H - 72f) / rBounds.height().coerceAtLeast(1f))
            .coerceAtLeast(max(S.CARD_W, S.CARD_H) / bw)
        return S.lerp(sIntro, sFollow, follow)
    }

    private fun drawMapBox(c: Canvas, f: FrameParams) {
        if (f.mapAlpha <= 0.01f) return
        val bx = u(f.boxX); val by = u(f.boxY); val bw = u(f.boxW); val bh = u(f.boxH); val r = u(f.boxRadius)
        val rect = RectF(bx, by, bx + bw, by + bh)
        val save = c.save()
        val alpha = (f.mapAlpha * 255).toInt()
        if (alpha < 255) c.saveLayerAlpha(rect, alpha)
        val clip = Path().apply { addRoundRect(rect, r, r, Path.Direction.CW) }
        c.clipPath(clip)
        val s = cameraScale(f.follow)
        val bmp = map?.bitmap
        val runner = runnerPoint(f.playFractionClamped())
        val cx = rBounds.centerX(); val cy = rBounds.centerY()
        // câmera: ponto (cx,cy) da imagem no centro da caixa (em px de saída)
        val m = Matrix().apply { postScale(s * S.K, s * S.K); postTranslate(rect.centerX() - cx * s * S.K, rect.centerY() - cy * s * S.K) }
        if (bmp != null) { p.reset(); p.isFilterBitmap = true; c.drawBitmap(bmp, m, p) }
        if (f.t >= S.PLAY0) drawTrail(c, m, f.playFraction, s)
        run { val xy = floatArrayOf(runner.x, runner.y); m.mapPoints(xy); lastRunnerX = xy[0]; lastRunnerY = xy[1] }
        if (f.markerPop > 0f) {
            val pt = if (f.t < S.PLAY0) route[0] else runner
            val xy = floatArrayOf(pt.x, pt.y); m.mapPoints(xy)
            drawAvatar(c, xy[0], xy[1], u(S.lerp(S.MARKER_R_FULL, S.MARKER_R_CARD, f.cardProgress)) * (0.6f + 0.4f * f.markerPop), f.markerPop)
        }
        if (f.cardProgress > 0f) {
            p.reset(); p.style = Paint.Style.STROKE; p.strokeWidth = u(1f); p.color = Color.argb((f.cardProgress * 46).toInt(), 255, 255, 255)
            c.drawRoundRect(rect, r, r, p)
        }
        c.restoreToCount(save)
    }

    private fun runnerPoint(fr: Float): PointF {
        val (lat, lon) = data.route.sample(fr)
        return map?.project(lat, lon) ?: PointF(lon.toFloat(), -lat.toFloat())
    }
    private fun FrameParams.playFractionClamped() = playFraction.coerceIn(0f, 1f)

    private fun drawTrail(c: Canvas, m: Matrix, fr: Float, scale: Float) {
        val n = data.route.indexAt(fr)
        val path = Path(); path.moveTo(route[0].x, route[0].y)
        for (i in 1..n) path.lineTo(route[i].x, route[i].y)
        val head = runnerPoint(fr); path.lineTo(head.x, head.y)
        path.transform(m)
        val w = max(1.6f, 2.6f * scale / cameraScale(0f)) * S.K / 2f   // ~1,3 u na abertura, cresce com o zoom
        p.reset(); p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.ROUND; p.strokeJoin = Paint.Join.ROUND
        p.color = (palette.acc and 0x00FFFFFF) or 0x59000000; p.strokeWidth = w * 2.4f; c.drawPath(path, p)   // brilho
        p.color = palette.acc; p.strokeWidth = w; c.drawPath(path, p)
    }

    private fun drawAvatar(c: Canvas, x: Float, y: Float, r: Float, a: Float) {
        p.reset(); p.setShadowLayer(u(4f), 0f, u(1.5f), 0x80000000.toInt())
        p.color = Color.argb((a * 255).toInt(), 236, 232, 218); c.drawCircle(x, y, r, p); p.clearShadowLayer()
        val photo = data.athletePhoto
        if (photo != null) {
            val sh = BitmapShader(photo, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            val mm = Matrix().apply { val sc = 2 * r / min(photo.width, photo.height); postScale(sc, sc); postTranslate(x - photo.width * sc / 2, y - photo.height * sc / 2) }
            sh.setLocalMatrix(mm); p.reset(); p.shader = sh; p.alpha = (a * 255).toInt(); c.drawCircle(x, y, r * .92f, p)
        } else {
            p.reset(); p.typeface = fonts.display700; p.textSize = r * 1.15f; p.textAlign = Paint.Align.CENTER; p.color = 0xFF2B3320.toInt()
            c.drawText(data.athleteInitial, x, y + r * .4f, p)
        }
        p.reset(); p.style = Paint.Style.STROKE; p.strokeWidth = r * .22f; p.color = palette.acc; p.alpha = (a * 255).toInt()
        c.drawCircle(x, y, r * 1.1f, p)
    }

    private fun drawRing(c: Canvas, f: FrameParams) {
        if (f.ringAlpha <= 0f) return
        p.reset(); p.style = Paint.Style.STROKE; p.strokeWidth = u(3.5f); p.color = palette.accHi; p.alpha = (f.ringAlpha * 255).toInt()
        p.setShadowLayer(u(8f), 0f, 0f, (palette.acc and 0x00FFFFFF) or 0x8C000000.toInt())
        c.drawCircle(u(180f), u(320f), u(75f) * f.ringScale, p)
    }

    // ---- abertura/HUD: logos
    private fun drawChrome(c: Canvas, f: FrameParams) {
        if (f.introLogoVisible) {
            val w = u(S.INTRO_LOGO_W) * f.introLogoScale
            ShareCardWordmark.draw(c, u(f.introLogoX), u(f.introLogoY), w, Color.WHITE, palette.red)
            if (f.introTitleAlpha > 0f) {
                p.reset(); p.typeface = fonts.display700; p.textSize = u(13f); p.color = Color.argb((f.introTitleAlpha * 255).toInt(), 236, 232, 218)
                p.setShadowLayer(u(1.5f), 0f, u(1f), 0xB3000000.toInt())
                c.drawText("MEU TREINO NO ELITE", u(21f), u(S.INTRO_TITLE_Y + 12f), p)
            }
        }
        if (f.smallLogoAlpha > 0f) {
            val sx = u(S.UNITS_W - S.SMALL_LOGO_RIGHT - S.SMALL_LOGO_W)
            c.saveLayerAlpha(null, (f.smallLogoAlpha * 255).toInt())
            ShareCardWordmark.draw(c, sx, u(S.SMALL_LOGO_Y), u(S.SMALL_LOGO_W), Color.WHITE, palette.red); c.restore()
        }
    }

    private fun drawHud(c: Canvas, f: FrameParams) {
        if (f.hudAlpha <= 0f) return
        val total = data.totalMeters / 1000f; val fr = f.playFraction
        val dim = if (f.hudDimmed) .45f else 1f
        val a = (f.hudAlpha * dim * 255).toInt()
        stat(c, S.STAT_CENTERS_X[0], S.STAT_VALUE_Y, fmtKm(total * fr), "km", "DISTÂNCIA", a)
        stat(c, S.STAT_CENTERS_X[1], S.STAT_VALUE_Y, mmss((data.elapsedSeconds * fr).toInt()), null, "TEMPO", a)
        val ki = (fr * km - 1e-6f).toInt().coerceIn(0, (km - 1).coerceAtLeast(0))
        stat(c, S.STAT_CENTERS_X[2], S.STAT_VALUE_Y, mmss(data.splits.getOrNull(ki)?.paceSeconds ?: (data.elapsedSeconds / (data.totalMeters / 1000.0)).toInt()), "/km", "PACE", a)
        data.heartRateAt?.invoke(fr)?.let { bpm -> hr(c, bpm, a) }
        chips(c, f, ki, a)
        bubble(c, f)
    }

    private fun stat(c: Canvas, cx: Float, top: Float, value: String, unit: String?, label: String, a: Int) {
        p.reset(); p.typeface = fonts.display700; p.textSize = u(23f); p.textAlign = Paint.Align.CENTER; p.alpha = a; p.color = Color.WHITE
        p.setShadowLayer(u(2f), 0f, u(.5f), 0x8C000000.toInt())
        val vw = p.measureText(value); val uw = if (unit != null) { p.textSize = u(10f); p.measureText(unit) + u(2f) } else 0f
        p.textSize = u(23f); p.textAlign = Paint.Align.LEFT
        val x0 = u(cx) - (vw + uw) / 2
        c.drawText(value, x0, u(top + 21f), p)
        if (unit != null) { p.textSize = u(10f); c.drawText(unit, x0 + vw + u(2f), u(top + 21f), p) }
        p.reset(); p.typeface = fonts.body500; p.textSize = u(11f); p.textAlign = Paint.Align.CENTER; p.color = Color.argb((a * .86f).toInt(), 255, 255, 255)
        c.drawText(label, u(cx), u(top + 38f), p)
    }

    private fun hr(c: Canvas, bpm: Int, a: Int) {
        p.reset(); p.typeface = fonts.display600; p.textSize = u(14f); p.textAlign = Paint.Align.LEFT; p.color = Color.argb(a, 255, 255, 255)
        val num = bpm.toString(); val nw = p.measureText(num)
        p.typeface = fonts.body500; p.textSize = u(11f); val uw = p.measureText("bpm")
        val total = u(11f) + u(4f) + nw + u(4f) + uw; var x = u(180f) - total / 2; val y = u(S.HR_Y + 13f)
        p.reset(); p.color = (palette.acc and 0x00FFFFFF) or (a shl 24); c.drawPath(heartPath(x, y - u(10f), u(11f)), p); x += u(15f)
        p.reset(); p.typeface = fonts.display600; p.textSize = u(14f); p.color = Color.argb(a, 255, 255, 255); c.drawText(num, x, y, p); x += nw + u(4f)
        p.typeface = fonts.body500; p.textSize = u(11f); p.color = Color.argb((a * .86f).toInt(), 255, 255, 255); c.drawText("bpm", x, y, p)
    }
    private fun heartPath(x: Float, y: Float, s: Float) = Path().apply {
        moveTo(x + s / 2, y + s); cubicTo(x - s * .4f, y + s * .45f, x + s * .05f, y - s * .2f, x + s / 2, y + s * .3f)
        cubicTo(x + s * .95f, y - s * .2f, x + s * 1.4f, y + s * .45f, x + s / 2, y + s); close()
    }

    private fun chips(c: Canvas, f: FrameParams, current: Int, a: Int) {
        val fr = f.playFraction
        for (i in 0 until km) {
            val done = fr * km >= i + 1 - 1e-6f && fr > 0f
            val cur = (i == current && !done && f.t >= S.STAT0) || (i == km - 1 && fr >= 1f)
            val x = u(S.CHIPS_X + (i % 6) * (S.CHIP_W + S.CHIP_GAP)); val y = u(S.CHIPS_Y + (i / 6) * (S.CHIP_H + S.CHIP_GAP))
            val rect = RectF(x, y, x + u(S.CHIP_W), y + u(S.CHIP_H))
            p.reset()
            when {
                cur -> { p.color = Color.argb(a, 255, 255, 255); c.drawRoundRect(rect, u(4f), u(4f), p) }
                done -> { p.shader = LinearGradient(0f, y, 0f, y + u(S.CHIP_H), if (i % 2 == 0) palette.accHi else palette.acc, if (i % 2 == 0) palette.acc else palette.accLo, Shader.TileMode.CLAMP); p.alpha = a; c.drawRoundRect(rect, u(4f), u(4f), p) }
                else -> { p.color = Color.argb((a * .18f).toInt(), 0, 0, 0); c.drawRoundRect(rect, u(4f), u(4f), p); p.reset(); p.style = Paint.Style.STROKE; p.strokeWidth = u(1f); p.color = Color.argb((a * .22f).toInt(), 255, 255, 255); c.drawRoundRect(rect, u(4f), u(4f), p) }
            }
            val ink = if (cur) 0xFF161811.toInt() else if (done) palette.onAcc else Color.argb((a * .7f).toInt(), 255, 255, 255)
            p.reset(); p.textAlign = Paint.Align.CENTER; p.color = ink
            p.typeface = fonts.body600; p.textSize = u(8f); c.drawText("KM ${i + 1}", rect.centerX(), y + u(11f), p)
            p.typeface = fonts.display700; p.textSize = u(12f); c.drawText(mmss(data.splits[i].paceSeconds), rect.centerX(), y + u(25f), p)
        }
    }

    private fun bubble(c: Canvas, f: FrameParams) {
        if (f.bubbleKm < 0 || f.bubbleAlpha <= 0f) return
        // lastRunnerX/Y = posição do corredor na tela, gravada em drawMapBox (mesma matriz da câmera)
        val rx = lastRunnerX.coerceIn(u(60f), u(300f)); val ry = lastRunnerY - u(17f)
        val label = "KM ${f.bubbleKm + 1}"; val pace = mmss(data.splits[f.bubbleKm].paceSeconds) + "/km"
        p.reset(); p.typeface = fonts.body600; p.textSize = u(12f); val lw = p.measureText(label)
        p.typeface = fonts.display700; p.textSize = u(17f); val pw = p.measureText(pace)
        val w = lw + pw + u(32f); val h = u(27f); val rect = RectF(rx - w / 2, ry - h, rx + w / 2, ry)
        p.reset(); p.shader = LinearGradient(0f, rect.top, 0f, rect.bottom, palette.acc, palette.accLo, Shader.TileMode.CLAMP); p.alpha = (f.bubbleAlpha * f.mapAlpha * 255).toInt()
        p.setShadowLayer(u(4f), 0f, u(1f), 0x66000000); c.drawRoundRect(rect, h / 2, h / 2, p)
        p.reset(); p.textAlign = Paint.Align.LEFT; p.color = palette.onAcc; p.alpha = (f.bubbleAlpha * f.mapAlpha * 255).toInt(); p.typeface = fonts.body600; p.textSize = u(12f)
        c.drawText(label, rect.centerX() - (lw + pw + u(8f)) / 2, rect.bottom - u(7f), p)
        p.typeface = fonts.display700; p.textSize = u(17f); c.drawText(pace, rect.centerX() - (lw + pw + u(8f)) / 2 + lw + u(8f), rect.bottom - u(6f), p)
    }
    private var lastRunnerX = 0f; private var lastRunnerY = 0f

    // ---- saída
    private fun drawOutroRoute(c: Canvas, f: FrameParams) {
        val box = RectF(0f, u(S.O_ROUTE_TOP), u(S.UNITS_W), u(S.O_ROUTE_BOTTOM))
        val sc = min((box.height() - u(4f)) / rBounds.height().coerceAtLeast(1e-6f), u(300f) / rBounds.width().coerceAtLeast(1e-6f))
        fun pt(q: PointF) = PointF(u(180f) + (q.x - rBounds.centerX()) * sc, box.top + (q.y - rBounds.top) * sc)
        val n = max(2, (f.routeReveal * (route.size - 1)).toInt())
        val path = Path(); val p0 = pt(route[0]); path.moveTo(p0.x, p0.y)
        for (i in 1..n.coerceAtMost(route.size - 1)) { val q = pt(route[i]); path.lineTo(q.x, q.y) }
        p.reset(); p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.ROUND; p.strokeJoin = Paint.Join.ROUND
        p.color = (palette.acc and 0x00FFFFFF) or 0x59000000; p.strokeWidth = u(9f); p.maskFilter = android.graphics.BlurMaskFilter(u(3f), android.graphics.BlurMaskFilter.Blur.NORMAL); c.drawPath(path, p)
        p.maskFilter = null; p.color = palette.acc; p.strokeWidth = u(3.5f); c.drawPath(path, p)
        val head = pt(route[n.coerceAtMost(route.size - 1)]); val home = pt(route[(route.size * .05f).toInt()])
        val av = if (f.routeReveal < 1f) head else PointF(S.lerp(head.x, home.x, f.avatarBack), S.lerp(head.y, home.y, f.avatarBack))
        p.reset(); p.color = Color.WHITE; c.drawCircle(p0.x, p0.y - u(13f), u(3.5f), p)
        p.style = Paint.Style.STROKE; p.strokeWidth = u(1.5f); p.color = palette.acc; c.drawCircle(p0.x, p0.y - u(13f), u(3.5f), p)
        drawAvatar(c, av.x, av.y, u(11f), min(1f, f.routeReveal * 4f))
    }

    private fun drawOutroTexts(c: Canvas, f: FrameParams) {
        if (f.outLogoAlpha > 0f) {
            c.saveLayerAlpha(null, (f.outLogoAlpha * 255).toInt()); c.translate(0f, u(f.outLogoDy))
            ShareCardWordmark.draw(c, u((S.UNITS_W - S.O_LOGO_W) / 2), u(S.O_LOGO_Y), u(S.O_LOGO_W), Color.WHITE, palette.red); c.restore()
        }
        center(c, "MEU TREINO NO ELITE", S.O_TITLE_Y + 14f, fonts.display700, 17f, Color.WHITE, f.titleAlpha)
        center(c, data.url, S.O_URL_Y + 12f, fonts.body500, 12f, 0xE0FFFFFF.toInt(), f.titleAlpha)
        center(c, data.athleteName.uppercase(), S.O_NAME_Y + 12f, fonts.display700, 14f, Color.WHITE, f.nameAlpha)
        if (f.distAlpha > 0f) {
            val num = fmtKm(data.totalMeters / 1000f * f.countProgress)
            p.reset(); p.typeface = fonts.display700; p.textSize = u(68f * f.distScale); val nw = p.measureText(num)
            p.textSize = u(23f); val kw = p.measureText("KM") + u(4f)
            val x = u(180f) - (nw + kw) / 2; val base = u(S.O_DIST_Y + 62f)
            p.reset(); p.typeface = fonts.display700; p.textSize = u(68f * f.distScale)
            p.shader = LinearGradient(0f, base - u(52f), 0f, base, intArrayOf(palette.accHi, palette.acc, palette.accLo), floatArrayOf(.1f, .6f, 1f), Shader.TileMode.CLAMP)
            p.alpha = (f.distAlpha * 255).toInt(); p.setShadowLayer(u(3f), 0f, u(1f), 0x80000000.toInt()); c.drawText(num, x, base, p)
            p.reset(); p.typeface = fonts.display700; p.textSize = u(23f); p.color = Color.argb((f.distAlpha * 255).toInt(), 255, 255, 255); c.drawText("KM", x + nw + u(4f), base, p)
        }
        if (f.outStatsAlpha > 0f) {
            val hasHr = data.avgHeartRate != null
            val xs = if (hasHr) S.O_STAT_CENTERS_X_WITH_HR else S.O_STAT_CENTERS_X_NO_HR
            val a = (f.outStatsAlpha * 255).toInt()
            outStat(c, xs[0], mmss(data.elapsedSeconds), "TEMPO", a)
            outStat(c, xs[1], paceAvg() + "/km", "PACE MÉDIO", a)
            if (hasHr) outStat(c, xs[2], data.avgHeartRate.toString(), "BPM MÉDIO", a)
        }
        drawBars(c, f)
    }
    private fun outStat(c: Canvas, cx: Float, v: String, l: String, a: Int) {
        p.reset(); p.typeface = fonts.display700; p.textSize = u(17f); p.textAlign = Paint.Align.CENTER; p.color = Color.argb(a, 255, 255, 255); c.drawText(v, u(cx), u(S.O_STATS_Y + 17f), p)
        p.typeface = fonts.body500; p.textSize = u(10f); p.color = Color.argb((a * .86f).toInt(), 255, 255, 255); c.drawText(l, u(cx), u(S.O_STATS_Y + 31f), p)
    }
    private fun paceAvg(): String = mmss((data.elapsedSeconds / (data.totalMeters / 1000.0)).toInt())

    private fun drawBars(c: Canvas, f: FrameParams) {
        if (km == 0) return
        val paces = data.splits.map { it.paceSeconds }; val mn = paces.min(); val mx = paces.max()
        for (i in 0 until km) {
            val k = f.barProgress.getOrElse(i) { 0f }; if (k <= 0f) continue
            val h = S.BAR_MIN_H + (S.BAR_MAX_H - S.BAR_MIN_H) * (mx - paces[i]) / (mx - mn).coerceAtLeast(1)
            val cx = S.BAR_FIRST_X + S.BAR_STEP_X * i; val base = S.BARS_TOP + S.BARS_BASELINE
            val top = base - h * k
            p.reset(); p.shader = LinearGradient(0f, u(top), 0f, u(base), if (i % 2 == 0) palette.accHi else palette.acc, palette.accLo, Shader.TileMode.CLAMP)
            c.drawRoundRect(RectF(u(cx - S.BAR_W / 2), u(top), u(cx + S.BAR_W / 2), u(base)), u(3f), u(3f), p)
            p.reset(); p.textAlign = Paint.Align.CENTER; p.color = Color.argb((k * 255).toInt(), 255, 255, 255)
            p.typeface = fonts.display700; p.textSize = u(9f); c.drawText(mmss(paces[i]), u(cx), u(top - 3f), p)
            p.typeface = fonts.body500; p.textSize = u(8f); c.drawText("KM ${i + 1}", u(cx), u(base + 10f), p)
        }
    }

    private fun center(c: Canvas, s: String, baselineUnits: Float, tf: Typeface, size: Float, color: Int, alpha: Float) {
        if (alpha <= 0f) return
        p.reset(); p.typeface = tf; p.textSize = u(size); p.textAlign = Paint.Align.CENTER; p.color = color; p.alpha = (alpha * 255).toInt()
        c.drawText(s, u(180f), u(baselineUnits), p)
    }
    private fun fmtKm(v: Float) = String.format(java.util.Locale.forLanguageTag("pt-BR"), "%.2f", v)
    private fun mmss(s: Int) = "${s / 60}:${(s % 60).toString().padStart(2, '0')}"
}
