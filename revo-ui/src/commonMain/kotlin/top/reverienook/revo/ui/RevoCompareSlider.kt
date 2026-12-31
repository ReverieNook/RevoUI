// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.progressSemantics
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/** Reveal [before] from the start edge. Both slots keep their full size as the divider moves. */
@Composable
fun RevoCompareSlider(
    fraction: Float,
    onFractionChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    before: @Composable BoxScope.() -> Unit,
    after: @Composable BoxScope.() -> Unit,
) {
    val value = if (fraction.isFinite()) fraction.coerceIn(0f, 1f) else 0.5f
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val change by rememberUpdatedState(onFractionChange)
    val current by rememberUpdatedState(value)
    fun update(target: Float): Boolean {
        if (!enabled || !target.isFinite()) return false
        val next = target.coerceIn(0f, 1f)
        if (next == current) return false
        change(next)
        return true
    }
    fun move(x: Float, width: Int) {
        if (width > 0) update(if (rtl) 1f - x / width else x / width)
    }
    val colors = RevoTheme.colors
    var dragging by remember(enabled, rtl) { mutableStateOf(false) }
    val split by rememberRevoPosition(if (rtl) 1f - value else value, dragging, label = "compareSplit")
    var hovering by remember(enabled) { mutableStateOf(false) }
    val emphasis by revoFloat(
        if (dragging) 1f else if (hovering) 0.55f else 0f,
        RevoTheme.motion.spatial(225, bounce = 0.16f), label = "compareGrip",
    )
    Box(
        modifier.fillMaxWidth().height(164.dp).clip(RevoSmoothCornerShape(RevoTheme.corners.sm))
            .progressSemantics(value)
            .semantics { if (enabled) setProgress { update(it) } else disabled() }
            .onKeyEvent {
                if (!enabled || it.type != KeyEventType.KeyDown) return@onKeyEvent false
                val step = if (rtl) -0.05f else 0.05f
                when (it.key) {
                    Key.DirectionLeft -> update(value - step)
                    Key.DirectionRight -> update(value + step)
                    Key.MoveHome -> update(0f)
                    Key.MoveEnd -> update(1f)
                    else -> false
                }
            }
            .focusable(enabled)
            .observeMouseHover(enabled) { point, size ->
                hovering = point != null && kotlin.math.abs(point.x - split * size.width) < size.height * 0.12f
            }
            .pointerInput(enabled, rtl) {
                if (enabled) detectTapGestures { move(it.x, size.width) }
            }
            .pointerInput(enabled, rtl) {
                if (!enabled) return@pointerInput
                try {
                    detectHorizontalDragGestures(
                        onDragStart = {
                            dragging = true
                            move(it.x, size.width)
                        },
                        onDragCancel = { dragging = false },
                        onDragEnd = { dragging = false },
                        onHorizontalDrag = { pointer, _ -> move(pointer.position.x, size.width) },
                    )
                } finally {
                    dragging = false
                }
            },
    ) {
        fun Modifier.reveal(left: Boolean) = drawWithContent {
            val x = size.width * split
            clipRect(left = if (left) 0f else x, right = if (left) x else size.width) {
                this@drawWithContent.drawContent()
            }
        }
        Box(Modifier.matchParentSize().reveal(!rtl), content = before)
        Box(Modifier.matchParentSize().reveal(rtl), content = after)
        Canvas(Modifier.matchParentSize()) {
            val x = size.width * split
            if (size.minDimension <= 0f) return@Canvas
            val radius = minOf((12 + 2 * emphasis).dp.toPx(), size.minDimension / 2)
            val grip = Offset(x.coerceIn(radius, size.width - radius), center.y)
            drawLine(Color.Black.copy(alpha = 0.2f), Offset(x, 0f), Offset(x, size.height), 3.dp.toPx())
            drawLine(Color.White, Offset(x, 0f), Offset(x, size.height), 1.5.dp.toPx())
            drawCircle(Color.Black.copy(alpha = 0.14f), radius + 1.dp.toPx(), grip + Offset(0f, 0.75.dp.toPx()))
            drawCircle(colors.panel, radius, grip)
            drawCircle(colors.hairline, radius, grip, style = Stroke(0.5.dp.toPx()))
            val unit = radius / 4
            for (sign in -1..1 step 2) {
                val tip = grip + Offset(sign * unit * 2, 0f)
                for (dy in -1..1 step 2) {
                    drawLine(
                        lerp(colors.icon, colors.accent, emphasis.revoFraction()), tip,
                        grip + Offset(sign * unit, dy * unit), 1.4.dp.toPx(), StrokeCap.Round,
                    )
                }
            }
        }
    }
}
