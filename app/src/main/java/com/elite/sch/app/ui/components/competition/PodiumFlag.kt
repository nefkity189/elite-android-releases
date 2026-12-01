package com.elite.sch.app.ui.components.competition

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import com.elite.sch.app.ui.components.EliteWordmarkGeometry
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private const val FTAU = (2.0 * PI).toFloat()
private val FlagBone = Color(0xFFECE8DA)
private val FlagRed = Color(0xFFD12B2B)
private val FlagOlive = Color(0xFFA3B565)

private class FlagPoly(val pts: FloatArray, val red: Boolean)

private fun subdivide(poly: List<Pair<Float, Float>>, step: Float): FloatArray {
    val out = ArrayList<Float>()
    for (i in poly.indices) {
        val a = poly[i]
        val b = poly[(i + 1) % poly.size]
        val n = max(1, kotlin.math.ceil(hypot(b.first - a.first, b.second - a.second) / step).toInt())
        for (k in 0 until n) {
            out.add(a.first + (b.first - a.first) * k / n)
            out.add(a.second + (b.second - a.second) * k / n)
        }
    }
    return out.toFloatArray()
}

/** Letras do logo Elite com as arestas subdivididas, para a onda curvar as linhas retas. */
private val FlagPolys: List<FlagPoly> by lazy {
    with(EliteWordmarkGeometry) {
        listOf(E1_BODY, L, I, T, E2).map { FlagPoly(subdivide(it, 4f), false) } + FlagPoly(subdivide(E1_RED, 4f), true)
    }
}

/**
 * Fundo de pódio: bandeira com o logo Elite repetido (como o painel de uma coletiva), ondulando de leve,
 * com dobras de luz no tecido, refletor no alto e vinheta. Tudo desenhado em código: sem vídeo nem imagem.
 */
@Composable
fun WavingFlagBackdrop(modifier: Modifier = Modifier) {
    val animate = rememberLeagueMotion()
    Canvas(modifier) {
        val t = if (animate) LeagueClock.timeMs.value else 0L
        val k = density
        scale(k, k, pivot = Offset.Zero) { drawFlag(size.width / k, size.height / k, t) }
    }
}

private fun DrawScope.drawFlag(w: Float, h: Float, t: Long) {
    val p5 = (t % 5000L) / 5000f
    val p32 = (t % 3200L) / 3200f
    fun dy(x: Float): Float {
        val e = .55f + .45f * x / w
        return e * (7f * sin(FTAU * (x / 260f - p5)) + 3.5f * sin(FTAU * (x / 110f - p32)))
    }
    val path = Path()

    drawRect(
        Brush.verticalGradient(0f to Color(0xFF1B2112), .55f to Color(0xFF12150D), 1f to Color(0xFF0A0B09), startY = 0f, endY = h),
        size = Size(w, h)
    )

    // faixas olive da bandeira
    for ((y, bh, a) in listOf(Triple(14f, 5f, .55f), Triple(24f, 1.5f, .4f), Triple(h - 60f, 1.5f, .25f))) {
        path.rewind()
        var x = -4f
        while (x <= w + 4f) { if (x == -4f) path.moveTo(x, y + dy(x)) else path.lineTo(x, y + dy(x)); x += 6f }
        x = w + 4f
        while (x >= -4f) { path.lineTo(x, y + bh + dy(x)); x -= 6f }
        path.close()
        drawPath(path, FlagOlive.copy(alpha = a))
    }

    // logos em "step and repeat"
    fun logo(x0: Float, y0: Float, lw: Float, alpha: Float) {
        val s = lw / EliteWordmarkGeometry.VIEW_W
        for (poly in FlagPolys) {
            path.rewind()
            val pts = poly.pts
            for (i in 0 until pts.size / 2) {
                val x = x0 + pts[2 * i] * s
                val y = y0 + pts[2 * i + 1] * s + dy(x)
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path, (if (poly.red) FlagRed else FlagBone).copy(alpha = alpha))
        }
    }
    var row = 0
    while (44f + row * 74f < h) {
        val y = 44f + row * 74f
        var kx = -1
        while (true) {
            val x = kx * 172f + (if (row % 2 == 1) 86f else 0f) + 14f
            if (x > w) break
            logo(x, y, 128f, if (row == 0) .5f else .26f)
            kx++
        }
        row++
    }

    // dobras do tecido (luz/sombra conforme a inclinação da onda)
    var x = 0f
    while (x < w) {
        val s = (dy(x + 1f) - dy(x - 1f)) / 2f
        val a = min(.15f, abs(s) * 1.5f)
        drawRect(
            if (s > 0f) Color(0xFFFFF8E6).copy(alpha = a * .55f) else Color.Black.copy(alpha = a),
            topLeft = Offset(x, 0f), size = Size(3.2f, h)
        )
        x += 3f
    }

    // refletor no alto + vinheta
    drawRect(
        Brush.radialGradient(0f to Color(0xFFF5DC8F).copy(alpha = .28f), 1f to Color(0xFFF5DC8F).copy(alpha = 0f), center = Offset(w / 2f, -10f), radius = 330f),
        size = Size(w, h)
    )
    drawRect(
        Brush.radialGradient(0f to Color.Transparent, .333f to Color.Transparent, 1f to Color.Black.copy(alpha = .6f), center = Offset(w / 2f, h * .45f), radius = h * .75f),
        size = Size(w, h)
    )
}
