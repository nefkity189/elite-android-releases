package com.elite.sch.app

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.elite.sch.app.account.AccountLocalData
import com.elite.sch.app.backup.BackupManager
import com.elite.sch.app.progression.ModeUnlockStore
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class ModeUnlockPersistenceTest {
    private val app get() = ApplicationProvider.getApplicationContext<Application>()
    @Before fun setup() = runBlocking {
        runCatching { androidx.work.WorkManager.initialize(app, androidx.work.Configuration.Builder().build()) }
        listOf("local_account", "cloud_plans", "mode_progression").forEach { app.getSharedPreferences(it, 0).edit().clear().commit() }
        listOf("progress-a", "progress-b").forEach { AccountLocalData.forget(app, it) }
        BackupManager(app).restoreAccountData(null)
    }

    @Test fun accountsNeverShareUnlocksAndReturningRestoresOnlyTheirOwnSet() = runBlocking {
        AccountLocalData.claimLegacy(app, "progress-a")
        val a = setOf("plano_10k", "plano_21k")
        ModeUnlockStore.replace(app, a)
        AccountLocalData.switchTo(app, "progress-b")
        assertTrue(ModeUnlockStore.read(app).isEmpty())
        ModeUnlockStore.replace(app, setOf("plano_42k"))
        AccountLocalData.switchTo(app, "progress-a")
        assertEquals(a, ModeUnlockStore.read(app))
        AccountLocalData.switchTo(app, "progress-b")
        assertEquals(setOf("plano_42k"), ModeUnlockStore.read(app))
        AccountLocalData.switchTo(app, null)
        assertTrue(ModeUnlockStore.read(app).isEmpty())
    }

    @Test fun accountBackupRestoresUnlocksAndFreshAccountClearsThem() = runBlocking {
        val manager = BackupManager(app)
        val expected = setOf("plano_10k", "plano_50k")
        app.getSharedPreferences("coach_settings", 0).edit().putString("tone", "calm").commit()
        ModeUnlockStore.replace(app, expected)
        val backup = manager.captureAccountData()
        assertEquals(expected, ModeUnlockStore.parseBackup(backup))
        manager.restoreAccountData(null)
        app.getSharedPreferences("coach_settings", 0).edit().clear().commit()
        assertTrue(ModeUnlockStore.read(app).isEmpty())
        manager.restoreAccountData(backup)
        assertEquals(expected, ModeUnlockStore.read(app))
        assertEquals("calm", app.getSharedPreferences("coach_settings", 0).getString("tone", null))
    }

    @Test fun importingOldManualBackupDoesNotRevokeExistingUnlocks() = runBlocking {
        val manager = BackupManager(app)
        val old = manager.captureAccountData().put("version", "1.0").apply { remove("modeUnlocks") }
        val expected = setOf("plano_21k")
        ModeUnlockStore.replace(app, expected)
        val file = File(app.cacheDir, "old-progress-backup.json").apply { writeText(old.toString()) }
        val done = CountDownLatch(1)
        var result: Result<Unit>? = null
        manager.importBackup(file) { result = it; done.countDown() }
        assertTrue(done.await(30, TimeUnit.SECONDS))
        checkNotNull(result).getOrThrow()
        assertEquals(expected, ModeUnlockStore.read(app))
    }

    @Test fun malformedUnknownAndDuplicateModesAreRejectedBeforeRestore() {
        for (value in listOf<Any>("plano_10k", JSONArray(listOf("plano_ultra")), JSONArray(listOf("plano_10k", "plano_10k")), JSONArray(List(5) { "plano_10k" }))) {
            assertTrue(runCatching { ModeUnlockStore.parseBackup(JSONObject().put("modeUnlocks", value)) }.isFailure)
        }
        assertEquals(emptySet<String>(), ModeUnlockStore.parseBackup(JSONObject()))
    }
}
