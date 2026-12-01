package com.elite.sch.app.tracker

import android.content.Context
import com.elite.sch.app.R

internal object CoachPhrases {
    const val slower = "Um pouco mais devagar."
    const val faster = "Um pouco mais rápido."
    const val gpsRecovered = "Sinal de GPS recuperado."
    const val gpsWeak = "Sinal de GPS fraco. Aguardando recuperação."
    const val encouragement = "Continue assim. Você está indo bem."
    const val halfway = "Metade do treino concluída."
    const val finalStretch = "Reta final do treino. Falta pouco."

    const val silence = "Nenhum aviso ligado. O Coach fica em silêncio."
    fun heartRate(bpm: Int) = " Frequência cardíaca: $bpm batimentos por minuto."

    fun time(minutes: Long, distance: String) = "$minutes minutos de treino. $distance percorridos."

    fun distance(context: Context, distance: String, minutes: Int, seconds: Int, paceMinutes: Int, paceSeconds: Int) =
        context.getString(R.string.milestone_announcement, distance, minutes, seconds, paceMinutes, paceSeconds)

    fun sample(context: Context, distance: Boolean, interval: Int, steps: Boolean, pace: Boolean, gps: Boolean, cheer: Boolean, progress: Boolean, legacy: Boolean = false): String =
        listOfNotNull(
            if (distance && legacy) distance(context, if (interval == 500) "500 metros" else if (interval == 2000) "2 quilômetros" else "1 quilômetro", 5, 40, 5, 40)
            else if (distance) if (interval == 0) time(5L, "800 metros") else distance(context, if (interval == 500) "500 metros" else "1 quilômetro", 5, 40, 5, 40) else null,
            if (distance && !legacy) heartRate(142).trim() else null,
            if (pace) slower else null,
            if (steps) context.getString(R.string.voice_step_run) else null,
            if (progress) halfway else null,
            if (gps) gpsRecovered else null,
            if (cheer) encouragement else null
        ).joinToString(" ") { if (it.endsWith(".")) it else "$it." }.ifBlank { silence }
}
