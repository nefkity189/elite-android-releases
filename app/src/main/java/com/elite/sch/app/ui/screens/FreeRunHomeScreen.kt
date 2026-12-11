package com.elite.sch.app.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Icon
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.elite.sch.app.data.local.entities.RoutePointEntity
import com.elite.sch.app.tracker.RouteNormalizer
import com.elite.sch.app.tracker.RoutePointCoord
import kotlin.math.roundToInt
import com.elite.sch.app.data.local.entities.WorkoutLogEntity
import com.elite.sch.app.ui.components.EliteButton
import com.elite.sch.app.ui.components.EliteButtonVariant
import com.elite.sch.app.ui.components.EliteDialog
import com.elite.sch.app.ui.components.RunnaTheme
import com.elite.sch.app.ui.components.SwipeToDeleteRow
import com.elite.sch.app.ui.theme.RunnaNumberFont
import com.elite.sch.app.ui.theme.RunnaTextFont
import com.elite.sch.app.ui.theme.rememberReducedMotion
import java.time.Instant
import java.time.LocalDate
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
    onConfirmDeleteHistory: (WorkoutLogEntity) -> Unit = onDeleteHistory,
    onRequestRoutePoints: suspend (Long) -> List<RoutePointEntity> = { emptyList() },
    userName: String = "",
    currentDate: LocalDate = LocalDate.now()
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
    val zone = ZoneId.systemDefault()

    // --- dados da semana (segunda a domingo) a partir do histórico salvo ---
    val sortedLogs = remember(logs) { logs.sortedByDescending { it.finalizadoEm } }
    val logDays = remember(logs) { sortedLogs.map { it to Instant.ofEpochMilli(it.finalizadoEm).atZone(zone).toLocalDate() } }
    val weekDates = remember(currentDate) {
        val monday = currentDate.minusDays((currentDate.dayOfWeek.value - 1).toLong())
        (0..6).map { monday.plusDays(it.toLong()) }
    }
    val runDays = remember(logDays) { logDays.map { it.second }.toSet() }
    val weekLogs = remember(logDays, weekDates) {
        logDays.filter { it.second >= weekDates.first() && it.second <= weekDates.last() }.map { it.first }
    }
    val weekKm = weekLogs.sumOf { it.distanciaMetros } / 1000.0
    val weekMinutes = weekLogs.sumOf { it.duracaoSegundos } / 60
    val headerDate = remember(currentDate) {
        currentDate.format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", locale)).replaceFirstChar { it.uppercase() }
    }
    val greeting = if (userName.isNotBlank()) "Olá, ${userName.trim()}" else "Olá!"

    val onStartClick: () -> Unit = {
        if (hasActiveRun) onResume()
        else if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) startWithGps()
        else permissions.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(RunnaTheme.Background).statusBarsPadding().testTag("free_run_home"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Cabeçalho: data + saudação (mesma linguagem do Hoje com plano)
        item {
            Column {
                Text(headerDate, style = freeUi(13f), color = RunnaTheme.Muted)
                Text(greeting, style = freeNum(32, FontWeight.Bold), color = RunnaTheme.Text,
                    modifier = Modifier.testTag("free_run_greeting"))
            }
        }
        // Faixa da semana: ponto verde nos dias com corrida salva; toque abre a atividade do dia
        item {
            FreeRunWeekStrip(weekDates, runDays, currentDate) { day ->
                logDays.firstOrNull { it.second == day }?.first?.let(onOpenHistory)
            }
        }
        // Cartão principal
        item { FreeRunHeroCard(hasActiveRun = hasActiveRun, onStartClick = onStartClick) }
        // Totais da semana
        item {
            Row(Modifier.fillMaxWidth().testTag("free_run_week_stats"), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FreeRunTile(Modifier.weight(1f)) {
                    Column {
                        Text(if (weekLogs.size == 1) "1 corrida" else "${weekLogs.size} corridas",
                            style = freeNum(22, FontWeight.Bold), color = RunnaTheme.Text)
                        Text("esta semana", style = freeUi(12f), color = RunnaTheme.Muted)
                    }
                }
                FreeRunTile(Modifier.weight(1f)) {
                    Column {
                        Text(String.format(locale, "%.1f km", weekKm), style = freeNum(22, FontWeight.Bold), color = RunnaTheme.Text)
                        Text("$weekMinutes min em movimento", style = freeUi(12f), color = RunnaTheme.Muted)
                    }
                }
            }
        }
        // Histórico
        item {
            Column(Modifier.padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Corridas recentes", style = freeNum(20, FontWeight.Bold), color = RunnaTheme.Text)
                if (logs.isNotEmpty()) {
                    Text("Toque para abrir · segure e arraste para apagar", style = freeUi(12f), color = RunnaTheme.Muted)
                }
            }
        }
        if (logs.isEmpty()) item {
            FreeRunEmptyCard(Modifier.testTag("free_run_empty"))
        }
        items(sortedLogs, key = { it.id }) { log ->
            SwipeToDeleteRow(onDelete = { onDeleteHistory(log) },
                onRequestConfirm = { onConfirmDeleteHistory(log) }, reducedMotion = reducedMotion,
                modifier = if (reducedMotion) Modifier else Modifier.animateItem()) {
            FreeRunHistoryCard(
                log = log,
                dateLabel = Instant.ofEpochMilli(log.finalizadoEm).atZone(ZoneId.systemDefault()).format(dateFormat),
                locale = locale,
                onOpen = { onOpenHistory(log) },
                onRequestRoutePoints = onRequestRoutePoints
            )
            }
        }
        // Backup
        item {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(RunnaTheme.Card)
                    .border(BorderStroke(1.dp, RunnaTheme.Line), RoundedCornerShape(16.dp)).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Proteja seu histórico", style = freeNum(17, FontWeight.Bold), color = RunnaTheme.Text)
                Text("Exporte ou compartilhe um backup em Perfil › Privacidade e dados.", style = freeUi(13f), color = RunnaTheme.Muted)
                EliteButton("Abrir perfil e backup", onOpenProfile, variant = EliteButtonVariant.Secondary,
                    modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

private fun freeNum(size: Int, weight: FontWeight = FontWeight.SemiBold) = TextStyle(
    fontFamily = RunnaNumberFont, fontWeight = weight,
    fontSize = size.sp, lineHeight = (size * 1.08f).sp, fontFeatureSettings = "tnum"
)

private fun freeUi(size: Float, weight: FontWeight = FontWeight.Normal) = TextStyle(
    fontFamily = RunnaTextFont, fontWeight = weight,
    fontSize = size.sp, lineHeight = (size * 1.3f).sp
)

/** Faixa da semana (segunda a domingo): número, letra do dia e ponto; dia de hoje em destaque. */
@Composable
private fun FreeRunWeekStrip(
    weekDates: List<LocalDate>,
    runDays: Set<LocalDate>,
    today: LocalDate,
    onOpenDay: (LocalDate) -> Unit
) {
    val dayLabels = listOf("S", "T", "Q", "Q", "S", "S", "D")
    val dayNames = listOf("Segunda", "Terça", "Quarta", "Quinta", "Sexta", "Sábado", "Domingo")
    Row(Modifier.fillMaxWidth().testTag("free_run_week_strip"), verticalAlignment = Alignment.Top) {
        weekDates.forEachIndexed { index, date ->
            val isToday = date == today
            val hasRun = date in runDays
            val description = dayNames.getOrElse(index) { "" } + (if (isToday) ", hoje" else "") +
                (if (hasRun) ", corrida registrada" else ", sem corrida")
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .semantics(mergeDescendants = true) { contentDescription = description }
                    .then(if (hasRun) Modifier.clickable { onOpenDay(date) } else Modifier)
                    .testTag("free_run_day_${date.dayOfMonth}")
            ) {
                Box(
                    modifier = Modifier.size(34.dp).clip(CircleShape)
                        .then(if (isToday) Modifier.background(RunnaTheme.Teal) else Modifier),
                    contentAlignment = Alignment.Center
                ) {
                    Text("${date.dayOfMonth}", style = freeNum(16),
                        color = if (isToday) RunnaTheme.TealOn else RunnaTheme.Text)
                }
                Spacer(Modifier.height(4.dp))
                Text(dayLabels.getOrElse(index) { "" }, style = freeUi(12f, FontWeight.Medium),
                    color = if (isToday) RunnaTheme.Teal else RunnaTheme.Muted)
                Spacer(Modifier.height(4.dp))
                Box(
                    Modifier.size(if (hasRun) 5.dp else 4.dp).clip(CircleShape)
                        .background(if (hasRun) RunnaTheme.Teal else RunnaTheme.Line)
                )
            }
        }
    }
}

/** Cartão principal da corrida livre: o que ela registra e o botão de começar (ou retomar). */
@Composable
private fun FreeRunHeroCard(hasActiveRun: Boolean, onStartClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(RunnaTheme.Card)
            .border(BorderStroke(1.dp, RunnaTheme.Line), shape).padding(16.dp).testTag("free_run_hero"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(RunnaTheme.Teal.copy(alpha = .16f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.DirectionsRun, contentDescription = null, tint = RunnaTheme.Teal, modifier = Modifier.size(22.dp))
            }
            Column(Modifier.weight(1f)) {
                Text("Corrida livre", style = freeNum(26, FontWeight.Bold), color = RunnaTheme.Text)
                Text("No seu ritmo, sem plano ou distância obrigatória.", style = freeUi(13f), color = RunnaTheme.Muted)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FreeRunChip(Icons.Filled.GpsFixed, "GPS", Modifier.weight(1f))
            FreeRunChip(Icons.Filled.Speed, "Ritmo", Modifier.weight(1f))
            FreeRunChip(Icons.Filled.Timeline, "Percurso", Modifier.weight(1f))
        }
        Text("Tudo fica registrado neste celular.", style = freeUi(12f), color = RunnaTheme.Muted)
        EliteButton(
            text = if (hasActiveRun) "Retomar corrida" else "Começar treino livre",
            onClick = onStartClick,
            modifier = Modifier.fillMaxWidth().testTag("free_run_start")
        )
    }
}

@Composable
private fun FreeRunChip(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier.clip(shape).border(BorderStroke(1.dp, RunnaTheme.Line), shape).padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
    ) {
        Icon(icon, contentDescription = null, tint = RunnaTheme.Teal, modifier = Modifier.size(14.dp))
        Text(label, style = freeUi(12f, FontWeight.Medium), color = RunnaTheme.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun FreeRunTile(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier.clip(shape).background(RunnaTheme.Card).border(BorderStroke(1.dp, RunnaTheme.Line), shape)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) { content() }
}

/** Estado vazio do histórico (antes da primeira corrida salva). */
@Composable
private fun FreeRunEmptyCard(modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier.fillMaxWidth().clip(shape).background(RunnaTheme.Card).border(BorderStroke(1.dp, RunnaTheme.Line), shape).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.size(36.dp).clip(CircleShape).background(RunnaTheme.Teal.copy(alpha = .16f)), contentAlignment = Alignment.Center) {
            Icon(Icons.Default.DirectionsRun, contentDescription = null, tint = RunnaTheme.Teal, modifier = Modifier.size(20.dp))
        }
        Text("Sua primeira corrida aparece aqui depois que você finalizar e salvar o treino.",
            style = freeUi(14f), color = RunnaTheme.Muted, modifier = Modifier.weight(1f))
    }
}

/** Card do histórico: dados à esquerda (km em destaque, tempo e ritmo) e miniatura da rota à direita. */
@Composable
private fun FreeRunHistoryCard(
    log: WorkoutLogEntity,
    dateLabel: String,
    locale: Locale,
    onOpen: () -> Unit,
    onRequestRoutePoints: suspend (Long) -> List<RoutePointEntity>
) {
    val primary = RunnaTheme.Teal
    val muted = RunnaTheme.Muted
    var points by remember(log.workoutId) { mutableStateOf<List<RoutePointEntity>?>(null) }
    val context = LocalContext.current
    var garminSource by remember(log.workoutId) { mutableStateOf<String?>(null) }
    LaunchedEffect(log.workoutId, log.distanciaMetros) {
        points = onRequestRoutePoints(log.workoutId)
        val workout = com.elite.sch.app.data.local.DatabaseProvider.getDatabase("livre", context).workoutDao().getWorkoutById(log.workoutId)
        garminSource = workout?.takeIf { it.resumoEtapa.startsWith("garmin:") || it.resumoEtapa.startsWith("health:") }?.titulo?.substringBeforeLast(" · ")
    }

    val km = log.distanciaMetros / 1000.0
    val time = String.format(locale, "%d:%02d", log.duracaoSegundos / 60, log.duracaoSegundos % 60)
    val pace = if (km > 0.05 && log.duracaoSegundos > 0) {
        val sec = (log.duracaoSegundos / km).roundToInt()
        String.format(locale, "%d:%02d /km", sec / 60, sec % 60)
    } else null

    Surface(shape = RoundedCornerShape(16.dp), color = RunnaTheme.Card, border = BorderStroke(1.dp, RunnaTheme.Line)) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(14.dp)
                .testTag("free_run_history_${log.id}"),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(dateLabel, style = freeUi(13f, FontWeight.Medium), color = muted)
                garminSource?.let { Text(it, style = freeUi(12f), color = muted) }
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(String.format(locale, "%.2f", km), style = freeNum(30, FontWeight.Bold), color = RunnaTheme.Text)
                    Spacer(Modifier.width(4.dp))
                    Text("km", style = freeNum(16, FontWeight.SemiBold), color = muted, modifier = Modifier.padding(bottom = 3.dp))
                }
                Text(listOfNotNull(time, pace).joinToString("  •  "), style = freeUi(13f), color = muted)
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Ver atividade e compartilhar", color = primary, style = freeUi(13f, FontWeight.SemiBold),
                        modifier = Modifier.weight(1f, fill = false))
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = primary, modifier = Modifier.size(18.dp))
                }
            }
            FreeRunRouteThumb(points, Modifier.size(112.dp))
        }
    }
}

/** Miniatura da rota (Canvas puro, mesma normalização do mini mapa das corridas recentes). */
@Composable
private fun FreeRunRouteThumb(points: List<RoutePointEntity>?, modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(14.dp)
    // simplifica e normaliza uma vez só (não a cada desenho)
    val route = remember(points) {
        points?.sortedBy { it.timestampMillis }
            ?.map { RoutePointCoord(it.latitude, it.longitude) }
            ?.let { RouteNormalizer.normalize(RouteNormalizer.simplify(it)) }
    }
    Box(
        modifier.clip(shape).background(Color(0xFF0D0F0A))
            .border(1.dp, RunnaTheme.Line, shape)
            .semantics { contentDescription = "Mapa da rota da corrida" },
        contentAlignment = Alignment.Center
    ) {
        if (route != null && route.size >= 2) {
            Canvas(Modifier.fillMaxSize()) {
                // grade de ruas discreta, só para dar cara de mapa
                val step = 14.dp.toPx()
                var gx = step
                while (gx < size.width) { drawLine(Color.White.copy(alpha = .05f), Offset(gx, 0f), Offset(gx, size.height), 1f); gx += step }
                var gy = step
                while (gy < size.height) { drawLine(Color.White.copy(alpha = .05f), Offset(0f, gy), Offset(size.width, gy), 1f); gy += step }

                val px = RouteNormalizer.toCanvasOffsets(route, size.width, size.height, paddingPx = 16.dp.toPx())
                if (px.size >= 2) {
                    val path = Path().apply {
                        moveTo(px.first().first, px.first().second)
                        for (i in 1 until px.size) lineTo(px[i].first, px[i].second)
                    }
                    val start = Offset(px.first().first, px.first().second)
                    val end = Offset(px.last().first, px.last().second)
                    val endColor = Color(0xFFD12B2B)
                    drawPath(path, primary.copy(alpha = .22f), style = Stroke(9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    // traço sólido: degradê início->fim some quando a corrida é uma volta fechada
                    drawPath(path, primary, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawCircle(Color(0xFF0D0F0A), 6.dp.toPx(), start)
                    drawCircle(primary, 4.dp.toPx(), start)
                    drawCircle(Color(0xFF0D0F0A), 6.dp.toPx(), end)
                    drawCircle(endColor, 4.dp.toPx(), end)
                }
            }
        } else if (points != null) {
            // corrida sem GPS gravado
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Default.DirectionsRun, contentDescription = null, tint = primary.copy(alpha = .8f), modifier = Modifier.size(28.dp))
                Text("Sem rota GPS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
