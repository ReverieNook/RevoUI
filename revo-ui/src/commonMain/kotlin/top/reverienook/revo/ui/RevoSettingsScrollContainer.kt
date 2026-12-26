// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from ReveriePaint ui/components/ReComponents.kt
package top.reverienook.revo.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Apply before verticalScroll or on a vertical lazy list/grid. Reverse the edges for reverseLayout. */
@Composable
fun Modifier.verticalFeatherEdge(
    state: ScrollableState,
    edgeHeight: Dp = 22.dp,
    reverseLayout: Boolean = false,
): Modifier = verticalFeatherEdge(state, Color.Unspecified, edgeHeight, reverseLayout)

/** Pass the opaque color behind the list to avoid masking a full-size offscreen layer. */
@Composable
fun Modifier.verticalFeatherEdge(
    state: ScrollableState,
    backgroundColor: Color,
    edgeHeight: Dp = 22.dp,
    reverseLayout: Boolean = false,
): Modifier {
    // Before the first measure, ScrollState reports an unlimited range even if everything fits.
    // Do not start a fade or allocate a mask for a stationary viewport.
    if (state is ScrollState) {
        val overflow by remember(state) {
            derivedStateOf { state.viewportSize > 0 && state.maxValue > 0 }
        }
        if (!overflow) return this
    }
    return feather(
        backgroundColor = backgroundColor,
        showTop = if (reverseLayout) state.canScrollForward else state.canScrollBackward,
        showBottom = if (reverseLayout) state.canScrollBackward else state.canScrollForward,
        edgeHeight = edgeHeight,
    )
}

/** Fades the specified edges independently. Prefer the background color overload on opaque surfaces. */
@Composable
fun Modifier.verticalFeatherEdge(
    showTop: Boolean,
    showBottom: Boolean,
    edgeHeight: Dp = 22.dp,
): Modifier = feather(Color.Unspecified, showTop, showBottom, edgeHeight)

@Composable
private fun Modifier.feather(
    backgroundColor: Color,
    showTop: Boolean,
    showBottom: Boolean,
    edgeHeight: Dp,
): Modifier {
    if (!edgeHeight.value.isFinite() || edgeHeight <= 0.dp) return this
    val motion = RevoTheme.motion
    val top by animateFloatAsState(if (showTop) 1f else 0f, motion.exitTween(160), label = "featherTop")
    val bottom by animateFloatAsState(if (showBottom) 1f else 0f, motion.exitTween(160), label = "featherBottom")
    val opaque = backgroundColor != Color.Unspecified && backgroundColor.alpha == 1f
    // A solid backdrop can be painted over just the two edge strips. DstOut is still needed
    // over artwork or glass, and its mask must stay isolated from the background and thumb.
    val layer = if (opaque) this else graphicsLayer {
        compositingStrategy = if (top > 0f || bottom > 0f) CompositingStrategy.Offscreen
        else CompositingStrategy.Auto
    }
    return layer.drawWithCache {
        val fade = minOf(edgeHeight.toPx(), size.height * 0.25f)
        if (fade <= 0f) return@drawWithCache onDrawWithContent { drawContent() }
        val mode = if (opaque) BlendMode.SrcOver else BlendMode.DstOut
        val solid = if (opaque) backgroundColor else Color.Black
        val clear = solid.copy(alpha = 0f)
        val strip = Size(size.width, fade)
        val start = size.height - fade
        // Animate draw alpha only. The brushes depend on size and color, not scroll or motion.
        val upper = Brush.verticalGradient(listOf(solid, clear), endY = fade)
        val lower = Brush.verticalGradient(listOf(clear, solid), startY = start, endY = size.height)
        onDrawWithContent {
            drawContent()
            if (top > 0f) drawRect(upper, size = strip, alpha = top, blendMode = mode)
            if (bottom > 0f) drawRect(lower, topLeft = Offset(0f, start), size = strip, alpha = bottom, blendMode = mode)
        }
    }
}

/** Vertically scrollable settings content with edge fades and an optional indicator sharing [scrollState]. */
@Composable
fun RevoSettingsScrollContainer(
    modifier: Modifier = Modifier,
    scrollState: ScrollState = rememberScrollState(),
    backgroundColor: Color = Color.Transparent,
    edgeHeight: Dp = 24.dp,
    horizontalAlignment: Alignment.Horizontal = Alignment.CenterHorizontally,
    showScrollIndicator: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(modifier.fillMaxSize().background(backgroundColor)) {
        Column(
            Modifier.fillMaxSize().verticalFeatherEdge(scrollState, backgroundColor, edgeHeight)
                .verticalScroll(scrollState).padding(contentPadding),
            horizontalAlignment = horizontalAlignment,
            content = content,
        )
        if (showScrollIndicator) RevoTopRightScrollIndicator(scrollState)
    }
}
