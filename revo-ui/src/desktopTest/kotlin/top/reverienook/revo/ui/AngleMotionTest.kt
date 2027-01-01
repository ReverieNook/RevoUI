// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.test.*

class AngleMotionTest {
    @Test
    fun crossingZeroUsesShortArcsInBothDirectionsAndHandlesRepeatedNegativeTurns() {
        var target by mutableFloatStateOf(350f)
        var compositions = 0
        lateinit var angle: State<Float>
        MotionScene(2, 2) {
            angle = rememberRevoAngle(target)
            SideEffect { compositions++ }
        }.use { scene ->
            scene.settle()
            assertEquals(350f, angle.value)
            val reader = angle
            target = 10f
            scene.frame()
            val before = compositions
            val path = List(16) { scene.frame(); angle.value }
            assertTrue(path.all { it in 350f..370f } && path.any { it in 355f..365f }, path.toString())
            assertEquals(before, compositions)
            scene.settle()
            assertEquals(370f, angle.value)
            for (next in listOf(350f, 200f, 50f, -70f, -220f, -350f, -370f, -500f, -630f)) {
                target = next
                scene.settle()
                assertEquals(next, angle.value, 0.01f)
                assertSame(reader, angle)
            }
        }
    }

    @Test
    fun interruptionPicksTheNearestWindingFromTheVisibleAngleAndTrackingIsImmediate() {
        var target by mutableFloatStateOf(0f)
        var tracking by mutableStateOf(false)
        var duration by mutableIntStateOf(400)
        lateinit var angle: State<Float>
        MotionScene(2, 2) {
            angle = rememberRevoAngle(target, tracking, duration)
        }.use { scene ->
            scene.settle()
            target = 145f
            repeat(5) { scene.frame() }
            val first = angle.value
            assertTrue(first in 4f..60f, first.toString())
            target = 255f
            scene.frame(1)
            assertTrue(abs(angle.value - first) < 3f)
            scene.settle()
            scene.frame(400)
            assertEquals(-105f, angle.value, 0.01f)
            tracking = true
            target = 356f
            scene.frame()
            assertEquals(-4f, angle.value)
            tracking = false
            target = 9f
            scene.frame()
            assertTrue(angle.value in -4f..0f)
            scene.motion = RevoMotion.Off
            scene.frame()
            assertEquals(9f, angle.value)
            scene.motion = RevoMotion.Fast
            target = Float.NaN
            duration = 0
            scene.frame()
            assertEquals(0f, angle.value)
        }
    }

    @Test
    fun movingHueCursorNeverInterpolatesTheSampledFieldAndPickingTakesOverImmediately() {
        var hsv by mutableStateOf(RevoHsv(0f, 1f, 1f))
        var events = 0
        MotionScene(240, 240) {
            RevoHsvPicker(hsv, { hsv = it; events++ }, Modifier.size(240.dp))
        }.use { scene ->
            scene.settle()
            hsv = RevoHsv(120f, 1f, 1f)
            val frames = List(6) { scene.frame() }
            assertTrue(frames.all { it[150, 95].green > it[150, 95].red + 0.36f })
            assertTrue(frames.first()[15, 120].blue > 0.85f, frames.map { it[15, 120] }.toString())
            assertTrue(frames.last()[15, 120].green < 0.2f)
            assertEquals(0, events)
            scene.pointer(PointerEventType.Press, 120f, 8f)
            val pressed = scene.frame()
            assertEquals(90f, hsv.hue, 0.01f)
            assertTrue(pressed[127, 8].blue > 0.85f)
            scene.pointer(PointerEventType.Move, 232f, 120f)
            assertEquals(180f, hsv.hue, 0.01f)
            assertTrue(scene.frame()[232, 127].red > 0.85f)
            scene.pointer(PointerEventType.Release, 120f, 232f)
            assertEquals(270f, hsv.hue, 0.01f)
            assertTrue(scene.frame()[127, 232].red > 0.90f)
            scene.settle()
            assertEquals(3, events)
            assertEquals(Color.hsv(270f, 1f, 1f), hsv.toColor())
        }
    }
}
