// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from ReveriePaint ui/components/ReComponents.kt
package top.reverienook.revo.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.progressSemantics
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/** Controlled slider in [valueRange]. Empty, reversed or non-finite ranges disable interaction. */
@Composable
fun RevoSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    enabled: Boolean = true,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    val colors = RevoTheme.colors
    val motion = RevoTheme.motion
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val focused = LocalWindowInfo.current.isWindowFocused
    val start = valueRange.start
    val span = valueRange.endInclusive - start
    val valid = start.isFinite() && span.isFinite() && span > 0f
    val interactive = enabled && valid
    val fraction = if (valid && value.isFinite()) ((value - start) / span).coerceIn(0f, 1f) else 0f
    val currentOnValue by rememberUpdatedState { f: Float -> onValueChange(start + span * f.coerceIn(0f, 1f)) }
    val currentOnRelease by rememberUpdatedState(onValueChangeFinished)
    var hovered by remember { mutableStateOf(false) }
    var isHolding by remember { mutableStateOf(false) }
    var interacting by remember { mutableStateOf(false) }
    val thumbScale by animateFloatAsState(
        when {
            !interactive -> 1f
            isHolding || interacting -> 1.22f
            hovered -> 1.12f
            else -> 1f
        },
        motion.springSpec(dampingRatio = 0.82f, stiffness = 520f),
        label = "sliderThumbScale",
    )
    val trackScaleY by animateFloatAsState(
        if (interacting && interactive) 1.08f else 1f,
        motion.springSpec(dampingRatio = 0.85f, stiffness = 500f),
        label = "sliderTrackScaleY",
    )

    val touch by rememberUpdatedState(rememberTouchSpring(2.dp, interactive))
    val density = LocalDensity.current
    val thumbW = with(density) { 4.dp.toPx() }
    val pad = thumbW / 2f + with(density) { 2.dp.toPx() }

    val currentFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = if (interacting) snap() else motion.springSpec(dampingRatio = 0.94f, stiffness = 780f),
        label = "sliderPosition",
    )
    val safeRange = if (valid) valueRange else 0f..1f
    val progress = if (valid) start + fraction * span else 0f
    Box(
        modifier = modifier.fillMaxWidth().height(44.dp)
            .progressSemantics(progress, safeRange)
            .semantics {
                if (!interactive) disabled()
                else setProgress {
                    val target = it.coerceIn(safeRange)
                    if (target == progress) return@setProgress false
                    onValueChange(target)
                    currentOnRelease?.invoke()
                    true
                }
            }
            .onKeyEvent { event ->
                if (!interactive || event.type != KeyEventType.KeyDown) return@onKeyEvent false
                val step = if (rtl) -0.05f else 0.05f
                val target = when (event.key) {
                    Key.DirectionLeft -> fraction - step
                    Key.DirectionRight -> fraction + step
                    Key.MoveHome -> 0f
                    Key.MoveEnd -> 1f
                    else -> return@onKeyEvent false
                }
                currentOnValue(target)
                currentOnRelease?.invoke()
                true
            }
            .focusable(interactive)
            .observeMouseHover(interactive) { point, _ -> hovered = point != null }
            .pointerInput(interactive, pad, rtl, focused) {
                if (!interactive || !focused) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (size.width <= 2 * pad) return@awaitEachGesture
                    val travel = size.width - 2 * pad
                    val slop = viewConfiguration.touchSlop
                    touch?.track(down.position, size)
                    isHolding = true
                    try {
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            if (change.isConsumed) break
                            if (change.pressed) touch?.track(change.position, size)
                            val delta = change.position - down.position
                            if (!interacting && kotlin.math.abs(delta.y) > slop &&
                                kotlin.math.abs(delta.y) > kotlin.math.abs(delta.x)
                            ) break
                            if (!change.pressed || interacting || kotlin.math.abs(delta.x) > slop) {
                                change.consume()
                                val x = if (rtl) size.width - change.position.x else change.position.x
                                if (!interacting || change.position.x != change.previousPosition.x) {
                                    currentOnValue((x - pad) / travel)
                                }
                                if (!change.pressed) {
                                    currentOnRelease?.invoke()
                                    break
                                }
                                interacting = true
                            }
                        }
                    } finally {
                        touch?.release()
                        interacting = false
                        isHolding = false
                    }
                }
            },
    ) {
        Canvas(Modifier.fillMaxSize().graphicsLayer {
            scaleX = if (rtl) -1f else 1f
            translationY = touch?.offsetY ?: 0f
        }) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas
            val cy = h / 2f

            val minTrackH = minOf(6.dp.toPx(), h)
            val baseTrackH = 13.dp.toPx().coerceIn(minTrackH, maxOf(minTrackH, h))
            val trackH = (baseTrackH * trackScaleY).coerceAtMost(h)
            val trackCorner = androidx.compose.ui.geometry.CornerRadius(trackH / 2f, trackH / 2f)

            val thumbH = (trackH + 4.dp.toPx()).coerceAtMost(h)
            val currentThumbH = thumbH * thumbScale
            val currentThumbW = thumbW * thumbScale
            val thumbCorner = androidx.compose.ui.geometry.CornerRadius(currentThumbW / 2f, currentThumbW / 2f)

            val trackSpan = maxOf(0f, w - 2 * pad)
            val thumbX = pad + currentFraction.coerceIn(0f, 1f) * trackSpan
            val gap = 4.dp.toPx()

            val trackBgColor = if (interactive) colors.panelHi else colors.panelHi.copy(alpha = 0.5f)
            val activeColor = if (interactive) colors.accent else colors.subText.copy(alpha = 0.4f)
            val thumbColor = if (interactive) colors.accent else colors.subText.copy(alpha = 0.5f)

            // 1. 完整背景轨道 (未激活部分: panelHi 高表面色，与莫兰迪底色层次分明)
            drawRoundRect(
                color = trackBgColor,
                topLeft = Offset(0f, cy - trackH / 2f),
                size = androidx.compose.ui.geometry.Size(w, trackH),
                cornerRadius = trackCorner,
            )

            // 2. 激活轨道 (走过部分，留出 gap 与滑块微间隙)
            val activeEnd = maxOf(0f, thumbX - gap)
            if (activeEnd > 0f) {
                drawRoundRect(
                    color = activeColor,
                    topLeft = Offset(0f, cy - trackH / 2f),
                    size = androidx.compose.ui.geometry.Size(activeEnd, trackH),
                    cornerRadius = trackCorner,
                )
            }

            // 3. MD3 垂直圆角指示线滑块
            drawRoundRect(
                color = thumbColor,
                topLeft = Offset(thumbX - currentThumbW / 2f, cy - currentThumbH / 2f),
                size = androidx.compose.ui.geometry.Size(currentThumbW, currentThumbH),
                cornerRadius = thumbCorner,
            )
        }
    }
}
