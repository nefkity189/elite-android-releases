package com.elite.sch.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.contracts.ExerciseRouteRequestContract
import androidx.health.connect.client.permission.HealthPermission
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.elite.sch.app.service.HealthImport
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@Composable
internal fun HealthImportControls(onSettings: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val client = remember { HealthConnectClient.getOrCreate(context) }
    var busy by remember { mutableStateOf(false) }
    var consent by remember { mutableStateOf(false) }
    var granted by remember { mutableStateOf(emptySet<String>()) }
    var message by remember { mutableStateOf<String?>(null) }
    var routes by remember { mutableStateOf(emptyList<HealthImport.PendingRoute>()) }
    var selected by remember { mutableStateOf<HealthImport.PendingRoute?>(null) }
    var tick by remember { mutableIntStateOf(0) }
    var job by remember { mutableStateOf<Job?>(null) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) tick++
            if (event == Lifecycle.Event.ON_STOP && busy) { job?.cancel(); message = "Importação pausada. Toque em importar para retomar sem duplicar." }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(tick) { granted = try { client.permissionController.getGrantedPermissions() } catch (e: CancellationException) { throw e } catch (_: Exception) { emptySet() } }
    fun run(action: suspend () -> Unit) {
        if (busy) return
        job = scope.launch {
            busy = true
            try { action() }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { message = e.message ?: "Não foi possível importar. Verifique as permissões." }
            finally { busy = false }
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) { tick++ }
    val routeLauncher = rememberLauncherForActivityResult(ExerciseRouteRequestContract()) { route ->
        val pending = selected
        selected = null
        if (route != null && pending != null) run {
            HealthImport.saveRoute(context, pending, route)
            routes = routes.filterNot { it.sessionId == pending.sessionId }
            message = "Mapa salvo em Corrida livre."
        } else message = "Mapa não autorizado. A corrida foi mantida sem alterar o percurso salvo."
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Corridas vão para Corrida livre, com tempo, distância e mapas disponíveis. Os batimentos autorizados aparecem no resumo. Nenhum plano é concluído automaticamente.")
        if (HealthImport.exercisePermission !in granted) {
            Button(enabled = !busy, onClick = { consent = true }) { Text("Conectar Health Connect") }
        } else {
            Button(enabled = !busy, onClick = { consent = true }) { Text(if (busy) "Importando…" else "Importar corridas") }
            if (HealthPermission.PERMISSION_READ_HEALTH_DATA_HISTORY !in granted) {
                Text("São consultados os últimos 30 dias.", style = MaterialTheme.typography.bodySmall)
                if (HealthImport.supportsHistory(client)) TextButton(enabled = !busy, onClick = {
                    permissionLauncher.launch(setOf(HealthPermission.PERMISSION_READ_HEALTH_DATA_HISTORY))
                }) { Text("Permitir histórico anterior") }
            }
        }
        TextButton(enabled = !busy, onClick = onSettings) { Text("Gerenciar permissões") }
        message?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        if (routes.isNotEmpty()) {
            Text("O Android pede sua autorização para estes mapas:", style = MaterialTheme.typography.bodySmall)
            routes.forEach { pending -> TextButton(enabled = !busy && selected == null, onClick = {
                selected = pending; routeLauncher.launch(pending.sessionId)
            }) { Text("Autorizar mapa · ${pending.label}") } }
        }
    }
    if (consent) AlertDialog(onDismissRequest = { consent = false }, title = { Text("Importar do Health Connect?") },
        text = { Text("O ELITE lerá exercícios e distância para salvar corridas em Corrida livre. Batimentos são opcionais; mapas de outros apps podem pedir autorização individual. Você pode revogar o acesso nas configurações do Android.") },
        confirmButton = { TextButton(onClick = {
            consent = false
            if (HealthImport.exercisePermission !in granted) permissionLauncher.launch(HealthImport.permissions)
            else run {
                val result = HealthImport.importRuns(context) { message = "$it corridas processadas…" }
                routes = result.routes
                message = if (result.count == 0 && result.alreadyPresent == 0) "Nenhuma sessão de corrida disponível. Passos e batimentos isolados não são transformados em corridas." else
                    "${result.count} corridas atualizadas em Corrida livre." + if (result.alreadyPresent > 0) " ${result.alreadyPresent} já estão no ELITE e não foram duplicadas." else ""
            }
        }) { Text(if (HealthImport.exercisePermission in granted) "Importar" else "Escolher permissões") } },
        dismissButton = { TextButton(onClick = { consent = false }) { Text("Agora não") } })
}
