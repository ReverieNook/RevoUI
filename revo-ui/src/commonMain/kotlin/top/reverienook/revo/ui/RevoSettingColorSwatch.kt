// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from ReveriePaint ui/home/ThemeSettingsSubPage.kt
package top.reverienook.revo.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * A round palette choice for settings. Pass the resolved display color, including for wallpaper presets.
 * A custom choice opens the caller's picker and shows a plus until a custom color is selected.
 */
@Composable
fun RevoSettingColorSwatch(
    color: Color,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    custom: Boolean = false,
) {
    val source = remember { MutableInteractionSource() }
    val colors = RevoTheme.colors
    val fill = if (custom && !selected) colors.panelHi else color
    val action = if (custom) {
        Modifier.semantics { this.selected = selected }
            .clickable(source, indication = null, role = Role.Button, onClick = onClick)
    } else {
        Modifier.selectable(selected, source, indication = null, role = Role.RadioButton, onClick = onClick)
    }
    Box(
        modifier.size(38.dp)
            .semantics { contentDescription = description }
            .followTouch(2.dp).pressScale(source, pressedScale = 0.9f)
            .clip(CircleShape).background(fill)
            .then(if (selected) Modifier.border(2.5.dp, colors.accent, CircleShape) else Modifier)
            .revoHover().liquidHighlight(source, Color.White)
            .then(action),
        contentAlignment = Alignment.Center,
    ) {
        if (selected || custom) {
            val ink = if (selected) foreground(fill) else colors.icon
            Canvas(Modifier.size(if (custom) 18.dp else 16.dp)) {
                val unit = size.minDimension / 24f
                fun line(x1: Float, y1: Float, x2: Float, y2: Float) {
                    drawLine(ink, Offset(x1, y1) * unit, Offset(x2, y2) * unit, 1.7f * unit, StrokeCap.Round)
                }
                if (selected) {
                    line(5f, 12f, 10f, 17f)
                    line(10f, 17f, 20f, 7f)
                } else {
                    line(12f, 5f, 12f, 19f)
                    line(5f, 12f, 19f, 12f)
                }
            }
        }
    }
}
