package com.elite.sch.app.worker

import com.elite.sch.app.data.local.entities.WorkoutLogEntity
import org.junit.Assert.*
import org.junit.Test

class HealthSessionTimesTest {
    @Test fun routeContainsOnlyRealOrderedPointsInsideTheSession() {
        fun point(time: Long, lat: Double = -15.0) = com.elite.sch.app.data.local.entities.RoutePointEntity(
            workoutId = 1, latitude = lat, longitude = -56.0, accuracy = 5f, timestampMillis = time)
        val route = healthRoute(listOf(point(1500), point(1100), point(1100), point(900), point(2000), point(1600, 91.0)),
            java.time.Instant.ofEpochMilli(1000), java.time.Instant.ofEpochMilli(2000))!!
        assertEquals(listOf(1100L, 1500L), route.route.map { it.time.toEpochMilli() })
        assertNull(healthRoute(listOf(point(1100)), java.time.Instant.ofEpochMilli(1000), java.time.Instant.ofEpochMilli(2000)))
    }
    private val log = WorkoutLogEntity(workoutId = 1, duracaoSegundos = 600, distanciaMetros = 1000.0, ritmoMedioSegundos = 600.0, esforcoPercebido = 5, finalizadoEm = 2000000)
    @Test fun actualSessionTimesDoNotMoveWhenSummaryIsSavedLater() {
        val (start, end) = healthSessionTimes(log.copy(sessionStartMillis = 1000000, sessionEndMillis = 1700000))
        assertEquals(1000000L, start.toEpochMilli())
        assertEquals(1700000L, end.toEpochMilli())
    }
    @Test fun oldLogsStillExportWithTheAvailableTime() {
        val (start, end) = healthSessionTimes(log)
        assertEquals(1400000L, start.toEpochMilli())
        assertEquals(2000000L, end.toEpochMilli())
    }
    @Test(expected = IllegalArgumentException::class) fun refusesInvertedTimes() {
        healthSessionTimes(log.copy(sessionStartMillis = 2000001, sessionEndMillis = 2000000))
    }
}
