// SPDX-License-Identifier: GPL-3.0-or-later
package top.lanrhyme.reve.desktop

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import top.lanrhyme.reve.showcase.ReveShowcase

fun main() = application {
    Window(
        title = "Reve UI",
        onCloseRequest = ::exitApplication,
        state = rememberWindowState(width = 1000.dp, height = 680.dp),
    ) {
        ReveShowcase()
    }
}
