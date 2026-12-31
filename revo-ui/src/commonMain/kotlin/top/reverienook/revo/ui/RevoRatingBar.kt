// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.progressSemantics
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

internal fun ratingAt(x: Float, width: Int, stars: Int, rtl: Boolean): Int {
    if (width <= 0 || stars <= 0 || !x.isFinite()) return 0
    val fromStart = if (rtl) width - x else x
    return (fromStart / width * stars).toInt().coerceIn(0, stars - 1) + 1
}

/**
 * Tap or scrub to rate, tap the selected star again to clear. [stars] is bounded to 1..10.
 * Mouse hover previews a rating without changing the value.
 * A vertical gesture is left to the surrounding scroll container.
 */
@Composable
fun RevoRatingBar(
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    stars: Int = 5,
    enabled: Boolean = true,
    color: Color = RevoTheme.colors.accent,
) {
    val count = stars.coerceIn(1, 10)
    val current = value.coerceIn(0, count)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val focused = LocalWindowInfo.current.isWindowFocused
    val tick by rememberUpdatedState(rememberTick())
    val latest by rememberUpdatedState(current)
    val change by rememberUpdatedState(onValueChange)
    var pressed by remember { mutableIntStateOf(0) }
    var preview by remember(enabled, focused, count, rtl) { mutableIntStateOf(0) }
    Row(
        modifier.width(44.dp * count).heightIn(min = 44.dp)
            .progressSemantics(current.toFloat(), 0f..count.toFloat(), steps = count - 1)
            .semantics {
                if (!enabled) disabled()
                else setProgress { requested ->
                    if (!requested.isFinite()) return@setProgress false
                    val next = requested.roundToInt().coerceIn(0, count)
                    if (next == current) return@setProgress false
                    change(next)
                    true
                }
            }
            .onKeyEvent {
                if (!enabled || it.type != KeyEventType.KeyDown) return@onKeyEvent false
                val delta = if (rtl) -1 else 1
                val next = when (it.key) {
                    Key.DirectionLeft -> current - delta
                    Key.DirectionRight -> current + delta
                    Key.DirectionUp -> current + 1
                    Key.DirectionDown -> current - 1
                    Key.MoveHome -> 0
                    Key.MoveEnd -> count
                    else -> return@onKeyEvent false
                }.coerceIn(0, count)
                if (next != current) change(next)
                true
            }
            .focusable(enabled)
            .observeMouseHover(enabled) { point, size ->
                preview = if (point == null) 0 else ratingAt(point.x, size.width, count, rtl)
            }
            .pointerInput(enabled, count, rtl, focused) {
                if (!enabled || !focused) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown()
                    if (size.width == 0) return@awaitEachGesture
                    val slop = viewConfiguration.touchSlop
                    var dragging = false
                    var last = latest
                    pressed = ratingAt(down.position.x, size.width, count, rtl)
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val finger = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (finger.isConsumed) break
                            val delta = finger.position - down.position
                            if (!dragging && abs(delta.y) > slop && abs(delta.y) > abs(delta.x)) break
                            if (abs(delta.x) > slop) dragging = true
                            pressed = ratingAt(finger.position.x, size.width, count, rtl)
                            if (dragging || !finger.pressed) {
                                finger.consume()
                                val next = if (!dragging && pressed == last) 0 else pressed
                                if (next != last) {
                                    last = next
                                    tick()
                                    change(next)
                                }
                            }
                            if (!finger.pressed) break
                        }
                    } finally {
                        pressed = 0
                    }
                }
            }
            .graphicsLayer { alpha = if (enabled) 1f else 0.42f },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val colors = RevoTheme.colors
        val idle = lerp(colors.panelHi, colors.subText, 0.32f)
        // One moving boundary lights the stars in order. Scrubbing still follows the finger.
        val sweep = rememberRevoPosition(current.toFloat(), pressed != 0, durationMillis = 295, label = "ratingSweep")
        for (index in 1..count) {
            val hint = revoFloat(
                when {
                    preview == 0 -> 0f
                    index <= preview -> 0.72f
                    else -> -0.62f
                }, RevoTheme.motion.effects(100), "starPreview",
            )
            val lift = revoFloat(
                when {
                    index == pressed -> 1f
                    index == preview -> 0.72f
                    else -> 0f
                }, RevoTheme.motion.snapBouncy, label = "starLift",
            )
            fun amount() = (sweep.value - (index - 1)).revoFraction()
            Spacer(
                Modifier.weight(1f).height(32.dp)
                    .graphicsLayer {
                        val fill = amount()
                        val base = 0.89f + 0.11f * fill + 0.44f * fill * (1f - fill)
                        scaleX = base + (1.18f - base) * lift.value
                        scaleY = scaleX
                    }
                    .drawWithCache {
                        val star = roundedStar(size.center, size.minDimension * 0.48f)
                        onDrawBehind {
                            val fill = amount()
                            val previewTint = if (hint.value >= 0f) 1f else 0f
                            val weight = fill + (previewTint - fill) * abs(hint.value)
                            drawPath(star, lerp(idle, color, weight))
                        }
                    },
            )
        }
    }
}

private fun roundedStar(center: Offset, radius: Float): Path {
    val vertices = List(10) { index ->
        val angle = PI * (index / 5.0 - 0.5)
        val length = if (index % 2 == 0) radius else radius * 0.54f
        center + Offset(cos(angle).toFloat(), sin(angle).toFloat()) * length
    }
    return Path().apply {
        val start = (vertices.last() + vertices.first()) / 2f
        moveTo(start.x, start.y)
        for (i in vertices.indices) {
            val point = vertices[i]
            val prev = vertices[(i + 9) % 10]
            val next = vertices[(i + 1) % 10]
            val round = if (i % 2 == 0) 0.23f else 0.12f
            val a = point + (prev - point) * round
            val b = point + (next - point) * round
            lineTo(a.x, a.y)
            quadraticTo(point.x, point.y, b.x, b.y)
        }
        close()
    }
}
