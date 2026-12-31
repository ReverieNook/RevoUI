// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from ReveriePaint ui/components/ReComponents.kt
package top.reverienook.revo.ui

import androidx.compose.foundation.background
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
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
    val shape = RevoSmoothCornerShape(if (compact) RevoTheme.corners.card else RevoTheme.corners.md)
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
            .controlPadding(horizontal = if (compact) 16.dp else 18.dp, vertical = if (compact) 9.dp else 12.dp),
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
    // The original spring (stiffness 520) has an undamped period of about 276 ms. A switch
    // needs a short settle at the stop and a little resistance while being dragged.
    val thumbProgress = revoFloat(
        visualTarget,
        if (dragProgress == null) motion.spatial(276, bounce = 0.32f) else motion.spatial(115),
        label = "switchThumb",
    )
    val position by rememberUpdatedState(thumbProgress)
    val held = if (isHolding && enabled) 1f else 0f
    val pressure by revoFloat(
        held, motion.spatial(276, bounce = 0.35f), label = "switchPressure",
    )
    val enlargement by revoFloat(held, motion.spatial(276, bounce = 0.32f), label = "switchTrack")
    val lift = if (enabled && motion != RevoMotion.Off) rememberSwitchLift(checked, motion) else null
    val effectiveOn = dragProgress?.let { it >= 0.5f } ?: checked
    val tint = if (effectiveOn) 1f else 0f
    val trackInk by revoFloat(tint, motion.effects(160), "switchTrackInk")
    val thumbInk by revoFloat(tint, motion.effects(125), "switchThumbInk")
    val switchShape = corners.smoothShape(14.dp)
    val touch by rememberUpdatedState(rememberTouchSpring(2.dp, enabled && onCheckedChange != null))

    Box(
        modifier =
            modifier
                .graphicsLayer {
                    alpha = if (enabled) 1f else 0.4f
                    scaleX = 1f + 0.04f * enlargement
                    scaleY = scaleX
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
                        val start = position.value.revoFraction()
                        var lastHalf = latestChecked
                        touch?.track(down.position, size)
                        isHolding = true
                        try {
                            while (true) {
                                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                                if (change.isConsumed) break
                                // Let toggleable own taps. A drag also samples the up event.
                                if (!change.pressed && dragProgress == null) break
                                if (change.pressed) touch?.track(change.position, size)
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
                                if (!change.pressed) {
                                    if (lastHalf != latestChecked) latestOnChecked?.invoke(lastHalf)
                                    break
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
                .drawWithCache {
                    val outline = switchShape.createOutline(size, layoutDirection, this)
                    val stroke = Stroke(2.dp.toPx())
                    onDrawBehind {
                        drawRect(lerp(colors.panelHi, colors.accent, trackInk))
                        if (trackInk < 1f) drawOutline(outline, colors.hairline, alpha = 1f - trackInk, style = stroke)
                    }
                }
                .revoHover(
                    enabled && onCheckedChange != null, color = if (effectiveOn) Color.White else Color.Unspecified,
                )
                .padding(3.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        val thumbShape = corners.smoothShape(11.dp)
        // Only the inner capsule changes width. This keeps circular ends, a fixed hit
        // target and a sub-pixel offset even when pressure changes during a drag.
        Box(
            Modifier.size(42.dp, 22.dp)
                .layout { child, constraints ->
                    val width = constraints.maxWidth
                    val height = constraints.maxHeight
                    val moving = sin(thumbProgress.value.revoFraction() * PI).toFloat() * 0.7f
                    val extra = 5.dp.toPx() * maxOf(pressure, moving)
                    val length = (height + extra.roundToInt()).coerceAtMost(width)
                    val thumb = child.measure(Constraints.fixed(length, height))
                    layout(width, height) {
                        thumb.placeRelativeWithLayer(0, 0) {
                            val dx = (width - length) * thumbProgress.value.revoFraction()
                            translationX = if (rtl) -dx else dx
                            val scale = 1f + 0.10f * (lift?.value ?: 0f).coerceIn(-1f, 1f)
                            scaleX = scale
                            scaleY = scale
                            shadowElevation = (2.dp.toPx() * (1f + pressure)).coerceAtLeast(0f)
                            spotShadowColor = Color.Black.copy(alpha = if (isDark) 0.32f else 0.16f)
                            shape = thumbShape
                            clip = true
                        }
                    }
                }
                .drawWithCache {
                    val outline = thumbShape.createOutline(size, layoutDirection, this)
                    val rim = Stroke(1.5.dp.toPx())
                    onDrawBehind {
                        drawRect(lerp(colors.subText, colors.onAccent, thumbInk))
                        // Retain the silhouette as the track and thumb cross in luminance.
                        val glint = 4f * thumbInk * (1f - thumbInk)
                        if (glint > 0f) drawOutline(outline, Color.White, alpha = 0.52f * glint, style = rim)
                    }
                },
        )
    }
}
