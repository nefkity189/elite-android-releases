package com.elite.sch.app.tracker

/** Only continuous, reliable stationary GPS evidence counts as inactivity. */
class CompetitionInactivity {
    private var stationarySince: Long? = null
    private var lastFix: Long? = null
    fun reset() { stationarySince = null; lastFix = null }
    fun record(at: Long, moving: Boolean, reliable: Boolean) {
        if (lastFix != null && at <= lastFix!!) return
        if (!reliable || moving || lastFix == null || at - lastFix!! > 30_000L) {
            stationarySince = if (reliable && !moving) at else null
        }
        lastFix = if (reliable) at else null
    }
    fun shouldWithdraw(now: Long): Boolean {
        val since = stationarySince ?: return false
        val last = lastFix ?: return false
        return now - last in 0L..30_000L && last - since >= 15 * 60_000L
    }
}
