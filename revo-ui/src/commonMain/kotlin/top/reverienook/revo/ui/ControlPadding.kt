// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.dp

/**
 * Keep the normal insets at wrap-content size. In a short control, give the content
 * the available height first, then split the remaining space above and below it.
 * Horizontal constraints still apply, so ellipsis and wrapping behave as usual.
 */
internal fun Modifier.controlPadding(horizontal: Dp = 0.dp, vertical: Dp): Modifier =
    padding(horizontal = horizontal).layout { measurable, constraints ->
        val padding = 2 * vertical.roundToPx()
        val minHeight = (constraints.minHeight - padding).coerceAtLeast(0)
        val content = measurable.measure(constraints.copy(minHeight = minHeight))
        val height = constraints.constrainHeight(content.height + padding)
        layout(content.width, height) {
            content.placeRelative(0, (height - content.height) / 2)
        }
    }
