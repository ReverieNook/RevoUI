// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.animation.core.animate
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.PointerInputModifierNode
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Adds a mouse hand cursor and a soft highlight behind content. Place after the background.
 * Compact controls light evenly. As the available space grows, the highlight follows the mouse.
 * By default light surfaces catch white light and dark surfaces use the theme accent.
 * Set [color] for a more restrained highlight on a filled button or a custom background.
 * [intensity] scales the light from 0 to 2. A zero intensity also disables the hand cursor.
 * This only observes the pointer. Provide click behavior and semantics separately.
 */
@Composable
fun Modifier.revoHover(
    enabled: Boolean = true,
    shape: Shape = RectangleShape,
    color: Color = Color.Unspecified,
    intensity: Float = 1f,
): Modifier {
    if (!enabled || !intensity.isFinite() || intensity <= 0f) return this
    val style = RevoTheme.current
    val colors = RevoTheme.colors
    val surface = !style.dark && color == Color.Unspecified
    val tint = when {
        color != Color.Unspecified -> color
        style.dark -> colors.accent
        else -> Color.White
    }
    val amount = intensity.coerceAtMost(2f)
    val wash = when {
        style.dark -> tint.copy(alpha = tint.alpha * 0.035f * amount)
        !surface -> tint.copy(alpha = tint.alpha * 0.02f * amount)
        // On white panels a transparent row needs a neutral backing for the light to be visible.
        colors.panel == Color.White -> colors.panelHi.copy(alpha = 0.40f * amount)
        else -> Color.Transparent
    }
    val peak = when {
        style.dark -> 0.14f * amount
        surface -> amount * (1f - 0.25f * amount) // Ease toward white across the full 0..2 range.
        else -> 0.10f * amount
    }
    val focused = LocalWindowInfo.current.isWindowFocused
    return pointerHoverIcon(PointerIcon.Hand).then(
        HoverElement(shape, tint, wash, peak, surface, style.motion, focused),
    )
}

/** Keep the hover below the opacity of the selected pill and underline, especially on glass. */
@Composable
internal fun Modifier.tabHover(enabled: Boolean = true, shape: Shape = RectangleShape): Modifier =
    revoHover(enabled, shape, intensity = if (RevoTheme.current.dark) 0.72f else 0.38f)

/** For controls that preview a value or lift an existing thumb instead of painting a surface. */
@Composable
internal fun Modifier.observeMouseHover(enabled: Boolean, onMove: (Offset?, IntSize) -> Unit): Modifier {
    if (!enabled || !LocalWindowInfo.current.isWindowFocused) return this
    val latest = rememberUpdatedState(onMove)
    return pointerHoverIcon(PointerIcon.Hand).pointerInput(Unit) {
        try {
            awaitPointerEventScope {
                while (true) {
                    val position = awaitPointerEvent().hoverPosition(size)
                    latest.value(position, size)
                }
            }
        } finally {
            latest.value(null, IntSize.Zero)
        }
    }
}

private fun PointerEvent.hoverPosition(bounds: IntSize): Offset? {
    if (type != PointerEventType.Enter && type != PointerEventType.Move &&
        type != PointerEventType.Release && type != PointerEventType.Scroll
    ) return null
    val mouse = changes.firstOrNull { it.type == PointerType.Mouse } ?: return null
    if (mouse.pressed || buttons.areAnyPressed) return null
    val at = mouse.position
    return if (at.x >= 0f && at.x < bounds.width && at.y >= 0f && at.y < bounds.height) at else null
}

private data class HoverElement(
    val shape: Shape,
    val tint: Color,
    val wash: Color,
    val peak: Float,
    val surface: Boolean,
    val motion: RevoMotion,
    val focused: Boolean,
) : ModifierNodeElement<HoverNode>() {
    override fun create() = HoverNode(this)
    override fun update(node: HoverNode) = node.update(this)
    override fun InspectorInfo.inspectableProperties() {
        name = "revoHover"
        properties["shape"] = shape
        properties["tint"] = tint
    }
}

private class HoverNode(private var style: HoverElement) : Modifier.Node(), PointerInputModifierNode, DrawModifierNode {
    private var point = Offset.Zero
    private var inside = false
    private var opacity = 0f
    private var fade: Job? = null
    private var brush: Brush? = null
    private var radius = 0f
    private var tracking = 0f
    private var mask: Path? = null
    private var cachedSize = Size.Unspecified
    private var cachedDirection: LayoutDirection? = null
    private var cachedDensity = 0f

    fun update(next: HoverElement) {
        if (style.shape != next.shape || style.tint != next.tint || style.surface != next.surface) {
            cachedSize = Size.Unspecified
        }
        val speedChanged = style.motion != next.motion
        style = next
        if (!next.focused) reset()
        else if (speedChanged) transition(inside, immediate = true)
    }

    override fun onPointerEvent(pointerEvent: PointerEvent, pass: PointerEventPass, bounds: IntSize) {
        if (pass != PointerEventPass.Initial || !style.focused) return
        val position = pointerEvent.hoverPosition(bounds)
        if (position != null && point != position) {
            point = position
            if (tracking > 0f) invalidateDraw()
        }
        // Hand over directly to press feedback. A release within the bounds restores hover.
        if (pointerEvent.type == PointerEventType.Press) {
            if (inside || opacity > 0f) transition(false, immediate = true)
        } else if (inside != (position != null)) {
            transition(position != null)
        }
    }

    private fun transition(visible: Boolean, immediate: Boolean = false) {
        inside = visible
        fade?.cancel()
        val target = if (visible) 1f else 0f
        if (immediate || style.motion == RevoMotion.Off) {
            opacity = target
            invalidateDraw()
            return
        }
        fade = coroutineScope.launch {
            animate(opacity, target, animationSpec = style.motion.exitTween(if (visible) 110 else 165)) { value, _ ->
                opacity = value
                invalidateDraw()
            }
        }
    }

    private fun reset() {
        fade?.cancel()
        fade = null
        inside = false
        opacity = 0f
        if (isAttached) invalidateDraw()
    }

    override fun onCancelPointerInput() = reset()
    override fun onReset() = reset()
    override fun onDetach() = reset()

    override fun ContentDrawScope.draw() {
        if (opacity > 0f && !size.isEmpty()) {
            if (cachedSize != size || cachedDirection != layoutDirection || cachedDensity != density) {
                cachedSize = size
                cachedDirection = layoutDirection
                cachedDensity = density
                // Below 56 dp even the smallest spot fills most of a cell. Blend toward a
                // moving spot over the next 56 dp so a resizing control never switches abruptly.
                val t = (size.maxDimension / 56.dp.toPx() - 1f).coerceIn(0f, 1f)
                tracking = t * t * (3f - 2f * t)
                brush = if (tracking > 0f) radialBrush() else null
                mask = if (style.shape == RectangleShape) null else Path().apply {
                    addOutline(style.shape.createOutline(cachedSize, layoutDirection, this@draw))
                }
            }
            val outline = mask
            if (outline == null) clipRect { light() } else clipPath(outline) { light() }
        }
        drawContent()
    }

    private fun DrawScope.radialBrush(): Brush {
        val tint = style.tint
        radius = if (style.surface) {
            (size.maxDimension * 0.85f).coerceIn(48.dp.toPx(), 148.dp.toPx())
        } else {
            (size.maxDimension * 0.72f).coerceIn(40.dp.toPx(), 128.dp.toPx())
        }
        // Round off the center and fade the outer edge without a visible ring.
        fun stop(weight: Float) = tint.copy(alpha = tint.alpha * weight)
        return Brush.radialGradient(
            0f to tint, 0.22f to stop(0.92f), 0.56f to stop(0.42f), 0.84f to stop(0.06f), 1f to stop(0f),
            center = Offset.Zero, radius = radius,
        )
    }

    // Translate the cached brush instead of building a shader or recomposing on each move.
    private fun DrawScope.light() {
        if (style.wash.alpha > 0f) drawRect(style.wash, alpha = opacity)
        val peak = opacity * style.peak
        if (tracking < 1f) drawRect(style.tint, alpha = peak * (1f - tracking) * 0.75f)
        val radial = brush ?: return
        val origin = center + (point - center) * tracking
        translate(origin.x, origin.y) {
            drawCircle(radial, radius, Offset.Zero, alpha = peak * tracking)
        }
    }
}
