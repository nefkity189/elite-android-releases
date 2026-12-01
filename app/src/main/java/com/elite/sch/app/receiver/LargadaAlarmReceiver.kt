package com.elite.sch.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.elite.sch.app.data.competition.LargadaAlarmScheduler
import com.elite.sch.app.data.competition.LargadaBeeper
import com.elite.sch.app.data.competition.LargadaNotifications
import com.elite.sch.app.data.competition.RoomPresenceCoordinator
import com.elite.sch.app.data.competition.RoomPresencePrefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Dispara 1 minuto antes da largada (3 bips + vibração) e tenta subir o serviço de presença. */
class LargadaAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        when (intent.action) {
            LargadaAlarmScheduler.ACTION_PRESENCE -> {
                runCatching { RoomPresenceCoordinator.ensureService(app) }
            }
            LargadaAlarmScheduler.ACTION_LARGADA -> {
                val missionId = intent.getStringExtra(LargadaAlarmScheduler.EXTRA_MISSION_ID)
                val pending = goAsync()
                CoroutineScope(Dispatchers.Default).launch {
                    try {
                        handleLargada(app, missionId)
                    } catch (e: Exception) {
                        Log.w("LargadaAlarm", "Falha no alarme de largada", e)
                    } finally {
                        pending.finish()
                    }
                }
            }
        }
    }

    private suspend fun handleLargada(context: Context, missionId: String?) {
        val room = RoomPresencePrefs.load(context) ?: return
        if (missionId == null || room.missionId != missionId) return
        // Se o aparelho atrasou o alarme até a largada, não adianta mais avisar.
        val wallNow = System.currentTimeMillis()
        val serverNow = com.elite.sch.app.data.competition.ServerTimeSync.nowSync()
        if (if (room.startsAtServerMs > 0 && serverNow > 0) serverNow >= room.startsAtServerMs else wallNow >= room.startWallMs) return
        try {
            androidx.core.content.ContextCompat.startForegroundService(context,
                Intent(context, com.elite.sch.app.service.RunTrackingService::class.java).apply {
                    action = com.elite.sch.app.service.RunTrackingService.ACTION_ARM_COMPETITION
                })
        } catch (error: RuntimeException) { Log.w("LargadaAlarm", "Não foi possível reativar a sala", error) }
        if (!RoomPresencePrefs.markAlarmPlayed(context, room.missionId)) return
        // Garante a presença nos últimos 60 s (um alarme tem isenção para iniciar serviço em primeiro plano).
        runCatching { RoomPresenceCoordinator.ensureService(context) }
        LargadaNotifications.notifyAlarm(context, room.copy(alarmPlayed = true))
        LargadaBeeper.play(context)
    }
}
