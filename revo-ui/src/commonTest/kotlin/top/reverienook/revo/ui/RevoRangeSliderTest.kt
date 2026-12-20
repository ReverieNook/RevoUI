// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RevoRangeSliderTest {
    @Test
    fun nonFiniteOrEmptyBoundsDisableInput() {
        assertTrue((-3f..10f).validSliderRange())
        assertFalse((1f..1f).validSliderRange())
        assertFalse((10f..0f).validSliderRange())
        assertFalse((Float.NaN..1f).validSliderRange())
        assertFalse((0f..Float.POSITIVE_INFINITY).validSliderRange())
        assertFalse((-Float.MAX_VALUE..Float.MAX_VALUE).validSliderRange())
    }

    @Test
    fun selectionIsOrderedClampedAndAllowsCoincidentHandles() {
        val bounds = -10f..70f
        assertEquals(12f..40f, (40f..12f).clampSelection(bounds))
        assertEquals(70f..70f, (75f..80f).clampSelection(bounds))
        assertEquals(-10f..3f, (Float.NaN..3f).clampSelection(bounds))
        assertEquals(bounds, (-30f..Float.POSITIVE_INFINITY).clampSelection(bounds))
    }
}
