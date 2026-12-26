// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** One capsule per shortcut, including multi-key chords. The host owns key capture and conflict detection. */
@Composable
fun RevoKeycap(
    keys: List<String>,
    modifier: Modifier = Modifier,
    recording: Boolean = false,
    placeholder: String = "—",
    conflict: Boolean = false,
) {
    val colors = RevoTheme.colors
    val names = keys.filter { it.isNotBlank() }
    val empty = names.isEmpty() && !recording
    val tint = if (conflict) colors.error else colors.accent
    val fill = when {
        conflict -> tint.copy(alpha = 0.13f)
        recording -> colors.accent
        empty -> colors.panelHi
        else -> tint.copy(alpha = 0.10f)
    }
    val surface by animateColorAsState(fill, RevoTheme.motion.colorSpec(), label = "keycapSurface")
    val ink by animateColorAsState(
        when {
            recording && !conflict -> colors.onAccent
            empty && !conflict -> colors.icon
            else -> colors.tintedText(fill, tint)
        },
        RevoTheme.motion.colorSpec(), label = "keycapText",
    )
    val chord = buildAnnotatedString {
        if (names.isEmpty()) append(placeholder)
        names.forEachIndexed { index, name ->
            if (index > 0) {
                withStyle(SpanStyle(color = ink.copy(alpha = 0.65f), fontWeight = FontWeight.Normal)) {
                    append(" + ")
                }
            }
            append(name)
        }
    }
    Text(
        chord,
        modifier.background(surface, RevoTheme.corners.smoothShape(6.dp))
            .controlPadding(horizontal = 7.dp, vertical = 3.dp),
        color = ink, fontSize = 11.sp, lineHeight = 14.sp, textAlign = TextAlign.Center,
        fontWeight = if (empty) FontWeight.Normal else FontWeight.Medium,
    )
}
