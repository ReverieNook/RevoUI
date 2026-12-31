// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.unit.LayoutDirection
import kotlin.test.*

@OptIn(ExperimentalComposeUiApi::class)
class RevoQuickSliderTest {
    @Test
    fun allTrackStylesFollowTheValueAtRestInMotionAndDuringReversal() {
        for (style in RevoQuickSliderStyle.entries) {
            for ((rtl, vertical) in listOf(false to false, true to false, false to true)) {
                var value by mutableFloatStateOf(0.2f)
                var dragging by mutableStateOf(false)
                MotionScene(
                    if (vertical) 44 else 200, if (vertical) 200 else 44,
                    if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
                ) {
                    Box(Modifier.fillMaxSize()) {
                        QuickSliderTrack(value, style, vertical, 26f, true, dragging, 0f, false)
                    }
                }.use { scene ->
                    fun edge(): Int {
                        val frame = scene.frame()
                        return (0..199).lastOrNull { index ->
                            val x = if (rtl || vertical) 199 - index else index
                            val pixel: Color = if (vertical) frame[22, x] else frame[x, 22]
                            pixel.alpha > 0.5f && pixel.green < 0.55f && pixel.red > pixel.green
                        } ?: -1
                    }
                    scene.settle()
                    val start = edge()
                    val description = "$style rtl=$rtl vertical=$vertical"
                    assertTrue(start in 33..61, "$description start=$start")
                    value = 0.8f
                    val path = List(6) { edge() }
                    assertTrue(path.last() in (start + 36)..(start + 110), "$description $path")
                    dragging = true
                    value = 0.25f
                    assertTrue(edge() in 46..72, description)
                    value = 0.75f
                    assertTrue(edge() in 144..170, description)
                    scene.motion = RevoMotion.Off
                    dragging = false
                    value = 0.2f
                    assertEquals(start, edge(), description)
                }
            }
        }
    }

    @Test
    fun customTooltipAndFinalPositionFollowTheGestureAcrossBothAxes() {
        for (vertical in listOf(true, false)) for (type in listOf(PointerType.Mouse, PointerType.Touch)) {
            val ends = mutableListOf<Pair<Float, Boolean>>()
            var value = 0f
            var taps = 0
            var visible = false
            var enabled by mutableStateOf(true)
            val scene = ImageComposeScene(if (vertical) 32 else 200, if (vertical) 200 else 32) {
                RevoTheme(RevoStyle(motion = RevoMotion.Off)) {
                    RevoQuickSlider(
                        // Deliberately keep the input stale until after release.
                        0f, { value = it }, "S", "0",
                        onInteractionEnd = { v, cancelled -> ends.add(v to cancelled) },
                        tooltip = { visible = it },
                        modifier = Modifier.fillMaxSize(),
                        orientation = if (vertical) Orientation.Vertical else Orientation.Horizontal,
                        enabled = enabled,
                        onClick = { taps++ },
                    )
                }
            }
            try {
                var time = 0L
                fun render() = scene.render(++time * 16_000_000L).close()
                fun send(event: PointerEventType, position: Float) {
                    val p = if (vertical) Offset(16f, 200f - position) else Offset(position, 16f)
                    scene.sendPointerEvent(event, p, type = type, timeMillis = ++time * 16)
                }
                repeat(3) { render() }
                send(PointerEventType.Press, 30f)
                send(PointerEventType.Release, 30f)
                assertEquals(1, taps)
                assertTrue(ends.isEmpty())
                send(PointerEventType.Press, 25f)
                send(PointerEventType.Move, 100f)
                render()
                assertTrue(visible)
                assertEquals(0.5f, value)
                send(PointerEventType.Move, 120f)
                send(PointerEventType.Release, 150f)
                render()
                assertFalse(visible)
                assertEquals(listOf(0.75f to false), ends)
                send(PointerEventType.Press, 50f)
                send(PointerEventType.Move, 100f)
                enabled = false
                repeat(3) { render() }
                assertFalse(visible)
                assertEquals(listOf(0.75f to false, 0.5f to true), ends)
                send(PointerEventType.Release, 100f)
                assertEquals(2, ends.size)
            } finally {
                scene.close()
            }
        }
    }
}
