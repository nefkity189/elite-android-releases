package com.elite.sch.app

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import androidx.test.platform.app.InstrumentationRegistry
import com.elite.sch.app.backup.BackupManager
import com.elite.sch.app.service.RunTrackingService
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class BackupDeliverySmokeTest {
    private fun <T> await(action: ((Result<T>) -> Unit) -> Unit): T {
        val latch = CountDownLatch(1)
        var result: Result<T>? = null
        action { result = it; latch.countDown() }
        assertTrue("Callback do backup não chegou", latch.await(60, TimeUnit.SECONDS))
        return checkNotNull(result).getOrThrow()
    }

    @Test fun generateExportShareAndRestoreTheSameBackupWithoutDeletingUserHistory() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val run = RunTrackingService.runState.value
        check(!run.isRunning && !run.isPaused) { "Finalize a corrida antes do teste de restauração." }
        val manager = BackupManager(context)
        val generated = await<File> { manager.exportBackup(callback = it) }
        assertTrue(generated.length() > 0)
        val destination = File(context.cacheDir, "backup-delivery-smoke.json")
        val exported = await<File> { manager.exportBackupToFile(destination, it) }
        val original = JSONObject(exported.readText())
        val modes = original.getJSONArray("modalities")
        assertEquals(7, modes.length())
        var chooser: Intent? = null
        val receiver = object : ContextWrapper(context) {
            override fun startActivity(intent: Intent) { chooser = intent }
        }
        assertTrue("A exportação deve manter a cópia interna para compartilhar", manager.hasBackupFile())
        val expectedUri = androidx.core.content.FileProvider.getUriForFile(receiver,
            "${context.packageName}.fileprovider", requireNotNull(manager.getBackupFile()))
        assertTrue(manager.shareBackupFile(receiver))
        assertEquals(Intent.ACTION_CHOOSER, chooser?.action)
        val send = requireNotNull(chooser?.getParcelableExtra<Intent>(Intent.EXTRA_INTENT))
        assertEquals(Intent.ACTION_SEND, send.action)
        assertEquals("application/json", send.type)
        assertTrue(send.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
        val uri = requireNotNull(send.getParcelableExtra<Uri>(Intent.EXTRA_STREAM))
        assertEquals(expectedUri, uri)
        assertEquals(uri, send.clipData?.getItemAt(0)?.uri)
        val shared = context.contentResolver.openInputStream(uri)!!.bufferedReader().use { JSONObject(it.readText()) }
        assertEquals(modes.toString(), shared.getJSONArray("modalities").toString())
        // Restore the exact current snapshot, never seed/clear a real user's databases for this smoke test.
        await<Unit> { manager.importBackup(exported, it) }
        val after = await<File> { manager.exportBackup(destination = File(context.cacheDir, "backup-delivery-after"), callback = it) }
        assertEquals(modes.toString(), JSONObject(after.readText()).getJSONArray("modalities").toString())
    }
}
