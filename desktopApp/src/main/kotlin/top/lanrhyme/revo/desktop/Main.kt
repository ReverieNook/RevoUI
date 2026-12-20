// SPDX-License-Identifier: GPL-3.0-or-later
package top.lanrhyme.revo.desktop

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import top.lanrhyme.revo.showcase.RevoShowcase

fun main() = application {
    Window(
        title = "Revo UI",
        onCloseRequest = ::exitApplication,
        state = rememberWindowState(width = 1000.dp, height = 780.dp),
    ) {
        RevoShowcase()
    }
}
