// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SegmentedLensTest {
    private fun settle(lens: SegmentedLensPhysics, motion: RevoMotion, fps: Int): Int {
        for (frame in 1..fps * 2) {
            if (lens.stepFrame(1f / fps, motion, 3)) return frame
        }
        error("Indicator never settled at $fps Hz")
    }

    @Test
    fun motionEndsExactlyOnTargetAndStopsRequestingFrames() {
        for (fps in listOf(30, 60, 90, 120, 144)) {
            val times = RevoMotion.entries.map { motion ->
                val lens = SegmentedLensPhysics(0, 1.06f)
                lens.onExternalChange(3)
                val frames = settle(lens, motion, fps)
                assertEquals(3f, lens.curValue)
                assertEquals(1f, lens.scaleX)
                assertEquals(1f, lens.scaleY)
                assertFalse(lens.needsStepping())
                frames
            }
            assertTrue(times[1] < times[0])
            assertEquals(1, times[2])
        }
    }

    @Test
    fun dragPreviewCanReturnToCommittedIndexOnCancel() {
        val lens = SegmentedLensPhysics(1, 1.06f)
        lens.onGestureDragStart()
        lens.onGestureDrag(2.75f)
        repeat(10) { lens.stepFrame(1f / 60, RevoMotion.Smooth, 3) }
        assertTrue(lens.curValue > 2f)
        assertTrue(lens.liftFraction > 0f)
        lens.onGestureEnd(1)
        settle(lens, RevoMotion.Smooth, 60)
        assertEquals(1f, lens.curValue)
        assertFalse(lens.needsStepping())
    }

    @Test
    fun rubberBandIsBoundedEvenWithOneSlot() {
        assertEquals(0.7f, dampSegment(0.7f, 2))
        assertEquals(-0.08f, dampSegment(-100f, 2))
        assertEquals(2.08f, dampSegment(100f, 2))
        assertEquals(0.08f, dampSegment(100f, 0))
    }
}
