package com.elite.sch.app.ui.screens.plan

import com.elite.sch.app.model.StepType
import com.elite.sch.app.model.WorkoutStep

/**
 * Tipos de exibição dos passos no modal "Detalhe do treino".
 * Implementa a regra de agrupamento do HANDOFF §5.
 */
sealed interface StepDisplay {
    val badge: String
}

/** Passo individual (aquecimento, desaquecimento, ou run/walk não agrupável) */
data class SingleStep(
    val step: WorkoutStep,
    val title: String,
    val subtitle: String?,
    override val badge: String
) : StepDisplay

/** Grupo de passos repetidos (ex.: "8 séries" = 8× run + 8× walk) */
data class StepGroup(
    val repetitions: Int,
    val runLine: String,
    val walkLine: String,
    override val badge: String
) : StepDisplay

/**
 * Agrupa passos do treino para exibição no modal.
 *
 * Regras (HANDOFF §5):
 * 1. WARMUP e COOLDOWN sempre individuais
 * 2. Sequências RUN, WALK, RUN, WALK... com instruction/duration/distance iguais
 *    → se ≥ 2 pares, vira UM StepGroup ("N séries")
 * 3. Caso contrário, passos individuais (SingleStep)
 */
fun groupSteps(steps: List<WorkoutStep>): List<StepDisplay> {
    if (steps.isEmpty()) return emptyList()

    val result = mutableListOf<StepDisplay>()
    var i = 0

    while (i < steps.size) {
        val step = steps[i]

        // WARMUP e COOLDOWN sempre individuais
        if (step.type == StepType.WARMUP || step.type == StepType.COOLDOWN) {
            result.add(createSingleStep(step))
            i++
            continue
        }

        // Tentar encontrar sequência RUN/WALK repetida
        if (step.type == StepType.RUN && i + 1 < steps.size) {
            val nextStep = steps[i + 1]
            if (nextStep.type == StepType.WALK) {
                // Verificar se forma padrão repetitivo
                val group = findRunWalkGroup(steps, i)
                if (group.repetitions >= 2) {
                    result.add(createStepGroup(group))
                    i += group.repetitions * 2
                    continue
                }
            }
        }

        // Passo individual (RUN ou WALK solto, ou não forma grupo)
        result.add(createSingleStep(step))
        i++
    }

    return result
}

/** Tenta encontrar grupo máximo de pares RUN/WALK idênticos a partir do índice */
private fun findRunWalkGroup(steps: List<WorkoutStep>, startIndex: Int): RunWalkGroup {
    val firstRun = steps[startIndex]
    val firstWalk = steps[startIndex + 1]

    var repetitions = 1
    var idx = startIndex + 2

    while (idx + 1 < steps.size) {
        val run = steps[idx]
        val walk = steps[idx + 1]

        if (run.type == StepType.RUN &&
            walk.type == StepType.WALK &&
            run.instruction == firstRun.instruction &&
            run.durationSeconds == firstRun.durationSeconds &&
            run.distanceMeters == firstRun.distanceMeters &&
            walk.instruction == firstWalk.instruction &&
            walk.durationSeconds == firstWalk.durationSeconds &&
            walk.distanceMeters == firstWalk.distanceMeters) {
            repetitions++
            idx += 2
        } else {
            break
        }
    }

    return RunWalkGroup(
        repetitions = repetitions,
        runInstruction = firstRun.instruction,
        walkInstruction = firstWalk.instruction,
        runDuration = firstRun.durationSeconds,
        walkDuration = firstWalk.durationSeconds
    )
}

private data class RunWalkGroup(
    val repetitions: Int,
    val runInstruction: String,
    val walkInstruction: String,
    val runDuration: Int,
    val walkDuration: Int
)

private fun createStepGroup(group: RunWalkGroup): StepGroup {
    val totalSeconds = group.repetitions * (group.runDuration + group.walkDuration)
    val badge = formatDuration(totalSeconds)

    return StepGroup(
        repetitions = group.repetitions,
        runLine = group.runInstruction,
        walkLine = group.walkInstruction,
        badge = badge
    )
}

private fun createSingleStep(step: WorkoutStep): SingleStep {
    val title: String
    val subtitle: String?

    when (step.type) {
        StepType.WARMUP -> {
            title = "Aquecimento"
            subtitle = extractSubtitle(step.instruction, "Aquecimento: ")
        }
        StepType.COOLDOWN -> {
            title = "Desaquecimento"
            subtitle = extractSubtitle(step.instruction, "Desaquecimento: ")
        }
        else -> { // RUN, WALK
            title = step.instruction
            subtitle = null
        }
    }

    return SingleStep(
        step = step,
        title = title,
        subtitle = subtitle,
        badge = step.durationFormatted
    )
}

/** Remove prefixo "Tipo: " e sufixo " (N min)" do instruction */
private fun extractSubtitle(instruction: String, prefix: String): String? {
    var text = instruction
    if (text.startsWith(prefix, ignoreCase = true)) {
        text = text.substring(prefix.length)
    }
    // Remover sufixo " (N min)" ou " (N sec)"
    val suffixPattern = "\\s*\\(\\s*\\d+\\s*(min|sec)\\s*\\)$".toRegex()
    text = suffixPattern.replace(text, "")
    // Primeira letra maiúscula
    return if (text.isNotEmpty()) text.replaceFirstChar { it.uppercase() } else null
}

private fun formatDuration(totalSeconds: Int): String {
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return if (seconds > 0) "${minutes} min ${seconds}s" else "${minutes} min"
}