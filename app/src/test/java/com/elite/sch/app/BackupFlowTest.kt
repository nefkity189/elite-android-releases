package com.elite.sch.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.elite.sch.app.backup.BackupManager
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BackupFlowTest {
    @Test fun coachPreferencesSurviveBackupWithCoachOnAndOff() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("coach_settings", Context.MODE_PRIVATE)
        for (enabled in listOf(false, true)) {
            prefs.edit().clear().putBoolean("enabled", enabled).putInt("interval", 0)
                .putBoolean("distance", false).putBoolean("steps", false).putBoolean("gps", true)
                .putBoolean("pace", true).putBoolean("cheer", false).putBoolean("progress", false).putInt("targetPace", 340)
                .putInt("speechRate", 2).putString("voice", "test-voice").commit()
            val expected = prefs.all.toMap()
            val health = context.getSharedPreferences("health_settings", Context.MODE_PRIVATE)
            health.edit().clear().putInt("maxHeartRate", 185).putBoolean("saveWorkouts", enabled)
                .putBoolean("synced-livre-12-123456", true).putString("address", "private-device").commit()
            val manager = BackupManager(context)
            // Android's AtomicFile replacement is not emulated on Windows; use distinct export files.
            val destination = File(context.cacheDir, "coach-export-$enabled")
            val exported = awaitResult<File> { manager.exportBackup(destination = destination, callback = it) }.getOrThrow()
            val copy = File(context.cacheDir, "coach-roundtrip.json").apply { writeText(exported.readText()) }
            prefs.edit().clear().commit()
            health.edit().clear().commit()
            awaitResult<Unit> { manager.importBackup(copy, it) }.getOrThrow()
            assertEquals(expected, prefs.all)
            assertEquals(185, health.getInt("maxHeartRate", 0))
            assertEquals(enabled, health.getBoolean("saveWorkouts", !enabled))
            assertFalse(health.contains("synced-livre-12-123456"))
            assertFalse(health.contains("address"))
        }
    }
    private fun <T> awaitResult(action: ((Result<T>) -> Unit) -> Unit): Result<T> {
        val latch = CountDownLatch(1)
        var result: Result<T>? = null
        action { result = it; latch.countDown() }
        assertTrue("backup callback missing", latch.await(30, TimeUnit.SECONDS))
        return checkNotNull(result)
    }

    @Test fun freshExportIncludesAllSevenLocalModes() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = awaitResult<File> { BackupManager(context).exportBackup(callback = it) }.getOrThrow()
        val data = JSONObject(file.readText())
        val modes = data.getJSONArray("modalities")
        assertEquals(7, modes.length())
        assertEquals(setOf("livre", "plano_2_5k", "plano_5k", "plano_10k", "plano_21k", "plano_42k", "plano_50k"),
            (0 until modes.length()).map { modes.getJSONObject(it).getString("modality") }.toSet())
    }

    @Test fun invalidImportDoesNotReplaceExistingBackup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = BackupManager(context)
        val saved = awaitResult<File> { manager.exportBackup(callback = it) }.getOrThrow()
        val previous = saved.readText()
        val invalid = File(context.cacheDir, "invalid-import.json")
        invalid.writeText("""{"version":"1.0","modalities":[]}""")
        val result = awaitResult<Unit> { manager.importBackup(invalid, it) }
        assertTrue(result.isFailure)
        assertEquals(previous, saved.readText())
    }
}
