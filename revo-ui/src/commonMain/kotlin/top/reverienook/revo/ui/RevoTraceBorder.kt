// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * Draw an inset highlight along a single closed outline. The moving tip catches light and
 * reverses on dismissal. No space is reserved and content is never clipped. Use the same
 * [shape] as the surface and keep a static cue for keyboard focus or selection.
 */
@Composable
fun Modifier.revoTraceBorder(
    visible: Boolean,
    shape: Shape = RevoSmoothCornerShape(RevoTheme.corners.md),
    color: Color = RevoTheme.colors.accent,
    width: Dp = 1.5.dp,
): Modifier {
    if (!width.value.isFinite() || width <= 0.dp || color == Color.Unspecified || color.alpha == 0f) return this
    val progress = revoFloat(
        if (visible) 1f else 0f,
        RevoTheme.motion.spatial(if (visible) 340 else 225, visibilityThreshold = 0.0005f),
        label = "traceBorder",
    )
    val present = remember(progress) { derivedStateOf { progress.value > 0f } }
    if (!visible && !present.value) return this
    return drawWithCache {
        if (size.isEmpty()) return@drawWithCache onDrawWithContent { drawContent() }
        val outline = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawWithCache)) }
        val measure = PathMeasure().apply { setPath(outline, true) }
        val length = measure.length
        val segment = Path()
        val stroke = Stroke(
            width.toPx().coerceAtMost(size.minDimension) * 2f,
            cap = StrokeCap.Round, join = StrokeJoin.Round,
        )
        val tip = lerp(color, Color.White.copy(alpha = color.alpha), 0.54f)
        val rtl = layoutDirection == LayoutDirection.Rtl
        fun trace(from: Float, to: Float): Path {
            segment.rewind()
            if (rtl) measure.getSegment(length - to, length - from, segment)
            else measure.getSegment(from, to, segment)
            return segment
        }
        onDrawWithContent {
            drawContent()
            val p = progress.value.coerceIn(0f, 1f)
            if (p <= 0f || length <= 0f) return@onDrawWithContent
            clipPath(outline) {
                if (p >= 0.999f) {
                    drawPath(outline, color, style = stroke)
                } else {
                    val end = length * p
                    drawPath(trace(0f, end), color, style = stroke)
                    val start = (end - minOf(28.dp.toPx(), length * 0.08f)).coerceAtLeast(0f)
                    drawPath(trace(start, end), tip, alpha = 4f * p * (1f - p), style = stroke)
                }
            }
        }
    }
}
