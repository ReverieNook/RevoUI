// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.BasicTooltipBox
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberBasicTooltipState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties

/** Preferred side of the anchor. Start and End follow the layout direction. */
enum class RevoTooltipPlacement { Above, Below, Start, End }

internal class TooltipPosition(
    private val gap: Int,
    private val placement: RevoTooltipPlacement = RevoTooltipPlacement.Above,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val maxX = (windowSize.width - popupContentSize.width).coerceAtLeast(0)
        val maxY = (windowSize.height - popupContentSize.height).coerceAtLeast(0)
        val above = anchorBounds.top - gap - popupContentSize.height
        val below = anchorBounds.bottom + gap
        val left = anchorBounds.left - gap - popupContentSize.width
        val right = anchorBounds.right + gap
        val centerX = anchorBounds.center.x - popupContentSize.width / 2
        val centerY = anchorBounds.center.y - popupContentSize.height / 2
        val horizontal = placement == RevoTooltipPlacement.Start || placement == RevoTooltipPlacement.End
        val preferLeft = (placement == RevoTooltipPlacement.Start) == (layoutDirection == LayoutDirection.Ltr)
        val fitsX = left >= 0 || right <= maxX
        val fitsY = above >= 0 || below <= maxY
        // Flip on the preferred axis first. A wide label on a narrow rail can still fit above or below.
        val useSide = if (horizontal) fitsX || !fitsY else !fitsY && fitsX
        val x = when {
            !useSide -> centerX
            left >= 0 && (preferLeft || right > maxX) -> left
            right <= maxX -> right
            anchorBounds.center.x > windowSize.width / 2 -> left
            else -> right
        }
        val y = when {
            useSide -> centerY
            above >= 0 && (placement != RevoTooltipPlacement.Below || below > maxY) -> above
            below <= maxY -> below
            anchorBounds.center.y > windowSize.height / 2 -> above
            else -> below
        }
        return IntOffset(x.coerceIn(0, maxX), y.coerceIn(0, maxY))
    }
}

/** A short hint on hover or long press. Keep the anchor's own accessible label. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RevoTooltip(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    placement: RevoTooltipPlacement = RevoTooltipPlacement.Above,
    content: @Composable () -> Unit,
) {
    val active = enabled && text.isNotBlank()
    val state = rememberBasicTooltipState()
    LaunchedEffect(active) { if (!active) state.dismiss() }
    BasicTooltipBox(
        positionProvider = remember(placement) { TooltipPosition(0, placement) },
        state = state,
        modifier = modifier,
        focusable = false,
        enableUserInput = active,
        tooltip = { TooltipSurface(text) },
        content = content,
    )
}

/**
 * Place beside a toolbar button in the same Box. The caller owns visibility and timeout.
 * A click on the label invokes [onClick] without moving keyboard focus away from the anchor.
 */
@Composable
fun RevoTooltipPopup(
    visible: Boolean,
    text: String,
    placement: RevoTooltipPlacement = RevoTooltipPlacement.Above,
    containerColor: Color = RevoTheme.colors.panel.copy(alpha = 0.95f),
    onClick: (() -> Unit)? = null,
) {
    val state = remember { MutableTransitionState(false) }
    state.targetState = visible && text.isNotBlank()
    if (!state.targetState && !state.currentState && state.isIdle) return
    val motion = RevoTheme.motion
    Popup(
        popupPositionProvider = remember(placement) { TooltipPosition(0, placement) },
        properties = PopupProperties(focusable = false, dismissOnBackPress = false, dismissOnClickOutside = false),
    ) {
        AnimatedVisibility(
            state,
            enter = motion.popupEnterTransition(TransformOrigin.Center),
            exit = motion.popupExitTransition(TransformOrigin.Center),
        ) {
            TooltipSurface(text, containerColor, onClick = onClick.takeIf { state.targetState })
        }
    }
}

@Composable
internal fun TooltipSurface(
    text: String,
    containerColor: Color = RevoTheme.colors.panel.copy(alpha = 0.95f),
    numeric: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val shape = RevoSmoothCornerShape(RevoTheme.corners.sm)
    val action = if (onClick == null) Modifier else Modifier.revoHover().clickable(role = Role.Button, onClick = onClick)
    // The shadow gutter also separates the visible label from the anchor.
    Text(
        text,
        Modifier.padding(8.dp).widthIn(max = 260.dp)
            .shadow(if (numeric) 8.dp else 4.dp, shape).clip(shape)
            .background(containerColor).glassBorder(shape)
            .then(action).controlPadding(horizontal = 10.dp, vertical = 5.dp),
        color = RevoTheme.colors.text,
        fontSize = if (numeric) 13.sp else 12.sp,
        fontWeight = if (numeric) FontWeight.Bold else FontWeight.Medium,
        lineHeight = if (numeric) 18.sp else 17.sp,
        maxLines = if (numeric) 1 else 3,
        overflow = TextOverflow.Ellipsis,
    )
}
