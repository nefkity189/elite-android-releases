package com.elite.sch.app.generator

import com.elite.sch.app.model.StepType
import com.elite.sch.app.model.WorkoutStep
import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.roundToInt

/** Conservative preparation cycles; never a promise of race readiness. */
object LongDistancePlanGenerator {
    fun daysRange(mode: String) = if(mode == "plano_21k") 3..4 else 4..5
    fun generate(input: TrainingInterview, mode: String, start: LocalDate, days: List<DayOfWeek>): GeneratedPlan {
        require(mode in com.elite.sch.app.data.local.DatabaseProvider.longModalities)
        require(input.healthScreeningCompleted) { "Responda à etapa de saúde antes de gerar um plano longo. A entrevista não substitui avaliação profissional." }
        require(!input.symptomsOrRestriction) { "Com dor, sintomas ou restrição, procure avaliação antes de gerar o plano." }
        require(input.weeklyKm in 10..200 && input.continuousMinutes in 20..300 && input.longestMinutes in 30..300) { "Os modos longos exigem uma base atual de corrida. Revise sua experiência." }
        require(input.sessionMinutes in 40..300)
        require(days.distinct().size == days.size && days.size in daysRange(mode))
        require(input.longDay in days)
        require(input.longDay.plus(1) !in days) { "Reserve descanso no dia seguinte ao longão." }
        require(input.weeks in PersonalizedPlanGenerator.weekRange(mode,input.continuousMinutes,input.weeklyKm,input.returningFromInjury))
        var first = start
        while(first.dayOfWeek !in days) first = first.plusDays(1)
        input.raceDate?.let { require(!it.isBefore(first.plusWeeks(input.weeks.toLong()).minusDays(7))) { "A prova está antes do fim da preparação. Amplie o prazo; não vamos comprimir a carga." } }
        val pace = input.referencePaceSeconds?.coerceIn(240,900)
        // Without a measured pace, time and conversational effort are the targets.
        val estimate = (pace ?: 420) / 60.0
        val targetLong = when(mode) { "plano_21k" -> minOf(120.0,18*estimate); "plano_42k" -> minOf(180.0,30*estimate); else -> 210.0 }
        val initialLong = minOf(input.longestMinutes.toDouble(),input.sessionMinutes-10.0,targetLong) * if(input.returningFromInjury) 0.8 else 1.0
        val initialWeekly = minOf(input.weeklyKm * estimate,initialLong * (1+(days.size-1)*0.55)) * if(input.returningFromInjury) 0.8 else 1.0
        var previousWeekly = initialWeekly
        val workouts=mutableListOf<GeneratedWorkout>()
        for(week in 1..input.weeks) {
            val recovery=week%4==0
            val taperWeeks=if(mode=="plano_21k") 2 else 3
            val taper=week>input.weeks-taperWeeks
            val planned=initialWeekly * Math.pow(if(input.returningFromInjury) 1.035 else 1.06,(week-1).toDouble())
            val weekly=when { taper -> previousWeekly*0.8; recovery -> previousWeekly*0.8; else -> minOf(planned,previousWeekly*1.08) }
            previousWeekly=weekly
            val long=minOf(initialLong*Math.pow(1.06,(week-1).toDouble()),targetLong,input.sessionMinutes-10.0,weekly*0.4).coerceAtLeast(15.0)
            val easy=((weekly-long)/(days.size-1)).coerceAtLeast(10.0)
            val dates=(0L..6L).map { first.plusWeeks((week-1).toLong()).plusDays(it) }.filter { it.dayOfWeek in days }
            dates.forEachIndexed { i,date ->
                val isLong=date.dayOfWeek==input.longDay
                val minutes=(if(isLong) long else easy).roundToInt().coerceIn(10,input.sessionMinutes-10)
                val terrain=if(input.trailTerrain) "Na trilha, caminhe nas subidas e trechos técnicos; controle pelo esforço." else if(input.hillyTerrain) "Nas subidas, reduza o ritmo e mantenha o esforço." else "Consiga conversar em frases completas."
                val fuel=if(isLong && minutes>=75) " Planeje água e alimentação já experimentadas; não teste produtos novos no longão." else ""
                val steps=listOf(WorkoutStep(StepType.WARMUP,300,"Caminhe e aqueça."),WorkoutStep(StepType.RUN,minutes*60,"Corra leve. $terrain$fuel"),WorkoutStep(StepType.COOLDOWN,300,"Caminhe para desacelerar."))
                val kind=when { taper -> "Redução final"; recovery -> "Recuperação"; isLong -> "Longão leve"; else -> "Corrida leve" }
                workouts+=GeneratedWorkout(week,i+1,((week-1)*8/(input.weeks-1)+1),date,PersonalizedPlanGenerator.TITLE_PREFIX+kind,
                    "${minutes+10} min. $terrain$fuel Ciclo de preparação, sem garantia de atingir a distância.",steps,minutes+10,minutes)
            }
        }
        return GeneratedPlan(first,workouts.last().data,input.weeks,days.size,1,workouts,mode)
    }
}
