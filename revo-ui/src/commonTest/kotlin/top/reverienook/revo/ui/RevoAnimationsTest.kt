// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RevoAnimationsTest {
    @Test
    fun sourceBoundsUseLocalPixelsAndOverrideTheFractionalOrigin() {
        val size = WaveSize(400f, 800f)
        val card = Rect(70f, 120f, 460f, 600f)
        assertEquals(WaveRect(35f, 60f, 230f, 300f), size.sourceRect(Offset.Zero, card, 2f))
        val centered = defaultWaveSourceRect(size)
        assertEquals(centered, size.sourceRect(Offset.Unspecified, Rect.Zero, 2f))
        assertEquals(centered, size.sourceRect(Offset.Unspecified, null, 2f))
    }

    @Test
    fun invalidOriginsFallBackToCenterAndOutOfBoundsOriginsSnapToNearestEdge() {
        val bounds = Size(200f, 50f)
        assertEquals(Offset(100f, 25f), bounds.fractionalPoint(Offset.Unspecified))
        assertEquals(Offset(100f, 25f), bounds.fractionalPoint(Offset(Float.POSITIVE_INFINITY, 0f)))
        assertEquals(Offset(0f, 50f), bounds.fractionalPoint(Offset(-0.2f, 1.4f)))
        assertEquals(Offset.Zero, Size.Zero.fractionalPoint(Offset.Unspecified))
    }

    @Test
    fun waveIncludesAnticipationAndAfterglowForBothSpeeds() {
        val smooth = DistortionWaveStyle.forSpeed(RevoMotion.Smooth)
        val fast = DistortionWaveStyle.forSpeed(RevoMotion.Fast)
        assertEquals(1.48f, smooth.anticipation + smooth.postLaunchDuration, 0.0001f)
        assertEquals(0.5f, smooth.returnDuration)
        assertEquals(0.71f, fast.anticipation + fast.postLaunchDuration, 0.0001f)
        assertEquals(0.26f, fast.returnDuration)
    }

    @Test
    fun staggerDelayScalesWithSpeedWithoutWaitingWhenDisabled() {
        assertEquals(95, RevoMotion.Smooth.staggerDelay(95))
        assertEquals(47, RevoMotion.Fast.staggerDelay(95))
        assertEquals(0, RevoMotion.Off.staggerDelay(Int.MAX_VALUE))
        RevoMotion.entries.forEach { assertEquals(0, it.staggerDelay(-1)) }
    }

    @Test
    fun rollingDigitsStayAlignedThroughCarriesAndSignedLimits() {
        assertEquals('9', "99".digitFromRight(1))
        assertEquals('1', "100".digitFromRight(2))
        assertEquals('0', "100".digitFromRight(0))
        assertNull("99".digitFromRight(2))
        assertNull("0".digitFromRight(-1))
        for (value in listOf(Int.MIN_VALUE, -100, -1, 0, 1, 100, Int.MAX_VALUE)) {
            val text = value.toString()
            assertEquals(text, text.indices.reversed().map { text.digitFromRight(it) }.joinToString(""))
        }
    }

    @Test
    fun loadingDotsArePhaseShiftedAndSeamlessAtLoopBoundaries() {
        for (dot in 0..2) {
            assertEquals(dotPulse(0f, dot), dotPulse(1f, dot), 0.0001f)
            assertEquals(1f, dotPulse(0.5f + dot * 0.16f, dot), 0.0001f)
            assertEquals(0f, dotPulse(dot * 0.16f, dot), 0.0001f)
            for (frame in 0..120) assertTrue(dotPulse(frame / 120f, dot) in 0f..1f)
        }
    }
}
