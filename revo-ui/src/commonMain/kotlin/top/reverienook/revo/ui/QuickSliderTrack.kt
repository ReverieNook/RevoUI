// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from ReveriePaint ui/components/ReComponents.kt
package top.reverienook.revo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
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
    val position by rememberRevoPosition(fraction, dragging, label = "quickPosition")
    val grow by revoFloat(
        when {
            dragging -> 1.06f
            hovered -> 1.035f
            else -> 1f
        },
        motion.spatial(245, bounce = 0.27f), label = "quickGrow",
    )
    val stretch by revoFloat(
        if (dragging) (speed * 0.9f).coerceIn(0f, 14f) else 0f,
        motion.spatial(200, bounce = 0.16f), label = "quickStretch",
    )
    val knob = knobDiameter(thickness)
    val pressure by revoFloat(
        if (dragging) 1f else 0f, motion.spatial(245, bounce = 0.27f), label = "quickPressure",
    )
    // Speed and pressure are independent inputs. Feeding one animated value into
    // a second spring used to lag behind rapid reversals and recompose the entire track.
    fun length(): Float = when (style) {
        PillKnob -> knob + pressure * 1.5f + stretch * 0.55f
        Capy -> CapyThumb + pressure * (8f - CapyThumb) + stretch * 0.45f
        PillFill -> 0f
        Classic -> 3.5f + pressure * 6.5f + stretch
    }
    fun breadth(): Float = when (style) {
        PillKnob -> (knob + pressure * 1.5f - stretch * 0.14f).coerceAtLeast(12f)
        Capy -> ((thickness - 3f).coerceAtLeast(16f) + pressure * 2f - stretch * 0.12f).coerceAtLeast(14f)
        PillFill -> 0f
        Classic -> (thickness - 2f + pressure * 4f - stretch * 0.35f).coerceAtLeast(10f)
    }
    val alpha by revoFloat(
        when (style) {
            Capy -> if (dragging) 0.98f else 0.92f
            PillKnob -> if (dragging) 0.98f else 0.90f
            else -> if (dragging) 0.94f else 0.78f
        },
        motion.effects(), label = "thumbAlpha",
    )

    BoxWithConstraints(Modifier.matchParentSize().trackAxis(vertical), contentAlignment = Alignment.Center) {
        val axis = maxWidth.value
        val fill = { style.fillFraction(position, axis, length().coerceIn(0f, axis)) }
        val track = Modifier.fillMaxWidth().height(thickness.dp).graphicsLayer { scaleY = grow }
        if (style == Capy) {
            CapyRail(track.padding(horizontal = 2.dp), fill, tapered)
        } else {
            val shape = if (style == Classic) RevoTheme.corners.smoothShape((thickness / 2f).dp) else CircleShape
            val background = if (dark) Color.Black.copy(alpha = 0.25f) else colors.panelHi
            val edge = if (dark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.08f)
            val inner = if (style == PillFill) Modifier.padding(PillPadding.dp).clip(CircleShape) else Modifier
            Box(track.clip(shape).background(background).border(0.5.dp, edge, shape).then(inner)) {
                Spacer(Modifier.matchParentSize().drawBehind {
                    val ink = if (style == PillFill) {
                        val amount = pressure.revoFraction() * 0.10f
                        lerp(colors.accent, colors.text, 0.20f + amount).copy(alpha = 0.86f + amount)
                    } else colors.accent.copy(alpha = 0.24f)
                    drawRect(ink, size = Size(size.width * fill(), size.height))
                })
            }
        }
        if (style != PillFill) {
            val shape = if (style == Capy) RevoTheme.corners.smoothShape(3.25.dp) else CircleShape
            val tint = when (style) {
                PillKnob -> 0.55f
                Capy -> 0.20f
                else -> 0.45f
            }
            val ink = lerp(colors.text, colors.accent, tint)
            Spacer(
                Modifier.layout { child, constraints ->
                    val w = length().dp.roundToPx().coerceIn(0, constraints.maxWidth)
                    val h = breadth().dp.roundToPx().coerceIn(0, constraints.maxHeight)
                    val thumb = child.measure(Constraints.fixed(w, h))
                    val room = constraints.maxWidth - w
                    val travel = (room - (2f * style.thumbPadding).dp.toPx()).coerceAtLeast(0f)
                    layout(constraints.maxWidth, h) {
                        thumb.placeWithLayer(0, 0) {
                            translationX = room * 0.5f + (position.unitFraction() - 0.5f) * travel
                            shadowElevation = (1.5f + 2f * pressure).dp.toPx().coerceAtLeast(0f)
                            spotShadowColor = Color.Black.copy(alpha = 0.22f)
                            this.shape = shape
                            clip = true
                        }
                    }
                }.drawBehind { drawRect(ink, alpha = alpha) },
            )
        }
    }
}

@Composable
private fun CapyRail(modifier: Modifier, fill: () -> Float, tapered: Boolean) {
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
                    val amount = fill()
                    if (amount > 0f) {
                        clipPath(path) { drawRect(colors.accent.copy(alpha = 0.42f), size = Size(w * amount, h)) }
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
