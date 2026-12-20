// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

internal fun Float.revoFraction(): Float = if (isNaN()) 0f else coerceIn(0f, 1f)

internal fun Size.fractionalPoint(origin: Offset): Offset {
    val point = if (origin.isSpecified && origin.x.isFinite() && origin.y.isFinite()) origin else Offset(0.5f, 0.5f)
    return Offset(width * point.x.coerceIn(0f, 1f), height * point.y.coerceIn(0f, 1f))
}

/** A soft pool of light inside the current bounds. [center] uses fractional coordinates. */
@Composable
fun Modifier.revoGlow(
    color: Color = RevoTheme.colors.accent,
    intensity: Float = 0.24f,
    center: Offset = Offset(0.5f, 0.5f),
): Modifier {
    val alpha = intensity.revoFraction() * color.alpha
    if (alpha <= 0f) return this
    return drawWithCache {
        val origin = size.fractionalPoint(center)
        val radius = (size.maxDimension * 0.7f).coerceAtLeast(1f)
        val brush = Brush.radialGradient(
            listOf(color.copy(alpha = alpha), color.copy(alpha = 0f)), origin, radius,
        )
        onDrawBehind { drawRect(brush) }
    }
}
