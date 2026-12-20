// SPDX-License-Identifier: GPL-3.0-or-later
package top.lanrhyme.reve.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun ReveButton(onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Button(onClick = onClick, modifier = modifier, shape = ReveTheme.current.cardShape) {
        content()
    }
}

@Composable
fun ReveSwitch(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        colors = SwitchDefaults.colors(
            uncheckedTrackColor = colors.surfaceVariant,
            uncheckedBorderColor = colors.outlineVariant,
            uncheckedThumbColor = colors.onSurfaceVariant,
        ),
    )
}

@Composable
fun ReveSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
) {
    Slider(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        valueRange = valueRange,
        colors = SliderDefaults.colors(inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant),
    )
}

/** A single selection with a sliding highlight. Empty lists have no active item. */
@Composable
fun ReveSegmentedBar(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (labels.isEmpty()) return
    val style = ReveTheme.current
    val colors = MaterialTheme.colorScheme
    val selected = selectedIndex.coerceIn(labels.indices)
    val position by animateFloatAsState(
        targetValue = selected.toFloat(),
        animationSpec = tween(style.motion.durationMillis),
        label = "Segment",
    )
    BoxWithConstraints(
        modifier.fillMaxWidth().clip(CircleShape).background(colors.surfaceVariant).padding(4.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        val slot = maxWidth / labels.size
        Box(Modifier.matchParentSize()) {
            Box(
                Modifier.offset(x = slot * position).width(slot).fillMaxHeight()
                    .background(colors.surface, CircleShape),
            )
        }
        Row(Modifier.fillMaxWidth().selectableGroup()) {
            labels.forEachIndexed { index, text ->
                Box(
                    Modifier.weight(1f).defaultMinSize(minHeight = 40.dp).clip(CircleShape)
                        .selectable(selected == index, role = Role.RadioButton) { onSelect(index) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (index == selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (index == selected) colors.primary else colors.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
