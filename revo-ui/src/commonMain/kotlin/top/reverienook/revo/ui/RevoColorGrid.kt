// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** Null and unspecified colors are empty slots. A transparent color is still a selectable swatch. */
@Composable
fun RevoColorGrid(
    colors: List<Color?>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    columns: Int = 8,
    onLongPress: ((Int) -> Unit)? = null,
    onEmptyClick: ((Int) -> Unit)? = null,
    description: (Int) -> String = { (it + 1).toString() },
    enabled: Boolean = true,
) {
    val count = columns.coerceIn(1, 32)
    val shape = RevoTheme.corners.smoothShape(3.dp)
    val inner = RevoTheme.corners.smoothShape(2.dp)
    val frame = RevoTheme.corners.smoothShape(6.dp)
    val theme = RevoTheme.colors
    // Keep the touch expansion inside a row. Otherwise a tap on a blank slot can select the row above.
    val config = LocalViewConfiguration.current
    val gridConfig = remember(config) {
        object : ViewConfiguration by config {
            override val minimumTouchTargetSize = DpSize(19.dp, 19.dp)
        }
    }
    CompositionLocalProvider(LocalViewConfiguration provides gridConfig) {
        // Keep two rows even for a short palette. Padding cells never emit out-of-range indices.
        val empty = theme.panel.copy(alpha = 0.6f)
        Box(modifier.fillMaxWidth().background(theme.panelHi, frame).padding(4.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                for (first in 0 until maxOf(2 * count, colors.size) step count) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        repeat(count) { column ->
                            val index = first + column
                            if (index >= colors.size) {
                                Spacer(Modifier.weight(1f).height(16.dp).background(empty, shape))
                                return@repeat
                            }
                            val color = colors[index]?.takeIf { it.isSpecified }
                            val checked = color != null && selectedIndex == index
                            val active = enabled && (color != null || onEmptyClick != null)
                            val source = remember { MutableInteractionSource() }
                            val hovered by source.collectIsHoveredAsState()
                            // Indicate hover at the edge so a sampled color stays true under the pointer.
                            val outline = when {
                                checked -> Modifier
                                active && hovered -> Modifier.border(1.dp, theme.icon, shape)
                                color != null -> Modifier.border(0.5.dp, theme.hairline, shape)
                                else -> Modifier
                            }
                            Box(
                                Modifier.weight(1f).height(16.dp).clip(shape)
                                    .then(if (color != null && color.alpha < 1f) Modifier.alphaGrid() else Modifier)
                                    .background(color ?: empty)
                                    .then(outline)
                                    .then(if (active) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier)
                                    .semantics {
                                        contentDescription = description(index)
                                        if (color != null) selected = checked
                                    }
                                    .combinedClickable(
                                        interactionSource = source, indication = null,
                                        enabled = active, role = if (color == null) Role.Button else Role.RadioButton,
                                        onLongClick = if (color == null) null else onLongPress?.let { { it(index) } },
                                        onClick = {
                                            if (color == null) onEmptyClick?.invoke(index) else onSelect(index)
                                        },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (!checked && hovered && active && color != null) {
                                    val rim = foreground(color.compositeOver(theme.panel))
                                    Spacer(
                                        Modifier.matchParentSize().padding(1.dp)
                                            .border(0.75.dp, rim.copy(alpha = 0.60f), inner),
                                    )
                                } else if (color == null && onEmptyClick != null) {
                                    Canvas(Modifier.size(8.dp)) {
                                        val stroke = 1.dp.toPx()
                                        val ink = if (active && hovered) theme.accent else theme.icon
                                        drawLine(ink, Offset(0f, center.y), Offset(size.width, center.y), stroke)
                                        drawLine(ink, Offset(center.x, 0f), Offset(center.x, size.height), stroke)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            // One decorative outline moves between slots. Cells retain their own input
            // and exact swatch colors, including transparent and unassigned slots.
            if (colors.getOrNull(selectedIndex)?.isSpecified == true) {
                Spacer(
                    Modifier.matchParentSize().swatchSlot(selectedIndex, count)
                        .revoPlacement(enabled, durationMillis = 225)
                        .border(1.5.dp, theme.accent, shape).padding(1.5.dp)
                        .border(0.75.dp, foreground(theme.accent).copy(alpha = 0.85f), inner),
                )
            }
        }
    }
}

// Match Row's equal weights, including the single-pixel remainder given to the first cells.
private fun Modifier.swatchSlot(index: Int, columns: Int) = layout { child, constraints ->
    val gap = 3.dp.roundToPx()
    val available = (constraints.maxWidth - gap * (columns - 1)).coerceAtLeast(0)
    val cell = (available.toFloat() / columns).roundToInt()
    val remainder = available - cell * columns
    fun widthBefore(column: Int) = column * cell + remainder.coerceIn(-column, column)
    val column = index % columns
    val x = widthBefore(column) + column * gap
    val y = (index / columns) * (16.dp.roundToPx() + gap)
    val width = widthBefore(column + 1) - widthBefore(column)
    val height = (constraints.maxHeight - y).coerceIn(0, 16.dp.roundToPx())
    val outline = child.measure(Constraints.fixed(width, height))
    layout(constraints.maxWidth, constraints.maxHeight) { outline.placeRelative(x, y) }
}

@Composable
internal fun Modifier.alphaGrid(): Modifier {
    val base = RevoTheme.colors.panel
    val ink = RevoTheme.colors.text.copy(alpha = 0.18f)
    return drawWithCache {
        val cell = 4.dp.roundToPx().coerceAtLeast(1)
        val tile = Size(cell.toFloat(), cell.toFloat())
        onDrawBehind {
            drawRect(base)
            for (y in 0 until size.height.toInt() step cell) {
                for (x in (y / cell % 2 * cell) until size.width.toInt() step 2 * cell) {
                    drawRect(ink, Offset(x.toFloat(), y.toFloat()), tile)
                }
            }
        }
    }
}
