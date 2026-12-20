// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from ReveriePaint model/ScrollIndicatorMathTest.kt
package top.reverienook.revo.ui

import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.Test

class ScrollIndicatorMathTest {

    @Test
    fun trackLengthAdaptsToContainerHeightAndClampsCleanly() {
        assertEquals(240f, ScrollIndicatorMath.computeTrackLengthDp(1000f), 0.01f)
        assertEquals(152f, ScrollIndicatorMath.computeTrackLengthDp(400f), 0.01f)
        assertEquals(96f, ScrollIndicatorMath.computeTrackLengthDp(200f), 0.01f)
        // Very short panel avoids overflow
        assertEquals(84f, ScrollIndicatorMath.computeTrackLengthDp(100f), 0.01f)
    }

    @Test
    fun compactThumbLengthPreserves32dpPillUnlessTrackIsVeryShort() {
        assertEquals(64f, ScrollIndicatorMath.computeCompactThumbLengthPx(400f, 64f), 0.01f)
        assertEquals(45f, ScrollIndicatorMath.computeCompactThumbLengthPx(100f, 64f), 0.01f)
    }

    @Test
    fun thumbLengthScalesProportionallyAndRespectsMinAndMaxBounds() {
        // 1:4 viewport to content ratio -> 25% of 200px = 50px
        assertEquals(50f, ScrollIndicatorMath.computeThumbLengthPx(500f, 2000f, 200f, minThumbPx = 24f), 0.01f)
        // Very long list clamps to minThumbPx
        assertEquals(24f, ScrollIndicatorMath.computeThumbLengthPx(500f, 50000f, 200f, minThumbPx = 24f), 0.01f)
        // Short list clamps to 55% of track
        assertEquals(110f, ScrollIndicatorMath.computeThumbLengthPx(900f, 1000f, 200f, minThumbPx = 24f), 0.01f)
    }

    @Test
    fun pointerToProgressMapsThumbCenterAcrossTravelSpan() {
        // track = 200, thumb = 40 -> travel = 160, centers in [20, 180]
        assertEquals(0f, ScrollIndicatorMath.pointerToProgress(0f, 200f, 40f), 0.001f)
        assertEquals(0f, ScrollIndicatorMath.pointerToProgress(20f, 200f, 40f), 0.001f)
        assertEquals(0.5f, ScrollIndicatorMath.pointerToProgress(100f, 200f, 40f), 0.001f)
        assertEquals(1f, ScrollIndicatorMath.pointerToProgress(180f, 200f, 40f), 0.001f)
        assertEquals(1f, ScrollIndicatorMath.pointerToProgress(200f, 200f, 40f), 0.001f)
    }

    @Test
    fun grabOffsetKeepsThumbUnderFingerEvenAtTheEdges() {
        fun progress(y: Float) = ScrollIndicatorMath.pointerToProgress(y, 128f, 32f, grabOffsetPx = 26f)
        assertEquals(0f, progress(20f))
        assertEquals(0.5f, progress(74f))
        assertEquals(1f, progress(123f))
        assertEquals(0f, ScrollIndicatorMath.pointerToProgress(5f, 1f, 1f, 1f))
    }

    @Test
    fun lazyHeightDriftCannotReverseOrMoveAStationaryDrag() {
        fun distance(next: Float, actual: Float) =
            ScrollIndicatorMath.lazyDragDistance(0.5f, next, actual, 1000f)
        assertEquals(0f, distance(0.5f, 0.1f))
        assertEquals(10f, distance(0.51f, 0.5005f), 0.001f)
        assertTrue(distance(0.51f, 0.7f) in 1f..9f)
        assertTrue(distance(0.51f, 0.3f) in 11f..16f)
        assertTrue(distance(0.49f, 0.3f) in -9f..-1f)
        assertTrue(distance(0.49f, 0.7f) in -16f..-11f)
    }

    @Test
    fun scrollStateProgressHandlesEmptyAndExactBoundaries() {
        assertEquals(0f, ScrollIndicatorMath.computeScrollProgress(0, 0), 0.001f)
        assertEquals(0f, ScrollIndicatorMath.computeScrollProgress(0, 1000), 0.001f)
        assertEquals(0.25f, ScrollIndicatorMath.computeScrollProgress(250, 1000), 0.001f)
        assertEquals(1f, ScrollIndicatorMath.computeScrollProgress(1200, 1000), 0.001f)
    }

    @Test
    fun lazyProgressPinsTopAndBottomBoundariesRegardlessOfItemHeightVariance() {
        assertEquals(
            0f,
            ScrollIndicatorMath.computeLazyProgress(
                firstVisibleLineIndex = 0,
                firstVisibleLineOffsetPx = 10,
                avgLineSizePx = 100f,
                totalLines = 20,
                viewportPx = 500f,
                canScrollBackward = false,
                canScrollForward = true,
            ),
            0.001f,
        )
        assertEquals(
            1f,
            ScrollIndicatorMath.computeLazyProgress(
                firstVisibleLineIndex = 13,
                firstVisibleLineOffsetPx = 50,
                avgLineSizePx = 100f,
                totalLines = 20,
                viewportPx = 500f,
                canScrollBackward = true,
                canScrollForward = false,
            ),
            0.001f,
        )
        assertEquals(
            0.5f,
            ScrollIndicatorMath.computeLazyProgress(
                firstVisibleLineIndex = 7,
                firstVisibleLineOffsetPx = 50,
                avgLineSizePx = 100f,
                totalLines = 20,
                viewportPx = 500f,
                canScrollBackward = true,
                canScrollForward = true,
            ),
            0.001f,
        )
    }

    @Test
    fun progressToLazyTargetComputesItemIndexAndInItemOffsetForListAndGrid() {
        assertEquals(0 to 0, ScrollIndicatorMath.progressToLazyTarget(0f, 40, 2, 100f, 500f))
        assertEquals(39 to 100, ScrollIndicatorMath.progressToLazyTarget(1f, 40, 2, 100f, 500f))
        // 40 items / 2 cols = 20 lines * 100px = 2000px; viewport 500 -> scrollable = 1500
        // 50% -> offset 750px -> line 7, offset 50 -> itemIndex 14, offset 50
        assertEquals(14 to 50, ScrollIndicatorMath.progressToLazyTarget(0.5f, 40, 2, 100f, 500f))
    }

    @Test
    fun lazyProgressAndTargetAccountForContentPaddingAndSpacingOnShortGallery() {
        // 3 rows * 260px + 2 * 50px spacing + 240px top + 320px bottom = 1440px total
        // viewport = 1000px -> scrollable = 440px (previously clamped to 0 when padding/spacing were ignored)
        val progress = ScrollIndicatorMath.computeLazyProgress(
            firstVisibleLineIndex = 0,
            firstVisibleLineOffsetPx = 220,
            avgLineSizePx = 260f,
            totalLines = 3,
            viewportPx = 1000f,
            canScrollBackward = true,
            canScrollForward = true,
            mainAxisSpacingPx = 50f,
            beforeContentPaddingPx = 240f,
            afterContentPaddingPx = 320f,
        )
        assertEquals(0.5f, progress, 0.001f)

        val target = ScrollIndicatorMath.progressToLazyTarget(
            progress = 0.5f,
            totalItems = 12,
            itemsPerLine = 4,
            avgLineSizePx = 260f,
            viewportPx = 1000f,
            mainAxisSpacingPx = 50f,
            beforeContentPaddingPx = 240f,
            afterContentPaddingPx = 320f,
        )
        assertEquals(0 to 220, target)
    }

    @Test
    fun overflowThresholdHidesShortScrollAndAllowsLongScroll() {
        // Default (0, 0) shows whenever canScroll is true
        assertTrue(ScrollIndicatorMath.meetsScrollOverflowThreshold(true, 500f, 20f))
        assertFalse(ScrollIndicatorMath.meetsScrollOverflowThreshold(false, 500f, 200f))

        // Long-scroll gate: requires max(0.75 * 500 = 375, 180) = 375px
        assertFalse(
            ScrollIndicatorMath.meetsScrollOverflowThreshold(
                canScroll = true,
                viewportPx = 500f,
                scrollablePx = 220f,
                minOverflowRatio = 0.75f,
                minOverflowPx = 180f,
            ),
        )
        assertTrue(
            ScrollIndicatorMath.meetsScrollOverflowThreshold(
                canScroll = true,
                viewportPx = 500f,
                scrollablePx = 400f,
                minOverflowRatio = 0.75f,
                minOverflowPx = 180f,
            ),
        )
        // Short container still enforces minOverflowPx floor
        assertFalse(
            ScrollIndicatorMath.meetsScrollOverflowThreshold(
                canScroll = true,
                viewportPx = 120f,
                scrollablePx = 120f,
                minOverflowRatio = 0.75f,
                minOverflowPx = 180f,
            ),
        )
    }
}
