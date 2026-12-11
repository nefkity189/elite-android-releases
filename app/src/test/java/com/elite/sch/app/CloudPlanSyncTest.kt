package com.elite.sch.app

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkManager
import com.elite.sch.app.backup.ModalityBackup
import com.elite.sch.app.data.cloud.*
import com.elite.sch.app.data.local.*
import com.elite.sch.app.data.local.entities.*
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class CloudPlanSyncTest {
    private lateinit var app: Application
    private lateinit var db: BaseAppDatabase
    private val mode = DatabaseProvider.MODALIDADE_5K
    private val plan = PlanEntity(id = 1, status = "ativo", acceptedAt = 123, dataInicio = "2026-12-01",
        dataFim = "2027-03-01", totalSemanas = 12, diasPorSemana = 3, etapaInicial = 1, criadoEm = 100)
    private val workout = WorkoutEntity(id = 1, planId = 1, semanaIndex = 1, treinoIndexNaSemana = 1,
        etapaIndex = 1, data = "2026-12-02", titulo = "Leve", resumoEtapa = "Corrida leve", passosJson = "[]",
        duracaoMinutos = 30, duracaoCorridaMinutos = 20)
    private val remote = FakeRemote()

    @Before fun setup() = runBlocking {
        app = ApplicationProvider.getApplicationContext()
        runCatching { WorkManager.initialize(app, Configuration.Builder().build()) }
        db = DatabaseProvider.getDatabase(mode, app)
        db.clearAllData()
        app.getSharedPreferences("cloud_plans", Context.MODE_PRIVATE).edit().clear().commit()
        app.getSharedPreferences("cloud_plans", Context.MODE_PRIVATE).edit().putBoolean("runner.enabled", true).putBoolean("other.enabled", true).commit()
        Unit
    }

    private suspend fun seed() {
        db.planDao().insertPlan(plan)
        db.workoutDao().insertWorkouts(listOf(workout))
    }

    private suspend fun sync(user: String = "runner", refresh: Boolean = true, current: () -> String? = { user }) {
        CloudPlanSync.sync(app, user, mode, refresh, remote, currentUid = current)
    }

    @Test fun paidModesRoundTripAndFreeRunIsRejected() {
        CloudPlanCodec.modalities.forEach { modality ->
            val data = ModalityBackup(modality, plans = listOf(plan.copy(modalidade = modality)), workouts = listOf(workout))
            val encoded = CloudPlanCodec.encode(data)
            assertEquals(data, CloudPlanCodec.decode(app, modality, encoded.bytes, encoded.hash).backup)
            assertEquals(encoded.hash, CloudPlanCodec.encode(data).hash)
        }
        assertThrows(IllegalArgumentException::class.java) { CloudPlanCodec.encode(ModalityBackup("livre")) }
        assertFalse(CloudPlanCodec.modalities.contains("livre"))
    }

    @Test fun corruptedOrUnrelatedPayloadNeverRestores() {
        val encoded = CloudPlanCodec.encode(ModalityBackup(mode, plans = listOf(plan), workouts = listOf(workout)))
        assertThrows(IllegalArgumentException::class.java) { CloudPlanCodec.decode(app, mode, encoded.bytes, "0".repeat(64)) }
        assertThrows(IllegalArgumentException::class.java) { CloudPlanCodec.decode(app, "plano_10k", encoded.bytes, encoded.hash) }
        assertThrows(IllegalArgumentException::class.java) {
            CloudPlanCodec.encode(ModalityBackup(mode, workouts = listOf(workout.copy(planId = 999))))
        }
    }

    @Test fun profilePreferencesRoundTripWithoutChangingSavedValues() {
        val profile = RunnerProfileEntity(nome = "Teste", tempoSemCorrer = "Nada", frequenciaExercicio = "Pouco",
            tipoExercicio = "Caminhada", diasPorSemana = 3, diasSelecionadosJson = "MONDAY,WEDNESDAY,FRIDAY",
            dataInicio = "2026-12-01", totalSemanas = 12, atualizadoEm = 123,
            ritmoAtualSegKm = 360, ritmoOrigem = "manual", showMapDuringRun = false, defaultCameraMode = "show_full_route")
        val snapshot = CloudPlanCodec.encode(ModalityBackup(mode, profile = profile))
        assertEquals(profile, CloudPlanCodec.decode(app, mode, snapshot.bytes, snapshot.hash).backup.profile)
    }

    @Test fun unchangedDataDoesNotReadOrWriteAgain() = runBlocking {
        seed(); sync()
        assertEquals(1, remote.writes)
        sync(refresh = false)
        assertEquals(1, remote.reads)
        assertEquals(1, remote.writes)
    }

    @Test fun emptyModalityDoesNotPollServerOnEveryAutomaticRetry() = runBlocking {
        sync()
        sync(refresh = false)
        sync(refresh = false)
        assertEquals(1, remote.reads)
        assertEquals(0, remote.writes)
        assertNull(remote.record)
    }

    @Test fun emptyModeWithSavedBaseNeverBecomesAConflict() = runBlocking {
        sync()
        sync(refresh = false)
        assertFalse(CloudPlanSync.status.value.single { it.modality == mode }.conflict)
    }

    @Test fun localPlanWithMissingRemoteBackupIsUploadedAutomatically() = runBlocking {
        seed(); sync()
        remote.record = null
        sync()
        assertNotNull(remote.record)
        assertFalse(CloudPlanSync.status.value.single { it.modality == mode }.conflict)
    }

    @Test fun completionUploadsAndReinstallRestoresPlanAndProgress() = runBlocking {
        seed(); sync()
        db.workoutDao().updateWorkoutStatus(1, "concluido", 999)
        db.workoutLogDao().insertLog(WorkoutLogEntity(id = 1, workoutId = 1, duracaoSegundos = 1800,
            distanciaMetros = 3500.0, ritmoMedioSegundos = 514.0, esforcoPercebido = 5, finalizadoEm = 999))
        sync(refresh = false)
        assertEquals(2, remote.writes)
        db.clearAllData()
        app.getSharedPreferences("cloud_plans", Context.MODE_PRIVATE).edit().clear().commit()
        sync()
        assertEquals(plan, db.planDao().getPlanById(1))
        assertEquals("concluido", db.workoutDao().getWorkoutById(1)?.status)
        assertEquals(3500.0, db.workoutLogDao().getAll().single().distanciaMetros, 0.0)
        assertEquals(2, remote.writes)
        assertTrue(db.routePointDao().getAll().isEmpty())
        assertTrue(app.getSharedPreferences("cloud_plans", Context.MODE_PRIVATE).getBoolean("runner.enabled",false))
    }

    @Test fun freshDeviceWithoutBackupUploadsAutomatically() = runBlocking {
        seed()
        app.getSharedPreferences("cloud_plans", Context.MODE_PRIVATE).edit().clear().commit()
        sync()
        assertEquals(1,remote.writes)
        assertEquals(plan,db.planDao().getPlanById(1))
    }

    @Test fun freshDeviceWithLocalPlanReconcilesAutomatically() = runBlocking {
        val saved=CloudPlanCodec.encode(ModalityBackup(mode,plans=listOf(plan),workouts=listOf(workout)))
        remote.record=CloudPlanRecord(1,saved.hash,saved.bytes)
        seed()
        db.workoutDao().updateWorkout(workout.copy(titulo="Plano local"))
        app.getSharedPreferences("cloud_plans", Context.MODE_PRIVATE).edit().clear().commit()
        sync()
        assertEquals("Plano local",db.workoutDao().getWorkoutById(1)?.titulo)
        assertEquals(1,remote.writes)
        assertFalse(CloudPlanSync.status.value.single { it.modality == mode }.conflict)
    }

    @Test fun concurrentChangesAreNotOverwritten() = runBlocking {
        seed(); sync()
        val changed = CloudPlanCodec.encode(ModalityBackup(mode, plans = listOf(plan), workouts = listOf(workout.copy(titulo = "Outro aparelho"))))
        remote.record = CloudPlanRecord(2, changed.hash, changed.bytes)
        db.workoutDao().updateWorkout(workout.copy(titulo = "Este aparelho"))
        sync()
        assertEquals(2, remote.writes)
        assertEquals("Este aparelho", db.workoutDao().getWorkoutById(1)?.titulo)
        assertFalse(CloudPlanSync.status.value.single { it.modality == mode }.conflict)
    }

    @Test fun automaticSetupNeedsNoManualSyncAndPreservesGpsAuthorization() {
        val prefs = app.getSharedPreferences("cloud_plans", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("runner.enabled", false).putBoolean("runner.routes", true).commit()
        CloudPlanSync.configureAutomatic(app, "runner")
        assertTrue(prefs.getBoolean("runner.enabled", false))
        assertTrue(prefs.getBoolean("runner.routes", false))
        CloudPlanSync.configureAutomatic(app, "other")
        assertFalse(prefs.getBoolean("other.routes", false))
    }

    @Test fun concurrentCompletionAndLocalEditAreBothPreserved() = runBlocking {
        seed(); sync()
        val log = WorkoutLogEntity(id=1, workoutId=1, duracaoSegundos=1800,
            distanciaMetros=3500.0, ritmoMedioSegundos=514.0, esforcoPercebido=5, finalizadoEm=999)
        val changed = CloudPlanCodec.encode(ModalityBackup(mode, plans=listOf(plan),
            workouts=listOf(workout.copy(status="concluido",concluidoEm=999)), workoutLogs=listOf(log)))
        remote.record = CloudPlanRecord(2,changed.hash,changed.bytes)
        db.workoutDao().updateWorkout(workout.copy(titulo="Local edit"))
        sync()
        assertEquals("Local edit",db.workoutDao().getWorkoutById(1)?.titulo)
        assertEquals("concluido",db.workoutDao().getWorkoutById(1)?.status)
        assertEquals(listOf(log),db.workoutLogDao().getAll())
        assertEquals(CloudPlanCodec.capture(app,db,mode).hash,remote.record?.hash)
    }

    @Test fun independentPlansWithSameIdsKeepTheirRuns() {
        val log = WorkoutLogEntity(id=1, workoutId=1, duracaoSegundos=1800,
            distanciaMetros=3500.0, ritmoMedioSegundos=514.0, esforcoPercebido=5, finalizadoEm=999)
        val local = ModalityBackup(mode,plans=listOf(plan),workouts=listOf(workout),workoutLogs=listOf(log))
        val cloud = local.copy(plans=listOf(plan.copy(criadoEm=200)),workoutLogs=listOf(log.copy(finalizadoEm=1000)))
        val merged = mergeCloudPlans(app,null,local,cloud)
        assertEquals(2,merged.backup.plans.size)
        assertEquals(1,merged.backup.plans.count { it.status == "ativo" })
        assertEquals(2,merged.backup.workoutLogs.size)
        assertEquals(2,merged.backup.workouts.size)
        assertNotEquals(1L,merged.localWorkoutIds[1L])
        CloudPlanCodec.encode(merged.backup)
    }

    @Test fun remoteClearDoesNotResurrectOldPlanWithoutBaseline() {
        val local = ModalityBackup(mode,plans=listOf(plan),workouts=listOf(workout))
        val empty = ModalityBackup(mode)
        val merged = mergeCloudPlans(app,baselineBeforeRemoteClear(local,200),local,empty)
        assertFalse(CloudPlanCodec.encode(merged.backup).hasData)
        val newer = local.copy(plans=listOf(plan.copy(criadoEm=300)))
        assertEquals(1,mergeCloudPlans(app,baselineBeforeRemoteClear(newer,200),newer,empty).backup.plans.size)
    }

    @Test fun anotherAccountCannotUploadOrReplaceLocalPlans() = runBlocking {
        seed(); sync()
        sync(user = "other")
        assertEquals(1, remote.reads)
        assertEquals(1, remote.writes)
        assertEquals(plan, db.planDao().getPlanById(1))
    }

    @Test fun accountChangeWhileReadingDoesNotRestoreOrUpload() = runBlocking {
        seed()
        var user: String? = "runner"
        remote.onRead = { user = "other" }
        sync(current = { user })
        assertEquals(0, remote.writes)
        assertEquals(plan, db.planDao().getPlanById(1))
    }

    @Test fun deleteIntentReplacesRemoteWithEmptySnapshotInsteadOfRestoringIt() = runBlocking {
        seed(); sync()
        db.clearAllData()
        app.getSharedPreferences("cloud_plans", Context.MODE_PRIVATE).edit().putBoolean("$mode.delete", true).commit()
        sync()
        val saved = requireNotNull(remote.record)
        assertFalse(CloudPlanCodec.decode(app, mode, saved.bytes, saved.hash).hasData)
        assertTrue(db.planDao().getAll().isEmpty())
        sync(refresh = false)
        assertEquals(2, remote.writes)
    }

    @Test fun deletingHistoryRemovesItFromCloudEvenWhenAnotherDeviceEditedThePlan() = runBlocking {
        seed()
        db.workoutDao().updateWorkoutStatus(1, "concluido", 999)
        db.workoutLogDao().insertLog(WorkoutLogEntity(id = 1, workoutId = 1, duracaoSegundos = 1800,
            distanciaMetros = 3500.0, ritmoMedioSegundos = 514.0, esforcoPercebido = 5, finalizadoEm = 999))
        sync()
        val base = CloudPlanCodec.capture(app, db, mode)
        val changed = CloudPlanCodec.encode(base.backup.copy(workouts = base.backup.workouts.map { it.copy(titulo = "Outro aparelho") }))
        remote.record = CloudPlanRecord(2, changed.hash, changed.bytes)
        db.workoutLogDao().deleteById(1)
        db.workoutDao().updateWorkoutStatus(1, "planejado", null)
        sync()
        val saved = requireNotNull(remote.record)
        val backup = CloudPlanCodec.decode(app, mode, saved.bytes, saved.hash).backup
        assertTrue(backup.workoutLogs.isEmpty())
        assertEquals("Outro aparelho", backup.workouts.single().titulo)
        assertEquals("planejado", backup.workouts.single().status)
        assertEquals(2, remote.writes)
    }

    @Test fun deletingAPlanLeavesOnlyTheCompletedHistoryIntendedByTheApp() {
        val base = ModalityBackup(mode, plans = listOf(plan), workouts = listOf(workout))
        val result = applyCloudPlanDeletions(base, ModalityBackup(mode), base)
        assertTrue(result.plans.isEmpty())
        assertTrue(result.workouts.isEmpty())
    }

    @Test fun unchangedOldDeviceDownloadsRemoteUpdate() = runBlocking {
        seed(); sync()
        val changed = CloudPlanCodec.encode(ModalityBackup(mode, plans = listOf(plan), workouts = listOf(workout.copy(status = "concluido", concluidoEm = 999))))
        remote.record = CloudPlanRecord(2, changed.hash, changed.bytes)
        sync()
        assertEquals("concluido", db.workoutDao().getWorkoutById(1)?.status)
        assertEquals(1, remote.writes)
    }

    @Test fun policyProtectsDivergentVersionsAndNeverPushesOverUnknownRemote() {
        assertEquals(CloudPlanAction.CONFLICT, cloudPlanAction("local", true, null, "remote"))
        assertEquals(CloudPlanAction.PULL, cloudPlanAction("empty", false, null, "remote"))
        assertEquals(CloudPlanAction.PUSH, cloudPlanAction("local", true, "base", "base"))
        assertEquals(CloudPlanAction.SAME, cloudPlanAction("same", true, "old", "same"))
        assertEquals(CloudPlanAction.PUSH, cloudPlanAction("local", true, "base", null))
    }

    @Test fun oldManualSettingDoesNotBlockAutomaticSync() = runBlocking {
        seed()
        app.getSharedPreferences("cloud_plans", Context.MODE_PRIVATE).edit().putBoolean("runner.enabled", false).commit()
        sync()
        assertEquals(1, remote.reads)
        assertEquals(1, remote.writes)
    }

    @Test fun clearAllQueuesCloudErasureAndDisablesProtectionWithoutFirebaseInitialization() = runBlocking {
        seed(); sync()
        CloudPlanSync.beforeClear(app)
        db.clearAllData()
        CloudPlanSync.afterClear(app, listOf(mode), user = "runner")
        val prefs = app.getSharedPreferences("cloud_plans", Context.MODE_PRIVATE)
        assertFalse(prefs.getBoolean("runner.enabled", true))
        assertTrue(prefs.getBoolean("$mode.delete", false))
        assertFalse(java.io.File(app.noBackupFilesDir, "cloud-plan-$mode.gz").exists())
        sync()
        val saved = requireNotNull(remote.record)
        assertFalse(CloudPlanCodec.decode(app, mode, saved.bytes, saved.hash).hasData)
        assertFalse(prefs.contains("$mode.delete"))
        assertFalse(prefs.getBoolean("clearing", true))
    }

    @Test fun deletingDataThatWasNeverUploadedDoesNotCreateCloudDocuments() = runBlocking {
        CloudPlanSync.beforeClear(app)
        CloudPlanSync.afterClear(app, listOf(mode), user = "runner")
        sync()
        assertEquals(0, remote.writes)
        assertFalse(app.getSharedPreferences("cloud_plans", Context.MODE_PRIVATE).contains("$mode.delete"))
    }

    private suspend fun seedRoute() {
        seed()
        db.workoutLogDao().insertLog(WorkoutLogEntity(id = 1, workoutId = 1, duracaoSegundos = 1800,
            distanciaMetros = 3500.0, ritmoMedioSegundos = 514.0, esforcoPercebido = 5, finalizadoEm = 999))
        db.routePointDao().insertAll(listOf(
            RoutePointEntity(workoutId = 1, latitude = -20.1, longitude = -54.2, accuracy = 4.5f, timestampMillis = 100, altitude = 547.25),
            RoutePointEntity(workoutId = 1, latitude = -20.101, longitude = -54.201, accuracy = 6f, timestampMillis = 200)))
    }

    @Test fun gpsUploadsOnceAndRestoresAllPointDataAfterReinstall() = runBlocking {
        seedRoute()
        val expected = db.routePointDao().getAll().map { it.copy(id = 0) }
        app.getSharedPreferences("cloud_plans", Context.MODE_PRIVATE).edit().putBoolean("runner.routes", true).commit()
        sync()
        assertEquals(1, remote.routeWrites)
        sync(refresh = false)
        assertEquals(1, remote.routeWrites)
        assertEquals(1, remote.reads)
        db.clearAllData()
        app.getSharedPreferences("cloud_plans", Context.MODE_PRIVATE).edit().clear().commit()
        sync()
        assertEquals(expected, db.routePointDao().getAll().map { it.copy(id = 0) })
        assertEquals(1, remote.routeWrites)
        assertEquals(1, remote.writes)
    }

    @Test fun existingPlanCanUploadGpsAfterSeparateConsentWithoutRewritingPlan() = runBlocking {
        seedRoute(); sync()
        assertTrue(remote.routes.isEmpty())
        app.getSharedPreferences("cloud_plans", Context.MODE_PRIVATE).edit().putBoolean("runner.routes", true).commit()
        sync(refresh = false)
        assertEquals(1, remote.routeWrites)
        assertEquals(1, remote.writes)
    }

    @Test fun deletingHistoryAlsoDeletesItsCloudGps() = runBlocking {
        seedRoute()
        app.getSharedPreferences("cloud_plans", Context.MODE_PRIVATE).edit().putBoolean("runner.routes", true).commit()
        sync()
        db.workoutLogDao().deleteById(1)
        db.routePointDao().deletePointsForWorkout(1)
        sync()
        assertTrue(remote.routes.isEmpty())
    }

    @Test fun clearAllErasesOrphanRoutesEvenWithoutParentSnapshot() = runBlocking {
        seedRoute()
        val log = db.workoutLogDao().getAll().single()
        remote.routes[cloudRouteKey(log)] = CloudRouteCodec.encode(log, db.routePointDao().getAll())
        CloudPlanSync.beforeClear(app)
        db.clearAllData()
        CloudPlanSync.afterClear(app, listOf(mode), "runner")
        sync()
        assertTrue(remote.routes.isEmpty())
    }

    @Test fun failedGpsUploadRetriesWithoutResendingPlanOrLosingLocalPoints() = runBlocking {
        seedRoute()
        app.getSharedPreferences("cloud_plans", Context.MODE_PRIVATE).edit().putBoolean("runner.routes", true).commit()
        remote.failRouteWrite = true
        try { sync(); fail("GPS failure must remain pending") } catch (_: java.io.IOException) { }
        assertEquals(2, db.routePointDao().getAll().size)
        remote.failRouteWrite = false
        sync(refresh = false)
        assertEquals(1, remote.writes)
        assertEquals(1, remote.routeWrites)
    }

    @Test fun routeCodecRejectsWrongWorkoutAndCorruptedPayload() = runBlocking {
        seedRoute()
        val log = db.workoutLogDao().getAll().single()
        val route = CloudRouteCodec.encode(log, db.routePointDao().getAll())
        assertThrows(IllegalArgumentException::class.java) { CloudRouteCodec.decode(log.copy(workoutId = 2), route) }
        assertThrows(IllegalArgumentException::class.java) { CloudRouteCodec.decode(log, route.copy(hash = "0".repeat(64))) }
        assertThrows(IllegalArgumentException::class.java) { CloudRouteCodec.encode(log, listOf(dbPoint(log.workoutId).copy(latitude = Double.NaN))) }
        assertThrows(IllegalArgumentException::class.java) { CloudRouteCodec.encode(log, emptyList()) }
        Unit
    }

    private fun dbPoint(workoutId: Long) = RoutePointEntity(workoutId = workoutId, latitude = -20.1,
        longitude = -54.1, accuracy = 5f, timestampMillis = 100)

    @Test fun retryRefreshesCachedPlanWhenServerChangedDuringRouteTransfer() = runBlocking {
        seed(); sync()
        val changed = CloudPlanCodec.encode(ModalityBackup(mode, plans = listOf(plan), workouts = listOf(workout.copy(titulo = "Outro aparelho"))))
        remote.record = CloudPlanRecord(2, changed.hash, changed.bytes)
        app.getSharedPreferences("cloud_plans", Context.MODE_PRIVATE).edit().putBoolean("$mode.refreshRequired", true).commit()
        sync(refresh = false)
        assertEquals("Outro aparelho", db.workoutDao().getWorkoutById(1)?.titulo)
        assertEquals(2, remote.reads)
        assertEquals(1, remote.writes)
    }

    @Test fun automaticRetryKeepsOnePeriodicJob() {
        CloudPlanSync.scheduleRetry(app)
        CloudPlanSync.scheduleRetry(app)
        val jobs = WorkManager.getInstance(app).getWorkInfosForUniqueWork("cloud-plan-retry").get()
        assertEquals(1, jobs.size)
    }

    private class FakeRemote : CloudPlanRemote {
        val routes = mutableMapOf<String, CloudRouteRecord>()
        var routeWrites = 0
        var failRouteWrite = false
        override suspend fun readRoute(uid: String, modality: String, key: String) = routes[key]
        override suspend fun writeRoute(uid: String, modality: String, key: String, planHash: String, route: CloudRouteRecord) {
            if (failRouteWrite) throw java.io.IOException("temporary")
            if (record?.hash != planHash) throw CloudPlanConflict()
            routes[key] = route; routeWrites++
        }
        override suspend fun deleteRoutes(uid: String, modality: String, keys: Set<String>?, planHash: String?) {
            if (record?.hash != planHash) throw CloudPlanConflict()
            if (keys == null) routes.clear() else keys.forEach { routes.remove(it) }
        }
        var record: CloudPlanRecord? = null
        var reads = 0
        var writes = 0
        var onRead: () -> Unit = {}
        override suspend fun read(uid: String, modality: String): CloudPlanRecord? { reads++; onRead(); return record }
        override suspend fun write(uid: String, modality: String, expectedRevision: Long, snapshot: CloudPlanSnapshot): CloudPlanRecord {
            if ((record?.revision ?: 0L) != expectedRevision) throw CloudPlanConflict()
            writes++
            return CloudPlanRecord(expectedRevision + 1, snapshot.hash, snapshot.bytes).also { record = it }
        }
    }
}
