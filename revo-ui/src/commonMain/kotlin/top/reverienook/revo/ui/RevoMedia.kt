// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** A clipped media slot with a frosted caption. Set the height or aspect ratio on [modifier]. */
@Composable
fun RevoMediaCard(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String = "",
    glass: RevoGlass = RevoGlass.Dock,
    trailing: (@Composable () -> Unit)? = null,
    media: @Composable BoxScope.() -> Unit,
) {
    val colors = RevoTheme.colors
    RevoGlassHost(
        modifier.fillMaxWidth().clip(RevoTheme.current.smoothCardShape).background(colors.panel),
        background = { Box(Modifier.fillMaxSize(), content = media) },
    ) {
        RevoGlassCard(
            Modifier.align(Alignment.BottomCenter).padding(14.dp), glass,
        ) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 76.dp)
                    .padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        title, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = colors.text,
                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                    if (subtitle.isNotBlank()) {
                        Text(
                            subtitle, color = colors.subText, fontSize = 13.sp, lineHeight = 16.sp,
                            maxLines = 2, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                trailing?.invoke()
            }
        }
    }
}

/** A single accessible toggle, with a themed content color for the checked and unchecked icons. */
@Composable
fun RevoIconToggleButton(
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: @Composable () -> Unit,
) {
    val colors = RevoTheme.colors
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val focusScale by revoFloat(
        if (focused && enabled) 46f / 42f else 1f, RevoTheme.motion.spatial(210), "toggleFocus",
    )
    val tint by revoColor(
        if (checked) colors.onAccent else colors.icon, RevoTheme.motion.colorSpec(), label = "toggleTint",
    )
    val fill by revoColor(
        if (checked) colors.accent else colors.panelHi, RevoTheme.motion.colorSpec(), label = "toggleFill",
    )
    Box(
        modifier.semantics { contentDescription = description }
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .pressScale(source, pressedScale = 0.9f).followTouch(2.dp, enabled)
            .toggleable(
                checked, source, indication = null, enabled = enabled,
                role = Role.Checkbox, onValueChange = onCheckedChange,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(42.dp).graphicsLayer { scaleX = focusScale; scaleY = focusScale }
                .revoBounce(checked, 0.10f, enabled).clip(CircleShape)
                .background(if (enabled) fill else fill.copy(alpha = 0.42f))
                .revoHover(enabled, color = if (checked) Color.White else Color.Unspecified)
                .liquidHighlight(source, Color.White).liquidSheen(checked),
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(LocalContentColor provides if (enabled) tint else tint.copy(alpha = 0.45f)) {
                icon()
            }
        }
    }
}

/** An inline placeholder that leaves the recovery action to the caller. */
@Composable
fun RevoEmptyState(
    title: String,
    modifier: Modifier = Modifier,
    description: String = "",
    icon: (@Composable () -> Unit)? = null,
    action: (@Composable () -> Unit)? = null,
) {
    val colors = RevoTheme.colors
    Column(
        modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
    ) {
        if (icon != null) {
            Box(
                Modifier.size(56.dp).clip(CircleShape).background(colors.accent.copy(alpha = 0.09f)),
                contentAlignment = Alignment.Center,
            ) {
                CompositionLocalProvider(LocalContentColor provides colors.accent, content = icon)
            }
        }
        Text(
            title, color = colors.text, textAlign = TextAlign.Center,
            fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
        )
        if (description.isNotBlank()) {
            Text(
                description, color = colors.subText, textAlign = TextAlign.Center,
                fontSize = 13.sp, lineHeight = 18.sp,
            )
        }
        action?.invoke()
    }
}
