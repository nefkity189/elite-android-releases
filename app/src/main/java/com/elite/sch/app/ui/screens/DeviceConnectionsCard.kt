package com.elite.sch.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Watch
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.elite.sch.app.service.GarminConnect
import com.elite.sch.app.service.WahooConnect
import com.elite.sch.app.service.HammerheadConnect
import com.elite.sch.app.service.PolarConnect
import com.elite.sch.app.worker.AutomaticWorkoutSync
import com.elite.sch.app.ui.theme.*
import com.elite.sch.app.ui.theme.Card as EliteCard
import com.elite.sch.app.ui.theme.Text as EliteText
import kotlinx.coroutines.launch

@Composable
internal fun DeviceConnectionsCard(onOtherDevices: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var connected by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var checked by remember { mutableStateOf(false) }
    var consent by remember { mutableStateOf(false) }
    var disconnect by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    var authorizationUrl by remember { mutableStateOf<Uri?>(null) }
    var permissions by remember { mutableStateOf(emptySet<String>()) }
    var syncing by remember { mutableStateOf(false) }
    var wahooConnected by remember { mutableStateOf(false) }
    var wahooConsent by remember { mutableStateOf(false) }
    var wahooDisconnect by remember { mutableStateOf(false) }
    var hammerheadConnected by remember { mutableStateOf(false) }
    var hammerheadConsent by remember { mutableStateOf(false) }
    var hammerheadDisconnect by remember { mutableStateOf(false) }
    var polarConnected by remember { mutableStateOf(false) }
    var polarConsent by remember { mutableStateOf(false) }
    var polarDisconnect by remember { mutableStateOf(false) }
    var wahooAutoSend by remember { mutableStateOf(AutomaticWorkoutSync.enabled(context, AutomaticWorkoutSync.WAHOO)) }
    var hammerheadAutoSend by remember { mutableStateOf(AutomaticWorkoutSync.enabled(context, AutomaticWorkoutSync.HAMMERHEAD)) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) refresh++ }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(refresh) {
        loading = true
        try {
            val result = GarminConnect.call("Status")
            connected = result.optBoolean("connected")
            if (connected) authorizationUrl = null
            permissions = result.optJSONArray("permissions")?.let { a -> (0 until a.length()).map { a.getString(it) }.toSet() } ?: emptySet()
            checked = true; message = result.optString("connectionError").takeIf { it.isNotBlank() }
            if (message != null) authorizationUrl = null
        }
        catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (_: Exception) { checked = false; message = "Não foi possível consultar o Garmin. Toque em Tentar novamente." }
        finally { loading = false }
    }
    LaunchedEffect(refresh) { runCatching { WahooConnect.call("Status") }.onSuccess { wahooConnected = it.optBoolean("connected") } }
    LaunchedEffect(refresh) { runCatching { HammerheadConnect.call("Status") }.onSuccess { hammerheadConnected = it.optBoolean("connected") } }
    LaunchedEffect(refresh) { runCatching { PolarConnect.call("Status") }.onSuccess { polarConnected = it.optBoolean("connected") } }
    fun connect() {
        consent = false
        scope.launch {
            loading = true
            try {
                val url = Uri.parse(GarminConnect.call("Connect").getString("url"))
                require(url.scheme == "https" && url.host == "connect.garmin.com" && url.path == "/oauth2Confirm")
                authorizationUrl = url
                // Let Android use Garmin Connect's verified link, or the user's browser.
                context.startActivity(Intent(Intent.ACTION_VIEW, url).addCategory(Intent.CATEGORY_BROWSABLE))
            } catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (e: Exception) { message = e.message ?: "Não foi possível abrir a conexão Garmin. Tente novamente." }
            finally { loading = false }
        }
    }
    if (consent) AlertDialog(onDismissRequest = { consent = false },
        title = { Text("Conectar Garmin Connect") },
        text = { Text("Você será direcionado à Garmin para escolher quais dados compartilhar com o ELITE. A conexão é opcional; você pode revogar o acesso aqui ou na Garmin. Esta conexão não transmite batimentos ao vivo e não importa automaticamente treinos anteriores.") },
        confirmButton = { TextButton(onClick = ::connect) { Text("Continuar para Garmin") } },
        dismissButton = { TextButton(onClick = { consent = false }) { Text("Agora não") } })
    if (disconnect) AlertDialog(onDismissRequest = { disconnect = false }, title = { Text("Desconectar Garmin?") },
        text = { Text("O ELITE revogará o vínculo com a Garmin e removerá as credenciais da conexão. Seus treinos locais não serão apagados.") },
        confirmButton = { TextButton(onClick = {
            disconnect = false
            scope.launch {
                loading = true
                try { GarminConnect.call("Disconnect"); connected = false; authorizationUrl = null; permissions = emptySet(); message = null }
                catch (e: kotlinx.coroutines.CancellationException) { throw e }
                catch (_: Exception) { message = "Não foi possível desconectar. Tente novamente." }
                finally { loading = false }
            }
        }) { Text("Desconectar") } }, dismissButton = { TextButton(onClick = { disconnect = false }) { Text("Cancelar") } })
    if (wahooConsent) AlertDialog(onDismissRequest = { wahooConsent = false }, title = { Text("Conectar Wahoo") },
        text = { Text("Você será direcionado ao Wahoo para autorizar o compartilhamento do perfil e do histórico de treinos com o ELITE. Você pode revogar o acesso nesta tela ou no Wahoo.") },
        confirmButton = { TextButton(onClick = {
            wahooConsent = false
            scope.launch {
                try {
                    val url = Uri.parse(WahooConnect.call("Connect").getString("url"))
                    require(url.scheme == "https" && url.host == "api.wahooligan.com")
                    context.startActivity(Intent(Intent.ACTION_VIEW, url).addCategory(Intent.CATEGORY_BROWSABLE))
                } catch (e: Exception) { message = e.message ?: "Não foi possível abrir o Wahoo." }
            }
        }) { Text("Continuar para Wahoo") } }, dismissButton = { TextButton(onClick = { wahooConsent = false }) { Text("Cancelar") } })
    if (wahooDisconnect) AlertDialog(onDismissRequest = { wahooDisconnect = false }, title = { Text("Desconectar Wahoo?") },
        text = { Text("O ELITE revogará o acesso ao Wahoo. Seus treinos locais não serão apagados.") },
        confirmButton = { TextButton(onClick = {
            wahooDisconnect = false
            scope.launch { runCatching { WahooConnect.call("Disconnect") }.onSuccess { wahooConnected = false }.onFailure { message = it.message } }
        }) { Text("Desconectar") } }, dismissButton = { TextButton(onClick = { wahooDisconnect = false }) { Text("Cancelar") } })
    if (hammerheadConsent) AlertDialog(onDismissRequest = { hammerheadConsent = false }, title = { Text("Conectar Hammerhead") },
        text = { Text("Você será direcionado ao Hammerhead para autorizar o ELITE a ler suas atividades e enviar rotas e treinos. Seus dados só serão acessados com seu consentimento.") },
        confirmButton = { TextButton(onClick = {
            hammerheadConsent = false
            scope.launch {
                try {
                    val url = Uri.parse(HammerheadConnect.call("Connect").getString("url"))
                    require(url.scheme == "https" && url.host == "api.hammerhead.io")
                    context.startActivity(Intent(Intent.ACTION_VIEW, url).addCategory(Intent.CATEGORY_BROWSABLE))
                } catch (e: Exception) { message = e.message ?: "Não foi possível abrir o Hammerhead." }
            }
        }) { Text("Continuar para Hammerhead") } }, dismissButton = { TextButton(onClick = { hammerheadConsent = false }) { Text("Cancelar") } })
    if (hammerheadDisconnect) AlertDialog(onDismissRequest = { hammerheadDisconnect = false }, title = { Text("Desconectar Hammerhead?") },
        text = { Text("O ELITE revogará o vínculo com Hammerhead. A revogação remove do Hammerhead rotas e treinos enviados pelo ELITE; atividades já importadas no ELITE permanecem.") },
        confirmButton = { TextButton(onClick = {
            hammerheadDisconnect = false
            scope.launch { runCatching { HammerheadConnect.call("Disconnect") }.onSuccess { hammerheadConnected = false }.onFailure { message = it.message } }
        }) { Text("Desconectar") } }, dismissButton = { TextButton(onClick = { hammerheadDisconnect = false }) { Text("Cancelar") } })
    if (polarConsent) AlertDialog(onDismissRequest = { polarConsent = false }, title = { Text("Conectar Polar Flow") },
        text = { Text("Você será direcionado ao Polar Flow para autorizar o ELITE a acessar seus dados de exercícios, atividade física, métricas corporais, sono e recuperação. O acesso é opcional e pode ser revogado no Polar Flow ou aqui.") },
        confirmButton = { TextButton(onClick = {
            polarConsent = false
            scope.launch {
                try {
                    val url = Uri.parse(PolarConnect.call("Connect").getString("url"))
                    require(url.scheme == "https" && url.host == "flow.polar.com" && url.path == "/oauth2/authorization")
                    context.startActivity(Intent(Intent.ACTION_VIEW, url).addCategory(Intent.CATEGORY_BROWSABLE))
                } catch (e: Exception) { message = e.message ?: "Não foi possível abrir o Polar Flow." }
            }
        }) { Text("Continuar para Polar") } }, dismissButton = { TextButton(onClick = { polarConsent = false }) { Text("Cancelar") } })
    if (polarDisconnect) AlertDialog(onDismissRequest = { polarDisconnect = false }, title = { Text("Desconectar Polar?") },
        text = { Text("O ELITE removerá o vínculo e o registro de acesso no Polar AccessLink. Os dados locais do ELITE não serão apagados.") },
        confirmButton = { TextButton(onClick = {
            polarDisconnect = false
            scope.launch { runCatching { PolarConnect.call("Disconnect") }.onSuccess { polarConnected = false }.onFailure { message = it.message } }
        }) { Text("Desconectar") } }, dismissButton = { TextButton(onClick = { polarDisconnect = false }) { Text("Cancelar") } })
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Dispositivos", color = EliteText, fontFamily = EliteBodyFont, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Text("Relógios e ciclocomputadores", color = TextMuted, fontSize = 14.sp)
        if (checked && !connected && authorizationUrl != null && !loading) {
            TextButton(onClick = {
                try {
                    val browser = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_BROWSER)
                        .resolveActivity(context.packageManager)
                        ?: throw IllegalStateException("Nenhum navegador disponível.")
                    context.startActivity(Intent(Intent.ACTION_VIEW, authorizationUrl).setPackage(browser.packageName))
                } catch (_: Exception) { message = "Não foi possível abrir o navegador." }
            }) { Text("Garmin não abriu? Usar navegador") }
        }
        Surface(color = EliteCard, shape = RoundedCornerShape(28.dp), border = BorderStroke(1.dp, LineStrong)) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                listOf("Garmin Connect", "Wahoo", "Hammerhead", "Polar").forEachIndexed { index, name ->
                    if (index > 0) HorizontalDivider(color = Line)
                    Row(Modifier.fillMaxWidth().heightIn(min = 88.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(44.dp).background(CardElevated, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Watch, contentDescription = null, tint = Olive, modifier = Modifier.size(24.dp))
                        }
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(name, color = EliteText, fontFamily = EliteBodyFont, fontSize = 16.sp)
                            if (index == 0 && connected || index == 1 && wahooConnected || index == 2 && hammerheadConnected || index == 3 && polarConnected) Text("Conectado", color = Olive, fontSize = 12.sp)
                        }
                        OutlinedButton(onClick = {
                            if (index == 0) { if (!checked) refresh++ else if (connected) disconnect = true else consent = true }
                            else if (index == 1) { if (wahooConnected) wahooDisconnect = true else wahooConsent = true }
                            else if (index == 2) { if (hammerheadConnected) hammerheadDisconnect = true else hammerheadConsent = true }
                            else if (index == 3) { if (polarConnected) polarDisconnect = true else polarConsent = true }
                            else onOtherDevices()
                        }, enabled = (index != 0 && index != 1 && index != 2 && index != 3) || (!loading && !syncing), border = BorderStroke(1.dp, OliveDark),
                            shape = RoundedCornerShape(14.dp), contentPadding = PaddingValues(horizontal = 12.dp), modifier = Modifier.heightIn(min = 48.dp)) {
                            Text(if (index == 1) if (wahooConnected) "Desconectar" else "Conectar" else if (index == 2) if (hammerheadConnected) "Desconectar" else "Conectar" else if (index == 3) if (polarConnected) "Desconectar" else "Conectar" else if (loading) "Aguarde" else if (!checked) "Tentar novamente" else if (connected) "Desconectar" else "Conectar", color = Olive, fontSize = 12.sp)
                        }
                    }
                    if (index == 1 && wahooConnected || index == 2 && hammerheadConnected) {
                        val wahoo = index == 1
                        val automatic = if (wahoo) wahooAutoSend else hammerheadAutoSend
                        Row(Modifier.fillMaxWidth().padding(start = 60.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Enviar treinos", color = EliteText, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                Text("Automático", color = TextMuted, fontSize = 12.sp)
                                Text("Treinos futuros dos planos, inclusive do coach.", color = TextMuted, fontSize = 12.sp)
                            }
                            Switch(checked = automatic, onCheckedChange = { enabled ->
                                if (wahoo) wahooAutoSend = enabled else hammerheadAutoSend = enabled
                                AutomaticWorkoutSync.setEnabled(context, if (wahoo) AutomaticWorkoutSync.WAHOO else AutomaticWorkoutSync.HAMMERHEAD, enabled)
                            }, colors = SwitchDefaults.colors(checkedTrackColor = Olive))
                        }
                    }
                    if (index == 0 && connected) GarminSyncCard(permissions, onBusy = { syncing = it })
                }
            }
        }
        message?.let { Text(it, color = TextMuted, fontSize = 13.sp) }
    }
}
