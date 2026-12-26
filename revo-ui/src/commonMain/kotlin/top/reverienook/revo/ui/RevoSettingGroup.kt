// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from ReveriePaint ui/home/SettingsWidgets.kt
package top.reverienook.revo.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal const val SettingPressScale = 0.985f

internal fun RevoCorners.settingShape(first: Boolean, last: Boolean): Shape {
    val inner = 6.dp * scale
    val top = if (first) card else inner
    val bottom = if (last) card else inner
    return RevoSmoothCornerShape(top, top, bottom, bottom)
}

/** Declares visible rows for [RevoSettingGroup]. Use a stable key for each movable item. */
class RevoSettingGroupScope internal constructor() {
    internal class Entry(
        val key: Any?,
        val highlighted: Boolean,
        val content: @Composable ColumnScope.() -> Unit,
    )

    internal val rows = mutableListOf<Entry>()

    /** Supply a unique, stable key for items that can move when the group changes. */
    fun item(
        key: Any? = null,
        highlighted: Boolean = false,
        content: @Composable ColumnScope.() -> Unit,
    ) {
        rows.add(Entry(key, highlighted, content))
    }
}

/**
 * A short settings section. Declare visible rows with [RevoSettingGroupScope.item].
 * The first and last visible surfaces get the outer corners. Empty sections take no space.
 */
@Composable
fun RevoSettingGroup(
    title: String? = null,
    modifier: Modifier = Modifier,
    content: RevoSettingGroupScope.() -> Unit,
) {
    val rows = RevoSettingGroupScope().apply(content).rows
    if (rows.isEmpty()) return
    Column(modifier.fillMaxWidth()) {
        if (!title.isNullOrBlank()) RevoSettingCategoryTitle(title)
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            rows.forEachIndexed { index, row ->
                key(row.key != null, row.key ?: index) {
                    RevoSettingCard(
                        first = index == 0,
                        last = index == rows.lastIndex,
                        highlighted = row.highlighted,
                        content = row.content,
                    )
                }
            }
        }
    }
}

/** Heading for a category of settings. */
@Composable
fun RevoSettingCategoryTitle(title: String, modifier: Modifier = Modifier) {
    Text(
        title, modifier.semantics { heading() }.padding(start = 6.dp, top = 18.dp, bottom = 8.dp),
        color = RevoTheme.colors.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp,
    )
}

// Measure the action once. Wide values can move below the title without moving switches
// and chevrons out of their usual position or querying the intrinsic size of custom content.
@Composable
private fun SettingRow(
    labelLength: Int,
    hasIcon: Boolean,
    trailing: (@Composable () -> Unit)?,
    label: @Composable RowScope.() -> Unit,
) {
    if (trailing == null) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, content = label)
        return
    }
    Layout(
        modifier = Modifier.fillMaxWidth(),
        content = {
            Row(verticalAlignment = Alignment.CenterVertically, content = label)
            Row(verticalAlignment = Alignment.CenterVertically) { trailing() }
        },
    ) { children, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val action = children[1].measure(loose)
        val gap = 12.dp.roundToPx()
        val available = (constraints.maxWidth - action.width - gap).coerceAtLeast(0)
        val iconWidth = if (hasIcon) 36.dp.roundToPx() else 0
        val verticalGap = 6.dp.roundToPx()
        val minCharacters = if (action.width > 56.dp.roundToPx()) 7 else 2
        val minLabel = minOf(labelLength, minCharacters) * 14.sp.toPx()
        val spaceAbove = constraints.maxHeight - action.height - verticalGap
        val stack = available < iconWidth + minLabel && spaceAbove >= 24.sp.roundToPx()
        val title = children[0].measure(
            if (stack) loose.copy(maxHeight = spaceAbove) else loose.copy(maxWidth = available),
        )
        val width = constraints.constrainWidth(
            if (stack) maxOf(title.width, action.width) else title.width + gap + action.width,
        )
        val height = constraints.constrainHeight(
            if (stack) title.height + verticalGap + action.height else maxOf(title.height, action.height),
        )
        layout(width, height) {
            title.placeRelative(0, if (stack) 0 else (height - title.height) / 2)
            val actionY = if (stack) title.height + verticalGap else (height - action.height) / 2
            action.placeRelative(width - action.width, actionY)
        }
    }
}

/** Row content for [RevoSettingGroup]. The trailing slot can contain an independent control. */
@Composable
fun RevoSettingItem(
    title: String,
    modifier: Modifier = Modifier,
    summary: String = "",
    icon: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    selected: Boolean = false,
    below: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = RevoTheme.colors
    val titleColor by animateColorAsState(
        if (selected) colors.accent else colors.text, RevoTheme.motion.colorSpec(), label = "settingTitle",
    )
    val iconColor by animateColorAsState(
        if (selected) colors.accent else colors.icon, RevoTheme.motion.colorSpec(), label = "settingIcon",
    )
    Column(
        modifier.fillMaxWidth().heightIn(min = 48.dp).controlPadding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        SettingRow(maxOf(title.length, summary.length), icon != null, trailing) {
            if (icon != null) {
                val tint = if (enabled) iconColor else colors.icon.copy(alpha = 0.4f)
                CompositionLocalProvider(LocalContentColor provides tint) {
                    Box(Modifier.size(22.dp), contentAlignment = Alignment.Center) { icon() }
                }
                Spacer(Modifier.width(14.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    title, color = if (enabled) titleColor else colors.subText.copy(alpha = 0.5f),
                    fontSize = 14.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                )
                if (summary.isNotBlank()) {
                    Text(
                        summary, color = if (enabled) colors.subText else colors.subText.copy(alpha = 0.4f),
                        fontSize = 12.sp, lineHeight = 16.sp,
                    )
                }
            }
        }
        if (below != null) {
            Spacer(Modifier.height(10.dp))
            below()
        }
    }
}

/** Navigation row. Drive [selected] from the current destination, independently of press feedback. */
@Composable
fun RevoSettingNavigation(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    summary: String = "",
    icon: (@Composable () -> Unit)? = null,
    badge: String? = null,
    selected: Boolean = false,
    enabled: Boolean = true,
) {
    val colors = RevoTheme.colors
    val source = remember { MutableInteractionSource() }
    val tint by animateColorAsState(
        colors.accent.copy(alpha = if (selected) 0.15f else 0f), RevoTheme.motion.colorSpec(), label = "settingTint",
    )
    RevoSettingItem(
        // Keep the selected fill and hit area stationary while the row content springs.
        title, modifier.background(tint)
            .revoHover(enabled, color = if (selected && !RevoTheme.current.dark) Color.White else Color.Unspecified)
            .semantics { if (selected) this.selected = true }
            .clickable(source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .pressScale(source, SettingPressScale),
        summary, icon, enabled, selected,
    ) {
        if (!badge.isNullOrBlank()) {
            Text(
                badge, Modifier.widthIn(max = 96.dp)
                    .background(colors.accent.copy(alpha = 0.15f), RevoTheme.corners.smoothShape(6.dp))
                    .controlPadding(horizontal = 8.dp, vertical = 2.dp),
                color = colors.accent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.width(8.dp))
        }
        val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
        RevoChevronIcon(
            false, Modifier.rotate(if (rtl) 90f else -90f),
            tint = if (selected) colors.accent.copy(alpha = 0.8f) else colors.subText.copy(alpha = 0.45f),
            size = 16.dp,
        )
    }
}

/** Displays the current setting as text. Supply [onClick] to open an editor. */
@Composable
fun RevoSettingValue(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
    summary: String = "",
    icon: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    val row = if (onClick == null) modifier else {
        val source = remember { MutableInteractionSource() }
        modifier.pressScale(source, SettingPressScale).revoHover()
            .clickable(role = Role.Button, interactionSource = source, onClick = onClick)
    }
    RevoSettingItem(title, row, summary, icon) {
        Text(
            value, Modifier.widthIn(max = 160.dp), color = RevoTheme.colors.subText, fontSize = 13.sp,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

/** A toggle row with a draggable switch and one accessibility action. Bind [onCheckedChange] once. */
@Composable
fun RevoSettingSwitch(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    summary: String = "",
    icon: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
) {
    val source = remember { MutableInteractionSource() }
    RevoSettingItem(
        title, modifier.pressScale(source, SettingPressScale).revoHover(enabled).toggleable(
            checked, enabled = enabled, role = Role.Switch, interactionSource = source, onValueChange = onCheckedChange,
        ),
        summary, icon, enabled,
    ) {
        // Keep drag input on the thumb but expose a single focus target and accessibility action.
        RevoSwitch(
            checked, onCheckedChange, Modifier.focusProperties { canFocus = false }.clearAndSetSemantics {}, enabled,
        )
    }
}

/** A checkbox and its label sharing a single toggle action. */
@Composable
fun RevoSettingCheckbox(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    summary: String = "",
    icon: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
) {
    val source = remember { MutableInteractionSource() }
    RevoSettingItem(
        title, modifier.pressScale(source, SettingPressScale).revoHover(enabled).toggleable(
            checked, enabled = enabled, role = Role.Checkbox,
            interactionSource = source, onValueChange = onCheckedChange,
        ),
        summary, icon, enabled,
    ) {
        RevoCheckbox(checked, onCheckedChange = null, enabled = enabled)
    }
}
