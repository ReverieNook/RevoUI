// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class CatalogInteractionTest {
    private fun scene(
        width: Int,
        height: Int,
        direction: LayoutDirection = LayoutDirection.Ltr,
        content: @Composable () -> Unit,
    ) = ImageComposeScene(width, height) {
        RevoTheme(RevoStyle(motion = RevoMotion.Off)) {
            CompositionLocalProvider(LocalLayoutDirection provides direction, content = content)
        }
    }

    private fun ImageComposeScene.pointer(type: PointerEventType, x: Int, y: Int) {
        sendPointerEvent(type, Offset(x.toFloat(), y.toFloat()), type = PointerType.Touch)
        render().close()
    }

    private fun ImageComposeScene.tap(x: Int, y: Int = 22) {
        pointer(PointerEventType.Press, x, y)
        pointer(PointerEventType.Release, x, y)
    }

    @Test
    fun ratingScrubsOutsideTheRowAndYieldsToVerticalScrolling() {
        for (direction in LayoutDirection.entries) {
            val values = mutableListOf<Int>()
            var rating by mutableIntStateOf(0)
            var scroll = 0
            val scene = scene(220, 96, direction) {
                val state = rememberScrollState()
                scroll = state.value
                Column(Modifier.verticalScroll(state)) {
                    RevoRatingBar(rating, { rating = it; values.add(it) })
                    Spacer(Modifier.height(220.dp))
                }
            }
            fun x(point: Int) = if (direction == LayoutDirection.Ltr) point else 220 - point
            try {
                scene.render().close()
                scene.tap(x(60))
                scene.tap(x(60))
                scene.pointer(PointerEventType.Press, x(22), 22)
                scene.pointer(PointerEventType.Move, x(110), 24)
                scene.pointer(PointerEventType.Move, x(250), 80)
                scene.pointer(PointerEventType.Release, x(250), 80)
                assertEquals(listOf(2, 0, 3, 5), values)
                scene.pointer(PointerEventType.Press, x(60), 34)
                scene.pointer(PointerEventType.Move, x(61), 3)
                scene.pointer(PointerEventType.Move, x(62), -38)
                scene.pointer(PointerEventType.Release, x(62), -38)
                assertTrue(scroll > 0, "Parent failed to scroll in $direction")
                assertEquals(listOf(2, 0, 3, 5), values)
            } finally {
                scene.close()
            }
        }
    }

    @Test
    fun splitActionsHaveIndependentHitAreasAndRespectDisabledState() {
        var main = 0
        var menus = 0
        var enabled by mutableStateOf(true)
        val scene = scene(200, 56) {
            RevoSplitButton({ main++ }, "More", false, { menus++ }, Modifier.fillMaxWidth(), enabled) {
                Text("Export")
            }
        }
        try {
            scene.render().close()
            scene.tap(78)
            assertEquals(1, main)
            assertEquals(0, menus)
            scene.tap(176)
            enabled = false
            scene.render().close()
            scene.tap(78)
            scene.tap(176)
            assertEquals(1, main)
            assertEquals(1, menus)
        } finally {
            scene.close()
        }
    }

    @Test
    fun compactPaginationKeepsTheEndsDisabledAndMirrorsTheArrows() {
        for (direction in LayoutDirection.entries) {
            var page by mutableIntStateOf(0)
            val visits = mutableListOf<Int>()
            val scene = scene(220, 44, direction) {
                RevoPagination(page, 4, { visits.add(it); page = it }, "Previous", "Next")
            }
            fun tap(x: Int) = scene.tap(if (direction == LayoutDirection.Ltr) x else 220 - x)
            try {
                scene.render().close()
                tap(22)
                tap(154)
                tap(198)
                tap(198)
                tap(22)
                tap(66)
                assertEquals(listOf(2, 3, 2, 1), visits)
            } finally {
                scene.close()
            }
        }
    }

    @Test
    fun breadcrumbsOnlyNavigateToAncestors() {
        val visited = mutableListOf<Int>()
        val scene = scene(260, 64) {
            RevoBreadcrumbs(listOf("A", "B", "C"), { visited.add(it) }, "Parents")
        }
        try {
            scene.render().close()
            scene.tap(22)
            scene.tap(80)
            scene.tap(127)
            assertEquals(listOf(0, 1), visited)
        } finally {
            scene.close()
        }
    }

    @Test
    fun avatarOverflowTracksActualSpaceAfterResizing() {
        var width by mutableIntStateOf(100)
        var hidden = 0
        val scene = scene(220, 64) {
            RevoAvatarGroup(8, Modifier.width(width.dp), size = 40.dp, overflow = { hidden = it }) {
                RevoAvatar(it.toString())
            }
        }
        try {
            scene.render().close()
            assertEquals(6, hidden)
            width = 160
            scene.render().close()
            assertEquals(4, hidden)
        } finally {
            scene.close()
        }
    }

    @Test
    fun overlappingAvatarsLeaveSpaceForInitialsInBothDirections() {
        for (direction in LayoutDirection.entries) {
            val scene = scene(77, 44, direction) {
                RevoAvatarGroup(2) { RevoAvatar("RN") }
            }
            try {
                scene.render().use { image ->
                    val pixels = image.toComposeImageBitmap().toPixelMap()
                    fun x(offset: Int) = if (direction == LayoutDirection.Ltr) offset else 76 - offset
                    val ink = (0..30).filter { i ->
                        (14..29).any { y ->
                            val pixel = pixels[x(i), y]
                            pixel.alpha > 0.9f && pixel.luminance() < 0.3f
                        }
                    }
                    assertTrue(ink.size > 8)
                    assertTrue(ink.first() >= 2 && ink.last() <= 29, "$direction $ink")
                    assertTrue(pixels[x(32), 22].alpha < 0.1f)
                }
            } finally {
                scene.close()
            }
        }
    }

    @Test
    fun togglingAFilterDoesNotMoveItsNeighbors() {
        var active by mutableStateOf(false)
        var width = 0
        val scene = scene(220, 64) {
            RevoFilterChip("Blue", active, { active = it }, Modifier.onSizeChanged { width = it.width })
        }
        try {
            scene.render().close()
            val initial = width
            scene.tap(width / 2)
            assertTrue(active)
            assertEquals(initial, width)
        } finally {
            scene.close()
        }
    }
}
