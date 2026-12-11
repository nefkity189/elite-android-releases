package com.elite.sch.app.ui.screens

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.elite.sch.app.account.AccountLocalData
import com.elite.sch.app.data.cloud.CloudPlanSync
import com.elite.sch.app.data.local.DatabaseProvider
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

internal fun healthSyncStatusLabel(total: Int, confirmed: Int, running: Boolean, retrying: Boolean): String = when {
    total == 0 -> "Nenhuma corrida gravada no ELITE para enviar."
    running -> "Enviando ao Health Connect… $confirmed de $total confirmadas"
    retrying && confirmed < total -> "Nova tentativa agendada · ${total - confirmed} pendentes"
    confirmed < total -> "$confirmed de $total corridas confirmadas · ${total - confirmed} pendentes"
    else -> "$confirmed de $total corridas com envio confirmado"
}

@Composable
internal fun HealthSyncStatus() {
    val context = LocalContext.current
    val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
    val preferences = remember { context.getSharedPreferences("health_settings", Context.MODE_PRIVATE) }
    var changed by remember { mutableIntStateOf(0) }
    DisposableEffect(preferences) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == null || key.startsWith("synced-") || key.startsWith("route-") || key == "lastHealthSyncAt") changed++
        }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        onDispose { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    val work by remember(uid) { WorkManager.getInstance(context).getWorkInfosByTagFlow("health-sync:$uid") }.collectAsState(initial = emptyList())
    var counts by remember(uid) { mutableStateOf<Pair<Int, Int>?>(null) }
    var failure by remember(uid) { mutableStateOf<String?>(null) }
    LaunchedEffect(uid, changed, work) {
        try {
            counts = withContext(Dispatchers.IO) { CloudPlanSync.mutex.withLock {
                check(FirebaseAuth.getInstance().currentUser?.uid == uid && AccountLocalData.ready(context, uid))
                var total = 0; var confirmed = 0
                DatabaseProvider.allModalities.forEach { mode ->
                    val db = DatabaseProvider.getDatabase(mode, context)
                    db.workoutLogDao().getAll().forEach { log ->
                        val source = db.workoutDao().getWorkoutById(log.workoutId)?.resumoEtapa.orEmpty()
                        if (!source.startsWith("garmin:") && !source.startsWith("health:") && log.anotacoes?.contains("garmin:") != true && log.duracaoSegundos > 0 && log.distanciaMetros.isFinite() && log.distanciaMetros >= 0) {
                            total++
                            if (preferences.getBoolean("synced-$mode-${log.id}-${log.finalizadoEm}", false)) confirmed++
                        }
                    }
                }
                total to confirmed
            } }
            failure = null
        } catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (_: Exception) { failure = "Não foi possível verificar os envios agora. Reabra esta tela para tentar novamente." }
    }
    val (total, confirmed) = counts ?: (0 to 0)
    val running = work.any { it.state == WorkInfo.State.RUNNING }
    val retrying = work.any { it.state == WorkInfo.State.ENQUEUED && it.runAttemptCount > 0 }
    Column(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(if (counts == null) "Verificando envios…" else healthSyncStatusLabel(total, confirmed, running, retrying), style = MaterialTheme.typography.titleSmall)
        if (running && total > 0) LinearProgressIndicator(progress = { confirmed.toFloat() / total }, modifier = Modifier.fillMaxWidth())
        if (confirmed < total) work.firstOrNull { it.state == WorkInfo.State.FAILED }?.outputData?.getString("message")?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        val last = preferences.getLong("lastHealthSyncAt", 0)
        if (last > 0) Text("Última confirmação: ${Instant.ofEpochMilli(last).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("dd/MM HH:mm"))}", style = MaterialTheme.typography.bodySmall)
        Text("A confirmação é registrada após o Health Connect aceitar a corrida. Atividades importadas não são reenviadas.", style = MaterialTheme.typography.bodySmall)
        failure?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        TextButton(onClick = { com.elite.sch.app.worker.scheduleHealthHistory(context); changed++ }) { Text("Verificar e retomar envios") }
    }
}
