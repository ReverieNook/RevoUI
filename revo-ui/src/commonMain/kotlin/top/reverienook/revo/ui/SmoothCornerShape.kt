// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/** A continuous corner with a resolved radius, for example `RevoTheme.corners.card`. */
@Stable
fun RevoSmoothCornerShape(radius: Dp): Shape = SmoothCornerShape(radius, radius, radius, radius)

/** Unspecified corners stay square. Start and end follow the layout direction. */
@Stable
fun RevoSmoothCornerShape(
    topStart: Dp = 0.dp,
    topEnd: Dp = 0.dp,
    bottomEnd: Dp = 0.dp,
    bottomStart: Dp = 0.dp,
): Shape = SmoothCornerShape(topStart, topEnd, bottomEnd, bottomStart)

@Immutable
private data class SmoothCornerShape(
    val topStart: Dp,
    val topEnd: Dp,
    val bottomEnd: Dp,
    val bottomStart: Dp,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val w = size.width
        val h = size.height
        if (!w.isFinite() || !h.isFinite() || w <= 0f || h <= 0f) return Outline.Rectangle(Rect.Zero)
        val bounds = Rect(0f, 0f, w, h)
        val limit = size.minDimension / 2f
        fun radius(dp: Dp) = with(density) {
            dp.toPx().takeIf { it.isFinite() }?.coerceIn(0f, limit) ?: 0f
        }
        val ltr = layoutDirection == LayoutDirection.Ltr
        val tl = radius(if (ltr) topStart else topEnd)
        val tr = radius(if (ltr) topEnd else topStart)
        val br = radius(if (ltr) bottomEnd else bottomStart)
        val bl = radius(if (ltr) bottomStart else bottomEnd)
        if (tl == tr && tl == br && tl == bl) {
            if (tl == 0f) return Outline.Rectangle(bounds)
            // A full pill has no straight edge left on the short axis.
            if (tl == limit) return Outline.Rounded(RoundRect(bounds, CornerRadius(limit)))
        }

        return Outline.Generic(Path().apply { addSmoothRect(0f, 0f, w, h, tl, tr, br, bl) })
    }
}

/** The caller clamps radii to half the shorter side. Animated controls can reuse their path. */
internal fun Path.addSmoothRect(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    tl: Float,
    tr: Float = tl,
    br: Float = tl,
    bl: Float = tl,
) {
    val limit = minOf(right - left, bottom - top) / 2f
    fun reach(radius: Float) = minOf(radius * 1.6f, limit)
    moveTo(left + reach(tl), top)
    lineTo(right - reach(tr), top)
    corner(right, top, -1f, 0f, tr, reach(tr))
    lineTo(right, bottom - reach(br))
    corner(right, bottom, 0f, -1f, br, reach(br))
    lineTo(left + reach(bl), bottom)
    corner(left, bottom, 1f, 0f, bl, reach(bl))
    lineTo(left, top + reach(tl))
    corner(left, top, 0f, 1f, tl, reach(tl))
    close()
}

// (dx, dy) points back along the incoming edge. Rotate it a quarter turn for the outgoing edge.
private fun Path.corner(x: Float, y: Float, dx: Float, dy: Float, radius: Float, reach: Float) {
    if (radius == 0f) return
    // Ease toward a circular midpoint as space runs out. At full reach the midpoint is
    // 0.21 of the way in from each edge. Two collinear controls give zero curvature at
    // the straight edge. Mirroring about the diagonal matches tangent and curvature there.
    val extra = reach - radius
    // Keep the two diagonal handles collinear after adding the pixel origin. Tiny floating-point
    // differences can make Skia classify the path as concave and lose the Android shadow.
    val mid = kotlin.math.round((0.29289322f * radius + 0.072f * extra) * 1024f) / 1024f
    val handle = 0.9f * radius + 0.42f * extra
    cubicTo(
        x + dx * handle, y + dy * handle,
        x + dx * (2f * mid), y + dy * (2f * mid),
        x + (dx + dy) * mid, y + (dy - dx) * mid,
    )
    cubicTo(
        x + dy * (2f * mid), y - dx * (2f * mid),
        x + dy * handle, y - dx * handle,
        x + dy * reach, y - dx * reach,
    )
}
