package com.elite.sch.app.data.competition

import org.junit.Assert.*
import org.junit.Test

class CompetitionSessionPolicyTest {
    @Test fun withdrawnOrFinishedOrMissingSessionDoesNotBlockAnotherRace() {
        assertTrue(CompetitionSessionPolicy.isTerminal(true, false, true, 1000, 2000))
        assertTrue(CompetitionSessionPolicy.isTerminal(true, true, false, 1000, 2000))
        assertTrue(CompetitionSessionPolicy.isTerminal(false, false, false, 1000, 2000))
    }
    @Test fun aLiveRaceIsNotExpiredBecauseHeartbeatsStopped() {
        assertFalse(CompetitionSessionPolicy.isTerminal(true, false, false, 1000, 1000 + 30*60_000))
    }
    @Test fun maximumServerDurationAndFutureRaces() {
        assertTrue(CompetitionSessionPolicy.isExpired(1000, 1000 + CompetitionSessionPolicy.MAX_RACE_MS))
        assertFalse(CompetitionSessionPolicy.isExpired(5000, 1000))
        assertFalse(CompetitionSessionPolicy.isExpired(0, Long.MAX_VALUE))
    }
}
