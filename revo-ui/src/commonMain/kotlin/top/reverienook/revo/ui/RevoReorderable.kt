// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toOffset
import androidx.compose.ui.zIndex
import kotlin.math.abs

/** Resolve a preview position against the unchanged source list. */
internal fun reorderSource(index: Int, from: Int, to: Int): Int = when {
    index == to -> from
    index in from until to -> index + 1
    index > to && index <= from -> index - 1
    else -> index
}

private class ReorderDrag(val from: Int, val grab: Offset, position: Offset) {
    var position by mutableStateOf(position)
    var to by mutableIntStateOf(from)
    val lift = Animatable(0f)
    val remaining = Animatable(1f, visibilityThreshold = 0.0005f)

    fun update(state: LazyGridState, point: Offset) {
        position = point
        val layout = state.layoutInfo
        val x = point.x.coerceIn(0f, (layout.viewportSize.width - 1).coerceAtLeast(0).toFloat())
        val y = point.y.coerceIn(0f, (layout.viewportSize.height - 1).coerceAtLeast(0).toFloat())
        val target = layout.visibleItemsInfo.firstOrNull {
            x >= it.offset.x && x < it.offset.x + it.size.width &&
                y >= it.offset.y && y < it.offset.y + it.size.height
        }
        if (target != null) to = target.index
    }
}

// Keep the same keyed layer above the neighbors from pickup through landing. Read the *current*
// slot in drawing: on cancellation or a rejected move it can be different from the last preview.
@Composable
private fun LazyGridItemScope.reorderMotion(
    id: Any,
    state: LazyGridState,
    drag: ReorderDrag?,
    motion: RevoMotion,
): Modifier {
    var landing by remember(state, id) { mutableStateOf<ReorderDrag?>(null) }
    val moving = drag ?: landing
    if (moving == null) {
        return if (motion == RevoMotion.Off) Modifier else Modifier.animateItem(null, motion.spatial(270), null)
    }
    if (motion == RevoMotion.Off) {
        if (landing != null) SideEffect { landing = null }
        if (drag == null) return Modifier
    } else {
        if (drag != null) SideEffect { landing = moving }
        LaunchedEffect(moving, drag, motion) {
            if (drag != null) {
                moving.lift.animateTo(1f, motion.spatial(205))
            } else {
                moving.remaining.animateTo(0f, motion.spatial(255))
                landing = null
            }
        }
    }
    return Modifier.zIndex(if (drag != null) 2f else 1f).graphicsLayer {
        val slot = state.layoutInfo.visibleItemsInfo.firstOrNull { it.key == id } ?: return@graphicsLayer
        val fraction = moving.remaining.value
        val offset = moving.position - moving.grab - slot.offset.toOffset()
        translationX = offset.x * fraction
        translationY = offset.y * fraction
        if (motion != RevoMotion.Off && size.width > 0f && size.height > 0f) {
            // Keep even an off-center grip under the finger as the card lifts.
            transformOrigin = TransformOrigin(moving.grab.x / size.width, moving.grab.y / size.height)
            scaleX = 1f + moving.lift.value * fraction * 0.024f
            scaleY = scaleX
        }
    }
}

/**
 * Long-press to move a row or grid tile. Supply a stable, unique [key] per item.
 * Update the list in [onMove] by removing at the first index and inserting at the second.
 * Until release the order is a local preview. Ctrl + arrow keys move a focused item.
 */
@Composable
fun <T> RevoReorderable(
    items: List<T>,
    key: (T) -> Any,
    onMove: (from: Int, to: Int) -> Unit,
    modifier: Modifier = Modifier,
    columns: Int = 1,
    state: LazyGridState = rememberLazyGridState(),
    enabled: Boolean = true,
    itemContent: @Composable (item: T, dragging: Boolean) -> Unit,
) {
    val count = columns.coerceIn(1, 32)
    val keys by remember(items, key) { derivedStateOf { items.map(key) } }
    val active = enabled && keys.size > 1
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    var drag by remember(keys, state, count, active, rtl) { mutableStateOf<ReorderDrag?>(null) }
    val move by rememberUpdatedState(onMove)
    val edge = with(LocalDensity.current) { 40.dp.toPx() }
    val current = drag
    if (current != null) {
        LaunchedEffect(current, edge) {
            var last = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                val height = state.layoutInfo.viewportSize.height.toFloat()
                val band = minOf(edge, height / 3f)
                val y = current.position.y
                val overshoot = when {
                    y < band -> y - band
                    y > height - band -> y - height + band
                    else -> 0f
                }
                if (abs(overshoot) > 0f) {
                    val seconds = (now - last).coerceIn(0L, 50_000_000L) / 1_000_000_000f
                    state.scrollBy(overshoot.coerceIn(-band, band) * 16f * seconds)
                    current.update(state, current.position)
                }
                last = now
            }
        }
    }
    val motion = RevoTheme.motion
    // Capture one order for both the lazy key map and item content during this layout pass.
    val target = current?.to
    fun source(index: Int) = if (target == null) index else reorderSource(index, current.from, target)
    LazyVerticalGrid(
        columns = GridCells.Fixed(count), state = state,
        // Once picked up, only the edge scroller should consume vertical movement.
        userScrollEnabled = current == null,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(if (count == 1) 0.dp else 6.dp),
        modifier = modifier.fillMaxWidth().heightIn(max = 320.dp)
            .pointerInput(keys, count, active, state, rtl) {
                if (!active) return@pointerInput
                try {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { point ->
                            val hit = state.layoutInfo.visibleItemsInfo.firstOrNull {
                                point.x >= it.offset.x && point.x < it.offset.x + it.size.width &&
                                    point.y >= it.offset.y && point.y < it.offset.y + it.size.height
                            }
                            if (hit != null) drag = ReorderDrag(hit.index, point - hit.offset.toOffset(), point)
                        },
                        onDragEnd = {
                            val dropped = drag
                            drag = null
                            if (dropped != null && dropped.from != dropped.to) move(dropped.from, dropped.to)
                        },
                        onDragCancel = { drag = null },
                    ) { change, _ -> drag?.update(state, change.position) }
                } finally {
                    drag = null
                }
            },
    ) {
        items(keys.size, key = { keys[source(it)] }) { index ->
            val original = source(index)
            val held = original == current?.from
            val id = keys[original]
            val effect = reorderMotion(id, state, if (held) current else null, motion)
            Box(
                effect.fillMaxWidth().onKeyEvent {
                    if (!active || current != null || !it.isCtrlPressed || it.type != KeyEventType.KeyDown) {
                        return@onKeyEvent false
                    }
                    val delta = when (it.key) {
                        Key.DirectionUp -> -count
                        Key.DirectionDown -> count
                        Key.DirectionLeft -> if (rtl) 1 else -1
                        Key.DirectionRight -> if (rtl) -1 else 1
                        else -> return@onKeyEvent false
                    }
                    if (index + delta !in keys.indices) return@onKeyEvent false
                    move(index, index + delta)
                    true
                }.focusable(active),
            ) {
                itemContent(items[original], held)
            }
        }
    }
}
