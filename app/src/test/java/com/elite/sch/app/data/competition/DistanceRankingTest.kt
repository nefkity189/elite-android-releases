package com.elite.sch.app.data.competition

import com.elite.sch.app.ui.competition.CompetitionDistance
import org.junit.Assert.*
import org.junit.Test

class DistanceRankingTest {
    @Test fun mixedTotalNeverBecomesADistanceScore() {
        val runner = OnlineRankedUser("id","Runner","MS",90,elo25=30,elo5=60,elo10=0)
        assertEquals(30,runner.pointsFor(CompetitionDistance.K25))
        assertEquals(60,runner.pointsFor(CompetitionDistance.K5))
        assertEquals(0,runner.pointsFor(CompetitionDistance.K10))
        assertEquals("elo25",CompetitionDistance.K25.rankingField())
        assertEquals("elo5",CompetitionDistance.K5.rankingField())
        assertEquals("elo10",CompetitionDistance.K10.rankingField())
    }
}
