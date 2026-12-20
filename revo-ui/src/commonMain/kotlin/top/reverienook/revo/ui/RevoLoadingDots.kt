// SPDX-License-Identifier: GPL-3.0-or-later
// Pulse timing adapted from ReveriePaint ui/home/GalleryHeader.kt
package top.reverienook.revo.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.progressSemantics
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.abs

internal fun dotPulse(phase: Float, index: Int): Float {
    val t = (phase + 1f - index * 0.16f) % 1f
    return FastOutSlowInEasing.transform((1f - abs(2f * t - 1f)).coerceIn(0f, 1f))
}

/** Indeterminate progress. Set animate to false when retaining a hidden indicator in composition. */
@Composable
fun RevoLoadingDots(
    modifier: Modifier = Modifier,
    color: Color = RevoTheme.colors.accent,
    animate: Boolean = true,
) {
    val motion = RevoTheme.motion
    val phase = if (animate && motion != RevoMotion.Off && LocalWindowInfo.current.isWindowFocused) {
        rememberInfiniteTransition(label = "loadingDots").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                tween(if (motion == RevoMotion.Fast) 700 else 1400, easing = LinearEasing),
            ),
            label = "dotPulse",
        )
    } else null
    Canvas(modifier.progressSemantics().size(44.dp, 22.dp)) {
        val unit = minOf(size.width / 44f, size.height / 22f)
        if (unit <= 0f) return@Canvas
        val direction = if (layoutDirection == LayoutDirection.Rtl) -1 else 1
        val time = phase?.value
        repeat(3) { i ->
            val pulse = if (time == null) 0.5f else dotPulse(time, i)
            drawCircle(
                color, radius = (3.25f + pulse) * unit,
                center = center + Offset((i - 1) * 14f * unit * direction, (0.5f - pulse) * 6f * unit),
                alpha = if (time == null) 0.85f else 0.45f + pulse * 0.47f,
            )
        }
    }
}
