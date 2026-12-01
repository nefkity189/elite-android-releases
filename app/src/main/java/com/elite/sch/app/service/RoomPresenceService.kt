package com.elite.sch.app.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.content.ContextCompat
import com.elite.sch.app.data.competition.LargadaNotifications
import com.elite.sch.app.data.competition.OnlineCompetitionRepository
import com.elite.sch.app.data.competition.PRESENCE_AFTER_START_MS
import com.elite.sch.app.data.competition.PRESENCE_HEARTBEAT_MS
import com.elite.sch.app.data.competition.RoomPresenceCoordinator
import com.elite.sch.app.data.competition.RoomPresencePrefs
import com.elite.sch.app.data.competition.expired
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Mantém a presença (readyAt) gravada a cada 15 s com o app em segundo plano, tela apagada ou celular no bolso.
 * Roda de 10 min antes até 5 min depois da largada, ou até sair da sala / largar.
 */
class RoomPresenceService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var job: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val room = RoomPresencePrefs.load(this)
        val notification = LargadaNotifications.presenceNotification(this, room)
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(LargadaNotifications.ID_PRESENCE, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(LargadaNotifications.ID_PRESENCE, notification)
        }
        running = true
        if (room == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (job?.isActive != true) {
            acquireWakeLock()
            job = scope.launch { heartbeatLoop() }
        }
        return START_NOT_STICKY
    }

    private suspend fun heartbeatLoop() {
        val repository = OnlineCompetitionRepository()
        var deniedInARow = 0
        while (scope.isActive) {
            // Relê a cada volta: a sala pode ter sido trocada ou encerrada pelo app.
            val room = RoomPresencePrefs.load(this) ?: break
            val uid = FirebaseAuth.getInstance().currentUser?.uid
            if (uid != null && uid != room.uid) {
                RoomPresenceCoordinator.onRoomLeft(applicationContext)
                break
            }
            if (room.expired(com.elite.sch.app.data.competition.ServerTimeSync.nowSync(), System.currentTimeMillis())) {
                RoomPresenceCoordinator.onRoomLeft(applicationContext)
                break
            }
            try {
                repository.updateRoomPresence(room.missionId)
                deniedInARow = 0
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                Log.w(TAG, "Não foi possível gravar a presença", e)
                val code = (e as? FirebaseFirestoreException)?.code
                if (code == FirebaseFirestoreException.Code.NOT_FOUND) {
                    // A inscrição não existe mais (saiu por outro aparelho).
                    RoomPresenceCoordinator.onRoomLeft(applicationContext)
                    break
                }
                if (code == FirebaseFirestoreException.Code.PERMISSION_DENIED && ++deniedInARow >= 3) {
                    RoomPresenceCoordinator.onRoomLeft(applicationContext)
                    break
                }
            }
            delay(PRESENCE_HEARTBEAT_MS)
        }
        stopSelf()
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
        wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "elite:room_presence").apply {
            setReferenceCounted(false)
            acquire(20 * 60_000L)
        }
    }

    override fun onDestroy() {
        running = false
        runCatching { if (wakeLock?.isHeld == true) wakeLock?.release() }
        wakeLock = null
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "RoomPresenceService"

        /** Enquanto o serviço roda, a tela da sala não grava presença por conta própria. */
        @Volatile
        var running: Boolean = false
            private set

        fun start(context: Context) {
            try {
                ContextCompat.startForegroundService(context.applicationContext, Intent(context.applicationContext, RoomPresenceService::class.java))
            } catch (e: Exception) {
                // Ex.: ForegroundServiceStartNotAllowedException quando o app está em segundo plano. A presença volta ao abrir o app.
                Log.w(TAG, "Android recusou iniciar o serviço de presença", e)
            }
        }

        fun stop(context: Context) {
            context.applicationContext.stopService(Intent(context.applicationContext, RoomPresenceService::class.java))
        }
    }
}
