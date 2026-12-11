package com.elite.sch.app

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.elite.sch.app.data.local.DatabaseProvider
import com.elite.sch.app.model.StepType
import com.elite.sch.app.model.WorkoutStep
import com.elite.sch.app.service.GarminSync
import com.elite.sch.app.service.ImportedRunStore
import com.elite.sch.app.data.local.entities.PlanEntity
import com.elite.sch.app.data.local.entities.WorkoutEntity
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class GarminSyncTest {
    @Test fun confirmedCompletionUpdatesOnlyTheTargetPlanAndRemovesTheFreeCopy() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val free = DatabaseProvider.getDatabase("livre", app)
        val planDb = DatabaseProvider.getDatabase("plano_5k", app)
        for (db in listOf(free, planDb)) { db.routePointDao().clearAllRoutePoints(); db.workoutLogDao().clearAllLogs(); db.workoutDao().clearAll(); db.planDao().clearAllPlans() }
        val planId = planDb.planDao().insertPlan(PlanEntity(status = "ativo", dataInicio = "2026-12-01", dataFim = "2026-12-31",
            totalSemanas = 4, diasPorSemana = 3, etapaInicial = 1, criadoEm = 123, acceptedAt = 1))
        val workoutId = planDb.workoutDao().insertWorkout(WorkoutEntity(planId = planId, semanaIndex = 1, treinoIndexNaSemana = 1,
            etapaIndex = 1, data = "2026-12-10", titulo = "Treino", resumoEtapa = "Correr", passosJson = "[]", duracaoMinutos = 10, duracaoCorridaMinutos = 10))
        val run = JSONObject().put("id", "c".repeat(64)).put("name", "Corrida").put("deviceName", "Forerunner")
            .put("startTimeSeconds", 1700000000).put("durationSeconds", 600).put("distanceMeters", 1000)
        ImportedRunStore.importRun(app, run, JSONArray(), "garmin", null)
        assertFalse(GarminSync.applyLinked(app, run, JSONArray()))
        assertEquals(WorkoutEntity.STATUS_PLANEJADO, planDb.workoutDao().getWorkoutById(workoutId)!!.status)
        run.put("matchedWorkoutKey", "plano_5k:123:$workoutId")
        assertTrue(GarminSync.applyLinked(app, run, JSONArray()))
        assertTrue(GarminSync.applyLinked(app, run, JSONArray()))
        assertEquals(WorkoutEntity.STATUS_CONCLUIDO, planDb.workoutDao().getWorkoutById(workoutId)!!.status)
        assertEquals(1, planDb.workoutLogDao().getAll().size)
        assertTrue(free.workoutLogDao().getAll().isEmpty())
        ImportedRunStore.importRun(app, run.put("id", "d".repeat(64)), JSONArray(), "health", "Health Connect · Garmin Connect")
        assertTrue(free.workoutLogDao().getAll().isEmpty())
    }
    @Test fun producerMatchesTheSharedBackendFixture() {
        val fixture = JSONObject(File("../functions/contracts/garmin-sync.fixture.json").readText())
        val payload = GarminSync.payload("plano_5k:123:7", "Treino ELITE", "2026-12-20", listOf(
            WorkoutStep(StepType.WARMUP, 300, "Aquecer"), WorkoutStep(StepType.RUN, 600, "Correr", 1000),
            WorkoutStep(StepType.WALK, 60, "Caminhar"), WorkoutStep(StepType.COOLDOWN, 300, "Desaquecer")))
        assertEquals(fixture.getString("key"), payload.getString("key"))
        val expected = fixture.getJSONArray("steps"); val actual = payload.getJSONArray("steps")
        assertEquals(expected.length(), actual.length())
        for (i in 0 until actual.length()) for (key in listOf("intensity", "durationType", "durationValue", "description"))
            assertEquals(expected.getJSONObject(i).get(key), actual.getJSONObject(i).get(key))
    }
    @Test fun repeatedImportsUpdateFreeRunAndPreserveRouteAndNotes() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = DatabaseProvider.getDatabase(DatabaseProvider.MODALIDADE_LIVRE, app)
        db.routePointDao().clearAllRoutePoints(); db.workoutLogDao().clearAllLogs(); db.workoutDao().clearAll()
        val run = JSONObject().put("id", "a".repeat(64)).put("name", "Corrida").put("deviceName", "Forerunner")
            .put("startTimeSeconds", 1700000000).put("durationSeconds", 600).put("distanceMeters", 1000)
        val points = JSONArray().put(JSONObject().put("latitude", -15.0).put("longitude", -56.0).put("timestampMillis", 1700000000000))
        ImportedRunStore.importRun(app, run, points, "garmin", null)
        val first = db.workoutLogDao().getAll().single()
        db.workoutLogDao().updateAnotacoes(first.id, "Minha anotação")
        ImportedRunStore.importRun(app, run.put("distanceMeters", 1100), JSONArray(), "garmin", null)
        val updated = db.workoutLogDao().getAll().single()
        assertEquals(first.id, updated.id); assertEquals(1100.0, updated.distanciaMetros, 0.0)
        assertEquals("Minha anotação", updated.anotacoes)
        assertEquals(1, db.routePointDao().getPointsListForWorkout(updated.workoutId).size)
        assertEquals(0L, db.workoutDao().getWorkoutById(updated.workoutId)!!.planId)
        assertTrue(GarminSync.isRun("TRAIL_RUNNING")); assertFalse(GarminSync.isRun("CYCLING"))
    }
}
