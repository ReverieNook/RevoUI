// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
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
            RevoIconButton(
                description = if (increase) increaseLabel else decreaseLabel,
                onClick = { onValueChange(next) },
                enabled = enabled && next != current,
                tint = colors.accent, iconSize = 18.dp,
            ) { tint, size ->
                val face = colors.panel.copy(alpha = if (enabled && next != current) 0.95f else 0.3f)
                Canvas(Modifier.size(32.dp).background(face, CircleShape).padding((32.dp - size) / 2)) {
                    val dx = Offset(this.size.width / 3f, 0f)
                    val dy = Offset(0f, this.size.height / 3f)
                    drawLine(tint, center - dx, center + dx, 1.8.dp.toPx(), StrokeCap.Round)
                    if (increase) drawLine(tint, center - dy, center + dy, 1.8.dp.toPx(), StrokeCap.Round)
                }
            }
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
