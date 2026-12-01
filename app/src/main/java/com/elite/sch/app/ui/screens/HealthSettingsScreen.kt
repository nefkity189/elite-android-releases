package com.elite.sch.app.ui.screens

import android.content.Intent
import android.Manifest
import android.os.Build
import androidx.activity.result.contract.ActivityResultContracts
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.FavoriteBorder
import kotlinx.coroutines.launch
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import com.elite.sch.app.ui.theme.Background
import com.elite.sch.app.ui.theme.Text as TextColor
import com.elite.sch.app.service.HeartRateSensor
import com.elite.sch.app.ui.theme.Card as EliteCard
import com.elite.sch.app.ui.theme.Line
import com.elite.sch.app.ui.theme.LineStrong
import com.elite.sch.app.ui.theme.Olive
import com.elite.sch.app.ui.theme.OliveSoft
import com.elite.sch.app.ui.theme.OliveDark
import com.elite.sch.app.ui.theme.TextMuted
import com.elite.sch.app.ui.theme.EliteDisplayFont
import com.elite.sch.app.ui.theme.EliteBodyFont
import com.elite.sch.app.ui.theme.StepRest
import com.elite.sch.app.ui.theme.Amber
import com.elite.sch.app.ui.theme.Red

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HealthSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val sensor by HeartRateSensor.state.collectAsState()
    var sensorNow by remember { mutableLongStateOf(android.os.SystemClock.elapsedRealtime()) }
    LaunchedEffect(Unit) { while (true) { kotlinx.coroutines.delay(5000); sensorNow = android.os.SystemClock.elapsedRealtime() } }
    val bluetoothPermissions = remember { if (Build.VERSION.SDK_INT >= 31) arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT) else arrayOf(Manifest.permission.ACCESS_FINE_LOCATION) }
    val bluetoothLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { if (it.values.all { granted -> granted }) HeartRateSensor.scan(context) }
    val permissions = remember { setOf(HealthPermission.getWritePermission(ExerciseSessionRecord::class), HealthPermission.getWritePermission(DistanceRecord::class)) }
    var status by remember { mutableIntStateOf(HealthConnectClient.getSdkStatus(context)) }
    var granted by remember { mutableStateOf(false) }
    val preferences = remember { context.getSharedPreferences("health_settings", android.content.Context.MODE_PRIVATE) }
    var saveWorkouts by remember { mutableStateOf(preferences.getBoolean("saveWorkouts", true)) }
    var maxHeartRate by remember { mutableIntStateOf(preferences.getInt("maxHeartRate", 190).coerceIn(140, 220)) }
    var confirmHistory by remember { mutableStateOf(false) }
    var showWatchHelp by remember { mutableStateOf(false) }
    var showAllDevices by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) {
        granted = it.containsAll(permissions)
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val scope = rememberCoroutineScope()
    DisposableEffect(lifecycle, context) {
        var refreshJob: kotlinx.coroutines.Job? = null
        fun refresh() {
            refreshJob?.cancel()
            refreshJob = scope.launch {
            status = HealthConnectClient.getSdkStatus(context)
            granted = status == HealthConnectClient.SDK_AVAILABLE && try {
                HealthConnectClient.getOrCreate(context).permissionController.getGrantedPermissions().containsAll(permissions)
            } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Exception) { false }
            }
        }
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) refresh() }
        lifecycle.addObserver(observer)
        refresh()
        onDispose { refreshJob?.cancel(); lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(Unit) {
        HeartRateSensor.initialize(context)
        HeartRateSensor.reconnect(context)
    }
    if (confirmHistory) AlertDialog(onDismissRequest = { confirmHistory = false }, title = { Text("Enviar treinos anteriores?") }, text = { Text("Os treinos salvos neste aparelho serão enviados ao Health Connect. Os que já foram enviados serão ignorados.") }, confirmButton = { TextButton(onClick = { confirmHistory = false; com.elite.sch.app.worker.scheduleHealthHistory(context) }) { Text("Enviar histórico") } }, dismissButton = { TextButton(onClick = { confirmHistory = false }) { Text("Cancelar") } })
    BackHandler(onBack = onBack)
    if (showWatchHelp) ModalBottomSheet(onDismissRequest = { showWatchHelp = false }, containerColor = Background) {
        Column(Modifier.fillMaxWidth().heightIn(max = 650.dp).navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Como ativar no meu relógio", color = TextColor, fontFamily = EliteBodyFont, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                IconButton(onClick = { showWatchHelp = false }) { Icon(Icons.Default.Close, "Fechar", tint = TextColor) }
            }
            Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Ao vivo: o batimento aparece durante a corrida. Depois da corrida: o relógio pode enviar dados ao Health Connect. A leitura desses dados no resumo ainda não está disponível no ELITE.", color = TextMuted, fontSize = 14.sp, lineHeight = 20.sp)
                WatchHelpCard("Garmin Forerunner", "Ao vivo", "No relógio, abra o esporte Virtual Run e inicie a atividade. Aqui, toque em Procurar pulseira e escolha o relógio pelo nome. Modelos mais novos podem ter a opção Transmitir frequência cardíaca. Depende do modelo; a transmissão pode consumir mais bateria.", true)
                WatchHelpCard("Xiaomi Smart Band", "Ao vivo", "Na pulseira, abra Configurações, Compartilhar FC e ative. Depois toque em Procurar pulseira. A disponibilidade depende do modelo.", true)
                WatchHelpCard("Amazfit", "Depois da corrida", "No app Zepp, abra Perfil, Contas de terceiros e ligue o Health Connect. A leitura desses dados no resumo do ELITE ainda não está disponível.", false)
                WatchHelpCard("Samsung Galaxy Watch", "Depois da corrida", "Os dados podem ir do Samsung Health para o Health Connect. Ative a sincronização no Samsung Health. A leitura no resumo do ELITE ainda não está disponível.", false)
                WatchHelpCard("Huawei", "Verificar", "Ainda não confirmamos. Procure a opção de compartilhar frequência cardíaca por Bluetooth no menu do relógio.", false)
                WatchHelpCard("Outro relógio ou cinta", "Ao vivo", "Cintas e pulseiras que transmitem batimentos pelo Bluetooth padrão podem conectar diretamente. No relógio, procure Transmitir ou Compartilhar frequência cardíaca. ANT+ não é suportado.", true)
                Spacer(Modifier.height(16.dp))
            }
        }
    }
    Column(Modifier.fillMaxSize().background(Background).statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.heightIn(min = 64.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar", tint = TextColor) }
            Text("Saúde e sensores", color = TextColor, fontFamily = EliteBodyFont, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            HealthCard {
                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(64.dp).background(OliveSoft, CircleShape), contentAlignment = Alignment.Center) { Icon(Icons.Outlined.FavoriteBorder, contentDescription = null, tint = Olive, modifier = Modifier.size(28.dp)) }
                    Text("Relógio e batimentos", color = TextColor, fontFamily = EliteDisplayFont, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 32.sp, textAlign = TextAlign.Center)
                    Text("Os treinos vão para o Health Connect e a frequência cardíaca aparece durante a corrida.", color = TextMuted, fontSize = 14.sp, lineHeight = 20.sp, textAlign = TextAlign.Center)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HealthSection("Health Connect")
                HealthCard {
                    Column(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(if (granted) "Conectado" else if (status == HealthConnectClient.SDK_AVAILABLE) "Sem permissão" else "Health Connect indisponível", color = TextColor, fontWeight = FontWeight.Medium)
                            Text(if (granted) "Treinos e distância autorizados" else "Permita o acesso para sincronizar treinos.", color = TextMuted, fontSize = 13.sp)
                        }
                        if (status == HealthConnectClient.SDK_AVAILABLE && granted) {
                            HorizontalDivider(color = Line)
                            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) { Text("Salvar treinos", color = TextColor); Text("Tempo e distância de cada corrida", color = TextMuted, fontSize = 13.sp) }
                                Switch(checked = saveWorkouts, onCheckedChange = { saveWorkouts = it; preferences.edit().putBoolean("saveWorkouts", it).apply() }, colors = SwitchDefaults.colors(checkedTrackColor = Olive))
                            }
                        }
                        if (granted && saveWorkouts) HealthButton("Enviar treinos anteriores") { confirmHistory = true }
                        HealthButton(if (granted) "Gerenciar permissões" else if (status == HealthConnectClient.SDK_AVAILABLE) "Permitir acesso" else "Abrir Health Connect") {
                            if (status == HealthConnectClient.SDK_AVAILABLE && granted) {
                                runCatching { context.startActivity(Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS)) }
                                    .onFailure { android.widget.Toast.makeText(context, "Não foi possível abrir as configurações do Health Connect.", android.widget.Toast.LENGTH_LONG).show() }
                            } else if (status == HealthConnectClient.SDK_AVAILABLE) launcher.launch(permissions)
                            else runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=com.google.android.apps.healthdata"))) }
                                .onFailure { android.widget.Toast.makeText(context, "Abra a Play Store e procure Health Connect.", android.widget.Toast.LENGTH_LONG).show() }
                        }
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HealthSection("Pulseira de batimentos")
                HealthCard {
                    Column(Modifier.fillMaxWidth().padding(top = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(sensor.status, color = Olive, textAlign = TextAlign.Center, modifier = Modifier.background(OliveSoft, RoundedCornerShape(20.dp)).padding(horizontal = 14.dp, vertical = 7.dp), fontSize = 13.sp)
                        sensor.bpm?.takeIf { sensorNow - sensor.measuredAt < 15000 }?.let { bpm ->
                            Text("$bpm bpm", color = TextColor, fontFamily = EliteDisplayFont, fontWeight = FontWeight.SemiBold, fontSize = 54.sp, lineHeight = 64.sp)
                            Text("Zona ${((bpm * 100 / maxHeartRate - 50) / 10 + 1).coerceIn(1, 5)}", color = Olive)
                        }
                                                if (sensor.showHryFineHelp) {
                                                    Text(sensor.status, color = Amber, fontSize = 14.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp))
                                                }
                        Spacer(Modifier.height(12.dp))
                        HealthButton("Procurar pulseira") { if (HeartRateSensor.hasPermissions(context)) HeartRateSensor.scan(context) else bluetoothLauncher.launch(bluetoothPermissions) }
                        HealthButton("Como ativar no meu relógio") { showWatchHelp = true }
                        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                                    Text("Mostrar todos os dispositivos", color = TextColor)
                                                    Switch(checked = showAllDevices, onCheckedChange = { showAllDevices = it }, colors = SwitchDefaults.colors(checkedTrackColor = Olive))
                                                }
                                                val filteredDevices = if (showAllDevices) sensor.devices else sensor.devices.filter { (_, name) ->
                                                    name.replace(" ", "").replace("-", "").startsWith("TF2", ignoreCase = true)
                                                }
                                                filteredDevices.forEach { (address, name) -> HealthButton("$name (${address.takeLast(5).replace(":", "")})") { HeartRateSensor.connect(context, address) } }
                        if (sensor.canDisconnect) HealthButton("Desconectar") { HeartRateSensor.disconnect(context) }
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HealthSection("Zonas de batimento")
                HealthCard {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("Frequência máxima", color = TextColor); Text("$maxHeartRate bpm", color = Olive, fontFamily = EliteDisplayFont, fontSize = 22.sp) }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            OutlinedButton(onClick = { maxHeartRate = (maxHeartRate - 1).coerceAtLeast(140); preferences.edit().putInt("maxHeartRate", maxHeartRate).apply() }, contentPadding = PaddingValues(0.dp), modifier = Modifier.size(48.dp)) { Text("−", color = TextColor, fontSize = 24.sp) }
                            Text("Ajuste se você souber a sua.", color = TextMuted, textAlign = TextAlign.Center, modifier = Modifier.weight(1f).padding(horizontal = 8.dp), fontSize = 13.sp)
                            OutlinedButton(onClick = { maxHeartRate = (maxHeartRate + 1).coerceAtMost(220); preferences.edit().putInt("maxHeartRate", maxHeartRate).apply() }, contentPadding = PaddingValues(0.dp), modifier = Modifier.size(48.dp)) { Text("+", color = TextColor, fontSize = 24.sp) }
                        }
                        val colors = listOf(StepRest, OliveDark, Olive, Amber, Red)
                        listOf("leve", "base", "moderada", "forte", "máxima").forEachIndexed { index, label ->
                            Row(Modifier.fillMaxWidth().heightIn(min = 32.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("Zona ${index + 1}, $label", color = TextColor, fontSize = 13.sp, modifier = Modifier.weight(1.4f))
                                Box(Modifier.weight(1f).height(9.dp).background(OliveSoft, CircleShape)) { Box(Modifier.fillMaxWidth((index + 1) / 5f).height(9.dp).background(colors[index], CircleShape)) }
                                Text("${maxHeartRate * (50 + index * 10) / 100} a ${maxHeartRate * (60 + index * 10) / 100}", color = TextMuted, fontSize = 12.sp, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
            Text("Os dados ficam no seu aparelho e, quando autorizado, no Health Connect.", color = TextMuted, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp))
        }
    }
}

@Composable private fun HealthCard(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().background(EliteCard, RoundedCornerShape(16.dp)).border(1.dp, Line, RoundedCornerShape(16.dp))) { content() }
}
@Composable private fun HealthSection(text: String) { Text(text, color = TextMuted, fontFamily = EliteBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.padding(start = 4.dp)) }
@Composable private fun WatchHelpCard(title: String, badge: String, description: String, live: Boolean) {
    HealthCard {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(title, color = TextColor, fontFamily = EliteBodyFont, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text(badge, color = if (live) Olive else TextMuted, fontSize = 12.sp, modifier = Modifier.padding(start = 8.dp).background(if (live) OliveSoft else com.elite.sch.app.ui.theme.CardElevated, RoundedCornerShape(20.dp)).padding(horizontal = 10.dp, vertical = 5.dp))
            }
            Text(description, color = TextMuted, fontSize = 13.sp, lineHeight = 19.sp)
        }
    }
}
@Composable private fun HealthButton(text: String, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).heightIn(min = 48.dp), border = androidx.compose.foundation.BorderStroke(1.dp, LineStrong)) { Text(text, color = TextColor, textAlign = TextAlign.Center) }
}
