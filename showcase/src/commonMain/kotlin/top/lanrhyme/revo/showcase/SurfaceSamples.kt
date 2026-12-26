// SPDX-License-Identifier: GPL-3.0-or-later
package top.lanrhyme.revo.showcase

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.stringResource
import top.lanrhyme.revo.showcase.resources.*
import top.reverienook.revo.ui.*
import kotlin.math.roundToInt

@Composable
internal fun GlassBorderSample() {
    var width by rememberSaveable { mutableFloatStateOf(0.75f) }
    var strength by rememberSaveable { mutableFloatStateOf(1f) }
    val shape = RevoTheme.current.smoothCardShape
    val colors = RevoTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            Modifier.fillMaxWidth().height(84.dp).liquidJelly(4.dp, shape)
                .background(colors.accent).glassBorder(shape, width.dp, strength),
            contentAlignment = Alignment.Center,
        ) {
            Text(stringResource(Res.string.glass_drag), color = colors.onAccent, fontSize = 14.sp)
        }
        RevoSettingSlider(
            stringResource(Res.string.rim_width), width, "${(width * 100).roundToInt() / 100f} dp",
            { width = it }, valueRange = 0.25f..4f,
        )
        RevoSettingSlider(
            stringResource(Res.string.rim_strength), strength,
            stringResource(Res.string.progress_value, (strength * 100).roundToInt()),
            { strength = it }, valueRange = 0f..2f,
        )
    }
}

@Composable
internal fun JellySample() {
    val shape = RevoTheme.current.smoothCardShape
    Box(
        Modifier.fillMaxWidth(0.84f).height(86.dp).liquidJelly(6.dp, shape)
            .background(RevoTheme.colors.panelHi),
        contentAlignment = Alignment.Center,
    ) {
        Text(stringResource(Res.string.glass_drag))
    }
}

@Composable
internal fun HoverSample() {
    val source = remember { MutableInteractionSource() }
    val shape = RevoTheme.current.smoothCardShape
    val dark = RevoTheme.current.dark
    val colors = RevoTheme.colors
    var strength by rememberSaveable { mutableFloatStateOf(1f) }
    var taps by rememberSaveable { mutableIntStateOf(0) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            Modifier.fillMaxWidth().height(76.dp)
                .clickable(source, indication = null) { taps++ }
                .pressScale(source).clip(shape).background(colors.panelHi)
                .revoHover(intensity = strength)
                .liquidHighlight(source, Color.White, maxAlpha = if (dark) 0.13f else 0.75f, drawBehindContent = !dark)
                .glassBorder(shape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                if (taps == 0) stringResource(Res.string.hover_hint)
                else stringResource(Res.string.catalog_clicks, taps),
                fontSize = 14.sp, color = colors.text,
            )
        }
        RevoSettingSlider(
            stringResource(Res.string.light_intensity), strength,
            stringResource(Res.string.progress_value, (strength * 100).roundToInt()),
            { strength = it }, valueRange = 0f..2f,
        )
    }
}

@Composable
internal fun HighlightSample() {
    val source = remember { MutableInteractionSource() }
    val shape = RevoTheme.current.smoothCardShape
    val colors = RevoTheme.colors
    var taps by rememberSaveable { mutableIntStateOf(0) }
    Box(
        Modifier.fillMaxWidth(0.85f).height(74.dp)
            .clickable(source, indication = null) { taps++ }
            .pressGrow(source).liquidLean(source).clip(shape)
            .background(colors.accent).liquidHighlight(source, colors.onAccent, maxAlpha = 0.38f),
        contentAlignment = Alignment.Center,
    ) {
        Text(stringResource(Res.string.catalog_clicks, taps), color = colors.onAccent)
    }
}

@Composable
internal fun SheenSample() {
    var pulse by rememberSaveable { mutableIntStateOf(0) }
    val colors = RevoTheme.colors
    Box(
        Modifier.fillMaxWidth(0.82f).height(54.dp).clip(RevoTheme.current.smoothCardShape)
            .background(colors.accent).liquidSheen(pulse).clickable { pulse++ },
        contentAlignment = Alignment.Center,
    ) {
        Text(stringResource(Res.string.catalog_tap), color = colors.onAccent)
    }
}

@Composable
internal fun GlowSample() {
    var value by rememberSaveable { mutableFloatStateOf(0.45f) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            Modifier.fillMaxWidth().height(82.dp).clip(RevoTheme.current.smoothCardShape)
                .background(RevoTheme.colors.bg).revoGlow(intensity = value),
            contentAlignment = Alignment.Center,
        ) { RevoMark() }
        RevoSettingSlider(
            stringResource(Res.string.light_intensity), value,
            stringResource(Res.string.progress_value, (value * 100).roundToInt()), { value = it },
        )
    }
}

@Composable
internal fun ExpandSample() {
    var open by rememberSaveable { mutableStateOf(false) }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        RevoTextButton({ open = !open }) {
            Text(stringResource(Res.string.catalog_reveal))
            RevoChevronIcon(open)
        }
        RevoExpand(open) {
            Landscape(Modifier.padding(top = 8.dp).fillMaxWidth().height(86.dp).clip(RevoTheme.current.smoothCardShape))
        }
    }
}

@Composable
internal fun PanelTransitionSample() {
    var compact by rememberSaveable { mutableStateOf(false) }
    val action = stringResource(if (compact) Res.string.panel_expand else Res.string.panel_collapse)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.weight(1f).height(88.dp), contentAlignment = Alignment.TopCenter) {
            RevoPanelTransition(
                collapsed = compact,
                modifier = Modifier.clip(RevoTheme.current.smoothCardShape).clickable(onClickLabel = action) {
                    compact = !compact
                },
                collapsedContent = { RevoMark() },
            ) {
                Landscape(Modifier.size(172.dp, 84.dp))
            }
        }
        RevoTextButton({ compact = !compact }) { Text(action) }
    }
}

@Composable
internal fun EntranceSample() {
    var replay by rememberSaveable { mutableIntStateOf(0) }
    Row(horizontalArrangement = Arrangement.spacedBy(22.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.revoEdgeEntrance(active = { true }, replayKey = replay)) { RevoMark() }
        RevoTextButton({ replay++ }) { Text(stringResource(Res.string.replay_motion)) }
    }
}
