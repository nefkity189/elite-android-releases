package com.elite.sch.app

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.elite.sch.app.account.AccountLocalData
import com.elite.sch.app.progression.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class ModeCloudSyncTest {
    private val app get() = ApplicationProvider.getApplicationContext<Application>()
    private val prefs get() = app.getSharedPreferences(ModeUnlockStore.PREFERENCES, 0)
    private val uid = "mode-user"
    private val ten = setOf("plano_10k")
    private val half = setOf("plano_21k")
    private val remote = FakeRemote()
    private var account: String? = uid

    @Before fun setup() {
        listOf("local_account", "cloud_plans", ModeUnlockStore.PREFERENCES).forEach {
            app.getSharedPreferences(it, 0).edit().clear().commit()
        }
        AccountLocalData.claimLegacy(app, uid)
    }
    private suspend fun sync() = ModeCloudSync.sync(app, uid, remote) { account }

    @Test fun uploadIsIdempotentAndFreshInstallDownloadsFlags() = runBlocking {
        ModeUnlockStore.replace(app, ten)
        sync(); sync()
        assertEquals(1, remote.writes)
        prefs.edit().clear().commit()
        sync()
        assertEquals(ten, ModeUnlockStore.read(app))
        assertEquals(1, remote.writes)
    }

    @Test fun concurrentOtherDeviceGrantIsNotOverwritten() = runBlocking {
        ModeUnlockStore.replace(app, ten)
        remote.beforeMerge = { remote.record = remote.record.copy(modes = half) }
        sync()
        assertEquals(ten + half, remote.record.modes)
        assertEquals(ten + half, ModeUnlockStore.read(app))
    }

    @Test fun accountChangeDuringReadDoesNotWriteEitherAccount() = runBlocking {
        ModeUnlockStore.replace(app, ten)
        remote.afterRead = { account = "another"; ModeUnlockStore.replace(app, half) }
        sync()
        assertEquals(0, remote.writes)
        assertEquals(half, ModeUnlockStore.read(app))
        assertFalse(prefs.contains("epoch"))
    }

    @Test fun accountChangeAfterUploadDoesNotApplyResponseToNewAccount() = runBlocking {
        ModeUnlockStore.replace(app, ten)
        remote.afterMerge = { account = "another"; ModeUnlockStore.replace(app, half) }
        sync()
        assertEquals(ten, remote.record.modes)
        assertEquals(half, ModeUnlockStore.read(app))
        assertFalse(prefs.contains("epoch"))
    }

    @Test fun newerRemoteClearDiscardsOldFlagsAndRecordsHistoryCutoff() = runBlocking {
        ModeUnlockStore.replace(app, ten)
        prefs.edit().putString("epoch", "initial").commit()
        remote.record = ModeCloudRecord("clear-other", half, 500)
        sync()
        assertEquals(half, ModeUnlockStore.read(app))
        assertEquals(500, prefs.getLong("ignoreBefore", 0))
        assertEquals(0, remote.writes)
    }

    @Test fun explicitManualRestoreCanRestoreFlagsAfterClear() = runBlocking {
        remote.record = ModeCloudRecord("clear-other", half, 500)
        ModeUnlockStore.restore(app, ten, preserveExisting = true)
        sync()
        assertEquals(ten + half, remote.record.modes)
        assertEquals(0, prefs.getLong("ignoreBefore", -1))
        assertFalse(prefs.getBoolean("manualRestore", false))
    }

    @Test fun lostClearAcknowledgementRetriesWithoutErasingNewGrants() = runBlocking {
        remote.record = ModeCloudRecord(modes = ten)
        ModeCloudSync.markCleared(app, uid)
        val resetId = prefs.getString("resetId", null)
        remote.failResetAck = true
        assertTrue(runCatching { sync() }.isFailure)
        assertEquals(resetId, prefs.getString("resetId", null))
        remote.record = remote.record.copy(modes = half)
        sync()
        assertEquals(1, remote.resets)
        assertEquals(half, ModeUnlockStore.read(app))
        assertFalse(prefs.contains("resetId"))
    }

    @Test fun supersededPendingClearDoesNotEraseNewerGeneration() = runBlocking {
        ModeCloudSync.markCleared(app, uid)
        prefs.edit().putString("resetBase", "initial").commit()
        remote.record = ModeCloudRecord("newer-clear", half, 900)
        sync()
        assertEquals(0, remote.resets)
        assertEquals(half, ModeUnlockStore.read(app))
        assertEquals(900, prefs.getLong("ignoreBefore", 0))
    }

    @Test fun restoreDuringUploadIsPreservedAndUploadedOnNextSync() = runBlocking {
        ModeUnlockStore.replace(app, ten)
        remote.afterMerge = { ModeUnlockStore.restore(app, half, preserveExisting = true) }
        sync()
        assertEquals(ten + half, ModeUnlockStore.read(app))
        remote.afterMerge = {}
        sync()
        assertEquals(ten + half, remote.record.modes)
    }

    @Test fun clearingBlocksNetworkAndEmptyAccountsDoNotCreateDocuments() = runBlocking {
        app.getSharedPreferences("cloud_plans", 0).edit().putBoolean("clearing", true).commit()
        sync()
        assertEquals(0, remote.reads)
        app.getSharedPreferences("cloud_plans", 0).edit().clear().commit()
        sync()
        assertEquals(0, remote.writes)
    }

    private class FakeRemote : ModeCloudRemote {
        var record = ModeCloudRecord()
        var reads = 0; var writes = 0; var resets = 0
        var failResetAck = false
        var afterRead: () -> Unit = {}
        var beforeMerge: () -> Unit = {}
        var afterMerge: () -> Unit = {}
        override suspend fun read(uid: String): ModeCloudRecord {
            reads++
            return record.also { afterRead() }
        }
        override suspend fun merge(uid: String, epoch: String, modes: Set<String>): ModeCloudRecord {
            beforeMerge()
            check(epoch == record.epoch)
            record = record.copy(modes = record.modes + modes)
            writes++
            return record.also { afterMerge() }
        }
        override suspend fun reset(uid: String, resetId: String, baseEpoch: String): ModeCloudRecord {
            if (record.epoch != resetId && record.epoch == baseEpoch) {
                record = ModeCloudRecord(resetId, emptySet(), 700)
                resets++
            }
            if (failResetAck) { failResetAck = false; error("Connection lost after commit") }
            return record
        }
    }
}
