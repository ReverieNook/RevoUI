// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.center
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.ceil
import kotlin.math.roundToInt

// Only the initials need to move. Photos continue to fill the complete circle behind the cutout.
private val LocalAvatarOverlap = compositionLocalOf { 0.dp }

/** A circular image slot with an initials fallback. Supply [description] for a full accessible name. */
@Composable
fun RevoAvatar(
    initials: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    size: Dp = 44.dp,
    tint: Color = RevoTheme.colors.accent,
    image: (@Composable BoxScope.() -> Unit)? = null,
) {
    if (!size.value.isFinite() || size <= 0.dp) return
    val colors = RevoTheme.colors
    val fill = lerp(colors.panelHi, tint, 0.24f)
    Box(
        modifier.size(size).clip(CircleShape).background(fill).glassBorder(CircleShape)
            .clearAndSetSemantics { contentDescription = description ?: initials },
        contentAlignment = Alignment.Center,
    ) {
        if (image != null) {
            image()
        } else {
            RevoSwap(initials, distance = 5.dp, contentAlignment = Alignment.Center) { label ->
                BasicText(
                    label, Modifier.padding(end = LocalAvatarOverlap.current).fillMaxWidth(0.8f), maxLines = 1,
                    style = TextStyle(
                        color = colors.tintedText(fill, tint), fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center, fontFeatureSettings = "tnum",
                    ),
                    autoSize = TextAutoSize.StepBased(6.sp, maxOf(6f, size.value * 0.40f).sp),
                )
            }
        }
    }
}

internal fun avatarSlots(count: Int, limit: Int, width: Dp, diameter: Dp): Int {
    if (count <= 0 || limit <= 0 || width <= 0.dp || diameter <= 0.dp) return 0
    val extra = ((width - diameter).coerceAtLeast(0.dp) / (diameter * 0.75f)).toInt()
    return minOf(count, limit, 1 + extra.coerceAtMost(limit - 1))
}

/** [maxVisible] includes the overflow counter. The slot always receives its original zero-based index. */
@Composable
fun RevoAvatarGroup(
    count: Int,
    modifier: Modifier = Modifier,
    maxVisible: Int = 5,
    size: Dp = 44.dp,
    overflow: (@Composable (hiddenCount: Int) -> Unit)? = null,
    avatar: @Composable (index: Int) -> Unit,
) {
    if (count <= 0 || maxVisible <= 0 || !size.value.isFinite() || size <= 0.dp) return
    BoxWithConstraints(modifier) {
        val diameter = minOf(size, maxWidth, maxHeight)
        val slots = avatarSlots(count, maxVisible, maxWidth, diameter)
        if (slots == 0) return@BoxWithConstraints
        val hidden = if (slots < count) count - slots + 1 else 0
        val position = rememberRevoPosition((slots - 1).toFloat(), tracking = false, durationMillis = 300)
        val capacity = avatarSlots(count, count, maxWidth, diameter)
        val edge = remember(position, capacity) {
            derivedStateOf { position.value.coerceIn(0f, (capacity - 1).toFloat()) }
        }
        // Only compose a new portrait when the counter has actually exposed part of it.
        // Never retain a stale index after the caller shrinks the backing collection.
        val exposed by remember(edge) { derivedStateOf { ceil(edge.value).toInt() } }
        val complete by remember(edge, count) { derivedStateOf { edge.value >= count - 1 } }
        Layout(content = {
            repeat(exposed) { index ->
                Box(Modifier.cutNextAvatar(index, edge), propagateMinConstraints = true) {
                    CompositionLocalProvider(LocalAvatarOverlap provides diameter * 0.23f) { avatar(index) }
                }
            }
            // The end slot carries the counter and the last portrait. Share their position
            // during the last step so neither pops out when all members become visible.
            Box(propagateMinConstraints = true) {
                if (overflow != null) {
                    if (hidden > 0) overflow(hidden) else avatar(count - 1)
                } else {
                    if (exposed == count - 1) avatar(count - 1)
                    if (!complete) {
                        val fade = if (exposed < count - 1) Modifier else Modifier.graphicsLayer {
                            alpha = (count - 1 - edge.value).revoFraction()
                        }
                        RevoAvatar("+${count - exposed}", fade, size = diameter, tint = RevoTheme.colors.icon)
                    }
                }
            }
        }) { children, constraints ->
            val side = diameter.roundToPx()
            val fixed = Constraints.fixed(side, side)
            val faces = children.map { it.measure(fixed) }
            val step = side * 0.75f
            val end = edge.value
            val x = (step * end).roundToInt()
            layout(constraints.constrainWidth(side + x), constraints.constrainHeight(side)) {
                for (i in 0 until faces.lastIndex) faces[i].placeRelative((step * i).roundToInt(), 0)
                faces.last().placeRelative(x, 0)
            }
        }
    }
}

// Leave real space between portraits, including on translucent surfaces.
private fun Modifier.cutNextAvatar(index: Int, edge: State<Float>) = drawWithCache {
    val hole = Path()
    val direction = if (layoutDirection == LayoutDirection.Ltr) 1f else -1f
    val step = size.width * 0.75f
    val at = (index * step).roundToInt()
    var previous = -1f
    onDrawWithContent {
        val part = (edge.value - index).revoFraction()
        if (part != previous) {
            previous = part
            val x = ((index + part) * step).roundToInt() - at
            hole.reset()
            hole.addOval(Rect(size.center + Offset(x.toFloat() * direction, 0f), size.width / 2 + 2.dp.toPx()))
        }
        clipPath(hole, ClipOp.Difference) { this@onDrawWithContent.drawContent() }
    }
}
