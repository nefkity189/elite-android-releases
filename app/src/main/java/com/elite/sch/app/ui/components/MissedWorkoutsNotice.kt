package com.elite.sch.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.elite.sch.app.data.local.entities.PlanEntity
import com.elite.sch.app.data.local.entities.WorkoutEntity
import com.elite.sch.app.generator.MissedRecoveryPreview
import com.elite.sch.app.generator.RecoveryChoice
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MissedWorkoutsNotice(plan: PlanEntity?, workouts: List<WorkoutEntity>, today: LocalDate,
    blocked: Boolean, onPreview: (RecoveryChoice) -> Result<MissedRecoveryPreview>,
    onApply: (MissedRecoveryPreview, (String?) -> Unit) -> Unit, modifier: Modifier = Modifier) {
    val missed = remember(workouts, today) { workouts.filter { it.status == WorkoutEntity.STATUS_PLANEJADO && it.data < today.toString() } }
    if (plan == null || plan.modalidade == "livre" || missed.isEmpty() || blocked) return
    val signature = missed.joinToString { it.id.toString() }
    var dismissed by rememberSaveable(plan.id, signature) { mutableStateOf(false) }
    var open by rememberSaveable(plan.id, signature) { mutableStateOf(false) }
    var choice by remember(plan.id, signature) { mutableStateOf(RecoveryChoice.REORGANIZE) }
    var busy by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<String?>(null) }
    if (!dismissed) {
        ElevatedCard(modifier = modifier.padding(12.dp), colors = CardDefaults.elevatedCardColors(containerColor = com.elite.sch.app.ui.theme.Card)) {
            Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("Vamos manter seu progresso?", style = MaterialTheme.typography.titleSmall)
                    Text("${missed.size} treino(s) pendente(s). Escolha como continuar.", style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = { open = true; failure = null }) { Text("Revisar treinos") }
                }
                TextButton(onClick = { dismissed = true }) { Text("Depois") }
            }
        }
    }
    if (open) {
        val previewResult = remember(plan, workouts, today, choice) { onPreview(choice) }
        val preview = previewResult.getOrNull()
        ModalBottomSheet(onDismissRequest = { if (!busy) open = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = com.elite.sch.app.ui.theme.Background) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Vamos manter seu progresso", style = MaterialTheme.typography.headlineSmall)
                Text("Imprevistos acontecem. Você decide como continuar; nada muda antes da confirmação.")
                RecoveryChoice.entries.forEach { option ->
                    OutlinedCard(onClick = { if (!busy) { choice = option; failure = null } },
                        border = BorderStroke(if (choice == option) 2.dp else 1.dp,
                            if (choice == option) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)) {
                        Column(Modifier.fillMaxWidth().padding(16.dp)) {
                            Text(if (option == RecoveryChoice.REORGANIZE) "Reorganizar treinos pendentes" else "Pular treinos pendentes", style = MaterialTheme.typography.titleMedium)
                            Text(if (option == RecoveryChoice.REORGANIZE) "Redistribuir as sessões sem aumentar os dias por semana. A data final pode mudar."
                                else "Registrar os pendentes como pulados e manter a agenda futura.")
                        }
                    }
                }
                if (preview != null) {
                    val formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
                    if (choice == RecoveryChoice.REORGANIZE) {
                        Text("Próximos treinos", style = MaterialTheme.typography.titleMedium)
                        preview.updates.take(5).forEach { workout ->
                            Text("${LocalDate.parse(workout.data).format(formatter)}: ${workout.titulo} (${workout.duracaoMinutos} min)", style = MaterialTheme.typography.bodyMedium)
                        }
                        if (preview.updates.size > 5) Text("E mais ${preview.updates.size - 5} sessões, seguindo a mesma ordem.")
                        Text(if (preview.updatedPlan.dataFim != plan.dataFim)
                            "A data final muda de ${LocalDate.parse(plan.dataFim).format(formatter)} para ${LocalDate.parse(preview.updatedPlan.dataFim).format(formatter)}."
                            else "A data final permanece em ${LocalDate.parse(plan.dataFim).format(formatter)}.")
                        Text("Concluídos e histórico ficam preservados. Após uma interrupção longa, confira seu condicionamento antes de retomar.", style = MaterialTheme.typography.bodySmall)
                    } else Text("${preview.missedCount} treino(s) será(ão) marcado(s) como pulado(s). O histórico e os próximos treinos não mudam.")
                } else Text(previewResult.exceptionOrNull()?.message ?: "Não foi possível preparar a agenda.", color = MaterialTheme.colorScheme.error)
                failure?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                EliteButton(text = "Confirmar ajuste", enabled = preview != null && !busy, loading = busy,
                    onClick = {
                        if (preview != null) {
                            busy = true
                            onApply(preview) { error -> busy = false; failure = error; if (error == null) open = false }
                        }
                    }, modifier = Modifier.fillMaxWidth())
                TextButton(onClick = { open = false }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Agora não") }
            }
        }
    }
}
