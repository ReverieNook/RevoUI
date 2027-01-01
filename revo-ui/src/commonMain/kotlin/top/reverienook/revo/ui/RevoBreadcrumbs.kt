// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The last label is the current location. Hidden ancestors remain reachable via the overflow menu. */
@Composable
fun RevoBreadcrumbs(
    items: List<String>,
    onNavigate: (Int) -> Unit,
    overflowDescription: String,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return
    val colors = RevoTheme.colors
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val measurer = rememberTextMeasurer()
    val style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium)
    val density = LocalDensity.current
    fun width(label: String) = with(density) {
        measurer.measure(label, style, maxLines = 1).size.width.toDp() + 16.dp
    }
    val separator = 14.dp
    val current = width(items.last())
    val fullWidth = if (items.size > 4) null else items.fold(0.dp) { total, label ->
        total + width(label).coerceAtLeast(44.dp) + separator
    } - separator
    BoxWithConstraints(modifier, contentAlignment = Alignment.CenterStart) {
        val collapse = items.size > 1 && (fullWidth == null || fullWidth > maxWidth)
        val keepRoot = collapse && items.size > 2 &&
            width(items.first()).coerceAtLeast(44.dp) + separator * 2 + 44.dp + minOf(current, 90.dp) <= maxWidth
        val direct = if (!collapse) items.lastIndex else if (keepRoot) 1 else 0

        @Composable
        fun Separator() {
            RevoChevronIcon(false, Modifier.rotate(if (rtl) 90f else -90f), colors.subText, separator)
        }

        // Up to four direct levels and a shared slot for deeper leaves. When a parent
        // becomes the leaf, keep its label in place and retire only the suffix.
        @Composable
        fun Level(level: Int) {
            val leaf = level == minOf(items.lastIndex, 4)
            val visible = leaf || level < direct
            CrumbPart(visible) {
                if (level > 0) Separator()
                val label = if (leaf) items.last() else items.getOrNull(level)
                var previous by remember { mutableStateOf(label.orEmpty()) }
                if (visible && label != null) SideEffect { previous = label }
                val clickable = visible && !leaf
                val source = remember { MutableInteractionSource() }
                val tint by revoColor(if (leaf) colors.text else colors.accent, label = "breadcrumbInk")
                val action = if (clickable) {
                    Modifier.widthIn(min = 44.dp)
                        .pressScale(source, 0.94f).followTouch(2.dp)
                        .clip(RevoSmoothCornerShape(RevoTheme.corners.sm))
                        .revoHover()
                        .liquidHighlight(source, colors.accent, radius = 24.dp)
                        .clickable(source, indication = null, role = Role.Button) { onNavigate(level) }
                } else Modifier
                Box(
                    Modifier.heightIn(min = 44.dp).revoResize(Alignment.CenterStart, durationMillis = 240)
                        .then(action).padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    RevoSwap(if (visible) label.orEmpty() else previous, edge = RevoEdge.End, distance = 8.dp) {
                        Text(it, color = tint, style = style, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Level(0)
            CrumbPart(collapse) {
                if (keepRoot) Separator()
                var open by remember(items, direct, collapse) { mutableStateOf(false) }
                Box {
                    RevoIconButton(
                        overflowDescription, { open = true }, tint = colors.accent, enabled = collapse,
                    ) { tint, _ ->
                        Canvas(Modifier.size(18.dp)) {
                            for (i in -1..1) {
                                drawCircle(tint, 1.65.dp.toPx(), center + Offset(6.dp.toPx() * i, 0f))
                            }
                        }
                    }
                    if (collapse) RevoDropdownMenu(open, { open = false }) {
                        for (index in direct until items.lastIndex) {
                            RevoDropdownMenuItem(items[index], {
                                open = false
                                onNavigate(index)
                            })
                        }
                    }
                }
            }
            for (level in 1..4) Level(level)
        }
    }
}

@Composable
private fun CrumbPart(visible: Boolean, content: @Composable RowScope.() -> Unit) {
    val motion = RevoTheme.motion
    if (motion == RevoMotion.Off) {
        if (visible) Row(verticalAlignment = Alignment.CenterVertically, content = content)
        return
    }
    AnimatedVisibility(
        visible,
        enter = expandHorizontally(motion.spatial(265), Alignment.Start) + fadeIn(motion.effects(130)),
        exit = shrinkHorizontally(motion.spatial(235), Alignment.Start) + fadeOut(motion.effects(105)),
        label = "breadcrumb",
    ) {
        Row(
            if (visible) Modifier else Modifier.clearAndSetSemantics {},
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}
