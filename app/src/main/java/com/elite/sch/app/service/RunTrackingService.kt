package com.elite.sch.app.service

import com.elite.sch.app.tracker.CoachPhrases
import com.elite.sch.app.tracker.CoachEngine
import com.elite.sch.app.tracker.CoachEvent
import com.elite.sch.app.tracker.CoachTone
import com.elite.sch.app.tracker.CoachPriority
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import com.elite.sch.app.tracker.CoachSpeech
import com.elite.sch.app.tracker.CoachSpeechQueue

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.location.Location
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.core.app.NotificationCompat
import com.elite.sch.app.MainActivity
import com.elite.sch.app.R
import com.elite.sch.app.data.competition.OnlineCompetitionRepository
import com.elite.sch.app.data.competition.OnlineMissionResult
import com.elite.sch.app.data.local.AppDatabase
import com.elite.sch.app.data.local.BaseAppDatabase
import com.elite.sch.app.data.local.DatabaseProvider
import com.elite.sch.app.data.local.WorkoutStepConverter
import com.elite.sch.app.data.local.entities.ActiveRunEntity
import com.elite.sch.app.data.local.entities.RoutePointEntity
import com.elite.sch.app.model.StepType
import com.elite.sch.app.model.WorkoutStep
import com.elite.sch.app.tracker.ElevationTracker
import com.elite.sch.app.tracker.GeoPoint
import com.elite.sch.app.tracker.GpsFilter
import com.elite.sch.app.tracker.GpsSession
import com.elite.sch.app.tracker.RawFix
import com.elite.sch.app.tracker.PaceCalculator
import com.elite.sch.app.tracker.StepScheduler
import com.elite.sch.app.tracker.VoiceCue
import com.elite.sch.app.ui.state.MapPoint
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import com.elite.sch.app.ui.competition.toDemoMission
import com.elite.sch.app.ui.competition.readyRunners
import com.elite.sch.app.ui.competition.racingRunners
import com.elite.sch.app.ui.competition.canAutoStart
import kotlin.math.roundToInt
import android.util.Log
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale

data class RunState(
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val isFinished: Boolean = false,
    val workoutId: Long = 0L,
    val workoutTitle: String = "",
    val elapsedSeconds: Long = 0L,
    val sessionStartMillis: Long = 0L,
    val sessionEndMillis: Long = 0L,
    val currentStepIndex: Int = 0,
    val currentStep: WorkoutStep? = null,
    val timeRemainingInStep: Long = 0L,
    val nextStep: WorkoutStep? = null,
    val totalDistanceMeters: Double = 0.0,
    val averagePaceSeconds: Double? = null,
    val averagePaceFormatted: String = "--:--",
    val hasGpsSignal: Boolean = false,
    val gpsAccuracy: Float? = null,
    val voiceEnabled: Boolean = true,
    val coachEnabled: Boolean = false,
    val coachSpeaking: Boolean = false,
    val coachMutedUntilMillis: Long = 0,
    val isCompetition: Boolean = false,
    val vibrationEnabled: Boolean = true,
    val avisoDistanciaAtivo: Boolean = true,
    val avisoDistanciaMetros: Int = 1000,
    val ttsAvailable: Boolean = true,
    val ttsWarning: String? = null,
    val isGpsEnabledOnDevice: Boolean = true,
    val isGpsRequested: Boolean = true,
    val startCountdown: Int? = null,
    val gpsDiagnostics: com.elite.sch.app.tracker.GpsDiagnostics = com.elite.sch.app.tracker.GpsDiagnostics(),
    val altitudeMeters: Double? = null, // Altitude atual do GPS (suavizada); null até o aparelho informar
    val elevationGainMeters: Int = 0, // Subida acumulada na corrida
    val currentMapPoint: MapPoint? = null, // Ponto atual para o mapa em tempo real
    val routePoints: List<MapPoint> = emptyList(), // Todos os pontos da rota para o mapa
    val modality: String = "plano_5k", // Default modality for free run detection
    val continuousRunMeters: Double? = null
)

class RunTrackingService : Service(), TextToSpeech.OnInitListener {

    private val serviceScope = CoroutineScope(Dispatchers.Main + Job())
    private var armedRoomJob: Job? = null
    private var armedMissionId: String? = null
    private var tickerJob: Job? = null

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private var locationCallback: LocationCallback? = null
    private val gpsSignal = com.elite.sch.app.tracker.GpsSignalTracker()

    private var tts: TextToSpeech? = null
    private var standardVoice: android.speech.tts.Voice? = null
    private var isTtsInitialized = false
    private var audioManager: AudioManager? = null
    private var currentAudioFocusRequest: AudioFocusRequest? = null
    private var commandPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null

    private var steps: List<WorkoutStep> = emptyList()
    private var workoutId: Long = 0L
    private var workoutTitle: String = ""
    private var competitionStart: Boolean = false
    private var isGpsRequested: Boolean = true

        // Inatividade exige imobilidade confirmada; perda de sinal não é desistência.
        private var isCompetitionRace: Boolean = false
        private val competitionInactivity = com.elite.sch.app.tracker.CompetitionInactivity()
        private var inactivityMonitorJob: Job? = null
        private var competitionClockJob: Job? = null
        private var competitionWakeLock: android.os.PowerManager.WakeLock? = null

        // TTS Ranking para competição online
        private var competitionMissionId: String? = null
        private var competitionTargetMeters: Int = 0
        private var lastAnnounced500mIndex: Int = 0
        private var lastAnnouncedFinisherRank: Int = 0
        private var myFinishedAnnounced: Boolean = false
        private var myFinalRank: Int = 0
        private var playersListenerJob: Job? = null
        private var lastCompetitionPlayers: List<OnlineMissionResult> = emptyList()
        private var baselineNextSnapshot: Boolean = false
        private var pendingStopAfterAudio: Boolean = false

    // Configurações de avisos por distância
    private var avisoDistanciaAtivo: Boolean = true
    private var avisoDistanciaMetros: Int = 1000
    private val announcements = com.elite.sch.app.tracker.RunAnnouncementTracker()
    private val coachPaceSamples = java.util.ArrayDeque<Pair<Long, Double>>()
    private var coachPaceWarning = false
    private var lastCoachPaceWarning = -45L
    private var coachGpsLostAt: Long? = null
    private var coachGpsWarned = false
    private var coachGpsSeen = false
    private var lastCoachCheer = 0L
    private val coachEngine = CoachEngine()
    private val coachQueue = CoachSpeechQueue()
    private var coachPaceOutsideSince: Long? = null
    private var lastCoachFuelIndex = 0L
    private var lastCoachHeartAlert = 0L
    private var coachSpeechTimeout: Job? = null
    private fun coachPhrase(event: CoachEvent) = coachEngine.phrase(event,
        CoachTone.from(getSharedPreferences("coach_settings", MODE_PRIVATE).getString("tone", null)))
    private var currentModality: String = "plano_5k"

    // Cronômetro preciso via SystemClock.elapsedRealtime
    private var startRealtime: Long = 0L
    private var pauseStartRealtime: Long = 0L
    private var totalPausedMillis: Long = 0L
    private var isPaused: Boolean = false

    // GPS e Distância
    private var gpsSession: GpsSession = GpsSession(0L)
    private var totalDistanceMeters: Double = 0.0
    private var continuousRunTracker = com.elite.sch.app.tracker.ContinuousRunTracker()

    // Pontos da rota para o mapa em tempo real
    private var routePoints = mutableListOf<MapPoint>()

    // Altitude do GPS e ganho de elevação ao vivo
    private val elevationTracker = ElevationTracker()

    // Controle de avisos para não repetir
    private var lastStepIndexAnnounced: Int = -1
    private var hasAnnouncedTenSecondsForStep: Boolean = false
    private var countdownJob: Job? = null

    companion object {
        const val CHANNEL_ID = "primeiro_5k_run_tracking"
        const val NOTIFICATION_ID = 5001

        /** Altitude do GPS com precisão vertical pior que isto (m) é descartada. */
        const val MAX_VERTICAL_ACCURACY_METERS = 30f

        const val ACTION_START = "com.elite.sch.app.service.ACTION_START"
        const val ACTION_ARM_COMPETITION = "com.elite.sch.app.service.ACTION_ARM_COMPETITION"
        const val ACTION_MUTE_COACH = "com.elite.sch.app.service.ACTION_MUTE_COACH"
        const val ACTION_PAUSE = "com.elite.sch.app.service.ACTION_PAUSE"
        const val ACTION_RESUME = "com.elite.sch.app.service.ACTION_RESUME"
        const val ACTION_STOP = "com.elite.sch.app.service.ACTION_STOP"
        const val ACTION_TOGGLE_VOICE = "com.elite.sch.app.service.ACTION_TOGGLE_VOICE"
        const val ACTION_TOGGLE_COACH = "com.elite.sch.app.service.ACTION_TOGGLE_COACH"
        const val ACTION_TOGGLE_VIBRATION = "com.elite.sch.app.service.ACTION_TOGGLE_VIBRATION"
        const val ACTION_TOGGLE_PAUSE_RESUME = "com.elite.sch.app.service.ACTION_TOGGLE_PAUSE_RESUME"

        const val EXTRA_WORKOUT_ID = "EXTRA_WORKOUT_ID"
        const val EXTRA_WORKOUT_TITLE = "EXTRA_WORKOUT_TITLE"
        const val EXTRA_STEPS_JSON = "EXTRA_STEPS_JSON"
        const val EXTRA_USE_GPS = "EXTRA_USE_GPS"
        const val EXTRA_VOICE_ENABLED = "EXTRA_VOICE_ENABLED"
        const val EXTRA_VIBRATION_ENABLED = "EXTRA_VIBRATION_ENABLED"
        const val EXTRA_AVISO_DISTANCIA_ATIVO = "EXTRA_AVISO_DISTANCIA_ATIVO"
        const val EXTRA_AVISO_DISTANCIA_METROS = "EXTRA_AVISO_DISTANCIA_METROS"
        const val EXTRA_MODALITY = "EXTRA_MODALITY"

        private val _runState = MutableStateFlow(RunState())
        val runState: StateFlow<RunState> = _runState.asStateFlow()
        private val _announcementSpeaking = MutableStateFlow(false)
        val announcementSpeaking: StateFlow<Boolean> = _announcementSpeaking.asStateFlow()

        /** Short confirmation used when the user enables tactile alerts. */
        fun vibrateToggleConfirmation(context: Context) {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)
                    ?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() != true) return
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.cancel()
                    vibrator.vibrate(
                        VibrationEffect.createOneShot(90L, VibrationEffect.DEFAULT_AMPLITUDE)
                    )
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(90L)
                }
            } catch (_: RuntimeException) {
                // Some OEMs reject haptics while the device is in a restricted mode.
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager

        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vibratorManager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

        tts = TextToSpeech(this, this)
        startWeatherCoach()
    }

    private fun startWeatherCoach() {
        serviceScope.launch {
            val sessions = _runState.map { it.sessionStartMillis to
                (it.isRunning && !it.isPaused && !it.isCompetition && it.coachEnabled && it.voiceEnabled) }.distinctUntilChanged()
            combine(com.elite.sch.app.weather.UpgradeFeatures.state, sessions) { features, session ->
                session.takeIf { features.weatherChip && features.weatherAlerts && session.second }
            }.collectLatest { session ->
                if (session == null || session.first <= 0) return@collectLatest
                val user = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid ?: return@collectLatest
                delay((20 - _runState.value.elapsedSeconds).coerceAtLeast(0) * 1000)
                while (isActive) {
                    try {
                        if (com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid != user) return@collectLatest
                        val state = _runState.value
                        val point = state.currentMapPoint
                        val hasPermission = checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED ||
                            checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED
                        if (hasPermission && state.isGpsRequested && point != null && System.currentTimeMillis() - point.timestampMillis in 0..120_000L) {
                            val weather = com.elite.sch.app.weather.appWeatherRepository.current(user, point.latitude, point.longitude)
                            val current = _runState.value
                            val now = System.currentTimeMillis()
                            if (weather != null && !weather.stale && now - weather.reading.timeMillis in 0..(if (weather.forecast) 3_600_000L else 1_500_000L) &&
                                current.sessionStartMillis == session.first && current.isRunning && !current.isPaused && !current.isCompetition &&
                                current.coachEnabled && current.voiceEnabled && now >= current.coachMutedUntilMillis && isTtsInitialized &&
                                com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid == user) {
                                val prefs = getSharedPreferences("coach_settings", MODE_PRIVATE)
                                val sameSession = prefs.getLong("weatherSession", 0) == session.first
                                val gate = com.elite.sch.app.weather.WeatherAlertGate(
                                    if (sameSession) prefs.getInt("weatherHighest", -1) else -1,
                                    sameSession && prefs.getBoolean("weatherThunder", false),
                                    if (sameSession) prefs.getLong("weatherLastAt", -600).coerceIn(-600L, current.elapsedSeconds) else -600)
                                val assessment = com.elite.sch.app.weather.WeatherAssessor.assess(weather.reading)
                                if (gate.shouldAnnounce(assessment, current.elapsedSeconds) && speakAndVibrate(
                                        (if (!sameSession) "Clima para ${current.workoutTitle.take(80)}. " else "") +
                                            com.elite.sch.app.weather.weatherRunAdvice(assessment, weather.reading), false, priority = CoachPriority.WEATHER)) {
                                    prefs.edit().putLong("weatherSession", session.first).putInt("weatherHighest", gate.highest)
                                        .putBoolean("weatherThunder", gate.thunderAnnounced).putLong("weatherLastAt", gate.lastAt).apply()
                                } else if (com.elite.sch.app.weather.hydrationReminderDue(assessment, weather.reading, current.elapsedSeconds,
                                        if (prefs.getLong("hydrationSession", 0) == session.first) prefs.getLong("hydrationLastAt", 0) else 0) &&
                                    speakAndVibrate("Lembre de se hidratar conforme sua necessidade. Se sentir mal, pare e procure um local fresco.", false, priority = CoachPriority.WEATHER)) {
                                    prefs.edit().putLong("hydrationSession", session.first).putLong("hydrationLastAt", current.elapsedSeconds).apply()
                                }
                            }
                        }
                    } catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
                    catch (_: Exception) { /* Optional weather must never interrupt tracking or audio. */ }
                    delay(600_000)
                }
            }
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val ptBr = Locale.forLanguageTag("pt-BR")
            val result = tts?.setLanguage(ptBr)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                isTtsInitialized = false
                _runState.value = _runState.value.copy(
                    ttsAvailable = false,
                    ttsWarning = "Voz em português do Brasil (pt-BR) não disponível no aparelho."
                )
            } else {
                tts?.let { configureEliteCoachVoice(it, ptBr) }
                tts?.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                isTtsInitialized = true
                setupUtteranceProgressListener()
                _runState.value = _runState.value.copy(ttsAvailable = true, ttsWarning = null)
                drainCoachSpeech()
            }
        } else {
            isTtsInitialized = false
            _runState.value = _runState.value.copy(
                ttsAvailable = false,
                ttsWarning = "Não foi possível inicializar o sintetizador de voz."
            )
        }
    }

    private fun configureEliteCoachVoice(engine: TextToSpeech, locale: Locale) {
        standardVoice?.let { engine.voice = it }
        val voiceName = getSharedPreferences("coach_settings", MODE_PRIVATE).getString("voice", null)
        // Mantém a voz padrão escolhida pelo usuário no sistema; restaura apenas
        // velocidade e tom originais (sem ajustes de "treinador").
        engine.setSpeechRate(1.0f)
        engine.setPitch(1.0f)
        if (engine.voice?.isNetworkConnectionRequired == true) {
            engine.voices.orEmpty().filter { it.locale.language == locale.language && it.locale.country == locale.country && !it.isNetworkConnectionRequired }
                .maxByOrNull { it.quality }?.let { engine.voice = it }
        }
        if (standardVoice == null) standardVoice = engine.voice
        if (competitionStart || _runState.value.coachEnabled) engine.voices.orEmpty().firstOrNull { it.name == voiceName && !it.isNetworkConnectionRequired && it.locale.language == "pt" && it.locale.country == "BR" }?.let { engine.voice = it }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_ARM_COMPETITION ||
            (intent == null && com.elite.sch.app.data.competition.RoomPresencePrefs.load(this) != null &&
                com.elite.sch.app.data.competition.CompetitionSync.activeMission() == null)) {
            if (!_runState.value.isRunning) armCompetitionRoom()
            return START_STICKY
        }
        // If service is restarted by system with null intent, try to restore active run from DB
        if (intent == null || intent.action == null) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(NOTIFICATION_ID, buildNotification("Recuperando corrida", 0L, false),
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
                } else {
                    startForeground(NOTIFICATION_ID, buildNotification("Recuperando corrida", 0L, false))
                }
            } catch (error: RuntimeException) {
                stopSelf()
                return START_NOT_STICKY
            }
            HeartRateSensor.reconnect(applicationContext)
            restoreActiveRunIfExists()
            return START_STICKY
        }

        when (intent.action) {
            ACTION_START -> {
                competitionStart = intent.getBooleanExtra("COMPETITION_START", false)
                if (!competitionStart) HeartRateSensor.reconnect(applicationContext)
                competitionMissionId = intent.getStringExtra("COMPETITION_MISSION_ID")
                val wId = intent.getLongExtra(EXTRA_WORKOUT_ID, 0L)
                val title = intent.getStringExtra(EXTRA_WORKOUT_TITLE) ?: "Treino"
                val stepsJson = intent.getStringExtra(EXTRA_STEPS_JSON) ?: "[]"
                val useGps = intent.getBooleanExtra(EXTRA_USE_GPS, true)
                val voiceEnabled = intent.getBooleanExtra(EXTRA_VOICE_ENABLED, true)
                val vibrationEnabled = intent.getBooleanExtra(EXTRA_VIBRATION_ENABLED, true)
                val avisoDistanciaAtivo = intent.getBooleanExtra(EXTRA_AVISO_DISTANCIA_ATIVO, true)
                val avisoDistanciaMetros = intent.getIntExtra(EXTRA_AVISO_DISTANCIA_METROS, 1000)
                val modality = intent.getStringExtra(EXTRA_MODALITY) ?: "plano_5k"
                competitionTargetMeters = intent.getIntExtra("COMPETITION_TARGET_METERS", 0)
                        // Fallback: alvo persistido pelo fluxo de inscrição
                        if (competitionStart && competitionTargetMeters <= 0) {
                            competitionTargetMeters = com.elite.sch.app.data.competition.CompetitionSync.activeTargetMeters()
                        }
                startRun(wId, title, stepsJson, useGps, voiceEnabled, vibrationEnabled, avisoDistanciaAtivo, avisoDistanciaMetros, modality)
            }
            ACTION_PAUSE -> pauseRun()
            ACTION_RESUME -> resumeRun()
            ACTION_STOP -> stopRun()
            ACTION_MUTE_COACH -> {
                if (!competitionStart && _runState.value.coachEnabled) {
                    val until = if (_runState.value.coachMutedUntilMillis > System.currentTimeMillis()) 0L else System.currentTimeMillis() + 600_000L
                    getSharedPreferences("coach_settings", MODE_PRIVATE).edit().putLong("mutedUntil", until).apply()
                    _runState.value = _runState.value.copy(coachMutedUntilMillis = until)
                    clearCoachSpeech()
                }
            }
            ACTION_TOGGLE_VOICE -> {
                val current = _runState.value.voiceEnabled
                _runState.value = _runState.value.copy(voiceEnabled = !current)
                if (current) clearCoachSpeech()
            }
            ACTION_TOGGLE_COACH -> {
                if (competitionStart) return START_STICKY
                val enabled = !_runState.value.coachEnabled
                getSharedPreferences("coach_settings", MODE_PRIVATE).edit().putBoolean("enabled", enabled).apply()
                _runState.value = _runState.value.copy(coachEnabled = enabled, voiceEnabled = if (enabled) true else _runState.value.voiceEnabled)
                clearCoachSpeech()
                lastCoachCheer = _runState.value.elapsedSeconds
                lastCoachFuelIndex = _runState.value.elapsedSeconds / 2400L
                announcements.rebase(totalDistanceMeters, _runState.value.elapsedSeconds)
            }
            ACTION_TOGGLE_VIBRATION -> {
                val current = _runState.value.vibrationEnabled
                val enabled = !current
                _runState.value = _runState.value.copy(vibrationEnabled = enabled)
                if (enabled) vibrateToggleConfirmation(this)
            }
            ACTION_TOGGLE_PAUSE_RESUME -> {
                if (_runState.value.isPaused) {
                    resumeRun()
                } else if (_runState.value.isRunning) {
                    pauseRun()
                }
            }
        }
        return if (intent.action == ACTION_STOP) START_NOT_STICKY else START_STICKY
    }

    private fun armCompetitionRoom() {
        val room = com.elite.sch.app.data.competition.RoomPresencePrefs.load(this) ?: return
        competitionMissionId = room.missionId
        val untilStart = if (room.startsAtServerMs > 0) room.startsAtServerMs-com.elite.sch.app.data.competition.ServerTimeSync.nowSync()
            else room.startWallMs-System.currentTimeMillis()
        if (untilStart in -300_000L..90_000L && competitionWakeLock?.isHeld != true) {
            competitionWakeLock = (getSystemService(POWER_SERVICE) as android.os.PowerManager)
                .newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK,"Elite:Start").apply { acquire(10*60_000L) }
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) startForeground(NOTIFICATION_ID,
                buildNotification("Inscrito em ${room.distanceLabel} · ${room.timeLabel}. Aguarde a chamada.", 0, false), ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
            else startForeground(NOTIFICATION_ID, buildNotification("Aguardando largada", 0, false))
        } catch (error: RuntimeException) {
            Log.e("CompetitionStart", "Não foi possível preparar a largada em segundo plano", error)
            stopSelf()
            return
        }
        if (armedRoomJob?.isActive == true && armedMissionId == room.missionId) return
        armedRoomJob?.cancel()
        armedMissionId = room.missionId
        armedRoomJob = serviceScope.launch {
            val repo = OnlineCompetitionRepository()
            var announcedSecond = -1
            var waitingAnnounced = false
            try {
                com.elite.sch.app.data.competition.ServerTimeSync.now()
                val mission = repo.loadMission(room.missionId)
                var presenceAt = 0L
                val ticks = flow {
                    while (true) {
                        emit(Unit)
                        val until = mission.startsAt.toDate().time-com.elite.sch.app.data.competition.ServerTimeSync.nowSync()
                        delay(if (until > 90_000L) 30_000L else 500L)
                    }
                }
                repo.observeMissionPlayers(room.missionId).combine(ticks) { players, _ -> players }.collect { players ->
                    if (com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid != room.uid ||
                        com.elite.sch.app.data.competition.RoomPresencePrefs.load(this@RunTrackingService)?.missionId != room.missionId) {
                        throw kotlinx.coroutines.CancellationException("Sala alterada")
                    }
                    val now = com.elite.sch.app.data.competition.ServerTimeSync.nowSync()
                    val remaining = mission.startsAt.toDate().time - now
                    if (remaining in -300_000L..90_000L && !com.elite.sch.app.data.competition.ServerTimeSync.isFresh) {
                        com.elite.sch.app.data.competition.ServerTimeSync.now()
                        return@collect
                    }
                    if (remaining in -300_000L..90_000L && competitionWakeLock?.isHeld != true) {
                        competitionWakeLock = (getSystemService(POWER_SERVICE) as android.os.PowerManager)
                            .newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK, "Elite:Start").apply { acquire(10*60_000L) }
                    }
                    val current = mission.copy(participants = players.size, results = players).toDemoMission()
                    if (remaining in 1L..60_000L && com.elite.sch.app.data.competition.RoomPresencePrefs.markAlarmPlayed(this@RunTrackingService,room.missionId)) {
                        com.elite.sch.app.data.competition.LargadaNotifications.notifyAlarm(this@RunTrackingService,room.copy(alarmPlayed=true))
                        com.elite.sch.app.data.competition.LargadaBeeper.play(this@RunTrackingService)
                    }
                    if (remaining in -300_000L..600_000L && !RoomPresenceService.running && SystemClock.elapsedRealtime()-presenceAt >= 15_000L) {
                        presenceAt = SystemClock.elapsedRealtime()
                        try { repo.updateRoomPresence(room.missionId) }
                        catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
                        catch (error: Exception) { Log.w("CompetitionStart","Presença será repetida",error) }
                    }
                    val me = players.firstOrNull { it.uid == room.uid }
                    if (me?.withdrawnAt != null || me?.finishedAt != null) {
                        com.elite.sch.app.data.competition.RoomPresenceCoordinator.onRoomLeft(this@RunTrackingService)
                        return@collect
                    }
                    if (remaining in 1L..3_000L && current.readyRunners(now) >= 2 && isTtsInitialized) {
                        val second = ((remaining+999)/1000).toInt()
                        if (second != announcedSecond) { announcedSecond = second; speakAndVibrate(second.toString(), true) }
                    }
                    if (!_runState.value.isRunning && current.canAutoStart(room.uid, now)) {
                        try {
                            com.elite.sch.app.data.competition.CompetitionRaceStarter.start(this@RunTrackingService, current)
                        } catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
                        catch (error: Exception) { Log.w("CompetitionStart", "Largada será repetida", error); delay(2_000L) }
                    } else if (remaining <= 0 && !_runState.value.isRunning && !waitingAnnounced && isTtsInitialized) {
                        speakAndVibrate("Aguardando outro corredor presente para autorizar a largada.", true)
                        waitingAnnounced = true
                    }
                    if (remaining < -300_000L && !_runState.value.isRunning) {
                        speakAndVibrate("A janela de largada encerrou. Esta prova não foi iniciada.", true)
                        com.elite.sch.app.data.competition.RoomPresenceCoordinator.onRoomLeft(this@RunTrackingService)
                    }
                }
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                if (cancelled !is kotlinx.coroutines.TimeoutCancellationException) throw cancelled
                delay(5_000L)
                armedRoomJob = null
                armCompetitionRoom()
            } catch (error: Exception) {
                Log.e("CompetitionStart", "Falha na sala preparada; será repetida", error)
                delay(15_000L)
                armedRoomJob = null
                if (com.elite.sch.app.data.competition.RoomPresencePrefs.load(this@RunTrackingService)?.missionId == room.missionId) armCompetitionRoom()
            }
        }
    }

    /**
     * Attempts to restore an active run from the database when the service is recreated.
     * Called when the system restarts the service with a null intent.
     */
    private fun restoreActiveRunIfExists() {
        serviceScope.launch(Dispatchers.IO) {
            // First check all modalities for an active run, since we don't know which one it belongs to
            val modalities = listOf("livre", "plano_2_5k", "plano_5k", "plano_10k")
            var foundRun: ActiveRunEntity? = null
            var foundModality: String? = null

            for (modality in modalities) {
                val db = DatabaseProvider.getDatabase(modality, applicationContext)
                val activeRun = db.activeRunDao().getActiveRun()
                if (activeRun != null) {
                    val sync = com.elite.sch.app.data.competition.CompetitionSync
                    if (sync.activeMission() != null && activeRun.workoutId != sync.activeWorkoutId()) continue
                    if (sync.activeMission() != null && !sync.belongsTo(com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid)) continue
                    if (activeRun.workoutId == sync.activeWorkoutId() && (sync.hasConfirmedFinish() || sync.hasRejectedFinish())) {
                        db.activeRunDao().clearActiveRun(activeRun.workoutId)
                        continue
                    }
                    val now = System.currentTimeMillis()
                    val maxAgeMillis = 2 * 60 * 60 * 1000L // 2 hours
                    if (now - activeRun.lastUpdatedMillis in 0 until maxAgeMillis &&
                        SystemClock.elapsedRealtime() >= activeRun.elapsedRealtimeBase) {
                        foundRun = activeRun
                        foundModality = modality
                        break
                    }
                }
            }

            if (foundRun != null && foundModality != null) {
                // Use the modality stored in the ActiveRunEntity if available, otherwise use found modality
                val modalityToUse = foundRun.modality.ifBlank { foundModality }
                restoreRunFromEntity(foundRun, modalityToUse)
            } else {
                stopSelf()
            }
        }
    }

    /**
     * Restores run state from an ActiveRunEntity.
     */
    private fun restoreRunFromEntity(entity: ActiveRunEntity, modality: String) {
        // Load workout steps from the workout
        serviceScope.launch(Dispatchers.IO) {
            val db = DatabaseProvider.getDatabase(modality, applicationContext)
            val workout = db.workoutDao().getWorkoutById(entity.workoutId)
            val steps = workout?.let { WorkoutStepConverter.fromJson(it.passosJson) } ?: emptyList()

            // Restore route points from database
            val savedRoutePoints = db.routePointDao().getPointsListForWorkout(entity.workoutId)
                .map { entity ->
                    MapPoint(
                        latitude = entity.latitude,
                        longitude = entity.longitude,
                        accuracy = entity.accuracy,
                        timestampMillis = entity.timestampMillis,
                        altitude = entity.altitude
                    )
                }
            routePoints.clear()
            routePoints.addAll(savedRoutePoints)
            // Refaz a elevação com os pontos já gravados (corrida retomada depois de o app ser fechado)
            elevationTracker.reset()
            savedRoutePoints.forEach { elevationTracker.add(it.altitude) }

            // Restore all fields from the entity
            workoutId = entity.workoutId
            workoutTitle = workout?.titulo ?: "Treino"
            currentModality = modality
            this@RunTrackingService.steps = steps
            isPaused = entity.isPaused
            startRealtime = entity.elapsedRealtimeBase
            totalPausedMillis = entity.pausedElapsedMillis
            totalDistanceMeters = entity.totalDistanceMeters
            continuousRunTracker = com.elite.sch.app.tracker.ContinuousRunTracker(entity.continuousRunMeters?.takeIf { it <= totalDistanceMeters })
                        competitionTargetMeters = entity.competitionTargetMeters
            // Competition state is persisted separately from Room because the
            // server-bound session must survive a foreground-service restart.
            competitionStart = entity.workoutId == com.elite.sch.app.data.competition.CompetitionSync.activeWorkoutId() &&
                com.elite.sch.app.data.competition.CompetitionSync.belongsTo(com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid)
            if (competitionStart) isPaused = false
            gpsSession = GpsSession(
                entity.elapsedRealtimeBase,
                entity.totalDistanceMeters,
                if (competitionStart) 0L else GpsSession.WARMUP_MILLIS
            )

            // Calculate elapsed seconds based on current time
            val nowRealtime = SystemClock.elapsedRealtime()
            val elapsedMillis = if (isPaused) {
                (entity.lastUpdatedMillis - entity.startTimeMillis).coerceAtLeast(0L)
            } else {
                nowRealtime - entity.elapsedRealtimeBase - entity.pausedElapsedMillis
            }
            val elapsedSeconds = elapsedMillis / 1000L
            if (isPaused) pauseStartRealtime = nowRealtime - (System.currentTimeMillis() - entity.lastUpdatedMillis).coerceAtLeast(0L)
            announcements.rebase(totalDistanceMeters, elapsedSeconds)
            lastCoachCheer = elapsedSeconds
            lastCoachFuelIndex = elapsedSeconds / 2400L
            lastCoachHeartAlert = elapsedSeconds

            // Determine current step based on elapsed time
            val schedule = StepScheduler.evaluate(steps, elapsedSeconds)
            lastStepIndexAnnounced = schedule.currentStepIndex
            hasAnnouncedTenSecondsForStep = schedule.timeRemainingInStep in 1..10

            // Update run state
            _runState.value = RunState(
                isRunning = true,
                sessionStartMillis = entity.sessionStartMillis ?: entity.startTimeMillis,
                isPaused = isPaused,
                isFinished = false,
                workoutId = entity.workoutId,
                workoutTitle = workoutTitle,
                elapsedSeconds = elapsedSeconds,
                currentStepIndex = schedule.currentStepIndex,
                currentStep = schedule.currentStep,
                timeRemainingInStep = schedule.timeRemainingInStep,
                nextStep = schedule.nextStep,
                totalDistanceMeters = totalDistanceMeters,
                averagePaceSeconds = PaceCalculator.calculateAveragePaceSeconds(elapsedSeconds, totalDistanceMeters),
                averagePaceFormatted = PaceCalculator.formatPace(PaceCalculator.calculateAveragePaceSeconds(elapsedSeconds, totalDistanceMeters)),
                hasGpsSignal = false,
                ttsAvailable = isTtsInitialized,
                ttsWarning = _runState.value.ttsWarning,
                voiceEnabled = _runState.value.voiceEnabled,
                coachEnabled = !competitionStart && getSharedPreferences("coach_settings", MODE_PRIVATE).getBoolean("enabled", false),
                coachMutedUntilMillis = getSharedPreferences("coach_settings", MODE_PRIVATE).getLong("mutedUntil", 0L),
                isCompetition = competitionStart,
                vibrationEnabled = _runState.value.vibrationEnabled,
                avisoDistanciaAtivo = _runState.value.avisoDistanciaAtivo,
                avisoDistanciaMetros = _runState.value.avisoDistanciaMetros,
                isGpsRequested = competitionStart || _runState.value.isGpsRequested,
                routePoints = routePoints.toList(),
                altitudeMeters = elevationTracker.currentAltitudeMeters,
                elevationGainMeters = elevationTracker.gainMeters,
                modality = modality
            )

            // Restart foreground service and location updates
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val foregroundServiceType = if (_runState.value.isGpsRequested) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
                } else {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                    } else {
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MANIFEST
                    }
                }
                startForeground(
                    NOTIFICATION_ID,
                    buildNotification(
                        if (isPaused) getString(R.string.notification_status_paused) else getString(R.string.notification_status_running),
                        elapsedSeconds,
                        isPaused
                    ),
                    foregroundServiceType
                )
            } else {
                startForeground(NOTIFICATION_ID, buildNotification(
                    if (isPaused) getString(R.string.notification_status_paused) else getString(R.string.notification_status_running),
                    elapsedSeconds,
                    isPaused
                ))
            }

            if (_runState.value.isGpsRequested && !isPaused) {
                startLocationUpdates()
            }

            // Restart ticker
            startTicker()

            // Competição restaurada: religa o listener de ranking (sem repetir avisos antigos)
            if (competitionStart) {
                isCompetitionRace = true
                startInactivityMonitor()
                if (competitionTargetMeters <= 0) {
                    competitionTargetMeters = com.elite.sch.app.data.competition.CompetitionSync.activeTargetMeters()
                }
                com.elite.sch.app.data.competition.CompetitionSync.activeMission()?.let {
                    startCompetitionPlayersListener(it, competitionTargetMeters, baselineOnly = true)
                }
            }

            // Save updated state to DB
            saveActiveRunToDb()
        }
    }

    private fun startRun(
        wId: Long,
        title: String,
        stepsJson: String,
        useGps: Boolean,
        voiceEnabled: Boolean = true,
        vibrationEnabled: Boolean = true,
        avisoDistanciaAtivo: Boolean = true,
        avisoDistanciaMetros: Int = 1000,
        modality: String = "plano_5k"
    ) {
        workoutId = wId
        workoutTitle = title
        isGpsRequested = useGps
        steps = WorkoutStepConverter.fromJson(stepsJson)
        this.avisoDistanciaAtivo = avisoDistanciaAtivo
        this.avisoDistanciaMetros = avisoDistanciaMetros
        this.currentModality = modality

        totalPausedMillis = 0L
        isPaused = false
        totalDistanceMeters = 0.0
        continuousRunTracker = com.elite.sch.app.tracker.ContinuousRunTracker()
        routePoints.clear()
        elevationTracker.reset()
        gpsSession = GpsSession(SystemClock.elapsedRealtime())
        lastStepIndexAnnounced = -1
        announcements.rebase(0.0, 0)
        coachPaceSamples.clear()
        coachPaceWarning = false
        lastCoachPaceWarning = -45L
        coachGpsLostAt = null
        coachGpsWarned = false
        coachGpsSeen = false
        lastCoachCheer = 0L
        lastCoachFuelIndex = 0L
        lastCoachHeartAlert = 0L
        coachPaceOutsideSince = null
        getSharedPreferences("coach_settings", MODE_PRIVATE).edit().remove("mutedUntil").apply()
        clearCoachSpeech()
        hasAnnouncedTenSecondsForStep = false

        _runState.value = RunState(
            isRunning = true,
            isPaused = false,
            isFinished = false,
            workoutId = wId,
            workoutTitle = title,
            elapsedSeconds = 0L,
            currentStepIndex = 0,
            currentStep = steps.firstOrNull(),
            timeRemainingInStep = steps.firstOrNull()?.durationSeconds?.toLong() ?: 0L,
            nextStep = steps.getOrNull(1),
            totalDistanceMeters = 0.0,
            averagePaceSeconds = null,
            averagePaceFormatted = "--:--",
            hasGpsSignal = false,
            ttsAvailable = isTtsInitialized,
            ttsWarning = _runState.value.ttsWarning,
            voiceEnabled = voiceEnabled,
            coachEnabled = !competitionStart && getSharedPreferences("coach_settings", MODE_PRIVATE).getBoolean("enabled", false),
                isCompetition = competitionStart,
            vibrationEnabled = vibrationEnabled,
            avisoDistanciaAtivo = avisoDistanciaAtivo,
            avisoDistanciaMetros = avisoDistanciaMetros,
            isGpsRequested = useGps,
            modality = modality,
            startCountdown = if (competitionStart) 0 else 3
        )

        val fineGranted = androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED
        val coarseGranted = androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_COARSE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED
        val hasLocationPermission = fineGranted || coarseGranted

        val effectiveUseGps = useGps && hasLocationPermission

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val foregroundServiceType = if (effectiveUseGps) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            } else {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                } else {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MANIFEST
                }
            }
            startForeground(
                NOTIFICATION_ID,
                buildNotification(getString(R.string.notification_status_starting), 0L, false),
                foregroundServiceType
            )
        } else {
            startForeground(NOTIFICATION_ID, buildNotification(getString(R.string.notification_status_starting), 0L, false))
        }

        countdownJob?.cancel()
        countdownJob = serviceScope.launch {
            (if (competitionStart) listOf(0) else RunStartCountdown.ticks()).forEach { tick ->
                _runState.value = _runState.value.copy(startCountdown = tick)
                if (tick > 0) {
                    if (vibrationEnabled) vibrateToggleConfirmation(this@RunTrackingService)
                    delay(1000L)
                }
            }
            startRealtime = SystemClock.elapsedRealtime()
            gpsSession = GpsSession(startRealtime, warmupMillis = if (competitionStart) 0L else GpsSession.WARMUP_MILLIS)
            if (effectiveUseGps) startLocationUpdates()
            _runState.value = _runState.value.copy(startCountdown = null, sessionStartMillis = System.currentTimeMillis())
            saveActiveRunToDb()
            startTicker()
            if (!competitionStart && _runState.value.coachEnabled && voiceEnabled) {
                val session = _runState.value.sessionStartMillis
                val owner = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
                serviceScope.launch {
                    delay(4_000L)
                    if (owner != null && com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid == owner &&
                        com.elite.sch.app.account.AccountLocalData.ready(applicationContext, owner)) {
                        val name = com.elite.sch.app.data.local.GlobalSessionStore.getInstance(applicationContext).globalSession.first().userName
                        val logs = kotlinx.coroutines.withContext(Dispatchers.IO) {
                            DatabaseProvider.getDatabase(modality, applicationContext).workoutLogDao().getRecentLogs(1)
                        }
                        if (_runState.value.sessionStartMillis == session && _runState.value.isRunning && !isPaused &&
                            com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid == owner)
                            speakAndVibrate(CoachEngine.opening(name, title, logs.firstOrNull()?.distanciaMetros), false, priority = CoachPriority.MOTIVATION)
                    }
                }
            }
            
                        // Inicia monitor de inatividade GPS para competições
                        if (competitionStart) {
                            isCompetitionRace = true
                            startInactivityMonitor()
                            
                                                    // Inicia listener de jogadores para TTS de ranking
                                                    val missionId = competitionMissionId ?: com.elite.sch.app.data.competition.CompetitionSync.activeMission()
                                                    if (missionId != null) {
                                                        startCompetitionPlayersListener(missionId, competitionTargetMeters)
                                                    }
                        }

        // Primeiro aviso de voz (início)
        if (steps.isNotEmpty()) {
            val firstStep = steps.first()
            val initialCue = when (firstStep.type) {
                StepType.RUN -> getString(R.string.voice_start_run)
                else -> getString(R.string.voice_start_walk)
            }
            if (competitionStart || !_runState.value.coachEnabled || getSharedPreferences("coach_settings", MODE_PRIVATE).getBoolean("steps", true)) speakAndVibrate(initialCue, vibrate = true, isRun = firstStep.type == StepType.RUN)
            lastStepIndexAnnounced = 0
        } else {
            val startCue = if (competitionStart) getString(R.string.voice_online_race_start)
                else getString(R.string.voice_free_run_start)
            speakAndVibrate(startCue, vibrate = true, isRun = false)
        }
            delay(450L)
            _runState.value = _runState.value.copy(startCountdown = null)
        }
    }

    private fun pauseRun() {
        if (competitionStart) return // O tempo oficial da competição não pausa.
        if (!isPaused && _runState.value.isRunning) {
            clearCoachSpeech()
            isPaused = true
            continuousRunTracker.setRunning(false, SystemClock.elapsedRealtime())
            pauseStartRealtime = SystemClock.elapsedRealtime()
            _runState.value = _runState.value.copy(isPaused = true)
            updateNotification(getString(R.string.notification_status_paused), _runState.value.elapsedSeconds)
            saveActiveRunToDb()
            
                // Para monitor de inatividade ao pausar (usuário pausou intencionalmente)
                if (isCompetitionRace) {
                    stopInactivityMonitor()
                }
        }
    }

    private fun resumeRun() {
        if (isPaused && _runState.value.isRunning) {
            val pausedDuration = SystemClock.elapsedRealtime() - pauseStartRealtime
            totalPausedMillis += pausedDuration
            isPaused = false
            gpsSession.onResume(SystemClock.elapsedRealtime())
            _runState.value = _runState.value.copy(isPaused = false)
            updateNotification(getString(R.string.notification_status_running), _runState.value.elapsedSeconds)
            saveActiveRunToDb()
            
                // Reinicia monitor de inatividade se for competição
                if (competitionStart) {
                    isCompetitionRace = true
                    startInactivityMonitor()
                }
        }
    }

    private fun stopRun() {
        clearCoachSpeech()
        HeartRateSensor.disconnect(applicationContext, forget = false)
        val wasCompetitionRace = competitionStart
        val confirmedCompetitionFinish = wasCompetitionRace &&
            com.elite.sch.app.data.competition.CompetitionSync.hasConfirmedFinish()
        countdownJob?.cancel()
        tickerJob?.cancel()
        stopInactivityMonitor()
        stopLocationUpdates()
        releaseAudioFocus()
        // Chegada confirmada: garante o áudio de chegada (1º => primeiro_colocado, demais => fim_prova)
        // mesmo que o snapshot do Firestore ainda não tenha chegado antes de o serviço parar.
        if (confirmedCompetitionFinish) announceMyArrival()
        playersListenerJob?.cancel()
        playersListenerJob = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        _runState.value = _runState.value.copy(
            isRunning = false,
            isPaused = false,
            isFinished = true,
            sessionEndMillis = System.currentTimeMillis(),
            continuousRunMeters = continuousRunTracker.maximumMeters,
            gpsDiagnostics = gpsSession.diagnostics(SystemClock.elapsedRealtime())
        )
        val modality = currentModality
        val stoppedWorkoutId = workoutId
        serviceScope.launch(Dispatchers.IO + kotlinx.coroutines.NonCancellable) {
            DatabaseProvider.getDatabase(modality, applicationContext)
                .activeRunDao()
                .clearActiveRun(stoppedWorkoutId)
        }
        competitionStart = false
        if (wasCompetitionRace && !com.elite.sch.app.data.competition.CompetitionSync.hasConfirmedFinish() && !com.elite.sch.app.data.competition.CompetitionSync.hasRejectedFinish()) {
            com.elite.sch.app.data.competition.CompetitionSync.markAbandonPending()
            serviceScope.launch {
                com.elite.sch.app.data.competition.CompetitionSync.abandonActiveMission()
            }
        }
        if (confirmedCompetitionFinish && commandPlayer != null) {
            // Espera o áudio de chegada terminar; o onDestroy cortaria o som no meio.
            pendingStopAfterAudio = true
            serviceScope.launch {
                delay(10_000L)
                finishPendingStop()
            }
        } else {
            stopSelf()
        }
    }

    private fun finishPendingStop() {
        if (pendingStopAfterAudio) {
            pendingStopAfterAudio = false
            stopSelf()
        }
    }

        private fun startInactivityMonitor() {
            competitionInactivity.reset()
            inactivityMonitorJob?.cancel()
            competitionWakeLock?.let { if (it.isHeld) it.release() }
            run {
                competitionWakeLock = (getSystemService(POWER_SERVICE) as android.os.PowerManager)
                    .newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK, "Elite:Competition")
                    .apply { acquire(3 * 60 * 60_000L) }
            }
            competitionClockJob?.cancel()
            competitionClockJob = serviceScope.launch {
                while (isActive && competitionStart) {
                    try {
                        if (com.elite.sch.app.data.competition.CompetitionSync.belongsTo(com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid)) {
                            com.elite.sch.app.data.competition.ServerTimeSync.now()
                        }
                    } catch (timeout: kotlinx.coroutines.TimeoutCancellationException) {
                        Log.w("RunTrackingService", "Tempo esgotado ao sincronizar relógio; será repetido", timeout)
                    } catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
                    catch (error: Exception) { Log.w("RunTrackingService", "Relógio da competição indisponível", error) }
                    delay(30_000L)
                }
            }
            inactivityMonitorJob = serviceScope.launch {
                while (isActive && isCompetitionRace && _runState.value.isRunning) {
                    delay(30_000L) // Verifica a cada 30 segundos
                    if (!isPaused) {
                        val now = SystemClock.elapsedRealtime()
                        if (competitionInactivity.shouldWithdraw(now)) {
                            // Só encerra com 15 minutos de imobilidade confirmada por GPS recente.
                            handleCompetitionInactivity()
                            break
                        }
                    }
                }
            }
        }

        private fun stopInactivityMonitor() {
            competitionClockJob?.cancel()
            competitionWakeLock?.let { if (it.isHeld) it.release() }
            competitionWakeLock = null
            inactivityMonitorJob?.cancel()
            inactivityMonitorJob = null
            isCompetitionRace = false
        }

        private fun handleCompetitionInactivity() {
            speakAndVibrate("Prova encerrada após 15 minutos parado, confirmados pelo GPS.", vibrate = true, isRun = false)
            stopRun()
        }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = serviceScope.launch {
            while (isActive && _runState.value.isRunning) {
                delay(1000L)
                _runState.value = _runState.value.copy(hasGpsSignal = gpsSignal.hasSignal(SystemClock.elapsedRealtime()))
                if (!isPaused) {
                    val currentElapsedMillis = SystemClock.elapsedRealtime() - startRealtime - totalPausedMillis
                    val elapsedSeconds = currentElapsedMillis / 1000L

                    val schedule = StepScheduler.evaluate(steps, elapsedSeconds)
                    val isFreeRun = steps.isEmpty()

                    val pace = PaceCalculator.calculateAveragePaceSeconds(
                        totalSeconds = elapsedSeconds,
                        totalDistanceMeters = totalDistanceMeters
                    )
                    val paceFormatted = PaceCalculator.formatPace(pace)

                    // Lógica de marcos de distância configurável (avisoDistanciaMetros)
                    val coachPreferences = getSharedPreferences("coach_settings", MODE_PRIVATE)
                    val useCoach = _runState.value.coachEnabled
                    val interval = if (useCoach) coachPreferences.getInt("interval", 1000) else avisoDistanciaMetros
                    val announceDistance = if (useCoach) coachPreferences.getBoolean("distance", true) else avisoDistanciaAtivo
                    if (!competitionStart && useCoach && _runState.value.voiceEnabled && elapsedSeconds >= 20 && System.currentTimeMillis() >= _runState.value.coachMutedUntilMillis) {
                        if (!isFreeRun && coachPreferences.getBoolean("progress", true)) {
                            com.elite.sch.app.tracker.coachProgressCue(_runState.value.elapsedSeconds, elapsedSeconds,
                                steps.sumOf { it.durationSeconds.toLong() })?.let { speakAndVibrate(coachPhrase(if (it == CoachPhrases.halfway) CoachEvent.HALFWAY else CoachEvent.FINAL), vibrate = false) }
                        }
                        if (isGpsRequested && coachPreferences.getBoolean("gps", true)) {
                            if (_runState.value.hasGpsSignal) {
                                coachGpsSeen = true
                                coachGpsLostAt = null
                                if (coachGpsWarned && !isTtsSpeaking) {
                                    speakAndVibrate(coachPhrase(CoachEvent.GPS_RECOVERED), vibrate = false, priority = CoachPriority.HEALTH)
                                    coachGpsWarned = false
                                }
                            } else if (coachGpsSeen) {
                                if (coachGpsLostAt == null) coachGpsLostAt = elapsedSeconds
                                if (!coachGpsWarned && elapsedSeconds - (coachGpsLostAt ?: elapsedSeconds) >= 10 && !isTtsSpeaking) {
                                    speakAndVibrate(coachPhrase(CoachEvent.GPS_WEAK), vibrate = false, priority = CoachPriority.HEALTH)
                                    coachGpsWarned = true
                                }
                            }
                        }
                        if (isFreeRun && coachPreferences.getBoolean("pace", false) && _runState.value.hasGpsSignal) {
                            coachPaceSamples.addLast(elapsedSeconds to totalDistanceMeters)
                            while (coachPaceSamples.size > 1 && elapsedSeconds - coachPaceSamples.first.first > 30) coachPaceSamples.removeFirst()
                            val first = coachPaceSamples.first
                            val delta = totalDistanceMeters - first.second
                            val seconds = elapsedSeconds - first.first
                            if (totalDistanceMeters >= 200 && seconds >= 20 && delta > 1) {
                                val paceWindow = seconds * 1000.0 / delta
                                val target = coachPreferences.getInt("targetPace", 340).coerceIn(180, 900)
                                if (kotlin.math.abs(paceWindow - target) <= 10) {
                                    coachPaceWarning = false
                                    coachPaceOutsideSince = null
                                }
                                if (kotlin.math.abs(paceWindow - target) > 15 && coachPaceOutsideSince == null) coachPaceOutsideSince = elapsedSeconds
                                if (!coachPaceWarning && elapsedSeconds - (coachPaceOutsideSince ?: elapsedSeconds) >= 20 && kotlin.math.abs(paceWindow - target) > 15 && elapsedSeconds - lastCoachPaceWarning >= 45 && !isTtsSpeaking) {
                                    speakAndVibrate(coachPhrase(if (paceWindow < target) CoachEvent.SLOWER else CoachEvent.FASTER), vibrate = false, priority = CoachPriority.HEALTH)
                                    coachPaceWarning = true
                                    lastCoachPaceWarning = elapsedSeconds
                                }
                            }
                        } else { coachPaceSamples.clear(); coachPaceOutsideSince = null }
                        if (coachPreferences.getBoolean("cheer", false) && elapsedSeconds - lastCoachCheer >= coachPreferences.getInt("cheerInterval", 240).coerceIn(240, 720) && !isTtsSpeaking) {
                            speakAndVibrate(coachPhrase(CoachEvent.ENCOURAGEMENT), vibrate = false, priority = CoachPriority.MOTIVATION)
                            lastCoachCheer = elapsedSeconds
                        }
                    }
                    if (!competitionStart && useCoach) {
                        val fuelIndex = elapsedSeconds / 2400L
                        if (fuelIndex > lastCoachFuelIndex) {
                            lastCoachFuelIndex = fuelIndex
                            if (coachPreferences.getBoolean("fuel", false)) speakAndVibrate(coachPhrase(CoachEvent.FUEL), false, priority = CoachPriority.HEALTH)
                        }
                        val heart = HeartRateSensor.state.value
                        val maximum = getSharedPreferences("health_settings", MODE_PRIVATE).getInt("maxHeartRate", 190).coerceIn(100, 240)
                        if (coachPreferences.getBoolean("heartRate", false) && heart.bpm != null &&
                            SystemClock.elapsedRealtime() - heart.measuredAt in 0..15000 && heart.bpm > maximum * .9 &&
                            elapsedSeconds - lastCoachHeartAlert >= 120) {
                            lastCoachHeartAlert = elapsedSeconds
                            speakAndVibrate(coachPhrase(CoachEvent.HEART_HIGH), false, priority = CoachPriority.HEALTH)
                        }
                    }
                    val announcement = announcements.update(totalDistanceMeters, elapsedSeconds,
                        com.elite.sch.app.tracker.RunAnnouncementTracker.Settings(useCoach, announceDistance, interval, competitionStart))
                    when (announcement) {
                        is com.elite.sch.app.tracker.RunAnnouncementTracker.Cue.Time ->
                            speakAndVibrate(CoachPhrases.time(announcement.minutes, formatDistanceForTts(totalDistanceMeters)), vibrate = false)
                        is com.elite.sch.app.tracker.RunAnnouncementTracker.Cue.Distance -> {
                            val milestoneDistanceMeters = announcement.meters

                            val minutes = (elapsedSeconds / 60).toInt()
                            val seconds = (elapsedSeconds % 60).toInt()
                            val paceMin = (pace?.div(60) ?: 0.0).toInt()
                            val paceSec = (pace?.rem(60) ?: 0.0).toInt()

                            val distanceText = formatMilestoneDistance(milestoneDistanceMeters)
                            val reading = HeartRateSensor.state.value
                            val heartText = if (useCoach && coachPreferences.getBoolean("heartRate", true) && reading.bpm != null && SystemClock.elapsedRealtime() - reading.measuredAt < 15000) CoachPhrases.heartRate(reading.bpm) else ""
                            val message = if (!useCoach && isFreeRun && milestoneDistanceMeters % 1000 == 0) {
                                if (milestoneDistanceMeters == 1000) getString(R.string.voice_km_milestone_singular, minutes, seconds, paceMin, paceSec)
                                else getString(R.string.voice_km_milestone_plural, milestoneDistanceMeters / 1000, minutes, seconds, paceMin, paceSec)
                            } else CoachPhrases.distance(this@RunTrackingService, distanceText, minutes, seconds, paceMin, paceSec) + heartText
                            speakAndVibrate(message, vibrate = true)
                        }
                        null -> Unit
                    }

                    // Transições e avisos sonoros
                    if (!isFreeRun) {
                        if (schedule.currentStepIndex != lastStepIndexAnnounced) {
                            continuousRunTracker.setRunning(competitionStart || schedule.currentStep?.type == StepType.RUN, SystemClock.elapsedRealtime())
                            lastStepIndexAnnounced = schedule.currentStepIndex
                            hasAnnouncedTenSecondsForStep = false
                            val cueText = when (schedule.currentStep?.type) {
                                StepType.RUN -> getString(R.string.voice_step_run)
                                else -> getString(R.string.voice_step_walk)
                            }
                            val isRun = schedule.currentStep?.type == StepType.RUN
                            if (!useCoach || coachPreferences.getBoolean("steps", true) || competitionStart) speakAndVibrate(cueText, vibrate = true, isRun = isRun, priority = CoachPriority.STEP)
                        } else if (schedule.pendingVoiceCue == VoiceCue.TenSecondsRemaining && !hasAnnouncedTenSecondsForStep) {
                            hasAnnouncedTenSecondsForStep = true
                            if (!useCoach || coachPreferences.getBoolean("steps", true) || competitionStart) speakAndVibrate(getString(R.string.voice_ten_seconds_remaining), vibrate = false, priority = CoachPriority.STEP)
                        }

                        if (schedule.isFinished && !_runState.value.isFinished) {
                            speakAndVibrate(getString(R.string.voice_workout_completed), vibrate = true, isRun = false, priority = CoachPriority.STEP)
                        }
                    }

                    _runState.value = _runState.value.copy(
                        elapsedSeconds = elapsedSeconds,
                        currentStepIndex = schedule.currentStepIndex,
                        currentStep = schedule.currentStep,
                        timeRemainingInStep = schedule.timeRemainingInStep,
                        nextStep = schedule.nextStep,
                        isFinished = if (isFreeRun) false else schedule.isFinished,
                        totalDistanceMeters = totalDistanceMeters,
                        averagePaceSeconds = pace,
                        averagePaceFormatted = paceFormatted
                    )

                    updateNotification(
                        status = schedule.currentStep?.instruction ?: "Corrida",
                        elapsedSeconds = elapsedSeconds
                    )

                    // Competição: reavalia ranking/500 m com a MINHA distância local (último snapshot dos jogadores)
                    if (competitionStart && lastCompetitionPlayers.isNotEmpty()) {
                        processCompetitionRanking(lastCompetitionPlayers)
                    }

                    // Grava estado ativo a cada 5 segundos
                    com.elite.sch.app.data.competition.CompetitionSync.tick(applicationContext, _runState.value)
                    if (elapsedSeconds % 5 == 0L) {
                        saveActiveRunToDb()
                    }
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun startLocationUpdates() {
        stopLocationUpdates()
        gpsSignal.reset()
        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 2500L)
            .setMinUpdateIntervalMillis(2000L)
            .setMaxUpdateDelayMillis(0L)
            .build()

        locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                if (isPaused) return
                // Processa TODAS as localizações do lote, em ordem cronológica
                val fixes = result.locations.map { loc ->
                    RawFix(
                        latitude = loc.latitude,
                        longitude = loc.longitude,
                        accuracy = loc.accuracy,
                        timeMillis = loc.time,
                        elapsedRealtimeMillis = loc.elapsedRealtimeNanos / 1_000_000L,
                        isMock = androidx.core.location.LocationCompat.isMock(loc),
                        altitude = gpsAltitudeOf(loc)
                    )
                }
                if (fixes.isEmpty()) return
                val receivedAt = SystemClock.elapsedRealtime()
                fixes.forEach { gpsSignal.record(it, receivedAt) }
                val results = gpsSession.processBatch(fixes)
                continuousRunTracker.setRunning(_runState.value.isRunning && _runState.value.startCountdown == null && !isPaused &&
                    (currentModality == "livre" || competitionStart || _runState.value.currentStep?.type == StepType.RUN), receivedAt)
                fixes.sortedBy { it.elapsedRealtimeMillis }.zip(results).forEach { (fix, processed) ->
                    if (processed.accepted) continuousRunTracker.acceptedFix(fix.elapsedRealtimeMillis, processed.distanceAddedMeters)
                }
                if (isCompetitionRace) {
                    fixes.sortedBy { it.elapsedRealtimeMillis }.zip(results).forEach { (fix, processed) ->
                        competitionInactivity.record(fix.elapsedRealtimeMillis, processed.accepted,
                            processed.accepted || processed.reason == com.elite.sch.app.tracker.RejectReason.DISPLACEMENT)
                    }
                }
                var lastMapPoint: MapPoint? = null
                results.forEach { r ->
                    r.point?.let { geoPoint ->
                        savePointToDb(geoPoint)
                        val mapPoint = MapPoint(
                            latitude = geoPoint.latitude,
                            longitude = geoPoint.longitude,
                            accuracy = geoPoint.accuracy,
                            timestampMillis = geoPoint.timestampMillis,
                            altitude = geoPoint.altitude
                        )
                        elevationTracker.add(geoPoint.altitude)
                        lastMapPoint = mapPoint
                        routePoints.add(mapPoint)
                    }
                }
                totalDistanceMeters = gpsSession.totalDistanceMeters
                val last = result.lastLocation
                
                
                _runState.value = _runState.value.copy(
                    hasGpsSignal = gpsSignal.hasSignal(receivedAt),
                    gpsAccuracy = last?.accuracy ?: _runState.value.gpsAccuracy,
                    totalDistanceMeters = totalDistanceMeters,
                    gpsDiagnostics = gpsSession.diagnostics(),
                    continuousRunMeters = continuousRunTracker.maximumMeters,
                    currentMapPoint = lastMapPoint ?: _runState.value.currentMapPoint,
                    altitudeMeters = elevationTracker.currentAltitudeMeters,
                    elevationGainMeters = elevationTracker.gainMeters,
                    routePoints = routePoints.toList()
                )
            }
        }

        try {
            fusedLocationClient.requestLocationUpdates(
                locationRequest,
                locationCallback!!,
                Looper.getMainLooper()
            ).addOnFailureListener { error ->
                Log.w("RunTrackingService", "Falha ao iniciar atualizações de localização", error)
                gpsSignal.reset()
                _runState.value = _runState.value.copy(hasGpsSignal = false)
            }
        } catch (_: SecurityException) {
            _runState.value = _runState.value.copy(hasGpsSignal = false)
        }
    }

    /**
     * Altitude do GPS do aparelho. Devolve null quando o aparelho não informa altitude ou quando a precisão
     * vertical reportada (Android 8+) é pior que [MAX_VERTICAL_ACCURACY_METERS] — melhor sem dado que com dado ruim.
     */
    private fun gpsAltitudeOf(loc: android.location.Location): Double? {
        if (!loc.hasAltitude()) return null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            loc.hasVerticalAccuracy() && (!loc.verticalAccuracyMeters.isFinite() ||
                loc.verticalAccuracyMeters < 0f || loc.verticalAccuracyMeters > MAX_VERTICAL_ACCURACY_METERS)
        ) return null
        return loc.altitude.takeIf { ElevationTracker.isValid(it) }
    }

    private fun stopLocationUpdates() {
        locationCallback?.let {
            fusedLocationClient.removeLocationUpdates(it)
        }
        locationCallback = null
    }

    private fun savePointToDb(point: GeoPoint) {
        // Grava todo ponto válido, usando o timestamp da própria localização
        serviceScope.launch(Dispatchers.IO) {
            val db = DatabaseProvider.getDatabase(currentModality, applicationContext)
            db.routePointDao().insertPoint(
                RoutePointEntity(
                    workoutId = workoutId,
                    latitude = point.latitude,
                    longitude = point.longitude,
                    accuracy = point.accuracy,
                    timestampMillis = point.timestampMillis,
                    altitude = point.altitude
                )
            )
        }
    }

    private fun saveActiveRunToDb() {
        // Capture one session before switching dispatchers; never mix a new run with an old checkpoint.
        val modality = currentModality
        val entity = ActiveRunEntity(
            workoutId = workoutId,
            startTimeMillis = System.currentTimeMillis() - _runState.value.elapsedSeconds * 1000L,
            sessionStartMillis = _runState.value.sessionStartMillis.takeIf { it > 0 },
            elapsedRealtimeBase = startRealtime,
            pausedElapsedMillis = totalPausedMillis,
            isPaused = isPaused,
            totalDistanceMeters = totalDistanceMeters,
            continuousRunMeters = continuousRunTracker.maximumMeters,
            lastUpdatedMillis = System.currentTimeMillis(),
            modality = modality,
            competitionTargetMeters = competitionTargetMeters
        )
        serviceScope.launch(Dispatchers.IO) {
            val db = DatabaseProvider.getDatabase(modality, applicationContext)
            db.activeRunDao().saveActiveRun(entity)
        }
    }

    private fun setupUtteranceProgressListener() {
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) { serviceScope.launch { if (id == activeUtteranceId) { isTtsSpeaking = true; _runState.value = _runState.value.copy(coachSpeaking = _runState.value.coachEnabled && !competitionStart) } } }
            override fun onDone(id: String?) = serviceScope.launch { finishSpeech(id) }.let { Unit }
            override fun onStop(id: String?, interrupted: Boolean) = serviceScope.launch { finishSpeech(id) }.let { Unit }
            @Deprecated("Deprecated in Java")
            override fun onError(id: String?) = serviceScope.launch { finishSpeech(id) }.let { Unit }
            override fun onError(id: String?, errorCode: Int) = serviceScope.launch { finishSpeech(id) }.let { Unit }
        })
    }

    @Volatile private var isTtsSpeaking = false
    @Volatile private var activeUtteranceId: String? = null
    private fun finishSpeech(id: String?) {
        if (id != activeUtteranceId) return
        activeUtteranceId = null
        isTtsSpeaking = false
        _announcementSpeaking.value = false
        coachSpeechTimeout?.cancel()
        _runState.value = _runState.value.copy(coachSpeaking = false)
        releaseAudioFocus()
        drainCoachSpeech()
    }

    private fun releaseAudioFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            currentAudioFocusRequest?.let { req ->
                audioManager?.abandonAudioFocusRequest(req)
            }
            currentAudioFocusRequest = null
        } else {
            @Suppress("DEPRECATION")
            audioManager?.abandonAudioFocus(null)
        }
    }

    private fun speakAndVibrate(text: String, vibrate: Boolean, isRun: Boolean = false, priority: CoachPriority = CoachPriority.DISTANCE): Boolean {
        var spoken = false
        if (_runState.value.voiceEnabled) {
            if (isPaused || System.currentTimeMillis() < _runState.value.coachMutedUntilMillis) return false
            spoken = coachQueue.offer(CoachSpeech(text, priority))
            drainCoachSpeech()
        }
        if (vibrate && _runState.value.vibrationEnabled) {
            vibrateDevice(isRun)
        }
        return spoken
    }

    private fun clearCoachSpeech() {
        coachQueue.clear()
        coachSpeechTimeout?.cancel()
        activeUtteranceId = null
        isTtsSpeaking = false
        _announcementSpeaking.value = false
        tts?.stop()
        commandPlayer?.release()
        commandPlayer = null
        _runState.value = _runState.value.copy(coachSpeaking = false)
        releaseAudioFocus()
    }

    private fun drainCoachSpeech() {
        if (isTtsSpeaking || commandPlayer != null) return
        if (!_runState.value.voiceEnabled || isPaused || System.currentTimeMillis() < _runState.value.coachMutedUntilMillis) {
            coachQueue.clear(); return
        }
        val next = coachQueue.peek() ?: return
        val recordedCue = if (!_runState.value.coachEnabled || competitionStart || !isTtsInitialized) voiceCommandResource(next.text) else null
        if (recordedCue != null) {
            coachQueue.next()
            playVoiceCommand(recordedCue, "RUN_AUDIO_${System.nanoTime()}")
        } else if (isTtsInitialized) {
            coachQueue.next()
            if (!requestAudioFocusAndSpeak(next.text)) return
            val id = activeUtteranceId
            coachSpeechTimeout?.cancel()
            coachSpeechTimeout = serviceScope.launch { delay(30_000); if (activeUtteranceId == id) { tts?.stop(); finishSpeech(id) } }
        }
    }

    private fun voiceCommandResource(text: String): Int? = when (text) {
        getString(R.string.voice_free_run_start) -> R.raw.voice_corrida_livre
        getString(R.string.voice_online_race_start) -> R.raw.voice_prova_online
        getString(R.string.voice_race_finish) -> R.raw.fim_prova
        getString(R.string.voice_you_are_first) -> R.raw.primeiro_colocado
        getString(R.string.voice_step_run) -> R.raw.voice_agora_corra
        getString(R.string.voice_step_walk) -> R.raw.voice_agora_ande
        getString(R.string.voice_start_run) -> R.raw.voice_agora_corra      // Início treino estruturado: "Agora, corra"
        getString(R.string.voice_start_walk) -> R.raw.voice_agora_ande      // Início treino estruturado: "Agora, ande"
        getString(R.string.voice_ten_seconds_remaining) -> R.raw.voice_dez_segundos
        getString(R.string.voice_workout_completed) -> R.raw.voice_treino_concluido
        else -> null
    }

        /** Formata distância para TTS: < 1000m = "850 metros", >= 1000m = "2 quilômetros e 300 metros" */
        private fun formatDistanceForTts(meters: Double): String {
            val m = meters.roundToInt()
            if (m < 1000) return "$m metros"
            val km = m / 1000
            val remaining = m % 1000
            return if (remaining == 0) {
                "$km quilômetro${if (km > 1) "s" else ""}"
            } else {
                "$km quilômetro${if (km > 1) "s" else ""} e $remaining metros"
            }
        }

        /** Número ordinal masculino em português (sem o símbolo º, para o TTS ler direito). */
        private fun ordinalPtBr(n: Int): String = when (n) {
            1 -> "primeiro"
            2 -> "segundo"
            3 -> "terceiro"
            4 -> "quarto"
            5 -> "quinto"
            6 -> "sexto"
            7 -> "sétimo"
            8 -> "oitavo"
            9 -> "nono"
            10 -> "décimo"
            11 -> "décimo primeiro"
            12 -> "décimo segundo"
            13 -> "décimo terceiro"
            14 -> "décimo quarto"
            15 -> "décimo quinto"
            16 -> "décimo sexto"
            17 -> "décimo sétimo"
            18 -> "décimo oitavo"
            19 -> "décimo nono"
            20 -> "vigésimo"
            else -> "${n}º"
        }

        /** Distância (m) que EU já percorri na prova, medida localmente (não depende da latência do Firestore). */
        private fun myLocalRaceMeters(): Int =
            com.elite.sch.app.data.competition.CompetitionSync.raceState(_runState.value)
                .totalDistanceMeters.coerceAtLeast(0.0).roundToInt()

        private fun finishTimeMillis(p: OnlineMissionResult): Long =
            p.finishedAt?.toDate()?.time ?: Long.MAX_VALUE

        /** Inicia listener de jogadores para TTS de ranking em competição */
        private fun startCompetitionPlayersListener(missionId: String, targetMeters: Int, baselineOnly: Boolean = false) {
            competitionMissionId = missionId
            if (targetMeters > 0) competitionTargetMeters = targetMeters
            lastAnnounced500mIndex = 0
            lastAnnouncedFinisherRank = 0
            myFinishedAnnounced = false
            myFinalRank = 0
            lastCompetitionPlayers = emptyList()
            // Ao restaurar uma corrida em andamento, o 1º snapshot só serve de linha de base (não repete avisos antigos).
            baselineNextSnapshot = baselineOnly

            playersListenerJob?.cancel()
            playersListenerJob = serviceScope.launch {
                val repo = OnlineCompetitionRepository()
                repo.observeMissionPlayers(missionId)
                    .catch { error ->
                        Log.e("RunTrackingService", "Erro ao observar jogadores: ${error.message}")
                    }
                    .collect { players ->
                        if (!isActive || !competitionStart) return@collect
                        processCompetitionRanking(players)
                    }
            }
        }

        /**
         * Processa ranking: finalizações alheias (cascata), marcos de 500 m e minha chegada.
         * Chamado a cada snapshot do Firestore E a cada segundo pelo ticker (com o último snapshot),
         * para que o marco de 500 m use a MINHA distância local, sem esperar o Firestore.
         */
        private fun processCompetitionRanking(players: List<OnlineMissionResult>) {
            lastCompetitionPlayers = players
            val myUid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid ?: return
            val me = players.firstOrNull { it.uid == myUid } ?: return
            if (myFinishedAnnounced) return

            // 3. Minha chegada (tem prioridade sobre qualquer outro aviso)
            if (me.finishedAt != null) {
                announceMyArrival()
                return
            }
            if (!_runState.value.voiceEnabled || !isTtsInitialized || commandPlayer?.isPlaying == true) return

            // Quem já terminou (sem mim), em ordem de chegada => posição = índice + 1
            val finishers = players
                .filter { it.finishedAt != null && it.withdrawnAt == null && it.uid != myUid }
                .sortedWith(compareBy<OnlineMissionResult>({ finishTimeMillis(it) }, { it.uid }))

            val myMeters = maxOf(myLocalRaceMeters(), (me.progressKm * 1000).roundToInt())
            fun metersOf(p: OnlineMissionResult): Int =
                if (p.uid == myUid) myMeters else (p.progressKm * 1000).roundToInt()

            // Quem ainda corre, do mais à frente ao mais atrás
            val active = players
                .filter { it.startedAt != null && it.finishedAt == null && it.withdrawnAt == null }
                .sortedWith(compareByDescending<OnlineMissionResult> { metersOf(it) }.thenBy { it.uid })
            val myPos = active.indexOfFirst { it.uid == myUid }
            if (myPos < 0) return
            // Colocação GERAL: quem já chegou + minha posição entre os que ainda correm
            val myRank = finishers.size + myPos + 1
            val leader = active.first()

            if (baselineNextSnapshot) {
                baselineNextSnapshot = false
                lastAnnouncedFinisherRank = finishers.size
                lastAnnounced500mIndex = myMeters / 500
                return
            }

            // 2. Finalização de outro corredor: "O Xº finalizou… você em Zº"
            if (finishers.size > lastAnnouncedFinisherRank) {
                val finishedText = "O ${ordinalPtBr(finishers.size)} colocado finalizou a prova."
                val message = when {
                    active.size <= 1 ->
                        "$finishedText Resta apenas você. Chegue ao final!"
                    active.size == 2 -> {
                        val other = active.first { it.uid != myUid }
                        val otherRank = finishers.size + active.indexOf(other) + 1
                        val gap = metersOf(other) - myMeters
                        val where = if (gap >= 0) "à sua frente" else "atrás de você"
                        "$finishedText Restam apenas você e o ${ordinalPtBr(otherRank)} colocado, " +
                            "a ${formatDistanceForTts(kotlin.math.abs(gap).toDouble())} $where."
                    }
                    else -> {
                        // "Próximo a chegar" = primeiro entre quem ainda corre (colocação finishers+1)
                        if (myPos == 0) {
                            "$finishedText Você é o próximo a chegar, em ${ordinalPtBr(myRank)} lugar."
                        } else {
                            val gap = (metersOf(leader) - myMeters).coerceAtLeast(0)
                            "$finishedText O próximo a chegar é o ${ordinalPtBr(finishers.size + 1)} colocado, " +
                                "a ${formatDistanceForTts(gap.toDouble())} de você. Você está em ${ordinalPtBr(myRank)} lugar."
                        }
                    }
                }
                if (speakAndVibrate(message, vibrate = true)) lastAnnouncedFinisherRank = finishers.size
                return
            }

            if (isTtsSpeaking) return

            // 1. Marcos de 500 m: ranking + distância do líder atual (não anuncia no ponto de chegada)
            val current500mIndex = myMeters / 500
            if (current500mIndex > lastAnnounced500mIndex) {
                val target = competitionTargetMeters
                if (target <= 0 || current500mIndex * 500 < target) {
                    val message = com.elite.sch.app.tracker.RaceCommentary.milestone(
                        myUid, myMeters, target, players, com.elite.sch.app.data.competition.ServerTimeSync.nowSync())
                    if (message != null && speakAndVibrate(message, vibrate = true)) lastAnnounced500mIndex = current500mIndex
                } else lastAnnounced500mIndex = current500mIndex
            }
        }

        /**
         * Minha chegada: 1º lugar => SÓ primeiro_colocado.wav; 2º em diante => SÓ fim_prova.wav.
         * Idempotente (pode ser chamada pelo listener e pelo stopRun).
         */
        private fun announceMyArrival() {
            if (myFinishedAnnounced) return
            myFinishedAnnounced = true
            val myUid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
            val me = lastCompetitionPlayers.firstOrNull { it.uid == myUid }
            val others = lastCompetitionPlayers.filter {
                it.uid != myUid && it.finishedAt != null && it.withdrawnAt == null
            }
            myFinalRank = if (me?.finishedAt != null) {
                val myTime = finishTimeMillis(me)
                others.count { finishTimeMillis(it) < myTime || (finishTimeMillis(it) == myTime && it.uid < me.uid) } + 1
            } else {
                others.size + 1
            }
            if (myFinalRank == 1) {
                speakAndVibrate(getString(R.string.voice_you_are_first), vibrate = true)
            } else {
                speakAndVibrate(getString(R.string.voice_race_finish), vibrate = true)
            }
            playersListenerJob?.cancel()
        }

        /** Para o listener de competição */
        private fun stopCompetitionPlayersListener() {
            playersListenerJob?.cancel()
            playersListenerJob = null
            competitionMissionId = null
            competitionTargetMeters = 0
        }

    private fun playVoiceCommand(audioResource: Int, utteranceId: String) {
        activeUtteranceId = utteranceId
        isTtsSpeaking = true
        _announcementSpeaking.value = true
        _runState.value = _runState.value.copy(coachSpeaking = _runState.value.coachEnabled && !competitionStart)
        releaseAudioFocus()

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
        val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(audioAttributes)
            .build()
        currentAudioFocusRequest = focusRequest
        audioManager?.requestAudioFocus(focusRequest)

        val player = MediaPlayer.create(this, audioResource) ?: run {
            releaseAudioFocus()
            finishSpeech(utteranceId)
            finishPendingStop()
            return
        }
        commandPlayer = player
        player.setAudioAttributes(audioAttributes)
        player.setOnCompletionListener { finishedPlayer ->
            if (commandPlayer === finishedPlayer) commandPlayer = null
            finishedPlayer.release()
            finishSpeech(utteranceId)
            finishPendingStop()
        }
        player.setOnErrorListener { failedPlayer, _, _ ->
            if (commandPlayer === failedPlayer) commandPlayer = null
            failedPlayer.release()
            finishSpeech(utteranceId)
            finishPendingStop()
            true
        }
        try {
            player.start()
        } catch (_: IllegalStateException) {
            if (commandPlayer === player) commandPlayer = null
            player.release()
            finishSpeech(utteranceId)
            finishPendingStop()
        }
    }

    private fun requestAudioFocusAndSpeak(text: String): Boolean {
        tts?.let { configureEliteCoachVoice(it, Locale.forLanguageTag("pt-BR")) }
        val speed = if (!competitionStart && _runState.value.coachEnabled) getSharedPreferences("coach_settings", MODE_PRIVATE).getInt("speechRate", 1).coerceIn(0, 2) else 1
        tts?.setSpeechRate(listOf(0.85f, 1f, 1.2f)[speed])
        var accepted = false
        val utteranceId = "RUN_TTS_${System.nanoTime()}"
        activeUtteranceId = utteranceId
        // Mark that a new utterance is being queued - this prevents the previous utterance's
        // onStop/onDone from releasing audio focus prematurely.
        isTtsSpeaking = true
        _announcementSpeaking.value = true
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()

            val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(audioAttributes)
                .build()

            currentAudioFocusRequest = focusRequest
            if (audioManager?.requestAudioFocus(focusRequest) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
                accepted = tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId) == TextToSpeech.SUCCESS
            }
        } else {
            @Suppress("DEPRECATION")
            audioManager?.requestAudioFocus(
                null,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
            )
            @Suppress("DEPRECATION")
            val params = HashMap<String, String>()
            params[TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID] = utteranceId
            @Suppress("DEPRECATION")
            accepted = tts?.speak(text, TextToSpeech.QUEUE_FLUSH, params) == TextToSpeech.SUCCESS
        }
        if (!accepted) finishSpeech(utteranceId)
        return accepted
    }

    private fun vibrateDevice(isRun: Boolean) {
        try {
            if (vibrator?.hasVibrator() != true) return
            vibrator?.cancel()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (isRun) {
                    // Vibração dupla e energética para correr
                    val pattern = longArrayOf(0, 150, 80, 150)
                    val amplitudes = intArrayOf(0, VibrationEffect.DEFAULT_AMPLITUDE, 0, VibrationEffect.DEFAULT_AMPLITUDE)
                    vibrator?.vibrate(VibrationEffect.createWaveform(pattern, amplitudes, -1))
                } else {
                    // Vibração simples para caminhar/avisos
                    vibrator?.vibrate(VibrationEffect.createOneShot(250, VibrationEffect.DEFAULT_AMPLITUDE))
                }
            } else {
                @Suppress("DEPRECATION")
                if (isRun) {
                    val pattern = longArrayOf(0, 150, 80, 150)
                    vibrator?.vibrate(pattern, -1)
                } else {
                    vibrator?.vibrate(250)
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Corrida em Andamento",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Acompanhamento da corrida ativa no Elite"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(status: String, elapsedSeconds: Long, isPaused: Boolean): Notification {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            (competitionMissionId ?: com.elite.sch.app.data.competition.CompetitionSync.activeMission())?.let {
                putExtra(com.elite.sch.app.data.competition.LargadaAlarmScheduler.EXTRA_MISSION_ID, it)
            }
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Ação de pausar/retomar
        val toggleIntent = Intent(this, RunTrackingService::class.java).apply {
            action = ACTION_TOGGLE_PAUSE_RESUME
        }
        val togglePendingIntent = PendingIntent.getService(
            this, 0, toggleIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val minutes = elapsedSeconds / 60
        val seconds = elapsedSeconds % 60
        val timeFormatted = "%02d:%02d".format(minutes, seconds)
        val distKm = "%.2f km".format(totalDistanceMeters / 1000.0)

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.notification_title_format, timeFormatted, distKm))
            .setContentText(status)
            .setSmallIcon(R.drawable.ic_app_logo)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)

        // Botão único: Pausar ou Retomar conforme estado
        val actionLabel = if (isPaused) getString(R.string.notification_action_resume) else getString(R.string.notification_action_pause)
        if (!competitionStart && competitionMissionId == null) builder.addAction(NotificationCompat.Action.Builder(
            android.R.drawable.ic_media_pause,
            actionLabel,
            togglePendingIntent
        ).build())

        return builder.build()
    }

    private fun updateNotification(status: String, elapsedSeconds: Long) {
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, buildNotification(status, elapsedSeconds, isPaused))
    }

    private fun formatMilestoneDistance(meters: Int): String {
        return when {
            meters < 1000 -> getString(R.string.milestone_format_meters, meters)
            meters == 1000 -> getString(R.string.milestone_format_km_singular)
            meters % 1000 == 0 -> getString(R.string.milestone_format_km_plural, meters / 1000)
            else -> {
                val km = meters / 1000
                val remaining = meters % 1000
                if (remaining == 500) {
                    getString(R.string.milestone_format_km_and_half, km, if (km > 1) "s" else "")
                } else {
                    getString(R.string.milestone_format_meters, meters)
                }
            }
        }
    }

    override fun onDestroy() {
        clearCoachSpeech()
        HeartRateSensor.disconnect(applicationContext, forget = false)
        armedRoomJob?.cancel()
        tickerJob?.cancel()
        countdownJob?.cancel()
        stopInactivityMonitor()
        serviceScope.coroutineContext[kotlinx.coroutines.Job]?.cancel()
        stopLocationUpdates()
        releaseAudioFocus()
        commandPlayer?.release()
        commandPlayer = null
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
