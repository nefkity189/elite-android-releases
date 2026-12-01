package com.elite.sch.app.ui.competition

import android.util.Log
import androidx.lifecycle.viewModelScope
import com.elite.sch.app.data.competition.OnlineCompetitionRepository
import com.elite.sch.app.data.competition.OnlineMission
import com.elite.sch.app.data.competition.OnlineRankedUser
import com.elite.sch.app.data.competition.OnlineMissionResult
import com.elite.sch.app.data.competition.ServerTimeSync
import com.elite.sch.app.data.competition.expired
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.elite.sch.app.service.RunTrackingService
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.TimeUnit

enum class CompetitionDistance(val label: String, val meters: Int) {
    K25("2,5K", 2_500), K5("5K", 5_000), K10("10K", 10_000)
}

enum class MissionStatus {
    OPEN, NEEDS_ONE, CONFIRMED, LIVE, FINISHED, NOT_STARTED
}

data class DemoMission(
    val time: String,
    val distance: CompetitionDistance,
    val status: MissionStatus,
    val participants: Int,
    val id: String = "",
    val startsAt: Timestamp? = null,
    val timeZone: String = "America/Sao_Paulo",
    val results: List<OnlineMissionResult> = emptyList(),
    val maxPlayers: Int = Int.MAX_VALUE,
    /** ms restantes para entrada tardia; >0 significa que ainda pode entrar após a largada */
    val lateJoinWindowMs: Long = 0L
)

val DEMO_LATE_JOIN_WINDOW_MS = 5L * 60 * 1000 // 5 minutos

/** true se [nowMs] está entre a largada e 5 min depois dela (5:00.000 ainda vale; 5:00.001 não). */
fun isInsideLateJoinWindow(startMs: Long, nowMs: Long): Boolean =
    nowMs >= startMs && nowMs - startMs <= DEMO_LATE_JOIN_WINDOW_MS

/** Milissegundos que ainda restam para entrar depois da largada. 0 = janela fechada ou prova ainda não largou. */
fun DemoMission.lateJoinRemainingMs(nowMs: Long = ServerTimeSync.nowSync()): Long {
    val start = startsAt?.toDate()?.time ?: return 0L
    if (nowMs < start) return 0L
    return (DEMO_LATE_JOIN_WINDOW_MS - (nowMs - start)).coerceAtLeast(0L)
}

/** Corredores que já largaram, ainda não terminaram e não desistiram. */
fun DemoMission.racingRunners(): Int =
    results.count { it.startedAt != null && it.finishedAt == null && it.withdrawnAt == null }

fun DemoMission.canResume(uid: String?): Boolean = uid != null && results.any {
    it.uid == uid && it.startedAt != null && it.finishedAt == null && it.withdrawnAt == null
}

/** Only block locally when the loaded participant list can establish membership. */
fun joinBlockFor(mission: DemoMission, uid: String?, nowMs: Long): JoinBlockReason? {
    if (mission.status == MissionStatus.FINISHED) return null
    val own = mission.results.firstOrNull { it.uid == uid && uid != null }
    if (own?.withdrawnAt != null) return JoinBlockReason.WITHDRAWN
    if (own != null) return null
    val start = mission.startsAt?.toDate()?.time ?: return null
    if (nowMs <= 0) return null
    if (mission.results.size < mission.participants) return null
    if (nowMs - start > DEMO_LATE_JOIN_WINDOW_MS) return JoinBlockReason.LATE_WINDOW
    if (mission.participants == 0 && nowMs >= start) return JoinBlockReason.EMPTY_ROOM_EXPIRED
    if (mission.participants >= mission.maxPlayers) return JoinBlockReason.ROOM_FULL
    return null
}

fun DemoMission.canAutoStart(uid: String?, nowMs: Long): Boolean {
    val start = startsAt?.toDate()?.time ?: return false
    return uid != null && isInsideLateJoinWindow(start, nowMs) &&
        results.any { it.uid == uid && it.finishedAt == null && it.withdrawnAt == null } &&
        (readyRunners(nowMs) >= 2 || racingRunners() >= 1)
}

/** Pode entrar agora? Só se a prova está EM ANDAMENTO e a janela de 5 min ainda está aberta. */
fun DemoMission.canLateJoin(nowMs: Long = ServerTimeSync.nowSync()): Boolean {
    val start = startsAt?.toDate()?.time ?: return false
    return status == MissionStatus.LIVE && isInsideLateJoinWindow(start, nowMs)
}

fun DemoMission.elapsedMinutesSinceStart(nowMs: Long = ServerTimeSync.nowSync()): Long =
    ((nowMs - (startsAt?.toDate()?.time ?: 0L)) / 60_000L).coerceAtLeast(0L)

fun DemoMission.readyRunners(nowMs: Long = com.elite.sch.app.data.competition.ServerTimeSync.nowSync()): Int = results.count {
    val ready = it.readyAt?.toDate()?.time
    ready != null && nowMs - ready in 0L..com.elite.sch.app.data.competition.PRESENCE_WINDOW_MS && it.finishedAt == null && it.withdrawnAt == null
}

data class CompetitionDemoState(
    val distance: CompetitionDistance = CompetitionDistance.K5,
    val selectedMission: DemoMission = DemoMission("--:--", CompetitionDistance.K5, MissionStatus.OPEN, 0),
    val confirmed: Boolean = false,
    val raceFinished: Boolean = false,
    val distanceMeters: Int = 0,
    val resultTabState: Boolean = false,
    val rankingScope: Boolean = false,
    val rankingDistance: CompetitionDistance = CompetitionDistance.K5,
    val rankingHistory: Boolean = false,
    val achievementLocal: Boolean = false,
    val noticePush: Boolean = false,
    val shareKind: Int = 0,
    val onlineMissions: List<DemoMission> = emptyList(),
    val onlineRanking: List<OnlineRankedUser> = emptyList(),
    val onlineStateRanking: List<OnlineRankedUser> = emptyList(),
    val onlineUser: OnlineRankedUser? = null,
    val userProfileLoaded: Boolean = false,
    val joinBlock: JoinBlock? = null,
    val notice: String? = null,
    val onlineSyncError: String? = null,
    val online: Boolean = false
)

/** UI state for the live competition flow. */
class CompetitionDemoViewModel : ViewModel() {
    private val startMutex = Mutex()
    private val repository = OnlineCompetitionRepository()
    private val _state = MutableStateFlow(CompetitionDemoState())
    val state: StateFlow<CompetitionDemoState> = _state.asStateFlow()
    private var missionsJob: Job? = null
    private var rankingJob: Job? = null
    private var stateRankingJob: Job? = null
    private var progressJob: Job? = null
    private var userJob: Job? = null
    private var observedCompetitionState: String? = null
    private var uiActive = true
    private var rankingVisible = false
    private val auth = FirebaseAuth.getInstance()
    private var observedUid: String? = null
    private val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        val uid = firebaseAuth.currentUser?.uid
        if (uid != observedUid) {
            observedUid = uid
            onAccountChanged(uid)
        }
    }

    init {
        viewModelScope.launch {
            com.elite.sch.app.data.competition.CompetitionSync.joinBlock.collect { reason ->
                if (reason != null) _state.update { it.copy(joinBlock = JoinBlock(reason)) }
            }
        }
        viewModelScope.launch {
            com.elite.sch.app.data.competition.CompetitionSync.error.collect { error ->
                _state.update { it.copy(onlineSyncError = error) }
            }
        }
            // Inicializa sincronização de horário com servidor
        viewModelScope.launch {
            while (true) {
                if (auth.currentUser != null && uiActive) {
                    try { ServerTimeSync.now() }
                    catch (timeout: kotlinx.coroutines.TimeoutCancellationException) { reportError("Sincronização de horário demorou; tentaremos novamente.") }
                    catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
                    catch (error: Exception) { Log.w("OnlineCompetition", "Falha ao sincronizar horário", error); reportError("Não foi possível sincronizar o horário. Tente novamente.") }
                    com.elite.sch.app.data.competition.CompetitionSync.scoreConfirmedFinish()
                }
                kotlinx.coroutines.delay(30_000L)
            }
        }
        viewModelScope.launch {
            com.elite.sch.app.data.competition.CompetitionSync.finishedMission.collect { missionId ->
                if (missionId != null && missionId == _state.value.selectedMission.id) {
                    _state.update { it.copy(raceFinished = true) }
                }
            }
        }
        auth.addAuthStateListener(authListener)
    }

    private fun onAccountChanged(uid: String?) {
        missionsJob?.cancel(); missionsJob = null
        rankingJob?.cancel(); rankingJob = null
        stateRankingJob?.cancel(); stateRankingJob = null
        userJob?.cancel(); userJob = null
        progressJob?.cancel(); progressJob = null
        observedCompetitionState = null
        if (!com.elite.sch.app.data.competition.CompetitionSync.belongsTo(uid)) {
            com.elite.sch.app.data.competition.CompetitionSync.detach()
            ServerTimeSync.invalidate()
        }
        _state.update { current ->
            CompetitionDemoState(distance = CompetitionDistance.entries.firstOrNull {
                com.elite.sch.app.data.competition.CompetitionSync.belongsTo(uid) &&
                    it.meters == com.elite.sch.app.data.competition.CompetitionSync.activeTargetMeters()
            } ?: current.distance, online = false)
        }
        if (uid != null) {
            com.elite.sch.app.data.competition.CompetitionSync.restoreConfirmedFinish()
            viewModelScope.launch {
                com.elite.sch.app.data.competition.CompetitionSync.retryPendingAbandon()
                com.elite.sch.app.data.competition.CompetitionSync.retryPendingFinish()
            }
            observeDistance(_state.value.distance)
            observeRanking(null)
            userJob = viewModelScope.launch {
                repository.observeCurrentUser()
                    .catch { error -> Log.w("OnlineCompetition", "Falha ao carregar perfil", error); _state.update { it.copy(onlineSyncError = "Não foi possível carregar seu perfil.", userProfileLoaded = true) } }
                    .collect { user ->
                        val newState = user?.state?.trim()?.uppercase()?.takeIf { it.length == 2 }
                        val changed = newState != observedCompetitionState
                        observedCompetitionState = newState
                        _state.update { it.copy(onlineUser = user, userProfileLoaded = true) }
                        // A change in profile UF must replace the active room feed immediately.
                        if (changed && newState != null) {
                            observeDistance(_state.value.distance)
                            observeRanking(newState)
                        }
                    }
            }
        }
    }

    override fun onCleared() {
        auth.removeAuthStateListener(authListener)
        missionsJob?.cancel(); rankingJob?.cancel(); stateRankingJob?.cancel(); userJob?.cancel(); progressJob?.cancel()
        super.onCleared()
    }

    private fun observeRanking(state: String?) {
        if (state == null) rankingJob?.cancel() else stateRankingJob?.cancel()
        if (!rankingVisible) return
        val job = viewModelScope.launch {
            repository.observeRanking(state, _state.value.rankingDistance)
                .catch { error -> Log.w("OnlineCompetition", "Falha ao carregar ranking", error); _state.update { it.copy(onlineSyncError = "Não foi possível carregar o ranking.") } }
                .collect { ranking -> _state.update {
                    if (state == null) it.copy(onlineRanking = ranking) else it.copy(onlineStateRanking = ranking)
                } }
        }
        if (state == null) rankingJob = job else stateRankingJob = job
    }

    fun chooseDistance(value: CompetitionDistance) {
        _state.update { it.copy(distance = value) }
        setRankingDistance(value)
        observeDistance(value)
    }

    private fun observeDistance(distance: CompetitionDistance) {
        missionsJob?.cancel()
        if (!uiActive) return
        missionsJob = viewModelScope.launch {
            try { ServerTimeSync.now() } catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled
            } catch (error: Exception) {
                Log.w("OnlineCompetition", "Falha ao sincronizar horário", error)
                reportError("Não foi possível sincronizar o horário. Verifique a conexão e tente novamente."); return@launch
            }
            repository.observeMissions(distance, _state.value.selectedMission.id)
                .combine(flow { while (true) { emit(ServerTimeSync.nowSync()); kotlinx.coroutines.delay(1_000L) } }) { missions, _ -> missions }
                .catch { error ->
                    // Cancelling the old listener while the profile UF changes is expected.
                    if (error is kotlinx.coroutines.CancellationException) return@catch
                    Log.w("OnlineCompetition", "Falha ao carregar missões", error)
                    _state.update { it.copy(onlineSyncError = "Não foi possível atualizar as salas.", online = false) }
                }
                .collect { missions ->
                    val converted = missions.map { it.toDemoMission() }
                        .filterNot { mission ->
                            mission.status == MissionStatus.NOT_STARTED &&
                                (mission.startsAt?.toDate()?.time ?: Long.MAX_VALUE) < ServerTimeSync.nowSync()
                        }
                        .filterNot { mission ->
                            mission.status == MissionStatus.NEEDS_ONE &&
                                (mission.startsAt?.toDate()?.time ?: Long.MAX_VALUE) < ServerTimeSync.nowSync()
                        }
                    val serverNow = com.elite.sch.app.data.competition.ServerTimeSync.nowSync()
                                        _state.update { current ->
                        val selected = converted.firstOrNull { mission -> mission.id == current.selectedMission.id }
                            ?: converted.firstOrNull { mission -> mission.id == com.elite.sch.app.data.competition.CompetitionSync.finishedMission.value }
                            ?: current.selectedMission
                        current.copy(onlineMissions = converted, online = missions.none { it.fromCache }, onlineSyncError = null, selectedMission = selected,
                                                confirmed = selected.readyRunners(serverNow) >= 2,
                                                raceFinished = current.raceFinished || selected.id == com.elite.sch.app.data.competition.CompetitionSync.finishedMission.value)
                    }
                }
        }
    }
    fun chooseMission(mission: DemoMission) {
        setRankingDistance(mission.distance)
        val changed = mission.id != _state.value.selectedMission.id
        _state.update {
            it.copy(selectedMission = mission,
                raceFinished = if (changed) false else it.raceFinished,
                confirmed = mission.readyRunners() >= 2)
        }
        if (changed) observeDistance(mission.distance)
    }

    /**
     * Abre a sala de uma missão já inscrita (toque na notificação ou volta após o sistema encerrar o app).
     * Devolve false se a missão não aparecer em até 20 s.
     */
    suspend fun openRoomById(missionId: String): Boolean {
        val sync = com.elite.sch.app.data.competition.CompetitionSync
        val room = com.elite.sch.app.data.competition.RoomPresencePrefs.load(sync.context)
            ?.takeIf { it.missionId == missionId && it.uid == auth.currentUser?.uid }
        val target = room?.distanceMeters ?: if (sync.activeMission() == missionId && sync.belongsTo(auth.currentUser?.uid))
            sync.activeTargetMeters() else return false
        val distance = CompetitionDistance.entries.firstOrNull { it.meters == target } ?: return false
        if (_state.value.distance != distance || _state.value.onlineMissions.none { it.id == missionId }) {
            _state.update { it.copy(distance = distance) }
            observeDistance(distance)
        }
        val found = kotlinx.coroutines.withTimeoutOrNull(20_000L) {
            _state.first { current -> current.onlineMissions.any { it.id == missionId } }
                .onlineMissions.first { it.id == missionId }
        } ?: return false
        chooseMission(found)
        return true
    }

    fun reportError(message: String) { _state.update { it.copy(notice = message) } }
    fun clearNotice() { _state.update { it.copy(notice = null) } }

    fun setUiActive(active: Boolean) {
        if (uiActive == active) return
        uiActive = active
        if (active) observeDistance(_state.value.distance)
        else { missionsJob?.cancel(); setRankingVisible(false) }
    }

    fun setRankingVisible(visible: Boolean) {
        if (rankingVisible == visible) return
        rankingVisible = visible
        if (!visible) { rankingJob?.cancel(); stateRankingJob?.cancel(); return }
        observeRanking(null)
        observedCompetitionState?.let { observeRanking(it) }
    }

    suspend fun startRace(context: android.content.Context, mission: DemoMission): Boolean = startMutex.withLock {
        val uid = auth.currentUser?.uid ?: return@withLock false
        try {
            com.elite.sch.app.data.competition.CompetitionRaceStarter.start(context, mission)
            _state.update { it.copy(onlineSyncError = null) }
            true
        } catch (timeout: kotlinx.coroutines.TimeoutCancellationException) {
            reportError("A recuperação da prova demorou. Verifique a conexão e tente retomar novamente.")
            false
        } catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
        catch (error: Exception) {
            if (generateSequence<Throwable>(error) { it.cause?.takeIf { cause -> cause !== it } }.take(10).any { it is JoinBlockedException }) _state.update { it.copy(joinBlock = error.toJoinBlock()) }
            else { Log.w("OnlineCompetition", "Falha ao iniciar ou retomar a prova", error); reportError("Não foi possível iniciar ou retomar a prova. Verifique o GPS e a conexão e tente novamente.") }
            false
        }
    }

    fun stopOnlineProgressSync() {
        com.elite.sch.app.data.competition.CompetitionSync.stop()
    com.elite.sch.app.data.competition.CompetitionSync.setOnFinishCallback(null)
    }

    fun joinMission(mission: DemoMission, onDone: (DemoMission) -> Unit) {
        val requestUid = auth.currentUser?.uid
        _state.update { it.copy(notice = null) }
        viewModelScope.launch {
            runCatching {
                if (requestUid == null) throw JoinBlockedException(JoinBlockReason.NOT_SIGNED_IN)
                val currentState = repository.currentUserState()
                    ?: throw JoinBlockedException(JoinBlockReason.STATE_MISSING)
                val candidate = if (mission.id.isBlank()) OnlineCompetitionRepository.nextMission(mission.distance, mission.time, currentState) else OnlineMission(
                    id = mission.id,
                    distance = mission.distance,
                    startsAt = mission.startsAt ?: OnlineCompetitionRepository.nextMission(mission.distance, state = currentState).startsAt,
                    participants = mission.participants,
                    state = currentState,
                    timeZone = com.elite.sch.app.data.competition.competitionTimeZoneIdForState(currentState),
                    maxPlayers = Int.MAX_VALUE
                )
                val sync = com.elite.sch.app.data.competition.CompetitionSync
                sync.reconcileSession()
                if (RunTrackingService.runState.value.isRunning && sync.activeMission() != candidate.id) throw JoinBlockedException(JoinBlockReason.RUN_IN_PROGRESS)
                val room = com.elite.sch.app.data.competition.RoomPresencePrefs.load(sync.context)
                if (room != null && room.uid == requestUid && room.missionId != candidate.id &&
                    !room.expired(ServerTimeSync.nowSync(), System.currentTimeMillis())) throw JoinBlockedException(JoinBlockReason.IN_OTHER_ROOM)
                if (sync.belongsTo(requestUid) && sync.activeMission() != null && sync.activeMission() != candidate.id && !sync.hasConfirmedFinish())
                    throw JoinBlockedException(JoinBlockReason.OTHER_RACE_OPEN)
                repository.joinMission(candidate)
            }.onSuccess { joined ->
                if (auth.currentUser?.uid != requestUid) return@onSuccess
                val joinedDemo = joined.toDemoMission()
                // O retorno do join não traz os corredores; se o card clicado estava EM ANDAMENTO, mantém LIVE
                // (senão a tela cai em "Missão não iniciada" em vez da Sala).
                val updated = if (mission.status == MissionStatus.LIVE) joinedDemo.copy(status = MissionStatus.LIVE, results = mission.results) else joinedDemo
                val serverNow = com.elite.sch.app.data.competition.ServerTimeSync.nowSync()
                com.elite.sch.app.data.competition.RoomPresenceCoordinator.onRoomEntered(com.elite.sch.app.data.competition.CompetitionSync.context, updated)
                _state.update { it.copy(selectedMission = updated, confirmed = updated.readyRunners(serverNow) >= 2, joinBlock = null) }
                observeDistance(updated.distance)
                onDone(updated)
            }.onFailure { error ->
                if (auth.currentUser?.uid != requestUid) return@onFailure
                Log.e("OnlineCompetition", "Falha ao entrar na missão online", error)
                if (error is kotlinx.coroutines.CancellationException) throw error
                _state.update { it.copy(joinBlock = error.toJoinBlock()) }
            }
        }
    }

    fun dismissJoinBlock() { com.elite.sch.app.data.competition.CompetitionSync.clearJoinBlock(); _state.update { it.copy(joinBlock = null) } }
    fun showJoinBlock(reason: JoinBlockReason) { _state.update { it.copy(joinBlock = JoinBlock(reason)) } }
    fun refreshMissions() { observeDistance(_state.value.distance) }
    fun confirmMission() = Unit

    suspend fun updateRoomPresence(mission: DemoMission) {
        if (mission.id.isNotBlank()) repository.updateRoomPresence(mission.id)
    }

    fun leaveMission(mission: DemoMission, onDone: () -> Unit, onConfirmAbandon: (() -> Unit)? = null) {
        if (mission.id.isBlank()) {
            onDone()
            return
        }
        
            val serverNow = com.elite.sch.app.data.competition.ServerTimeSync.nowSync()
            val startsAtMs = mission.startsAt?.toDate()?.time ?: Long.MAX_VALUE
            val hasStarted = startsAtMs <= serverNow
        
            if (hasStarted) {
                // Prova já começou: pede confirmação de abandono
                onConfirmAbandon?.invoke()
                return
            }
        
            // Prova não começou: sai direto
        viewModelScope.launch {
            runCatching { repository.leaveMission(mission.id) }
                .onSuccess {
                    com.elite.sch.app.data.competition.RoomPresenceCoordinator.onRoomLeft(com.elite.sch.app.data.competition.CompetitionSync.context)
                    _state.update { it.copy(confirmed = false, selectedMission = it.selectedMission.copy(participants = (it.selectedMission.participants - 1).coerceAtLeast(0))) }
                    onDone()
                }
                .onFailure { error ->
                    Log.e("OnlineCompetition", "Falha ao sair da missão", error)
                    reportError("Não foi possível sair da sala. Tente novamente.")
                }
        }
    }
    
        fun confirmAbandonMission(mission: DemoMission, onDone: () -> Unit) {
            if (com.elite.sch.app.data.competition.CompetitionSync.hasPendingFinish()) {
                reportError("Chegada pendente: aguarde a confirmacao do servidor antes de sair.")
                return
            }
            if (mission.id.isBlank()) {
                onDone()
                return
            }
        
            // Para o GPS tracking
            viewModelScope.launch {
                runCatching { repository.leaveMission(mission.id) }
                    .onSuccess {
                        stopOnlineProgressSync()
                        com.elite.sch.app.data.competition.RoomPresenceCoordinator.onRoomLeft(com.elite.sch.app.data.competition.CompetitionSync.context)
                        val context = com.elite.sch.app.data.competition.CompetitionSync.context
                        context.startService(android.content.Intent(context, RunTrackingService::class.java).apply {
                            action = RunTrackingService.ACTION_STOP
                        })
                        _state.update { it.copy(confirmed = false, raceFinished = false, distanceMeters = 0) }
                        onDone()
                    }
                    .onFailure { error ->
                        Log.e("OnlineCompetition", "Falha ao abandonar missão", error)
                        reportError("Não foi possível registrar o abandono. Tente novamente.")
                    }
            }
        }
    fun updateRaceDistance(meters: Int) = _state.update { it.copy(distanceMeters = meters.coerceIn(0, it.selectedMission.distance.meters)) }
    fun finishRace() = _state.update { it.copy(raceFinished = true, distanceMeters = it.selectedMission.distance.meters) }
    fun setResultState(state: Boolean) = _state.update { it.copy(resultTabState = state) }
    fun setRankingScope(state: Boolean) {
        _state.update { it.copy(rankingScope = state) }
    }
    fun setRankingDistance(value: CompetitionDistance) {
        if (_state.value.rankingDistance == value) return
        _state.update { it.copy(rankingDistance = value, onlineRanking = emptyList(), onlineStateRanking = emptyList()) }
        observeRanking(null)
        observedCompetitionState?.let { observeRanking(it) }
    }
    fun setRankingHistory(value: Boolean) = _state.update { it.copy(rankingHistory = value) }
    fun setAchievementLocal(value: Boolean) = _state.update { it.copy(achievementLocal = value) }
    fun setNoticePush(value: Boolean) = _state.update { it.copy(noticePush = value) }
    fun setShareKind(value: Int) = _state.update { it.copy(shareKind = value.coerceIn(0, 5)) }
}

internal fun OnlineMission.toDemoMission(serverNow: Long = com.elite.sch.app.data.competition.ServerTimeSync.nowSync()): DemoMission {
    // A room is shown in the timezone chosen for its UF, never in the
    // emulator's timezone or a runner's manually altered device clock.
    val localTime = startsAt.toDate().toInstant().atZone(
        runCatching { java.time.ZoneId.of(timeZone) }.getOrDefault(com.elite.sch.app.data.competition.SEASON_ZONE_ID)
    )
    val started = localTime.toInstant().toEpochMilli() <= serverNow
    val allDone = results.isNotEmpty() && results.all { it.finishedAt != null || it.withdrawnAt != null }
    val hasFinisher = results.any { it.finishedAt != null }
    val status = when {
        started && allDone -> if (hasFinisher) MissionStatus.FINISHED else MissionStatus.NOT_STARTED
        started && serverNow > startsAt.toDate().time + 3 * 60 * 60 * 1000L -> if (hasFinisher) MissionStatus.FINISHED else MissionStatus.NOT_STARTED
        started && results.none { it.startedAt != null } && serverNow > startsAt.toDate().time + DEMO_LATE_JOIN_WINDOW_MS -> MissionStatus.NOT_STARTED
        started && participants < 2 -> if (hasFinisher) MissionStatus.FINISHED else MissionStatus.NOT_STARTED
        started && results.none { it.startedAt != null } -> MissionStatus.CONFIRMED
        started -> MissionStatus.LIVE
        participants >= 2 -> MissionStatus.CONFIRMED
        participants == 1 -> MissionStatus.NEEDS_ONE
        else -> MissionStatus.OPEN
    }
    return DemoMission(
        time = localTime.toLocalTime().toString().take(5),
        distance = distance,
        status = status,
        participants = participants,
        id = id,
        startsAt = startsAt,
        timeZone = timeZone,
        results = results,
        maxPlayers = maxPlayers,
        lateJoinWindowMs = lateJoinWindowMs
    )
}
