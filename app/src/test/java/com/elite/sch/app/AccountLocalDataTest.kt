package com.elite.sch.app

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.elite.sch.app.account.AccountLocalData
import com.elite.sch.app.backup.BackupManager
import com.elite.sch.app.data.local.DatabaseProvider
import com.elite.sch.app.data.local.GlobalSessionStore
import com.elite.sch.app.data.local.entities.PlanEntity
import com.elite.sch.app.data.local.entities.WorkoutLogEntity
import com.elite.sch.app.data.local.entities.RoutePointEntity
import com.elite.sch.app.workspace.GlobalSession
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Test
import org.junit.Before
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class AccountLocalDataTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val modes = listOf("livre", "plano_2_5k", "plano_5k", "plano_10k")

    @Before fun setup() = runBlocking {
        runCatching { androidx.work.WorkManager.initialize(app, androidx.work.Configuration.Builder().build()) }
            .getOrElse { androidx.work.WorkManager.getInstance(app) }
        listOf("local_account", "cloud_plans", "coach_settings", "health_settings", "competition_sync").forEach {
            app.getSharedPreferences(it,0).edit().clear().commit()
        }
        listOf("account-a","account-b","original","new-user").forEach { AccountLocalData.forget(app,it) }
        GlobalSessionStore.getInstance(app).clearAll()
        BackupManager(app).restoreAccountData(null)
    }

    @Test fun logoutHidesAllModesAndReturningRestoresOnlyTheOwnerIncludingGps() = runBlocking {
        AccountLocalData.claimLegacy(app, "account-a")
        for (mode in modes) {
            val db = DatabaseProvider.getDatabase(mode,app)
            db.planDao().insertAll(listOf(PlanEntity(id=1,dataInicio="2026-12-01",dataFim="2027-02-01",totalSemanas=8,diasPorSemana=3,etapaInicial=1,modalidade=mode)))
            db.workoutLogDao().insertAll(listOf(WorkoutLogEntity(id=1,workoutId=12,duracaoSegundos=300,distanciaMetros=500.0,ritmoMedioSegundos=600.0,esforcoPercebido=3)))
            db.routePointDao().insertAll(listOf(RoutePointEntity(id=1,workoutId=12,latitude=-20.0,longitude=-55.0,accuracy=3f,timestampMillis=1000)))
        }
        GlobalSessionStore.getInstance(app).updateAll(GlobalSession(userName="Atleta A"))
        app.getSharedPreferences("health_settings",0).edit().putLong("sampleTime",123L).putString("address","private-a").commit()
        app.getSharedPreferences("coach_settings",0).edit().putString("voice","voice-a").commit()
        AccountLocalData.switchTo(app,null)
        for (mode in modes) {
            val db=DatabaseProvider.getDatabase(mode,app)
            assertTrue(db.planDao().getAll().isEmpty())
            assertTrue(db.workoutLogDao().getAll().isEmpty())
            assertTrue(db.routePointDao().getAll().isEmpty())
        }
        assertEquals("",GlobalSessionStore.getInstance(app).globalSession.first().userName)
        assertFalse(AccountLocalData.ready(app,"account-a"))
        AccountLocalData.switchTo(app,"account-b")
        assertTrue(DatabaseProvider.getDatabase("plano_5k",app).workoutLogDao().getAll().isEmpty())
        GlobalSessionStore.getInstance(app).updateAll(GlobalSession(userName="Atleta B"))
        AccountLocalData.switchTo(app,"account-a")
        for (mode in modes) {
            val db=DatabaseProvider.getDatabase(mode,app)
            assertEquals(1,db.planDao().getAll().size)
            assertEquals(1,db.workoutLogDao().getAll().size)
            assertEquals(-20.0,db.routePointDao().getAll().single().latitude,0.0)
        }
        assertEquals("Atleta A",GlobalSessionStore.getInstance(app).globalSession.first().userName)
        assertEquals("private-a",app.getSharedPreferences("health_settings",0).getString("address",null))
        assertEquals(123L,app.getSharedPreferences("health_settings",0).getLong("sampleTime",0))
        AccountLocalData.switchTo(app,"account-b")
        assertEquals("Atleta B",GlobalSessionStore.getInstance(app).globalSession.first().userName)
        assertFalse(app.getSharedPreferences("health_settings",0).contains("address"))
    }

    @Test fun clearingAccountArchivePreventsOldHistoryFromReturning() = runBlocking {
        AccountLocalData.claimLegacy(app,"account-a")
        GlobalSessionStore.getInstance(app).updateAll(GlobalSession(userName="Apagado"))
        AccountLocalData.switchTo(app,null)
        AccountLocalData.forget(app,"account-a")
        AccountLocalData.switchTo(app,"account-a")
        assertEquals("",GlobalSessionStore.getInstance(app).globalSession.first().userName)
    }

    @Test fun corruptDestinationDoesNotEraseTheCurrentAccount() = runBlocking {
        AccountLocalData.claimLegacy(app,"account-a")
        GlobalSessionStore.getInstance(app).updateAll(GlobalSession(userName="Original A"))
        AccountLocalData.switchTo(app,"account-b")
        GlobalSessionStore.getInstance(app).updateAll(GlobalSession(userName="Preservar B"))
        val hash=java.security.MessageDigest.getInstance("SHA-256").digest("account-a".toByteArray()).joinToString("") { "%02x".format(it) }
        java.io.File(app.noBackupFilesDir,"account-$hash.json").writeText("invalid")
        assertTrue(runCatching { AccountLocalData.switchTo(app,"account-a") }.isFailure)
        assertEquals("Preservar B",GlobalSessionStore.getInstance(app).globalSession.first().userName)
        assertTrue(AccountLocalData.ready(app,"account-b"))
    }

    @Test fun cloudOwnershipOfLegacyDataIsNotAssignedToAnotherAccount() = runBlocking {
        app.getSharedPreferences("cloud_plans",Context.MODE_PRIVATE).edit().putString("plano_5k.owner","original").commit()
        GlobalSessionStore.getInstance(app).updateAll(GlobalSession(userName="Original"))
        AccountLocalData.claimLegacy(app,"new-user")
        AccountLocalData.switchTo(app,"new-user")
        assertEquals("",GlobalSessionStore.getInstance(app).globalSession.first().userName)
        AccountLocalData.switchTo(app,"original")
        assertEquals("Original",GlobalSessionStore.getInstance(app).globalSession.first().userName)
    }
}
