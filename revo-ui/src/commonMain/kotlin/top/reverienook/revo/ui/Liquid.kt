/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

// Adapted from ReveriePaint ui/components/Liquid.kt
package top.reverienook.revo.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale as drawScale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch

/**
 * 液态交互 Modifier 集（交互参数模型参考 Kyant0/LiquidGlass LiquidButton，纯 Compose 复刻）。
 *
 * 按压缩放、倾斜和高光共用 clickable 的 [MutableInteractionSource]。
 *
 * 典型用法：
 * ```
 * val isr = remember { MutableInteractionSource() }
 * Box(Modifier.pressScale(isr).clickable(interactionSource = isr, indication = null) { … })
 * ```
 */

// Filter before collectLatest so a late release cannot interrupt the new press animation.
private fun InteractionSource.activePressEvents() = flow {
    var active: PressInteraction.Press? = null
    interactions.filterIsInstance<PressInteraction>().collect { event ->
        when (event) {
            is PressInteraction.Press -> active = event
            is PressInteraction.Release -> if (event.press === active) active = null else return@collect
            is PressInteraction.Cancel -> if (event.press === active) active = null else return@collect
        }
        emit(event)
    }
}

// Run the spring over a full unit. A 0.01f visibility threshold on the final scale
// would stop a 3% button animation before the first rebound became visible.
private suspend fun Animatable<Float, AnimationVector1D>.releasePress(motion: RevoMotion, cancelled: Boolean) {
    if (cancelled) {
        animateTo(0f, motion.springSnap, initialVelocity = 0f)
        return
    }
    // A scrollable parent can deliver both interactions in one frame. Let a tap travel
    // through the press first, instead of snapping slightly away from rest and back.
    if (value < 0.8f) {
        animateTo(1f, motion.effects((85 * (1f - value)).roundToInt().coerceAtLeast(1)))
    }
    animateTo(0f, motion.springJelly)
}

/** 按下缩放，松手弹回，取消手势时平稳收回 */
fun Modifier.pressScale(source: MutableInteractionSource, pressedScale: Float = 0.96f): Modifier =
    composed {
        val motion = RevoTheme.motion
        if (motion == RevoMotion.Off || !pressedScale.isFinite()) return@composed this
        val pressure = remember(source, motion) { Animatable(0f, visibilityThreshold = 0.001f) }
        LaunchedEffect(pressure) {
            source.activePressEvents().collectLatest { event ->
                when (event) {
                    is PressInteraction.Press -> pressure.animateTo(1f, motion.snapBouncy)
                    is PressInteraction.Release -> pressure.releasePress(motion, cancelled = false)
                    is PressInteraction.Cancel -> pressure.releasePress(motion, cancelled = true)
                }
            }
        }
        graphicsLayer {
            scaleX = 1f + (pressedScale - 1f) * pressure.value
            scaleY = scaleX
        }
    }

/** A brief scale spring when [trigger] changes. No entrance animation or layout size changes. */
fun Modifier.revoBounce(trigger: Any?, strength: Float = 0.09f, enabled: Boolean = true): Modifier = composed {
    val motion = RevoTheme.motion
    val amplitude = if (strength.isFinite()) strength.coerceIn(0f, 0.3f) else 0f
    if (!enabled || amplitude == 0f || motion == RevoMotion.Off) return@composed this
    val displacement = rememberBounceImpulse(trigger, motion)
    graphicsLayer {
        scaleX = 1f + amplitude * displacement.value.coerceIn(-1f, 1f)
        scaleY = scaleX
    }
}

@Composable
internal fun rememberBounceImpulse(trigger: Any?, motion: RevoMotion) =
    rememberImpulse(trigger, motion, 255, 0.60f, -1.30f)

// A switch travels as it lifts. The inward impulse used for a button would visibly
// cancel the thumb's stretch in the middle of the track.
@Composable
internal fun rememberSwitchLift(checked: Boolean, motion: RevoMotion) =
    rememberImpulse(checked, motion, 375, 0.55f, 1.72f)

/**
 * A brief lateral response for a rejected command or validation error. Change [trigger] for
 * each rejection. A null trigger clears the error without starting another shake.
 * It never changes layout or consumes input. Keep the error message visible separately.
 */
fun Modifier.revoShake(trigger: Any?, distance: Dp = 5.dp, enabled: Boolean = true): Modifier = composed {
    val motion = RevoTheme.motion
    if (!enabled || motion == RevoMotion.Off || !distance.value.isFinite() || distance <= 0.dp) return@composed this
    val travel = with(LocalDensity.current) { distance.coerceAtMost(24.dp).toPx() }
    val shift = rememberImpulse(trigger, motion, 175, 0.65f, -1.48f, clearOnNull = true)
    graphicsLayer { translationX = shift.value.coerceIn(-1f, 1f) * travel }
}

@Composable
private fun rememberImpulse(
    trigger: Any?,
    motion: RevoMotion,
    period: Int,
    bounce: Float,
    strength: Float,
    clearOnNull: Boolean = false,
): Animatable<Float, AnimationVector1D> {
    val displacement = remember(motion) { Animatable(0f, visibilityThreshold = 0.001f) }
    val current by rememberUpdatedState(trigger)
    LaunchedEffect(motion) {
        val spec = motion.spatial<Float>(period, bounce, visibilityThreshold = 0.001f)
        // Scale the launch velocity with frequency so Fast changes time, not amplitude.
        val impulse = strength * sqrt(motion.spatialStiffness(period))
        snapshotFlow { current }.drop(1).collect { value ->
            launch {
                if (clearOnNull && value == null) {
                    displacement.animateTo(0f, motion.spatial(130), initialVelocity = 0f)
                } else {
                    val velocity = (displacement.velocity + impulse).coerceIn(-abs(impulse), abs(impulse))
                    displacement.animateTo(0f, spec, initialVelocity = velocity)
                }
            }
        }
    }
    return displacement
}

/** 按压微放大（大按钮，LiquidButton 参数模型：lerp(1, 1+growFraction, progress)） */
fun Modifier.pressGrow(source: MutableInteractionSource, growFraction: Float = 0.04f): Modifier =
    pressScale(source, 1f + growFraction)

/** Follow the active press, including moves after the initial PressInteraction. */
fun Modifier.liquidLean(source: MutableInteractionSource, maxOffset: Dp = 8.dp): Modifier = composed {
    val touch = key(source) { rememberTouchSpring(maxOffset) } ?: return@composed this
    var bounds by remember { mutableStateOf(IntSize.Zero) }
    var pressed by remember(source, touch) { mutableStateOf(false) }
    LaunchedEffect(source, touch) {
        source.activePressEvents().collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> {
                    pressed = true
                    if (interaction.pressPosition.isSpecified) touch.track(interaction.pressPosition, bounds)
                }
                is PressInteraction.Release, is PressInteraction.Cancel -> {
                    pressed = false
                    touch.release(cancelled = interaction is PressInteraction.Cancel)
                }
            }
        }
    }
    onSizeChanged { bounds = it }
        .pointerInput(source, touch) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                while (true) {
                    val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed || change.isConsumed) break
                    if (pressed) touch.track(change.position, size)
                }
            }
        }
        .followLayer(touch)
}

// Scrollable parents can dispatch Press and Release in the same frame. Finish the fade-in
// on a tap, but interrupt it on a cancelled scroll. A new press never queues behind a fade.
private suspend fun InteractionSource.trackHighlight(
    progress: Animatable<Float, AnimationVector1D>,
    motion: () -> RevoMotion,
    onPress: (Offset) -> Unit,
) = coroutineScope {
    var rise: Job? = null
    var fade: Job? = null
    activePressEvents().collect { event ->
        val speed = motion()
        when (event) {
            is PressInteraction.Press -> {
                fade?.cancel()
                rise?.cancel()
                onPress(event.pressPosition)
                rise = launch { progress.animateTo(1f, speed.effects(110)) }
            }
            is PressInteraction.Release, is PressInteraction.Cancel -> {
                val pending = rise
                val cancelled = event is PressInteraction.Cancel
                if (cancelled || speed == RevoMotion.Off) pending?.cancel()
                fade?.cancel()
                fade = launch {
                    pending?.join()
                    progress.animateTo(0f, speed.effects(if (cancelled) 110 else 220))
                }
            }
        }
    }
}

private class HighlightBrushCache {
    var brush: Brush? = null
    var center: Offset = Offset.Unspecified
    var radius: Float = -1f
    var color: Color = Color.Unspecified
    var peakAlpha: Float = -1f
}

/** 高光跟随：按压时在触点画柔和径向高光，指尖移动时高光实时跟随，松手平滑淡出。 */
fun Modifier.liquidHighlight(
    source: MutableInteractionSource,
    color: Color = Color.Unspecified,
    radius: Dp = 56.dp,
    maxAlpha: Float = 0.13f,
    drawBehindContent: Boolean = false,
): Modifier = composed {
    val density = LocalDensity.current
    val rPx = with(density) { radius.toPx() }
    val smallThresholdPx = with(density) { 48.dp.toPx() }
    val colors = RevoTheme.colors
    val isDark = colors.panel.luminance() <= 0.5f
    val effectiveColor = if (color != Color.Unspecified) color else if (isDark) Color.White else colors.text
    val peakAlpha = if (color != Color.Unspecified) maxAlpha else if (isDark) maxAlpha else maxAlpha * 0.65f

    var size by remember { mutableStateOf(IntSize.Zero) }
    var center by remember { mutableStateOf(Offset.Unspecified) }
    val progress = remember(source) { Animatable(0f) }
    val motion by rememberUpdatedState(RevoTheme.motion)
    val brushCache = remember { HighlightBrushCache() }

    LaunchedEffect(source) {
        source.trackHighlight(progress, { motion }) { position ->
            center = if (position.isSpecified) {
                Offset(
                    position.x.coerceIn(0f, size.width.toFloat()),
                    position.y.coerceIn(0f, size.height.toFloat()),
                )
            } else {
                Offset(size.width / 2f, size.height / 2f)
            }
        }
    }

    // 触点跟踪：只观察不消费，不影响既有手势；写 center 仅触发 draw 重绘
    val tracking = pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) break
                center = Offset(
                    change.position.x.coerceIn(0f, size.width.toFloat()),
                    change.position.y.coerceIn(0f, size.height.toFloat()),
                )
            }
        }
    }

    tracking
        .onSizeChanged { size = it }
        .drawWithContent {
            val p = progress.value
            val drawGlow: ContentDrawScope.() -> Unit = {
                if (p > 0.01f && center.isSpecified && this.size.width > 0f && this.size.height > 0f) {
                    val maxDim = max(this.size.width, this.size.height)
                    val minDim = min(this.size.width, this.size.height)
                    val effectiveCenter = if (minDim <= smallThresholdPx) {
                        val cx = this.size.width * 0.5f
                        val cy = this.size.height * 0.5f
                        Offset(cx + (center.x - cx) * 0.25f, cy + (center.y - cy) * 0.25f)
                    } else {
                        center
                    }
                    val effectiveRadius = if (minDim <= smallThresholdPx) {
                        min(rPx, maxDim * (if (drawBehindContent) 0.56f else 0.72f)).coerceAtLeast(1f)
                    } else {
                        rPx.coerceAtLeast(1f)
                    }
                    val brush = if (
                        brushCache.brush != null &&
                        brushCache.center == effectiveCenter &&
                        brushCache.radius == effectiveRadius &&
                        brushCache.color == effectiveColor &&
                        brushCache.peakAlpha == peakAlpha
                    ) {
                        brushCache.brush!!
                    } else {
                        Brush.radialGradient(
                            0.0f to effectiveColor.copy(alpha = peakAlpha),
                            0.35f to effectiveColor.copy(alpha = peakAlpha * 0.50f),
                            0.70f to effectiveColor.copy(alpha = peakAlpha * 0.14f),
                            1.0f to Color.Transparent,
                            center = effectiveCenter,
                            radius = effectiveRadius,
                        ).also {
                            brushCache.brush = it
                            brushCache.center = effectiveCenter
                            brushCache.radius = effectiveRadius
                            brushCache.color = effectiveColor
                            brushCache.peakAlpha = peakAlpha
                        }
                    }
                    drawScale(scale = 0.84f + 0.16f * p, pivot = effectiveCenter) {
                        drawCircle(
                            brush = brush,
                            alpha = p,
                            radius = effectiveRadius,
                            center = effectiveCenter,
                        )
                    }
                }
            }
            if (drawBehindContent) {
                drawGlow()
                drawContent()
            } else {
                drawContent()
                drawGlow()
            }
        }
}

/**
 * 软体果冻：容器级液态变形。按下时整体朝触点倾倒 + 触点侧不等比压扁，
 * 拖动持续跟随，松手以低阻尼弹簧晃动回正（motion.springJelly）。
 *
 * 自带 pointerInput 观察原始按下事件（不消费，不影响子元素点击），
 * 无需外部 interactionSource——用于整条底栏/整块面板这类「软体容器」。
 */
fun Modifier.liquidJelly(maxOffset: Dp = 10.dp): Modifier = liquidJelly(maxOffset, null)

/** Clip the moving highlight and the content together, keeping rounded corners during rebound. */
fun Modifier.liquidJelly(maxOffset: Dp, clipShape: Shape?): Modifier = composed {
    val density = LocalDensity.current
    val maxPx = with(density) { maxOffset.toPx() }.coerceAtLeast(0.01f)
    val motion = RevoTheme.motion
    if (motion == RevoMotion.Off || fixedSurface() || !maxPx.isFinite() || maxOffset <= 0.dp) {
        return@composed if (clipShape == null) this else clip(clipShape)
    }
    val glowR = with(density) { 90.dp.toPx() }
    val glow = remember(glowR) {
        Brush.radialGradient(listOf(Color.White, Color.Transparent), center = Offset.Zero, radius = glowR)
    }
    var held by remember { mutableStateOf(false) }
    var glowCenter by remember { mutableStateOf(Offset.Unspecified) }
    var target by remember { mutableStateOf(Offset.Zero) }
    val pressure = remember(motion) { Animatable(0f, visibilityThreshold = 0.001f) }
    val scope = rememberCoroutineScope()
    val spring = if (held) motion.springSnap else motion.springJelly
    val nx = target.x
    val ny = target.y
    val leanX by revoFloat(maxPx * nx * 1.4f, spring, label = "Jelly X")
    val leanY by revoFloat(maxPx * ny * 1.4f, spring, label = "Jelly Y")
    val squashX by revoFloat(1f - 0.022f * abs(ny) - 0.012f * abs(nx), spring, label = "Jelly width")
    val squashY by revoFloat(1f - 0.022f * abs(nx) - 0.06f * abs(ny), spring, label = "Jelly height")
    val glowAlpha by revoFloat(
        if (held) 0.14f else 0f, if (held) motion.springSnap else motion.springSoft, label = "Jelly glow",
    )

    pointerInput(maxPx, pressure) {
        var pulse: Job? = null
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            held = true
            pulse?.cancel()
            pulse = scope.launch { pressure.animateTo(1f, motion.springSnap) }
            var released = false
            try {
                var change = down
                while (change.pressed) {
                    glowCenter = change.position
                    val dx = change.position.x - size.width / 2f
                    val dy = change.position.y - size.height / 2f
                    target = Offset(jellyDirection(dx, maxPx), jellyDirection(dy, maxPx))
                    change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                    released = !change.pressed
                    if (change.isConsumed && !released) break
                }
            } finally {
                held = false
                target = Offset.Zero
                pulse?.cancel()
                pulse = scope.launch { pressure.releasePress(motion, cancelled = !released) }
            }
        }
    }
        .graphicsLayer {
            if (clipShape != null) {
                shape = clipShape
                clip = true
            }
            translationX = leanX
            translationY = leanY
            // Center taps have zero direction. Keep the same press as a ReveriePaint card.
            val compression = (1f - motion.cardPressScale) * pressure.value
            scaleX = squashX * (1f - compression)
            scaleY = squashY * (1f - compression)
        }
        .drawWithContent {
            drawContent()
            if (glowAlpha > 0.01f && glowCenter.isSpecified) {
                translate(glowCenter.x, glowCenter.y) {
                    drawCircle(glow, radius = glowR, center = Offset.Zero, alpha = glowAlpha)
                }
            }
        }
}

/**
 * 高光扫过（specular sweep）：[trigger] 变化时（跳过首次组合）一道斜向亮带快速掠过。
 * 用于选中态切换的「光擦过」反馈。放在 clip 之后、背景之后调用。
 */
fun Modifier.liquidSheen(trigger: Any?): Modifier = composed {
    val motion = RevoTheme.motion
    if (motion == RevoMotion.Off) return@composed this
    val progress = remember { Animatable(1f) }
    val current by rememberUpdatedState(trigger)
    val speed by rememberUpdatedState(motion)
    LaunchedEffect(progress) {
        snapshotFlow { current }.drop(1).collectLatest {
            progress.snapTo(0f)
            progress.animateTo(1f, speed.effects(420))
        }
    }

    drawWithCache {
        if (size.isEmpty()) return@drawWithCache onDrawWithContent { drawContent() }
        val rtl = layoutDirection == LayoutDirection.Rtl
        val half = size.width * (if (rtl) -0.22f else 0.22f)
        val sheen = Brush.linearGradient(
            colors = listOf(Color.Transparent, Color.White, Color.Transparent),
            start = Offset(-half, 0f),
            end = Offset(half, minOf(size.height, abs(half))),
        )
        onDrawWithContent {
            drawContent()
            val p = progress.value
            if (p >= 0.999f) return@onDrawWithContent
            val x = size.width * ((if (rtl) 1f - p else p) * 2.2f - 0.6f)
            // Move the cached shader without moving the rectangle or allocating a new brush each frame.
            translate(x, 0f) {
                drawRect(sheen, topLeft = Offset(-x, 0f), size = size, alpha = 0.30f * (1f - p))
            }
        }
    }
}

/**
 * 全局兜底光效 indication：替代 Material 默认涟漪。
 *
 * 按下时在触点画径向白柔光，松手淡出。由 RevoTheme
 * `LocalIndication provides LiquidIndication` 统一提供——所有未显式
 * 关闭 indication 的 clickable 自动获得光效。
 *
 * 大面积表面（全屏 scrim 等）自动衰减亮度并限制半径，避免整屏闪光；
 * 小组件光斑半径贴合自身尺寸。Brush 按触点/尺寸惰性缓存，
 * 节点经 IndicationNodeFactory 身份相等复用。
 */
object LiquidIndication : IndicationNodeFactory {

    /** 光斑基准半径上限 */
    private const val BASE_RADIUS_DP = 140f

    override fun create(interactionSource: InteractionSource): Modifier.Node =
        LiquidIndicationNode(interactionSource)

    override fun equals(other: Any?): Boolean = other === this

    override fun hashCode(): Int = "LiquidIndication".hashCode()

    private class LiquidIndicationNode(
        private val source: InteractionSource,
    ) : Modifier.Node(), DrawModifierNode, CompositionLocalConsumerModifierNode {

        private val progress = Animatable(0f)
        private var center: Offset = Offset.Zero

        // Brush 缓存：仅在按压开始 / 尺寸或主题变化时重建一次
        private var cachedBrush: Brush? = null
        private var cachedSize: Size = Size.Unspecified
        private var cachedColor = Color.Unspecified
        private var cachedCenter: Offset = Offset.Unspecified
        private var builtRadius: Float = 0f

        override fun onAttach() {
            coroutineScope.launch {
                progress.snapTo(0f)
                source.trackHighlight(progress, { currentValueOf(LocalRevoStyle).motion }) { position ->
                    center = position
                    cachedBrush = null
                }
            }
        }

        override fun ContentDrawScope.draw() {
            drawContent()
            val p = progress.value
            if (p <= 0.01f || size.width <= 0f || size.height <= 0f) return
            val touch = if (center.isSpecified) center else Offset(size.width / 2f, size.height / 2f)

            val colors = currentValueOf(LocalRevoColors)
            val isDark = colors.panel.luminance() <= 0.5f
            val baseColor = if (isDark) Color.White else colors.text
            val basePeakAlpha = if (isDark) 0.105f else 0.07f

            val maxDim = max(size.width, size.height)
            val minDim = min(size.width, size.height)
            val smallThresholdPx = with(density) { 48.dp.toPx() }
            val effectiveCenter = if (minDim <= smallThresholdPx) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                Offset(cx + (touch.x - cx) * 0.25f, cy + (touch.y - cy) * 0.25f)
            } else {
                touch
            }

            if (
                cachedBrush == null ||
                cachedSize != size ||
                cachedColor != baseColor ||
                cachedCenter != effectiveCenter
            ) {
                val baseRadiusPx = with(density) { BASE_RADIUS_DP.dp.toPx() }
                // 小组件：半径贴合自身；大表面：限制在触点附近
                builtRadius = min(baseRadiusPx, maxDim * 0.65f)
                    .coerceAtLeast(min(maxDim * 0.52f, with(density) { 24.dp.toPx() }))
                    .coerceAtLeast(1f)
                // 大面积表面（scrim 等）按尺寸衰减亮度，避免整屏白闪
                val alphaScale = if (maxDim > builtRadius * 3f) 0.45f else 1f
                val peakAlpha = basePeakAlpha * alphaScale
                cachedBrush = Brush.radialGradient(
                    0.0f to baseColor.copy(alpha = peakAlpha),
                    0.35f to baseColor.copy(alpha = peakAlpha * 0.50f),
                    0.70f to baseColor.copy(alpha = peakAlpha * 0.14f),
                    1.0f to Color.Transparent,
                    center = effectiveCenter,
                    radius = builtRadius,
                )
                cachedSize = size
                cachedColor = baseColor
                cachedCenter = effectiveCenter
            }
            val brush = cachedBrush ?: return

            // 裁剪到组件边界，防止光斑溢出到相邻元素
            clipRect(right = size.width, bottom = size.height) {
                drawScale(scale = 0.84f + 0.16f * p, pivot = effectiveCenter) {
                    drawCircle(
                        brush = brush,
                        alpha = p,
                        center = effectiveCenter,
                        radius = builtRadius,
                    )
                }
            }
        }
    }
}
