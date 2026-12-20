// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from ReveriePaint ui/components/ReComponents.kt
package top.reverienook.revo.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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
    val tintColor by animateColorAsState(
        baseTint,
        RevoTheme.motion.springSpec(dampingRatio = 0.90f, stiffness = 500f),
        label = "iconTintCustom",
    )
    val targetScale = if (emphasizeColorIconOnSelect) {
        if (selected == true) 1.12f else 0.94f
    } else {
        1f
    }
    val iconScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = RevoTheme.motion.springSpec(dampingRatio = 0.72f, stiffness = 460f),
        label = "icon_select_scale",
    )
    val targetAlpha = when {
        !enabled -> 0.32f
        emphasizeColorIconOnSelect && selected != true -> 0.62f
        else -> 1f
    }
    val iconAlpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = RevoTheme.motion.exitTween(160),
        label = "icon_select_alpha",
    )
    val shape = RevoTheme.corners.shape(10.dp)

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
                .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                .clickable(interaction, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides colors.onAccent, content = content)
    }
}

@Composable
fun RevoChip(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
) {
    val colors = RevoTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val shape = RevoTheme.corners.shape(9.dp)
    val ink by animateColorAsState(
        if (selected) colors.accent else colors.text, RevoTheme.motion.colorSpec(), label = "chipText",
    )
    Box(
        modifier =
            modifier
                .graphicsLayer { alpha = if (enabled) 1f else 0.4f }
                .pressScale(interaction, pressedScale = 0.93f)
                .followTouch(3.dp, enabled)
                .clip(shape)
                .liquidHighlight(interaction, if (selected) colors.accent else Color.Unspecified, radius = 26.dp)
                .background(colors.panelHi)
                .then(if (selected) Modifier.border(1.dp, colors.accent.copy(alpha = 0.55f), shape) else Modifier)
                .liquidSheen(selected)
                .selectable(selected, interaction, indication = null, enabled = enabled, onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = ink,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
        )
    }
}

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
    val selectedScale by animateFloatAsState(if (selected) 1.06f else 1f, RevoTheme.motion.springSnap, label = "dotSel")
    val innerRadius = (size - 6.dp).coerceAtLeast(0.dp) / 4
    Box(
        modifier =
            modifier
                .semantics { contentDescription = description }
                .size(size)
                .scale(selectedScale)
                .followTouch(2.dp)
                .pressScale(dotInteraction, pressedScale = 0.88f)
                .clip(RevoTheme.corners.shape(size / 4))
                .liquidHighlight(dotInteraction, Color.White, radius = size * 0.7f)
                .background(if (selected) colors.accentHi else Color.Transparent)
                .selectable(selected, dotInteraction, indication = null, role = Role.RadioButton, onClick = onClick)
                .padding(3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.fillMaxSize().clip(RevoTheme.corners.shape(innerRadius)).background(color),
        )
    }
}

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
    val cardBg by animateColorAsState(
        targetValue = if (isPressed) colors.panelHi.copy(alpha = 0.95f) else colors.panelHi.copy(alpha = 0.6f),
        animationSpec = RevoTheme.motion.colorSpec(),
        label = "reMenuItemBg",
    )
    val animatedIconTint by animateColorAsState(
        targetValue = if (isPressed) colors.accent else iconColor,
        animationSpec = RevoTheme.motion.colorSpec(),
        label = "reMenuItemIcon",
    )
    val animatedTextColor by animateColorAsState(
        targetValue = if (isPressed) colors.accent else textColor,
        animationSpec = RevoTheme.motion.colorSpec(),
        label = "reMenuItemText",
    )

    Column(
        modifier = modifier
            .pressScale(interaction, pressedScale = 0.93f)
            .followTouch(3.dp)
            .clip(RevoTheme.corners.shape(10.dp))
            .liquidHighlight(interaction, Color.Unspecified, radius = 30.dp)
            .background(cardBg)
            .clickable(interaction, indication = null, role = Role.Button, onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides animatedIconTint, content = icon)
        Spacer(Modifier.height(6.dp))
        Text(
            label,
            color = animatedTextColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
