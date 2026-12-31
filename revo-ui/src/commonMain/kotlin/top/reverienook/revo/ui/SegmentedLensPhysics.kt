// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from ReveriePaint ui/components/LiquidSegmentedBar.kt and ui/home/HomeBottomBar.kt
package top.reverienook.revo.ui

import androidx.compose.runtime.*
import androidx.compose.ui.MotionDurationScale
import kotlinx.coroutines.channels.Channel
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * 通用 N 槽液态弹性滑块物理状态机（对齐主页底栏 `LiquidLensPhysicsState`）：
 * - 单一连续实体滑块 + 非对称起落弹簧（起跳 Q 弹，落槽柔顺无抖动）
 * - 支持任意 N 个等宽槽位的点按切槽与横向拖拽跨槽
 * - 胶囊的尺寸和位置只在布局与绘制时读取，槽内内容无需随帧重组
 */
@Stable
internal class SegmentedLensPhysics(
    initialIndex: Int,
    pressedScale: Float,
    private val dock: Boolean = false,
) {
    // Only the values consumed by drawing need snapshot notifications. Gesture input and
    // integration run on the UI thread, including when touch samples outnumber display frames.
    var curValue by mutableFloatStateOf(initialIndex.toFloat())
        private set
    private var stretch by mutableFloatStateOf(0f)
    var scaleX by mutableFloatStateOf(1f)
        private set
    var scaleY by mutableFloatStateOf(1f)
        private set
    var dragOffsetPx by mutableFloatStateOf(0f)
        private set

    private val pressedScale = if (pressedScale.isFinite() && pressedScale > 0f) pressedScale.coerceIn(0.5f, 2f) else 1f
    private val travelOmega = sqrt(RevoMotion.Smooth.spatialStiffness(if (dock) 300 else 280))
    private val dragOmega = sqrt(RevoMotion.Smooth.spatialStiffness(96))
    private var landingOmega = travelOmega
    private var targetValue = initialIndex.toFloat()
    private var posVelocity = 0f
    private var scaleXVelocity = 0f
    private var scaleYVelocity = 0f
    private var targetDragOffsetPx = 0f
    private var dragOffsetVelocity = 0f
    private var isHolding = false
    private var isDragging = false
    private var pulseSeconds = 0f

    private val wakeChannel = Channel<Unit>(Channel.CONFLATED)
    private var waiting = false

    // Stretch is a smoothed magnitude. A reversal passes through zero velocity
    // without pinching the lens for one frame.
    val stretchedWidth: Float
        get() = scaleX * (1f + stretch * if (dock) 0.19f else 0.16f)

    val stretchedHeight: Float
        get() = scaleY * (1f - stretch * if (dock) 0.15f else 0.13f)

    val liftFraction: Float
        get() {
            val denom = (pressedScale - 1f).coerceAtLeast(0.01f)
            val avgScale = (scaleX + scaleY) * 0.5f
            return ((avgScale - 1f) / denom).coerceIn(0f, 1.15f)
        }

    private fun wake() {
        if (waiting) wakeChannel.trySend(Unit)
    }

    suspend fun awaitWake() {
        while (!needsStepping()) {
            waiting = true
            try {
                wakeChannel.receive()
            } finally {
                waiting = false
            }
        }
    }

    fun needsStepping(): Boolean {
        val restScale = if (isHolding) pressedScale else 1f
        return pulseSeconds > 0f ||
            abs(targetValue - curValue) > 0.0008f ||
            abs(posVelocity) > 0.008f ||
            stretch > 0.0008f ||
            abs(scaleX - restScale) > 0.001f ||
            abs(scaleXVelocity) > 0.008f ||
            abs(scaleY - restScale) > 0.001f ||
            abs(scaleYVelocity) > 0.008f ||
            (dock && (abs(dragOffsetPx - targetDragOffsetPx) > 0.15f || abs(dragOffsetVelocity) > 0.5f))
    }

    fun snapAllToRest(index: Int) {
        val t = index.toFloat()
        curValue = t
        targetValue = t
        posVelocity = 0f
        landingOmega = travelOmega
        stretch = 0f
        scaleX = 1f
        scaleXVelocity = 0f
        scaleY = 1f
        scaleYVelocity = 0f
        dragOffsetPx = 0f
        dragOffsetVelocity = 0f
        targetDragOffsetPx = 0f
        isHolding = false
        isDragging = false
        pulseSeconds = 0f
    }

    fun onGesturePressHold() {
        isHolding = true
        isDragging = false
        wake()
    }

    fun onDockDown(slot: Int) {
        aimAt(slot)
        targetDragOffsetPx = 0f
        pulseSeconds = TapPulseSeconds
        onGesturePressHold()
    }

    fun onGestureDragStart() {
        isHolding = true
        isDragging = true
        pulseSeconds = TapPulseSeconds
        wake()
    }

    fun onGestureDrag(dampedPos: Float, dragDx: Float = 0f) {
        if (!dampedPos.isFinite() || !dragDx.isFinite()) return
        targetDragOffsetPx = dragDx
        isHolding = true
        isDragging = true
        targetValue = dampedPos
        wake()
    }

    fun onGestureEnd(finalTargetIndex: Int, tapPulse: Boolean = false) {
        isHolding = false
        isDragging = false
        targetDragOffsetPx = 0f
        if (tapPulse) {
            pulseSeconds = TapPulseSeconds
        }
        aimAt(finalTargetIndex)
        wake()
    }

    private fun aimAt(index: Int) {
        targetValue = index.toFloat()
        // A quick drag can arrive faster than the resting spring can stop. Choose the
        // minimum critical damping frequency that keeps the existing velocity on this
        // side of the target. A reversal still carries its momentum into the turn.
        val remaining = targetValue - curValue
        landingOmega = if (abs(remaining) > 0.0001f) {
            maxOf(travelOmega, posVelocity / remaining)
        } else travelOmega
    }

    fun onExternalChange(newIndex: Int) {
        if (!isHolding && abs(targetValue - newIndex) > 0.001f) {
            aimAt(newIndex)
            pulseSeconds = TapPulseSeconds
            wake()
        }
    }

    fun stepFrame(dt: Float, speed: RevoMotion, maxIndex: Int): Boolean {
        if (speed == RevoMotion.Off) {
            snapAllToRest(targetValue.roundToInt().coerceIn(0, maxIndex.coerceAtLeast(0)))
            return true
        }
        if (dt <= 0f || !dt.isFinite()) return !needsStepping()
        // Scale time once so a speed change preserves position, momentum and deformation.
        // Substep the soft shell, including late frames. Cap work after a long suspension.
        val elapsed = (dt / speed.spatialTimeScale).coerceAtMost(0.75).toFloat()
        val steps = ceil(elapsed * 240f).toInt().coerceAtLeast(1)
        val h = elapsed / steps
        val omega = if (isDragging) dragOmega else landingOmega
        val decay = exp(-omega * h)
        val stretchGain = 1f - exp(-28f * h)
        val relaxGain = 1f - exp(-36f * h)
        val launchDistance = if (dock) 0.38f else 0.35f

        var curVal = curValue
        var pVelPos = posVelocity
        var deformation = stretch
        var sX = scaleX
        var sXVel = scaleXVelocity
        var sY = scaleY
        var sYVel = scaleYVelocity
        var drag = dragOffsetPx
        var dragVelocity = dragOffsetVelocity
        val dragK = if (isHolding) 1200f else 340f
        val dragC = if (isHolding) 70f else 36f
        val targetVal = targetValue

        for (i in 0 until steps) {
            // Sample in elapsed time, including the part of a pulse inside a long frame.
            val lifted = isHolding || pulseSeconds > h * 0.5f || abs(targetVal - curVal) > launchDistance
            pulseSeconds = (pulseSeconds - h).coerceAtLeast(0f)
            val scaleTarget = if (lifted) pressedScale else 1f
            val scaleK = if (lifted) 350f else 380f
            val scaleXC = if (lifted) 22.5f else 34.3f
            val scaleYC = if (lifted) 25.4f else 35.8f

            // Exact critically damped response over h, independent of the display's refresh rate.
            val offset = curVal - targetVal
            val drift = (pVelPos + omega * offset) * h
            curVal = targetVal + (offset + drift) * decay
            pVelPos = (pVelPos - omega * drift) * decay

            // Soft saturation distinguishes adjacent choices from a jump across the whole row.
            val magnitude = abs(pVelPos)
            val tension = magnitude / sqrt(magnitude * magnitude + 7.5f * 7.5f)
            deformation += (tension - deformation) * if (tension > deformation) stretchGain else relaxGain

            val sxAcc = scaleK * (scaleTarget - sX) - scaleXC * sXVel
            sXVel += sxAcc * h
            sX += sXVel * h

            val syAcc = scaleK * (scaleTarget - sY) - scaleYC * sYVel
            sYVel += syAcc * h
            sY += sYVel * h

            if (dock) {
                dragVelocity += (dragK * (targetDragOffsetPx - drag) - dragC * dragVelocity) * h
                drag += dragVelocity * h
            }
        }

        curValue = curVal
        posVelocity = pVelPos
        stretch = deformation
        scaleX = sX
        scaleXVelocity = sXVel
        scaleY = sY
        scaleYVelocity = sYVel

        if (dock) {
            dragOffsetPx = drag
            dragOffsetVelocity = dragVelocity
        }
        val settled = !needsStepping()
        if (settled && !isHolding) snapAllToRest(targetVal.roundToInt())
        return settled
    }
}

private const val TapPulseSeconds = 0.075f

/** X is in track coordinates (inset removed, mirrored for RTL when required). */
internal class LensDrag(width: Float, count: Int, downX: Float) {
    private val last = count - 1
    private val slotWidth = width / count
    val start = slotAt(downX)
    private val grab = (downX - (start + 0.5f) * slotWidth).coerceIn(-0.35f * slotWidth, 0.35f * slotWidth)

    fun slotAt(x: Float): Int = (x / slotWidth).toInt().coerceIn(0, last)

    fun position(x: Float): Float = dampSegment((x - grab) / slotWidth - 0.5f, last)

    // An up event can carry a newer position than the last move. Keep the original grab offset.
    fun release(x: Float): Int = position(x).roundToInt().coerceIn(0, last)
}

/** Rubber-band travel outside either end is limited to 8% of a slot. */
internal fun dampSegment(position: Float, last: Int): Float {
    val edge = position.coerceIn(0f, last.toFloat())
    return edge + 0.08f * tanh((position - edge) / 0.32f)
}

@Composable
internal fun RunLensAnimation(physics: SegmentedLensPhysics, motion: RevoMotion, count: Int) {
    LaunchedEffect(physics, motion, count) {
        while (true) {
            physics.awaitWake()
            var lastNanos = 0L
            while (true) {
                val now = withFrameNanos { it }
                val factor = coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
                val dt = if (lastNanos == 0L) 1f / 120f else ((now - lastNanos) / 1e9).toFloat()
                lastNanos = now
                val enabled = factor.isFinite() && factor > 0f
                val scaled = if (enabled) dt / factor else 0f
                if (physics.stepFrame(scaled, if (enabled) motion else RevoMotion.Off, count - 1)) break
            }
        }
    }
}
