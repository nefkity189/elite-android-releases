package com.elite.sch.app.ui.share

import com.elite.sch.app.data.local.entities.RoutePointEntity
import com.elite.sch.app.tracker.RoutePointCoord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

/** ARQUIVO NOVO (teste JVM puro). NÃO COMPILADO pelo designer. */
class ShareRouteMathTest {

    /** Rota reta ao longo da latitude, um ponto a cada ~10 m. */
    private fun line(count: Int): List<RoutePointEntity> {
        val dLat = 10.0 / 111_195.0
        return (0 until count).map {
            RoutePointEntity(id = it.toLong(), workoutId = 1, latitude = -23.5 + it * dLat, longitude = -46.6, accuracy = 5f, timestampMillis = it * 3000L)
        }
    }

    @Test
    fun `trimEnds remove cerca de 200 m de cada ponta`() {
        val pts = line(100) // ~990 m
        val trimmed = ShareRouteMath.trimEnds(pts)
        assertTrue("sobrou algo", trimmed.isNotEmpty())
        assertTrue("começa depois do início", trimmed.first().id in 19L..21L)
        assertTrue("termina antes do fim", trimmed.last().id in 78L..80L)
    }

    @Test
    fun `trimEnds devolve vazio quando a rota e curta demais`() {
        assertTrue(ShareRouteMath.trimEnds(line(30)).isEmpty()) // ~290 m < 500 m
        assertTrue(ShareRouteMath.trimEnds(emptyList()).isEmpty())
    }

    @Test
    fun `paceBarFractions mais rapido = 1 e mais lento = 0,30`() {
        val f = ShareRouteMath.paceBarFractions(listOf(538.0, 574.0, 602.0))
        assertEquals(1.0f, f[0], 0.001f)
        assertEquals(0.606f, f[1], 0.01f)
        assertEquals(0.30f, f[2], 0.001f)
    }

    @Test
    fun `paceBarFractions com ritmos iguais devolve tudo 1`() {
        assertEquals(listOf(1f, 1f), ShareRouteMath.paceBarFractions(listOf(300.0, 300.0)))
    }

    @Test
    fun `fitRoute preenche a largura de uma rota larga e mantem a proporcao`() {
        val route = listOf(
            RoutePointCoord(-23.500, -46.640), RoutePointCoord(-23.505, -46.600), RoutePointCoord(-23.502, -46.560)
        )
        val pts = ShareRouteMath.fitRoute(route, 300f, 150f)
        assertEquals(0f, pts.minOf { it.first }, 0.5f)
        assertEquals(300f, pts.maxOf { it.first }, 0.5f)
        assertTrue(pts.all { it.second in 0f..150f })
    }

    @Test
    fun `shortPace e formatDateBr`() {
        assertEquals("5:30", ShareRouteMath.shortPace("05:30"))
        assertEquals("10:02", ShareRouteMath.shortPace("10:02"))
        val ms = Calendar.getInstance().apply { set(2026, Calendar.NOVEMBER, 26, 12, 0, 0) }.timeInMillis
        assertEquals("26 nov 2026", ShareRouteMath.formatDateBr(ms))
    }

    @Test
    fun `elevationGainMeters ignora ruido e soma subidas`() {
        assertEquals(0, ShareRouteMath.elevationGainMeters(listOf(10.0, 10.4, 9.8, 10.3, 10.0)))
        assertEquals(0, ShareRouteMath.elevationGainMeters(emptyList()))
        val subida = (0..20).map { 100.0 + it }               // sobe 20 m
        val gain = ShareRouteMath.elevationGainMeters(subida)
        assertTrue("ganho perto de 20, veio $gain", gain in 18..20)
        val sobeDesce = subida + subida.reversed()            // sobe 20, desce 20: ganho continua ~20
        assertTrue(ShareRouteMath.elevationGainMeters(sobeDesce) in 18..20)
    }
}
