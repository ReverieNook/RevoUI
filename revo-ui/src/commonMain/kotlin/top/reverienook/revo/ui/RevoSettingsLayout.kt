// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from ReveriePaint ui/home/SettingsPage.kt and SettingsWidgets.kt
package top.reverienook.revo.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Shows both panes side by side when [twoPane] is true, otherwise just the selected pane.
 * The caller owns selection, scrolling and platform back handling.
 */
@Composable
fun RevoSettingsLayout(
    twoPane: Boolean,
    showDetail: Boolean,
    modifier: Modifier = Modifier,
    directory: @Composable () -> Unit,
    detail: @Composable () -> Unit,
) {
    Row(modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        if (twoPane || !showDetail) {
            Box(Modifier.weight(1f)) { directory() }
        }
        if (twoPane || showDetail) {
            Box(Modifier.weight(1.2f)) { detail() }
        }
    }
}

/** Settings page heading with optional subtitle and navigation slot. */
@Composable
fun RevoSettingHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String = "",
    navigationIcon: (@Composable () -> Unit)? = null,
) {
    val colors = RevoTheme.colors
    Row(
        modifier.fillMaxWidth().heightIn(min = 44.dp).padding(start = if (navigationIcon == null) 4.dp else 0.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        navigationIcon?.invoke()
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                title, Modifier.semantics { heading() }, color = colors.text,
                fontSize = if (navigationIcon == null) 21.sp else 19.sp, fontWeight = FontWeight.Bold,
            )
            if (subtitle.isNotBlank()) Text(subtitle, color = colors.subText, fontSize = 12.sp, lineHeight = 16.sp)
        }
    }
}
