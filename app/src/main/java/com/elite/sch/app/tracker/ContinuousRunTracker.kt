package com.elite.sch.app.tracker

/** Confirmed RUN segments only. Interruptions never join across an unknown interval. */
class ContinuousRunTracker(initialMaximumMeters: Double? = null) {
    var maximumMeters: Double? = initialMaximumMeters?.takeIf { it.isFinite() && it >= 0 }
        private set
    private var running = false
    private var current = 0.0
    private var lastFix: Long? = null
    private var boundary = 0L

    fun setRunning(value: Boolean, elapsedMillis: Long) {
        if (value == running) return
        running = value
        boundary = maxOf(boundary, elapsedMillis)
        current = 0.0
        lastFix = null
    }

    fun acceptedFix(elapsedMillis: Long, distanceAddedMeters: Double) {
        if (!running || elapsedMillis <= boundary) return
        val previous = lastFix
        if (previous != null && elapsedMillis <= previous) return
        if (!distanceAddedMeters.isFinite() || distanceAddedMeters < 0) {
            current = 0.0
            lastFix = null
            boundary = elapsedMillis
            return
        }
        // First fix reanchors: its delta may begin before a pause or WALK→RUN transition.
        current = if (previous == null || elapsedMillis - previous > 30_000) 0.0 else current + distanceAddedMeters
        lastFix = elapsedMillis
        maximumMeters = maxOf(maximumMeters ?: 0.0, current)
    }
}
