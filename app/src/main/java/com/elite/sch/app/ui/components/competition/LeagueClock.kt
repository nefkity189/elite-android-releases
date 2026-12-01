package com.elite.sch.app.ui.components.competition

import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalContext

/**
 * Relógio único dos brasões de liga. Todos os LeagueEmblem leem o mesmo tempo (em ms),
 * então 8 brasões animados custam 1 escrita de estado por quadro. O tempo é lido dentro do
 * desenho (Canvas), nunca na composição: só redesenha, não recompõe.
 */
object LeagueClock {
    val timeMs = mutableStateOf(0L)
    private var lastFrame = Long.MIN_VALUE

    /** Vários coletores chamam isto no mesmo quadro; só o primeiro escreve. */
    internal fun tick(frameNanos: Long) {
        if (frameNanos != lastFrame) {
            lastFrame = frameNanos
            timeMs.value = frameNanos / 1_000_000L
        }
    }
}

/**
 * Liga o relógio enquanto este brasão estiver na tela. Devolve false (sem animação) quando o
 * usuário desligou as animações do sistema (mesmo teste do PremiumCompetitionCard).
 */
@Composable
fun rememberLeagueMotion(enabled: Boolean = true): Boolean {
    val context = LocalContext.current
    val allowed = remember {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f
        }.getOrDefault(true)
    }
    val on = enabled && allowed
    if (on) {
        LaunchedEffect(Unit) {
            while (true) withFrameNanos { LeagueClock.tick(it) }
        }
    }
    return on
}
