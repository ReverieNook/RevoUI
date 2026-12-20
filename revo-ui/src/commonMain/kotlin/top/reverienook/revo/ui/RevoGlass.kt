// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from ReveriePaint ui/theme/Glass.kt and ui/home/HomeBottomBar.kt
package top.reverienook.revo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

enum class RevoGlass(val radius: Dp, val noise: Float) {
    Bar(24.dp, 0.02f),
    Popup(24.dp, 0.02f),
    Dock(26.dp, 0.03f);

    internal fun tintAlpha(dark: Boolean) = when (this) {
        Bar -> 0.90f
        Popup -> 0.88f
        Dock -> if (dark) 0.60f else 0.68f
    }
}

private val LocalGlassSource = compositionLocalOf<HazeState?> { null }

/** Only the background is sampled. Sibling surfaces never feed back into the blur. */
@Composable
fun RevoGlassHost(
    modifier: Modifier = Modifier,
    background: @Composable BoxScope.() -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    val blur = RevoTheme.current.blurEnabled && RevoTheme.supportsBlur
    val source = if (blur) rememberHazeState(blurEnabled = true) else null
    Box(modifier) {
        Box(if (source == null) Modifier else Modifier.hazeSource(source), content = background)
        CompositionLocalProvider(LocalGlassSource provides source) {
            content()
        }
    }
}

@Composable
fun RevoGlassSurface(
    modifier: Modifier = Modifier,
    glass: RevoGlass = RevoGlass.Dock,
    shape: Shape = RoundedCornerShape(RevoTheme.corners.panel),
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = RevoTheme.colors
    CompositionLocalProvider(LocalContentColor provides colors.text) {
        Box(modifier.clip(shape).glassBackground(glass), content = content)
    }
}

/**
 * The soft glass card used by the theme preview. Press near an edge and slide across it.
 * Its surface follows the pointer without claiming taps, scrolling or child gestures.
 * For a stationary surface use [RevoGlassSurface].
 */
@Composable
fun RevoGlassCard(
    modifier: Modifier = Modifier,
    glass: RevoGlass = RevoGlass.Dock,
    shape: Shape = RoundedCornerShape(RevoTheme.corners.panel),
    maxOffset: Dp = 6.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    RevoGlassSurface(modifier.liquidJelly(maxOffset, shape), glass, shape, content)
}

/** Optional outline for backgrounds that need extra separation. */
@Composable
fun Modifier.glassBorder(shape: Shape): Modifier {
    val dark = RevoTheme.colors.panel.luminance() < 0.5f
    return drawWithCache {
        val rim = Brush.verticalGradient(
            if (dark) listOf(Color.White.copy(alpha = 0.20f), Color.White.copy(alpha = 0.05f))
            else listOf(Color.White.copy(alpha = 0.72f), Color.Black.copy(alpha = 0.08f)),
        )
        val line = Stroke(0.75.dp.toPx().coerceAtLeast(1f))
        val outline = shape.createOutline(size, layoutDirection, this)
        onDrawWithContent {
            drawContent()
            drawOutline(outline, rim, style = line)
        }
    }
}

@Composable
internal fun Modifier.glassBackground(glass: RevoGlass): Modifier {
    val colors = RevoTheme.colors
    val source = LocalGlassSource.current
    return if (source != null && RevoTheme.current.blurEnabled) {
        val style = remember(colors, glass) {
            val alpha = glass.tintAlpha(colors.panel.luminance() < 0.5f)
            val tint = colors.panel.copy(alpha = alpha)
            HazeStyle(
                backgroundColor = if (glass == RevoGlass.Dock) colors.bg else tint,
                tint = HazeTint(tint),
                blurRadius = glass.radius,
                noiseFactor = glass.noise,
            )
        }
        hazeEffect(state = source, style = style)
    } else {
        background(colors.panel.copy(alpha = 0.94f))
    }
}
