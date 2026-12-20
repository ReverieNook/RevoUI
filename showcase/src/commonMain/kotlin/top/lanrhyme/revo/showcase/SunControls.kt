// SPDX-License-Identifier: GPL-3.0-or-later
package top.lanrhyme.revo.showcase

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.stringResource
import top.lanrhyme.revo.showcase.resources.*
import top.reverienook.revo.ui.*
import kotlin.math.roundToInt

@Composable
internal fun SunControls(state: GalleryState) {
    val card = state.card
    val colors = RevoTheme.colors
    val size = stringResource(Res.string.sun_size)
    val height = stringResource(Res.string.sun_height)
    val style = state.sliderStyle
    val styles = RevoQuickSliderStyle.entries
    Title(Res.string.sun_controls)
    SettingCard(first = true, last = true) {
        Column(Modifier.padding(16.dp)) {
            RevoSegmentedBar(
                labels = styles.map {
                    stringResource(
                        when (it) {
                            RevoQuickSliderStyle.Classic -> Res.string.slider_classic
                            RevoQuickSliderStyle.PillKnob -> Res.string.slider_knob
                            RevoQuickSliderStyle.PillFill -> Res.string.slider_fill
                            RevoQuickSliderStyle.Capy -> Res.string.slider_capy
                        },
                    )
                },
                selectedIndex = style.ordinal,
                onSelect = { state.sliderStyle = styles[it] },
            )
            Row(
                Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(size, Modifier.weight(1f), fontSize = 14.sp, color = colors.text)
                        Readout(card.sunSize)
                    }
                    SunSlider(size, card.sunSize, style, Orientation.Horizontal, card.sun, Modifier.fillMaxWidth()) {
                        state.card = state.card.copy(sunSize = it)
                    }
                    Text(
                        stringResource(if (card.sun) Res.string.quick_hint else Res.string.sun_hidden),
                        color = colors.subText, fontSize = 12.sp,
                    )
                }
                SunSlider(height, card.sunHeight, style, Orientation.Vertical, card.sun, Modifier.height(100.dp)) {
                    state.card = state.card.copy(sunHeight = it)
                }
                Column(Modifier.width(48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(height, fontSize = 14.sp, color = colors.text)
                    Readout(card.sunHeight)
                }
            }
        }
    }
}

@Composable
private fun Readout(percent: Int) {
    Text("$percent%", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = RevoTheme.colors.accent)
}

@Composable
private fun SunSlider(
    label: String,
    percent: Int,
    style: RevoQuickSliderStyle,
    orientation: Orientation,
    enabled: Boolean,
    modifier: Modifier,
    onChange: (Int) -> Unit,
) {
    var expanded by remember(enabled) { mutableStateOf(false) }
    val valueText = "$percent%"
    val update = { value: Float -> onChange((value * 100).roundToInt().coerceIn(0, 100)) }
    Box(modifier) {
        RevoQuickSlider(
            percent / 100f, update, label, valueText,
            modifier = if (orientation == Orientation.Vertical) Modifier.fillMaxHeight() else Modifier.fillMaxWidth(),
            orientation = orientation, style = style, enabled = enabled,
            tapered = orientation == Orientation.Horizontal,
            onClick = { expanded = true },
        )
        RevoSliderFineTunePopup(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            title = label, valueText = valueText, fraction = percent / 100f,
            onFractionChange = update,
            onStep = { increase -> onChange((percent + if (increase) 1 else -1).coerceIn(0, 100)) },
            decreaseLabel = stringResource(Res.string.decrease),
            increaseLabel = stringResource(Res.string.increase),
        ) {
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween, verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                for (value in listOf(25, 50, 75)) {
                    RevoChip("$value%", { onChange(value) }, selected = percent == value, enabled = expanded)
                }
            }
        }
    }
}
