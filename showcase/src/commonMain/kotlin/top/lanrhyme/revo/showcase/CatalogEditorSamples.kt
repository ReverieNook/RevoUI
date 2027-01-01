// SPDX-License-Identifier: GPL-3.0-or-later
package top.lanrhyme.revo.showcase

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import top.lanrhyme.revo.showcase.resources.*
import top.reverienook.revo.ui.*
import kotlin.math.roundToInt

private fun Color.hex() = "#" + toArgb().toUInt().toString(16).padStart(8, '0').uppercase()

@Composable
internal fun ColorGridSample() {
    val palette = remember {
        val row = swatches.map { it.color } + listOf(Color.White, Color.Black)
        (row + row.take(6).map { it.copy(alpha = 0.58f) } + null).toMutableStateList()
    }
    var index by remember { mutableIntStateOf(2) }
    val add = stringResource(Res.string.catalog_add)
    val accent = RevoTheme.colors.accent
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        RevoColorGrid(
            palette, index, { index = it },
            onEmptyClick = { palette[it] = palette.getOrNull(index) ?: accent; index = it },
            onLongPress = { palette[it] = null; if (it == index) index = -1 },
            description = { palette[it]?.hex() ?: add },
        )
        Caption(stringResource(Res.string.swatches_help))
    }
}

@Composable
internal fun SearchableSelectSample(code: PreviewCode) {
    val labels = listOf(
        Res.string.scene_blue, Res.string.scene_violet, Res.string.scene_lagoon,
        Res.string.scene_rose, Res.string.scene_amber,
    ).map { stringResource(it) }
    val cool = stringResource(Res.string.select_cool)
    val warm = stringResource(Res.string.select_warm)
    val hint = stringResource(Res.string.select_search)
    val clear = stringResource(Res.string.clear_query)
    val empty = stringResource(Res.string.scene_unmatched)
    var index by rememberSaveable { mutableIntStateOf(0) }
    code.bind { searchMenuSnippet(index, labels, cool, warm, hint, clear, empty) }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            stringResource(Res.string.scene_filter), Modifier.weight(1f),
            color = RevoTheme.colors.text, fontSize = 13.sp,
        )
        RevoSearchableSelect(
            labels, index, { index = it }, hint, clear, empty,
            Modifier.widthIn(max = 148.dp), groupLabel = { if (it < 3) cool else warm },
        )
    }
}

@Composable
internal fun SwipeActionSample() {
    var side by remember { mutableStateOf(RevoSwipeSide.Closed) }
    var index by remember { mutableIntStateOf(1) }
    val starred = remember { mutableStateListOf(false, false, false) }
    val star = stringResource(if (starred[index]) Res.string.swipe_unstar else Res.string.swipe_star)
    val colors = RevoTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val next = RevoSwipeOption(
            stringResource(Res.string.swipe_next),
            icon = { Icon(painterResource(Res.drawable.ic_arrow_left), null, Modifier.rotate(180f)) },
        ) { index = (index + 1) % 3 }
        val favorite = RevoSwipeOption(star, icon = { Icon(painterResource(Res.drawable.ic_star), null) }) {
            starred[index] = !starred[index]
        }
        val clear = RevoSwipeOption(
            stringResource(Res.string.reset), destructive = true,
            icon = { Icon(painterResource(Res.drawable.ic_rotate_ccw), null) },
        ) {
            index = 1
            starred.indices.forEach { starred[it] = false }
        }
        RevoSwipeAction(
            side, { side = it }, start = listOf(next, favorite, clear), end = listOf(favorite),
        ) {
            Row(
                Modifier.fillMaxWidth().height(48.dp).background(colors.accent.copy(alpha = 0.12f)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Spacer(Modifier.width(3.dp).height(28.dp).background(colors.accent, RevoSmoothCornerShape(2.dp)))
                Spacer(Modifier.width(7.dp))
                Landscape(
                    Modifier.size(44.dp, 34.dp).clip(RevoSmoothCornerShape(RevoTheme.corners.xs)), sceneCard(index),
                )
                Column(Modifier.padding(start = 8.dp).weight(1f)) {
                    Text(
                        options()[index], color = colors.text, fontSize = 12.sp, lineHeight = 16.sp,
                        fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    Text("100%", color = colors.icon, fontSize = 10.sp, lineHeight = 14.sp)
                }
                if (starred[index]) {
                    Icon(
                        painterResource(Res.drawable.ic_star), null, Modifier.padding(end = 8.dp).size(16.dp),
                        colors.accent,
                    )
                }
            }
        }
        Caption(stringResource(Res.string.swipe_help))
    }
}

@Composable
internal fun ReorderableSample(code: PreviewCode) {
    val order = remember { mutableStateListOf(0, 1, 2) }
    val enabled = remember { mutableStateListOf(true, true, false) }
    val names = options()
    code.bind { reorderSnippet(order, enabled, names) }
    val icons = listOf(Res.drawable.ic_sun, Res.drawable.ic_sunset, Res.drawable.ic_moon)
    val colors = RevoTheme.colors
    val badge = RevoTheme.corners.smoothShape(9.dp)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        RevoReorderable(
            order, key = { it }, onMove = { from, to -> order.add(to, order.removeAt(from)) },
        ) { item, held ->
            val height by rememberRevoPosition(if (held) 1f else 0f, tracking = false, durationMillis = 205)
            val shape = RevoSmoothCornerShape(RevoTheme.corners.sm)
            val lifted = Modifier.shadow(4.dp * height, shape).background(colors.panel.copy(alpha = height), shape)
                .background(colors.accent.copy(alpha = 0.09f * height), shape)
            Row(
                Modifier.fillMaxWidth().height(48.dp).then(lifted),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(Modifier.width(24.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.size(16.dp)) {
                        val ink = lerp(colors.icon.copy(alpha = 0.7f), colors.accent, height)
                        for (row in -1..1) {
                            for (col in -1..1 step 2) {
                                val dot = center + Offset(col * 2.5.dp.toPx(), row * 5.dp.toPx())
                                drawCircle(ink, 1.2.dp.toPx(), dot)
                            }
                        }
                    }
                }
                Box(
                    Modifier.size(32.dp).background(
                        if (enabled[item]) colors.accent.copy(alpha = 0.10f) else colors.panelHi, badge,
                    ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(icons[item]), null, Modifier.size(20.dp),
                        tint = if (enabled[item]) colors.accent else colors.icon,
                    )
                }
                Text(
                    names[item], Modifier.weight(1f), fontSize = 14.sp,
                    color = if (enabled[item]) colors.text else colors.subText,
                    fontWeight = if (enabled[item]) FontWeight.Medium else FontWeight.Normal,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                RevoSwitch(enabled[item], { enabled[item] = it }, Modifier.scale(0.85f))
            }
        }
        Caption(stringResource(Res.string.reorder_help))
    }
}

internal val initialStops = listOf(
    RevoGradientStop(0f, swatches[0].color),
    RevoGradientStop(0.52f, swatches[2].color),
    RevoGradientStop(1f, swatches[3].color),
)

private val stopsSaver = listSaver<List<RevoGradientStop>, Int>(
    save = { stops -> stops.flatMap { listOf(it.position.toBits(), it.color.toArgb()) } },
    restore = { values -> values.chunked(2).map { RevoGradientStop(Float.fromBits(it[0]), Color(it[1])) } },
)

@Composable
internal fun GradientEditorSample(code: PreviewCode) {
    val palette = swatches.map { it.color }
    var selected by rememberSaveable { mutableIntStateOf(1) }
    var stops by rememberSaveable(stateSaver = stopsSaver) { mutableStateOf(initialStops) }
    code.bind { gradientEditorSnippet(stops, selected) }
    var picking by remember { mutableStateOf(false) }
    val colors = RevoTheme.colors
    val shape = RevoTheme.corners.smoothShape(6.dp)
    val stop = stops[selected]
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        RevoGradientEditor(stops, { stops = it }, selected, { selected = it })
        Row(
            Modifier.fillMaxWidth().background(colors.panelHi, RevoSmoothCornerShape(RevoTheme.corners.sm))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                Modifier.weight(1f).clip(shape).clickable { picking = !picking }.padding(2.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Spacer(Modifier.size(24.dp).background(stop.color, shape).border(0.5.dp, colors.hairline, shape))
                Column {
                    Text(
                        "${(stop.position * 100).roundToInt()}%", color = colors.text, fontSize = 12.sp,
                        fontWeight = FontWeight.Medium, lineHeight = 16.sp,
                    )
                    Text(
                        stringResource(Res.string.pick_stop_color), color = colors.accent, fontSize = 10.sp,
                        lineHeight = 14.sp,
                    )
                }
            }
            Text(
                stringResource(Res.string.reverse_stops),
                Modifier.clip(shape).background(colors.panel).clickable {
                    stops = stops.asReversed().map { it.copy(position = 1f - it.position) }
                    selected = stops.lastIndex - selected
                }.padding(horizontal = 8.dp, vertical = 5.dp),
                color = colors.text, fontSize = 11.sp, fontWeight = FontWeight.Medium, lineHeight = 15.sp,
            )
            val deletable = selected in 1 until stops.lastIndex
            Text(
                stringResource(Res.string.delete_stop),
                Modifier.clip(shape).background(if (deletable) colors.error.copy(alpha = 0.14f) else colors.panel)
                    .clickable(enabled = deletable) {
                        stops = stops.toMutableList().also { it.removeAt(selected) }
                        selected--
                    }.padding(horizontal = 8.dp, vertical = 5.dp),
                color = if (deletable) lerp(colors.text, colors.error, 0.7f) else colors.subText,
                fontSize = 11.sp, fontWeight = FontWeight.Medium, lineHeight = 15.sp,
            )
        }
        RevoExpand(picking) {
            RevoColorGrid(
                palette, palette.indexOf(stop.color), { index ->
                    stops = stops.toMutableList().also { it[selected] = it[selected].copy(color = palette[index]) }
                },
                columns = 6, description = { palette[it].hex() },
            )
        }
        Caption(stringResource(Res.string.gradient_help))
    }
}

@Composable
internal fun KeycapSample(code: PreviewCode) {
    var mode by rememberSaveable { mutableIntStateOf(0) }
    val hint = stringResource(Res.string.record_state)
    val modes = listOf(Res.string.key_ready, Res.string.key_record, Res.string.key_conflict).map { stringResource(it) }
    code.bind { keycapSnippet(mode, hint, modes) }
    val colors = RevoTheme.colors
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            Modifier.fillMaxWidth().clip(RevoSmoothCornerShape(RevoTheme.corners.sm))
                .revoHover().clickable { mode = (mode + 1) % 3 }.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(Res.string.save_as), Modifier.weight(1f), color = colors.text,
                fontSize = 12.sp, lineHeight = 16.sp,
            )
            RevoKeycap(
                when (mode) {
                    1 -> emptyList()
                    2 -> listOf("Ctrl", "Z")
                    else -> listOf("Ctrl", "Shift", "S")
                },
                recording = mode == 1, placeholder = hint, conflict = mode == 2,
            )
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(Res.string.undo), Modifier.weight(1f), color = colors.text,
                fontSize = 12.sp, lineHeight = 16.sp,
            )
            RevoKeycap(listOf("Ctrl", "Z"))
        }
        Spacer(Modifier.height(8.dp))
        RevoChoiceGroup(modes, mode, { mode = it })
    }
}

@Composable
internal fun CompareSliderSample() {
    var split by remember { mutableFloatStateOf(0.48f) }
    RevoCompareSlider(
        split, { split = it },
        before = { Landscape(Modifier.fillMaxSize(), sceneCard(0)) },
        after = { Landscape(Modifier.fillMaxSize(), sceneCard(2)) },
    )
}
