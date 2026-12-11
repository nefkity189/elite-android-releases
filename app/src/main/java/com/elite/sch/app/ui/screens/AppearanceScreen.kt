package com.elite.sch.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.elite.sch.app.ui.components.EliteButton
import com.elite.sch.app.ui.components.SectionTitle
import com.elite.sch.app.ui.components.SegmentedControl
import com.elite.sch.app.ui.components.SubScreenTopBar
import com.elite.sch.app.ui.components.SwitchRow
import com.elite.sch.app.ui.theme.AccentPalette
import com.elite.sch.app.ui.theme.AppearanceStore
import com.elite.sch.app.ui.theme.Background
import com.elite.sch.app.ui.theme.Card
import com.elite.sch.app.ui.theme.CardElevated
import com.elite.sch.app.ui.theme.EliteAppearance
import com.elite.sch.app.ui.theme.EliteSpacing
import com.elite.sch.app.ui.theme.ElitePalettes
import com.elite.sch.app.ui.theme.Line
import com.elite.sch.app.ui.theme.OnOlive
import com.elite.sch.app.ui.theme.Olive
import com.elite.sch.app.ui.theme.Text as TextColor
import com.elite.sch.app.ui.theme.TextMuted
import kotlinx.coroutines.launch

/**
 * Aparência: cor de destaque e fundo. A escolha vale ao vivo no app inteiro enquanto a tela está aberta;
 * "Aplicar" grava no aparelho. Sair sem aplicar volta ao que estava salvo.
 */
@Composable
fun AppearanceScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember { AppearanceStore.get(context) }
    val savedKey = remember { EliteAppearance.accentKey }
    val savedBlack = remember { EliteAppearance.pureBlack }
    var applied by remember { mutableStateOf(false) }
    var previewSegment by remember { mutableIntStateOf(0) }
    var previewSwitch by remember { mutableStateOf(true) }

    DisposableEffect(Unit) {
        onDispose {
            if (!applied) {
                EliteAppearance.accentKey = savedKey
                EliteAppearance.pureBlack = savedBlack
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Background)
            .statusBarsPadding()
            .testTag("screen_appearance")
    ) {
        SubScreenTopBar(title = "Aparência", onBack = onBack, modifier = Modifier.padding(horizontal = 4.dp), backTestTag = "appearance_back")
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = EliteSpacing.screenHorizontal),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val shape = RoundedCornerShape(18.dp)
            Column(
                Modifier.fillMaxWidth().clip(shape).background(Card).border(1.dp, Line, shape).padding(14.dp).testTag("appearance_preview"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SectionTitle("Prévia")
                SegmentedControl(
                    label = "",
                    options = listOf("Seguir você", "Direção no ponto", "Rota completa"),
                    selectedIndex = previewSegment,
                    onOptionClick = { previewSegment = it }
                )
                SwitchRow(
                    icon = Icons.Outlined.Vibration,
                    title = "Vibração",
                    description = "Alertas táteis nas transições",
                    checked = previewSwitch,
                    onCheckedChange = { previewSwitch = it }
                )
                Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(CardElevated)) {
                    Box(Modifier.fillMaxWidth(0.62f).fillMaxHeight().background(Olive))
                }
                Box(
                    Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(16.dp)).background(Olive),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Pausar", color = OnOlive, fontWeight = FontWeight.SemiBold)
                }
            }

            SectionTitle("Cor de destaque · ${EliteAppearance.palette.name}", modifier = Modifier.padding(top = 8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                ElitePalettes.chunked(5).forEach { line ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        line.forEach { palette ->
                            SwatchTile(
                                palette = palette,
                                selected = palette.key == EliteAppearance.accentKey,
                                onClick = { EliteAppearance.accentKey = palette.key },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            SectionTitle("Fundo", modifier = Modifier.padding(top = 8.dp))
            SegmentedControl(
                label = "",
                options = listOf("Padrão", "Preto puro"),
                selectedIndex = if (EliteAppearance.pureBlack) 1 else 0,
                onOptionClick = { EliteAppearance.pureBlack = it == 1 },
                testTags = listOf("appearance_bg_default", "appearance_bg_black")
            )
            Text(
                "A cor vale para botões, chaves, abas e destaques. O vermelho de Começar e Parar e os avisos continuam fixos.",
                color = TextMuted, style = MaterialTheme.typography.labelSmall
            )
        }

        Column(Modifier.padding(horizontal = EliteSpacing.screenHorizontal).padding(bottom = 16.dp)) {
            TextButton(
                onClick = {
                    EliteAppearance.accentKey = ElitePalettes.first().key
                    EliteAppearance.pureBlack = false
                },
                modifier = Modifier.align(Alignment.CenterHorizontally).testTag("appearance_reset")
            ) { Text("Restaurar padrão", color = TextMuted) }
            EliteButton(
                text = "Aplicar",
                onClick = {
                    scope.launch {
                        store.save(EliteAppearance.accentKey, EliteAppearance.pureBlack)
                        applied = true
                        onBack()
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp).testTag("appearance_apply")
            )
        }
    }
}

@Composable
private fun SwatchTile(palette: AccentPalette, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val ring = RoundedCornerShape(19.dp)
    Box(
        modifier.height(66.dp).then(if (selected) Modifier.border(2.dp, TextColor, ring) else Modifier).padding(4.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp)).background(palette.olive)
                .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
                .semantics { contentDescription = palette.name }
                .testTag("accent_${palette.key}"),
            contentAlignment = Alignment.Center
        ) {
            if (selected) Icon(Icons.Filled.Check, contentDescription = null, tint = palette.onOlive, modifier = Modifier.size(28.dp))
        }
    }
}
