// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RevoCatalogControlsTest {
    @Test
    fun smallLabelsStayLegibleWithLightAndDarkCustomPrimaries() {
        for (dark in listOf(false, true)) {
            for (palette in RevoPalette.entries) {
                for (accent in listOf(Color.White, Color.Black, Color.Yellow, Color.Blue, Color.Gray)) {
                    val colors = buildThemeColors(dark, accent, style = palette)
                    for (amount in listOf(0.15f, 0.22f, 0.24f)) {
                        val fill = lerp(colors.panelHi, accent, amount)
                        val a = fill.luminance()
                        val b = colors.tintedText(fill).luminance()
                        assertTrue((maxOf(a, b) + 0.05f) / (minOf(a, b) + 0.05f) >= 4.5f)
                    }
                }
            }
        }
    }

    @Test
    fun translucentBadgeLabelsAccountForTheUnderlyingPanel() {
        for (dark in listOf(false, true)) {
            val colors = buildThemeColors(dark, monetPrimary(Color.Blue, dark))
            val overlays = listOf(Color.Transparent, Color.Black.copy(alpha = 0.12f), Color.White.copy(alpha = 0.2f))
            for (overlay in overlays) {
                val a = overlay.compositeOver(colors.panel).luminance()
                val b = colors.tintedText(overlay).luminance()
                assertTrue((maxOf(a, b) + 0.05f) / (minOf(a, b) + 0.05f) >= 4.5f)
            }
        }
    }

    @Test
    fun ratingClampsOutsideTheRowAndMirrorsAtEachStar() {
        for (i in 0..4) {
            val x = i * 44f + 22f
            assertEquals(i + 1, ratingAt(x, 220, 5, false))
            assertEquals(i + 1, ratingAt(220f - x, 220, 5, true))
        }
        assertEquals(1, ratingAt(-24f, 220, 5, false))
        assertEquals(5, ratingAt(220f, 220, 5, false))
        assertEquals(5, ratingAt(-24f, 220, 5, true))
        assertEquals(0, ratingAt(4f, 0, 5, true))
        assertEquals(0, ratingAt(Float.NaN, 220, 5, false))
    }

    @Test
    fun pageNumbersStayInBoundsWhenTheDatasetChanges() {
        assertTrue(pageWindow(0, 0, 3).isEmpty())
        assertEquals(0..0, pageWindow(9, 1, 3))
        assertEquals(0..4, pageWindow(Int.MIN_VALUE, 12, 5))
        assertEquals(5..7, pageWindow(6, 12, 3))
        assertEquals(7..11, pageWindow(11, 12, 5))
        assertEquals(2..2, pageWindow(12, 3, 1))
        assertEquals(Int.MAX_VALUE - 3 until Int.MAX_VALUE, pageWindow(Int.MAX_VALUE, Int.MAX_VALUE, 3))
    }

    @Test
    fun carouselReleaseAllowsRoundingAtTheQuarterPageInBothDirections() {
        assertEquals(2, carouselTarget(1, 1, 0.24999999f))
        assertEquals(0, carouselTarget(1, 1, -0.24999999f))
        assertEquals(1, carouselTarget(1, 1, 0.2499f))
        assertEquals(1, carouselTarget(1, 1, -0.2499f))
        assertEquals(2, carouselTarget(1, 2, -0.3f))
        assertEquals(0f, pageStretch(0f))
        assertEquals(1f, pageStretch(1.5f))
        assertEquals(0f, pageStretch(2f))
    }

    @Test
    fun avatarCapacityIncludesOverflowAndHonorsExactBoundaries() {
        assertEquals(0, avatarSlots(0, 5, 200.dp, 40.dp))
        assertEquals(0, avatarSlots(5, 0, 200.dp, 40.dp))
        assertEquals(0, avatarSlots(5, 5, 0.dp, 40.dp))
        assertEquals(1, avatarSlots(5, 5, 40.dp, 40.dp))
        assertEquals(2, avatarSlots(5, 5, 99.dp, 40.dp))
        assertEquals(3, avatarSlots(5, 5, 100.dp, 40.dp))
        assertEquals(4, avatarSlots(8, 4, Dp.Infinity, 40.dp))
        assertEquals(2, avatarSlots(2, 5, Dp.Infinity, 40.dp))
    }
}
