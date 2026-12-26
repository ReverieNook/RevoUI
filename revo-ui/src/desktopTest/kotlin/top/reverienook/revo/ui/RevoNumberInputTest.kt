// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

@OptIn(ExperimentalComposeUiApi::class, InternalComposeUiApi::class)
class RevoNumberInputTest {
    private val labels = RevoNumberInputLabels("Backspace", "Clear", "Cancel", "OK", "Left", "Right")

    private fun ImageComposeScene.typeKeys(keys: List<Key>) {
        for (key in keys) {
            sendKeyEvent(KeyEvent(key, KeyEventType.KeyDown))
            sendKeyEvent(KeyEvent(key, KeyEventType.KeyUp))
        }
    }

    @Test
    fun hardwareKeysEditTheLiveDraftEvenBetweenFrames() {
        val commits = mutableListOf<Double>()
        var cancels = 0
        val scene = ImageComposeScene(196, 218) {
            RevoTheme {
                RevoNumberInput("26", { commits.add(it) }, { cancels++ }, labels, range = -99.0..99.0, decimals = 1)
            }
        }
        try {
            repeat(3) { scene.render().close() }
            scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyUp))
            scene.typeKeys(listOf(Key.Minus, Key.NumPad4, Key.Five, Key.NumPadDot, Key.NumPad6, Key.Seven))
            scene.sendKeyEvent(KeyEvent(Key.NumPadEnter, KeyEventType.KeyDown))
            scene.typeKeys(listOf(Key.NumPadEnter))
            assertEquals(listOf(-45.6), commits)
            scene.typeKeys(listOf(Key.MoveHome, Key.Delete, Key.DirectionRight, Key.Delete, Key.NumPad2))
            scene.typeKeys(listOf(Key.MoveEnd, Key.Backspace, Key.Three, Key.Enter))
            assertEquals(listOf(-45.6, 42.3), commits)
            scene.typeKeys(listOf(Key.C, Key.Enter, Key.One, Key.Zero, Key.Zero, Key.Enter, Key.Escape))
            assertEquals(1, cancels)
            assertEquals(2, commits.size)
            scene.typeKeys(listOf(Key.C, Key.One))
            scene.render().close()
            for (type in listOf(PointerEventType.Press, PointerEventType.Release)) {
                scene.sendPointerEvent(type, Offset(74f, 110f), type = PointerType.Mouse)
                scene.render().close()
            }
            scene.typeKeys(listOf(Key.Comma, Key.NumPad2, Key.Enter))
            assertEquals(listOf(-45.6, 42.3, 15.2), commits)
        } finally {
            scene.close()
        }
    }

    @Test
    fun popupTakesFocusOnOpenAndReopenAndRespectsDisabledKeys() {
        val open = mutableStateOf(false)
        val commits = mutableListOf<Double>()
        var cancelled = 0
        val scene = ImageComposeScene(420, 340) {
            RevoTheme {
                RevoNumberInputPopup(
                    open.value, { open.value = false; cancelled++ }, "26", { commits.add(it); open.value = false },
                    labels, range = 0.0..99.0,
                )
            }
        }
        try {
            var clock = 0L
            fun frames(count: Int) = repeat(count) { scene.render(++clock * 16_000_000L).close() }
            frames(2)
            Snapshot.withMutableSnapshot { open.value = true }
            frames(12)
            scene.typeKeys(listOf(Key.DirectionLeft, Key.Backspace, Key.Minus, Key.Period, Key.Enter))
            frames(2)
            assertEquals(listOf(6.0), commits)
            scene.typeKeys(listOf(Key.Eight, Key.Enter))
            Snapshot.withMutableSnapshot { open.value = true }
            frames(5)
            scene.typeKeys(listOf(Key.Escape))
            frames(20)
            assertEquals(1, cancelled)
            assertEquals(listOf(6.0), commits)
        } finally {
            scene.close()
        }
    }

    @Test
    fun mouseLightsOnlyOneWholeEnabledCell() {
        for (dark in listOf(false, true)) {
            val scene = ImageComposeScene(196, 218) {
                RevoTheme(RevoStyle(dark = dark, motion = RevoMotion.Off)) {
                    RevoNumberInput("26", {}, {}, labels)
                }
            }
            try {
                fun sample(x: Int, y: Int) = scene.render().use { it.toComposeImageBitmap().toPixelMap()[x, y] }
                fun hover(x: Int, y: Int) {
                    val point = Offset(x.toFloat(), y.toFloat())
                    scene.sendPointerEvent(PointerEventType.Move, point, type = PointerType.Mouse)
                    repeat(3) { scene.render().close() }
                }
                val rest = sample(4, 50)
                val disabled = sample(155, 184)
                hover(4, 50)
                val hovered = sample(4, 50)
                assertNotEquals(rest, hovered)
                assertEquals(hovered, sample(44, 80))
                assertEquals(rest, sample(54, 50))
                hover(44, 80)
                assertEquals(hovered, sample(4, 50))
                hover(155, 184)
                assertEquals(rest, sample(4, 50))
                assertEquals(disabled, sample(155, 184))
            } finally {
                scene.close()
            }
        }
    }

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
