package com.elite.sch.app.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.elite.sch.app.MainActivity
import com.elite.sch.app.R
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal data class RaceVoiceStatus(val missionId: String? = null, val joining: Boolean = false,
    val joined: Boolean = false, val microphone: Boolean = false, val microphonesOn: Int = 0,
    val reconnecting: Boolean = false, val error: String? = null)

internal class RaceVoiceService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var channel: RaceVoiceChannel? = null

    companion object {
        const val JOIN = "com.elite.sch.app.voice.JOIN"
        const val MUTE = "com.elite.sch.app.voice.MUTE"
        const val LEAVE = "com.elite.sch.app.voice.LEAVE"
        const val MISSION = "mission"
        private val mutableStatus = MutableStateFlow(RaceVoiceStatus())
        val status = mutableStatus.asStateFlow()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            JOIN -> {
                val mission = intent.getStringExtra(MISSION)
                val uid = FirebaseAuth.getInstance().currentUser?.uid
                if (mission.isNullOrBlank() || uid == null) { stopSelf(); return START_NOT_STICKY }
                if (channel != null) return START_NOT_STICKY
                mutableStatus.value = RaceVoiceStatus(missionId = mission, joining = true)
                foreground()
                val voice = RaceVoiceChannel(applicationContext, mission, uid, { count ->
                    mutableStatus.value = mutableStatus.value.copy(microphonesOn = count)
                }, { reconnecting ->
                    mutableStatus.value = mutableStatus.value.copy(reconnecting = reconnecting)
                }) { error ->
                    mutableStatus.value = mutableStatus.value.copy(error = error)
                    stopSelf()
                }
                channel = voice
                scope.launch {
                    try {
                        voice.join()
                        if (channel === voice) { mutableStatus.value = mutableStatus.value.copy(joining = false, joined = true); foreground() }
                    } catch (e: Exception) {
                        if (channel === voice) {
                            channel = null; voice.close()
                            mutableStatus.value = RaceVoiceStatus(error = "Falha de conexão com o canal de voz. Verifique a internet e tente novamente.")
                            stopSelf()
                        }
                    }
                }
            }
            MUTE -> {
                val current = mutableStatus.value
                if (current.joined) {
                    channel?.microphone(!current.microphone)
                    mutableStatus.value = current.copy(microphone = !current.microphone, error = null)
                    foreground()
                }
            }
            LEAVE -> stopSelf()
            else -> stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun foreground() {
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) manager.createNotificationChannel(
            NotificationChannel("race_voice", "Voz na corrida", NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val leave = PendingIntent.getService(this, 1, Intent(this, RaceVoiceService::class.java).setAction(LEAVE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(this, "race_voice")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Canal de voz da corrida")
            .setContentText(if (mutableStatus.value.microphone) "Microfone ligado" else "Microfone desligado")
            .setContentIntent(open).setOngoing(true).addAction(0, "Sair", leave).build()
        if (Build.VERSION.SDK_INT >= 30) startForeground(3901, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        else startForeground(3901, notification)
    }

    override fun onDestroy() {
        channel?.close(); channel = null
        scope.cancel()
        mutableStatus.value = RaceVoiceStatus(error = mutableStatus.value.error)
        super.onDestroy()
    }
}
