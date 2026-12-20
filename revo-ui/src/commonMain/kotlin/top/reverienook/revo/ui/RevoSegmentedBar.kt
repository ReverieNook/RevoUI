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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.key.*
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
import kotlin.math.max
import kotlin.math.roundToInt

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
    LaunchedEffect(physics, motion) {
        while (true) {
            physics.awaitWake()
            var lastNanos = 0L
            while (true) {
                val now = withFrameNanos { it }
                val dt = if (lastNanos == 0L) 1f / 120f else ((now - lastNanos) / 1e9).toFloat()
                    .coerceIn(1f / 240f, 0.04f)
                lastNanos = now
                if (physics.stepFrame(dt, motion, count - 1)) break
            }
        }
    }

    val insetPx = with(LocalDensity.current) { trackPadding.toPx() }
    fun localX(x: Float, width: Float) = if (rtl) width - (x - insetPx) else x - insetPx
    val lens = remember { Path() }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(trackCornerRadius))
            .background(trackColor)
            .selectableGroup()
            .pointerInput(physics, rtl, insetPx, focused) {
                if (!focused) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = true)
                    val width = size.width - 2f * insetPx
                    if (width <= 1f || count <= 0) return@awaitEachGesture
                    val slotW = width / count.toFloat()
                    val touchSlop = viewConfiguration.touchSlop
                    val horizontalDragSlop = max(touchSlop * 0.65f, 8.dp.toPx())
                    val verticalCancelSlop = touchSlop * 0.6f
                    val verticalHitPadPx = 12.dp.toPx()
                    val horizontalHitPadPx = 8.dp.toPx()

                    val downPos = down.position
                    val downLocalX = localX(downPos.x, width).coerceIn(0f, width)
                    val downSlot = (downLocalX / slotW).toInt().coerceIn(0, count - 1)

                    val activePointerId = down.id
                    var dragging = false
                    var cancelled = false
                    var touchedPhysics = false
                    var tapPulse = false
                    var previewSlot = latestSelected
                    var committedSlot: Int? = null
                    var dragGrabOffset = 0f
                    var upPos = downPos
                    var upLocalX = downLocalX
                    var pointerInVerticalRange = true

                    if (downSlot == latestSelected) {
                        physics.onGesturePressHold()
                        touchedPhysics = true
                    }

                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == activePointerId }
                            if (change == null) {
                                cancelled = true
                                break
                            }
                            if (!change.pressed) {
                                if (change.isConsumed) {
                                    cancelled = true
                                } else {
                                    upPos = change.position
                                    upLocalX = localX(change.position.x, width)
                                    pointerInVerticalRange =
                                        change.position.y in -verticalHitPadPx..(size.height + verticalHitPadPx)
                                }
                                break
                            }
                            if (change.isConsumed) {
                                cancelled = true
                                break
                            }

                            val dx = change.position.x - downPos.x
                            val dy = change.position.y - downPos.y
                            val absDx = abs(dx)
                            val absDy = abs(dy)

                            if (!dragging) {
                                if (absDy > touchSlop || (absDy > verticalCancelSlop && absDy > absDx * 1.05f)) {
                                    cancelled = true
                                    break
                                }
                                if (absDx > horizontalDragSlop && absDx > absDy * 1.35f) {
                                    dragging = true
                                    if (downSlot != latestSelected) {
                                        previewSlot = downSlot
                                        tick()
                                    }
                                    val activeCenterX = (previewSlot + 0.5f) * slotW
                                    dragGrabOffset =
                                        (downLocalX - activeCenterX).coerceIn(-slotW * 0.35f, slotW * 0.35f)
                                    physics.onGestureDragStart()
                                    touchedPhysics = true
                                }
                            }

                            if (dragging) {
                                change.consume()
                                val pointerX = localX(change.position.x, width)
                                val rawPos = (pointerX - dragGrabOffset - slotW * 0.5f) / slotW
                                val dampedPos = dampSegment(rawPos, count - 1)
                                physics.onGestureDrag(dampedPos)

                                val newPreview = dampedPos.roundToInt().coerceIn(0, count - 1)
                                if (newPreview != previewSlot) {
                                    previewSlot = newPreview
                                    tick()
                                }
                            }
                        }

                        val finalTarget = when {
                            cancelled -> latestSelected
                            dragging && pointerInVerticalRange -> previewSlot
                            dragging -> latestSelected
                            abs(upPos.x - downPos.x) <= touchSlop &&
                                abs(upPos.y - downPos.y) <= touchSlop &&
                                pointerInVerticalRange &&
                                upLocalX in -horizontalHitPadPx..(width + horizontalHitPadPx) -> {
                                val tapped = (upLocalX / slotW).toInt().coerceIn(0, count - 1)
                                if (tapped != latestSelected) {
                                    tick()
                                    tapPulse = true
                                }
                                tapped
                            }
                            else -> latestSelected
                        }

                        committedSlot = finalTarget
                        if (!cancelled && finalTarget != latestSelected) {
                            eventCommit++
                            latestOnSelect(finalTarget)
                        }
                    } finally {
                        if (touchedPhysics || tapPulse) {
                            physics.onGestureEnd(committedSlot ?: latestSelected, tapPulse = tapPulse)
                        }
                    }
                }
            }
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
                val lift = physics.liftFraction.coerceIn(0f, 1f)
                if (lift > 0f) {
                    val rim = Color.White.copy(alpha = (if (dark) 0.20f else 0.32f) * lift)
                    drawPath(lens, rim, style = Stroke(0.6.dp.toPx()))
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
                    },
            ) {
                repeat(count) { i ->
                    val input = if (active) Modifier else Modifier.segmentInput(
                        index = i,
                        count = count,
                        current = safeSelected,
                        rtl = rtl,
                        onSelect = onSelect,
                    )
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
        role = Role.RadioButton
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
