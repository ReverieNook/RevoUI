// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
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

        Row(verticalAlignment = Alignment.CenterVertically) {
            repeat(direct) { index ->
                val source = remember { MutableInteractionSource() }
                Box(
                    Modifier.sizeIn(minWidth = 44.dp, minHeight = 44.dp)
                        .pressScale(source, 0.94f).followTouch(2.dp)
                        .clip(RoundedCornerShape(RevoTheme.corners.sm))
                        .revoHover()
                        .liquidHighlight(source, colors.accent, radius = 24.dp)
                        .clickable(source, indication = null, role = Role.Button) { onNavigate(index) }
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(items[index], color = colors.accent, style = style, maxLines = 1)
                }
                Separator()
            }
            if (collapse) {
                var open by remember(items, direct) { mutableStateOf(false) }
                Box {
                    RevoIconButton(overflowDescription, { open = true }, tint = colors.accent) { tint, _ ->
                        Canvas(Modifier.size(18.dp)) {
                            for (i in -1..1) {
                                drawCircle(tint, 1.65.dp.toPx(), center + Offset(6.dp.toPx() * i, 0f))
                            }
                        }
                    }
                    RevoDropdownMenu(open, { open = false }) {
                        for (index in direct until items.lastIndex) {
                            RevoDropdownMenuItem(items[index], {
                                open = false
                                onNavigate(index)
                            })
                        }
                    }
                }
                Separator()
            }
            Box(Modifier.heightIn(min = 44.dp).padding(horizontal = 8.dp), contentAlignment = Alignment.CenterStart) {
                Text(items.last(), color = colors.text, style = style, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
