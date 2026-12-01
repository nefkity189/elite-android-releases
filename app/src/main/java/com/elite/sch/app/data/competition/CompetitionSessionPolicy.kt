package com.elite.sch.app.data.competition

internal object CompetitionSessionPolicy {
    const val MAX_RACE_MS = 3 * 60 * 60_000L
    fun isExpired(startsAt: Long, now: Long): Boolean = startsAt > 0 && now >= startsAt && now - startsAt >= MAX_RACE_MS
    fun isTerminal(exists: Boolean, finished: Boolean, withdrawn: Boolean, startsAt: Long, now: Long): Boolean =
        !exists || finished || withdrawn || isExpired(startsAt, now)
}
