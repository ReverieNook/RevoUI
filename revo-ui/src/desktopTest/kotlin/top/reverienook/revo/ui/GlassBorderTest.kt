// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class GlassBorderTest {
    // At 3 px/dp the clipped 0.75 dp stroke covers one full pixel at each edge.
    private fun renderSurface(dark: Boolean, content: @Composable (Modifier) -> Unit): PixelMap {
        val scene = ImageComposeScene(432, 144, density = Density(3f)) {
            RevoTheme(RevoStyle(dark = dark, motion = RevoMotion.Off, blurEnabled = false)) {
                Box(Modifier.fillMaxSize().background(RevoTheme.colors.bg)) {
                    content(Modifier.fillMaxSize())
                }
            }
        }
        return try {
            scene.render(0).use { it.toComposeImageBitmap().toPixelMap() }
        } finally {
            scene.close()
        }
    }

    private fun PixelMap.assertRim(dark: Boolean) {
        val x = width / 2
        val fill = this[x, height / 2]
        val top = this[x, 0].red
        val bottom = this[x, height - 1].red
        assertTrue(top > fill.red, "Top edge should catch light")
        assertTrue(if (dark) bottom > fill.red && bottom < top else bottom < fill.red)
        assertEquals(fill, this[x, 3])
        assertEquals(fill, this[x, height - 4])
    }

    private fun PixelMap.assertFlat() {
        val x = width / 2
        assertEquals(this[x, height / 2], this[x, 0])
        assertEquals(this[x, height / 2], this[x, height - 1])
    }

    @Test
    fun customRimCanBeWidenedDimmedOrDisabledWithoutTintingTheFill() {
        fun paint(width: Float, intensity: Float) = renderSurface(true) {
            Box(it.background(Color.DarkGray).glassBorder(width = width.dp, intensity = intensity))
        }
        val full = paint(3f, 1f)
        val dimmed = paint(3f, 0.5f)
        assertTrue(full[200, 3].red > dimmed[200, 3].red)
        assertTrue(dimmed[200, 3].red > full[200, 6].red)
        assertEquals(full[200, 6], paint(0.75f, 1f)[200, 3])
        paint(2f, 0f).assertFlat()
        paint(Float.NaN, 1f).assertFlat()
        paint(1f, Float.NaN).assertFlat()
    }

    @Test
    fun secondaryActionsUseTheGlassEdgeInBothThemes() {
        for (dark in listOf(false, true)) {
            renderSurface(dark) { RevoButton({}, it, primary = false) {} }.assertRim(dark)
            renderSurface(dark) { RevoTextButton({}, it) {} }.assertRim(dark)
            renderSurface(dark) { RevoHoldToConfirmButton("", {}, it) }.assertRim(dark)
        }
    }

    @Test
    fun primaryCustomAndDisabledTextActionsKeepTheirFill() {
        renderSurface(true) { RevoButton({}, it) {} }.assertFlat()
        renderSurface(true) { RevoTextButton({}, it, primary = true) {} }.assertFlat()
        renderSurface(true) { RevoTextButton({}, it, containerColor = Color.Gray) {} }.assertFlat()
        renderSurface(true) { RevoTextButton({}, it, enabled = false) {} }.assertFlat()
    }

    @Test
    fun glassRimSurvivesBlurFallbackAndDialogCanOptOut() {
        for (dark in listOf(false, true)) {
            renderSurface(dark) { RevoGlassCard(it) {} }.assertRim(dark)
            renderSurface(dark) { RevoNavigationBar(it) {} }.assertRim(dark)
            renderSurface(dark) { Box(it.revoDialogSurface()) }.assertRim(dark)
            renderSurface(dark) { Box(it.revoDialogSurface(useGlassBorder = false)) }.assertFlat()
        }
    }

    @Test
    fun segmentHighlightStaysInsideThePillAndBrightensOnPress() {
        val scene = ImageComposeScene(306, 38) {
            RevoTheme(RevoStyle(dark = true)) {
                RevoSegmentedBar(
                    3, 0, {}, Modifier.fillMaxSize(),
                    trackColor = Color.Black, pillColor = Color.DarkGray,
                ) { _, _ -> }
            }
        }
        try {
            var time = 0L
            fun frame() = scene.render(++time * 16_000_000L).use { it.toComposeImageBitmap().toPixelMap() }
            val idle = frame()
            val edge = idle[53, 3].red
            assertEquals(Color.Black, idle[53, 2])
            assertTrue(edge > idle[53, 19].red)
            assertEquals(Color.Black, idle[153, 3])
            val point = Offset(53f, 19f)
            scene.sendPointerEvent(PointerEventType.Press, point)
            repeat(36) { scene.render(++time * 16_000_000L).close() }
            val held = frame()
            assertTrue((0..4).maxOf { held[53, it].red } > edge)
            scene.sendPointerEvent(PointerEventType.Release, point)
            repeat(60) { scene.render(++time * 16_000_000L).close() }
            assertEquals(edge, frame()[53, 3].red, 0.01f)
        } finally {
            scene.close()
        }
    }
}
