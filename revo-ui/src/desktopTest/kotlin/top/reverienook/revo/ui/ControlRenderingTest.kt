// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class ControlRenderingTest {
    @Test
    fun dropdownSharesValueRowHeightAndOpensFromEitherEnd() {
        for (dark in listOf(false, true)) {
            val chosen = mutableListOf<Int>()
            var dropdownHeight = 0
            var valueHeight = 0
            var enabled by mutableStateOf(true)
            val scene = ImageComposeScene(320, 280) {
                RevoTheme(RevoStyle(dark = dark, motion = RevoMotion.Off)) {
                    Column(Modifier.background(RevoTheme.colors.panel)) {
                        RevoSettingDropdown(
                            "Mode", listOf("Ink", "Ink"), 0, { chosen.add(it) },
                            Modifier.onSizeChanged { dropdownHeight = it.height }, enabled = enabled,
                        )
                        RevoSettingValue("Mode", "Ink", Modifier.onSizeChanged { valueHeight = it.height })
                    }
                }
            }
            try {
                var frame = 0L
                fun render() = scene.render(++frame * 16_000_000L)
                fun tap(x: Float, y: Float) {
                    for (type in listOf(PointerEventType.Press, PointerEventType.Release)) {
                        scene.sendPointerEvent(type, Offset(x, y), type = PointerType.Touch)
                        repeat(4) { render().close() }
                    }
                }
                render().use {
                    assertTrue(valueHeight > 0)
                    assertEquals(valueHeight, dropdownHeight)
                    val pixels = it.toComposeImageBitmap().toPixelMap()
                    // The trailing slot shares the row background all the way up to the chevron.
                    assertEquals(pixels[160, 18], pixels[298, 18])
                }
                for (x in listOf(32f, 294f)) {
                    tap(x, dropdownHeight / 2f)
                    tap(228f, 114f)
                }
                assertEquals(listOf(1, 1), chosen)
                Snapshot.withMutableSnapshot { enabled = false }
                render().close()
                tap(32f, dropdownHeight / 2f)
                tap(228f, 114f)
                assertEquals(listOf(1, 1), chosen)
            } finally {
                scene.close()
            }
        }
    }

    @Test
    fun constrainedChipsKeepTheSameTextCenter() {
        val heights = listOf(44, 38, 32)
        val scene = ImageComposeScene(480, heights.sum() * 2, density = Density(2f)) {
            RevoTheme(RevoStyle(motion = RevoMotion.Off)) {
                Column {
                    for (height in heights) {
                        Row {
                            val slot = Modifier.size(120.dp, height.dp)
                            RevoChip("Pencil", {}, slot)
                            RevoFilterChip("Pencil", true, {}, slot)
                        }
                    }
                }
            }
        }
        try {
            scene.render().use { image ->
                val pixels = image.toComposeImageBitmap().toPixelMap()
                for (centerX in listOf(120, 360)) {
                    var top = 0
                    val inkRows = heights.map { height ->
                        val centerY = top + height
                        top += 2 * height
                        // Sample only the label, away from the check mark and the border.
                        (-height + 4 until height - 4).filter { dy ->
                            (centerX - 52..centerX + 52).any { x -> pixels[x, centerY + dy].red < 0.6f }
                        }
                    }
                    assertTrue(inkRows.first().isNotEmpty())
                    for (rows in inkRows.drop(1)) assertEquals(inkRows.first(), rows)
                }
            }
        } finally {
            scene.close()
        }
    }

    @Test
    fun neutralControlsShareTheSameFillOnEveryLightPanel() {
        val styles = RevoPalette.entries.flatMap { palette ->
            RevoContrast.entries.map { RevoStyle(palette = palette, contrast = it, motion = RevoMotion.Off) }
        }
        var style by mutableStateOf(styles.first())
        val width = 300
        val row = 64
        val scene = ImageComposeScene(width, row * 10) {
            key(style) {
                RevoTheme(style) {
                    Column(Modifier.background(RevoTheme.colors.panel)) {
                        val slot = Modifier.size(width.dp, row.dp)
                        RevoTextButton({}, slot) {}
                        RevoTextInput("", {}, "", slot)
                        RevoSearchBar("", {}, "", "Clear", slot)
                        RevoButton({}, slot, primary = false) {}
                        RevoHoldToConfirmButton("", {}, slot)
                        RevoChip("", {}, slot)
                        RevoMenuItem("", {}, slot) {}
                        RevoSegmentedBar(3, 0, {}, slot) { _, _ -> }
                        RevoSlider(0.1f, {}, slot)
                        RevoRangeSlider(0.1f..0.3f, {}, slot)
                    }
                }
            }
        }
        try {
            for (variant in styles) {
                style = variant
                scene.render().use { image ->
                    val pixels = image.toComposeImageBitmap().toPixelMap()
                    val trigger = pixels[width / 2, row / 2]
                    if (style.palette == RevoPalette.Morandi && style.contrast == RevoContrast.Standard) {
                        assertEquals(Color(0xFFECEDEF), trigger)
                    }
                    for (index in 1..9) {
                        assertEquals(trigger, pixels[width / 2, row * index + row / 2], "$style row $index")
                    }
                }
            }
        } finally {
            scene.close()
        }
    }

    @Test
    fun bannerUsesTheNeutralSurfaceAndReservesTheAccentForItsSlots() {
        var style by mutableStateOf(RevoStyle(motion = RevoMotion.Off))
        val accent = Color.Magenta
        val scene = ImageComposeScene(300, 64) {
            RevoTheme(style) {
                val mark: @Composable () -> Unit = {
                    Box(Modifier.size(12.dp).background(LocalContentColor.current))
                }
                RevoBanner("Title", Modifier.size(300.dp, 64.dp), "Body", accent, mark, mark)
            }
        }
        try {
            var frame = 0L
            fun render() = scene.render(++frame * 16_000_000L)
            for (dark in listOf(false, true)) {
                for (palette in RevoPalette.entries) {
                    for (contrast in RevoContrast.entries) {
                        // Apply this style synchronously before composing and sampling its pixels.
                        Snapshot.withMutableSnapshot {
                            style = style.copy(dark = dark, palette = palette, contrast = contrast)
                        }
                        val expected = buildThemeColors(dark, monetPrimary(style.accent, dark), contrast, palette)
                        render().close()
                        render().use { image ->
                            val pixels = image.toComposeImageBitmap().toPixelMap()
                            assertEquals(expected.panelHi, pixels[202, 32], "$style")
                            assertEquals(accent, pixels[22, 32])
                            assertEquals(accent, pixels[290, 32])
                        }
                    }
                }
            }
        } finally {
            scene.close()
        }
    }

    @Test
    fun draggingChangesTheValueWithoutPaintingOutsideTheThumbAndTrack() {
        var value by mutableFloatStateOf(0.25f)
        var releases = 0
        val scene = ImageComposeScene(200, 44) {
            RevoTheme(RevoStyle(motion = RevoMotion.Off)) {
                RevoSlider(value, { value = it }, onValueChangeFinished = { releases++ })
            }
        }
        try {
            scene.render().close()
            scene.sendPointerEvent(PointerEventType.Press, Offset(52f, 22f))
            scene.sendPointerEvent(PointerEventType.Move, Offset(100f, 22f))
            scene.render().close()
            assertEquals(0.5f, value, 0.001f)
            scene.render().use { image ->
                val pixels = image.toComposeImageBitmap().toPixelMap()
                assertNotEquals(pixels[0, 0], pixels[100, 22])
                // The enlarged thumb ends 11 dp from center. The old halo extended to 18 dp.
                for (y in listOf(8, 36)) assertEquals(pixels[0, 0], pixels[100, y])
            }
            scene.sendPointerEvent(PointerEventType.Release, Offset(100f, 22f))
            assertEquals(1, releases)
        } finally {
            scene.close()
        }
    }

    @Test
    fun checkboxStatesRemainDistinctAndDisabledInputIsIgnored() {
        var clicks = 0
        val scene = ImageComposeScene(192, 48) {
            RevoTheme(RevoStyle(motion = RevoMotion.Off)) {
                Row {
                    RevoCheckbox(false, { clicks++ })
                    RevoCheckbox(true, { clicks++ })
                    RevoTriStateCheckbox(ToggleableState.Indeterminate, { clicks++ })
                    RevoCheckbox(true, { clicks++ }, enabled = false)
                }
            }
        }
        try {
            scene.render().use { image ->
                val pixels = image.toComposeImageBitmap().toPixelMap()
                val states = (0..3).map { index ->
                    val center = 24 + index * 48
                    (16..31).flatMap { y -> (center - 8 until center + 8).map { x -> pixels[x, y] } }
                }
                assertEquals(4, states.distinct().size)
                assertTrue(states.all { state -> state.any { it.alpha > 0f } })
            }
            for (x in listOf(24f, 72f, 120f, 168f)) {
                scene.sendPointerEvent(PointerEventType.Press, Offset(x, 24f))
                scene.sendPointerEvent(PointerEventType.Release, Offset(x, 24f))
            }
            assertEquals(3, clicks)
        } finally {
            scene.close()
        }
    }
}
