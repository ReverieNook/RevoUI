// SPDX-License-Identifier: GPL-3.0-or-later
package top.lanrhyme.revo.showcase

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.layout.layout
import top.reverienook.revo.ui.RevoTheme
import top.reverienook.revo.ui.revoEdgeEntrance
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class ShowcasePagesTest {
    @Test
    fun retainedCardsReplayTheirEntranceOnlyWhenThePageIsShown() {
        val current = mutableIntStateOf(0)
        var mounts = 0
        val scene = ImageComposeScene(100, 100) {
            RevoTheme {
                ShowcasePages(current, Modifier.fillMaxSize()) { tab ->
                    if (tab == 1) {
                        val active = LocalPageActive.current
                        Box(Modifier.fillMaxSize().revoEdgeEntrance({ active.value }).background(Color.Red)) {
                            DisposableEffect(Unit) {
                                mounts++
                                onDispose { }
                            }
                        }
                    }
                }
            }
        }
        try {
            var clock = 0L
            fun opacity() = scene.render(++clock * 16_000_000L).use {
                it.toComposeImageBitmap().toPixelMap()[50, 50].alpha
            }
            repeat(12) { opacity() }
            repeat(2) {
                // Apply page changes before the scene advances its synthetic frame clock.
                Snapshot.withMutableSnapshot { current.intValue = 1 }
                val frames = List(60) { opacity() }
                assertTrue(frames.any { it in 0.05f..0.95f })
                assertEquals(1f, frames.last())
                Snapshot.withMutableSnapshot { current.intValue = 0 }
                repeat(4) { opacity() }
                assertEquals(0f, opacity())
            }
            assertEquals(1, mounts)
        } finally {
            scene.close()
        }
    }

    @Test
    fun switchingPagesKeepsTheirLayoutAndOnlyTheVisiblePageAcceptsInput() {
        val current = mutableIntStateOf(0)
        val clicks = mutableListOf<Int>()
        val mounts = IntArray(4)
        val measures = IntArray(4)
        val colors = listOf(Color.Red, Color.Green, Color.Blue, Color.Yellow)
        val scene = ImageComposeScene(260, 100) {
            ShowcasePages(current, Modifier.fillMaxSize()) { tab ->
                DisposableEffect(Unit) {
                    mounts[tab]++
                    onDispose { }
                }
                Box(Modifier.fillMaxSize().background(colors[tab]).layout { measurable, constraints ->
                    measures[tab]++
                    val child = measurable.measure(constraints)
                    layout(child.width, child.height) { child.place(0, 0) }
                }) {
                    val fraction = if (tab == 0) 0.5f else 1f
                    Box(Modifier.fillMaxHeight().fillMaxWidth(fraction).clickable { clicks += tab })
                }
            }
        }
        try {
            var frames = 0L
            fun frame() = scene.render(++frames * 16_000_000L)
            fun tap(x: Float) {
                val point = Offset(x, 50f)
                scene.sendPointerEvent(PointerEventType.Press, point, type = PointerType.Touch)
                scene.sendPointerEvent(PointerEventType.Release, point, type = PointerType.Touch)
                frame().close()
            }
            frame().close()
            // Select before warm-up has completed.
            Snapshot.withMutableSnapshot { current.intValue = 2 }
            repeat(15) { frame().close() }
            val initial = measures.toList()
            val order = listOf(0, 1, 3, 2, 0)
            for (index in order) {
                Snapshot.withMutableSnapshot { current.intValue = index }
                repeat(3) { frame().close() }
                frame().use { assertEquals(colors[index], it.toComposeImageBitmap().toPixelMap()[20, 50]) }
                if (index == 0) tap(215f) // Empty on this page, covered by buttons on all the others.
                tap(50f)
            }
            assertEquals(order, clicks)
            assertEquals(List(4) { 1 }, mounts.toList())
            assertEquals(initial, measures.toList())
        } finally {
            scene.close()
        }
    }
}
