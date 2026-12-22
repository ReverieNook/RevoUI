// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from ReveriePaint ui/home/SettingsWidgets.kt
package top.reverienook.revo.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The whole row opens the menu. Selection uses indices so duplicate labels remain distinguishable. */
@Composable
fun RevoSettingDropdown(
    title: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    summary: String = "",
    icon: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    placeholder: String = "",
) {
    val active = enabled && options.isNotEmpty()
    var expanded by remember(active) { mutableStateOf(false) }
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val colors = RevoTheme.colors
    val motion = RevoTheme.motion
    val scale by animateFloatAsState(
        if (pressed || expanded) motion.cardPressScale else 1f,
        motion.springSpec(dampingRatio = 0.8f, stiffness = 500f), label = "triggerScale",
    )
    val background by animateColorAsState(
        if (expanded) colors.accent.copy(alpha = 0.12f) else colors.panelHi,
        motion.colorSpec(), label = "triggerBackground",
    )
    val shape = RoundedCornerShape(RevoTheme.corners.sm)
    val edge by animateColorAsState(
        if (expanded) colors.accent.copy(alpha = 0.45f) else colors.hairline,
        motion.colorSpec(), label = "triggerBorder",
    )
    val tint = if (active) colors.accent else colors.subText.copy(alpha = 0.5f)
    RevoSettingItem(
        title, modifier.revoHover(active).clickable(
            enabled = active, role = Role.DropdownList, interactionSource = source,
        ) {
            expanded = true
        },
        summary, icon, active,
    ) {
        Box {
            Row(
                Modifier.widthIn(max = 160.dp).followTouch(2.dp, active).scale(scale)
                    .background(background, shape)
                    .border(0.75.dp, edge, shape)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    options.getOrNull(selectedIndex) ?: placeholder,
                    Modifier.weight(1f, fill = false), color = tint, fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                RevoChevronIcon(expanded, tint = tint, size = 12.dp)
            }
            RevoDropdownMenu(expanded, onDismissRequest = { expanded = false }) {
                options.forEachIndexed { index, label ->
                    RevoDropdownMenuItem(
                        label,
                        onClick = {
                            expanded = false
                            onSelect(index)
                        },
                        selected = index == selectedIndex,
                    )
                }
            }
        }
    }
}

/** Labeled slider. Keep [valueText] in sync with [value] and defer costly work to [onValueChangeFinished]. */
@Composable
fun RevoSettingSlider(
    title: String,
    value: Float,
    valueText: String,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    summary: String = "",
    icon: (@Composable () -> Unit)? = null,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    enabled: Boolean = true,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    RevoSettingItem(
        title, modifier, summary, icon, enabled,
        below = {
            RevoSlider(
                value, onValueChange, Modifier.height(20.dp).semantics { contentDescription = title },
                valueRange, enabled, onValueChangeFinished,
            )
        },
    ) {
        Text(
            valueText, color = if (enabled) RevoTheme.colors.accent else RevoTheme.colors.subText,
            fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
        )
    }
}

/** Labeled single-choice segments. [onSelect] receives a zero-based index into [options]. */
@Composable
fun RevoSettingSegment(
    title: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    summary: String = "",
    icon: (@Composable () -> Unit)? = null,
) {
    if (options.isEmpty()) {
        RevoSettingItem(title, modifier, summary, icon, enabled = false)
        return
    }
    RevoSettingItem(
        title, modifier, summary, icon,
        below = {
            RevoSegmentedBar(options, selectedIndex, onSelect, Modifier.semantics { contentDescription = title })
        },
    )
}

/** Read-only information card with a title and explanatory text. */
@Composable
fun RevoSettingInfoCard(title: String, text: String, modifier: Modifier = Modifier) {
    val colors = RevoTheme.colors
    RevoSettingCard(modifier) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(3.5.dp, 14.dp).background(colors.accent, RevoTheme.corners.shape(2.dp)))
                Text(title, color = colors.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
            Text(text, color = colors.subText, fontSize = 12.sp, lineHeight = 18.sp)
        }
    }
}
