// SPDX-License-Identifier: GPL-3.0-or-later
package top.lanrhyme.revo.showcase

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.stringResource
import top.lanrhyme.revo.showcase.resources.*
import top.reverienook.revo.ui.*

@Composable
internal fun ScrollIndicatorSample() {
    var mode by rememberSaveable { mutableIntStateOf(1) }
    var pinned by rememberSaveable { mutableStateOf(true) }
    val column = rememberScrollState()
    val list = rememberLazyListState()
    val grid = rememberLazyGridState()
    val labels = listOf(Res.string.scroll_column, Res.string.scroll_list, Res.string.scroll_grid)
    val visible = stringResource(Res.string.scroll_visible)
    val colors = RevoTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        RevoSegmentedBar(labels.map { stringResource(it) }, mode, { mode = it })
        Box(Modifier.fillMaxWidth().height(156.dp).clip(RevoTheme.current.smoothCardShape).background(colors.bg)) {
            val viewport = Modifier.fillMaxSize().padding(start = 10.dp, end = 30.dp)
            when (mode) {
                0 -> {
                    Column(viewport.verticalScroll(column)) { repeat(24) { SampleRow(it) } }
                    RevoScrollIndicator(column, Modifier.align(Alignment.TopEnd), alwaysVisible = pinned)
                }
                1 -> {
                    LazyColumn(viewport, state = list) { items(48) { SampleRow(it) } }
                    RevoTopRightScrollIndicator(list, alwaysVisible = pinned)
                }
                else -> {
                    LazyVerticalGrid(GridCells.Fixed(3), viewport, state = grid) {
                        items(60) { index ->
                            Box(
                                Modifier.padding(3.dp).height(46.dp).clip(RevoTheme.corners.smoothShape(8.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Landscape(Modifier.fillMaxSize(), sceneCard(index % 3))
                                RevoBadge((index + 1).toString())
                            }
                        }
                    }
                    RevoTopRightScrollIndicator(grid, alwaysVisible = pinned)
                }
            }
        }
        Text(stringResource(Res.string.scroll_hint), color = colors.subText, fontSize = 12.sp)
        RevoSettingRow(visible) {
            RevoSwitch(pinned, { pinned = it }, Modifier.semantics { contentDescription = visible })
        }
    }
}

@Composable
private fun SampleRow(index: Int) {
    val colors = RevoTheme.colors
    Row(
        Modifier.fillMaxWidth().height(39.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Landscape(Modifier.size(42.dp, 28.dp).clip(RevoTheme.corners.smoothShape(6.dp)), sceneCard(index % 3))
        Text(stringResource(Res.string.catalog_line, index + 1), fontSize = 13.sp, color = colors.text)
    }
}

@Composable
internal fun ScrollContainerSample() {
    RevoSettingsScrollContainer(
        Modifier.fillMaxWidth().height(176.dp).clip(RevoTheme.current.smoothCardShape),
        backgroundColor = RevoTheme.colors.bg, contentPadding = PaddingValues(horizontal = 14.dp),
    ) {
        repeat(16) { SampleRow(it) }
    }
}
