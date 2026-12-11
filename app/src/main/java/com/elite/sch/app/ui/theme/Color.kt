package com.elite.sch.app.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape

// ============================================================
// ELITE COLORS — Paleta Elite (SPEC seção 3)
// Tema escuro profissional inspirado em operações táticas
// Fonte da verdade: HANDOFF/elite/theme/EliteColors.kt e SPEC.md
// ============================================================

// --- Camada 1: Primitivos Elite (valores brutos) ---
private val EliteBackgroundPrimitive    = Color(0xFF0A0B09) // fundo das telas, base do scrim
private val EliteSurfacePrimitive       = Color(0xFF10120D) // barra inferior, sheets, base do vidro
private val EliteCardPrimitive          = Color(0xFF161911) // cards
private val EliteCardElevatedPrimitive  = Color(0xFF1D2116) // arco do menu, trilhas, item inativo
private val EliteFieldPrimitive         = Color(0xFF0D0F0A) // campos de texto
private val EliteLinePrimitive          = Color(0x1AECE8DA) // 10% osso: bordas 1 px, divisores
private val EliteLineStrongPrimitive    = Color(0x2EECE8DA) // 18% osso: bordas de campo, sheet, botão fantasma

private val EliteTextPrimitive          = Color(0xFFECE8DA) // osso
private val EliteTextMutedPrimitive     = Color(0xFF8F9384)
private val EliteTextDimPrimitive       = Color(0xFF5E6255) // desabilitado

private val EliteOlivePrimitive         = Color(0xFFA3B565) // seleção, Pausar, abas ativas, progresso
private val EliteOliveDarkPrimitive     = Color(0xFF5D6B34) // switch ligado, bordas de chip ativo
private val EliteOliveSoftPrimitive     = Color(0x24A3B565) // 14%: fundo de chip/ícone ativo
private val EliteOnOlivePrimitive       = Color(0xFF0E1306)
private val EliteRedPrimitive           = Color(0xFFD12B2B) // Começar treino, Parar, destrutivo
private val EliteRedSoftPrimitive       = Color(0x26D12B2B)
private val EliteOnRedPrimitive         = Color(0xFFFFF4F0)
private val EliteBrassPrimitive         = Color(0xFFC9A24B) // conquistas, patente, destaques secundários
private val EliteAmberPrimitive         = Color(0xFFE0A93A) // avisos de saúde, pausa
private val EliteOkPrimitive            = Color(0xFF7FB069) // GPS ativo, ponto verde

// Glass (backdrop blur não é reproduzível em Compose: usar só o fundo)
private val EliteGlassPrimitive         = Color(0xD110120D) // 82%
private val EliteGlassBarPrimitive      = Color(0xE610120D) // 90%: barra de ações da corrida
private val EliteStepRestPrimitive      = Color(0xFF4A4E40) // blocos de "caminhar" no gráfico de intensidade

// --- Camada 2: SEMÂNTICOS (usar nas telas e componentes) ---

// Superfícies principais
val Background: Color get() = if (EliteAppearance.pureBlack) Color(0xFF000000) else EliteBackgroundPrimitive
val Surface: Color get() = if (EliteAppearance.pureBlack) Color(0xFF060705) else EliteSurfacePrimitive
val Card: Color get() = if (EliteAppearance.pureBlack) Color(0xFF0C0D0A) else EliteCardPrimitive
val CardElevated: Color get() = if (EliteAppearance.pureBlack) Color(0xFF14160F) else EliteCardElevatedPrimitive
val Field: Color get() = if (EliteAppearance.pureBlack) Color(0xFF050604) else EliteFieldPrimitive
val Line            = EliteLinePrimitive
val LineStrong      = EliteLineStrongPrimitive

// Texto
val Text            = EliteTextPrimitive
val TextMuted       = EliteTextMutedPrimitive
val TextDim         = EliteTextDimPrimitive

// Ação e destaque
val Olive: Color get() = EliteAppearance.palette.olive
val OliveDark: Color get() = EliteAppearance.palette.oliveDark
val OliveSoft: Color get() = EliteAppearance.palette.oliveSoft
val OnOlive: Color get() = EliteAppearance.palette.onOlive
val Red             = EliteRedPrimitive
val RedSoft         = EliteRedSoftPrimitive
val OnRed           = EliteOnRedPrimitive
val Brass           = EliteBrassPrimitive
val Amber           = EliteAmberPrimitive
val Ok              = EliteOkPrimitive

// Glass
val Glass           = EliteGlassPrimitive
val GlassBar        = EliteGlassBarPrimitive
val StepRest        = EliteStepRestPrimitive

// ============================================================
// CAMADA 2b: ALIASES DE COMPATIBILIDADE (Elite / Runna existentes)
// MANTENHA OS NOMES; SÓ TROQUE OS VALORES PARA NÃO QUEBRAR O RESTO.
// ============================================================

// Elite aliases
val EliteBackground get() = Background
val EliteCard get() = Card
val EliteBorder     = LineStrong
val EliteTextPrimary   = Text
val EliteTextSecondary = TextMuted
val EliteTextTertiary  = TextDim
val EliteTurquoise get() = Olive       // era teal → agora oliva
val ElitePurple        = Brass       // era roxo → agora latão
val EliteTextAccent2   = Brass       // era roxo claro → latão
val EliteTealDark get() = OliveDark   // era teal dark → oliva dark
val EliteFieldBorder   = LineStrong
val EliteActionOrange  = Red         // era laranja → agora vermelho
val EliteAlert         = Red

val EliteSuccess      = Ok
val EliteWarning      = Amber
val EliteError        = Red

// Runna aliases
val RunnaBackground get() = Background
val RunnaGlass            = Glass
val RunnaGlassElevated    = GlassBar
val RunnaGlassBorder      = LineStrong
val RunnaTextPrimary      = Text
val RunnaTextSecondary    = TextMuted
val RunnaTeal get() = Olive      // era teal → oliva
val RunnaTealOn get() = OnOlive
val RunnaOrange           = Red        // era laranja → vermelho
val RunnaOrangeOn         = OnRed
val RunnaRedDot           = Red

// Settings / Profile screen additions (from SPEC perfil)
val TealSoft get() = OliveSoft
val RedLine      = Red.copy(alpha = 0.35f)
val RedText      = Color(0xFFF0837E) // texto vermelho legível sobre Card (contraste 7:1; #D12B2B puro ficaria em 3,5:1)
val RedFill      = Red.copy(alpha = 0.30f)
val OnRedSoft    = Color(0x2EFFF4F0) // rgba(255,244,240,.18) — fundo do ícone no estado confirmado
val TrackOffBorder = LineStrong

// Superfícies específicas
val EliteBottomBarSurface get() = Surface
val EliteCardTop get() = Card
val EliteCardBottom get() = CardElevated
val EliteTrack get() = CardElevated
val EliteOnAction         = OnRed
val EliteShadowOverlay    = Color(0x33000000)
val EliteDangerContainer  = RedSoft

// Gradientes
// IMPORTANTE: Gradientes teal→roxo (BrandGradient) DEIXAM DE EXISTIR.
// Use oliva sólido. Mantemos os nomes para compatibilidade, mas apontam para Olive.
val BrandGradient get() = SolidColor(Olive)
val BrandButtonGradient get() = SolidColor(Olive)
val ActionGradient             = SolidColor(Red)
val BrandGradientVertical get() = SolidColor(Olive)
val CardGradient get() = Brush.verticalGradient(listOf(Card, CardElevated))
val ActionGradientVertical     = SolidColor(Red)

// Status
val StatusCompleted get() = Olive
val StatusSkipped   = TextMuted
val StatusPlanned   = Brass

// ============================================================
// CAMADA 3: COMPONENTES
// ============================================================

/** Cores das etapas do treino, em um só lugar. */
object StepColors {
    val Warmup      = Brass
    val Run get() = Olive
    val Walk        = TextMuted
    val Cooldown    = Brass.copy(alpha = 0.5f)
    val RunContainer get() = OliveSoft
    val WalkContainer get() = CardElevated
}

/** Cores dos marcadores de rota e dos anéis de meta. */
object EliteChartColors {
    val RouteStart get() = Olive
    val RouteEnd          = Red
    val RingTurquoiseEnd  = Ok
    val RingPurpleEnd     = Brass
    val StreakContainer   = Red.copy(alpha = 0.18f)
    val StreakContent     = Red
}

val PauseBannerGradientEnd get() = CardElevated

// Compatibilidade com o MaterialTheme
val PrimaryDark get() = Olive
val OnPrimaryDark get() = OnOlive
val PrimaryContainerDark get() = OliveSoft
val OnPrimaryContainerDark get() = OnOlive
val SecondaryDark     = Brass
val OnSecondaryDark   = Text
val SecondaryContainerDark = Brass.copy(alpha = 0.14f)
val OnSecondaryContainerDark = Text
val TertiaryDark      = Red
val OnTertiaryDark    = OnRed
val TertiaryContainerDark = RedSoft
val OnTertiaryContainerDark = OnRed
val SurfaceVariantDark get() = CardElevated
val SurfaceContainerDark get() = Card
val SurfaceContainerHighDark get() = CardElevated
val OutlineVariantDark = LineStrong
val ScrimDark         = Color.Black
val InverseSurfaceDark = Text
val InverseOnSurfaceDark get() = Background

// Aliases para uso direto nas telas (compatibilidade semântica)
val ElitePrimary get() = PrimaryDark
val EliteOnPrimary get() = OnPrimaryDark
val ElitePrimaryContainer get() = PrimaryContainerDark
val EliteOnPrimaryContainer get() = OnPrimaryContainerDark
val EliteSecondary            = SecondaryDark
val EliteOnSecondary          = OnSecondaryDark
val EliteSecondaryContainer   = SecondaryContainerDark
val EliteOnSecondaryContainer = OnSecondaryContainerDark
val EliteTertiary             = TertiaryDark
val EliteOnTertiary           = OnTertiaryDark
val EliteTertiaryContainer    = TertiaryContainerDark
val EliteOnTertiaryContainer  = OnTertiaryContainerDark
val EliteSurfaceVariant get() = SurfaceVariantDark
val EliteOnSurfaceVariant     = OutlineVariantDark
val EliteSurface get() = SurfaceContainerDark
val EliteOnSurface            = Text


/** Paradas do degradê de cima sobre o mapa (fração da altura da tela -> alpha), cor base Background. */
val EliteTopScrimStops = arrayOf(
    0.00f to 0.96f, 0.30f to 0.94f, 0.43f to 0.90f, 0.53f to 0.00f, 0.76f to 0.00f, 1.00f to 0.85f,
)

// ============================================================
// CAMADA 3b: TOKENS DO MAP STYLE FAN (Runna-style)
// ============================================================

// Tamanhos do leque de mapa
val ArcSize = 132.dp
val ItemSize = 44.dp
val ItemIconSize = 22.dp
val LocateSize = 46.dp
val FabSize = 56.dp
val TopFabSize = 56.dp

// Formas
val FollowPillShape = RoundedCornerShape(15.dp)

// Tipografia
val FollowTextSize = 12.5.sp

// Cores do leque
val GlassElevated = GlassBar
val ItemOffBg get() = CardElevated
val TealOn get() = OnOlive