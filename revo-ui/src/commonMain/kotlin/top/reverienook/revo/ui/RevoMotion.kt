// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from ReveriePaint ui/theme/Motion.kt
package top.reverienook.revo.ui

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.FloatSpringSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.ui.graphics.TransformOrigin
import kotlin.math.PI
import kotlin.math.roundToInt

/** Motion presets for transitions and springs. Off resolves motion to its final state immediately. */
enum class RevoMotion(val durationMillis: Int) {
    Smooth(320), Fast(100), Off(0);

    val cardPressScale: Float = 0.96f

    /**
     * Spring for position, size and shape. [durationMillis] is the undamped period, not a timer.
     * A stationary element covers 90% of a step in about 62% of this period at zero [bounce].
     * Reserve positive bounce for soft surfaces. Non-positive durations and [Off] settle immediately.
     */
    fun <T> spatial(
        durationMillis: Int = 300,
        bounce: Float = 0f,
        visibilityThreshold: T? = null,
    ): FiniteAnimationSpec<T> {
        if (this == Off || durationMillis <= 0) return snap()
        val amount = if (bounce.isFinite()) bounce.coerceIn(0f, 0.65f) else 0f
        return spring(1f - amount, spatialStiffness(durationMillis), visibilityThreshold)
    }

    internal val spatialTimeScale: Double get() = if (this == Fast) 0.48 else 1.0

    internal fun spatialStiffness(durationMillis: Int): Float {
        val period = durationMillis * spatialTimeScale
        val omega = (2000.0 * PI / period.coerceIn(32.0, 10_000.0)).toFloat()
        return omega * omega
    }

    /** Bounded interpolation for opacity, light and color. Keeps relative timings in [Fast] mode. */
    fun <T> effects(durationMillis: Int = 140): FiniteAnimationSpec<T> {
        if (this == Off || durationMillis <= 0) return snap()
        val duration = if (this == Fast) (durationMillis * 0.45f).roundToInt().coerceAtLeast(1) else durationMillis
        return tween(durationMillis = duration, easing = EffectEasing)
    }

    val snapBouncy: AnimationSpec<Float>
        get() = spatial(225, bounce = if (this == Fast) 0.25f else 0.32f)

    val springSoft: AnimationSpec<Float>
        get() = spatial(310, bounce = 0.12f)

    internal val touchSpring: FloatSpringSpec
        get() = FloatSpringSpec(0.94f, spatialStiffness(235))

    internal val reboundSpring: FloatSpringSpec
        // A 4% press on a 240 px card needs about 21% overshoot to clear both pixel edges.
        get() = FloatSpringSpec(if (this == Fast) 0.65f else 0.43f, spatialStiffness(265))

    val springSnap: AnimationSpec<Float>
        get() = if (this == Off) snap() else touchSpring

    /** 松手时保留一次明显的回弹，之后快速收稳。 */
    val springJelly: AnimationSpec<Float>
        get() = if (this == Off) snap() else reboundSpring

    /** 通用自适应弹簧：响应三档动效开关 */
    fun <T> springSpec(
        dampingRatio: Float = 0.85f,
        stiffness: Float = 450f,
    ): FiniteAnimationSpec<T> = when (this) {
        Smooth -> spring(dampingRatio = dampingRatio, stiffness = stiffness)
        Fast -> spring(
            dampingRatio = dampingRatio.coerceAtLeast(0.75f),
            stiffness = (stiffness * 2.6f).coerceAtLeast(1100f),
        )
        Off -> snap()
    }

    /** Quick, critically damped movement for controls and small entrances. */
    fun <T> enterSpring(): FiniteAnimationSpec<T> = spatial(220)

    /** Existing callers can keep specifying the normal-speed fade duration. */
    fun <T> exitTween(baseMillis: Int = 160): FiniteAnimationSpec<T> = effects(baseMillis)

    /** 弹层从锚点轻微缩放，避免文字反复回弹 */
    fun <T> popupSpring(): FiniteAnimationSpec<T> = spatial(240)

    /** A shorter spring lets a closing popup change direction without restarting its ease-in. */
    fun <T> popupExitSpec(): FiniteAnimationSpec<T> = spatial(170)

    /** 状态色彩过渡规格（选项高亮、文字和描边渐变） */
    fun <T> colorSpec(): FiniteAnimationSpec<T> = effects()

    /** 弹层动态圆角变形规格（入场约 70ms 后由紧致小圆角平滑过渡至卡片圆角） */
    fun <T> popupCornerSpec(): FiniteAnimationSpec<T> = spatial(240)

    val popupCornerDelayMillis: Long
        get() = when (this) {
            Smooth -> 70L
            Fast -> 20L
            Off -> 0L
        }

    fun popupEnterTransition(origin: TransformOrigin = TransformOrigin(0.5f, 0f)): EnterTransition =
        if (this == Off) EnterTransition.None
        else fadeIn(effects(115)) + scaleIn(popupSpring(), popupStartScale, origin)

    fun popupExitTransition(origin: TransformOrigin = TransformOrigin(0.5f, 0f)): ExitTransition =
        if (this == Off) ExitTransition.None
        else fadeOut(effects(105)) + scaleOut(popupExitSpec(), popupStartScale, origin)

    /** 下拉箭头旋转动画规格 */
    fun chevronSpec(): FiniteAnimationSpec<Float> = spatial(220)

    /** 条件区域展开过渡 */
    fun expandEnter(): EnterTransition = if (this == Off) EnterTransition.None
    else fadeIn(effects(150)) + expandVertically(animationSpec = spatial(285))

    /** 条件区域收起过渡 */
    fun collapseExit(): ExitTransition = if (this == Off) ExitTransition.None
    else fadeOut(effects(120)) + shrinkVertically(animationSpec = spatial(225))
}

internal val RevoMotion.popupStartScale: Float
    get() = when (this) {
        RevoMotion.Smooth -> 0.94f
        RevoMotion.Fast -> 0.97f
        RevoMotion.Off -> 1f
    }

// Start the light change alongside the initial movement, then ease gently into the settled color.
private val EffectEasing = CubicBezierEasing(0.24f, 0f, 0.16f, 1f)
