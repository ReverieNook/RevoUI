// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from ReveriePaint ui/painting/{FloatingPillHandle,FloatingPanelTransition,MixingPaletteWindow}.kt
package top.reverienook.revo.ui

import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.*
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp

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
        val shape = RevoSmoothCornerShape(RevoTheme.corners.lg)
        val transition = updateTransition(state.collapsed && collapsedContent != null, label = "floatingPanel")
        if (!transition.currentState && !transition.targetState) {
            SideEffect { state.settleExpanded(bounds) }
        }
        CompositionLocalProvider(LocalContentColor provides colors.text) {
            Box(
                Modifier.layout { measurable, constraints ->
                    val child = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                    val measured = DpSize(child.width.toDp(), child.height.toDp())
                    // Read drag offsets during placement only. Never recompose panel content on a move.
                    layout(host.width.roundToPx(), host.height.roundToPx()) {
                        val at = state.origin(bounds, measured)
                        child.place(at.x.roundToPx(), at.y.roundToPx())
                    }
                },
            ) {
                PanelGlass(transition, bounds, alpha)
                transition.PanelTransitionContent(
                    modifier = Modifier,
                    collapsedContent = {
                        Box(
                            Modifier.size(bounds.bubble).clip(CircleShape)
                                .panelGrip(gripDescription, { state.collapsed = false }) {
                                    state.move(bounds, true, it)
                                },
                            contentAlignment = Alignment.Center,
                        ) { collapsedContent?.invoke(this) }
                    },
                ) {
                    Column(Modifier.size(expanded), horizontalAlignment = Alignment.CenterHorizontally) {
                        PanelHandle(bounds, expanded.width, gripDescription, state)
                        Box(
                            Modifier.fillMaxSize().clip(shape).pointerInput(Unit) { detectTapGestures {} },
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

/** Keep a single blur sample and rim throughout the morph, independent of the two content fades. */
@Composable
private fun BoxScope.PanelGlass(transition: Transition<Boolean>, bounds: PanelBounds, opacity: Float?) {
    val motion = RevoTheme.motion
    val progress = if (motion == RevoMotion.Off) {
        if (transition.targetState) 0f else 1f
    } else {
        transition.animateFloat(
            transitionSpec = { motion.spatial(PanelPeriod, visibilityThreshold = 0.001f) },
            label = "panelGlass",
        ) { if (it) 0f else 1f }.value.coerceIn(0f, 1f)
    }
    val radius = lerp(bounds.bubble.width / 2, RevoTheme.corners.lg, progress)
    Spacer(
        Modifier.matchParentSize().padding(top = bounds.grip * progress)
            .glassSurface(RevoGlass.Popup, RevoSmoothCornerShape(radius), opacity),
    )
}
