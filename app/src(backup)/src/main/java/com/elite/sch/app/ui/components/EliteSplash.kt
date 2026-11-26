package com.elite.sch.app.ui.components

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import com.elite.sch.app.ui.theme.EliteBodyFont
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale as drawScale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import androidx.compose.runtime.getValue
import com.elite.sch.app.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Cores da marca. Não usar tint: a barra do meio é sempre vermelha (exceto versão monocromática). */
object EliteBrand {
    val Bone = Color(0xFFECE8DA)
    val Olive = Color(0xFFA3B565)
    val Red = Color(0xFFD12B2B)
    val Ink = Color(0xFF0A0B09)
}

/** Palavra "ELITE". Fonte: Saira Stencil One em res/font. */
val EliteStencilFont: FontFamily = FontFamily(Font(R.font.saira_stencil_one_regular, FontWeight.Normal))

// Linha do tempo em ms (igual ao protótipo html/elite-splash.html)
private const val T_HOLD = 2800f      // fim da entrada; a saída começa aqui quando o app estiver pronto
private const val T_END = 3100f       // fim da saída
private val Bezier = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)
private val FarTone = Color(0xFF6F735E)
private val FarShoe = Color(0xFF8E1F1F)
private const val BAR_W = 260         // largura da barra de carregamento em dp

private fun seg(t: Float, start: Float, dur: Float, ease: Easing = LinearEasing): Float =
    ease.transform(((t - start) / dur).coerceIn(0f, 1f))

private fun lerpF(a: Float, b: Float, p: Float) = a + (b - a) * p

/** Progresso simulado 0..100 entre 200 e 2500 ms, com ritmo irregular (28% em 0,5 s, 58% em 1,15 s, 86% em 1,8 s). */
private fun loadPct(tv: Float): Float {
    val x = ((tv - 200f) / 2300f).coerceIn(0f, 1f)
    val xs = floatArrayOf(0f, 0.22f, 0.5f, 0.78f, 1f); val ys = floatArrayOf(0f, 28f, 58f, 86f, 100f)
    for (i in 1 until xs.size) if (x <= xs[i]) return lerpF(ys[i - 1], ys[i], (x - xs[i - 1]) / (xs[i] - xs[i - 1]))
    return 100f
}

/** Splash animada. [isReady] devolve true quando o app já pode aparecer (a animação espera até 2,8 s no mínimo). */
@Composable
fun EliteSplash(isReady: () -> Boolean = { true }, onFinished: () -> Unit) {
    val ctx = LocalContext.current
    val reduce = remember {
        Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    val t = remember { Animatable(if (reduce) T_HOLD else 0f) }
    val cycle by rememberInfiniteTransition(label = "run").animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(600, easing = LinearEasing)), label = "cycle",
    )
    LaunchedEffect(Unit) {
        if (reduce) delay(600) else t.animateTo(T_HOLD, tween(T_HOLD.toInt(), easing = LinearEasing))
        while (!isReady()) delay(16)
        if (reduce) onFinished() else { t.animateTo(T_END, tween(300, easing = LinearEasing)); onFinished() }
    }
    val tv = t.value
    val exit = seg(tv, T_HOLD, 300f, FastOutLinearInEasing)
    val tg = seg(tv, 1450f, 500f, FastOutSlowInEasing)
    val glow = seg(tv, 0f, 900f, FastOutSlowInEasing)
    val breath = if (tv > 1200f) (sin(2.0 * PI * (tv - 1200f) / 3200f).toFloat() * 0.5f + 0.5f) else 0f
    val pct = loadPct(tv)

    Box(Modifier.fillMaxSize().background(EliteBrand.Ink)) {
        Box(Modifier.fillMaxSize().alpha(1f - exit).scale(1f + 0.04f * exit)) {
            // brilho oliva atrás do logo (centro da tela)
            Canvas(Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val a = glow * (0.7f + 0.3f * breath)   // v2: alpha 0,168 a 0,24 (era 0,18 a 0,27)
                drawCircle(
                    Brush.radialGradient(listOf(EliteBrand.Olive.copy(alpha = 0.24f * a), Color.Transparent), c, 240.dp.toPx()),
                    radius = 240.dp.toPx(), center = c,
                )
            }
            // logotipo v2 centralizado na tela: wordmark 304 x 76,8 dp + 20 dp + tagline com filetes
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                SplashWordmark(tv)
                Spacer(Modifier.height(20.dp))
                SplashTagline(tg)
            }
            // barra de carregamento com o corredor em cima (0 a 100%)
            val fadeIn = seg(tv, 200f, 300f)
            Column(
                Modifier.align(Alignment.BottomCenter).padding(bottom = 84.dp).width(BAR_W.dp).alpha(fadeIn),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.fillMaxWidth().height(40.dp)) {
                    Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(2.dp).background(Color(0xFF1D2116)))
                    Box(Modifier.align(Alignment.BottomStart).fillMaxWidth(pct / 100f).height(2.dp).background(EliteBrand.Olive))
                    SmallRunner(
                        cycle = if (reduce) -1f else cycle,
                        modifier = Modifier.align(Alignment.BottomStart).offset(x = (BAR_W * pct / 100f - 16f).dp),
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    "${pct.toInt()}%",
                    style = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, letterSpacing = 0.1.em, color = Color(0xFF8F9384)),
                )
            }
        }
    }
}

// ---------------- Corredor pequeno (30x40 dp; figura articulada na grade 200x150, recorte 40,10 a 140,145) ----------------
private fun rot(vx: Float, vy: Float, deg: Float): Offset {
    val r = Math.toRadians(deg.toDouble()); val c = cos(r).toFloat(); val s = sin(r).toFloat()
    return Offset(vx * c - vy * s, vx * s + vy * c) // positivo = horário na tela (igual ao CSS)
}
/** Interpola 4 valores em 0, 25, 50 e 75% do ciclo (voltando ao primeiro), com ease-in-out entre eles. */
private fun kf4(p: Float, v: FloatArray): Float {
    val x = (p % 1f) * 4f; val i = x.toInt() % 4; val f = x - x.toInt(); val e = f * f * (3f - 2f * f)
    return lerpF(v[i], v[(i + 1) % 4], e)
}
/** Vai e volta suave entre a (p=0) e b (p=0,5). */
private fun swing(p: Float, a: Float, b: Float) = lerpF(a, b, (1f - cos(2.0 * PI * p).toFloat()) / 2f)

private val THIGH = floatArrayOf(-50f, -10f, 35f, -5f)
private val SHIN = floatArrayOf(20f, 15f, 40f, 110f)


@Composable
private fun SmallRunner(cycle: Float, modifier: Modifier = Modifier) {
    Canvas(modifier.size(30.dp, 40.dp)) {
        val s = size.height / 135f
        fun P(x: Float, y: Float) = Offset((x - 40f) * s, (y - 10f) * s)
        fun line(c: Color, a: Offset, b: Offset, w: Float) = drawLine(c, P(a.x, a.y), P(b.x, b.y), w * s, StrokeCap.Round)
        val still = cycle < 0f
        val pA = if (still) 0f else cycle
        val pB = (pA + 0.5f) % 1f
        val thA = if (still) -48f else kf4(pA, THIGH); val shA = if (still) 22f else kf4(pA, SHIN)
        val thB = if (still) 32f else kf4(pB, THIGH); val shB = if (still) 55f else kf4(pB, SHIN)
        val arA = if (still) 40f else swing(pA, 40f, -45f); val frA = if (still) -62f else swing(pA, -60f, -90f)
        val arB = if (still) -45f else swing(pB, 40f, -45f); val frB = if (still) -88f else swing(pB, -60f, -90f)
        val dy = if (still) 0f else -3f * (1f - cos(2.0 * PI * pA * 2.0).toFloat()) / 2f
        fun T(o: Offset) = Offset(o.x, o.y + dy)
        val hip = Offset(94f, 72f); val sho = Offset(112f, 38f)
        fun leg(th: Float, sh: Float, body: Color, shoe: Color, wTh: Float, wSh: Float, wShoe: Float) {
            val knee = hip + rot(0f, 32f, th); val ank = knee + rot(0f, 30f, th + sh); val toe = ank + rot(11f, 2f, th + sh)
            line(body, T(hip), T(knee), wTh); line(body, T(knee), T(ank), wSh); line(shoe, T(ank), T(toe), wShoe)
        }
        fun arm(a: Float, f: Float, body: Color, w1: Float, w2: Float) {
            val el = sho + rot(0f, 22f, a); val wr = el + rot(0f, 20f, a + f)
            line(body, T(sho), T(el), w1); line(body, T(el), T(wr), w2)
        }
        arm(arB, frB, FarTone, 9f, 7.5f)
        leg(thB, shB, FarTone, FarShoe, 13f, 9.5f, 7f)
        line(EliteBrand.Bone, T(hip), T(Offset(103f, 55f)), 14f); line(EliteBrand.Bone, T(Offset(103f, 55f)), T(sho), 18f)
        drawCircle(EliteBrand.Bone, 10f * s, P(121f, 23f + dy))
        leg(thA, shA, EliteBrand.Bone, EliteBrand.Red, 14.5f, 10.5f, 8f)
        arm(arA, frA, EliteBrand.Bone, 10f, 8.5f)
    }
}


/** Logotipo v2 (grade 190 x 48), montado peça por peça. Tempos em ms: tabela Motion do HANDOFF (splash). */
@Composable
private fun SplashWordmark(tv: Float) {
    val pSpine = seg(tv, 200f, 450f, Bezier)
    val pTop = seg(tv, 350f, 400f, Bezier)
    val pBottom = seg(tv, 450f, 400f, Bezier)
    val pRed = seg(tv, 750f, 450f, FastOutSlowInEasing)   // cubic-bezier(.4,0,.2,1)
    val pL = seg(tv, 900f, 450f, Bezier)
    val pI = seg(tv, 1000f, 450f, Bezier)
    val pT = seg(tv, 1100f, 450f, Bezier)
    val pE2 = seg(tv, 1200f, 450f, Bezier)
    Canvas(Modifier.width(304.dp).aspectRatio(EliteWordmarkGeometry.VIEW_W / EliteWordmarkGeometry.VIEW_H)) {
        val s = size.width / EliteWordmarkGeometry.VIEW_W
        with(EliteWordmarkGeometry) {
            translate(top = -24.dp.toPx() * (1f - pSpine)) { drawPoly(E1_SPINE, EliteBrand.Bone, s, pSpine) }
            translate(left = -18.dp.toPx() * (1f - pTop)) { drawPoly(E1_TOP, EliteBrand.Bone, s, pTop) }
            translate(left = -18.dp.toPx() * (1f - pBottom)) { drawPoly(E1_BOTTOM, EliteBrand.Bone, s, pBottom) }
            // barra vermelha: cresce da esquerda (borda esquerda da barra: x = 14,45 na grade; meio da altura: y = 23,5)
            drawScale(pRed, 1f, pivot = Offset(14.45f * s, 23.5f * s)) { drawPoly(E1_RED, EliteBrand.Red, s) }
            translate(left = -14.dp.toPx() * (1f - pL)) { drawPoly(L, EliteBrand.Bone, s, pL) }
            translate(left = -14.dp.toPx() * (1f - pI)) { drawPoly(I, EliteBrand.Bone, s, pI) }
            translate(left = -14.dp.toPx() * (1f - pT)) { drawPoly(T, EliteBrand.Bone, s, pT) }
            translate(left = -14.dp.toPx() * (1f - pE2)) { drawPoly(E2, EliteBrand.Bone, s, pE2) }
        }
    }
}

/** Tagline com filetes oliva (45%) dos dois lados, 304 dp de largura. [p] = progresso 0..1 (inicia em 1450 ms, dura 500 ms). */
@Composable
private fun SplashTagline(p: Float) {
    Row(Modifier.width(304.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.weight(1f).height(1.dp)
                .graphicsLayer { scaleX = p; alpha = p; transformOrigin = TransformOrigin(1f, 0.5f) }
                .background(EliteBrand.Olive.copy(alpha = 0.45f)),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            "MISSÃO DADA É MISSÃO CUMPRIDA",
            modifier = Modifier.graphicsLayer { alpha = p; translationY = (1f - p) * 6.dp.toPx() },
            maxLines = 1, softWrap = false,
            style = TextStyle(
                fontFamily = EliteBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 9.sp, lineHeight = 11.sp,
                letterSpacing = 1.6.sp, color = Color(0xFF8F9384),
            ),
        )
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier.weight(1f).height(1.dp)
                .graphicsLayer { scaleX = p; alpha = p; transformOrigin = TransformOrigin(0f, 0.5f) }
                .background(EliteBrand.Olive.copy(alpha = 0.45f)),
        )
    }
}

                