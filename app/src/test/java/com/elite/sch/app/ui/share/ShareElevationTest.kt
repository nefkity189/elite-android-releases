package com.elite.sch.app.ui.share

import com.elite.sch.app.data.local.entities.RoutePointEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShareElevationTest {

    /** Rota reta de ~5,5 m entre pontos, 2 s entre pontos (2,7 m/s). */
    private fun rota(n: Int, altitude: (Int) -> Double?) = (0 until n).map { i ->
        RoutePointEntity(
            workoutId = 1L,
            latitude = -22.0,
            longitude = -53.0 + i * 0.00005,
            accuracy = 5f,
            timestampMillis = 1_000_000L + i * 2_000L,
            altitude = altitude(i)
        )
    }

    @Test
    fun `corrida antiga sem altitude nao mostra elevacao`() {
        assertNull(ShareElevation.gainMeters(rota(60) { null }, hideEnds = false))
    }

    @Test
    fun `subida de 15 m com altitude do GPS gera ganho`() {
        val gain = ShareElevation.gainMeters(rota(60) { 400.0 + it * 0.25 }, hideEnds = false)
        assertNotNull(gain)
        assertTrue("ganho=$gain", gain!! in 11..15)
    }

    @Test
    fun `altitude so em parte da rota nao mostra elevacao`() {
        assertNull(ShareElevation.gainMeters(rota(60) { if (it < 20) 400.0 + it else null }, hideEnds = false))
    }

    @Test
    fun `terreno plano com ruido de GPS fica em zero`() {
        val ruido = doubleArrayOf(400.0, 401.1, 399.2, 400.7, 399.8, 400.4)
        assertEquals(0, ShareElevation.gainMeters(rota(60) { ruido[it % ruido.size] }, hideEnds = false))
    }
}
