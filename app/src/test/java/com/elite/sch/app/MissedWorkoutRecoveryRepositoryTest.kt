package com.elite.sch.app

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.elite.sch.app.data.local.*
import com.elite.sch.app.data.local.entities.*
import com.elite.sch.app.generator.*
import java.time.DayOfWeek.*
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MissedWorkoutRecoveryRepositoryTest {
    private lateinit var db: AppDatabase
    private lateinit var repo: PlanRepository
    private val today = LocalDate.now()
    private val plan = PlanEntity(id = 1, status = PlanEntity.STATUS_ATIVO, acceptedAt = 1,
        dataInicio = today.minusWeeks(1).toString(), dataFim = today.plusWeeks(9).toString(), totalSemanas = 10,
        diasPorSemana = 3, etapaInicial = 1)
    private val workouts = listOf(WorkoutEntity(id = 1, planId = 1, semanaIndex = 1, treinoIndexNaSemana = 1,
        etapaIndex = 1, data = today.minusDays(2).toString(), titulo = "Leve", resumoEtapa = "Leve",
        passosJson = "[]", duracaoMinutos = 30, duracaoCorridaMinutos = 20))

    @Before fun setup() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        db = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java).allowMainThreadQueries().build()
        repo = PlanRepository(db, "plano_5k", db.runnerProfileDao(), db.planDao(), db.workoutDao(), db.routePointDao(), db.workoutLogDao(), db.activeRunDao())
        db.planDao().insertPlan(plan)
        db.workoutDao().insertWorkouts(workouts)
    }
    @After fun close() { db.close() }

    @Test fun skipPersistsWithoutDeletingTheWorkoutOrPlan() = runBlocking {
        val preview = MissedWorkoutRecovery.preview(plan, workouts, listOf(MONDAY, WEDNESDAY, FRIDAY), today, RecoveryChoice.SKIP)
        repo.applyMissedRecovery(preview)
        assertEquals(workouts.single().copy(status = WorkoutEntity.STATUS_PULADO), db.workoutDao().getWorkoutById(1))
        assertEquals(plan, db.planDao().getPlanById(1))
    }

    @Test fun stalePreviewCannotOverwriteACompletedWorkout() = runBlocking {
        val preview = MissedWorkoutRecovery.preview(plan, workouts, listOf(MONDAY, WEDNESDAY, FRIDAY), today, RecoveryChoice.SKIP)
        db.workoutDao().updateWorkoutStatus(1, WorkoutEntity.STATUS_CONCLUIDO, 123)
        try { repo.applyMissedRecovery(preview); fail("Prévia antiga não deve ser aplicada") } catch (_: IllegalStateException) { }
        assertEquals(WorkoutEntity.STATUS_CONCLUIDO, db.workoutDao().getWorkoutById(1)?.status)
        assertEquals(123L, db.workoutDao().getWorkoutById(1)?.concluidoEm)
    }

    @Test fun reorganizingAnExpiredPlanUpdatesTheDatesAndKeepsIds() = runBlocking {
        val expired = plan.copy(dataInicio = today.minusWeeks(9).toString(), dataFim = today.minusDays(2).toString(), totalSemanas = 9)
        db.planDao().updatePlan(expired)
        val preview = MissedWorkoutRecovery.preview(expired, workouts, listOf(MONDAY, WEDNESDAY, FRIDAY), today, RecoveryChoice.REORGANIZE)
        repo.applyMissedRecovery(preview)
        assertEquals(1, db.workoutDao().getWorkoutsForPlanList(1).size)
        assertEquals(preview.updates.single(), db.workoutDao().getWorkoutById(1))
        assertEquals(preview.updatedPlan, db.planDao().getPlanById(1))
        assertTrue(LocalDate.parse(preview.updatedPlan.dataFim) >= today)
    }
}
