// SPDX-License-Identifier: GPL-3.0-or-later
// Based on the directional response of ReveriePaint ui/components/Liquid.kt
package top.reverienook.revo.ui

import androidx.compose.animation.core.FloatSpringSpec
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import kotlin.math.abs
import kotlin.math.tanh
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

internal val LocalFixedSurface = staticCompositionLocalOf { false }

@Composable
internal fun fixedSurface(): Boolean = LocalFixedSurface.current || inPlatformDialog()

internal fun jellyDirection(distance: Float, radius: Float): Float = tanh(0.06f * distance / radius)

/** A single spring coordinate. Keep velocity across pointer updates, reflow and reversal. */
internal class RevoSpringAxis(private val threshold: Float = 0.001f) {
    var position by mutableFloatStateOf(0f)
    var target = 0f
    private var velocity = 0f

    fun finish() {
        velocity = 0f
        position = target
    }

    fun step(spring: FloatSpringSpec, dt: Long): Boolean {
        val next = spring.getValueFromNanos(dt, position, target, velocity)
        velocity = spring.getVelocityFromNanos(dt, position, target, velocity)
        val moving = abs(next - target) > threshold || abs(velocity) > threshold * 10f
        if (moving) position = next else finish()
        return moving
    }
}

internal fun frameDelta(nanos: Long, scale: Float): Long =
    if (scale.isFinite() && scale > 0f) {
        (nanos.coerceAtLeast(0) / scale.toDouble()).toLong().coerceAtMost(2_000_000_000L)
    } else 2_000_000_000L

/** One frame loop per moving surface. Pointer samples only replace the target, preserving velocity. */
internal class TouchSpring(
    motion: RevoMotion,
    private val radius: Float,
    private val scope: CoroutineScope,
) {
    private val follow = motion.touchSpring
    private val rebound = motion.reboundSpring
    private var spring = follow
    private var job: Job? = null

    private val x = RevoSpringAxis()
    private val y = RevoSpringAxis()
    private val pressure = RevoSpringAxis()
    val offsetX get() = x.position * radius * 1.4f
    val offsetY get() = y.position * radius * 1.4f
    val pressed get() = pressure.position
    val squashX get() = 0.022f * abs(y.position) + 0.012f * abs(x.position)
    val squashY get() = 0.022f * abs(x.position) + 0.06f * abs(y.position)

    fun track(point: Offset, size: IntSize) {
        if (!point.isValid() || size.width <= 0 || size.height <= 0) return
        spring = follow
        x.target = jellyDirection(point.x - size.width * 0.5f, radius)
        y.target = jellyDirection(point.y - size.height * 0.5f, radius)
        pressure.target = 1f
        runFrames()
    }

    fun release(cancelled: Boolean = false) {
        spring = if (cancelled) follow else rebound
        x.target = 0f
        y.target = 0f
        pressure.target = 0f
        runFrames()
    }

    private fun runFrames() {
        if (job?.isActive == true) return
        job = scope.launch {
            var previous = withFrameNanos { it }
            do {
                val now = withFrameNanos { it }
                val speed = coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
                val dt = frameDelta(now - previous, speed)
                previous = now
                val moving = x.step(spring, dt) or y.step(spring, dt) or pressure.step(spring, dt)
            } while (moving)
        }
    }
}

@Composable
internal fun rememberTouchSpring(maxOffset: Dp, enabled: Boolean = true): TouchSpring? {
    val motion = RevoTheme.motion
    if (!enabled || motion == RevoMotion.Off || fixedSurface() || !LocalWindowInfo.current.isWindowFocused) return null
    val px = with(LocalDensity.current) { maxOffset.toPx() }
    if (!px.isFinite() || px <= 0f) return null
    val scope = rememberCoroutineScope()
    return remember(motion, px) { TouchSpring(motion, px, scope) }
}

/** Keep input coordinates outside the moving layer. Sliders can lock the value axis. */
internal fun Modifier.followLayer(
    touch: TouchSpring?,
    pressedScale: Float = 1f,
    squash: Float = 0f,
    lockX: Boolean = false,
    lockY: Boolean = false,
): Modifier = if (touch == null) this else graphicsLayer {
    val scale = 1f + (pressedScale - 1f) * touch.pressed
    translationX = if (lockX) 0f else touch.offsetX
    translationY = if (lockY) 0f else touch.offsetY
    scaleX = scale * (1f - touch.squashX * squash)
    scaleY = scale * (1f - touch.squashY * squash)
}

/** Observe only. The existing clickable still owns taps, keyboard presses and cancellation. */
internal fun Modifier.followTouch(
    maxOffset: Dp,
    enabled: Boolean = true,
    pressedScale: Float = 1f,
    squash: Float = 0.55f,
): Modifier = composed {
    val touch = rememberTouchSpring(maxOffset, enabled) ?: return@composed this
    pointerInput(touch) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            touch.track(down.position, size)
            var released = false
            try {
                while (true) {
                    val change = awaitPointerEvent(PointerEventPass.Final).changes.firstOrNull { it.id == down.id }
                        ?: break
                    if (!change.pressed) {
                        released = true
                        break
                    }
                    if (change.isConsumed && change.position != change.previousPosition) break
                    touch.track(change.position, size)
                }
            } finally {
                touch.release(cancelled = !released)
            }
        }
    }.followLayer(touch, pressedScale, squash)
}
