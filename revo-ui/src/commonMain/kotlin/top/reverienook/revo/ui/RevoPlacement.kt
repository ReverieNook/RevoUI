// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FloatSpringSpec
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isFinite
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Spring to the measured size of a child while preserving the corner or edge at [alignment].
 * Apply the background before this modifier and the changing size after it. For direct
 * manipulation (such as a draggable resize handle), disable the spring during the gesture.
 */
@Composable
fun Modifier.revoResize(
    alignment: Alignment = Alignment.TopStart,
    durationMillis: Int = 280,
    enabled: Boolean = true,
): Modifier {
    val motion = RevoTheme.motion
    if (!enabled || durationMillis <= 0 || motion == RevoMotion.Off) return this
    return animateContentSize(
        animationSpec = motion.spatial(durationMillis, visibilityThreshold = IntSize(1, 1)),
        alignment = alignment,
    )
}

/**
 * Animate a child's new position inside a Row, Column or FlowRow. Give reordered children
 * stable composition keys. Put this before clickable so input follows the visual layer.
 * The first layout is immediate and a moving parent is never chased. Use animateItem in lazy lists.
 */
@Composable
fun Modifier.revoPlacement(enabled: Boolean = true, durationMillis: Int = 300): Modifier {
    val motion = RevoTheme.motion
    if (!enabled || motion == RevoMotion.Off || durationMillis <= 0) return this
    val scope = rememberCoroutineScope()
    val spring = remember(durationMillis, motion) {
        FloatSpringSpec(1f, motion.spatialStiffness(durationMillis))
    }
    val placement = remember(scope) { PlacementSpring(scope, spring) }
    SideEffect { placement.spring = spring }
    return onPlaced { placement.moveTo(it.positionInParent()) }
        .graphicsLayer {
            translationX = placement.x.position
            translationY = placement.y.position
        }
}

private class PlacementSpring(private val scope: CoroutineScope, var spring: FloatSpringSpec) {
    val x = RevoSpringAxis(0.1f)
    val y = RevoSpringAxis(0.1f)
    private var anchor: Offset? = null
    private var job: Job? = null

    fun moveTo(next: Offset) {
        if (!next.isFinite) return
        val last = anchor
        anchor = next
        if (last == null || next == last) return
        val scale = scope.coroutineContext[MotionDurationScale]
        if (!scale.isActive()) {
            job?.cancel()
            finish()
            return
        }
        // Compensate for layout before this very draw, retaining any movement still in progress.
        // Reading the previous offset must not subscribe placement to every frame of the spring.
        Snapshot.withoutReadObservation {
            x.position += last.x - next.x
            y.position += last.y - next.y
        }
        if (job?.isActive == true) return
        job = scope.launch {
            var previous = withFrameNanos { it }
            do {
                val now = withFrameNanos { it }
                if (!scale.isActive()) {
                    finish()
                    break
                }
                val dt = frameDelta(now - previous, scale?.scaleFactor ?: 1f)
                val moving = x.step(spring, dt) or y.step(spring, dt)
                previous = now
            } while (moving)
        }
    }

    private fun finish() {
        x.finish()
        y.finish()
    }

    private fun MotionDurationScale?.isActive(): Boolean =
        this == null || (scaleFactor.isFinite() && scaleFactor > 0f)
}
