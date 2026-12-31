// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.RangeSlider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

internal fun ClosedFloatingPointRange<Float>.validSliderRange(): Boolean =
    start.isFinite() && endInclusive.isFinite() && endInclusive > start && (endInclusive - start).isFinite()

internal fun ClosedFloatingPointRange<Float>.clampSelection(
    bounds: ClosedFloatingPointRange<Float>,
): ClosedFloatingPointRange<Float> {
    val a = if (start.isFinite()) start.coerceIn(bounds) else bounds.start
    val b = if (endInclusive.isFinite()) endInclusive.coerceIn(bounds) else bounds.endInclusive
    return minOf(a, b)..maxOf(a, b)
}

/**
 * Two independently focusable handles. A reversed selection is sorted and clamped.
 * Empty or non-finite bounds disable input. Set [steps] to the number of stops between endpoints.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RevoRangeSlider(
    value: ClosedFloatingPointRange<Float>,
    onValueChange: (ClosedFloatingPointRange<Float>) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    enabled: Boolean = true,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    val valid = valueRange.validSliderRange()
    val active = valid && enabled
    val bounds = if (valid) valueRange else 0f..1f
    val selection = if (valid) value.clampSelection(bounds) else 0f..0f
    val startSource = remember { MutableInteractionSource() }
    val endSource = remember { MutableInteractionSource() }
    val colors = RevoTheme.colors
    val ink = if (active) colors.accent else colors.subText.copy(alpha = 0.45f)
    val rail = if (active) colors.panelHi else colors.panelHi.copy(alpha = 0.5f)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    var hoverStart by remember { mutableStateOf<Boolean?>(null) }
    var capture by remember { mutableStateOf<RangeCapture?>(null) }
    val startDrag = active && capture?.handle == RangeHandle.Start
    val endDrag = active && capture?.handle == RangeHandle.End
    val span = bounds.endInclusive - bounds.start
    val stops = steps.coerceAtLeast(0)
    val inset = with(LocalDensity.current) { 12.dp.roundToPx() / 2f }
    val start = rememberRevoPosition(
        capture?.heldAt?.takeIf { startDrag } ?: ((selection.start - bounds.start) / span).rangeFraction(stops),
        tracking = startDrag || !active,
        label = "rangeStart",
    )
    val end = rememberRevoPosition(
        capture?.heldAt?.takeIf { endDrag } ?: ((selection.endInclusive - bounds.start) / span).rangeFraction(stops),
        tracking = endDrag || !active,
        label = "rangeEnd",
    )
    val thickness by revoFloat(
        if (startDrag || endDrag) 14f else 13f,
        RevoTheme.motion.spatial(245, bounce = 0.14f), label = "rangeTrackHeight",
    )

    Box(
        modifier.fillMaxWidth().observeMouseHover(active) { point, size ->
            hoverStart = point?.let {
                val x = if (rtl) size.width - it.x else it.x
                x <= inset + (size.width - 2f * inset) * (start.value + end.value) / 2f
            }
        },
        propagateMinConstraints = true,
    ) {
        // Keep keyboard and accessibility actions on the two Material thumbs at the model values.
        RangeSlider(
            value = selection,
            onValueChange = { if (active) onValueChange(it) },
            modifier = Modifier.fillMaxWidth(),
            enabled = active,
            valueRange = bounds,
            steps = stops,
            onValueChangeFinished = onValueChangeFinished,
            startInteractionSource = startSource,
            endInteractionSource = endSource,
            startThumb = { Spacer(Modifier.size(12.dp, 44.dp)) },
            endThumb = { Spacer(Modifier.size(12.dp, 44.dp)) },
            track = {
                val startScale by rangeThumbScale(startDrag, startSource, active && hoverStart == true)
                val endScale by rangeThumbScale(endDrag, endSource, active && hoverStart == false)
                Canvas(Modifier.fillMaxWidth().height(22.dp).graphicsLayer { scaleX = if (rtl) -1f else 1f }) {
                    if (size.minDimension <= 0f) return@Canvas
                    val h = thickness.dp.toPx().coerceAtMost(size.height)
                    val y = (size.height - h) / 2f
                    val r = CornerRadius(h / 2f)
                    drawRoundRect(rail, Offset(0f, y), Size(size.width, h), r)
                    val low = start.value.revoFraction()
                    val high = end.value.revoFraction()
                    val a = (if (endDrag) minOf(low, high) else low) * size.width
                    val b = (if (endDrag) high else maxOf(low, high)) * size.width
                    val left = a + 4.dp.toPx()
                    val right = b - 4.dp.toPx()
                    if (right > left) drawRoundRect(ink, Offset(left, y), Size(right - left, h), r)
                    drawRangeThumb(a, ink, startScale)
                    drawRangeThumb(b, ink, endScale)
                }
            },
        )
        if (active) {
            RangePointerInput(
                rtl, inset, start, end, selection,
                valueAt = { fraction ->
                    val t = fraction.rangeFraction(stops)
                    if (t == 1f) bounds.endInclusive else (bounds.start + t * span).coerceIn(bounds)
                },
                onCapture = { capture = it },
                onChange = onValueChange,
                onFinished = onValueChangeFinished,
            )
        }
    }
}

private fun Float.rangeFraction(steps: Int): Float {
    val fraction = revoFraction()
    if (steps == 0) return fraction
    val intervals = steps + 1f
    return (fraction * intervals).roundToInt() / intervals
}

@Composable
private fun rangeThumbScale(dragging: Boolean, source: MutableInteractionSource, hovered: Boolean): State<Float> {
    val focused by source.collectIsFocusedAsState()
    return revoFloat(
        when {
            dragging || focused -> 1.22f
            hovered -> 1.12f
            else -> 1f
        },
        RevoTheme.motion.spatial(245, bounce = 0.32f), label = "rangeThumbScale",
    )
}

private fun DrawScope.drawRangeThumb(x: Float, color: Color, scale: Float) {
    val width = 4.dp.toPx() * scale
    val height = 18.dp.toPx() * scale
    drawRoundRect(color, Offset(x - width / 2f, center.y - height / 2f), Size(width, height), CornerRadius(width / 2f))
}
