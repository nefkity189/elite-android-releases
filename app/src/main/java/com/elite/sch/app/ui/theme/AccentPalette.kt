package com.elite.sch.app.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

/**
 * Cor de destaque do app (o antigo "Olive"). Quatro valores andam juntos:
 * o destaque, a versão escura (chave ligada, borda de chip), a versão suave (fundo de chip/ícone)
 * e a cor do texto sobre o destaque.
 */
data class AccentPalette(
    val key: String,
    val name: String,
    val olive: Color,
    val oliveDark: Color,
    val oliveSoft: Color,
    val onOlive: Color
)

private val PaletteBase = Color(0xFF0A0B09)

private fun accent(key: String, name: String, rgb: Long): AccentPalette {
    val base = Color(0xFF000000L or rgb)
    return AccentPalette(
        key = key,
        name = name,
        olive = base,
        oliveDark = lerp(base, PaletteBase, 0.5f),
        oliveSoft = base.copy(alpha = 0.16f),
        onOlive = if (base.luminance() > 0.45f) Color(0xFF0E1306) else Color.White
    )
}

/** Primeira da lista = padrão do app (valores originais do tema Elite). */
val ElitePalettes: List<AccentPalette> = listOf(
    AccentPalette("musgo", "Verde musgo", Color(0xFFA3B565), Color(0xFF5D6B34), Color(0x24A3B565), Color(0xFF0E1306)),
    accent("branco", "Branco", 0xFFFFFF),
    accent("verde", "Verde", 0x00FF00),
    accent("uva", "Uva", 0xB8398F),
    accent("ambar", "Âmbar", 0xFFCC00),
    accent("carmim", "Carmim", 0xFF2D6A),
    accent("amarelo", "Amarelo", 0xFFFF00),
    accent("ciano", "Ciano", 0x00FFFF),
    accent("violeta", "Violeta", 0xA855FF),
    accent("laranja", "Laranja", 0xFF8800),
    accent("rosa", "Rosa", 0xFF2E9A),
    accent("aco", "Azul aço", 0x6F95CC),
    accent("lima", "Lima", 0xBBFF00),
    accent("indigo", "Índigo", 0x7B61FF),
    accent("azul", "Azul", 0x3D7BFF),
    accent("vermelho", "Vermelho", 0xFF1A1A),
    accent("floresta", "Verde floresta", 0x1FB84A),
    accent("limao", "Verde-limão", 0x99FF00),
    accent("agua", "Verde-água", 0x00D1B2),
    accent("magenta", "Magenta", 0xFF00FF)
)

/**
 * Estado global da aparência. Como é estado do Compose, qualquer tela que leia
 * Olive/Background/Card... recompõe sozinha quando a cor muda.
 */
object EliteAppearance {
    var accentKey by mutableStateOf(ElitePalettes.first().key)
    var pureBlack by mutableStateOf(false)

    val palette: AccentPalette
        get() = ElitePalettes.firstOrNull { it.key == accentKey } ?: ElitePalettes.first()
}
