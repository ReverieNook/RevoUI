// SPDX-License-Identifier: GPL-3.0-or-later
// Based on ReveriePaint ui/theme/MonetThemeTest.kt
package top.lanrhyme.reve.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class RevePaletteTest {
    @Test
    fun manualSeedsUseMaterialTonesWhileResolvedPrimariesStayUnchanged() {
        val seed = Color(0xFF879ED1)
        assertTrue(monetPrimary(seed, true).luminance() in 0.54f..0.59f)
        assertTrue(monetPrimary(seed, false).luminance() in 0.10f..0.13f)
        assertNotEquals(monetPrimary(seed, false), monetPrimary(Color(0xFF91C6FF), false))
        assertEquals(seed, buildThemeColors(false, seed).accent)
    }

    @Test
    fun morandiKeepsNeutralSeedsAchromatic() {
        for (dark in listOf(true, false)) {
            for (seed in listOf(Color.Black, Color.Gray, Color.White)) {
                val colors = buildThemeColors(dark, monetPrimary(seed, dark))
                for (color in listOf(colors.bg, colors.panel, colors.panelHi, colors.accent)) {
                    assertEquals(color.red, color.green, 0.005f)
                    assertEquals(color.green, color.blue, 0.005f)
                }
            }
        }
    }

    @Test
    fun eachStyleAndContrastPreservesThePrimaryAndReadableText() {
        for (dark in listOf(true, false)) {
            for (seed in listOf(Color.Cyan, Color.Magenta, Color.Yellow, Color.Gray)) {
                val primary = monetPrimary(seed, dark)
                for (palette in RevePalette.entries) {
                    val themes = ReveContrast.entries.map { buildThemeColors(dark, primary, it, palette) }
                    assertEquals(3, themes.map { it.hairline.alpha }.distinct().size)
                    for (colors in themes) {
                        assertEquals(primary, colors.accent)
                        val a = primary.luminance()
                        val b = colors.onAccent.luminance()
                        assertTrue((maxOf(a, b) + 0.05f) / (minOf(a, b) + 0.05f) >= 4.5f)
                    }
                }
            }
        }
    }

    @Test
    fun cornerTokensScaleOnlyOnceAndClampLikeReveriePaint() {
        val corners = ReveCorners(0.5f)
        assertEquals(listOf(2, 4, 6, 8, 9, 10, 12).map { it.dp }, with(corners) {
            listOf(xs, sm, md, lg, card, panel, dialog)
        })
        assertEquals(18.dp, ReveCorners(Float.NaN).card)
        assertEquals(0.dp, ReveCorners(-1f).dialog)
        assertEquals(1.6f, ReveCorners(2f).scale)
    }

    @Test
    fun glassMaterialsKeepOriginalOpacityAndRadius() {
        assertEquals(0.90f, ReveGlass.Bar.tintAlpha(false))
        assertEquals(0.88f, ReveGlass.Popup.tintAlpha(true))
        assertEquals(0.60f, ReveGlass.Dock.tintAlpha(true))
        assertEquals(0.68f, ReveGlass.Dock.tintAlpha(false))
        assertEquals(24.dp, ReveGlass.Bar.radius)
        assertEquals(26.dp, ReveGlass.Dock.radius)
    }
}
