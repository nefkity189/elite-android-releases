package com.elite.sch.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.room.Room
import com.elite.sch.app.data.local.AppDatabase
import com.elite.sch.app.backup.*
import com.elite.sch.app.data.cloud.CloudPlanCodec
import com.elite.sch.app.data.local.entities.*
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlinx.coroutines.runBlocking

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ContinuousRunBackupTest {
    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    private val log = WorkoutLogEntity(id = 1, workoutId = 1, duracaoSegundos = 2000,
        distanciaMetros = 5000.0, ritmoMedioSegundos = null, esforcoPercebido = 3, continuousRunMeters = 4900.0)
    private val workout = WorkoutEntity(id = 1, planId = 0, semanaIndex = 1, treinoIndexNaSemana = 1,
        etapaIndex = 1, data = "2026-12-04", titulo = "Teste", resumoEtapa = "", passosJson = "[]",
        duracaoMinutos = 34, duracaoCorridaMinutos = 34)

    @Test fun localAndCloudCodecPreserveContinuousEvidence() = runBlocking {
        val backup = ModalityBackup("plano_5k", workouts = listOf(workout), workoutLogs = listOf(log))
        val manager = BackupManager(context)
        assertEquals(log, manager.parseModalityBackup(backup.toJson()).workoutLogs.single())
        val encoded = CloudPlanCodec.encode(backup)
        val decoded = CloudPlanCodec.decode(context, "plano_5k", encoded.bytes, encoded.hash)
        assertEquals(log, decoded.backup.workoutLogs.single())
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        try {
            manager.restoreModality(db, decoded.backup)
            assertEquals(log, db.workoutLogDao().getLogById(1))
        } finally { db.close() }
        assertEquals("1.2", BACKUP_VERSION)
    }

    @Test fun oldAndInvalidEvidenceRemainsUnknownInsteadOfBecomingTotalDistance() {
        val manager = BackupManager(context)
        val json = ModalityBackup("livre", workoutLogs = listOf(log.copy(continuousRunMeters = null))).toJson()
        assertNull(manager.parseModalityBackup(json).workoutLogs.single().continuousRunMeters)
        val row = json.getJSONArray("workoutLogs").getJSONObject(0)
        row.put("continuousRunMeters", 6000.0)
        assertNull(manager.parseModalityBackup(json).workoutLogs.single().continuousRunMeters)
        row.put("continuousRunMeters", -1.0)
        assertNull(manager.parseModalityBackup(json).workoutLogs.single().continuousRunMeters)
    }
}
