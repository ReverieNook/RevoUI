// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from ReveriePaint ui/home/SettingsWidgets.kt and ui/home/GalleryHeader.kt
package top.reverienook.revo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Use [RevoSettingGroup] for automatic corner placement and spacing between adjacent cards. */
@Composable
fun RevoSettingCard(
    modifier: Modifier = Modifier,
    first: Boolean = true,
    last: Boolean = true,
    highlighted: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    SettingCardSurface(modifier, first, last, highlighted, content)
}

@Composable
internal fun SettingCardSurface(
    modifier: Modifier,
    first: Boolean,
    last: Boolean,
    highlighted: Boolean,
    content: @Composable ColumnScope.() -> Unit,
    index: Int = 0,
    pager: PagerState? = null,
    travel: SettingTravel? = null,
) {
    val colors = RevoTheme.colors
    val shape = RevoTheme.corners.settingShape(first, last)
    val motion = RevoTheme.motion
    val tint = colors.accent.copy(alpha = colors.accent.alpha * 0.18f)
    val border = colors.accent.copy(alpha = 0.72f)
    val highlight = if (pager != null) {
        Modifier.pageHighlight(index, pager, shape, tint, border, motion != RevoMotion.Off)
    } else {
        val accent = revoColor(
            if (highlighted) tint else tint.copy(alpha = 0f),
            motion.colorSpec(), label = "settingHighlight",
        )
        Modifier.drawBehind {
            if (travel != null && travel.position.value != travel.target.toFloat()) {
                val shift = travel.position.value - index
                if (shift > -1f && shift < 1f) drawRect(tint, Offset(0f, shift * size.height), size)
            } else if (accent.value.alpha > 0f) drawRect(accent.value)
        }.revoTraceBorder(highlighted, shape, border, width = 1.dp)
    }
    Surface(modifier.fillMaxWidth(), shape, color = colors.panel, contentColor = colors.text) {
        Column(highlight, content = content)
    }
}

// Draw the fill and its rim together behind each row's content. Surface clips the band
// at the gap. The relative offset preserves progress even between rows of unequal height.
private fun Modifier.pageHighlight(
    index: Int,
    pager: PagerState,
    shape: Shape,
    tint: Color,
    border: Color,
    animate: Boolean,
) = drawWithCache {
    if (size.isEmpty()) return@drawWithCache onDrawBehind {}
    val outline = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawWithCache)) }
    val line = Stroke(width = 2.dp.toPx())
    onDrawBehind {
        if (index !in 0 until pager.pageCount) return@onDrawBehind
        val shift = (pager.currentPage - index) + if (animate) pager.currentPageOffsetFraction else 0f
        if (shift <= -1f || shift >= 1f) return@onDrawBehind
        translate(top = size.height * shift) {
            clipPath(outline) {
                drawRect(tint)
                drawPath(outline, border, style = line)
            }
        }
    }
}

/** Single-choice row. The caller owns selection across the group. */
@Composable
fun RevoRadioRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    summary: String = "",
    enabled: Boolean = true,
) {
    val colors = RevoTheme.colors
    val source = remember { MutableInteractionSource() }
    Row(
        modifier.fillMaxWidth().heightIn(min = 48.dp).pressScale(source, SettingPressScale).revoHover(enabled)
            .selectable(
                selected, enabled = enabled, role = Role.RadioButton, interactionSource = source, onClick = onClick,
            )
            .controlPadding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        RevoRadioButton(selected, onClick = null, enabled = enabled)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                title, color = if (enabled) colors.text else colors.subText.copy(alpha = 0.5f),
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium, fontSize = 13.5.sp,
            )
            if (summary.isNotBlank()) {
                Text(
                    summary, fontSize = 11.5.sp, lineHeight = 15.sp,
                    color = if (enabled) colors.subText else colors.subText.copy(alpha = 0.4f),
                )
            }
        }
    }
}

/** The header toggles the section. Interactive children retain their own click targets. */
@Composable
fun RevoExpandableCard(
    title: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    summary: String = "",
    content: @Composable ColumnScope.() -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    RevoSettingCard(modifier.pressScale(source, SettingPressScale)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 52.dp).revoHover()
                .toggleable(
                    expanded, role = Role.Button, interactionSource = source, onValueChange = onExpandedChange,
                )
                .controlPadding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, color = RevoTheme.colors.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                if (summary.isNotBlank()) {
                    Text(summary, color = RevoTheme.colors.subText, fontSize = 12.sp, lineHeight = 17.sp)
                }
            }
            RevoChevronIcon(expanded, size = 18.dp)
        }
        RevoExpand(expanded) { Column(Modifier.fillMaxWidth(), content = content) }
    }
}

/** Short status label with an optional icon. Set [dense] for compact layouts. */
@Composable
fun RevoBadge(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = lerp(RevoTheme.colors.panelHi, RevoTheme.colors.accent, 0.15f),
    contentColor: Color = RevoTheme.colors.tintedText(containerColor),
    borderColor: Color = Color.Transparent,
    dense: Boolean = false,
    icon: (@Composable () -> Unit)? = null,
) {
    val iconOnly = dense && icon != null
    Row(
        modifier.revoBounce(text, 0.06f).clip(CircleShape).background(containerColor)
            .defaultMinSize(minWidth = 22.dp, minHeight = 22.dp)
            .then(if (borderColor.alpha > 0f) Modifier.border(0.5.dp, borderColor, CircleShape) else Modifier)
            .then(if (iconOnly) Modifier.clearAndSetSemantics { contentDescription = text } else Modifier)
            .controlPadding(horizontal = if (iconOnly) 4.5.dp else 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
    ) {
        if (icon != null) {
            CompositionLocalProvider(LocalContentColor provides contentColor) { Box(Modifier.size(12.dp)) { icon() } }
        }
        if (!iconOnly) {
            RevoSwap(text, distance = 5.dp, contentAlignment = Alignment.Center) { label ->
                Text(
                    label, color = contentColor, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
