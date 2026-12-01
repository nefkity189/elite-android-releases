package com.elite.sch.app

import com.elite.sch.app.tracker.ElevationTracker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ElevationTrackerTest {

    @Test
    fun `sem altitude valida nao mostra nada`() {
        val t = ElevationTracker()
        t.add(null)
        t.add(Double.NaN)
        t.add(99999.0)
        assertNull(t.currentAltitudeMeters)
        assertEquals(0, t.gainMeters)
    }

    @Test
    fun `oscilacao do GPS parado nao vira subida`() {
        val g = ElevationTracker.gainOf(listOf(400.0, 401.2, 399.1, 400.8, 400.0, 399.5, 401.0))
        assertEquals(0, g)
    }

    @Test
    fun `subida constante soma o ganho`() {
        val subida = (0..40).map { 400.0 + it * 0.5 } // sobe 20 m
        val g = ElevationTracker.gainOf(subida)
        assertTrue("ganho=$g", g in 16..20)
    }

    @Test
    fun `descida nao soma ganho e nova subida soma de novo`() {
        val perfil = (0..30).map { 450.0 - it * 0.5 } + (0..30).map { 435.0 + it * 0.5 }
        val g = ElevationTracker.gainOf(perfil)
        assertTrue("ganho=$g", g in 12..15)
    }

    @Test
    fun `amostras nulas no meio sao ignoradas`() {
        val t = ElevationTracker()
        t.add(400.0); t.add(null); t.add(402.0)
        assertNotNull(t.currentAltitudeMeters)
        assertEquals(401.0, t.currentAltitudeMeters!!, 0.001)
    }

    @Test
    fun `reset zera tudo`() {
        val t = ElevationTracker()
        (0..20).forEach { t.add(400.0 + it) }
        t.reset()
        assertNull(t.currentAltitudeMeters)
        assertEquals(0, t.gainMeters)
    }
}
