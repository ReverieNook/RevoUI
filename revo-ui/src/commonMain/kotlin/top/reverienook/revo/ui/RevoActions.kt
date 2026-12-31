// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from ReveriePaint ui/components/ReComponents.kt
package top.reverienook.revo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/** Icon action with an accessible [description]. The slot receives the resolved tint and icon size. */
@Composable
fun RevoIconButton(
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean? = null,
    emphasizeColorIconOnSelect: Boolean = false,
    size: Dp = 44.dp,
    tint: Color? = null,
    iconSize: Dp = 20.dp,
    enabled: Boolean = true,
    content: @Composable (tintColor: Color, iconSize: Dp) -> Unit,
) {
    val colors = RevoTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val baseTint = tint ?: if (selected == true) colors.accent else colors.icon
    val tintColor by revoColor(
        baseTint,
        RevoTheme.motion.effects(),
        label = "iconTintCustom",
    )
    val targetScale = if (emphasizeColorIconOnSelect) {
        if (selected == true) 1.12f else 0.94f
    } else {
        1f
    }
    val iconScale by revoFloat(
        targetValue = targetScale,
        animationSpec = RevoTheme.motion.spatial(260, bounce = 0.25f),
        label = "icon_select_scale",
    )
    val targetAlpha = when {
        !enabled -> 0.32f
        emphasizeColorIconOnSelect && selected != true -> 0.62f
        else -> 1f
    }
    val iconAlpha by revoFloat(
        targetValue = targetAlpha,
        animationSpec = RevoTheme.motion.exitTween(160),
        label = "icon_select_alpha",
    )
    val shape = RevoTheme.corners.smoothShape(10.dp)

    Box(
        modifier = modifier
            .semantics {
                contentDescription = description
                if (selected != null) this.selected = selected
            }
            .defaultMinSize(minWidth = size, minHeight = size)
            .pressScale(interaction, pressedScale = 0.90f)
            .followTouch(2.dp, enabled)
            .clip(shape)
            .revoHover(enabled)
            .liquidHighlight(
                interaction,
                color = if (selected == true) colors.accent else Color.Unspecified,
                radius = 18.dp,
                maxAlpha = if (selected == true) 0.18f else 0.13f,
                drawBehindContent = true,
            )
            .clickable(interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier.graphicsLayer {
                scaleX = iconScale
                scaleY = iconScale
                alpha = iconAlpha
            },
            contentAlignment = Alignment.Center,
        ) {
            content(tintColor, iconSize)
        }
    }
}

/** Floating action with a caller-supplied [description] for screen readers. */
@Composable
fun RevoFab(
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    content: @Composable () -> Unit,
) {
    val colors = RevoTheme.colors
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier =
            modifier
                .semantics { contentDescription = description }
                .followTouch(3.dp)
                .pressGrow(interaction, growFraction = 0.06f)
                .size(size)
                .shadow(12.dp, CircleShape, spotColor = Color.Black.copy(alpha = 0.35f))
                .clip(CircleShape)
                .liquidHighlight(interaction, Color.White, radius = size * 0.7f)
                .background(colors.accent)
                .revoHover(color = Color.White)
                .glassBorder(CircleShape)
                .clickable(interaction, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides colors.onAccent, content = content)
    }
}

/** Compact text action. Update [selected] in the caller if the chip represents a choice. */
@Composable
fun RevoChip(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
) {
    val source = remember { MutableInteractionSource() }
    ChipContent(text, modifier, selected, enabled, source, filter = false) {
        selectable(selected, source, indication = null, enabled = enabled, onClick = onClick)
    }
}

/**
 * Single-choice chips that keep their natural widths and wrap to the next line.
 * Use -1 for a custom value outside the presets.
 */
@Composable
fun RevoChoiceGroup(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    if (labels.isEmpty()) return
    val colors = RevoTheme.colors
    val fill = lerp(colors.panelHi, colors.accent, 0.22f)
    RevoSelectionTrack(
        selectedKey = selectedIndex.takeIf { it in labels.indices },
        modifier = modifier.selectableGroup(),
        color = if (enabled) fill else fill.copy(alpha = 0.4f),
        itemColor = if (enabled) colors.panelHi else colors.panelHi.copy(alpha = 0.4f),
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            labels.forEachIndexed { index, text ->
                val source = remember { MutableInteractionSource() }
                val selected = index == selectedIndex
                Box(Modifier.selectionTarget(index)) {
                    ChipContent(text, Modifier, selected, enabled, source, filter = false, sharedFill = true) {
                        selectable(selected, source, indication = null, enabled = enabled, role = Role.RadioButton) {
                            onSelect(index)
                        }
                    }
                }
            }
        }
    }
}

/** An independent filter. The check uses the label padding so toggling never shifts adjacent chips. */
@Composable
fun RevoFilterChip(
    text: String,
    selected: Boolean,
    onSelectedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val source = remember { MutableInteractionSource() }
    ChipContent(text, modifier, selected, enabled, source, filter = true) {
        toggleable(selected, source, indication = null, enabled = enabled, role = Role.Checkbox, onSelectedChange)
    }
}

@Composable
private fun ChipContent(
    text: String,
    modifier: Modifier,
    selected: Boolean,
    enabled: Boolean,
    source: MutableInteractionSource,
    filter: Boolean,
    sharedFill: Boolean = false,
    action: Modifier.() -> Modifier,
) {
    val colors = RevoTheme.colors
    val shape = if (filter) CircleShape else RevoSmoothCornerShape(RevoTheme.corners.md)
    val motion = RevoTheme.motion
    val activeFill = lerp(colors.panelHi, colors.accent, 0.22f)
    val fill = if (sharedFill) Color.Transparent else revoColor(
        if (selected) activeFill else colors.panelHi,
        motion.colorSpec(), label = "chipFill",
    ).value
    val ink by revoColor(
        if (selected) colors.tintedText(activeFill) else colors.text,
        motion.colorSpec(), label = "chipText",
    )
    Box(
        modifier.graphicsLayer { alpha = if (enabled) 1f else 0.4f }
            .pressScale(source, pressedScale = 0.93f)
            .followTouch(3.dp, enabled)
            .clip(shape)
            .liquidHighlight(source, if (selected) colors.accent else Color.Unspecified, radius = 26.dp)
            .background(fill)
            .revoHover(enabled, color = if (selected && !RevoTheme.current.dark) Color.White else Color.Unspecified)
            .glassBorder(shape, intensity = if (sharedFill) 0f else 0.58f)
            .liquidSheen(selected)
            .action()
            .controlPadding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        val check = revoFloat(if (filter && selected) 1f else 0f, motion.springSnap, label = "chipCheck")
        if (filter) {
            MenuMark(
                isCheck = true,
                tint = ink,
                modifier = Modifier.align(Alignment.CenterStart).padding(start = 8.dp).size(16.dp)
                    .graphicsLayer {
                        scaleX = check.value
                        scaleY = check.value
                        alpha = check.value.coerceIn(0f, 1f)
                    },
            )
        }
        Text(
            text,
            modifier = if (filter) {
                Modifier.padding(horizontal = 20.dp).offset { IntOffset((7.dp.toPx() * check.value).roundToInt(), 0) }
            } else Modifier.padding(horizontal = 14.dp),
            color = ink,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Color swatch with a selection mark. Use [description] to name the color for accessibility. */
@Composable
fun RevoColorDot(
    color: Color,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    size: Dp = 40.dp,
) {
    val colors = RevoTheme.colors
    val dotInteraction = remember { MutableInteractionSource() }
    val selectedScale by revoFloat(if (selected) 1.06f else 1f, RevoTheme.motion.springSnap, label = "dotSel")
    val innerShape = RevoTheme.corners.smoothShape((size - 6.dp).coerceAtLeast(0.dp) / 4)
    val ring by revoColor(
        colors.accentHi.copy(alpha = if (selected) 1f else 0f), RevoTheme.motion.colorSpec(), label = "dotRing",
    )
    Box(
        modifier =
            modifier
                .semantics { contentDescription = description }
                .size(size)
                .scale(selectedScale)
                .followTouch(2.dp)
                .pressScale(dotInteraction, pressedScale = 0.88f)
                .clip(RevoTheme.corners.smoothShape(size / 4))
                .liquidHighlight(dotInteraction, Color.White, radius = size * 0.7f)
                .background(ring)
                .revoHover()
                .selectable(selected, dotInteraction, indication = null, role = Role.RadioButton, onClick = onClick)
                .padding(3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.fillMaxSize().clip(innerShape).background(color).glassBorder(innerShape),
        )
    }
}

/** A single menu action. Close the containing menu in [onClick] when appropriate. */
@Composable
fun RevoMenuItem(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconColor: Color = RevoTheme.colors.icon,
    textColor: Color = RevoTheme.colors.text,
    icon: @Composable () -> Unit,
) {
    val colors = RevoTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val isPressed by interaction.collectIsPressedAsState()
    val cardBg by revoColor(
        targetValue = when {
            RevoTheme.current.dark -> colors.panelHi.copy(alpha = if (isPressed) 0.95f else 0.6f)
            isPressed -> lerp(colors.panelHi, colors.accent, 0.08f)
            else -> colors.panelHi
        },
        animationSpec = RevoTheme.motion.colorSpec(),
        label = "reMenuItemBg",
    )
    val animatedIconTint by revoColor(
        targetValue = if (isPressed) colors.accent else iconColor,
        animationSpec = RevoTheme.motion.colorSpec(),
        label = "reMenuItemIcon",
    )
    val animatedTextColor by revoColor(
        targetValue = if (isPressed) colors.accent else textColor,
        animationSpec = RevoTheme.motion.colorSpec(),
        label = "reMenuItemText",
    )

    Layout(
        modifier = modifier
            .pressScale(interaction, pressedScale = 0.93f)
            .followTouch(3.dp)
            .clip(RevoSmoothCornerShape(RevoTheme.corners.lg))
            .liquidHighlight(interaction, Color.Unspecified, radius = 30.dp)
            .background(cardBg)
            .revoHover()
            .clickable(interaction, indication = null, role = Role.Button, onClick = onClick)
            .controlPadding(horizontal = 4.dp, vertical = 10.dp),
        content = {
            Box { CompositionLocalProvider(LocalContentColor provides animatedIconTint, content = icon) }
            Text(
                label,
                color = animatedTextColor,
                fontSize = 12.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
    ) { (iconSlot, labelSlot), constraints ->
        val space = constraints.copy(minWidth = 0, minHeight = 0)
        val glyph = iconSlot.measure(space)
        val stackGap = 2.dp.roundToPx()
        val stackHeight = glyph.height + stackGap + labelSlot.minIntrinsicHeight(space.maxWidth)
        // Leave at least 4 dp above and below the stack before switching to a row.
        val inline = stackHeight + 8.dp.roundToPx() > space.maxHeight
        val gap = if (inline) 4.dp.roundToPx() else stackGap
        val title = labelSlot.measure(if (inline) space.offset(horizontal = -glyph.width - gap) else space)
        val w = if (inline) glyph.width + gap + title.width else maxOf(glyph.width, title.width)
        val h = if (inline) maxOf(glyph.height, title.height) else glyph.height + gap + title.height
        val width = constraints.constrainWidth(w)
        val height = constraints.constrainHeight(h)
        layout(width, height) {
            val x = (width - w) / 2
            val y = (height - h) / 2
            glyph.placeRelative(
                if (inline) x else (width - glyph.width) / 2,
                if (inline) (height - glyph.height) / 2 else y,
            )
            title.placeRelative(
                if (inline) x + glyph.width + gap else (width - title.width) / 2,
                if (inline) (height - title.height) / 2 else y + glyph.height + gap,
            )
        }
    }
}
