// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from ReveriePaint ui/home/HomeBottomBar.kt
package top.reverienook.revo.ui

import androidx.compose.animation.core.EaseOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign

private val DockInset = 3.dp

private class Destination(
    val selected: State<Boolean>,
    val enabled: State<Boolean>,
    val action: State<() -> Unit>,
    val label: State<String>,
    val icon: State<@Composable () -> Unit>,
)

private class Dock {
    // Physical order also works for RTL, including after inserting or removing a tab.
    val positions = mutableStateMapOf<Destination, Int>()
    val slots by derivedStateOf { positions.keys.sortedBy { positions[it] } }
    val selected by derivedStateOf { slots.indexOfFirst { it.selected.value } }
    val hasSelection by derivedStateOf { selected >= 0 }
    var released by mutableIntStateOf(0)
}

private val LocalDock = staticCompositionLocalOf<Dock?> { null }

/** A 48 dp floating glass dock. Each [RevoNavigationBarItem] remains a single accessible tab. */
@Composable
fun RevoNavigationBar(
    modifier: Modifier = Modifier,
    glass: RevoGlass = RevoGlass.Dock,
    content: @Composable RowScope.() -> Unit,
) {
    val shadowColor = Color.Black.copy(alpha = if (RevoTheme.current.dark) 0.36f else 0.11f)
    val dock = remember { Dock() }
    val cutout = remember { Path() }
    val slots = dock.slots
    val active = dock.hasSelection
    val motion = RevoTheme.motion
    val touch by rememberUpdatedState(rememberTouchSpring(3.dp, active))
    val animate by rememberUpdatedState(motion != RevoMotion.Off)
    val focused = LocalWindowInfo.current.isWindowFocused
    val lens = remember(slots) { SegmentedLensPhysics(dock.selected.coerceAtLeast(0), 1.24f, dock = true) }
    val tick by rememberUpdatedState(rememberTick())
    if (active) {
        RunLensAnimation(lens, motion, slots.size)
        SyncDockSelection(dock, lens, motion, focused)
    }
    Box(
        modifier.fillMaxWidth().height(48.dp).selectableGroup().pointerInput(lens, focused, active) {
            if (!focused || !active) return@pointerInput
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val inset = DockInset.roundToPx().toFloat()
                val width = size.width - 2f * inset
                if (width <= 1f) return@awaitEachGesture
                val drag = LensDrag(width, slots.size, (down.position.x - inset).coerceIn(0f, width))
                val start = drag.start
                if (!slots[start].enabled.value) return@awaitEachGesture
                val slop = minOf(viewConfiguration.touchSlop * 0.4f, 6.dp.toPx())
                var dragging = false
                var preview = start
                var target: Int? = null
                if (start != dock.selected) tick()
                touch?.track(down.position, size)
                if (animate) lens.onDockDown(start)
                try {
                    while (true) {
                        val change = awaitPointerEvent(PointerEventPass.Initial).changes
                            .firstOrNull { it.id == down.id } ?: break
                        if (change.isConsumed) break
                        val delta = change.position - down.position
                        if (!change.pressed) {
                            // The selectable handles taps, keyboard activation and accessibility.
                            if (dragging) {
                                change.consume()
                                val end = drag.release(change.position.x - inset)
                                if (slots[end].enabled.value) {
                                    if (end != preview) tick()
                                    target = end
                                }
                            } else if (abs(delta.y) <= viewConfiguration.touchSlop && slots[start].enabled.value) {
                                target = start
                            }
                            break
                        }
                        touch?.track(change.position, size)
                        if (!dragging) {
                            if (abs(delta.y) > viewConfiguration.touchSlop && abs(delta.y) > abs(delta.x)) break
                            if (abs(delta.x) <= slop || abs(delta.x) <= abs(delta.y)) {
                                awaitPointerEvent(PointerEventPass.Final)
                                if (change.isConsumed) break
                                continue
                            }
                            dragging = true
                        }
                        change.consume()
                        val pos = drag.position(change.position.x - inset)
                        if (animate) lens.onGestureDrag(pos, delta.x)
                        val next = pos.roundToInt().coerceIn(slots.indices)
                        if (preview != next && slots[next].enabled.value) tick()
                        preview = next
                    }
                } finally {
                    touch?.release(cancelled = target == null)
                    if (animate) lens.onGestureEnd(target ?: dock.selected.coerceAtLeast(0))
                }
                if (dragging && target != null && target != dock.selected) slots[target].action.value()
                dock.released++
            }
        },
    ) {
        Box(
            Modifier.matchParentSize().graphicsLayer {
                val lift = lens.liftFraction.coerceIn(0f, 1f)
                val grow = 1f + 7.dp.toPx() * lift / size.width.coerceAtLeast(1f)
                translationX = touch?.offsetX ?: 0f
                translationY = touch?.offsetY ?: 0f
                scaleX = grow
                scaleY = grow
            }.shadow(6.dp, CircleShape, clip = false, ambientColor = shadowColor, spotColor = shadowColor)
                .glassSurface(glass, CircleShape),
        )
        Box(
            Modifier.fillMaxSize().padding(DockInset).graphicsLayer {
                val shift = (lens.dragOffsetPx / size.width.coerceAtLeast(1f)).coerceIn(-1f, 1f)
                translationX = (touch?.offsetX ?: 0f) + 4.dp.toPx() * shift.sign * EaseOut.transform(abs(shift))
                translationY = touch?.offsetY ?: 0f
            }.drawWithContent {
                if (active) {
                    val slot = size.width / slots.size
                    val cx = (lens.curValue + 0.5f) * slot
                    val hw = lens.pillWidth(slot) * 0.5f
                    val hh = lens.pillHeight(size.height) * 0.5f
                    val rect = Rect(cx - hw, center.y - hh, cx + hw, center.y + hh)
                    cutout.reset()
                    cutout.addRoundRect(RoundRect(rect, CornerRadius(minOf(hw, hh))))
                }
                drawContent()
            },
            contentAlignment = AbsoluteAlignment.CenterLeft,
        ) {
            // Only the stationary row receives input. The same moving path clips both sets
            // of recorded glyphs, so crossing a slot never remeasures its label.
            CompositionLocalProvider(LocalDock provides dock) {
                Row(
                    Modifier.fillMaxSize().drawWithContent {
                        if (!active) drawContent()
                        else clipPath(cutout, ClipOp.Difference) { this@drawWithContent.drawContent() }
                    }.graphicsLayer(),
                    verticalAlignment = Alignment.CenterVertically,
                    content = content,
                )
            }
            if (active) {
                FloatingPill(lens, slots.size)
                HighlightedLabels(lens, slots, cutout)
            }
        }
    }
}

// Isolate the host's selection and rejected-drag reconciliation from the two glyph layers.
@Composable
private fun SyncDockSelection(dock: Dock, lens: SegmentedLensPhysics, motion: RevoMotion, focused: Boolean) {
    val selected = dock.selected
    LaunchedEffect(lens, selected, motion, focused, dock.released) {
        if (selected < 0) return@LaunchedEffect
        if (!focused || motion == RevoMotion.Off) lens.snapAllToRest(selected)
        else lens.onExternalChange(selected)
    }
}

@Composable
private fun HighlightedLabels(lens: SegmentedLensPhysics, slots: List<Destination>, cutout: Path) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Row(
        Modifier.fillMaxSize().clearAndSetSemantics {}.drawWithContent {
            clipPath(cutout) { this@drawWithContent.drawContent() }
        },
    ) {
        for (i in slots.indices) {
            val index = if (rtl) slots.lastIndex - i else i
            val item = slots[index]
            key(item) {
                DockLabel(
                    Modifier.weight(1f).fillMaxHeight().graphicsLayer {
                        // A partially covered glyph must align with its unselected half.
                        // Magnify only the fully covered tab around its own fixed center.
                        val margin = lens.stretchedWidth - 1f - 2f * abs(lens.curValue - index)
                        val coverage = (margin / 0.24f).coerceIn(0f, 1f)
                        val gain = coverage * coverage * (3f - 2f * coverage)
                        val zoom = 1f + 0.13f * lens.liftFraction * gain
                        scaleX = zoom
                        scaleY = zoom
                    },
                    item.label.value, item.icon.value,
                    highlighted = true, enabled = item.enabled.value,
                )
            }
        }
    }
}

// Round the capsule, never the slot pitch. The fill, shadow and clipped labels
// must share one center and circular ends at every aspect ratio.
private fun SegmentedLensPhysics.pillWidth(slot: Float) = (slot * stretchedWidth).roundToInt()
private fun SegmentedLensPhysics.pillHeight(height: Float) = (height * stretchedHeight).roundToInt()

@Composable
private fun BoxScope.FloatingPill(lens: SegmentedLensPhysics, count: Int) {
    val colors = RevoTheme.colors
    val dark = colors.panel.luminance() < 0.5f
    val rest = Color.White.copy(alpha = if (dark) 0.16f else 0.96f)
    val lifted = if (dark) lerp(colors.panelHi, Color.White, 0.12f).copy(alpha = 0.96f) else Color.White
    Box(
        Modifier.matchParentSize().layout { measurable, constraints ->
            val width = constraints.maxWidth
            val height = constraints.maxHeight
            val slot = width.toFloat() / count
            val pill = measurable.measure(Constraints.fixed(lens.pillWidth(slot), lens.pillHeight(height.toFloat())))
            layout(width, height) {
                pill.placeWithLayer(0, 0) {
                    translationX = (lens.curValue + 0.5f) * slot - size.width / 2f
                    translationY = (height - size.height) / 2f
                    shape = CircleShape
                    val lift = lens.liftFraction.coerceIn(0f, 1f)
                    shadowElevation = 2.dp.toPx() + 12.dp.toPx() * lift
                    val shadowAlpha = if (dark) 0.22f + 0.22f * lift else 0.07f + 0.09f * lift
                    ambientShadowColor = Color.Black.copy(alpha = shadowAlpha)
                    spotShadowColor = ambientShadowColor
                    clip = true
                }
            }
        }.drawBehind { drawRect(lerp(rest, lifted, lens.liftFraction.coerceIn(0f, 1f))) },
    )
}

/** One tab in [RevoNavigationBar]. Update [selected] from the same state that drives the destination. */
@Composable
fun RowScope.RevoNavigationBarItem(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: @Composable () -> Unit,
) {
    RevoNavigationBarItem(rememberUpdatedState(selected), onClick, label, modifier, enabled, icon)
}

/** Observe selection in semantics and in the moving lens, without recomposing both icon rows. */
@Composable
fun RowScope.RevoNavigationBarItem(
    selected: State<Boolean>,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: @Composable () -> Unit,
) {
    val dock = LocalDock.current
    val active = rememberUpdatedState(enabled)
    val action = rememberUpdatedState(onClick)
    val title = rememberUpdatedState(label)
    val image = rememberUpdatedState(icon)
    val item = remember(selected) { Destination(selected, active, action, title, image) }
    DisposableEffect(dock, item) { onDispose { dock?.positions?.remove(item) } }
    val colors = RevoTheme.colors
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val showFocus = focused && LocalInputModeManager.current.inputMode == InputMode.Keyboard
    DockLabel(
        modifier.weight(1f).fillMaxHeight()
            .onPlaced { coordinates -> dock?.positions?.set(item, coordinates.positionInParent().x.roundToInt()) }
            .tabHover(enabled, shape = CircleShape)
            .clickable(source, indication = null, enabled = enabled, role = Role.Tab, onClick = onClick)
            .semantics { this.selected = selected.value }
            .background(
                if (showFocus && !selected.value) colors.accent.copy(alpha = 0.09f) else Color.Transparent,
                CircleShape,
            ),
        label, icon, highlighted = dock == null && selected.value, enabled = enabled,
    )
}

@Composable
private fun DockLabel(
    modifier: Modifier,
    label: String,
    icon: @Composable () -> Unit,
    highlighted: Boolean,
    enabled: Boolean,
) {
    val colors = RevoTheme.colors
    val idle = if (RevoTheme.current.dark) colors.subText else colors.icon
    Row(
        modifier.then(if (enabled) Modifier else Modifier.graphicsLayer { alpha = 0.42f }).padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides if (highlighted) colors.accent else idle, content = icon)
        Text(
            label, color = if (highlighted) colors.text else idle, fontSize = 13.sp,
            fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}
