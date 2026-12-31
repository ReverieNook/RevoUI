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
    fun aShortTapHasTheSameLiftAcrossRefreshRates() {
        for (motion in listOf(RevoMotion.Smooth, RevoMotion.Fast)) {
            val peaks = listOf(60, 90, 120, 144, 240).map { hz ->
                val lens = SegmentedLensPhysics(0, 1.06f)
                lens.onGesturePressHold()
                repeat(hz / 20) { lens.stepFrame(1f / hz, motion, 2) }
                lens.onGestureEnd(0, tapPulse = true)
                (1..hz).maxOf {
                    lens.stepFrame(1f / hz, motion, 2)
                    lens.scaleX
                }
            }
            assertTrue(peaks.min() > 1.03f, "$motion peaks $peaks")
            assertTrue(peaks.max() - peaks.min() < 0.004f, "$motion peaks $peaks")
        }
    }

    @Test
    fun mirroredTravelHasEqualStretchAndReversesWithoutTeleporting() {
        for (dock in listOf(true, false)) {
            val right = SegmentedLensPhysics(0, 1.06f, dock)
            val left = SegmentedLensPhysics(3, 1.06f, dock)
            right.onExternalChange(3)
            left.onExternalChange(0)
            repeat(9) {
                right.stepFrame(1f / 120, RevoMotion.Smooth, 3)
                left.stepFrame(1f / 120, RevoMotion.Smooth, 3)
                assertEquals(3f, left.curValue + right.curValue, 0.0001f)
                assertEquals(right.stretchedWidth, left.stretchedWidth, 0.0001f)
                assertEquals(right.stretchedHeight, left.stretchedHeight, 0.0001f)
            }
            assertTrue(right.stretchedWidth > right.scaleX)
            val before = right.curValue
            right.onExternalChange(0)
            assertEquals(before, right.curValue)
            right.stepFrame(1f / 240, RevoMotion.Smooth, 3)
            assertTrue(right.curValue > before)
            settle(right, RevoMotion.Smooth, 120)
            assertEquals(0f, right.curValue)
        }
    }

    @Test
    fun holdingStillCanSleepAndTheNextPointerSampleWakesIt() {
        val lens = SegmentedLensPhysics(0, 1.06f, dock = true)
        lens.onGestureDrag(1.5f, 4f)
        settle(lens, RevoMotion.Smooth, 60)
        assertFalse(lens.needsStepping())
        assertEquals(1.5f, lens.curValue, 0.001f)
        lens.onGestureDrag(Float.NaN)
        assertFalse(lens.needsStepping())
        lens.onGestureDrag(2.3f, -3f)
        assertTrue(lens.needsStepping())
        lens.stepFrame(Float.NaN, RevoMotion.Smooth, 3)
        lens.stepFrame(2f, RevoMotion.Smooth, 3)
        assertTrue(lens.curValue in 1.5f..2.3f)
        lens.onGestureEnd(0)
        assertTrue(lens.stepFrame(0f, RevoMotion.Off, 3))
        assertEquals(0f, lens.dragOffsetPx)
        assertEquals(0f, lens.curValue)
    }

    @Test
    fun aLongJumpStretchesFurtherThanAnAdjacentChangeWithoutFlatteningTheLens() {
        for (dock in listOf(true, false)) {
            val widths = listOf(1, 2, 5).map { distance ->
                val lens = SegmentedLensPhysics(0, if (dock) 1.24f else 1.06f, dock)
                lens.onExternalChange(distance)
                repeat(8) { lens.stepFrame(1f / 120, RevoMotion.Smooth, 5) }
                assertTrue(lens.stretchedHeight / lens.scaleY in 0.84f..1f)
                lens.stretchedWidth / lens.scaleX
            }
            assertTrue(widths.first() > 1.04f && widths.last() < 1.20f, "$dock $widths")
            assertTrue(widths.zipWithNext().all { (a, b) -> b > a + 0.004f }, "$dock $widths")
        }
    }

    @Test
    fun travelUsesElapsedTimeWhenFramesAreLateOrSpeedChanges() {
        for (dock in listOf(false, true)) {
            fun run(frames: Int, time: Float, motion: RevoMotion) = SegmentedLensPhysics(0, 1.06f, dock).apply {
                onExternalChange(3)
                repeat(frames) { stepFrame(time / frames, motion, 3) }
            }
            val steady = run(12, 0.1f, RevoMotion.Smooth)
            for (other in listOf(run(1, 0.1f, RevoMotion.Smooth), run(7, 0.048f, RevoMotion.Fast))) {
                assertEquals(steady.curValue, other.curValue, 0.002f)
                assertEquals(steady.stretchedWidth, other.stretchedWidth, 0.005f)
                assertEquals(steady.stretchedHeight, other.stretchedHeight, 0.005f)
            }
            val held = run(1, 0.1f, RevoMotion.Smooth)
            held.onGestureDrag(1.25f)
            held.stepFrame(0.04f, RevoMotion.Smooth, 3)
            val atRelease = held.curValue
            held.onGestureEnd(3)
            assertEquals(atRelease, held.curValue)
            held.stepFrame(0.001f, RevoMotion.Fast, 3)
            assertTrue(held.curValue < atRelease, "A reversal must carry the incoming velocity")
        }
    }

    @Test
    fun releasingAFastDragNeverThrowsTheLensPastTheLastSlot() {
        for (dock in listOf(false, true)) for (speed in listOf(RevoMotion.Smooth, RevoMotion.Fast)) {
            val lens = SegmentedLensPhysics(0, 1.06f, dock)
            lens.onGestureDrag(4f)
            lens.stepFrame(0.025f, speed, 4)
            lens.onGestureEnd(4)
            repeat(45) {
                lens.stepFrame(1f / 120, speed, 4)
                assertTrue(lens.curValue in 0f..4.001f, "Overshoot ${lens.curValue} at step $it")
            }
        }
    }

    @Test
    fun rubberBandIsBoundedEvenWithOneSlot() {
        assertEquals(0.7f, dampSegment(0.7f, 2))
        assertEquals(-0.08f, dampSegment(-100f, 2))
        assertEquals(2.08f, dampSegment(100f, 2))
        assertEquals(0.08f, dampSegment(100f, 0))
    }
}
