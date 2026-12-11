package com.elite.sch.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Lock
import androidx.compose.runtime.*
import com.elite.sch.app.ui.components.LongPlanAccess
import com.elite.sch.app.ui.components.LongPlanLockedDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.verticalScroll
import com.elite.sch.app.ui.components.EliteCard
import com.elite.sch.app.ui.theme.EliteSpacing
import com.elite.sch.app.ui.theme.Background
import com.elite.sch.app.ui.theme.Brass
import com.elite.sch.app.ui.theme.Olive
import com.elite.sch.app.ui.theme.Red
import com.elite.sch.app.ui.theme.Text as TextColor

/**
 * Tela de seleção de modalidade (Hub Principal).
 * Substitui o fluxo antigo de "GoalSelection" com o novo visual de cards.
 * Chamada por MainActivity.kt no estado AppScreen.GoalSelection.
 */
@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun GoalSelectionScreen(
    onSelectModality: (String) -> Unit,
    onStartFreeRun: () -> Unit,
    onOpenCompetition: () -> Unit,
    isPremium: Boolean,
    longModeAccess: Map<String, LongPlanAccess> = emptyMap()
) {
    var showPlans by rememberSaveable { mutableStateOf(false) }
    var locked by remember { mutableStateOf<Pair<String, String>?>(null) }
    val nextLocked = listOf("plano_10k", "plano_21k", "plano_42k", "plano_50k").firstOrNull { longModeAccess[it]?.unlocked == false }
    locked?.let { (title, mode) ->
        val access = longModeAccess[mode] ?: LongPlanAccess(false, "Avaliando seu histórico. Aguarde um instante.")
        LaunchedEffect(access.unlocked) { if (access.unlocked) locked = null }
        LongPlanLockedDialog(title, access, { locked = null }, { locked = null; onStartFreeRun() })
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
    val sheetMaxHeight = maxHeight * .9f
    HomeHero(Modifier.fillMaxSize().background(Background).statusBarsPadding().navigationBarsPadding(),
        fullScreen = true, onRevealPlans = { showPlans = true })
    if (showPlans) ModalBottomSheet(onDismissRequest = { showPlans = false },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = Background) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = sheetMaxHeight)
            .background(Background)
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())

            .testTag("screen_goal_selection"),
        verticalArrangement = Arrangement.Bottom
    ) {
        Column(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 16.dp)) {
        Text(
            text = "Escolha seu plano",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = TextColor,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            GoalCard(
                title = "Corrida livre",
                icon = Icons.Default.DirectionsRun,
                accentColor = Olive,
                onClick = onStartFreeRun,
                testTag = "btn_goal_corrida_livre"
            )
            GoalCard(
                title = "Treino 2.5k",
                icon = Icons.Default.Flag,
                accentColor = Brass,
                onClick = { onSelectModality("plano_2_5k") },
                testTag = "btn_goal_treino_25k"
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            GoalCard(
                title = "Treino 5k",
                icon = Icons.Default.Timer,
                accentColor = Red,
                onClick = { onSelectModality("plano_5k") },
                testTag = "btn_goal_treino_5k"
            )
            GoalCard(
                title = "Treino 10k",
                icon = Icons.Default.Speed,
                accentColor = Brass,
                onClick = {
                    val access = longModeAccess["plano_10k"]
                    if (access == null || access.unlocked) onSelectModality("plano_10k") else locked = "Treino 10k" to "plano_10k"
                },
                testTag = "btn_goal_treino_10k",
                locked = longModeAccess["plano_10k"]?.unlocked == false,
                progress = if (nextLocked == "plano_10k") longModeAccess["plano_10k"]?.progress else null
            )
        }
        if (longModeAccess.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                listOf("plano_21k" to "Meia maratona", "plano_42k" to "Maratona").forEach { (mode, title) ->
                    val access = longModeAccess[mode] ?: LongPlanAccess(false, "A avaliação do seu histórico ainda não está disponível.")
                    GoalCard(title, Icons.Default.Flag, if (mode == "plano_21k") Olive else Red,
                        { if (access.unlocked) onSelectModality(mode) else locked = title to mode },
                        "btn_goal_$mode", locked = !access.unlocked, progress = if (nextLocked == mode) access.progress else null)
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth()) {
                val access = longModeAccess["plano_50k"] ?: LongPlanAccess(false, "A avaliação do seu histórico ainda não está disponível.")
                GoalCard("Ultra", Icons.Default.Flag, Brass,
                    { if (access.unlocked) onSelectModality("plano_50k") else locked = "Ultra" to "plano_50k" },
                    "btn_goal_plano_50k", locked = !access.unlocked, progress = if (nextLocked == "plano_50k") access.progress else null)
            }
        }
        Spacer(Modifier.height(16.dp))
        com.elite.sch.app.ui.components.competition.PremiumCompetitionCard(
            isPremium = isPremium, onClick = onOpenCompetition, animateSheen = false
        )
        }
    }
    }
}
}

/**
 * Card de opção de plano (estilo menu).
 */
@Composable
private fun RowScope.GoalCard(
    title: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    testTag: String,
    locked: Boolean = false,
    progress: Float? = null
) {
    Box(
        modifier = Modifier
            .weight(1f)
            .heightIn(min = 80.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (locked) accentColor.copy(alpha = 0.38f) else accentColor)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 10.dp)
                .align(Alignment.CenterStart)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(26.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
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
