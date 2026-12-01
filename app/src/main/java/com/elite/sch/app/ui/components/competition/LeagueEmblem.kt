package com.elite.sch.app.ui.components.competition

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import com.elite.sch.app.ui.theme.Red
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// ───────────────────────── Ligas (dados) ─────────────────────────

enum class LeagueTopper { NONE, STAR, GEM, CROWN }

data class LeagueTier(
    val index: Int,
    val key: String,
    val label: String,
    val min: Int,
    val hi: Color,
    val base: Color,
    val lo: Color,
    val chevrons: Int,
    val topper: LeagueTopper
) {
    /** 1..6. Quanto maior, mais camadas de efeito (ver HANDOFF > Motion). */
    val level: Int get() = index + 1
}

/**
 * Faixas de pontos. ATENÇÃO: antes só existiam Bronze (<800), Prata (800), Ouro (1200) e Elite (1600).
 * Platina e Diamante entram entre Ouro e Elite, então a Elite passou de 1600 para 2400.
 * Para ajustar, mude só os `min` abaixo; o resto do app lê esta lista.
 */
object LeagueTiers {
    val all: List<LeagueTier> = listOf(
        LeagueTier(0, "bronze", "Bronze", 0, Color(0xFFE3B27F), Color(0xFFB07A4A), Color(0xFF6B4325), 1, LeagueTopper.NONE),
        LeagueTier(1, "prata", "Prata", 800, Color(0xFFF2F5F4), Color(0xFFB4BAB8), Color(0xFF6F7775), 2, LeagueTopper.NONE),
        LeagueTier(2, "ouro", "Ouro", 1200, Color(0xFFF5DC8F), Color(0xFFC9A24B), Color(0xFF7A5E1E), 3, LeagueTopper.NONE),
        LeagueTier(3, "platina", "Platina", 1600, Color(0xFFD4F5EE), Color(0xFF86BDB3), Color(0xFF3F7A70), 3, LeagueTopper.STAR),
        LeagueTier(4, "diamante", "Diamante", 2000, Color(0xFFDDF2FF), Color(0xFF7FB4DE), Color(0xFF3A6E9E), 3, LeagueTopper.GEM),
        LeagueTier(5, "elite", "Elite", 2400, Color(0xFFFFF8E6), Color(0xFFE7E2D0), Color(0xFF9C9578), 3, LeagueTopper.CROWN)
    )

    fun forElo(elo: Int): LeagueTier = all.lastOrNull { elo >= it.min } ?: all.first()

    fun next(tier: LeagueTier): LeagueTier? = all.getOrNull(tier.index + 1)

    /** Aceita "Ouro", "ouro", "OURO"; nome desconhecido cai na Elite (comportamento antigo do LeagueBadge). */
    fun byName(name: String): LeagueTier =
        all.firstOrNull { it.key == name.trim().lowercase() } ?: all.last()

    /** 0..1 dentro da faixa da liga atual; Elite = 1. */
    fun progress(elo: Int): Float {
        val tier = forElo(elo)
        val next = next(tier) ?: return 1f
        return ((elo - tier.min).toFloat() / (next.min - tier.min).toFloat()).coerceIn(0f, 1f)
    }

    fun rangeLabel(tier: LeagueTier): String {
        val next = next(tier)
        return if (next == null) "${tier.min}+ pts" else "${tier.min} – ${next.min - 1} pts"
    }
}

// ───────────────────────── Geometria (viewBox 160 x 160) ─────────────────────────

private const val BX = 32f
private const val BY = 26f
private const val BW = 96f
private const val BH = 104f
private fun sx(x: Float) = BX + BW * x
private fun sy(y: Float) = BY + BH * y

private val Plate = Color(0xFF0E100B)
private val EaseInOut = CubicBezierEasing(.42f, 0f, .58f, 1f)
private val EaseOut = CubicBezierEasing(0f, 0f, .58f, 1f)
private val GlintEase = CubicBezierEasing(.4f, 0f, .2f, 1f)

private fun polygon(vararg p: Float): Path = Path().apply {
    moveTo(p[0], p[1])
    var i = 2
    while (i < p.size) { lineTo(p[i], p[i + 1]); i += 2 }
    close()
}

private fun starPath(cx: Float, cy: Float, outer: Float, inner: Float, points: Int): Path = Path().apply {
    for (i in 0 until points * 2) {
        val a = -PI.toFloat() / 2f + i * PI.toFloat() / points
        val r = if (i % 2 == 0) outer else inner
        val x = cx + r * cos(a)
        val y = cy + r * sin(a)
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

private fun raysPath(n: Int, r2: Float): Path = Path().apply {
    val r1 = 60f
    val w = .05f
    for (j in 0 until n) {
        val a = j * 2f * PI.toFloat() / n
        moveTo(80f + r1 * cos(a - w), 80f + r1 * sin(a - w))
        lineTo(80f + r2 * cos(a), 80f + r2 * sin(a))
        lineTo(80f + r1 * cos(a + w), 80f + r1 * sin(a + w))
        close()
    }
}

private val ShieldPath = Path().apply {
    moveTo(sx(.5f), sy(.08f)); lineTo(sx(.9f), sy(.22f)); lineTo(sx(.88f), sy(.55f))
    cubicTo(sx(.84f), sy(.77f), sx(.65f), sy(.9f), sx(.5f), sy(.96f))
    cubicTo(sx(.34f), sy(.9f), sx(.15f), sy(.77f), sx(.12f), sy(.55f))
    lineTo(sx(.1f), sy(.22f)); close()
}
private val WingPath = polygon(34f, 58f, 8f, 44f, 16f, 60f, 4f, 64f, 16f, 74f, 8f, 88f, 30f, 84f, 38f, 98f)
private val Rays12 = raysPath(12, 76f)
private val Rays16 = raysPath(16, 78f)
private val TwinkleStar = starPath(0f, 0f, 6f, 1.6f, 4)
private const val TopperY = 54.08f // sy(.27)
private val StarTopper = starPath(80f, TopperY, 11f, 4.6f, 5)
private val GemTopper = polygon(69f, TopperY - 3f, 74f, TopperY - 10f, 86f, TopperY - 10f, 91f, TopperY - 3f, 80f, TopperY + 11f)
private val CrownTopper = polygon(67f, TopperY + 8f, 67f, TopperY - 7f, 74f, TopperY, 80f, TopperY - 10f, 86f, TopperY, 93f, TopperY - 7f, 93f, TopperY + 8f)

private val chevCache = arrayOfNulls<Path>(8)
private fun chevronPaths(n: Int, hasTopper: Boolean): Path {
    val key = n * 2 + if (hasTopper) 1 else 0
    chevCache[key]?.let { return it }
    val cy = .54f + if (hasTopper) .05f else 0f
    val path = Path().apply {
        for (j in 0 until n) {
            val y = cy - .06f + (j - (n - 1) / 2f) * .15f
            moveTo(sx(.29f), sy(y)); lineTo(sx(.5f), sy(y + .12f)); lineTo(sx(.71f), sy(y))
        }
    }
    chevCache[key] = path
    return path
}

private fun phase(t: Long, period: Int, delay: Int = 0): Float {
    val m = ((t - delay) % period + period) % period
    return m.toFloat() / period
}

/** 0 -> 1 -> 0 suave (equivale a ease-in-out indo e voltando). */
private fun wave(p: Float): Float = .5f - .5f * cos(2f * PI.toFloat() * p)

// ───────────────────────── Composable ─────────────────────────

/** Compat: aceita o nome da liga como texto ("Ouro", "elite"...). */
@Composable
fun LeagueEmblem(league: String, modifier: Modifier = Modifier, size: Int = 22, compact: Boolean = size < 56) {
    val tier = remember(league) { LeagueTiers.byName(league) }
    LeagueEmblem(tier, modifier, size, compact)
}

/**
 * Brasão de liga. `compact` (padrão abaixo de 56dp): só escudo, plaqueta, divisas, topper e brilho;
 * sem halo, asas, raios, anéis, faíscas, reflexos e onda. Cheio: todas as camadas da liga (HANDOFF > Motion).
 */
@Composable
fun LeagueEmblem(tier: LeagueTier, modifier: Modifier = Modifier, size: Int = 22, compact: Boolean = size < 56) {
    val animate = rememberLeagueMotion()
    Canvas(modifier.size(size.dp)) {
        val t = if (animate) LeagueClock.timeMs.value else 0L
        if (compact) {
            // recorta o desenho no escudo (x 22..138, y 20..136) para ele ocupar ~83% do quadrado
            val k = this.size.width / 116f
            scale(k, k, pivot = Offset.Zero) { translate(-22f, -20f) { drawEmblem(tier, true, animate, t) } }
        } else {
            val k = this.size.width / 160f
            scale(k, k, pivot = Offset.Zero) { drawEmblem(tier, false, animate, t) }
        }
    }
}

private fun DrawScope.drawEmblem(tier: LeagueTier, compact: Boolean, anim: Boolean, t: Long) {
    val lv = tier.level
    val full = !compact
    val hi = tier.hi
    val base = tier.base
    val lo = tier.lo
    val c = Offset(80f, 80f)
    val body = Brush.verticalGradient(0f to hi, .5f to base, 1f to lo, startY = BY, endY = BY + BH)

    if (full) {
        // halo
        val breathe = lv >= 3
        val k = if (breathe) (if (anim) wave(phase(t, 3200 - lv * 200)) else .6f) else 0f
        val a = if (breathe) .5f + .5f * k else .35f
        val r = (if (breathe) 76f else 70f) * (if (breathe) .94f + .12f * k else 1f)
        drawCircle(
            brush = Brush.radialGradient(listOf(base.copy(alpha = .55f * a), base.copy(alpha = 0f)), center = c, radius = r),
            radius = r, center = c
        )
        // raios (Diamante 12, Elite 16)
        if (lv >= 5) {
            val ang = if (anim) phase(t, if (lv == 5) 14000 else 10000) * 360f else 0f
            rotate(ang, c) { drawPath(if (lv == 5) Rays12 else Rays16, hi.copy(alpha = .7f)) }
        }
        // asas
        if (lv >= 4) {
            drawPath(WingPath, body)
            scale(-1f, 1f, pivot = Offset(80f, 0f)) { drawPath(WingPath, body) }
        }
        // anéis de luz
        if (lv >= 4) {
            val a1 = if (anim) phase(t, if (lv < 6) 6000 else 8000) * 360f else 0f
            rotate(a1, c) {
                drawArc(hi, 0f, 38.8f, false, Offset(12f, 12f), Size(136f, 136f), style = Stroke(2.5f, cap = StrokeCap.Round))
            }
            if (lv == 6) {
                val a2 = if (anim) -phase(t, 5200) * 360f else 0f
                rotate(a2, c) {
                    drawArc(Red, 0f, 27.7f, false, Offset(18f, 18f), Size(124f, 124f), style = Stroke(2f, cap = StrokeCap.Round))
                }
            }
        }
        // contorno pulsante
        if (lv >= 2) {
            val a = if (anim) .35f + .65f * wave(phase(t, 2800)) else .7f
            drawPath(ShieldPath, hi.copy(alpha = a), style = Stroke(5f, join = StrokeJoin.Round))
        }
    }

    val bob = if (full && lv == 6 && anim) 1f + .03f * wave(phase(t, 2600)) else 1f
    scale(bob, bob, pivot = Offset(80f, 78f)) {
        drawPath(ShieldPath, body)
        drawPath(ShieldPath, hi, style = Stroke(2.5f, join = StrokeJoin.Round))
        scale(.8f, .8f, pivot = c) { drawPath(ShieldPath, Plate) }
        drawPath(
            chevronPaths(tier.chevrons, tier.topper != LeagueTopper.NONE), body,
            style = Stroke(7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        when (tier.topper) {
            LeagueTopper.STAR -> drawPath(StarTopper, body)
            LeagueTopper.GEM -> {
                drawPath(GemTopper, body)
                drawLine(Plate, Offset(69f, TopperY - 3f), Offset(91f, TopperY - 3f), strokeWidth = 1f)
            }
            LeagueTopper.CROWN -> drawPath(CrownTopper, body)
            LeagueTopper.NONE -> Unit
        }
        if (lv == 6) {
            drawLine(Red, Offset(sx(.34f), sy(.84f)), Offset(sx(.66f), sy(.84f)), strokeWidth = 4f, cap = StrokeCap.Round)
        }
        // brilho que cruza o escudo (recortado no formato)
        val glint = Brush.horizontalGradient(
            listOf(Color.White.copy(alpha = 0f), Color.White.copy(alpha = .75f), Color.White.copy(alpha = 0f)),
            startX = 20f, endX = 46f
        )
        val gx = if (anim) {
            val p = phase(t, 2600 + (6 - lv) * 350, lv * 180)
            if (p < .45f) -30f + 190f * GlintEase.transform(p / .45f) else 160f
        } else 0f
        clipPath(ShieldPath) {
            translate(gx, 0f) {
                rotate(20f, Offset(33f, 80f)) {
                    drawRect(glint, topLeft = Offset(20f, 10f), size = Size(26f, 140f))
                }
            }
        }
    }

    if (full && anim) {
        // faíscas subindo (Ouro 4 ... Elite 7)
        if (lv >= 3) {
            val xs = floatArrayOf(44f, 62f, 80f, 98f, 116f, 70f, 90f)
            for (j in 0 until (lv + 1).coerceAtMost(7)) {
                val p = phase(t, 2400 + j * 130, j * 340)
                val op = if (p < .15f) p / .15f else 1f - (p - .15f) / .85f
                drawCircle(
                    hi.copy(alpha = op.coerceIn(0f, 1f)),
                    radius = if (j % 2 == 1) 2.2f else 1.6f,
                    center = Offset(xs[j], 124f - 70f * EaseOut.transform(p))
                )
            }
        }
        // reflexos em estrela (Diamante 2, Elite 4)
        if (lv >= 5) {
            val pos = arrayOf(56f to 56f, 106f to 70f, 70f to 100f, 100f to 40f)
            for (j in 0 until (if (lv == 5) 2 else 4)) {
                val p = phase(t, 2200, j * 520)
                val k = EaseInOut.transform(if (p < .5f) p / .5f else (1f - p) / .5f)
                if (k > 0f) {
                    translate(pos[j].first, pos[j].second) {
                        rotate(45f * k, Offset.Zero) {
                            scale(k, k, pivot = Offset.Zero) { drawPath(TwinkleStar, Color.White.copy(alpha = k)) }
                        }
                    }
                }
            }
        }
        // onda de choque (Elite)
        if (lv == 6) {
            val e = EaseOut.transform(phase(t, 3200))
            val s = .7f + .8f * e
            drawCircle(hi, radius = 52f * s, center = c, alpha = .9f * (1f - e), style = Stroke(2.5f * s))
        }
    }
}
