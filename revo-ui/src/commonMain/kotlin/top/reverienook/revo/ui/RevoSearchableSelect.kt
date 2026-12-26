// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal fun matchingOptions(options: List<String>, query: String): List<Int> {
    val term = query.trim()
    return options.indices.filter { options[it].contains(term, ignoreCase = true) }
}

/**
 * Filter a long list without changing its indices. [groupLabel] labels contiguous groups.
 * The search stays visible while results scroll. Enter accepts the highlighted match.
 */
@Composable
fun RevoSearchableSelect(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    searchPlaceholder: String,
    clearDescription: String,
    emptyText: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    enabled: Boolean = true,
    groupLabel: ((Int) -> String?)? = null,
) {
    SelectField(
        options, selectedIndex, onSelect, modifier, placeholder, enabled, null, compact = true,
    ) { expanded, width, close ->
        DropdownSurface(
            expanded, close, minWidth = width, maxWidth = width.coerceAtLeast(256.dp),
            verticalPadding = 6.dp, scrollContent = false,
        ) {
            var query by remember { mutableStateOf("") }
            val matches by remember(options) { derivedStateOf { matchingOptions(options, query) } }
            var cursor by remember(matches, query, selectedIndex) {
                mutableIntStateOf(if (query.isBlank()) matches.indexOf(selectedIndex).coerceAtLeast(0) else 0)
            }
            val focus = remember { FocusRequester() }
            val list = rememberLazyListState()
            val theme = RevoTheme.colors
            fun choose(index: Int?) {
                if (!expanded || !enabled || index == null) return
                close()
                if (index != selectedIndex) onSelect(index)
            }
            LaunchedEffect(expanded) { if (expanded) focus.requestFocus() }
            LaunchedEffect(cursor, query, matches) {
                if (matches.isNotEmpty()) {
                    val layout = list.layoutInfo
                    val row = layout.visibleItemsInfo.firstOrNull { it.index == cursor }
                    if (row == null || row.offset < 0 || row.offset + row.size > layout.viewportEndOffset) {
                        list.scrollToItem(cursor)
                    }
                }
            }
            SearchField(
                query, { query = it }, searchPlaceholder, clearDescription,
                Modifier.padding(horizontal = 6.dp).focusRequester(focus).onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (event.key) {
                        Key.DirectionDown -> if (cursor < matches.lastIndex) cursor++
                        Key.DirectionUp -> if (cursor > 0) cursor--
                        Key.Enter, Key.NumPadEnter -> choose(matches.getOrNull(cursor))
                        Key.Escape -> if (query.isNotEmpty()) query = "" else close()
                        else -> return@onPreviewKeyEvent false
                    }
                    true
                },
                enabled = enabled, onSearch = { choose(matches.getOrNull(cursor)) }, compact = true,
            )
            if (matches.isEmpty()) {
                Text(emptyText, Modifier.padding(16.dp), color = theme.icon, fontSize = 13.sp)
            } else {
                LazyColumn(Modifier.padding(top = 4.dp).heightIn(max = 264.dp)) {
                    items(matches.size, key = { matches[it] }) { row ->
                        val index = matches[row]
                        val group = groupLabel?.invoke(index)
                        if (!group.isNullOrBlank() && (row == 0 || groupLabel(matches[row - 1]) != group)) {
                            Text(
                                group, Modifier.padding(start = 16.dp, top = 8.dp, bottom = 3.dp),
                                color = theme.icon, fontSize = 11.sp, lineHeight = 15.sp,
                                fontWeight = FontWeight.Medium, letterSpacing = 0.3.sp,
                            )
                        }
                        DropdownItem(
                            options[index], { choose(index) }, selected = index == selectedIndex,
                            highlighted = row == cursor, compact = true, fontSize = 13.sp,
                        )
                    }
                }
            }
        }
    }
}
