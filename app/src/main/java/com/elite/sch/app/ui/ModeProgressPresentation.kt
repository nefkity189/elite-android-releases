package com.elite.sch.app.ui

import com.elite.sch.app.progression.ModeProgress
import com.elite.sch.app.ui.components.LongPlanAccess
import com.elite.sch.app.ui.components.LongPlanRequirement
import java.text.NumberFormat
import java.util.Locale

internal fun ModeProgress.toPlanAccess(): LongPlanAccess {
    if (unlocked) return LongPlanAccess(true, "")
    val numbers = NumberFormat.getNumberInstance(Locale.forLanguageTag("pt-BR")).apply {
        maximumFractionDigits = 2
        roundingMode = java.math.RoundingMode.DOWN
    }
    val checks = requirements.map { LongPlanRequirement("${it.label}: ${numbers.format(it.current)} de ${numbers.format(it.target)}.", it.met) }
    val note = if (requirements.any { it.unverifiedRuns > 0 })
        "Há registros sem medida de trecho contínuo. A distância total deles não comprova esse requisito." else null
    val reason = checks.joinToString("\n") { "${if (it.met) "✓" else "○"} ${it.label}" } + (note?.let { "\n$it" } ?: "")
    return LongPlanAccess(false, reason, requirements.map { it.fraction }.average().toFloat().takeIf { it.isFinite() }, checks, note)
}
