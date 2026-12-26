// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.test.*

@OptIn(ExperimentalComposeUiApi::class)
class RevoHsvPickerTest {
    @Test
    fun hueSurvivesGrayAndComponentsAreBounded() {
        for (color in listOf(Color.Red, Color.Yellow, Color.Cyan, Color(0xFF2288B6), Color.Black, Color.White)) {
            assertEquals(color.toArgb(), RevoHsv.fromColor(color).toColor().toArgb())
        }
        assertEquals(273f, RevoHsv.fromColor(Color.Gray, fallbackHue = 273f).hue)
        assertEquals(RevoHsv(330f, 1f, 0f), RevoHsv(-30f, 2f, -1f).normalized())
        assertEquals(Color.Black, RevoHsv(Float.NaN, Float.POSITIVE_INFINITY, Float.NaN).toColor())
    }

    @Test
    fun reticleAndTouchCoordinatesRoundTrip() {
        for (shape in RevoHsvShape.entries) {
            for (i in 0..20) for (j in 0..20) {
                val source = RevoHsv(121f, i / 20f, j / 20f)
                val picked = source.pick(source.position(shape), ring = false, shape, snap = false)
                assertEquals(source.value, picked.value, 0.0005f)
                if (j > 0 || shape != RevoHsvShape.Triangle) {
                    assertEquals(source.saturation, picked.saturation, 0.0005f)
                }
            }
            val outside = shape.saturationValue(Offset(10f, -10f))
            assertTrue(outside.x in 0f..1f && outside.y in 0f..1f)
        }
    }

    @Test
    fun allShapesSnapNearWhiteBlackAndPureHue() {
        for (shape in RevoHsvShape.entries) {
            fun snap(s: Float, v: Float): Color {
                val hsv = RevoHsv(120f, s, v)
                return hsv.pick(hsv.position(shape), false, shape, true).toColor()
            }
            assertEquals(Color.White, snap(0.1f, 0.92f))
            assertEquals(Color.Black, snap(0.1f, 0.13f))
            assertEquals(Color.Green, snap(0.9f, 0.94f))
        }
    }

    @Test
    fun squareFillsAllFourCornersEvenWithLargeThemeRadii() {
        val scene = ImageComposeScene(280, 240) {
            RevoTheme(RevoStyle(radius = 28.dp)) {
                RevoHsvPicker(RevoHsv(120f, 0.5f, 0.5f), {}, Modifier.size(280.dp, 240.dp))
            }
        }
        try {
            scene.render().use { image ->
                val pixels = image.toComposeImageBitmap().toPixelMap()
                // The 100 px inner radius puts the square at (69.29, 49.29) .. (210.71, 190.71).
                for (x in listOf(70, 209)) for (y in listOf(50, 189)) {
                    val color = pixels[x, y]
                    assertEquals(1f, color.alpha, "corner at $x, $y")
                    val expected = when {
                        y == 189 -> Color.Black
                        x == 70 -> Color.White
                        else -> Color.Green
                    }
                    assertEquals(expected.red, color.red, 0.03f)
                    assertEquals(expected.green, color.green, 0.03f)
                    assertEquals(expected.blue, color.blue, 0.03f)
                }
                assertEquals(0f, pixels[67, 120].alpha)
            }
        } finally {
            scene.close()
        }
    }

    @Test
    fun renderedPixelsMatchThePickerAfterHueChanges() {
        var shape by mutableStateOf(RevoHsvShape.Square)
        var hsv by mutableStateOf(RevoHsv(0f, 1f, 1f))
        val scene = ImageComposeScene(240, 240) {
            RevoTheme { RevoHsvPicker(hsv, {}, Modifier.size(240.dp), shape) }
        }
        try {
            var clock = 0L
            for (mode in RevoHsvShape.entries) {
                shape = mode
                val mask = mode.mask()
                for (hue in listOf(0f, 83f, 233f, 317f)) {
                    hsv = RevoHsv(hue, 1f, 1f)
                    repeat(2) { scene.render(++clock * 16_000_000L).close() }
                    scene.render(++clock * 16_000_000L).use { image ->
                        val pixels = image.toComposeImageBitmap().toPixelMap()
                        for (s in listOf(0.2f, 0.5f, 0.8f)) for (v in listOf(0.27f, 0.6f, 0.85f)) {
                            val sample = RevoHsv(hue, s, v)
                            val pos = Offset(119.5f, 119.5f) + sample.position(mode) * 100f
                            val actual = pixels[pos.x.roundToInt(), pos.y.roundToInt()]
                            val expected = sample.toColor()
                            val error = maxOf(
                                abs(expected.red - actual.red), abs(expected.green - actual.green),
                                abs(expected.blue - actual.blue),
                            )
                            assertTrue(error < 0.035f, "$mode $sample expected=$expected actual=$actual")
                        }
                    }
                    assertSame(mask, mode.mask())
                }
            }
        } finally {
            scene.close()
        }
    }

    @Test
    fun dragStaysInItsStartingRegionAndCancellationEndsInteraction() {
        for (type in listOf(PointerType.Mouse, PointerType.Touch)) {
            var hsv by mutableStateOf(RevoHsv(10f, 0.4f, 0.8f))
            var enabled by mutableStateOf(true)
            var starts = 0
            var ends = 0
            val scene = ImageComposeScene(240, 240) {
                RevoTheme {
                    RevoHsvPicker(
                        hsv, { hsv = it }, Modifier.size(240.dp),
                        previousColor = Color.White, enabled = enabled,
                        onInteractionStart = { starts++ }, onInteractionEnd = { ends++ },
                    )
                }
            }
            try {
                var clock = 0L
                fun render() = scene.render(++clock * 16_000_000L).close()
                fun send(event: PointerEventType, x: Float, y: Float) {
                    scene.sendPointerEvent(event, Offset(x, y), timeMillis = clock * 16, type = type)
                    render()
                }
                repeat(3) { render() }
                send(PointerEventType.Press, 120f, 8f)
                send(PointerEventType.Move, 162f, 120f)
                send(PointerEventType.Release, 162f, 120f)
                assertEquals(RevoHsv(180f, 0.4f, 0.8f), hsv)
                repeat(2) {
                    send(PointerEventType.Press, 100f, 10f)
                    send(PointerEventType.Release, 100f, 10f)
                }
                assertEquals(60f, hsv.hue)
                send(PointerEventType.Press, 120f, 120f)
                assertEquals(RevoHsv(60f, 0.5f, 0.5f), hsv)
                send(PointerEventType.Move, 4f, 120f)
                assertEquals(RevoHsv(60f, 0f, 0.5f), hsv)
                enabled = false
                repeat(3) { render() }
                assertEquals(4, starts)
                assertEquals(starts, ends)
                send(PointerEventType.Release, 4f, 120f)
                send(PointerEventType.Press, 120f, 120f)
                send(PointerEventType.Release, 120f, 120f)
                assertEquals(4, starts)
            } finally {
                scene.close()
            }
        }
    }
}
