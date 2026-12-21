// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal fun stepValue(value: Int, range: IntRange, step: Int, increase: Boolean): Int {
    if (range.isEmpty() || step <= 0) return value
    val current = value.coerceIn(range).toLong()
    val next = if (increase) current + step else current - step
    return next.coerceIn(range.first.toLong(), range.last.toLong()).toInt()
}

/** A bounded integer control. An empty range or non-positive step disables both actions. */
@Composable
fun RevoStepper(
    value: Int,
    onValueChange: (Int) -> Unit,
    decreaseLabel: String,
    increaseLabel: String,
    modifier: Modifier = Modifier,
    valueRange: IntRange = 0..100,
    step: Int = 1,
    enabled: Boolean = true,
) {
    val current = if (valueRange.isEmpty()) value else value.coerceIn(valueRange)
    val colors = RevoTheme.colors
    Row(
        modifier.background(colors.panelHi, CircleShape).glassBorder(CircleShape, intensity = 0.65f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        @Composable
        fun Action(increase: Boolean) {
            val next = stepValue(current, valueRange, step, increase)
            StepperAction(
                increase, if (increase) increaseLabel else decreaseLabel,
                enabled = enabled && next != current,
                onClick = { onValueChange(next) },
            )
        }

        Action(false)
        Box(Modifier.widthIn(min = 36.dp), contentAlignment = Alignment.Center) {
            RevoAnimatedNumber(
                current, modifier = Modifier.revoBounce(current, 0.11f, enabled),
                color = if (enabled) colors.text else colors.subText,
                style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
            )
        }
        Action(true)
    }
}

/** The hit target stays fixed while the round face lifts and follows the press. */
@Composable
private fun StepperAction(increase: Boolean, label: String, enabled: Boolean, onClick: () -> Unit) {
    val colors = RevoTheme.colors
    val motion = RevoTheme.motion
    val source = remember { MutableInteractionSource() }
    var hovered by remember(enabled) { mutableStateOf(false) }
    val scale = animateFloatAsState(if (hovered) 1.10f else 1f, motion.springSnap, label = "stepperLift")
    val face = animateColorAsState(
        when {
            !enabled -> colors.panel.copy(alpha = 0.3f)
            !hovered -> colors.panel.copy(alpha = 0.95f)
            RevoTheme.current.dark -> lerp(colors.panel, colors.accent, 0.16f)
            else -> Color.White
        },
        motion.colorSpec(), label = "stepperFace",
    )
    val alpha = animateFloatAsState(if (enabled) 1f else 0.32f, motion.exitTween(), label = "stepperAlpha")
    Box(
        Modifier.size(44.dp).semantics { contentDescription = label }
            .observeMouseHover(enabled) { point, _ -> hovered = point != null }
            .clickable(source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .pressScale(source, 0.90f).followTouch(2.dp, enabled),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            Modifier.size(32.dp).graphicsLayer {
                this.alpha = alpha.value
                scaleX = scale.value
                scaleY = scale.value
            }.clip(CircleShape).drawBehind { drawRect(face.value) }
                .liquidHighlight(source, radius = 18.dp, drawBehindContent = true),
        ) {
            val dx = Offset(6.dp.toPx(), 0f)
            val dy = Offset(0f, 6.dp.toPx())
            drawLine(colors.accent, center - dx, center + dx, 1.8.dp.toPx(), StrokeCap.Round)
            if (increase) drawLine(colors.accent, center - dy, center + dy, 1.8.dp.toPx(), StrokeCap.Round)
        }
    }
}
