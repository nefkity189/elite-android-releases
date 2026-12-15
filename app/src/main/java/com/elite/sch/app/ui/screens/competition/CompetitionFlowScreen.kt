package com.elite.sch.app.ui.screens.competition

import android.content.Intent
import com.elite.sch.app.data.competition.pointsFor
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationEndReason
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.delay
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.CoroutineScope
import java.util.Locale
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import com.elite.sch.app.ui.components.CompetitionShareCardGenerator
import com.elite.sch.app.ui.components.ShareCardGenerator
import com.elite.sch.app.ui.components.EliteSymbol
import com.elite.sch.app.ui.components.competition.CompetitionAction
import com.elite.sch.app.ui.components.competition.CompetitionAvatar
import com.elite.sch.app.ui.components.competition.CompetitionBrand
import com.elite.sch.app.ui.components.competition.CompetitionCard
import com.elite.sch.app.ui.components.competition.CompetitionPill
import com.elite.sch.app.ui.components.competition.CompetitionShareIcon
import com.elite.sch.app.ui.components.competition.CompetitionText
import com.elite.sch.app.ui.components.competition.CompetitionTopBar
import com.elite.sch.app.ui.components.competition.CompetitionWatchIcon
import com.elite.sch.app.ui.components.competition.LeagueBadge
import com.elite.sch.app.ui.components.competition.RankingPersonRow
import com.elite.sch.app.ui.components.competition.SectionHeading
import com.elite.sch.app.ui.components.competition.StartCountdownOverlay
import com.elite.sch.app.ui.competition.CompetitionDemoViewModel
import com.elite.sch.app.ui.competition.CompetitionDistance
import com.elite.sch.app.ui.competition.DEMO_LATE_JOIN_WINDOW_MS
import com.elite.sch.app.ui.competition.canLateJoin
import com.elite.sch.app.ui.competition.canResume
import com.elite.sch.app.ui.competition.lateJoinRemainingMs
import com.elite.sch.app.ui.competition.DemoMission
import com.elite.sch.app.ui.competition.readyRunners
import com.elite.sch.app.ui.competition.MissionStatus
import com.elite.sch.app.ui.theme.Background
import com.elite.sch.app.ui.theme.Brass
import com.elite.sch.app.ui.theme.Card
import com.elite.sch.app.ui.theme.CardElevated
import com.elite.sch.app.ui.theme.EliteBodyFont
import com.elite.sch.app.ui.theme.EliteDisplayFont
import com.elite.sch.app.ui.theme.Line
import com.elite.sch.app.ui.theme.Olive
import com.elite.sch.app.ui.theme.OliveDark
import com.elite.sch.app.ui.theme.OliveSoft
import com.elite.sch.app.ui.theme.Red
import com.elite.sch.app.ui.theme.RedFill
import com.elite.sch.app.ui.theme.RedLine
import com.elite.sch.app.ui.theme.RedSoft
import com.elite.sch.app.ui.theme.RedText
import com.elite.sch.app.ui.theme.OnRed
import com.elite.sch.app.ui.theme.OnRedSoft
import com.elite.sch.app.ui.theme.Text as EliteText
import com.elite.sch.app.ui.theme.TextMuted
import com.elite.sch.app.ui.theme.rememberReducedMotion
import com.elite.sch.app.service.RunState
import com.elite.sch.app.service.RunTrackingService
import com.elite.sch.app.service.RoomPresenceService
import com.elite.sch.app.data.competition.PRESENCE_HEARTBEAT_MS
import com.elite.sch.app.data.competition.PRESENCE_WINDOW_MS
import com.elite.sch.app.data.competition.RoomPresenceCoordinator
import com.elite.sch.app.data.competition.RoomPresencePrefs
import com.elite.sch.app.data.competition.expired
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToLong

private enum class CompetitionPage { HUB, ROOM, NOT_STARTED, RACE, RESULT, RANKING, SEASON, ACHIEVEMENTS, SHARE, NOTICES, SPECTATE }

@Composable
fun CompetitionFlowScreen(runState: RunState, onClose: () -> Unit, onActiveRun: () -> Unit = onClose, onSignIn: () -> Unit = onClose, onPickState: () -> Unit = onClose) {
    val model: CompetitionDemoViewModel = viewModel()
    val state by model.state.collectAsState()
    var pageName by rememberSaveable { mutableStateOf(CompetitionPage.HUB.name) }
    val page = CompetitionPage.valueOf(pageName)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    fun leaveVoice() { context.stopService(Intent(context, com.elite.sch.app.service.RaceVoiceService::class.java)) }
    val connectivity = remember(context) { context.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager }
    fun hasNetwork(): Boolean {
        val network = connectivity.activeNetwork ?: return false
        return connectivity.getNetworkCapabilities(network)?.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    }
    var networkAvailable by remember { mutableStateOf(hasNetwork()) }
    androidx.compose.runtime.DisposableEffect(connectivity) {
        val callback = object : android.net.ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: android.net.Network) { networkAvailable = hasNetwork() }
            override fun onLost(network: android.net.Network) { networkAvailable = hasNetwork() }
            override fun onCapabilitiesChanged(network: android.net.Network, capabilities: android.net.NetworkCapabilities) { networkAvailable = hasNetwork() }
        }
        connectivity.registerDefaultNetworkCallback(callback)
        onDispose { connectivity.unregisterNetworkCallback(callback) }
    }
    var countdown by remember { mutableStateOf<Int?>(null) }
    var lastCountdownSecond by remember { mutableIntStateOf(-1) }
    var countdownMission by rememberSaveable { mutableStateOf("") }
    var lastJoinAttempt by remember { mutableStateOf<DemoMission?>(null) }
    val missionListState = rememberLazyListState()

    fun go(to: CompetitionPage) { model.clearNotice(); pageName = to.name }
    LaunchedEffect(page) { if (page == CompetitionPage.RESULT) leaveVoice() }
    var networkWasUnavailable by remember { mutableStateOf(!networkAvailable) }
    LaunchedEffect(networkAvailable) {
        if (networkAvailable && networkWasUnavailable) model.refreshMissions()
        networkWasUnavailable = !networkAvailable
    }
    LaunchedEffect(page, state.selectedMission.distance) {
        if (page == CompetitionPage.RESULT) model.setRankingDistance(state.selectedMission.distance)
    }

    fun joinVisible(mission: DemoMission) {
        lastJoinAttempt = mission
        val manager = context.getSystemService(android.content.Context.LOCATION_SERVICE) as android.location.LocationManager
        if (!androidx.core.location.LocationManagerCompat.isLocationEnabled(manager)) {
            model.reportError("Ative a localização do celular antes de confirmar a inscrição.")
            return
        }
        model.joinMission(mission) { joined ->
            model.chooseMission(joined)
            go(if (joined.status == MissionStatus.FINISHED) CompetitionPage.RESULT else CompetitionPage.ROOM)
        }
    }
    var pendingJoin by remember { mutableStateOf<DemoMission?>(null) }
    val alarmPermission = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()) {
        val mission = pendingJoin
        pendingJoin = null
        if (mission != null && com.elite.sch.app.data.competition.LargadaAlarmScheduler.canSchedule(context)) joinVisible(mission)
        else model.reportError("Permita alarmes e lembretes para receber a largada com a tela bloqueada.")
    }
    fun joinAfterLocation(mission: DemoMission) {
        if (com.elite.sch.app.data.competition.LargadaAlarmScheduler.canSchedule(context)) joinVisible(mission)
        else {
            pendingJoin = mission
            android.widget.Toast.makeText(context,"Permita alarmes e lembretes para ouvir a largada sem abrir a tela.",android.widget.Toast.LENGTH_LONG).show()
            alarmPermission.launch(Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                android.net.Uri.parse("package:${context.packageName}")))
        }
    }
    val locationPermission = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { granted ->
        val mission = pendingJoin
        pendingJoin = null
        if (granted && mission != null) joinAfterLocation(mission)
        else model.reportError("A localização precisa é necessária para preparar a largada com a tela bloqueada.")
    }

    // The displayed start comes from the mission's absolute start timestamp.
    // The phone clock is not an authoritative server clock.
    LaunchedEffect(page, state.selectedMission.id) {
        if (page != CompetitionPage.ROOM || state.selectedMission.id.isBlank()) return@LaunchedEffect
        var entered = false
        while (true) {
            var registered = false
            // Com o serviço de presença ativo, é ele quem grava (evita gravação dobrada).
            if (RoomPresenceService.running) {
                registered = true
            } else {
                try {
                    model.updateRoomPresence(model.state.value.selectedMission)
                    registered = true
                } catch (cancelled: kotlinx.coroutines.CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    android.util.Log.w("OnlineCompetition", "Não foi possível confirmar presença", failure)
                }
            }
            // Gravar a presença prova que a inscrição existe: agenda o alarme e sobe o serviço de presença.
            if (registered && !entered) {
                entered = true
                RoomPresenceCoordinator.onRoomEntered(context, model.state.value.selectedMission)
            }
            kotlinx.coroutines.delay(PRESENCE_HEARTBEAT_MS)
        }
    }
    // Ao voltar para o app (tirou do bolso, saiu de outro app), grava a presença na hora, sem esperar o próximo ciclo.
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { model.setUiActive(false) }
    }
    androidx.compose.runtime.DisposableEffect(lifecycleOwner, page) {
        val rankPage = page in listOf(CompetitionPage.RANKING, CompetitionPage.RESULT, CompetitionPage.SHARE)
        val resumed = lifecycleOwner.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)
        model.setUiActive(resumed)
        model.setRankingVisible(resumed && rankPage)
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                model.clearNotice()
                model.setUiActive(true)
                model.setRankingVisible(rankPage)
            } else if (event == androidx.lifecycle.Lifecycle.Event.ON_PAUSE) model.setUiActive(false)
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME &&
                page == CompetitionPage.ROOM &&
                model.state.value.selectedMission.id.isNotBlank()
            ) {
                scope.launch {
                    try { model.updateRoomPresence(model.state.value.selectedMission) }
                    catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
                    catch (failure: Exception) { android.util.Log.w("OnlineCompetition", "Presença ao voltar ao app falhou", failure) }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer); model.setRankingVisible(false) }
    }
    // Toque na notificação de largada: abre a sala da missão.
    val roomRequest by RoomPresenceCoordinator.openRoomRequest.collectAsState()
    LaunchedEffect(roomRequest) {
        val id = roomRequest ?: return@LaunchedEffect
        if (model.openRoomById(id)) go(CompetitionPage.ROOM)
        RoomPresenceCoordinator.openRoomRequest.value = null
    }
    // Se o sistema encerrou o app e a tela voltou na sala sem missão carregada, restaura a sala (ou volta ao início).
    LaunchedEffect(page, state.selectedMission.id) {
        if ((page == CompetitionPage.ROOM || page == CompetitionPage.RACE) && state.selectedMission.id.isBlank()) {
            val room = RoomPresencePrefs.load(context)
            val sync = com.elite.sch.app.data.competition.CompetitionSync
            val id = if (sync.belongsTo(com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid)) sync.activeMission() else null
            val restored = (id ?: room?.missionId)?.let { model.openRoomById(it) } ?: false
            if (!restored) go(CompetitionPage.HUB)
            else go(CompetitionPage.ROOM)
        }
    }
    LaunchedEffect(page, state.selectedMission.id) {
        if (page != CompetitionPage.ROOM) return@LaunchedEffect
        var syncKickMs = 0L
        var lastLoggedSecond = Long.MIN_VALUE
        while (true) {
            val mission = model.state.value.selectedMission
            val start = mission.startsAt?.toDate()?.time
            val fresh = com.elite.sch.app.data.competition.ServerTimeSync.isFresh
            val now = com.elite.sch.app.data.competition.ServerTimeSync.nowSync()
            val remaining = (start ?: Long.MAX_VALUE) - now
            // Relógio: a amostra do servidor vale 240 s. Se venceu perto da largada, o contador
            // não pode simplesmente sumir; ressincroniza em segundo plano (no máx. a cada 5 s)
            // e segue usando a estimativa (monotônica) enquanto isso. startRace() ressincroniza
            // de qualquer forma antes de largar.
            val clockReady = now > 0L
            if (!fresh && start != null && remaining < 90_000L) {
                val mono = android.os.SystemClock.elapsedRealtime()
                if (mono - syncKickMs > 5_000L) {
                    syncKickMs = mono
                    launch {
                        try { com.elite.sch.app.data.competition.ServerTimeSync.sync() }
                        catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
                        catch (e: Exception) { android.util.Log.w("OnlineCompetition", "Ressincronização antes da largada falhou", e) }
                    }
                }
            }
            // Diagnóstico (logcat, tag "CountdownDebug"): 1 linha por segundo perto da largada.
            if (start != null && remaining in -2_000L..6_000L) {
                val sec = remaining / 1000L
                if (sec != lastLoggedSecond) {
                    lastLoggedSecond = sec
                    android.util.Log.d(
                        "CountdownDebug",
                        "restam=${remaining}ms fresh=$fresh relogio=$clockReady prontos=${mission.readyRunners(now)} " +
                            "inscritos=${mission.participants} jaLargou=${countdownMission == mission.id} pagina=$page"
                    )
                }
            }
            if (clockReady && start != null && mission.readyRunners(now) >= 2 && countdownMission != mission.id) {
                if (remaining in 1L..3_000L) {
                    val second = ((remaining + 999L) / 1000L).toInt()
                    countdown = second
                    if (lastCountdownSecond != second) {
                        lastCountdownSecond = second
                        if (runState.vibrationEnabled) RunTrackingService.vibrateToggleConfirmation(context)
                    }
                } else if (remaining in -60_000L..0L) {
                    if (model.startRace(context, mission)) {
                        countdownMission = mission.id
                        countdown = 0
                        go(CompetitionPage.RACE)
                        break
                    }
                    countdown = null
                    // Allow a bounded retry if the server is still just before the official start.
                    kotlinx.coroutines.delay(2_000L)
                }
            } else countdown = null
            kotlinx.coroutines.delay(100L)
        }
    }
    LaunchedEffect(state.raceFinished, state.selectedMission.id) {
        if (state.raceFinished) go(CompetitionPage.RESULT)
    }
    LaunchedEffect(countdown) {
        if (countdown == 0) {
            if (runState.vibrationEnabled) {
                com.elite.sch.app.service.RunTrackingService.vibrateToggleConfirmation(context)
                kotlinx.coroutines.delay(180L)
                com.elite.sch.app.service.RunTrackingService.vibrateToggleConfirmation(context)
            }
            kotlinx.coroutines.delay(820L)
            countdown = null
        }
    }
    fun publishCard(kind: Int, shouldShare: Boolean) {
        scope.launch {
            val inviteDistance = if (kind == 3) state.rankingDistance else state.distance
            val mission = state.selectedMission.takeIf { it.id.isNotBlank() && it.distance == inviteDistance }
            val uid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
            val ownResult = mission?.results?.firstOrNull { it.uid == uid && it.finishedAt != null }
            val finishers = mission?.results.orEmpty().filter { it.finishedAt != null }
                .sortedBy { it.finishedAt?.toDate()?.time ?: Long.MAX_VALUE }
            val placement = ownResult?.let { result -> finishers.indexOfFirst { it.uid == result.uid }.takeIf { it >= 0 }?.plus(1) }
            val resultTime = ownResult?.timeSec?.takeIf { it > 0 }?.let { seconds -> "%02d:%02d".format(seconds / 60, seconds % 60) }
            val runnerName = state.onlineUser?.name ?: ownResult?.name
            val ranking = if (state.rankingScope) state.onlineStateRanking else state.onlineRanking
            val rankingIndex = ranking.indexOfFirst { it.uid == uid }
            val rankingPosition = rankingIndex.takeIf { it >= 0 }?.plus(1)
            val podium = finishers.take(3).map { com.elite.sch.app.ui.components.SharePodiumEntry(it.name, formatElapsed(it.timeSec)) }
            val neighbors = ranking.mapIndexed { index, user -> com.elite.sch.app.ui.components.ShareRankingEntry(index + 1, user.name, user.elo) }
                .filter { rankingPosition != null && kotlin.math.abs(it.position - rankingPosition) <= 1 }
            if ((kind == 0 && resultTime == null) || (kind == 1 && (placement == null || placement > 3)) || kind == 2 || (kind == 3 && rankingPosition == null)) {
                android.widget.Toast.makeText(context, "Dados reais ainda não disponíveis para este card", android.widget.Toast.LENGTH_LONG).show()
                return@launch
            }
            runCatching {
                withContext(Dispatchers.IO) {
                    val bitmap = CompetitionShareCardGenerator.render(context, kind, inviteDistance, mission?.time, mission?.participants, runnerName, resultTime, placement, state.onlineUser?.pointsFor(state.rankingDistance), podium, rankingPosition, state.onlineUser?.state.takeIf { state.rankingScope }, neighbors)
                    try { ShareCardGenerator.saveShareCard(context, bitmap) } finally { bitmap.recycle() }
                }
            }.onSuccess { uri ->
                if (shouldShare) {
                    val message = if (kind >= 4) "Participe da corrida ${com.elite.sch.app.ui.components.CompetitionInviteCopy.distanceLabel(inviteDistance)} no Elite. Foco, miss\u00e3o dada, miss\u00e3o cumprida."
                    else "Minha competi\u00e7\u00e3o no Elite: miss\u00e3o cumprida! Foco, miss\u00e3o dada, miss\u00e3o cumprida."
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "image/png"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_TEXT, message)
                        clipData = android.content.ClipData.newRawUri("Elite", uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(sendIntent, "Compartilhar card Elite"))
                } else {
                    android.widget.Toast.makeText(context, "Card salvo em Imagens/Elite", android.widget.Toast.LENGTH_LONG).show()
                }
            }.onFailure { error ->
                android.util.Log.e("CompetitionShare", "Falha ao gerar card de competi\u00e7\u00e3o", error)
                android.widget.Toast.makeText(context, "N\u00e3o foi poss\u00edvel gerar o card", android.widget.Toast.LENGTH_LONG).show()
            }
        }
    }

    BackHandler(enabled = true) {
        if (countdown != null) return@BackHandler
        if (page == CompetitionPage.HUB) onClose() else go(CompetitionPage.HUB)
    }

    Box(Modifier.fillMaxSize()) {
    Column(
        Modifier.fillMaxSize().background(Background).statusBarsPadding().navigationBarsPadding()
            .testTag("competition_flow"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        when (page) {
            CompetitionPage.HUB -> CompetitionHubScreen(
                state = state,
                runState = runState,
                networkAvailable = networkAvailable,
                listState = missionListState,
                onBlock = model::showJoinBlock,
                onBack = onClose,
                onDistance = model::chooseDistance,
                onMission = { mission ->
                    model.clearNotice()
                    lastJoinAttempt = mission
                    val uid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
                    val reason = com.elite.sch.app.ui.competition.joinBlockFor(mission, uid, com.elite.sch.app.data.competition.ServerTimeSync.nowSync())
                    if (mission.status == MissionStatus.FINISHED) { model.chooseMission(mission); go(CompetitionPage.RESULT) }
                    else if (reason != null) model.showJoinBlock(reason)
                    else if (androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED) joinAfterLocation(mission)
                    else { pendingJoin = mission; locationPermission.launch(android.Manifest.permission.ACCESS_FINE_LOCATION) }
                },
                onRanking = { model.setRankingDistance(state.distance); go(CompetitionPage.RANKING) },
                onAchievements = { go(CompetitionPage.ACHIEVEMENTS) },
                onSeason = { go(CompetitionPage.SEASON) },
                onNotices = { go(CompetitionPage.NOTICES) },
                    onShare = { mission -> model.chooseMission(mission); model.setShareKind(4); go(CompetitionPage.SHARE) },
                    onWatch = { go(CompetitionPage.SPECTATE); model.chooseMission(it) }
            )
            CompetitionPage.ROOM -> CompetitionRoomScreen(
                mission = state.selectedMission,
                confirmed = state.confirmed,
                onBack = { go(CompetitionPage.HUB) },
                onShare = { model.setShareKind(4); go(CompetitionPage.SHARE) },
                onRace = {
                    scope.launch { if (model.startRace(context, model.state.value.selectedMission)) go(CompetitionPage.RACE) }
                },
                onConfirm = model::confirmMission,
                                onLeave = { model.leaveMission(state.selectedMission, { leaveVoice(); go(CompetitionPage.HUB) }, { model.confirmAbandonMission(state.selectedMission) { leaveVoice(); go(CompetitionPage.HUB) } }) },
                                onConfirmAbandon = { model.confirmAbandonMission(state.selectedMission) { leaveVoice(); go(CompetitionPage.HUB) } } as () -> Unit,
                error = state.notice ?: state.onlineSyncError
            )
            CompetitionPage.NOT_STARTED -> NotStartedScreen(
                mission = state.selectedMission,
                onBack = { go(CompetitionPage.HUB) },
                onShare = { model.setShareKind(4); go(CompetitionPage.SHARE) },
                onNext = { go(CompetitionPage.HUB) }
            )
            CompetitionPage.RACE -> MissionRaceScreen(
                mission = state.selectedMission,
                runState = com.elite.sch.app.data.competition.CompetitionSync.raceState(runState),
                onBack = { go(CompetitionPage.ROOM) },
                onDesist = { model.confirmAbandonMission(state.selectedMission) { leaveVoice(); go(CompetitionPage.HUB) } }
            )
            CompetitionPage.RESULT -> MissionResultScreen(
                state = state,
                results = state.selectedMission.results,
                onBack = { go(CompetitionPage.HUB) },
                onRanking = { go(CompetitionPage.RANKING) },
                onShare = { model.setShareKind(0); go(CompetitionPage.SHARE) },
                onScope = model::setResultState
            )
            CompetitionPage.RANKING -> RankingScreen(
                state = state,
                ranking = if (state.rankingScope) state.onlineStateRanking else state.onlineRanking,
                onBack = { go(CompetitionPage.HUB) },
                onSeason = { go(CompetitionPage.SEASON) },
                onShare = { model.setShareKind(3); go(CompetitionPage.SHARE) },
                onScope = model::setRankingScope,
                onDistance = model::setRankingDistance,
                onHistory = model::setRankingHistory
            )
            CompetitionPage.SEASON -> SeasonScreen(
                user = state.onlineUser,
                onBack = { go(CompetitionPage.HUB) },
                onShare = { model.setShareKind(3); go(CompetitionPage.SHARE) }
            )
            CompetitionPage.ACHIEVEMENTS -> AchievementsScreen(
                user = state.onlineUser,
                local = state.achievementLocal,
                onBack = { go(CompetitionPage.HUB) },
                onRanking = { go(CompetitionPage.RANKING) },
                onShare = { go(CompetitionPage.SHARE) },
                onLocal = model::setAchievementLocal
            )
            CompetitionPage.SHARE -> {
                val shareMission = state.selectedMission.takeIf { it.id.isNotBlank() && it.distance == state.distance }
                val uid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
                val ownResult = shareMission?.results?.firstOrNull { it.uid == uid && it.finishedAt != null }
                val finishers = shareMission?.results.orEmpty().filter { it.finishedAt != null }
                    .sortedBy { it.finishedAt?.toDate()?.time ?: Long.MAX_VALUE }
                val placement = ownResult?.let { result -> finishers.indexOfFirst { it.uid == result.uid }.takeIf { it >= 0 }?.plus(1) }
                val resultTime = ownResult?.timeSec?.takeIf { it > 0 }?.let { seconds -> "%02d:%02d".format(seconds / 60, seconds % 60) }
                val ranking = if (state.rankingScope) state.onlineStateRanking else state.onlineRanking
                val rankingPosition = ranking.indexOfFirst { it.uid == uid }.takeIf { it >= 0 }?.plus(1)
                ShareScreen(
                    kind = state.shareKind,
                    distance = if (state.shareKind == 3) state.rankingDistance else state.distance,
                    missionTime = shareMission?.time,
                    participants = shareMission?.participants,
                    runnerName = state.onlineUser?.name ?: ownResult?.name,
                    resultTime = resultTime,
                    placement = placement,
                    elo = state.onlineUser?.pointsFor(state.rankingDistance),
                    podium = finishers.take(3).map { com.elite.sch.app.ui.components.SharePodiumEntry(it.name, formatElapsed(it.timeSec)) },
                    rankPosition = rankingPosition,
                    rankState = state.onlineUser?.state.takeIf { state.rankingScope },
                    neighbors = ranking.mapIndexed { index, user -> com.elite.sch.app.ui.components.ShareRankingEntry(index + 1, user.name, user.elo) }.filter { rankingPosition != null && kotlin.math.abs(it.position - rankingPosition) <= 1 },
                    onBack = { go(CompetitionPage.HUB) },
                    onKind = model::setShareKind,
                    onShare = { publishCard(state.shareKind, true) },
                    onSave = { publishCard(state.shareKind, false) }
                )
            }
            CompetitionPage.NOTICES -> NoticesScreen(
                push = state.noticePush,
                onBack = { go(CompetitionPage.HUB) },
                onPush = model::setNoticePush,
                onInvite = { model.setShareKind(4); go(CompetitionPage.SHARE) }
            )
            CompetitionPage.SPECTATE -> MissionSpectatorScreen(
                mission = state.selectedMission,
                onBack = { go(CompetitionPage.HUB) }
            )
        }
    }
    state.joinBlock?.let { block ->
        JoinBlockedSheet(block, mission = lastJoinAttempt, runState = runState, activeMission = state.onlineMissions.firstOrNull { it.id == com.elite.sch.app.data.competition.CompetitionSync.activeMission() }, onDismiss = model::dismissJoinBlock, onRetry = {
            model.dismissJoinBlock()
            lastJoinAttempt?.let { joinVisible(it) } ?: model.refreshMissions()
        }, onNext = {
            model.dismissJoinBlock()
            val uid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
            val now = com.elite.sch.app.data.competition.ServerTimeSync.nowSync()
            val index = state.onlineMissions.indexOfFirst { it.status != MissionStatus.FINISHED && com.elite.sch.app.ui.competition.joinBlockFor(it, uid, now) == null }
            if (index >= 0) scope.launch { missionListState.animateScrollToItem(index) }
        }, onSignIn = { model.dismissJoinBlock(); onSignIn() }, onPickState = { model.dismissJoinBlock(); onPickState() }, onRefresh = {
            model.dismissJoinBlock()
            model.refreshMissions()
        }, onActiveRun = {
            model.dismissJoinBlock()
            onActiveRun()
        }, onMyRace = {
            model.dismissJoinBlock()
            val sync = com.elite.sch.app.data.competition.CompetitionSync
            val id = sync.activeMission()
            if (sync.belongsTo(com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid) && id != null) scope.launch {
                if (model.openRoomById(id)) {
                    if (model.startRace(context, model.state.value.selectedMission)) go(CompetitionPage.RACE)
                }
                else android.widget.Toast.makeText(context, "Não foi possível abrir sua prova. Confira a conexão.", android.widget.Toast.LENGTH_LONG).show()
            }
        }, onMyRoom = {
            model.dismissJoinBlock()
            val roomId = RoomPresencePrefs.load(context)?.missionId
            if (roomId != null) scope.launch {
                if (model.openRoomById(roomId)) go(CompetitionPage.ROOM)
                else android.widget.Toast.makeText(context, "Não foi possível abrir sua sala. Confira a conexão.", android.widget.Toast.LENGTH_LONG).show()
            } else android.widget.Toast.makeText(context, "Sua sala não está disponível neste aparelho.", android.widget.Toast.LENGTH_LONG).show()
        })
    }
    countdown?.let { StartCountdownOverlay(it) }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun JoinBlockedSheet(block: com.elite.sch.app.ui.competition.JoinBlock, mission: DemoMission?, runState: RunState, activeMission: DemoMission?, onDismiss: () -> Unit, onRetry: () -> Unit, onNext: () -> Unit, onRefresh: () -> Unit, onMyRoom: () -> Unit, onMyRace: () -> Unit, onActiveRun: () -> Unit, onSignIn: () -> Unit, onPickState: () -> Unit) {
    val context = LocalContext.current
    val resources = androidx.compose.ui.platform.LocalResources.current
    val (titleId, bodyId) = when (block.reason) {
        com.elite.sch.app.ui.competition.JoinBlockReason.NOT_SIGNED_IN -> com.elite.sch.app.R.string.join_block_not_signed_in_title to com.elite.sch.app.R.string.join_block_not_signed_in_body
        com.elite.sch.app.ui.competition.JoinBlockReason.STATE_MISSING -> com.elite.sch.app.R.string.join_block_state_missing_title to com.elite.sch.app.R.string.join_block_state_missing_body
        com.elite.sch.app.ui.competition.JoinBlockReason.OTHER_STATE -> com.elite.sch.app.R.string.join_block_other_state_title to com.elite.sch.app.R.string.join_block_other_state_body
        com.elite.sch.app.ui.competition.JoinBlockReason.WITHDRAWN -> com.elite.sch.app.R.string.join_block_withdrawn_title to com.elite.sch.app.R.string.join_block_withdrawn_body
        com.elite.sch.app.ui.competition.JoinBlockReason.LATE_WINDOW -> com.elite.sch.app.R.string.join_block_late_window_title to com.elite.sch.app.R.string.join_block_late_window_body
        com.elite.sch.app.ui.competition.JoinBlockReason.EMPTY_ROOM_EXPIRED -> com.elite.sch.app.R.string.join_block_empty_room_expired_title to com.elite.sch.app.R.string.join_block_empty_room_expired_body
        com.elite.sch.app.ui.competition.JoinBlockReason.RUN_IN_PROGRESS -> com.elite.sch.app.R.string.join_block_run_in_progress_title to com.elite.sch.app.R.string.join_block_run_in_progress_body
        com.elite.sch.app.ui.competition.JoinBlockReason.IN_OTHER_ROOM -> com.elite.sch.app.R.string.join_block_in_other_room_title to com.elite.sch.app.R.string.join_block_in_other_room_body
        com.elite.sch.app.ui.competition.JoinBlockReason.OTHER_RACE_OPEN -> com.elite.sch.app.R.string.join_block_other_race_open_title to com.elite.sch.app.R.string.join_block_other_race_open_body
        com.elite.sch.app.ui.competition.JoinBlockReason.OTHER_DEVICE -> com.elite.sch.app.R.string.join_block_other_device_title to com.elite.sch.app.R.string.join_block_other_device_body
        com.elite.sch.app.ui.competition.JoinBlockReason.ROOM_FULL -> com.elite.sch.app.R.string.join_block_room_full_title to com.elite.sch.app.R.string.join_block_room_full_body
        com.elite.sch.app.ui.competition.JoinBlockReason.MISSION_INVALID -> com.elite.sch.app.R.string.join_block_mission_invalid_title to com.elite.sch.app.R.string.join_block_mission_invalid_body
        com.elite.sch.app.ui.competition.JoinBlockReason.OFFLINE -> com.elite.sch.app.R.string.join_block_offline_title to com.elite.sch.app.R.string.join_block_offline_body
        com.elite.sch.app.ui.competition.JoinBlockReason.PERMISSION_DENIED -> com.elite.sch.app.R.string.join_block_permission_denied_title to com.elite.sch.app.R.string.join_block_permission_denied_body
    }
    val title = if (titleId != 0) resources.getString(titleId) else "Não foi possível entrar"
    val primaryText = resources.getString(when (block.reason) {
        com.elite.sch.app.ui.competition.JoinBlockReason.NOT_SIGNED_IN -> com.elite.sch.app.R.string.join_block_not_signed_in_primary
        com.elite.sch.app.ui.competition.JoinBlockReason.STATE_MISSING -> com.elite.sch.app.R.string.join_block_state_missing_primary
        com.elite.sch.app.ui.competition.JoinBlockReason.OTHER_STATE -> com.elite.sch.app.R.string.join_block_other_state_primary
        com.elite.sch.app.ui.competition.JoinBlockReason.WITHDRAWN -> com.elite.sch.app.R.string.join_block_withdrawn_primary
        com.elite.sch.app.ui.competition.JoinBlockReason.LATE_WINDOW -> com.elite.sch.app.R.string.join_block_late_window_primary
        com.elite.sch.app.ui.competition.JoinBlockReason.EMPTY_ROOM_EXPIRED -> com.elite.sch.app.R.string.join_block_empty_room_expired_primary
        com.elite.sch.app.ui.competition.JoinBlockReason.RUN_IN_PROGRESS -> com.elite.sch.app.R.string.join_block_run_in_progress_primary
        com.elite.sch.app.ui.competition.JoinBlockReason.IN_OTHER_ROOM -> com.elite.sch.app.R.string.join_block_in_other_room_primary
        com.elite.sch.app.ui.competition.JoinBlockReason.OTHER_RACE_OPEN -> com.elite.sch.app.R.string.join_block_other_race_open_primary
        com.elite.sch.app.ui.competition.JoinBlockReason.OTHER_DEVICE -> com.elite.sch.app.R.string.join_block_other_device_primary
        com.elite.sch.app.ui.competition.JoinBlockReason.ROOM_FULL -> com.elite.sch.app.R.string.join_block_room_full_primary
        com.elite.sch.app.ui.competition.JoinBlockReason.MISSION_INVALID -> com.elite.sch.app.R.string.join_block_mission_invalid_primary
        com.elite.sch.app.ui.competition.JoinBlockReason.OFFLINE -> com.elite.sch.app.R.string.join_block_offline_primary
        com.elite.sch.app.ui.competition.JoinBlockReason.PERMISSION_DENIED -> com.elite.sch.app.R.string.join_block_permission_denied_primary
    })
    val tone = when (block.reason.tone) {
        com.elite.sch.app.ui.competition.JoinBlockTone.Go -> Olive
        com.elite.sch.app.ui.competition.JoinBlockTone.Wait -> com.elite.sch.app.ui.theme.Amber
        com.elite.sch.app.ui.competition.JoinBlockTone.Closed -> TextMuted
        com.elite.sch.app.ui.competition.JoinBlockTone.Denied -> Red
    }
    val reasonIcon = when (block.reason) {
        com.elite.sch.app.ui.competition.JoinBlockReason.NOT_SIGNED_IN -> Icons.Default.Person
        com.elite.sch.app.ui.competition.JoinBlockReason.STATE_MISSING,
        com.elite.sch.app.ui.competition.JoinBlockReason.OTHER_STATE -> Icons.Default.Place
        com.elite.sch.app.ui.competition.JoinBlockReason.LATE_WINDOW,
        com.elite.sch.app.ui.competition.JoinBlockReason.EMPTY_ROOM_EXPIRED -> Icons.Default.Schedule
        com.elite.sch.app.ui.competition.JoinBlockReason.WITHDRAWN -> Icons.Default.Stop
        com.elite.sch.app.ui.competition.JoinBlockReason.ROOM_FULL,
        com.elite.sch.app.ui.competition.JoinBlockReason.IN_OTHER_ROOM -> Icons.Default.Groups
        com.elite.sch.app.ui.competition.JoinBlockReason.OFFLINE,
        com.elite.sch.app.ui.competition.JoinBlockReason.PERMISSION_DENIED,
        com.elite.sch.app.ui.competition.JoinBlockReason.MISSION_INVALID -> Icons.Default.Warning
        else -> Icons.Default.Flag
    }
    val body = if (bodyId == 0) "Tente novamente." else if (block.reason == com.elite.sch.app.ui.competition.JoinBlockReason.LATE_WINDOW)
        resources.getString(bodyId, (com.elite.sch.app.ui.competition.DEMO_LATE_JOIN_WINDOW_MS / 60_000L).toInt()) else resources.getString(bodyId)
    val ownRoom = RoomPresencePrefs.load(context)?.takeIf { it.uid == com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid }
    val uid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
    fun localTime(ms: Long, zone: String): String = Instant.ofEpochMilli(ms)
        .atZone(runCatching { ZoneId.of(zone) }.getOrDefault(ZoneId.systemDefault()))
        .format(DateTimeFormatter.ofPattern("HH:mm"))
    val facts = buildList<Pair<String, String>> {
        when (block.reason) {
            com.elite.sch.app.ui.competition.JoinBlockReason.OTHER_STATE -> {
                block.args.roomState?.let { add("Esta sala" to it) }
                block.args.userState?.let { add("Seu estado" to it) }
            }
            com.elite.sch.app.ui.competition.JoinBlockReason.RUN_IN_PROGRESS -> {
                if (runState.isRunning) add("Treino" to "${runState.workoutTitle.ifBlank { "Corrida" }}, ${String.format(java.util.Locale("pt", "BR"), "%.1f", runState.totalDistanceMeters / 1000)} km")
            }
            com.elite.sch.app.ui.competition.JoinBlockReason.OTHER_RACE_OPEN -> {
                activeMission?.let { add("Sua prova" to "${it.distance.label} às ${it.time}") }
                add("Situação" to "Em andamento")
            }
            com.elite.sch.app.ui.competition.JoinBlockReason.WITHDRAWN -> {
                mission?.let { add("Prova" to "${it.distance.label} às ${it.time}") }
                mission?.results?.firstOrNull { it.uid == uid }?.withdrawnAt?.toDate()?.time?.let { add("Abandono" to localTime(it, mission.timeZone)) }
            }
            com.elite.sch.app.ui.competition.JoinBlockReason.LATE_WINDOW -> mission?.startsAt?.toDate()?.time?.let {
                add("Largada" to localTime(it, mission.timeZone))
                add("Entrada até" to localTime(it + com.elite.sch.app.ui.competition.DEMO_LATE_JOIN_WINDOW_MS, mission.timeZone))
            }
            com.elite.sch.app.ui.competition.JoinBlockReason.EMPTY_ROOM_EXPIRED -> mission?.let { add("Horário" to it.time); add("Corredores" to it.participants.toString()) }
            com.elite.sch.app.ui.competition.JoinBlockReason.IN_OTHER_ROOM -> ownRoom?.let { add("Sua sala" to "${it.distanceLabel} às ${it.timeLabel}") }
            com.elite.sch.app.ui.competition.JoinBlockReason.ROOM_FULL -> mission?.let { add("Vagas" to (it.maxPlayers - it.participants).coerceAtLeast(0).toString()) }
            com.elite.sch.app.ui.competition.JoinBlockReason.PERMISSION_DENIED -> block.args.errorCode?.let { add("Código" to it) }
            else -> Unit
        }
    }
    androidx.compose.material3.ModalBottomSheet(onDismissRequest = onDismiss, containerColor = com.elite.sch.app.ui.theme.Surface) {
        Column(Modifier.fillMaxWidth().testTag("join_block_${block.reason.name.lowercase(java.util.Locale.ROOT)}").navigationBarsPadding().heightIn(max = 720.dp).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                Box(Modifier.size(48.dp).clickable(onClick = onDismiss), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Close, "Fechar", tint = TextMuted)
                }
            }
            Box(Modifier.size(64.dp).clip(CircleShape).background(tone.copy(alpha = .14f)), contentAlignment = Alignment.Center) {
                Icon(reasonIcon, contentDescription = null, tint = tone, modifier = Modifier.size(30.dp))
            }
            androidx.compose.material3.Text(title, color = EliteText, fontSize = 28.sp, fontFamily = com.elite.sch.app.ui.theme.EliteDisplayFont, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            androidx.compose.material3.Text(body, color = TextMuted, fontSize = 15.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            if (facts.isNotEmpty()) Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Card).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                facts.forEach { (label, value) ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        androidx.compose.material3.Text(label, color = TextMuted, fontSize = 13.sp)
                        androidx.compose.material3.Text(value, color = EliteText, fontSize = 15.sp)
                    }
                }
            }
            when (block.reason) {
                com.elite.sch.app.ui.competition.JoinBlockReason.NOT_SIGNED_IN -> CompetitionAction(primaryText, onSignIn, Modifier.fillMaxWidth())
                com.elite.sch.app.ui.competition.JoinBlockReason.STATE_MISSING -> CompetitionAction(primaryText, onPickState, Modifier.fillMaxWidth())
                com.elite.sch.app.ui.competition.JoinBlockReason.OFFLINE,
                com.elite.sch.app.ui.competition.JoinBlockReason.PERMISSION_DENIED -> CompetitionAction(primaryText, onRetry, Modifier.fillMaxWidth())
                com.elite.sch.app.ui.competition.JoinBlockReason.IN_OTHER_ROOM -> CompetitionAction(primaryText, onMyRoom, Modifier.fillMaxWidth())
                com.elite.sch.app.ui.competition.JoinBlockReason.RUN_IN_PROGRESS -> CompetitionAction(primaryText, onActiveRun, Modifier.fillMaxWidth())
                com.elite.sch.app.ui.competition.JoinBlockReason.OTHER_RACE_OPEN -> CompetitionAction(primaryText, onMyRace, Modifier.fillMaxWidth())
                com.elite.sch.app.ui.competition.JoinBlockReason.MISSION_INVALID -> CompetitionAction(primaryText, onRefresh, Modifier.fillMaxWidth())
                com.elite.sch.app.ui.competition.JoinBlockReason.WITHDRAWN,
                com.elite.sch.app.ui.competition.JoinBlockReason.LATE_WINDOW,
                com.elite.sch.app.ui.competition.JoinBlockReason.EMPTY_ROOM_EXPIRED,
                com.elite.sch.app.ui.competition.JoinBlockReason.ROOM_FULL -> CompetitionAction(primaryText, onNext, Modifier.fillMaxWidth())
                com.elite.sch.app.ui.competition.JoinBlockReason.OTHER_STATE -> CompetitionAction(primaryText, onRefresh, Modifier.fillMaxWidth())
                else -> CompetitionAction(primaryText, onDismiss, Modifier.fillMaxWidth())
            }
            if (block.reason.secondary != null) TextButton(onClick = onDismiss) {
                val label = if (block.reason == com.elite.sch.app.ui.competition.JoinBlockReason.NOT_SIGNED_IN || block.reason == com.elite.sch.app.ui.competition.JoinBlockReason.STATE_MISSING) com.elite.sch.app.R.string.join_block_not_now else com.elite.sch.app.R.string.join_block_dismiss
                androidx.compose.material3.Text(resources.getString(label), color = TextMuted)
            }
        }
    }
}

@Composable
private fun CompetitionHubScreen(
    state: com.elite.sch.app.ui.competition.CompetitionDemoState,
    runState: RunState,
    networkAvailable: Boolean,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onBlock: (com.elite.sch.app.ui.competition.JoinBlockReason) -> Unit,
    onBack: () -> Unit,
    onDistance: (CompetitionDistance) -> Unit,
    onMission: (DemoMission) -> Unit,
    onRanking: () -> Unit,
    onAchievements: () -> Unit,
    onSeason: () -> Unit,
    onNotices: () -> Unit,
    onShare: (DemoMission) -> Unit,
    onWatch: (DemoMission) -> Unit = {},
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth().height(52.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(Card).border(1.dp, Line, CircleShape).clickable(onClick = onBack), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.ArrowBack, "Voltar", tint = EliteText)
            }
            CompetitionBrand()
            Spacer(Modifier.weight(1f))
            val syncedNow = com.elite.sch.app.data.competition.ServerTimeSync.nowSync()
                .takeIf { it > 0L } ?: System.currentTimeMillis()
            val localTime = Instant.ofEpochMilli(syncedNow)
                .atZone(ZoneId.systemDefault())
                .toLocalTime()
            CompetitionPill("◷ ${localTime.format(DateTimeFormatter.ofPattern("HH:mm"))}", color = Olive, active = true)
            Box(Modifier.size(36.dp).clickable(onClick = onNotices), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Notifications, "Avisos", tint = TextMuted)
            }
        }
        CompetitionText("FOCO, MISSÃO DADA, MISSÃO CUMPRIDA.", size = 12, bold = true, color = Olive, letterSpacing = 1.1f)
        CompetitionText("COMPETIÇÃO ONLINE", size = 31, bold = true, display = true, maxLines = 1)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ShortcutCard("Ranking", "Dados do servidor", Icons.Default.EmojiEvents, onRanking, Modifier.weight(1f))
            ShortcutCard("Conquistas", "Dados do perfil", Icons.Default.Star, onAchievements, Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Background).border(1.dp, Line, RoundedCornerShape(28.dp)).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            CompetitionDistance.entries.forEach { distance ->
                CompetitionPill(distance.label, Modifier.weight(1f), active = state.distance == distance, color = Olive) { onDistance(distance) }
            }
        }
        val sync = com.elite.sch.app.data.competition.CompetitionSync
        val uid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
        val currentRoom = RoomPresencePrefs.load(LocalContext.current)?.takeIf {
            it.uid == uid && !it.expired(com.elite.sch.app.data.competition.ServerTimeSync.nowSync(), System.currentTimeMillis())
        }
        val globalBlock = when {
            !networkAvailable -> com.elite.sch.app.ui.competition.JoinBlockReason.OFFLINE
            sync.belongsTo(uid) && sync.activeMission() != null && !sync.hasConfirmedFinish() -> com.elite.sch.app.ui.competition.JoinBlockReason.OTHER_RACE_OPEN
            runState.isRunning -> com.elite.sch.app.ui.competition.JoinBlockReason.RUN_IN_PROGRESS
            currentRoom != null -> com.elite.sch.app.ui.competition.JoinBlockReason.IN_OTHER_ROOM
            else -> null
        }
        if (globalBlock != null) {
            val notice = when (globalBlock) {
                com.elite.sch.app.ui.competition.JoinBlockReason.OFFLINE -> "Sem conexão com a internet"
                com.elite.sch.app.ui.competition.JoinBlockReason.OTHER_RACE_OPEN -> "Você tem uma prova aberta"
                com.elite.sch.app.ui.competition.JoinBlockReason.RUN_IN_PROGRESS -> "Você tem um treino em andamento"
                else -> "Você já está inscrito em uma sala"
            }
            val description = when (globalBlock) {
                com.elite.sch.app.ui.competition.JoinBlockReason.OFFLINE -> "Confira sua conexão para atualizar as salas."
                com.elite.sch.app.ui.competition.JoinBlockReason.OTHER_RACE_OPEN -> "Conclua ou abandone para trocar."
                com.elite.sch.app.ui.competition.JoinBlockReason.RUN_IN_PROGRESS -> "Encerre o treino para entrar em outra prova."
                else -> "Abra sua sala ou saia dela para trocar."
            }
            val noticeIcon = when (globalBlock) {
                com.elite.sch.app.ui.competition.JoinBlockReason.OFFLINE -> Icons.Default.Warning
                com.elite.sch.app.ui.competition.JoinBlockReason.OTHER_RACE_OPEN -> Icons.Default.Flag
                com.elite.sch.app.ui.competition.JoinBlockReason.RUN_IN_PROGRESS -> Icons.Default.Schedule
                else -> Icons.Default.Groups
            }
            val noticeTone = when (globalBlock.tone) {
                com.elite.sch.app.ui.competition.JoinBlockTone.Go -> Olive
                com.elite.sch.app.ui.competition.JoinBlockTone.Wait -> com.elite.sch.app.ui.theme.Amber
                com.elite.sch.app.ui.competition.JoinBlockTone.Closed -> TextMuted
                com.elite.sch.app.ui.competition.JoinBlockTone.Denied -> Red
            }
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Card)
                .clickable { onBlock(globalBlock) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clip(CircleShape).background(noticeTone.copy(alpha = .14f)), contentAlignment = Alignment.Center) {
                    Icon(noticeIcon, null, tint = noticeTone)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    CompetitionText(notice, size = 15, bold = true, color = EliteText)
                    CompetitionText(description, size = 13, color = TextMuted)
                }
                Icon(Icons.Default.KeyboardArrowRight, null, tint = TextMuted)
            }
        }
        SectionHeading("Missões de hoje", trailing = "02:00 – 21:00")
        state.notice?.let { CompetitionText(it, size = 12, color = com.elite.sch.app.ui.theme.Amber) }
        state.onlineSyncError?.let {
                    CompetitionText("Não foi possível atualizar as salas. Verifique sua conexão e tente novamente.", size = 12, color = com.elite.sch.app.ui.theme.Amber)
        }
        val missions = state.onlineMissions
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (missions.isEmpty()) {
                item { CompetitionText("Nenhuma missão online disponível para esta distância.", color = TextMuted, size = 14) }
            } else {
                items(missions, key = { it.id.ifBlank { it.time } }) { mission ->
                    MissionCard(mission, onClick = { onMission(mission) }, onShare = { onShare(mission) }, onWatch = { onWatch(mission) })
                }
            }
        }
    }
}

@Composable
private fun ShortcutCard(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.height(60.dp).clip(RoundedCornerShape(18.dp)).background(Card)
            .border(1.dp, Line, RoundedCornerShape(18.dp)).clickable(onClick = onClick).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(Modifier.size(38.dp).clip(CircleShape).background(Brass.copy(alpha = .15f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Brass, modifier = Modifier.size(22.dp))
        }
        Column(Modifier.weight(1f)) {
            CompetitionText(title, size = 16, bold = true, maxLines = 1)
            CompetitionText(subtitle, color = TextMuted, size = 12, maxLines = 1)
        }
    }
}

@Composable
private fun MissionCard(mission: DemoMission, onClick: () -> Unit, onShare: () -> Unit, onWatch: () -> Unit = {}) {
    val uid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
    val block = com.elite.sch.app.ui.competition.joinBlockFor(mission, uid, com.elite.sch.app.data.competition.ServerTimeSync.nowSync())
    val statusLabel = when (block) {
        com.elite.sch.app.ui.competition.JoinBlockReason.WITHDRAWN -> "VOCÊ ABANDONOU"
        com.elite.sch.app.ui.competition.JoinBlockReason.EMPTY_ROOM_EXPIRED -> "SEM CORREDORES"
        com.elite.sch.app.ui.competition.JoinBlockReason.LATE_WINDOW -> "ENTRADA ENCERRADA"
        com.elite.sch.app.ui.competition.JoinBlockReason.ROOM_FULL -> "LOTADA"
        else -> when (mission.status) {
        MissionStatus.NEEDS_ONE -> "FALTA 1 COMPETIDOR"
        MissionStatus.OPEN -> "AGUARDANDO"
        MissionStatus.CONFIRMED -> "CONFIRMADA"
        MissionStatus.LIVE -> "EM ANDAMENTO"
        MissionStatus.FINISHED -> "ENCERRADA"
        MissionStatus.NOT_STARTED -> "NÃO INICIADA"
        }
    }
    val statusColor = if (block == com.elite.sch.app.ui.competition.JoinBlockReason.WITHDRAWN) Red else if (block != null) TextMuted else when (mission.status) {
        MissionStatus.NEEDS_ONE -> Color(0xFFE0A93A)
        MissionStatus.OPEN -> Olive
        MissionStatus.CONFIRMED -> Color(0xFF7FB069)
        MissionStatus.LIVE -> Red
        MissionStatus.FINISHED, MissionStatus.NOT_STARTED -> TextMuted
    }
    if (mission.status == MissionStatus.FINISHED || mission.status == MissionStatus.NOT_STARTED || mission.status == MissionStatus.LIVE) {
        Row(
            Modifier.fillMaxWidth().height(74.dp).clip(RoundedCornerShape(16.dp)).background(Card)
                .border(1.dp, Line, RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CompetitionText(mission.time, size = 28, display = true, bold = true)
            CompetitionPill(mission.distance.label, color = TextMuted)
            Column(Modifier.weight(1f)) {
                CompetitionPill(statusLabel, color = statusColor, active = true)
                if (mission.status == MissionStatus.NOT_STARTED) CompetitionText("por falta de competidores", size = 11, color = TextMuted)
            }
            CompetitionShareIcon(onShare, Modifier.size(44.dp))
            if (mission.status == MissionStatus.LIVE) CompetitionWatchIcon(onWatch, Modifier.size(44.dp))
        }
    } else {
        CompetitionCard(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CompetitionText(mission.time, size = 36, display = true, bold = true)
                Spacer(Modifier.width(12.dp)); CompetitionPill(mission.distance.label)
                Spacer(Modifier.weight(1f)); CompetitionPill(statusLabel, color = statusColor, active = true)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EmptyAvatar()
                CompetitionText("${mission.participants} inscritos", size = 19, display = true, bold = true)
                CompetitionText("Mínimo 2 competidores", size = 12, color = TextMuted, maxLines = 1)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CompetitionAction("Entrar na missão", onClick, Modifier.weight(1f), tag = "btn_entrar_missao")
                CompetitionShareIcon(onShare)
            }
        }
    }
}

@Composable
private fun EmptyAvatar() {
    Box(Modifier.size(30.dp).clip(CircleShape).border(1.dp, TextMuted, CircleShape), contentAlignment = Alignment.Center) {
        CompetitionText("+", size = 18, color = TextMuted)
    }
}

@Composable
private fun CompetitionRoomScreen(mission: DemoMission, confirmed: Boolean, onBack: () -> Unit, onShare: () -> Unit, onRace: () -> Unit, onConfirm: () -> Unit, onLeave: () -> Unit, onConfirmAbandon: () -> Unit, error: String?) {
    val myUid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
    val canResume = mission.canResume(myUid)
    var nowMs by remember(mission.id) { mutableStateOf(com.elite.sch.app.data.competition.ServerTimeSync.nowSync()) }
    LaunchedEffect(mission.id) {
        while (true) {
            nowMs = com.elite.sch.app.data.competition.ServerTimeSync.nowSync()
            kotlinx.coroutines.delay(1_000L)
        }
    }
    
    val startTimeMs = mission.startsAt?.toDate()?.time ?: 0L
    val secondsToStart = ((startTimeMs - nowMs).coerceAtLeast(0L) + 999L) / 1000L
    val isStartTime = nowMs >= startTimeMs
    val showCountdown = confirmed && secondsToStart <= 3 && secondsToStart > 0
    val hasStarted = isStartTime
    val elapsedSeconds = ((nowMs - startTimeMs) / 1000L).coerceAtLeast(0L)
    val lateJoinRemainingSeconds = mission.lateJoinRemainingMs(nowMs) / 1000L
    val isLateJoinActive = isStartTime && mission.canLateJoin(nowMs)
    
    var showAbandonDialog by remember { mutableStateOf(false) }
    
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        CompetitionTopBar("Missão ${mission.distance.label} · ${mission.time}", onBack, eyebrow = "Sala da missão")
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
        CompetitionCard(Modifier.fillMaxWidth(), border = if (confirmed) OliveDark else Line) {
            // Topo centralizado: selo de status em cima (FALTA 1 COMPETIDOR, CONFIRMADA, GO!...), depois
            // "COMEÇA EM" e a contagem, todos no centro. O selo não fica mais ao lado do rótulo nem sobre o número.
            CompetitionPill(
                when {
                    showCountdown -> "LARGADA EM ${secondsToStart}"
                    isStartTime && mission.participants >= 2 -> "GO!"
                    confirmed -> "CONFIRMADA"
                    isLateJoinActive && !confirmed -> "ENTRADA TARDIA · ${formatElapsed(lateJoinRemainingSeconds)}"
                    else -> "FALTA 1 COMPETIDOR"
                },
                color = when {
                    showCountdown -> Red
                    isStartTime && mission.participants >= 2 -> Olive
                    confirmed -> Olive
                    isLateJoinActive && !confirmed -> Color(0xFFE0A93A)
                    else -> Color(0xFFE0A93A)
                },
                active = true,
                compact = true,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            CompetitionText("COMEÇA EM", size = 13, bold = true, color = TextMuted, letterSpacing = 1.2f, modifier = Modifier.align(Alignment.CenterHorizontally))
            CompetitionText(
                if (showCountdown) secondsToStart.toString() 
                else if (isStartTime && mission.participants >= 2) "GO!" 
                else if (isLateJoinActive && !confirmed) formatElapsed(elapsedSeconds)
                else secondsToStart.let(::formatElapsed),
                            size = if (showCountdown || (isStartTime && mission.participants >= 2)) 72 else 68,
                display = true,
                bold = true,
                modifier = Modifier.align(Alignment.CenterHorizontally),
                color = if (showCountdown) Red else if (isStartTime && mission.participants >= 2) Olive else EliteText
            )
            if (secondsToStart > 60L && mission.id.isNotBlank()) {
                val alarmContext = LocalContext.current
                val alarmArmed = remember(mission.id, nowMs / 5_000L) {
                    RoomPresencePrefs.load(alarmContext)?.let { it.missionId == mission.id && !it.alarmPlayed } == true
                }
                if (alarmArmed) {
                    val notificationsOn = androidx.core.app.NotificationManagerCompat.from(alarmContext).areNotificationsEnabled()
                    Row(
                        Modifier.fillMaxWidth().padding(bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                    ) {
                        Icon(Icons.Default.NotificationsActive, null, tint = if (notificationsOn) Olive else Color(0xFFE0A93A), modifier = Modifier.size(16.dp))
                        CompetitionText(
                            if (notificationsOn) "Alarme 1 min antes da largada: ativo" else "Alarme ativo. Permita notificações para ver o aviso na tela",
                            size = 13,
                            color = TextMuted
                        )
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                LobbyMetric("DISTÂNCIA", mission.distance.label)
                LobbyMetric("HORÁRIO", mission.time)
                LobbyMetric("MÍNIMO", "2")
            }
            CompetitionText("⚑  Vence quem concluir primeiro", size = 14, bold = true, color = Olive, modifier = Modifier.align(Alignment.CenterHorizontally))
        }
        CompetitionCard(Modifier.fillMaxWidth()) {
            SectionHeading("Competidores", trailing = "${mission.readyRunners(nowMs)} presente(s)")
            if (mission.results.isEmpty()) {
                CompetitionText("Carregando participantes da sala", color = TextMuted, size = 13)
            } else {
                mission.results.forEach { player ->
                    val isCurrent = player.uid == com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
                    val readyAt = player.readyAt?.toDate()?.time
                    val isPresent = readyAt != null && nowMs - readyAt in 0L..PRESENCE_WINDOW_MS && player.withdrawnAt == null
                    LobbyRunner(if (isCurrent) "EU" else player.name.take(2).uppercase(), if (isCurrent) "Você" else player.name, if (isPresent) "Presente" else "Inscrito · aguardando presença", isPresent)
                }
            }
        }
        RaceVoiceControl(mission.id)
        CompetitionCard(Modifier.fillMaxWidth(), border = OliveDark) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                Icon(Icons.Default.Groups, null, tint = Olive, modifier = Modifier.size(28.dp))
                Column(Modifier.weight(1f)) {
                    SectionHeading("Chame reforços para a missão")
                    CompetitionText("O link leva direto para esta missão. Quem já tem o Elite cai na sala; quem não tem vai para o download.", size = 13, color = TextMuted)
                }
            }
            CompetitionAction("Compartilhar convite", onShare, Modifier.fillMaxWidth(), secondary = true)
        }
        CompetitionCard(Modifier.fillMaxWidth()) {
            SectionHeading("Regras da missão")
            listOf("Vence quem concluir ${mission.distance.label} primeiro.", "A missão só começa com no mínimo 2 competidores.", "É preciso completar a distância para registrar o resultado.").forEach { it ->
                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Check, null, tint = Olive, modifier = Modifier.size(18.dp))
                    CompetitionText(it, size = 13)
                }
            }
        }
        }
        error?.let { CompetitionText(it, size = 12, color = Red) }
        CompetitionAction(
            when {
                canResume -> "Retomar minha prova"
                showCountdown -> "Largando em ${secondsToStart}..."
                isStartTime && confirmed -> "Entrar na prova"
                isLateJoinActive && !confirmed -> "Correr agora (entrada tardia)"
                confirmed -> "Aguardando horário da largada"
                else -> "Aguardando o mínimo de competidores"
            },
            if (canResume || (isStartTime && confirmed) || isLateJoinActive) onRace else onConfirm,
            Modifier.fillMaxWidth(),
            enabled = canResume || (isStartTime && confirmed) || isLateJoinActive,
            tag = "btn_entrar_prova"
        )
        CompetitionAction(
            if (hasStarted) "Abandonar prova" else "Sair da sala",
                    { if (hasStarted) { showAbandonDialog = true } else { onLeave() } },
            Modifier.fillMaxWidth().navigationBarsPadding(),
            secondary = true,
            // Leaving before the start must remain possible, including when
            // the room is waiting for the second competitor.
            enabled = true
        )
        
        // Dialog de confirmação de abandono
        if (showAbandonDialog) {
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { showAbandonDialog = false },
                title = { CompetitionText("Abandonar prova", size = 20, bold = true) },
                text = { CompetitionText("A prova já começou. Se você abandonar agora, seu resultado será marcado como desistência e não poderá voltar. Tem certeza?", size = 14, color = TextMuted) },
                confirmButton = {
                    androidx.compose.material3.TextButton(onClick = {
                        showAbandonDialog = false
                        onConfirmAbandon()
                    }) {
                        CompetitionText("Confirmar abandono", color = Red, bold = true)
                    }
                },
                dismissButton = {
                    androidx.compose.material3.TextButton(onClick = { showAbandonDialog = false }) {
                        CompetitionText("Cancelar", color = TextMuted)
                    }
                }
            )
        }
    }
}

@Composable
private fun LobbyMetric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        CompetitionText(label, size = 11, bold = true, color = TextMuted, letterSpacing = 1f)
        CompetitionText(value, size = 22, display = true, bold = true)
    }
}

@Composable
private fun RaceVoiceControl(missionId: String) {
    val context = LocalContext.current
    val status by com.elite.sch.app.service.RaceVoiceService.status.collectAsState()
    fun action(name: String) {
        val intent = Intent(context, com.elite.sch.app.service.RaceVoiceService::class.java)
            .setAction(name).putExtra(com.elite.sch.app.service.RaceVoiceService.MISSION, missionId)
        if (name == com.elite.sch.app.service.RaceVoiceService.JOIN)
            androidx.core.content.ContextCompat.startForegroundService(context, intent)
        else context.startService(intent)
    }
    val permission = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) action(com.elite.sch.app.service.RaceVoiceService.JOIN)
        else android.widget.Toast.makeText(context, "Permita o microfone para usar o canal de voz.", android.widget.Toast.LENGTH_LONG).show()
    }
    CompetitionCard(Modifier.fillMaxWidth()) {
        SectionHeading("Canal de voz", trailing = if (status.missionId == missionId && status.joined) "${status.microphonesOn} mic ligado(s)" else null)
        val inRoom = status.missionId == missionId && status.joined
        CompetitionText(if (status.reconnecting && status.missionId == missionId) {
            "Reconectando ao canal de voz…"
        } else if (inRoom) {
            if (status.microphone) "Você está no canal. Microfone ligado." else "Você está no canal. Microfone desligado."
        } else "Converse com os participantes. O microfone começa desligado.", size = 13, color = TextMuted)
        status.error?.let { CompetitionText(it, size = 12, color = Red) }
        if (inRoom) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CompetitionAction(if (status.microphone) "Desligar microfone" else "Ligar microfone",
                    { action(com.elite.sch.app.service.RaceVoiceService.MUTE) }, Modifier.weight(1f), secondary = true)
                CompetitionAction("Sair", { action(com.elite.sch.app.service.RaceVoiceService.LEAVE) }, Modifier.weight(1f), secondary = true)
            }
        } else {
            CompetitionAction(if (status.reconnecting) "Reconectando..." else if (status.joining) "Conectando..." else "Entrar no canal de voz", {
                if (androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED)
                    action(com.elite.sch.app.service.RaceVoiceService.JOIN)
                else permission.launch(android.Manifest.permission.RECORD_AUDIO)
            }, Modifier.fillMaxWidth(), enabled = !status.joining && !status.reconnecting && status.missionId == null, secondary = true)
        }
    }
}

@Composable
private fun LobbyRunner(initials: String, name: String, status: String, active: Boolean) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (active) CompetitionAvatar(initials, size = 42, highlighted = initials == "RN") else EmptyAvatar()
        Column(Modifier.weight(1f)) {
            CompetitionText(name, bold = true, size = 15, color = if (active) EliteText else TextMuted)
            CompetitionText(status, size = 12, color = TextMuted)
        }
        if (active) CompetitionText("●  Na sala", color = Olive, size = 12)
    }
}

@Composable
private fun NotStartedScreen(mission: DemoMission, onBack: () -> Unit, onShare: () -> Unit, onNext: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        CompetitionTopBar("Miss\u00e3o n\u00e3o iniciada", onBack, eyebrow = "Competi\u00e7\u00e3o online")
        CompetitionCard(Modifier.fillMaxWidth(), border = Line) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(64.dp).clip(CircleShape).background(CardElevated), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Schedule, null, tint = TextMuted, modifier = Modifier.size(32.dp))
                }
                CompetitionPill("N\u00c3O INICIADA POR FALTA DE COMPETIDORES", color = TextMuted)
                CompetitionText("MISS\u00c3O N\u00c3O INICIADA", size = 27, display = true, bold = true, modifier = Modifier.fillMaxWidth())
                CompetitionText("N\u00e3o houve competidores suficientes. O m\u00ednimo \u00e9 2.", size = 14, color = TextMuted, modifier = Modifier.fillMaxWidth())
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LobbyMetric("HOR\u00c1RIO", mission.time); LobbyMetric("DIST\u00c2NCIA", mission.distance.label); LobbyMetric("M\u00cdNIMO", "2")
                }
            }
        }
        CompetitionInviteCard(mission, onShare, Modifier.fillMaxWidth())
        CompetitionAction("Ver pr\u00f3ximas miss\u00f5es", onNext, Modifier.fillMaxWidth(), secondary = true)
    }
}

@Composable
private fun CompetitionInviteCard(mission: DemoMission, onShare: () -> Unit, modifier: Modifier = Modifier) {
    CompetitionCard(modifier, border = OliveDark) {
        Row(Modifier.fillMaxWidth().height(148.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(
                Modifier.width(94.dp).fillMaxSize().clip(RoundedCornerShape(12.dp))
                    .background(Background).border(1.dp, OliveDark, RoundedCornerShape(12.dp)).padding(8.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    EliteSymbol(modifier = Modifier.size(14.dp), useBlade = true, size = 14.dp)
                    CompetitionText("ELITE", size = 10, bold = true, color = Olive, letterSpacing = 1f)
                }
                CompetitionText("MISS\u00c3O PRECISA DE VOC\u00ca", size = 12, display = true, bold = true, maxLines = 3)
                CompetitionText("${mission.distance.label} \u00b7 ${mission.time}", size = 12, bold = true, color = Olive)
                Box(Modifier.fillMaxWidth().height(3.dp).clip(CircleShape).background(Red))
                CompetitionText("FOCO, MISS\u00c3O DADA, MISS\u00c3O CUMPRIDA.", size = 5, color = TextMuted, maxLines = 2)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                CompetitionText("CONVOQUE COMPETIDORES", size = 19, display = true, bold = true)
                CompetitionText(
                    "Compartilhe o card de convite e atraia gente para as pr\u00f3ximas miss\u00f5es. Quem tem o Elite entra direto; quem n\u00e3o tem vai para o download.",
                    size = 12, color = TextMuted
                )
            }
        }
        Box(
            Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(28.dp))
                .background(Olive).clickable(onClick = onShare),
            contentAlignment = Alignment.Center
        ) {
            CompetitionText("Compartilhar convite", size = 16, bold = true, color = Color(0xFF0E1306))
        }
    }
}

/**
 * Botão "Segure para desistir" com proteção contra toques acidentais.
 * Requer segurar por 1,5s para confirmar o abandono da prova.
 * Mesmo padrão usado nas corridas livres (2.5K, 5K, 10K, livre).
 */
private enum class Phase { Idle, Holding, ReleasedEarly, Confirmed }

@Composable
private fun HoldToAbandonButton(
    onAbandon: () -> Unit,
    modifier: Modifier = Modifier
) {
    var phase by remember { mutableStateOf(Phase.Idle) }
    val progress = remember { Animatable(0f) }
    val scale = remember { Animatable(1f) }
    var fired by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotion()
    val scope = rememberCoroutineScope()
    val ptBr = remember { Locale.forLanguageTag("pt-BR") }
    val pressEasing = remember { androidx.compose.animation.core.CubicBezierEasing(0.4f, 0f, 0.2f, 1f) }

    // Contagem regressiva da pastilha (nunca ler progress.value direto na composição)
    val chipText by remember {
        derivedStateOf {
            val remaining = (1f - progress.value) * 1.5f
            val rounded = (remaining * 10).roundToInt() / 10f
            String.format(ptBr, "%.1f s", rounded)
        }
    }

    val confirmed = phase == Phase.Confirmed
    val captionText = when (phase) {
        Phase.Idle -> "Segure para confirmar"
        Phase.Holding -> "Solte para cancelar"
        Phase.ReleasedEarly -> "Segure até completar"
        Phase.Confirmed -> "Registrando desistência"
    }
    val captionColor = when (phase) {
        Phase.Idle -> TextMuted
        Phase.Holding -> EliteText
        Phase.ReleasedEarly -> RedText
        Phase.Confirmed -> OnRed
    }
    val borderColor = if (phase == Phase.Idle || phase == Phase.ReleasedEarly) RedLine else Red
    val bgColor by androidx.compose.animation.animateColorAsState(
        targetValue = if (confirmed) Red else Card,
        animationSpec = tween(if (reducedMotion) 0 else 120, easing = LinearEasing),
        label = "abandonBg"
    )

    // Dispara o abandono uma única vez (gesto e acessibilidade usam o mesmo caminho)
    fun confirmOnce() {
        if (fired) return
        fired = true
        phase = Phase.Confirmed
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        onAbandon()
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            // escala primeiro, para atingir fundo e borda (não só o conteúdo)
            .graphicsLayer {
                val sc = if (reducedMotion) 1f else scale.value
                scaleX = sc
                scaleY = sc
            }
            // altura MÍNIMA, sem nenhum filho com fillMaxSize/fillMaxHeight: senão o botão
            // consome toda a altura que sobra na Column e esmaga o placar (weight(1f)).
            .heightIn(min = 64.dp)
            .clip(CircleShape)
            .background(bgColor)
            .drawBehind {
                // lê progress só na fase de desenho (sem recompor a cada frame)
                val p = progress.value
                if (p > 0f && p < 1f) {
                    val w = size.width * p
                    drawRect(color = RedFill, topLeft = Offset.Zero, size = Size(w, size.height))
                    drawLine(
                        color = Red,
                        start = Offset(w, 0f),
                        end = Offset(w, size.height),
                        strokeWidth = 2.dp.toPx()
                    )
                }
            }
            .border(1.dp, borderColor, CircleShape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown()
                    if (phase == Phase.Confirmed) return@awaitEachGesture // travado após confirmar

                    phase = Phase.Holding
                    fired = false
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)

                    if (!reducedMotion) {
                        scope.launch { scale.animateTo(0.98f, tween(100, easing = pressEasing)) }
                    }

                    scope.launch {
                        progress.snapTo(0f)
                        val result = progress.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = 1500, easing = LinearEasing)
                        )
                        if (result.endReason == AnimationEndReason.Finished && phase == Phase.Holding) {
                            confirmOnce()
                        }
                    }

                    val upOrCancel = waitForUpOrCancellation()

                    if (phase == Phase.Holding) {
                        if (upOrCancel == null || progress.value < 1f) {
                            phase = Phase.ReleasedEarly
                            scope.launch {
                                progress.animateTo(
                                    targetValue = 0f,
                                    animationSpec = if (reducedMotion) tween(0) else tween(200, easing = pressEasing)
                                )
                            }
                            scope.launch {
                                delay(1800)
                                if (phase == Phase.ReleasedEarly) phase = Phase.Idle
                            }
                        }
                    }

                    if (!reducedMotion) {
                        scope.launch { scale.animateTo(1f, tween(100, easing = pressEasing)) }
                    }
                }
            }
            .testTag("btn_abandon_hold")
            .semantics {
                role = Role.Button
                contentDescription = "Abandonar missão. Segure por 1,5 segundos para confirmar."
                stateDescription = captionText
                onLongClick(label = "Abandonar missão") {
                    // TalkBack já exige toque-e-segura: confirma direto, uma única vez
                    if (phase != Phase.Confirmed) confirmOnce()
                    true
                }
            }
            .padding(start = 12.dp, end = 14.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (confirmed) OnRedSoft else RedSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                    contentDescription = null,
                    tint = if (confirmed) OnRed else RedText,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                CompetitionText(
                    text = if (confirmed) "Abandonando…" else "Abandonar missão",
                    size = 15,
                    bold = true,
                    color = if (confirmed) OnRed else EliteText,
                    maxLines = 1
                )
                CompetitionText(
                    text = captionText,
                    size = 12,
                    color = captionColor,
                    maxLines = 1,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            // Pastilha: o padding vem DEPOIS de clip/background/border (antes ela encolhia)
            Box(
                modifier = Modifier
                    .height(28.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (confirmed) OnRedSoft else RedSoft)
                    .then(if (confirmed) Modifier else Modifier.border(1.dp, RedLine, RoundedCornerShape(14.dp)))
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                CompetitionText(
                    text = if (confirmed) "0,0 s" else chipText,
                    size = 12,
                    bold = true,
                    color = if (confirmed) OnRed else RedText,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun MissionRaceScreen(
    mission: DemoMission,
    runState: RunState,
    onBack: () -> Unit,
    onDesist: () -> Unit
) {
    val distanceMeters = runState.totalDistanceMeters
    val distanceKm = (distanceMeters / 1000.0).toFloat().coerceAtMost(mission.distance.meters / 1000f)
    val targetKm = mission.distance.meters / 1000f
    val currentUid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
    val position = mission.results.filter { it.withdrawnAt == null }
        .sortedWith(compareByDescending<com.elite.sch.app.data.competition.OnlineMissionResult> { it.progressKm }
            .thenBy { it.timeSec }.thenBy { it.uid })
        .indexOfFirst { it.uid == currentUid }.takeIf { it >= 0 }?.plus(1)
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            CompetitionPill("${mission.distance.label} · ${mission.time}", active = true, color = Olive)
            CompetitionPill("●  AO VIVO", active = true, color = Red)
            CompetitionPill("⚑  1º a concluir vence", active = true, color = Olive)
        }
        Column(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            CompetitionText("TEMPO DECORRIDO", size = 13, bold = true, color = TextMuted, letterSpacing = 1.1f)
            CompetitionText(formatElapsed(runState.elapsedSeconds), size = 92, display = true, bold = true)
        }
        CompetitionCard(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.Bottom) {
                    CompetitionText(String.format(Locale.forLanguageTag("pt-BR"), "%.2f", distanceKm), size = 32, display = true, bold = true)
                    CompetitionText(" / ${String.format(Locale.forLanguageTag("pt-BR"), "%.1f", targetKm)} km", size = 19, display = true, color = TextMuted)
                }
                CompetitionText("${(distanceKm / targetKm * 100).toInt()}%", size = 23, display = true, bold = true, color = Olive)
            }
            Box(Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(CardElevated)) {
                Box(Modifier.fillMaxWidth((distanceMeters.toFloat() / mission.distance.meters.toFloat()).coerceIn(0f, 1f)).fillMaxSize().clip(CircleShape).background(Olive))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            RaceMetric("PACE ATUAL", runState.averagePaceFormatted, Modifier.weight(1f))
                    RaceMetric("SUA POSIÇÃO", position?.let { "${it}º" } ?: "—", Modifier.weight(1f))
        }
        RaceVoiceControl(mission.id)
        CompetitionCard(Modifier.fillMaxWidth()) {
            SectionHeading("Placar ao vivo", trailing = "Dados do servidor")
            Column {
                mission.results.filter { it.withdrawnAt == null }.sortedByDescending { it.progressKm }.forEach { player ->
                    val own = player.uid == com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
                    val km = player.progressKm
                    val age = player.updatedAt?.toDate()?.time?.let {
                        (com.elite.sch.app.data.competition.ServerTimeSync.nowSync() - it).coerceAtLeast(0) / 1000
                    }
                    RankingPersonRow(0, if (own) "EU" else player.name.take(2).uppercase(),
                        if (own) "Voce" else player.name, "",
                        String.format(Locale.forLanguageTag("pt-BR"), "%.2f km", km),
                        currentUser = own,
                        detail = if (player.pending) "Envio pendente" else
                            "Tempo: " + formatElapsed(player.timeSec) + if (age == null || age > 30) " - sinal atrasado" else "")
                }
            }

        }
        Row(Modifier.fillMaxWidth().padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Icon(Icons.Default.Info, null, tint = TextMuted, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(6.dp))
            CompetitionText("Conclua a distância para registrar o resultado.", size = 12, color = TextMuted)
        }
        val syncError by com.elite.sch.app.data.competition.CompetitionSync.error.collectAsState()
        syncError?.let { CompetitionText(it, size = 12, color = Red) }
        }
        HoldToAbandonButton(onAbandon = onDesist)
    }
}

@Composable
private fun RaceMetric(label: String, value: String, modifier: Modifier = Modifier) {
    CompetitionCard(modifier) {
        CompetitionText(label, size = 11, bold = true, color = TextMuted, letterSpacing = 1f)
        CompetitionText(value, size = 30, display = true, bold = true, color = if (label.contains("POSIÇÃO")) Olive else EliteText)
    }
}

private fun formatElapsed(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val hours = safe / 3600L
    val minutes = (safe % 3600L) / 60L
    val seconds = safe % 60L
    return if (hours > 0) String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    else String.format(Locale.US, "%02d:%02d", minutes, seconds)
}

@Composable
private fun MissionResultScreen(
    state: com.elite.sch.app.ui.competition.CompetitionDemoState,
    results: List<com.elite.sch.app.data.competition.OnlineMissionResult>,
    onBack: () -> Unit,
    onRanking: () -> Unit,
    onShare: () -> Unit,
    onScope: (Boolean) -> Unit
) {
    val currentUid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
    val finished = results.filter { it.finishedAt != null }
    val myResult = finished.firstOrNull { it.uid == currentUid }
    val myPlace = finished.indexOfFirst { it.uid == currentUid }.takeIf { it >= 0 }?.plus(1)
    val scoreReady = state.onlineUser?.lastScoredMissionId == state.selectedMission.id
    val globalPlace = state.onlineRanking.indexOfFirst { it.uid == currentUid }.takeIf { it >= 0 }?.plus(1)
    val statePlace = state.onlineStateRanking.indexOfFirst { it.uid == currentUid }.takeIf { it >= 0 }?.plus(1)
    val averagePace = myResult?.timeSec?.takeIf { it > 0 }?.let {
        formatElapsed((it / (state.selectedMission.distance.meters / 1000.0)).roundToLong())
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        CompetitionTopBar(if (myResult != null) "Chegada registrada" else "Aguardando sincronização", onBack, eyebrow = "${state.selectedMission.distance.label} · ${state.selectedMission.time}")
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            CompetitionCard(Modifier.fillMaxWidth(), border = Brass) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        CompetitionText(myPlace?.let { "${it}º" } ?: "—", size = 78, display = true, bold = true, color = Brass)
                        CompetitionText("LUGAR", size = 13, bold = true, color = Brass, letterSpacing = 1.1f)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        CompetitionAvatar("EU", highlighted = true, size = 48)
                                            CompetitionText("Você", size = 17, bold = true)
                        CompetitionText("Perfil carregado do servidor", color = TextMuted)
                    }
                }
                val winner = results.firstOrNull { it.finishedAt != null }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    LobbyMetric("TEMPO TOTAL", myResult?.timeSec?.let(::formatElapsed) ?: "—")
                    LobbyMetric("PACE MÉDIO", averagePace ?: "—")
                    LobbyMetric("ELO ${state.selectedMission.distance.label}", if (scoreReady) state.onlineUser?.pointsFor(state.selectedMission.distance)?.toString() ?: "—" else "—")
                }
                if (winner != null) {
                    CompetitionText("Primeira chegada recebida: ${winner.name}", size = 14, bold = true, color = Brass)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        CompetitionText("Classificação por recebimento no servidor", size = 13, color = TextMuted)
                    CompetitionPill("Dados online", active = true, color = Olive)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RankChip("GLOBAL", if (scoreReady) globalPlace?.let { "${it}º" } ?: "—" else "—", Modifier.weight(1f))
                    RankChip("ESTADO", if (scoreReady) statePlace?.let { "${it}º" } ?: "—" else "—", Modifier.weight(1f))
                }
            }
            CompetitionCard(Modifier.fillMaxWidth()) {
                SectionHeading("Classificação da missão", trailing = "Elo da missão")
                if (results.isEmpty()) {
                    CompetitionText("Os resultados serão exibidos quando a missão online for concluída.", color = TextMuted, size = 13)
                } else {
                    results.forEachIndexed { index, result ->
                        RankingPersonRow(
                            index + 1,
                            if (index == 0) "1º" else "${index + 1}º",
                            result.name,
                            "—",
                            result.timeSec.takeIf { it > 0 }?.let(::formatElapsed) ?: "Em andamento",
                            currentUser = result.uid == com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid,
                            detail = if (result.finishedAt != null) "Concluiu a distância" else "Em andamento"
                        )
                    }
                }
            }
            CompetitionCard(Modifier.fillMaxWidth()) {
                ResultScopeTabs(state.resultTabState, onScope)
                CompetitionText(if (scoreReady) "Ranking e elo confirmados pelo servidor. A ordem da prova pode mudar após chegadas atrasadas."
                    else "Chegada confirmada. Elo e ranking aguardam sincronização com o servidor.", color = TextMuted, size = 13)
                
            }
        }
        Row(Modifier.fillMaxWidth().navigationBarsPadding(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CompetitionAction("Compartilhar resultado", onShare, Modifier.weight(1.2f), secondary = true)
            CompetitionAction("Ver ranking completo", onRanking, Modifier.weight(1f), secondary = true)
        }
    }
}

@Composable
private fun RankChip(label: String, value: String, modifier: Modifier = Modifier) {
    CompetitionCard(modifier) {
        CompetitionText(label, size = 10, bold = true, color = TextMuted, letterSpacing = .8f)
        CompetitionText(value, size = 24, display = true, bold = true)
    }
}

@Composable
private fun ResultScopeTabs(value: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Background).padding(3.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        com.elite.sch.app.ui.components.competition.CompetitionPill("Global", Modifier.weight(1f), active = !value) { onChange(false) }
        com.elite.sch.app.ui.components.competition.CompetitionPill("Meu estado", Modifier.weight(1f), active = value) { onChange(true) }
    }
}

@Composable
private fun ScopeTabs(value: Boolean, left: String, right: String, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Background).padding(3.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        CompetitionPill(left, Modifier.weight(1f), active = !value) { onChange(false) }
        CompetitionPill(right, Modifier.weight(1f), active = value) { onChange(true) }
    }
}

@Composable
private fun MissionSpectatorScreen(mission: DemoMission, onBack: () -> Unit) {
    var elapsedSec by remember { mutableStateOf<Long>(0L) }
    LaunchedEffect(mission.id) {
        while (true) {
            val startMs = mission.startsAt?.toDate()?.time ?: System.currentTimeMillis()
            elapsedSec = (System.currentTimeMillis() - startMs) / 1000L
            kotlinx.coroutines.delay(500L)
        }
    }

    Column(
        Modifier.fillMaxSize().background(Background).statusBarsPadding().navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CompetitionTopBar(title = "Assistir corrida", onBack = onBack)

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp)
        ) {
            item {
                // Timer pill
                Row(
                    Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(16.dp)).background(Card),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.padding(start = 14.dp)) {
                        CompetitionText("AO VIVO", size = 10, bold = true, color = Olive, letterSpacing = .8f)
                        CompetitionText("${mission.distance.label} • ${mission.time}", size = 13, color = TextMuted)
                    }
                    Box(Modifier.size(44.dp).clip(CircleShape).background(OliveSoft), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = Red, modifier = Modifier.size(20.dp))
                    }
                }
            }

            // Leader card
            item {
                val sorted = mission.results
                    .filter { !it.pending && (it.withdrawnAt == null || it.finishedAt != null) }
                    .sortedWith(compareBy({ it.finishedAt != null }, { it.timeSec }))
                val leader = sorted.firstOrNull()
                CompetitionCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CompetitionAvatar(leader?.name ?: "—")
                        Column(Modifier.weight(1f)) {
                            CompetitionText(leader?.name ?: "Sem resultados ainda", size = 15, bold = true, maxLines = 1)
                            if (leader != null) {
                                CompetitionText("Lidera a missão", size = 12, color = TextMuted)
                            } else {
                                CompetitionText("Aguarde os primeiros competidores", size = 12, color = TextMuted)
                            }
                        }
                        if (leader?.finishedAt == null) {
                            CompetitionPill(formatElapsed(elapsedSec), color = Olive, active = true)
                        } else {
                            CompetitionPill(formatElapsed(leader.timeSec), color = Brass, active = true)
                        }
                    }
                }
            }

            // Metrics
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RaceMetric("TEMPO CORRIDA", formatElapsed(elapsedSec), Modifier.weight(1f))
                    RaceMetric("DISTÂNCIA", mission.distance.label, Modifier.weight(1f))
                }
            }

            // Live scoreboard
            item {
                CompetitionCard(Modifier.fillMaxWidth()) {
                    SectionHeading("Em tempo real")
                    if (mission.results.isEmpty()) {
                        CompetitionText("Nenhum resultado registrado ainda.", color = TextMuted, size = 13)
                    } else {
                        val all = mission.results.sortedWith(compareBy({ it.withdrawnAt != null || it.finishedAt == null }, { it.finishedAt?.toDate()?.time ?: Long.MAX_VALUE }, { it.timeSec }))
                        all.forEachIndexed { index, r ->
                            val initials = r.name.takeUnless { it.isBlank() }?.take(2)?.uppercase() ?: "?"
                            Row(
                                Modifier.fillMaxWidth().height(48.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CompetitionText("#${index + 1}", size = 14, bold = true, color = if (index == 0) Brass else TextMuted)
                                CompetitionAvatar(initials)
                                Column(Modifier.weight(1f)) {
                                    CompetitionText(r.name, size = 14, bold = true, maxLines = 1)
                                    CompetitionText(
                                        when {
                                            r.finishedAt != null -> "Concluiu em ${formatElapsed(r.timeSec)}"
                                            r.withdrawnAt != null -> "Desistiu"
                                            r.pending -> "Aguardando"
                                            else -> formatElapsed(elapsedSec)
                                        },
                                        size = 11, color = TextMuted
                                    )
                                }
                                // paceSecPerKm já vem em segundos por km (gravado pelo progresso da prova).
                                // Antes: timeSec / (progressKm / 1000).toLong(). progressKm já está em km, então
                                // a divisão dava 0 e o app morria com ArithmeticException (divisão por zero).
                                val paceSec = r.paceSecPerKm
                                if (paceSec != null && paceSec.isFinite() && paceSec in 60.0..3_600.0) {
                                    val total = paceSec.toInt()
                                    CompetitionText(
                                        String.format(Locale.US, " %d:%02d /km", total / 60, total % 60),
                                        size = 12, color = TextMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Note
            item {
                CompetitionCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            Icons.Default.Info, contentDescription = null, tint = TextMuted,
                            modifier = Modifier.size(16.dp).align(Alignment.Top)
                        )
                        CompetitionText(
                            "Modo espectador — apenas visualização. Não afeta a corrida nem consome bateria adicional.",
                            size = 11, color = TextMuted
                        )
                    }
                }
            }
        }

        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp).navigationBarsPadding(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CompetitionAction("Voltar às missões", onBack, Modifier.weight(1f), secondary = true)
        }
    }
}

