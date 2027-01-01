// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember

/**
 * Only a change of selection on the same geometry travels. Edits, including an insert or
 * a final pointer sample delivered together with release, move the focus immediately.
 * A change to another selection while travelling retains the current spring velocity.
 */
@Composable
internal fun <T> rememberEditorFocus(
    items: List<T>,
    selected: Int,
    enabled: Boolean,
    coordinate: (T) -> Float,
): State<Float>? {
    val x = items.getOrNull(selected)?.let(coordinate)?.takeIf { it.isFinite() } ?: return null
    val previous = remember { EditorSelection(items, selected) }
    val travel = remember(selected, x, items) { selected != previous.index && previous.items == items }
    SideEffect {
        previous.items = items
        previous.index = selected
    }
    return rememberRevoPosition(x, tracking = !enabled || !travel, durationMillis = 260, label = "editorFocus")
}

private class EditorSelection<T>(var items: List<T>, var index: Int)
