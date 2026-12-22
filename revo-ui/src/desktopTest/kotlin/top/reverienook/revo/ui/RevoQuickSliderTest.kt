// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import kotlin.test.*

@OptIn(ExperimentalComposeUiApi::class)
class RevoQuickSliderTest {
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
