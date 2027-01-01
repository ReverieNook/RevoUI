// SPDX-License-Identifier: GPL-3.0-or-later
package top.lanrhyme.revo.showcase

import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import top.reverienook.revo.ui.RevoCurveStyle
import top.reverienook.revo.ui.RevoGradientStop
import top.reverienook.revo.ui.RevoHsv
import top.reverienook.revo.ui.RevoHsvShape
import top.reverienook.revo.ui.RevoMotion
import top.reverienook.revo.ui.RevoStyle
import top.reverienook.revo.ui.RevoTheme

@OptIn(ExperimentalComposeUiApi::class)
class PreviewCodeTest {
    @Test
    fun codeReadsStateOnDemandAndDoesNotBuildStringsDuringADrag() {
        val code = PreviewCode(Component.Slider)
        val ticks = mutableIntStateOf(0)
        var calls = 0
        val scene = ImageComposeScene(100, 100) {
            code.bind {
                calls++
                sliderSnippet(ticks.intValue / 100f)
            }
        }
        try {
            repeat(20) { tick ->
                Snapshot.withMutableSnapshot { ticks.intValue = tick }
                scene.render().close()
            }
            assertEquals(0, calls)
            assertTrue("mutableFloatStateOf(0.19f)" in code.read())
            assertEquals(1, calls)
        } finally {
            scene.close()
        }
    }

    @OptIn(InternalComposeUiApi::class)
    @Test
    fun searchableMenuExportsTheOriginalIndexAndSameFiveScenes() {
        val code = PreviewCode(Component.SearchableSelect)
        val scene = ImageComposeScene(320, 440) {
            RevoTheme(RevoStyle(motion = RevoMotion.Off)) { SearchableSelectSample(code) }
        }
        try {
            fun settle() = repeat(5) { scene.render().close() }
            fun press(key: Key) {
                scene.sendKeyEvent(KeyEvent(key, KeyEventType.KeyDown))
                scene.sendKeyEvent(KeyEvent(key, KeyEventType.KeyUp))
                settle()
            }
            settle()
            val initial = code.read()
            val items = initial.substringAfter("val scenes = listOf(").substringBefore(")")
            assertEquals(5, items.split(", ").size)
            for (type in listOf(PointerEventType.Press, PointerEventType.Release)) {
                scene.sendPointerEvent(type, Offset(270f, 18f), type = PointerType.Touch)
                settle()
            }
            repeat(4) { press(Key.DirectionDown) }
            press(Key.Enter)
            assertEquals(initial.replace("mutableIntStateOf(0)", "mutableIntStateOf(4)"), code.read())
        } finally {
            scene.close()
        }
    }

    @Test
    fun editorSnapshotsIncludeShapeCoordinatesColorAndSelection() {
        val hsv = hsvSnippet(RevoHsv(350f, 0.125f, 1f), RevoHsvShape.Triangle, Color(0x8A123456))
        assertTrue("RevoHsv(350f, 0.125f, 1f)" in hsv)
        assertTrue("RevoHsvShape.Triangle" in hsv && "Color(0x8A123456)" in hsv)
        val point = Offset(0.500001f, 0.140625f)
        val curve = curveEditorSnippet(listOf(Offset.Zero, point, Offset(1f, 1f)), 1, RevoCurveStyle.Tone)
        assertTrue("RevoCurveStyle.Tone" in curve && "mutableIntStateOf(1)" in curve)
        assertTrue("Offset(0.500001f, 0.140625f)" in curve)
        val stops = listOf(RevoGradientStop(0f, Color(0x00112233)), RevoGradientStop(1f, Color.Black))
        val gradient = gradientEditorSnippet(stops, 0)
        assertTrue("Color(0x00112233)" in gradient && "mutableIntStateOf(0)" in gradient)
        assertTrue("mutableStateListOf(false, true, false)" in filterChipsSnippet(2))
        assertTrue("mutableStateOf(0.125f..50f)" in rangeSliderSnippet(0.125f, 50f))
    }
}
