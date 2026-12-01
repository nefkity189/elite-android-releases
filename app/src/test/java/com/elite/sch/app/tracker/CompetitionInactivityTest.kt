package com.elite.sch.app.tracker
import org.junit.Assert.*
import org.junit.Test

class CompetitionInactivityTest {
    @Test fun signalLossIsNotInactivity() {
        val policy = CompetitionInactivity()
        policy.record(0, false, true)
        assertFalse(policy.shouldWithdraw(16 * 60_000L))
    }
    @Test fun continuousStationaryFixesExpireAfterFifteenMinutes() {
        val policy = CompetitionInactivity()
        for (at in 0L..900_000L step 2500L) policy.record(at, false, true)
        assertTrue(policy.shouldWithdraw(900_000L))
        assertFalse(policy.shouldWithdraw(940_000L))
        policy.record(942_500L, true, true)
        assertFalse(policy.shouldWithdraw(942_500L))
    }
    @Test fun poorAccuracyBreaksEvidence() {
        val policy = CompetitionInactivity()
        for (at in 0L..600_000L step 2500L) policy.record(at, false, true)
        policy.record(602_500L, false, false)
        for (at in 605_000L..950_000L step 2500L) policy.record(at, false, true)
        assertFalse(policy.shouldWithdraw(950_000L))
    }
}
