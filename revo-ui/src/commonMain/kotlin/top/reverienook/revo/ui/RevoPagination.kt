// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt

internal fun pageWindow(page: Int, count: Int, slots: Int): IntRange {
    if (count <= 0 || slots <= 0) return IntRange.EMPTY
    val length = minOf(slots, count)
    val start = (page.coerceIn(0, count - 1) - length / 2).coerceIn(0, count - length)
    return start until start + length
}

/** Zero-based page indices. The visible numbers are one-based and adapt to width and font size. */
@Composable
fun RevoPagination(
    page: Int,
    pageCount: Int,
    onPageChange: (Int) -> Unit,
    previousDescription: String,
    nextDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    if (pageCount <= 0) return
    val current = page.coerceIn(0, pageCount - 1)
    val style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum")
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val cell = remember(pageCount, measurer, density) {
        val digits = "8".repeat(pageCount.toString().length)
        val width = measurer.measure(digits, style).size.width
        maxOf(44.dp, with(density) { width.toDp() } + 16.dp)
    }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val slots = when {
            maxWidth >= cell * 5 + 88.dp -> 5
            maxWidth >= cell * 3 + 88.dp -> 3
            else -> 1
        }
        val pages = pageWindow(current, pageCount, slots)
        @Composable
        fun Arrow(next: Boolean) {
            val target = if (next) current + 1 else current - 1
            RevoIconButton(
                if (next) nextDescription else previousDescription,
                { onPageChange(target) },
                enabled = enabled && target in 0 until pageCount,
            ) { tint, size ->
                RevoChevronIcon(false, Modifier.rotate(if (next != rtl) -90f else 90f), tint, size)
            }
        }

        Row(
            Modifier.width(cell * pages.count() + 88.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Arrow(false)
            val colors = RevoTheme.colors
            val count = pages.count()
            val trail = key(count) { rememberRevoTrail((current - pages.first).toFloat(), 195, 305) }
            Box(Modifier.weight(1f).graphicsLayer { alpha = if (enabled) 1f else 0.42f }) {
                PagePill(count, trail, rtl)
                Row(Modifier.fillMaxWidth().selectableGroup()) {
                    pages.forEach { index ->
                        val selected = index == current
                        val slot = index - pages.first
                        val source = remember { MutableInteractionSource() }
                        Box(
                            Modifier.weight(1f).heightIn(min = 44.dp)
                                .pressScale(source, 0.90f).followTouch(2.dp, enabled)
                                .revoHover(enabled, shape = CircleShape)
                                .selectable(selected, source, indication = null, enabled = enabled, role = Role.Tab) {
                                    if (!selected) onPageChange(index)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            RevoSwap(index, Modifier.controlPadding(vertical = 8.dp), edge = RevoEdge.End) { number ->
                                BasicText(
                                    (number + 1).toString(), style = style, maxLines = 1,
                                    color = {
                                        val distance = abs(trail.center - slot)
                                        lerp(colors.text, colors.onAccent, ((0.75f - distance) * 2f).revoFraction())
                                    },
                                )
                            }
                        }
                    }
                }
            }
            Arrow(true)
        }
    }
}

// Size the pill from the measured row, including larger font scales. The row owns every
// hit target. Moving the decorative layer never moves the numbers or the click bounds.
@Composable
private fun BoxScope.PagePill(count: Int, trail: RevoTrail, rtl: Boolean) {
    Spacer(
        Modifier.matchParentSize().layout { child, constraints ->
            val width = constraints.maxWidth
            val height = constraints.maxHeight
            val cell = width.toFloat() / count
            val pill = child.measure(Constraints.fixed(cell.roundToInt(), height))
            layout(width, height) {
                pill.placeWithLayer(0, 0) {
                    val center = (trail.center + 0.5f) * cell
                    translationX = (if (rtl) width - center else center) - pill.width / 2f
                    val stretch = (abs(trail.head - trail.tail) * 0.55f).coerceAtMost(0.46f)
                    scaleX = 1f + stretch
                    scaleY = 1f - stretch * 0.14f
                }
            }
        }.padding(3.dp).background(RevoTheme.colors.accent, CircleShape).glassBorder(CircleShape, intensity = 0.6f),
    )
}
