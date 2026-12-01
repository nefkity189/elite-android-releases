// ESQUELETO NAO COMPILADO. Ajuste imports, tema e nomes ao app (com.elite.sch.app).
package com.elite.sch.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

private val Red = Color(0xFFD12B2B)
private val OnRed = Color(0xFFFFF4F2)
private const val Threshold = 0.4f

@Composable
fun SwipeToDeleteRow(
    onDelete: () -> Unit,            // chamado ao passar do limite; ViewModel faz requestDelete
    deleteActionLabel: String,       // "Apagar corrida" (TalkBack)
    onRequestConfirm: () -> Unit,    // abre o dialog (acao acessivel)
    reducedMotion: Boolean,          // rememberReducedMotion()
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit, // o card atual, inalterado
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val dx = remember { Animatable(0f) }
    var armed by remember { mutableStateOf(false) }
    var ready by remember { mutableStateOf(false) }
    var widthPx by remember { mutableIntStateOf(1) }

    val p = min(abs(dx.value) / (Threshold * widthPx), 1f)
    val scale = if (armed && !reducedMotion) 1.02f else 1f

    Box(
        modifier
            .fillMaxWidth()
            .height(96.dp)
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
            .onSizeChanged { widthPx = it.width }
            .semantics { customActions = listOf(CustomAccessibilityAction(deleteActionLabel) { onRequestConfirm(); true }) },
    ) {
        // fundo vermelho
        val toRight = dx.value > 0
        Box(
            Modifier.matchParentSize()
                .graphicsLayer { alpha = if (dx.value == 0f) 0f else 0.25f + 0.75f * p }
                .background(Red)
                .padding(horizontal = 24.dp),
            contentAlignment = if (toRight) Alignment.CenterStart else Alignment.CenterEnd,
        ) {
            Row(
                Modifier.graphicsLayer {
                    alpha = min(1f, p * 1.6f)
                    val s = 0.7f + 0.45f * p; scaleX = s; scaleY = s
                },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Outlined.DeleteOutline, null, tint = OnRed, modifier = Modifier.size(28.dp))
                if (ready) Text("Apagar", color = OnRed, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        // card
        Box(
            Modifier
                .offset { IntOffset(dx.value.roundToInt(), 0) }
                .graphicsLayer { scaleX = scale; scaleY = scale; shadowElevation = if (armed) 8.dp.toPx() else 0f }
                .pointerInput(Unit) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { armed = true; haptic.performHapticFeedback(HapticFeedbackType.LongPress) },
                        onDrag = { change, amount: Offset ->
                            change.consume()
                            scope.launch { dx.snapTo(dx.value + amount.x) }
                            val now = abs(dx.value) >= Threshold * widthPx
                            if (now && !ready) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            ready = now
                        },
                        onDragEnd = {
                            armed = false
                            scope.launch {
                                if (abs(dx.value) >= Threshold * widthPx) {
                                    val dir = if (dx.value > 0) 1f else -1f
                                    dx.animateTo(dir * widthPx * 1.1f, tween(if (reducedMotion) 0 else 220))
                                    onDelete()   // a linha colapsa pelo animateItem()/AnimatedVisibility da lista
                                } else {
                                    ready = false
                                    if (reducedMotion) dx.snapTo(0f)
                                    else dx.animateTo(0f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium))
                                }
                            }
                        },
                        onDragCancel = { armed = false; ready = false; scope.launch { dx.animateTo(0f) } },
                    )
                },
        ) { content() }
    }
}
// Dialog (AlertDialog Material3): titulo "Apagar esta corrida?", texto da SPEC, botao Apagar vermelho, Cancelar.
// Barra Desfazer: Snackbar/overlay proprio com progresso de 6 s (ver SPEC).
