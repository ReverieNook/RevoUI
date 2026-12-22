// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from ReveriePaint ui/painting/{brush/BrushDynamicCurveEditor,layers/LayerCurvesGraph}.kt
package top.reverienook.revo.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path

/** Drawing and hit testing share the same bottom-left origin, including padding on all four sides. */
internal class CurvePlot(val width: Float, val height: Float, val inset: Float) {
    val valid get() = width > 0f && height > 0f
    fun screen(x: Float, y: Float) = Offset(inset + x * width, inset + (1f - y) * height)
    fun value(p: Offset) = Offset(
        ((p.x - inset) / width).coerceIn(0f, 1f),
        (1f - (p.y - inset) / height).coerceIn(0f, 1f),
    )

    fun nearest(points: List<Offset>, position: Offset, radius: Float): Int {
        var hit = -1
        var distance = radius * radius
        points.forEachIndexed { i, point ->
            val d = (position - screen(point.x, point.y)).getDistanceSquared()
            if (d <= distance) {
                hit = i
                distance = d
            }
        }
        return hit
    }

    fun sample(steps: Int, evaluate: (Float) -> Float) = Path().apply {
        for (i in 0..steps) {
            val x = i.toFloat() / steps
            val y = evaluate(x).takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: x
            val p = screen(x, y)
            if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
        }
    }

    // Harmonic-mean tangents keep each segment monotone, including plateaus and sharp peaks.
    fun smooth(points: List<Offset>): Path {
        fun slope(i: Int): Float {
            val d = points[i + 1] - points[i]
            return if (d.x > 0.000001f) d.y / d.x else 0f
        }
        fun tangent(i: Int): Float {
            if (i == 0) return slope(0)
            if (i == points.lastIndex) return slope(i - 1)
            val a = slope(i - 1)
            val b = slope(i)
            return if (a * b <= 0f) 0f else 2f * a * b / (a + b)
        }
        return Path().apply {
            val start = screen(points.first().x, points.first().y)
            moveTo(start.x, start.y)
            for (i in 1..points.lastIndex) {
                val a = points[i - 1]
                val b = points[i]
                val dx = (b.x - a.x) / 3f
                val c1 = screen(a.x + dx, a.y + dx * tangent(i - 1))
                val c2 = screen(b.x - dx, b.y - dx * tangent(i))
                val end = screen(b.x, b.y)
                cubicTo(c1.x, c1.y, c2.x, c2.y, end.x, end.y)
            }
        }
    }
}

internal fun List<Offset>.validCurve() = size >= 2 && indices.all { i ->
    val p = this[i]
    p.x in 0f..1f && p.y in 0f..1f && (i == 0 || this[i - 1].x <= p.x)
}

internal fun List<Offset>.insertionIndex(p: Offset, spacing: Float): Int {
    val index = indexOfFirst { it.x >= p.x }
    if (index <= 0 || this[index - 1].x + spacing > this[index].x - spacing) return -1
    return index
}

internal fun List<Offset>.movePoint(index: Int, p: Offset, spacing: Float): Offset {
    val x = when (index) {
        0 -> 0f
        lastIndex -> 1f
        else -> {
            val left = this[index - 1].x + spacing
            val right = this[index + 1].x - spacing
            // Imported presets can be denser than the minimum spacing for new points.
            if (left <= right) p.x.coerceIn(left, right) else this[index].x
        }
    }
    return Offset(x, p.y.coerceIn(0f, 1f))
}
