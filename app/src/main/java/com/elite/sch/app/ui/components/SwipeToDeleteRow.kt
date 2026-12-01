package com.elite.sch.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun SwipeToDeleteRow(
    onDelete: () -> Unit,
    onRequestConfirm: () -> Unit,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    var offset by remember { mutableFloatStateOf(0f) }
    var width by remember { mutableIntStateOf(1) }
    var armed by remember { mutableStateOf(false) }
    var ready by remember { mutableStateOf(false) }
    var animation by remember { mutableStateOf<Job?>(null) }
    val progress = min(1f, abs(offset) / (width * 0.4f))

    fun settle(target: Float, delete: Boolean) {
        animation?.cancel()
        animation = scope.launch {
            if (reducedMotion) offset = target
            else Animatable(offset).animateTo(target, if (delete) tween(220) else spring(
                dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium
            )) { offset = value }
            if (delete) onDelete()
        }
    }

    Box(modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
        .onSizeChanged { width = it.width.coerceAtLeast(1) }
        .semantics { customActions = listOf(CustomAccessibilityAction("Apagar corrida") { onRequestConfirm(); true }) }) {
        Box(Modifier.matchParentSize().graphicsLayer {
            alpha = if (offset == 0f) 0f else 0.25f + 0.75f * progress
        }.background(Color(0xFFD12B2B)).padding(horizontal = 24.dp),
            contentAlignment = if (offset > 0f) Alignment.CenterStart else Alignment.CenterEnd) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.graphicsLayer {
                alpha = min(1f, progress * 1.6f)
                scaleX = 0.7f + 0.45f * progress
                scaleY = scaleX
            }) {
                Icon(Icons.Outlined.DeleteOutline, null, Modifier.size(28.dp), tint = Color(0xFFFFF4F2))
                if (ready) {
                    Spacer(Modifier.width(10.dp))
                    Text("Apagar", color = Color(0xFFFFF4F2))
                }
            }
        }
        Box(Modifier.offset { IntOffset(offset.roundToInt(), 0) }
            .graphicsLayer {
                scaleX = if (armed && !reducedMotion) 1.02f else 1f
                scaleY = scaleX
                shadowElevation = if (armed && !reducedMotion) 8.dp.toPx() else 0f
            }
            .pointerInput(reducedMotion) {
                detectDragGesturesAfterLongPress(
                    onDragStart = {
                        animation?.cancel()
                        armed = true
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    },
                    onDrag = { change, amount: Offset ->
                        change.consume()
                        offset += amount.x
                        val crossed = shouldDeleteHistoryDrag(offset, width)
                        if (crossed && !ready) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        ready = crossed
                    },
                    onDragEnd = {
                        armed = false
                        val delete = shouldDeleteHistoryDrag(offset, width)
                        ready = false
                        settle(if (delete) (if (offset > 0) 1.1f else -1.1f) * width else 0f, delete)
                    },
                    onDragCancel = { armed = false; ready = false; settle(0f, false) }
                )
            }) { content() }
    }
}

internal fun shouldDeleteHistoryDrag(offsetPx: Float, widthPx: Int): Boolean =
    widthPx > 0 && abs(offsetPx) >= widthPx * 0.4f
