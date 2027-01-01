// SPDX-License-Identifier: GPL-3.0-or-later
package top.lanrhyme.revo.showcase

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import top.reverienook.revo.ui.RevoCurveStyle
import top.reverienook.revo.ui.RevoGradientStop
import top.reverienook.revo.ui.RevoHsv
import top.reverienook.revo.ui.RevoHsvShape

// Float.toString round-trips even very close control points and never uses a locale's decimal comma.
internal fun Float.literal(): String = toString().removeSuffix(".0") + "f"

private fun Color.literal() = "Color(0x" + toArgb().toUInt().toString(16).padStart(8, '0').uppercase() + ")"

internal fun String.quoted() = buildString {
    append('"')
    for (c in this@quoted) when (c) {
        '"', '\\', '$' -> append('\\').append(c)
        '\n' -> append("\\n")
        '\r' -> append("\\r")
        '\t' -> append("\\t")
        else -> append(c)
    }
    append('"')
}

internal fun searchMenuSnippet(
    index: Int = 0,
    labels: List<String> = listOf("Blue hour", "After midnight", "Tidal light", "Rose clouds", "Last light"),
    cool: String = "Cool tones",
    warm: String = "Warm tones",
    hint: String = "Search scenes",
    clear: String = "Clear search",
    empty: String = "No matching scenes",
) = """
    var index by remember { mutableIntStateOf($index) }
    val scenes = listOf(${labels.joinToString { it.quoted() }})
    RevoSearchableSelect(
        scenes, index, { index = it },
        ${hint.quoted()}, ${clear.quoted()}, ${empty.quoted()},
        Modifier.widthIn(max = 148.dp),
        groupLabel = { if (it < 3) ${cool.quoted()} else ${warm.quoted()} },
    )
""".trimIndent()

internal fun hsvSnippet(
    hsv: RevoHsv = RevoHsv(218f, 0.65f, 0.9f),
    shape: RevoHsvShape = RevoHsvShape.Square,
    previous: Color = hsv.toColor(),
) = """
    var hsv by remember {
        mutableStateOf(RevoHsv(${hsv.hue.literal()}, ${hsv.saturation.literal()}, ${hsv.value.literal()}))
    }
    var previous by remember { mutableStateOf(${previous.literal()}) }
    val hues = listOf(350, 10, 155)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        RevoHsvPicker(
            value = hsv,
            onValueChange = { hsv = it },
            modifier = Modifier.size(188.dp),
            shape = RevoHsvShape.${shape.name},
            previousColor = previous,
            onInteractionStart = { previous = hsv.toColor() },
        )
        RevoChoiceGroup(
            hues.map { it.toString() + "°" },
            hues.indexOfFirst { hsv.hue == it.toFloat() },
            onSelect = { hsv = hsv.copy(hue = hues[it].toFloat()) },
        )
    }
""".trimIndent()

internal fun curveEditorSnippet(
    points: List<Offset> = initialPoints,
    selected: Int = -1,
    style: RevoCurveStyle = RevoCurveStyle.Response,
): String {
    val rows = points.joinToString(",\n            ") { "Offset(${it.x.literal()}, ${it.y.literal()})" }
    return """
    var points by remember {
        mutableStateOf(listOf(
            $rows,
        ))
    }
    var selected by remember { mutableIntStateOf($selected) }
    RevoCurveEditor(
        points = points,
        onPointsChange = { points = it },
        modifier = Modifier.fillMaxWidth().height(188.dp),
        style = RevoCurveStyle.${style.name},
        selectedIndex = selected,
        onSelectionChange = { selected = it },
    )
    """.trimIndent()
}

internal fun gradientEditorSnippet(
    stops: List<RevoGradientStop> = initialStops,
    selected: Int = 1,
): String {
    val rows = stops.joinToString(",\n            ") {
        "RevoGradientStop(${it.position.literal()}, ${it.color.literal()})"
    }
    return """
    var stops by remember {
        mutableStateOf(listOf(
            $rows,
        ))
    }
    var selected by remember { mutableIntStateOf($selected) }
    RevoGradientEditor(stops, { stops = it }, selected, { selected = it })
    """.trimIndent()
}
