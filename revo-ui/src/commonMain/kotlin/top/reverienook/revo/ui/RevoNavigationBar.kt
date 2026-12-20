// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Place in a RevoGlassHost to sample the background. The caller owns navigation and system insets. */
@Composable
fun RevoNavigationBar(
    modifier: Modifier = Modifier,
    glass: RevoGlass = RevoGlass.Dock,
    content: @Composable RowScope.() -> Unit,
) {
    RevoGlassSurface(modifier, glass) {
        Row(
            Modifier.fillMaxWidth().selectableGroup().padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

@Composable
fun RowScope.RevoNavigationBarItem(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: @Composable () -> Unit,
) {
    val colors = RevoTheme.colors
    val motion = RevoTheme.motion
    val source = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(RevoTheme.corners.lg)
    val tint by animateColorAsState(
        when {
            !enabled -> colors.subText.copy(alpha = 0.55f)
            selected -> colors.onAccent
            else -> colors.text
        },
        motion.colorSpec(), label = "destinationTint",
    )
    val fill by animateColorAsState(
        colors.accent.copy(
            alpha = when {
                !selected -> 0f
                enabled -> 1f
                else -> 0.14f
            },
        ),
        motion.colorSpec(), label = "destinationFill",
    )
    Column(
        modifier.weight(1f).heightIn(min = 54.dp).pressScale(source).clip(shape)
            .background(fill).revoGlow(Color.White, fill.alpha * 0.16f, Offset(0.5f, 0f))
            .liquidHighlight(source, radius = 42.dp)
            .selectable(selected, source, indication = null, enabled = enabled, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
    ) {
        CompositionLocalProvider(LocalContentColor provides tint, content = icon)
        Text(
            label, color = tint, fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.Medium,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}
