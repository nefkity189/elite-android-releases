package com.elite.sch.app.data.cloud

import android.content.Context
import android.util.Log
import android.util.AtomicFile
import androidx.room.InvalidationTracker
import androidx.room.withTransaction
import androidx.work.*
import com.elite.sch.app.backup.BackupManager
import com.elite.sch.app.backup.ModalityBackup
import com.elite.sch.app.data.local.DatabaseProvider
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import java.util.concurrent.TimeUnit
import java.io.File
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class CloudPlanStatus(val modality: String, val message: String, val lastSyncedAt: Long = 0, val conflict: Boolean = false)

/** Os bancos Room são a fila durável; os hashes evitam reenviar dados que não mudaram. */
object CloudPlanSync {
    private const val TAG = "CloudPlanSync"
    internal val mutex = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO + CoroutineExceptionHandler { _, error ->
        Log.e(TAG, "Não foi possível iniciar a proteção dos planos; dados locais preservados", error)
    })
    private val _status = MutableStateFlow<List<CloudPlanStatus>>(emptyList())
    val status = _status.asStateFlow()
    private val _enabled = MutableStateFlow(false)
    val enabled = _enabled.asStateFlow()
    private val _routesEnabled = MutableStateFlow(false)
    val routesEnabled = _routesEnabled.asStateFlow()
    private var started = false
    private fun prefs(context: Context) = context.getSharedPreferences("cloud_plans", Context.MODE_PRIVATE)
    private fun baselineFile(context: Context, modality: String) = AtomicFile(File(context.noBackupFilesDir, "cloud-plan-$modality.gz"))
    internal fun uid(): String? = runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull()

    @Synchronized fun start(context: Context) {
        if (started || FirebaseApp.getApps(context).isEmpty()) return
        started = true
        val app = context.applicationContext
        FirebaseAuth.getInstance().addAuthStateListener { auth ->
            com.elite.sch.app.progression.ModeCloudSync.onAccount(auth.currentUser?.uid)
            _enabled.value = auth.currentUser?.uid?.let { prefs(app).getBoolean("$it.enabled", false) } ?: false
            _routesEnabled.value = auth.currentUser?.uid?.let { prefs(app).getBoolean("$it.routes", false) } ?: false
            if (auth.currentUser == null) {
                _status.value = CloudPlanCodec.modalities.map { CloudPlanStatus(it, "Entre na sua conta para sincronizar os planos.") }
            } else {
                _status.value = CloudPlanCodec.modalities.map { CloudPlanStatus(it, if (_enabled.value) "Aguardando conexão para sincronizar." else "Proteção na nuvem desativada.") }
                scheduleAll(app, refresh = true)
                if (_enabled.value) scheduleRetry(app)
            }
        }
        scope.launch {
            if (prefs(app).getBoolean("clearing", false)) {
                val cleared = CloudPlanCodec.modalities.filter { modality ->
                    !CloudPlanCodec.capture(app, DatabaseProvider.getDatabase(modality, app), modality).hasData
                }
                afterClear(app, cleared)
            }
            CloudPlanCodec.modalities.forEach { modality ->
                val db = DatabaseProvider.getDatabase(modality, app)
                db.invalidationTracker.addObserver(object : InvalidationTracker.Observer(
                    "plan", "workout", "workout_log", "runner_profile", "checkin", "plan_adjustment", "auto_adjustment", "route_point"
                ) {
                    override fun onInvalidated(tables: Set<String>) {
                        runCatching {
                        val user = uid() ?: return
                        if (!com.elite.sch.app.account.AccountLocalData.ready(app, user)) return
                        val run = com.elite.sch.app.service.RunTrackingService.runState.value
                        if (tables == setOf("route_point") && (run.isRunning || run.isPaused)) return
                        configureAutomatic(app, user)
                        if (!prefs(app).contains("$modality.owner") && !prefs(app).getBoolean("clearing", false))
                            check(prefs(app).edit().putString("$modality.owner", user).commit())
                        if (!prefs(app).getBoolean("clearing", false) && prefs(app).getBoolean("$user.enabled", false)) {
                            updateStatus(app, modality, "Alterações salvas no aparelho. Envio pendente.")
                            schedule(app, user, modality, refresh = false)
                        }
                        }.onFailure { Log.w(TAG, "Não foi possível agendar o envio do plano", it) }
                    }
                })
                val user = uid()
                val hasData = runCatching { CloudPlanCodec.capture(app, db, modality).hasData }
                    .onFailure { Log.w(TAG, "Não foi possível validar os planos locais", it) }.getOrDefault(false)
                if (user != null && com.elite.sch.app.account.AccountLocalData.ready(app, user) && !prefs(app).contains("$modality.owner") && hasData && uid() == user)
                    check(prefs(app).edit().putString("$modality.owner", user).commit())
            }
        }
    }

    fun enable(context: Context, includeRoutes: Boolean = false) {
        val user = uid() ?: return
        val edit = prefs(context).edit().putBoolean("$user.enabled", true)
        if (includeRoutes) edit.putBoolean("$user.routes", true)
        check(edit.commit())
        _enabled.value = true
        _routesEnabled.value = prefs(context).getBoolean("$user.routes", false)
        scheduleRetry(context)
        scheduleAll(context)
    }

    internal fun requiresRouteConsent(context: Context, user: String?, modality: String, localOnlyForSession: Boolean = false): Boolean =
        user != null && !localOnlyForSession && modality in CloudPlanCodec.modalities && !prefs(context).getBoolean("$user.routes", false)

    internal fun scheduleRetry(context: Context) {
        val work = PeriodicWorkRequestBuilder<CloudPlanRetryWorker>(15, TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork("cloud-plan-retry", ExistingPeriodicWorkPolicy.KEEP, work)
    }

    suspend fun forgetDeletedAccount(context: Context, user: String) {
        WorkManager.getInstance(context).cancelUniqueWork("mode-progress-$user").await()
        CloudPlanCodec.modalities.forEach {
            WorkManager.getInstance(context).cancelUniqueWork("cloud-plan-$user-$it").await()
        }
        mutex.withLock {
            val p = prefs(context); val edit = p.edit()
            p.all.keys.filter { it.startsWith("$user.") }.forEach(edit::remove)
            check(edit.commit())
        }
    }

    internal fun configureAutomatic(context: Context, user: String) {
        if (!com.elite.sch.app.account.AccountLocalData.ready(context, user) || prefs(context).getBoolean("clearing", false)) return
        // GPS keeps the separate authorization already granted by the account owner.
        if (!prefs(context).getBoolean("$user.enabled", false)) check(prefs(context).edit().putBoolean("$user.enabled", true).commit())
        _enabled.value = true
        _routesEnabled.value = prefs(context).getBoolean("$user.routes", false)
        scheduleRetry(context)
    }

    fun scheduleAll(context: Context, refresh: Boolean = true) {
        val user = uid() ?: return
        configureAutomatic(context, user)
        CloudPlanCodec.modalities.forEach { schedule(context, user, it, refresh) }
        com.elite.sch.app.progression.ModeCloudSync.schedule(context, user)
    }

    private fun schedule(context: Context, user: String, modality: String, refresh: Boolean) {
        if (modality !in CloudPlanCodec.modalities || !com.elite.sch.app.account.AccountLocalData.ready(context, user)) return
        val recoverExisting = refresh && !prefs(context).contains("$user.enabled")
        if (!prefs(context).getBoolean("$user.enabled", false) && !prefs(context).getBoolean("$modality.delete", false) && !recoverExisting) return
        val data = workDataOf("uid" to user, "modality" to modality, "refresh" to refresh)
        val work = OneTimeWorkRequestBuilder<CloudPlanWorker>().setInputData(data)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setInitialDelay(3, TimeUnit.SECONDS).setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .addTag(TAG).build()
        WorkManager.getInstance(context).enqueueUniqueWork("cloud-plan-$user-$modality", ExistingWorkPolicy.APPEND_OR_REPLACE, work)
    }

    internal fun updateStatus(context: Context, modality: String, message: String, conflict: Boolean = false) {
        val synced = prefs(context).getLong("$modality.syncedAt", 0)
        synchronized(_status) {
            _status.value = CloudPlanCodec.modalities.map { key ->
                if (key == modality) CloudPlanStatus(key, message, synced, conflict)
                else _status.value.firstOrNull { it.modality == key } ?: CloudPlanStatus(key, "Aguardando sincronização.")
            }
        }
    }

    /** Chamado antes da limpeza para impedir que uma restauração ressuscite os dados. */
    suspend fun beforeClear(context: Context) = mutex.withLock {
        check(prefs(context).edit().putBoolean("clearing", true).commit())
    }

    suspend fun afterClear(context: Context, cleared: List<String>, user: String? = uid()) = mutex.withLock {
        val p = prefs(context)
        val edit = p.edit().putBoolean("clearing", false)
        if (user != null) edit.putBoolean("$user.enabled", false).remove("$user.routes")
        cleared.filter { it in CloudPlanCodec.modalities }.forEach { modality ->
            val owner = p.getString("$modality.owner", null)
            if (user != null && (owner == null || owner == user)) {
                edit.putString("$modality.owner", user).putBoolean("$modality.delete", true)
            } else if (owner != null) {
                // Sem a conta proprietária, não se apaga nem se publica sua cópia remota.
                edit.remove("$modality.owner").remove("$modality.base").remove("$modality.revision").remove("$modality.delete")
            }
            baselineFile(context, modality).delete()
        }
        check(edit.commit())
        _enabled.value = false
        _routesEnabled.value = false
        scheduleAll(context)
    }

    internal suspend fun sync(context: Context, user: String, modality: String, refresh: Boolean,
        remote: CloudPlanRemote = FirestorePlanRemote(), restoreOnly: Boolean = false,
        currentUid: () -> String? = ::uid) = mutex.withLock {
        require(modality in CloudPlanCodec.modalities)
        if (currentUid() == user) configureAutomatic(context, user)
        val p = prefs(context)
        val refreshNow = refresh || p.getBoolean("$modality.refreshRequired", false)
        // Um aparelho novo recupera cópias existentes sem autorizar novos envios.
        val recoverExisting = refreshNow && !p.contains("$user.enabled")
        fun validAccount() = currentUid() == user && com.elite.sch.app.account.AccountLocalData.ready(context, user) && !p.getBoolean("clearing", false) &&
            (p.getBoolean("$user.enabled", false) || p.getBoolean("$modality.delete", false) ||
                (recoverExisting && !p.contains("$user.enabled")))
        if (!validAccount()) return@withLock
        val owner = p.getString("$modality.owner", null)
        if (owner != null && owner != user) {
            updateStatus(context, modality, "Os planos deste aparelho pertencem a outra conta. Entre na conta original ou apague os dados locais.")
            return@withLock
        }
        val db = DatabaseProvider.getDatabase(modality, context)
        check(db.activeRunDao().getActiveRun() == null) { "Finalize a corrida para sincronizar com segurança." }
        val local = CloudPlanCodec.capture(context, db, modality)
        if (owner == null) check(p.edit().putString("$modality.owner", user).commit())
        val base = p.getString("$modality.base", null)
        // Persiste os IDs antes de trocar a base, para repetir exclusões de GPS se a rede cair.
        base?.let { hash -> runCatching {
            CloudPlanCodec.decode(context, modality, baselineFile(context, modality).readFully(), hash).backup.workoutLogs
        }.getOrNull()?.let { CloudRoutes.remember(context, user, modality, it) } }
        val delete = p.getBoolean("$modality.delete", false)
        updateStatus(context, modality, "Sincronizando seus planos…")
        val cloud = if (!refreshNow && !delete && !restoreOnly && base == local.hash)
            p.getLong("$modality.revision", 0).takeIf { it > 0 }?.let { CloudPlanRecord(it, local.hash, local.bytes) }
            else remote.read(user, modality)
        if (!validAccount()) return@withLock
        check(p.edit().remove("$modality.refreshRequired").commit())
        if (delete && cloud == null) {
            CloudRoutes.clear(context, user, modality, null, remote, ::validAccount)
            if (!validAccount()) return@withLock
            check(p.edit().remove("$modality.delete").remove("$modality.base").remove("$modality.revision").commit())
            baselineFile(context, modality).delete()
            updateStatus(context, modality, "Nenhum conteúdo de plano permanece na nuvem.")
            return@withLock
        }
        val action = if (delete) CloudPlanAction.PUSH else if (restoreOnly && cloud != null) CloudPlanAction.PULL
            else cloudPlanAction(local.hash, local.hasData, base, cloud?.hash)
        var syncedSnapshot = local
        var syncedHash = cloud?.hash
        when (action) {
            CloudPlanAction.CONFLICT -> {
                val record = requireNotNull(cloud)
                val remoteBackup = CloudPlanCodec.decode(context, modality, record.bytes, record.hash).backup
                val baseline = base?.let { hash -> runCatching {
                    CloudPlanCodec.decode(context, modality, baselineFile(context, modality).readFully(), hash).backup
                }.getOrNull() } ?: if (!CloudPlanSnapshot(remoteBackup,record.bytes,record.hash).hasData && record.updatedAt > 0)
                    baselineBeforeRemoteClear(local.backup,record.updatedAt) else null
                val merged = mergeCloudPlans(context,baseline,local.backup,remoteBackup)
                val snapshot = CloudPlanCodec.encode(merged.backup)
                BackupManager(context).saveBeforeCloudRestore()
                CloudRoutes.remember(context,user,modality,remoteBackup.workoutLogs)
                val saved = if (snapshot.hash == record.hash) record else remote.write(user,modality,record.revision,snapshot)
                if (!validAccount()) return@withLock
                db.withTransaction {
                    check(validAccount() && db.activeRunDao().getActiveRun() == null) { "Account or run changed" }
                    check(CloudPlanCodec.capture(context,db,modality).hash == local.hash) { "Local data changed during synchronization" }
                    val mergedKeys = merged.backup.workoutLogs.map { Triple(it.id,it.workoutId,it.finalizadoEm) }.toSet()
                    val retained = local.backup.workoutLogs.filter { log -> Triple(
                        merged.localLogIds[log.id] ?: log.id, merged.localWorkoutIds[log.workoutId] ?: log.workoutId,log.finalizadoEm) in mergedKeys
                    }.map { it.workoutId }.distinct().flatMap { id -> db.routePointDao().getPointsListForWorkout(id).map { point ->
                        point.copy(workoutId=merged.localWorkoutIds[id] ?: id)
                    } }
                    BackupManager(context).restoreModality(db,snapshot.backup.copy(routePoints=retained))
                }
                saveBase(context,modality,saved.revision,snapshot)
                syncedSnapshot = snapshot
                syncedHash = saved.hash
                snapshot.backup.profile?.let {
                    com.elite.sch.app.worker.ReminderScheduler.scheduleDailyReminder(context,modality,it.lembreteHora,it.lembreteMinuto,it.lembretesAtivos)
                }
            }
            CloudPlanAction.SAME -> {
                saveBase(context, modality, cloud?.revision ?: 0, local)
            }
            CloudPlanAction.PUSH -> {
                val snapshot = if (delete) CloudPlanCodec.encode(ModalityBackup(modality)) else local
                val result = remote.write(user, modality, cloud?.revision ?: 0, snapshot)
                if (!validAccount()) return@withLock
                saveBase(context, modality, result.revision, snapshot)
                syncedSnapshot = snapshot
                syncedHash = result.hash
            }
            CloudPlanAction.PULL -> {
                val record = requireNotNull(cloud)
                val snapshot = CloudPlanCodec.decode(context, modality, record.bytes, record.hash)
                if (restoreOnly) BackupManager(context).saveBeforeCloudRestore()
                db.withTransaction {
                    check(validAccount() && db.activeRunDao().getActiveRun() == null) { "A conta ou a corrida mudou. Tente novamente." }
                    check(CloudPlanCodec.capture(context, db, modality).hash == local.hash) { "Os dados locais mudaram. Tente novamente." }
                    val remoteLogs = snapshot.backup.workoutLogs.map { Triple(it.id, it.workoutId, it.finalizadoEm) }.toSet()
                    val retainedRoutes = local.backup.workoutLogs.filter { Triple(it.id, it.workoutId, it.finalizadoEm) in remoteLogs }
                        .map { it.workoutId }.distinct().flatMap { db.routePointDao().getPointsListForWorkout(it) }
                    BackupManager(context).restoreModality(db, snapshot.backup.copy(routePoints = retainedRoutes))
                }
                saveBase(context, modality, record.revision, snapshot)
                syncedSnapshot = snapshot
                snapshot.backup.profile?.let {
                    com.elite.sch.app.worker.ReminderScheduler.scheduleDailyReminder(context, modality, it.lembreteHora, it.lembreteMinuto, it.lembretesAtivos)
                } ?: com.elite.sch.app.worker.ReminderScheduler.cancelReminder(context, modality)
            }
        }
        if (delete) {
            CloudRoutes.clear(context, user, modality, syncedHash, remote, ::validAccount)
            if (!validAccount()) return@withLock
            check(p.edit().remove("$modality.delete").commit())
        } else if (syncedHash != null) {
            CloudRoutes.sync(context, user, modality, syncedSnapshot.backup, syncedHash, remote,
                refresh = refreshNow || action == CloudPlanAction.PULL || action == CloudPlanAction.CONFLICT,
                upload = p.getBoolean("$user.enabled", false) && p.getBoolean("$user.routes", false), valid = ::validAccount)
        }
        if (!validAccount()) return@withLock
        updateStatus(context, modality, if (!local.hasData && cloud == null && !delete) "Nenhum plano para sincronizar nesta modalidade." else "Sincronizado com sua conta.")
        // Uma edição durante o envio fica no Room e ganha outra tentativa, sem substituir seu hash pelo antigo.
        if ((local.hasData || cloud != null || delete) && validAccount() && CloudPlanCodec.capture(context, db, modality).hash != p.getString("$modality.base", null))
            schedule(context, user, modality, refresh = false)
    }

    private fun saveBase(context: Context, modality: String, revision: Long, snapshot: CloudPlanSnapshot) {
        val file = baselineFile(context, modality)
        val output = file.startWrite()
        try { output.write(snapshot.bytes); file.finishWrite(output) }
        catch (error: Exception) { file.failWrite(output); throw error }
        check(prefs(context).edit().putString("$modality.base", snapshot.hash).putLong("$modality.revision", revision)
            .putLong("$modality.syncedAt", System.currentTimeMillis()).commit())
    }

    fun restoreCloud(context: Context, modality: String) {
        val user = uid() ?: return
        scope.launch {
            try { withTimeout(90_000) { sync(context.applicationContext, user, modality, refresh = true, restoreOnly = true) } }
            catch (timeout: TimeoutCancellationException) { updateStatus(context, modality, "A restauração demorou demais. Seus dados locais foram preservados. Tente novamente.", true) }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (error: Exception) {
                Log.w(TAG, "Falha ao restaurar plano", error)
                updateStatus(context, modality, "Não foi possível restaurar. Seus dados locais foram preservados. Tente novamente.", true)
            }
        }
    }
}

class CloudPlanWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val user = inputData.getString("uid") ?: return Result.failure()
        val modality = inputData.getString("modality") ?: return Result.failure()
        if (CloudPlanSync.uid() != user || modality !in CloudPlanCodec.modalities) return Result.success()
        return try {
            withTimeout(90_000) { CloudPlanSync.sync(applicationContext, user, modality, inputData.getBoolean("refresh", false)) }
            Result.success()
        } catch (error: TimeoutCancellationException) {
            retryOrStop(modality)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Log.w("CloudPlanSync", "Falha na sincronização de plano", error)
            val cause = generateSequence(error as Throwable?) { it.cause }.firstOrNull { it is FirebaseFirestoreException } as? FirebaseFirestoreException
            when {
                generateSequence(error as Throwable?) { it.cause }.any { it is CloudPlanConflict } -> {
                    applicationContext.getSharedPreferences("cloud_plans", Context.MODE_PRIVATE).edit()
                        .putBoolean("$modality.refreshRequired", true).commit()
                    CloudPlanSync.updateStatus(applicationContext, modality, "Atualizando as alterações dos seus aparelhos automaticamente.")
                    retryOrStop(modality)
                }
                cause?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED -> {
                    CloudPlanSync.updateStatus(applicationContext, modality, "A sincronização não foi autorizada pelo servidor. Seus dados continuam neste aparelho.")
                    Result.failure()
                }
                error is IllegalArgumentException -> {
                    CloudPlanSync.updateStatus(applicationContext, modality, "Não foi possível validar o backup. Exporte um backup local e procure suporte.")
                    Result.failure()
                }
                else -> retryOrStop(modality)
            }
        }
    }

    private fun retryOrStop(modality: String): Result {
        CloudPlanSync.updateStatus(applicationContext, modality, "Envio pendente. Seus dados estão no aparelho. O app tentará novamente automaticamente quando houver conexão.")
        return if (runAttemptCount < 4) Result.retry() else Result.failure()
    }
}

class CloudPlanRetryWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        CloudPlanSync.scheduleAll(applicationContext, refresh = true)
        return Result.success()
    }
}
