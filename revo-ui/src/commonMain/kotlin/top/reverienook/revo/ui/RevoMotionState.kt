// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

// A change of spec alone does not retarget animate*AsState. Drop the running animation
// on Off even if the destination stayed the same. Re-enabling starts at the latest value.
@Composable
internal fun revoFloat(
    targetValue: Float,
    animationSpec: AnimationSpec<Float>,
    label: String,
): State<Float> {
    if (RevoTheme.motion == RevoMotion.Off) return rememberUpdatedState(targetValue)
    // The Compose default (0.01) is a large part of a small scale change, or several pixels
    // on a long track. Preserve explicit, unit-specific thresholds on spatial springs.
    val threshold = (animationSpec as? SpringSpec<Float>)?.visibilityThreshold ?: 0.001f
    return animateFloatAsState(targetValue, animationSpec, visibilityThreshold = threshold, label = label)
}

@Composable
internal fun revoColor(
    targetValue: Color,
    animationSpec: AnimationSpec<Color> = RevoTheme.motion.effects(),
    label: String,
): State<Color> {
    if (RevoTheme.motion == RevoMotion.Off) return rememberUpdatedState(targetValue)
    return animateColorAsState(targetValue, animationSpec, label = label)
}

/**
 * Follow [targetValue] directly while [tracking], then spring from the last displayed sample.
 * Set [tracking] to false and supply the destination together on release or cancellation.
 * Changes of destination in flight preserve velocity. The returned state stays the same
 * across gestures, so a long-lived pointer handler can read its current value at pickup.
 *
 * [durationMillis] is the period used by [RevoMotion.spatial]. Non-positive periods and
 * [RevoMotion.Off] snap immediately. [visibilityThreshold] uses the same units as [targetValue].
 */
@Composable
fun rememberRevoPosition(
    targetValue: Float,
    tracking: Boolean,
    durationMillis: Int = 220,
    visibilityThreshold: Float = 0.0005f,
    label: String = "RevoPosition",
): State<Float> {
    val motion = RevoTheme.motion
    val target = if (targetValue.isFinite()) targetValue else 0f
    val position = remember { TrackedPosition(target) }
    if (tracking || motion == RevoMotion.Off || durationMillis <= 0) {
        // Leaving the transition's composition cancels even a flight to the same target.
        position.sample = target
        position.flight = null
    } else {
        val threshold = visibilityThreshold.takeIf { it.isFinite() && it > 0f } ?: 0.0005f
        val state = remember { MutableTransitionState(position.sample) }
        state.targetState = target
        position.flight = rememberTransition(state, label).animateFloat(
            transitionSpec = { motion.spatial(durationMillis, visibilityThreshold = threshold) },
            label = label,
        ) { it }
    }
    return position
}

private class TrackedPosition(initial: Float) : State<Float> {
    var sample by mutableFloatStateOf(initial)
    var flight by mutableStateOf<State<Float>?>(null)
    override val value: Float get() = flight?.value ?: sample
}
