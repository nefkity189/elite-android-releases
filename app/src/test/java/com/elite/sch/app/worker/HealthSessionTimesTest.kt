package com.elite.sch.app.worker

import com.elite.sch.app.data.local.entities.WorkoutLogEntity
import org.junit.Assert.*
import org.junit.Test

class HealthSessionTimesTest {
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
