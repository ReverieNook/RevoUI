// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.animation.core.animateRectAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Density

/**
 * One moving highlight behind a small group of differently sized items, including wrapped rows.
 * Mark each child with [RevoSelectionScope.selectionTarget] and a unique key. A null or missing
 * [selectedKey] hides the highlight. Use [itemColor] for resting surfaces under the highlight.
 * Input, focus and selection semantics stay on the children.
 * Place the whole track inside any scrolling parent so scrolling moves the items and fill together.
 */
@Composable
fun RevoSelectionTrack(
    selectedKey: Any?,
    modifier: Modifier = Modifier,
    color: Color = RevoTheme.colors.accent.copy(alpha = 0.18f),
    itemColor: Color = Color.Unspecified,
    cornerRadius: Dp = RevoTheme.corners.md,
    durationMillis: Int = 300,
    content: @Composable RevoSelectionScope.() -> Unit,
) {
    val scope = remember { RevoSelectionScope() }
    val motion = RevoTheme.motion
    val target = selectedKey?.let { scope.bounds[it] }
    val flight = if (target != null && motion != RevoMotion.Off && durationMillis > 0) {
        animateRectAsState(
            target, motion.spatial(durationMillis, visibilityThreshold = Rect(0.1f, 0.1f, 0.1f, 0.1f)),
            label = "selectionBounds",
        )
    } else null
    // Paint all resting surfaces below the moving layer, including where it crosses a gap.
    val surfaces = if (itemColor.isSpecified) Modifier.drawWithCache {
        val path = Path()
        for (rect in scope.bounds.values) path.addRoundRect(RoundRect(rect, radiusFor(rect, cornerRadius)))
        onDrawBehind { drawPath(path, itemColor) }
    } else Modifier
    Box(
        modifier.onPlaced { scope.host = it }.then(surfaces).drawBehind {
            // On first placement the coordinates are available before the next composition.
            val measured = scope.bounds[selectedKey ?: return@drawBehind] ?: return@drawBehind
            val rect = flight?.value ?: measured
            if (rect.isEmpty || !rect.isFinite) return@drawBehind
            drawRoundRect(color, rect.topLeft, rect.size, radiusFor(rect, cornerRadius))
        },
    ) { scope.content() }
}

private fun Density.radiusFor(rect: Rect, radius: Dp): CornerRadius {
    val limit = rect.size.minDimension / 2f
    return CornerRadius(if (radius.value.isFinite()) radius.toPx().coerceIn(0f, limit) else limit)
}

@Stable
class RevoSelectionScope internal constructor() {
    internal var host: LayoutCoordinates? = null
    internal val bounds = mutableStateMapOf<Any, Rect>()

    /** Put the marker outside any transient press or hover transforms. */
    @Composable
    fun Modifier.selectionTarget(key: Any): Modifier {
        DisposableEffect(this@RevoSelectionScope, key) {
            onDispose { bounds.remove(key) }
        }
        return onGloballyPositioned { item ->
            val parent = host ?: return@onGloballyPositioned
            if (!parent.isAttached || !item.isAttached ||
                parent.findRootCoordinates() !== item.findRootCoordinates()
            ) return@onGloballyPositioned
            val rect = parent.localBoundingBoxOf(item, clipBounds = false)
            if (rect.isEmpty || !rect.isFinite) bounds.remove(key) else bounds[key] = rect
        }
    }
}
