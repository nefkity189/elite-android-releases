package com.elite.sch.app.ui.share.week

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.elite.sch.app.data.local.DatabaseProvider
import com.elite.sch.app.ui.share.video.ShareVideoJobPanel
import com.elite.sch.app.ui.theme.Background
import com.elite.sch.app.ui.theme.CardElevated
import com.elite.sch.app.ui.theme.EliteBodyFont
import com.elite.sch.app.ui.theme.Line
import com.elite.sch.app.ui.theme.Olive
import com.elite.sch.app.ui.theme.OnOlive
import com.elite.sch.app.ui.theme.Text as TextColor
import com.elite.sch.app.ui.theme.TextMuted
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

/**
 * Entrada do vídeo da semana (tela de Progresso): [rememberCompletedWeeks] lê as corridas de todas as modalidades e
 * devolve só semanas já encerradas (segunda a domingo) com corrida; a semana em curso nunca entra.
 * [refreshKey] muda quando surge uma corrida nova, para recarregar.
 */
@Composable
fun rememberCompletedWeeks(refreshKey: Any?): List<WeekSummary> {
    val context = LocalContext.current
    val runs by produceState<List<WeekRunRef>?>(null, refreshKey) { value = ShareWeekExporter.loadRuns(context) }
    return remember(runs) { runs?.let { ShareWeekRules.completedWeeks(it, LocalDate.now()) }.orEmpty() }
}

/** Cartão "Sua semana está pronta". Use só quando [weeks] não estiver vazio. */
@Composable
fun WeekVideoCard(weeks: List<WeekSummary>, athleteName: String?, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    val latest = weeks.firstOrNull() ?: return

    Column(
        modifier = modifier.fillMaxWidth().background(CardElevated, RoundedCornerShape(16.dp)).border(1.dp, Line, RoundedCornerShape(16.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Sua semana está pronta", fontFamily = EliteBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 22.sp, color = TextColor)
        val n = latest.runs.size
        Text(
            "${ShareWeekRules.rangeUi(latest)} · $n ${if (n == 1) "corrida" else "corridas"} · ${ShareWeekRules.fmtKm(latest.km)} km",
            fontFamily = EliteBodyFont, fontSize = 14.sp, lineHeight = 20.sp, color = TextMuted,
        )
        BigButton("Criar vídeo da semana", primary = true, tag = "week_video_open") { open = true }
        if (weeks.size > 1) Text(
            "Também dá para escolher uma semana anterior.", fontFamily = EliteBodyFont, fontSize = 12.sp, lineHeight = 16.sp, color = TextMuted,
        )
    }
    if (open) WeekVideoSheet(weeks, athleteName) { open = false }
}

@Composable
private fun BigButton(label: String, primary: Boolean, tag: String, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxWidth().height(48.dp)
            .background(if (primary) Olive else CardElevated, RoundedCornerShape(12.dp))
            .border(1.dp, if (primary) Olive else Line, RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick).testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontFamily = EliteBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = if (primary) OnOlive else TextColor)
    }
}

/** Tela cheia: escolher a semana, escolher uma foto por corrida (opcional) e gerar. */
@Composable
fun WeekVideoSheet(weeks: List<WeekSummary>, athleteName: String?, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var selected by remember { mutableStateOf(0) }
    val week = weeks[selected.coerceIn(0, weeks.lastIndex)]
    val photos = remember { mutableStateMapOf<String, Uri>() }
    var pendingKey by remember { mutableStateOf<String?>(null) }
    var generating by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        val k = pendingKey; pendingKey = null
        if (uri != null && k != null) photos[k] = uri
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(Background).systemBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Vídeo da semana", fontFamily = EliteBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp, color = TextColor, modifier = Modifier.weight(1f))
                Box(
                    Modifier.heightIn(min = 48.dp).width(72.dp).clickable(role = Role.Button, onClick = onDismiss).testTag("week_video_close"),
                    contentAlignment = Alignment.Center,
                ) { Text("Fechar", fontFamily = EliteBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = TextMuted) }
            }
            if (weeks.size > 1) {
                LazyRow(modifier = Modifier.padding(top = 8.dp), contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(weeks.size) { i ->
                        val w = weeks[i]; val on = i == selected
                        Column(
                            Modifier.clip(RoundedCornerShape(12.dp)).background(if (on) Olive else CardElevated)
                                .border(1.dp, if (on) Olive else Line, RoundedCornerShape(12.dp))
                                .clickable(role = Role.Tab) { selected = i }.padding(horizontal = 14.dp, vertical = 10.dp)
                                .testTag("week_chip_$i"),
                        ) {
                            Text(ShareWeekRules.rangeUi(w), fontFamily = EliteBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = if (on) OnOlive else TextColor)
                            Text("${w.runs.size} ${if (w.runs.size == 1) "corrida" else "corridas"} · ${ShareWeekRules.fmtKm(w.km)} km", fontFamily = EliteBodyFont, fontSize = 12.sp, color = if (on) OnOlive else TextMuted)
                        }
                    }
                }
            }
            Text(
                "Escolha uma foto para cada corrida. Sem foto, o cartão mostra o mapa do percurso.",
                fontFamily = EliteBodyFont, fontSize = 14.sp, lineHeight = 20.sp, color = TextMuted, modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            )
            val cards = remember(week) { ShareWeekRules.cardRuns(week) }
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(cards, key = { it.key }) { run ->
                    RunPhotoRow(run, photos[run.key],
                        onPick = { pendingKey = run.key; picker.launch("image/*") },
                        onRemove = { photos.remove(run.key) })
                }
                if (week.runs.size > cards.size) item {
                    Text("Só as ${cards.size} corridas mais longas entram nos cartões; todas contam no total de km.", fontFamily = EliteBodyFont, fontSize = 12.sp, lineHeight = 16.sp, color = TextMuted, modifier = Modifier.padding(vertical = 4.dp))
                }
            }
            Box(Modifier.padding(16.dp)) { BigButton("Gerar vídeo", primary = true, tag = "week_video_generate") { generating = true } }
        }
    }
    if (generating) {
        ShareVideoJobPanel(ShareWeekExporter.shareText(week, ShareWeekRules.cardRuns(week).any { photos[it.key] == null }), { generating = false }) { onProgress, isCancelled ->
            ShareWeekExporter.generate(context, week, photos.toMap(), athleteName, onProgress, isCancelled)
        }
    }
}

@Composable
private fun RunPhotoRow(run: WeekRunRef, photo: Uri?, onPick: () -> Unit, onRemove: () -> Unit) {
    val context = LocalContext.current
    val thumb by produceState<ImageBitmap?>(null, photo) {
        value = if (photo == null) null else withContext(Dispatchers.IO) { ShareWeekExporter.decodeThumb(context, photo)?.asImageBitmap() }
    }
    val date = run.date()
    val pace = run.paceSeconds ?: if (run.distanceMeters > 0) run.seconds / (run.distanceMeters / 1000.0) else null
    Row(
        Modifier.fillMaxWidth().background(CardElevated, RoundedCornerShape(14.dp)).border(1.dp, Line, RoundedCornerShape(14.dp)).padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(width = 60.dp, height = 80.dp).clip(RoundedCornerShape(8.dp)).background(Background).border(1.dp, Line, RoundedCornerShape(8.dp))
                .clickable(role = Role.Button, onClick = onPick)
                .semantics { contentDescription = if (photo == null) "Escolher foto da corrida de ${ShareWeekRules.dayLabel(date)}" else "Trocar foto da corrida de ${ShareWeekRules.dayLabel(date)}" },
            contentAlignment = Alignment.Center,
        ) {
            val t = thumb
            if (t != null) Image(t, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            else Text("Mapa", fontFamily = EliteBodyFont, fontSize = 12.sp, color = TextMuted)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("${ShareWeekRules.dayLabel(date)} · ${ShareWeekRules.fmtKm(run.distanceMeters / 1000.0)} km", fontFamily = EliteBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp, color = TextColor)
            Text("${ShareWeekRules.fmtDuration(run.seconds)} · ${ShareWeekRules.fmtPace(pace)}", fontFamily = EliteBodyFont, fontSize = 13.sp, lineHeight = 18.sp, color = TextMuted)
            Text(DatabaseProvider.title(run.modality), fontFamily = EliteBodyFont, fontSize = 12.sp, lineHeight = 16.sp, color = TextMuted)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.heightIn(min = 40.dp).clickable(role = Role.Button, onClick = onPick).padding(end = 12.dp), contentAlignment = Alignment.CenterStart) {
                    Text(if (photo == null) "Escolher foto" else "Trocar foto", fontFamily = EliteBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = Olive)
                }
                if (photo != null) Box(Modifier.heightIn(min = 40.dp).clickable(role = Role.Button, onClick = onRemove), contentAlignment = Alignment.CenterStart) {
                    Text("Remover", fontFamily = EliteBodyFont, fontSize = 14.sp, color = TextMuted)
                }
            }
        }
    }
}
