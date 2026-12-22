// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from ReveriePaint ui/components/ReScrollIndicator.kt
package top.reverienook.revo.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyLayoutScrollScope as listScrollScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyLayoutScrollScope as gridScrollScope
import androidx.compose.foundation.lazy.layout.LazyLayoutScrollScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 抽象滚动容器适配器: 让 [RevoScrollIndicator] 以统一代码路径驱动 ScrollState / LazyListState / LazyGridState。
 */
@Stable
private interface ReScrollAdapter {
    val scrollState: ScrollableState
    val isScrollInProgress get() = scrollState.isScrollInProgress
    val canScroll get() = scrollState.canScrollForward || scrollState.canScrollBackward
    val progress: Float
    val viewportPx: Float
    val scrollablePx: Float
    fun lazyScope(scope: ScrollScope): LazyLayoutScrollScope? = null
    fun lazyTarget(progress: Float): Pair<Int, Int>? = null
    suspend fun animateToProgress(progress: Float)
}

@Composable
private fun rememberScrollStateAdapter(state: ScrollState): ReScrollAdapter {
    return remember(state) {
        object : ReScrollAdapter {
            override val scrollState = state
            override val progress: Float
                get() = ScrollIndicatorMath.computeScrollProgress(state.value, state.maxValue)
            override val viewportPx: Float
                get() = state.viewportSize.toFloat().coerceAtLeast(0f)
            override val scrollablePx: Float
                get() = state.maxValue.toFloat().coerceAtLeast(0f)

            override suspend fun animateToProgress(progress: Float) {
                val target = (progress.coerceIn(0f, 1f) * state.maxValue).toInt()
                state.animateScrollTo(target)
            }
        }
    }
}

private data class LazyListMetrics(
    val avgSize: Float,
    val total: Int,
    val firstIndex: Int,
    val firstScrolledOffset: Int,
    val spacing: Float,
    val beforePadding: Float,
    val afterPadding: Float,
)

@Composable
private fun rememberLazyListAdapter(state: LazyListState): ReScrollAdapter {
    return remember(state) {
        object : ReScrollAdapter {
            override val scrollState = state
            override val viewportPx: Float
                get() = state.layoutInfo.viewportSize.height.toFloat().coerceAtLeast(0f)

            private val metrics by derivedStateOf { readMetrics() }

            private fun readMetrics(): LazyListMetrics? {
                val info = state.layoutInfo
                val total = info.totalItemsCount
                val visible = info.visibleItemsInfo
                if (total <= 0 || visible.isEmpty()) return null
                val avgSize = (visible.sumOf { it.size } / visible.size.toFloat()).coerceAtLeast(1f)
                val first = visible.first()
                return LazyListMetrics(
                    avgSize = avgSize,
                    total = total,
                    firstIndex = first.index.coerceAtLeast(0),
                    firstScrolledOffset = (-first.offset).coerceAtLeast(0),
                    spacing = info.mainAxisItemSpacing.toFloat().coerceAtLeast(0f),
                    beforePadding = info.beforeContentPadding.toFloat().coerceAtLeast(0f),
                    afterPadding = info.afterContentPadding.toFloat().coerceAtLeast(0f),
                )
            }

            override val progress: Float
                get() {
                    val m = metrics ?: return 0f
                    return ScrollIndicatorMath.computeLazyProgress(
                        firstVisibleLineIndex = m.firstIndex,
                        firstVisibleLineOffsetPx = m.firstScrolledOffset,
                        avgLineSizePx = m.avgSize,
                        totalLines = m.total,
                        viewportPx = viewportPx,
                        canScrollBackward = state.canScrollBackward,
                        canScrollForward = state.canScrollForward,
                        mainAxisSpacingPx = m.spacing,
                        beforeContentPaddingPx = m.beforePadding,
                        afterContentPaddingPx = m.afterPadding,
                    )
                }

            override val scrollablePx: Float
                get() {
                    val m = metrics ?: return 0f
                    val total = ScrollIndicatorMath.estimateLazyContentHeightPx(
                        avgLineSizePx = m.avgSize,
                        totalLines = m.total,
                        mainAxisSpacingPx = m.spacing,
                        beforeContentPaddingPx = m.beforePadding,
                        afterContentPaddingPx = m.afterPadding,
                    )
                    return (total - viewportPx).coerceAtLeast(0f)
                }

            override fun lazyScope(scope: ScrollScope) = listScrollScope(state, scope)

            override fun lazyTarget(progress: Float): Pair<Int, Int>? {
                val m = metrics ?: return null
                return ScrollIndicatorMath.progressToLazyTarget(
                    progress = progress,
                    totalItems = m.total,
                    itemsPerLine = 1,
                    avgLineSizePx = m.avgSize,
                    viewportPx = viewportPx,
                    mainAxisSpacingPx = m.spacing,
                    beforeContentPaddingPx = m.beforePadding,
                    afterContentPaddingPx = m.afterPadding,
                )
            }

            override suspend fun animateToProgress(progress: Float) {
                val (index, offset) = lazyTarget(progress) ?: return
                state.animateScrollToItem(index, offset)
            }
        }
    }
}

private data class LazyGridMetrics(
    val avgRowSize: Float,
    val totalRows: Int,
    val itemsPerRow: Int,
    val firstVisibleRow: Int,
    val firstRowOffsetPx: Int,
    val spacing: Float,
    val beforePadding: Float,
    val afterPadding: Float,
)

@Composable
private fun rememberLazyGridAdapter(state: LazyGridState): ReScrollAdapter {
    return remember(state) {
        object : ReScrollAdapter {
            override val scrollState = state
            override val viewportPx: Float
                get() = state.layoutInfo.viewportSize.height.toFloat().coerceAtLeast(0f)

            private val metrics by derivedStateOf { readMetrics() }

            private fun readMetrics(): LazyGridMetrics? {
                val info = state.layoutInfo
                val total = info.totalItemsCount
                val visible = info.visibleItemsInfo
                if (total <= 0 || visible.isEmpty()) return null

                var distinctRows = 0
                var rowHeightSum = 0
                var lastRow = Int.MIN_VALUE
                var currentRowMax = 0
                var maxCol = 0
                for (item in visible) {
                    if (item.column > maxCol) maxCol = item.column
                    if (item.row != lastRow) {
                        if (lastRow != Int.MIN_VALUE) {
                            rowHeightSum += currentRowMax
                            distinctRows++
                        }
                        lastRow = item.row
                        currentRowMax = item.size.height
                    } else if (item.size.height > currentRowMax) {
                        currentRowMax = item.size.height
                    }
                }
                if (lastRow != Int.MIN_VALUE) {
                    rowHeightSum += currentRowMax
                    distinctRows++
                }

                val avgRowSize = (rowHeightSum.toFloat() / distinctRows.coerceAtLeast(1)).coerceAtLeast(1f)
                val cols = (maxCol + 1).coerceAtLeast(1)
                val lastVisible = visible.last()
                val remainingItems = (total - 1 - lastVisible.index).coerceAtLeast(0)
                val totalRows = (lastVisible.row + 1 + ((remainingItems + cols - 1) / cols)).coerceAtLeast(1)
                val firstVisible = visible.first()
                val firstRow = firstVisible.row.coerceAtLeast(0)
                val firstOffset = (-firstVisible.offset.y).coerceAtLeast(0)

                return LazyGridMetrics(
                    avgRowSize = avgRowSize,
                    totalRows = totalRows,
                    itemsPerRow = cols,
                    firstVisibleRow = firstRow,
                    firstRowOffsetPx = firstOffset,
                    spacing = info.mainAxisItemSpacing.toFloat().coerceAtLeast(0f),
                    beforePadding = info.beforeContentPadding.toFloat().coerceAtLeast(0f),
                    afterPadding = info.afterContentPadding.toFloat().coerceAtLeast(0f),
                )
            }

            override val progress: Float
                get() {
                    val m = metrics ?: return 0f
                    return ScrollIndicatorMath.computeLazyProgress(
                        firstVisibleLineIndex = m.firstVisibleRow,
                        firstVisibleLineOffsetPx = m.firstRowOffsetPx,
                        avgLineSizePx = m.avgRowSize,
                        totalLines = m.totalRows,
                        viewportPx = viewportPx,
                        canScrollBackward = state.canScrollBackward,
                        canScrollForward = state.canScrollForward,
                        mainAxisSpacingPx = m.spacing,
                        beforeContentPaddingPx = m.beforePadding,
                        afterContentPaddingPx = m.afterPadding,
                    )
                }

            override val scrollablePx: Float
                get() {
                    val m = metrics ?: return 0f
                    val total = ScrollIndicatorMath.estimateLazyContentHeightPx(
                        avgLineSizePx = m.avgRowSize,
                        totalLines = m.totalRows,
                        mainAxisSpacingPx = m.spacing,
                        beforeContentPaddingPx = m.beforePadding,
                        afterContentPaddingPx = m.afterPadding,
                    )
                    return (total - viewportPx).coerceAtLeast(0f)
                }

            override fun lazyScope(scope: ScrollScope) = gridScrollScope(state, scope)

            override fun lazyTarget(progress: Float): Pair<Int, Int>? {
                val m = metrics ?: return null
                val total = state.layoutInfo.totalItemsCount
                return ScrollIndicatorMath.progressToLazyTarget(
                    progress = progress,
                    totalItems = total,
                    itemsPerLine = m.itemsPerRow,
                    avgLineSizePx = m.avgRowSize,
                    viewportPx = viewportPx,
                    mainAxisSpacingPx = m.spacing,
                    beforeContentPaddingPx = m.beforePadding,
                    afterContentPaddingPx = m.afterPadding,
                )
            }

            override suspend fun animateToProgress(progress: Float) {
                val (index, offset) = lazyTarget(progress) ?: return
                state.animateScrollToItem(index, offset)
            }
        }
    }
}

/**
 * 置于可滚动容器右上角的无边框悬浮发光滚动指示器（[ScrollState] 版）。
 * [alwaysVisible] 在内容可滚动时保留滑块，默认停止滚动一秒后淡出。
 */
@Composable
fun RevoScrollIndicator(
    scrollState: ScrollState,
    modifier: Modifier = Modifier,
    topPadding: Dp = 8.dp,
    endPadding: Dp = 6.dp,
    trackLength: Dp? = null,
    minOverflowRatio: Float = 0f,
    minOverflowDp: Dp = 0.dp,
    alwaysVisible: Boolean = false,
) {
    RevoScrollIndicatorCore(
        adapter = rememberScrollStateAdapter(scrollState),
        modifier = modifier,
        topPadding = topPadding,
        endPadding = endPadding,
        trackLengthOverride = trackLength,
        minOverflowRatio = minOverflowRatio,
        minOverflowDp = minOverflowDp,
        alwaysVisible = alwaysVisible,
    )
}

/**
 * 置于可滚动容器右上角的无边框悬浮发光滚动指示器（[LazyListState] 版）。
 * [alwaysVisible] 在内容可滚动时保留滑块，默认停止滚动一秒后淡出。
 */
@Composable
fun RevoScrollIndicator(
    listState: LazyListState,
    modifier: Modifier = Modifier,
    topPadding: Dp = 8.dp,
    endPadding: Dp = 6.dp,
    trackLength: Dp? = null,
    minOverflowRatio: Float = 0f,
    minOverflowDp: Dp = 0.dp,
    alwaysVisible: Boolean = false,
) {
    RevoScrollIndicatorCore(
        adapter = rememberLazyListAdapter(listState),
        modifier = modifier,
        topPadding = topPadding,
        endPadding = endPadding,
        trackLengthOverride = trackLength,
        minOverflowRatio = minOverflowRatio,
        minOverflowDp = minOverflowDp,
        alwaysVisible = alwaysVisible,
    )
}

/**
 * 置于可滚动容器右上角的无边框悬浮发光滚动指示器（[LazyGridState] 版）。
 * [alwaysVisible] 在内容可滚动时保留滑块，默认停止滚动一秒后淡出。
 */
@Composable
fun RevoScrollIndicator(
    gridState: LazyGridState,
    modifier: Modifier = Modifier,
    topPadding: Dp = 8.dp,
    endPadding: Dp = 6.dp,
    trackLength: Dp? = null,
    minOverflowRatio: Float = 0f,
    minOverflowDp: Dp = 0.dp,
    alwaysVisible: Boolean = false,
) {
    RevoScrollIndicatorCore(
        adapter = rememberLazyGridAdapter(gridState),
        modifier = modifier,
        topPadding = topPadding,
        endPadding = endPadding,
        trackLengthOverride = trackLength,
        minOverflowRatio = minOverflowRatio,
        minOverflowDp = minOverflowDp,
        alwaysVisible = alwaysVisible,
    )
}

/**
 * BoxScope 便捷扩展: 自动对齐页面/容器右上角（`Alignment.TopEnd`）。
 */
@Composable
fun BoxScope.RevoTopRightScrollIndicator(
    scrollState: ScrollState,
    topPadding: Dp = 8.dp,
    endPadding: Dp = 6.dp,
    trackLength: Dp? = null,
    minOverflowRatio: Float = 0f,
    minOverflowDp: Dp = 0.dp,
    alwaysVisible: Boolean = false,
) = RevoScrollIndicator(
    scrollState = scrollState,
    modifier = Modifier.align(Alignment.TopEnd),
    topPadding = topPadding,
    endPadding = endPadding,
    trackLength = trackLength,
    minOverflowRatio = minOverflowRatio,
    minOverflowDp = minOverflowDp,
    alwaysVisible = alwaysVisible,
)

/** Aligns a scroll indicator to the top end of the box containing the list that owns [listState]. */
@Composable
fun BoxScope.RevoTopRightScrollIndicator(
    listState: LazyListState,
    topPadding: Dp = 8.dp,
    endPadding: Dp = 6.dp,
    trackLength: Dp? = null,
    minOverflowRatio: Float = 0f,
    minOverflowDp: Dp = 0.dp,
    alwaysVisible: Boolean = false,
) = RevoScrollIndicator(
    listState = listState,
    modifier = Modifier.align(Alignment.TopEnd),
    topPadding = topPadding,
    endPadding = endPadding,
    trackLength = trackLength,
    minOverflowRatio = minOverflowRatio,
    minOverflowDp = minOverflowDp,
    alwaysVisible = alwaysVisible,
)

/** Aligns a scroll indicator to the top end of the box containing the grid that owns [gridState]. */
@Composable
fun BoxScope.RevoTopRightScrollIndicator(
    gridState: LazyGridState,
    topPadding: Dp = 8.dp,
    endPadding: Dp = 6.dp,
    trackLength: Dp? = null,
    minOverflowRatio: Float = 0f,
    minOverflowDp: Dp = 0.dp,
    alwaysVisible: Boolean = false,
) = RevoScrollIndicator(
    gridState = gridState,
    modifier = Modifier.align(Alignment.TopEnd),
    topPadding = topPadding,
    endPadding = endPadding,
    trackLength = trackLength,
    minOverflowRatio = minOverflowRatio,
    minOverflowDp = minOverflowDp,
    alwaysVisible = alwaysVisible,
)

internal expect fun scrollGlowPaint(color: Color, radiusPx: Float): Paint

private fun Modifier.pillGlow(color: Color, blurRadius: Dp, alpha: Float): Modifier = drawWithCache {
    val paint = scrollGlowPaint(color.copy(alpha = alpha), blurRadius.toPx())
    val radius = size.width / 2f
    onDrawBehind {
        drawIntoCanvas { it.drawRoundRect(0f, 0f, size.width, size.height, radius, radius, paint) }
    }
}

// 滑块直接跟随指针，内容在同一次滚动中逐帧取最新位置，松手前的最后一次移动也要送达
private class IndicatorDrag(val start: Float) {
    private var thumbProgress by mutableFloatStateOf(start)
    private val frames = Channel<Unit>(Channel.CONFLATED)
    private var scheduled = false
    private var tapTarget by mutableStateOf<Float?>(null)

    fun displayedProgress(adapter: ReScrollAdapter): Float =
        if (tapTarget != null) adapter.progress else thumbProgress

    // 等待下一帧期间只更新位置，不为每个指针采样唤醒滚动协程
    fun moveTo(progress: Float) {
        if (progress == thumbProgress) return
        thumbProgress = progress
        if (!scheduled) {
            scheduled = true
            frames.trySend(Unit)
        }
    }

    fun tap(progress: Float, motionOff: Boolean) {
        if (motionOff) moveTo(progress) else tapTarget = progress
    }

    fun finish() {
        frames.close()
    }

    suspend fun run(adapter: ReScrollAdapter) {
        adapter.scrollState.scroll(MutatePriority.UserInput) {
            val lazy = adapter.lazyScope(this)
            var previous = start
            for (signal in frames) {
                withFrameNanos {
                    scheduled = false
                    val next = thumbProgress
                    if (next == previous) return@withFrameNanos
                    val extent = adapter.scrollablePx
                    val distance = if (lazy == null) {
                        (next - previous) * extent
                    } else {
                        ScrollIndicatorMath.lazyDragDistance(previous, next, adapter.progress, extent)
                    }
                    // 小步按像素滚动，跨视口或到达端点时直接定位，避免遍历中间项
                    if (lazy != null && (next == 0f || next == 1f || abs(distance) > adapter.viewportPx)) {
                        adapter.lazyTarget(next)?.let { (index, offset) -> lazy.snapToItem(index, offset) }
                    } else {
                        scrollBy(distance)
                    }
                    previous = next
                }
            }
        }
        tapTarget?.let { adapter.animateToProgress(it) }
    }
}

private suspend fun AwaitPointerEventScope.handleIndicatorPointer(
    drag: IndicatorDrag,
    down: PointerInputChange,
    padding: Float,
    track: Float,
    thumb: Float,
    motionOff: Boolean,
    haptic: HapticFeedback,
): Boolean {
    val downY = down.position.y - padding
    val top = ScrollIndicatorMath.progressToThumbOffsetPx(drag.start, track, thumb)
    val onThumb = downY in top..(top + thumb)
    // 抓住滑块时保留指尖相对位置，按在空白轨道上才区分点击与拖动
    val grabOffset = if (onThumb) downY - top else thumb * 0.5f
    var dragging = onThumb
    var wasAtBoundary = drag.start <= 0.005f || drag.start >= 0.995f
    while (true) {
        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: return false
        if (change.isConsumed) return false
        val y = change.position.y - padding
        if (!dragging && abs(y - downY) > viewConfiguration.touchSlop) dragging = true
        change.consume()
        if (dragging) {
            val progress = ScrollIndicatorMath.pointerToProgress(y, track, thumb, grabOffset)
            val atBoundary = progress <= 0.005f || progress >= 0.995f
            if (atBoundary && !wasAtBoundary) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            wasAtBoundary = atBoundary
            drag.moveTo(progress)
        } else if (!change.pressed) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            drag.tap(ScrollIndicatorMath.pointerToProgress(y, track, thumb), motionOff)
        }
        if (!change.pressed) return true
    }
}

@Composable
private fun RevoScrollIndicatorCore(
    adapter: ReScrollAdapter,
    modifier: Modifier = Modifier,
    topPadding: Dp = 8.dp,
    endPadding: Dp = 6.dp,
    trackLengthOverride: Dp? = null,
    minOverflowRatio: Float = 0f,
    minOverflowDp: Dp = 0.dp,
    alwaysVisible: Boolean = false,
) {
    val colors = RevoTheme.colors
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val motion = RevoTheme.motion
    val motionOff by rememberUpdatedState(motion == RevoMotion.Off)

    val minOverflowPx = with(density) { minOverflowDp.toPx() }
    val viewportPx by remember(adapter) { derivedStateOf { adapter.viewportPx } }
    val canScroll by remember(adapter, minOverflowRatio, minOverflowPx) {
        derivedStateOf {
            ScrollIndicatorMath.meetsScrollOverflowThreshold(
                canScroll = adapter.canScroll,
                viewportPx = adapter.viewportPx,
                scrollablePx = if (minOverflowRatio > 0f || minOverflowPx > 0f) adapter.scrollablePx else 0f,
                minOverflowRatio = minOverflowRatio,
                minOverflowPx = minOverflowPx,
            )
        }
    }

    var hovered by remember(adapter, alwaysVisible, canScroll) { mutableStateOf(false) }
    var isVisible by remember(adapter, alwaysVisible) { mutableStateOf(alwaysVisible) }
    var activeDrag by remember(adapter) { mutableStateOf<IndicatorDrag?>(null) }
    val isInteracting = activeDrag != null

    LaunchedEffect(adapter.isScrollInProgress, canScroll, isInteracting, alwaysVisible, hovered) {
        if (!canScroll) {
            isVisible = false
            return@LaunchedEffect
        }
        if (alwaysVisible || adapter.isScrollInProgress || isInteracting || hovered) {
            isVisible = true
        } else if (isVisible) {
            delay(1000L)
            if (!isInteracting && !adapter.isScrollInProgress) {
                isVisible = false
            }
        }
    }

    val containerHeightDp = with(density) {
        val usable = (viewportPx - topPadding.toPx()).coerceAtLeast(0f)
        usable.toDp().value
    }
    val resolvedTrackLength = trackLengthOverride?.takeIf { it.value.isFinite() && it > 0.dp }
        ?: ScrollIndicatorMath.computeTrackLengthDp(containerHeightDp).dp
    val trackLengthPx = with(density) { resolvedTrackLength.toPx() }
    val preferredThumbPx = with(density) { 32.dp.toPx() }
    val thumbLengthPx = ScrollIndicatorMath.computeCompactThumbLengthPx(
        trackLengthPx = trackLengthPx,
        preferredThumbPx = preferredThumbPx,
    )
    val thumbLengthDp = with(density) { thumbLengthPx.toDp() }

    val alpha by animateFloatAsState(
        targetValue = if (isVisible && canScroll) 1f else 0f,
        animationSpec = motion.exitTween(if (isVisible) 200 else 380),
        label = "ScrollAlpha",
    )
    if (!canScroll || (alpha <= 0.01f && !isVisible && !isInteracting)) return

    val scale by animateFloatAsState(
        targetValue = when {
            isInteracting -> 1.2f
            hovered -> 1.12f
            else -> 1f
        },
        animationSpec = motion.springSpec(dampingRatio = 0.9f, stiffness = 600f),
        label = "ScrollExpand",
    )
    val trackWidth = 7.dp
    val end = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1f else 0f
    val focused = LocalWindowInfo.current.isWindowFocused

    val currentTrackPx by rememberUpdatedState(trackLengthPx)
    val currentThumbPx by rememberUpdatedState(thumbLengthPx)
    val verticalTouchPad = 6.dp
    val verticalTouchPadPx = with(density) { verticalTouchPad.toPx() }
    val hitEnabled = (isVisible || isInteracting) && canScroll && focused

    Box(
        modifier = modifier
            .padding(top = topPadding, end = endPadding)
            // 使用 requiredSize 锁死热区尺寸，杜绝父级约束或动画容器把它撑成全屏遮罩
            .requiredSize(width = 24.dp, height = resolvedTrackLength + verticalTouchPad * 2)
            .graphicsLayer { this.alpha = if (motionOff) if (isVisible) 1f else 0f else alpha }
            .observeMouseHover(hitEnabled) { point, _ -> hovered = point != null }
            // 手势期间固定抓取几何，进度变化不重启 pointerInput，失焦时取消手势
            .then(
                if (hitEnabled) {
                    Modifier.pointerInput(adapter, verticalTouchPadPx) {
                        coroutineScope {
                            var operation: Job? = null
                            awaitEachGesture {
                                val down = awaitFirstDown()
                                down.consume()
                                operation?.cancel()
                                val drag = IndicatorDrag(adapter.progress)
                                activeDrag = drag
                                operation = launch(start = CoroutineStart.UNDISPATCHED) {
                                    try {
                                        drag.run(adapter)
                                    } finally {
                                        if (activeDrag === drag) activeDrag = null
                                    }
                                }
                                val released = handleIndicatorPointer(
                                    drag = drag,
                                    down = down,
                                    padding = verticalTouchPadPx,
                                    track = currentTrackPx,
                                    thumb = currentThumbPx,
                                    motionOff = motionOff,
                                    haptic = haptic,
                                )
                                if (released) drag.finish() else operation.cancel()
                            }
                        }
                    }
                } else {
                    Modifier
                },
            ),
    ) {
        // 外层容器不裁切，使滑块辉光可以自然向外晕染
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = verticalTouchPad)
                .requiredSize(width = trackWidth, height = resolvedTrackLength)
                .graphicsLayer {
                    transformOrigin = TransformOrigin(end, 0.5f)
                    scaleX = scale
                },
        ) {
            // 轻薄半透明无边框槽轨
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(colors.text.copy(alpha = if (isInteracting) 0.16f else 0.10f)),
            )

            // 紧凑 32dp 发光主题色胶囊滑块: 在 graphicsLayer 阶段读进度，滚动逐帧不触发重组
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .graphicsLayer {
                        val progress = activeDrag?.displayedProgress(adapter) ?: adapter.progress
                        translationY = ScrollIndicatorMath.progressToThumbOffsetPx(
                            progress = progress,
                            trackLengthPx = currentTrackPx,
                            thumbLengthPx = currentThumbPx,
                        )
                    }
                    .size(width = trackWidth, height = thumbLengthDp)
                    .pillGlow(
                        color = colors.accent,
                        blurRadius = if (isInteracting) 14.dp else 8.dp,
                        alpha = if (isInteracting) 0.65f else 0.45f,
                    )
                    .background(colors.accent, CircleShape),
            )
        }
    }
}
