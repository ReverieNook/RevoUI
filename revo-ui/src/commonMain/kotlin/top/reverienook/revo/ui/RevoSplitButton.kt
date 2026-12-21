// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** A primary action and a separate menu trigger. Anchor a RevoDropdownMenu in the same Box. */
@Composable
fun RevoSplitButton(
    onClick: () -> Unit,
    menuDescription: String,
    expanded: Boolean,
    onMenuClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colors = RevoTheme.colors
    val shape = RoundedCornerShape(RevoTheme.corners.md)
    val main = remember { MutableInteractionSource() }
    val menu = remember { MutableInteractionSource() }
    val shade by animateColorAsState(
        colors.onAccent.copy(alpha = if (expanded) 0.16f else 0f),
        RevoTheme.motion.colorSpec(), label = "splitMenu",
    )
    Row(
        modifier.width(IntrinsicSize.Max).height(IntrinsicSize.Min)
            .followTouch(4.dp, enabled)
            .pressGrow(main, 0.03f)
            .pressScale(menu, 0.97f)
            .graphicsLayer { alpha = if (enabled) 1f else 0.45f }
            .clip(shape).background(colors.accent).glassBorder(shape, intensity = 0.65f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.weight(1f).fillMaxHeight().heightIn(min = 48.dp)
                .revoHover(enabled, color = Color.White)
                .liquidHighlight(main, Color.White, radius = 40.dp)
                .clickable(main, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
                .padding(horizontal = 18.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(LocalContentColor provides colors.onAccent) {
                ProvideTextStyle(TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium), content)
            }
        }
        Box(
            Modifier.width(48.dp).fillMaxHeight().background(shade)
                .semantics { contentDescription = menuDescription }
                .revoHover(enabled, color = Color.White)
                .liquidHighlight(menu, Color.White, radius = 28.dp)
                .clickable(menu, indication = null, enabled = enabled, role = Role.Button, onClick = onMenuClick),
        ) {
            Spacer(
                Modifier.align(Alignment.CenterStart).width(1.dp).height(20.dp)
                    .background(colors.onAccent.copy(alpha = 0.28f)),
            )
            RevoChevronIcon(expanded, Modifier.align(Alignment.Center), colors.onAccent, 18.dp)
        }
    }
}
