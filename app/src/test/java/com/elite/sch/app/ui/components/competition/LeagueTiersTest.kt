package com.elite.sch.app.ui.components.competition

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LeagueTiersTest {
    @Test fun tierBoundaries() {
        assertEquals("Bronze", LeagueTiers.forElo(0).label)
        assertEquals("Bronze", LeagueTiers.forElo(799).label)
        assertEquals("Prata", LeagueTiers.forElo(800).label)
        assertEquals("Ouro", LeagueTiers.forElo(1284).label)
        assertEquals("Platina", LeagueTiers.forElo(1600).label)
        assertEquals("Diamante", LeagueTiers.forElo(2000).label)
        assertEquals("Elite", LeagueTiers.forElo(2400).label)
        assertEquals("Elite", LeagueTiers.forElo(99999).label)
        assertEquals("Bronze", LeagueTiers.forElo(-5).label)
    }

    @Test fun progressIsInsideCurrentRange() {
        assertEquals(.21f, LeagueTiers.progress(1284), .001f)
        assertEquals(0f, LeagueTiers.progress(1200), .0001f)
        assertEquals(1f, LeagueTiers.progress(3000), .0001f)
    }

    @Test fun nextAndRangeLabels() {
        assertEquals("Platina", LeagueTiers.next(LeagueTiers.forElo(1284))?.label)
        assertEquals(null, LeagueTiers.next(LeagueTiers.forElo(2400)))
        assertEquals("1200 – 1599 pts", LeagueTiers.rangeLabel(LeagueTiers.byName("Ouro")))
        assertEquals("2400+ pts", LeagueTiers.rangeLabel(LeagueTiers.byName("elite")))
    }

    @Test fun nameLookupKeepsOldFallback() {
        assertEquals("Ouro", LeagueTiers.byName("OURO").label)
        assertEquals("Elite", LeagueTiers.byName("qualquer coisa").label)
    }

    @Test fun effectLevelGrowsWithTier() {
        val levels = LeagueTiers.all.map { it.level }
        assertEquals(listOf(1, 2, 3, 4, 5, 6), levels)
        assertTrue(LeagueTiers.all.zipWithNext().all { (a, b) -> a.min < b.min })
    }
}

class PodiumMetalTest {
    @Test fun onlyTopThreeGetAFrame() {
        assertEquals(PodiumMetal.GOLD, PodiumMetal.forPosition(1))
        assertEquals(PodiumMetal.SILVER, PodiumMetal.forPosition(2))
        assertEquals(PodiumMetal.BRONZE, PodiumMetal.forPosition(3))
        assertEquals(null, PodiumMetal.forPosition(4))
        assertEquals(null, PodiumMetal.forPosition(0))
    }

    @Test fun goldHasMoreEffectThanSilverThanBronze() {
        assertTrue(PodiumMetal.GOLD.level > PodiumMetal.SILVER.level)
        assertTrue(PodiumMetal.SILVER.level > PodiumMetal.BRONZE.level)
        assertTrue(PodiumMetal.GOLD.studs > PodiumMetal.SILVER.studs)
    }
}
