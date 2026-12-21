// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.RangeSlider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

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
    val startDrag by startSource.collectIsDraggedAsState()
    val endDrag by endSource.collectIsDraggedAsState()
    val thickness by animateFloatAsState(
        if (active && (startDrag || endDrag)) 14f else 13f,
        RevoTheme.motion.springSpec(0.85f, 500f), label = "rangeTrackHeight",
    )

    // Keep the accessibility actions and touch handling of both underlying thumbs.
    RangeSlider(
        value = selection,
        onValueChange = { if (active) onValueChange(it) },
        modifier = modifier.fillMaxWidth().observeMouseHover(active) { point, size ->
            hoverStart = if (point == null) null else {
                val fraction = point.x / size.width
                val span = bounds.endInclusive - bounds.start
                val middle = ((selection.start - bounds.start) / span +
                    (selection.endInclusive - bounds.start) / span) * 0.5f
                (if (rtl) 1f - fraction else fraction) <= middle
            }
        },
        enabled = active,
        valueRange = bounds,
        steps = steps.coerceAtLeast(0),
        onValueChangeFinished = onValueChangeFinished,
        startInteractionSource = startSource,
        endInteractionSource = endSource,
        startThumb = { RangeThumb(ink, active && startDrag, startSource, hoverStart == true) },
        endThumb = { RangeThumb(ink, active && endDrag, endSource, hoverStart == false) },
        track = { state ->
            Canvas(Modifier.fillMaxWidth().height(22.dp).graphicsLayer { scaleX = if (rtl) -1f else 1f }) {
                val h = thickness.dp.toPx().coerceAtMost(size.height)
                val y = (size.height - h) / 2f
                val r = CornerRadius(h / 2f)
                drawRoundRect(rail, Offset(0f, y), Size(size.width, h), r)
                val span = bounds.endInclusive - bounds.start
                val left = (state.activeRangeStart - bounds.start) / span * size.width + 4.dp.toPx()
                val right = (state.activeRangeEnd - bounds.start) / span * size.width - 4.dp.toPx()
                if (right > left) drawRoundRect(ink, Offset(left, y), Size(right - left, h), r)
            }
        },
    )
}

@Composable
private fun RangeThumb(color: Color, dragging: Boolean, source: MutableInteractionSource, hovered: Boolean) {
    val focused by source.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        when {
            dragging || focused -> 1.22f
            hovered -> 1.12f
            else -> 1f
        },
        RevoTheme.motion.springSpec(0.56f, 520f), label = "rangeThumbScale",
    )
    Box(Modifier.size(12.dp, 44.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(4.dp, 18.dp).graphicsLayer { scaleX = scale; scaleY = scale }
                .background(color, CircleShape),
        )
    }
}
