// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from ReveriePaint ui/painting/{brush/BrushDynamicCurveEditor,layers/LayerCurvesGraph}.kt
package top.reverienook.revo.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isFinite
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/** Response uses touch feedback and gesture deletion. Tone leaves deletion to the host. */
enum class RevoCurveStyle { Response, Tone }

/** A non-interactive curve behind the edited channel, with both axes in 0..1. */
class RevoCurveReference(val color: Color, val evaluate: (Float) -> Float)

/**
 * Controlled curve with ascending [points] in the unit square, origin at bottom left.
 * Tap to insert, drag to edit. Endpoints stay on their vertical edges. In Response mode
 * double-tap an interior point or release it 30 dp beyond the editor to remove it.
 * [evaluate] overrides the default smooth interpolation for previews driven by an external model.
 * Pass [selectedIndex] and [onSelectionChange] to control selection (-1 clears it).
 */
@Composable
fun RevoCurveEditor(
    points: List<Offset>,
    onPointsChange: (List<Offset>) -> Unit,
    modifier: Modifier = Modifier,
    style: RevoCurveStyle = RevoCurveStyle.Response,
    color: Color = RevoTheme.colors.accent,
    maxPoints: Int = if (style == RevoCurveStyle.Response) 6 else 256,
    selectedIndex: Int? = null,
    onSelectionChange: (Int) -> Unit = {},
    evaluate: ((Float) -> Float)? = null,
    references: List<RevoCurveReference> = emptyList(),
    enabled: Boolean = true,
) {
    val colors = RevoTheme.colors
    val haptic = LocalHapticFeedback.current
    val current by rememberUpdatedState(points)
    val change by rememberUpdatedState(onPointsChange)
    var selection by remember(style) { mutableIntStateOf(-1) }
    val select by rememberUpdatedState<(Int) -> Unit> { index ->
        selection = index
        onSelectionChange(index)
    }
    val tone = style == RevoCurveStyle.Tone
    val inset = if (tone) 14.dp else 20.dp
    val spacing = if (tone) 1f / 255f else 0.02f
    val gestures = if (!enabled) Modifier.semantics { disabled() } else {
        Modifier.pointerInput(style, maxPoints) {
            val pad = inset.toPx()
            val radius = (if (tone) 32.dp else 36.dp).toPx()
            val margin = 30.dp.toPx()
            var lastTap: Offset? = null
            var lastTime = 0L
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val plot = CurvePlot(size.width - 2 * pad, size.height - 2 * pad, pad)
                // Keep the most recent edit locally, even when several events arrive before recomposition.
                var edited = current
                if (!plot.valid || !edited.validCurve() || !down.position.isFinite) return@awaitEachGesture
                down.consume()
                var index = plot.nearest(edited, down.position, radius)
                val adding = index < 0
                val doubleTap = !tone && index in 1 until edited.lastIndex &&
                    lastTap == edited[index] && down.uptimeMillis - lastTime in 0L..350L
                lastTap = null
                if (doubleTap) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    select(-1)
                    change(edited.toMutableList().apply { removeAt(index) })
                    return@awaitEachGesture
                }
                if (adding) {
                    if (edited.size >= maxPoints) {
                        select(-1)
                        return@awaitEachGesture
                    }
                    val p = plot.value(down.position)
                    if (tone && p.x !in 4f / 255f..251f / 255f) return@awaitEachGesture
                    val point = p.copy(x = p.x.coerceIn(spacing, 1f - spacing))
                    index = edited.insertionIndex(point, spacing)
                    if (index < 0) return@awaitEachGesture
                    val list = edited.toMutableList()
                    list.add(index, point)
                    list[index] = list.movePoint(index, point, spacing)
                    edited = list
                    change(edited)
                }
                select(index)
                if (!tone) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                var moved = false
                while (true) {
                    val event = awaitPointerEvent()
                    val pointer = event.changes.firstOrNull { it.id == down.id } ?: break
                    val p = pointer.position
                    if (pointer.isConsumed || !p.isFinite) break
                    if ((p - down.position).getDistance() > viewConfiguration.touchSlop) moved = true
                    pointer.consume()
                    val outside = p.x < -margin || p.y < -margin ||
                        p.x > size.width + margin || p.y > size.height + margin
                    if (!pointer.pressed && !tone && outside && index in 1 until edited.lastIndex) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        select(-1)
                        change(edited.toMutableList().apply { removeAt(index) })
                        break
                    }
                    // A release may carry the final drag position. A stationary tap only selects.
                    if (p != pointer.previousPosition && (pointer.pressed || moved)) {
                        val point = edited.movePoint(index, plot.value(p), spacing)
                        if (edited[index] != point) {
                            edited = edited.toMutableList().apply { this[index] = point }
                            change(edited)
                        }
                    }
                    if (!pointer.pressed) {
                        if (!adding && !moved && pointer.uptimeMillis - down.uptimeMillis <= 350L) {
                            lastTap = edited[index]
                            lastTime = down.uptimeMillis
                        }
                        break
                    }
                }
            }
        }
    }
    val activeIndex = selectedIndex ?: selection
    val focus = key(style) { rememberEditorFocus(points, activeIndex, enabled) { it.x } }
    val measure = remember { PathMeasure() }
    Spacer(modifier.size(240.dp).then(gestures).drawWithCache {
        val pad = inset.toPx()
        val plot = CurvePlot(size.width - 2 * pad, size.height - 2 * pad, pad)
        if (!plot.valid || !points.validCurve()) return@drawWithCache onDrawBehind {}
        // Sampling can call the host's spline evaluator hundreds of times. A moving halo
        // only reads the cached paths, without resampling any of the channels.
        val referencePaths = references.map { it.color to plot.sample(64, it.evaluate) }
        val referenceStroke = curveStroke(1.2.dp.toPx())
        val stroke = curveStroke(2.5.dp.toPx())
        val path = if (evaluate == null) plot.smooth(points) else plot.sample(100, evaluate)
        val area = if (tone) Path().apply {
            addPath(path)
            lineTo(pad + plot.width, pad + plot.height)
            lineTo(pad, pad + plot.height)
            close()
        } else null
        val shade = if (tone) Brush.verticalGradient(
            listOf(color.copy(alpha = 0.15f), color.copy(alpha = 0.01f)), startY = pad, endY = pad + plot.height,
        ) else null
        val guide = if (tone) PathEffect.dashPathEffect(floatArrayOf(6f, 6f)) else null
        var measured = false
        onDrawBehind {
            drawGrid(plot, colors, guide)
            referencePaths.forEach { (tint, reference) ->
                drawPath(reference, tint, style = referenceStroke)
            }
            if (area != null && shade != null) drawPath(area, shade)
            drawPath(path, color, style = stroke)
            val selected = points.getOrNull(activeIndex)
            if (focus != null && selected != null) {
                val target = plot.screen(selected.x, selected.y)
                val x = pad + plot.width * focus.value.coerceIn(0f, 1f)
                val at = if (abs(x - target.x) < 0.25f) target else {
                    if (!measured) {
                        measure.setPath(path, false)
                        measured = true
                    }
                    measure.atX(x, target)
                }
                drawCircle(color.copy(alpha = if (tone) 0.18f else 0.30f), 10.dp.toPx(), at)
            }
            points.forEachIndexed { i, point ->
                val center = plot.screen(point.x, point.y)
                val active = i == activeIndex
                if (tone) {
                    drawCircle(if (active) color else colors.bg, (if (active) 6.5.dp else 4.5.dp).toPx(), center)
                    drawCircle(if (active) Color.White else color, (if (active) 4.dp else 3.dp).toPx(), center)
                } else {
                    drawCircle(colors.panel, 5.5.dp.toPx(), center)
                    drawCircle(color, 4.dp.toPx(), center)
                }
            }
        }
    })
}

/** Both the sampled and cubic paths have increasing x, even if y changes direction. */
private fun PathMeasure.atX(x: Float, fallback: Offset): Offset {
    var low = 0f
    var high = length
    if (high <= 0f || !high.isFinite()) return fallback
    repeat(15) {
        val distance = (low + high) * 0.5f
        val point = getPosition(distance)
        if (!point.isFinite) return fallback
        if (high - low < 0.25f || point.x == x) return point
        if (point.x < x) low = distance else high = distance
    }
    return getPosition((low + high) * 0.5f)
}

private fun curveStroke(width: Float) = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round)

private fun DrawScope.drawGrid(plot: CurvePlot, colors: RevoColors, guide: PathEffect?) {
    val tone = guide != null
    val grid = if (tone) colors.border.copy(alpha = 0.5f) else colors.text.copy(alpha = 0.10f)
    val lines = if (tone) 1..3 else 0..4
    for (i in lines) {
        val t = i / 4f
        drawLine(grid, plot.screen(t, 0f), plot.screen(t, 1f), 1f)
        drawLine(grid, plot.screen(0f, t), plot.screen(1f, t), 1f)
    }
    if (tone) {
        drawLine(
            colors.subText.copy(alpha = 0.25f), plot.screen(0f, 0f), plot.screen(1f, 1f),
            strokeWidth = 1.2f, pathEffect = guide,
        )
    }
}
