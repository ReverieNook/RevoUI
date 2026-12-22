// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from ReveriePaint ui/painting/{FloatingPanelTransition,quickcolor/QuickColorWindow}.kt
package top.reverienook.revo.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize

/**
 * Switches between a full panel and a compact representation, such as a color bubble.
 * Give the two slots their natural sizes. Place a shared background or clip on [modifier].
 * The parent positions the animated bounds. The caller owns gestures and any state that
 * must outlive a slot, since the outgoing content is disposed when the transition finishes.
 */
@Composable
fun RevoPanelTransition(
    collapsed: Boolean,
    modifier: Modifier = Modifier,
    collapsedContent: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    val transition = updateTransition(collapsed, label = "panelTransition")
    transition.PanelTransitionContent(modifier, collapsedContent, content)
}

/** The floating panel also needs the transition's settled state to commit its drag anchor. */
@Composable
internal fun Transition<Boolean>.PanelTransitionContent(
    modifier: Modifier,
    collapsedContent: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    val motion = RevoTheme.motion
    if (motion == RevoMotion.Off) {
        Box(modifier, contentAlignment = Alignment.Center) {
            if (targetState) collapsedContent() else content()
        }
        return
    }

    var bounds by remember { mutableStateOf(IntSize.Zero) }
    AnimatedContent(
        modifier = modifier.onSizeChanged { bounds = it },
        contentAlignment = Alignment.Center,
        transitionSpec = {
            val pivot = TransformOrigin(0.5f, 0f)
            val enter = fadeIn(motion.enterSpring()) +
                scaleIn(motion.enterSpring(), initialScale = 0.86f, transformOrigin = pivot)
            val exit = fadeOut(motion.exitTween(120)) +
                scaleOut(motion.exitTween(120), targetScale = 0.86f, transformOrigin = pivot)
            (enter togetherWith exit).using(SizeTransform(clip = false) { _, _ -> motion.enterSpring() })
        },
    ) { compact ->
        if (compact) {
            collapsedContent()
        } else {
            // Measure at full size. Read the current bounds only during drawing so a moving
            // glass clip never crops the controls or makes the layout reflow on each frame.
            Box(
                Modifier.graphicsLayer {
                    val frame = bounds
                    if (frame.width > 0 && frame.height > 0 && size.width > 0f && size.height > 0f) {
                        val fit = minOf(1f, frame.width / size.width, frame.height / size.height)
                        scaleX = fit
                        scaleY = fit
                    }
                },
            ) { content() }
        }
    }
}
