package com.elite.sch.app.ui.share.week

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.elite.sch.app.ui.components.ShareCardWordmark
import com.elite.sch.app.ui.share.video.ShareVideoFonts
import com.elite.sch.app.ui.share.video.ShareVideoPalette
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * Desenha UM quadro do vídeo da semana num Canvas de 720 x 1280 (k = 2 px por unidade; palco de 360 x 640 unidades).
 * Espelha a função render(t) do protótipo (proto_week.html): se algo ficar diferente, o protótipo manda.
 * Cenas: abertura + calendário com contador, cartões (um por corrida, com foto ou satélite) e fechamento.
 */
class ShareWeekRenderer(
    context: Context,
    private val data: WeekData,
    private val palette: ShareVideoPalette,
) {
    private val fonts = ShareVideoFonts.load(context)
    private val tl = data.timeline
    private val tp = Paint(Paint.ANTI_ALIAS_FLAG)
    private val sp = Paint(Paint.ANTI_ALIAS_FLAG)
    private var ga = 1f   // alpha de grupo (equivale ao globalAlpha do canvas do protótipo)

    // ---------------------------------------------------------------- utilidades
    private fun clamp(x: Float, a: Float = 0f, b: Float = 1f) = max(a, min(b, x))
    private fun seg(t: Float, a: Float, b: Float) = clamp((t - a) / (b - a))
    private fun eo(p: Float) = 1f - (1f - p).pow(3)
    private fun eio(p: Float) = if (p < .5f) 4f * p * p * p else 1f - (-2f * p + 2f).pow(3) / 2f
    private fun bo(p: Float): Float { val c = 1.70158f; val d = c + 1f; return 1f + d * (p - 1f).pow(3) + c * (p - 1f).pow(2) }
    private fun lerp(a: Float, b: Float, p: Float) = a + (b - a) * p

    /** cor com o alpha original multiplicado por [a] e pelo alpha de grupo. */
    private fun ca(color: Int, a: Float = 1f): Int =
        Color.argb((clamp(Color.alpha(color) / 255f * a * ga) * 255f).toInt(), Color.red(color), Color.green(color), Color.blue(color))
    private fun white(a: Float) = ca(Color.WHITE, a)
    private fun vgrad(y0: Float, y1: Float, c0: Int, c1: Int) = LinearGradient(0f, y0, 0f, y1, c0, c1, Shader.TileMode.CLAMP)
    private fun rnd(seed: Int): () -> Float { var s = (seed * 9301L + 49297L) % 233280L; return { s = (s * 9301L + 49297L) % 233280L; s / 233280f } }

    private fun reset(p: Paint) { p.reset(); p.isAntiAlias = true }

    private fun text(
        c: Canvas, s: String, x: Float, y: Float, size: Float, tf: Typeface, color: Int = Color.WHITE, align: Int = 0,
        track: Float = 0f, sx: Float = 1f, alpha: Float = 1f, stroke: Int? = null, sw: Float = 1f, shader: Shader? = null,
    ): Float {
        reset(tp); tp.typeface = tf; tp.textSize = size; tp.letterSpacing = if (size > 0f) track / size else 0f; tp.textScaleX = sx
        var w = tp.measureText(s); if (track != 0f) w -= track * sx
        val x0 = when (align) { 1 -> x - w / 2f; 2 -> x - w; else -> x }
        if (stroke != null) {
            tp.style = Paint.Style.STROKE; tp.strokeWidth = sw / sx; tp.strokeJoin = Paint.Join.ROUND
            tp.color = ca(stroke, alpha); c.drawText(s, x0, y, tp); tp.style = Paint.Style.FILL
        }
        if (shader != null) { tp.shader = shader; tp.color = Color.argb((clamp(alpha * ga) * 255f).toInt(), 255, 255, 255) }
        else if (stroke == null || color != Color.TRANSPARENT) tp.color = ca(color, alpha)
        if (stroke == null || color != Color.TRANSPARENT) c.drawText(s, x0, y, tp)
        return w
    }
    private fun mw(s: String, size: Float, tf: Typeface, track: Float = 0f, sx: Float = 1f): Float {
        reset(tp); tp.typeface = tf; tp.textSize = size; tp.letterSpacing = if (size > 0f) track / size else 0f; tp.textScaleX = sx
        var w = tp.measureText(s); if (track != 0f) w -= track * sx; return w
    }

    private fun rr(c: Canvas, x: Float, y: Float, w: Float, h: Float, r: Float, p: Paint) = c.drawRoundRect(x, y, x + w, y + h, r, r, p)
    private fun fill(color: Int, shader: Shader? = null): Paint { reset(sp); sp.style = Paint.Style.FILL; if (shader != null) sp.shader = shader else sp.color = color; return sp }
    private fun line(color: Int, w: Float): Paint { reset(sp); sp.style = Paint.Style.STROKE; sp.color = color; sp.strokeWidth = w; sp.strokeCap = Paint.Cap.ROUND; sp.strokeJoin = Paint.Join.ROUND; return sp }

    private fun glow(c: Canvas, x: Float, y: Float, r: Float, a: Float, color: Int = palette.acc) {
        reset(sp); sp.shader = RadialGradient(x, y, r, intArrayOf(ca(color, a), ca(color, 0f)), null, Shader.TileMode.CLAMP)
        c.drawRect(x - r, y - r, x + r, y + r, sp)
    }

    private fun wordmark(c: Canvas, x: Float, y: Float, w: Float, a: Float = 1f) {
        if (a <= 0f) return
        if (a < 1f) { val sv = c.saveLayerAlpha(x - 2f, y - 2f, x + w + 2f, y + w * .26f + 2f, (a * ga * 255f).toInt()); ShareCardWordmark.draw(c, x, y, w, Color.WHITE, palette.red); c.restoreToCount(sv) }
        else ShareCardWordmark.draw(c, x, y, w, Color.WHITE, palette.red)
    }

    private fun runner(c: Canvas, cx: Float, cy: Float, s: Float, color: Int) {
        c.save(); c.translate(cx, cy); c.scale(s, s)
        val f = fill(ca(color)); c.drawCircle(1.2f, -5.2f, 1.5f, f)
        val l = line(ca(color), 1.5f)
        val p = Path()
        p.moveTo(.6f, -3f); p.lineTo(-.6f, 1.2f); p.lineTo(-3.2f, 4.2f)
        p.moveTo(-.6f, 1.2f); p.lineTo(1.8f, 2.6f); p.lineTo(1.4f, 5.2f)
        p.moveTo(.4f, -2.2f); p.lineTo(3f, -.8f)
        p.moveTo(.4f, -2.2f); p.lineTo(-2f, -.6f)
        c.drawPath(p, l); c.restore()
    }

    private fun streak(c: Canvas, x: Float, y: Float, len: Float, ang: Float, a: Float, w: Float = 1.6f) {
        c.save(); c.translate(x, y); c.rotate(ang * 180f / PI.toFloat())
        reset(sp)
        sp.shader = LinearGradient(0f, 0f, len, 0f,
            intArrayOf(white(a), ca(palette.accHi, a * .95f), ca(palette.acc, a * .55f), ca(palette.acc, 0f)),
            floatArrayOf(0f, .12f, .5f, 1f), Shader.TileMode.CLAMP)
        sp.setShadowLayer(8f, 0f, 0f, ca(palette.acc, a * .9f))
        c.drawRoundRect(0f, -w / 2f, len, w / 2f, w / 2f, w / 2f, sp)
        c.restore()
    }

    private fun ticks(c: Canvas, cx: Float, cy: Float, r0: Float, r1: Float, n: Int, p: Float, a: Float, rot: Float = 0f) {
        for (i in 0 until n) {
            val an = rot + i.toFloat() / n * 6.283f + ((i * 37) % 5) * .04f
            val rin = lerp(r0, r1, p) + (i % 3) * 5f
            val len = (8f + (i % 4) * 3f) * (1f - p * .4f)
            val l = line(if (i % 2 == 1) white(a) else ca(palette.accHi, a * .85f), 1.3f)
            c.drawLine(cx + cos(an) * rin, cy + sin(an) * rin, cx + cos(an) * (rin + len), cy + sin(an) * (rin + len), l)
        }
    }

    // ---------------------------------------------------------------- quadro
    fun draw(c: Canvas, t: Float) {
        c.drawColor(0xFF05060A.toInt())
        c.save(); c.scale(2f, 2f); ga = 1f
        bg(c)
        if (t < tl.cards0 + .3f) sceneIntroCal(c, t)
        if (t >= tl.calEnd - .1f && t < tl.out0 + .4f) sceneCards(c, t)
        if (t >= tl.out0 - .1f) sceneOutro(c, t)
        c.restore()
    }

    private fun bg(c: Canvas) {
        c.drawRect(0f, 0f, 360f, 640f, fill(0, vgrad(0f, 640f, 0xFF0A0C14.toInt(), 0xFF05060A.toInt())))
        glow(c, 180f, 300f, 230f, .10f); glow(c, 60f, 640f, 200f, .07f)
        c.save(); c.translate(210f, 430f); c.rotate(-12f)
        val sv = c.saveLayerAlpha(-160f, -50f, 280f, 90f, 10)   // marca d'água do ELITE, quase invisível
        ShareCardWordmark.draw(c, -150f, -40f, 420f, Color.WHITE, Color.WHITE); c.restoreToCount(sv); c.restore()
        reset(sp); sp.shader = RadialGradient(180f, 320f, 420f, intArrayOf(0x00000000, 0x73000000), floatArrayOf(.38f, 1f), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, 360f, 640f, sp)
    }

    // ---------------------------------------------------------------- calendário
    private val cx0 = 61.9f; private val cxs = 39.4f
    private val days = charArrayOf('S', 'T', 'Q', 'Q', 'S', 'S', 'D')

    /** [panel] = true desenha todos os chips já "estourados" (usado no painel final). */
    private fun drawCal(c: Canvas, t: Float, panel: Boolean) {
        val bx = 40.6f; val ly = 191f; val ty = 225f; val lt = 246f; val sy = 255f
        c.drawRect(bx, ly - 1.5f, bx + 11.5f, ly, fill(ca(palette.acc)))
        text(c, "MINHA SEMANA", bx + 20f, ly + 2.5f, 8.7f, fonts.body600, white(.45f), track = 1.9f)
        val wa = 99.4f; val wb = 92.5f
        val sxA = wa / mw(data.weekA, 34f, fonts.display700); val sxB = wb / mw(data.weekB, 34f, fonts.display700)
        text(c, data.weekA, bx, ty, 34f, fonts.display700, sx = sxA, shader = vgrad(ty - 24f, ty, palette.accHi, palette.acc))
        text(c, data.weekB, bx + 106.9f, ty, 34f, fonts.display700, sx = sxB, shader = vgrad(ty - 24f, ty, palette.accHi, palette.acc))
        for (i in 0..6) text(c, days[i].toString(), cx0 + cxs * i, lt + 3f, 9.4f, fonts.body600, white(.5f), align = 1)
        for (i in 0..6) {
            val cx = cx0 + cxs * i; val x = cx - 17.5f; val wd = 35f; val h = 36f
            val k = data.chipDays.indexOf(i)
            val pop = if (k < 0) -1f else if (panel) 1f else seg(t, tl.chip(k), tl.chip(k) + .25f)
            if (k < 0 || pop <= 0f) {
                rr(c, x, sy, wd, h, 9f, fill(white(.055f)))
                rr(c, x, sy, wd, h, 9f, line(white(.09f), .8f))
                text(c, data.dayNumbers[i].toString(), cx, sy + h / 2f + 5f, 14f, fonts.body500, white(.38f), align = 1)
            } else {
                val sc = lerp(1.55f, 1f, bo(pop)); val al = lerp(.5f, 1f, eo(pop))
                c.save(); c.translate(cx, sy + h / 2f); c.scale(sc, sc)
                val saved = ga; ga *= al
                reset(sp); sp.shader = vgrad(-h / 2f, h / 2f, ca(palette.accHi), ca(palette.accLo)); sp.setShadowLayer(12f, 0f, 0f, ca(palette.acc, .65f))
                c.drawRoundRect(-wd / 2f, -h / 2f, wd / 2f, h / 2f, 9f, 9f, sp)
                rr(c, -wd / 2f, -h / 2f, wd, h, 9f, line(white(.35f), .7f))
                text(c, data.dayNumbers[i].toString(), -wd / 2f + 4.5f, -h / 2f + 9f, 8f, fonts.body600, palette.onAcc)
                runner(c, 1f, -.5f, 1.5f, palette.onAcc)
                text(c, WeekText.km(data.chipKm[k]) + "K", 0f, h / 2f - 4.5f, 8.6f, fonts.body600, palette.onAcc, align = 1)
                ga = saved; c.restore()
            }
        }
    }

    // ---------------------------------------------------------------- cena 1
    private fun sceneIntroCal(c: Canvas, t: Float) {
        val m = eio(seg(t, 1.0f, 1.3f))
        val exit = seg(t, tl.calEnd - .05f, tl.calEnd + .25f)
        val savedGa = ga
        if (exit > 0f) ga *= 1f - eo(seg(t, tl.calEnd - .05f, tl.calEnd + .15f))
        val aIn = eo(seg(t, 0f, .2f))
        wordmark(c, 47f, 99f, 56f, aIn)
        val hx = lerp(180f, 314f, m); val hy = lerp(342f, 109f, m)
        text(c, data.athleteName, hx, hy, lerp(8.4f, 9.4f, m), fonts.body600, white(lerp(.62f, .8f, m)), align = if (m < .5f) 1 else 2, alpha = aIn)
        val ly = lerp(204f, 191f, m)
        c.drawRect(40.6f, ly - 2f, 52.1f, ly - .4f, fill(ca(palette.acc)))
        text(c, "MINHA SEMANA", lerp(61f, 60.6f, m), ly + 2.8f, 8.7f, fonts.body600, white(.45f), track = 1.9f, alpha = aIn)
        // SEMANA
        val cap = lerp(53f, 23.7f, m); val size = cap / .7f; val x = lerp(53f, 40.6f, m); val wd = lerp(257f, 99.4f, m); val by = lerp(281f, 225f, m)
        text(c, data.weekA, x, by, size, fonts.display700, sx = wd / mw(data.weekA, size, fonts.display700), alpha = aIn, shader = vgrad(by - cap, by, palette.accHi, palette.acc))
        // 7-13 DEZ: contorno -> preenchido, letras montando
        val capB = lerp(33f, 23.7f, m); val szB = capB / .7f; val wB = lerp(150f, 92.5f, m)
        val bx = lerp(180f - wB / 2f, 147.5f, m); val byB = lerp(329f, 225f, m)
        val trk = lerp(5f, 0f, m)
        val sxB = wB / mw(data.weekB, szB, fonts.display700, trk)
        var cx = bx
        data.weekB.forEachIndexed { i, ch ->
            val r = rnd(i + 3); val p = eo(seg(t, .2f + i * .045f, .85f))
            val ox = (1f - p) * (r() - .5f) * 120f; val oy = (1f - p) * (r() - .5f) * 80f; val rot = (1f - p) * (r() - .5f) * 1.2f
            val s = ch.toString(); val lw = mw(s, szB, fonts.display700, trk, sxB)
            c.save(); c.translate(cx + ox + lw / 2f, byB - capB / 2f + oy); c.rotate(rot * 180f / PI.toFloat()); c.translate(-lw / 2f, capB / 2f)
            val al = min(1f, p * 1.3f)
            text(c, s, 0f, 0f, szB, fonts.display700, Color.TRANSPARENT, sx = sxB, alpha = al * (1f - m), stroke = Color.argb(204, 255, 255, 255), sw = 1f)
            text(c, s, 0f, 0f, szB, fonts.display700, sx = sxB, alpha = al * m, shader = vgrad(-capB, 0f, palette.accHi, palette.acc))
            c.restore()
            cx += lw + trk * sxB
        }
        if (t < 1.25f) {
            val st = arrayOf(floatArrayOf(330f, 300f, 150f, .35f, .0f), floatArrayOf(360f, 330f, 170f, .3f, .12f), floatArrayOf(345f, 270f, 140f, .4f, .05f),
                floatArrayOf(300f, 410f, 120f, .3f, .4f), floatArrayOf(340f, 440f, 110f, .33f, .55f), floatArrayOf(250f, 380f, 160f, .3f, .2f))
            for (s in st) {
                val p = seg(t, s[4], s[4] + .7f); if (p <= 0f || p >= 1f) continue
                streak(c, s[0] - p * 360f * s[3] * 1.6f, s[1] + p * 360f * s[3] * .55f, s[2], -.37f, .9f * sin(p * 3.14f))
            }
        }
        // calendário
        val calA = eo(seg(t, 1.0f, 1.35f))
        c.save(); val g2 = ga; ga *= calA
        if (exit > 0f) c.translate(-eio(seg(t, tl.calEnd, tl.calEnd + .28f)) * 220f, 0f)
        drawCal(c, t, false); chipsExtras(c, t)
        ga = g2; c.restore()
        ga = savedGa
    }

    private fun curKm(t: Float): Float {
        var v = 0f
        for (k in 0 until data.chipDays.size) {
            val a = tl.chip(k) + .3f; val b = tl.chip(k) + .85f
            val prev = if (k > 0) data.cumulative[k - 1].toFloat() else 0f
            v = lerp(prev, data.cumulative[k].toFloat(), eo(seg(t, a, b)))
            if (t < b) return v
        }
        return data.totalKm.toFloat()
    }

    private fun chipsExtras(c: Canvas, t: Float) {
        val nC = data.chipDays.size
        var n = 0; for (k in 0 until nC) if (t >= tl.chip(k) + .3f) n = k + 1
        if (n > 0) {
            val nTxt = n.toString()
            text(c, nTxt, 57.5f, 309.5f, 17f, fonts.display700, palette.acc)
            text(c, if (n == 1) "DIA EM MOVIMENTO" else "DIAS EM MOVIMENTO", 57.5f + mw(nTxt, 17f, fonts.display700) + 3f, 309.5f, 8.7f, fonts.body600, white(.78f), track = 1f)
            c.drawCircle(260f, 306.5f, 8.7f, fill(ca(palette.acc))); runner(c, 260f, 306.5f, .95f, palette.onAcc)
            text(c, if (n == 1) "1 corrida" else "$n corridas", 315f, 311.5f, 10.6f, fonts.body600, Color.WHITE, align = 2)
        }
        if (t < tl.chip(0) + .3f) return
        val v = curKm(t)
        val counting = v < data.totalKm.toFloat() - .001f
        val last = tl.chip(nC - 1) + .85f
        val inten = if (counting) 1f else 1f - seg(t, last, last + .65f)
        val s = WeekText.km(v.toDouble()); val unit = "km de corrida"
        val nw = mw(s, 57f, fonts.display700); val uw = mw(unit, 27f, fonts.display600); val gap = 5f
        val x0 = 180f - (nw + gap + uw) / 2f; val by = 408.8f
        glow(c, 180f, 397f, 150f, .55f * (.35f + .65f * inten))
        val col = if (counting) 0xFFFFD3B8.toInt() else Color.WHITE
        text(c, s, x0, by, 57f, fonts.display700, col)
        text(c, unit, x0 + nw + gap, by, 27f, fonts.display600, col)
        for (k in 0 until nC) {
            val e = tl.chip(k) + .85f; val p = seg(t, e - .05f, e + .5f)
            if (p > 0f && p < 1f) { val big = k == nC - 1; ticks(c, 180f, 397f, if (big) 58f else 48f, if (big) 118f else 92f, 14, eo(p), 1f - p, k.toFloat()) }
        }
        for (k in 0 until nC) {
            val a = tl.chip(k) + .3f; val p = seg(t, a, a + .35f)
            if (p > 0f && p < 1f) {
                val sx = cx0 + cxs * data.chipDays[k]; val sy = 273f; val tx = 180f; val ty = 385f
                for (j in 0 until 10) {
                    val pp = clamp(p - j * .035f)
                    val x = lerp(sx, tx, eo(pp)) + sin(pp * 3.14f) * 12f * (if (sx < tx) -1f else 1f)
                    val y = lerp(sy + 18f, ty, pp * pp * .6f + pp * .4f)
                    c.drawCircle(x, y, max(.4f, 2.4f - j * .18f), fill(ca(palette.accHi, (1f - j / 10f) * .9f)))
                }
            }
        }
        for (k in 0 until nC) {
            val p = seg(t, tl.chip(k) + .22f, tl.chip(k) + .6f)
            if (p > 0f && p < 1f) ticks(c, cx0 + cxs * data.chipDays[k], 273f, 22f, 34f, 10, eo(p), 1f - p, k * .7f)
        }
    }

    // ---------------------------------------------------------------- cena 2: cartões
    private val cardW = 223.8f; private val cardH = 297.5f
    private val coverPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    private fun routePoints(run: WeekRunData): List<PointF>? {
        val r = run.route ?: return null
        val m = run.map
        val n = r.lat.size
        if (m != null && run.photo == null) return List(n) { i -> val q = m.project(r.lat[i], r.lon[i]); PointF(q.x * .5f, q.y * .5f) }   // bitmap do cartão = 2 px por unidade
        // sem mapa: enquadra a rota num fundo liso
        val xs = DoubleArray(n) { r.lon[it] * cos(Math.toRadians(r.lat[it])) }; val ys = DoubleArray(n) { -r.lat[it] }
        val x0 = xs.min(); val x1 = xs.max(); val y0 = ys.min(); val y1 = ys.max()
        val pad = 34f; val aw = cardW - pad * 2; val ah = cardH * .52f - pad * .6f
        val s = min(aw / max(1e-9, x1 - x0), ah / max(1e-9, y1 - y0)).toFloat()
        val ox = cardW / 2f - ((x0 + x1) / 2f * s).toFloat(); val oy = cardH * .4f - ((y0 + y1) / 2f * s).toFloat()
        return List(n) { i -> PointF(ox + (xs[i] * s).toFloat(), oy + (ys[i] * s).toFloat()) }
    }
    private val ptsCache = HashMap<Int, List<PointF>?>()

    private fun cardDraw(c: Canvas, idx: Int, sc: Float, alpha: Float) {
        val run = data.runs[idx]
        val saved = ga; ga *= alpha
        c.save(); c.translate(180f, 291.3f); c.scale(sc, sc); c.translate(-cardW / 2f, -cardH / 2f)
        val clip = Path().apply { addRoundRect(RectF(0f, 0f, cardW, cardH), 9f, 9f, Path.Direction.CW) }
        c.save(); c.clipPath(clip)
        val img = run.photo ?: run.map?.bitmap
        coverPaint.alpha = (clamp(ga) * 255f).toInt()
        if (img != null) c.drawBitmap(img, null, RectF(0f, 0f, cardW, cardH), coverPaint)
        else c.drawRect(0f, 0f, cardW, cardH, fill(0, vgrad(0f, cardH, 0xFF1B1F2A.toInt(), 0xFF0C0E14.toInt()).also { }))
        c.drawRect(0f, 0f, cardW, cardH, fill(ca(Color.BLACK, if (run.photo != null) .06f else .18f)))
        c.drawRect(0f, cardH * .55f, cardW, cardH, fill(0, vgrad(cardH * .55f, cardH, ca(Color.BLACK, 0f), ca(Color.BLACK, .66f))))
        if (run.photo == null) {
            val pts = ptsCache.getOrPut(idx) { routePoints(run) }
            if (pts != null && pts.size >= 2) {
                val path = Path(); pts.forEachIndexed { i, p -> if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y) }
                c.drawPath(path, line(ca(palette.acc, .35f), 7f)); c.drawPath(path, line(ca(Color.WHITE), 4f)); c.drawPath(path, line(ca(palette.acc), 2.6f))
                val a = pts.first(); val b = pts.last()
                for ((p, col) in listOf(a to Color.WHITE, b to palette.acc)) { c.drawCircle(p.x, p.y, 3.4f, fill(ca(col))); c.drawCircle(p.x, p.y, 3.4f, line(ca(Color.WHITE), 1f)) }
            }
        }
        c.restore()
        rr(c, 0f, 0f, cardW, cardH, 9f, line(ca(Color.WHITE), 1.9f))
        c.drawCircle(23.8f, 24f, 12.5f, fill(ca(palette.acc))); runner(c, 23.8f, 24f, 1.45f, palette.onAcc)
        val dw = mw(run.dayLabel, 7.6f, fonts.body600) + 11f
        rr(c, cardW - 12f - dw, 16f, dw, 15f, 7.5f, fill(ca(0xFF16181E.toInt(), .72f)))
        text(c, run.dayLabel, cardW - 12f - dw / 2f, 26.6f, 7.6f, fonts.body600, Color.WHITE, align = 1)
        val ks = WeekText.km(run.km)
        text(c, ks, 11.3f, 265.5f, 36f, fonts.display700)
        text(c, "km", 11.3f + mw(ks, 36f, fonts.display700) + 3.5f, 265.5f, 13.5f, fonts.body600)
        text(c, run.timeText + " · " + run.paceText, 11.3f, 284f, 9.4f, fonts.body600, white(.92f))
        c.restore(); ga = saved
    }

    private fun sceneCards(c: Canvas, t: Float) {
        val n = data.runs.size
        val hdr = eo(seg(t, tl.cards0, tl.cards0 + .25f)); val outP = seg(t, tl.out0 - .05f, tl.out0 + .25f)
        val saved = ga; ga *= 1f - outP
        text(c, data.label, 46.3f, 117.5f, 17f, fonts.display700, sx = 105f / mw(data.label, 17f, fonts.display700), alpha = hdr, shader = vgrad(105f, 118f, palette.accHi, palette.acc))
        wordmark(c, 257f, 102f, 56f, hdr)
        val rel = t - tl.cards0
        val idx = clamp(kotlin.math.floor(rel / tl.cardDur), 0f, (n - 1).toFloat()).toInt()
        val tb = rel - idx * tl.cardDur
        var sc = 1f; var al = 1f
        if (idx == 0) { val p = seg(t, tl.cards0 - .05f, tl.cards0 + .25f); sc = lerp(.55f, 1f, bo(p)); al = eo(seg(t, tl.cards0 - .05f, tl.cards0 + .08f)) }
        else { val p = seg(tb, 0f, .28f); sc = lerp(.62f, 1f, bo(p)); al = eo(seg(tb, 0f, .12f)) }
        if (idx < n - 1) sc *= 1f + .03f * eo(seg(tb, tl.cardDur - .1f, tl.cardDur))
        if (idx > 0 && tb < .18f) { val q = tb / .18f; cardDraw(c, idx - 1, 1.03f + .5f * eo(q), .5f * (1f - q)) }
        cardDraw(c, idx, sc, al)
        // linha do tempo da semana
        val g2 = ga; ga *= hdr
        val ly = 458f
        c.drawLine(56.9f, ly, 303f, ly, line(white(.22f), .7f))
        val xAt = { i: Int -> 56.9f + i * (246.1f / 6f) }
        for (i in 0..6) c.drawRect(xAt(i) - .4f, ly - 1.5f, xAt(i) + .4f, ly + 1.5f, fill(white(.25f)))
        data.runs.forEachIndexed { k, r -> if (k != idx) c.drawCircle(xAt(r.dayIndex), ly, 2.2f, fill(ca(palette.acc))) }
        val prevDay = if (idx > 0) data.runs[idx - 1].dayIndex else data.runs[0].dayIndex
        val curDay = data.runs[idx].dayIndex
        val ring = if (idx > 0) lerp(xAt(prevDay), xAt(curDay), eio(seg(tb, 0f, .25f))) else xAt(curDay)
        c.drawCircle(ring, ly, 6.4f, fill(ca(0xFF08090E.toInt(), .9f))); c.drawCircle(ring, ly, 6.4f, line(white(.9f), 1.1f))
        c.drawCircle(ring, ly, 2.3f, fill(ca(palette.acc)))
        ga = g2; ga = saved
    }

    // ---------------------------------------------------------------- cena 3: fechamento
    private fun sceneOutro(c: Canvas, t: Float) {
        val o = t - tl.out0
        if (o < .4f) {
            val p = seg(o, 0f, .3f); val s = lerp(1f, .38f, eo(p))
            c.save(); c.translate(180f, 291f); c.scale(s, s)
            val g = ga; ga *= (1f - p) * .8f
            rr(c, -111.9f, -148.7f, 223.8f, 297.5f, 9f, fill(ca(palette.acc, .4f))); ga = g; c.restore()
        }
        val up = eo(seg(o, .35f, 1.05f)); val py = lerp(540f, 177f, up); val rot = lerp(0f, -.052f, up)
        c.save(); c.translate(178f, py); c.rotate(rot * 180f / PI.toFloat())
        val pw = 226f; val ph = 111f
        val g0 = ga; ga *= eo(seg(o, .3f, .55f))
        reset(sp); sp.color = ca(0xFF0F1118.toInt(), .94f); sp.setShadowLayer(18f, 0f, 0f, ca(palette.acc, .7f))
        c.drawRoundRect(-pw / 2f, -ph / 2f, pw / 2f, ph / 2f, 12f, 12f, sp)
        rr(c, -pw / 2f, -ph / 2f, pw, ph, 12f, line(ca(palette.acc, .85f), 1.3f))
        c.save(); c.clipPath(Path().apply { addRoundRect(RectF(-pw / 2f, -ph / 2f, pw / 2f, ph / 2f), 12f, 12f, Path.Direction.CW) })
        c.translate(-pw / 2f + 5.5f - 40.6f * .76f, -ph / 2f + 15f - 185f * .76f); c.scale(.76f, .76f)
        drawCal(c, 99f, true); c.restore()
        val sh = seg(o, 2.15f, 2.6f)
        if (sh > 0f && sh < 1f) {
            c.save(); c.clipPath(Path().apply { addRoundRect(RectF(-pw / 2f, -ph / 2f, pw / 2f, ph / 2f), 12f, 12f, Path.Direction.CW) })
            val gx = lerp(-pw, pw, sh); c.translate(gx, 0f); c.skew(-.4f, 0f)
            reset(sp); sp.shader = LinearGradient(-30f, 0f, 30f, 0f, intArrayOf(white(0f), white(.35f), white(0f)), floatArrayOf(0f, .5f, 1f), Shader.TileMode.CLAMP)
            c.drawRect(-30f, -ph / 2f, 30f, ph / 2f, sp); c.restore()
        }
        ga = g0; c.restore()
        if (o < 1.1f) {
            val st = arrayOf(floatArrayOf(40f, 520f, 170f), floatArrayOf(80f, 470f, 150f), floatArrayOf(20f, 430f, 180f), floatArrayOf(100f, 560f, 120f), floatArrayOf(60f, 380f, 140f))
            st.forEachIndexed { i, s -> val p = seg(o, .05f + i * .05f, .75f + i * .05f); if (p > 0f && p < 1f) streak(c, s[0] + p * 330f, s[1] - p * 120f, s[2], -.35f, .9f * sin(p * 3.14f)) }
        }
        // contador grande
        val g = seg(o, .7f, 1.4f); val gs = lerp(.5f, 1f, bo(g)); val ga0 = eo(seg(o, .65f, .95f))
        c.save(); c.translate(180f, 335f); c.scale(gs, gs); c.translate(-180f, -335f)
        val g1 = ga; ga *= ga0
        glow(c, 180f, 310f, 170f, .5f * seg(o, .9f, 1.5f))
        val s = WeekText.km(data.totalKm); val nw = mw(s, 88f, fonts.display700); val gap = 7f
        val uw = max(mw("de corrida", 12.5f, fonts.body600), 20f)
        val x0 = 180f - (nw + gap + uw) / 2f
        text(c, s, x0, 335.6f, 88f, fonts.display700, shader = vgrad(273f, 336f, palette.accHi, palette.acc))
        text(c, "km", x0 + nw + gap, 315.6f, 11f, fonts.body600)
        text(c, "de corrida", x0 + nw + gap, 331f, 12.5f, fonts.body600)
        ga = g1; c.restore()
        val rp = seg(o, 1.25f, 1.75f)
        if (rp > 0f && rp < 1f) { c.drawCircle(180f, 320f, lerp(50f, 190f, eo(rp)), line(white(.7f * (1f - rp)), 1.1f)); ticks(c, 180f, 320f, 60f, 130f, 16, eo(rp), 1f - rp) }
        val cp = seg(o, 1.4f, 2.4f)
        if (cp > 0f && cp < 1f) {
            val r = rnd(11); val cols = intArrayOf(Color.WHITE, palette.accHi, palette.acc, 0xFFFFD27A.toInt())
            for (i in 0 until 70) {
                val an = r() * 6.283f; val spd = 60f + r() * 190f; val life = .55f + r() * .45f
                val q = clamp(cp / life); if (q >= 1f) continue
                val dist = spd * (1f - (1f - q).pow(2)) * 1.3f
                val x = 180f + cos(an) * dist; val y = 320f + sin(an) * dist + q * q * 40f
                c.save(); c.translate(x, y); c.rotate((an + q * 8f) * 180f / PI.toFloat())
                c.drawRect(-1f, -2.2f, 1f, 2.2f + 4.4f * (if (i % 3 == 0) .6f else 0f), fill(ca(cols[i % 4], 1f - q))); c.restore()
            }
        }
        val sa = eo(seg(o, 1.65f, 1.95f)); val nD = data.chipDays.size
        val a1 = nD.toString(); val a2 = " DE 7 DIAS EM MOVIMENTO"
        val w1 = mw(a1, 14.6f, fonts.body600, 1.2f); val w2 = mw(a2, 14.6f, fonts.body600, 1.2f)
        val sx0 = 180f - (w1 + w2) / 2f
        text(c, a1, sx0, 354f, 14.6f, fonts.body600, palette.acc, track = 1.2f, alpha = sa)
        text(c, a2, sx0 + w1, 354f, 14.6f, fonts.body600, Color.WHITE, track = 1.2f, alpha = sa)
        wordmark(c, 130f, 368f, 100f, eo(seg(o, 1.8f, 2.1f)))
        text(c, data.athleteName + " · " + data.url, 180f, 411f, 10.6f, fonts.body500, white(.86f), align = 1, alpha = eo(seg(o, 2.05f, 2.35f)))
    }
}

/** "5,8" (vírgula, 1 casa). Sem Locale do aparelho para o vídeo sair igual em qualquer idioma. */
internal object WeekText {
    fun km(v: Double): String { val x = Math.round(v * 10.0) / 10.0; return x.toString().let { if (it.contains('.')) it else "$it.0" }.replace('.', ',') }
}
