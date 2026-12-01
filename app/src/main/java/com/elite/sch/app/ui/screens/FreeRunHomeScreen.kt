package com.elite.sch.app.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.elite.sch.app.data.local.entities.WorkoutLogEntity
import com.elite.sch.app.ui.components.EliteButton
import com.elite.sch.app.ui.components.EliteButtonVariant
import com.elite.sch.app.ui.components.EliteDialog
import com.elite.sch.app.ui.components.SwipeToDeleteRow
import com.elite.sch.app.ui.theme.rememberReducedMotion
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun FreeRunHomeScreen(
    logs: List<WorkoutLogEntity>,
    hasActiveRun: Boolean,
    onStart: () -> Unit,
    onResume: () -> Unit,
    onOpenHistory: (WorkoutLogEntity) -> Unit,
    onOpenProfile: () -> Unit,
    onDeleteHistory: (WorkoutLogEntity) -> Unit = {},
    onConfirmDeleteHistory: (WorkoutLogEntity) -> Unit = onDeleteHistory
) {
    val context = LocalContext.current
    val reducedMotion = rememberReducedMotion()
    var gpsIssue by remember { mutableStateOf<String?>(null) }
    fun startWithGps() {
        val location = context.getSystemService(LocationManager::class.java)
        if (location?.isProviderEnabled(LocationManager.GPS_PROVIDER) != true) {
            gpsIssue = "gps"
        } else onStart()
    }
    val permissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result[Manifest.permission.ACCESS_FINE_LOCATION] == true) startWithGps()
        else gpsIssue = "permission"
    }
    if (gpsIssue != null) {
        EliteDialog(
            title = if (gpsIssue == "gps") "Ative o GPS para correr" else "Autorize a localização precisa",
            text = "A corrida livre usa o GPS para registrar distância, ritmo e percurso. Depois de ajustar, volte e toque em Começar treino livre.",
            onDismiss = { gpsIssue = null },
            confirmLabel = "Abrir configurações",
            onConfirm = {
                context.startActivity(if (gpsIssue == "gps") Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                    else Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")))
                gpsIssue = null
            }
        )
    }
    val locale = Locale.forLanguageTag("pt-BR")
    val dateFormat = DateTimeFormatter.ofPattern("dd MMM yyyy • HH:mm", locale)
    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding().testTag("free_run_home"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("Corrida livre", style = MaterialTheme.typography.headlineLarge)
            Spacer(Modifier.height(8.dp))
            Text("No seu ritmo, sem plano ou distância obrigatória. GPS, tempo e percurso ficam registrados neste celular.",
                style = MaterialTheme.typography.bodyLarge)
        }
        item {
            EliteButton(
                text = if (hasActiveRun) "Retomar corrida" else "Começar treino livre",
                onClick = {
                    if (hasActiveRun) onResume()
                    else if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) startWithGps()
                    else permissions.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                },
                modifier = Modifier.fillMaxWidth().testTag("free_run_start")
            )
        }
        item {
            Text("Seu histórico", style = MaterialTheme.typography.titleLarge)
            Text("Toque para ver a atividade. Segure e arraste para o lado para apagar.",
                style = MaterialTheme.typography.bodyMedium)
        }
        if (logs.isEmpty()) item {
            Text("Sua primeira corrida aparece aqui depois que você finalizar e salvar o treino.",
                modifier = Modifier.testTag("free_run_empty"))
        }
        items(logs.sortedByDescending { it.finalizadoEm }, key = { it.id }) { log ->
            SwipeToDeleteRow(onDelete = { onDeleteHistory(log) },
                onRequestConfirm = { onConfirmDeleteHistory(log) }, reducedMotion = reducedMotion,
                modifier = if (reducedMotion) Modifier else Modifier.animateItem()) {
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceVariant) {
                Column(Modifier.fillMaxWidth().clickable { onOpenHistory(log) }.padding(16.dp)
                    .testTag("free_run_history_${log.id}"), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(Instant.ofEpochMilli(log.finalizadoEm).atZone(ZoneId.systemDefault()).format(dateFormat),
                        style = MaterialTheme.typography.titleMedium)
                    Text(String.format(locale, "%.2f km • %d:%02d", log.distanciaMetros / 1000,
                        log.duracaoSegundos / 60, log.duracaoSegundos % 60), style = MaterialTheme.typography.bodyLarge)
                    Text("Ver atividade e compartilhar", color = MaterialTheme.colorScheme.primary)
                }
            }
            }
        }
        item {
            Text("Preserve suas atividades: exporte ou compartilhe um backup em Perfil › Privacidade e dados.",
                style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
            EliteButton("Abrir perfil e backup", onOpenProfile, variant = EliteButtonVariant.Secondary,
                modifier = Modifier.fillMaxWidth())
        }
    }
}
