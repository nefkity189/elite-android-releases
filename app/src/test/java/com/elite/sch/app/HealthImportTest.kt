package com.elite.sch.app

import android.app.Application
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.ExerciseSegment
import androidx.health.connect.client.records.metadata.Metadata
import androidx.test.core.app.ApplicationProvider
import com.elite.sch.app.data.local.DatabaseProvider
import com.elite.sch.app.service.GarminSync
import com.elite.sch.app.service.HealthImport
import com.elite.sch.app.service.ImportedRunStore
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class HealthImportTest {
    @Test fun pausedTimeIsNotInventedAsRunningTime() {
        val start = Instant.ofEpochSecond(1700000000)
        val session = ExerciseSessionRecord(startTime = start, startZoneOffset = null, endTime = start.plusSeconds(600), endZoneOffset = null,
            exerciseType = ExerciseSessionRecord.EXERCISE_TYPE_RUNNING, metadata = Metadata.manualEntry(),
            segments = listOf(ExerciseSegment(start.plusSeconds(100), start.plusSeconds(160), ExerciseSegment.EXERCISE_SEGMENT_TYPE_PAUSE)))
        assertEquals(540L, HealthImport.activeSeconds(session))
        assertTrue(HealthImport.isImportable(session))
    }
    @Test fun onlyUnlockedVisiblePlanModesCanBeExported() {
        assertFalse(GarminSync.eligibleMode("livre", true, emptySet()))
        assertTrue(GarminSync.eligibleMode("plano_5k", true, emptySet()))
        assertFalse(GarminSync.eligibleMode("plano_21k", true, emptySet()))
        assertTrue(GarminSync.eligibleMode("plano_21k", true, setOf("plano_21k")))
        assertFalse(GarminSync.eligibleMode("plano_21k", false, setOf("plano_21k")))
    }
    @Test fun garminAndHealthConnectCopiesShareOneFreeRunWithoutLosingAliases() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = DatabaseProvider.getDatabase("livre", app)
        DatabaseProvider.paidModalities.forEach { mode ->
            val planned = DatabaseProvider.getDatabase(mode, app)
            planned.routePointDao().clearAllRoutePoints(); planned.workoutLogDao().clearAllLogs()
            planned.workoutDao().clearAll(); planned.planDao().clearAllPlans()
        }
        db.routePointDao().clearAllRoutePoints(); db.workoutLogDao().clearAllLogs(); db.workoutDao().clearAll()
        val run = JSONObject().put("id", "a".repeat(64)).put("name", "Corrida").put("deviceName", "Forerunner")
            .put("startTimeSeconds", 1700000000).put("durationSeconds", 600).put("distanceMeters", 1000)
        ImportedRunStore.importRun(app, run, JSONArray(), "garmin", null)
        ImportedRunStore.importRun(app, run.put("id", "b".repeat(64)).put("startTimeMillis", 1700000000123), JSONArray(), "health", "Health Connect · Garmin Connect")
        assertEquals(1, db.workoutLogDao().getAll().size)
        assertEquals(1700000000123L, db.workoutLogDao().getAll().single().sessionStartMillis)
        assertEquals(db.workoutDao().getImportedWorkout("garmin:${"a".repeat(64)}")!!.id,
            db.workoutDao().getImportedWorkout("health:${"b".repeat(64)}")!!.id)
        ImportedRunStore.importRun(app, run.put("distanceMeters", 1100), JSONArray(), "health", "Health Connect · Garmin Connect")
        assertEquals(1, db.workoutLogDao().getAll().size)
        assertEquals(1100.0, db.workoutLogDao().getAll().single().distanciaMetros, 0.0)
    }
}
