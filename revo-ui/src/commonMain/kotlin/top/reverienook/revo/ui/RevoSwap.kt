// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideIn
import androidx.compose.animation.slideOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * Slide a short label or glyph in from [edge] and carry the previous one out the other side.
 * Render the lambda's argument. Keep input and focus on the parent since both visual slots
 * can exist briefly. Only the current slot contributes accessibility semantics.
 */
@Composable
fun <T> RevoSwap(
    targetState: T,
    modifier: Modifier = Modifier,
    edge: RevoEdge = RevoEdge.Bottom,
    distance: Dp = 8.dp,
    contentAlignment: Alignment = Alignment.CenterStart,
    content: @Composable (T) -> Unit,
) {
    val motion = RevoTheme.motion
    if (motion == RevoMotion.Off) {
        Box(modifier, contentAlignment = contentAlignment) { content(targetState) }
        return
    }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val travel = with(LocalDensity.current) {
        if (distance.value.isFinite()) distance.coerceIn(0.dp, 64.dp).roundToPx() else 0
    }
    val direction = when (edge) {
        RevoEdge.Start -> IntOffset(if (rtl) travel else -travel, 0)
        RevoEdge.End -> IntOffset(if (rtl) -travel else travel, 0)
        RevoEdge.Top -> IntOffset(0, -travel)
        RevoEdge.Bottom -> IntOffset(0, travel)
    }
    AnimatedContent(
        targetState, modifier.clipToBounds(), contentAlignment = contentAlignment,
        transitionSpec = {
            val enter = slideIn(motion.spatial(235)) { direction } + fadeIn(motion.effects(135))
            val exit = slideOut(motion.spatial(205)) { -direction } + fadeOut(motion.effects(105))
            (enter togetherWith exit).using(SizeTransform(clip = false) { _, _ -> motion.spatial(255) })
        },
        label = "revoSwap",
    ) { value ->
        val slot = if (value == targetState) Modifier else Modifier.clearAndSetSemantics {}
        Box(slot, contentAlignment = contentAlignment) { content(value) }
    }
}
