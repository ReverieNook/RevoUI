// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Attach clickable, selectable or toggleable to [modifier] for a single interactive row. */
@Composable
fun RevoListItem(
    headline: String,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    val colors = RevoTheme.colors
    Row(
        modifier.fillMaxWidth().heightIn(min = 52.dp).controlPadding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (leadingContent != null) {
            CompositionLocalProvider(LocalContentColor provides colors.icon, content = leadingContent)
        }
        Column(Modifier.weight(1f).revoResize(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(headline, color = colors.text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            if (!supportingText.isNullOrBlank()) {
                Text(supportingText, color = colors.subText, fontSize = 12.sp, lineHeight = 17.sp)
            }
        }
        if (trailingContent != null) {
            CompositionLocalProvider(LocalContentColor provides colors.accent, content = trailingContent)
        }
    }
}

/** A subtle separator for adjacent rows. */
@Composable
fun RevoDivider(modifier: Modifier = Modifier, color: Color = RevoTheme.colors.hairline) {
    Spacer(modifier.fillMaxWidth().height(1.dp).background(color))
}
