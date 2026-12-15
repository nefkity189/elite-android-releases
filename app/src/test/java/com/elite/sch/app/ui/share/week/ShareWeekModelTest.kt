package com.elite.sch.app.ui.share.week

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

class ShareWeekModelTest {
    private val zone: ZoneId = ZoneOffset.UTC

    private fun run(date: LocalDate, km: Double, id: Long = date.toEpochDay(), modality: String = "livre") =
        WeekRunRef(modality, id, id, date.atTime(8, 0).toInstant(ZoneOffset.UTC).toEpochMilli(), km * 1000, (km * 360).toLong(), 360.0)

    // 2026-12-07 é segunda-feira
    private val mon = LocalDate.of(2026, 12, 7)

    @Test fun `semana em curso nunca aparece`() {
        val runs = listOf(run(mon.plusDays(1), 5.8), run(mon.plusDays(4), 7.1))
        for (offset in 0..6L) assertTrue("hoje = segunda+$offset", ShareWeekRules.completedWeeks(runs, mon.plusDays(offset), zone).isEmpty())
    }

    @Test fun `na segunda seguinte a semana encerrada aparece`() {
        val runs = listOf(run(mon.plusDays(1), 5.8), run(mon.plusDays(4), 7.1), run(mon.plusDays(5), 7.0))
        val weeks = ShareWeekRules.completedWeeks(runs, mon.plusDays(7), zone)
        assertEquals(1, weeks.size)
        assertEquals(mon, weeks[0].start); assertEquals(3, weeks[0].runs.size)
        assertEquals(19.9, weeks[0].km, 1e-9); assertEquals(3, weeks[0].activeDays(zone))
    }

    @Test fun `semanas anteriores ficam disponiveis, a mais recente primeiro`() {
        val runs = listOf(run(mon.minusDays(6), 3.0), run(mon.plusDays(2), 4.0), run(mon.plusDays(14), 5.0))
        val weeks = ShareWeekRules.completedWeeks(runs, mon.plusDays(14), zone)
        assertEquals(listOf(mon, mon.minusDays(7)), weeks.map { it.start })
    }

    @Test fun `corridas de modalidades diferentes somam na mesma semana`() {
        val runs = listOf(run(mon, 2.5, 1, "plano_2_5k"), run(mon.plusDays(2), 5.0, 1, "plano_5k"), run(mon.plusDays(3), 10.0, 1, "plano_10k"))
        val w = ShareWeekRules.completedWeeks(runs, mon.plusDays(8), zone).single()
        assertEquals(3, w.runs.size); assertEquals(3, w.runs.map { it.key }.distinct().size)   // mesmo logId, bancos diferentes
    }

    @Test fun `corrida minuscula nao conta`() {
        val runs = listOf(run(mon, 0.05))
        assertTrue(ShareWeekRules.completedWeeks(runs, mon.plusDays(8), zone).isEmpty())
    }

    @Test fun `no maximo 7 cartoes e em ordem cronologica`() {
        val runs = (0 until 10).map { run(mon.plusDays((it % 7).toLong()), 1.0 + it, id = it.toLong()) }
        val w = ShareWeekRules.completedWeeks(runs, mon.plusDays(8), zone).single()
        val cards = ShareWeekRules.cardRuns(w)
        assertEquals(7, cards.size)
        assertEquals(cards.sortedBy { it.finishedAtMillis }, cards)
        assertFalse(cards.any { it.distanceMeters < 4000 })   // as 3 menores (1, 2, 3 km) ficam de fora
    }

    @Test fun `rotulos da semana`() {
        val w = WeekSummary(mon, emptyList())
        assertEquals("7-13 DEZ", ShareWeekRules.rangeUpper(w)); assertEquals("7 a 13 de dez", ShareWeekRules.rangeUi(w))
        val cross = WeekSummary(LocalDate.of(2026, 11, 30), emptyList())
        assertEquals("30 NOV-6 DEZ", ShareWeekRules.rangeUpper(cross)); assertEquals("30 de nov a 6 de dez", ShareWeekRules.rangeUi(cross))
        assertEquals("TER 8", ShareWeekRules.dayLabel(LocalDate.of(2026, 12, 8)))
        assertEquals("1h05", ShareWeekRules.fmtDuration(3900)); assertEquals("32min", ShareWeekRules.fmtDuration(1920))
        assertEquals("11:08/km", ShareWeekRules.fmtPace(668.0)); assertEquals("--", ShareWeekRules.fmtPace(null))
    }

    @Test fun `linha do tempo bate com a referencia de 3 dias e 3 corridas`() {
        val t = WeekTimeline(3, 3)
        assertEquals(13.35f, t.duration, 0.1f)                 // referência: 13,47 s
        assertEquals(3.9f, t.cards0, 0.1f)
        assertTrue(t.chip(0) < t.chip(1) && t.chip(1) < t.chip(2) && t.chip(2) < t.calEnd && t.calEnd < t.cards0 && t.cards0 < t.out0)
        assertEquals(Math.ceil(t.duration * 30.0).toInt(), t.frameCount)
    }

    @Test fun `uma corrida e sete corridas geram linhas do tempo validas`() {
        val one = WeekTimeline(1, 1); val seven = WeekTimeline(7, 7)
        assertTrue(one.duration in 7.5f..10f); assertTrue(seven.duration in 18f..25f)
    }
}
