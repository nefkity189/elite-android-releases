package com.elite.sch.app.service

/** Direct ICE gets the first attempt; relay credentials are never requested on a brief network interruption. */
internal class RaceVoiceRecovery {
    private var disconnectedAt: Long? = null
    private var relayRequested = false

    fun connected() { disconnectedAt = null }

    fun needsRelay(nowMillis: Long, failed: Boolean, hasNetwork: Boolean): Boolean {
        if (!hasNetwork || relayRequested) return false
        val since = disconnectedAt ?: nowMillis.also { disconnectedAt = it }
        if (!failed && nowMillis - since < 15000) return false
        relayRequested = true
        return true
    }

    fun newSession() { disconnectedAt = null; relayRequested = false }
}
