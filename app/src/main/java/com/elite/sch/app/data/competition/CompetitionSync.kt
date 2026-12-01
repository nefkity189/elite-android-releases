package com.elite.sch.app.data.competition

import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.util.Log
import com.elite.sch.app.service.RunState
import com.elite.sch.app.service.RunTrackingService
import com.elite.sch.app.ui.competition.DemoMission
import com.elite.sch.app.ui.competition.JoinBlockedException
import com.elite.sch.app.ui.competition.JoinBlockReason
import com.elite.sch.app.ui.competition.toJoinBlock
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await

/** Service-owned producer. Firestore's persistent Android write queue handles network retries.
 * Route evidence remains in Room; only a bounded private GPS window is replicated remotely.
 */
object CompetitionSync {
    val context get() = FirebaseApp.getInstance().applicationContext
    private fun prefs(context: Context) = context.getSharedPreferences("competition_sync", Context.MODE_PRIVATE)
    private var lastEnqueuedAt = 0L
    private var lastGpsSentAt = 0L
    private var inFlight = false
    private var scoringInFlight = false
    private var generation = 0L
    private val _finishedMission = MutableStateFlow<String?>(null)
    val finishedMission = _finishedMission.asStateFlow()
    private val _scoredMission = MutableStateFlow<String?>(null)
    val scoredMission = _scoredMission.asStateFlow()
    fun belongsTo(uid: String?): Boolean = uid != null && prefs(context).getString("uid", null) == uid
    fun deviceSessionId(): String {
        val store = context.getSharedPreferences("competition_device", Context.MODE_PRIVATE)
        return store.getString("session", null) ?: java.util.UUID.randomUUID().toString().also {
            store.edit().putString("session", it).commit()
        }
    }
    fun activeMission(): String? = prefs(context).let { if (it.getBoolean("finishRejected", false)) null else it.getString("mission", null) }
    fun hasRejectedFinish(): Boolean = prefs(context).getBoolean("finishRejected", false)
    fun pruneArchivedSessions(appContext: Context = context) {
        val archive = appContext.getSharedPreferences("competition_archived_sessions", Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val edit = archive.edit()
        archive.all.forEach { (key, value) ->
            val entry = runCatching { org.json.JSONObject(value as String) }.getOrNull() ?: return@forEach
            val savedAt = entry.optLong("archivedAt", 0L)
            if (savedAt <= 0L) edit.putString(key, entry.put("archivedAt", now).toString())
            else if (now - savedAt >= 30L * 24 * 60 * 60 * 1000) edit.remove(key)
        }
        check(edit.commit())
    }
    fun clearArchivedSessions(appContext: Context, uid: String? = null) {
        val archive = appContext.getSharedPreferences("competition_archived_sessions", Context.MODE_PRIVATE)
        val edit = archive.edit()
        if (uid == null) edit.clear() else archive.all.filter { (key, value) ->
            key.startsWith("$uid:") && runCatching { org.json.JSONObject(value as String).optBoolean("rejected") }.getOrDefault(false)
        }.keys.forEach { edit.remove(it) }
        check(edit.commit())
    }
    fun clearLocalData(appContext: Context) {
        detach()
        check(prefs(appContext).edit().clear().commit())
        clearArchivedSessions(appContext)
    }
    fun clearRejectedSession(appContext: Context, uid: String) {
        val session = prefs(appContext)
        if (session.getString("uid", null) == uid && session.getBoolean("finishRejected", false)) check(session.edit().remove("finishPoints").remove("finishDistance").remove("finishTime").commit())
    }
    fun activeTargetMeters(): Int = prefs(context).getInt("target", 0)
    fun activeWorkoutId(): Long = prefs(context).getLong("workout", -1L)

    /** A cached mission ID is not proof that the athlete still has an active race. */
    suspend fun reconcileSession() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        if (!belongsTo(uid)) return
        val mission = activeMission() ?: return
        val p = prefs(context)
        val now = ServerTimeSync.now()
        val ref = FirebaseFirestore.getInstance().collection("missions").document(mission)
        val snapshots = try {
            kotlinx.coroutines.withTimeout(5_000L) {
                ref.get(com.google.firebase.firestore.Source.SERVER).await() to
                    ref.collection("players").document(uid).get(com.google.firebase.firestore.Source.SERVER).await()
            }
        } catch (_: kotlinx.coroutines.TimeoutCancellationException) {
            return // Keep local race evidence and allow the same race to resume offline.
        } catch (e: kotlinx.coroutines.CancellationException) { throw e
        } catch (e: com.google.firebase.firestore.FirebaseFirestoreException) {
            if (e.code == com.google.firebase.firestore.FirebaseFirestoreException.Code.UNAVAILABLE ||
                e.code == com.google.firebase.firestore.FirebaseFirestoreException.Code.DEADLINE_EXCEEDED) return
            throw e
        }
        val remoteMission = snapshots.first
        val startsAt = remoteMission.getTimestamp("startsAt")?.toDate()?.time ?: p.getLong("startsAt", 0)
        val player = snapshots.second
        val expired = CompetitionSessionPolicy.isExpired(startsAt, now)
        if (!CompetitionSessionPolicy.isTerminal(remoteMission.exists() && player.exists(), player.getTimestamp("finishedAt") != null,
                player.getTimestamp("withdrawnAt") != null, startsAt, now)) return
        if (expired && player.exists() && player.getTimestamp("finishedAt") == null && player.getTimestamp("withdrawnAt") == null) {
            OnlineCompetitionRepository().leaveMission(mission)
        }
        if (FirebaseAuth.getInstance().currentUser?.uid != uid || activeMission() != mission) return
        // Keep unconfirmed arrival evidence locally even after an expired race is released.
        if (p.contains("finishDistance")) {
            pruneArchivedSessions()
            check(context.getSharedPreferences("competition_archived_sessions", Context.MODE_PRIVATE).edit()
                .putString("$uid:$mission", org.json.JSONObject(p.all).put("archivedAt", System.currentTimeMillis()).toString()).commit()) {
                "Não foi possível preservar o resultado anterior. Tente novamente."
            }
        }
        val workout = activeWorkoutId()
        check(p.edit().clear().commit()) { "Não foi possível liberar a sessão anterior. Tente novamente." }
        detach()
        val room = RoomPresencePrefs.load(context)
        if (room?.missionId == mission && room.uid == uid) RoomPresenceCoordinator.onRoomLeft(context)
        val run = RunTrackingService.runState.value
        if (run.isRunning && run.workoutId == workout) {
            context.startService(Intent(context, RunTrackingService::class.java).setAction(RunTrackingService.ACTION_STOP))
            kotlinx.coroutines.withTimeout(10_000) {
                RunTrackingService.runState.first { !it.isRunning || it.workoutId != workout }
            }
        }
    }
    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()
    private val _joinBlock = MutableStateFlow<JoinBlockReason?>(null)
    val joinBlock = _joinBlock.asStateFlow()
    fun clearJoinBlock() { _joinBlock.value = null }
    private var otherDeviceReported = false
    
    // Callback para notificar quando a prova termina (detectado no serviço)
    private var onFinishCallback: (() -> Unit)? = null
    fun setOnFinishCallback(callback: (() -> Unit)?) { onFinishCallback = callback }
    private fun notifyFinish() { onFinishCallback?.invoke() }

    fun start(mission: DemoMission) {
        val uid = requireNotNull(FirebaseAuth.getInstance().currentUser?.uid) { "Faça login para competir." }
        val run = RunTrackingService.runState.value
        require(run.isRunning && !run.isFinished) { "Inicie o rastreamento GPS antes de entrar na prova." }
        require(mission.startsAt != null) { "Missão sem horário de largada." }
        // Usa horário do servidor para validar largada
        require(ServerTimeSync.isFresh) { "Sincronize o horario antes da largada." }
        val serverNow = ServerTimeSync.nowSync()
        require(serverNow >= mission.startsAt.toDate().time) { "Aguarde o horário da largada." }
        require(run.isGpsRequested) { "Ative o GPS para participar da competição." }
        val p = prefs(context)
        if (p.getString("mission", null) == mission.id && p.getString("uid", null) == uid) {
            if (p.getBoolean("finishConfirmed", false)) _finishedMission.value = mission.id
            else if (p.contains("finishDistance")) retryPendingFinish()
            return
        }
        check(!p.contains("finishDistance") || p.getBoolean("scoreConfirmed", false) || p.getBoolean("finishRejected", false)) {
            "O resultado anterior aguarda pontuacao do servidor. Entre na conta original para sincronizar."
        }
        generation++
        inFlight = false
        _finishedMission.value = null
        _scoredMission.value = null
        resetForNewRace(p, mission.id, uid, run.workoutId, mission.distance.meters,
            run.totalDistanceMeters.toFloat(), run.elapsedSeconds, System.currentTimeMillis(), mission.startsAt.toDate().time)
        lastEnqueuedAt = 0L
        lastGpsSentAt = 0L
        _error.value = null
        otherDeviceReported = false
        _joinBlock.value = null
    }

    internal fun resetForNewRace(p: android.content.SharedPreferences, mission: String, uid: String, workout: Long, target: Int, baseDistance: Float, baseTime: Long, capturedAt: Long, startsAt: Long) {
        p.edit().clear().putString("mission", mission).putString("uid", uid)
            .putLong("workout", workout).putInt("target", target).putFloat("baseDistance", baseDistance)
            .putLong("baseTime", baseTime).putLong("captureStartedAt", capturedAt).putLong("startsAt", startsAt).apply()
    }

    fun detach() {
        generation++
        inFlight = false
        onFinishCallback = null
        _finishedMission.value = null
        _scoredMission.value = null
        _error.value = null
        otherDeviceReported = false
        _joinBlock.value = null
    }

    fun stop() {
        detach()
        val p = prefs(context)
        if (!p.contains("finishDistance") || p.getBoolean("scoreConfirmed", false) || p.getBoolean("finishRejected", false)) p.edit().clear().apply()
    }

    /** Keeps an offline abandonment retry until Firestore confirms it. */
    suspend fun abandonActiveMission(): Boolean {
        val mission = activeMission() ?: return true
        val uid = prefs(context).getString("uid", null)
        if (uid == null || uid != FirebaseAuth.getInstance().currentUser?.uid) return false
        if (hasPendingFinish()) {
            _error.value = "Chegada pendente: aguarde a confirmacao do servidor antes de sair."
            return false
        }
        markAbandonPending()
        return try {
            OnlineCompetitionRepository().leaveMission(mission)
            stop()
            true
        } catch (failure: Exception) {
            _error.value = "Nao foi possivel registrar a desistência. Ela sera reenviada quando houver conexao."
            false
        }
    }

    suspend fun retryPendingAbandon() {
        if (prefs(context).getBoolean("abandonPending", false)) abandonActiveMission()
    }

    fun markAbandonPending() {
        if (activeMission() != null && !prefs(context).contains("finishDistance")) prefs(context).edit().putBoolean("abandonPending", true).apply()
    }

    fun hasPendingFinish(): Boolean = prefs(context).contains("finishDistance") && !prefs(context).getBoolean("finishConfirmed", false) && !prefs(context).getBoolean("finishRejected", false)
    fun hasConfirmedFinish(): Boolean = prefs(context).getBoolean("finishConfirmed", false)

    private fun stopConfirmedRun() {
        val p = prefs(context)
        val run = RunTrackingService.runState.value
        if (p.getBoolean("finishConfirmed", false) && run.isRunning && run.workoutId == p.getLong("workout", -1L)) {
            context.startService(Intent(context, RunTrackingService::class.java).apply {
                action = RunTrackingService.ACTION_STOP
            })
        }
    }

    fun restoreConfirmedFinish() {
        val p = prefs(context)
        if (belongsTo(FirebaseAuth.getInstance().currentUser?.uid) && p.getBoolean("finishConfirmed", false)) {
            _finishedMission.value = p.getString("mission", null)
            if (p.getBoolean("scoreConfirmed", false)) _scoredMission.value = p.getString("mission", null)
            stopConfirmedRun()
            scoreConfirmedFinish()
        }
    }

    fun retryPendingFinish() {
        val p = prefs(context)
        val uid = p.getString("uid", null) ?: return
        val mission = p.getString("mission", null) ?: return
        if (!hasPendingFinish() || uid != FirebaseAuth.getInstance().currentUser?.uid || inFlight) return
        val points = p.getString("finishPoints", null) ?: return
        val json = org.json.JSONArray(points)
        val evidence = (0 until json.length()).map { index ->
            val point = json.getJSONObject(index)
            mapOf("latitude" to point.getDouble("latitude"), "longitude" to point.getDouble("longitude"),
                "accuracy" to point.getDouble("accuracy"), "capturedAtMs" to point.getLong("capturedAtMs"))
        }
        if (evidence.isEmpty()) {
            _error.value = "Chegada pendente: nenhum ponto GPS valido para confirmar a prova."
            return
        }
        val db = FirebaseFirestore.getInstance()
        val missionRef = db.collection("missions").document(mission)
        val player = missionRef.collection("players").document(uid)
        val gps = missionRef.collection("gpsPrivate").document(uid)
        val elapsed = p.getLong("finishTime", 0L)
        val values = mapOf<String, Any>("progressKm" to p.getFloat("finishDistance", 0f).toDouble().coerceAtMost(p.getInt("target", 0).toDouble()) / 1000.0,
            "timeSec" to elapsed, "lastUpdatedAt" to FieldValue.serverTimestamp(),
            "finishedAt" to FieldValue.serverTimestamp(),
            "paceSecPerKm" to elapsed.toDouble() * 1000.0 / p.getInt("target", 1).coerceAtLeast(1))
        val attemptGeneration = generation
        lastEnqueuedAt = SystemClock.elapsedRealtime()
        inFlight = true
        _error.value = "Chegada pendente; aguardando confirmacao do Firebase."
        Log.i("CompetitionSync", "finish mission=$mission points=${evidence.size} distance=${values["progressKm"]} time=$elapsed")
        db.runTransaction { tx ->
            val remoteMission = tx.get(missionRef)
            val remote = tx.get(player)
            if (remote.contains("withdrawnAt")) throw JoinBlockedException(JoinBlockReason.WITHDRAWN)
            if (remote.getString("sessionId") != deviceSessionId()) throw JoinBlockedException(JoinBlockReason.OTHER_DEVICE)
            if (remote.getTimestamp("finishedAt") == null) {
                tx.update(player, values)
                tx.set(gps, mapOf("points" to evidence, "updatedAt" to FieldValue.serverTimestamp()))
                tx.set(missionRef.collection("finishRequests").document(uid), mapOf("finishedAt" to FieldValue.serverTimestamp()))
                if (remoteMission.getString("winnerUid") == null) tx.update(missionRef, mapOf(
                    "winnerUid" to uid, "winnerFinishedAt" to FieldValue.serverTimestamp(), "winnerTimeSec" to elapsed))
            }
            true
        }.addOnSuccessListener {
            if (generation != attemptGeneration || FirebaseAuth.getInstance().currentUser?.uid != uid) return@addOnSuccessListener
            inFlight = false
            p.edit().putBoolean("finishConfirmed", true).apply()
            _error.value = null
            _finishedMission.value = mission
            stopConfirmedRun()
            scoreConfirmedFinish()
            notifyFinish()
        }.addOnFailureListener { failure ->
            if (generation != attemptGeneration || FirebaseAuth.getInstance().currentUser?.uid != uid) return@addOnFailureListener
            inFlight = false
            Log.e("CompetitionSync", "finish failed mission=$mission points=${evidence.size} distance=${values["progressKm"]} time=$elapsed", failure)
            val reason = failure.toJoinBlock().reason
            if (reason == JoinBlockReason.OTHER_DEVICE || reason == JoinBlockReason.WITHDRAWN) {
                pruneArchivedSessions()
                val archived = context.getSharedPreferences("competition_archived_sessions", Context.MODE_PRIVATE).edit()
                    .putString("$uid:$mission", org.json.JSONObject(p.all).put("archivedAt", System.currentTimeMillis()).put("rejected", true).toString()).commit()
                if (archived && p.edit().putBoolean("finishRejected", true).commit()) {
                    val run = RunTrackingService.runState.value
                    if (run.isRunning && run.workoutId == p.getLong("workout", -1L))
                        context.startService(Intent(context, RunTrackingService::class.java).setAction(RunTrackingService.ACTION_STOP))
                    _error.value = if (reason == JoinBlockReason.OTHER_DEVICE) "Chegada não enviada: esta prova está vinculada a outro aparelho." else "Chegada não enviada: você abandonou esta prova."
                    if (!otherDeviceReported) { otherDeviceReported = true; _joinBlock.value = reason }
                } else _error.value = "Não foi possível preservar a chegada no aparelho. Tente novamente."
            } else if (reason == JoinBlockReason.OFFLINE) {
                _error.value = "Chegada pendente. Verifique a conexão; tentaremos novamente."
            } else {
                _error.value = "Chegada pendente: o servidor recusou ou não conseguiu processar o envio. Tente novamente."
            }
        }
    }

    fun scoreConfirmedFinish() {
        val p = prefs(context)
        val uid = p.getString("uid", null) ?: return
        val mission = p.getString("mission", null) ?: return
        if (!p.getBoolean("finishConfirmed", false) || p.getBoolean("scoreConfirmed", false) ||
            uid != FirebaseAuth.getInstance().currentUser?.uid || scoringInFlight) return
        val db = FirebaseFirestore.getInstance()
        val missionRef = db.collection("missions").document(mission)
        val playerRef = missionRef.collection("players").document(uid)
        val userRef = db.collection("users").document(uid)
        val historyRef = userRef.collection("competitionHistory").document(mission)
        scoringInFlight = true
        db.runTransaction { tx ->
            val history = tx.get(historyRef)
            if (!history.exists()) {
                val request = missionRef.collection("finishRequests").document(uid)
                val oldRequest = tx.get(request)
                val player = tx.get(playerRef)
                val finishedAt = player.getTimestamp("finishedAt")
                if (!oldRequest.exists() && finishedAt != null) tx.set(request, mapOf("finishedAt" to finishedAt))
            }
            history.exists()
        }.addOnSuccessListener { scored ->
            scoringInFlight = false
            if (!scored) return@addOnSuccessListener
            if (uid == FirebaseAuth.getInstance().currentUser?.uid && p.getString("mission", null) == mission) {
                p.edit().putBoolean("scoreConfirmed", true).apply()
                _scoredMission.value = mission
                _error.value = null
            }
        }.addOnFailureListener { failure ->
            scoringInFlight = false
            Log.e("CompetitionSync", "score failed mission=$mission", failure)
            _error.value = "Pontuação pendente. Tentaremos novamente."
        }
    }

    fun raceState(raw: RunState): RunState {
        val p = prefs(context)
        if (!p.contains("mission") || raw.workoutId != p.getLong("workout", -1L)) return raw.copy(totalDistanceMeters = 0.0, elapsedSeconds = 0)
        val distance = (raw.totalDistanceMeters - p.getFloat("baseDistance", 0f)).coerceAtLeast(0.0)
        val elapsed = ((ServerTimeSync.nowSync() - p.getLong("startsAt", Long.MAX_VALUE)) / 1000L).coerceAtLeast(0)
        val pace = if (distance >= 1.0) elapsed * 1000.0 / distance else null
        return raw.copy(totalDistanceMeters = distance, elapsedSeconds = elapsed, averagePaceSeconds = pace,
            averagePaceFormatted = com.elite.sch.app.tracker.PaceCalculator.formatPace(pace))
    }

    fun tick(context: Context, raw: RunState, force: Boolean = false) {
        val run = raceState(raw)
        val p = prefs(context)
        val mission = p.getString("mission", null) ?: return
        val uid = p.getString("uid", null) ?: return
        if (p.contains("finishDistance")) {
            if (SystemClock.elapsedRealtime() - lastEnqueuedAt >= 10_000L) retryPendingFinish()
            return
        }
        if (uid != FirebaseAuth.getInstance().currentUser?.uid ||
            run.workoutId != p.getLong("workout", -1L) || !run.isRunning || run.isPaused ||
            p.getBoolean("finishConfirmed", false)) return
        if (com.elite.sch.app.data.competition.ServerTimeSync.nowSync() < p.getLong("startsAt", Long.MAX_VALUE)) return
        val target = p.getInt("target", 0).toDouble()
        val distance = run.totalDistanceMeters
        if (target <= 0 || !distance.isFinite() || distance < 0 || run.elapsedSeconds < 0) return
        val finished = distance >= target
        if (inFlight && !finished) return
        val elapsed = run.elapsedSeconds
        val now = SystemClock.elapsedRealtime()
        if (!force && !finished && now - lastEnqueuedAt < 10_000L) return
        lastEnqueuedAt = now
        val db = FirebaseFirestore.getInstance()
        val player = db.collection("missions").document(mission).collection("players").document(uid)
        val values = hashMapOf<String, Any>(
            "sessionId" to deviceSessionId(),
            "progressKm" to distance.coerceAtMost(target) / 1000.0,
            "timeSec" to elapsed,
            "lastUpdatedAt" to FieldValue.serverTimestamp(),
            "clientElapsedRealtimeMs" to now
        )
        run.averagePaceSeconds?.takeIf { it.isFinite() && it >= 0 }?.let { values["paceSecPerKm"] = it }
        run.gpsAccuracy?.takeIf { it.isFinite() && it >= 0 }?.let { values["gpsAccuracyMeters"] = it.toDouble() }
        // Separate document: other participants must never read precise coordinates.
        val points = run.routePoints.filter {
            it.timestampMillis >= p.getLong("captureStartedAt", 0L) &&
                it.latitude.isFinite() && it.longitude.isFinite() && it.accuracy > 0 && it.accuracy <= 20
        }.takeLast(5).map {
            mapOf("latitude" to it.latitude, "longitude" to it.longitude,
                "accuracy" to it.accuracy.toDouble(), "capturedAtMs" to it.timestampMillis)
        }
        if (finished) {
            if (points.isEmpty()) {
                _error.value = "Chegada sem ponto GPS valido; aguardando nova leitura."
                return
            }
            val json = org.json.JSONArray()
            points.forEach { point -> json.put(org.json.JSONObject(point)) }
            if (!p.edit().putFloat("finishDistance", distance.toFloat()).putLong("finishTime", elapsed)
                    .putString("finishPoints", json.toString()).commit()) {
                _error.value = "Nao foi possivel salvar a chegada no aparelho."
                return
            }
            retryPendingFinish()
            return
        }
        val attemptGeneration = generation
        inFlight = true
        Log.i("CompetitionSync", "progress mission=$mission distance=${values["progressKm"]} time=$elapsed")
        player.update(values).addOnSuccessListener {
            if (generation != attemptGeneration || FirebaseAuth.getInstance().currentUser?.uid != uid) return@addOnSuccessListener
            inFlight = false
            _error.value = null
            if (points.isNotEmpty() && now - lastGpsSentAt >= 60_000L) {
                lastGpsSentAt = now
                player.parent.parent!!.collection("gpsPrivate").document(uid)
                    .set(mapOf("points" to points, "updatedAt" to FieldValue.serverTimestamp()))
                    .addOnFailureListener { failure ->
                        lastGpsSentAt = 0L
                        Log.e("CompetitionSync", "gpsPrivate failed mission=$mission points=${points.size}", failure)
                    }
            }
        }.addOnFailureListener { failure ->
            if (generation != attemptGeneration || FirebaseAuth.getInstance().currentUser?.uid != uid) return@addOnFailureListener
            inFlight = false
            Log.e("CompetitionSync", "players failed mission=$mission distance=${values["progressKm"]} time=$elapsed", failure)
            _error.value = "Não foi possível enviar o progresso. Tentaremos novamente."
        }

    }

    fun finish(run: RunState) = tick(context, run, force = true)
}
