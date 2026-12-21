// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from ReveriePaint ui/painting/{FloatingPillHandle,FloatingResizeHandle}.kt
package top.reverienook.revo.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

@Composable
internal fun PanelHandle(
    bounds: PanelBounds,
    width: Dp,
    description: String,
    state: RevoFloatingPanelState,
) {
    val colors = RevoTheme.colors
    val visual = (width * 0.26f).coerceIn(36.dp, 128.dp)
    val touch = minOf(width, maxOf(64.dp, visual + 24.dp))
    var pressed by remember { mutableStateOf(false) }
    var hovered by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        if (pressed) 0.92f else 1f, RevoTheme.motion.snapBouncy, label = "floatingGrip",
    )
    Box(
        Modifier.size(touch, bounds.grip)
            .observeMouseHover(true) { point, _ -> hovered = point != null }
            .panelGrip(
                description,
                onClick = if (bounds.canCollapse) ({ state.collapsed = true }) else null,
                onPress = { pressed = it },
            ) { state.move(bounds, false, it) },
        contentAlignment = Alignment.BottomCenter,
    ) {
        Box(
            Modifier.padding(bottom = 3.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .size(visual, 4.dp)
                .background(colors.icon.copy(alpha = if (pressed || hovered) 0.85f else 0.68f), CircleShape),
        )
    }
}

@Composable
internal fun PanelResizeHandle(description: String, modifier: Modifier, onResize: (DpOffset) -> Unit) {
    var hovered by remember { mutableStateOf(false) }
    val colors = RevoTheme.colors
    val ink = if (hovered) colors.accent else colors.subText.copy(alpha = 0.75f)
    val inset = maxOf(3.dp, RevoTheme.corners.lg * 0.36f)
    Box(
        modifier.size(26.dp).observeMouseHover(true) { point, _ -> hovered = point != null }
            .panelGrip(description, onDrag = onResize).absolutePadding(right = inset, bottom = inset),
        contentAlignment = AbsoluteAlignment.BottomRight,
    ) {
        Canvas(Modifier.size(12.dp)) {
            val stroke = 1.6.dp.toPx()
            val w = size.width
            val h = size.height
            drawLine(ink, Offset(w, h * 0.35f), Offset(w * 0.35f, h), stroke)
            drawLine(ink, Offset(w, h * 0.72f), Offset(w * 0.72f, h), stroke)
        }
    }
}

/** The inner drag detector cancels the outer clickable once slop is crossed, retaining keyboard activation. */
@Composable
internal fun Modifier.panelGrip(
    description: String,
    onClick: (() -> Unit)? = null,
    onPress: (Boolean) -> Unit = {},
    onDrag: (DpOffset) -> Unit,
): Modifier {
    val press by rememberUpdatedState(onPress)
    val drag by rememberUpdatedState(onDrag)
    val tap = if (onClick == null) Modifier else Modifier.clickable(
        remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = onClick,
    )
    return semantics { contentDescription = description }.pointerHoverIcon(PointerIcon.Hand)
        .then(tap).pointerInput(onClick != null) {
            awaitEachGesture {
                val down = awaitFirstDown()
                if (onClick == null) down.consume()
                val slop = if (down.type == PointerType.Mouse) 2.dp.toPx() else viewConfiguration.touchSlop
                var dragging = false
                var pending = Offset.Zero
                press(true)
                try {
                    while (true) {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed || change.isConsumed) break
                        pending += change.positionChange()
                        if (!dragging && pending.getDistance() <= slop) continue
                        dragging = true
                        change.consume()
                        drag(DpOffset(pending.x.toDp(), pending.y.toDp()))
                        pending = Offset.Zero
                    }
                } finally {
                    press(false)
                }
            }
        }
}
