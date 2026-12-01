package com.elite.sch.app.data.competition

import android.content.Context

/**
 * Janela em que o carimbo de presença (`readyAt`) vale.
 * PRECISA ser igual à janela de `startClaim()` nas regras do Firestore (90 s).
 */
const val PRESENCE_WINDOW_MS = 90_000L

/** Intervalo entre gravações de presença. */
const val PRESENCE_HEARTBEAT_MS = 15_000L

/** O alarme de 3 bips toca 1 minuto antes da largada. */
const val ALARM_LEAD_MS = 60_000L

/** O serviço de presença roda a partir de 10 minutos antes da largada... */
const val PRESENCE_SERVICE_LEAD_MS = 10 * 60_000L

/** ...até 5 minutos depois (fim da janela de entrada tardia). */
const val PRESENCE_AFTER_START_MS = 5 * 60_000L

/** Sala em que o corredor está inscrito. [startWallMs] está no relógio do celular, calculado com o offset do servidor. */
data class ActiveRoom(
    val missionId: String,
    val uid: String,
    val startWallMs: Long,
    val distanceMeters: Int,
    val distanceLabel: String,
    val timeLabel: String,
    val alarmPlayed: Boolean = false,
    val startsAtServerMs: Long = 0L
)

fun ActiveRoom.expired(serverNowMs: Long, wallNowMs: Long): Boolean =
    if (startsAtServerMs > 0 && serverNowMs > 0) serverNowMs > startsAtServerMs + PRESENCE_AFTER_START_MS
    else wallNowMs > startWallMs + PRESENCE_AFTER_START_MS

/** Guarda a sala ativa para sobreviver à morte do processo, a reinício do aparelho e ao alarme sem o app aberto. */
object RoomPresencePrefs {
    private const val FILE = "room_presence"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    /** Se a sala já existia, preserva `alarmPlayed` para não rearmar o alarme a cada visita. */
    @Synchronized
    fun save(context: Context, room: ActiveRoom) {
        val previous = load(context)
        val played = if (previous?.missionId == room.missionId) previous.alarmPlayed else room.alarmPlayed
        prefs(context).edit()
            .putString("missionId", room.missionId)
            .putString("uid", room.uid)
            .putLong("startWallMs", room.startWallMs)
            .putInt("distanceMeters", room.distanceMeters)
            .putString("distanceLabel", room.distanceLabel)
            .putString("timeLabel", room.timeLabel)
            .putBoolean("alarmPlayed", played)
            .putLong("startsAtServerMs", room.startsAtServerMs)
            .commit()
    }

    @Synchronized
    fun load(context: Context): ActiveRoom? {
        val p = prefs(context)
        val missionId = p.getString("missionId", null) ?: return null
        val uid = p.getString("uid", null) ?: return null
        return ActiveRoom(
            missionId = missionId,
            uid = uid,
            startWallMs = p.getLong("startWallMs", 0L),
            distanceMeters = p.getInt("distanceMeters", 0),
            distanceLabel = p.getString("distanceLabel", "") ?: "",
            timeLabel = p.getString("timeLabel", "") ?: "",
            alarmPlayed = p.getBoolean("alarmPlayed", false),
            startsAtServerMs = p.getLong("startsAtServerMs", 0L)
        )
    }

    @Synchronized
    fun clear(context: Context) {
        prefs(context).edit().clear().commit()
    }

    /** Devolve true só na primeira vez, para o alarme tocar uma única vez por sala. */
    @Synchronized
    fun markAlarmPlayed(context: Context, missionId: String): Boolean {
        val room = load(context) ?: return false
        if (room.missionId != missionId || room.alarmPlayed) return false
        prefs(context).edit().putBoolean("alarmPlayed", true).commit()
        return true
    }
}
