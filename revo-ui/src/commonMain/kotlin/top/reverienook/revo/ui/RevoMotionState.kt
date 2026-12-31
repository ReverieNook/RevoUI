// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.rememberUpdatedState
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

// A snap animation still consumes a frame. Render the direct pointer sample immediately,
// while keeping the spring's origin in sync for a release or a cancelled drag.
@Composable
internal fun revoPosition(
    target: Float,
    tracking: Boolean,
    label: String,
    period: Int = 220,
    threshold: Float = 0.0005f,
): State<Float> {
    val spec = if (tracking) snap() else RevoTheme.motion.spatial(period, visibilityThreshold = threshold)
    val position = revoFloat(target, spec, label)
    return if (tracking) rememberUpdatedState(target) else position
}
