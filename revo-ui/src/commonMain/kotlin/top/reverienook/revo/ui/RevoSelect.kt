// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.*
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** A standalone single-choice field. Invalid indices show [placeholder]. Empty lists disable the field. */
@Composable
fun RevoSelect(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    val active = enabled && options.isNotEmpty()
    var expanded by remember(active) { mutableStateOf(false) }
    var width by remember { mutableIntStateOf(0) }
    val source = remember { MutableInteractionSource() }
    val colors = RevoTheme.colors
    val value = options.getOrNull(selectedIndex)
    val surface by animateColorAsState(
        if (active) colors.fieldSurface(expanded) else colors.panelHi.copy(alpha = 0.5f),
        RevoTheme.motion.colorSpec(), label = "selectSurface",
    )
    val detail = when {
        !active -> colors.subText.copy(alpha = 0.5f)
        expanded -> colors.accent
        else -> colors.icon
    }

    Box(modifier, propagateMinConstraints = true) {
        Row(
            Modifier.widthIn(min = 120.dp).heightIn(min = 44.dp)
                .onSizeChanged { width = it.width }
                .pressScale(source, pressedScale = 0.98f)
                .clip(RevoSmoothCornerShape(RevoTheme.corners.md))
                .background(surface).revoHover(active).liquidHighlight(source, colors.accent)
                .onKeyEvent { event ->
                    if (!active || event.type != KeyEventType.KeyDown) return@onKeyEvent false
                    val next = when (event.key) {
                        Key.DirectionDown -> if (value == null) 0 else selectedIndex + 1
                        Key.DirectionUp -> if (value == null) options.lastIndex else selectedIndex - 1
                        Key.MoveHome -> 0
                        Key.MoveEnd -> options.lastIndex
                        else -> return@onKeyEvent false
                    }
                    if (next in options.indices && next != selectedIndex) onSelect(next)
                    true
                }
                .clickable(source, indication = null, enabled = active, role = Role.DropdownList) { expanded = true }
                .controlPadding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                Modifier.weight(1f, fill = false).padding(end = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (leadingIcon != null) {
                    CompositionLocalProvider(LocalContentColor provides detail, content = leadingIcon)
                }
                Text(
                    value ?: placeholder, color = if (active && value != null) colors.text else detail,
                    fontSize = 14.sp, lineHeight = 20.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            RevoChevronIcon(expanded, tint = detail, size = 16.dp)
        }
        val minWidth = with(LocalDensity.current) { width.toDp().coerceIn(120.dp, 320.dp) }
        RevoDropdownMenu(expanded, { expanded = false }, minWidth = minWidth, maxWidth = 320.dp) {
            val focus = remember { FocusRequester() }
            val initial = if (value == null) 0 else selectedIndex
            options.forEachIndexed { index, label ->
                RevoDropdownMenuItem(
                    label, {
                        expanded = false
                        if (active && index != selectedIndex) onSelect(index)
                    },
                    modifier = if (index == initial) Modifier.focusRequester(focus) else Modifier,
                    selected = index == selectedIndex,
                )
            }
            LaunchedEffect(expanded) { if (expanded && active) focus.requestFocus() }
        }
    }
}
