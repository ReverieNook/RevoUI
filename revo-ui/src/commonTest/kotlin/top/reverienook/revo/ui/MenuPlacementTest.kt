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
    fun keyboardRestrictsSearchMenusEvenWhenTheAnchorIsUnderIt() {
        val screen = IntSize(1080, 2016)
        val visible = 72..1263
        val card = IntSize(768, 936)
        val menu = placeMenu(IntRect(661, 1796, 972, 1893), screen, card, LayoutDirection.Ltr, 24, 12, visible)
        assertEquals(1239, menu.offset.y + card.height)
        assertFalse(menu.below)
        val short = placeMenu(IntRect(20, 30, 180, 70), screen, card, LayoutDirection.Rtl, 24, 12, 72..340)
        assertEquals(96, short.offset.y)
        assertTrue(short.origin.pivotFractionX.isFinite())
    }

    @Test
    fun portraitKeyboardPushesAnOpenSearchMenuWithoutFlippingItsAnchor() {
        val anchor = IntRect(702, 981, 972, 1065)
        val screen = IntSize(1080, 2016)
        val card = IntSize(768, 902)
        val start = placeMenu(anchor, screen, card, LayoutDirection.Ltr, 24, 12, 72..2088)
        assertTrue(start.below)
        for (edge in 1263..2088) {
            val menu = placeMenu(anchor, screen, card, LayoutDirection.Ltr, 24, 12, 72..edge, start)
            assertEquals(minOf(start.offset.y, edge - 24 - card.height), menu.offset.y)
            assertEquals(start.origin, menu.origin)
        }
    }

    @Test
    fun earlyPlatformResizeDoesNotPullTheSearchFieldBackTowardsItsTrigger() {
        val anchor = IntRect(1782, 861, 2052, 945)
        val start = placeMenu(
            anchor, IntSize(2160, 936), IntSize(768, 888), LayoutDirection.Ltr, 24, 12, 72..1008,
        )
        assertFalse(start.below)
        for (edge in listOf(1008, 952, 835, 447, 399, 363, 525, 1008)) {
            val width = if (edge < 500) 1320 else 768
            val menu = placeMenu(
                anchor, IntSize(2160, 291), IntSize(width, 243), LayoutDirection.Ltr, 24, 12, 72..edge, start,
            )
            assertEquals(start.offset.y, menu.offset.y)
            assertEquals(anchor.right, menu.offset.x + width)
        }
    }

    @Test
    fun oversizedPopupAndEmptyInitialMeasurementHaveValidPivots() {
        val anchor = IntRect(0, 0, 24, 24)
        assertEquals(IntOffset(8, 8), place(anchor, size = IntSize(700, 850)).offset)
        assertTrue(place(anchor, size = IntSize.Zero).origin.pivotFractionX.isFinite())
    }
}
