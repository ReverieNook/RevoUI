// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class NumberDraftTest {
    private fun enter(keys: String, decimals: Int = 1) =
        keys.fold(NumberDraft("26")) { draft, key -> draft.edit(key, decimals) }

    @Test
    fun firstDigitReplacesButBackspaceEditsCurrentValue() {
        assertEquals("45", enter("45").text)
        assertEquals("20", enter("B0").text)
        assertEquals("0.5", enter("C.5.7").text)
        assertEquals("-0.5", enter("C-.5").text)
        assertEquals("2", enter("002--").text)
        assertEquals("123456789012", enter("1234567890123").text)
    }

    @Test
    fun arrowsEndReplacementAndEditAtTheCaret() {
        assertEquals(NumberDraft("246", false, 2), enter("<4"))
        assertEquals(NumberDraft("6", false, 0), enter("<B"))
        assertEquals(NumberDraft("26", false, 0), enter("<<<B"))
        assertEquals(NumberDraft("26", false, 2), enter("<>>>"))
        assertEquals(NumberDraft("2.6", false, 2), enter("<."))
        assertEquals("2.6", enter("<.7").text)
        assertEquals("12.6", enter("<.<<1").text)
        assertEquals("-246", enter("-<4").text)
        assertEquals("26", enter("<.B").text)
    }

    @Test
    fun onlyCompleteInRangeValuesCanCommit() {
        val range = 0.0..100.0
        assertNull(enter("C").value(range, 0))
        assertNull(enter("C-").value(range, 0))
        assertNull(enter("101").value(range, 0))
        assertNull(enter("1.5").value(range, 0))
        assertNull(NumberDraft("NaN").value(range, 1))
        assertEquals(100.0, enter("100", 0).value(range, 0))
        assertEquals(0.0, enter("0", 0).value(range, 0))
    }
}
