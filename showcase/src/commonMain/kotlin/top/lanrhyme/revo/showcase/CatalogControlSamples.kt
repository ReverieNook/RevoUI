// SPDX-License-Identifier: GPL-3.0-or-later
package top.lanrhyme.revo.showcase

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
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
internal fun BreadcrumbSample(code: PreviewCode) {
    val path = listOf(
        Res.string.crumb_root, Res.string.crumb_album, Res.string.crumb_collection, Res.string.crumb_series,
        Res.string.dusk,
    ).map { stringResource(it) }
    var depth by rememberSaveable { mutableIntStateOf(3) }
    val more = stringResource(Res.string.crumb_more)
    val up = stringResource(Res.string.crumb_up)
    val down = stringResource(Res.string.crumb_down)
    code.bind { breadcrumbSnippet(depth, path, more, up, down) }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        RevoBreadcrumbs(path.take(depth), { depth = it + 1 }, more, Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            RevoTextButton({ depth-- }, enabled = depth > 1) { Text(up) }
            RevoTextButton({ depth++ }, enabled = depth < path.size) { Text(down) }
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
internal fun AvatarGroupSample(code: PreviewCode) {
    val limits = listOf(2, 4, 6)
    var limit by rememberSaveable { mutableIntStateOf(1) }
    var order by rememberSaveable { mutableStateOf(IntArray(9) { it }) }
    code.bind { avatarGroupSnippet(order.toList(), limit) }
    fun swap(slot: Int) {
        order = order.copyOf().apply {
            this[0] = order[slot]
            this[slot] = order[0]
        }
    }
    val labels = options()
    val action = stringResource(Res.string.flight_item_swap)
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        RevoFlightHost {
            @Composable
            fun Member(slot: Int) {
                val id = order[slot]
                val size = if (slot == 0) 52.dp else 36.dp
                val face = Modifier.flightItem(id, slot, durationMillis = DemoFlightMillis, arcHeight = 28.dp)
                Box(
                    Modifier.size(size).clip(CircleShape).revoHover(shape = CircleShape)
                        .clickable(onClickLabel = action, role = Role.Button) { swap(if (slot == 0) 1 else slot) },
                ) {
                    key(id) {
                        if (id < 3) RevoAvatar(labels[id], face, size = size) {
                            Landscape(Modifier.fillMaxSize(), sceneCard(id))
                        } else {
                            val tint = if (id % 2 == 0) RevoTheme.colors.warning else RevoTheme.colors.accent
                            RevoAvatar(('A' + id).toString(), face, size = size, tint = tint)
                        }
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().height(100.dp),
                horizontalArrangement = Arrangement.spacedBy(22.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Member(0)
                RevoAvatarGroup(count = order.size - 1, maxVisible = limits[limit], size = 36.dp) { Member(it + 1) }
            }
        }
        RevoChoiceGroup(limits.map { stringResource(Res.string.avatar_slots, it) }, limit, { limit = it })
        Caption(stringResource(Res.string.avatar_swap_hint))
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
