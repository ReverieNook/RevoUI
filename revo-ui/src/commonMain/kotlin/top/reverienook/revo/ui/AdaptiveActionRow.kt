// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Measure the action once. Wide values can move below the title without moving switches
// and chevrons out of their usual position or querying the intrinsic size of custom content.
@Composable
internal fun AdaptiveActionRow(
    labelLength: Int,
    trailing: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
    leadingWidth: Dp = 0.dp,
    spacing: Dp = 12.dp,
    minInlineChars: Int = 5,
    label: @Composable RowScope.() -> Unit,
) {
    if (trailing == null) {
        Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, content = label)
        return
    }
    Layout(
        modifier = modifier.fillMaxWidth(),
        content = {
            Row(verticalAlignment = Alignment.CenterVertically, content = label)
            Row(verticalAlignment = Alignment.CenterVertically) { trailing() }
        },
    ) { children, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val action = children[1].measure(loose)
        val gap = spacing.roundToPx()
        // Subtracting from Infinity would produce an unrepresentable finite bound.
        val available = if (constraints.hasBoundedWidth) {
            (constraints.maxWidth - action.width - gap).coerceAtLeast(0)
        } else Constraints.Infinity
        val verticalGap = 6.dp.roundToPx()
        val minCharacters = if (action.width > 56.dp.roundToPx()) minInlineChars else 2
        val minLabel = minOf(labelLength, minCharacters) * 14.sp.toPx()
        val spaceAbove = if (constraints.hasBoundedHeight) {
            constraints.maxHeight - action.height - verticalGap
        } else Constraints.Infinity
        val stack = available < leadingWidth.roundToPx() + minLabel && spaceAbove >= 24.sp.roundToPx()
        val title = children[0].measure(
            if (stack) loose.copy(maxHeight = spaceAbove) else loose.copy(maxWidth = available),
        )
        val width = constraints.constrainWidth(
            if (stack) maxOf(title.width, action.width) else title.width + gap + action.width,
        )
        val height = constraints.constrainHeight(
            if (stack) title.height + verticalGap + action.height else maxOf(title.height, action.height),
        )
        layout(width, height) {
            title.placeRelative(0, if (stack) 0 else (height - title.height) / 2)
            val actionY = if (stack) title.height + verticalGap else (height - action.height) / 2
            action.placeRelative(width - action.width, actionY)
        }
    }
}
