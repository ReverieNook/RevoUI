// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from ReveriePaint ui/components/LiquidSegmentedBar.kt
package top.reverienook.revo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

/** Text segments with a zero-based [selectedIndex]. Update the selection in [onSelect]. */
@Composable
fun RevoSegmentedBar(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RevoTheme.colors
    RevoSegmentedBar(labels.size, selectedIndex, onSelect, modifier.fillMaxWidth().height(38.dp)) { i, active ->
        Text(
            text = labels[i],
            color = if (active) colors.onAccent else colors.subText,
            fontSize = 12.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * A compact, icon-only segmented control. [labels] supplies one accessible name per tab.
 * The lens previews a drag without changing [selectedIndex] until release. Draw only the
 * glyph in [icon], using the supplied tint and no separate click handler or description.
 */
@Composable
fun RevoIconSegmentedBar(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 18.dp,
    icon: @Composable (index: Int, tint: Color) -> Unit,
) {
    val colors = RevoTheme.colors
    RevoSegmentedBar(
        count = labels.size,
        selectedIndex = selectedIndex,
        onSelect = onSelect,
        modifier = modifier.fillMaxWidth().height(36.dp),
        pillColor = colors.accent.copy(alpha = 0.25f),
    ) { index, active ->
        Box(
            Modifier.size(iconSize).clearAndSetSemantics { contentDescription = labels[index] },
            contentAlignment = Alignment.Center,
        ) {
            icon(index, if (active) colors.accent else colors.icon)
        }
    }
}

/** Give the slot version a bounded height. The active and inactive layers share the same lens path. */
@Composable
fun RevoSegmentedBar(
    count: Int,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    trackColor: Color = RevoTheme.colors.panelHi,
    pillColor: Color = RevoTheme.colors.accent,
    trackCornerRadius: Dp = RevoTheme.corners.md,
    pillCornerRadius: Dp = RevoTheme.corners.sm,
    trackPadding: Dp = 3.dp,
    pressedScale: Float = 1.06f,
    slotContent: @Composable BoxScope.(index: Int, isActive: Boolean) -> Unit,
) {
    if (count <= 0) return
    val safeSelected = selectedIndex.coerceIn(0, count - 1)
    val latestSelected by rememberUpdatedState(safeSelected)
    val latestOnSelect by rememberUpdatedState(onSelect)
    val tick by rememberUpdatedState(rememberTick())
    val motion = RevoTheme.motion
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val focused = LocalWindowInfo.current.isWindowFocused
    val dark = RevoTheme.colors.panel.luminance() < 0.5f
    val physics = remember(count, pressedScale) { SegmentedLensPhysics(safeSelected, pressedScale) }
    var eventCommit by remember { mutableIntStateOf(0) }

    // The host owns selection. A rejected change or lost focus must not leave the lens stranded.
    LaunchedEffect(physics, safeSelected, motion, focused, eventCommit) {
        if (!focused || motion == RevoMotion.Off) physics.snapAllToRest(safeSelected)
        else physics.onExternalChange(safeSelected)
    }
    RunLensAnimation(physics, motion, count)

    val density = LocalDensity.current
    val insetPx = with(density) { trackPadding.roundToPx().toFloat() }
    val rimStroke = remember(density) { Stroke(with(density) { ceil(0.6.dp.toPx()) }) }
    val rimAlpha = if (dark) 0.20f else 0.32f
    fun localX(x: Float, width: Float) = if (rtl) width - (x - insetPx) else x - insetPx
    val lens = remember { Path() }
    val touch by rememberUpdatedState(rememberTouchSpring(3.dp))
    Box(
        modifier = modifier
            .selectableGroup()
            .pointerInput(physics, rtl, insetPx, focused) {
                if (!focused) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = true)
                    val width = size.width - 2f * insetPx
                    if (width <= 1f || count <= 0) return@awaitEachGesture
                    val touchSlop = viewConfiguration.touchSlop
                    val horizontalDragSlop = max(touchSlop * 0.65f, 8.dp.toPx())
                    val verticalHitPadPx = 12.dp.toPx()
                    val horizontalHitPadPx = 8.dp.toPx()

                    val downPos = down.position
                    val downLocalX = localX(downPos.x, width).coerceIn(0f, width)
                    val drag = LensDrag(width, count, downLocalX)
                    val downSlot = drag.start

                    val activePointerId = down.id
                    var dragging = false
                    var touchedPhysics = downSlot == latestSelected
                    var tapPulse = false
                    var previewSlot = latestSelected
                    var committedSlot: Int? = null
                    touch?.track(downPos, size)
                    if (touchedPhysics) physics.onGesturePressHold()

                    try {
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == activePointerId } ?: break
                            if (change.isConsumed) break
                            val point = change.position
                            val x = localX(point.x, width)
                            val dx = abs(point.x - downPos.x)
                            val dy = abs(point.y - downPos.y)
                            if (!change.pressed) {
                                if (dragging) {
                                    change.consume()
                                    committedSlot = drag.release(x)
                                } else if (dx <= touchSlop && dy <= touchSlop &&
                                    point.y in -verticalHitPadPx..(size.height + verticalHitPadPx) &&
                                    x in -horizontalHitPadPx..(width + horizontalHitPadPx)
                                ) {
                                    committedSlot = drag.slotAt(x)
                                    tapPulse = true
                                }
                                break
                            }

                            touch?.track(point, size)
                            if (!dragging) {
                                if (dy > touchSlop && dy > dx) break
                                if (dx <= horizontalDragSlop || dx <= dy) {
                                    // A parent may start scrolling later in the main pass.
                                    awaitPointerEvent(PointerEventPass.Final)
                                    if (change.isConsumed) break
                                    continue
                                }
                                dragging = true
                                if (downSlot != latestSelected) {
                                    previewSlot = downSlot
                                    tick()
                                }
                                physics.onGestureDragStart()
                                touchedPhysics = true
                            }

                            change.consume()
                            val position = drag.position(x)
                            physics.onGestureDrag(position)
                            val next = position.roundToInt().coerceIn(0, count - 1)
                            if (next != previewSlot) {
                                previewSlot = next
                                tick()
                            }
                        }
                    } finally {
                        touch?.release(cancelled = committedSlot == null)
                        if (touchedPhysics || tapPulse) {
                            physics.onGestureEnd(committedSlot ?: latestSelected, tapPulse = tapPulse)
                        }
                    }
                    if (committedSlot != null) {
                        if (committedSlot != previewSlot) tick()
                        if (committedSlot != latestSelected) {
                            eventCommit++
                            latestOnSelect(committedSlot)
                        }
                    }
                }
            }
            .followLayer(touch)
            .clip(RoundedCornerShape(trackCornerRadius))
            .background(trackColor)
            .padding(trackPadding)
            .drawWithContent {
                if (size.width <= 1f || size.height <= 1f) return@drawWithContent
                val slot = size.width / count
                val velocity = physics.visualVelocity / 10f
                val sx = physics.scaleX / (1f - (velocity * 0.55f).coerceIn(-0.14f, 0.14f))
                val sy = physics.scaleY * (1f - (velocity * 0.18f).coerceIn(-0.14f, 0.14f))
                val x = (physics.curValue + 0.5f) * slot
                val cx = if (rtl) size.width - x else x
                val hw = slot * 0.5f * sx
                val hh = center.y * sy
                val radius = pillCornerRadius.toPx()
                val corner = CornerRadius(minOf(hw, radius * sx), minOf(hh, radius * sy))
                lens.reset()
                lens.addRoundRect(RoundRect(Rect(cx - hw, center.y - hh, cx + hw, center.y + hh), corner))
                drawPath(lens, pillColor)
                // Match the inside edge of Modifier.border without rebuilding it as the lens moves.
                val inset = rimStroke.width / 2f
                if (hw > inset && hh > inset) {
                    val lift = physics.liftFraction.coerceIn(0f, 1f)
                    drawRoundRect(
                        color = Color.White.copy(alpha = rimAlpha * (0.4f + 0.6f * lift)),
                        topLeft = Offset(cx - hw + inset, center.y - hh + inset),
                        size = Size(2f * (hw - inset), 2f * (hh - inset)),
                        cornerRadius = CornerRadius(max(0f, corner.x - inset), max(0f, corner.y - inset)),
                        style = rimStroke,
                    )
                }
                drawContent()
            },
    ) {
        repeat(2) { layer ->
            val active = layer == 1
            val clip = if (active) ClipOp.Intersect else ClipOp.Difference
            Row(
                Modifier.fillMaxSize()
                    .then(if (active) Modifier.clearAndSetSemantics {} else Modifier)
                    .drawWithContent {
                        clipPath(lens, clip) { this@drawWithContent.drawContent() }
                    }
                    // Record glyphs once. The moving clip is outside this layer.
                    .graphicsLayer(),
            ) {
                repeat(count) { i ->
                    val input = if (active) Modifier else Modifier.segmentInput(
                        index = i,
                        count = count,
                        current = safeSelected,
                        rtl = rtl,
                        onSelect = onSelect,
                    ).revoHover(shape = RoundedCornerShape(pillCornerRadius))
                    Box(
                        Modifier.weight(1f).fillMaxHeight().then(input),
                        contentAlignment = Alignment.Center,
                    ) {
                        slotContent(i, active)
                    }
                }
            }
        }
    }
}

@Composable
private fun Modifier.segmentInput(
    index: Int,
    count: Int,
    current: Int,
    rtl: Boolean,
    onSelect: (Int) -> Unit,
): Modifier {
    var focused by remember { mutableStateOf(false) }
    val forward = if (rtl) -1 else 1
    return semantics(mergeDescendants = true) {
        role = Role.Tab
        selected = index == current
        onClick { onSelect(index); true }
    }.onKeyEvent { event ->
        if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
        val target = when (event.key) {
            Key.DirectionLeft -> current - forward
            Key.DirectionRight -> current + forward
            Key.Enter, Key.Spacebar -> index
            else -> return@onKeyEvent false
        }
        onSelect(target.coerceIn(0, count - 1))
        true
    }.onFocusChanged { focused = it.isFocused }.focusable()
        .then(if (focused) Modifier.border(1.dp, RevoTheme.colors.accentHi, RoundedCornerShape(RevoTheme.corners.sm))
            else Modifier)
}
