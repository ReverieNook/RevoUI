// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Inline notice on the neutral control surface. [accent] colors the leading and trailing slots. */
@Composable
fun RevoBanner(
    title: String,
    modifier: Modifier = Modifier,
    message: String = "",
    accent: Color = RevoTheme.colors.accent,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = RevoTheme.colors
    val shape = RoundedCornerShape(RevoTheme.corners.lg)
    val ink = if (accent == Color.Unspecified) colors.accent else accent
    Row(
        modifier.fillMaxWidth()
            .background(colors.panelHi, shape)
            .glassBorder(shape, intensity = 0.7f)
            .padding(start = 16.dp, end = if (trailing == null) 16.dp else 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (leading != null) CompositionLocalProvider(LocalContentColor provides ink, content = leading)
        Column(
            Modifier.weight(1f).padding(vertical = 6.dp)
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(title, color = colors.text, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold)
            if (message.isNotBlank()) {
                Text(message, color = lerp(colors.text, colors.subText, 0.54f), fontSize = 13.sp, lineHeight = 18.sp)
            }
        }
        if (trailing != null) CompositionLocalProvider(LocalContentColor provides ink, content = trailing)
    }
}
