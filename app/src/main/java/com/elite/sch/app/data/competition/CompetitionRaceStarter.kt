package com.elite.sch.app.data.competition

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.elite.sch.app.service.RunTrackingService
import com.elite.sch.app.ui.competition.DemoMission
import com.elite.sch.app.ui.competition.DEMO_LATE_JOIN_WINDOW_MS
import com.elite.sch.app.ui.competition.readyRunners
import com.elite.sch.app.ui.competition.racingRunners
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout

/** One start path for the visible screen and the armed foreground service. */
object CompetitionRaceStarter {
    private val mutex = Mutex()
    suspend fun start(context: Context, mission: DemoMission) = mutex.withLock {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: error("Entre na conta para correr.")
        val now = ServerTimeSync.now()
        val start = mission.startsAt?.toDate()?.time ?: error("Missão sem horário.")
        CompetitionSync.reconcileSession()
        val existing = CompetitionSync.activeMission()
        check(existing == null || existing == mission.id) { "Finalize ou abandone a outra prova primeiro." }
        check(existing == null || CompetitionSync.belongsTo(uid)) { "Esta prova pertence a outra conta." }
        check(now >= start) { "Aguarde a largada." }
        if (existing == mission.id) {
            if (!RunTrackingService.runState.value.isRunning) {
                ContextCompat.startForegroundService(context, Intent(context, RunTrackingService::class.java))
                withTimeout(10_000L) { RunTrackingService.runState.first { it.isRunning } }
            }
            check(RunTrackingService.runState.value.workoutId == CompetitionSync.activeWorkoutId()) { "O treino ativo não corresponde à prova." }
        } else {
            check(now-start <= DEMO_LATE_JOIN_WINDOW_MS) { "Janela de entrada encerrada (5 min)." }
            check(mission.readyRunners(now) >= 2 || mission.racingRunners() >= 1) { "Aguarde dois corredores presentes." }
            check(ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED) { "Autorize a localização precisa." }
            val location = context.getSystemService(Context.LOCATION_SERVICE) as android.location.LocationManager
            check(androidx.core.location.LocationManagerCompat.isLocationEnabled(location)) { "Ative a localização do celular." }
            check(!RunTrackingService.runState.value.isRunning) { "Encerre o treino atual antes da prova." }
            OnlineCompetitionRepository().claimStart(mission, CompetitionSync.deviceSessionId())
            val workoutId = System.currentTimeMillis()
            ContextCompat.startForegroundService(context, Intent(context, RunTrackingService::class.java).apply {
                action = RunTrackingService.ACTION_START
                putExtra(RunTrackingService.EXTRA_WORKOUT_ID, workoutId)
                putExtra(RunTrackingService.EXTRA_WORKOUT_TITLE, "Missão ${mission.distance.label}")
                putExtra(RunTrackingService.EXTRA_MODALITY, "livre")
                putExtra("COMPETITION_START", true)
                putExtra("COMPETITION_MISSION_ID", mission.id)
                putExtra("COMPETITION_TARGET_METERS", mission.distance.meters)
                putExtra(RunTrackingService.EXTRA_USE_GPS, true)
            })
            withTimeout(10_000L) { RunTrackingService.runState.first { it.workoutId == workoutId && it.isRunning && it.startCountdown == null } }
        }
        check(FirebaseAuth.getInstance().currentUser?.uid == uid) { "A conta mudou." }
        CompetitionSync.start(mission)
        RoomPresenceCoordinator.onRoomLeft(context)
    }
}
