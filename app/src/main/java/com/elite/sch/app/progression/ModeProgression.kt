package com.elite.sch.app.progression

import com.elite.sch.app.data.local.entities.WorkoutLogEntity
import com.elite.sch.app.tracker.GpsSession

/** Continuous distance is evidence, not an estimate derived from the total distance. */
data class ProgressRun(val log: WorkoutLogEntity, val continuousDistanceMeters: Double? = null)

data class ProgressRequirement(val label: String, val current: Double, val target: Double, val unverifiedRuns: Int = 0) {
    val met: Boolean get() = current >= target
    val fraction: Float get() = (current / target).coerceIn(0.0, 1.0).toFloat()
}

data class ModeProgress(val unlocked: Boolean, val retained: Boolean, val requirements: List<ProgressRequirement>)

/** Product progression from the handoff; not a medical or anti-fraud assessment. */
object ModeProgression {
    val gatedModes = setOf("plano_10k", "plano_21k", "plano_42k", "plano_50k")
    private const val WEEK = 7L * 24 * 60 * 60 * 1000

    fun evaluate(runs: List<ProgressRun>, now: Long, retainedModes: Set<String> = emptySet(),
        existingModes: Set<String> = emptySet(), completedFiveKPlan: Boolean = false): Map<String, ModeProgress> {
        require(now >= 0)
        val valid = runs.filter { run ->
            val log = run.log
            val start = log.sessionStartMillis
            val end = log.sessionEndMillis
            start != null && end != null && start > 0 && end > start && end <= now &&
                log.duracaoSegundos > 0 && log.distanciaMetros.isFinite() && log.distanciaMetros > 0 &&
                log.gpsAceitas >= 2 && log.gpsRecebidas >= log.gpsAceitas &&
                log.duracaoSegundos.toDouble() <= (end - start) / 1000.0 + 1 &&
                log.distanciaMetros / log.duracaoSegundos <= GpsSession.MAX_SPEED_METERS_PER_SECOND
        }.groupBy { it.log.sessionStartMillis }.values.map { copies ->
            // A restored/cross-modality copy is the same session, never another qualifying run.
            val distance = copies.minOf { it.log.distanciaMetros }
            val continuous = if (copies.any { it.continuousDistanceMeters == null }) null
                else copies.mapNotNull { it.continuousDistanceMeters }.minOrNull()
            copies.first().copy(log = copies.first().log.copy(distanciaMetros = distance,
                sessionEndMillis = copies.minOf { it.log.sessionEndMillis!! }),
                continuousDistanceMeters = continuous?.takeIf { it.isFinite() && it >= 0 && it <= distance })
        }
        fun recent(weeks: Int) = valid.filter { it.log.sessionEndMillis!! >= now - weeks * WEEK }
        fun continuous(weeks: Int, meters: Double, label: String): ProgressRequirement {
            val window = recent(weeks)
            return ProgressRequirement(label, if (window.any { (it.continuousDistanceMeters ?: 0.0) >= meters * 0.98 }) 1.0 else 0.0,
                1.0, window.count { it.continuousDistanceMeters == null })
        }
        val eightWeeks = recent(8)
        val requirements = linkedMapOf(
            "plano_10k" to listOf(
                ProgressRequirement("Corridas ao vivo nas últimas 8 semanas", eightWeeks.size.toDouble(), 6.0),
                ProgressRequirement("Quilômetros nas últimas 8 semanas", eightWeeks.sumOf { it.log.distanciaMetros } / 1000, 20.0),
                continuous(8, 5000.0, "Corrida contínua de 5 km nas últimas 8 semanas")),
            "plano_21k" to listOf(continuous(12, 10000.0, "Corrida contínua de 10 km nas últimas 12 semanas")),
            "plano_42k" to listOf(continuous(16, 21000.0, "Corrida contínua de 21 km nas últimas 16 semanas")),
            "plano_50k" to listOf(continuous(24, 42000.0, "Corrida contínua de 42 km nas últimas 24 semanas")))
        return requirements.mapValues { (mode, checks) ->
            val retained = mode in retainedModes || mode in existingModes
            ModeProgress(retained || (mode == "plano_10k" && completedFiveKPlan) || checks.all { it.met }, retained, checks)
        }
    }
}
