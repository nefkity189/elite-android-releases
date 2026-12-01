package com.elite.sch.app.tracker

/** One source of milestone state for coach and profile announcements. */
class RunAnnouncementTracker {
    data class Settings(val coach: Boolean, val enabled: Boolean, val intervalMeters: Int, val competition: Boolean = false)
    sealed interface Cue {
        data class Distance(val meters: Int) : Cue
        data class Time(val minutes: Long) : Cue
    }
    private var settings: Settings? = null
    private var baseDistance = 0.0
    private var baseSeconds = 0L
    private var lastIndex = 0L

    fun rebase(distance: Double, seconds: Long) {
        baseDistance = distance.takeIf { it.isFinite() && it >= 0 } ?: 0.0
        baseSeconds = seconds.coerceAtLeast(0)
        settings = null
    }

    fun update(distance: Double, seconds: Long, config: Settings): Cue? {
        if (!distance.isFinite() || distance < 0 || seconds < 0) return null
        val timed = config.coach && config.intervalMeters == 0
        val interval = config.intervalMeters.coerceAtLeast(1)
        if (settings != config) {
            if (settings != null) { baseDistance = distance; baseSeconds = seconds }
            lastIndex = if (timed) baseSeconds / 300 else (baseDistance / interval).toLong()
            settings = config
        }
        val index = if (timed) seconds / 300 else (distance / interval).toLong()
        if (index <= lastIndex) return null
        lastIndex = index
        if (config.competition || !config.enabled || (!timed && config.intervalMeters <= 0)) return null
        return if (timed) Cue.Time(index * 5) else Cue.Distance((index * interval).toInt())
    }
}
