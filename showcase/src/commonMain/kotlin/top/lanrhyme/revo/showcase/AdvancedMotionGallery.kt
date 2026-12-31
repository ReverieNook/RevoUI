// SPDX-License-Identifier: GPL-3.0-or-later
package top.lanrhyme.revo.showcase

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import top.lanrhyme.revo.showcase.resources.*
import top.reverienook.revo.ui.*

// The preview, copied example and linked curve must describe the same motion.
internal const val DemoTrailHeadMillis = 200
internal const val DemoTrailTailMillis = 385
internal const val DemoPlacementMillis = 320
internal const val DemoResizeMillis = 280

@Composable
internal fun AdvancedMotionGallery(wide: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        for (pair in advancedMotions.chunked(if (wide) 2 else 1)) {
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                val left = remember { mutableIntStateOf(0) }
                val right = remember { mutableIntStateOf(0) }
                pair.forEachIndexed { index, entry ->
                    val preview = when {
                        !wide -> Modifier
                        index == 0 -> Modifier.pairHeight(left, right)
                        else -> Modifier.pairHeight(right, left)
                    }
                    AdvancedMotionCard(entry, Modifier.weight(1f), preview)
                }
            }
        }
    }
}

@Composable
internal fun AdvancedMotionCard(entry: Component, modifier: Modifier = Modifier, preview: Modifier = Modifier) {
    var value by rememberSaveable(entry) { mutableIntStateOf(0) }
    var order by rememberSaveable(entry) { mutableStateOf(swatches.indices.toList().toIntArray()) }
    fun reset() {
        value = 0
        order = swatches.indices.toList().toIntArray()
    }
    RevoSettingCard(modifier) {
        ApiHeader(entry, onReset = ::reset) { advancedMotionSnippet(entry, value, order.toList()) }
        Column(
            preview.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (entry) {
                Component.Trail -> {
                    TrailStops(value) { value = it }
                    DemoAction(Res.string.trail_try, Res.string.trail_skip) { value = if (value < 2) 4 else 0 }
                }
                Component.Swap -> {
                    fun next() { value = (value + 1) % 3 }
                    SkySwap(value, ::next)
                    DemoAction(Res.string.swap_try, Res.string.scene_next, ::next)
                }
                Component.Placement -> {
                    ColorOrder(order) { id ->
                        if (id != order.first()) order = (listOf(id) + order.filterNot { it == id }).toIntArray()
                    }
                    DemoAction(Res.string.placement_try, Res.string.placement_reverse) { order = order.reversedArray() }
                }
                Component.TraceBorder -> {
                    ToolChoice(value) { value = it }
                    DemoAction(Res.string.trace_border_try, Res.string.trace_next) { value = (value + 1) % 3 }
                }
                Component.Resize -> {
                    val action = if (value == 1) Res.string.panel_collapse else Res.string.panel_expand
                    fun toggle() { value = 1 - value }
                    GlassTools(value == 1, stringResource(action), ::toggle)
                    DemoAction(Res.string.resize_try, action, ::toggle)
                }
                Component.Shake -> {
                    ShortcutPreview(value)
                    Row(
                        Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RevoTextButton(::reset, enabled = value != 0) { Text(stringResource(Res.string.reset)) }
                        RevoTextButton({ value++ }, primary = true) {
                            Text(stringResource(if (value == 0) Res.string.shake_reject else Res.string.shake_retry))
                        }
                    }
                }
                else -> error("Missing motion preview for $entry")
            }
        }
    }
}

@Composable
private fun DemoAction(hint: StringResource, action: StringResource, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(hint), Modifier.weight(1f), color = catalogCaptionColor(),
            fontSize = 13.sp, lineHeight = 18.sp,
        )
        RevoTextButton(onClick) { Text(stringResource(action)) }
    }
}

@Composable
private fun TrailStops(stop: Int, onSelect: (Int) -> Unit) {
    val colors = RevoTheme.colors
    val trail = rememberRevoTrail(stop.toFloat(), headMillis = DemoTrailHeadMillis, tailMillis = DemoTrailTailMillis)
    Row(
        Modifier.fillMaxWidth().height(88.dp).selectableGroup()
            .background(colors.panelHi, RevoSmoothCornerShape(RevoTheme.corners.md))
            .drawBehind {
                val step = size.width / 5
                fun point(slot: Float): Offset {
                    val x = (slot + 0.5f) * step
                    return Offset(if (layoutDirection == LayoutDirection.Rtl) size.width - x else x, center.y)
                }
                drawLine(colors.hairline, point(0f), point(4f), 2.dp.toPx())
                repeat(5) { drawCircle(colors.subText.copy(alpha = 0.46f), 4.dp.toPx(), point(it.toFloat())) }
                drawLine(colors.accent, point(trail.head), point(trail.tail), 24.dp.toPx(), StrokeCap.Round)
                drawCircle(colors.accent, 12.dp.toPx(), point(trail.head))
                drawCircle(colors.onAccent, 4.dp.toPx(), point(trail.center))
            },
    ) {
        repeat(5) { index ->
            val title = stringResource(Res.string.catalog_line, index + 1)
            Box(
                Modifier.weight(1f).fillMaxHeight().semantics { contentDescription = title }
                    .revoHover(shape = RevoSmoothCornerShape(RevoTheme.corners.md))
                    .selectable(stop == index, role = Role.RadioButton) { onSelect(index) },
            )
        }
    }
}

@Composable
private fun SkySwap(sky: Int, next: () -> Unit) {
    val labels = options()
    val colors = RevoTheme.colors
    val icons = listOf(Res.drawable.ic_sun, Res.drawable.ic_sunset, Res.drawable.ic_moon)
    RevoSwap(
        targetState = sky,
        modifier = Modifier.fillMaxWidth().height(88.dp).clip(RevoSmoothCornerShape(RevoTheme.corners.md))
            .clickable(onClickLabel = stringResource(Res.string.scene_next), onClick = next),
        edge = RevoEdge.End, distance = 16.dp, contentAlignment = Alignment.Center,
    ) { index ->
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
            Landscape(Modifier.matchParentSize(), sceneCard(index))
            Row(
                Modifier.padding(14.dp).background(colors.panel.copy(alpha = 0.90f), CircleShape)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(painterResource(icons[index]), null, Modifier.size(18.dp), colors.text)
                Text(labels[index], fontSize = 14.sp, color = colors.text, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun ColorOrder(order: IntArray, onPick: (Int) -> Unit) {
    val shape = RevoSmoothCornerShape(RevoTheme.corners.md)
    Row(
        Modifier.fillMaxWidth().height(88.dp), horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        order.forEach { id ->
            key(id) {
                val swatch = swatches[id]
                val title = stringResource(swatch.name)
                val first = id == order.first()
                Box(
                    Modifier.weight(1f).zIndex(if (first) 1f else 0f)
                        .revoPlacement(durationMillis = DemoPlacementMillis)
                        .height(68.dp).clip(shape).background(swatch.color).glassBorder(shape)
                        .revoHover(color = Color.White).clickable(role = Role.Button) { onPick(id) }
                        .semantics { contentDescription = title },
                    contentAlignment = Alignment.Center,
                ) {
                    Text((id + 1).toString(), color = Color(0xFF202537), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun ToolChoice(tool: Int, onSelect: (Int) -> Unit) {
    val colors = RevoTheme.colors
    val shape = RevoSmoothCornerShape(RevoTheme.corners.md)
    val actions = listOf(
        Res.string.step_edit to Res.drawable.ic_sliders,
        Res.string.step_preview to Res.drawable.ic_image,
        Res.string.step_export to Res.drawable.ic_folder,
    )
    Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        actions.forEachIndexed { index, (name, icon) ->
            val selected = tool == index
            val surface = if (selected) colors.accent.copy(alpha = 0.12f) else colors.panelHi
            Column(
                Modifier.weight(1f).heightIn(min = 88.dp).clip(shape).background(surface)
                    .revoTraceBorder(visible = selected, shape = shape, width = 2.dp)
                    .revoHover().selectable(selected, role = Role.RadioButton) { onSelect(index) }
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
            ) {
                Icon(painterResource(icon), null, Modifier.size(22.dp), if (selected) colors.accent else colors.icon)
                Text(stringResource(name), fontSize = 13.sp, color = colors.text, lineHeight = 18.sp)
            }
        }
    }
}

@Composable
private fun GlassTools(open: Boolean, action: String, onClick: () -> Unit) {
    val icons = listOf(
        Res.drawable.ic_palette, Res.drawable.ic_layers, Res.drawable.ic_shapes,
        Res.drawable.ic_sliders, Res.drawable.ic_image,
    )
    val colors = RevoTheme.colors
    RevoGlassHost(
        Modifier.fillMaxWidth().height(88.dp).clip(RevoSmoothCornerShape(RevoTheme.corners.md)),
        background = { Landscape(Modifier.fillMaxSize(), sceneCard(1)) },
    ) {
        RevoGlassSurface(
            Modifier.align(Alignment.Center).clip(CircleShape).revoHover(shape = CircleShape)
                .clickable(role = Role.Button, onClickLabel = action, onClick = onClick)
                .semantics { contentDescription = action },
            shape = CircleShape,
        ) {
            Box(
                Modifier.revoResize(alignment = Alignment.Center, durationMillis = DemoResizeMillis)
                    .width(if (open) 204.dp else 48.dp).height(48.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(Modifier.requiredWidth(204.dp)) {
                    icons.forEach { resource ->
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            Icon(painterResource(resource), null, Modifier.size(21.dp), colors.text)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShortcutPreview(attempts: Int) {
    val colors = RevoTheme.colors
    val rejected = attempts > 0
    Column(
        Modifier.fillMaxWidth().heightIn(min = 88.dp)
            .revoShake(trigger = attempts.takeIf { it > 0 }, distance = 7.dp)
            .background(
                if (rejected) colors.error.copy(alpha = 0.08f) else colors.panelHi,
                RevoSmoothCornerShape(RevoTheme.corners.md),
            ).padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
    ) {
        RevoKeycap(listOf("Ctrl", "S"))
        val label = if (rejected) Res.string.shake_error else Res.string.shake_try
        Text(
            stringResource(label), fontSize = 13.sp, lineHeight = 18.sp,
            color = if (rejected) colors.error else catalogCaptionColor(),
        )
    }
}
