package com.elite.sch.app.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material3.Icon
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.elite.sch.app.ui.theme.Olive
import com.elite.sch.app.ui.theme.TextMuted

/** Presentation only; eligibility must come from the history evaluator. */
data class LongPlanRequirement(val label: String, val met: Boolean)
data class LongPlanAccess(val unlocked: Boolean, val reason: String, val progress: Float? = null,
    val requirements: List<LongPlanRequirement> = emptyList(), val note: String? = null)

@Composable
internal fun LongPlanLockedDialog(title: String, access: LongPlanAccess, onDismiss: () -> Unit, onFreeRun: () -> Unit) {
    AlertDialog(onDismissRequest = onDismiss, title = { Text("$title bloqueado") },
        text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (access.requirements.isEmpty()) Text(access.reason)
            else access.requirements.forEach { requirement ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(if (requirement.met) Icons.Default.CheckCircle else Icons.Default.CheckBoxOutlineBlank,
                        if (requirement.met) "Cumprido" else "Pendente", tint = if (requirement.met) Olive else TextMuted,
                        modifier = Modifier.size(24.dp))
                    Text(requirement.label, modifier = Modifier.weight(1f))
                }
            }
            access.note?.let { Text(it) }
            Text("Só contam corridas gravadas ao vivo no app. Ao cumprir os requisitos, o modo será liberado automaticamente. O desbloqueio não substitui avaliação de saúde.")
        } },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Entendi") } },
        dismissButton = { TextButton(onClick = onFreeRun) { Text("Começar corrida livre") } })
}
