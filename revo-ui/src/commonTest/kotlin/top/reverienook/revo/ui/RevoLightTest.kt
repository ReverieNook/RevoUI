// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import kotlin.test.Test
import kotlin.test.assertEquals

class RevoLightTest {
    @Test
    fun intensityAndProgressAlwaysResolveToFiniteFractions() {
        for (input in listOf(Float.NaN, Float.NEGATIVE_INFINITY, -1f, 0f)) {
            assertEquals(0f, input.revoFraction())
        }
        for (input in listOf(1f, Float.POSITIVE_INFINITY, Float.MAX_VALUE)) {
            assertEquals(1f, input.revoFraction())
        }
        assertEquals(0.68f, 0.68f.revoFraction())
    }

    @Test
    fun glowAndWaveUseTheSameLocalCoordinates() {
        val size = Size(240f, 600f)
        val origin = Offset(0.25f, 0.75f)
        val card = WaveSize(size.width, size.height).sourceRect(origin, null, 2f)
        assertEquals(Offset(card.centerX, card.centerY), size.fractionalPoint(origin))
    }
}
