// SPDX-License-Identifier: GPL-3.0-or-later
// Corner tokens and theme resolution adapted from ReveriePaint ui/theme/Theme.kt
package top.reverienook.revo.ui

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** [accent] is a seed. Supply [primary] for a color already resolved by another theme. */
@Immutable
data class RevoStyle(
    val dark: Boolean = false,
    val accent: Color = Color(0xFF879ED1),
    val radius: Dp = 18.dp,
    val motion: RevoMotion = RevoMotion.Smooth,
    val palette: RevoPalette = RevoPalette.Morandi,
    val contrast: RevoContrast = RevoContrast.Standard,
    val blurEnabled: Boolean = true,
    val followWallpaper: Boolean = false,
    val primary: Color = Color.Unspecified,
) {
    val corners = RevoCorners(radius.value / 18f)
    val smoothCardShape get() = RevoSmoothCornerShape(corners.card)
    val cardShape get() = RoundedCornerShape(corners.card)
}

/** Semantic corner sizes scaled from the theme radius. Finite scale values are clamped to 0 through 1.6. */
@Immutable
class RevoCorners(scale: Float = 1f) {
    val scale = if (scale.isFinite()) scale.coerceIn(0f, 1.6f) else 1f
    val xs = 4.dp * this.scale
    val sm = 8.dp * this.scale
    val md = 12.dp * this.scale
    val lg = 16.dp * this.scale
    val card = 18.dp * this.scale
    val panel = 20.dp * this.scale
    val dialog = 24.dp * this.scale

    /** Scales a base size once. Pass already scaled tokens directly to [RevoSmoothCornerShape]. */
    fun smoothShape(base: Dp) = RevoSmoothCornerShape(base * scale)

    fun shape(base: Dp) = RoundedCornerShape(base * scale)
}

internal val LocalRevoStyle = compositionLocalOf { RevoStyle() }
internal val LocalRevoColors = compositionLocalOf {
    buildThemeColors(false, monetPrimary(RevoStyle().accent, false))
}

/** Theme values for the current composition and platform capabilities for blur and wallpaper colors. */
object RevoTheme {
    val current: RevoStyle @Composable get() = LocalRevoStyle.current
    val colors: RevoColors @Composable get() = LocalRevoColors.current
    val corners: RevoCorners @Composable get() = current.corners
    val motion: RevoMotion @Composable get() = current.motion
    internal val compactSurface: Color
        @Composable get() = if (current.dark) colors.panelHi.copy(alpha = 0.78f) else colors.panelHi
    internal val popupSurface: Color
        @Composable get() = if (current.dark) {
            colors.panelHi.copy(alpha = 0.32f).compositeOver(colors.panel)
        } else colors.panel
    val supportsBlur get() = platformSupportsBlur
    val supportsWallpaper get() = platformSupportsWallpaper
}

/** Provides colors, shape and motion to [content]. An explicit primary color takes precedence over wallpaper. */
@Composable
fun RevoTheme(style: RevoStyle = RevoStyle(), content: @Composable () -> Unit) {
    val wallpaper = if (style.followWallpaper && style.primary == Color.Unspecified) {
        systemPrimary(style.dark)
    } else {
        null
    }
    // Keep expensive HCT conversion independent of slider, surface and motion changes.
    val primary = remember(style.primary, wallpaper, style.accent, style.dark) {
        when {
            style.primary != Color.Unspecified -> style.primary
            wallpaper != null -> wallpaper
            else -> monetPrimary(style.accent, style.dark)
        }
    }
    val colors = remember(primary, style.dark, style.contrast, style.palette) {
        buildThemeColors(style.dark, primary, style.contrast, style.palette)
    }
    val scheme = remember(colors, style.dark) {
        val base = if (style.dark) darkColorScheme() else lightColorScheme()
        base.copy(
            background = colors.bg,
            onBackground = colors.text,
            surface = colors.panel,
            surfaceVariant = colors.panelHi,
            onSurface = colors.text,
            onSurfaceVariant = colors.subText,
            outlineVariant = colors.hairline,
            primary = colors.accent,
            onPrimary = colors.onAccent,
            primaryContainer = colors.panelHi,
            onPrimaryContainer = colors.text,
            error = colors.error,
            scrim = colors.scrim,
        )
    }

    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(
            LocalRevoStyle provides style,
            LocalRevoColors provides colors,
            LocalIndication provides LiquidIndication,
            content = content,
        )
    }
}
