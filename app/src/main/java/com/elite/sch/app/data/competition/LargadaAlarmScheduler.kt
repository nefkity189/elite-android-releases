package com.elite.sch.app.data.competition

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import com.elite.sch.app.MainActivity
import com.elite.sch.app.receiver.LargadaAlarmReceiver

/** Agenda o alarme de 1 minuto antes da largada e a tentativa de iniciar o serviço de presença. */
object LargadaAlarmScheduler {
    fun canSchedule(context: Context): Boolean {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return android.os.Build.VERSION.SDK_INT < 31 || manager.canScheduleExactAlarms()
    }

    fun triggerElapsedMs(startServerMs: Long, serverNowMs: Long, elapsedNowMs: Long, leadMs: Long): Long? =
        (startServerMs-serverNowMs-leadMs).takeIf { it > 0 }?.let { elapsedNowMs+it }
    const val ACTION_LARGADA = "com.elite.sch.app.action.LARGADA_ALARM"
    const val ACTION_PRESENCE = "com.elite.sch.app.action.PRESENCE_START"
    const val EXTRA_MISSION_ID = "ROOM_MISSION_ID"
    private const val REQ_LARGADA = 7101
    private const val REQ_PRESENCE = 7102
    private const val REQ_SHOW = 7103

    /** Instante da largada no relógio do celular, usando o offset medido contra o servidor. */
    fun startWallMs(startsAtServerMs: Long, serverNowMs: Long, wallNowMs: Long): Long {
        val serverNow = if (serverNowMs > 0L) serverNowMs else wallNowMs
        return wallNowMs + (startsAtServerMs - serverNow)
    }

    /** Quando disparar, ou null se esse momento já passou. */
    fun triggerWallMs(startWallMs: Long, wallNowMs: Long, leadMs: Long): Long? {
        val trigger = startWallMs - leadMs
        return if (trigger > wallNowMs) trigger else null
    }

    fun openRoomIntent(context: Context, missionId: String): Intent =
        Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_MISSION_ID, missionId)
        }

    fun openRoomPendingIntent(context: Context, missionId: String, requestCode: Int): PendingIntent =
        PendingIntent.getActivity(
            context, requestCode, openRoomIntent(context, missionId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun receiverIntent(context: Context, action: String, missionId: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, LargadaAlarmReceiver::class.java).apply {
            this.action = action
            putExtra(EXTRA_MISSION_ID, missionId)
        }
        return PendingIntent.getBroadcast(
            context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun schedule(context: Context, room: ActiveRoom) {
        val app = context.applicationContext
        val alarmManager = app.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val wallNow = System.currentTimeMillis()

        val serverNow = ServerTimeSync.nowSync()
        val startServer = if (room.startsAtServerMs > 0 && serverNow > 0) room.startsAtServerMs else room.startWallMs
        val clockNow = if (room.startsAtServerMs > 0 && serverNow > 0) serverNow else wallNow
        val elapsedNow = android.os.SystemClock.elapsedRealtime()
        val beep = triggerElapsedMs(startServer, clockNow, elapsedNow, ALARM_LEAD_MS)
        val beepIntent = receiverIntent(app, ACTION_LARGADA, room.missionId, REQ_LARGADA)
        if (beep != null && !room.alarmPlayed) {
            try {
                if (canSchedule(app)) alarmManager.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, beep, beepIntent)
                else alarmManager.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, beep, beepIntent)
            } catch (e: Exception) {
                Log.w("LargadaAlarm", "Não foi possível agendar o alarme de largada", e)
            }
        } else {
            alarmManager.cancel(beepIntent)
        }

        val presence = triggerElapsedMs(startServer, clockNow, elapsedNow, PRESENCE_SERVICE_LEAD_MS)
        val presenceIntent = receiverIntent(app, ACTION_PRESENCE, room.missionId, REQ_PRESENCE)
        if (presence != null) {
            try {
                // Tentativa extra, sem exigir permissão de alarme exato: o serviço também sobe ao abrir o app.
                alarmManager.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, presence, presenceIntent)
            } catch (e: Exception) {
                Log.w("LargadaAlarm", "Não foi possível agendar o início da presença", e)
            }
        } else {
            alarmManager.cancel(presenceIntent)
        }
    }

    fun cancel(context: Context) {
        val app = context.applicationContext
        val alarmManager = app.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(receiverIntent(app, ACTION_LARGADA, "", REQ_LARGADA))
        alarmManager.cancel(receiverIntent(app, ACTION_PRESENCE, "", REQ_PRESENCE))
    }
}
