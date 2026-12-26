// SPDX-License-Identifier: GPL-3.0-or-later
package top.lanrhyme.revo.showcase

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import top.lanrhyme.revo.showcase.resources.*
import top.reverienook.revo.ui.*
import kotlin.math.roundToInt

@Composable
internal fun MenuItemSample() {
    var count by rememberSaveable { mutableIntStateOf(0) }
    RevoMenuItem(stringResource(Res.string.catalog_clicks, count), { count++ }, Modifier.width(108.dp)) {
        Icon(painterResource(Res.drawable.ic_plus), null)
    }
}

@Composable
internal fun RadioRowSample() {
    var selected by rememberSaveable { mutableIntStateOf(0) }
    Column(Modifier.selectableGroup()) {
        options().forEachIndexed { i, name -> RevoRadioRow(name, selected == i, { selected = i }) }
    }
}

@Composable
internal fun FineTuneSample() {
    var open by remember { mutableStateOf(false) }
    var value by rememberSaveable { mutableFloatStateOf(0.5f) }
    val label = stringResource(Res.string.progress_value, (value * 100).roundToInt())
    Box {
        RevoTextButton({ open = true }) {
            Text(stringResource(Res.string.demo_step))
            Text(label)
            RevoChevronIcon(open)
        }
        RevoSliderFineTunePopup(
            open, { open = false }, stringResource(Res.string.sun_size), label, value, { value = it },
            onStep = { up -> value = (value + if (up) 0.01f else -0.01f).coerceIn(0f, 1f) },
            decreaseLabel = stringResource(Res.string.decrease),
            increaseLabel = stringResource(Res.string.increase),
        )
    }
}

@Composable
internal fun DividerSample() {
    var on by rememberSaveable { mutableStateOf(true) }
    Column {
        RevoSectionTitle(stringResource(Res.string.settings_theme))
        RevoDivider()
        RevoSettingRow(stringResource(Res.string.blur)) { RevoSwitch(on, { on = it }) }
    }
}

@Composable
internal fun SettingItemSample() {
    var on by rememberSaveable { mutableStateOf(true) }
    Box(Modifier.background(RevoTheme.colors.bg, RevoTheme.current.smoothCardShape).padding(5.dp)) {
        RevoSettingCard {
            RevoSettingItem(stringResource(Res.string.settings_glass), summary = stringResource(Res.string.glass_hint))
            RevoDivider()
            RevoSettingCheckbox(stringResource(Res.string.blur), on, { on = it })
        }
    }
}

@Composable
internal fun SettingDropdownSample() {
    var index by rememberSaveable { mutableIntStateOf(0) }
    RevoSettingDropdown(stringResource(Res.string.card_palette), options(), index, { index = it })
}

@Composable
internal fun SettingSliderSample() {
    var value by rememberSaveable { mutableFloatStateOf(0.55f) }
    RevoSettingSlider(
        stringResource(Res.string.sun_size), value,
        stringResource(Res.string.progress_value, (value * 100).roundToInt()), { value = it },
    )
}

@Composable
internal fun SettingSegmentSample() {
    var index by rememberSaveable { mutableIntStateOf(1) }
    RevoSettingSegment(stringResource(Res.string.card_palette), options(), index, { index = it })
}

@Composable
internal fun SettingsLayoutSample() {
    var detail by rememberSaveable { mutableStateOf(false) }
    var blur by rememberSaveable { mutableStateOf(true) }
    val title = stringResource(Res.string.settings_glass)
    BoxWithConstraints(Modifier.fillMaxWidth().background(RevoTheme.colors.bg, RevoTheme.current.smoothCardShape)) {
        val wide = maxWidth >= 480.dp
        RevoSettingsLayout(
            wide, detail, Modifier.height(152.dp).padding(10.dp),
            directory = {
                Column {
                    RevoSettingHeader(stringResource(Res.string.settings_theme))
                    RevoSettingNavigation(title, { detail = true }, selected = wide)
                }
            },
            detail = {
                Column {
                    RevoSettingSwitch(stringResource(Res.string.blur), blur, { blur = it })
                    if (!wide) {
                        RevoTextButton({ detail = false }, Modifier.align(Alignment.End)) {
                            Text(stringResource(Res.string.settings_back))
                        }
                    }
                }
            },
        )
    }
}

@Composable
internal fun DialogSample() {
    var open by remember { mutableStateOf(false) }
    RevoButton({ open = true }) { Text(stringResource(Res.string.catalog_alert)) }
    if (open) {
        RevoDialogSurface({ open = false }) {
            RevoSettingHeader(stringResource(Res.string.settings_card))
            Landscape(Modifier.fillMaxWidth().height(112.dp))
            RevoTextButton({ open = false }, Modifier.align(Alignment.End).padding(top = 14.dp)) {
                Text(stringResource(Res.string.close))
            }
        }
    }
}
