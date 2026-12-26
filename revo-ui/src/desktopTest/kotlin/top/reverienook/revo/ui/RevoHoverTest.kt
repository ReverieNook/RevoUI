// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class RevoHoverTest {
    private fun ImageComposeScene.frame(ms: Long = 0): PixelMap =
        render(ms * 1_000_000L).use { it.toComposeImageBitmap().toPixelMap() }

    private fun ImageComposeScene.mouse(x: Int, y: Int, event: PointerEventType = PointerEventType.Move) {
        sendPointerEvent(event, Offset(x.toFloat(), y.toFloat()), type = PointerType.Mouse)
    }

    @Test
    fun compactHoverBlendsIntoPointerTrackingAsTheControlGrows() {
        for (scale in listOf(1, 2)) {
            var width by mutableIntStateOf(48)
            val scene = ImageComposeScene(220 * scale, 64 * scale, Density(scale.toFloat())) {
                RevoTheme(RevoStyle(motion = RevoMotion.Off)) {
                    Box(Modifier.size(width.dp, 48.dp).background(Color.Black)
                        .revoHover(shape = RoundedCornerShape(12.dp), color = Color.White))
                }
            }
            try {
                fun difference(dp: Int): Float {
                    width = dp
                    scene.frame()
                    scene.mouse(12 * scale, 24 * scale)
                    val pixels = scene.frame()
                    assertEquals(Color.Black, pixels[0, 0])
                    val left = pixels[12 * scale, 24 * scale].red
                    assertTrue(left > 0f)
                    return left - pixels[(dp - 12) * scale, 24 * scale].red
                }
                assertEquals(0f, difference(48))
                val partial = difference(84)
                val full = difference(160)
                assertTrue(partial > 0f && partial < full)
                assertEquals(0f, difference(56))
            } finally {
                scene.close()
            }
        }
    }

    @Test
    fun lightHoverBrightensTheControlWithoutTintingItsRestingFill() {
        var style by mutableStateOf(RevoStyle(motion = RevoMotion.Off))
        val scene = ImageComposeScene(384, 108) {
            RevoTheme(style) {
                Column(Modifier.fillMaxSize().background(RevoTheme.colors.panel)) {
                    RevoButton({}, Modifier.size(384.dp, 52.dp), primary = false) {}
                    RevoDropdownMenuItem("Item", {}, Modifier.height(52.dp))
                }
            }
        }
        try {
            for (palette in RevoPalette.entries) {
                for (contrast in RevoContrast.entries) {
                    style = style.copy(palette = palette, contrast = contrast)
                    scene.render(0L).close()
                    scene.mouse(1, 106)
                    val rest = scene.frame()
                    val base = rest[52, 26]
                    scene.mouse(52, 26)
                    val lit = scene.frame()
                    val spot = lit[52, 26]
                    assertTrue(spot.red > base.red && spot.green > base.green && spot.blue > base.blue)
                    assertEquals(base.red, lit[330, 26].red, 0.005f)
                    assertEquals(base.green, lit[330, 26].green, 0.005f)
                    assertEquals(base.blue, lit[330, 26].blue, 0.005f)

                    // The same pointer cue must remain visible on a pure white menu.
                    scene.mouse(300, 78)
                    val menu = scene.frame()
                    assertNotEquals(rest[245, 78], menu[245, 78])
                    assertTrue(menu[245, 78].luminance() >= base.luminance())
                }
            }
        } finally {
            scene.close()
        }
    }

    @Test
    fun lightIntensityStaysAdjustableAboveOneAndThePrimaryButtonKeepsItsContrast() {
        var strength by mutableFloatStateOf(0.5f)
        val scene = ImageComposeScene(240, 100) {
            RevoTheme(RevoStyle(motion = RevoMotion.Off)) {
                Column {
                    Box(Modifier.size(240.dp, 50.dp).background(RevoTheme.colors.panelHi)
                        .revoHover(intensity = strength))
                    RevoButton({}, Modifier.size(240.dp, 50.dp)) {}
                }
            }
        }
        try {
            var previous = scene.frame()[120, 25].luminance()
            scene.mouse(120, 25)
            for (level in listOf(0.5f, 1f, 1.5f, 2f)) {
                strength = level
                scene.render(0L).close() // Apply the new modifier before sampling at the same time.
                val value = scene.frame()[120, 25].luminance()
                assertTrue(value > previous)
                previous = value
            }
            scene.mouse(120, 75)
            val primary = scene.frame()[120, 75]
            assertTrue(1.05f / (primary.luminance() + 0.05f) >= 4.5f)
        } finally {
            scene.close()
        }
    }

    @Test
    fun darkHoverKeepsTheThemeTintLocalAndFadesSmoothlyAtTheEdge() {
        val scene = ImageComposeScene(400, 72) {
            RevoTheme(RevoStyle(dark = true, motion = RevoMotion.Off)) {
                Box(Modifier.fillMaxSize().background(RevoTheme.colors.panelHi).revoHover())
            }
        }
        try {
            val base = scene.frame()[100, 36]
            scene.mouse(100, 36)
            val pixels = scene.frame()
            val center = pixels[100, 36]
            val edge = pixels[225, 36]
            val far = pixels[350, 36]
            assertTrue(center.blue - base.blue > center.red - base.red)
            assertTrue(center.blue > far.blue + 0.08f)
            assertTrue(far.blue - base.blue in 0f..0.04f)
            assertEquals(far.blue, edge.blue, 0.008f)
            assertEquals(center.blue, pixels[112, 36].blue, 0.01f)
        } finally {
            scene.close()
        }
    }

    @Test
    fun lightTracksMouseWithinShapeWithoutRecomposingOrResizingContent() {
        var compositions = 0
        val scene = ImageComposeScene(260, 70) {
            RevoTheme(RevoStyle(motion = RevoMotion.Off)) {
                Box(Modifier.size(220.dp, 60.dp).background(Color.Black)
                    .revoHover(shape = RoundedCornerShape(24.dp), color = Color.White)) {
                    SideEffect { compositions++ }
                }
            }
        }
        try {
            val rest = scene.frame()
            val initial = compositions
            scene.mouse(28, 30)
            val left = scene.frame()
            assertEquals(rest[0, 0], left[0, 0])
            assertEquals(rest[230, 30], left[230, 30])
            assertTrue(left[28, 30].red > left[190, 30].red + 0.08f)
            scene.mouse(190, 30)
            val right = scene.frame()
            assertTrue(right[190, 30].red > right[28, 30].red + 0.08f)
            scene.mouse(244, 30)
            val out = scene.frame()
            assertEquals(rest[190, 30], out[190, 30])
            assertEquals(initial, compositions)
        } finally {
            scene.close()
        }
    }

    @Test
    fun pressingAndDisablingClearTheLight() {
        var enabled by mutableStateOf(true)
        val scene = ImageComposeScene(220, 60) {
            RevoTheme(RevoStyle(motion = RevoMotion.Off)) {
                Box(Modifier.size(160.dp, 48.dp).background(Color.Black)
                    .revoHover(enabled = enabled, color = Color.White))
            }
        }
        try {
            val base = scene.frame()[80, 24]
            scene.mouse(80, 24)
            val hover = scene.frame()[80, 24]
            assertNotEquals(base, hover)
            scene.mouse(80, 24, PointerEventType.Press)
            assertEquals(base, scene.frame()[80, 24])
            scene.mouse(80, 24, PointerEventType.Release)
            assertEquals(hover, scene.frame()[80, 24])
            enabled = false
            assertEquals(base, scene.frame()[80, 24])
            scene.mouse(87, 24)
            assertEquals(base, scene.frame()[87, 24])
        } finally {
            scene.close()
        }
    }

    @Test
    fun losingFocusDuringFadeCancelsTheHighlight() {
        var focused by mutableStateOf(true)
        val scene = ImageComposeScene(140, 50) {
            val window = LocalWindowInfo.current
            val proxy = remember(window) {
                object : WindowInfo by window {
                    override val isWindowFocused get() = focused
                }
            }
            CompositionLocalProvider(LocalWindowInfo provides proxy) {
                RevoTheme {
                    Box(Modifier.fillMaxSize().background(Color.Black).revoHover(color = Color.White))
                }
            }
        }
        try {
            val idle = scene.frame()[70, 25]
            scene.mouse(70, 25)
            for (i in 1L..4L) scene.frame(i * 16)
            assertNotEquals(idle, scene.frame(80)[70, 25])
            focused = false
            assertEquals(idle, scene.frame(96)[70, 25])
            scene.mouse(80, 25)
            for (i in 7L..18L) scene.frame(i * 16)
            assertEquals(idle, scene.frame(320)[80, 25])
        } finally {
            scene.close()
        }
    }

    @Test
    fun zeroIntensityAndNonMouseInputNeverLightTheSurface() {
        val scene = ImageComposeScene(180, 50) {
            RevoTheme(RevoStyle(motion = RevoMotion.Off)) {
                Row {
                    Box(Modifier.size(90.dp, 50.dp).revoHover(intensity = 0f))
                    Box(Modifier.size(90.dp, 50.dp).revoHover())
                }
            }
        }
        try {
            val idle = scene.frame()
            scene.mouse(45, 25)
            assertEquals(idle[45, 25], scene.frame()[45, 25])
            val point = Offset(135f, 25f)
            for (type in listOf(PointerType.Touch, PointerType.Stylus)) {
                for (event in listOf(PointerEventType.Press, PointerEventType.Move, PointerEventType.Release)) {
                    scene.sendPointerEvent(event, point, type = type)
                    assertEquals(idle[135, 25], scene.frame()[135, 25])
                }
            }
        } finally {
            scene.close()
        }
    }

    @Test
    fun mouseClickReturnsToHoverUntilExitThenFadesCompletely() {
        var clicks = 0
        val scene = ImageComposeScene(240, 60) {
            RevoTheme {
                RevoTextButton({ clicks++ }, Modifier.size(180.dp, 50.dp), containerColor = Color.Black) {}
            }
        }
        try {
            val rest = scene.frame()[90, 25]
            scene.mouse(90, 25)
            for (i in 1L..15L) scene.frame(i * 16)
            val hover = scene.frame(260)[90, 25]
            assertTrue(hover.red > rest.red + 0.1f)
            assertEquals(0, clicks)
            scene.mouse(90, 25, PointerEventType.Press)
            scene.mouse(90, 25, PointerEventType.Release)
            for (i in 17L..64L) scene.frame(i * 16)
            assertEquals(1, clicks)
            assertEquals(hover, scene.frame(1040)[90, 25])
            scene.mouse(210, 25)
            for (i in 66L..85L) scene.frame(i * 16)
            assertEquals(rest, scene.frame(1400)[90, 25])
        } finally {
            scene.close()
        }
    }

    @Test
    fun stepperKeepsItsFullHitAreaButOnlyLightsTheRoundFace() {
        for (dark in listOf(false, true)) {
            var value by mutableIntStateOf(1)
            val scene = ImageComposeScene(124, 44) {
                RevoTheme(RevoStyle(dark = dark, motion = RevoMotion.Off)) {
                    RevoStepper(value, { value = it }, "Less", "More", valueRange = 0..2)
                }
            }
            try {
                var tick = 0L
                fun settled(): PixelMap {
                    repeat(5) { scene.render(++tick * 16_000_000L).close() }
                    return scene.frame(++tick * 16)
                }
                val rest = settled()
                for (center in listOf(22, 102)) {
                    scene.mouse(center, 22)
                    val lit = settled()
                    assertNotEquals(rest[center, 12], lit[center, 12])
                    for (y in 0 until 44) {
                        for (x in 0 until 124) {
                            val dx = x + 0.5f - center
                            val dy = y - 21.5f
                            if (dx * dx + dy * dy > 19f * 19f) assertEquals(rest[x, y], lit[x, y])
                        }
                    }
                }
                scene.mouse(62, 22)
                assertEquals(rest[102, 12], settled()[102, 12])
                assertEquals(1, value)
                // The margin outside the face is still a valid hit, even near the capsule corner.
                scene.mouse(4, 6)
                val margin = settled()
                assertEquals(rest[4, 6], margin[4, 6])
                assertNotEquals(rest[22, 12], margin[22, 12])
                scene.mouse(4, 6, PointerEventType.Press)
                scene.mouse(4, 6, PointerEventType.Release)
                val disabled = settled()
                assertEquals(0, value)
                scene.mouse(22, 22)
                assertEquals(disabled[22, 12], settled()[22, 12])
                scene.mouse(22, 22, PointerEventType.Press)
                scene.mouse(22, 22, PointerEventType.Release)
                assertEquals(0, value)
            } finally {
                scene.close()
            }
        }
    }

    @Test
    fun hoveringASliderLiftsOnlyTheThumbAndLeavesTheValueAlone() {
        var changes = 0
        val scene = ImageComposeScene(200, 60) {
            RevoTheme(RevoStyle(motion = RevoMotion.Off)) {
                RevoSlider(0.5f, { changes++ })
            }
        }
        try {
            val rest = scene.frame()
            scene.mouse(158, 22)
            for (i in 1L..6L) scene.frame(i * 16)
            val hover = scene.frame(112)
            assertTrue(hover[100, 13].alpha > rest[100, 13].alpha)
            assertEquals(rest[100, 8], hover[100, 8])
            assertEquals(rest[158, 22], hover[158, 22])
            assertEquals(0, changes)
            scene.mouse(165, 53)
            for (i in 8L..13L) scene.frame(i * 16)
            assertEquals(rest[100, 13], scene.frame(224)[100, 13])
        } finally {
            scene.close()
        }
    }

    @Test
    fun hoveringARangeSliderPreviewsTheNearestHandleInBothDirections() {
        for (direction in LayoutDirection.entries) {
            val scene = ImageComposeScene(240, 48) {
                RevoTheme(RevoStyle(motion = RevoMotion.Off)) {
                    CompositionLocalProvider(LocalLayoutDirection provides direction) {
                        RevoRangeSlider(0.2f..0.8f, { error("Hover changed the selection") })
                    }
                }
            }
            // Compare pixels in the top of each thumb, above the rail.
            fun PixelMap.ink(x: Int) = (x - 6..x + 6).sumOf { this[it, 14].alpha.toDouble() }
            try {
                val idle = scene.frame()
                scene.mouse(35, 24)
                for (i in 1L..6L) scene.frame(i * 16)
                val left = scene.frame(112)
                assertTrue(left.ink(52) > idle.ink(52))
                assertEquals(idle.ink(188), left.ink(188))
                scene.mouse(210, 24)
                for (i in 8L..13L) scene.frame(i * 16)
                val right = scene.frame(224)
                assertEquals(idle.ink(52), right.ink(52))
                assertTrue(right.ink(188) > idle.ink(188))
            } finally {
                scene.close()
            }
        }
    }

    @Test
    fun mousePreviewsStarsInBothDirectionsAndCommitsOnlyOnClick() {
        for (direction in LayoutDirection.entries) {
            var rating by mutableIntStateOf(1)
            val scene = ImageComposeScene(220, 94) {
                RevoTheme(RevoStyle(motion = RevoMotion.Off)) {
                    CompositionLocalProvider(LocalLayoutDirection provides direction) {
                        RevoRatingBar(rating, { rating = it })
                    }
                }
            }
            fun x(value: Int) = if (direction == LayoutDirection.Ltr) value else 220 - value
            try {
                val rest = scene.frame()[x(110), 22]
                scene.mouse(x(154), 22)
                for (i in 1L..6L) scene.frame(i * 16)
                assertNotEquals(rest, scene.frame(112)[x(110), 22])
                assertEquals(1, rating)
                scene.mouse(x(154), 66)
                for (i in 8L..13L) scene.frame(i * 16)
                assertEquals(rest, scene.frame(224)[x(110), 22])
                scene.mouse(x(154), 22, PointerEventType.Press)
                scene.mouse(x(154), 22, PointerEventType.Release)
                scene.frame(240)
                assertEquals(4, rating)
            } finally {
                scene.close()
            }
        }
    }

    @Test
    fun hoveringTheInactiveSegmentOrNavigationItemLeavesTheLensAtRest() {
        for (dock in listOf(true, false)) {
            var selections = 0
            var icons = 0
            val scene = ImageComposeScene(306, 48) {
                RevoTheme(RevoStyle(motion = RevoMotion.Off)) {
                    if (dock) {
                        RevoNavigationBar {
                            repeat(3) { index ->
                                RevoNavigationBarItem(index == 0, { selections++ }, "") { SideEffect { icons++ } }
                            }
                        }
                    } else {
                        RevoSegmentedBar(3, 0, { selections++ }, Modifier.fillMaxSize()) { _, _ ->
                            SideEffect { icons++ }
                        }
                    }
                }
            }
            try {
                repeat(3) { scene.frame() }
                val base = scene.frame()
                val before = icons
                scene.mouse(152, 24)
                val preview = scene.frame()
                assertNotEquals(base[152, 24], preview[152, 24])
                assertEquals(base[52, 24], preview[52, 24])
                assertEquals(0, selections)
                assertEquals(before, icons)
            } finally {
                scene.close()
            }
        }
    }
}
