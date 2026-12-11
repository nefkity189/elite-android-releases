package com.elite.sch.app.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.elite.sch.app.service.HeartRateSensor
import com.elite.sch.app.service.WatchHeartRate
import com.elite.sch.app.ui.theme.Amber
import com.elite.sch.app.ui.theme.Background
import com.elite.sch.app.ui.theme.Card as EliteCard
import com.elite.sch.app.ui.theme.CardElevated
import com.elite.sch.app.ui.theme.EliteBodyFont
import com.elite.sch.app.ui.theme.EliteDisplayFont
import com.elite.sch.app.ui.theme.Line
import com.elite.sch.app.ui.theme.LineStrong
import com.elite.sch.app.ui.theme.OnOlive
import com.elite.sch.app.ui.theme.Olive
import com.elite.sch.app.ui.theme.OliveDark
import com.elite.sch.app.ui.theme.OliveSoft
import com.elite.sch.app.ui.theme.Red
import com.elite.sch.app.ui.theme.StepRest
import com.elite.sch.app.ui.theme.Text as TextColor
import com.elite.sch.app.ui.theme.TextMuted
import kotlin.math.roundToInt

private const val HEALTH_CONNECT_STORE = "https://play.google.com/store/apps/details?id=com.google.android.apps.healthdata"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HealthSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val sensor by HeartRateSensor.state.collectAsState()
    var sensorNow by remember { mutableLongStateOf(android.os.SystemClock.elapsedRealtime()) }
    LaunchedEffect(Unit) { while (true) { kotlinx.coroutines.delay(5000); sensorNow = android.os.SystemClock.elapsedRealtime() } }
    val bluetoothPermissions = remember { if (Build.VERSION.SDK_INT >= 31) arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT) else arrayOf(Manifest.permission.ACCESS_FINE_LOCATION) }
    val bluetoothLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { if (it.values.all { granted -> granted }) HeartRateSensor.scan(context) }
    val writePermissions = remember { setOf(HealthPermission.getWritePermission(ExerciseSessionRecord::class), HealthPermission.getWritePermission(DistanceRecord::class)) }
    var status by remember { mutableIntStateOf(HealthConnectClient.getSdkStatus(context)) }
    var writeGranted by remember { mutableStateOf(false) }
    var readGranted by remember { mutableStateOf(false) }
    var tick by remember { mutableIntStateOf(0) }
    val preferences = remember { context.getSharedPreferences("health_settings", Context.MODE_PRIVATE) }
    var saveWorkouts by remember { mutableStateOf(preferences.getBoolean("saveWorkouts", true)) }
    var maxHeartRate by remember { mutableIntStateOf(preferences.getInt("maxHeartRate", 190).coerceIn(140, 220)) }
    var confirmHistory by remember { mutableStateOf(false) }
    var confirmAutomatic by remember { mutableStateOf(false) }
    var pendingAutomatic by remember { mutableStateOf(false) }
    var automaticHistory by remember { mutableStateOf(preferences.getBoolean("autoHealthHistory", false)) }
    var routeWriteGranted by remember { mutableStateOf(false) }
    var showWatchHelp by remember { mutableStateOf(false) }
    var section by remember { mutableIntStateOf(0) }
    var showZones by remember { mutableStateOf(false) }
    var showAllDevices by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) { granted ->
        if (pendingAutomatic && granted.containsAll(writePermissions)) {
            preferences.edit().putBoolean("autoHealthHistory", true).putBoolean("saveWorkouts", true).apply()
            automaticHistory = true; saveWorkouts = true
            com.elite.sch.app.worker.scheduleAutomaticHealthHistory(context)
        }
        pendingAutomatic = false
        tick++
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) tick++ }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(tick) {
        status = HealthConnectClient.getSdkStatus(context)
        if (status == HealthConnectClient.SDK_AVAILABLE) {
            val grantedSet = try {
                HealthConnectClient.getOrCreate(context).permissionController.getGrantedPermissions()
            } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Exception) { emptySet<String>() }
            writeGranted = grantedSet.containsAll(writePermissions)
            readGranted = WatchHeartRate.readPermission in grantedSet
            routeWriteGranted = HealthPermission.PERMISSION_WRITE_EXERCISE_ROUTE in grantedSet
            if (writeGranted) com.elite.sch.app.worker.scheduleAutomaticHealthHistory(context)
        } else { writeGranted = false; readGranted = false }
    }
    LaunchedEffect(Unit) {
        HeartRateSensor.initialize(context)
        HeartRateSensor.reconnect(context)
    }
    val available = status == HealthConnectClient.SDK_AVAILABLE
    val needsUpdate = status == HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED
    fun openStore() {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(HEALTH_CONNECT_STORE))) }
            .onFailure { android.widget.Toast.makeText(context, "Abra a Play Store e procure Health Connect.", android.widget.Toast.LENGTH_LONG).show() }
    }
    fun openHealthConnectSettings() {
        runCatching { context.startActivity(Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS)) }
            .onFailure { android.widget.Toast.makeText(context, "Não foi possível abrir as configurações do Health Connect.", android.widget.Toast.LENGTH_LONG).show() }
    }

    if (confirmHistory) AlertDialog(onDismissRequest = { confirmHistory = false }, title = { Text("Enviar treinos anteriores?") }, text = { Text("Os treinos salvos neste aparelho serão enviados ao Health Connect. Os que já foram enviados serão ignorados.") }, confirmButton = { TextButton(onClick = { confirmHistory = false; com.elite.sch.app.worker.scheduleHealthHistory(context) }) { Text("Enviar histórico") } }, dismissButton = { TextButton(onClick = { confirmHistory = false }) { Text("Cancelar") } })
    if (confirmAutomatic) AlertDialog(onDismissRequest = { confirmAutomatic = false }, title = { Text("Salvar todas as corridas automaticamente?") },
        text = { Text("O ELITE enviará suas corridas gravadas aqui, novas e anteriores, para o Health Connect: tempo, distância e percurso GPS quando autorizado. Envios pendentes serão retomados automaticamente. Atividades importadas de outros apps não serão reenviadas. Outros apps só acessam esses dados com sua permissão no Android.") },
        confirmButton = { TextButton(onClick = {
            confirmAutomatic = false
            if (writeGranted && routeWriteGranted) {
                preferences.edit().putBoolean("autoHealthHistory", true).putBoolean("saveWorkouts", true).apply()
                automaticHistory = true; saveWorkouts = true
                com.elite.sch.app.worker.scheduleAutomaticHealthHistory(context)
            } else { pendingAutomatic = true; permissionLauncher.launch(writePermissions + HealthPermission.PERMISSION_WRITE_EXERCISE_ROUTE) }
        }) { Text("Ativar salvamento automático") } }, dismissButton = { TextButton(onClick = { confirmAutomatic = false }) { Text("Agora não") } })
    BackHandler(onBack = onBack)
    if (showWatchHelp) ModalBottomSheet(onDismissRequest = { showWatchHelp = false }, containerColor = Background) {
        Column(Modifier.fillMaxWidth().heightIn(max = 650.dp).navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Como ativar no meu relógio", color = TextColor, fontFamily = EliteBodyFont, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                IconButton(onClick = { showWatchHelp = false }) { Icon(Icons.Default.Close, "Fechar", tint = TextColor) }
            }
            Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Há dois caminhos. Ao vivo: o batimento aparece na tela durante a corrida. Depois da corrida: o app do relógio envia os dados ao Health Connect e o ELITE mostra os batimentos no resumo do treino. Os nomes dos menus mudam conforme o modelo e a versão do app.", color = TextMuted, fontSize = 14.sp, lineHeight = 20.sp)
                WatchHelpCard("Garmin Forerunner", "Ao vivo e depois", "Ao vivo: no relógio, ative a opção de transmitir a frequência cardíaca (costuma ficar em Sensores e acessórios, Frequência cardíaca no pulso) ou inicie a atividade Virtual Run. Aqui, toque em Procurar relógio ou cinta. Depois da corrida: no app Garmin Connect, procure Health Connect nas configurações de apps conectados e ative. A transmissão consome mais bateria e depende do modelo.", true)
                WatchHelpCard("Xiaomi Smart Band", "Ao vivo", "Na pulseira, abra Configurações, Compartilhar FC e ative. Depois toque em Procurar relógio ou cinta. A disponibilidade depende do modelo.", true)
                WatchHelpCard("Amazfit", "Depois da corrida", "No app Zepp, abra Perfil, Contas de terceiros e ligue o Health Connect. Depois, permita a leitura de batimentos aqui no ELITE.", false)
                WatchHelpCard("Samsung Galaxy Watch", "Depois da corrida", "Os dados podem ir do Samsung Health para o Health Connect. Ative a sincronização no Samsung Health e permita a leitura de batimentos aqui no ELITE.", false)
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
        TabRow(selectedTabIndex = section, containerColor = Background, contentColor = Olive) {
            listOf("Relógios", "Health Connect", "Batimentos").forEachIndexed { index, label ->
                Tab(selected = section == index, onClick = { section = index }, text = { Text(label, fontSize = 13.sp) })
            }
        }
        key(section) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(horizontal = 4.dp)) {
                Text("Relógio e batimentos", color = TextColor, fontFamily = EliteDisplayFont, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 32.sp)
                Text("Conecte seu relógio ou cinta para ver os batimentos durante a corrida e também no resumo do treino.", color = TextMuted, fontSize = 14.sp, lineHeight = 20.sp)
            }

            if (section == 0) DeviceConnectionsCard(onOtherDevices = { showWatchHelp = true })
            if (section == 1) {
            SectionCard(title = "Importar do Health Connect", subtitle = "Corridas dos seus apps de saúde no histórico de Corrida livre.",
                chip = { StatusChip(if (available) "Disponível" else "Indisponível", if (available) Tone.Ok else Tone.Off) }) {
                when {
                    available -> HealthImportControls(onSettings = ::openHealthConnectSettings)
                    needsUpdate -> PrimaryAction("Atualizar Health Connect") { openStore() }
                    else -> Text("Health Connect indisponível neste aparelho.", color = TextMuted)
                }
            }

            }
            if (section == 2) {
            // 1. Ao vivo (Bluetooth)
            val liveBpm = sensor.bpm?.takeIf { sensorNow - sensor.measuredAt < 15000 }
            val compatible = sensor.devices.filter { it.first in sensor.compatible }
            val shownDevices = if (showAllDevices) sensor.devices.sortedByDescending { it.first in sensor.compatible } else compatible
            SectionCard(
                title = "Batimentos durante a corrida",
                subtitle = "Aparecem na tela da corrida em tempo real, pelo Bluetooth.",
                chip = { if (liveBpm != null) StatusChip("Conectado", Tone.Ok) else if (sensor.canDisconnect) StatusChip("Conectando", Tone.Warn) else StatusChip("Desconectado", Tone.Off) }
            ) {
                if (liveBpm != null) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$liveBpm bpm", color = TextColor, fontFamily = EliteDisplayFont, fontWeight = FontWeight.SemiBold, fontSize = 54.sp, lineHeight = 64.sp)
                        Text("Zona ${WatchHeartRate.zoneOf(liveBpm, maxHeartRate)}", color = Olive)
                    }
                } else {
                    Text("Como conectar", color = TextColor, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                    Text("1. No relógio, ative transmitir frequência cardíaca (toque em Como ativar no meu relógio).\n2. Aqui, toque em Procurar relógio ou cinta.\n3. Escolha o seu relógio na lista.", color = TextMuted, fontSize = 13.sp, lineHeight = 20.sp)
                }
                if (sensor.status.isNotBlank() && sensor.status != "Desconectado") Text(sensor.status, color = if (sensor.showHryFineHelp) Amber else TextMuted, fontSize = 13.sp, lineHeight = 18.sp)
                PrimaryAction("Procurar relógio ou cinta") { if (HeartRateSensor.hasPermissions(context)) HeartRateSensor.scan(context) else bluetoothLauncher.launch(bluetoothPermissions) }
                if (shownDevices.isNotEmpty()) {
                    Text("Encontrados", color = TextMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    shownDevices.forEach { (address, name) ->
                        val isCompatible = address in sensor.compatible
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 52.dp).background(Background, RoundedCornerShape(12.dp)).border(1.dp, Line, RoundedCornerShape(12.dp)).clickable { HeartRateSensor.connect(context, address) }.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(name, color = TextColor, fontSize = 15.sp)
                                Text(address.takeLast(5).replace(":", ""), color = TextMuted, fontSize = 11.sp)
                            }
                            if (isCompatible) StatusChip("Compatível", Tone.Ok)
                        }
                    }
                } else if (sensor.devices.isNotEmpty() && !showAllDevices) {
                    Text("Nenhum sensor de batimentos encontrado. Confira se a transmissão está ligada no relógio e busque de novo, ou mostre todos os dispositivos.", color = Amber, fontSize = 13.sp, lineHeight = 19.sp)
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Mostrar todos os dispositivos", color = TextColor, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Switch(checked = showAllDevices, onCheckedChange = { showAllDevices = it }, colors = SwitchDefaults.colors(checkedTrackColor = Olive))
                }
                SecondaryAction("Como ativar no meu relógio") { showWatchHelp = true }
                if (sensor.canDisconnect) SecondaryAction("Desconectar") { HeartRateSensor.disconnect(context) }
            }

            // 2. Depois da corrida (leitura do Health Connect)
            SectionCard(
                title = "Batimentos depois da corrida",
                subtitle = "O app do seu relógio envia a corrida ao Health Connect e o ELITE mostra média, mínima, máxima e zonas no resumo do treino.",
                chip = { when { readGranted -> StatusChip("Ativo", Tone.Ok); available -> StatusChip("Falta permissão", Tone.Warn); else -> StatusChip("Indisponível", Tone.Off) } }
            ) {
                when {
                    available && !readGranted -> PrimaryAction("Permitir leitura de batimentos") { permissionLauncher.launch(setOf(WatchHeartRate.readPermission)) }
                    available -> SecondaryAction("Gerenciar permissões") { openHealthConnectSettings() }
                    needsUpdate -> {
                        Text("Atualize o app Health Connect na Play Store para usar este recurso.", color = TextMuted, fontSize = 13.sp, lineHeight = 19.sp)
                        PrimaryAction("Atualizar Health Connect") { openStore() }
                    }
                    else -> Text("Este aparelho não tem suporte ao Health Connect.", color = TextMuted, fontSize = 13.sp, lineHeight = 19.sp)
                }
                if (available) {
                    Text("Depois de correr, abra o app do relógio (Garmin Connect, Zepp, Samsung Health) e deixe sincronizar. Os batimentos podem levar alguns minutos para aparecer.", color = TextMuted, fontSize = 13.sp, lineHeight = 19.sp)
                    TextButton(onClick = { showWatchHelp = true }) { Text("Ver passo a passo por relógio", color = Olive) }
                }
            }

            }
            if (section == 1) {
            // 3. Salvar corridas no Health Connect (escrita)
            SectionCard(
                title = "Salvar corridas no Health Connect",
                subtitle = "Salva suas corridas dos planos e da Corrida livre. Outros apps autorizados podem ler os dados.",
                chip = { when { writeGranted && saveWorkouts -> StatusChip("Ativo", Tone.Ok); writeGranted -> StatusChip("Pausado", Tone.Off); available -> StatusChip("Falta permissão", Tone.Warn); else -> StatusChip("Indisponível", Tone.Off) } }
            ) {
                if (available && writeGranted) {
                    HealthSyncStatus()
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { Text("Salvar novas corridas", color = TextColor); Text("Tempo, distância e GPS autorizado", color = TextMuted, fontSize = 13.sp) }
                        Switch(checked = saveWorkouts, onCheckedChange = { saveWorkouts = it; preferences.edit().putBoolean("saveWorkouts", it).apply(); if (it) com.elite.sch.app.worker.scheduleAutomaticHealthHistory(context) }, colors = SwitchDefaults.colors(checkedTrackColor = Olive))
                    }
                    if (automaticHistory) Text("Verificação automática de envios pendentes ativada.", color = TextMuted)
                    else PrimaryAction("Salvar todas automaticamente") { confirmAutomatic = true }
                    if (!routeWriteGranted) SecondaryAction("Permitir salvar mapas GPS") { permissionLauncher.launch(setOf(HealthPermission.PERMISSION_WRITE_EXERCISE_ROUTE)) }
                    if (saveWorkouts) SecondaryAction("Enviar treinos anteriores") { confirmHistory = true }
                    SecondaryAction("Gerenciar permissões") { openHealthConnectSettings() }
                } else if (available) {
                    PrimaryAction("Permitir salvar corridas") { confirmAutomatic = true }
                } else if (needsUpdate) {
                    Text("Atualize o app Health Connect na Play Store para usar este recurso.", color = TextMuted, fontSize = 13.sp, lineHeight = 19.sp)
                    PrimaryAction("Atualizar Health Connect") { openStore() }
                } else {
                    Text("Este aparelho não tem suporte ao Health Connect.", color = TextMuted, fontSize = 13.sp, lineHeight = 19.sp)
                }
            }

            }
            if (section == 2) {
            TextButton(onClick = { showZones = !showZones }) { Text(if (showZones) "Ocultar zonas de batimento" else "Ajustar zonas de batimento", color = Olive) }
            if (showZones) {
            // 4. Zonas
            SectionCard(
                title = "Zonas de batimento",
                subtitle = "Usadas para calcular a zona na corrida e no resumo. Se não souber a sua frequência máxima, use 220 menos a sua idade.",
                chip = { Text("$maxHeartRate bpm", color = Olive, fontFamily = EliteDisplayFont, fontSize = 20.sp) }
            ) {
                Slider(
                    value = maxHeartRate.toFloat(),
                    onValueChange = { maxHeartRate = it.roundToInt().coerceIn(140, 220) },
                    onValueChangeFinished = { preferences.edit().putInt("maxHeartRate", maxHeartRate).apply() },
                    valueRange = 140f..220f,
                    colors = SliderDefaults.colors(thumbColor = Olive, activeTrackColor = Olive, inactiveTrackColor = OliveSoft)
                )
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
            Text("Os dados ficam no seu aparelho e, quando autorizado, no Health Connect. Os batimentos não são enviados ao ranking.", color = TextMuted, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp))
            TextButton(onClick = { context.startActivity(Intent(context, com.elite.sch.app.HealthPrivacyActivity::class.java)) }, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Privacidade dos dados de saúde", color = Olive) }
        }
    }
}
}

private enum class Tone { Ok, Warn, Off }

@Composable private fun StatusChip(text: String, tone: Tone) {
    val (foreground, background) = when (tone) {
        Tone.Ok -> Olive to OliveSoft
        Tone.Warn -> Amber to Amber.copy(alpha = 0.15f)
        Tone.Off -> TextMuted to CardElevated
    }
    Text(text, color = foreground, fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.background(background, RoundedCornerShape(20.dp)).padding(horizontal = 10.dp, vertical = 5.dp))
}

@Composable private fun HealthCard(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().background(EliteCard, RoundedCornerShape(16.dp)).border(1.dp, Line, RoundedCornerShape(16.dp))) { content() }
}

@Composable private fun SectionCard(title: String, subtitle: String, chip: @Composable () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    HealthCard {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(title, color = TextColor, fontFamily = EliteBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                    Text(subtitle, color = TextMuted, fontSize = 13.sp, lineHeight = 19.sp)
                }
                Spacer(Modifier.width(8.dp))
                chip()
            }
            content()
        }
    }
}

@Composable private fun WatchHelpCard(title: String, badge: String, description: String, live: Boolean) {
    HealthCard {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(title, color = TextColor, fontFamily = EliteBodyFont, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text(badge, color = if (live) Olive else TextMuted, fontSize = 12.sp, modifier = Modifier.padding(start = 8.dp).background(if (live) OliveSoft else CardElevated, RoundedCornerShape(20.dp)).padding(horizontal = 10.dp, vertical = 5.dp))
            }
            Text(description, color = TextMuted, fontSize = 13.sp, lineHeight = 19.sp)
        }
    }
}

@Composable private fun PrimaryAction(text: String, onClick: () -> Unit) {
    Button(onClick = onClick, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), colors = ButtonDefaults.buttonColors(containerColor = Olive, contentColor = OnOlive)) { Text(text, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center) }
}

@Composable private fun SecondaryAction(text: String, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), border = BorderStroke(1.dp, LineStrong)) { Text(text, color = TextColor, textAlign = TextAlign.Center) }
}
