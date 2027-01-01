// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/** Positions are strictly ascending from 0 to 1. End stops stay fixed. */
data class RevoGradientStop(val position: Float, val color: Color)

internal fun List<RevoGradientStop>.validGradient(): Boolean =
    size >= 2 && first().position == 0f && last().position == 1f &&
        indices.all { this[it].color.isSpecified && (it == 0 || this[it - 1].position < this[it].position) }

private const val MinGap = 0.001f

internal fun List<RevoGradientStop>.moveStop(index: Int, position: Float): List<RevoGradientStop> {
    if (!position.isFinite() || index !in 1 until lastIndex) return this
    val min = this[index - 1].position + MinGap
    val max = this[index + 1].position - MinGap
    if (min > max) return this
    val next = position.coerceIn(min, max)
    if (next == this[index].position) return this
    return toMutableList().also { it[index] = this[index].copy(position = next) }
}

/** Sample a new stop in sRGB, matching the horizontal display gradient. */
internal fun List<RevoGradientStop>.insertStop(position: Float): List<RevoGradientStop> {
    val index = indexOfFirst { it.position > position }
    if (index <= 0 || !position.isFinite()) return this
    val a = this[index - 1]
    val b = this[index]
    if (position - a.position < MinGap || b.position - position < MinGap) return this
    val t = (position - a.position) / (b.position - a.position)
    val left = a.color.convert(ColorSpaces.Srgb)
    val right = b.color.convert(left.colorSpace)
    fun mix(x: Float, y: Float) = x * (1f - t) + y * t
    val color = Color(
        mix(left.red, right.red), mix(left.green, right.green),
        mix(left.blue, right.blue), mix(left.alpha, right.alpha),
    )
    return toMutableList().also { it.add(index, RevoGradientStop(position, color)) }
}

/**
 * Tap the ramp to insert, drag a marker to move, double-tap or press Delete to remove an interior stop.
 * Use [onSelectionChange] to bind a color picker to the selected stop. Invalid ramps are read-only.
 */
@Composable
fun RevoGradientEditor(
    stops: List<RevoGradientStop>,
    onStopsChange: (List<RevoGradientStop>) -> Unit,
    selectedIndex: Int,
    onSelectionChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    maxStops: Int = 16,
    enabled: Boolean = true,
) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val valid = stops.validGradient()
    val active = valid && enabled
    val colors = RevoTheme.colors
    val latest by rememberUpdatedState(stops)
    val change by rememberUpdatedState(onStopsChange)
    val select by rememberUpdatedState(onSelectionChange)
    val trackShape = RevoSmoothCornerShape(RevoTheme.corners.sm)
    val handleRadius = 10.dp
    val trackHeight = 32.dp
    val handleRowHeight = 28.dp
    val motion = RevoTheme.motion
    val pulse = if (active && motion != RevoMotion.Off) rememberBounceImpulse(selectedIndex, motion) else null
    val preview = stops.toList()
    val focus = if (valid) rememberEditorFocus(preview, selectedIndex, active) { it.position } else null
    val ramp = remember(preview) {
        if (valid) Brush.horizontalGradient(*preview.map { it.position to it.color }.toTypedArray()) else null
    }
    fun remove(list: List<RevoGradientStop>, index: Int): Boolean {
        if (index !in 1 until list.lastIndex) return false
        change(list.toMutableList().also { it.removeAt(index) })
        select(index - 1)
        return true
    }
    fun move(position: Float): Boolean {
        val next = stops.moveStop(selectedIndex, position)
        if (next === stops) return false
        change(next)
        return true
    }
    Box(
        modifier.fillMaxWidth().height(trackHeight + handleRowHeight)
            .semantics {
                if (!active) disabled()
                if (valid && selectedIndex in stops.indices) {
                    progressBarRangeInfo = ProgressBarRangeInfo(stops[selectedIndex].position, 0f..1f)
                    if (active && selectedIndex in 1 until stops.lastIndex) setProgress { move(it) }
                }
            }
            .onKeyEvent {
                if (!active || it.type != KeyEventType.KeyDown) return@onKeyEvent false
                val step = if (rtl) -0.01f else 0.01f
                val value = stops.getOrNull(selectedIndex)?.position ?: return@onKeyEvent false
                when (it.key) {
                    Key.DirectionLeft -> move(value - step)
                    Key.DirectionRight -> move(value + step)
                    Key.Delete, Key.Backspace -> remove(stops, selectedIndex)
                    else -> false
                }
            }
            .focusable(active)
            .pointerInput(active, rtl, maxStops) {
                if (!active) return@pointerInput
                val pad = handleRadius.toPx()
                var tapIndex = -1
                var tapTime = 0L
                awaitEachGesture {
                    val down = awaitFirstDown()
                    // The ramp fills the width. The handle centers travel between the two radii.
                    val travel = size.width - 2 * pad
                    if (travel <= 0f) return@awaitEachGesture
                    fun logicalX(x: Float) = if (rtl) size.width - x else x
                    val x = logicalX(down.position.x)
                    val start = x / size.width
                    var list = latest
                    val inTrack = down.position.y < trackHeight.toPx()
                    val nearest = list.indices.minBy { abs(pad + list[it].position * travel - x) }
                    val hit = !inTrack && abs(pad + list[nearest].position * travel - x) <= 28.dp.toPx()
                    if (!inTrack && !hit) return@awaitEachGesture
                    var dragging = false
                    while (true) {
                        val pointer = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        if (pointer.isConsumed) break
                        val delta = pointer.position - down.position
                        if (!dragging && delta.getDistance() > viewConfiguration.touchSlop) {
                            if (!hit || abs(delta.y) > abs(delta.x)) break
                            dragging = true
                            tapIndex = -1
                            select(nearest)
                        }
                        if (dragging) {
                            pointer.consume()
                            val next = list.moveStop(nearest, (logicalX(pointer.position.x) - pad) / travel)
                            if (next !== list) {
                                list = next
                                change(next)
                            }
                        } else if (!pointer.pressed) {
                            pointer.consume()
                            if (hit) {
                                val doubleTap = tapIndex == nearest &&
                                    pointer.uptimeMillis - tapTime <= viewConfiguration.doubleTapTimeoutMillis
                                if (doubleTap && remove(list, nearest)) {
                                    tapIndex = -1
                                } else {
                                    select(nearest)
                                    tapIndex = nearest
                                    tapTime = pointer.uptimeMillis
                                }
                            } else if (list.size < maxStops) {
                                tapIndex = -1
                                val next = list.insertStop(start)
                                if (next !== list) {
                                    change(next)
                                    select(next.indexOfFirst { it.position == start })
                                }
                            }
                        }
                        if (!pointer.pressed) break
                    }
                }
            },
    ) {
        Box(
            Modifier.fillMaxWidth().height(trackHeight)
                .clip(trackShape).border(0.75.dp, colors.hairline, trackShape).alphaGrid()
                .graphicsLayer { scaleX = if (rtl) -1f else 1f }
                .then(if (ramp == null) Modifier else Modifier.background(ramp)),
        )
        if (valid) Canvas(Modifier.matchParentSize()) {
            val pad = handleRadius.toPx()
            if (size.width <= pad * 2) return@Canvas
            val centerY = (trackHeight + handleRowHeight / 2).toPx()
            fun centerX(position: Float) = pad + (size.width - 2 * pad) * if (rtl) 1f - position else position
            val activeCenter = focus?.value?.coerceIn(0f, 1f)?.let { Offset(centerX(it), centerY) }
            if (activeCenter != null) {
                // The stem and rim move together behind the samples. Neither touches the ramp.
                val lift = pulse?.value?.coerceIn(-1f, 1f) ?: 0f
                val radius = pad * (1f - 0.16f * lift).coerceAtLeast(0.95f)
                drawLine(
                    colors.accent, Offset(activeCenter.x, trackHeight.toPx()),
                    Offset(activeCenter.x, centerY - radius + 1.dp.toPx()), strokeWidth = 2.dp.toPx(),
                )
                drawCircle(colors.accent, radius - 1.dp.toPx(), activeCenter, style = Stroke(2.dp.toPx()))
            }
            fun marker(index: Int) {
                val stop = stops[index]
                val point = Offset(centerX(stop.position), centerY)
                val selected = index == selectedIndex
                val radius = 8.dp.toPx()
                drawCircle(colors.panel, radius, point)
                val stroke = 1.dp.toPx()
                if (!selected) {
                    drawCircle(colors.icon.copy(alpha = 0.45f), radius - stroke / 2, point, style = Stroke(stroke))
                }
                val core = (if (selected) 6.5.dp else 5.5.dp).toPx()
                drawCircle(stop.color, core, point)
                drawCircle(colors.hairline, core, point, style = Stroke(0.5.dp.toPx()))
            }
            for (index in stops.indices) if (index != selectedIndex) marker(index)
            if (selectedIndex in stops.indices) marker(selectedIndex)
        }
    }
}
