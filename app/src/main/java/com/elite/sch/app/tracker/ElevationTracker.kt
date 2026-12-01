package com.elite.sch.app.tracker

import kotlin.math.roundToInt

/**
 * Altitude e ganho de elevação a partir da altitude do GPS do aparelho. Lógica pura (sem Android), testável na JVM.
 *
 * A altitude do GPS oscila bem mais que a do mapa de terreno (vários metros parado), então:
 *  1. amostras inválidas (nulas, NaN, fora de -500..9000 m) são ignoradas;
 *  2. a altitude exibida é a média móvel das últimas [WINDOW] amostras;
 *  3. o ganho só soma subidas maiores que [GAIN_THRESHOLD_METERS] em relação a um ponto de referência
 *     (histerese): oscilações menores que isso não contam como subida nem como descida.
 *
 * O mesmo cálculo serve ao vivo ([add]) e depois da corrida ([gainOf], usado no compartilhamento).
 */
class ElevationTracker {

    companion object {
        const val WINDOW = 5
        const val GAIN_THRESHOLD_METERS = 2.0
        private const val MIN_VALID = -500.0
        private const val MAX_VALID = 9000.0

        fun isValid(altitude: Double?): Boolean =
            altitude != null && altitude.isFinite() && altitude in MIN_VALID..MAX_VALID

        /** Ganho acumulado (metros inteiros) de uma lista de altitudes em ordem cronológica. */
        fun gainOf(altitudes: List<Double?>): Int {
            val tracker = ElevationTracker()
            altitudes.forEach { tracker.add(it) }
            return tracker.gainMeters
        }
    }

    private val window = ArrayDeque<Double>()
    private var anchor: Double? = null
    private var gain = 0.0

    /** Altitude suavizada atual em metros; null enquanto o GPS não entregou nenhuma altitude válida. */
    var currentAltitudeMeters: Double? = null
        private set

    /** Subida acumulada em metros inteiros. */
    val gainMeters: Int get() = gain.roundToInt()

    fun add(altitude: Double?) {
        if (!isValid(altitude)) return
        window.addLast(altitude!!)
        if (window.size > WINDOW) window.removeFirst()
        val smooth = window.average()
        currentAltitudeMeters = smooth

        val ref = anchor
        if (ref == null) {
            anchor = smooth
            return
        }
        when {
            smooth - ref >= GAIN_THRESHOLD_METERS -> { gain += smooth - ref; anchor = smooth }
            ref - smooth >= GAIN_THRESHOLD_METERS -> anchor = smooth
        }
    }

    fun reset() {
        window.clear()
        anchor = null
        gain = 0.0
        currentAltitudeMeters = null
    }

    /** Altitude atual arredondada, para exibir na tela. */
    fun currentAltitudeRounded(): Int? = currentAltitudeMeters?.roundToInt()
}
