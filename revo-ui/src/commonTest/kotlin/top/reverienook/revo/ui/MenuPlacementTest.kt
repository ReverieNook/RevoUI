// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MenuPlacementTest {
    private fun place(anchor: IntRect, rtl: Boolean = false, size: IntSize = IntSize(160, 200)) = placeMenu(
        anchor, IntSize(400, 600), size, if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr, margin = 8, gap = 4,
    )

    @Test
    fun opensBelowFromLogicalStart() {
        val anchor = IntRect(180, 50, 220, 100)
        assertEquals(IntOffset(180, 104), place(anchor).offset)
        assertEquals(IntOffset(60, 104), place(anchor, rtl = true).offset)
        assertTrue(place(anchor).below)
        assertEquals(0f, place(anchor).origin.pivotFractionY)
    }

    @Test
    fun bottomRightAnchorOpensAboveAlignedToRightEdge() {
        val menu = place(IntRect(355, 532, 398, 580))
        assertEquals(IntOffset(232, 328), menu.offset)
        assertFalse(menu.below)
        assertEquals(1f, menu.origin.pivotFractionY)
        assertTrue(menu.origin.pivotFractionX in 0.8f..0.92f)
    }

    @Test
    fun oversizedPopupAndEmptyInitialMeasurementHaveValidPivots() {
        val anchor = IntRect(0, 0, 24, 24)
        assertEquals(IntOffset(8, 8), place(anchor, size = IntSize(700, 850)).offset)
        assertTrue(place(anchor, size = IntSize.Zero).origin.pivotFractionX.isFinite())
    }
}
