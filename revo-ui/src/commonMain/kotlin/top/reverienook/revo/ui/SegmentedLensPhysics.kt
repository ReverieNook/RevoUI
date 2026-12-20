// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from ReveriePaint ui/components/LiquidSegmentedBar.kt
package top.reverienook.revo.ui

import androidx.compose.runtime.*
import kotlinx.coroutines.channels.Channel
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.tanh

/**
 * 通用 N 槽液态弹性滑块物理状态机（对齐主页底栏 `LiquidLensPhysicsState`）：
 * - 单一连续实体滑块 + 非对称起落弹簧（起跳 Q 弹，落槽柔顺无抖动）
 * - 支持任意 N 个等宽槽位的点按切槽与横向拖拽跨槽
 * - 动画全程仅在 `graphicsLayer` / `drawWithContent` 阶段读取状态，零 Compose 重组
 */
@Stable
internal class SegmentedLensPhysics(initialIndex: Int, private val pressedScale: Float) {
    var curValue by mutableFloatStateOf(initialIndex.toFloat())
    var targetValue by mutableFloatStateOf(initialIndex.toFloat())
    var posVelocity by mutableFloatStateOf(0f)
    var visualVelocity by mutableFloatStateOf(0f)

    var scaleX by mutableFloatStateOf(1f)
    var scaleXVelocity by mutableFloatStateOf(0f)

    var scaleY by mutableFloatStateOf(1f)
    var scaleYVelocity by mutableFloatStateOf(0f)

    var isHolding by mutableStateOf(false)
    var isDragging by mutableStateOf(false)
    var holdPulseFrames by mutableIntStateOf(0)

    private val wakeChannel = Channel<Unit>(Channel.CONFLATED)

    val liftFraction: Float
        get() {
            val denom = (pressedScale - 1f).coerceAtLeast(0.01f)
            val avgScale = (scaleX + scaleY) * 0.5f
            return ((avgScale - 1f) / denom).coerceIn(0f, 1.15f)
        }

    private fun wake() {
        wakeChannel.trySend(Unit)
    }

    suspend fun awaitWake() {
        if (needsStepping()) return
        wakeChannel.receive()
    }

    fun needsStepping(): Boolean {
        return isHolding ||
            holdPulseFrames > 0 ||
            abs(targetValue - curValue) > 0.0008f ||
            abs(posVelocity) > 0.008f ||
            abs(visualVelocity) > 0.01f ||
            abs(scaleX - 1f) > 0.001f ||
            abs(scaleXVelocity) > 0.008f ||
            abs(scaleY - 1f) > 0.001f ||
            abs(scaleYVelocity) > 0.008f
    }

    fun snapAllToRest(index: Int) {
        val t = index.toFloat()
        curValue = t
        targetValue = t
        posVelocity = 0f
        visualVelocity = 0f
        scaleX = 1f
        scaleXVelocity = 0f
        scaleY = 1f
        scaleYVelocity = 0f
        isHolding = false
        isDragging = false
        holdPulseFrames = 0
    }

    fun onGesturePressHold() {
        isHolding = true
        isDragging = false
        wake()
    }

    fun onGestureDragStart() {
        isHolding = true
        isDragging = true
        holdPulseFrames = 6
        wake()
    }

    fun onGestureDrag(dampedPos: Float) {
        isHolding = true
        isDragging = true
        targetValue = dampedPos
        wake()
    }

    fun onGestureEnd(finalTargetIndex: Int, tapPulse: Boolean = false) {
        isHolding = false
        isDragging = false
        if (tapPulse) {
            holdPulseFrames = 6
        }
        targetValue = finalTargetIndex.toFloat()
        wake()
    }

    fun onExternalChange(newIndex: Int) {
        val t = newIndex.toFloat()
        if (!isHolding && abs(targetValue - t) > 0.001f) {
            targetValue = t
            holdPulseFrames = 6
            wake()
        }
    }

    fun stepFrame(dt: Float, speed: RevoMotion, maxIndex: Int): Boolean {
        if (speed == RevoMotion.Off) {
            snapAllToRest(targetValue.roundToInt().coerceIn(0, maxIndex))
            return true
        }

        if (holdPulseFrames > 0) {
            holdPulseFrames -= 1
        }

        val posDist = abs(targetValue - curValue)
        val inLaunchPhase = posDist > 0.35f
        val wantPressed = isHolding || holdPulseFrames > 0 || inLaunchPhase

        val scaleTarget = if (wantPressed) pressedScale else 1f
        val fast = speed == RevoMotion.Fast

        val posK = when {
            isDragging -> 1600f
            fast -> 1250f
            else -> 460f
        }
        val posC = when {
            isDragging -> 80f
            fast -> 68f
            else -> 38.5f
        }

        val scaleK: Float
        val scaleXC: Float
        val scaleYC: Float
        if (fast) {
            scaleK = 900f
            scaleXC = 52f
            scaleYC = 54f
        } else if (wantPressed) {
            scaleK = 350f
            scaleXC = 22.5f
            scaleYC = 25.4f
        } else {
            scaleK = 380f
            scaleXC = 34.3f
            scaleYC = 35.8f
        }

        val steps = ceil((dt * 240f).toDouble()).toInt().coerceIn(1, 8)
        val h = dt / steps

        var curVal = curValue
        var pVelPos = posVelocity
        var visVel = visualVelocity
        var sX = scaleX
        var sXVel = scaleXVelocity
        var sY = scaleY
        var sYVel = scaleYVelocity
        val targetVal = targetValue

        for (i in 0 until steps) {
            val posAcc = posK * (targetVal - curVal) - posC * pVelPos
            pVelPos += posAcc * h
            curVal += pVelPos * h

            val clampedVel = if (wantPressed) pVelPos.coerceIn(-10f, 10f) else (pVelPos * 0.55f).coerceIn(-6f, 6f)
            val velFollowRate = if (wantPressed) 22f else 30f
            visVel += (clampedVel - visVel) * min(1f, h * velFollowRate)

            val sxAcc = scaleK * (scaleTarget - sX) - scaleXC * sXVel
            sXVel += sxAcc * h
            sX += sXVel * h

            val syAcc = scaleK * (scaleTarget - sY) - scaleYC * sYVel
            sYVel += syAcc * h
            sY += sYVel * h
        }

        curValue = curVal
        posVelocity = pVelPos
        visualVelocity = visVel
        scaleX = sX
        scaleXVelocity = sXVel
        scaleY = sY
        scaleYVelocity = sYVel

        val settled = !wantPressed && !needsStepping()
        if (settled) snapAllToRest(targetVal.roundToInt())
        return settled
    }
}

/** Rubber-band travel outside either end is limited to 8% of a slot. */
internal fun dampSegment(position: Float, last: Int): Float {
    val edge = position.coerceIn(0f, last.toFloat())
    return edge + 0.08f * tanh((position - edge) / 0.32f)
}
