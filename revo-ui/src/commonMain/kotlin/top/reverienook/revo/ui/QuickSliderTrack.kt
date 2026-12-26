// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from ReveriePaint ui/components/ReComponents.kt
package top.reverienook.revo.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import top.reverienook.revo.ui.RevoQuickSliderStyle.*

/** Rotate only the artwork. Input, focus, value semantics and popup anchors stay in window coordinates. */
private fun Modifier.trackAxis(vertical: Boolean) = layout { measurable, constraints ->
    val w = constraints.maxWidth
    val h = constraints.maxHeight
    val child = measurable.measure(if (vertical) Constraints.fixed(h, w) else constraints)
    layout(w, h) {
        child.placeWithLayer((w - child.width) / 2, (h - child.height) / 2) {
            if (vertical) rotationZ = -90f
            else if (layoutDirection == LayoutDirection.Rtl) scaleX = -1f
        }
    }
}

@Composable
internal fun BoxScope.QuickSliderTrack(
    fraction: Float,
    style: RevoQuickSliderStyle,
    vertical: Boolean,
    thickness: Float,
    tapered: Boolean,
    dragging: Boolean,
    speed: Float,
    hovered: Boolean,
) {
    val motion = RevoTheme.motion
    val colors = RevoTheme.colors
    val dark = RevoTheme.current.dark
    val position by animateFloatAsState(
        fraction, if (dragging) snap() else motion.springSpec(0.88f, 620f), label = "quickPosition",
    )
    val grow by animateFloatAsState(
        when {
            dragging -> 1.06f
            hovered -> 1.035f
            else -> 1f
        },
        motion.springSpec(0.68f, 480f), label = "quickGrow",
    )
    val stretch by animateFloatAsState(
        if (dragging) (speed * 0.9f).coerceIn(0f, 14f) else 0f,
        motion.springSpec(0.70f, 560f), label = "quickStretch",
    )
    val knob = knobDiameter(thickness)
    val length by animateFloatAsState(
        when (style) {
            PillKnob -> if (dragging) knob + 1.5f + stretch * 0.55f else knob
            Capy -> if (dragging) 8f + stretch * 0.45f else CapyThumb
            PillFill -> 0f
            Classic -> if (dragging) 10f + stretch else 3.5f
        },
        motion.springSpec(0.68f, 480f), label = "thumbLength",
    )
    val breadth by animateFloatAsState(
        when (style) {
            PillKnob -> if (dragging) (knob + 1.5f - stretch * 0.14f).coerceAtLeast(12f) else knob
            Capy -> {
                val base = (thickness - 3f).coerceAtLeast(16f)
                if (dragging) (base + 2f - stretch * 0.12f).coerceAtLeast(14f) else base
            }
            PillFill -> 0f
            Classic -> if (dragging) (thickness + 2f - stretch * 0.35f).coerceAtLeast(10f) else thickness - 2f
        },
        motion.springSpec(0.68f, 480f), label = "thumbBreadth",
    )
    val alpha by animateFloatAsState(
        when (style) {
            Capy -> if (dragging) 0.98f else 0.92f
            PillKnob -> if (dragging) 0.98f else 0.90f
            else -> if (dragging) 0.94f else 0.78f
        },
        motion.springSpec(0.80f, 460f), label = "thumbAlpha",
    )

    BoxWithConstraints(Modifier.matchParentSize().trackAxis(vertical), contentAlignment = Alignment.Center) {
        val axis = maxWidth.value
        val f = position.unitFraction()
        val thumbWidth = length.coerceIn(0f, axis)
        val fill = style.fillFraction(f, axis, thumbWidth)
        val track = Modifier.fillMaxWidth().height(thickness.dp).graphicsLayer { scaleY = grow }
        if (style == Capy) {
            CapyRail(track.padding(horizontal = 2.dp), fill, tapered)
        } else {
            val shape = if (style == Classic) RevoTheme.corners.smoothShape((thickness / 2f).dp) else CircleShape
            val background = if (dark) Color.Black.copy(alpha = 0.25f) else colors.panelHi
            val edge = if (dark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.08f)
            val inner = if (style == PillFill) Modifier.padding(PillPadding.dp).clip(CircleShape) else Modifier
            val fillColor = if (style == PillFill) {
                lerp(colors.accent, colors.text, if (dragging) 0.30f else 0.20f)
                    .copy(alpha = if (dragging) 0.96f else 0.86f)
            } else {
                colors.accent.copy(alpha = 0.24f)
            }
            Box(track.clip(shape).background(background).border(0.5.dp, edge, shape).then(inner)) {
                Box(
                    Modifier.fillMaxHeight().fillMaxWidth(fill).align(AbsoluteAlignment.CenterLeft)
                        .background(fillColor),
                )
            }
        }
        if (style != PillFill) {
            val shape = if (style == Capy) RevoTheme.corners.smoothShape(3.25.dp) else CircleShape
            val tint = when (style) {
                PillKnob -> 0.55f
                Capy -> 0.20f
                else -> 0.45f
            }
            val travel = (axis - thumbWidth - 2f * style.thumbPadding).coerceAtLeast(0f)
            Box(
                Modifier.graphicsLayer { translationX = ((f - 0.5f) * travel).dp.toPx() }
                    .size(thumbWidth.dp, breadth.coerceAtLeast(0f).dp)
                    .shadow(if (dragging) 3.5.dp else 1.5.dp, shape, spotColor = Color.Black.copy(alpha = 0.22f))
                    .background(lerp(colors.text, colors.accent, tint).copy(alpha = alpha), shape),
            )
        }
    }
}

@Composable
private fun CapyRail(modifier: Modifier, fill: Float, tapered: Boolean) {
    val colors = RevoTheme.colors
    val dark = RevoTheme.current.dark
    Spacer(
        modifier.drawWithCache {
            val w = size.width
            val h = size.height
            if (w < 1f || h < 1f) return@drawWithCache onDrawBehind {}
            if (tapered) {
                val cy = h / 2f
                val rMax = minOf((h * 0.27f).coerceIn(5.dp.toPx(), 7.5.dp.toPx()), cy, w / 2f)
                val rMin = minOf(2.dp.toPx(), rMax)
                val path = Path().apply {
                    arcTo(Rect(Offset(w - rMax, cy), rMax), -90f, 180f, false)
                    lineTo(rMin, cy + rMin)
                    arcTo(Rect(Offset(rMin, cy), rMin), 90f, 180f, false)
                    close()
                }
                val base = if (dark) Color.White.copy(alpha = 0.24f) else colors.panelHi
                onDrawBehind {
                    drawPath(path, base)
                    if (fill > 0f) {
                        clipPath(path) { drawRect(colors.accent.copy(alpha = 0.42f), size = Size(w * fill, h)) }
                    }
                }
            } else {
                val bar = (h * 0.42f).coerceIn(9.dp.toPx(), 12.dp.toPx()).coerceAtMost(h)
                val top = Offset(0f, (h - bar) / 2f)
                val bounds = Size(w, bar)
                val radius = CornerRadius(bar / 2f)
                val neutral = lerp(colors.text, colors.accent, 0.25f)
                val gradient = Brush.horizontalGradient(
                    listOf(neutral.copy(alpha = 0.06f), neutral.copy(alpha = if (dark) 0.56f else 0.50f)),
                )
                val edge = colors.text.copy(alpha = 0.10f)
                val stroke = Stroke(0.5.dp.toPx())
                onDrawBehind {
                    drawRoundRect(gradient, top, bounds, radius)
                    drawRoundRect(edge, top, bounds, radius, style = stroke)
                }
            }
        },
    )
}
