// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Navigate with the same motion policy as the carousel. Empty pagers ignore navigation. */
suspend fun PagerState.revoScrollToPage(page: Int, motion: RevoMotion) {
    if (pageCount <= 0) return
    val target = page.coerceIn(0, pageCount - 1)
    if (motion == RevoMotion.Off) scrollToPage(target)
    else animateScrollToPage(target, animationSpec = motion.spatial(300))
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
    val navigate = rememberPagerNavigation(state)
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
            navigate(next)
            true
        }.focusable(interactive).pagerDrag(state, interactive, navigate),
        key = key, pageSpacing = 12.dp, userScrollEnabled = interactive,
    ) { page ->
        Box(
            Modifier.fillMaxWidth().graphicsLayer {
                val distance = if (motion == RevoMotion.Off) 0f else 1f - state.revoPageWeight(page)
                scaleX = 1f - 0.045f * distance
                scaleY = scaleX
                alpha = 1f - 0.25f * distance
            },
        ) { content(page) }
    }
}

/** A passive position indicator. The visible window follows the pager, even for large datasets. */
@Composable
fun RevoPageIndicator(state: PagerState, modifier: Modifier = Modifier) {
    val count = state.pageCount
    if (count < 2) return
    val visible = minOf(7, count)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val colors = RevoTheme.colors
    val stretch = RevoTheme.motion != RevoMotion.Off
    Canvas(modifier.size((visible * 16 + 12).dp, 16.dp)) {
        val spacing = size.width / (visible + 0.75f)
        val radius = minOf(spacing * 0.2f, size.height / 2f)
        if (radius <= 0f) return@Canvas
        val page = state.pagePosition(count)
        val start = (page - (visible - 1) / 2f).coerceIn(0f, (count - visible).toFloat())
        fun centerX(i: Float): Float {
            val x = (i - (visible - 1) / 2f) * spacing
            return if (rtl) center.x - x else center.x + x
        }
        // When the marker is pinned in the middle, move the real page dots underneath it.
        val fraction = start % 1f
        val ink = colors.subText.copy(alpha = 0.32f)
        for (i in 0..visible) {
            val slot = i - fraction
            val weight = minOf(1f, slot + 1f, visible - slot)
            if (weight > 0f) drawCircle(ink, radius * weight, Offset(centerX(slot), center.y))
        }
        val half = spacing * (0.62f + if (stretch) pageStretch(page) * 0.24f else 0f)
        drawRoundRect(
            colors.accent, Offset(centerX(page - start) - half, center.y - radius),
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
    Tabs(labels, selectedIndex.coerceIn(labels.indices), onSelect, modifier, pager = null)
}

/**
 * Bind tabs to the same [state] as [RevoCarousel]. Tap to navigate or scrub horizontally
 * across the strip. Supply one label per page in page order. A transient count mismatch
 * shows only the common range while a changing dataset is being laid out.
 */
@Composable
fun RevoTabRow(
    labels: List<String>,
    state: PagerState,
    modifier: Modifier = Modifier,
) {
    val count = minOf(labels.size, state.pageCount)
    if (count <= 0) return
    val navigate = rememberPagerNavigation(state)
    val visible = if (count == labels.size) labels else labels.take(count)
    Tabs(
        visible, state.currentPage.coerceIn(visible.indices), navigate,
        modifier.pagerDrag(state, count > 1, navigate, tabs = count), state,
    )
}

@Composable
private fun Tabs(
    labels: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier,
    pager: PagerState?,
) {
    val colors = RevoTheme.colors
    val motion = RevoTheme.motion
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Row(Modifier.fillMaxWidth().selectableGroup()) {
            labels.forEachIndexed { index, label ->
                val source = remember { MutableInteractionSource() }
                val focused by source.collectIsFocusedAsState()
                val current = index == selected
                Box(
                    Modifier.weight(1f).heightIn(min = 48.dp).pressScale(source, 0.93f)
                        .clip(RevoSmoothCornerShape(RevoTheme.corners.md))
                        .background(colors.accent.copy(alpha = if (focused) 0.09f else 0f))
                        .tabHover()
                        .liquidHighlight(source)
                        .selectable(current, source, indication = null, role = Role.Tab) { onSelect(index) }
                        .controlPadding(horizontal = 6.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (pager == null) {
                        val tint by revoColor(
                            if (current) colors.accent else colors.subText, motion.colorSpec(), label = "tabInk",
                        )
                        Text(
                            label, Modifier.revoBounce(current, 0.045f), color = tint, fontSize = 14.sp,
                            fontWeight = if (current) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    } else {
                        // A font weight switch at half a page would change glyph widths mid-drag.
                        BasicText(
                            label, Modifier.graphicsLayer {
                                scaleX = if (motion == RevoMotion.Off) 1f else 1f + 0.035f * pager.revoPageWeight(index)
                                scaleY = scaleX
                            },
                            style = LocalTextStyle.current.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium),
                            color = { lerp(colors.subText, colors.accent, pager.revoPageWeight(index)) },
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        key(labels.size, motion == RevoMotion.Off) {
            TabUnderline(labels.size, selected, pager)
        }
    }
}

@Composable
private fun BoxScope.TabUnderline(count: Int, selected: Int, pager: PagerState?) {
    val color = RevoTheme.colors.accent
    val stretch = RevoTheme.motion != RevoMotion.Off
    val trail = if (pager == null) rememberRevoTrail(selected.toFloat()) else null
    Canvas(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(3.dp)) {
        val width = size.width / count
        val page = pager?.pagePosition(count) ?: 0f
        val extra = if (stretch) minOf(26.dp.toPx(), width * 0.22f) * pageStretch(page) else 0f
        val half = minOf(18.dp.toPx(), width * 0.3f) + extra
        fun centerOf(index: Float) = ((index + 0.5f) * width).coerceIn(half, size.width - half)
        val a = centerOf(trail?.head ?: page)
        val b = centerOf(trail?.tail ?: page)
        val start = minOf(a, b) - half
        val end = maxOf(a, b) + half
        val left = if (layoutDirection == LayoutDirection.Rtl) size.width - end else start
        drawRoundRect(color, Offset(left, 0f), Size(end - start, size.height), CornerRadius(center.y))
    }
}
