package com.elite.sch.app.ui.share

import com.elite.sch.app.data.local.entities.RoutePointEntity
import com.elite.sch.app.tracker.RouteNormalizer
import com.elite.sch.app.tracker.RoutePointCoord
import java.util.Calendar
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * ARQUIVO NOVO. Funções puras (sem Canvas/Context) para poder testar na JVM.
 * NÃO COMPILADO pelo designer.
 */
object ShareRouteMath {

    private fun haversine(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2) * sin(dLon / 2)
        return r * 2 * atan2(sqrt(a), sqrt(1 - a))
    }

    /**
     * Remove [meters] do início e do fim da rota (privacidade).
     * Se a rota for curta demais para sobrar algo útil (menos de 2*meters + 100 m), devolve lista vazia:
     * melhor mostrar "sem rota" do que vazar o ponto de partida.
     * Os pontos devem estar ordenados por tempo (use ShareCardGenerator.filterRoutePoints antes).
     */
    fun trimEnds(points: List<RoutePointEntity>, meters: Double = ShareConfig.TRIM_METERS): List<RoutePointEntity> {
        if (points.size < 2) return emptyList()
        val cumulative = DoubleArray(points.size)
        for (i in 1 until points.size) {
            cumulative[i] = cumulative[i - 1] + haversine(
                points[i - 1].latitude, points[i - 1].longitude,
                points[i].latitude, points[i].longitude
            )
        }
        val total = cumulative.last()
        if (total < 2 * meters + 100.0) return emptyList()
        return points.filterIndexed { i, _ -> cumulative[i] >= meters && cumulative[i] <= total - meters }
    }

    /**
     * Encaixa a rota no retângulo (0,0)-(w,h) mantendo a proporção e centralizando.
     * Usa RouteNormalizer.normalize (existente) e recalcula a caixa útil, porque o normalize
     * devolve a rota dentro de um QUADRADO unitário, o que deixaria rotas largas pequenas demais.
     * Retorna pontos em px relativos ao canto superior esquerdo do retângulo.
     */
    fun fitRoute(points: List<RoutePointCoord>, w: Float, h: Float): List<Pair<Float, Float>> {
        if (points.size < 2) return emptyList()
        val n = RouteNormalizer.normalize(points)
        val minX = n.minOf { it.x }; val maxX = n.maxOf { it.x }
        val minY = n.minOf { it.y }; val maxY = n.maxOf { it.y }
        val bw = max(maxX - minX, 1e-6f)
        val bh = max(maxY - minY, 1e-6f)
        val s = min(w / bw, h / bh)
        val ox = (w - bw * s) / 2f
        val oy = (h - bh * s) / 2f
        return n.map { Pair(ox + (it.x - minX) * s, oy + (it.y - minY) * s) }
    }

    /**
     * Altura relativa (0.30..1.00) de cada barra do modelo Parciais. Ritmo menor (mais rápido) = barra maior.
     * r = (maisLento - ritmo) / (maisLento - maisRapido); altura = 0.30 + 0.70 * r.
     * Se todos os ritmos forem iguais, todas as barras têm 1.0.
     */
    fun paceBarFractions(paces: List<Double>): List<Float> {
        if (paces.isEmpty()) return emptyList()
        val fastest = paces.minOf { it }
        val slowest = paces.maxOf { it }
        val span = slowest - fastest
        if (span < 1e-6) return paces.map { 1f }
        return paces.map { (0.30 + 0.70 * ((slowest - it) / span)).toFloat() }
    }

    /** "5:30" em vez de "05:30" (como no protótipo). */
    fun shortPace(formatted: String): String = if (formatted.startsWith("0") && formatted.length > 1) formatted.drop(1) else formatted

    private val MONTHS = arrayOf("jan", "fev", "mar", "abr", "mai", "jun", "jul", "ago", "set", "out", "nov", "dez")

    /** "26 nov 2026" (determinístico, não depende do ICU do aparelho). */
    fun formatDateBr(millis: Long): String {
        val c = Calendar.getInstance().apply { timeInMillis = millis }
        return "${c.get(Calendar.DAY_OF_MONTH)} ${MONTHS[c.get(Calendar.MONTH)]} ${c.get(Calendar.YEAR)}"
    }

    /**
     * Ganho de elevação (subida acumulada, em metros inteiros) a partir de altitudes amostradas ao longo da rota.
     * 1) suaviza com média móvel de 3 pontos; 2) soma só as subidas, ignorando variações menores que [thresholdM]
     * (ruído). Função pura: testável na JVM. Menos de 2 amostras => 0.
     */
    fun elevationGainMeters(samples: List<Double>, thresholdM: Double = 1.0): Int {
        if (samples.size < 2) return 0
        val smooth = samples.indices.map { i ->
            val a = max(0, i - 1)
            val b = min(samples.lastIndex, i + 1)
            var sum = 0.0
            for (j in a..b) sum += samples[j]
            sum / (b - a + 1)
        }
        var gain = 0.0
        var anchor = smooth[0]
        for (v in smooth) {
            if (v - anchor >= thresholdM) { gain += v - anchor; anchor = v }
            else if (anchor - v >= thresholdM) { anchor = v }
        }
        return gain.roundToInt()
    }
}
