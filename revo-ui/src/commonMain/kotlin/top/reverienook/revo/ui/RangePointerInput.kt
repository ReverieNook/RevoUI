// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalWindowInfo
import kotlin.math.abs

internal enum class RangeHandle { Start, End }

internal data class RangeCapture(val handle: RangeHandle, val heldAt: Float? = null)

/** Pick the visible handle at pointer down, before the preset animation can move past the finger. */
@Composable
internal fun BoxScope.RangePointerInput(
    rtl: Boolean,
    inset: Float,
    start: State<Float>,
    end: State<Float>,
    selection: ClosedFloatingPointRange<Float>,
    valueAt: (Float) -> Float,
    onCapture: (RangeCapture?) -> Unit,
    onChange: (ClosedFloatingPointRange<Float>) -> Unit,
    onFinished: (() -> Unit)?,
) {
    val setHandle by rememberUpdatedState(onCapture)
    val current by rememberUpdatedState(selection)
    val project by rememberUpdatedState(valueAt)
    val change by rememberUpdatedState(onChange)
    val finish by rememberUpdatedState(onFinished)
    val focused = LocalWindowInfo.current.isWindowFocused
    Spacer(
        Modifier.matchParentSize().pointerInput(rtl, inset, focused) {
            if (!focused) return@pointerInput
            awaitEachGesture {
                val down = awaitFirstDown()
                val width = size.width - 2f * inset
                if (width <= 0f) return@awaitEachGesture
                fun localX(x: Float) = (if (rtl) size.width - x else x) - inset
                val origin = localX(down.position.x)
                val a = start.value * width
                val b = end.value * width
                val slop = viewConfiguration.touchSlop
                val nearest = if (origin <= (a + b) / 2f) RangeHandle.Start else RangeHandle.End
                val nearBoth = abs(origin - a) <= slop && abs(origin - b) <= slop
                val at = if (nearest == RangeHandle.Start) start.value else end.value
                var captured: RangeHandle? = null
                var previous = current
                // Hold the touched handle visually without editing the range until horizontal
                // motion wins. A parent scroll or cancellation restores the latest model target.
                if (!nearBoth && abs(at * width - origin) <= slop) setHandle(RangeCapture(nearest, at))
                try {
                    while (true) {
                        val pointer = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        if (pointer.isConsumed) break
                        val x = localX(pointer.position.x)
                        val dx = x - origin
                        val dy = abs(pointer.position.y - down.position.y)
                        val first = captured == null
                        if (first) {
                            if (dy > slop && dy > abs(dx)) break
                            if (pointer.pressed && abs(dx) <= slop) continue
                            captured = when {
                                !nearBoth || dx == 0f -> nearest
                                dx < 0f -> RangeHandle.Start
                                else -> RangeHandle.End
                            }
                            if (pointer.pressed) setHandle(RangeCapture(captured))
                        }
                        pointer.consume()
                        if (first || pointer.position.x != pointer.previousPosition.x) {
                            val value = project(x / width)
                            val next = when (captured) {
                                RangeHandle.Start -> minOf(value, current.endInclusive)..current.endInclusive
                                RangeHandle.End -> current.start..maxOf(value, current.start)
                            }
                            // More than one pointer sample can arrive before the host recomposes.
                            if (next != previous) {
                                previous = next
                                change(next)
                            }
                        }
                        if (!pointer.pressed) {
                            finish?.invoke()
                            break
                        }
                    }
                } finally {
                    setHandle(null)
                }
            }
        },
    )
}
