// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.skiaPaint
import org.jetbrains.skia.FilterBlurMode
import org.jetbrains.skia.MaskFilter

@Composable
internal actual fun inPlatformDialog(): Boolean = false

internal actual val platformSupportsBlur = true
internal actual val platformSupportsWallpaper = false

@Composable
internal actual fun systemPrimary(dark: Boolean): Color? = null

@Composable
internal actual fun rememberTick(): () -> Unit = {}

internal actual fun scrollGlowPaint(color: Color, radiusPx: Float): Paint = Paint().apply {
    this.color = color
    // Android converts the public shadow radius to a Skia Gaussian sigma.
    MaskFilter.makeBlur(FilterBlurMode.NORMAL, radiusPx * 0.57735f + 0.5f).use {
        skiaPaint.maskFilter = it
    }
}
