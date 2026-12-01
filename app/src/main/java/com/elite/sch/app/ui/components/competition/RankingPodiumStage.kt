package com.elite.sch.app.ui.components.competition

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.elite.sch.app.ui.theme.Line
import com.elite.sch.app.ui.theme.TextMuted

data class PodiumEntry(val name: String, val points: String, val initials: String)

/**
 * Pódio com a bandeira Elite ao fundo e molduras de ouro/prata/bronze. Sempre mostra as 3 posições
 * (vaga vazia fica apagada). Cada degrau tem altura própria e NUNCA é espremido pelo conteúdo:
 * a altura do palco é fixa (260dp) e maior que a coluna mais alta (~195dp).
 */
@Composable
fun RankingPodiumStage(first: PodiumEntry?, second: PodiumEntry?, third: PodiumEntry?, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(20.dp)
    Box(modifier.fillMaxWidth().height(260.dp).clip(shape).border(1.dp, Line, shape)) {
        WavingFlagBackdrop(Modifier.fillMaxSize())
        Row(
            Modifier.fillMaxSize().padding(start = 8.dp, end = 8.dp, bottom = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            PodiumColumn(second, PodiumMetal.SILVER, "2", 70, 35, 900, Modifier.weight(1f))
            PodiumColumn(first, PodiumMetal.GOLD, "1", 100, 44, 0, Modifier.weight(1f))
            PodiumColumn(third, PodiumMetal.BRONZE, "3", 55, 33, 1800, Modifier.weight(1f))
        }
    }
}

@Composable
private fun PodiumColumn(
    entry: PodiumEntry?, metal: PodiumMetal, rank: String,
    blockHeight: Int, avatar: Int, glintDelay: Int, modifier: Modifier
) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
        if (entry != null) {
            MedalFrame(metal, avatar) { CompetitionAvatar(entry.initials, size = avatar) }
            CompetitionText(entry.name, size = 13, bold = true, maxLines = 1)
            CompetitionText(entry.points, size = 24, display = true, bold = true, color = metal.hi)
        } else {
            Box(Modifier.size((avatar + 22).dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(avatar.dp)) {
                    drawCircle(metal.base.copy(alpha = .5f), style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 12f))))
                }
            }
            CompetitionText("Vaga", size = 13, bold = true, color = TextMuted, maxLines = 1)
            CompetitionText("—", size = 24, display = true, bold = true, color = TextMuted)
        }
        PodiumBlock(metal, rank, blockHeight, glintDelay, filled = entry != null)
    }
}

@Composable
private fun PodiumBlock(metal: PodiumMetal, rank: String, height: Int, delay: Int, filled: Boolean) {
    val animate = rememberLeagueMotion()
    val shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
    // Degrau 100% opaco (a bandeira não aparece através dele). Vaga vazia: mesmo degrau, só mais escuro.
    val ink = Color(0xFF0A0B09)
    val k = if (filled) 1f else .5f
    val top = lerp(ink, metal.base, .85f * k)
    val mid = lerp(ink, metal.lo, .95f * k)
    val lipHi = lerp(ink, metal.hi, k)
    val lipBase = lerp(ink, metal.base, k)
    Box(
        Modifier.fillMaxWidth().height(height.dp).clip(shape).background(
            Brush.verticalGradient(0f to top, .5f to mid, 1f to ink)
        ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val lip = 9.dp.toPx()
            drawRect(Brush.verticalGradient(listOf(lipHi, lipBase), startY = 0f, endY = lip), size = Size(size.width, lip))
            if (animate && filled) {
                val t = LeagueClock.timeMs.value
                val p = (((t - delay) % 3600L) + 3600L) % 3600L / 3600f
                val x = -60.dp.toPx() + (size.width + 120.dp.toPx()) * p
                val bw = 36.dp.toPx()
                drawRect(
                    Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = .22f), Color.Transparent), startX = x, endX = x + bw),
                    topLeft = Offset(x, 0f), size = Size(bw, size.height)
                )
            }
        }
        CompetitionText(rank, size = if (rank == "1") 38 else 32, display = true, bold = true, color = metal.hi, modifier = Modifier.offset(y = 4.dp))
    }
}
