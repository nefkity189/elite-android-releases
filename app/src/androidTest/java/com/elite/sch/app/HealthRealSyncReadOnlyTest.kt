package com.elite.sch.app

import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.ExerciseRouteResult
import androidx.health.connect.client.records.metadata.DataOrigin
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.elite.sch.app.data.local.DatabaseProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant

/** Explicit device audit: reads existing records only; never fabricates or deletes a run. */
class HealthRealSyncReadOnlyTest {
    @Test fun authorizedLocalRunsExistInHealthConnect() {
        ActivityScenario.launch(MainActivity::class.java).use {
            runBlocking {
                val context = InstrumentationRegistry.getInstrumentation().targetContext
                val client = HealthConnectClient.getOrCreate(context)
                val records = mutableListOf<ExerciseSessionRecord>()
                var token: String? = null
                do {
                    val page = client.readRecords(ReadRecordsRequest(ExerciseSessionRecord::class,
                        TimeRangeFilter.between(Instant.EPOCH, Instant.now()), dataOriginFilter = setOf(DataOrigin(context.packageName)), pageToken = token))
                    records += page.records
                    token = page.pageToken?.takeIf { it.isNotEmpty() }
                } while (token != null)
                var checked = 0
                var maps = 0
                for (mode in DatabaseProvider.allModalities) {
                    val db = DatabaseProvider.getDatabase(mode, context)
                    for (log in db.workoutLogDao().getAll()) {
                        val source = db.workoutDao().getWorkoutById(log.workoutId)?.resumoEtapa.orEmpty()
                        if (source.startsWith("garmin:") || source.startsWith("health:") || log.anotacoes?.contains("garmin:") == true || log.duracaoSegundos <= 0) continue
                        val key = "elite-$mode-${log.id}-${log.finalizadoEm}-session"
                        val matching = records.filter { it.metadata.clientRecordId == key }
                        assertEquals("Native ELITE session must exist exactly once", 1, matching.size)
                        val record = matching.single()
                        assertEquals(log.sessionStartMillis ?: log.finalizadoEm - log.duracaoSegundos * 1000, record.startTime.toEpochMilli())
                        assertEquals(log.sessionEndMillis ?: log.finalizadoEm, record.endTime.toEpochMilli())
                        if (db.routePointDao().getPointsListForWorkout(log.workoutId).count { p -> p.timestampMillis >= record.startTime.toEpochMilli() && p.timestampMillis < record.endTime.toEpochMilli() } >= 2) {
                            assertTrue("Authorized recorded GPS must be present", record.exerciseRouteResult is ExerciseRouteResult.Data)
                            maps++
                        }
                        checked++
                    }
                }
                assertTrue("Audit needs existing native ELITE runs", checked > 0)
                println("HEALTH_REAL_AUDIT nativeRuns=$checked maps=$maps duplicates=0")
            }
        }
    }
}
