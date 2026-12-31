// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.test.*

class SelectionTrackTest {
    private fun PixelMap.highlight(direction: LayoutDirection = LayoutDirection.Ltr): IntRect? {
        var left = width
        var top = height
        var right = 0
        var bottom = 0
        for (y in 0 until height) for (x in 0 until width) {
            val color = this[if (direction == LayoutDirection.Ltr) x else width - x - 1, y]
            if (color.alpha < 0.5f || color.red < 0.95f) continue
            left = minOf(left, x)
            top = minOf(top, y)
            right = maxOf(right, x + 1)
            bottom = maxOf(bottom, y + 1)
        }
        return if (left < right) IntRect(left, top, right, bottom) else null
    }

    @Test
    fun theHighlightCrossesWrappedRowsAndChangesWidthWithoutMovingTheTargets() {
        for (direction in LayoutDirection.entries) {
            var selected by mutableIntStateOf(1)
            var compositions = 0
            var clicks = 0
            MotionScene(160, 84, direction) {
                RevoSelectionTrack(selected, color = Color.Red) {
                    SideEffect { compositions++ }
                    FlowRow(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(40, 94, 70).forEachIndexed { i, w ->
                            Spacer(Modifier.selectionTarget(i).size(w.dp, 28.dp).clickable { selected = i; clicks++ })
                        }
                    }
                }
            }.use { scene ->
                fun frame() = assertNotNull(scene.frame().highlight(direction))
                val first = IntRect(48, 0, 142, 28)
                assertEquals(first, frame(), "$direction")
                scene.settle()
                selected = 2
                assertEquals(first, frame())
                val calls = compositions
                val motion = List(6) { frame() }
                assertTrue(motion.any { it.left in 5..37 && it.top in 6..25 && it.width in 71..91 }, "$motion")
                assertEquals(calls, compositions)
                val x = if (direction == LayoutDirection.Ltr) 16f else 144f
                scene.pointer(PointerEventType.Press, x, 14f)
                scene.pointer(PointerEventType.Release, x, 14f)
                assertTrue(abs(frame().top - motion.last().top) < 6)
                assertEquals(1, clicks)
                assertEquals(0, selected)
                scene.motion = RevoMotion.Off
                assertEquals(IntRect(0, 0, 40, 28), frame())
                scene.motion = RevoMotion.Smooth
                selected = 2
                scene.settle()
                assertEquals(IntRect(0, 36, 70, 64), frame())
            }
        }
    }

    @Test
    fun parentMovementIsImmediateAndRemovedOrEmptyTargetsLeaveNoGhost() {
        var key by mutableStateOf<String?>("live")
        var offset by mutableIntStateOf(10)
        var width by mutableIntStateOf(64)
        var shown by mutableStateOf(true)
        MotionScene(256, 56) {
            RevoSelectionTrack(key, Modifier.offset(offset.dp), color = Color.Red) {
                if (shown) Spacer(Modifier.selectionTarget("live").size(width.dp, 28.dp))
            }
        }.use { scene ->
            scene.settle()
            assertEquals(IntRect(10, 0, 74, 28), scene.frame().highlight())
            offset = 96
            assertEquals(IntRect(96, 0, 160, 28), scene.frame().highlight())
            width = 90
            val travel = List(5) { scene.frame().highlight()!!.width }
            assertTrue(travel.last() in 65..88, "$travel")
            shown = false
            assertNull(scene.frame().highlight())
            shown = true
            assertEquals(IntRect(96, 0, 186, 28), scene.frame().highlight())
            key = null
            assertNull(scene.frame().highlight())
            key = "missing"
            assertNull(scene.frame().highlight())
            key = "live"
            width = 0
            assertNull(scene.frame().highlight())
        }
    }

    @Test
    fun movingHighlightHasOneColorOverBothRestingSurfacesAndTheGap() {
        var active by mutableIntStateOf(0)
        MotionScene(176, 42) {
            RevoSelectionTrack(active, color = Color.Red, itemColor = Color.Blue) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    repeat(2) { Spacer(Modifier.selectionTarget(it).size(80.dp, 42.dp)) }
                }
            }
        }.use { scene ->
            scene.settle()
            assertEquals(Color.Blue, scene.frame()[136, 21])
            active = 1
            // Only inspect the gap while both sides are covered by the same moving pill.
            val crossing = List(12) { scene.frame() }.filter { it[72, 21] == Color.Red && it[101, 21] == Color.Red }
            assertTrue(crossing.size >= 2)
            crossing.forEach { image -> assertTrue((72..101).all { image[it, 21] == Color.Red }) }
            scene.settle()
            val settled = scene.frame()
            assertEquals(Color.Blue, settled[40, 21])
            assertEquals(Color.Red, settled[136, 21])
        }
    }

    @Test
    fun choiceChipsWrapAndOnlyTheEnabledPressedItemSelects() {
        var selected by mutableIntStateOf(-1)
        var enabled by mutableStateOf(true)
        val clicks = mutableListOf<Int>()
        MotionScene(112, 140) {
            RevoChoiceGroup(
                listOf("Morning", "Evening"), selected, { selected = it; clicks += it }, enabled = enabled,
            )
        }.use { scene ->
            fun tap(y: Float) {
                scene.pointer(PointerEventType.Press, 30f, y)
                scene.pointer(PointerEventType.Release, 30f, y)
                scene.frame()
            }
            scene.settle()
            tap(18f)
            tap(64f)
            enabled = false
            scene.frame()
            tap(18f)
            assertEquals(listOf(0, 1), clicks)
        }
    }
}
