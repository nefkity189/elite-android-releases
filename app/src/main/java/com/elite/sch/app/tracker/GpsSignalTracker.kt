package com.elite.sch.app.tracker

/** Reception quality is independent of whether a fix adds distance. */
class GpsSignalTracker {
    private var lastGoodFix: Long? = null

    fun record(fix: RawFix, now: Long) {
        if (!fix.isMock && fix.latitude.isFinite() && fix.longitude.isFinite() &&
            fix.latitude in -90.0..90.0 && fix.longitude in -180.0..180.0 &&
            fix.accuracy.isFinite() && fix.accuracy > 0 && fix.accuracy <= GpsSession.MAX_ACCURACY_METERS &&
            fix.elapsedRealtimeMillis <= now && now - fix.elapsedRealtimeMillis <= TIMEOUT_MILLIS) {
            lastGoodFix = maxOf(lastGoodFix ?: Long.MIN_VALUE, fix.elapsedRealtimeMillis)
        }
    }

    fun hasSignal(now: Long): Boolean = lastGoodFix?.let { now >= it && now - it <= TIMEOUT_MILLIS } ?: false
    fun reset() { lastGoodFix = null }

    companion object { const val TIMEOUT_MILLIS = 15_000L }
}
