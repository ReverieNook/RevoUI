// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class RevoFloatingPanelStateTest {
    private fun bounds(width: Int = 400, height: Int = 300) =
        PanelBounds(DpSize(width.dp, height.dp), 160.dp, 96.dp, canCollapse = true)

    private fun RevoFloatingPanelState.at(host: PanelBounds) = origin(host, host.expanded(size))

    @Test
    fun nearestEdgesSurviveWindowResizeAndStateRestoration() {
        val state = RevoFloatingPanelState(200.dp, 125.dp)
        val host = bounds()
        assertEquals(DpOffset(100.dp, 80.dp), state.at(host))
        state.move(host, false, DpOffset(91.dp, 64.dp))
        assertEquals(DpOffset(191.dp, 144.dp), state.at(host))
        val small = bounds(90, 60)
        assertEquals(small.host, small.expanded(state.size))
        assertEquals(DpOffset.Zero, state.at(small))
        state.collapsed = true
        val saved = with(RevoFloatingPanelState.Saver) { SaverScope { true }.save(state) }
        val restored = assertNotNull(RevoFloatingPanelState.Saver.restore(assertNotNull(saved)))
        assertEquals(true, restored.collapsed)
        assertEquals(DpOffset(391.dp, 344.dp), restored.at(bounds(600, 500)))
        restored.resetPosition()
        assertEquals(DpOffset(100.dp, 80.dp), restored.at(host))
    }

    @Test
    fun compactAndExpandedFramesShareATopCenterUntilClamped() {
        val host = bounds()
        val state = RevoFloatingPanelState(200.dp, 125.dp)
        state.move(host, false, DpOffset(30.dp, 5.dp))
        assertEquals(DpOffset(207.dp, 85.dp), state.origin(host, host.bubble))
        state.move(host, true, DpOffset((-50).dp, 25.dp))
        assertEquals(DpOffset(80.dp, 110.dp), state.at(host))
        state.move(host, true, DpOffset(500.dp, 500.dp))
        assertEquals(DpOffset(354.dp, 254.dp), state.origin(host, host.bubble))
        assertEquals(DpOffset(200.dp, 160.dp), state.at(host))
    }

    @Test
    fun repeatedResizeDeltasKeepOriginAndClampBothAxes() {
        val host = bounds()
        val state = RevoFloatingPanelState(200.dp, 125.dp)
        repeat(5) { state.resize(host, DpOffset(1.5.dp, 2.dp)) }
        assertEquals(DpSize(207.5.dp, 135.dp), state.size)
        state.resize(host, DpOffset(500.dp, 500.dp))
        assertEquals(DpSize(300.dp, 205.dp), state.size)
        state.resize(host, DpOffset((-600).dp, (-600).dp))
        assertEquals(DpSize(160.dp, 96.dp), state.size)
        assertEquals(DpOffset(100.dp, 80.dp), state.at(host))
    }

    @Test
    fun emptyHostAndInvalidPreferredDimensionsStayFinite() {
        val state = RevoFloatingPanelState(Dp.Infinity, Dp.Unspecified)
        val empty = bounds(0, 0)
        assertEquals(DpSize(260.dp, 176.dp), state.size)
        assertEquals(DpOffset.Zero, state.at(empty))
        assertEquals(DpSize.Zero, empty.expanded(state.size))
    }
}
