// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RevoThemeTest {
    @Test
    fun foregroundIsReadableAcrossLightAndDarkAccents() {
        for (level in 0..255) {
            val background = Color(level, level, level)
            val a = background.luminance()
            val b = foreground(background).luminance()
            assertTrue((maxOf(a, b) + 0.05f) / (minOf(a, b) + 0.05f) >= 4.5f)
        }
    }

    @Test
    fun cornerRadiusStaysWithinTheShowcaseRange() {
        assertEquals(RevoStyle(radius = 0.dp).cardShape, RevoStyle(radius = (-1).dp).cardShape)
        assertEquals(RevoStyle(radius = 32.dp).cardShape, RevoStyle(radius = 99.dp).cardShape)
    }

    @Test
    fun smoothShapesScaleBaseSizesExactlyOnce() {
        for (scale in listOf(0f, 0.5f, 1f, 1.6f, 2f)) {
            val style = RevoStyle(radius = 18.dp * scale)
            val corners = style.corners
            assertEquals(RevoSmoothCornerShape(corners.card), style.smoothCardShape)
            assertEquals(RevoSmoothCornerShape(corners.md), corners.smoothShape(12.dp))
        }
    }
}
