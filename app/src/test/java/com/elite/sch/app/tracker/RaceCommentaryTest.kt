package com.elite.sch.app.tracker

import com.elite.sch.app.data.competition.OnlineMissionResult
import com.google.firebase.Timestamp
import org.junit.Assert.*
import org.junit.Test

class RaceCommentaryTest {
    private val now = 1_800_000_000_000L
    private fun runner(id: String, km: Double) = OnlineMissionResult(id,id,120,null,
        startedAt=Timestamp((now-120_000)/1000,0),progressKm=km,updatedAt=Timestamp(now/1000,0))
    @Test fun leaderHearsTheSecondRunnersGap() {
        val text = RaceCommentary.milestone("me",1000,2500,listOf(runner("me",0.99),runner("other",0.8)),now)!!
        assertTrue(text.contains("Você lidera")); assertTrue(text.contains("segundo colocado vem a cerca de 200 metros atrás"))
    }
    @Test fun secondRunnerKeepsSecondPlaceAfterWinnerFinishes() {
        val text = RaceCommentary.milestone("me",2000,2500,listOf(runner("winner",2.5).copy(finishedAt=Timestamp(now/1000,0)),runner("me",2.0)),now)!!
        assertTrue(text.contains("segundo lugar")); assertFalse(text.contains("Você lidera"))
    }
    @Test fun staleOpponentDoesNotProduceAFakePreciseGap() {
        val text = RaceCommentary.milestone("me",1000,2500,listOf(runner("me",1.0),runner("other",0.8).copy(updatedAt=Timestamp((now-60_000)/1000,0))),now)!!
        assertTrue(text.contains("sem atualização recente")); assertFalse(text.contains("200 metros atrás"))
    }
}
