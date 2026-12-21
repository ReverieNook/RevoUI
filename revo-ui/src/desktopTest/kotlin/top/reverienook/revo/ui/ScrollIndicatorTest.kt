// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class ScrollIndicatorTest {
    @Test
    fun listTracksTheGrabPointAndUsesOnlyTheLatestMove() = checkDrag(grid = false)

    @Test
    fun gridTracksTheGrabPointAndUsesOnlyTheLatestMove() = checkDrag(grid = true)

    private fun checkDrag(grid: Boolean) {
        val listState = LazyListState()
        val gridState = LazyGridState()
        fun position() = if (grid) {
            gridState.firstVisibleItemIndex / 2 * 40 + gridState.firstVisibleItemScrollOffset
        } else {
            listState.firstVisibleItemIndex * 40 + listState.firstVisibleItemScrollOffset
        }
        val scene = ImageComposeScene(240, 192) {
            RevoTheme {
                Box(Modifier.fillMaxSize()) {
                    if (grid) {
                        LazyVerticalGrid(GridCells.Fixed(2), Modifier.fillMaxSize(), state = gridState) {
                            items(240) { Box(Modifier.height(40.dp)) }
                        }
                        RevoTopRightScrollIndicator(gridState, trackLength = 128.dp, alwaysVisible = true)
                    } else {
                        LazyColumn(Modifier.fillMaxSize(), state = listState) {
                            items(120) { Box(Modifier.height(40.dp)) }
                        }
                        RevoTopRightScrollIndicator(listState, trackLength = 128.dp, alwaysVisible = true)
                    }
                }
            }
        }
        try {
            var index = 0L
            fun frame() = scene.render(++index * 16_000_000L).close()
            fun send(type: PointerEventType, y: Float, x: Float = 230f) {
                scene.sendPointerEvent(type, Offset(x, y), type = PointerType.Touch)
            }
            repeat(4) { frame() }
            // 轨道行程 96 px，内容行程 4608 px，抓在滑块中心以下 10 px
            send(PointerEventType.Press, 40f)
            send(PointerEventType.Release, 40f)
            repeat(3) { frame() }
            assertEquals(0, position())

            send(PointerEventType.Press, 40f)
            repeat(4) { send(PointerEventType.Move, 40f + (it + 1) * 0.25f) }
            assertEquals(0, position())
            frame()
            assertEquals(48, position())
            send(PointerEventType.Move, 94f)
            send(PointerEventType.Move, 43f, x = 120f)
            assertEquals(48, position())
            frame()
            assertEquals(144, position())

            // 末次移动和抬起之间没有渲染帧，也必须落实到最终位置
            send(PointerEventType.Move, 86f)
            send(PointerEventType.Release, 86f)
            repeat(3) { frame() }
            assertEquals(46 * 48, position())
            assertFalse(if (grid) gridState.isScrollInProgress else listState.isScrollInProgress)
        } finally {
            scene.close()
        }
    }

    @Test
    fun grabbingTheThumbInterruptsAnAnimatedTrackTap() {
        val state = ScrollState(0)
        val scene = ImageComposeScene(240, 192) {
            RevoTheme {
                Box(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize().verticalScroll(state)) { Box(Modifier.height(1152.dp)) }
                    RevoTopRightScrollIndicator(state, trackLength = 128.dp, alwaysVisible = true)
                }
            }
        }
        try {
            var index = 0L
            fun frame() = scene.render(++index * 16_000_000L).close()
            fun send(type: PointerEventType, y: Float) = scene.sendPointerEvent(type, Offset(230f, y))
            repeat(4) { frame() }
            send(PointerEventType.Press, 140f)
            send(PointerEventType.Release, 140f)
            repeat(5) { frame() }
            val initial = state.value
            assertTrue(initial in 1 until state.maxValue)
            val grabY = 18f + initial / 10f
            send(PointerEventType.Press, grabY)
            repeat(4) { frame() }
            assertEquals(initial, state.value)
            send(PointerEventType.Move, grabY + 2f)
            send(PointerEventType.Release, grabY + 2f)
            repeat(20) { frame() }
            assertEquals(initial + 20, state.value)
            assertFalse(state.isScrollInProgress)
        } finally {
            scene.close()
        }
    }

    @Test
    fun hoveringTheTrackWidensItWithoutScrolling() {
        val state = ScrollState(0)
        val scene = ImageComposeScene(200, 180) {
            RevoTheme(RevoStyle(motion = RevoMotion.Off)) {
                Box(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize().verticalScroll(state)) { Box(Modifier.height(800.dp)) }
                    RevoTopRightScrollIndicator(state, trackLength = 128.dp, alwaysVisible = true)
                }
            }
        }
        try {
            var index = 0L
            fun frame() = scene.render(++index * 16_000_000L).use { it.toComposeImageBitmap().toPixelMap() }
            repeat(5) { frame() }
            val rest = frame()[186, 30]
            scene.sendPointerEvent(PointerEventType.Move, Offset(190f, 95f), type = PointerType.Mouse)
            repeat(6) { frame() }
            assertTrue(frame()[186, 30].alpha > rest.alpha)
            assertEquals(0, state.value)
            scene.sendPointerEvent(PointerEventType.Move, Offset(50f, 95f), type = PointerType.Mouse)
            repeat(6) { frame() }
            assertEquals(rest, frame()[186, 30])
        } finally {
            scene.close()
        }
    }

    @Test
    fun pinnedThumbGlowsOutsideItsTrackAndSupportsTapAndDrag() {
        lateinit var state: ScrollState
        var pinned by mutableStateOf(true)
        var overflow by mutableStateOf(true)
        val scene = ImageComposeScene(200, 180) {
            RevoTheme(RevoStyle(motion = RevoMotion.Off)) {
                state = rememberScrollState()
                Box(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize().verticalScroll(state)) {
                        Box(Modifier.height(if (overflow) 800.dp else 100.dp))
                    }
                    RevoTopRightScrollIndicator(state, trackLength = 128.dp, alwaysVisible = pinned)
                }
            }
        }
        try {
            var index = 0L
            fun frame() = scene.render(++index * 16_000_000L).use { it.toComposeImageBitmap().toPixelMap() }
            repeat(4) { frame() }
            val start = frame()
            assertTrue(start[190, 30].alpha > 0.95f)
            assertTrue(start[184, 30].alpha > start[178, 30].alpha)
            assertTrue(start[190, 118].alpha < 0.2f)
            fun send(type: PointerEventType, y: Float) {
                scene.sendPointerEvent(type, Offset(190f, y))
                frame()
            }
            send(PointerEventType.Press, 140f)
            send(PointerEventType.Release, 140f)
            repeat(5) { frame() }
            assertEquals(state.maxValue, state.value)
            assertTrue(frame()[190, 125].alpha > 0.95f)
            send(PointerEventType.Press, 125f)
            send(PointerEventType.Move, 80f)
            send(PointerEventType.Move, 15f)
            send(PointerEventType.Release, 15f)
            repeat(5) { frame() }
            assertEquals(0, state.value)
            pinned = false
            repeat(3) { frame() }
            assertEquals(0f, frame()[190, 30].alpha)
            pinned = true
            overflow = false
            repeat(4) { frame() }
            assertEquals(0f, frame()[190, 30].alpha)
        } finally {
            scene.close()
        }
    }
}
