// SPDX-License-Identifier: GPL-3.0-or-later
package top.lanrhyme.revo.showcase

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.stringResource
import top.lanrhyme.revo.showcase.resources.*
import top.reverienook.revo.ui.*

private val hsvSaver = listSaver<RevoHsv, Float>(
    save = { listOf(it.hue, it.saturation, it.value) },
    restore = { RevoHsv(it[0], it[1], it[2]) },
)

@Composable
internal fun HsvPickerSample(code: PreviewCode) {
    var hsv by rememberSaveable(stateSaver = hsvSaver) { mutableStateOf(RevoHsv(218f, 0.65f, 0.90f)) }
    var shape by rememberSaveable { mutableIntStateOf(0) }
    var previous by rememberSaveable(stateSaver = hsvSaver) { mutableStateOf(hsv) }
    code.bind { hsvSnippet(hsv, RevoHsvShape.entries[shape], previous.toColor()) }
    val label = stringResource(Res.string.demo_hsvpicker)
    val names = listOf(Res.string.hsv_square, Res.string.hsv_triangle, Res.string.hsv_circle).map { stringResource(it) }
    val color = hsv.toColor()
    val hex = (color.toArgb() and 0xFFFFFF).toString(16).padStart(6, '0').uppercase()
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        RevoHsvPicker(
            value = hsv,
            onValueChange = { hsv = it },
            modifier = Modifier.size(188.dp).semantics { contentDescription = label },
            shape = RevoHsvShape.entries[shape],
            previousColor = previous.toColor(),
            onInteractionStart = { previous = hsv },
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(20.dp).background(color, CircleShape))
            Text("#$hex", fontFamily = FontFamily.Monospace, fontSize = 13.sp, color = RevoTheme.colors.text)
        }
        val hues = listOf(350, 10, 155)
        RevoChoiceGroup(
            hues.map { "$it°" }, hues.indexOfFirst { hsv.hue == it.toFloat() },
            onSelect = { hsv = hsv.copy(hue = hues[it].toFloat()) },
        )
        RevoSegmentedBar(names, shape, { shape = it })
    }
}
