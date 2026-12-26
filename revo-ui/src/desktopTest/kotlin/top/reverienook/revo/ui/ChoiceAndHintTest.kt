// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

@OptIn(ExperimentalComposeUiApi::class, InternalComposeUiApi::class)
class ChoiceAndHintTest {
    private val style = RevoStyle(motion = RevoMotion.Off)

    private fun ImageComposeScene.settle() = repeat(5) { render().close() }

    private fun ImageComposeScene.tap(x: Int, y: Int) {
        for (event in listOf(PointerEventType.Press, PointerEventType.Release)) {
            sendPointerEvent(event, Offset(x.toFloat(), y.toFloat()), type = PointerType.Touch)
            settle()
        }
    }

    @Test
    fun selectHandlesInvalidIndicesDuplicateLabelsAndEmptyOptions() {
        var index by mutableIntStateOf(-1)
        var items by mutableStateOf(listOf("PNG", "PNG", "WebP"))
        val changes = mutableListOf<Int>()
        val scene = ImageComposeScene(240, 320) {
            RevoTheme(style) {
                Column { RevoSelect(items, index, { changes.add(it); index = it }, placeholder = "Format") }
            }
        }
        try {
            fun press(key: Key) {
                scene.sendKeyEvent(KeyEvent(key, KeyEventType.KeyDown))
                scene.sendKeyEvent(KeyEvent(key, KeyEventType.KeyUp))
                scene.settle()
            }
            scene.settle()
            press(Key.Tab)
            press(Key.DirectionDown)
            press(Key.DirectionDown)
            press(Key.MoveEnd)
            press(Key.DirectionDown)
            press(Key.MoveHome)
            assertEquals(listOf(0, 1, 2, 0), changes)
            scene.tap(60, 22)
            scene.tap(60, 122)
            assertEquals(1, index)
            scene.tap(60, 22)
            Snapshot.withMutableSnapshot { items = emptyList() }
            scene.settle()
            press(Key.DirectionDown)
            scene.tap(60, 22)
            scene.tap(60, 80)
            assertEquals(listOf(0, 1, 2, 0, 1), changes)
        } finally {
            scene.close()
        }
    }

    @Test
    fun stepsKeepOriginalIndicesAfterWrappingAndMirroring() {
        for (direction in LayoutDirection.entries) {
            for (scale in listOf(1f, 1.5f)) {
                val changes = mutableListOf<Int>()
                val scene = ImageComposeScene(268, 300, Density(1f, scale)) {
                    RevoTheme(style) {
                        CompositionLocalProvider(LocalLayoutDirection provides direction) {
                            Column {
                                RevoStepIndicator(emptyList(), 0)
                                RevoStepIndicator(listOf("Edit", "Preview", "Export"), 1) { changes.add(it) }
                                RevoStepIndicator(listOf("Read only"), 4)
                            }
                        }
                    }
                }
                try {
                    scene.settle()
                    if (scale == 1f) {
                        val first = if (direction == LayoutDirection.Ltr) 44 else 224
                        scene.tap(first, 20)
                        scene.tap(134, 20)
                        scene.tap(268 - first, 20)
                        scene.tap(134, 88)
                    } else {
                        scene.tap(68, 24)
                        scene.tap(68, 80)
                        scene.tap(68, 132)
                        scene.tap(68, 193)
                    }
                    assertEquals(listOf(0, 2), changes)
                } finally {
                    scene.close()
                }
            }
        }
    }

    @Test
    fun tooltipFitsAroundTheWindowEdges() {
        fun place(anchor: IntRect, popup: IntSize) = TooltipPosition(6).calculatePosition(
            anchor, IntSize(180, 120), LayoutDirection.Rtl, popup,
        )
        assertEquals(IntOffset(0, 38), place(IntRect(0, 0, 32, 32), IntSize(80, 30)))
        assertEquals(IntOffset(100, 52), place(IntRect(148, 88, 180, 120), IntSize(80, 30)))
        assertEquals(IntOffset.Zero, place(IntRect(0, 0, 32, 32), IntSize(200, 160)))
    }

    @Test
    fun toolbarHintsMirrorAndChangeSidesWithoutCoveringTheAnchor() {
        fun place(
            side: RevoTooltipPlacement,
            direction: LayoutDirection = LayoutDirection.Ltr,
            anchor: IntRect = IntRect(90, 48, 122, 80),
            width: Int = 64,
        ) = TooltipPosition(0, side).calculatePosition(anchor, IntSize(220, 140), direction, IntSize(width, 40))
        assertEquals(IntOffset(122, 44), place(RevoTooltipPlacement.End))
        assertEquals(IntOffset(26, 44), place(RevoTooltipPlacement.End, LayoutDirection.Rtl))
        assertEquals(IntOffset(26, 44), place(RevoTooltipPlacement.Start))
        assertEquals(IntOffset(74, 8), place(RevoTooltipPlacement.Above))
        assertEquals(IntOffset(74, 80), place(RevoTooltipPlacement.Below))
        assertEquals(IntOffset(33, 44), place(RevoTooltipPlacement.Start, anchor = IntRect(1, 48, 33, 80)))
        assertEquals(IntOffset(36, 8), place(RevoTooltipPlacement.End, width = 140))
    }

    @Test
    fun controlledHintAcceptsOneClickAndDoesNotBlockTheToolbarAfterDismissal() {
        var visible by mutableStateOf(true)
        var taps = 0
        var hints = 0
        val scene = ImageComposeScene(240, 120) {
            RevoTheme(style) {
                Column {
                    Box {
                        RevoTextButton({ taps++ }, Modifier.size(64.dp, 44.dp)) { Text("Ink") }
                        RevoTooltipPopup(visible, "Brush", RevoTooltipPlacement.End) {
                            hints++
                            visible = false
                        }
                    }
                }
            }
        }
        try {
            scene.settle()
            scene.tap(88, 22)
            assertEquals(1, hints)
            scene.tap(88, 22)
            scene.tap(32, 22)
            assertEquals(1, taps)
            assertEquals(1, hints)
        } finally {
            scene.close()
        }
    }

    @Test
    fun hoverShowsAHintWithoutInterceptingTheAnchorAction() {
        var clicks = 0
        var enabled by mutableStateOf(true)
        val scene = ImageComposeScene(200, 160) {
            RevoTheme(style) {
                Box(Modifier.size(200.dp, 160.dp).background(Color.White)) {
                    RevoTooltip("Keep", enabled = enabled) {
                        RevoTextButton({ clicks++ }, Modifier.width(100.dp)) { Text("Save") }
                    }
                }
            }
        }
        try {
            fun sample() = scene.render().use { it.toComposeImageBitmap().toPixelMap()[35, 64] }
            val rest = sample()
            scene.sendPointerEvent(PointerEventType.Move, Offset(40f, 22f), type = PointerType.Mouse)
            scene.settle()
            assertNotEquals(rest, sample())
            Snapshot.withMutableSnapshot { enabled = false }
            scene.settle()
            assertEquals(rest, sample())
            scene.tap(40, 22)
            assertEquals(1, clicks)
        } finally {
            scene.close()
        }
    }
}
