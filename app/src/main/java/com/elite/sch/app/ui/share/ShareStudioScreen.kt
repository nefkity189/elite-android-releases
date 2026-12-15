package com.elite.sch.app.ui.share

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.elite.sch.app.R
import com.elite.sch.app.ui.components.ShareCardData
import com.elite.sch.app.ui.components.ShareCardGenerator
import com.elite.sch.app.ui.share.video.ShareVideoExporter
import com.elite.sch.app.ui.share.video.ShareVideoPanel
import com.elite.sch.app.ui.theme.Background
import com.elite.sch.app.ui.theme.CardElevated
import com.elite.sch.app.ui.theme.EliteBodyFont
import com.elite.sch.app.ui.theme.Line
import com.elite.sch.app.ui.theme.LineStrong
import com.elite.sch.app.ui.theme.Olive
import com.elite.sch.app.ui.theme.OliveDark
import com.elite.sch.app.ui.theme.OnOlive
import com.elite.sch.app.ui.theme.Text as TextColor
import com.elite.sch.app.ui.theme.TextMuted
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * ARQUIVO NOVO. NÃO COMPILADO pelo designer: rode o build e corrija o que o compilador apontar.
 * Tela "Estúdio de compartilhamento". Substitui ShareCardPreviewScreen SÓ quando ShareConfig.USE_SHARE_STUDIO = true.
 * Protótipo e medidas: HANDOFF/share-studio/proto.html, as pastas screens e spec.
 */
private const val PREVIEW_WIDTH_PX = 540

@Composable
fun ShareStudioScreen(
    data: ShareCardData,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val layouts = remember { ShareLayout.values().toList() }

    var layoutIndex by rememberSaveable { mutableIntStateOf(0) }
    var inkName by rememberSaveable { mutableStateOf(ShareInk.OSSO.name) }
    var backdropName by rememberSaveable { mutableStateOf(ShareBackdrop.XADREZ.name) }
    var hideEnds by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var toast by remember { mutableStateOf<String?>(null) }
    var retrySave by remember { mutableStateOf(false) }
    var videoData by remember { mutableStateOf<com.elite.sch.app.ui.share.video.ShareVideoData?>(null) }
    val videoReason = remember(data) { ShareVideoExporter.unavailableReason(data) }

    val ink = ShareInk.valueOf(inkName)
    val backdrop = ShareBackdrop.valueOf(backdropName)
    val layout = layouts[layoutIndex]

    // Prévias de todos os modelos (palco + miniaturas). Mantém o valor anterior enquanto recalcula.
    // Elevação: vem da altitude do GPS gravada na rota (banco v14), offline. Corridas antigas (sem altitude)
    // => null e o modelo apenas não mostra "Elevação".
    var elevationAsked by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(layout) { if (layout.usesElevation) elevationAsked = true }
    val elevation by produceState<Int?>(null, data, hideEnds, elevationAsked) {
        if (!elevationAsked) return@produceState
        value = ShareElevation.gainMeters(context, data.routePoints, hideEnds)
    }

    // Prévias de todos os modelos (palco + miniaturas). Vai preenchendo um por um e mantém o valor anterior enquanto recalcula.
    val previews by produceState<Map<ShareLayout, ImageBitmap>>(emptyMap(), data, ink, hideEnds, elevation) {
        layouts.forEach { item ->
            val bmp = withContext(Dispatchers.Default) {
                runCatching { ShareRenderer.render(context, data, item, ink, hideEnds, PREVIEW_WIDTH_PX, elevation).asImageBitmap() }
                    .onFailure { Log.e("ShareStudio", "Falha ao gerar prévia ${item.name}", it) }
                    .getOrNull()
            }
            if (bmp != null) value = value + (item to bmp)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) retrySave = true else toast = "Sem permissão para salvar na galeria. Conceda o acesso e tente de novo."
    }

    fun dispatchShare(action: ShareAction, uri: android.net.Uri, text: String) {
        when (action) {
            ShareAction.STORIES -> if (!ShareActions.shareStories(context, uri)) ShareActions.shareMore(context, uri, text)
            ShareAction.WHATSAPP -> if (!ShareActions.shareWhatsApp(context, uri, text)) {
                toast = "WhatsApp não encontrado. Escolha outro app."
                ShareActions.shareMore(context, uri, text)
            }
            ShareAction.COPY -> { ShareActions.copyImage(context, uri); toast = "Imagem copiada. Cole sobre a sua foto no Instagram." }
            ShareAction.MORE -> ShareActions.shareMore(context, uri, text)
            ShareAction.SAVE, ShareAction.LINK -> Unit
        }
    }

    fun perform(action: ShareAction) {
        if (busy) return
        toast = null
        if (action == ShareAction.LINK) {
            ShareActions.copyLink(context)
            toast = "Link copiado. Cole onde quiser."
            return
        }
        if (action == ShareAction.SAVE &&
            Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
        ) {
            permissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            return
        }
        busy = true
        scope.launch {
            var bmp: Bitmap? = null
            try {
                val rendered: Bitmap = withContext(Dispatchers.IO) {
                    ShareRenderer.render(context, data, layout, ink, hideEnds, ShareRenderer.exportWidthPx(layout), elevation)
                }
                bmp = rendered
                if (action == ShareAction.SAVE) {
                    withContext(Dispatchers.IO) { ShareCardGenerator.saveShareCard(context, rendered) }
                    toast = "Salvo na galeria, pasta Elite."
                } else {
                    val text = ShareActions.shareText(data)
                    try {
                        // Caminho normal: arquivo temporário no cache + FileProvider.
                        val uri = withContext(Dispatchers.IO) { ShareActions.writeToCache(context, rendered) }
                        dispatchShare(action, uri, text)
                    } catch (e: Exception) {
                        // Reserva: se o FileProvider falhar neste aparelho, usa o mesmo caminho do botão Salvar
                        // (MediaStore), que funciona, e compartilha essa Uri.
                        Log.w("ShareStudio", "FileProvider falhou (${e.javaClass.simpleName}: ${e.message}); usando MediaStore", e)
                        val uri = withContext(Dispatchers.IO) { ShareCardGenerator.saveShareCard(context, rendered) }
                        dispatchShare(action, uri, text)
                    }
                }
            } catch (e: Exception) {
                Log.e("ShareStudio", "Erro ao preparar a imagem", e)
                toast = "Não foi possível preparar a imagem (${e.javaClass.simpleName}). Tente de novo."
            } finally {
                bmp?.recycle()
                busy = false
            }
        }
    }

    LaunchedEffect(retrySave) { if (retrySave) { retrySave = false; perform(ShareAction.SAVE) } }
    // Texto do aviso fica guardado para a animação de saída não mostrar vazio.
    var toastText by remember { mutableStateOf("") }
    LaunchedEffect(toast) { if (toast != null) { toastText = toast.orEmpty(); delay(2400); toast = null } }
    val toastAlpha by animateFloatAsState(if (toast != null) 1f else 0f, tween(180), label = "share_toast_alpha")

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("share_studio_screen")
    ) {
        // ---- Cabeçalho (64 dp)
        Row(
            modifier = Modifier.fillMaxWidth().height(64.dp).padding(start = 4.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag("share_close")) {
                Icon(painterResource(R.drawable.ic_share_close), contentDescription = "Fechar", tint = TextColor)
            }
            Column(modifier = Modifier.weight(1f).padding(start = 4.dp)) {
                Text(layout.title, fontFamily = EliteBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 22.sp, color = TextColor, maxLines = 1)
                Text(layout.hint, fontFamily = EliteBodyFont, fontWeight = FontWeight.Normal, fontSize = 12.5.sp, lineHeight = 17.sp, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        // ---- Palco (ocupa o espaço que sobra)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp)
                .clip(RoundedCornerShape(20.dp))
                .backdrop(backdrop, 8.dp)
                .pointerInput(layoutIndex) {
                    var dx = 0f
                    val threshold = 40.dp.toPx() // PointerInputScope já é um Density
                    detectHorizontalDragGestures(
                        onDragStart = { dx = 0f },
                        onDragEnd = {
                            if (dx < -threshold && layoutIndex < layouts.lastIndex) { layoutIndex++; toast = null }
                            else if (dx > threshold && layoutIndex > 0) { layoutIndex--; toast = null }
                        },
                        onHorizontalDrag = { _, delta -> dx += delta }
                    )
                }
                .testTag("share_stage")
        ) {
            Crossfade(targetState = layoutIndex, animationSpec = tween(220), modifier = Modifier.fillMaxSize(), label = "share_layout") { index ->
                val bmp = previews[layouts[index]]
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = "Prévia do modelo ${layouts[index].title}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), color = Olive, strokeWidth = 2.dp)
                    }
                }
            }
            if (busy) CircularProgressIndicator(modifier = Modifier.align(Alignment.Center).size(28.dp), color = Olive, strokeWidth = 2.dp)
            // Aviso (toast). Sem AnimatedVisibility de propósito: dentro de um Box dentro de um Column o compilador
            // escolhe ColumnScope.AnimatedVisibility e dá erro de "implicit receiver". Alpha animado resolve igual.
            if (toastAlpha > 0f) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(12.dp)
                        .graphicsLayer { alpha = toastAlpha; translationY = (1f - toastAlpha) * 12.dp.toPx() }
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(CardElevated)
                        .border(1.dp, LineStrong, RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .testTag("share_toast"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(toastText, fontFamily = EliteBodyFont, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp, color = TextColor)
                }
            }
        }

        // ---- Faixa de modelos (64 dp)
        LazyRow(
            modifier = Modifier.padding(top = 12.dp).height(64.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(layouts) { index, item ->
                val selected = index == layoutIndex
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .backdrop(backdrop, 4.dp)
                        .border(2.dp, if (selected) Olive else Color.Transparent, RoundedCornerShape(10.dp))
                        .clickable(role = Role.Button) { layoutIndex = index; toast = null }
                        .semantics { contentDescription = "Modelo ${item.title}" }
                        .testTag("share_thumb_$index"),
                    contentAlignment = Alignment.Center
                ) {
                    previews[item]?.let {
                        Image(bitmap = it, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(4.dp))
                    }
                }
            }
        }

        // ---- Opções: tinta + fundo da prévia (44 dp)
        Row(
            modifier = Modifier.padding(top = 8.dp).fillMaxWidth().height(44.dp).padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val inkEnabled = layout.transparent
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.alpha(if (inkEnabled) 1f else 0.35f)) {
                OptionLabel("Tinta")
                ShareInk.values().forEach { option ->
                    Swatch(
                        selected = option == ink, enabled = inkEnabled, description = option.label, tag = "share_ink_${option.name.lowercase()}",
                        fill = Modifier.background(Color(option.ink), CircleShape)
                    ) { inkName = option.name; toast = null }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OptionLabel("Fundo")
                ShareBackdrop.values().forEach { option ->
                    Swatch(
                        selected = option == backdrop, enabled = true, description = option.label, tag = "share_bg_${option.name.lowercase()}",
                        fill = Modifier.clip(CircleShape).backdrop(option, 4.dp)
                    ) { backdropName = option.name; toast = null }
                }
            }
        }

        // ---- Privacidade (48 dp)
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .fillMaxWidth()
                .height(48.dp)
                .drawBehind { drawLine(Line, Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx()) },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Ocultar início e fim da rota", fontFamily = EliteBodyFont, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 18.sp, color = TextColor)
                Text("Esconde 200 m em cada ponta do percurso", fontFamily = EliteBodyFont, fontSize = 12.sp, lineHeight = 15.sp, color = TextMuted)
            }
            Switch(
                checked = hideEnds,
                onCheckedChange = { hideEnds = it; toast = null },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = TextColor, checkedTrackColor = OliveDark, checkedBorderColor = OliveDark,
                    uncheckedThumbColor = TextMuted, uncheckedTrackColor = CardElevated, uncheckedBorderColor = LineStrong
                ),
                modifier = Modifier.testTag("share_privacy_switch")
            )
        }

        // ---- Vídeo do treino (48 dp)
        if (ShareConfig.USE_SHARE_VIDEO) {
            val videoEnabled = !busy && videoReason == null
            Column(modifier = Modifier.padding(horizontal = 16.dp).padding(top = 8.dp).fillMaxWidth()) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                        .alpha(if (videoEnabled) 1f else 0.5f)
                        .background(CardElevated, RoundedCornerShape(12.dp))
                        .border(1.dp, Line, RoundedCornerShape(12.dp))
                        .clickable(enabled = videoEnabled, role = Role.Button) {
                            toast = null
                            val built = ShareVideoExporter.buildData(data, hideEnds)
                            if (built == null) toast = "Este treino não tem percurso suficiente para o vídeo." else videoData = built
                        }
                        .testTag("share_action_video"),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Gerar vídeo do treino", fontFamily = EliteBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = TextColor)
                }
                if (videoReason != null) {
                    Text(videoReason, fontFamily = EliteBodyFont, fontSize = 12.sp, lineHeight = 15.sp, color = TextMuted, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }

        // ---- Ações (72 dp)
        Row(
            modifier = Modifier.padding(top = 8.dp, bottom = 16.dp).fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            ActionButton(R.drawable.ic_share_stories, "Stories", primary = true, enabled = !busy, tag = "share_action_stories") { perform(ShareAction.STORIES) }
            ActionButton(R.drawable.ic_share_whatsapp, "WhatsApp", enabled = !busy, tag = "share_action_whatsapp") { perform(ShareAction.WHATSAPP) }
            ActionButton(R.drawable.ic_share_link, "Link", enabled = !busy, tag = "share_action_link") { perform(ShareAction.LINK) }
            ActionButton(R.drawable.ic_share_copy, "Copiar", enabled = !busy, tag = "share_action_copy") { perform(ShareAction.COPY) }
            ActionButton(R.drawable.ic_share_save, "Salvar", enabled = !busy, tag = "share_action_save") { perform(ShareAction.SAVE) }
            ActionButton(R.drawable.ic_share_more, "Mais", enabled = !busy, tag = "share_action_more") { perform(ShareAction.MORE) }
        }
        videoData?.let { vd ->
            ShareVideoPanel(
                data = vd,
                shareText = ShareActions.shareText(data) + " • Mapa © OpenStreetMap",
                onDismiss = { videoData = null }
            )
        }
    }
}

// ---------------------------------------------------------------- peças

/** Fundo da prévia. XADREZ desenha quadrados de [tile] dp (prototipo: 8 dp no palco, 4 dp nas miniaturas). */
private fun Modifier.backdrop(kind: ShareBackdrop, tile: androidx.compose.ui.unit.Dp): Modifier = when (kind) {
    ShareBackdrop.ESCURO -> background(Color(0xFF1B1E16))
    ShareBackdrop.CLARO -> background(Color(0xFFD9D6C8))
    ShareBackdrop.XADREZ -> drawBehind { drawChecker(tile.toPx()) }
}

private fun DrawScope.drawChecker(tile: Float) {
    drawRect(Color(0xFF2A2C25))
    var row = 0
    var y = 0f
    while (y < size.height) {
        var col = 0
        var x = 0f
        while (x < size.width) {
            if ((row + col) % 2 == 0) drawRect(Color(0xFF34362E), Offset(x, y), Size(tile, tile))
            x += tile; col++
        }
        y += tile; row++
    }
}

@Composable
private fun OptionLabel(text: String) {
    Text(text, fontFamily = EliteBodyFont, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 16.sp, color = TextMuted, modifier = Modifier.padding(end = 2.dp))
}

/** Seletor circular: área de toque 44 dp, círculo 26 dp, anel de seleção 34 dp (2 dp, cor Text). */
@Composable
private fun Swatch(
    selected: Boolean,
    enabled: Boolean,
    description: String,
    tag: String,
    fill: Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clickable(enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = description }
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier.size(34.dp).then(if (selected) Modifier.border(2.dp, TextColor, CircleShape) else Modifier),
            contentAlignment = Alignment.Center
        ) {
            Box(modifier = Modifier.size(26.dp).then(fill).border(1.dp, LineStrong, CircleShape))
        }
    }
}

@Composable
private fun ActionButton(
    @DrawableRes icon: Int,
    label: String,
    primary: Boolean = false,
    enabled: Boolean = true,
    tag: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(56.dp)
            .height(72.dp)
            .alpha(if (enabled) 1f else 0.5f)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(if (primary) Olive else CardElevated)
                .border(1.dp, if (primary) Olive else Line, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(painterResource(icon), contentDescription = null, tint = if (primary) OnOlive else TextColor, modifier = Modifier.size(24.dp))
        }
        Text(label, fontFamily = EliteBodyFont, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp, color = if (primary) TextColor else TextMuted, maxLines = 1)
    }
}
