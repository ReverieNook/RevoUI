// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from ReveriePaint ui/home/ThemeSettingsSubPage.kt
package top.reverienook.revo.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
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
    val display = if (color == Color.Unspecified) colors.panelHi else color
    val reveal = if (custom) rememberCheckProgress(selected) else null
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
            .clip(CircleShape).drawBehind {
                // A live edit to an already selected color must be visible immediately.
                drawRect(if (reveal != null) lerp(colors.panelHi, display, reveal.value.coerceIn(0f, 1f)) else display)
            }
            .revoTraceBorder(selected, CircleShape, width = 2.5.dp)
            .revoHover().liquidHighlight(source, Color.White)
            .then(action),
        contentAlignment = Alignment.Center,
    ) {
        val mark = Modifier.revoBounce(selected, 0.16f)
        if (reveal != null) {
            val checkedInk = foreground(display)
            Canvas(mark.size(18.dp)) {
                val unit = size.minDimension / 24f
                val t = reveal.value.coerceIn(0f, 1f)
                val ink = lerp(colors.icon, checkedInk, t)
                // The two bars of the plus bend into a shared elbow.
                fun point(x: Float, y: Float, u: Float, v: Float) = lerp(Offset(x, y), Offset(u, v), t) * unit
                drawLine(ink, point(12f, 5f, 5f, 12f), point(12f, 19f, 10f, 17f), 1.7f * unit, StrokeCap.Round)
                drawLine(ink, point(5f, 12f, 10f, 17f), point(19f, 12f, 20f, 7f), 1.7f * unit, StrokeCap.Round)
            }
        } else {
            RevoCheckIcon(selected, mark, tint = foreground(display))
        }
    }
}
