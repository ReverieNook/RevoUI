// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from ReveriePaint ui/components/ReComponents.kt
package top.reverienook.revo.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties

internal class SliderTooltipPosition(
    private val vertical: Boolean,
    private val fraction: Float = 0.5f,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val maxX = (windowSize.width - popupContentSize.width).coerceAtLeast(0)
        val maxY = (windowSize.height - popupContentSize.height).coerceAtLeast(0)
        val left = anchorBounds.left - popupContentSize.width
        val right = anchorBounds.right
        val above = anchorBounds.top - popupContentSize.height
        val position = fraction.unitFraction()
        val leftToRight = if (layoutDirection == LayoutDirection.Rtl) 1f - position else position
        val x = when {
            !vertical -> anchorBounds.left + (anchorBounds.width * leftToRight).toInt() - popupContentSize.width / 2
            layoutDirection == LayoutDirection.Rtl && left >= 0 -> left
            right <= maxX -> right
            else -> left
        }
        val y = when {
            vertical -> anchorBounds.bottom - (anchorBounds.height * position).toInt() - popupContentSize.height / 2
            above >= 0 -> above
            else -> anchorBounds.bottom
        }
        return IntOffset(x.coerceIn(0, maxX), y.coerceIn(0, maxY))
    }
}

@Composable
internal fun SliderDragTooltip(visible: Boolean, vertical: Boolean, valueText: String, fraction: Float) {
    val state = remember { MutableTransitionState(false) }
    state.targetState = visible
    if (!state.targetState && !state.currentState && state.isIdle) return
    val motion = RevoTheme.motion
    val shape = RoundedCornerShape(RevoTheme.corners.sm)
    val colors = RevoTheme.colors
    Popup(
        popupPositionProvider = remember(vertical, fraction) { SliderTooltipPosition(vertical, fraction) },
        properties = PopupProperties(focusable = false, dismissOnBackPress = false, dismissOnClickOutside = false),
    ) {
        AnimatedVisibility(state, enter = motion.popupEnterTransition(), exit = motion.popupExitTransition()) {
            Text(
                valueText,
                Modifier.padding(8.dp).shadow(8.dp, shape).clip(shape)
                    .background(colors.panel.copy(alpha = 0.94f))
                    .glassBorder(shape)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1,
            )
        }
    }
}

/**
 * Place alongside the trigger in the same Box. The host supplies localized labels, the step size
 * (via onStep) and optional preset actions. The fraction is normalized to the range 0..1.
 */
@Composable
fun RevoSliderFineTunePopup(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    title: String,
    valueText: String,
    fraction: Float,
    onFractionChange: (Float) -> Unit,
    onStep: (increase: Boolean) -> Unit,
    decreaseLabel: String,
    increaseLabel: String,
    presets: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val colors = RevoTheme.colors
    val tick = rememberTick()
    val value = fraction.unitFraction()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    @Composable
    fun StepButton(increase: Boolean) {
        val shape = RoundedCornerShape(RevoTheme.corners.sm)
        RevoIconButton(
            description = if (increase) increaseLabel else decreaseLabel,
            onClick = {
                tick()
                onStep(increase)
            },
            enabled = expanded && if (increase) value < 1f else value > 0f,
            size = 36.dp, iconSize = 16.dp, modifier = Modifier.background(colors.panelHi, shape),
        ) { tint, size ->
            RevoChevronIcon(false, Modifier.rotate(if (increase != rtl) -90f else 90f), tint, size)
        }
    }

    RevoDropdownMenu(
        expanded, onDismissRequest, minWidth = 224.dp, maxWidth = 224.dp,
        shape = RevoTheme.current.cardShape, glass = true,
    ) {
        Column(
            Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    title, Modifier.weight(1f), color = colors.text, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text(
                    valueText,
                    Modifier.background(colors.panelHi, RevoTheme.corners.shape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StepButton(false)
                RevoSlider(value, onFractionChange, Modifier.weight(1f), enabled = expanded)
                StepButton(true)
            }
            if (presets != null) {
                HorizontalDivider(thickness = 0.5.dp, color = colors.hairline)
                presets()
            }
        }
    }
}
