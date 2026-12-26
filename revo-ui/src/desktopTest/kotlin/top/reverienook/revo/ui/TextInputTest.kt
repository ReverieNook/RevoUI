// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.KeyEvent as ComposeKeyEvent
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import java.awt.Canvas
import java.awt.event.KeyEvent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class TextInputTest {
    private fun ImageComposeScene.tap(x: Int, y: Int, type: PointerType = PointerType.Touch) {
        for (event in listOf(PointerEventType.Press, PointerEventType.Release)) {
            sendPointerEvent(event, Offset(x.toFloat(), y.toFloat()), type = type)
            render().close()
        }
    }

    @OptIn(InternalComposeUiApi::class)
    private fun ImageComposeScene.typeChar(char: Char) {
        val key = KeyEvent(Canvas(), KeyEvent.KEY_TYPED, 0, 0, KeyEvent.VK_UNDEFINED, char)
        sendKeyEvent(ComposeKeyEvent(Key.Unknown, KeyEventType.Unknown, char.code, nativeEvent = key))
        render().close()
    }

    @Test
    fun clearButtonKeepsEditorUsableAndDisabledFieldIgnoresInput() {
        var text by mutableStateOf("")
        var disabled = ""
        val scene = ImageComposeScene(280, 160) {
            RevoTheme(RevoStyle(motion = RevoMotion.Off)) {
                Column {
                    RevoTextInput(
                        text, { text = it }, "Name", label = "Preset",
                        trailingIcon = if (text.isEmpty()) null else {
                            {
                                RevoIconButton("Clear", { text = "" }, size = 32.dp) { tint, size ->
                                    RevoCloseMark(tint, size)
                                }
                            }
                        },
                    )
                    RevoTextInput(disabled, { disabled = it }, "Disabled", enabled = false)
                }
            }
        }
        try {
            scene.render().close()
            scene.tap(50, 40)
            scene.typeChar('a')
            assertEquals("a", text)
            scene.tap(258, 32)
            assertEquals("", text)
            scene.typeChar('b')
            assertEquals("b", text)
            scene.tap(50, 88)
            scene.typeChar('c')
            assertEquals("", disabled)
        } finally {
            scene.close()
        }
    }

    @Test
    fun searchShowsHoverAndAcceptsTypingImmediatelyAfterClear() {
        for (type in listOf(PointerType.Mouse, PointerType.Touch)) {
            var query by mutableStateOf("")
            val scene = ImageComposeScene(280, 80) {
                RevoTheme(RevoStyle(motion = RevoMotion.Off)) {
                    Column { RevoSearchBar(query, { query = it }, "Search", "Clear") }
                }
            }
            try {
                fun edge() = scene.render().use { it.toComposeImageBitmap().toPixelMap()[140, 0] }
                val rest = edge()
                if (type == PointerType.Mouse) {
                    scene.sendPointerEvent(PointerEventType.Move, Offset(60f, 22f), type = type)
                    repeat(3) { scene.render().close() }
                    assertNotEquals(rest, edge())
                }
                scene.tap(60, 22, type)
                scene.typeChar('a')
                assertEquals("a", query)
                scene.tap(256, 22, type)
                assertEquals("", query)
                scene.typeChar('b')
                assertEquals("b", query, "Lost focus after clearing via $type")
            } finally {
                scene.close()
            }
        }
    }

    @Test
    fun hoverAndFocusKeepLabelInsideTheUnbrokenOutline() {
        for (dark in listOf(false, true)) {
            val scene = ImageComposeScene(560, 160, Density(2f)) {
                RevoTheme(RevoStyle(dark = dark, motion = RevoMotion.Off)) {
                    Column { RevoTextInput("26", {}, "Name", label = "Preset name") }
                }
            }
            try {
                fun frame() = scene.render().use { it.toComposeImageBitmap().toPixelMap() }
                val rest = frame()[260, 1]
                scene.sendPointerEvent(PointerEventType.Move, Offset(80f, 70f), type = PointerType.Mouse)
                repeat(3) { scene.render().close() }
                val hover = frame()[260, 1]
                assertNotEquals(rest, hover)
                scene.tap(80, 70)
                repeat(3) { scene.render().close() }
                val focused = frame()
                assertNotEquals(hover, focused[260, 1])
                for (x in 40..500) assertEquals(focused[260, 1], focused[x, 1])
            } finally {
                scene.close()
            }
        }
    }

    @Test
    fun placeholderAndPasswordHaveTheSameHeightAndGrowWithText() {
        for (scale in listOf(1f, 2f)) {
            var text by mutableStateOf("")
            var height = 0
            val scene = ImageComposeScene(280, 170, Density(1f, scale)) {
                RevoTheme {
                    Column {
                        RevoTextInput(
                            text, {}, "输入密码", Modifier.onSizeChanged { height = it.height },
                            visualTransformation = PasswordVisualTransformation(),
                        )
                    }
                }
            }
            try {
                scene.render().close()
                val initial = height
                if (scale == 1f) assertEquals(44, initial) else assertTrue(initial > 44)
                Snapshot.withMutableSnapshot { text = "secret" }
                scene.render().close()
                assertEquals(initial, height)
            } finally {
                scene.close()
            }
        }
    }

    @Test
    fun longMultilineTextStaysInsideTheVerticalInsets() {
        val scene = ImageComposeScene(280, 100) {
            RevoTheme(RevoStyle(motion = RevoMotion.Off)) {
                Column {
                    RevoTextInput("Line one\nLine two\n".repeat(8), {}, "", Modifier.height(80.dp), maxLines = 6)
                }
            }
        }
        try {
            scene.render().use {
                val pixels = it.toComposeImageBitmap().toPixelMap()
                val ink = (0 until 80).filter { y -> (16..80).any { x -> pixels[x, y].red < 0.6f } }
                assertTrue(ink.isNotEmpty())
                assertTrue(ink.first() >= 10 && ink.last() < 70)
            }
        } finally {
            scene.close()
        }
    }
}
