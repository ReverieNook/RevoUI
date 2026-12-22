// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from ReveriePaint ui/theme/Motion.kt
package top.reverienook.revo.ui

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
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

/** Motion presets for transitions and springs. Off resolves motion to its final state immediately. */
enum class RevoMotion(val durationMillis: Int) {
    Smooth(320), Fast(100), Off(0);

    val cardPressScale: Float = 0.96f

    val snapBouncy: AnimationSpec<Float>
        get() = when (this) {
            Smooth -> spring(dampingRatio = 0.55f, stiffness = 400f)
            Fast -> spring(dampingRatio = 0.70f, stiffness = 1200f)
            Off -> snap()
        }

    val springSoft: AnimationSpec<Float>
        get() = when (this) {
            Smooth -> spring(dampingRatio = 0.85f, stiffness = 350f)
            Fast -> spring(dampingRatio = 0.90f, stiffness = 1200f)
            Off -> snap()
        }

    internal val touchSpring: FloatSpringSpec
        get() = if (this == Fast) FloatSpringSpec(0.95f, 1500f) else FloatSpringSpec(0.90f, 500f)

    internal val reboundSpring: FloatSpringSpec
        get() = if (this == Fast) FloatSpringSpec(0.65f, 1000f) else FloatSpringSpec(0.45f, 260f)

    val springSnap: AnimationSpec<Float>
        get() = if (this == Off) snap() else touchSpring

    /** 果冻回弹：低阻尼晃 2-3 周期（软体容器松手回正） */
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

    /** 面板出入场入场用泛型版本 */
    fun <T> enterSpring(): FiniteAnimationSpec<T> = when (this) {
        Smooth -> spring(dampingRatio = 0.80f, stiffness = 460f)
        Fast -> spring(dampingRatio = 0.88f, stiffness = 1300f)
        Off -> snap()
    }

    /** 面板出场退场用泛型版本（标准模式下 160ms 干脆减速，极速模式 70ms <= 0.1s，关闭模式直接 snap） */
    fun <T> exitTween(baseMillis: Int = 160): FiniteAnimationSpec<T> = when (this) {
        Smooth -> tween(baseMillis, easing = FastOutSlowInEasing)
        Fast -> tween(70, easing = FastOutSlowInEasing)
        Off -> snap()
    }

    /** FlClash 锚点弹层膨胀弹簧（dampingRatio = 0.754, stiffness = 400） */
    fun <T> popupSpring(): FiniteAnimationSpec<T> = when (this) {
        Smooth -> spring(dampingRatio = 0.754f, stiffness = 400f)
        Fast -> spring(dampingRatio = 0.86f, stiffness = 1200f)
        Off -> snap()
    }

    /** 锚点弹层退场曲线（干脆减速收回，与 FlClash prism_ui 一致） */
    fun <T> popupExitSpec(): FiniteAnimationSpec<T> = when (this) {
        Smooth -> tween(durationMillis = 150, easing = FastOutSlowInEasing)
        Fast -> tween(durationMillis = 65, easing = FastOutSlowInEasing)
        Off -> snap()
    }

    /** 状态色彩过渡规格（选项高亮、触发胶囊填充与描边渐变） */
    fun <T> colorSpec(): FiniteAnimationSpec<T> = when (this) {
        Smooth -> tween(durationMillis = 160, easing = FastOutSlowInEasing)
        Fast -> tween(durationMillis = 70, easing = FastOutSlowInEasing)
        Off -> snap()
    }

    /** 弹层动态圆角变形规格（入场约 70ms 后由紧致小圆角平滑过渡至卡片圆角） */
    fun <T> popupCornerSpec(): FiniteAnimationSpec<T> = when (this) {
        Smooth -> spring(dampingRatio = 0.78f, stiffness = 420f)
        Fast -> tween(durationMillis = 70, easing = FastOutSlowInEasing)
        Off -> snap()
    }

    val popupCornerDelayMillis: Long
        get() = when (this) {
            Smooth -> 70L
            Fast -> 20L
            Off -> 0L
        }

    fun popupEnterTransition(origin: TransformOrigin = TransformOrigin(0.5f, 0f)): EnterTransition =
        when (this) {
            Smooth ->
                fadeIn(tween(durationMillis = 120, easing = FastOutSlowInEasing)) +
                    scaleIn(animationSpec = popupSpring(), initialScale = 0.86f, transformOrigin = origin)
            Fast ->
                fadeIn(tween(durationMillis = 60, easing = FastOutSlowInEasing)) +
                    scaleIn(animationSpec = popupSpring(), initialScale = 0.90f, transformOrigin = origin)
            Off -> EnterTransition.None
        }

    fun popupExitTransition(origin: TransformOrigin = TransformOrigin(0.5f, 0f)): ExitTransition =
        when (this) {
            Smooth ->
                fadeOut(popupExitSpec()) +
                    scaleOut(
                        animationSpec = popupExitSpec(),
                        targetScale = 0.88f,
                        transformOrigin = origin,
                    )
            Fast ->
                fadeOut(popupExitSpec()) +
                    scaleOut(
                        animationSpec = popupExitSpec(),
                        targetScale = 0.92f,
                        transformOrigin = origin,
                    )
            Off -> ExitTransition.None
        }

    /** 下拉箭头旋转动画规格 */
    fun chevronSpec(): FiniteAnimationSpec<Float> = when (this) {
        Smooth -> spring(dampingRatio = 0.82f, stiffness = 520f)
        Fast -> spring(dampingRatio = 0.90f, stiffness = 1400f)
        Off -> snap()
    }

    /** 条件区域展开过渡 */
    fun expandEnter(): EnterTransition = when (this) {
        Smooth ->
            fadeIn(tween(durationMillis = 150, easing = FastOutSlowInEasing)) +
                expandVertically(animationSpec = enterSpring())
        Fast ->
            fadeIn(tween(durationMillis = 65, easing = FastOutSlowInEasing)) +
                expandVertically(animationSpec = enterSpring())
        Off -> EnterTransition.None
    }

    /** 条件区域收起过渡 */
    fun collapseExit(): ExitTransition = when (this) {
        Smooth ->
            fadeOut(tween(durationMillis = 120, easing = FastOutSlowInEasing)) +
                shrinkVertically(animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing))
        Fast ->
            fadeOut(tween(durationMillis = 55, easing = FastOutSlowInEasing)) +
                shrinkVertically(animationSpec = tween(durationMillis = 65, easing = FastOutSlowInEasing))
        Off -> ExitTransition.None
    }
}
