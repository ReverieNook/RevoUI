// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * A decorative check that draws from the short arm to the tip and retraces on dismissal.
 * The icon keeps its size when unchecked. Let the parent own input and selection semantics.
 */
@Composable
fun RevoCheckIcon(
    checked: Boolean,
    modifier: Modifier = Modifier,
    tint: Color = RevoTheme.colors.accent,
    size: Dp = 16.dp,
) {
    CheckStroke(rememberCheckProgress(checked), tint, modifier.size(size))
}

@Composable
internal fun rememberCheckProgress(checked: Boolean): State<Float> = revoFloat(
    if (checked) 1f else 0f,
    RevoTheme.motion.spatial(if (checked) 270 else 195, visibilityThreshold = 0.001f),
    label = "checkProgress",
)

@Composable
internal fun CheckStroke(progress: State<Float>, tint: Color, modifier: Modifier) {
    Spacer(
        modifier.drawWithCache {
            val unit = size.minDimension / 24f
            val origin = Offset(size.width, size.height) * 0.5f - Offset(12f, 12f) * unit
            val start = origin + Offset(5f, 12f) * unit
            val joint = origin + Offset(10f, 17f) * unit
            val end = origin + Offset(20f, 7f) * unit
            val path = Path()
            val stroke = Stroke(1.7f * unit, cap = StrokeCap.Round, join = StrokeJoin.Round)
            onDrawBehind { drawCheckStroke(path, start, joint, end, progress.value, tint, stroke) }
        },
    )
}

/** Divide travel by arm length, including while a mixed checkbox is straightening into a dash. */
internal fun DrawScope.drawCheckStroke(
    path: Path,
    start: Offset,
    joint: Offset,
    end: Offset,
    progress: Float,
    ink: Color,
    stroke: Stroke,
) {
    if (progress <= 0f || size.isEmpty()) return
    val first = (joint - start).getDistance()
    val second = (end - joint).getDistance()
    if (first <= 0f || second <= 0f) return
    val length = (first + second) * progress.coerceAtMost(1f)
    val tip = if (length <= first) lerp(start, joint, length / first)
    else lerp(joint, end, (length - first) / second)
    path.rewind()
    path.moveTo(start.x, start.y)
    if (length > first) path.lineTo(joint.x, joint.y)
    path.lineTo(tip.x, tip.y)
    drawPath(path, ink, alpha = (progress * 4f).coerceAtMost(1f), style = stroke)
}
