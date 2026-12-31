// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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
        val hidden = if (slots < count) count - slots + 1 else 0
        Row(horizontalArrangement = Arrangement.spacedBy(-diameter * 0.25f)) {
            repeat(slots) { index ->
                val last = index == slots - 1
                Box(
                    Modifier.size(diameter).then(if (last) Modifier else Modifier.cutNextAvatar()),
                    propagateMinConstraints = true,
                ) {
                    if (last && hidden > 0) {
                        if (overflow != null) overflow(hidden)
                        else RevoAvatar("+$hidden", size = diameter, tint = RevoTheme.colors.icon)
                    } else {
                        val inset = if (last) 0.dp else diameter * 0.23f
                        CompositionLocalProvider(LocalAvatarOverlap provides inset) { avatar(index) }
                    }
                }
            }
        }
    }
}

// Leave real space between portraits, including on translucent surfaces.
private fun Modifier.cutNextAvatar() = drawWithCache {
    val step = size.width * if (layoutDirection == LayoutDirection.Ltr) 0.75f else -0.75f
    val hole = Path().apply { addOval(Rect(size.center + Offset(step, 0f), size.width / 2 + 2.dp.toPx())) }
    onDrawWithContent { clipPath(hole, ClipOp.Difference) { this@onDrawWithContent.drawContent() } }
}
