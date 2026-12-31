// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
    SelectField(
        options, selectedIndex, onSelect, modifier, placeholder, enabled, leadingIcon,
    ) { expanded, minWidth, close ->
        val active = enabled && options.isNotEmpty()
        RevoDropdownMenu(expanded, close, minWidth = minWidth, maxWidth = 320.dp) {
            val focus = remember { FocusRequester() }
            val initial = if (selectedIndex !in options.indices) 0 else selectedIndex
            options.forEachIndexed { index, label ->
                RevoDropdownMenuItem(
                    label, {
                        close()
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

@Composable
internal fun SelectField(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier,
    placeholder: String,
    enabled: Boolean,
    leadingIcon: (@Composable () -> Unit)?,
    compact: Boolean = false,
    menu: @Composable (Boolean, Dp, () -> Unit) -> Unit,
) {
    val active = enabled && options.isNotEmpty()
    var expanded by remember(active) { mutableStateOf(false) }
    var width by remember { mutableIntStateOf(0) }
    val source = remember { MutableInteractionSource() }
    val colors = RevoTheme.colors
    val value = options.getOrNull(selectedIndex)
    val surface by revoColor(
        when {
            !active -> colors.panelHi.copy(alpha = 0.5f)
            compact -> colors.accent.copy(alpha = if (expanded) 0.16f else 0.09f)
            else -> colors.fieldSurface(expanded)
        },
        RevoTheme.motion.colorSpec(), label = "selectSurface",
    )
    val compactInk = if (compact) colors.tintedText(surface) else colors.icon
    val detail = when {
        !active -> colors.subText.copy(alpha = 0.5f)
        compact && value != null -> compactInk
        expanded -> colors.accent
        else -> colors.icon
    }

    val corner = if (compact) RevoTheme.corners.sm else RevoTheme.corners.md
    val shape = RevoSmoothCornerShape(corner)
    val gap = if (compact) 6.dp else 10.dp
    Box(modifier, propagateMinConstraints = true) {
        Row(
            Modifier.widthIn(min = if (compact) 80.dp else 120.dp).heightIn(min = if (compact) 28.dp else 44.dp)
                .onSizeChanged { width = it.width }
                .pressScale(source, pressedScale = 0.98f)
                .clip(shape)
                .background(surface).revoHover(active).liquidHighlight(source, colors.accent)
                .revoTraceBorder(expanded, shape, width = 1.dp)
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
                .controlPadding(horizontal = if (compact) 10.dp else 14.dp, vertical = if (compact) 5.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                Modifier.weight(1f, fill = false).padding(end = gap),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                if (leadingIcon != null) {
                    CompositionLocalProvider(LocalContentColor provides detail, content = leadingIcon)
                }
                RevoSwap(value, distance = 6.dp) { label ->
                    Text(
                        label ?: placeholder,
                        color = when {
                            !active || label == null -> detail
                            compact -> compactInk
                            else -> colors.text
                        },
                        fontSize = if (compact) 12.sp else 14.sp,
                        lineHeight = if (compact) 16.sp else 20.sp,
                        fontWeight = if (compact) FontWeight.SemiBold else null,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            RevoChevronIcon(expanded, tint = detail, size = if (compact) 14.dp else 16.dp)
        }
        val minWidth = with(LocalDensity.current) { width.toDp().coerceIn(120.dp, 320.dp) }
        menu(expanded, minWidth) { expanded = false }
    }
}
