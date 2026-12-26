// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalComposeUiApi::class)
class DropdownLifecycleTest {
    @Test
    fun aMenuWithAnInputCanCloseAndReopenDuringExit() {
        for (motion in RevoMotion.entries) {
            val open = mutableStateOf(false)
            var mounted = 0
            val scene = ImageComposeScene(420, 320) {
                RevoTheme(RevoStyle(motion = motion)) {
                    RevoDropdownMenu(open.value, {}) {
                        DisposableEffect(Unit) {
                            mounted++
                            onDispose { mounted-- }
                        }
                        RevoTextInput("Ink", {}, "Name", label = "Brush")
                    }
                }
            }
            try {
                var frame = 0L
                fun render(expanded: Boolean, frames: Int) {
                    Snapshot.withMutableSnapshot { open.value = expanded }
                    repeat(frames) { scene.render(++frame * 16_000_000L).close() }
                }
                render(false, 2)
                assertEquals(0, mounted)
                render(true, 10)
                assertEquals(1, mounted)
                render(false, 2)
                render(true, 12)
                assertEquals(1, mounted)
                render(false, 50)
                assertEquals(0, mounted)
                render(true, 10)
                assertEquals(1, mounted)
            } finally {
                scene.close()
            }
        }
    }
}
