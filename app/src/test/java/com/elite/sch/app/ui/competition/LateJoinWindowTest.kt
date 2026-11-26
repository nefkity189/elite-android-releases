package com.elite.sch.app.ui.competition

import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LateJoinWindowTest {
    private val start = 1_800_000_000_000L
    private val five = 5L * 60 * 1000

    @Test fun antesDaLargadaNaoUsaJanela() = assertFalse(isInsideLateJoinWindow(start, start - 1))
    @Test fun naLargadaEntra() = assertTrue(isInsideLateJoinWindow(start, start))
    @Test fun aos459Entra() = assertTrue(isInsideLateJoinWindow(start, start + five - 1_000))
    @Test fun aos500ExatosEntra() = assertTrue(isInsideLateJoinWindow(start, start + five))
    @Test fun aos500e1msNaoEntra() = assertFalse(isInsideLateJoinWindow(start, start + five + 1))

    private fun mission(status: MissionStatus) = DemoMission(
        time = "08:00", distance = CompetitionDistance.K25, status = status,
        participants = 2, id = "ms_2_teste", startsAt = Timestamp(start / 1000L, 0)
    )

    @Test fun missaoEmAndamentoDentroDaJanelaPodeEntrar() =
        assertTrue(mission(MissionStatus.LIVE).canLateJoin(start + 2 * 60_000L))

    @Test fun missaoEmAndamentoAos6MinNaoPodeEntrar() =
        assertFalse(mission(MissionStatus.LIVE).canLateJoin(start + 6 * 60_000L))

    @Test fun missaoEncerradaNaoPodeEntrar() =
        assertFalse(mission(MissionStatus.FINISHED).canLateJoin(start + 2 * 60_000L))

    @Test fun restanteDaJanelaAos2Min() =
        assertEquals(3 * 60_000L, mission(MissionStatus.LIVE).lateJoinRemainingMs(start + 2 * 60_000L))

    @Test fun restanteZeroDepoisDaJanela() =
        assertEquals(0L, mission(MissionStatus.LIVE).lateJoinRemainingMs(start + 6 * 60_000L))
}