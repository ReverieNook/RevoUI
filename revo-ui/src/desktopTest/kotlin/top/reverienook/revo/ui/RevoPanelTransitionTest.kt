// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.IntOffset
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
    fun movingThePanelMovesItsSharedContentInTheSameFrame() {
        var x by mutableIntStateOf(10)
        var collapsed by mutableStateOf(false)
        val scene = ImageComposeScene(350, 120) {
            RevoTheme {
                Box(Modifier.fillMaxSize()) {
                    RevoPanelTransition(
                        collapsed, Modifier.offset { IntOffset(x, 0) },
                        collapsedContent = {
                            Box(Modifier.size(46.dp), contentAlignment = Alignment.Center) {
                                Box(Modifier.revoPanelElement("ink").size(34.dp).background(Color.Red))
                            }
                        },
                    ) {
                        Box(Modifier.size(110.dp, 80.dp)) {
                            Box(Modifier.revoPanelElement("ink").size(18.dp).background(Color.Red))
                        }
                    }
                }
            }
        }
        try {
            var time = 0L
            fun frame() = scene.render(++time * 16_000_000L)
            repeat(4) { frame().close() }
            for (compact in listOf(true, false)) {
                Snapshot.withMutableSnapshot { collapsed = compact }
                repeat(29) { frame().close() }
                for (left in listOf(180, 15, 230, 110, 25)) {
                    Snapshot.withMutableSnapshot { x = left }
                    frame().use { image ->
                        val pixels = image.toComposeImageBitmap().toPixelMap()
                        val y = if (compact) 23 else 9
                        val ink = (0 until 350).filter { pixels[it, y].alpha > 0.9f }
                        assertEquals(left + y, (ink.first() + ink.last() + 1) / 2, "frame $time")
                    }
                }
            }
        } finally {
            scene.close()
        }
    }

    @Test
    fun sharedSwatchStaysVisibleAndReversesFromItsCurrentPosition() {
        var compact by mutableStateOf(true)
        val scene = ImageComposeScene(280, 180) {
            RevoTheme {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    RevoPanelTransition(
                        collapsed = compact,
                        collapsedContent = {
                            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                                Box(Modifier.revoPanelElement("ink").size(32.dp).background(Color.Red))
                            }
                        },
                    ) {
                        Box(Modifier.size(220.dp, 140.dp)) {
                            Box(Modifier.revoPanelElement("ink").size(18.dp).background(Color.Red))
                        }
                    }
                }
            }
        }
        try {
            var frame = 0L
            fun render(): Float = scene.render(++frame * 8_000_000L).use { image ->
                val pixels = image.toComposeImageBitmap().toPixelMap()
                var left = 280
                var right = -1
                for (y in 0 until 180) for (x in 0 until 280) {
                    if (pixels[x, y].alpha < 0.8f) continue
                    left = minOf(left, x)
                    right = maxOf(right, x)
                }
                assertTrue(right - left + 1 in 15..35, "frame $frame range $left..$right")
                (left + right + 1) * 0.5f
            }
            repeat(3) { assertEquals(140f, render(), 1f) }
            Snapshot.withMutableSnapshot { compact = false }
            val start = List(16) { render() }
            assertTrue(start.last() in 45f..125f, "$start")
            Snapshot.withMutableSnapshot { compact = true }
            val back = List(96) { render() }
            assertEquals(140f, back.last(), 1f)
            Snapshot.withMutableSnapshot { compact = false }
            val end = List(96) { render() }
            assertEquals(39f, end.last(), 1f)
            val centers = start + back + end
            assertTrue(centers.zipWithNext().all { (a, b) -> abs(a - b) < 22f }, "$centers")
        } finally {
            scene.close()
        }
    }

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
