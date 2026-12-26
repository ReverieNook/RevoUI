// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.nativePaint
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider

@Composable
internal actual fun inPlatformDialog(): Boolean = LocalView.current.parent is DialogWindowProvider

internal actual val platformSupportsBlur get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
internal actual val platformSupportsWallpaper get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

@Composable
internal actual fun systemPrimary(dark: Boolean): Color? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
    val context = LocalContext.current
    return remember(dark, context, LocalConfiguration.current) {
        runCatching {
            if (dark) dynamicDarkColorScheme(context).primary else dynamicLightColorScheme(context).primary
        }.getOrNull()
    }
}

@Composable
internal actual fun rememberTick(): () -> Unit {
    val view = LocalView.current
    return remember(view) { { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) } }
}

internal actual fun scrollGlowPaint(color: Color, radiusPx: Float): Paint = Paint().apply {
    nativePaint.apply {
        this.color = color.copy(alpha = 0f).toArgb()
        setShadowLayer(radiusPx, 0f, 0f, color.toArgb())
    }
}
