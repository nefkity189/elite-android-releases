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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
fun GoalSelectionScreen(
    onSelectModality: (String) -> Unit,
    onStartFreeRun: () -> Unit,
    onOpenCompetition: () -> Unit,
    isPremium: Boolean
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
    val compact = maxHeight < 650.dp || androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.15f
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .then(if (compact) Modifier.verticalScroll(rememberScrollState()) else Modifier)

            .testTag("screen_goal_selection"),
        verticalArrangement = Arrangement.Bottom
    ) {
        HomeHero(modifier = if (compact) Modifier.height(220.dp) else Modifier.weight(1f).heightIn(min = 220.dp))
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
                onClick = { onSelectModality("plano_10k") },
                testTag = "btn_goal_treino_10k"
            )
        }
        Spacer(Modifier.height(16.dp))
        com.elite.sch.app.ui.components.competition.PremiumCompetitionCard(
            isPremium = isPremium, onClick = onOpenCompetition, animateSheen = false
        )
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
    testTag: String
) {
    Box(
        modifier = Modifier
            .weight(1f)
            .heightIn(min = 80.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(accentColor)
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
                color = Color.White
            )
        }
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
