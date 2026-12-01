package com.elite.sch.app.ui.components.competition

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import com.elite.sch.app.ui.theme.Red
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/** Metais do pódio. `level` = quantidade de camadas de efeito (ouro > prata > bronze). */
enum class PodiumMetal(
    val hi: Color, val base: Color, val lo: Color,
    val studs: Int, val ringWidth: Float, val level: Int, val spinMs: Int, val glintMs: Int
) {
    GOLD(Color(0xFFF5DC8F), Color(0xFFC9A24B), Color(0xFF7A5E1E), 12, 6f, 3, 7000, 2400),
    SILVER(Color(0xFFF2F5F4), Color(0xFFB4BAB8), Color(0xFF6F7775), 10, 5f, 2, 9000, 3400),
    BRONZE(Color(0xFFE3B27F), Color(0xFFB07A4A), Color(0xFF6B4325), 8, 4f, 1, 12000, 4600);

    companion object {
        fun forPosition(position: Int): PodiumMetal? = when (position) { 1 -> GOLD; 2 -> SILVER; 3 -> BRONZE; else -> null }
    }
}

private const val TAU = (2.0 * PI).toFloat()
private val Dash = PathEffect.dashPathEffect(floatArrayOf(3f, 5f))
private val Sparkle = Path().apply {
    for (i in 0 until 8) {
        val r = if (i % 2 == 1) .28f else 1f
        val a = i * PI.toFloat() / 4f
        if (i == 0) moveTo(cos(a) * r, sin(a) * r) else lineTo(cos(a) * r, sin(a) * r)
    }
    close()
}
private val CrownPath = Path().apply {
    moveTo(-13f, 4f); lineTo(-13f, -9f); lineTo(-6.5f, -2f); lineTo(0f, -13f)
    lineTo(6.5f, -2f); lineTo(13f, -9f); lineTo(13f, 4f); close()
}
private val TwinkleAngles = floatArrayOf(-.9f, .5f, 2.4f)

private fun phase(t: Long, period: Int, delay: Int = 0): Float {
    val m = ((t - delay) % period + period) % period
    return m.toFloat() / period
}
private fun wave(p: Float): Float = .5f - .5f * cos(TAU * p)
private fun deg(rad: Float): Float = rad * 180f / PI.toFloat()

/**
 * Moldura de medalha animada em volta do avatar. Ouro: louros, coroa, raios, anel de luz, 12 pedras com
 * luz correndo, 3 faíscas em órbita e 3 reflexos. Prata: duplo anel, 10 pedras, 1 faísca e 2 reflexos.
 * Bronze: anel, 8 pedras, brilho girando e 1 reflexo. `compact` (linhas da lista): só anel, pedras e brilho.
 * Usa o relógio único dos brasões (LeagueClock); sem animação do sistema, desenha o quadro estático.
 */
@Composable
fun MedalFrame(
    metal: PodiumMetal,
    size: Int,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    content: @Composable () -> Unit
) {
    val animate = rememberLeagueMotion()
    val layout = size + if (compact) 6 else 22
    val side = size + if (compact) 22 else 32
    val avatarPx = size.toFloat()
    Box(modifier.size(layout.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.requiredSize(side.dp)) {
            val t = if (animate) LeagueClock.timeMs.value else 0L
            scale(density, density, pivot = Offset.Zero) { drawMedal(metal, avatarPx, compact, animate, t) }
        }
        content()
    }
}

private fun DrawScope.sparkle(x: Float, y: Float, r: Float, rotRad: Float, color: Color) {
    translate(x, y) { rotate(deg(rotRad), Offset.Zero) { scale(r, r, pivot = Offset.Zero) { drawPath(Sparkle, color) } } }
}

private fun DrawScope.drawMedal(m: PodiumMetal, av: Float, compact: Boolean, anim: Boolean, t: Long) {
    val side = av + if (compact) 22f else 32f
    val c = Offset(side / 2f, side / 2f)
    val r = av / 2f + if (compact) 4.5f else 7f
    val w = if (compact) m.ringWidth * .75f else m.ringWidth
    val lv = m.level
    val br = if (anim) wave(phase(t, 3200)) else .5f

    if (!compact) {
        // halo respirando
        val hr = r * (1.7f + .15f * br)
        drawCircle(
            Brush.radialGradient(.33f to m.base.copy(alpha = .4f), 1f to m.base.copy(alpha = 0f), center = c, radius = hr),
            radius = r * 1.8f, center = c
        )
        // raios (ouro)
        if (lv == 3) {
            rotate(if (anim) phase(t, 14000) * 360f else 0f, c) {
                for (i in 0 until 18) {
                    val a = i * TAU / 18f
                    val r2 = r + if (i % 2 == 1) 25f else 32f
                    drawLine(
                        m.hi.copy(alpha = .3f + .25f * br),
                        Offset(c.x + cos(a) * (r + 17f), c.y + sin(a) * (r + 17f)),
                        Offset(c.x + cos(a) * r2, c.y + sin(a) * r2),
                        strokeWidth = 1.6f, cap = StrokeCap.Round
                    )
                }
            }
            // louros (7 folhas de cada lado, balançando)
            val leaf = Brush.verticalGradient(0f to m.hi, 1f to m.lo, startY = -9f, endY = 9f)
            for (sd in intArrayOf(-1, 1)) {
                for (i in 0 until 7) {
                    val a = (.3f + i * .27f) * sd
                    val sway = if (anim) sin(TAU * phase(t, 2600, i * 160)) * .07f else 0f
                    translate(c.x + sin(a) * (r + 8f), c.y + cos(a) * (r + 8f)) {
                        rotate(deg(PI.toFloat() / 2f - a - sd * .45f + sway), Offset.Zero) {
                            drawOval(leaf, topLeft = Offset(-3.4f, -9f), size = Size(6.8f, 18f))
                        }
                    }
                }
            }
        }
    }

    // anel principal metálico girando
    rotate(if (anim) phase(t, m.spinMs) * 360f else 0f, c) {
        drawCircle(
            Brush.sweepGradient(
                0f to m.lo, .12f to m.base, .25f to m.hi, .38f to m.base, .5f to m.lo,
                .62f to m.base, .75f to m.hi, .88f to m.base, 1f to m.lo, center = c
            ),
            radius = r, center = c, style = Stroke(w)
        )
    }
    drawCircle(Color.Black.copy(alpha = .55f), radius = r - w / 2f, center = c, style = Stroke(1f))

    // anel interno tracejado em sentido contrário (prata e ouro)
    if (!compact && lv >= 2) {
        rotate(if (anim) -phase(t, 12000) * 360f else 0f, c) {
            drawCircle(m.hi.copy(alpha = .85f), radius = r - w / 2f - 4f, center = c, style = Stroke(1.4f, pathEffect = Dash))
        }
    }

    // pedras com luz correndo
    val n = m.studs
    val half = if (compact) 1.6f else 2.2f
    for (i in 0 until n) {
        val a = i * TAU / n - PI.toFloat() / 2f
        val p = if (anim) (phase(t, 2400) - i.toFloat() / n + 1f) % 1f else 1f
        val lit = max(0f, 1f - p * 3.2f)
        val pos = Offset(c.x + cos(a) * (r + w / 2f + if (compact) 2.4f else 3.2f), c.y + sin(a) * (r + w / 2f + if (compact) 2.4f else 3.2f))
        rotate(deg(a + PI.toFloat() / 4f), pos) {
            drawRect(
                (if (lit > 0f) m.hi else m.base).copy(alpha = .55f + .45f * lit),
                topLeft = Offset(pos.x - half, pos.y - half), size = Size(half * 2f, half * 2f)
            )
        }
    }

    if (anim) {
        // brilho que gira no anel
        rotate(phase(t, m.glintMs) * 360f, c) {
            drawArc(Color.White.copy(alpha = .85f), 0f, 31.5f, false, Offset(c.x - r, c.y - r), Size(2f * r, 2f * r), style = Stroke(w * .6f, cap = StrokeCap.Round))
        }
        if (!compact) {
            // faíscas em órbita (ouro 3, prata 1)
            val no = if (lv == 3) 3 else if (lv == 2) 1 else 0
            for (i in 0 until no) {
                val a = TAU * phase(t, 5000) + i * TAU / no
                sparkle(c.x + cos(a) * (r + 14f), c.y + sin(a) * (r + 14f), 3.4f, a, m.hi)
            }
            // reflexos em estrela piscando
            for (i in 0 until lv) {
                val p = phase(t, 2200, i * 700)
                val kk = if (p < .5f) p * 2f else (1f - p) * 2f
                val a = TwinkleAngles[i]
                if (kk > 0f) sparkle(c.x + cos(a) * (r + 2f), c.y + sin(a) * (r + 2f), 6f * kk + 1f, kk * .8f, Color.White.copy(alpha = kk))
            }
        }
    }

    // coroa do 1º lugar (substitui a estrelinha)
    if (!compact && lv == 3) {
        val by = if (anim) sin(TAU * phase(t, 2600)) * 1.2f else 0f
        val cy = c.y - r - w - 6f + by
        translate(c.x, cy) {
            drawPath(CrownPath, Brush.verticalGradient(0f to m.hi, 1f to m.lo, startY = -14f, endY = 4f))
            for (px in floatArrayOf(-13f, 0f, 13f)) drawCircle(Red, 2f, Offset(px, if (px != 0f) -9f else -13f))
        }
    }
}
