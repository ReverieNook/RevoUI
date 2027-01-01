// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from ReveriePaint ui/painting/panels/{ColorWheelPage,ColorComponents}.kt
package top.reverienook.revo.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private val spectrum = Brush.sweepGradient(
    listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red),
)

private fun Density.ringWidth(diameter: Float) = minOf(16.dp.toPx(), diameter * 0.12f)

private enum class PickerTarget { Hue, Field, Released }

/**
 * Controlled HSV wheel. Drags stay on the ring or inner area where they started.
 * Double-tap to snap to a primary or secondary hue, white, black or the pure hue.
 * Supply [previousColor] for a split preview during inner drags. Arrow keys change S/V,
 * Shift + Left/Right changes hue. Supply a localized content description on [modifier].
 */
@Composable
fun RevoHsvPicker(
    value: RevoHsv,
    onValueChange: (RevoHsv) -> Unit,
    modifier: Modifier = Modifier,
    shape: RevoHsvShape = RevoHsvShape.Square,
    previousColor: Color? = null,
    enabled: Boolean = true,
    onInteractionStart: () -> Unit = {},
    onInteractionEnd: () -> Unit = {},
) {
    val hsv = value.normalized()
    val current by rememberUpdatedState(hsv)
    val change by rememberUpdatedState(onValueChange)
    val start by rememberUpdatedState(onInteractionStart)
    val end by rememberUpdatedState(onInteractionEnd)
    var picking by remember { mutableStateOf<PickerTarget?>(null) }
    // Animate only the cursors. The spectrum, field, reported value and sampling coordinates
    // always describe the model. Picking up either cursor immediately stops both springs.
    val direct = picking != null || !enabled
    // A final move can arrive on the up event. Display that sample directly once
    // before returning to animated, programmatic updates.
    if (picking == PickerTarget.Released) SideEffect { picking = null }
    val hue by rememberRevoAngle(hsv.hue, tracking = direct, label = "hsvAngle")
    val location = hsv.position(shape)
    val markerX by key(shape) { rememberRevoPosition(location.x, direct, label = "hsvX") }
    val markerY by key(shape) { rememberRevoPosition(location.y, direct, label = "hsvY") }
    val lift by revoFloat(
        if (picking == PickerTarget.Field) 1f else 0f,
        RevoTheme.motion.spatial(210, bounce = 0.20f), label = "hsvLift",
    )
    val compare = previousColor?.takeUnless { it == Color.Unspecified }
    val progress by revoFloat(
        targetValue = if (picking == PickerTarget.Field && compare != null) 1f else 0f,
        animationSpec = RevoTheme.motion.spatial(225, bounce = 0.24f),
        label = "hsvPreview",
    )
    val mask = shape.mask()
    val outline = remember { Path() }
    val fill = remember(hsv.hue, shape) {
        val pure = Color.hsv(hsv.hue, 1f, 1f)
        if (shape == RevoHsvShape.Square) Brush.horizontalGradient(listOf(Color.White, pure)) else SolidColor(pure)
    }
    val shade = remember { Brush.verticalGradient(listOf(Color.Transparent, Color.Black)) }
    Canvas(
        modifier.size(205.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.45f }
            .semantics {
                stateDescription = "HSV ${hsv.hue.roundToInt() % 360}°, " +
                    "${(hsv.saturation * 100).roundToInt()}%, ${(hsv.value * 100).roundToInt()}%"
                if (!enabled) disabled()
            }
            .onKeyEvent { event ->
                if (!enabled || event.type != KeyEventType.KeyDown) return@onKeyEvent false
                val next = when (event.key) {
                    Key.DirectionLeft, Key.DirectionRight -> {
                        val step = if (event.key == Key.DirectionLeft) -1f else 1f
                        if (event.isShiftPressed) hsv.copy(hue = hsv.hue + step)
                        else hsv.copy(saturation = hsv.saturation + step * 0.01f)
                    }
                    Key.DirectionUp -> hsv.copy(value = hsv.value + 0.01f)
                    Key.DirectionDown -> hsv.copy(value = hsv.value - 0.01f)
                    else -> return@onKeyEvent false
                }
                change(next.normalized())
                true
            }
            .focusable(enabled)
            .pointerInput(shape, enabled) {
                if (!enabled) return@pointerInput
                var lastTap: Offset? = null
                var lastTime = 0L
                var lastRing = false
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val diameter = minOf(size.width, size.height).toFloat()
                    if (diameter <= 0f) return@awaitEachGesture
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val distance = (down.position - center).getDistance()
                    if (distance > diameter / 2f) return@awaitEachGesture
                    val stroke = ringWidth(diameter)
                    val ring = distance >= diameter / 2f - stroke
                    val inner = diameter / 2f - stroke * 1.25f
                    val snap = lastRing == ring && down.uptimeMillis - lastTime in 0L..320L &&
                        lastTap?.let { (down.position - it).getDistance() < 40.dp.toPx() } == true
                    lastTap = null
                    down.consume()
                    picking = if (ring) PickerTarget.Hue else PickerTarget.Field
                    start()
                    try {
                        fun pick(position: Offset, snap: Boolean) {
                            change(current.pick((position - center) / inner, ring, shape, snap))
                        }
                        pick(down.position, snap)
                        var dragged = false
                        while (true) {
                            val pointer = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            if (pointer.isConsumed) break
                            val position = pointer.position
                            if ((position - down.position).getDistance() > viewConfiguration.touchSlop) dragged = true
                            if (position != pointer.previousPosition && (!snap || dragged)) pick(position, false)
                            pointer.consume()
                            if (!pointer.pressed) {
                                if (!snap && !dragged) {
                                    lastTap = position
                                    lastTime = pointer.uptimeMillis
                                    lastRing = ring
                                }
                                break
                            }
                        }
                    } finally {
                        picking = PickerTarget.Released
                        end()
                    }
                }
            },
    ) {
        if (size.minDimension <= 0f) return@Canvas
        val stroke = ringWidth(size.minDimension)
        val radius = (size.minDimension - stroke) / 2f
        val inner = size.minDimension / 2f - stroke * 1.25f
        rotate(180f) { drawCircle(spectrum, radius, style = Stroke(stroke)) }
        val angle = (hue % 360f + 180f) * PI / 180f
        val ringPoint = center + Offset(cos(angle).toFloat(), sin(angle).toFloat()) * radius
        drawCircle(Color.White, stroke * (7.5f / 16f), ringPoint, style = Stroke(stroke * (2.5f / 16f)))

        if (mask == null) {
            val half = inner / sqrt(2f)
            // Both gradients cover the exact square used for hit testing, including its corners.
            inset(center.x - half, center.y - half) {
                drawRect(fill)
                drawRect(shade)
            }
        } else {
            outline.reset()
            if (shape == RevoHsvShape.Circle) {
                outline.addOval(androidx.compose.ui.geometry.Rect(center, inner))
            } else {
                val left = center.x - inner * 0.5f
                val height = inner * sqrt(3f) * 0.5f
                outline.moveTo(left, center.y - height)
                outline.lineTo(center.x + inner, center.y)
                outline.lineTo(left, center.y + height)
                outline.close()
            }
            clipPath(outline) {
                drawRect(fill)
                translate(center.x - inner, center.y - inner) {
                    scale(2f * inner / mask.width, pivot = Offset.Zero) { drawImage(mask) }
                }
            }
        }

        val point = center + Offset(markerX, markerY) * inner
        val unit = stroke / 16f
        val expand = 2f * lift
        drawCircle(Color.White, (6.5f + expand) * unit, point, style = Stroke(2.2f * unit))
        drawCircle(Color.Black.copy(alpha = 0.65f), (4.5f + expand) * unit, point, style = Stroke(unit))
        if (compare != null && progress > 0.01f) {
            compareBubble(point, compare, hsv.toColor(), progress.coerceIn(0f, 1f), unit)
        }
    }
}

private fun DrawScope.compareBubble(point: Offset, previous: Color, current: Color, t: Float, unit: Float) {
    val margin = 24f * unit
    val target = Offset(
        point.x.coerceIn(margin, size.width - margin),
        (point.y - 36f * unit).coerceIn(margin, size.height - margin),
    )
    val at = point + (target - point) * t
    val r = 21f * unit * (0.35f + 0.65f * t)
    val origin = at - Offset(r, r)
    val area = Size(r * 2f, r * 2f)
    drawCircle(Color.Black.copy(alpha = 0.24f * t), r + 2.5f * unit, at + Offset(0f, 1.5f * unit))
    drawArc(previous, 90f, 180f, true, origin, area, alpha = t)
    drawArc(current, -90f, 180f, true, origin, area, alpha = t)
    drawCircle(Color.Black.copy(alpha = 0.30f * t), r - 0.5f * unit, at, style = Stroke(unit))
    drawCircle(Color.White.copy(alpha = 0.96f * t), r + 0.6f * unit, at, style = Stroke(2.2f * unit))
    drawCircle(Color.Black.copy(alpha = 0.25f * t), r + 1.7f * unit, at, style = Stroke(0.8f * unit))
}
