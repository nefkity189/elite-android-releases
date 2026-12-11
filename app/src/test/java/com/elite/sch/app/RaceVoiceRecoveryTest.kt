package com.elite.sch.app

import com.elite.sch.app.service.RaceVoiceRecovery
import org.junit.Assert.*
import org.junit.Test

class RaceVoiceRecoveryTest {
    @Test fun directConnectionHasPriorityAndBriefDropDoesNotUseRelay() {
        val policy = RaceVoiceRecovery()
        assertFalse(policy.needsRelay(0, false, true))
        assertFalse(policy.needsRelay(14000, false, true))
        policy.connected()
        assertFalse(policy.needsRelay(20000, false, true))
        assertTrue(policy.needsRelay(35000, false, true))
        assertFalse(policy.needsRelay(36000, true, true))
    }
    @Test fun offlineIsNotFixedByRelayAndNewSessionCanRecoverAgain() {
        val policy = RaceVoiceRecovery()
        assertFalse(policy.needsRelay(0, true, false))
        assertTrue(policy.needsRelay(1000, true, true))
        policy.newSession()
        assertTrue(policy.needsRelay(2000, true, true))
    }
}
