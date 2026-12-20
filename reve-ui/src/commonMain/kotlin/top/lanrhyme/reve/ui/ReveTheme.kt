// SPDX-License-Identifier: GPL-3.0-or-later
package top.lanrhyme.reve.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class ReveMotion(val durationMillis: Int) {
    Smooth(320), Fast(100), Off(0),
}

@Immutable
data class ReveStyle(
    val dark: Boolean = false,
    val accent: Color = Color(0xFF879ED1),
    val radius: Dp = 18.dp,
    val motion: ReveMotion = ReveMotion.Smooth,
) {
    val cardShape get() = RoundedCornerShape(radius.coerceIn(0.dp, 32.dp))
}

private val LocalStyle = staticCompositionLocalOf { ReveStyle() }

object ReveTheme {
    val current: ReveStyle
        @Composable get() = LocalStyle.current
}

internal fun foreground(background: Color): Color =
    if (background.luminance() > 0.179f) Color.Black else Color.White

/** Theme values stay local to their subtree, including in multiple desktop windows. */
@Composable
fun ReveTheme(style: ReveStyle = ReveStyle(), content: @Composable () -> Unit) {
    val accent by animateColorAsState(
        targetValue = style.accent,
        animationSpec = tween(style.motion.durationMillis),
        label = "Reve accent",
    )
    val base = if (style.dark) {
        darkColorScheme(
            background = Color(0xFF141416),
            surface = Color(0xFF1E1E22),
            surfaceVariant = Color(0xFF2A2A2E),
            onSurface = Color(0xFFF5F5F7),
            onSurfaceVariant = Color(0xFFB4B4BF),
            outlineVariant = Color(0xFF38383F),
        )
    } else {
        lightColorScheme(
            background = Color(0xFFF2F2F7),
            surface = Color.White,
            surfaceVariant = Color(0xFFEEEEF3),
            onSurface = Color(0xFF242426),
            onSurfaceVariant = Color(0xFF656570),
            outlineVariant = Color(0xFFE5E5EB),
        )
    }
    val primary = if (style.dark) lerp(accent, Color.White, 0.22f) else lerp(accent, Color.Black, 0.34f)
    val colors = base.copy(
        primary = primary,
        onPrimary = foreground(primary),
        background = lerp(base.background, accent, 0.045f),
        primaryContainer = lerp(base.surface, accent, if (style.dark) 0.24f else 0.16f),
        onPrimaryContainer = base.onSurface,
        onBackground = base.onSurface,
    )
    CompositionLocalProvider(LocalStyle provides style.copy(accent = accent)) {
        MaterialTheme(colorScheme = colors, content = content)
    }
}
