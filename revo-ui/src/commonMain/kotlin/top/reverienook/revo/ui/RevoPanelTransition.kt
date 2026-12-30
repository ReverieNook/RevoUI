// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from ReveriePaint ui/painting/{FloatingPanelTransition,quickcolor/QuickColorWindow}.kt
package top.reverienook.revo.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize

internal const val PanelPeriod = 310

private class PanelSlot(val host: SharedTransitionScope, val visibility: AnimatedVisibilityScope)
private val LocalPanelSlot = compositionLocalOf<PanelSlot?> { null }

/**
 * Carries a visual element between the two slots of [RevoPanelTransition] or [RevoFloatingPanel].
 * Use the same stable, panel-local [key] once in each slot. Put this before size and background.
 * A missing counterpart, an unrelated container or disabled motion leaves the element in place.
 */
@Composable
fun Modifier.revoPanelElement(key: Any): Modifier {
    val slot = LocalPanelSlot.current ?: return this
    val motion = RevoTheme.motion
    val visibility = slot.visibility.transition
    return with(slot.host) {
        sharedElement(
            sharedContentState = rememberSharedContentState(key),
            animatedVisibilityScope = slot.visibility,
            // Hand drawing back to the settled slot before its counterpart leaves the overlay.
            renderInOverlayDuringTransition = visibility.currentState != EnterExitState.Visible ||
                visibility.targetState != EnterExitState.Visible,
            boundsTransform = { _, _ -> motion.spatial(PanelPeriod) },
        )
    }
}

/**
 * Switches between a full panel and a compact representation, such as a color bubble.
 * Give the two slots their natural sizes. Place a shared background or clip on [modifier].
 * Use [revoPanelElement] to keep a matching swatch or icon visible throughout both directions.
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
        CompositionLocalProvider(LocalPanelSlot provides null) {
            Box(modifier, contentAlignment = Alignment.Center) {
                if (targetState) collapsedContent() else content()
            }
        }
        return
    }

    var bounds by remember { mutableStateOf(IntSize.Zero) }
    // Keep drag, scroll and parent offsets outside the shared coordinate system. Only the
    // difference between the two slots should drive the spring, even on its last frame.
    SharedTransitionLayout(modifier) {
        val host = this
        this@PanelTransitionContent.AnimatedContent(
            modifier = Modifier.onSizeChanged { bounds = it },
            contentAlignment = Alignment.Center,
            transitionSpec = {
                val fade = fadeIn(motion.effects(170)) togetherWith fadeOut(motion.effects(135))
                fade.using(SizeTransform(clip = false) { _, _ -> motion.spatial(PanelPeriod) })
            },
        ) { compact ->
            val slot = remember(host, this) { PanelSlot(host, this) }
            CompositionLocalProvider(LocalPanelSlot provides slot) {
                if (compact) {
                    collapsedContent()
                } else {
                    // Measure at full size. Fit once in drawing so controls never wrap mid-transition.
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
    }
}
