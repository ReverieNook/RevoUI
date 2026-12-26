// SPDX-License-Identifier: GPL-3.0-or-later
// Radio ring adapted from ReveriePaint ui/home/SettingsWidgets.kt
package top.reverienook.revo.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp

/** Pass a null callback when the enclosing row owns input and accessibility semantics. */
@Composable
fun RevoCheckbox(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    RevoTriStateCheckbox(
        ToggleableState(checked),
        onCheckedChange?.let { change -> { change(!checked) } },
        modifier,
        enabled,
    )
}

/** Displays on, off or indeterminate. The caller chooses the next state in [onClick]. */
@Composable
fun RevoTriStateCheckbox(
    state: ToggleableState,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = RevoTheme.colors
    val motion = RevoTheme.motion
    val shape = RevoTheme.corners.smoothShape(7.dp)
    val neutral = lerp(colors.panelHi, colors.text, colors.hairline.alpha)
    val fill by animateColorAsState(
        if (state == ToggleableState.Off) neutral else colors.accent,
        motion.colorSpec(), label = "checkFill",
    )
    val check by animateFloatAsState(
        if (state == ToggleableState.On) 1f else 0f, motion.enterSpring(), label = "checkStroke",
    )
    val dash by animateFloatAsState(
        if (state == ToggleableState.Indeterminate) 1f else 0f, motion.enterSpring(), label = "checkDash",
    )
    val mark = remember { Path() }
    val input = if (onClick == null) Modifier else {
        val source = remember { MutableInteractionSource() }
        Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).pressScale(source)
            .revoHover(enabled, shape = CircleShape).triStateToggleable(
                state, source, indication = null, enabled = enabled, role = Role.Checkbox, onClick = onClick,
            )
    }
    Box(modifier.then(input).alpha(if (enabled) 1f else 0.4f), contentAlignment = Alignment.Center) {
        Canvas(
            Modifier.size(22.dp).revoBounce(state, 0.14f, enabled).clip(shape).background(fill)
                .liquidSheen(state),
        ) {
            val progress = (check + dash).coerceIn(0f, 1f)
            if (progress <= 0f || size.minDimension <= 0f) return@Canvas

            // Draw both arms in sequence and morph the same path into the mixed-state dash.
            val mix = (dash / progress).coerceIn(0f, 1f)
            val start = lerp(Offset(0.24f, 0.51f), Offset(0.27f, 0.50f), mix) * size.width
            val joint = lerp(Offset(0.43f, 0.70f), Offset(0.50f, 0.50f), mix) * size.width
            val end = lerp(Offset(0.77f, 0.33f), Offset(0.73f, 0.50f), mix) * size.width
            val split = 0.35f
            val elbow = lerp(start, joint, (progress / split).coerceAtMost(1f))
            mark.reset()
            mark.moveTo(start.x, start.y)
            mark.lineTo(elbow.x, elbow.y)
            if (progress > split) {
                val tip = lerp(joint, end, (progress - split) / (1f - split))
                mark.lineTo(tip.x, tip.y)
            }
            drawPath(
                mark, colors.onAccent, alpha = (progress * 3f).coerceAtMost(1f),
                style = Stroke(size.minDimension * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}

/** Controlled radio indicator. Pass null for [onClick] when the surrounding row handles selection. */
@Composable
fun RevoRadioButton(
    selected: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = RevoTheme.colors
    val motion = RevoTheme.motion
    val ring by animateColorAsState(
        when {
            !enabled -> colors.subText.copy(alpha = 0.30f)
            selected -> colors.accent
            else -> colors.subText.copy(alpha = 0.60f)
        },
        motion.colorSpec(), label = "radioRing",
    )
    val width by animateDpAsState(if (selected) 5.dp else 1.5.dp, motion.enterSpring(), label = "radioWidth")
    val fill by animateColorAsState(
        if (selected) colors.onAccent else Color.Transparent, motion.colorSpec(), label = "radioFill",
    )
    val input = if (onClick == null) Modifier else {
        val source = remember { MutableInteractionSource() }
        Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).pressScale(source)
            .revoHover(enabled, shape = CircleShape).selectable(
                selected, source, indication = null, enabled = enabled, role = Role.RadioButton, onClick = onClick,
            )
    }
    Box(modifier.then(input), contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(18.dp).revoBounce(selected, 0.14f, enabled)
                .border(width, ring, CircleShape).background(fill, CircleShape),
        )
    }
}
