// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.progressSemantics
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
private fun lightPhase(active: Boolean): State<Float>? {
    val motion = RevoTheme.motion
    if (!active || motion == RevoMotion.Off || !LocalWindowInfo.current.isWindowFocused) return null
    return rememberInfiniteTransition(label = "light").animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(if (motion == RevoMotion.Fast) 780 else 1450, easing = LinearEasing)),
        label = "lightPhase",
    )
}

private fun Modifier.progress(value: Float?): Modifier =
    if (value == null) progressSemantics() else progressSemantics(value)

private fun DrawScope.drawTip(point: Offset, width: Float, color: Color, opacity: Float = 1f) {
    val radius = width * 1.6f
    drawCircle(
        Brush.radialGradient(listOf(color.copy(alpha = opacity * 0.35f), Color.Transparent), point, radius),
        radius, point,
    )
    drawCircle(Color.White.copy(alpha = opacity * 0.75f), width * 0.24f, point)
}

/** Progress is a fraction in 0..1. Null selects indeterminate mode. */
@Composable
fun RevoLinearProgressIndicator(
    progress: Float? = null,
    modifier: Modifier = Modifier,
    color: Color = RevoTheme.colors.accent,
    trackColor: Color = color.copy(alpha = 0.16f),
) {
    val value = progress?.revoFraction()
    val phase = lightPhase(value == null)
    Canvas(modifier.progress(value).fillMaxWidth().height(16.dp)) {
        if (size.minDimension <= 0f) return@Canvas
        val width = minOf(6.dp.toPx(), size.minDimension)
        val length = size.width - width
        fun point(fraction: Float): Offset {
            val x = width * 0.5f + length * fraction
            return Offset(if (layoutDirection == LayoutDirection.Rtl) size.width - x else x, center.y)
        }
        drawLine(trackColor, point(0f), point(1f), width, StrokeCap.Round)
        if (value == 0f) return@Canvas
        val position = (phase?.value ?: 0.5f) * 1.35f
        val start = if (value == null) (position - 0.35f).revoFraction() else 0f
        val end = value ?: position.revoFraction()
        if (start >= end) return@Canvas
        val opacity = if (value == null) ((end - start) / 0.2f).revoFraction() else 1f
        drawLine(color, point(start), point(end), width, StrokeCap.Round, alpha = opacity)
        drawTip(point(end), width, color, opacity)
    }
}

/** Circular progress in the range 0 to 1. Pass null for an indeterminate operation. */
@Composable
fun RevoCircularProgressIndicator(
    progress: Float? = null,
    modifier: Modifier = Modifier,
    color: Color = RevoTheme.colors.accent,
    trackColor: Color = color.copy(alpha = 0.16f),
) {
    val value = progress?.revoFraction()
    val phase = lightPhase(value == null)
    Canvas(modifier.progress(value).size(40.dp)) {
        val diameter = size.minDimension
        if (diameter <= 0f) return@Canvas
        val width = minOf(4.dp.toPx(), diameter * 0.14f)
        val radius = diameter * 0.5f - width
        val start = (phase?.value ?: 0f) * 360f - 90f
        val sweep = (value ?: 0.28f) * 360f
        val stroke = Stroke(width, cap = StrokeCap.Round)
        drawCircle(trackColor, radius, style = stroke)
        if (sweep <= 0f) return@Canvas
        drawArc(
            color, start, sweep, false, center - Offset(radius, radius), Size(radius * 2f, radius * 2f),
            style = stroke,
        )
        val angle = (start + sweep) * PI / 180
        drawTip(center + Offset(cos(angle).toFloat(), sin(angle).toFloat()) * radius, width, color)
    }
}

/** Decorative placeholder. Set the loading description on the enclosing group once. */
@Composable
fun RevoSkeleton(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(RevoTheme.corners.sm),
    animate: Boolean = true,
) {
    val phase = lightPhase(animate)
    val colors = RevoTheme.colors
    val highlight = colors.accent.copy(alpha = 0.14f)
    Canvas(modifier.size(width = 96.dp, height = 14.dp).clip(shape)) {
        drawRect(colors.panelHi)
        if (phase == null || size.minDimension <= 0f) return@Canvas
        val position = if (layoutDirection == LayoutDirection.Rtl) 1f - phase.value else phase.value
        val x = size.width * (position * 2f - 0.5f)
        val half = size.width * 0.48f
        drawRect(
            Brush.linearGradient(
                listOf(Color.Transparent, highlight, Color.Transparent),
                Offset(x - half, size.height), Offset(x + half, 0f),
            ),
        )
    }
}
