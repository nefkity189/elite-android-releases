package com.elite.sch.app.data.competition

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.elite.sch.app.R

/** Canais e notificações da sala: presença (discreta) e alarme de largada (alta importância). */
object LargadaNotifications {
    const val CHANNEL_PRESENCE = "presenca_sala"
    const val CHANNEL_ALARM = "largada_alarme"
    const val ID_PRESENCE = 7201
    const val ID_ALARM = 7202

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_PRESENCE, "Presença na sala", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Mantém sua presença na sala da missão antes da largada."
                setShowBadge(false)
            }
        )
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ALARM, "Alarme de largada", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Aviso 1 minuto antes da largada. Som e vibração são tocados pelo app."
                setSound(null, null)
                enableVibration(false)
            }
        )
    }

    fun presenceNotification(context: Context, room: ActiveRoom?): Notification {
        ensureChannels(context)
        val text = if (room != null) "Missão ${room.distanceLabel} às ${room.timeLabel}" else "Sala da missão"
        val builder = NotificationCompat.Builder(context, CHANNEL_PRESENCE)
            .setSmallIcon(R.drawable.ic_stat_elite)
            .setContentTitle("Presença ativa")
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        if (room != null) {
            builder.setContentIntent(
                LargadaAlarmScheduler.openRoomPendingIntent(context, room.missionId, ID_PRESENCE)
            )
        }
        return builder.build()
    }

    fun notifyAlarm(context: Context, room: ActiveRoom) {
        ensureChannels(context)
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val notification = NotificationCompat.Builder(context, CHANNEL_ALARM)
            .setSmallIcon(R.drawable.ic_stat_elite)
            .setContentTitle("Largada em 1 minuto")
            .setContentText("Missão ${room.distanceLabel} às ${room.timeLabel}. Prepare-se.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setTimeoutAfter(120_000L)
            .setContentIntent(LargadaAlarmScheduler.openRoomPendingIntent(context, room.missionId, ID_ALARM))
            .build()
        try {
            NotificationManagerCompat.from(context).notify(ID_ALARM, notification)
        } catch (_: SecurityException) {
        }
    }
}
