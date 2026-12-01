package com.elite.sch.app.service

import org.junit.Assert.*
import org.junit.Test

class HeartReconnectPolicyTest {
    @Test fun stopsAfterSixConsecutiveFailures() {
        val policy = HeartReconnectPolicy()
        assertEquals(listOf(5000L, 10000L, 15000L, 20000L, 25000L, 30000L), (1..6).map { policy.nextDelay() })
        repeat(10) { assertNull(policy.nextDelay()) }
    }
    @Test fun successfulConnectionsResetTheWholeBudget() {
        val policy = HeartReconnectPolicy()
        repeat(20) {
            assertEquals(5000L, policy.nextDelay())
            policy.reset()
        }
        repeat(6) { assertNotNull(policy.nextDelay()) }
        assertNull(policy.nextDelay())
    }
}
