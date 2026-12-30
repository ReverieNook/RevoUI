// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class DropdownLifecycleTest {
    @Test
    fun tallMenusKeepTextProportionsThroughEntryAndExit() {
        val open = mutableStateOf(true)
        var content: LayoutCoordinates? = null
        val scene = ImageComposeScene(400, 400) {
            RevoTheme {
                Box(Modifier.size(60.dp, 24.dp)) {
                    RevoDropdownMenu(open.value, {}) {
                        Box(Modifier.size(160.dp, 240.dp).onGloballyPositioned { content = it })
                    }
                }
            }
        }
        try {
            var intermediate = false
            for (frame in 0..40) {
                if (frame == 25) Snapshot.withMutableSnapshot { open.value = false }
                scene.render(frame * 16_000_000L).close()
                val box = content?.takeIf { it.isAttached } ?: continue
                val delta = box.localToRoot(Offset(100f, 100f)) - box.localToRoot(Offset.Zero)
                assertEquals(delta.x, delta.y, 0.01f, "frame $frame")
                if (delta.x in 94.1f..99.9f) intermediate = true
            }
            assertTrue(intermediate)
        } finally {
            scene.close()
        }
    }

    @Test
    fun motionChangesCannotRemountAMenuDismissedWhileAnimationsAreOff() {
        val open = mutableStateOf(true)
        val motion = mutableStateOf(RevoMotion.Off)
        var mounts = 0
        var mounted = false
        val scene = ImageComposeScene(420, 320) {
            RevoTheme(RevoStyle(motion = motion.value)) {
                RevoDropdownMenu(open.value, {}) {
                    DisposableEffect(Unit) {
                        mounts++
                        mounted = true
                        onDispose { mounted = false }
                    }
                    Box(Modifier.size(160.dp, 80.dp))
                }
            }
        }
        try {
            var frame = 0L
            fun render(frames: Int) = repeat(frames) { scene.render(++frame * 16_000_000L).close() }
            render(8)
            assertTrue(mounted)
            Snapshot.withMutableSnapshot { open.value = false }
            render(2)
            assertFalse(mounted)
            Snapshot.withMutableSnapshot { motion.value = RevoMotion.Smooth }
            render(6)
            assertEquals(1, mounts)
            assertFalse(mounted)
        } finally {
            scene.close()
        }
    }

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
