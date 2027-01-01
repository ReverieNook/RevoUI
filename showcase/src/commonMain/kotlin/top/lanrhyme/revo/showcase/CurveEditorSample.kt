// SPDX-License-Identifier: GPL-3.0-or-later
package top.lanrhyme.revo.showcase

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource
import top.lanrhyme.revo.showcase.resources.*
import top.reverienook.revo.ui.*

internal val initialPoints = listOf(Offset.Zero, Offset(0.3f, 0.15f), Offset(0.7f, 0.85f), Offset(1f, 1f))
private val pointsSaver = listSaver<List<Offset>, Float>(
    save = { points -> points.flatMap { listOf(it.x, it.y) } },
    restore = { values -> values.chunked(2).map { Offset(it[0], it[1]) } },
)

@Composable
internal fun CurveEditorSample(code: PreviewCode) {
    var mode by rememberSaveable { mutableIntStateOf(0) }
    var points by rememberSaveable(mode, stateSaver = pointsSaver) { mutableStateOf(initialPoints) }
    var selected by rememberSaveable(mode) { mutableIntStateOf(-1) }
    val label = stringResource(Res.string.demo_curveeditor)
    val names = listOf(stringResource(Res.string.curve_response), stringResource(Res.string.curve_tone))
    val style = RevoCurveStyle.entries[mode]
    code.bind { curveEditorSnippet(points, selected, style) }
    val colors = RevoTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        RevoSegmentedBar(names, mode, { mode = it })
        RevoCurveEditor(
            points = points,
            onPointsChange = { points = it },
            modifier = Modifier.fillMaxWidth().height(188.dp)
                .background(colors.panelHi, RevoSmoothCornerShape(RevoTheme.corners.md))
                .semantics { contentDescription = label },
            style = style,
            selectedIndex = selected,
            onSelectionChange = { selected = it },
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            val point = points.getOrNull(selected)
            val hint = when (style) {
                RevoCurveStyle.Response -> Res.string.curve_response_hint
                RevoCurveStyle.Tone -> Res.string.curve_tone_hint
            }
            Text(
                if (point == null) stringResource(hint)
                else "${(point.x * 255).roundToInt()} → ${(point.y * 255).roundToInt()}",
                modifier = Modifier.weight(1f), color = colors.subText, fontSize = 12.sp,
            )
            if (style == RevoCurveStyle.Tone && selected in 1 until points.lastIndex) {
                RevoTextButton(onClick = {
                    points = points.filterIndexed { i, _ -> i != selected }
                    selected = -1
                }) { Text(stringResource(Res.string.curve_delete), fontSize = 12.sp) }
            }
            RevoTextButton(onClick = {
                points = initialPoints
                selected = -1
            }) { Text(stringResource(Res.string.reset), fontSize = 12.sp) }
        }
    }
}
