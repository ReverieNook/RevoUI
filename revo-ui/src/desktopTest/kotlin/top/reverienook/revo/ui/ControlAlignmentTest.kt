// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class ControlAlignmentTest {
    // Sample only the label, excluding the icon, underline, border and control corners.
    private class Sample(
        val name: String,
        val x: IntRange,
        val lightInk: Boolean = false,
        val content: @Composable (Modifier) -> Unit,
    )

    @Test
    fun compactControlsKeepTheWholeLabelCenteredAtBothFontScales() {
        val label = "Pencil"
        val samples = listOf(
            Sample("button", 90..254, true) { RevoButton({}, it) { Text(label) } },
            Sample("text button", 90..254) { RevoTextButton({}, it) { Text(label) } },
            Sample("split button", 45..201, true) { RevoSplitButton({}, "Menu", false, {}, it) { Text(label) } },
            Sample("hold", 90..254) { RevoHoldToConfirmButton(label, {}, it) },
            Sample("tab", 90..254) { RevoTabRow(listOf(label), 0, {}, it) },
            Sample("dropdown", 24..190) { RevoDropdownMenuItem(label, {}, it) },
            Sample("badge", 90..254) { RevoBadge(label, it) },
            Sample("list", 26..190) { RevoListItem(label, it) },
            Sample("setting", 26..190) { RevoSettingItem(label, it) },
            Sample("radio", 100..248) { RevoRadioRow(label, true, {}, it) },
            Sample("banner", 22..180) { RevoBanner(label, it) },
            Sample("search", 78..230) { RevoSearchBar(label, {}, "Hint", "Clear", it) },
            Sample("input", 24..190) { RevoTextInput(label, {}, "Hint", it) },
            Sample("placeholder", 24..190) { RevoTextInput("", {}, label, it) },
            Sample("segments", 100..244, true) { RevoSegmentedBar(listOf(label), 0, {}, it) },
            Sample("pagination", 158..186, true) { RevoPagination(0, 1, {}, "Back", "Next", it) },
            Sample("breadcrumbs", 14..158) { RevoBreadcrumbs(listOf(label), {}, "More", it) },
        )
        val heights = listOf(56, 38, 32)
        for (scale in listOf(1f, 1.35f)) {
            val scene = ImageComposeScene(344 * heights.size, 112 * samples.size, Density(2f, scale)) {
                RevoTheme(RevoStyle(motion = RevoMotion.Off)) {
                    Row(Modifier.background(Color.White)) {
                        for (height in heights) {
                            Column {
                                for (sample in samples) {
                                    Box(Modifier.size(172.dp, 56.dp), Alignment.Center) {
                                        sample.content(Modifier.size(172.dp, height.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            try {
                scene.render().use { image ->
                    val pixels = image.toComposeImageBitmap().toPixelMap()
                    samples.forEachIndexed { row, sample ->
                        var naturalHeight = 0
                        heights.forEachIndexed { column, height ->
                            val description = "${sample.name} at ${height}dp, font scale $scale"
                            val half = if (sample.name == "pagination") 19 else height - 10
                            val ink = (-half until half).filter { dy ->
                                sample.x.any { x ->
                                    val color = pixels[column * 344 + x, row * 112 + 56 + dy]
                                    if (sample.lightInk) color.red > 0.75f else color.green < 0.68f
                                }
                            }
                            assertTrue(ink.size >= 12, description)
                            val span = ink.last() - ink.first() + 1
                            if (column == 0) naturalHeight = span
                            assertTrue(abs(span - naturalHeight) <= 2, "$description clipped to $span from $naturalHeight")
                            assertTrue(abs(ink.first() + ink.last() + 1) <= 4, "$description shifted: $ink")
                        }
                    }
                }
            } finally {
                scene.close()
            }
        }
    }

    private fun PixelMap.checkCenter(name: String, xs: IntRange, center: Int, halfHeight: Int) {
        val rows = (-halfHeight until halfHeight).filter { dy ->
            xs.any { x -> this[x, center + dy].green < 0.67f }
        }
        assertTrue(rows.size >= 12, "$name missing or clipped: $rows")
        assertTrue(abs(rows.first() + rows.last() + 1) <= 4, "$name misaligned: $rows")
    }

    @Test
    fun smallFieldsAndMenusKeepBothPartsVisible() {
        val scene = ImageComposeScene(400, 128, Density(2f)) {
            RevoTheme(RevoStyle(motion = RevoMotion.Off)) {
                Column(Modifier.background(Color.White)) {
                    val short = Modifier.size(200.dp, 32.dp)
                    RevoTextInput("Pencil", {}, "Hint", short, label = "Brush")
                    RevoMenuItem("Pencil", {}, short) {
                        Box(Modifier.size(16.dp).background(Color.Black))
                    }
                }
            }
        }
        try {
            scene.render().use { image ->
                val pixels = image.toComposeImageBitmap().toPixelMap()
                pixels.checkCenter("label", 0..72, 32, 24)
                pixels.checkCenter("field", 106..242, 32, 24)
                pixels.checkCenter("menu icon", 112..157, 96, 26)
                pixels.checkCenter("menu title", 188..274, 96, 26)
            }
        } finally {
            scene.close()
        }
    }

    @Test
    fun stackedMenuKeepsIconAndLabelCloseAtBothFontScales() {
        for (scale in listOf(1f, 1.35f)) {
            val scene = ImageComposeScene(216, 152, Density(2f, scale)) {
                RevoTheme(RevoStyle(motion = RevoMotion.Off)) {
                    RevoMenuItem("Pencil", {}, Modifier.size(108.dp, 76.dp), textColor = Color.Black) {
                        Box(Modifier.size(24.dp).background(Color.Red))
                    }
                }
            }
            try {
                scene.render().use { image ->
                    val pixels = image.toComposeImageBitmap().toPixelMap()
                    val icon = (0 until 152).filter { pixels[108, it] == Color.Red }
                    val label = (0 until 152).filter { y -> (40..176).any { x -> pixels[x, y].red < 0.5f } }
                    assertTrue(icon.size == 48 && label.size >= 14, "Clipped menu at scale $scale")
                    val gap = label.first() - icon.last() - 1
                    assertTrue(gap in 5..14, "Visible menu gap at scale $scale was ${gap}px")
                    val centerError = abs(icon.first() + label.last() + 1 - 152)
                    assertTrue(centerError <= 8, "Off-center menu at scale $scale: $centerError")
                }
            } finally {
                scene.close()
            }
        }
    }

    @Test
    fun keypadDigitsStayCenteredWhenTextIsEnlarged() {
        val scene = ImageComposeScene(392, 436, Density(2f, 1.35f)) {
            RevoTheme(RevoStyle(motion = RevoMotion.Off)) {
                RevoNumberInput(
                    "26", {}, {},
                    RevoNumberInputLabels("Backspace", "Clear", "Cancel", "Confirm", "Left", "Right"),
                )
            }
        }
        try {
            scene.render().use { image ->
                val pixels = image.toComposeImageBitmap().toPixelMap()
                pixels.checkCenter("readout", 138..250, 42, 38)
                // The center column contains 8, 5, 2 and 0. Keys are 42 dp with a 2 dp gap.
                for (i in 1..4) pixels.checkCenter("key row $i", 110..178, 42 + 88 * i, 38)
            }
        } finally {
            scene.close()
        }
    }
}
