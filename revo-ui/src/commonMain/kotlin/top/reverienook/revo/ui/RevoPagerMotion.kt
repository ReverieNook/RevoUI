// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.animation.core.animate
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.stopScroll
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.nextDown
import kotlin.math.roundToInt

/**
 * Fraction of selection carried by [page]. At rest only the current page has weight 1.
 * Adjacent pages share that weight continuously while scrolling. Read in a draw or layer
 * lambda to synchronize custom visuals with the pager without a second animation.
 */
fun PagerState.revoPageWeight(page: Int): Float {
    if (page !in 0 until pageCount) return 0f
    return (1f - abs((currentPage - page) + currentPageOffsetFraction)).revoFraction()
}

internal fun PagerState.pagePosition(count: Int): Float =
    (currentPage + currentPageOffsetFraction).coerceIn(0f, (count - 1).coerceAtLeast(0).toFloat())

// A smooth peak halfway between stops, with zero slope at either end.
internal fun pageStretch(position: Float): Float {
    val phase = position % 1f
    val wave = 4f * phase * (1f - phase)
    return wave * wave
}

private class Navigation {
    var target = 0
    var job: Job? = null
}

@Composable
internal fun rememberPagerNavigation(state: PagerState): (Int) -> Unit {
    val scope = rememberCoroutineScope()
    val motion = RevoTheme.motion
    val navigation = remember(state) { Navigation() }
    // Only finish our own programmatic movement. Leave a live touch or a host's scroll alone.
    LaunchedEffect(state, motion) {
        if (motion == RevoMotion.Off && navigation.job?.isActive == true) {
            navigation.job?.cancel()
            state.revoScrollToPage(navigation.target, motion)
        }
    }
    return { target ->
        navigation.target = target
        navigation.job = scope.launch { state.revoScrollToPage(target, motion) }
    }
}

// HorizontalPager handles touch and trackpads. The tab strip scrubs in the opposite direction
// to the page content and accepts any primary pointer. Neither gesture waits for a spring.
@Composable
internal fun Modifier.pagerDrag(
    state: PagerState,
    enabled: Boolean,
    onSettle: (Int) -> Unit,
    tabs: Int = 0,
): Modifier {
    val focused = LocalWindowInfo.current.isWindowFocused
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1 else 1
    val scope = rememberCoroutineScope()
    val settle by rememberUpdatedState(onSettle)
    val motion by rememberUpdatedState(RevoTheme.motion)
    return pointerInput(state, enabled, direction, focused, tabs) {
        if (!focused || !enabled) return@pointerInput
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (down.type == PointerType.Mouse) {
                if (!currentEvent.buttons.isPrimaryPressed) return@awaitEachGesture
            } else if (tabs == 0) return@awaitEachGesture
            val initial = state.currentPage
            var dragging = false
            var released = false
            var scrub: TabScrub? = null
            var catchUp: Job? = null
            try {
                while (true) {
                    val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                    if (change.isConsumed) break
                    if (!change.pressed) {
                        if (dragging) change.consume()
                        released = true
                        break
                    }
                    val delta = change.position - down.position
                    if (!dragging) {
                        if (abs(delta.y) > viewConfiguration.touchSlop && abs(delta.y) > abs(delta.x)) break
                        if (abs(delta.x) <= viewConfiguration.touchSlop || size.width <= 0) continue
                        dragging = true
                        scope.launch(start = CoroutineStart.UNDISPATCHED) { state.stopScroll(MutatePriority.UserInput) }
                        if (tabs > 0) {
                            val drag = TabScrub(state, tabs, down.position.x, size.width, direction)
                            scrub = drag
                            if (drag.needsCatchUp && motion != RevoMotion.Off) {
                                catchUp = scope.launch { drag.catchUp { motion } }
                            }
                        }
                    }
                    change.consume()
                    if (tabs == 0) {
                        state.dispatchRawDelta((change.previousPosition.x - change.position.x) * direction)
                    } else {
                        scrub?.move(change.position.x, motion)
                    }
                }
            } finally {
                if (dragging) {
                    catchUp?.cancel()
                    val target = when {
                        !released -> initial
                        tabs > 0 -> scrub?.target?.roundToInt() ?: state.currentPage
                        else -> carouselTarget(initial, state.currentPage, state.currentPageOffsetFraction)
                    }
                    settle(target)
                }
            }
        }
    }
}

// Grabbing the selected tab keeps the original grab point. From another tab, close just the
// initial gap, then track the pointer directly. A quick release still lands under the finger.
private class TabScrub(
    private val state: PagerState,
    private val count: Int,
    down: Float,
    width: Int,
    private val direction: Int,
) {
    private val step = count.toFloat() / width
    private fun page(x: Float) = (if (direction > 0) 0f else count.toFloat()) + x * step * direction - 0.5f
    private val origin = state.pagePosition(state.pageCount)
    private val grab = origin - page(down)
    val needsCatchUp = abs(grab) > 0.5f
    private var progress = if (needsCatchUp) 0f else 1f
    var target = origin
        private set

    fun move(x: Float, motion: RevoMotion) {
        target = (page(x) + if (needsCatchUp) 0f else grab).coerceIn(0f, count - 1f)
        if (motion == RevoMotion.Off) progress = 1f
        update()
    }

    suspend fun catchUp(motion: () -> RevoMotion) {
        animate(0f, 1f, animationSpec = motion().spatial(185)) { value, _ ->
            if (progress < 1f) {
                progress = if (motion() == RevoMotion.Off) 1f else value
                update()
            }
        }
    }

    private fun update() {
        val layout = state.layoutInfo
        val position = origin + (target - origin) * progress
        val distance = position - state.pagePosition(state.pageCount)
        state.dispatchRawDelta(distance * (layout.pageSize + layout.pageSpacing))
    }
}

// Reversing a drag can accumulate a one-ulp error even at exactly one quarter of a page.
private val PageCommitThreshold = 0.25f.nextDown()

internal fun carouselTarget(initial: Int, current: Int, offset: Float): Int = when {
    initial != current -> current
    offset >= PageCommitThreshold -> current + 1
    offset <= -PageCommitThreshold -> current - 1
    else -> current
}
