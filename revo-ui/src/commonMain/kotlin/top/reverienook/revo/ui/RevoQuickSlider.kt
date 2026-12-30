// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from ReveriePaint ui/components/ReComponents.kt
package top.reverienook.revo.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.progressSemantics
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/**
 * A controlled 0..1 slider. Vertical values increase upwards, horizontal values follow the layout direction.
 * Pass [onClick] to open a fine-tuning popup on tap. Without it a tap sets the value directly.
 * [tapered] selects the size wedge instead of the opacity gradient in the Capy style.
 */
@Composable
fun RevoQuickSlider(
    fraction: Float,
    onFractionChange: (Float) -> Unit,
    label: String,
    valueText: String,
    modifier: Modifier = Modifier,
    orientation: Orientation = Orientation.Horizontal,
    style: RevoQuickSliderStyle = RevoQuickSliderStyle.Classic,
    thickness: Dp = 26.dp,
    tapered: Boolean = false,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    RevoQuickSlider(
        fraction, onFractionChange, label, valueText,
        onInteractionEnd = { _, cancelled -> if (!cancelled) onValueChangeFinished?.invoke() },
        tooltip = { visible -> SliderDragTooltip(visible, orientation == Orientation.Vertical, valueText, fraction) },
        modifier = modifier,
        orientation = orientation,
        style = style,
        thickness = thickness,
        tapered = tapered,
        enabled = enabled,
        onClick = onClick,
    )
}

/**
 * Controlled slider with a custom [tooltip] anchored to the track. The slot stays composed on
 * release for exit animations. [onInteractionEnd] receives the last emitted value even if the
 * host has not recomposed yet. A tap handled by [onClick] does not commit a value.
 */
@Composable
fun RevoQuickSlider(
    fraction: Float,
    onFractionChange: (Float) -> Unit,
    label: String,
    valueText: String,
    onInteractionEnd: (value: Float, cancelled: Boolean) -> Unit,
    tooltip: @Composable (visible: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    orientation: Orientation = Orientation.Horizontal,
    style: RevoQuickSliderStyle = RevoQuickSliderStyle.Classic,
    thickness: Dp = 26.dp,
    tapered: Boolean = false,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val vertical = orientation == Orientation.Vertical
    val reversed = vertical || LocalLayoutDirection.current == LayoutDirection.Rtl
    val focused = LocalWindowInfo.current.isWindowFocused
    val motion = RevoTheme.motion
    val tick = rememberTick()
    val value = fraction.unitFraction()
    val cross = thickness.value.takeIf { it.isFinite() }?.coerceAtLeast(12f) ?: 26f
    val target = maxOf(44f, cross + 6f).dp
    val currentTap by rememberUpdatedState(onClick)
    val currentChange by rememberUpdatedState(onFractionChange)
    val currentFinish by rememberUpdatedState(onInteractionEnd)
    val currentValue by rememberUpdatedState(value)
    var hovered by remember { mutableStateOf(false) }
    var hasFocus by remember { mutableStateOf(false) }
    var dragging by remember { mutableStateOf(false) }
    var speed by remember { mutableFloatStateOf(0f) }
    val animate by rememberUpdatedState(motion != RevoMotion.Off)
    LaunchedEffect(dragging && speed > 0f && animate) {
        if (!animate) speed = 0f
        if (!dragging || speed <= 0f) return@LaunchedEffect
        var lastTime = withFrameNanos { it }
        while (dragging && animate && speed > 0f) {
            withFrameNanos { now ->
                speed = decayQuickDrag(speed, now - lastTime)
                lastTime = now
            }
        }
    }

    fun commit(targetValue: Float): Boolean {
        if (!enabled || !targetValue.isFinite()) return false
        val result = targetValue.unitFraction()
        if (result == currentValue) return false
        currentChange(result)
        currentFinish(result, false)
        return true
    }

    val touch by rememberUpdatedState(rememberTouchSpring(2.5.dp, enabled))
    val focusRing = if (enabled && focused && hasFocus) {
        Modifier.border(1.dp, RevoTheme.colors.accent, RevoTheme.current.smoothCardShape)
    } else Modifier

    Box(
        modifier.then(if (vertical) Modifier.size(target, 175.dp) else Modifier.size(175.dp, target))
            .graphicsLayer { alpha = if (enabled) 1f else 0.38f }
            .then(focusRing)
            .progressSemantics(value)
            .semantics {
                contentDescription = label
                stateDescription = valueText
                if (!enabled) disabled() else {
                    setProgress { commit(it) }
                    if (onClick != null) onClick {
                        onClick()
                        true
                    }
                }
            }
            .onFocusChanged { hasFocus = it.isFocused }
            .onKeyEvent { event ->
                if (!enabled || event.type != KeyEventType.KeyDown) return@onKeyEvent false
                val step = if (reversed) -0.05f else 0.05f
                when (event.key) {
                    Key.DirectionLeft -> if (!vertical) commit(value - step) else return@onKeyEvent false
                    Key.DirectionRight -> if (!vertical) commit(value + step) else return@onKeyEvent false
                    Key.DirectionUp -> if (vertical) commit(value + 0.05f) else return@onKeyEvent false
                    Key.DirectionDown -> if (vertical) commit(value - 0.05f) else return@onKeyEvent false
                    Key.MoveHome -> commit(0f)
                    Key.MoveEnd -> commit(1f)
                    Key.Enter, Key.Spacebar -> (onClick ?: return@onKeyEvent false).invoke()
                    else -> return@onKeyEvent false
                }
                true
            }
            .focusable(enabled)
            .observeMouseHover(enabled) { point, _ -> hovered = point != null }
            .pointerInput(enabled, focused, vertical, reversed, style, cross) {
                if (!enabled || !focused) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val length = (if (vertical) size.height else size.width).toFloat()
                    if (length <= 0f) return@awaitEachGesture
                    val slop = viewConfiguration.touchSlop
                    touch?.track(down.position, size)
                    var lastTime = down.uptimeMillis
                    var lastStep = (currentValue * 50f).toInt()
                    var lastValue: Float? = null
                    var cancelled = true
                    try {
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            if (change.isConsumed) break
                            if (change.pressed) touch?.track(change.position, size)
                            val delta = change.position - down.position
                            val along = abs(if (vertical) delta.y else delta.x)
                            val across = abs(if (vertical) delta.x else delta.y)
                            if (!dragging && across > slop && across > along) break
                            if (!dragging && along > slop) {
                                dragging = true
                                tick()
                            }
                            if (!dragging && change.pressed) continue
                            change.consume()
                            val tap = currentTap
                            if (!dragging && tap != null) {
                                tick()
                                tap()
                                break
                            }

                            val movement = change.position - change.previousPosition
                            if (!dragging || movement != androidx.compose.ui.geometry.Offset.Zero) {
                                val coord = if (vertical) change.position.y else change.position.x
                                val next = style.dragFraction(coord, length, cross, density, reversed)
                                if (dragging && animate) {
                                    val distance = if (vertical) movement.y else movement.x
                                    speed = quickDragSpeed(speed, distance / density, change.uptimeMillis - lastTime)
                                }
                                lastTime = change.uptimeMillis
                                lastValue = next
                                currentChange(next)
                                val step = (next * 50f).toInt()
                                if (step != lastStep) {
                                    lastStep = step
                                    tick()
                                }
                            }
                            if (!change.pressed) {
                                cancelled = false
                                break
                            }
                        }
                    } finally {
                        touch?.release()
                        dragging = false
                        speed = 0f
                        lastValue?.let { currentFinish(it, cancelled) }
                    }
                }
            },
    ) {
        Box(Modifier.matchParentSize().followLayer(touch, lockX = !vertical, lockY = vertical)) {
            QuickSliderTrack(value, style, vertical, cross, tapered, dragging, speed, hovered)
        }
        tooltip(dragging && enabled && focused)
    }
}
