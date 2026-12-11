package com.elite.sch.app.service

/** Tracks speaking turns without muting other participants. */
internal class RaceVoiceFloor {
    private val waiting = ArrayDeque<String>()
    private val speaking = mutableSetOf<String>()
    var holder: String? = null
        private set

    fun start(uid: String) {
        if (!speaking.add(uid)) return
        if (holder == null) holder = uid else waiting.addLast(uid)
    }

    fun stop(uid: String) {
        speaking.remove(uid)
        waiting.remove(uid)
        if (holder == uid) next()
    }

    fun priority(uid: String) {
        if (uid !in speaking || holder == uid) return
        waiting.remove(uid)
        holder?.let { if (it in speaking) waiting.addFirst(it) }
        holder = uid
    }

    private fun next() {
        holder = null
        while (waiting.isNotEmpty()) {
            val candidate = waiting.removeFirst()
            if (candidate in speaking) { holder = candidate; break }
        }
    }
}
