package com.elite.sch.app.ui.share.week

import android.graphics.Bitmap
import com.elite.sch.app.ui.share.video.ShareVideoMap
import com.elite.sch.app.ui.share.video.ShareVideoRoute
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import kotlin.math.ceil

/** Kotlin puro (testável na JVM): semanas, corridas e linha do tempo do vídeo da semana. */

/** Uma corrida concluída, de qualquer modalidade (livre, 2,5K, 5K, 10K, meia, maratona, ultra). */
data class WeekRunRef(
    val modality: String,
    val logId: Long,
    val workoutId: Long,
    val finishedAtMillis: Long,
    val distanceMeters: Double,
    val seconds: Long,
    val paceSeconds: Double?,
) {
    /** Chave única entre bancos (cada modalidade tem o seu próprio banco, então logId sozinho colide). */
    val key: String get() = "$modality#$logId"
    fun date(zone: ZoneId = ZoneId.systemDefault()): LocalDate = Instant.ofEpochMilli(finishedAtMillis).atZone(zone).toLocalDate()
}

/** Semana de segunda a domingo. */
data class WeekSummary(val start: LocalDate, val runs: List<WeekRunRef>) {
    val end: LocalDate get() = start.plusDays(6)
    val km: Double get() = runs.sumOf { it.distanceMeters } / 1000.0
    /** Dias distintos com corrida. */
    fun activeDays(zone: ZoneId = ZoneId.systemDefault()): Int = runs.map { it.date(zone) }.distinct().size
}

object ShareWeekRules {
    /** Corridas menores que isso não contam (toque acidental, GPS parado). */
    const val MIN_RUN_METERS = 100.0
    /** Máximo de cartões no vídeo (um por corrida); acima disso entram as 7 mais longas. */
    const val MAX_CARDS = 7

    fun mondayOf(d: LocalDate): LocalDate = d.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    /**
     * Só semanas JÁ ENCERRADAS (o domingo ficou para trás) e com pelo menos uma corrida.
     * Na segunda-feira, a semana que acabou de fechar aparece; a semana em curso nunca aparece.
     * Mais recente primeiro.
     */
    fun completedWeeks(runs: List<WeekRunRef>, today: LocalDate, zone: ZoneId = ZoneId.systemDefault()): List<WeekSummary> =
        runs.filter { it.distanceMeters >= MIN_RUN_METERS }
            .groupBy { mondayOf(it.date(zone)) }
            .filter { (monday, _) -> monday.plusDays(6).isBefore(today) }
            .map { (monday, list) -> WeekSummary(monday, list.sortedBy { it.finishedAtMillis }) }
            .sortedByDescending { it.start }

    /** Corridas que viram cartão: as 7 mais longas, em ordem cronológica. */
    fun cardRuns(week: WeekSummary): List<WeekRunRef> =
        if (week.runs.size <= MAX_CARDS) week.runs
        else week.runs.sortedByDescending { it.distanceMeters }.take(MAX_CARDS).sortedBy { it.finishedAtMillis }

    private val MONTHS = arrayOf("JAN", "FEV", "MAR", "ABR", "MAI", "JUN", "JUL", "AGO", "SET", "OUT", "NOV", "DEZ")
    private val MONTHS_LOW = arrayOf("jan", "fev", "mar", "abr", "mai", "jun", "jul", "ago", "set", "out", "nov", "dez")
    private val WEEKDAYS = arrayOf("SEG", "TER", "QUA", "QUI", "SEX", "SÁB", "DOM")

    /** "7-13 DEZ" ou, se a semana cruza o mês, "30 NOV-6 DEZ". */
    fun rangeUpper(w: WeekSummary): String =
        if (w.start.month == w.end.month) "${w.start.dayOfMonth}-${w.end.dayOfMonth} ${MONTHS[w.end.monthValue - 1]}"
        else "${w.start.dayOfMonth} ${MONTHS[w.start.monthValue - 1]}-${w.end.dayOfMonth} ${MONTHS[w.end.monthValue - 1]}"

    /** "7 a 13 de dez" para a interface. */
    fun rangeUi(w: WeekSummary): String =
        if (w.start.month == w.end.month) "${w.start.dayOfMonth} a ${w.end.dayOfMonth} de ${MONTHS_LOW[w.end.monthValue - 1]}"
        else "${w.start.dayOfMonth} de ${MONTHS_LOW[w.start.monthValue - 1]} a ${w.end.dayOfMonth} de ${MONTHS_LOW[w.end.monthValue - 1]}"

    /** "TER 8" */
    fun dayLabel(d: LocalDate): String = "${WEEKDAYS[d.dayOfWeek.value - 1]} ${d.dayOfMonth}"

    fun fmtKm(km: Double): String = String.format(java.util.Locale("pt", "BR"), "%.1f", km)

    /** "1h05" ou "32min" */
    fun fmtDuration(seconds: Long): String {
        val h = seconds / 3600; val m = (seconds % 3600) / 60
        return if (h > 0) "${h}h${m.toString().padStart(2, '0')}" else "${m}min"
    }

    /** "11:08/km" */
    fun fmtPace(sec: Double?): String {
        if (sec == null || sec <= 0.0 || sec.isNaN()) return "--"
        val s = sec.toInt()
        return "${s / 60}:${(s % 60).toString().padStart(2, '0')}/km"
    }
}

/** Corrida pronta para desenhar. [photo] (escolhida pelo usuário) tem prioridade sobre [map]. */
class WeekRunData(
    val dayIndex: Int,            // 0 = segunda ... 6 = domingo
    val dayLabel: String,         // "TER 8"
    val km: Double,
    val timeText: String,         // "1h05"
    val paceText: String,         // "11:08/km"
    val route: ShareVideoRoute?,
    val photo: Bitmap?,           // já recortada para o cartão (cover)
    val map: ShareVideoMap?,      // satélite do cartão quando não há foto
)

class WeekData(
    val athleteName: String,
    val weekA: String,            // "SEMANA"
    val weekB: String,            // "7-13 DEZ"
    val dayNumbers: IntArray,     // 7 números de dia do mês
    val runs: List<WeekRunData>,
    val url: String,
) {
    /** Dias (0..6) com corrida, em ordem, e o km somado de cada um. */
    val chipDays: List<Int> = runs.map { it.dayIndex }.distinct().sorted()
    val chipKm: List<Double> = chipDays.map { d -> runs.filter { it.dayIndex == d }.sumOf { it.km } }
    val cumulative: List<Double> = chipKm.runningFold(0.0) { a, b -> a + b }.drop(1)
    val totalKm: Double get() = cumulative.lastOrNull() ?: 0.0
    val timeline = WeekTimeline(chipDays.size, runs.size)
    val label: String get() = "$weekA $weekB"
}

/** Tempos (segundos) medidos no vídeo de referência e escalados pelo número de dias e de corridas. */
class WeekTimeline(val nChips: Int, val nRuns: Int) {
    val cardDur = 1.95f
    fun chip(k: Int) = 1.15f + .75f * k
    val calEnd = 1.15f + .75f * (nChips - 1).coerceAtLeast(0) + .95f
    val cards0 = calEnd + .25f
    val out0 = cards0 + cardDur * nRuns
    val duration = out0 + 3.65f
    val fps = 30
    val frameCount: Int = ceil(duration * fps).toInt()
}
