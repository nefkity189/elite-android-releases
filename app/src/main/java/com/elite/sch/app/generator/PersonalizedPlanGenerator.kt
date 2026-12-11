package com.elite.sch.app.generator

import com.elite.sch.app.model.StepType
import com.elite.sch.app.model.WorkoutStep
import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.ceil
import kotlin.math.roundToInt

data class TrainingInterview(
    val continuousMinutes: Int = 0,
    val weeklyKm: Int = 0,
    val longestMinutes: Int = 15,
    val sessionMinutes: Int = 40,
    val focus: TrainingFocus = TrainingFocus.FINISH,
    val returningFromInjury: Boolean = false,
    val symptomsOrRestriction: Boolean = false,
    val hillyTerrain: Boolean = false,
    val weeks: Int = 12,
    val longDay: DayOfWeek = DayOfWeek.FRIDAY,
    val raceDate: LocalDate? = null,
    val trailTerrain: Boolean = false,
    val referencePaceSeconds: Int? = null,
    val healthScreeningCompleted: Boolean = false
)

enum class TrainingFocus { FINISH, CONSISTENCY, SPEED }

/** Local rules, not a medical prescription. Coefficients and sources: HANDOFF/treino-personalizado.md. */
object PersonalizedPlanGenerator {
    // shortcut: titles identify this generator; persist a generator ID before adding workout renaming.
    const val TITLE_PREFIX = "Personalizado: "

    fun weekRange(modality: String, continuousMinutes: Int, weeklyKm: Int, returningFromInjury: Boolean): IntRange =
        if (modality in com.elite.sch.app.data.local.DatabaseProvider.longModalities) {
            when(modality) { "plano_21k" -> 12..52; "plano_42k" -> 16..52; else -> 20..52 }
        } else if (modality == "plano_10k") {
            (if (continuousMinutes < 20 || weeklyKm < 8 || returningFromInjury) 12 else 9)..52
        } else 8..16

    internal fun easeWorkout(workout: com.elite.sch.app.data.local.entities.WorkoutEntity, reductionPercent: Int = 10): com.elite.sch.app.data.local.entities.WorkoutEntity {
        require(reductionPercent in 10..25)
        val factor = (100 - reductionPercent) / 100.0
        val steps = com.elite.sch.app.data.local.WorkoutStepConverter.fromJson(workout.passosJson).map { step ->
            if (step.type == StepType.RUN) step.copy(durationSeconds = (step.durationSeconds * factor).roundToInt().coerceAtLeast(1),
                distanceMeters = if (step.isDistanceBased) (step.distanceMeters!! * factor).roundToInt().coerceAtLeast(1) else step.distanceMeters,
                instruction = "Corra leve, sem acelerar. Se sentir desconforto, pare.") else step
        }
        return workout.copy(passosJson = com.elite.sch.app.data.local.WorkoutStepConverter.toJson(steps),
            duracaoMinutos = ceil(steps.sumOf { it.durationSeconds } / 60.0).toInt(),
            duracaoCorridaMinutos = steps.filter { it.type == StepType.RUN }.sumOf { it.durationSeconds } / 60,
            resumoEtapa = "Retomada leve. Carga de corrida reduzida; aquecimento, caminhada e desaceleração preservados.")
    }

    fun generate(input: TrainingInterview, modality: String, start: LocalDate, days: List<DayOfWeek>): GeneratedPlan {
        if (modality in com.elite.sch.app.data.local.DatabaseProvider.longModalities) return LongDistancePlanGenerator.generate(input,modality,start,days)
        require(modality in listOf("plano_2_5k", "plano_5k", "plano_10k")) { "Escolha uma distância de treino." }
        require(!input.symptomsOrRestriction) { "Com dor atual, sintomas ou restrição médica, procure avaliação antes de iniciar um plano. Não vamos gerar treinos nessas condições." }
        require(input.continuousMinutes in 0..90 && input.weeklyKm in 0..100 && input.longestMinutes in 10..120)
        require(input.sessionMinutes in 20..90)
        val weeks = weekRange(modality, input.continuousMinutes, input.weeklyKm, input.returningFromInjury)
        require(input.weeks in weeks) { "Para este perfil, escolha de ${weeks.first} a ${weeks.last} semanas." }
        require(days.distinct().size == days.size && days.size in 2..3) { "Escolha dois ou três dias de treino." }
        require(days.none { it.plus(1) in days }) { "Mantenha um dia de descanso entre as corridas, inclusive entre domingo e segunda." }
        require(input.longDay in days) { "O dia do treino longo deve estar entre os dias escolhidos." }
        val targetKm = when (modality) { "plano_2_5k" -> 2.5; "plano_10k" -> 10.0; else -> 5.0 }
        val beginner = input.continuousMinutes < 20 || input.weeklyKm < 8
        val cautious = input.returningFromInjury
        val baseMinutes = if (beginner) minOf(20.0, input.longestMinutes.toDouble()) else
            minOf(input.weeklyKm * 7.0 / days.size, input.longestMinutes.toDouble())
        val initial = (baseMinutes * if (cautious) 0.8 else 1.0).coerceAtLeast(10.0)
        val baseGrowth = if (cautious) 1.035 else if (input.focus == TrainingFocus.CONSISTENCY) 1.04 else 1.06
        val buildWeeks = (input.weeks - 1 - input.weeks / 4).coerceAtLeast(1)
        val targetMinutes = maxOf(initial, minOf(targetKm * 7, (input.sessionMinutes - 10).toDouble()))
        val growth = if (input.weeks > 16) minOf(baseGrowth, Math.pow(targetMinutes / initial, 1.0 / buildWeeks)) else baseGrowth
        val workouts = mutableListOf<GeneratedWorkout>()
        var first = start
        while (first.dayOfWeek !in days) first = first.plusDays(1)
        for (week in 1..input.weeks) {
            val recovery = week % 4 == 0 && week != input.weeks
            val taper = week == input.weeks
            val build = minOf(maxOf(initial, targetKm * 7), initial * Math.pow(growth, (week - 1 - week / 4).toDouble()))
            val dates = (0L..6L).map { first.plusWeeks((week - 1).toLong()).plusDays(it) }.filter { it.dayOfWeek in days }
            dates.forEachIndexed { index, date ->
                val long = date.dayOfWeek == input.longDay
                val quality = !beginner && !cautious && input.focus == TrainingFocus.SPEED && week >= 3 && !recovery && !taper && date == dates.first { it.dayOfWeek != input.longDay }
                val multiplier = if (long) 1.0 else 0.8
                val minutes = (build * multiplier * if (recovery) 0.8 else if (taper) 0.75 else 1.0)
                    .roundToInt().coerceIn(10, input.sessionMinutes - 10)
                val effort = if (input.hillyTerrain) "Nas subidas, reduza o ritmo e mantenha o esforço confortável." else "Ritmo confortável: consiga conversar em frases completas."
                val steps = mutableListOf(WorkoutStep(StepType.WARMUP, 300, "Caminhe e aqueça por cinco minutos."))
                if (beginner) {
                    val run = (30 + input.continuousMinutes * 20 + (week - 1) * if (cautious) 10 else 20).coerceAtMost(600)
                    var remaining = minutes * 60
                    while (remaining > 0) {
                        val seconds = minOf(run, remaining)
                        steps += WorkoutStep(StepType.RUN, seconds, "Agora, corra leve. $effort")
                        remaining -= seconds
                        if (remaining > 0) {
                            val walk = minOf(60, remaining)
                            steps += WorkoutStep(StepType.WALK, walk, "Caminhe e recupere o fôlego.")
                            remaining -= walk
                        }
                    }
                } else if (quality) {
                    val reps = minOf(6, minutes / 4)
                    steps += WorkoutStep(StepType.RUN, (minutes - reps * 2) * 60, "Corra leve. $effort")
                    repeat(reps) {
                        steps += WorkoutStep(StepType.RUN, 60, "Acelere de forma controlada, sem sprint. Em subida, controle pelo esforço.")
                        steps += WorkoutStep(StepType.RUN, 60, "Um pouco mais devagar. Recupere em trote leve.")
                    }
                } else steps += WorkoutStep(StepType.RUN, minutes * 60, "Agora, corra leve. $effort")
                steps += WorkoutStep(StepType.COOLDOWN, 300, "Caminhe por cinco minutos para desacelerar.")
                val kind = when { recovery -> "Recuperação"; taper -> "Consolidação"; quality -> "Variações de ritmo"; long -> "Resistência"; else -> "Corrida leve" }
                val guidance = if (beginner) "Corrida e caminhada progressivas" else "Base atual: ${input.weeklyKm} km por semana"
                workouts += GeneratedWorkout(week, index + 1, ((week - 1) * 8 / (input.weeks - 1) + 1), date,
                    TITLE_PREFIX + kind, "$guidance. ${minutes + 10} min. $effort" + if (cautious) " Retorno conservador, sem intensidade." else "",
                    steps, ceil(steps.sumOf { it.durationSeconds } / 60.0).toInt(), steps.filter { it.type == StepType.RUN }.sumOf { it.durationSeconds } / 60)
            }
        }
        // Longer goals require longer easy sessions; never force a distance beyond the athlete's current load.
        val preparation = workouts.maxOf { it.duracaoCorridaMinutos } < targetKm * 7
        val explanation = "Plano de ${input.weeks} semanas para ${targetKm.toString().replace('.', ',')} km. " +
            (if (preparation) "Ciclo de preparação: a distância final ainda pode exigir outro ciclo. " else "Avance pelo esforço, sem obrigação de bater tempo. ") +
            "Limite de ${input.sessionMinutes} min por sessão; ${days.size} dias com descanso."
        return GeneratedPlan(first, workouts.last().data, input.weeks, days.size, 1,
            workouts.mapIndexed { i, workout -> if (i == 0) workout.copy(resumoEtapa = explanation + " " + workout.resumoEtapa) else workout }, modality)
    }
}
