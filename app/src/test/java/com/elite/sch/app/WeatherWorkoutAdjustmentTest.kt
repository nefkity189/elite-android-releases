package com.elite.sch.app

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.elite.sch.app.data.local.*
import com.elite.sch.app.data.local.entities.*
import com.elite.sch.app.generator.AdaptiveEngine
import com.elite.sch.app.model.StepType
import com.elite.sch.app.model.WorkoutStep
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class WeatherWorkoutAdjustmentTest {
    private lateinit var db: AppDatabase
    private lateinit var repo: PlanRepository
    private val today = LocalDate.of(2026, 12, 4)
    private val steps = listOf(WorkoutStep(StepType.WARMUP, 120, "Aqueça"),
        WorkoutStep(StepType.RUN, 600, "Corra"), WorkoutStep(StepType.WALK, 120, "Caminhe"),
        WorkoutStep(StepType.COOLDOWN, 120, "Desacelere"))
    private val plan = PlanEntity(id = 1, modalidade = "plano_5k", status = PlanEntity.STATUS_ATIVO,
        acceptedAt = 1, dataInicio = today.toString(), dataFim = today.plusWeeks(12).toString(),
        totalSemanas = 12, diasPorSemana = 3, etapaInicial = 1)
    private val workout = WorkoutEntity(id = 1, planId = 1, semanaIndex = 1, treinoIndexNaSemana = 1,
        etapaIndex = 1, data = today.toString(), titulo = "Treino original", resumoEtapa = "Original",
        passosJson = WorkoutStepConverter.toJson(steps), duracaoMinutos = 16, duracaoCorridaMinutos = 10)

    @Before fun setup() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Application>(), AppDatabase::class.java)
            .allowMainThreadQueries().build()
        repo = PlanRepository(db, "plano_5k", db.runnerProfileDao(), db.planDao(), db.workoutDao(),
            db.routePointDao(), db.workoutLogDao(), db.activeRunDao())
        db.planDao().insertPlan(plan)
        db.workoutDao().insertWorkouts(listOf(workout, workout.copy(id = 2, data = today.plusDays(1).toString())))
    }
    @After fun close() { db.close() }

    @Test fun onlyTodayRunIsReducedAndUndoRestoresTheExactOriginal() = runBlocking {
        assertTrue(repo.easeTodayForWeather(1, today))
        val actual = WorkoutStepConverter.fromJson(db.workoutDao().getWorkoutById(1)!!.passosJson)
        assertEquals(540, actual[1].durationSeconds)
        listOf(0, 2, 3).forEach { assertEquals(steps[it], actual[it]) }
        assertEquals(workout.copy(id = 2, data = today.plusDays(1).toString()), db.workoutDao().getWorkoutById(2))
        assertEquals(plan, db.planDao().getPlanById(1))
        val adjustment = db.autoAdjustmentDao().getAll().single()
        assertEquals(AdaptiveEngine.REGRA_CLIMA, adjustment.regra)
        assertEquals(0, adjustment.deslocamentoEtapa)
        repo.undoAdjustment(adjustment.id)
        assertEquals(workout, db.workoutDao().getWorkoutById(1))
        assertFalse(db.autoAdjustmentDao().getAll().single().ativo)
    }

    @Test fun strongHeatReducesOnlyRunningByTwentyFivePercentAndCanBeUndone() = runBlocking {
        assertTrue(repo.easeTodayForWeather(1, today, 25))
        val adjusted = db.workoutDao().getWorkoutById(1)!!
        val actual = WorkoutStepConverter.fromJson(adjusted.passosJson)
        assertEquals(450, actual[1].durationSeconds)
        listOf(0, 2, 3).forEach { assertEquals(steps[it], actual[it]) }
        assertTrue(actual[1].instruction.contains("leve"))
        assertTrue(adjusted.resumoEtapa.contains("25%"))
        repo.undoAdjustment(db.autoAdjustmentDao().getAll().single().id)
        assertEquals(workout, db.workoutDao().getWorkoutById(1))
    }

    @Test fun intermediateHeatReducesRunningByFifteenPercent() = runBlocking {
        assertTrue(repo.easeTodayForWeather(1, today, 15))
        assertEquals(510, WorkoutStepConverter.fromJson(db.workoutDao().getWorkoutById(1)!!.passosJson)[1].durationSeconds)
        repo.undoAdjustment(db.autoAdjustmentDao().getAll().single().id)
        assertEquals(workout, db.workoutDao().getWorkoutById(1))
    }

    @Test fun distanceBasedRunReducesTheActualTargetNotOnlyEstimatedTime() = runBlocking {
        val original = workout.copy(passosJson = WorkoutStepConverter.toJson(steps.map {
            if (it.type == StepType.RUN) it.copy(distanceMeters = 1000) else it
        }))
        db.workoutDao().updateWorkout(original)
        assertTrue(repo.easeTodayForWeather(1, today))
        val reduced = WorkoutStepConverter.fromJson(db.workoutDao().getWorkoutById(1)!!.passosJson)
        assertEquals(900, reduced[1].distanceMeters)
        repo.undoAdjustment(db.autoAdjustmentDao().getAll().single().id)
        assertEquals(original, db.workoutDao().getWorkoutById(1))
    }

    @Test fun repeatedTapsDoNotCompoundTheReduction() = runBlocking {
        assertTrue(repo.easeTodayForWeather(1, today))
        assertFalse(repo.easeTodayForWeather(1, today))
        assertEquals(1, db.autoAdjustmentDao().getAll().size)
        assertEquals(540, WorkoutStepConverter.fromJson(db.workoutDao().getWorkoutById(1)!!.passosJson)[1].durationSeconds)
    }

    @Test fun rejectsWrongDayCompletedInactiveAndActiveRunsWithoutChangingAnything() = runBlocking {
        assertFalse(repo.easeTodayForWeather(2, today))
        assertFalse(repo.easeTodayForWeather(1, today.plusDays(1)))
        db.workoutDao().updateWorkout(workout.copy(status = WorkoutEntity.STATUS_CONCLUIDO))
        assertFalse(repo.easeTodayForWeather(1, today))
        db.workoutDao().updateWorkout(workout)
        db.planDao().updatePlan(plan.copy(status = "concluido"))
        assertFalse(repo.easeTodayForWeather(1, today))
        db.planDao().updatePlan(plan)
        db.activeRunDao().saveActiveRun(ActiveRunEntity(1, 1, 1))
        assertFalse(repo.easeTodayForWeather(1, today))
        assertTrue(db.autoAdjustmentDao().getAll().isEmpty())
        assertEquals(workout, db.workoutDao().getWorkoutById(1))
    }

    @Test fun undoDoesNotOverwriteSubsequentChanges() = runBlocking {
        repo.easeTodayForWeather(1, today)
        val later = db.workoutDao().getWorkoutById(1)!!.copy(duracaoMinutos = 99)
        db.workoutDao().updateWorkout(later)
        try { repo.undoAdjustment(db.autoAdjustmentDao().getAll().single().id); fail("Expected conflict") }
        catch (_: IllegalStateException) { }
        assertEquals(later, db.workoutDao().getWorkoutById(1))
        assertTrue(db.autoAdjustmentDao().getAll().single().ativo)
    }

    @Test fun noRunningStepsMeansNoFakeReduction() = runBlocking {
        val walk = workout.copy(passosJson = WorkoutStepConverter.toJson(steps.filter { it.type != StepType.RUN }))
        db.workoutDao().updateWorkout(walk)
        assertFalse(repo.easeTodayForWeather(1, today))
        assertEquals(walk, db.workoutDao().getWorkoutById(1))
        assertTrue(db.autoAdjustmentDao().getAll().isEmpty())
    }

    @Test fun undoAfterCompletionNeverRewritesTheSavedWorkout() = runBlocking {
        repo.easeTodayForWeather(1, today)
        val completed = db.workoutDao().getWorkoutById(1)!!.copy(status = WorkoutEntity.STATUS_CONCLUIDO, concluidoEm = 999)
        db.workoutDao().updateWorkout(completed)
        repo.undoAdjustment(db.autoAdjustmentDao().getAll().single().id)
        assertEquals(completed, db.workoutDao().getWorkoutById(1))
    }

    @Test fun weatherAuditAndUndoSurviveCloudBackupRoundTrip() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Application>()
        repo.easeTodayForWeather(1, today)
        val snapshot = com.elite.sch.app.data.cloud.CloudPlanCodec.capture(context, db, "plano_5k")
        val restored = com.elite.sch.app.data.cloud.CloudPlanCodec.decode(context, "plano_5k", snapshot.bytes, snapshot.hash).backup
        assertEquals(AdaptiveEngine.REGRA_CLIMA, restored.autoAdjustments.single().regra)
        db.clearAllData()
        com.elite.sch.app.backup.BackupManager(context).restoreModality(db, restored)
        repo.undoAdjustment(db.autoAdjustmentDao().getAll().single().id)
        assertEquals(workout, db.workoutDao().getWorkoutById(1))
    }
}
