// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/** Logical sides follow layout direction. */
enum class RevoSwipeSide { Closed, Start, End }

/** Labels are also exposed to assistive technologies. Swiping never executes an action by itself. */
data class RevoSwipeOption(
    val label: String,
    val destructive: Boolean = false,
    val icon: (@Composable () -> Unit)? = null,
    val onClick: () -> Unit,
)

/**
 * Reveal one action per side. Hoist [revealed] to keep only one row open in a list.
 * A tap on the shifted row closes it. Arrow keys reveal either side, Escape closes the row.
 */
@Composable
fun RevoSwipeAction(
    revealed: RevoSwipeSide,
    onRevealChange: (RevoSwipeSide) -> Unit,
    modifier: Modifier = Modifier,
    start: RevoSwipeOption? = null,
    end: RevoSwipeOption? = null,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    RevoSwipeAction(revealed, onRevealChange, listOfNotNull(start), listOfNotNull(end), modifier, enabled, content)
}

/** A compact drawer of actions on either side. Icons inherit the foreground tint of their tile. */
@Composable
fun RevoSwipeAction(
    revealed: RevoSwipeSide,
    onRevealChange: (RevoSwipeSide) -> Unit,
    start: List<RevoSwipeOption>,
    end: List<RevoSwipeOption>,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val direction = if (rtl) -1 else 1
    val colors = RevoTheme.colors
    var width by remember { mutableIntStateOf(0) }
    val tile = with(LocalDensity.current) { 44.dp.toPx() }
    fun extent(options: List<RevoSwipeOption>): Float {
        if (!enabled || options.isEmpty()) return 0f
        val desired = if (options.size == 1 && options.first().icon == null) tile * 1.5f else tile * options.size
        return minOf(desired, width * 0.8f)
    }
    val startWidth = extent(start)
    val endWidth = extent(end)
    val canStart = startWidth > 0f
    val canEnd = endWidth > 0f
    val target = when (revealed) {
        RevoSwipeSide.Start -> startWidth
        RevoSwipeSide.End -> -endWidth
        RevoSwipeSide.Closed -> 0f
    }
    var drag by remember(revealed, startWidth, endWidth, rtl) { mutableStateOf<Float?>(null) }
    val change by rememberUpdatedState(onRevealChange)
    val offset by rememberRevoPosition(
        drag ?: target, drag != null, durationMillis = 240, visibilityThreshold = 0.1f, label = "swipeReveal",
    )
    fun invoke(option: RevoSwipeOption) {
        change(RevoSwipeSide.Closed)
        option.onClick()
    }
    Box(
        modifier.fillMaxWidth().onSizeChanged { width = it.width }.clip(RevoSmoothCornerShape(RevoTheme.corners.sm))
            .semantics {
                if (enabled) customActions = (start + end).map { option ->
                    CustomAccessibilityAction(option.label) { invoke(option); true }
                }
            }
            .onKeyEvent {
                if (!enabled || it.type != KeyEventType.KeyDown) return@onKeyEvent false
                val side = when (it.key) {
                    Key.DirectionLeft -> if (rtl) RevoSwipeSide.Start else RevoSwipeSide.End
                    Key.DirectionRight -> if (rtl) RevoSwipeSide.End else RevoSwipeSide.Start
                    Key.Escape -> RevoSwipeSide.Closed
                    else -> return@onKeyEvent false
                }
                if (side == revealed || side == RevoSwipeSide.Start && !canStart ||
                    side == RevoSwipeSide.End && !canEnd) return@onKeyEvent false
                change(side)
                true
            }
            .focusable(canStart || canEnd)
            .pointerInput(startWidth, endWidth, rtl, revealed) {
                if (!canStart && !canEnd) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { drag = offset },
                    onDragCancel = { drag = null },
                    onDragEnd = {
                        val position = drag ?: target
                        drag = null
                        val next = when {
                            canStart && position >= startWidth * 0.4f -> RevoSwipeSide.Start
                            canEnd && position <= -endWidth * 0.4f -> RevoSwipeSide.End
                            else -> RevoSwipeSide.Closed
                        }
                        if (revealed != next) change(next)
                    },
                ) { _, dx ->
                    drag = ((drag ?: target) + direction * dx)
                        .coerceIn(-endWidth, startWidth)
                }
            },
    ) {
        // Recompose the drawer only when switching sides. Read the moving edge during placement.
        val visible by remember {
            derivedStateOf {
                when {
                    offset > 0f -> RevoSwipeSide.Start
                    offset < 0f -> RevoSwipeSide.End
                    else -> RevoSwipeSide.Closed
                }
            }
        }
        val atStart = visible == RevoSwipeSide.Start
        val options = if (atStart) start else end
        val panelWidth = if (atStart) startWidth else endWidth
        if (visible != RevoSwipeSide.Closed && panelWidth > 0f) {
            Box(Modifier.matchParentSize()) {
                Row(
                    Modifier.align(if (atStart) Alignment.CenterStart else Alignment.CenterEnd)
                        .offset {
                            val x = if (atStart) offset - panelWidth else offset + panelWidth
                            IntOffset(x.roundToInt(), 0)
                        }
                        .width(with(LocalDensity.current) { panelWidth.toDp() }).fillMaxHeight(),
                ) {
                    options.forEachIndexed { index, option ->
                        val neutral = !option.destructive && index == 0 && options.size > 1
                        val tint = if (option.destructive) colors.error else colors.accent
                        val surface = if (neutral) colors.panelHi else tint.copy(alpha = 0.16f)
                        val ink = if (neutral) colors.text else colors.tintedText(surface, tint)
                        Column(
                            Modifier.weight(1f).fillMaxHeight().background(surface).revoHover(color = ink)
                                .clickable(enabled = visible == revealed && drag == null) { invoke(option) },
                            verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            if (option.icon != null) {
                                CompositionLocalProvider(LocalContentColor provides ink) {
                                    Box(Modifier.size(17.dp), propagateMinConstraints = true) { option.icon() }
                                }
                            }
                            Text(
                                option.label, color = ink, fontSize = if (option.icon == null) 12.sp else 10.sp,
                                fontWeight = FontWeight.Medium,
                                lineHeight = if (option.icon == null) 16.sp else 12.sp,
                                textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
        Box(
            Modifier.offset { IntOffset(offset.roundToInt(), 0) }.fillMaxWidth().heightIn(min = 48.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            content()
            if (target != 0f) {
                Box(Modifier.matchParentSize().clickable { change(RevoSwipeSide.Closed) })
            }
        }
    }
}
