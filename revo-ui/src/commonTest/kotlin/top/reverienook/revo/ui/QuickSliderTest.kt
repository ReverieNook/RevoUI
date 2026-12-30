// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import kotlin.test.Test
import kotlin.test.assertEquals
import top.reverienook.revo.ui.RevoQuickSliderStyle.*

class QuickSliderTest {
    @Test
    fun restingInsetsMatchTheOriginalTracksAtEveryDensity() {
        val insets = mapOf(Classic to 0f, PillKnob to 13f, PillFill to 3f, Capy to 4.75f)
        for (density in listOf(1f, 1.5f, 2.625f, 4f)) {
            for ((style, inset) in insets) {
                for (f in listOf(0f, 0.1f, 0.5f, 0.8f, 1f)) {
                    val touch = (inset + f * (175f - inset * 2f)) * density
                    val length = 175f * density
                    assertEquals(f, style.dragFraction(touch, length, 26f, density, false), 0.00001f)
                    assertEquals(1f - f, style.dragFraction(touch, length, 26f, density, true), 0.00001f)
                }
            }
        }
    }

    @Test
    fun invalidAndOutOfBoundsCoordinatesNeverEscapeTheTrack() {
        for (style in RevoQuickSliderStyle.entries) {
            assertEquals(0f, style.dragFraction(10f, 0f, 26f, 2f, true))
            assertEquals(0f, style.dragFraction(Float.NaN, 100f, 26f, 1f, false))
            assertEquals(0.5f, style.dragFraction(1f, 2f, 26f, 1f, false))
            assertEquals(0f, style.dragFraction(-100f, 200f, 26f, 1f, false))
            assertEquals(1f, style.dragFraction(-100f, 200f, 26f, 1f, true))
            assertEquals(1f, style.dragFraction(250f, 200f, 26f, 1f, false))
        }
    }

    @Test
    fun fillMeetsTheAnimatedThumbCenterAndClosesCleanlyAtBothEnds() {
        assertEquals(0.25f, Classic.fillFraction(0.25f, 100f, 3.5f))
        assertEquals(0.25f, PillFill.fillFraction(0.25f, 100f, 0f))
        assertEquals(0.315f, PillKnob.fillFraction(0.25f, 100f, 20f), 0.00001f)
        assertEquals(0.34f, PillKnob.fillFraction(0.25f, 100f, 30f), 0.00001f)
        assertEquals(0.27375f, Capy.fillFraction(0.25f, 100f, 6.5f), 0.00001f)
        for (style in listOf(PillKnob, Capy)) {
            assertEquals(0f, style.fillFraction(0.001f, 100f, 32f))
            assertEquals(1f, style.fillFraction(0.999f, 100f, 32f))
            assertEquals(0.5f, style.fillFraction(0.5f, 4f, 32f))
            assertEquals(0f, style.fillFraction(Float.NaN, 0f, 0f))
        }
    }

    @Test
    fun stretchingIsSymmetricAndCapsTheSpeedOfFastSwipes() {
        assertEquals(0f, quickDragSpeed(0f, 0.25f, 16))
        assertEquals(7f, quickDragSpeed(10f, 0f, 16))
        assertEquals(16f, quickDragSpeed(0f, 100f, 0))
        assertEquals(quickDragSpeed(0f, 3f, 16), quickDragSpeed(0f, -3f, 16))
        assertEquals(quickDragSpeed(0f, 12f, 64), quickDragSpeed(0f, 12f, 900))
    }

    @Test
    fun dragSamplesAndDisplayFramesDecayInRealTime() {
        assertEquals(quickDragSpeed(10f, 0f, 16), quickDragSpeed(quickDragSpeed(10f, 0f, 8), 0f, 8), 0.0001f)
        val at60 = decayQuickDrag(12f, 16_666_666)
        val at120 = decayQuickDrag(decayQuickDrag(12f, 8_333_333), 8_333_333)
        assertEquals(at60, at120, 0.0001f)
        assertEquals(0f, decayQuickDrag(at60, 2_000_000_000))
    }

    @Test
    fun tooltipTracksTheThumbOnBothAxes() {
        val window = IntSize(400, 400)
        val anchor = IntRect(100, 100, 300, 300)
        val tooltip = IntSize(60, 36)
        fun position(vertical: Boolean, rtl: Boolean): IntOffset =
            SliderTooltipPosition(vertical, 0.25f).calculatePosition(
                anchor, window, if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr, tooltip,
            )
        assertEquals(IntOffset(120, 64), position(vertical = false, rtl = false))
        assertEquals(IntOffset(220, 64), position(vertical = false, rtl = true))
        assertEquals(IntOffset(300, 232), position(vertical = true, rtl = false))
        assertEquals(IntOffset(40, 232), position(vertical = true, rtl = true))
    }

    @Test
    fun valueTooltipFlipsAtWindowEdgesAndFollowsLayoutDirection() {
        val window = IntSize(320, 240)
        val tooltip = IntSize(60, 36)
        val horizontal = SliderTooltipPosition(false)
        val vertical = SliderTooltipPosition(true)
        val ltr = LayoutDirection.Ltr
        val anchor = IntRect(80, 40, 120, 200)
        assertEquals(IntOffset(120, 102), vertical.calculatePosition(anchor, window, ltr, tooltip))
        assertEquals(IntOffset(20, 102), vertical.calculatePosition(anchor, window, LayoutDirection.Rtl, tooltip))
        assertEquals(
            IntOffset(220, 102), vertical.calculatePosition(IntRect(280, 40, 320, 200), window, ltr, tooltip),
        )
        assertEquals(
            IntOffset(0, 44), horizontal.calculatePosition(IntRect(0, 0, 50, 44), window, ltr, tooltip),
        )
        assertEquals(
            IntOffset(70, 124), horizontal.calculatePosition(IntRect(10, 160, 190, 204), window, ltr, tooltip),
        )
        assertEquals(IntOffset.Zero, vertical.calculatePosition(anchor, IntSize.Zero, ltr, tooltip))
    }
}
