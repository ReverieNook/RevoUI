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
    val colors = RevoTheme.colors
    val shape = RevoTheme.current.cardShape
    val source = remember { MutableInteractionSource() }
    val background = when {
        containerColor != Color.Unspecified -> containerColor
        primary -> colors.accent
        else -> colors.panelHi.copy(alpha = if (enabled) 0.55f else 0.3f)
    }
    val foreground = when {
        contentColor != Color.Unspecified -> contentColor
        containerColor != Color.Unspecified -> foreground(background)
        primary -> colors.onAccent
        else -> colors.accent
    }
    Row(
        modifier.graphicsLayer { alpha = if (enabled) 1f else 0.4f }
            .pressScale(source, pressedScale = 0.94f)
            .liquidLean(source, maxOffset = 2.dp)
            .clip(shape)
            .liquidHighlight(source, color = if (primary) Color.White else Color.Unspecified, radius = 30.dp)
            .background(background)
            .then(if (!primary && enabled) Modifier.glassBorder(shape) else Modifier)
            .clickable(source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides foreground) {
            ProvideTextStyle(TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium), content)
        }
    }
}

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

    Box(
        modifier =
            modifier
                .graphicsLayer {
                    alpha = if (enabled) 1f else 0.4f
                    scaleX = trackScale
                    scaleY = trackScale
                }
                .size(48.dp, 28.dp)
                .clip(switchShape)
                .background(trackColor)
                .then(
                    if (!effectiveOn) {
                        Modifier.border(1.dp, colors.hairline, switchShape)
                    } else {
                        Modifier
                    },
                )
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
                            dragProgress = null
                            isHolding = false
                        }
                    }
                }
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
