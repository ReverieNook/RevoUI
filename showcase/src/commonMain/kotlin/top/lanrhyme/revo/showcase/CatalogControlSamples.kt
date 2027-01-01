// SPDX-License-Identifier: GPL-3.0-or-later
package top.lanrhyme.revo.showcase

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import top.lanrhyme.revo.showcase.resources.*
import top.reverienook.revo.ui.*

@Composable
internal fun TooltipSample() {
    var selected by rememberSaveable { mutableIntStateOf(0) }
    var hint by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(hint) {
        if (hint != null) {
            delay(1500)
            hint = null
        }
    }
    val icons = listOf(Res.drawable.ic_sun, Res.drawable.ic_sunset, Res.drawable.ic_moon)
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            options().forEachIndexed { index, name ->
                Box {
                    RevoTooltip(name, enabled = hint == null) {
                        RevoIconToggleButton(name, selected == index, {
                            selected = index
                            hint = if (hint == index) null else index
                        }) {
                            Icon(painterResource(icons[index]), null, Modifier.size(22.dp))
                        }
                    }
                    RevoTooltipPopup(hint == index, name) { hint = null }
                }
            }
        }
        Caption(stringResource(Res.string.tooltip_hint))
    }
}

@Composable
internal fun SelectSample(code: PreviewCode) {
    var format by rememberSaveable { mutableIntStateOf(0) }
    code.bind { Component.Select.sampleAt(format) }
    val label = stringResource(Res.string.split_format)
    RevoSelect(
        listOf("PNG", "JPEG", "WebP"), format, { format = it },
        Modifier.width(188.dp).semantics { contentDescription = label },
    ) {
        Icon(painterResource(Res.drawable.ic_image), null, Modifier.size(19.dp))
    }
}

@Composable
internal fun StepIndicatorSample(code: PreviewCode) {
    val labels = listOf(Res.string.step_edit, Res.string.step_preview, Res.string.step_export)
    var step by rememberSaveable { mutableIntStateOf(1) }
    code.bind { Component.StepIndicator.sampleAt(step) }
    RevoStepIndicator(labels.map { stringResource(it) }, step, onStepClick = { step = it })
}

@Composable
internal fun SplitButtonSample() {
    val formats = listOf("PNG", "JPEG", "WebP")
    var format by rememberSaveable { mutableStateOf(formats.first()) }
    var expanded by remember { mutableStateOf(false) }
    var count by rememberSaveable { mutableIntStateOf(0) }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box {
            RevoSplitButton(
                { count++ }, stringResource(Res.string.split_format), expanded, { expanded = !expanded },
            ) {
                Text(stringResource(Res.string.split_export, format))
            }
            RevoDropdownMenu(expanded, { expanded = false }) {
                for (item in formats) {
                    RevoDropdownMenuItem(item, { format = item; expanded = false }, selected = item == format)
                }
            }
        }
        Caption(stringResource(Res.string.catalog_clicks, count))
    }
}

@Composable
internal fun RatingSample(title: String, code: PreviewCode) {
    var stars by rememberSaveable { mutableIntStateOf(4) }
    code.bind { Component.RatingBar.sampleAt(stars) }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        RevoRatingBar(stars, { stars = it }, Modifier.semantics { contentDescription = title })
        Caption(stringResource(Res.string.rating_score, stars))
    }
}

@Composable
internal fun FilterChipSample(code: PreviewCode) {
    var selected by rememberSaveable { mutableIntStateOf(5) }
    code.bind { filterChipsSnippet(selected) }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options().forEachIndexed { index, name ->
            val bit = 1 shl index
            RevoFilterChip(name, selected and bit != 0, { checked ->
                selected = if (checked) selected or bit else selected and bit.inv()
            })
        }
    }
}

@Composable
internal fun BreadcrumbSample() {
    val path = listOf(
        Res.string.crumb_root, Res.string.crumb_album, Res.string.crumb_collection, Res.string.crumb_series,
        Res.string.dusk,
    ).map { stringResource(it) }
    var depth by rememberSaveable { mutableIntStateOf(path.size) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        RevoBreadcrumbs(
            path.take(depth), { depth = it + 1 }, stringResource(Res.string.crumb_more),
            Modifier.weight(1f, fill = false),
        )
        if (depth < path.size) {
            RevoIconButton(stringResource(Res.string.reset), { depth = path.size }) { tint, size ->
                Icon(painterResource(Res.drawable.ic_rotate_ccw), null, Modifier.size(size), tint)
            }
        }
    }
}

@Composable
internal fun PaginationSample() {
    var page by rememberSaveable { mutableIntStateOf(1) }
    RevoPagination(
        page, 12, { page = it }, stringResource(Res.string.page_previous), stringResource(Res.string.page_next),
    )
}

@Composable
internal fun AvatarSample() {
    Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RevoAvatar("R", size = 36.dp)
        RevoAvatar("UI", tint = RevoTheme.colors.warning)
        RevoAvatar("RN", description = stringResource(Res.string.dusk), size = 56.dp) {
            Landscape(Modifier.fillMaxSize(), sceneCard(1))
        }
    }
}

@Composable
internal fun AvatarGroupSample() {
    val names = options()
    RevoAvatarGroup(count = 8, maxVisible = 5) { index ->
        when (index) {
            1 -> RevoAvatar("M", tint = RevoTheme.colors.warning)
            3 -> RevoAvatar("RN")
            else -> RevoAvatar(names[index % names.size]) {
                Landscape(Modifier.fillMaxSize(), sceneCard(index % names.size))
            }
        }
    }
}

@Composable
internal fun BannerSample() {
    var visible by rememberSaveable { mutableStateOf(true) }
    Box(contentAlignment = Alignment.Center) {
        RevoExpand(visible) {
            RevoBanner(
                stringResource(Res.string.banner_title), message = stringResource(Res.string.banner_message),
                leading = { Icon(painterResource(Res.drawable.ic_check), null, Modifier.size(22.dp)) },
                trailing = {
                    RevoIconButton(stringResource(Res.string.close), { visible = false }) { tint, size ->
                        Icon(painterResource(Res.drawable.ic_x), null, Modifier.size(size), tint)
                    }
                },
            )
        }
        RevoExpand(!visible) {
            RevoTextButton({ visible = true }) { Text(stringResource(Res.string.banner_show)) }
        }
    }
}
