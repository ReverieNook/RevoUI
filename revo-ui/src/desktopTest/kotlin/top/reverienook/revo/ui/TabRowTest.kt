// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class TabRowTest {
    private class Tabs(direction: LayoutDirection = LayoutDirection.Ltr) : AutoCloseable {
        var selected by mutableIntStateOf(0)
        var motion by mutableStateOf(RevoMotion.Smooth)
        var count by mutableIntStateOf(4)
        private var tick = 0L
        private val scene = ImageComposeScene(400, 48) {
            RevoTheme(RevoStyle(motion = motion)) {
                CompositionLocalProvider(LocalLayoutDirection provides direction) {
                    RevoTabRow(listOf("A", "B", "C", "D").take(count), selected, { selected = it })
                }
            }
        }

        fun frame(): IntRange {
            val time = ++tick * 16_000_000L
            // Flush draw invalidations from the springs before sampling at the same frame time.
            scene.render(time).close()
            return scene.render(time).use { image ->
                val pixels = image.toComposeImageBitmap().toPixelMap()
                val ink = (0 until pixels.width).filter { pixels[it, 46].alpha > 0.5f }
                ink.first()..ink.last()
            }
        }

        fun hover(x: Float) {
            scene.sendPointerEvent(PointerEventType.Move, Offset(x, 24f), type = PointerType.Mouse)
        }

        fun moveTo(index: Int, frames: Int = 42): List<IntRange> {
            selected = index
            return List(frames) { frame() }
        }

        override fun close() = scene.close()
    }

    @Test
    fun movingAcrossTabsDoesNotMoveTheUnderlineOrSelectATab() {
        Tabs().use { tabs ->
            val rest = tabs.frame()
            for (x in listOf(150f, 350f, 250f, 50f)) {
                tabs.hover(x)
                repeat(12) { assertEquals(rest, tabs.frame()) }
                assertEquals(0, tabs.selected)
            }
        }
    }

    @Test
    fun longerTripsStretchFurtherThenReturnToRestInBothDirections() {
        for (motion in listOf(RevoMotion.Smooth, RevoMotion.Fast)) {
            Tabs().use { tabs ->
                tabs.motion = motion
                repeat(3) { assertEquals(32..67, tabs.frame()) }
                val short = tabs.moveTo(1)
                val long = tabs.moveTo(3)
                assertTrue(short.maxOf { it.count() } > 50)
                assertTrue(long.maxOf { it.count() } > short.maxOf { it.count() } + 15)
                assertEquals(132..167, short.last())
                assertEquals(332..367, long.last())
                assertEquals(32..67, tabs.moveTo(0).last())
            }
        }
    }

    @Test
    fun changingDirectionMidFlightKeepsTheLineContinuousAndMirrorsInRtl() {
        for (direction in LayoutDirection.entries) {
            Tabs(direction).use { tabs ->
                repeat(3) { tabs.frame() }
                val forward = tabs.moveTo(3, frames = 7)
                val reverse = tabs.moveTo(0)
                assertTrue(forward.last().count() > 70)
                assertTrue(abs(forward.last().first - reverse.first().first) < 50)
                assertTrue(abs(forward.last().last - reverse.first().last) < 50)
                assertTrue((forward + reverse).all { it.count() >= 35 })
                assertEquals(if (direction == LayoutDirection.Ltr) 32..67 else 332..367, reverse.last())
            }
        }
    }

    @Test
    fun disablingMotionAndRemovingTabsSnapToTheValidSelection() {
        Tabs().use { tabs ->
            repeat(3) { tabs.frame() }
            assertTrue(tabs.moveTo(3, frames = 7).last().count() > 70)
            tabs.motion = RevoMotion.Off
            assertEquals(332..367, tabs.frame())
            tabs.selected = 0
            assertEquals(32..67, tabs.frame())
            tabs.motion = RevoMotion.Smooth
            assertEquals(32..67, tabs.frame())
            tabs.moveTo(3, frames = 7)
            tabs.count = 2
            assertEquals(282..317, tabs.frame())
        }
    }
}
