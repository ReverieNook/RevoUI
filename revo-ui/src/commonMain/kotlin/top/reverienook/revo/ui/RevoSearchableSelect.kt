// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.*
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal fun matchingOptions(options: List<String>, query: String): List<Int> {
    val term = query.trim()
    return options.indices.filter { options[it].contains(term, ignoreCase = true) }
}

private suspend fun LazyListState.revealMatch(index: Int, motion: RevoMotion) {
    val rows = layoutInfo.visibleItemsInfo
    var row = rows.firstOrNull { it.index == index }
    if (row == null) {
        // A neighbouring row just beyond the viewport has no measured size yet. Expose
        // its edge to measure it, including any group heading, without jumping a page.
        when {
            rows.isEmpty() -> return scrollToItem(index)
            index == rows.last().index + 1 -> scrollBy(1f)
            index == rows.first().index - 1 -> scrollBy(-1f)
            else -> return scrollToItem(index)
        }
        row = layoutInfo.visibleItemsInfo.firstOrNull { it.index == index } ?: return scrollToItem(index)
    }
    val delta = when {
        // A tall group heading may not fit. Keep the clickable label in view.
        row.size > layoutInfo.viewportEndOffset -> row.offset + row.size - layoutInfo.viewportEndOffset
        row.offset < 0 -> row.offset
        row.offset + row.size > layoutInfo.viewportEndOffset -> row.offset + row.size - layoutInfo.viewportEndOffset
        else -> return
    }
    if (motion == RevoMotion.Off) scrollBy(delta.toFloat())
    else animateScrollBy(delta.toFloat(), motion.spatial(210, visibilityThreshold = 0.5f))
}

// Remeasure the same two children when the IME changes the available height. Moving
// the text field to a different part of the composition would restart the IME.
@Composable
private fun SearchMenuContent(content: @Composable () -> Unit) {
    Layout(content = content) { (input, results), bounds ->
        val width = bounds.maxWidth
        val inline = bounds.maxHeight < 112.dp.roundToPx()
        val fieldWidth = if (inline) width / 2 else width
        val field = input.measure(Constraints.fixedWidth(fieldWidth).copy(maxHeight = bounds.maxHeight))
        val resultX = if (inline) field.width else 0
        val resultY = if (inline) 0 else field.height
        val list = results.measure(
            Constraints.fixedWidth(width - resultX).copy(maxHeight = bounds.maxHeight - resultY),
        )
        val height = bounds.constrainHeight(maxOf(field.height, resultY + list.height))
        layout(width, height) {
            field.placeRelative(0, if (inline) (height - field.height) / 2 else 0)
            list.placeRelative(resultX, resultY)
        }
    }
}

@Composable
private fun SearchResults(
    state: LazyListState,
    filtering: Boolean,
    emptyText: String?,
    content: LazyListScope.() -> Unit,
) {
    // For a menu opening upwards, shrinking the list moves the search field out
    // from under the pointer. Keep its measured height, subject to the host's IME bounds.
    var height by remember { mutableIntStateOf(0) }
    val slot = if (!filtering) Modifier.onSizeChanged { height = it.height }
    else if (height > 0) Modifier.height(with(LocalDensity.current) { height.toDp() }) else Modifier
    Box(Modifier.fillMaxWidth().padding(top = 4.dp).heightIn(max = 264.dp)) {
        LazyColumn(Modifier.fillMaxWidth().then(slot), state = state, content = content)
        if (emptyText != null) {
            Text(
                emptyText,
                Modifier.align(Alignment.Center).revoEdgeEntrance(
                    active = { true }, distance = 5.dp, initialScale = 1f,
                ).padding(horizontal = 16.dp),
                color = RevoTheme.colors.icon, fontSize = 13.sp,
            )
        }
    }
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
            verticalPadding = 6.dp, scrollContent = false, avoidIme = true,
        ) {
            var query by remember { mutableStateOf("") }
            // Keep the item count, keys and row lookups on the same result set during removal animations.
            val matches = remember(options) { derivedStateOf { matchingOptions(options, query) } }.value
            var cursor by remember(matches, query, selectedIndex) {
                mutableIntStateOf(if (query.isBlank()) matches.indexOf(selectedIndex).coerceAtLeast(0) else 0)
            }
            val focus = remember { FocusRequester() }
            val list = rememberLazyListState()
            val theme = RevoTheme.colors
            val motion = RevoTheme.motion
            fun choose(index: Int?) {
                if (!expanded || !enabled || index == null) return
                close()
                if (index != selectedIndex) onSelect(index)
            }
            LaunchedEffect(expanded) { if (expanded) focus.requestFocus() }
            val viewport by remember(list) { derivedStateOf { list.layoutInfo.viewportEndOffset } }
            LaunchedEffect(expanded, cursor, query, matches, viewport, motion) {
                if (!expanded || viewport <= 0 || cursor !in matches.indices) return@LaunchedEffect
                // Scrolling can synchronously remeasure the lazy list. Let the previous
                // highlight finish applying to its row before measuring another one.
                withFrameNanos { }
                list.revealMatch(cursor, motion)
            }
            SearchMenuContent {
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
                SearchResults(list, query.isNotBlank(), emptyText.takeIf { matches.isEmpty() }) {
                    items(matches.size, key = { matches[it] }) { row ->
                        val index = matches[row]
                        val group = groupLabel?.invoke(index)
                        val placement = if (motion == RevoMotion.Off) Modifier else {
                            Modifier.animateItem(motion.effects(115), motion.spatial(240), motion.effects(95))
                        }
                        Column(placement) {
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
}
