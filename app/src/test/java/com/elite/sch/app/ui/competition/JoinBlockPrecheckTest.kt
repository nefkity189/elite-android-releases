package com.elite.sch.app.ui.competition

import com.elite.sch.app.data.competition.OnlineMissionResult
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Date

class JoinBlockPrecheckTest {
    private val start = 1_000_000L
    private val base = DemoMission("12:00", CompetitionDistance.K25, MissionStatus.OPEN, 0, startsAt = Timestamp(Date(start)))

    @Test fun emptyRoomAfterStartIsBlocked() {
        assertEquals(JoinBlockReason.EMPTY_ROOM_EXPIRED, joinBlockFor(base, "u", start))
        assertEquals(JoinBlockReason.EMPTY_ROOM_EXPIRED, joinBlockFor(base, "u", start + DEMO_LATE_JOIN_WINDOW_MS))
        assertEquals(JoinBlockReason.LATE_WINDOW, joinBlockFor(base, "u", start + DEMO_LATE_JOIN_WINDOW_MS + 1))
    }

    @Test fun incompleteParticipantListNeverBlocksReentry() {
        assertNull(joinBlockFor(base.copy(participants = 2), "u", start + DEMO_LATE_JOIN_WINDOW_MS + 1))
    }

    @Test fun existingParticipantCanReenterAfterWindow() {
        val runner = OnlineMissionResult("u", "Atleta", 0, null)
        assertNull(joinBlockFor(base.copy(participants = 1, results = listOf(runner)), "u", start + DEMO_LATE_JOIN_WINDOW_MS + 1))
    }

    @Test fun finishedRaceKeepsResultAccessibleAfterWithdrawal() {
        val runner = OnlineMissionResult("u", "Atleta", 0, null, withdrawnAt = Timestamp(Date(start)))
        assertNull(joinBlockFor(base.copy(status = MissionStatus.FINISHED, participants = 1, results = listOf(runner)), "u", start + 1))
    }

    @Test fun errorsMapToSafeReasons() {
        assertEquals(JoinBlockReason.OFFLINE, java.io.IOException().toJoinBlock().reason)
        assertEquals(JoinBlockReason.IN_OTHER_ROOM, JoinBlockedException(JoinBlockReason.IN_OTHER_ROOM).toJoinBlock().reason)
        assertEquals(JoinBlockReason.OTHER_DEVICE, RuntimeException(JoinBlockedException(JoinBlockReason.OTHER_DEVICE)).toJoinBlock().reason)
        assertEquals(JoinBlockReason.PERMISSION_DENIED, IllegalStateException("detalhe privado").toJoinBlock().reason)
    }

    @Test fun everyReasonHasTextResources() {
        JoinBlockReason.entries.forEach { reason ->
            val prefix = "join_block_${reason.name.lowercase(java.util.Locale.ROOT)}"
            listOf("title", "body", "primary").forEach { suffix ->
                com.elite.sch.app.R.string::class.java.getField("${prefix}_$suffix")
            }
        }
    }
}
