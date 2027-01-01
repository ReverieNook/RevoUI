// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.test.*

class EditorFocusTest {
    private val Color.accent get() = alpha > 0.5f && red > green + 0.4f && red > blue + 0.4f

    @Test
    fun gradientRimTravelsWithoutTintingSamplesAndCatchesTheVeryLastDragCoordinate() {
        for (direction in LayoutDirection.entries) {
            var selected by mutableIntStateOf(1)
            var ramp by mutableStateOf(
                listOf(
                    RevoGradientStop(0f, Color.Blue), RevoGradientStop(0.3f, Color.Green),
                    RevoGradientStop(0.75f, Color.Cyan), RevoGradientStop(1f, Color.Yellow),
                ),
            )
            MotionScene(300, 60, direction) {
                RevoGradientEditor(ramp, { ramp = it }, selected, { selected = it })
            }.use { scene ->
                fun x(point: Int) = if (direction == LayoutDirection.Ltr) point else 299 - point
                fun stem(image: PixelMap): Int = (0..299).first { image[x(it), 35].accent }
                fun drag(type: PointerEventType, point: Float) {
                    scene.pointer(type, if (direction == LayoutDirection.Ltr) point else 300f - point, 46f)
                }
                scene.settle()
                val rest = scene.frame()
                assertEquals(93, stem(rest))
                selected = 2
                val frames = List(10) { scene.frame() }
                val positions = frames.map(::stem)
                assertTrue(positions.any { it in 130..190 }, positions.toString())
                assertTrue(positions.zipWithNext().all { (a, b) -> a <= b })
                for (image in frames) {
                    assertEquals(Color.Green, image[x(94), 46])
                    assertEquals(Color.Cyan, image[x(220), 46])
                    assertTrue((0..299).all { rest[it, 14] == image[it, 14] })
                }
                drag(PointerEventType.Press, 220f)
                drag(PointerEventType.Move, 178f)
                assertEquals(177, stem(scene.frame()))
                drag(PointerEventType.Release, 156f)
                assertEquals(155, stem(scene.frame()))
                assertEquals(146f / 280, ramp[2].position, 0.0001f)
                selected = 1
                repeat(4) { scene.frame() }
                scene.motion = RevoMotion.Off
                assertEquals(93, stem(scene.frame()))
                selected = -1
                val cleared = scene.frame()
                assertTrue((0..299).none { cleared[it, 35].accent })
            }
        }
    }

    private fun PixelMap.halo(): Offset {
        // A few antialiased edge pixels on the red spline can match the halo's alpha.
        val xs = mutableListOf<Int>()
        val ys = mutableListOf<Int>()
        for (y in 0 until height) for (x in 0 until width) {
            val color = this[x, y]
            if (color.red > 0.98f && color.green < 0.02f && color.blue < 0.02f && abs(color.alpha - 0.3f) < 0.01f) {
                xs += x
                ys += y
            }
        }
        assertTrue(xs.size > 100, "Only ${xs.size} pixels in focus halo")
        return Offset(xs.sorted()[xs.size / 2] + 0.5f, ys.sorted()[ys.size / 2] + 0.5f)
    }

    @Test
    fun curveHighlightFollowsTheActualSplineWithoutResamplingTheHostDuringTravel() {
        var selected by mutableIntStateOf(0)
        var calls = 0
        var references = 0
        fun y(x: Float) = 0.1f + 3.2f * x * (1f - x)
        val points = listOf(Offset(0f, y(0f)), Offset(1f, y(1f)))
        val evaluator: (Float) -> Float = { calls++; y(it) }
        val guides = listOf(RevoCurveReference(Color.Blue) { references++; it })
        MotionScene(240, 240) {
            RevoCurveEditor(
                points, {}, Modifier.size(240.dp), color = Color.Red, selectedIndex = selected,
                evaluate = evaluator, references = guides,
            )
        }.use { scene ->
            scene.settle()
            assertTrue((scene.frame().halo() - Offset(20f, 200f)).getDistance() < 4f)
            selected = 1
            scene.frame()
            val before = calls to references
            val path = List(12) { scene.frame().halo() }
            assertTrue(path.any { it.x in 82f..158f && it.y < 65f }, path.toString())
            for (at in path) {
                val expected = 220f - 200f * y((at.x - 20f) / 200f)
                assertTrue(abs(at.y - expected) < 12f, "Expected $expected, got $at")
            }
            assertEquals(before, calls to references)
            scene.motion = RevoMotion.Off
            selected = 0
            assertTrue((scene.frame().halo() - Offset(20f, 200f)).getDistance() < 4f)
        }
    }
}
