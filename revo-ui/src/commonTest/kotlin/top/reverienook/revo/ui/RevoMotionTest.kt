// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.TargetBasedAnimation
import androidx.compose.animation.core.VectorConverter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RevoMotionTest {
    private fun animation(spec: AnimationSpec<Float>) =
        TargetBasedAnimation(spec, Float.VectorConverter, 0f, 1f)

    @Test
    fun structuralTravelIsCriticallyDampedWithAPredictableResponse() {
        val smooth = animation(RevoMotion.Smooth.spatial(360, visibilityThreshold = 0.0001f))
        val fast = animation(RevoMotion.Fast.spatial(360, visibilityThreshold = 0.0001f))
        assertEquals(0.90f, smooth.getValueFromNanos(223_000_000), 0.002f)
        assertEquals(0.99f, smooth.getValueFromNanos(380_000_000), 0.002f)
        assertTrue(fast.durationNanos < smooth.durationNanos)
        for (animation in listOf(smooth, fast)) {
            var previous = 0f
            for (ms in 0L..700L step 4) {
                val p = animation.getValueFromNanos(ms * 1_000_000)
                assertTrue(p in previous..1f)
                previous = p
            }
        }
    }

    @Test
    fun opacityStaysBoundedAndOnlySoftSurfacesOvershoot() {
        for (mode in listOf(RevoMotion.Smooth, RevoMotion.Fast)) {
            val effect = animation(mode.effects(140))
            val soft = animation(mode.spatial(260, bounce = 0.4f))
            assertTrue((0L..300L).all { effect.getValueFromNanos(it * 1_000_000) in 0f..1f })
            assertTrue((0L..300L).any { soft.getValueFromNanos(it * 1_000_000) > 1.01f })
            assertTrue(animation(mode.spatial(1, Float.NaN)).getValueFromNanos(16_000_000).isFinite())
        }
    }

    @Test
    fun lightAndPressureSettleBeforeTheLiquidRelease() {
        val smooth = RevoMotion.Smooth
        val light = animation(smooth.effects())
        val press = animation(smooth.snapBouncy)
        val release = animation(smooth.springJelly)
        assertEquals(140_000_000L, light.durationNanos)
        assertEquals(63_000_000L, animation(RevoMotion.Fast.effects()).durationNanos)
        assertTrue(light.getValueFromNanos(70_000_000L) in 0.75f..0.95f)
        assertTrue(light.durationNanos < press.durationNanos)
        assertTrue(press.durationNanos < release.durationNanos)
        val samples = 0L..500L step 4
        assertTrue(samples.maxOf { press.getValueFromNanos(it * 1_000_000L) } in 1.01f..1.09f)
        assertTrue(samples.maxOf { release.getValueFromNanos(it * 1_000_000L) } in 1.20f..1.28f)
    }

    @Test
    fun offAndNonPositiveDurationsNeverWaitForAFrame() {
        val specs = listOf(
            RevoMotion.Off.spatial<Float>(), RevoMotion.Off.effects(), RevoMotion.Smooth.spatial(0),
            RevoMotion.Fast.effects(-1), RevoMotion.Off.popupExitSpec(), RevoMotion.Off.enterSpring(),
        )
        for (spec in specs) assertEquals(1f, animation(spec).getValueFromNanos(0))
    }
}
