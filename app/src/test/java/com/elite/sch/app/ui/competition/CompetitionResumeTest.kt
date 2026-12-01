package com.elite.sch.app.ui.competition

import com.elite.sch.app.data.competition.OnlineMissionResult
import com.elite.sch.app.data.competition.OnlineMission
import com.google.firebase.Timestamp
import org.junit.Assert.*
import org.junit.Test

class CompetitionResumeTest {
    private val runner = OnlineMissionResult("runner", "Runner", 1200, null, startedAt = Timestamp(100, 0))
    private val mission = DemoMission("21:00", CompetitionDistance.K25, MissionStatus.LIVE, 2, results = listOf(runner))

    @Test fun startedRunnerCanResumeWithoutPresentPeers() {
        assertEquals(0, mission.readyRunners(2_000_000))
        assertTrue(mission.canResume("runner"))
        assertFalse(mission.canResume("another-account"))
        assertFalse(mission.canResume(null))
    }

    @Test fun terminalAndNotStartedRunnersCannotResume() {
        for (result in listOf(runner.copy(finishedAt = Timestamp(1300, 0)),
            runner.copy(withdrawnAt = Timestamp(1300, 0)), runner.copy(startedAt = null))) {
            assertFalse(mission.copy(results = listOf(result)).canResume("runner"))
        }
    }

    @Test fun waitingRoomRemainsAvailableForTheServersFiveMinuteWindow() {
        val start = Timestamp(1_800_000_000, 0)
        val room = OnlineMission("room", CompetitionDistance.K25, start, 2, "MS", "America/Campo_Grande")
        assertEquals(MissionStatus.CONFIRMED, room.toDemoMission(start.toDate().time + 75_000).status)
        assertEquals(MissionStatus.NOT_STARTED, room.toDemoMission(start.toDate().time + 300_001).status)
    }

    @Test fun backgroundStartRequiresOwnRegistrationAndTwoPresentRunners() {
        val start=1_800_000_000_000L
        val ready=Timestamp(start/1000,0)
        val own=runner.copy(startedAt=null,readyAt=ready)
        val peer=own.copy(uid="peer")
        val room=mission.copy(startsAt=ready,results=listOf(own,peer))
        assertTrue(room.canAutoStart("runner",start))
        assertFalse(room.canAutoStart("outsider",start))
        assertFalse(room.copy(results=listOf(own)).canAutoStart("runner",start))
        assertFalse(room.canAutoStart("runner",start-1))
        assertFalse(room.canAutoStart("runner",start+300_001))
        assertFalse(room.copy(results=listOf(own.copy(withdrawnAt=ready),peer)).canAutoStart("runner",start))
    }
}
