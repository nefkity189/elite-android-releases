package com.elite.sch.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.elite.sch.app.ui.theme.EliteNumberStyles
import com.elite.sch.app.ui.theme.EliteTextStyles
import com.elite.sch.app.ui.theme.RedText

/**
 * Selo de frequência cardíaca: coração + número grande + "bpm".
 * Substitui a antiga linha de texto "Frequência cardíaca: 82 bpm" (HANDOFF v2).
 * Altura total: 18 (ícone) + 2 + 28 (número) + 16 ("bpm") = 64dp.
 */
@Composable
fun HeartRateBadge(
    bpm: Int,
    modifier: Modifier = Modifier,
    testTag: String = "heart_rate_badge"
) {
    Column(
        modifier = modifier
            .testTag(testTag)
            .semantics(mergeDescendants = true) { contentDescription = "Frequência cardíaca: $bpm batimentos por minuto" },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Filled.Favorite, contentDescription = null, tint = RedText, modifier = Modifier.size(18.dp))
        Spacer(Modifier.height(2.dp))
        Text("$bpm", style = EliteNumberStyles.MetricMedium, color = RunnaTheme.Text)
        Text("bpm", style = EliteTextStyles.BodySmall, color = RunnaTheme.Muted)
    }
}

/**
 * Linha do cronômetro: selo de FC à esquerda, anel no centro exato, espaço equivalente à direita.
 * As duas pontas têm weight(1f) iguais, então o anel não sai do centro; sem sensor (heartBpm = null)
 * a zona esquerda fica vazia e nada se desloca.
 */
@Composable
fun TimerWithHeartRate(
    heartBpm: Int?,
    modifier: Modifier = Modifier,
    timer: @Composable () -> Unit
) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            if (heartBpm != null) HeartRateBadge(heartBpm)
        }
        timer()
        Spacer(Modifier.weight(1f))
    }
}
