// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
internal expect fun inPlatformDialog(): Boolean

internal expect val platformSupportsBlur: Boolean
internal expect val platformSupportsWallpaper: Boolean

@Composable
internal expect fun systemPrimary(dark: Boolean): Color?

@Composable
internal expect fun rememberTick(): () -> Unit
