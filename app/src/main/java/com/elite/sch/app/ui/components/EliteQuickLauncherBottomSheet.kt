package com.elite.sch.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Lock
import androidx.compose.runtime.*
import com.elite.sch.app.ui.theme.Olive
import com.elite.sch.app.ui.theme.Red
import com.elite.sch.app.ui.theme.Brass
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.elite.sch.app.data.local.entities.WorkoutEntity
import com.elite.sch.app.ui.theme.EliteActionOrange
import com.elite.sch.app.ui.theme.EliteBorder
import com.elite.sch.app.ui.theme.EliteCard
import com.elite.sch.app.ui.theme.EliteCardBottom
import com.elite.sch.app.ui.theme.ElitePurple
import com.elite.sch.app.ui.theme.EliteTextAccent2
import com.elite.sch.app.ui.theme.EliteTextPrimary
import com.elite.sch.app.ui.theme.EliteTextSecondary
import com.elite.sch.app.ui.theme.EliteTurquoise
import com.elite.sch.app.ui.components.competition.PremiumCompetitionCard

/**
 * Menu rápido acionado pelo ícone central "A" da navegação.
 * Permite iniciar Corrida Livre, dar play no treino agendado de hoje ou escolher/trocar de plano (2.5K, 5K, 10K).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EliteQuickLauncherBottomSheet(
    isOpen: Boolean,
    todayWorkout: WorkoutEntity? = null,
    activeModality: String = "plano_5k",
    onDismiss: () -> Unit,
    onStartFreeRun: () -> Unit,
    onStartTodayWorkout: (WorkoutEntity) -> Unit,
    onSelectModality: (String) -> Unit,
    isPremium: Boolean = false,
    onOpenCompetition: () -> Unit = {},
    onOpenPaywall: () -> Unit = {},
    longModeAccess: Map<String, LongPlanAccess> = emptyMap()
) {
    if (!isOpen) return
    var locked by remember { mutableStateOf<Pair<String, String>?>(null) }
    val nextLocked = listOf("plano_10k", "plano_21k", "plano_42k", "plano_50k").firstOrNull { longModeAccess[it]?.unlocked == false }
    locked?.let { (title, mode) ->
        val access = longModeAccess[mode] ?: LongPlanAccess(false, "Avaliando seu histórico. Aguarde um instante.")
        LaunchedEffect(access.unlocked) { if (access.unlocked) locked = null }
        LongPlanLockedDialog(title, access, { locked = null }, {
        locked = null; onDismiss(); onStartFreeRun()
    }) }

    ModalBottomSheet(
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        onDismissRequest = onDismiss,
        containerColor = EliteCard,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (longModeAccess.isNotEmpty()) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 28.dp)
                .testTag("quick_launcher_bottom_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Cabeçalho
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Adicionar corrida",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = EliteTextPrimary
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Botão RECOLHER
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Text(
                    text = "RECOLHER",
                    style = MaterialTheme.typography.labelMedium,
                    color = EliteTextSecondary,
                    modifier = Modifier.clickable(onClick = onDismiss)
                )
            }

            // 1. Grid de opções conforme imagem
            // Primeira linha: Corrida livre | Treino 2.5k
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MenuCard(
                    title = "Corrida livre",
                    icon = Icons.Default.DirectionsRun,
                    accentColor = EliteTurquoise,
                    onClick = {
                        onDismiss()
                        onStartFreeRun()
                    },
                    testTag = "btn_menu_corrida_livre"
                )
                MenuCard(
                    title = "Treino 2.5k",
                    icon = Icons.Default.Flag,
                    accentColor = ElitePurple,
                    onClick = {
                        onDismiss()
                        onSelectModality("plano_2_5k")
                    },
                    testTag = "btn_menu_treino_25k"
                )
            }

            // Segunda linha: Treino 5k | Treino 10k
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MenuCard(
                    title = "Treino 5k",
                    icon = Icons.Default.Timer,
                    accentColor = EliteActionOrange,
                    onClick = {
                        onDismiss()
                        onSelectModality("plano_5k")
                    },
                    testTag = "btn_menu_treino_5k"
                )
                MenuCard(
                    title = "Treino 10k",
                    icon = Icons.Default.Speed,
                    accentColor = EliteTextAccent2,
                    onClick = {
                        val access = longModeAccess["plano_10k"]
                        if (access == null || access.unlocked) { onDismiss(); onSelectModality("plano_10k") }
                        else locked = "Treino 10k" to "plano_10k"
                    },
                    testTag = "btn_menu_treino_10k",
                    locked = longModeAccess["plano_10k"]?.unlocked == false,
                    progress = if (nextLocked == "plano_10k") longModeAccess["plano_10k"]?.progress else null
                )
            }

            if (longModeAccess.isNotEmpty()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    listOf("plano_21k" to "Meia maratona", "plano_42k" to "Maratona").forEach { (mode, title) ->
                        val access = longModeAccess[mode] ?: LongPlanAccess(false, "A avaliação do seu histórico ainda não está disponível.")
                        MenuCard(title, Icons.Default.Flag, if (mode == "plano_21k") Olive else Red, {
                            if (access.unlocked) { onDismiss(); onSelectModality(mode) } else locked = title to mode
                        }, "btn_menu_$mode", locked = !access.unlocked, progress = if (nextLocked == mode) access.progress else null)
                    }
                }
                Row(Modifier.fillMaxWidth()) {
                    val access = longModeAccess["plano_50k"] ?: LongPlanAccess(false, "A avaliação do seu histórico ainda não está disponível.")
                    MenuCard("Ultra", Icons.Default.Flag, Brass, {
                        if (access.unlocked) { onDismiss(); onSelectModality("plano_50k") } else locked = "Ultra" to "plano_50k"
                    }, "btn_menu_plano_50k", locked = !access.unlocked, progress = if (nextLocked == "plano_50k") access.progress else null)
                }
            }
            PremiumCompetitionCard(
                isPremium = isPremium,
                onClick = {
                    onDismiss()
                    if (isPremium) onOpenCompetition() else onOpenPaywall()
                }
            )
        }
    }
}

// Card estilo menu conforme imagem (gradiente + ícone)
@Composable
private fun RowScope.MenuCard(
    title: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    testTag: String,
    locked: Boolean = false,
    progress: Float? = null
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (locked) accentColor.copy(alpha = 0.38f) else accentColor,
        modifier = Modifier
            .weight(1f)
            .height(96.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.CenterStart
        ) {
            Column(
                modifier = Modifier
                    .padding(start = 16.dp)
                    .align(Alignment.CenterStart)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = if (locked) 0.82f else 1f)
                )
            }
            if (locked) Icon(Icons.Default.Lock, contentDescription = "Bloqueado", tint = Color.White,
                modifier = Modifier.align(Alignment.TopEnd).padding(10.dp).size(20.dp))
            if (locked && progress != null) androidx.compose.material3.LinearProgressIndicator(progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(4.dp), color = Color.White,
                trackColor = Color.White.copy(alpha = 0.15f))
            // Ícone decorativo no canto direito
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.15f),
                modifier = Modifier
                    .size(56.dp)
                    .align(Alignment.CenterEnd)
            )
        }
    }
}

@Composable
private fun PlanOptionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    isSelected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val borderColor = if (isSelected) accentColor else EliteBorder
    val containerColor = if (isSelected) accentColor.copy(alpha = 0.08f) else EliteCardBottom

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = androidx.compose.foundation.BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = EliteTextPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = EliteTextSecondary
                )
            }
            if (isSelected) {
                Surface(
                    shape = CircleShape,
                    color = accentColor.copy(alpha = 0.2f)
                ) {
                    Text(
                        text = "Ativo",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = EliteTextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
