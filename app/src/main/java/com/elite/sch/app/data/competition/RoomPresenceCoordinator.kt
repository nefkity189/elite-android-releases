package com.elite.sch.app.data.competition

import android.content.Context
import android.content.Intent
import android.util.Log
import com.elite.sch.app.service.RoomPresenceService
import com.elite.sch.app.ui.competition.DemoMission
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Liga as peças: sala ativa nas prefs, alarme de 1 min antes e serviço de presença.
 * Tudo aqui é idempotente, pode ser chamado a cada visita à sala.
 */
object RoomPresenceCoordinator {
    private const val TAG = "RoomPresence"

    /** Pedido para abrir a sala (toque na notificação). A tela da competição consome e limpa. */
    val openRoomRequest = MutableStateFlow<String?>(null)

    fun handleIntent(intent: Intent?) {
        intent?.getStringExtra(LargadaAlarmScheduler.EXTRA_MISSION_ID)?.takeIf { it.isNotBlank() }?.let {
            openRoomRequest.value = it
        }
    }

    /** Chamar quando há prova de que o corredor está inscrito (entrou na sala ou a presença foi gravada). */
    fun onRoomEntered(context: Context, mission: DemoMission) {
        val app = context.applicationContext
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val startServerMs = mission.startsAt?.toDate()?.time ?: return
        if (mission.id.isBlank()) return
        val wallNow = System.currentTimeMillis()
        val startWall = LargadaAlarmScheduler.startWallMs(startServerMs, ServerTimeSync.nowSync(), wallNow)
        if (wallNow > startWall + PRESENCE_AFTER_START_MS) {
            onRoomLeft(app)
            return
        }
        RoomPresencePrefs.save(
            app,
            ActiveRoom(
                missionId = mission.id,
                uid = uid,
                startWallMs = startWall,
                distanceMeters = mission.distance.meters,
                distanceLabel = mission.distance.label,
                timeLabel = mission.time,
                startsAtServerMs = startServerMs
            )
        )
        val saved = RoomPresencePrefs.load(app) ?: return
        if (!com.elite.sch.app.service.RunTrackingService.runState.value.isRunning) {
            try {
                androidx.core.content.ContextCompat.startForegroundService(app,
                    Intent(app, com.elite.sch.app.service.RunTrackingService::class.java).apply {
                        action = com.elite.sch.app.service.RunTrackingService.ACTION_ARM_COMPETITION
                    })
            } catch (error: RuntimeException) { Log.e(TAG, "Autorize o GPS e abra a sala para preparar a largada", error) }
        }
        LargadaAlarmScheduler.schedule(app, saved)
        ensureService(app)
    }

    /** Sobe o serviço de presença se estamos entre T-10 min e T+5 min. Sempre chamado com o app em primeiro plano ou por alarme. */
    fun ensureService(context: Context) {
        val app = context.applicationContext
        val room = RoomPresencePrefs.load(app) ?: return
        val wallNow = System.currentTimeMillis()
        val serverNow = ServerTimeSync.nowSync()
        val untilStart = if (room.startsAtServerMs > 0 && serverNow > 0) room.startsAtServerMs-serverNow else room.startWallMs-wallNow
        if (untilStart in -PRESENCE_AFTER_START_MS..PRESENCE_SERVICE_LEAD_MS) {
            RoomPresenceService.start(app)
        }
    }

    /** Saiu da sala, largou, abandonou ou a sala expirou. */
    fun onRoomLeft(context: Context) {
        val app = context.applicationContext
        if (!com.elite.sch.app.service.RunTrackingService.runState.value.isRunning) {
            app.stopService(Intent(app, com.elite.sch.app.service.RunTrackingService::class.java))
        }
        RoomPresenceService.stop(app)
        LargadaAlarmScheduler.cancel(app)
        RoomPresencePrefs.clear(app)
    }

    /** App aberto, reinício do aparelho: reagenda a partir das prefs. */
    fun restore(context: Context) {
        val app = context.applicationContext
        try {
            val room = RoomPresencePrefs.load(app) ?: return
            val currentUid = FirebaseAuth.getInstance().currentUser?.uid
            if (currentUid != null && currentUid != room.uid) {
                onRoomLeft(app)
                return
            }
            if (room.expired(ServerTimeSync.nowSync(), System.currentTimeMillis())) {
                onRoomLeft(app)
                return
            }
            LargadaAlarmScheduler.schedule(app, room)
            ensureService(app)
        } catch (e: Exception) {
            Log.w(TAG, "Falha ao restaurar a sala", e)
        }
    }
}
