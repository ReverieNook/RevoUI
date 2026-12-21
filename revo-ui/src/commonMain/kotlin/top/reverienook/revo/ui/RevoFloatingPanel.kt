// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from ReveriePaint ui/painting/{FloatingPillHandle,FloatingPanelTransition,MixingPaletteWindow}.kt
package top.reverienook.revo.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.*
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

/**
 * Non-modal overlay. [modifier] defines the available area, not the size of the glass body.
 * Place over a sibling in a Box or in [RevoGlassHost]. Empty space passes input to that sibling.
 * Supply [collapsedContent] for tap-to-collapse and [resizeDescription] for the bottom-right grip.
 * The host manages visibility and actions. Hoist content state above this call across collapses.
 * [opacity] changes only the background, leaving controls and text fully opaque.
 */
@Composable
fun RevoFloatingPanel(
    gripDescription: String,
    modifier: Modifier = Modifier,
    state: RevoFloatingPanelState = rememberRevoFloatingPanelState(),
    minWidth: Dp = 160.dp,
    minHeight: Dp = 96.dp,
    resizeDescription: String? = null,
    opacity: Float? = null,
    collapsedContent: (@Composable BoxScope.() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val motion = RevoTheme.motion
    val colors = RevoTheme.colors
    val alpha = opacity?.takeIf { it.isFinite() }?.coerceIn(0f, 1f)
    BoxWithConstraints(modifier.fillMaxSize().clipToBounds()) {
        val host = DpSize(
            if (constraints.hasBoundedWidth) maxWidth else state.size.width,
            if (constraints.hasBoundedHeight) maxHeight else state.size.height + PanelGripHeight,
        )
        if (host.width <= 0.dp || host.height <= 0.dp) return@BoxWithConstraints
        val bounds = PanelBounds(host, minWidth, minHeight, collapsedContent != null)
        val expanded = bounds.expanded(state.size)
        val shape = RoundedCornerShape(RevoTheme.corners.lg)
        val transition = updateTransition(state.collapsed && collapsedContent != null, label = "floatingPanel")
        if (!transition.currentState && !transition.targetState) {
            SideEffect { state.settleExpanded(bounds) }
        }
        CompositionLocalProvider(LocalContentColor provides colors.text) {
            transition.AnimatedContent(
                modifier = Modifier.layout { measurable, constraints ->
                    val child = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                    val measured = DpSize(child.width.toDp(), child.height.toDp())
                    // Read drag offsets during placement only. Never recompose panel content on a move.
                    layout(host.width.roundToPx(), host.height.roundToPx()) {
                        val at = state.origin(bounds, measured)
                        child.place(at.x.roundToPx(), at.y.roundToPx())
                    }
                },
                transitionSpec = { floatingTransition(motion) },
                contentAlignment = Alignment.TopCenter,
            ) { compact ->
                if (compact) {
                    Box(
                        Modifier.size(bounds.bubble).glassSurface(RevoGlass.Popup, CircleShape, alpha)
                            .panelGrip(gripDescription, { state.collapsed = false }) { state.move(bounds, true, it) },
                        contentAlignment = Alignment.Center,
                    ) { collapsedContent?.invoke(this) }
                } else {
                    Column(Modifier.size(expanded), horizontalAlignment = Alignment.CenterHorizontally) {
                        PanelHandle(bounds, expanded.width, gripDescription, state)
                        Box(
                            Modifier.fillMaxSize().glassSurface(RevoGlass.Popup, shape, alpha)
                                .pointerInput(Unit) { detectTapGestures {} },
                        ) {
                            content()
                            if (resizeDescription != null) {
                                PanelResizeHandle(resizeDescription, Modifier.align(AbsoluteAlignment.BottomRight)) {
                                    state.resize(bounds, it)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun AnimatedContentTransitionScope<Boolean>.floatingTransition(motion: RevoMotion): ContentTransform {
    if (motion == RevoMotion.Off) return (EnterTransition.None togetherWith ExitTransition.None).using(null)
    val pivot = TransformOrigin(0.5f, 0f)
    val enter = fadeIn(motion.enterSpring()) +
        scaleIn(motion.enterSpring(), initialScale = 0.86f, transformOrigin = pivot)
    val exit = fadeOut(motion.exitTween(120)) +
        scaleOut(motion.exitTween(120), targetScale = 0.86f, transformOrigin = pivot)
    return (enter togetherWith exit).using(SizeTransform(clip = false))
}
