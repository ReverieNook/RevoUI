// SPDX-License-Identifier: GPL-3.0-or-later
package top.lanrhyme.reve.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReveThemeTest {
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
        assertEquals(ReveStyle(radius = 0.dp).cardShape, ReveStyle(radius = (-1).dp).cardShape)
        assertEquals(ReveStyle(radius = 32.dp).cardShape, ReveStyle(radius = 99.dp).cardShape)
    }
}
