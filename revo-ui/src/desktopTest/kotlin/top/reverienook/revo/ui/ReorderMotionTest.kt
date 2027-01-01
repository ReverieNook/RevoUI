// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class ReorderMotionTest {
    private class Grid(val direction: LayoutDirection = LayoutDirection.Ltr) : AutoCloseable {
        var motion by mutableStateOf(RevoMotion.Smooth)
        var enabled by mutableStateOf(true)
        var accept = true
        val moves = mutableListOf<Pair<Int, Int>>()
        val values = mutableStateListOf(0, 1, 2, 3, 4, 5, 6, 7, 8)
        private var time = 0L
        private val scene = ImageComposeScene(312, 192) {
            val defaults = LocalViewConfiguration.current
            val press = remember(defaults) {
                object : ViewConfiguration by defaults { override val longPressTimeoutMillis = 30L }
            }
            CompositionLocalProvider(
                LocalViewConfiguration provides press,
                LocalLayoutDirection provides direction,
            ) {
                RevoTheme(RevoStyle(motion = motion)) {
                    RevoReorderable(values, { it }, { from, to ->
                        moves.add(from to to)
                        if (accept) values.add(to, values.removeAt(from))
                    }, columns = 3, enabled = enabled) { id, _ ->
                        val ink = if (id == 0) Color.Red else Color.Blue
                        Spacer(Modifier.fillMaxWidth().height(60.dp).background(ink))
                    }
                }
            }
        }

        // The first tile is grabbed 20 px off center, then moved into the second row.
        fun pickup() {
            repeat(3) { frame() }
            pointer(PointerEventType.Press, 30, 30)
            Thread.sleep(70)
            repeat(8) { frame() }
            pointer(PointerEventType.Move, 182, 110)
            repeat(4) { frame() }
            assertTrue(frame() in 201..204)
        }

        fun release() = pointer(PointerEventType.Release, 182, 110)

        private fun pointer(type: PointerEventType, x: Int, y: Int) {
            val local = if (direction == LayoutDirection.Ltr) x else 312 - x
            scene.sendPointerEvent(type, Offset(local.toFloat(), y.toFloat()), type = PointerType.Touch)
        }

        fun frame(): Int {
            time += 16_000_000L
            scene.render(time).close()
            return scene.render(time).use { image ->
                val pixels = image.toComposeImageBitmap().toPixelMap()
                val columns = (0 until pixels.width).filter { x ->
                    val local = if (direction == LayoutDirection.Ltr) x else pixels.width - 1 - x
                    (10 until pixels.height step 20).any { y -> pixels[local, y].red > 0.8f }
                }
                assertTrue(columns.size in 98..104, "One unoccluded tile: ${columns.size}")
                (columns.first() + columns.last() + 1) / 2
            }
        }

        override fun close() = scene.close()
    }

    @Test
    fun dropHandsOffAtTheGrabPointAndSettlesOverTheMovedNeighbors() {
        for (direction in LayoutDirection.entries) Grid(direction).use { grid ->
            grid.pickup()
            grid.release()
            val centers = List(36) { grid.frame() }
            assertEquals(listOf(0 to 4), grid.moves)
            assertEquals(0, grid.values[4])
            assertTrue(centers.first() in 198..204, centers.toString())
            assertTrue(centers.any { it in 165..188 })
            assertTrue(centers.zipWithNext().all { (a, b) -> abs(a - b) < 10 })
            assertEquals(156, centers.last())
        }
    }

    @Test
    fun cancelledAndDeclinedMovesReturnToTheSourceWithoutAnExtraCommit() {
        for (cancel in listOf(true, false)) Grid().use { grid ->
            grid.accept = false
            grid.pickup()
            if (cancel) {
                grid.enabled = false
                grid.frame()
            }
            grid.release()
            val centers = List(36) { grid.frame() }
            assertEquals(if (cancel) emptyList() else listOf(0 to 4), grid.moves)
            assertTrue(centers.first() > 180, centers.toString())
            assertTrue(centers.any { it in 85..150 })
            assertEquals(50, centers.last())
        }
    }

    @Test
    fun offKeepsTheGestureLiveAndDropsAllResidualMotion() {
        for (duringDrag in listOf(false, true)) Grid().use { grid ->
            if (duringDrag) grid.motion = RevoMotion.Off
            grid.pickup()
            grid.release()
            if (!duringDrag) {
                repeat(4) { grid.frame() }
                assertTrue(grid.frame() in 157..200)
                grid.motion = RevoMotion.Off
            }
            assertEquals(156, grid.frame())
            grid.motion = RevoMotion.Smooth
            repeat(4) { assertEquals(156, grid.frame()) }
        }
    }
}
