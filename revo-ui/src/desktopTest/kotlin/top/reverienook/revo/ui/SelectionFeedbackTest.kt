// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.test.*

class SelectionFeedbackTest {
    private fun PixelMap.ink(): Int = (0 until height).sumOf { y ->
        (0 until width).count { x -> this[x, y].alpha > 0.45f }
    }

    @Test
    fun checkDrawsShortArmFirstAndReversesWithTheCurrentStrokeStillVisible() {
        var selected by mutableStateOf(false)
        var width = -1
        var compositions = 0
        MotionScene(48, 48) {
            RevoCheckIcon(selected, Modifier.onSizeChanged { width = it.width }, Color.Red, 48.dp)
            SideEffect { compositions++ }
        }.use { scene ->
            scene.settle()
            assertEquals(0, scene.frame().ink())
            assertEquals(48, width)
            selected = true
            scene.frame()
            val count = compositions
            val partial = (1..8).asSequence().map { scene.frame() }.first { it[10, 24].alpha > 0.75f }
            assertEquals(0f, partial[39, 14].alpha)
            assertEquals(count, compositions)
            selected = false
            assertTrue(abs(partial.ink() - scene.frame(1).ink()) < 10)
            scene.settle()
            assertEquals(0, scene.frame().ink())
            selected = true
            repeat(4) { scene.frame() }
            scene.motion = RevoMotion.Off
            assertTrue(scene.frame()[39, 14].alpha > 0.75f)
            selected = false
            assertEquals(0, scene.frame().ink())
        }
    }

    @Test
    fun chevronFoldsThroughTheMiddleWithoutPointingAtASide() {
        var open by mutableStateOf(false)
        MotionScene(48, 48) {
            RevoChevronIcon(open, size = 48.dp, tint = Color.Red)
        }.use { scene ->
            assertTrue(scene.frame()[24, 29].alpha > 0.5f)
            open = true
            val frames = List(14) { scene.frame(9) }
            val heights = frames.map { frame ->
                (0..47).count { y -> (0..47).any { x -> frame[x, y].alpha > 0.35f } }
            }
            assertTrue(heights.min() in 3..6 && heights.max() <= 17, heights.toString())
            scene.settle()
            assertTrue(scene.frame()[24, 18].alpha > 0.5f)
            open = false
            repeat(4) { scene.frame() }
            open = true
            val turned = scene.frame()
            assertTrue(turned.ink() > 60)
            scene.settle()
            assertTrue(scene.frame()[24, 18].alpha > 0.5f)
        }
    }

    @Test
    fun markingAMenuRowPreservesATrailingSlotAndDoesNotMoveItsHitArea() {
        for (direction in LayoutDirection.entries) {
            var selected by mutableStateOf(false)
            var clicks = 0
            var trailingWidth = 0
            MotionScene(240, 100, direction) {
                Column {
                    RevoDropdownMenuItem(
                        "Ink", { selected = !selected; clicks++ }, Modifier.height(50.dp), selected = selected,
                    )
                    RevoDropdownMenuItem(
                        "Paper", {}, Modifier.height(50.dp), selected = selected,
                        trailingIcon = {
                            Spacer(Modifier.size(34.dp, 16.dp).onSizeChanged { trailingWidth = it.width })
                        },
                    )
                }
            }.use { scene ->
                fun marked(frame: PixelMap, y0: Int): Int = (y0 until y0 + 50).sumOf { y ->
                    (202..226).count { i ->
                        val ink = frame[if (direction == LayoutDirection.Ltr) i else 239 - i, y]
                        ink.alpha > 0.45f && ink.red > ink.green + 0.25f
                    }
                }
                scene.settle()
                val x = if (direction == LayoutDirection.Ltr) 220f else 20f
                fun click() {
                    scene.pointer(PointerEventType.Press, x, 25f)
                    scene.pointer(PointerEventType.Release, x, 25f)
                }
                click()
                val amount = List(16) { marked(scene.frame(), 0) }
                assertTrue(amount.distinct().size >= 4 && amount.last() > 5, amount.toString())
                assertEquals(0, marked(scene.frame(), 50))
                assertEquals(34, trailingWidth)
                click()
                scene.settle()
                assertEquals(0, marked(scene.frame(), 0))
                assertEquals(2, clicks)
            }
        }
    }

    @Test
    fun unfinishedStepDoesNotLightUpAheadOfTheLineDuringAQuickReversal() {
        for (direction in LayoutDirection.entries) {
            var current by mutableIntStateOf(0)
            MotionScene(400, 68, direction) {
                RevoStepIndicator(listOf("A", "B", "C", "D"), current)
            }.use { scene ->
                val endX = if (direction == LayoutDirection.Ltr) 350 else 49
                scene.settle()
                val pending = scene.frame()[endX, 10]
                current = 3
                repeat(5) { assertEquals(pending, scene.frame()[endX, 10]) }
                current = 0
                repeat(8) { assertEquals(pending, scene.frame()[endX, 10]) }
                current = 3
                scene.settle()
                val done = scene.frame()[endX, 10]
                assertTrue(done.red > done.green + 0.5f)
                scene.motion = RevoMotion.Off
                current = 1
                assertEquals(pending, scene.frame()[endX, 10])
            }
        }
    }

    @Test
    fun radioSelectionKeepsItsGeometryAndStopsAtTheSameRimWhenMotionIsDisabled() {
        var selected by mutableStateOf(false)
        val sizes = mutableSetOf<IntSize>()
        MotionScene(18, 18) {
            RevoRadioButton(selected, null, Modifier.onSizeChanged { sizes += it })
        }.use { scene ->
            scene.settle()
            selected = true
            val frames = List(14) { scene.frame() }
            assertTrue(frames.map { it[4, 8] }.distinct().size > 5)
            scene.settle()
            val ring = scene.frame()
            scene.motion = RevoMotion.Off
            selected = false
            scene.frame()
            selected = true
            val immediate = scene.frame()
            for (x in 0 until 18) assertEquals(ring[x, 9], immediate[x, 9], "x=$x")
            assertEquals(setOf(IntSize(18, 18)), sizes)
        }
    }

    @Test
    fun customSwatchKeepsTheChosenColorLiveAfterThePlusHasBecomeACheck() {
        var selected by mutableStateOf(false)
        var ink by mutableStateOf(Color.Blue)
        MotionScene(76, 38) {
            Row {
                RevoSettingColorSwatch(ink, "Preset", {}, selected = selected)
                RevoSettingColorSwatch(ink, "Custom", {}, selected = selected, custom = true)
            }
        }.use { scene ->
            val rest = scene.frame()[57, 9]
            selected = true
            val frames = List(14) { scene.frame() }
            assertTrue(frames.map { it[57, 9] }.distinct().size > 5)
            assertTrue(frames.all { it[19, 9] == ink })
            scene.settle()
            ink = Color.Green
            assertEquals(ink, scene.frame()[57, 9])
            selected = false
            scene.motion = RevoMotion.Off
            assertEquals(rest, scene.frame()[57, 9])
        }
    }
}
