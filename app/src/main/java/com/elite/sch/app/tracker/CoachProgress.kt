package com.elite.sch.app.tracker

internal fun coachProgressCue(previous: Long, elapsed: Long, total: Long): String? {
    if (total < 30 || elapsed <= previous) return null
    return when {
        previous < total * 9 / 10 && elapsed >= total * 9 / 10 -> CoachPhrases.finalStretch
        previous < total / 2 && elapsed >= total / 2 -> CoachPhrases.halfway
        else -> null
    }
}
