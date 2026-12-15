package com.elite.sch.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material3.IconButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.elite.sch.app.data.local.entities.RoutePointEntity
import com.elite.sch.app.data.local.entities.WorkoutEntity
import com.elite.sch.app.data.local.entities.WorkoutLogEntity
import com.elite.sch.app.tracker.PaceCalculator
import com.elite.sch.app.tracker.ProgressStatsCalculator
import com.elite.sch.app.tracker.RouteNormalizer
import com.elite.sch.app.tracker.RoutePointCoord
import com.elite.sch.app.ui.components.EliteButton
import com.elite.sch.app.ui.components.EliteButtonVariant
import com.elite.sch.app.ui.components.EliteCard
import com.elite.sch.app.ui.components.EliteTopBar
import com.elite.sch.app.ui.components.SwipeToDeleteRow
import com.elite.sch.app.ui.theme.rememberReducedMotion
import com.elite.sch.app.ui.components.ProgressRing
import com.elite.sch.app.ui.theme.EliteChartColors
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import com.elite.sch.app.ui.theme.Background
import com.elite.sch.app.ui.theme.Card as CardColor
import com.elite.sch.app.ui.theme.Text
import com.elite.sch.app.ui.theme.TextMuted
import com.elite.sch.app.ui.theme.EliteSpacing
import com.elite.sch.app.ui.theme.Olive
import com.elite.sch.app.ui.theme.Red
import com.elite.sch.app.ui.theme.RedSoft
import com.elite.sch.app.ui.theme.Brass
import com.elite.sch.app.ui.theme.LineStrong
import com.elite.sch.app.ui.theme.CardElevated
import com.elite.sch.app.ui.theme.Text as TextColor
import com.elite.sch.app.ui.theme.OliveSoft
import com.elite.sch.app.ui.theme.EliteDisplayFont
import com.elite.sch.app.ui.theme.OliveDark
import com.elite.sch.app.ui.theme.OnOlive

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgressScreen(
    workouts: List<WorkoutEntity> = emptyList(),
    logs: List<WorkoutLogEntity> = emptyList(),
    currentDate: LocalDate = LocalDate.now(),
    onSaveAnotacoes: (logId: Long, anotacoes: String) -> Unit = { _, _ -> },
    onRequestRoutePoints: suspend (workoutId: Long) -> List<RoutePointEntity> = { emptyList() },
    onViewTodayClick: () -> Unit = {},
    onViewRunDetail: (WorkoutLogEntity, WorkoutEntity?) -> Unit = { _, _ -> },
    onDeleteHistory: (WorkoutLogEntity) -> Unit = {},
    onConfirmDeleteHistory: (WorkoutLogEntity) -> Unit = onDeleteHistory,
    athleteName: String? = null,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotion()
    val completedWeeks = com.elite.sch.app.ui.share.week.rememberCompletedWeeks(logs.size)
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Background)
            .padding(horizontal = EliteSpacing.xl)
            .testTag("screen_progress"),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top bar (aba principal: sem seta de voltar)
        EliteTopBar(
            title = "Progresso",
            titleStyle = MaterialTheme.typography.headlineMedium,
            onBack = null,
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
        )

        val weekStats = remember(workouts, logs, currentDate) {
            ProgressStatsCalculator.calculateCurrentWeekStats(workouts, logs, currentDate)
        }
        val streak = remember(workouts, currentDate) {
            ProgressStatsCalculator.calculateWeeklyStreak(workouts, currentDate)
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(EliteSpacing.lg)
        ) {
            // 1. Cartão Hero da semana com ProgressRing de 140 dp
            item {
                CurrentWeekSummaryCard(
                    stats = weekStats,
                    streakWeeks = streak
                )
            }

            // 1b. Vídeo da semana: só aparece quando há uma semana encerrada com corrida
            if (completedWeeks.isNotEmpty()) {
                item {
                    com.elite.sch.app.ui.share.week.WeekVideoCard(weeks = completedWeeks, athleteName = athleteName)
                }
            }

            // 2. Gráfico de Evolução (Distância & Ritmo por corrida)
            if (logs.isNotEmpty()) {
                item {
                    EvolutionChartCard(logs = logs)
                }
            }

            // 3. Marcos Opcionais Calculados da UI
            item {
                MilestonesCard(logs = logs)
            }

            // 4. Cabeçalho da Lista de Corridas
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = EliteSpacing.xs),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Histórico de Corridas",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextColor
                    )
                    if (logs.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(100.dp),
                            color = CardElevated
                        ) {
                            Text(
                                text = "${logs.size} ${if (logs.size == 1) "corrida" else "corridas"}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = TextColor,
                                modifier = Modifier.padding(horizontal = EliteSpacing.md, vertical = EliteSpacing.xs)
                            )
                        }
                    }
                }
                Text("Segure uma corrida e arraste para o lado para apagar.",
                    style = MaterialTheme.typography.bodySmall, color = TextMuted)
            }

            // 5. ESTADO VAZIO ou LISTA DE CORRIDAS
            if (logs.isEmpty()) {
                item {
                    EmptyRunsCard(onViewTodayClick = onViewTodayClick)
                }
            } else {
                items(logs, key = { it.id }) { log ->
                    val workout = remember(log.workoutId, workouts) {
                        workouts.find { it.id == log.workoutId }
                    }
                    SwipeToDeleteRow(onDelete = { onDeleteHistory(log) },
                        onRequestConfirm = { onConfirmDeleteHistory(log) }, reducedMotion = reducedMotion,
                        modifier = if (reducedMotion) Modifier else Modifier.animateItem()) {
                    CompletedRunCard(
                        log = log,
                        workout = workout,
                        onRequestRoutePoints = onRequestRoutePoints,
                        onClick = {
                            onViewRunDetail(log, workout)
                        }
                    )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(EliteSpacing.xxl))
            }
        }
    }
}

/**
 * 1. Cartão Hero da semana: ProgressRing de 140 dp + 3 métricas
 */
@Composable
private fun CurrentWeekSummaryCard(
    stats: com.elite.sch.app.tracker.CurrentWeekStats,
    streakWeeks: Int
) {
    EliteCard(
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_current_week_summary")
    ) {
        Column(
            modifier = Modifier.padding(EliteSpacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Resumo da Semana",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                // Sequência de semanas (streak)
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = if (streakWeeks > 0) EliteChartColors.StreakContainer else MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = EliteSpacing.md, vertical = EliteSpacing.xs)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalFireDepartment,
                            contentDescription = null,
                            tint = if (streakWeeks > 0) EliteChartColors.StreakContent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(EliteSpacing.xs))
                        Text(
                            text = if (streakWeeks == 1) "1 semana" else "$streakWeeks semanas",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (streakWeeks > 0) EliteChartColors.StreakContent else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(EliteSpacing.xl))

            // ProgressRing de 140 dp
            val progress = if (stats.totalWorkoutsPlanned > 0) {
                stats.completedWorkoutsCount.toFloat() / stats.totalWorkoutsPlanned.toFloat()
            } else {
                0f
            }

            ProgressRing(
                progress = progress,
                gradient = Brush.linearGradient(listOf(Olive, EliteChartColors.RingTurquoiseEnd)),
                valueText = "${stats.completedWorkoutsCount}/${stats.totalWorkoutsPlanned}",
                labelText = "treinos",
                modifier = Modifier.size(140.dp)
            )

            Spacer(modifier = Modifier.height(EliteSpacing.xxl))

            // 3 colunas de métricas: Treinos, Tempo total, Distância total
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                SummaryMetricItem(
                    label = "Treinos",
                    value = stats.completedWorkoutsCount.toString(),
                    unit = if (stats.completedWorkoutsCount == 1) "concluído" else "concluídos"
                )

                SummaryMetricItem(
                    label = "Tempo total",
                    value = formatDuration(stats.totalDurationSeconds),
                    unit = if (stats.totalDurationSeconds < 3600) "min:seg" else "horas"
                )

                SummaryMetricItem(
                    label = "Distância",
                    value = formatDistance(stats.totalDistanceMeters),
                    unit = "km"
                )
            }
        }
    }
}

@Composable
private fun SummaryMetricItem(
    label: String,
    value: String,
    unit: String
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            color = TextColor
        )
        Text(
            text = unit,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * 2. Evolução (layout v2): barras das últimas corridas, uma métrica por vez (Distância ou Ritmo),
 *    corrida selecionada em destaque com a diferença para a corrida anterior.
 *    Com poucas corridas, mostra "barras fantasma" para as próximas e uma dica.
 */
private enum class EvolutionMetric { DISTANCE, PACE }

private const val EVOLUTION_MAX_RUNS = 7
private const val EVOLUTION_MIN_SLOTS = 5

@Composable
private fun EvolutionChartCard(
    logs: List<WorkoutLogEntity>
) {
    val recentLogs = remember(logs) {
        logs.take(EVOLUTION_MAX_RUNS).reversed() // mais antigas à esquerda, mais recente à direita
    }
    var metric by remember { mutableStateOf(EvolutionMetric.DISTANCE) }
    var selectedIndex by remember(recentLogs) { mutableStateOf(recentLogs.lastIndex) }
    val reducedMotion = rememberReducedMotion()

    val summaryText = remember(recentLogs) {
        if (recentLogs.size < 2) "Evolução do seu ritmo e distância por corrida."
        else "Evolução das últimas ${recentLogs.size} corridas registradas."
    }

    // Valor de cada corrida na métrica escolhida (null = sem dado, ex.: menos de 100 m)
    val values: List<Double?> = remember(recentLogs, metric) {
        recentLogs.map { log ->
            when (metric) {
                EvolutionMetric.DISTANCE -> log.distanciaMetros / 1000.0
                EvolutionMetric.PACE -> log.ritmoMedioSegundos
            }
        }
    }
    // Altura relativa das barras (0..1). Ritmo: quanto mais rápido, mais alta a barra.
    val fractions: List<Float> = remember(values, metric) {
        when (metric) {
            EvolutionMetric.DISTANCE -> {
                val maxKm = (values.filterNotNull().maxOrNull() ?: 1.0).coerceAtLeast(1.0)
                values.map { v -> if (v == null) 0f else (v / maxKm).toFloat().coerceIn(0.06f, 1f) }
            }
            EvolutionMetric.PACE -> {
                val speeds = values.map { v -> if (v == null || v <= 0.0) null else 1.0 / v }
                val minS = speeds.filterNotNull().minOrNull()
                val maxS = speeds.filterNotNull().maxOrNull()
                speeds.map { sp ->
                    when {
                        sp == null || minS == null || maxS == null -> 0f
                        maxS - minS < 1e-9 -> 0.6f
                        else -> (0.25 + 0.75 * (sp - minS) / (maxS - minS)).toFloat()
                    }
                }
            }
        }
    }

    EliteCard(
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = summaryText }
            .testTag("card_evolution_chart")
    ) {
        Column(modifier = Modifier.padding(EliteSpacing.lg)) {
            // Título + seletor Distância | Ritmo
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Sua evolução",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextColor
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(100.dp))
                        .background(CardElevated)
                        .padding(3.dp)
                        .testTag("evolution_metric_toggle")
                ) {
                    EvolutionToggleOption("Distância", metric == EvolutionMetric.DISTANCE) { metric = EvolutionMetric.DISTANCE }
                    EvolutionToggleOption("Ritmo", metric == EvolutionMetric.PACE) { metric = EvolutionMetric.PACE }
                }
            }

            Spacer(modifier = Modifier.height(EliteSpacing.lg))

            // Destaque da corrida selecionada
            val selLog = recentLogs.getOrNull(selectedIndex)
            val selValue = values.getOrNull(selectedIndex)
            val prevValue = values.getOrNull(selectedIndex - 1)
            if (selLog != null) {
                Row(
                    modifier = Modifier.fillMaxWidth().testTag("evolution_highlight"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = evolutionValueText(metric, selValue),
                                fontFamily = EliteDisplayFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 34.sp,
                                lineHeight = 36.sp,
                                color = TextColor,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (metric == EvolutionMetric.DISTANCE) "km" else "/km",
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextMuted,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                        Text(
                            text = "Corrida de ${evolutionDate(selLog.finalizadoEm)}",
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            color = TextMuted
                        )
                    }
                    EvolutionDeltaChip(metric = metric, current = selValue, previous = prevValue, hasPrevious = selectedIndex > 0)
                }
                Spacer(modifier = Modifier.height(EliteSpacing.lg))
            }

            // Barras
            val totalSlots = maxOf(recentLogs.size, EVOLUTION_MIN_SLOTS)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(168.dp)
                    .testTag("chart_evolution_bars"),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (i in 0 until totalSlots) {
                    val log = recentLogs.getOrNull(i)
                    if (log == null) {
                        // Barra fantasma: lugar da próxima corrida
                        Column(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                                Box(
                                    modifier = Modifier
                                        .width(28.dp)
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(LineStrong)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(text = " ", fontSize = 11.sp, lineHeight = 14.sp)
                        }
                    } else {
                        val selected = i == selectedIndex
                        val animated by animateFloatAsState(
                            targetValue = fractions[i],
                            animationSpec = tween(durationMillis = if (reducedMotion) 0 else 350),
                            label = "evolutionBar$i"
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { selectedIndex = i },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = evolutionValueText(metric, values[i]),
                                        fontSize = 11.sp,
                                        lineHeight = 14.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) TextColor else TextMuted,
                                        maxLines = 1,
                                        style = TextStyle(fontFeatureSettings = "tnum")
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .width(28.dp)
                                            .height((110.dp * animated).coerceAtLeast(4.dp))
                                            .clip(RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp, bottomStart = 2.dp, bottomEnd = 2.dp))
                                            .background(if (selected) Olive else Olive.copy(alpha = 0.35f))
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = evolutionDate(log.finalizadoEm),
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                color = if (selected) TextColor else TextMuted,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Dica / legenda
            val hint = when {
                recentLogs.size < 2 -> "Faça mais uma corrida para acompanhar sua evolução."
                metric == EvolutionMetric.PACE -> "Barras mais altas = ritmo mais rápido. Toque numa barra; a seta compara com a corrida anterior."
                else -> "Toque numa barra para ver a corrida; a seta compara com a anterior."
            }
            Spacer(modifier = Modifier.height(EliteSpacing.md))
            Text(text = hint, fontSize = 12.sp, lineHeight = 16.sp, color = TextMuted, modifier = Modifier.testTag("evolution_hint"))
        }
    }
}

@Composable
private fun EvolutionToggleOption(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(100.dp))
            .background(if (selected) OliveSoft else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) Olive else TextMuted,
            maxLines = 1
        )
    }
}

/** Diferença da corrida selecionada para a anterior (verde = melhorou; neutro = piorou ou igual). */
@Composable
private fun EvolutionDeltaChip(metric: EvolutionMetric, current: Double?, previous: Double?, hasPrevious: Boolean) {
    var text = "Primeira corrida"
    var improved: Boolean? = null // null = neutro sem seta
    var up = true
    if (hasPrevious && current != null && previous != null) {
        when (metric) {
            EvolutionMetric.DISTANCE -> {
                val diffKm = current - previous
                if (kotlin.math.abs(diffKm) < 0.005) {
                    text = "Igual à anterior"
                } else {
                    up = diffKm > 0
                    improved = diffKm > 0
                    text = String.format(java.util.Locale.forLanguageTag("pt-BR"), "%.2f km %s", kotlin.math.abs(diffKm), if (diffKm > 0) "a mais" else "a menos")
                }
            }
            EvolutionMetric.PACE -> {
                val diffSec = Math.round(current - previous).toInt() // negativo = mais rápido
                if (diffSec == 0) {
                    text = "Igual à anterior"
                } else {
                    up = diffSec < 0
                    improved = diffSec < 0
                    text = "${kotlin.math.abs(diffSec)} s/km ${if (diffSec < 0) "mais rápido" else "mais lento"}"
                }
            }
        }
    } else if (hasPrevious) {
        text = "Sem comparação"
    }
    val tint = if (improved == true) Olive else TextMuted
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(100.dp))
            .background(if (improved == true) OliveSoft else CardElevated)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("evolution_delta"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (improved != null) {
            Icon(
                imageVector = if (up) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
        }
        Text(text = text, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, color = tint, maxLines = 1)
    }
}

private fun evolutionValueText(metric: EvolutionMetric, value: Double?): String = when (metric) {
    EvolutionMetric.DISTANCE -> if (value == null) "--" else String.format(java.util.Locale.forLanguageTag("pt-BR"), "%.2f", value)
    EvolutionMetric.PACE -> PaceCalculator.formatPace(value)
}

private fun evolutionDate(millis: Long): String =
    java.time.Instant.ofEpochMilli(millis)
        .atZone(java.time.ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("dd/MM"))

/**
 * 3. Conquistas (layout v2): grade 2x2 sempre visível (sem rolagem lateral), com barra de progresso
 *    nas que ainda não foram conquistadas e contador "X de 4".
 */
@Composable
private fun MilestonesCard(
    logs: List<WorkoutLogEntity>
) {
    val totalKm = logs.sumOf { it.distanciaMetros } / 1000.0
    val maxSingleRunKm = (logs.maxOfOrNull { it.distanciaMetros } ?: 0.0) / 1000.0
    val bestForOneKm = maxOf(maxSingleRunKm, totalKm)

    val milestones = listOf(
        MilestoneItem("Primeira corrida", "Concluir 1 corrida", logs.isNotEmpty(),
            progress = if (logs.isNotEmpty()) 1f else 0f, progressText = "0 de 1 corrida"),
        MilestoneItem("1 km", "Percorrer 1 km", bestForOneKm >= 1.0,
            progress = (bestForOneKm / 1.0).toFloat().coerceIn(0f, 1f), progressText = milestoneProgress(bestForOneKm, 1)),
        MilestoneItem("3 km", "Correr 3 km em uma corrida", maxSingleRunKm >= 3.0,
            progress = (maxSingleRunKm / 3.0).toFloat().coerceIn(0f, 1f), progressText = milestoneProgress(maxSingleRunKm, 3)),
        MilestoneItem("5 km", "Correr 5 km em uma corrida", maxSingleRunKm >= 5.0,
            progress = (maxSingleRunKm / 5.0).toFloat().coerceIn(0f, 1f), progressText = milestoneProgress(maxSingleRunKm, 5))
    )
    val achievedCount = milestones.count { it.achieved }

    EliteCard(
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_milestones")
    ) {
        Column(modifier = Modifier.padding(EliteSpacing.lg)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint = Brass,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Conquistas",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextColor
                    )
                }
                Surface(shape = RoundedCornerShape(100.dp), color = CardElevated) {
                    Text(
                        text = "$achievedCount de ${milestones.size}",
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            milestones.chunked(2).forEachIndexed { rowIndex, rowItems ->
                if (rowIndex > 0) Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { item ->
                        MilestoneTile(item = item, modifier = Modifier.weight(1f).fillMaxHeight())
                    }
                    if (rowItems.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun MilestoneTile(item: MilestoneItem, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (item.achieved) OliveSoft else CardElevated.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, if (item.achieved) Olive.copy(alpha = 0.5f) else LineStrong),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp).heightIn(min = 76.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(if (item.achieved) Olive else CardElevated),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (item.achieved) Icons.Default.Check else Icons.Default.Lock,
                        contentDescription = if (item.achieved) "Conquistada" else "Bloqueada",
                        tint = if (item.achieved) OnOlive else TextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = item.title,
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (item.achieved) TextColor else TextMuted,
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = item.subtitle,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = TextMuted
            )
            if (!item.achieved) {
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(LineStrong)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(item.progress.coerceIn(0f, 1f))
                            .fillMaxHeight()
                            .background(Olive)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = item.progressText, fontSize = 11.sp, lineHeight = 14.sp, color = TextMuted, maxLines = 1)
            }
        }
    }
}

private fun milestoneProgress(currentKm: Double, targetKm: Int): String =
    String.format(java.util.Locale.forLanguageTag("pt-BR"), "%.1f de %d km", currentKm.coerceAtMost(targetKm.toDouble()), targetKm)

private data class MilestoneItem(
    val title: String,
    val subtitle: String,
    val achieved: Boolean,
    val progress: Float,
    val progressText: String
)

/**
 * 4. Estado Vazio motivador com CTA para a aba Hoje
 */
@Composable
private fun EmptyRunsCard(
    onViewTodayClick: () -> Unit = {}
) {
    EliteCard(
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("empty_runs_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(EliteSpacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = CircleShape,
                color = CardElevated.copy(alpha = 0.5f),
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.DirectionsRun,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Suas corridas aparecem aqui depois do primeiro treino",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Complete seu primeiro treino para acompanhar distância, ritmo e evolução no gráfico.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(20.dp))

            EliteButton(
                text = "Ir para o treino de hoje",
                onClick = onViewTodayClick,
                variant = EliteButtonVariant.Primary,
                modifier = Modifier.testTag("btn_ir_treino_hoje")
            )
        }
    }
}

/**
 * 5. Lista de corridas compacta
 */
@Composable
private fun CompletedRunCard(
    log: WorkoutLogEntity,
    workout: WorkoutEntity?,
    onRequestRoutePoints: suspend (workoutId: Long) -> List<RoutePointEntity>,
    onClick: () -> Unit
) {
    var routePoints by remember { mutableStateOf<List<RoutePointEntity>>(emptyList()) }

    LaunchedEffect(log.workoutId) {
        routePoints = onRequestRoutePoints(log.workoutId)
    }

    val dateText = remember(workout?.data, log.finalizadoEm) {
        if (!workout?.data.isNullOrBlank()) {
            try {
                val d = LocalDate.parse(workout?.data)
                d.format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMM", Locale.forLanguageTag("pt-BR"))).replaceFirstChar { it.uppercase() }
            } catch (_: Exception) {
                workout?.data ?: ""
            }
        } else {
            "Treino Concluído"
        }
    }

    val workoutTitle = workout?.titulo ?: "Treino de Corrida"

    EliteCard(
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("run_card_${log.id}")
    ) {
        Column(modifier = Modifier.padding(EliteSpacing.lg)) {
            // Cabeçalho: data, título e mini-rota
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextColor,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = workoutTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                // Mini traçado da rota em Canvas se houver pontos
                if (routePoints.size >= 2) {
                    val primaryColor = MaterialTheme.colorScheme.primary
                    Box(
                        modifier = Modifier
                            .size(width = 52.dp, height = 36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                            val coords = routePoints.map { RoutePointCoord(it.latitude, it.longitude) }
                            val normalized = RouteNormalizer.normalize(coords)
                            val canvasOffsets = RouteNormalizer.toCanvasOffsets(
                                normalizedPoints = normalized,
                                widthPx = size.width,
                                heightPx = size.height,
                                paddingPx = 4f
                            )
                            if (canvasOffsets.size >= 2) {
                                val path = Path()
                                path.moveTo(canvasOffsets.first().first, canvasOffsets.first().second)
                                for (i in 1 until canvasOffsets.size) {
                                    path.lineTo(canvasOffsets[i].first, canvasOffsets[i].second)
                                }
                                drawPath(
                                    path = path,
                                    color = primaryColor,
                                    style = Stroke(
                                        width = 2.dp.toPx(),
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                }

                IconButton(
                    onClick = onClick,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("run_card_arrow_${log.id}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(OliveSoft, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Ver detalhes da corrida",
                            tint = Olive,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(10.dp))

            // Linha com 4 métricas compactas: tempo, distância, ritmo médio, esforço
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricColumn(
                    label = "Tempo",
                    value = formatDuration(log.duracaoSegundos)
                )

                MetricColumn(
                    label = "Distância",
                    value = "${formatDistance(log.distanciaMetros)} km"
                )

                MetricColumn(
                    label = "Ritmo",
                    value = PaceCalculator.formatPace(log.ritmoMedioSegundos) + if (log.ritmoMedioSegundos != null) " /km" else ""
                )

                MetricColumn(
                    label = "Esforço",
                    value = "${log.esforcoPercebido}/10"
                )
            }

            // Anotações existentes
            if (!log.anotacoes.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.EditNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = log.anotacoes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricColumn(
    label: String,
    value: String
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun formatDuration(seconds: Long): String {
    val mins = seconds / 60
    val secs = seconds % 60
    return String.format(Locale.getDefault(), "%02d:%02d", mins, secs)
}

private fun formatDistance(meters: Double): String {
    val km = meters / 1000.0
    return String.format(java.util.Locale.forLanguageTag("pt-BR"), "%.2f", km)
}

private fun describeExertion(rpe: Int): String {
    return when (rpe) {
        in 1..2 -> "Muito leve"
        in 3..4 -> "Leve"
        in 5..6 -> "Moderado"
        in 7..8 -> "Forte"
        in 9..10 -> "Máximo"
        else -> "Moderado"
    }
}

