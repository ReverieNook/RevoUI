// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

internal actual val platformSupportsBlur = true
internal actual val platformSupportsWallpaper = false

@Composable
internal actual fun systemPrimary(dark: Boolean): Color? = null

@Composable
internal actual fun rememberTick(): () -> Unit = {}
