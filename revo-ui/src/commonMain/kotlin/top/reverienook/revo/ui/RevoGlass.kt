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

/** Blur, tint and noise presets for a toolbar, popup or floating dock. */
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

/** Samples the background of [RevoGlassHost] when available and uses a tinted surface otherwise. */
@Composable
fun RevoGlassSurface(
    modifier: Modifier = Modifier,
    glass: RevoGlass = RevoGlass.Dock,
    shape: Shape = RoundedCornerShape(RevoTheme.corners.panel),
    content: @Composable BoxScope.() -> Unit,
) {
    GlassContent(modifier.followTouch(4.dp, pressedScale = 0.98f, squash = 0.35f), glass, shape, content)
}

@Composable
private fun GlassContent(
    modifier: Modifier,
    glass: RevoGlass,
    shape: Shape,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = RevoTheme.colors
    CompositionLocalProvider(LocalContentColor provides colors.text) {
        Box(modifier.glassSurface(glass, shape), content = content)
    }
}

/**
 * The soft glass card used by the theme preview. Press near an edge and slide across it.
 * Its surface follows the pointer without claiming taps, scrolling or child gestures.
 * Use [RevoGlassSurface] for a subtler response or set [maxOffset] to zero for a stationary card.
 */
@Composable
fun RevoGlassCard(
    modifier: Modifier = Modifier,
    glass: RevoGlass = RevoGlass.Dock,
    shape: Shape = RoundedCornerShape(RevoTheme.corners.panel),
    maxOffset: Dp = 6.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    GlassContent(modifier.liquidJelly(maxOffset, shape), glass, shape, content)
}

/** The standard ReveriePaint rim. Keep this signature for existing callers. */
@Composable
fun Modifier.glassBorder(shape: Shape): Modifier = glassBorder(shape, width = 0.75.dp)

/**
 * A directional highlight along [shape]. Apply after clipping and painting the surface.
 * [intensity] is a multiplier from 0 (hidden) to 2. A hairline is one physical pixel.
 */
@Composable
fun Modifier.glassBorder(
    shape: Shape = RoundedCornerShape(RevoTheme.corners.panel),
    width: Dp = 0.75.dp,
    intensity: Float = 1f,
): Modifier {
    if (!width.value.isFinite() || width < 0.dp || !intensity.isFinite() || intensity <= 0f) return this
    val strength = intensity.coerceAtMost(2f)
    val dark = RevoTheme.colors.panel.luminance() < 0.5f
    return drawWithCache {
        if (size.isEmpty()) return@drawWithCache onDrawWithContent { drawContent() }
        val top = Color.White.copy(alpha = ((if (dark) 0.20f else 0.72f) * strength).coerceAtMost(1f))
        val bottom = if (dark) Color.White.copy(alpha = 0.05f * strength)
        else Color.Black.copy(alpha = 0.08f * strength)
        val rim = Brush.verticalGradient(listOf(top, bottom))
        val line = Stroke(width.toPx().coerceIn(1f, size.minDimension.coerceAtLeast(1f)))
        val outline = shape.createOutline(size, layoutDirection, this)
        onDrawWithContent {
            drawContent()
            drawOutline(outline, rim, style = line)
        }
    }
}

@Composable
internal fun Modifier.glassSurface(glass: RevoGlass, shape: Shape, opacity: Float? = null): Modifier =
    clip(shape).glassBackground(glass, opacity).glassBorder(shape)

@Composable
private fun Modifier.glassBackground(glass: RevoGlass, opacity: Float?): Modifier {
    val colors = RevoTheme.colors
    val source = LocalGlassSource.current
    return if (source != null && RevoTheme.current.blurEnabled) {
        val style = remember(colors, glass, opacity) {
            val alpha = opacity ?: glass.tintAlpha(colors.panel.luminance() < 0.5f)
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
        background(colors.panel.copy(alpha = opacity ?: 0.94f))
    }
}
