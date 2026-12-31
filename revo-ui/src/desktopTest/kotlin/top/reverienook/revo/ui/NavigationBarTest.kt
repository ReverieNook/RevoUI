// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class NavigationBarTest {
    @Test
    fun stateBackedTabsUpdateTheLensWithoutRecomposingIcons() {
        var page by mutableIntStateOf(0)
        val selected = List(3) { index -> derivedStateOf { page == index } }
        var icons = 0
        val scene = ImageComposeScene(306, 48) {
            RevoTheme {
                RevoNavigationBar {
                    repeat(3) { index ->
                        RevoNavigationBarItem(selected[index], { page = index }, index.toString()) {
                            SideEffect { icons++ }
                        }
                    }
                }
            }
        }
        try {
            var clock = 0L
            fun frame() = scene.render(++clock * 16_000_000L)
            fun selectedAt(x: Int) = frame().use { it.toComposeImageBitmap().toPixelMap()[x, 16].alpha > 0.97f }
            repeat(5) { frame().close() }
            val initial = icons
            assertTrue(initial > 0 && selectedAt(53) && !selectedAt(253))
            scene.sendPointerEvent(PointerEventType.Press, Offset(253f, 24f))
            scene.sendPointerEvent(PointerEventType.Release, Offset(253f, 24f))
            repeat(60) { frame().close() }
            assertEquals(2, page)
            assertTrue(selectedAt(253) && !selectedAt(53))
            page = 1
            repeat(60) { frame().close() }
            assertTrue(selectedAt(153) && !selectedAt(253))
            assertEquals(initial, icons)
        } finally {
            scene.close()
        }
    }

    @Test
    fun tappingTheCurrentTabBetweenFramesLiftsThePillAndSettles() {
        for (motion in RevoMotion.entries) {
            val scene = ImageComposeScene(306, 80) {
                RevoTheme(RevoStyle(motion = motion)) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        RevoNavigationBar {
                            repeat(3) { index ->
                                RevoNavigationBarItem(index == 0, {}, index.toString()) {}
                            }
                        }
                    }
                }
            }
            try {
                var frames = 0L
                fun pillHeight() = scene.render(++frames * 16_000_000L).use { image ->
                    val pixels = image.toComposeImageBitmap().toPixelMap()
                    // The pill is opaque over the translucent dock, including the lifted edges.
                    (0 until pixels.height).count { y -> pixels[53, y].alpha > 0.97f }
                }
                repeat(4) { pillHeight() }
                val initial = pillHeight()
                assertEquals(42, initial)
                val point = Offset(53f, 40f)
                scene.sendPointerEvent(PointerEventType.Press, point)
                scene.sendPointerEvent(PointerEventType.Release, point)
                val heights = List(60) { pillHeight() }
                if (motion == RevoMotion.Off) assertTrue(heights.all { it == initial })
                else assertTrue(heights.max() > initial + 2, "$motion $heights")
                assertEquals(initial, heights.last())
            } finally {
                scene.close()
            }
        }
    }

    @Test
    fun lensCrossingAnIconDoesNotSliceOrDisplaceItsTwoHalves() {
        for (direction in LayoutDirection.entries) {
            var selected by mutableIntStateOf(0)
            MotionScene(406, 48, direction) {
                RevoNavigationBar {
                    repeat(4) { i ->
                        RevoNavigationBarItem(i == selected, { selected = i }, "") {
                            Box(Modifier.size(20.dp, 8.dp).background(Color.Red))
                        }
                    }
                }
            }.use { scene ->
                scene.settle()
                selected = 3
                var largest = 0
                repeat(70) { frame ->
                    val image = scene.frame(5)
                    for (i in 0..3) {
                        val pixels = (3 + 100 * i until 103 + 100 * i).filter {
                            val color = image[it, 24]
                            color.red > 0.9f && color.green < 0.22f && color.blue < 0.22f
                        }
                        assertTrue(pixels.size in 18..24, "$direction frame $frame slot $i $pixels")
                        assertTrue(pixels.last() - pixels.first() < pixels.size + 1, "$pixels")
                        largest = maxOf(largest, pixels.size)
                    }
                }
                assertTrue(largest > 20, "A fully covered icon should still lift")
            }
        }
    }

    @Test
    fun lastPillIsCenteredOnItsSlotEvenWhenTheSlotWidthIsFractional() {
        for (direction in LayoutDirection.entries) {
            // 325 pixels over 7 tabs leaves a 3 px remainder. Multiplying the rounded
            // pill width by the tab index shifts the last tab away from the glyph mask.
            MotionScene(331, 48, direction) {
                RevoNavigationBar {
                    repeat(7) { index ->
                        val selected = if (direction == LayoutDirection.Ltr) index == 6 else index == 0
                        RevoNavigationBarItem(selected, {}, "") {}
                    }
                }
            }.use { scene ->
                scene.settle()
                val pixels = scene.frame()
                val pill = (0 until 331).filter { pixels[it, 22].alpha > 0.97f }
                assertTrue(pill.isNotEmpty())
                val expected = 3 + 325 * 6.5 / 7 - 0.5
                assertEquals(expected, pill.average(), 0.6, "$direction $pill")
            }
        }
    }

    @Test
    fun speedChangeDuringDragDoesNotLoseThePointerOrCommitTwice() {
        for (motion in RevoMotion.entries) {
            var selected by mutableIntStateOf(0)
            val commits = mutableListOf<Int>()
            MotionScene(306, 48) {
                RevoNavigationBar {
                    repeat(3) { i -> RevoNavigationBarItem(i == selected, { commits += i; selected = i }, "") {} }
                }
            }.use { scene ->
                scene.settle()
                scene.pointer(PointerEventType.Press, 53f, 24f)
                scene.pointer(PointerEventType.Move, 146f, 24f)
                scene.frame()
                scene.motion = motion
                scene.frame()
                scene.pointer(PointerEventType.Move, 241f, 24f)
                scene.pointer(PointerEventType.Release, 253f, 24f)
                scene.settle()
                assertEquals(listOf(2), commits, "$motion")
            }
        }
    }

    @Test
    fun tabsAndDragsCommitOnceAndDisabledTargetsOrVerticalScrollNeverCommit() {
        for (direction in LayoutDirection.entries) {
            for (motion in RevoMotion.entries) {
                var selected by mutableIntStateOf(0)
                val commits = mutableListOf<Int>()
                val scene = ImageComposeScene(306, 48) {
                    RevoTheme(RevoStyle(motion = motion)) {
                        CompositionLocalProvider(LocalLayoutDirection provides direction) {
                            RevoNavigationBar {
                                repeat(3) { index ->
                                    RevoNavigationBarItem(
                                        selected == index,
                                        { selected = index; commits += index },
                                        index.toString(),
                                        enabled = index != 1,
                                    ) {}
                                }
                            }
                        }
                    }
                }
                try {
                    var frames = 0L
                    fun frame() = scene.render(++frames * 16_000_000L).close()
                    fun pointer(type: PointerEventType, x: Float, y: Float = 24f) {
                        val px = if (direction == LayoutDirection.Ltr) x else 306f - x
                        scene.sendPointerEvent(type, Offset(px, y))
                        frame()
                    }
                    repeat(3) { frame() }
                    pointer(PointerEventType.Press, 253f)
                    pointer(PointerEventType.Release, 253f)
                    repeat(5) { frame() }
                    assertEquals(listOf(2), commits, "$direction $motion tap")
                    pointer(PointerEventType.Press, 253f)
                    pointer(PointerEventType.Move, 181f)
                    pointer(PointerEventType.Move, 53f)
                    pointer(PointerEventType.Release, 53f)
                    assertEquals(listOf(2, 0), commits, "$direction $motion drag")
                    pointer(PointerEventType.Press, 53f)
                    pointer(PointerEventType.Move, 153f)
                    pointer(PointerEventType.Release, 153f)
                    pointer(PointerEventType.Press, 153f)
                    pointer(PointerEventType.Release, 153f)
                    pointer(PointerEventType.Press, 53f)
                    pointer(PointerEventType.Move, 58f, 90f)
                    pointer(PointerEventType.Release, 253f, 90f)
                    assertEquals(listOf(2, 0), commits, "$direction $motion cancel")
                } finally {
                    scene.close()
                }
            }
        }
    }
}
