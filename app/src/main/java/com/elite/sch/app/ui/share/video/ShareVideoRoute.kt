package com.elite.sch.app.ui.share.video

import kotlin.math.cos
import kotlin.math.sqrt

/**
 * Kotlin puro.
 * Rota normalizada para o vídeo: pontos já filtrados (use ShareCardGenerator.filterRoutePoints) e
 * já sem as pontas escondidas se o usuário ligou "Ocultar início e fim" (ShareRouteMath.trimEnds).
 * Posição na reprodução = fração da DISTÂNCIA (igual ao vídeo de referência, velocidade constante).
 */
class ShareVideoRoute(val lat: DoubleArray, val lon: DoubleArray) {
    init { require(lat.size == lon.size && lat.size >= 2) { "Rota precisa de pelo menos 2 pontos." } }

    /** Distância acumulada (m) em cada ponto, aproximação equirretangular (suficiente para fração). */
    val cumulative: DoubleArray = DoubleArray(lat.size).also { c ->
        for (i in 1 until lat.size) {
            val mLat = 111_320.0
            val mLon = 111_320.0 * cos(Math.toRadians((lat[i] + lat[i - 1]) / 2))
            val dy = (lat[i] - lat[i - 1]) * mLat; val dx = (lon[i] - lon[i - 1]) * mLon
            c[i] = c[i - 1] + sqrt(dx * dx + dy * dy)
        }
    }
    val totalMeters: Double get() = cumulative.last()

    /** Ponto (lat, lon) na fração f (0..1) da distância. */
    fun sample(f: Float): Pair<Double, Double> {
        val d = f.coerceIn(0f, 1f) * totalMeters
        var lo = 0; var hi = cumulative.size - 1
        while (hi - lo > 1) { val m = (lo + hi) ushr 1; if (cumulative[m] <= d) lo = m else hi = m }
        val span = (cumulative[hi] - cumulative[lo]).coerceAtLeast(1e-6)
        val k = (d - cumulative[lo]) / span
        return (lat[lo] + (lat[hi] - lat[lo]) * k) to (lon[lo] + (lon[hi] - lon[lo]) * k)
    }

    /** Índice (0-based) do ponto mais próximo abaixo da fração f; usado para desenhar o rastro até o corredor. */
    fun indexAt(f: Float): Int {
        val d = f.coerceIn(0f, 1f) * totalMeters
        var lo = 0; var hi = cumulative.size - 1
        while (hi - lo > 1) { val m = (lo + hi) ushr 1; if (cumulative[m] <= d) lo = m else hi = m }
        return lo
    }
}
