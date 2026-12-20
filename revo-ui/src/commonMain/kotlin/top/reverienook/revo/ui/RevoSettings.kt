// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from ReveriePaint ui/home/SettingsWidgets.kt and ui/home/GalleryHeader.kt
package top.reverienook.revo.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** For a group, set first/last on the outer items and leave a 3 dp gap between surfaces. */
@Composable
fun RevoSettingCard(
    modifier: Modifier = Modifier,
    first: Boolean = true,
    last: Boolean = true,
    highlighted: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = RevoTheme.colors
    val corners = RevoTheme.corners
    val inner = 6.dp * corners.scale
    val top = if (first) corners.card else inner
    val bottom = if (last) corners.card else inner
    val shape = RoundedCornerShape(top, top, bottom, bottom)
    val accent by animateColorAsState(
        if (highlighted) colors.accent else colors.accent.copy(alpha = 0f),
        RevoTheme.motion.colorSpec(), label = "settingHighlight",
    )
    Surface(modifier.fillMaxWidth(), shape, color = colors.panel, contentColor = colors.text) {
        Column(
            Modifier.background(accent.copy(alpha = accent.alpha * 0.18f)).border(1.5.dp, accent, shape),
            content = content,
        )
    }
}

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
    val motion = RevoTheme.motion
    val ring by animateColorAsState(
        when {
            !enabled -> colors.subText.copy(alpha = 0.30f)
            selected -> colors.accent
            else -> colors.subText.copy(alpha = 0.60f)
        },
        motion.colorSpec(), label = "radioRing",
    )
    val width by animateDpAsState(if (selected) 5.dp else 1.5.dp, motion.enterSpring(), label = "radioWidth")
    val fill by animateColorAsState(
        if (selected) colors.onAccent else Color.Transparent, motion.colorSpec(), label = "radioFill",
    )
    Row(
        modifier.fillMaxWidth().heightIn(min = 48.dp)
            .selectable(selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.size(18.dp).border(width, ring, CircleShape).background(fill, CircleShape))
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
    RevoSettingCard(modifier) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 52.dp)
                .toggleable(expanded, role = Role.Button, onValueChange = onExpandedChange)
                .padding(horizontal = 18.dp, vertical = 12.dp),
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

@Composable
fun RevoBadge(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = RevoTheme.colors.panelHi,
    contentColor: Color = RevoTheme.colors.accent,
    borderColor: Color = RevoTheme.colors.hairline,
    dense: Boolean = false,
    icon: (@Composable () -> Unit)? = null,
) {
    val iconOnly = dense && icon != null
    Row(
        modifier.clip(CircleShape).background(containerColor).border(0.5.dp, borderColor, CircleShape)
            .then(if (iconOnly) Modifier.clearAndSetSemantics { contentDescription = text } else Modifier)
            .padding(horizontal = if (iconOnly) 4.5.dp else 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (icon != null) {
            CompositionLocalProvider(LocalContentColor provides contentColor) { Box(Modifier.size(12.dp)) { icon() } }
        }
        if (!iconOnly) {
            Text(
                text, color = contentColor, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
