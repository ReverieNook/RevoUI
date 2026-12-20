// SPDX-License-Identifier: GPL-3.0-or-later
package top.lanrhyme.reve.showcase

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import top.lanrhyme.reve.showcase.resources.*
import top.lanrhyme.reve.ui.*
import kotlin.math.roundToInt

private data class Swatch(val name: StringResource, val color: Color) {
    val hex = "#" + color.toArgb().toUInt().toString(16).takeLast(6).uppercase()
}

private val swatches = listOf(
    Swatch(Res.string.blue, Color(0xFF879ED1)),
    Swatch(Res.string.violet, Color(0xFFA38BC8)),
    Swatch(Res.string.rose, Color(0xFFD58E9E)),
    Swatch(Res.string.amber, Color(0xFFE0A06F)),
    Swatch(Res.string.sage, Color(0xFF8BA887)),
    Swatch(Res.string.lagoon, Color(0xFF61A7AD)),
)

@Composable
fun ReveShowcase(onDarkModeChange: (Boolean) -> Unit = {}) {
    var dark by rememberSaveable { mutableStateOf(false) }
    var selected by rememberSaveable { mutableIntStateOf(0) }
    var radius by rememberSaveable { mutableIntStateOf(18) }
    var motion by rememberSaveable { mutableStateOf(ReveMotion.Smooth) }
    val current = swatches[selected]
    LaunchedEffect(dark) { onDarkModeChange(dark) }

    ReveTheme(ReveStyle(dark, current.color, radius.dp, motion)) {
        BoxWithConstraints(
            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).safeDrawingPadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            val wide = maxWidth >= 780.dp
            val inset = if (wide) 36.dp else 20.dp
            Column(
                Modifier.widthIn(max = 1000.dp).fillMaxWidth()
                    .verticalScroll(rememberScrollState()).padding(inset),
            ) {
                Header {
                    dark = false
                    selected = 0
                    radius = 18
                    motion = ReveMotion.Smooth
                }
                Spacer(Modifier.height(if (wide) 32.dp else 18.dp))

                val appearance: @Composable () -> Unit = {
                    AppearancePanel(
                        selected = selected,
                        onSelect = { selected = it },
                        onDarkChange = { dark = it },
                        onRadiusChange = { radius = it },
                        onMotionChange = { motion = it },
                    )
                }
                val preview: @Composable () -> Unit = {
                    PreviewPanel(current, wide) { selected = (selected + 1) % swatches.size }
                }
                if (wide) {
                    Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                        Column(Modifier.weight(1f)) { appearance() }
                        Column(Modifier.weight(1.12f)) { preview() }
                    }
                } else {
                    preview()
                    Spacer(Modifier.height(24.dp))
                    appearance()
                }
            }
        }
    }
}

@Composable
private fun Header(onReset: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        ReveMark()
        Spacer(Modifier.width(12.dp))
        Text(
            stringResource(Res.string.brand),
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.8).sp,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onReset) {
            ResetGlyph()
            Spacer(Modifier.width(8.dp))
            Text(stringResource(Res.string.reset))
        }
    }
}

@Composable
private fun Panel(title: String, content: @Composable ColumnScope.() -> Unit) {
    Text(
        title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(start = 4.dp, bottom = 12.dp),
    )
    Surface(shape = ReveTheme.current.cardShape, modifier = Modifier.fillMaxWidth()) {
        Column(content = content)
    }
}

@Composable
private fun AppearancePanel(
    selected: Int,
    onSelect: (Int) -> Unit,
    onDarkChange: (Boolean) -> Unit,
    onRadiusChange: (Int) -> Unit,
    onMotionChange: (ReveMotion) -> Unit,
) {
    val style = ReveTheme.current
    val colors = MaterialTheme.colorScheme
    val inset = Modifier.fillMaxWidth().padding(horizontal = 22.dp)
    Panel(stringResource(Res.string.appearance)) {
        Row(
            Modifier.toggleable(style.dark, role = Role.Switch, onValueChange = onDarkChange)
                .then(inset).heightIn(min = 72.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(stringResource(Res.string.dark_mode))
            ReveSwitch(checked = style.dark, onCheckedChange = null)
        }
        HorizontalDivider(inset, color = colors.outlineVariant)
        Column(inset.padding(vertical = 15.dp)) {
            Text(stringResource(Res.string.accent))
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth().selectableGroup(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                swatches.forEachIndexed { index, swatch ->
                    val name = stringResource(swatch.name)
                    val active = index == selected
                    Box(
                        Modifier.weight(1f, fill = false).size(48.dp).clip(CircleShape)
                            .semantics { contentDescription = name }
                            .selectable(active, role = Role.RadioButton) { onSelect(index) },
                        contentAlignment = Alignment.Center,
                    ) {
                        val outline = if (active) Modifier.border(2.dp, colors.primary, CircleShape) else Modifier
                        Box(
                            Modifier.widthIn(max = 42.dp).fillMaxWidth().aspectRatio(1f).then(outline)
                                .padding(5.dp).background(swatch.color, CircleShape),
                        )
                    }
                }
            }
        }
        HorizontalDivider(inset, color = colors.outlineVariant)
        Column(inset.padding(top = 16.dp, bottom = 6.dp)) {
            val label = stringResource(Res.string.radius)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(label)
                Text(
                    stringResource(Res.string.dp_value, style.radius.value.roundToInt()),
                    color = colors.primary,
                    fontWeight = FontWeight.Medium,
                )
            }
            ReveSlider(
                value = style.radius.value,
                onValueChange = { onRadiusChange(it.roundToInt()) },
                valueRange = 0f..32f,
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
            )
        }
        HorizontalDivider(inset, color = colors.outlineVariant)
        Column(inset.padding(top = 16.dp, bottom = 22.dp)) {
            Text(stringResource(Res.string.motion))
            Spacer(Modifier.height(12.dp))
            ReveSegmentedBar(
                labels = listOf(
                    stringResource(Res.string.smooth),
                    stringResource(Res.string.fast),
                    stringResource(Res.string.off),
                ),
                selectedIndex = style.motion.ordinal,
                onSelect = { onMotionChange(ReveMotion.entries[it]) },
            )
        }
    }
}

@Composable
private fun PreviewPanel(swatch: Swatch, wide: Boolean, onNext: () -> Unit) {
    Panel(stringResource(Res.string.preview)) {
        Landscape(Modifier.fillMaxWidth().height(if (wide) 296.dp else 162.dp))
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp).heightIn(min = if (wide) 104.dp else 86.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(swatch.name),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    swatch.hex,
                    modifier = Modifier.padding(top = 3.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            ReveButton(onClick = onNext) { Text(stringResource(Res.string.next_color)) }
        }
    }
}
