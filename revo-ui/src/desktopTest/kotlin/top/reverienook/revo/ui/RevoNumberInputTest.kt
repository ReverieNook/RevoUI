// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalComposeUiApi::class)
class RevoNumberInputTest {
    @Test
    fun touchOnlyCommitsValidNumbersOnConfirmation() {
        for (dark in listOf(false, true)) {
            val commits = mutableListOf<Double>()
            var cancels = 0
            val scene = ImageComposeScene(196, 218) {
                RevoTheme(RevoStyle(dark = dark, motion = RevoMotion.Off)) {
                    RevoNumberInput(
                        "26", { commits.add(it) }, { cancels++ },
                        RevoNumberInputLabels("Backspace", "Clear", "Cancel", "Confirm", "Left", "Right"),
                        range = 0.1..100.0, decimals = 1, unit = "px",
                    )
                }
            }
            fun tap(x: Int, y: Int) {
                for (type in listOf(PointerEventType.Press, PointerEventType.Release)) {
                    scene.sendPointerEvent(type, Offset(x.toFloat(), y.toFloat()), type = PointerType.Touch)
                    scene.render().close()
                }
            }
            try {
                scene.render().close()
                tap(28, 113) // 4
                tap(78, 113) // 5
                tap(78, 113) // 455 outside range
                tap(180, 25)
                assertEquals(emptyList(), commits)
                tap(176, 69) // backspace
                tap(176, 157) // left
                scene.render().use { frame ->
                    val pixels = frame.toComposeImageBitmap().toPixelMap()
                    assertEquals(0f, pixels[0, 0].alpha)
                    assertEquals(pixels[6, 50], pixels[0, 44])
                    assertEquals(pixels[188, 50], pixels[195, 50])
                    assertEquals(pixels[50, 6], pixels[50, 0])
                    assertEquals(pixels[30, 210], pixels[30, 217])
                }
                tap(176, 69) // 4|5 -> |5
                tap(28, 113) // 4|5
                tap(176, 201) // right
                tap(28, 201) // decimal
                tap(78, 113) // 5
                tap(180, 25)
                assertEquals(listOf(45.5), commits)
                tap(176, 113) // clear
                tap(180, 25)
                tap(24, 25) // cancel
                assertEquals(1, cancels)
                assertEquals(listOf(45.5), commits)
            } finally {
                scene.close()
            }
        }
    }
}
