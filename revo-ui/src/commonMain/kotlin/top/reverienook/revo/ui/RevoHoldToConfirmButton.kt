// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from ReveriePaint ui/components/ReComponents.kt
package top.reverienook.revo.ui

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The hold interval is independent of the theme and OS animation speed. */
@Composable
fun RevoHoldToConfirmButton(
    text: String,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    holdMillis: Int = 600,
    color: Color = RevoTheme.colors.error,
    enabled: Boolean = true,
) {
    require(holdMillis > 0)
    val confirm by rememberUpdatedState(onConfirm)
    val motion by rememberUpdatedState(RevoTheme.motion)
    val haptic = LocalHapticFeedback.current
    val focused = LocalWindowInfo.current.isWindowFocused
    val active = enabled && focused
    var pointerHeld by remember { mutableStateOf(false) }
    var keyHeld by remember(active) { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    val holding = active && (pointerHeld || keyHeld)
    LaunchedEffect(holding, holdMillis) {
        if (!holding) {
            if (progress == 0f || motion == RevoMotion.Off) progress = 0f
            else animate(progress, 0f, animationSpec = tween(140)) { fraction, _ -> progress = fraction }
            return@LaunchedEffect
        }
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        progress = 0f
        val start = withFrameNanos { it }
        while (progress < 1f) {
            val elapsed = withFrameNanos { it } - start
            progress = (elapsed / (holdMillis * 1_000_000f)).coerceIn(0f, 1f)
        }
        if (pointerHeld || keyHeld) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            confirm()
        }
    }

    val shape = RevoTheme.current.smoothCardShape
    val onFill = remember(color) { foreground(color) }
    Box(
        modifier.alpha(if (enabled) 1f else 0.4f)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                if (!enabled) disabled()
                else onLongClick(label = text) { confirm(); true }
            }
            .onFocusChanged { if (!it.isFocused) keyHeld = false }
            .onKeyEvent {
                if (!active || (it.key != Key.Enter && it.key != Key.Spacebar)) return@onKeyEvent false
                keyHeld = it.type == KeyEventType.KeyDown
                true
            }
            .focusable(enabled)
            .pointerInput(active) {
                if (!active) return@pointerInput
                awaitEachGesture {
                    awaitFirstDown().consume()
                    pointerHeld = true
                    try {
                        waitForUpOrCancellation()?.consume()
                    } finally {
                        pointerHeld = false
                    }
                }
            }
            .followTouch(4.dp, active, pressedScale = 0.96f)
            .clip(shape)
            .background(RevoTheme.compactSurface)
            .revoHover(enabled, color = if (RevoTheme.current.dark) color else Color.Unspecified)
            .glassBorder(shape),
        contentAlignment = Alignment.Center,
    ) {
        // Clip the fill and its contrasting text together. Expose just one label to accessibility.
        val padding = Modifier.controlPadding(horizontal = 16.dp, vertical = 9.dp)
        Text(text, padding, color, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Box(
            Modifier.matchParentSize().clearAndSetSemantics {}.drawWithContent {
                if (progress <= 0f) return@drawWithContent
                val filled = size.width * progress
                val start = if (layoutDirection == LayoutDirection.Rtl) size.width - filled else 0f
                clipRect(left = start, right = start + filled) {
                    drawRect(color)
                    this@drawWithContent.drawContent()
                }
            },
            contentAlignment = Alignment.Center,
        ) {
            Text(text, padding, onFill, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
    }
}
