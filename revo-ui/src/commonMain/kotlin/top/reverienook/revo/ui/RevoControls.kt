// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from ReveriePaint ui/components/ReComponents.kt
package top.reverienook.revo.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

/** Main action. Grows slightly on press, while the secondary action compresses. */
@Composable
fun RevoButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = true,
    enabled: Boolean = true,
    containerColor: Color = Color.Unspecified,
    contentColor: Color = Color.Unspecified,
    content: @Composable () -> Unit,
) {
    ButtonContent(onClick, modifier, primary, enabled, containerColor, contentColor, compact = false, content)
}

/** ReveriePaint's compact glass action, for menus, dialogs and inline tools. */
@Composable
fun RevoTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    enabled: Boolean = true,
    containerColor: Color = Color.Unspecified,
    contentColor: Color = Color.Unspecified,
    content: @Composable () -> Unit,
) {
    ButtonContent(onClick, modifier, primary, enabled, containerColor, contentColor, compact = true, content)
}

@Composable
private fun ButtonContent(
    onClick: () -> Unit,
    modifier: Modifier,
    primary: Boolean,
    enabled: Boolean,
    containerColor: Color,
    contentColor: Color,
    compact: Boolean,
    content: @Composable () -> Unit,
) {
    val colors = RevoTheme.colors
    val shape = if (compact) RevoTheme.current.cardShape else RoundedCornerShape(RevoTheme.corners.md)
    val source = remember { MutableInteractionSource() }
    val background = when {
        containerColor != Color.Unspecified -> containerColor
        primary -> colors.accent
        compact && enabled -> RevoTheme.compactSurface
        compact -> colors.panelHi.copy(alpha = 0.3f)
        else -> colors.panelHi
    }
    val foreground = when {
        contentColor != Color.Unspecified -> contentColor
        containerColor != Color.Unspecified -> foreground(background)
        primary -> colors.onAccent
        compact -> colors.accent
        else -> colors.text
    }
    val feedback = when {
        !enabled -> Modifier
        compact -> Modifier.pressScale(source, 0.94f)
        primary -> Modifier.pressGrow(source, 0.03f)
        else -> Modifier.pressScale(source, 0.97f)
    }
    val highlight = if (primary || containerColor != Color.Unspecified) Color.White else Color.Unspecified
    val showRim = !primary && containerColor == Color.Unspecified && (!compact || enabled)
    Row(
        modifier.clickable(source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .followTouch(if (compact) 4.dp else 5.dp, enabled)
            .then(feedback)
            .graphicsLayer { alpha = if (enabled) 1f else if (compact) 0.4f else 0.45f }
            .clip(shape)
            .liquidHighlight(source, highlight, radius = if (compact) 30.dp else 40.dp)
            .background(background)
            .revoHover(enabled, color = highlight)
            .then(if (showRim) Modifier.glassBorder(shape) else Modifier)
            .padding(horizontal = if (compact) 16.dp else 18.dp, vertical = if (compact) 9.dp else 12.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides foreground) {
            val style = TextStyle(fontSize = if (compact) 14.sp else 15.sp, fontWeight = FontWeight.Medium)
            ProvideTextStyle(style, content)
        }
    }
}

/** Controlled switch. Pass null for [onCheckedChange] when a parent handles all interaction. */
@Composable
fun RevoSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = RevoTheme.colors
    val corners = RevoTheme.corners
    val motion = RevoTheme.motion
    val tick by rememberUpdatedState(rememberTick())
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val focused = LocalWindowInfo.current.isWindowFocused
    val isDark = colors.bg.luminance() < 0.5f

    val latestChecked by rememberUpdatedState(checked)
    val latestOnChecked by rememberUpdatedState(onCheckedChange)

    var isHolding by remember { mutableStateOf(false) }
    var dragProgress by remember { mutableStateOf<Float?>(null) }

    val visualTarget = dragProgress ?: if (checked) 1f else 0f
    val thumbProgress by animateFloatAsState(
        targetValue = visualTarget,
        animationSpec = if (dragProgress != null) {
            motion.springSpec(dampingRatio = 1f, stiffness = 2400f)
        } else {
            motion.springSpec(dampingRatio = 0.68f, stiffness = 520f)
        },
        label = "switchThumb",
    )
    val holdStretch by animateFloatAsState(
        targetValue = if (isHolding && enabled) 1f else 0f,
        animationSpec = motion.springSpec(dampingRatio = 0.65f, stiffness = 520f),
        label = "switchHoldStretch",
    )
    val trackScale by animateFloatAsState(
        targetValue = if (isHolding && enabled) 1.04f else 1f,
        animationSpec = motion.springSpec(dampingRatio = 0.68f, stiffness = 520f),
        label = "switchTrackScale",
    )

    val effectiveOn = (dragProgress?.let { it >= 0.5f } ?: checked)
    val trackColor by animateColorAsState(
        if (effectiveOn) colors.accent else colors.panelHi,
        motion.colorSpec(),
        label = "switchTrackColor",
    )
    val thumbColor by animateColorAsState(
        if (effectiveOn) colors.onAccent else colors.subText,
        motion.colorSpec(),
        label = "switchThumbColor",
    )
    val switchShape = corners.shape(14.dp)
    val touch by rememberUpdatedState(rememberTouchSpring(2.dp, enabled && onCheckedChange != null))

    Box(
        modifier =
            modifier
                .graphicsLayer {
                    alpha = if (enabled) 1f else 0.4f
                    scaleX = trackScale
                    scaleY = trackScale
                }
                .size(48.dp, 28.dp)
                .then(
                    if (onCheckedChange == null) Modifier else Modifier.toggleable(
                        value = checked,
                        enabled = enabled,
                        role = Role.Switch,
                        onValueChange = { tick(); onCheckedChange(it) },
                    ),
                )
                .pointerInput(enabled, rtl, focused, onCheckedChange != null) {
                    if (!enabled || !focused || latestOnChecked == null) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val slop = viewConfiguration.touchSlop
                        val travel = 20.dp.toPx() * if (rtl) -1 else 1
                        val start = if (latestChecked) 1f else 0f
                        var lastHalf = latestChecked
                        touch?.track(down.position, size)
                        isHolding = true
                        try {
                            while (true) {
                                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                                if (change.isConsumed) break
                                if (!change.pressed) {
                                    // Let toggleable handle ordinary taps and keyboard activation.
                                    if (dragProgress != null) {
                                        change.consume()
                                        if (lastHalf != latestChecked) latestOnChecked?.invoke(lastHalf)
                                    }
                                    break
                                }
                                touch?.track(change.position, size)
                                val delta = change.position - down.position
                                if (dragProgress == null) {
                                    if (abs(delta.y) > slop && abs(delta.y) > abs(delta.x)) break
                                    if (abs(delta.x) <= slop * 0.6f || abs(delta.x) < abs(delta.y)) continue
                                }
                                change.consume()
                                val progress = (start + delta.x / travel).coerceIn(0f, 1f)
                                dragProgress = progress
                                if (lastHalf != (progress >= 0.5f)) {
                                    lastHalf = !lastHalf
                                    tick()
                                }
                            }
                        } finally {
                            touch?.release()
                            dragProgress = null
                            isHolding = false
                        }
                    }
                }
                .followLayer(touch)
                .clip(switchShape)
                .background(trackColor)
                .revoHover(
                    enabled && onCheckedChange != null, color = if (effectiveOn) Color.White else Color.Unspecified,
                )
                .then(if (effectiveOn) Modifier else Modifier.border(1.dp, colors.hairline, switchShape))
                .padding(3.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        val density = LocalDensity.current
        val baseSizePx = with(density) { 22.dp.toPx() }
        val travelSpanPx = with(density) { 20.dp.toPx() }
        val flightStretch = sin(thumbProgress.coerceIn(0f, 1f) * PI).toFloat()
        val extraWidthPx = with(density) { 5.dp.toPx() } * maxOf(holdStretch, flightStretch * 0.7f)
        val thumbW = with(density) { (baseSizePx + extraWidthPx).toDp() }
        val offsetPx = thumbProgress.coerceIn(0f, 1f) * (travelSpanPx - extraWidthPx)

        val thumbShape = corners.shape(11.dp)

        Box(
            Modifier
                .offset { IntOffset(offsetPx.roundToInt(), 0) }
                .size(width = thumbW, height = 22.dp)
                .revoBounce(checked, 0.10f, enabled)
                .shadow(
                    elevation = if (isHolding) 4.dp else 2.dp,
                    shape = thumbShape,
                    spotColor = Color.Black.copy(alpha = if (isDark) 0.32f else 0.16f),
                )
                .clip(thumbShape)
                .background(thumbColor),
        )
    }
}
