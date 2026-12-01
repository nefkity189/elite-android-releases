package com.elite.sch.app.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.health.connect.client.PermissionController
import com.elite.sch.app.service.WatchHeartRate
import com.elite.sch.app.service.WatchHeartState
import com.elite.sch.app.service.WatchHeartSummary
import com.elite.sch.app.ui.components.EliteCard
import com.elite.sch.app.ui.theme.Amber
import com.elite.sch.app.ui.theme.EliteDisplayFont
import com.elite.sch.app.ui.theme.LineStrong
import com.elite.sch.app.ui.theme.OnOlive
import com.elite.sch.app.ui.theme.Olive
import com.elite.sch.app.ui.theme.OliveDark
import com.elite.sch.app.ui.theme.OliveSoft
import com.elite.sch.app.ui.theme.Red
import com.elite.sch.app.ui.theme.StepRest
import com.elite.sch.app.ui.theme.Text as TextColor
import com.elite.sch.app.ui.theme.TextMuted

/**
 * Batimentos de uma corrida lidos do Health Connect (gravados pelo relógio).
 * Janela de tempo = início e fim da corrida.
 */
@Composable
fun WatchHeartRateCard(startMillis: Long, endMillis: Long, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var reload by remember { mutableIntStateOf(0) }
    var state by remember { mutableStateOf<WatchHeartState>(WatchHeartState.Loading) }
    val maxHeartRate = remember {
        context.getSharedPreferences("health_settings", Context.MODE_PRIVATE).getInt("maxHeartRate", 190).coerceIn(140, 220)
    }
    val launcher = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) { reload++ }
    LaunchedEffect(startMillis, endMillis, reload) {
        state = WatchHeartState.Loading
        state = WatchHeartRate.load(context, startMillis, endMillis, maxHeartRate)
    }
    val current = state
    if (current == WatchHeartState.Hidden) return

    EliteCard(modifier = modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Batimentos do relógio", color = TextColor, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
            when (current) {
                WatchHeartState.Loading -> Muted("Buscando no Health Connect...")
                WatchHeartState.NeedsPermission -> {
                    Muted("Para ver os batimentos desta corrida, permita que o ELITE leia a frequência cardíaca no Health Connect.")
                    Primary("Permitir leitura de batimentos") { launcher.launch(setOf(WatchHeartRate.readPermission)) }
                }
                WatchHeartState.UpdateRequired -> {
                    Muted("Atualize o app Health Connect na Play Store para ver os batimentos.")
                    Primary("Atualizar Health Connect") {
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=com.google.android.apps.healthdata"))) }
                    }
                }
                WatchHeartState.NoData -> {
                    Muted("Nenhum batimento encontrado nesta corrida. O relógio precisa sincronizar com o app dele (como o Garmin Connect) e esse app precisa enviar os dados ao Health Connect. Pode levar alguns minutos.")
                    Secondary("Buscar de novo") { reload++ }
                }
                WatchHeartState.Error -> {
                    Muted("Não foi possível ler o Health Connect agora.")
                    Secondary("Tentar de novo") { reload++ }
                }
                is WatchHeartState.Ready -> ReadyContent(current.summary)
                WatchHeartState.Hidden -> Unit
            }
        }
    }
}

@Composable
private fun ReadyContent(summary: WatchHeartSummary) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        Stat("${summary.avg}", "Média (bpm)")
        Stat("${summary.min}", "Mínima")
        Stat("${summary.max}", "Máxima")
    }
    val colors = listOf(StepRest, OliveDark, Olive, Amber, Red)
    val labels = listOf("Zona 1, leve", "Zona 2, base", "Zona 3, moderada", "Zona 4, forte", "Zona 5, máxima")
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        summary.zoneShare.forEachIndexed { index, share ->
            Row(Modifier.fillMaxWidth().heightIn(min = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(labels[index], color = TextColor, fontSize = 12.sp, modifier = Modifier.weight(1.5f))
                Box(Modifier.weight(1.4f).height(8.dp).background(OliveSoft, CircleShape)) {
                    if (share > 0f) Box(Modifier.fillMaxWidth(share.coerceIn(0.03f, 1f)).height(8.dp).background(colors[index], CircleShape))
                }
                Text("${(share * 100).toInt()}%", color = TextMuted, fontSize = 12.sp, textAlign = TextAlign.End, modifier = Modifier.weight(0.5f))
            }
        }
    }
    Muted(buildString {
        append("Calculado a partir de ${summary.samples} medições")
        summary.source?.let { append(" de $it") }
        append(". As zonas usam a sua frequência máxima.")
    })
}

@Composable
private fun Stat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = TextColor, fontFamily = EliteDisplayFont, fontWeight = FontWeight.SemiBold, fontSize = 30.sp)
        Text(label, color = TextMuted, fontSize = 12.sp)
    }
}

@Composable
private fun Muted(text: String) = Text(text, color = TextMuted, fontSize = 13.sp, lineHeight = 19.sp)

@Composable
private fun Primary(text: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Olive, contentColor = OnOlive)
    ) { Text(text, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center) }
}

@Composable
private fun Secondary(text: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, LineStrong)
    ) { Text(text, color = TextColor, textAlign = TextAlign.Center) }
}
