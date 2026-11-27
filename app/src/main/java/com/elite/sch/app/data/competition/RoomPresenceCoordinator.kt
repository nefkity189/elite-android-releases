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
                timeLabel = mission.time
            )
        )
        val saved = RoomPresencePrefs.load(app) ?: return
        LargadaAlarmScheduler.schedule(app, saved)
        ensureService(app)
    }

    /** Sobe o serviço de presença se estamos entre T-10 min e T+5 min. Sempre chamado com o app em primeiro plano ou por alarme. */
    fun ensureService(context: Context) {
        val app = context.applicationContext
        val room = RoomPresencePrefs.load(app) ?: return
        val wallNow = System.currentTimeMillis()
        if (wallNow in (room.startWallMs - PRESENCE_SERVICE_LEAD_MS)..(room.startWallMs + PRESENCE_AFTER_START_MS)) {
            RoomPresenceService.start(app)
        }
    }

    /** Saiu da sala, largou, abandonou ou a sala expirou. */
    fun onRoomLeft(context: Context) {
        val app = context.applicationContext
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
            if (System.currentTimeMillis() > room.startWallMs + PRESENCE_AFTER_START_MS) {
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
