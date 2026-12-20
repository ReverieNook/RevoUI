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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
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
): Modifier = verticalFeatherEdge(
    showTop = if (reverseLayout) state.canScrollForward else state.canScrollBackward,
    showBottom = if (reverseLayout) state.canScrollBackward else state.canScrollForward,
    edgeHeight = edgeHeight,
)

@Composable
fun Modifier.verticalFeatherEdge(
    showTop: Boolean,
    showBottom: Boolean,
    edgeHeight: Dp = 22.dp,
): Modifier {
    if (!edgeHeight.value.isFinite() || edgeHeight <= 0.dp) return this
    val motion = RevoTheme.motion
    val top by animateFloatAsState(if (showTop) 1f else 0f, motion.exitTween(160), label = "featherTop")
    val bottom by animateFloatAsState(if (showBottom) 1f else 0f, motion.exitTween(160), label = "featherBottom")
    // Keep the destination mask local to the scrolling content, away from the background and thumb.
    return graphicsLayer {
        compositingStrategy = if (top > 0f || bottom > 0f) CompositingStrategy.Offscreen
        else CompositingStrategy.Auto
    }.drawWithContent {
        drawContent()
        val fade = minOf(edgeHeight.toPx(), size.height * 0.25f)
        if (fade <= 0f) return@drawWithContent
        if (top > 0f) {
            drawRect(
                Brush.verticalGradient(listOf(Color.Black.copy(alpha = 1f - top), Color.Black), endY = fade),
                size = Size(size.width, fade), blendMode = BlendMode.DstIn,
            )
        }
        if (bottom > 0f) {
            val start = size.height - fade
            drawRect(
                Brush.verticalGradient(
                    listOf(Color.Black, Color.Black.copy(alpha = 1f - bottom)), startY = start, endY = size.height,
                ),
                topLeft = Offset(0f, start), size = Size(size.width, fade), blendMode = BlendMode.DstIn,
            )
        }
    }
}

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
            Modifier.fillMaxSize().verticalFeatherEdge(scrollState, edgeHeight)
                .verticalScroll(scrollState).padding(contentPadding),
            horizontalAlignment = horizontalAlignment,
            content = content,
        )
        if (showScrollIndicator) RevoTopRightScrollIndicator(scrollState)
    }
}
