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
                listOf("Garmin Connect", "Wahoo", "Hammerhead", "Amazfit (Zepp)", "Polar", "Suunto", "Huawei Health", "Outros aparelhos").forEachIndexed { index, name ->
                    if (index > 0) HorizontalDivider(color = Line)
                    Row(Modifier.fillMaxWidth().heightIn(min = 88.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(44.dp).background(CardElevated, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Watch, contentDescription = null, tint = Olive, modifier = Modifier.size(24.dp))
                        }
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(name, color = EliteText, fontFamily = EliteBodyFont, fontSize = 16.sp)
                            if (index == 0 && connected) Text("Conectado", color = Olive, fontSize = 12.sp)
                            if (index > 0) Text("Ver compatibilidade", color = TextMuted, fontSize = 12.sp)
                        }
                        OutlinedButton(onClick = {
                            if (index == 0) { if (!checked) refresh++ else if (connected) disconnect = true else consent = true }
                            else onOtherDevices()
                        }, enabled = index != 0 || (!loading && !syncing), border = BorderStroke(1.dp, OliveDark),
                            shape = RoundedCornerShape(14.dp), contentPadding = PaddingValues(horizontal = 12.dp), modifier = Modifier.heightIn(min = 48.dp)) {
                            Text(if (index > 0) "Ver opções" else if (loading) "Aguarde" else if (!checked) "Tentar novamente" else if (connected) "Desconectar" else "Conectar", color = Olive, fontSize = 12.sp)
                        }
                    }
                    if (index == 0 && connected) GarminSyncCard(permissions, onBusy = { syncing = it })
                }
            }
        }
        message?.let { Text(it, color = TextMuted, fontSize = 13.sp) }
    }
}
