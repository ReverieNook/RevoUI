// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState

/** Two ends of a moving indicator, in the same units as the target. Read them in draw or placement. */
@Stable
class RevoTrail internal constructor(leading: State<Float>, trailing: State<Float>) {
    val head: Float by leading
    val tail: Float by trailing
    val center: Float get() = head * 0.5f + tail * 0.5f
}

/**
 * Both ends start at [targetValue] and retarget from their own position and velocity.
 * The difference between the two spring periods controls the stretch. A non-positive
 * period pins that end to the target, e.g. use a zero [headMillis] while dragging.
 */
@Composable
fun rememberRevoTrail(
    targetValue: Float,
    headMillis: Int = 210,
    tailMillis: Int = 355,
): RevoTrail {
    val motion = RevoTheme.motion
    val target = targetValue.takeIf { it.isFinite() } ?: 0f
    @Composable
    fun end(period: Int, label: String): State<Float> {
        if (period <= 0 || motion == RevoMotion.Off) return rememberUpdatedState(target)
        return revoFloat(target, motion.spatial(period, visibilityThreshold = 0.0005f), label)
    }
    val head = end(headMillis, "trailHead")
    val tail = end(tailMillis, "trailTail")
    return remember(head, tail) { RevoTrail(head, tail) }
}
