package com.elite.sch.app.ui.share.video

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Linha do tempo do vídeo de compartilhamento. Kotlin puro (sem Android): testável na JVM.
 * Fonte da verdade: proto.html (função render(t)). Todos os tempos em segundos, medidos no vídeo de referência.
 * Coordenadas em "unidades" (dp do protótipo, 360 x 640). px = unidade * K.
 */
object ShareVideoSpec {
    const val UNITS_W = 360f
    const val UNITS_H = 640f
    const val WIDTH_PX = 720
    const val HEIGHT_PX = 1280
    const val K = WIDTH_PX / UNITS_W          // 2 px por unidade
    const val FPS = 30
    const val DURATION = 30.4f
    const val FRAME_COUNT = 912               // DURATION * FPS

    // ---- linha do tempo (s)
    const val RING0 = 2.3f;   const val RING1 = 2.8f          // pulso circular
    const val MARKER = 3.4f                                   // avatar aparece no início da rota
    const val FLY0 = 3.7f;    const val FLY1 = 4.95f          // logo voa do canto inferior esquerdo ao topo direito
    const val CARD_BOTTOM0 = 4.2f; const val CARD_BOTTOM1 = 4.9f
    const val CARD_TOP0 = 4.72f;   const val CARD_TOP1 = 4.95f
    const val CARD_INSET0 = 4.2f;  const val CARD_INSET1 = 4.95f
    const val STAT0 = 5.0f                                    // números entram (esmaecidos)
    const val PLAY0 = 5.3f;   const val PLAY1 = 24.0f         // reprodução da corrida (18,7 s, velocidade constante)
    const val HUD_OUT0 = 25.4f; const val HUD_OUT1 = 25.8f
    const val CARD_OUT0 = 25.7f; const val CARD_OUT1 = 26.25f
    const val ROUTE0 = 26.0f; const val ROUTE1 = 26.4f        // rota branca desenhada
    const val LOGO = 26.4f;   const val TITLE = 26.8f
    const val COUNT0 = 27.0f; const val COUNT1 = 27.6f        // distância sobe de 0 até o total
    const val STATS = 27.4f;  const val NAME = 27.6f
    const val BARS0 = 27.6f;  const val BARS_STEP = 0.05f; const val BARS_DUR = 0.3f

    // ---- layout (unidades)
    const val CARD_X = 21f; const val CARD_Y = 114f; const val CARD_W = 318f; const val CARD_H = 278f; const val CARD_R = 14f
    const val SMALL_LOGO_W = 40f; const val SMALL_LOGO_RIGHT = 21f; const val SMALL_LOGO_Y = 96f
    const val INTRO_LOGO_X = 20f; const val INTRO_LOGO_Y = 429f; const val INTRO_LOGO_W = 128f; const val INTRO_TITLE_Y = 471f
    val STAT_CENTERS_X = floatArrayOf(67f, 180f, 292f)        // Distância, Tempo, Pace
    const val STAT_VALUE_Y = 394f; const val HR_Y = 437f
    const val CHIPS_X = 37.5f; const val CHIPS_Y = 464.5f; const val CHIP_W = 44f; const val CHIP_H = 31f; const val CHIP_GAP = 3f
    const val MARKER_R_FULL = 20f; const val MARKER_R_CARD = 11f
    const val FOLLOW_ZOOM = 0.95f
    // saída
    const val O_LOGO_W = 170f; const val O_LOGO_Y = 109f; const val O_TITLE_Y = 155f; const val O_URL_Y = 174f
    const val O_ROUTE_TOP = 212f; const val O_ROUTE_BOTTOM = 330f
    const val O_NAME_Y = 336f; const val O_DIST_Y = 350f; const val O_STATS_Y = 420f
    val O_STAT_CENTERS_X_WITH_HR = floatArrayOf(73f, 180f, 286f)
    val O_STAT_CENTERS_X_NO_HR = floatArrayOf(120f, 240f)
    const val BARS_TOP = 459f; const val BARS_BASELINE = 38f; const val BAR_W = 31f
    const val BAR_FIRST_X = 52f; const val BAR_STEP_X = 36.5f
    const val BAR_MIN_H = 12.5f; const val BAR_MAX_H = 26.5f

    // ---- easings (iguais ao protótipo)
    fun clamp(x: Float, a: Float, b: Float) = max(a, min(b, x))
    fun seg(t: Float, a: Float, b: Float) = clamp((t - a) / (b - a), 0f, 1f)
    fun lerp(a: Float, b: Float, k: Float) = a + (b - a) * k
    fun ease(k: Float) = 1f - (1f - k).pow(3)
    fun easeIO(k: Float) = if (k < .5f) 4f * k * k * k else 1f - (-2f * k + 2f).pow(3) / 2f
    fun quadOut(k: Float) = 1f - (1f - k) * (1f - k)
}

/** Tudo que o desenhista precisa saber num instante t. Sem dependência de Android. */
data class FrameParams(
    val t: Float,
    // mapa / card (unidades)
    val boxX: Float, val boxY: Float, val boxW: Float, val boxH: Float, val boxRadius: Float,
    val cardProgress: Float,        // 0 = mapa em tela cheia, 1 = card; controla o tamanho do marcador e a moldura
    val mapAlpha: Float,
    val follow: Float,              // 0 = câmera da abertura (área toda), 1 = segue o corredor
    // pulso
    val ringProgress: Float,        // 0..1, 0 = invisível
    val ringScale: Float, val ringAlpha: Float,
    // marcador
    val markerPop: Float,
    // logo e título de abertura
    val introLogoX: Float, val introLogoY: Float, val introLogoScale: Float,
    val introLogoVisible: Boolean, val introTitleAlpha: Float, val smallLogoAlpha: Float,
    // HUD
    val hudAlpha: Float, val hudDimmed: Boolean,
    val playFraction: Float,        // 0..1 (distância e tempo avançam juntos)
    val bubbleKm: Int,              // -1 = nenhuma; senão índice do km (0-based)
    val bubbleAlpha: Float,
    // saída
    val routeReveal: Float, val avatarBack: Float,
    val outLogoAlpha: Float, val outLogoDy: Float, val titleAlpha: Float,
    val countProgress: Float, val distAlpha: Float, val distScale: Float,
    val outStatsAlpha: Float, val nameAlpha: Float,
    val barProgress: FloatArray, // 1 por km (0..1)
) {
    companion object {
        fun at(tIn: Float, kmCount: Int): FrameParams = with(ShareVideoSpec) {
            val t = clamp(tIn, 0f, DURATION)
            val kb = seg(t, CARD_BOTTOM0, CARD_BOTTOM1); val cb = quadOut(kb)
            val ct = ease(seg(t, CARD_TOP0, CARD_TOP1)); val ci = ease(seg(t, CARD_INSET0, CARD_INSET1))
            val cardOut = ease(seg(t, CARD_OUT0, CARD_OUT1))
            val bx = lerp(0f, CARD_X, ci); val by = lerp(0f, CARD_Y, ct)
            val bw = UNITS_W - 2 * bx
            val bh = lerp(UNITS_H, CARD_Y + CARD_H, cb) - by
            val ringK = seg(t, RING0, RING1)
            val fly = easeIO(seg(t, FLY0, FLY1)); val fy = easeIO(seg(t, FLY0 + .05f, FLY1))
            val smallX = UNITS_W - SMALL_LOGO_RIGHT - SMALL_LOGO_W
            val f = seg(t, PLAY0, PLAY1)
            // bolha de km: aparece ao fechar cada km, dura ~1,9 s
            var bKm = -1; var bA = 0f
            for (i in 0 until kmCount) {
                val tEnd = lerp(PLAY0, PLAY1, (i + 1f) / kmCount); val d = t - tEnd
                if (d > -0.05f && d < 1.9f) { bKm = i; bA = if (d < 0.15f) seg(d, -.05f, .15f) else 1f - seg(d, 1.5f, 1.9f) }
            }
            if (t >= CARD_OUT1) bA = 0f
            FrameParams(
                t = t, boxX = bx, boxY = by, boxW = bw, boxH = bh, boxRadius = lerp(0f, CARD_R, ci),
                cardProgress = ci, mapAlpha = 1f - cardOut, follow = ease(seg(t, CARD_INSET1, CARD_INSET1 + .9f)),
                ringProgress = if (ringK in 0.001f..0.999f) ringK else 0f,
                ringScale = .6f + 5f * ringK * ringK,
                ringAlpha = if (ringK <= 0f || ringK >= 1f) 0f else if (ringK < .6f) 1f else 1f - (ringK - .6f) / .4f,
                markerPop = ease(seg(t, MARKER, MARKER + .25f)),
                introLogoX = lerp(INTRO_LOGO_X, smallX, fly), introLogoY = lerp(INTRO_LOGO_Y, SMALL_LOGO_Y, fy),
                introLogoScale = lerp(1f, SMALL_LOGO_W / INTRO_LOGO_W, fly), introLogoVisible = t < FLY1,
                introTitleAlpha = 1f - seg(t, FLY0, FLY0 + .35f),
                smallLogoAlpha = seg(t, FLY1 - .15f, FLY1 + .1f) * (1f - seg(t, HUD_OUT1, HUD_OUT1 + .2f)),
                hudAlpha = seg(t, STAT0, STAT0 + .8f) * (1f - seg(t, HUD_OUT0, HUD_OUT1)),
                hudDimmed = t < PLAY0, playFraction = f, bubbleKm = bKm, bubbleAlpha = bA,
                routeReveal = ease(seg(t, ROUTE0, ROUTE1)), avatarBack = easeIO(seg(t, ROUTE1, ROUTE1 + .4f)),
                outLogoAlpha = seg(t, LOGO, LOGO + .3f), outLogoDy = (1f - ease(seg(t, LOGO, LOGO + .4f))) * -8f,
                titleAlpha = seg(t, TITLE, TITLE + .25f),
                countProgress = ease(seg(t, COUNT0, COUNT1)), distAlpha = seg(t, COUNT0 - .05f, COUNT0 + .1f),
                distScale = .94f + .06f * ease(seg(t, COUNT0, COUNT1)),
                outStatsAlpha = seg(t, STATS, STATS + .4f), nameAlpha = seg(t, NAME, NAME + .25f),
                barProgress = FloatArray(kmCount) { i -> ease(seg(t, BARS0 + i * BARS_STEP, BARS0 + i * BARS_STEP + BARS_DUR)) },
            )
        }
    }
}
