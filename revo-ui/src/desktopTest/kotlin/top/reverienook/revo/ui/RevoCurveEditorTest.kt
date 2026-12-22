// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import kotlin.test.*

@OptIn(ExperimentalComposeUiApi::class)
class RevoCurveEditorTest {
    private val line = listOf(Offset.Zero, Offset(1f, 1f))

    @Test
    fun plotAndHitTestingUseTheSameCoordinates() {
        val plot = CurvePlot(360f, 160f, 20f)
        assertEquals(Offset(20f, 180f), plot.screen(0f, 0f))
        assertEquals(Offset(380f, 20f), plot.screen(1f, 1f))
        assertEquals(Offset(0.25f, 0.75f), plot.value(plot.screen(0.25f, 0.75f)))
        val close = listOf(Offset(0.45f, 0.5f), Offset(0.5f, 0.5f))
        assertEquals(1, plot.nearest(close, Offset(199f, 100f), 36f))
        assertFalse(CurvePlot(0f, 0f, 20f).valid)
        assertFalse(emptyList<Offset>().validCurve())
        assertFalse(line.reversed().validCurve())
        assertFalse((line + Offset.Unspecified).validCurve())
    }

    @Test
    fun denseImportedPointsCannotCrossOrCauseAnEmptyClampRange() {
        val dense = listOf(Offset.Zero, Offset(0.01f, 0.7f), Offset(0.015f, 0.8f), Offset(1f, 1f))
        assertEquals(-1, dense.insertionIndex(Offset(0.005f, 0.5f), 0.02f))
        assertEquals(Offset(0.01f, 0.3f), dense.movePoint(1, Offset(0.5f, 0.3f), 0.02f))
        assertEquals(Offset(0.98f, 1f), dense.movePoint(2, Offset(1f, 2f), 0.02f))
    }

    private class Editor(val type: PointerType, val style: RevoCurveStyle, limit: Int) {
        var points by mutableStateOf(listOf(Offset.Zero, Offset(1f, 1f)))
        var selected by mutableIntStateOf(-1)
        var enabled by mutableStateOf(true)
        var time = 1000L
        val scene = ImageComposeScene(240, 240) {
            RevoTheme {
                RevoCurveEditor(
                    points, { points = it }, Modifier.fillMaxSize(), style, maxPoints = limit,
                    selectedIndex = selected, onSelectionChange = { selected = it }, enabled = enabled,
                )
            }
        }
        fun render() = scene.render(time++ * 1_000_000L).close()
        private fun send(event: PointerEventType, x: Float, y: Float, frame: Boolean = true) {
            time += 16
            scene.sendPointerEvent(event, Offset(x, y), timeMillis = time, type = type)
            if (frame) render()
        }
        fun press(x: Float, y: Float, frame: Boolean = true) = send(PointerEventType.Press, x, y, frame)
        fun move(x: Float, y: Float) = send(PointerEventType.Move, x, y)
        fun release(x: Float, y: Float) = send(PointerEventType.Release, x, y)
        fun tap(x: Float, y: Float) {
            press(x, y)
            release(x, y)
        }
    }

    private fun withInput(
        style: RevoCurveStyle = RevoCurveStyle.Response,
        limit: Int = 6,
        test: Editor.() -> Unit,
    ) {
        for (type in listOf(PointerType.Mouse, PointerType.Touch)) {
            val editor = Editor(type, style, limit)
            try {
                repeat(3) { editor.render() }
                editor.test()
            } finally {
                editor.scene.close()
            }
        }
    }

    @Test
    fun insertionAndDragBeforeTheNextFrameKeepTheSamePoint() = withInput(limit = 3) {
        press(100f, 100f, frame = false)
        move(120f, 70f)
        release(120f, 70f)
        assertEquals(listOf(Offset.Zero, Offset(0.5f, 0.75f), Offset(1f, 1f)), points)
        assertEquals(1, selected)
        tap(180f, 160f)
        assertEquals(3, points.size)
        tap(120f, 70f)
        tap(120f, 70f)
        assertEquals(line, points)
        assertEquals(-1, selected)
    }

    @Test
    fun lastPositionOnReleaseIsAppliedWithoutMovingOnSelection() = withInput {
        tap(120f, 120f)
        tap(140f, 120f)
        assertEquals(Offset(0.5f, 0.5f), points[1])
        time += 500L
        press(120f, 120f)
        move(148f, 102f)
        release(170f, 70f)
        assertEquals(Offset(0.75f, 0.75f), points[1])
    }

    @Test
    fun endpointsStayPinnedAndDeletionRequiresReleasingOutside() = withInput {
        press(20f, 220f)
        move(180f, -60f)
        release(180f, -60f)
        assertEquals(Offset(0f, 1f), points.first())
        assertEquals(2, points.size)
        press(120f, 120f)
        move(280f, 90f)
        move(120f, 120f)
        release(120f, 120f)
        assertEquals(3, points.size)
        press(120f, 120f)
        move(120f, 281f)
        release(120f, 281f)
        assertEquals(2, points.size)
        assertEquals(-1, selected)
    }

    @Test
    fun toneLeavesRemovalToTheHostAndKeepsOneLevelOfSpacing() = withInput(RevoCurveStyle.Tone) {
        tap(14f, 120f)
        assertEquals(line, points)
        repeat(3) { tap(120f, 120f) }
        assertEquals(1, selected)
        press(120f, 120f)
        move(-80f, 120f)
        release(-80f, 120f)
        assertEquals(3, points.size)
        assertEquals(Offset(1f / 255f, 0.5f), points[1])
    }

    @Test
    fun disabledEditorAndInvalidInputDoNotEmitEdits() = withInput {
        enabled = false
        repeat(2) { render() }
        tap(100f, 100f)
        assertEquals(line, points)
        enabled = true
        points = emptyList()
        repeat(2) { render() }
        tap(120f, 120f)
        assertTrue(points.isEmpty())
    }

    @Test
    fun toneDrawsCustomEvaluationAndReferenceAtTheirMappedHeights() {
        val scene = ImageComposeScene(240, 240) {
            RevoTheme {
                RevoCurveEditor(
                    line, {}, style = RevoCurveStyle.Tone, color = Color.Red, evaluate = { 0.25f },
                    // Align the 1.2 px reference stroke with the pixel center at y = 67.5.
                    references = listOf(RevoCurveReference(Color.Blue) { 1f - 53.5f / 212f }),
                )
            }
        }
        try {
            scene.render(0L).use { image ->
                val pixels = image.toComposeImageBitmap().toPixelMap()
                val active = pixels[105, 173]
                val reference = pixels[105, 67]
                assertTrue(active.red > 0.95f && active.blue < 0.1f, "active=$active")
                assertTrue(reference.blue > 0.95f && reference.red < 0.1f, "reference=$reference")
            }
        } finally {
            scene.close()
        }
    }
}
