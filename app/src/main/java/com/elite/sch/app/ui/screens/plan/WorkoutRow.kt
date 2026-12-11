package com.elite.sch.app.ui.screens.plan

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.elite.sch.app.data.local.WorkoutStepConverter
import com.elite.sch.app.data.local.entities.WorkoutEntity
import com.elite.sch.app.ui.components.EliteButton
import com.elite.sch.app.ui.components.EliteButtonVariant
import com.elite.sch.app.ui.components.StepItemView
import com.elite.sch.app.ui.screens.plan.StepDisplay
import com.elite.sch.app.ui.screens.plan.groupSteps
import com.elite.sch.app.ui.theme.Amber
import com.elite.sch.app.ui.theme.CardElevated
import com.elite.sch.app.ui.theme.EliteBodyFont
import com.elite.sch.app.ui.theme.EliteDisplayFont
import com.elite.sch.app.ui.theme.EliteMotion
import com.elite.sch.app.ui.theme.LineStrong
import com.elite.sch.app.ui.theme.Olive
import com.elite.sch.app.ui.theme.OliveSoft
import com.elite.sch.app.ui.theme.OnOlive
import com.elite.sch.app.ui.theme.Red
import com.elite.sch.app.ui.theme.RedSoft
import com.elite.sch.app.ui.theme.Text as EliteText
import com.elite.sch.app.ui.theme.TextMuted
import com.elite.sch.app.ui.theme.animateFloatAsStateWithReduceMotion
import com.elite.sch.app.ui.theme.rememberReducedMotion
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun WorkoutRowItem(
    workout: WorkoutEntity,
    todayStr: String,
    onOpenDetails: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isCompleted = workout.status == WorkoutEntity.STATUS_CONCLUIDO
    val isToday = workout.data == todayStr && workout.status == WorkoutEntity.STATUS_PLANEJADO
    val (icon, iconColor, iconBackground) = when {
        isCompleted -> Triple(Icons.Default.Check, OnOlive, Olive)
        workout.status == WorkoutEntity.STATUS_PULADO -> Triple(Icons.Default.Close, Red, RedSoft)
        workout.status == WorkoutEntity.STATUS_PAUSADO -> Triple(Icons.Default.Pause, Amber, Amber.copy(alpha = 0.15f))
        isToday -> Triple(Icons.Default.PlayArrow, Olive, OliveSoft)
        else -> Triple(Icons.Default.CalendarMonth, Olive, OliveSoft)
    }

    val dateLabel = try {
        LocalDate.parse(workout.data)
            .format(DateTimeFormatter.ofPattern("EEE, d 'de' MMMM", Locale.forLanguageTag("pt-BR")))
            .replace(".", "")
            .lowercase(Locale.forLanguageTag("pt-BR"))
    } catch (_: Exception) {
        workout.data
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .clickable(onClick = onOpenDetails)
            .testTag("plan_workout_${workout.id}"),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconBackground),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(22.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Treino ${workout.treinoIndexNaSemana} · $dateLabel",
                style = TextStyle(
                    fontFamily = EliteBodyFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    lineHeight = 16.8.sp
                ),
                color = EliteText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "• ${workout.resumoEtapa}",
                style = TextStyle(
                    fontFamily = EliteBodyFont,
                    fontSize = 12.sp,
                    lineHeight = 16.8.sp
                ),
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = "${workout.duracaoMinutos} min",
            style = TextStyle(
                fontFamily = EliteBodyFont,
                fontSize = 12.sp,
                lineHeight = 16.8.sp
            ),
            color = TextMuted,
            maxLines = 1
        )
    }
}

/**
 * Estado do modal de detalhe do treino.
 * Corresponde aos data-state do protótipo: padrao, com_resumo, concluido, lista_longa
 */
enum class WorkoutDialogState {
    Padrao,
    ComResumo,
    Concluido,
    ListaLonga
}

@Composable
fun WorkoutDetailsDialog(
    workout: WorkoutEntity,
    onMarkCompleted: () -> Unit,
    onMarkSkipped: () -> Unit,
    onResetStatus: () -> Unit,
    onDismiss: () -> Unit,
    state: WorkoutDialogState = if (workout.status == WorkoutEntity.STATUS_CONCLUIDO) WorkoutDialogState.Concluido else WorkoutDialogState.Padrao
) {
    val dateLabel = try {
        LocalDate.parse(workout.data)
            .format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", Locale.forLanguageTag("pt-BR")))
            .replaceFirstChar { it.uppercase() }
    } catch (_: Exception) {
        workout.data
    }
    val titleDisplay = workout.titulo.replace(Regex("""\s+\d+\s*min$"""), "")
    val steps = remember(workout.passosJson) {
        WorkoutStepConverter.fromJson(workout.passosJson)
    }
    val displaySteps = remember(steps) { groupSteps(steps) }
    val showResumo = workout.resumoEtapa.isNotBlank() &&
        !workout.titulo.lowercase().contains(workout.resumoEtapa.lowercase())
    val screenHeightDp = LocalConfiguration.current.screenHeightDp
    val scrollState = rememberScrollState()
    val reducedMotion = rememberReducedMotion()

    // Animações de entrada do modal
    val scrimAlpha by animateFloatAsStateWithReduceMotion(
        targetValue = 1f,
        reduceMotion = reducedMotion,
        durationMillis = EliteMotion.DialogEnter,
        easing = androidx.compose.animation.core.FastOutSlowInEasing,
        label = "scrimAlpha"
    )
    val cardScale by animateFloatAsStateWithReduceMotion(
        targetValue = 1f,
        reduceMotion = reducedMotion,
        durationMillis = EliteMotion.DialogEnter,
        easing = androidx.compose.animation.core.FastOutSlowInEasing,
        label = "cardScale"
    )
    val cardAlpha by animateFloatAsStateWithReduceMotion(
        targetValue = 1f,
        reduceMotion = reducedMotion,
        durationMillis = EliteMotion.DialogEnter,
        easing = androidx.compose.animation.core.FastOutSlowInEasing,
        label = "cardAlpha"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            // Scrim com fade-in
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.62f * scrimAlpha))
                    .graphicsLayer { alpha = scrimAlpha }
            )

            // Card com scale + fade-in
            Column(
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .width(345.dp)
                    .heightIn(max = 496.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(CardElevated)
                    .border(BorderStroke(1.dp, LineStrong), RoundedCornerShape(20.dp))
                    .padding(20.dp)
                    .graphicsLayer {
                        scaleX = cardScale
                        scaleY = cardScale
                        alpha = cardAlpha
                    }
            ) {
                // ── Header ──
                Text(
                    text = titleDisplay,
                    style = TextStyle(
                        fontFamily = EliteDisplayFont,
                        fontWeight = FontWeight(600),
                        fontSize = 22.sp,
                        lineHeight = 26.sp
                    ),
                    color = EliteText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$dateLabel • ",
                        style = TextStyle(fontFamily = EliteBodyFont, fontSize = 13.sp, lineHeight = 18.sp),
                        color = TextMuted
                    )
                    Text(
                        text = "${workout.duracaoMinutos} min",
                        style = TextStyle(
                            fontFamily = EliteBodyFont,
                            fontWeight = FontWeight(600),
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        ),
                        color = EliteText
                    )
                }
                // Summary - only shown in ComResumo state
                if (showResumo && state == WorkoutDialogState.ComResumo) {
                    Text(
                        text = workout.resumoEtapa,
                        style = TextStyle(fontFamily = EliteBodyFont, fontSize = 13.sp, lineHeight = 18.sp),
                        color = TextMuted,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                // ── Step list ──
                if (displaySteps.isNotEmpty()) {
                    val isLongList = state == WorkoutDialogState.ListaLonga
                    val listMaxHeight = if (isLongList) 496.dp else (screenHeightDp * 0.86f).dp
                    
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .padding(top = 16.dp)
                            .clipToBounds()
                            .heightIn(max = listMaxHeight)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            displaySteps.forEachIndexed { idx, display ->
                                StepItemView(display = display, stepIndex = idx)
                            }
                        }
                        // Fade gradient at bottom for long list
                        if (isLongList) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .height(28.dp)
                                    .background(
                                        Brush.verticalGradient(
                                            0f to CardElevated.copy(alpha = 0f),
                                            1f to CardElevated
                                        )
                                    )
                            )
                        }
                    }
                }

                // ── Actions ──
                when (state) {
                    WorkoutDialogState.Concluido -> {
                        // Only "Desfazer" button
                        EliteButton(
                            text = "Desfazer",
                            onClick = {
                                onDismiss()
                                onResetStatus()
                            },
                            variant = EliteButtonVariant.Secondary,
                            modifier = Modifier.fillMaxWidth().padding(top = 20.dp)
                        )
                    }
                    else -> {
                        // "Pular" and "Concluir" buttons
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            EliteButton(
                                text = "Pular",
                                onClick = {
                                    onDismiss()
                                    onMarkSkipped()
                                },
                                variant = EliteButtonVariant.Secondary,
                                modifier = Modifier.weight(1f)
                            )
                            EliteButton(
                                text = "Concluir",
                                onClick = {
                                    onDismiss()
                                    onMarkCompleted()
                                },
                                variant = EliteButtonVariant.Primary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // ── Close button ──
                EliteButton(
                    text = "Fechar",
                    onClick = onDismiss,
                    variant = EliteButtonVariant.Text,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                )
            }
        }
    }
}
