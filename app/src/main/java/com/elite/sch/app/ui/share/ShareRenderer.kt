package com.elite.sch.app.ui.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.elite.sch.app.R
import com.elite.sch.app.tracker.KmSplit
import com.elite.sch.app.tracker.KmSplitsCalculator
import com.elite.sch.app.tracker.RouteNormalizer
import com.elite.sch.app.tracker.RoutePointCoord
import com.elite.sch.app.ui.components.ShareCardData
import com.elite.sch.app.ui.components.ShareCardFonts
import com.elite.sch.app.ui.components.EliteWordmarkGeometry
import com.elite.sch.app.ui.components.ShareCardGenerator
import com.elite.sch.app.ui.components.WorkoutFormatters
import java.util.Locale

/**
 * ARQUIVO NOVO. NÃO COMPILADO pelo designer: rode o build e corrija o que o compilador apontar.
 *
 * Ponto de entrada único para PRÉVIA e EXPORTAÇÃO (mesma função => o que o usuário vê é o que sai).
 * - PADRAO  -> chama o ShareCardGenerator.renderShareCard EXISTENTE, sem alterações.
 * - demais  -> desenha em Canvas com fundo transparente (ARGB_8888, sem drawColor).
 *
 * Coordenadas dos modelos transparentes: "unidades" = dp do protótipo. px = unidade * k, k = widthPx / 360.
 * Todos os números vêm de HANDOFF/share-studio/spec (pasta) (medidos no protótipo).
 */

/** Fontes dos modelos novos (os arquivos já existem em res/font). Cai em fonte do sistema se falhar. */
class ShareFonts(
    val display600: Typeface,
    val display500: Typeface,
    val display700: Typeface,
    val body500: Typeface,
    val body600: Typeface
) {
    companion object {
        fun load(context: Context): ShareFonts {
            fun f(id: Int, fallback: Typeface) = try { ResourcesCompat.getFont(context, id) ?: fallback } catch (e: Exception) { fallback }
            return ShareFonts(
                display600 = f(R.font.barlow_condensed_semibold, Typeface.create("sans-serif-condensed", Typeface.BOLD)),
                display500 = f(R.font.barlow_condensed_medium, Typeface.create("sans-serif-condensed", Typeface.NORMAL)),
                display700 = f(R.font.barlow_condensed_bold, Typeface.create("sans-serif-condensed", Typeface.BOLD)),
                body500 = f(R.font.inter_medium, Typeface.DEFAULT),
                body600 = f(R.font.inter_semibold, Typeface.create(Typeface.DEFAULT, Typeface.BOLD))
            )
        }
    }
}

object ShareRenderer {

    fun exportWidthPx(layout: ShareLayout): Int =
        if (layout == ShareLayout.PADRAO) ShareConfig.EXPORT_WIDTH_PADRAO_PX else ShareConfig.EXPORT_WIDTH_PX

    /**
     * @param data dados originais do treino (rota completa).
     * @param hideEnds se true, a rota exibida perde ShareConfig.TRIM_METERS em cada ponta (e some o marcador).
     * @param widthPx largura do bitmap. Exportação: exportWidthPx(layout). Prévia: 360..720.
     * Chamar SEMPRE fora da thread principal.
     */
    fun render(
        context: Context,
        data: ShareCardData,
        layout: ShareLayout,
        ink: ShareInk,
        hideEnds: Boolean,
        widthPx: Int,
        /** Ganho de elevação em metros (ShareElevation). null = não mostra "Elevação". */
        elevationMeters: Int? = null
    ): Bitmap {
        val filtered = ShareCardGenerator.filterRoutePoints(data.routePoints)
        val shownPoints = if (hideEnds) ShareRouteMath.trimEnds(filtered) else filtered
        val shownData = data.copy(routePoints = shownPoints)

        if (layout == ShareLayout.PADRAO) {
            val full = ShareCardGenerator.renderShareCard(shownData, ShareCardFonts.load(context))
            if (widthPx >= full.width) return full
            val h = (full.height * (widthPx / full.width.toFloat())).toInt()
            val scaled = Bitmap.createScaledBitmap(full, widthPx, h, true)
            if (scaled !== full) full.recycle()
            return scaled
        }

        val route = shownPoints.map { RoutePointCoord(it.latitude, it.longitude) }
            .let { RouteNormalizer.simplify(it) }
            .takeIf { it.size >= 2 && ShareCardGenerator.calculateTotalDistanceMeters(it) >= 100.0 }
        val stats = Stats(
            distance = WorkoutFormatters.formatDistance(data.distanceMeters),
            time = WorkoutFormatters.formatTime(data.elapsedSeconds),
            pace = WorkoutFormatters.formatPace(data.distanceMeters, data.elapsedSeconds),
            elevation = elevationMeters?.let { "$it m" }
        )
        // parciais usam a rota COMPLETA (sem o corte de privacidade)
        val splits: List<KmSplit> =
            if (layout == ShareLayout.PARCIAIS_LISTA) KmSplitsCalculator.calculateSplits(filtered).take(LISTA_MAX_ROWS) else emptyList()

        val k = widthPx / ShareConfig.LAYOUT_UNITS_WIDTH
        val hUnits = heightUnits(layout, stats.rows().size, splits.size, route != null)
        val bmp = Bitmap.createBitmap(widthPx, (hUnits * k).toInt(), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp) // sem drawColor: o fundo fica transparente
        val d = Draw(canvas, k, ink, ShareFonts.load(context))
        when (layout) {
            ShareLayout.ROTA -> drawRota(d, stats, route, !hideEnds)
            ShareLayout.DISTANCIA -> drawDistancia(d, stats)
            ShareLayout.FAIXA -> drawFaixa(d, stats)
            ShareLayout.PARCIAIS -> drawParciais(d, stats, data, filtered)
            ShareLayout.MISSAO -> drawMissao(d, stats)
            ShareLayout.LATERAL -> drawLateral(d, stats, route, !hideEnds, true)
            ShareLayout.LATERAL_LIMPO -> drawLateral(d, stats, route, false, false)
            ShareLayout.LISTA_ROTA -> drawLista(d, stats, route, !hideEnds, true)
            ShareLayout.LISTA -> drawLista(d, stats, route, false, false)
            ShareLayout.CENTRO_ROTA -> drawCentro(d, stats, route, true, hUnits)
            ShareLayout.CENTRO -> drawCentro(d, stats, route, false, hUnits)
            ShareLayout.PILULAS -> drawPilulas(d, stats, data.dateText.ifBlank { ShareRouteMath.formatDateBr(System.currentTimeMillis()) })
            ShareLayout.PARCIAIS_LISTA -> drawParciaisLista(d, splits)
            ShareLayout.PILHA -> drawPilha(d, stats, route)
            ShareLayout.PADRAO -> Unit
        }
        return bmp
    }

    private const val LISTA_MAX_ROWS = 12

    /** Altura (em unidades de 360 de largura) do modelo, já considerando quantas linhas/parciais ele vai mostrar. */
    fun heightUnits(layout: ShareLayout, rowCount: Int, splitCount: Int, hasRoute: Boolean): Float = when (layout) {
        ShareLayout.LISTA_ROTA -> 286f + 20f * rowCount + 14f
        ShareLayout.LISTA -> 52f + 20f * rowCount + 14f
        ShareLayout.CENTRO, ShareLayout.CENTRO_ROTA -> 56f + 64f * rowCount + 8f
        ShareLayout.PILHA -> if (hasRoute) 410f else 276f
        ShareLayout.PARCIAIS_LISTA -> 56f + 18f * maxOf(splitCount, 1) + 16f + 20.2f + 16f
        else -> layout.heightUnits
    }

    // ------------------------------------------------------------------ dados
    private class Stats(val distance: String, val time: String, val pace: String, val elevation: String? = null) {
        /** Linhas de dados na ordem dos cards: Distância, Tempo, Ritmo e (se houver) Elevação. */
        fun rows(): List<Pair<String, String>> = buildList {
            add("Distância" to distance); add("Tempo" to time); add("Ritmo" to pace)
            elevation?.let { add("Elevação" to it) }
        }

        /** "2,66 km" -> ("2,66","km"); "9:27 /km" -> ("9:27","/km"); "— /km" -> ("—","/km") */
        fun split(s: String): Pair<String, String> {
            val i = s.indexOf(' ')
            return if (i < 0) Pair(s, "") else Pair(s.substring(0, i), s.substring(i + 1))
        }
        val distValue get() = split(distance).first
        val distUnit get() = split(distance).second.ifEmpty { "km" }
        val paceValue get() = split(pace).first
        val paceUnit get() = split(pace).second.ifEmpty { "/km" }
    }

    // ------------------------------------------------------------------ helpers de desenho
    private class Draw(val canvas: Canvas, val k: Float, val ink: ShareInk, val fonts: ShareFonts) {
        fun paint(tf: Typeface, sizeUnits: Float, color: Int, align: Paint.Align = Paint.Align.LEFT, shadow: Boolean = true) =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = tf; textSize = sizeUnits * k; this.color = color; textAlign = align
                fontFeatureSettings = "tnum"
                if (shadow && ink.textShadow) setShadowLayer(10f * k, 0f, 1f * k, 0x73000000)
            }

        /**
         * Texto dentro de uma "caixa de linha" CSS: [top] = topo da caixa, [lh] = line-height (unidades).
         * Replica o half-leading do CSS: baseline = top + (lh - (descent - ascent)) / 2 - ascent.
         * Para align RIGHT, x = borda direita; para CENTER, x = centro.
         * [ref] = paint cuja métrica define a linha de base (use o paint do número para alinhar a unidade menor na mesma linha).
         */
        fun text(s: String, x: Float, top: Float, lh: Float, p: Paint, ref: Paint = p) {
            val fm = ref.fontMetrics
            val baseline = top * k + (lh * k - (fm.descent - fm.ascent)) / 2f - fm.ascent
            canvas.drawText(s, x * k, baseline, p)
        }

        fun width(s: String, p: Paint) = p.measureText(s) / k

        /** Texto girado -90 graus (lê de baixo para cima). [baseX] = linha de base (x), [startY] = onde o texto COMEÇA (embaixo). */
        fun rotText(s: String, baseX: Float, startY: Float, p: Paint) {
            canvas.save()
            canvas.translate(baseX * k, startY * k)
            canvas.rotate(-90f)
            canvas.drawText(s, 0f, 0f, p)
            canvas.restore()
        }

        /**
         * Logotipo Elite v2 (o mesmo do app: ver EliteWordmark.kt e ShareCardWordmark.kt, guia 05 do pacote do logo).
         * Usa EliteWordmarkGeometry (grade 190 x 48, inclinação já embutida: NÃO aplicar skew/rotate).
         * [w] = largura em unidades (mínimo 72, regra do pacote do logo); altura = w * 48 / 190.
         * Letras na cor da tinta; a barra vermelha é sempre vermelha. Igual a ShareCardWordmark.draw,
         * mas com a sombra de legibilidade da tinta (o original não tem sombra).
         */
        fun logo(x: Float, top: Float, w: Float) {
            val s = w * k / EliteWordmarkGeometry.VIEW_W
            val left = x * k
            val t = top * k
            fun fill(pts: List<Pair<Float, Float>>, color: Int, shadow: Boolean) {
                val path = Path()
                pts.forEachIndexed { i, (px, py) -> if (i == 0) path.moveTo(left + px * s, t + py * s) else path.lineTo(left + px * s, t + py * s) }
                path.close()
                canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = color
                    if (shadow && ink.textShadow) setShadowLayer(10f * k, 0f, 1f * k, 0x73000000)
                })
            }
            with(EliteWordmarkGeometry) {
                fill(E1_BODY, ink.ink, true); fill(L, ink.ink, true); fill(I, ink.ink, true); fill(T, ink.ink, true); fill(E2, ink.ink, true)
                fill(E1_RED, ShareCardColorsRed, false)
            }
        }

        fun line(x1: Float, y1: Float, x2: Float, y2: Float, color: Int, wUnits: Float = 1f) {
            canvas.drawLine(x1 * k, y1 * k, x2 * k, y2 * k, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color; strokeWidth = wUnits * k; style = Paint.Style.STROKE
            })
        }
    }

    private const val ShareCardColorsRed = 0xFFD12B2B.toInt()

    // ------------------------------------------------------------------ rota (modelos transparentes)
    /** Desenha a rota dentro do retângulo (unidades) com halo + traço + marcadores. Sem rota: mensagem. */
    private fun drawRoute(d: Draw, route: List<RoutePointCoord>?, rect: RectF, showMarkers: Boolean, accent: Boolean = false, emptyMessage: Boolean = true) {
        val k = d.k
        if (route == null) {
            if (!emptyMessage) return
            val p = d.paint(d.fonts.body500, 12f, d.ink.inkSub, Paint.Align.CENTER)
            d.text("Sem rota GPS neste treino", rect.centerX(), rect.centerY() - 8f, 16f, p)
            return
        }
        val inset = 8f // espaço para o halo e os marcadores
        val pts = ShareRouteMath.fitRoute(route, (rect.width() - 2 * inset) * k, (rect.height() - 2 * inset) * k)
            .map { Pair((rect.left + inset) * k + it.first, (rect.top + inset) * k + it.second) }
        val path = Path().apply { pts.forEachIndexed { i, p -> if (i == 0) moveTo(p.first, p.second) else lineTo(p.first, p.second) } }
        fun stroke(color: Int, w: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color; style = Paint.Style.STROKE; strokeWidth = w * k
            strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
        }
        d.canvas.drawPath(path, stroke(d.ink.halo, 3.6f))
        d.canvas.drawPath(path, stroke(if (accent) d.ink.accent else d.ink.ink, 2.0f))
        if (showMarkers) {
            val fill = Paint(Paint.ANTI_ALIAS_FLAG)
            pts.first().let { fill.color = d.ink.accent; d.canvas.drawCircle(it.first, it.second, 6f * k, fill); fill.color = Color.WHITE; d.canvas.drawCircle(it.first, it.second, 2.4f * k, fill) }
            pts.last().let { fill.color = ShareCardColorsRed; d.canvas.drawCircle(it.first, it.second, 6f * k, fill); fill.color = Color.WHITE; d.canvas.drawCircle(it.first, it.second, 2.4f * k, fill) }
        }
    }

    // ------------------------------------------------------------------ 1. Rota (360 x 360)
    private fun drawRota(d: Draw, s: Stats, route: List<RoutePointCoord>?, showMarkers: Boolean) {
        d.logo(24f, 21.4f, 100f)
        d.text("Treino concluído", 336f, 26f, 16f, d.paint(d.fonts.body500, 12f, d.ink.inkSub, Paint.Align.RIGHT))
        drawRoute(d, route, RectF(24f, 64f, 336f, 230f), showMarkers)

        val num96 = d.paint(d.fonts.display600, 96f, d.ink.ink)
        d.text(s.distValue, 24f, 248f, 88f, num96)
        val xUnit = 24f + d.width(s.distValue, num96) + 6f
        d.text(s.distUnit, xUnit, 300f, 30f, d.paint(d.fonts.display500, 28f, d.ink.inkSub))

        val label = d.paint(d.fonts.body500, 12f, d.ink.inkSub, Paint.Align.RIGHT)
        val value = d.paint(d.fonts.display600, 28f, d.ink.ink, Paint.Align.RIGHT)
        d.text("Tempo", 336f, 238f, 16f, label); d.text(s.time, 336f, 254f, 30f, value)
        d.text("Ritmo", 336f, 290f, 16f, label); d.text(s.pace, 336f, 306f, 30f, value)
    }

    // ------------------------------------------------------------------ 2. Distância (360 x 240)
    private fun drawDistancia(d: Draw, s: Stats) {
        d.logo(20f, 18.9f, 80f)
        d.text("Treino concluído", 340f, 21f, 16f, d.paint(d.fonts.body500, 12f, d.ink.inkSub, Paint.Align.RIGHT))
        val num128 = d.paint(d.fonts.display600, 128f, d.ink.ink)
        d.text(s.distValue, 20f, 48f, 108f, num128)
        d.text(s.distUnit, 20f + d.width(s.distValue, num128) + 8f, 110f, 38f, d.paint(d.fonts.display500, 36f, d.ink.inkSub))

        val label = d.paint(d.fonts.body500, 12f, d.ink.inkSub)
        val value = d.paint(d.fonts.display600, 28f, d.ink.ink)
        d.text("Tempo", 20f, 174f, 16f, label); d.text(s.time, 20f, 190f, 30f, value)
        val x2 = 20f + maxOf(d.width(s.time, value), d.width("Tempo", label)) + 36f
        d.text("Ritmo", x2, 174f, 16f, label); d.text(s.pace, x2, 190f, 30f, value)
    }

    // ------------------------------------------------------------------ 3. Faixa (360 x 128)
    private fun drawFaixa(d: Draw, s: Stats) {
        val xs = floatArrayOf(16f, 129.7f, 243.3f)
        d.line(116.7f, 16f, 116.7f, 78f, d.ink.inkSub)
        d.line(230.3f, 16f, 230.3f, 78f, d.ink.inkSub)
        val label = d.paint(d.fonts.body500, 12f, d.ink.inkSub)
        val value = d.paint(d.fonts.display600, 38f, d.ink.ink)
        val unit = d.paint(d.fonts.display500, 16f, d.ink.inkSub)
        d.text("Distância", xs[0], 20f, 16f, label); d.text("Tempo", xs[1], 20f, 16f, label); d.text("Ritmo", xs[2], 20f, 16f, label)
        d.text(s.distValue, xs[0], 36f, 44f, value); d.text(s.distUnit, xs[0] + d.width(s.distValue, value) + 4f, 36f, 44f, unit, ref = value)
        d.text(s.time, xs[1], 36f, 44f, value)
        d.text(s.paceValue, xs[2], 36f, 44f, value); d.text(s.paceUnit, xs[2] + d.width(s.paceValue, value) + 4f, 36f, 44f, unit, ref = value)
        d.text("Missão dada é missão cumprida", 16f, 96f, 16f, label)
        d.logo(272f, 94.9f, 72f)
    }

    // ------------------------------------------------------------------ 4. Parciais (360 x 300)
    private fun drawParciais(d: Draw, s: Stats, data: ShareCardData, filteredFull: List<com.elite.sch.app.data.local.entities.RoutePointEntity>) {
        d.logo(20f, 18.9f, 80f)
        d.text("${s.distance} em ${s.time}", 340f, 20f, 18f, d.paint(d.fonts.body600, 13f, d.ink.ink, Paint.Align.RIGHT))

        val splits: List<KmSplit> = KmSplitsCalculator.calculateSplits(filteredFull).take(ShareConfig.MAX_SPLITS)
        if (splits.isEmpty()) {
            d.text("Sem parciais neste treino", 180f, 150f, 16f, d.paint(d.fonts.body500, 12f, d.ink.inkSub, Paint.Align.CENTER))
            return
        }
        val n = splits.size
        val gap = if (n <= 8) 12f else 4f
        val colW = minOf(44f, (320f - gap * (n - 1)) / n).coerceAtLeast(6f)
        val baseY = 255f
        val maxH = 140f
        val fr = ShareRouteMath.paceBarFractions(splits.map { it.paceSeconds })
        val fastest = splits.indices.minByOrNull { splits[it].paceSeconds } ?: 0
        d.line(20f, baseY, 340f, baseY, d.ink.inkSub)
        val valuePaint = d.paint(d.fonts.body600, 13f, d.ink.ink, Paint.Align.CENTER)
        val labelPaint = d.paint(d.fonts.body500, 12f, d.ink.inkSub, Paint.Align.CENTER)
        splits.forEachIndexed { i, sp ->
            val x = 20f + i * (colW + gap)
            val h = maxH * fr[i]
            val bar = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (i == fastest) d.ink.accent else d.ink.ink
                if (sp.isPartial) alpha = 140 // 55%
            }
            val r = 6f * d.k
            val path = Path().apply {
                addRoundRect(RectF(x * d.k, (baseY - h) * d.k, (x + colW) * d.k, baseY * d.k), floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f), Path.Direction.CW)
            }
            d.canvas.drawPath(path, bar)
            if (n <= 8) d.text(ShareRouteMath.shortPace(sp.paceFormatted), x + colW / 2f, baseY - h - 20f, 16f, valuePaint)
            val showLabel = n <= 8 || (sp.kmIndex % 5 == 0) || i == n - 1
            if (showLabel) {
                val txt = if (sp.isPartial) String.format(Locale.forLanguageTag("pt-BR"), "%.2f km", sp.distanceMeters / 1000.0) else "${sp.kmIndex} km"
                d.text(txt, x + colW / 2f, 262f, 18f, labelPaint)
            }
        }
    }

    // ------------------------------------------------------------------ 5. Missão cumprida (360 x 320)
    private fun drawMissao(d: Draw, s: Stats) {
        d.logo(24f, 21.4f, 100f)
        d.text(ShareRouteMath.formatDateBr(System.currentTimeMillis()), 336f, 26f, 16f, d.paint(d.fonts.body500, 12f, d.ink.inkSub, Paint.Align.RIGHT))

        // Carimbo: caixa 322.7 x 154 centrada em (180, 147.05), girada -4 graus. Borda 4, raio 10, vermelha.
        val cx = 180f; val cy = 147.05f
        d.canvas.save()
        d.canvas.rotate(-4f, cx * d.k, cy * d.k)
        val box = RectF((cx - 161.35f + 2f) * d.k, (cy - 77f + 2f) * d.k, (cx + 161.35f - 2f) * d.k, (cy + 77f - 2f) * d.k)
        d.canvas.drawRoundRect(box, 8f * d.k, 8f * d.k, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ShareCardColorsRed; style = Paint.Style.STROKE; strokeWidth = 4f * d.k
        })
        val big = d.paint(d.fonts.display700, 72f, d.ink.ink, Paint.Align.CENTER).apply { letterSpacing = 1f / 72f }
        d.text("MISSÃO", cx, cy - 77f + 14f, 64f, big)
        d.text("CUMPRIDA", cx, cy - 77f + 14f + 64f, 64f, big)
        d.canvas.restore()

        // Linha de números centralizada: [2,66 km] | [25:10] | [9:27 /km], padding lateral 14, divisor 1
        val value = d.paint(d.fonts.display600, 26f, d.ink.ink)
        val unit = d.paint(d.fonts.display500, 16f, d.ink.inkSub)
        class G(val v: String, val u: String) { fun w(d: Draw) = d.width(v, value) + (if (u.isEmpty()) 0f else 4f + d.width(u, unit)) }
        val gs = listOf(G(s.distValue, s.distUnit), G(s.time, ""), G(s.paceValue, s.paceUnit))
        val total = gs.sumOf { (it.w(d) + 28f).toDouble() }.toFloat() + 2f
        var x = 180f - total / 2f
        gs.forEachIndexed { i, g ->
            if (i > 0) { d.line(x, 260f, x, 290f, d.ink.inkSub); x += 1f }
            x += 14f
            d.text(g.v, x, 258f, 34f, value)
            if (g.u.isNotEmpty()) d.text(g.u, x + d.width(g.v, value) + 4f, 258f, 34f, unit, ref = value)
            x += g.w(d) + 14f
        }
    }

    // ====================================================================== modelos inspirados nos cards de referência
    // Todos transparentes e com o logo Elite v2 (Draw.logo). Números em unidades (largura 360).

    // ------------------------------------------------------------------ 6. Lateral / Lateral limpo (360 x 640)
    private fun drawLateral(d: Draw, s: Stats, route: List<RoutePointCoord>?, showMarkers: Boolean, withRoute: Boolean) {
        d.logo(24f, 28f, 100f)
        if (withRoute) drawRoute(d, route, RectF(16f, 190f, 272f, 450f), showMarkers)
        val label = d.paint(d.fonts.body500, 12f, d.ink.inkSub)
        val value = d.paint(d.fonts.display600, 22f, d.ink.ink)
        val labelCol = 64f // largura da coluna do rótulo (no sentido do texto)
        val pitch = 24f    // distância entre linhas (no sentido horizontal da tela)
        val right = 336f   // linha de base da última linha
        fun group(items: List<Pair<String, String>>, startYFor: (Float) -> Float) {
            val len = labelCol + items.maxOf { d.width(it.second, value) }
            val startY = startYFor(len)
            items.forEachIndexed { i, (l, v) ->
                val bx = right - (items.size - 1 - i) * pitch
                d.rotText(l, bx, startY, label)
                d.rotText(v, bx, startY - labelCol, value)
            }
        }
        group(listOf("Distância" to s.distance)) { len -> 28f + len }   // ancorado no topo
        group(listOf("Tempo" to s.time)) { len -> 320f + len / 2f }     // centrado na vertical
        val bottom = buildList { add("Ritmo" to s.pace); s.elevation?.let { add("Elevação" to it) } }
        group(bottom) { 612f }                                          // ancorado embaixo
    }

    // ------------------------------------------------------------------ 7. Lista pontilhada (com rota: 24..336 x altura calculada)
    private fun drawLista(d: Draw, s: Stats, route: List<RoutePointCoord>?, showMarkers: Boolean, withRoute: Boolean) {
        var y: Float
        if (withRoute) {
            drawRoute(d, route, RectF(24f, 12f, 336f, 236f), showMarkers)
            d.logo(24f, 252f, 100f); y = 286f
        } else {
            d.logo(24f, 16f, 100f); y = 52f
        }
        val label = d.paint(d.fonts.body500, 13f, d.ink.ink)
        val value = d.paint(d.fonts.body600, 13f, d.ink.ink, Paint.Align.RIGHT)
        val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = d.ink.inkSub }
        s.rows().forEach { (l, v) ->
            d.text(l, 24f, y, 20f, label)
            d.text(v, 336f, y, 20f, value)
            var x = 24f + d.width(l, label) + 6f
            val end = 336f - d.width(v, value) - 6f
            while (x < end) { d.canvas.drawCircle(x * d.k, (y + 14f) * d.k, 0.7f * d.k, dot); x += 4f }
            y += 20f
        }
    }

    // ------------------------------------------------------------------ 8. Centro / Centro com rota (360 x altura calculada)
    private fun drawCentro(d: Draw, s: Stats, route: List<RoutePointCoord>?, withRoute: Boolean, heightUnits: Float) {
        if (withRoute) drawRoute(d, route, RectF(24f, 44f, 336f, heightUnits - 12f), showMarkers = false, accent = true, emptyMessage = false)
        d.logo(140f, 16f, 80f)
        val label = d.paint(d.fonts.body500, 13f, d.ink.inkSub, Paint.Align.CENTER)
        val value = d.paint(d.fonts.display600, 40f, d.ink.ink, Paint.Align.CENTER)
        var y = 56f
        s.rows().forEach { (l, v) ->
            d.text(l, 180f, y, 16f, label)
            d.text(v, 180f, y + 14f, 44f, value)
            y += 64f
        }
    }

    // ------------------------------------------------------------------ 9. Pílulas (360 x 120)
    private fun drawPilulas(d: Draw, s: Stats, dateText: String) {
        val h = 32f; val gap = 8f
        val tp = d.paint(d.fonts.display500, 16f, d.ink.ink, Paint.Align.CENTER)
        fun up(t: String) = t.uppercase(Locale.forLanguageTag("pt-BR"))
        class Pill(val text: String?, val w: Float) // text == null => pílula do logo
        fun pill(t: String) = Pill(t, d.width(t, tp) + 28f)
        val rows = listOf(
            listOf(Pill(null, 100f), pill(up(dateText))),
            listOf(pill(up("Distância ${s.distance}")), pill(up("Tempo ${s.time}"))),
            listOfNotNull(pill(up("Ritmo ${s.pace}")), s.elevation?.let { pill(up("Elevação $it")) })
        )
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = d.ink.ink; style = Paint.Style.STROKE; strokeWidth = 1.5f * d.k
            if (d.ink.textShadow) setShadowLayer(10f * d.k, 0f, 1f * d.k, 0x73000000)
        }
        var y = 4f
        rows.forEach { row ->
            val total = row.sumOf { it.w.toDouble() }.toFloat() + gap * (row.size - 1)
            var x = 180f - total / 2f
            row.forEach { p ->
                d.canvas.drawRoundRect(
                    RectF((x + 0.75f) * d.k, (y + 0.75f) * d.k, (x + p.w - 0.75f) * d.k, (y + h - 0.75f) * d.k),
                    h / 2f * d.k, h / 2f * d.k, stroke
                )
                if (p.text == null) d.logo(x + 14f, y + (h - 72f * 48f / 190f) / 2f, 72f)
                else d.text(p.text, x + p.w / 2f, y, h, tp)
                x += p.w + gap
            }
            y += h + gap
        }
    }

    // ------------------------------------------------------------------ 10. Parciais por km (lista de barras)
    private fun drawParciaisLista(d: Draw, splits: List<KmSplit>) {
        d.text("Parciais por km", 20f, 14f, 30f, d.paint(d.fonts.display600, 24f, d.ink.ink))
        if (splits.isEmpty()) {
            d.text("Sem parciais neste treino", 20f, 56f, 18f, d.paint(d.fonts.body500, 12f, d.ink.inkSub))
        } else {
            val fr = ShareRouteMath.paceBarFractions(splits.map { it.paceSeconds })
            val fastest = splits.indices.minByOrNull { splits[it].paceSeconds } ?: 0
            val idx = d.paint(d.fonts.body500, 11f, d.ink.inkSub)
            val time = d.paint(d.fonts.body600, 12f, d.ink.ink, Paint.Align.RIGHT)
            splits.forEachIndexed { i, sp ->
                val top = 56f + i * 18f
                d.text("${sp.kmIndex}", 20f, top, 18f, idx)
                val bar = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (i == fastest) d.ink.accent else d.ink.ink
                    if (sp.isPartial) alpha = 140
                }
                val w = 220f * fr[i]
                d.canvas.drawRoundRect(RectF(40f * d.k, (top + 5f) * d.k, (40f + w) * d.k, (top + 13f) * d.k), 4f * d.k, 4f * d.k, bar)
                d.text(ShareRouteMath.shortPace(sp.paceFormatted), 340f, top, 18f, time)
            }
        }
        d.logo(20f, 56f + 18f * maxOf(splits.size, 1) + 16f, 80f)
    }

    // ------------------------------------------------------------------ 11. Pilha (360 x 410, ou 276 sem rota)
    private fun drawPilha(d: Draw, s: Stats, route: List<RoutePointCoord>?) {
        val elev = s.elevation
        val items = listOf("Distância" to s.distance, "Tempo" to s.time, (if (elev != null) "Elevação" to elev else "Ritmo" to s.pace))
        val label = d.paint(d.fonts.body500, 14f, d.ink.inkSub, Paint.Align.CENTER)
        val value = d.paint(d.fonts.display600, 44f, d.ink.ink, Paint.Align.CENTER)
        var y = 8f
        items.forEach { (l, v) ->
            d.text(l, 180f, y, 16f, label)
            d.text(v, 180f, y + 16f, 48f, value)
            y += 70f
        }
        val logoTop: Float
        if (route != null) {
            drawRoute(d, route, RectF(110f, 226f, 250f, 346f), showMarkers = false)
            logoTop = 366f
        } else {
            logoTop = 236f
        }
        d.logo(130f, logoTop, 100f)
    }
}
