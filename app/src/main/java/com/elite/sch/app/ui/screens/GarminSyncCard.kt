package com.elite.sch.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.elite.sch.app.service.GarminConnect
import com.elite.sch.app.service.GarminSync
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun GarminSyncCard(permissions: Set<String>, onBusy: (Boolean) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var plans by remember { mutableStateOf<List<GarminSync.Planned>?>(null) }
    var selectedPlan by remember { mutableStateOf<List<GarminSync.Planned>?>(null) }
    var sentCount by remember { mutableIntStateOf(0) }
    var review by remember { mutableStateOf<GarminSync.Review?>(null) }
    var selectedActivity by remember { mutableStateOf<org.json.JSONObject?>(null) }
    var selectedTarget by remember { mutableStateOf<GarminSync.CompletionTarget?>(null) }
    var confirmImport by remember { mutableStateOf(false) }
    fun run(action: suspend () -> Unit) {
        if (busy) return
        scope.launch {
            busy = true; onBusy(true)
            try { action() }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { message = e.message ?: "Não foi possível sincronizar. Tente novamente." }
            finally { busy = false; onBusy(false) }
        }
    }
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Suas corridas Garmin", style = MaterialTheme.typography.titleSmall)
        Text("Corridas sem vínculo ficam em Corrida livre, com mapa quando houver GPS. Confirme o treino realizado para atualizar seu plano.", style = MaterialTheme.typography.bodySmall)
        OutlinedButton(enabled = !busy, onClick = { confirmImport = true }) { Text(if (busy) "Sincronizando…" else "Importar corridas e mapas") }
        Text("O acesso Starter recebe novas atividades após a conexão; não libera todo o histórico anterior.", style = MaterialTheme.typography.bodySmall)
        if ("HISTORICAL_DATA_EXPORT" in permissions) TextButton(enabled = !busy, onClick = {
            run { GarminConnect.call("Backfill"); message = "Últimos 28 dias solicitados. Aguarde a Garmin e toque em importar novamente." }
        }) { Text("Solicitar histórico disponível (28 dias)") }
        OutlinedButton(enabled = !busy && "WORKOUT_IMPORT" in permissions, onClick = {
            run { plans = GarminSync.planned(context); if (plans!!.isEmpty()) message = "Nenhum treino futuro disponível em um plano aceito." }
        }) { Text("Enviar plano ao Garmin") }
        TextButton(enabled = !busy, onClick = { run {
            GarminSync.importRuns(context) { message = "$it corridas sincronizadas…" }
            val result = GarminSync.review(context)
            if (result.activities.isEmpty() || result.targets.isEmpty()) message = "Nenhuma corrida recebida com treino enviado pendente de confirmação."
            else { review = result; selectedActivity = null; selectedTarget = null; message = null }
        } }) { Text("Sincronizar treinos realizados") }
        if ("WORKOUT_IMPORT" !in permissions) Text("O envio exige a Training API habilitada e sua autorização ao reconectar.", style = MaterialTheme.typography.bodySmall)
        message?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
    }
    if (confirmImport) AlertDialog(onDismissRequest = { confirmImport = false }, title = { Text("Importar corridas Garmin?") },
        text = { Text("Corridas e mapas disponíveis serão salvos em Corrida livre. Atividades já vinculadas por você atualizarão o treino correspondente no plano. Repetir a importação não cria cópias.") },
        confirmButton = { TextButton(onClick = { confirmImport = false; run {
            val count = GarminSync.importRuns(context) { message = "$it corridas processadas…" }
            message = if (count == 0) "Nenhuma corrida recebida ainda. Sincronize o relógio com Garmin Connect e tente mais tarde." else "$count corridas sincronizadas. As vinculadas foram atualizadas no plano; as demais estão em Corrida livre."
        } }) { Text("Importar") } }, dismissButton = { TextButton(onClick = { confirmImport = false }) { Text("Cancelar") } })
    plans?.takeIf { it.isNotEmpty() }?.let { available ->
        AlertDialog(onDismissRequest = { if (!busy) plans = null }, title = { Text("Escolha o plano") },
            text = { Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                Text("Todos os treinos futuros serão enviados com as datas do seu plano. Corridas livres não são enviadas.")
                available.groupBy { it.modality }.forEach { (mode, workouts) ->
                    OutlinedButton(modifier = Modifier.fillMaxWidth(), enabled = !busy, onClick = {
                        selectedPlan = workouts; sentCount = 0; message = null; plans = null
                    }) { Column { Text(com.elite.sch.app.data.local.DatabaseProvider.title(mode)); Text("${workouts.size} treinos · ${workouts.first().date} a ${workouts.last().date}") } }
                }
                if (busy) Text("Enviando…")
                message?.let { Text(it) }
            } }, confirmButton = { TextButton(enabled = !busy, onClick = { plans = null }) { Text("Fechar") } })
    }
    selectedPlan?.let { selected ->
        AlertDialog(onDismissRequest = { if (!busy) selectedPlan = null }, title = { Text("Enviar plano completo?") },
            text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${com.elite.sch.app.data.local.DatabaseProvider.title(selected.first().modality)} · ${selected.size} treinos")
                Text("O Garmin Connect receberá os treinos e as datas. Depois, sincronize seu relógio. Mantenha esta tela aberta durante o envio.")
                if (busy) LinearProgressIndicator(progress = { sentCount.toFloat() / selected.size }, modifier = Modifier.fillMaxWidth())
                if (sentCount > 0 || busy) Text("$sentCount de ${selected.size} treinos confirmados")
                message?.let { Text(it) }
            } }, confirmButton = { TextButton(enabled = !busy, onClick = { run {
                sentCount = 0
                for (workout in selected) {
                    try {
                        val result = GarminConnect.call("SendWorkout", workout.payload, workout.uid)
                        sentCount++
                        if (!result.optBoolean("alreadySent") && sentCount < selected.size) kotlinx.coroutines.delay(4500)
                    } catch (e: CancellationException) { throw e }
                    catch (e: Exception) {
                        message = "$sentCount de ${selected.size} confirmados. ${e.message ?: "Envio interrompido."} Toque em Retomar para continuar sem duplicar."
                        return@run
                    }
                }
                message = "Plano enviado: ${selected.size} treinos agendados no Garmin Connect."
                selectedPlan = null
            } }) { Text(if (sentCount > 0) "Retomar envio" else "Enviar e agendar plano") } },
            dismissButton = { TextButton(enabled = !busy, onClick = { selectedPlan = null }) { Text("Agora não") } })
    }
    review?.let { current ->
        val activity = selectedActivity
        val target = selectedTarget
        AlertDialog(onDismissRequest = { if (!busy) review = null },
            title = { Text(if (activity == null) "Qual corrida você realizou?" else if (target == null) "Qual treino do plano?" else "Confirmar conclusão?") },
            text = { Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (activity == null) {
                    current.activities.forEach { a ->
                        val date = java.time.Instant.ofEpochSecond(a.getLong("startTimeSeconds")).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
                        TextButton(enabled = !busy, onClick = { selectedActivity = a }) { Text("$date · ${a.getString("name")}") }
                    }
                } else if (target == null) {
                    Text(activity.getString("name"))
                    current.targets.forEach { t -> TextButton(enabled = !busy, onClick = { selectedTarget = t }) { Text(t.label) } }
                } else {
                    Text("${activity.getString("name")} → ${target.label}")
                    Text("O treino será concluído com tempo, distância e mapa da Garmin. A cópia importada em Corrida livre será removida para não contar duas vezes.")
                    message?.let { Text(it) }
                }
            } }, confirmButton = { if (activity != null && target != null) TextButton(enabled = !busy, onClick = { run {
                GarminSync.confirmCompletion(context, current, activity, target)
                message = "Treino concluído e sincronizado no plano."
                review = null; selectedActivity = null; selectedTarget = null
            } }) { Text("Concluir este treino") } }, dismissButton = { TextButton(enabled = !busy, onClick = { review = null }) { Text("Agora não") } })
    }
}
