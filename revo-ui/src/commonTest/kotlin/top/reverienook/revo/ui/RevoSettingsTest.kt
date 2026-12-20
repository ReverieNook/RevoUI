// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RevoSettingsTest {
    @Test
    fun onlyTheOutsideCornersAreLarge() {
        val corners = RevoCorners()
        assertEquals(RoundedCornerShape(18.dp), corners.settingShape(first = true, last = true))
        assertEquals(RoundedCornerShape(18.dp, 18.dp, 6.dp, 6.dp), corners.settingShape(first = true, last = false))
        assertEquals(RoundedCornerShape(6.dp), corners.settingShape(first = false, last = false))
        assertEquals(RoundedCornerShape(6.dp, 6.dp, 18.dp, 18.dp), corners.settingShape(first = false, last = true))
    }

    @Test
    fun cornerScaleAppliesOnceToBothRadii() {
        val half = RevoCorners(0.5f)
        assertEquals(RoundedCornerShape(9.dp, 9.dp, 3.dp, 3.dp), half.settingShape(first = true, last = false))
        assertEquals(RoundedCornerShape(0.dp), RevoCorners(0f).settingShape(first = false, last = true))
    }

    @Test
    fun conditionalRowsKeepTheKeysAndHighlightOfVisibleItems() {
        fun group(showSun: Boolean) = RevoSettingGroupScope().apply {
            item("toggle", highlighted = !showSun) {}
            if (showSun) item("size") {}
        }
        assertTrue(RevoSettingGroupScope().rows.isEmpty())
        assertEquals(listOf("toggle", "size"), group(true).rows.map { it.key })
        val remaining = group(false).rows.single()
        assertEquals("toggle", remaining.key)
        assertTrue(remaining.highlighted)
    }

    @Test
    fun stepperStopsAtBoundsWithoutWrapping() {
        val range = Int.MIN_VALUE..Int.MAX_VALUE
        assertEquals(Int.MAX_VALUE, stepValue(Int.MAX_VALUE - 1, range, 10, true))
        assertEquals(Int.MIN_VALUE, stepValue(Int.MIN_VALUE + 1, range, 10, false))
        assertEquals(0, stepValue(4, 0..100, 5, false))
        assertEquals(10, stepValue(5, 0..100, 5, true))
        assertEquals(95, stepValue(140, 0..100, 5, false))
    }

    @Test
    fun emptyRangesAndInvalidStepsDisableActions() {
        for (increase in listOf(true, false)) {
            assertEquals(7, stepValue(7, 9..2, 1, increase))
            assertEquals(7, stepValue(7, 0..10, 0, increase))
            assertEquals(7, stepValue(7, 0..10, -1, increase))
            assertEquals(7, stepValue(7, 7..7, 1, increase))
        }
    }
}
