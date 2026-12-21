// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class SceneControlsTest {
    @Test
    fun rangeHandlesAdjustIndependentlyAndMirrorInRtl() {
        for (direction in LayoutDirection.entries) {
            var range by mutableStateOf(20f..80f)
            var commits = 0
            val scene = ImageComposeScene(240, 48) {
                RevoTheme(RevoStyle(motion = RevoMotion.Off)) {
                    CompositionLocalProvider(LocalLayoutDirection provides direction) {
                        RevoRangeSlider(
                            range, { range = it }, valueRange = 0f..100f,
                            onValueChangeFinished = { commits++ },
                        )
                    }
                }
            }
            try {
                scene.render().close()
                fun drag(start: Float, end: Float) {
                    fun point(x: Float) = Offset(if (direction == LayoutDirection.Ltr) x else 240f - x, 24f)
                    scene.sendPointerEvent(PointerEventType.Press, point(start))
                    for (i in 1..5) {
                        scene.sendPointerEvent(PointerEventType.Move, point(start + (end - start) * i / 5f))
                        scene.render().close()
                    }
                    scene.sendPointerEvent(PointerEventType.Release, point(end))
                    scene.render().close()
                }
                drag(52f, 104f)
                val first = range.start
                assertTrue(first in 31f..49f, "start: $range in $direction")
                assertEquals(80f, range.endInclusive, 0.01f)
                drag(188f, 145f)
                assertEquals(first, range.start, 0.01f)
                assertTrue(range.endInclusive in 52f..72f, "end: $range in $direction")
                assertEquals(2, commits)
            } finally {
                scene.close()
            }
        }
    }

    @Test
    fun mouseDragAdvancesOnePageAndFilteringClampsThePage() {
        for (direction in LayoutDirection.entries) {
            var pages by mutableStateOf(listOf(1, 2, 3))
            lateinit var pager: PagerState
            val scene = ImageComposeScene(240, 125) {
                RevoTheme(RevoStyle(motion = RevoMotion.Off)) {
                    CompositionLocalProvider(LocalLayoutDirection provides direction) {
                        pager = rememberPagerState { pages.size }
                        RevoCarousel(pager, key = { pages[it] }) {
                            Box(Modifier.fillMaxSize())
                        }
                    }
                }
            }
            try {
                fun mouse(type: PointerEventType, x: Float) {
                    val local = if (direction == LayoutDirection.Ltr) x else 240f - x
                    scene.sendPointerEvent(type, Offset(local, 60f), type = PointerType.Mouse)
                    scene.render().close()
                }
                scene.render().close()
                mouse(PointerEventType.Press, 210f)
                mouse(PointerEventType.Move, 160f)
                mouse(PointerEventType.Move, 50f)
                mouse(PointerEventType.Release, 50f)
                scene.render().close()
                assertEquals(1, pager.currentPage, "drag in $direction")
                // Apply the new page keys, then let the pager remeasure its current page.
                pages = listOf(3)
                repeat(2) { scene.render().close() }
                assertEquals(0, pager.currentPage)
                pages = emptyList()
                repeat(2) { scene.render().close() }
                assertEquals(0, pager.pageCount)
            } finally {
                scene.close()
            }
        }
    }

    @Test
    fun tabsAndToggleButtonsExposeSeparateClickTargets() {
        var selected = 0
        var clicks = 0
        val scene = ImageComposeScene(320, 48) {
            RevoTheme(RevoStyle(motion = RevoMotion.Off)) {
                Row {
                    RevoIconToggleButton("Star", false, { clicks++ }) {}
                    RevoIconToggleButton("Disabled", false, { clicks++ }, enabled = false) {}
                    RevoTabRow(listOf("All", "Starred"), selected, { selected = it })
                }
            }
        }
        try {
            scene.render().close()
            for (x in listOf(24f, 72f, 255f)) {
                scene.sendPointerEvent(PointerEventType.Press, Offset(x, 24f))
                scene.sendPointerEvent(PointerEventType.Release, Offset(x, 24f))
                scene.render().close()
            }
            assertEquals(1, clicks)
            assertEquals(1, selected)
        } finally {
            scene.close()
        }
    }
}
