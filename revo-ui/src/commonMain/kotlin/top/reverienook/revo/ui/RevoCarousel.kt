// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.stopScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlin.math.abs

/** Navigate with the same motion policy as the carousel. Empty pagers ignore navigation. */
suspend fun PagerState.revoScrollToPage(page: Int, motion: RevoMotion) {
    if (pageCount <= 0) return
    val target = page.coerceIn(0, pageCount - 1)
    if (motion == RevoMotion.Off) scrollToPage(target)
    else animateScrollToPage(target, animationSpec = motion.springSpec(0.92f, 440f))
}

/** Supply stable [key] values when pages can be removed or reordered. */
@Composable
fun RevoCarousel(
    state: PagerState,
    modifier: Modifier = Modifier,
    key: ((Int) -> Any)? = null,
    userScrollEnabled: Boolean = true,
    content: @Composable BoxScope.(page: Int) -> Unit,
) {
    if (state.pageCount == 0) return
    val motion = RevoTheme.motion
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1 else 1
    val scope = rememberCoroutineScope()
    val interactive = userScrollEnabled && state.pageCount > 1
    HorizontalPager(
        state = state,
        modifier = modifier.fillMaxWidth().onKeyEvent { event ->
            if (!interactive || event.type != KeyEventType.KeyDown) return@onKeyEvent false
            val next = when (event.key) {
                Key.DirectionLeft -> state.targetPage - direction
                Key.DirectionRight -> state.targetPage + direction
                Key.MoveHome -> 0
                Key.MoveEnd -> state.pageCount - 1
                else -> return@onKeyEvent false
            }
            scope.launch { state.revoScrollToPage(next, motion) }
            true
        }.focusable(interactive).carouselMouseDrag(state, interactive, direction),
        key = key, pageSpacing = 12.dp, userScrollEnabled = interactive,
    ) { page ->
        Box(
            Modifier.fillMaxWidth().graphicsLayer {
                val distance = if (motion == RevoMotion.Off) 0f else {
                    abs((state.currentPage - page) + state.currentPageOffsetFraction).coerceAtMost(1f)
                }
                scaleX = 1f - 0.045f * distance
                scaleY = scaleX
                alpha = 1f - 0.25f * distance
            },
        ) { content(page) }
    }
}

// HorizontalPager handles touch and trackpads. A desktop mouse needs explicit primary-button drag.
@Composable
private fun Modifier.carouselMouseDrag(state: PagerState, enabled: Boolean, direction: Int): Modifier {
    val focused = LocalWindowInfo.current.isWindowFocused
    val scope = rememberCoroutineScope()
    val motion by rememberUpdatedState(RevoTheme.motion)
    return pointerInput(state, enabled, direction, focused) {
        if (!focused || !enabled) return@pointerInput
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (down.type != PointerType.Mouse || !currentEvent.buttons.isPrimaryPressed) return@awaitEachGesture
            val initial = state.currentPage
            var dragging = false
            var released = false
            try {
                while (true) {
                    val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                    if (change.isConsumed) break
                    if (!change.pressed) {
                        if (dragging) change.consume()
                        released = true
                        break
                    }
                    val delta = change.position - down.position
                    if (!dragging) {
                        if (abs(delta.y) > viewConfiguration.touchSlop && abs(delta.y) > abs(delta.x)) break
                        if (abs(delta.x) <= viewConfiguration.touchSlop) continue
                        dragging = true
                        scope.launch(start = CoroutineStart.UNDISPATCHED) { state.stopScroll(MutatePriority.UserInput) }
                    }
                    change.consume()
                    state.dispatchRawDelta((change.previousPosition.x - change.position.x) * direction)
                }
            } finally {
                if (dragging) {
                    val target = if (released) {
                        carouselTarget(initial, state.currentPage, state.currentPageOffsetFraction)
                    } else initial
                    scope.launch { state.revoScrollToPage(target, motion) }
                }
            }
        }
    }
}

internal fun carouselTarget(initial: Int, current: Int, offset: Float): Int = when {
    initial != current -> current
    offset >= 0.25f -> current + 1
    offset <= -0.25f -> current - 1
    else -> current
}

/** A passive position indicator. The visible window follows the pager, even for large datasets. */
@Composable
fun RevoPageIndicator(state: PagerState, modifier: Modifier = Modifier) {
    val count = state.pageCount
    if (count < 2) return
    val visible = minOf(7, count)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val colors = RevoTheme.colors
    Canvas(modifier.size((visible * 16 + 12).dp, 16.dp)) {
        val spacing = size.width / (visible + 0.75f)
        val radius = minOf(spacing * 0.2f, size.height / 2f)
        if (radius <= 0f) return@Canvas
        val page = (state.currentPage + state.currentPageOffsetFraction).coerceIn(0f, count - 1f)
        val start = (page - (visible - 1) / 2f).coerceIn(0f, (count - visible).toFloat())
        val index = if (rtl) visible - 1f - (page - start) else page - start
        fun centerX(i: Float) = center.x + (i - (visible - 1) / 2f) * spacing
        repeat(visible) { i ->
            drawCircle(colors.subText.copy(alpha = 0.32f), radius, Offset(centerX(i.toFloat()), center.y))
        }
        val half = spacing * 0.62f
        drawRoundRect(
            colors.accent, Offset(centerX(index) - half, center.y - radius),
            Size(half * 2f, radius * 2f), CornerRadius(radius),
        )
    }
}

/** Equal-width tabs whose underline stretches with the distance between selections. */
@Composable
fun RevoTabRow(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (labels.isEmpty()) return
    val selected = selectedIndex.coerceIn(labels.indices)
    val colors = RevoTheme.colors
    val motion = RevoTheme.motion
    Box(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().selectableGroup()) {
            labels.forEachIndexed { index, label ->
                val source = remember { MutableInteractionSource() }
                val focused by source.collectIsFocusedAsState()
                val current = index == selected
                val tint by animateColorAsState(
                    if (current) colors.accent else colors.subText, motion.colorSpec(), label = "tabInk",
                )
                Box(
                    Modifier.weight(1f).heightIn(min = 48.dp).pressScale(source, 0.93f)
                        .clip(RoundedCornerShape(RevoTheme.corners.md))
                        .background(colors.accent.copy(alpha = if (focused) 0.09f else 0f))
                        .tabHover()
                        .liquidHighlight(source)
                        .selectable(current, source, indication = null, role = Role.Tab) { onSelect(index) }
                        .padding(horizontal = 6.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label, Modifier.revoBounce(current, 0.045f), color = tint, fontSize = 14.sp,
                        fontWeight = if (current) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        key(labels.size, motion == RevoMotion.Off) {
            TabUnderline(labels.size, selected)
        }
    }
}

@Composable
private fun BoxScope.TabUnderline(count: Int, selected: Int) {
    val motion = RevoTheme.motion
    val color = RevoTheme.colors.accent
    val target = selected.toFloat()
    // 两端追同一个目标，弹簧响应差决定伸长量，连续切换时沿用各自的位置和速度
    val head by animateFloatAsState(
        target, motion.springSpec(0.86f, 860f), visibilityThreshold = 0.0005f, label = "tabHead",
    )
    val tail by animateFloatAsState(
        target, motion.springSpec(0.91f, 265f), visibilityThreshold = 0.0005f, label = "tabTail",
    )
    Canvas(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(3.dp)) {
        val width = size.width / count
        val half = minOf(18.dp.toPx(), width * 0.3f)
        fun centerOf(index: Float) = ((index + 0.5f) * width).coerceIn(half, size.width - half)
        val a = centerOf(if (motion == RevoMotion.Off) target else head)
        val b = centerOf(if (motion == RevoMotion.Off) target else tail)
        val start = minOf(a, b) - half
        val end = maxOf(a, b) + half
        val left = if (layoutDirection == LayoutDirection.Rtl) size.width - end else start
        drawRoundRect(color, Offset(left, 0f), Size(end - start, size.height), CornerRadius(center.y))
    }
}
