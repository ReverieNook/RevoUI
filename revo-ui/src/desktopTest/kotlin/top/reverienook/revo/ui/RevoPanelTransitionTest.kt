// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class RevoPanelTransitionTest {
    @Test
    fun panelFitsWithoutReflowAndDisposesOnlyTheOutgoingSlot() {
        for (motion in RevoMotion.entries) {
            var collapsed by mutableStateOf(false)
            var compactPresent = false
            var fullPresent = false
            var frame = IntSize.Zero
            var centerX = 0f
            val measured = mutableSetOf<IntSize>()
            val scene = ImageComposeScene(300, 240) {
                RevoTheme(RevoStyle(motion = motion)) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                        RevoPanelTransition(
                            collapsed = collapsed,
                            modifier = Modifier.onGloballyPositioned {
                                frame = it.size
                                centerX = it.positionInRoot().x + it.size.width / 2f
                            },
                            collapsedContent = {
                                DisposableEffect(Unit) {
                                    compactPresent = true
                                    onDispose { compactPresent = false }
                                }
                                Box(Modifier.size(46.dp))
                            },
                        ) {
                            DisposableEffect(Unit) {
                                fullPresent = true
                                onDispose { fullPresent = false }
                            }
                            Box(Modifier.size(212.dp, 180.dp).onSizeChanged { measured += it })
                        }
                    }
                }
            }
            try {
                var clock = 0L
                fun render(): IntSize {
                    scene.render(++clock * 16_000_000L).close()
                    assertTrue(abs(centerX - 150f) <= 0.5f, "$motion center=$centerX frame=$frame")
                    return frame
                }
                repeat(3) { render() }
                val full = IntSize(212, 180)
                val small = IntSize(46, 46)
                assertEquals(full, frame)
                // Publish the write synchronously before sampling the very first frame. A global
                // snapshot write can otherwise race the desktop apply observer under load.
                Snapshot.withMutableSnapshot { collapsed = true }
                val shrink = List(50) { render() }
                assertEquals(small, frame)
                assertFalse(fullPresent)
                assertTrue(compactPresent)
                Snapshot.withMutableSnapshot { collapsed = false }
                val grow = List(50) { render() }
                assertEquals(full, frame)
                assertTrue(fullPresent)
                assertFalse(compactPresent)
                assertEquals(setOf(full), measured)
                if (motion == RevoMotion.Off) {
                    assertTrue(shrink.all { it == small }, "Off: shrink $shrink")
                    assertTrue(grow.all { it == full }, "Off: grow $grow")
                } else {
                    assertTrue(shrink.any { it.width in 47..211 })
                    assertTrue(grow.any { it.width in 47..211 })
                }
            } finally {
                scene.close()
            }
        }
    }
}
