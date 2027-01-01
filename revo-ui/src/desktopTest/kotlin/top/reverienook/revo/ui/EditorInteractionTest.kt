// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import java.awt.event.KeyEvent as NativeKey
import kotlin.test.*

@OptIn(ExperimentalComposeUiApi::class, InternalComposeUiApi::class)
class EditorInteractionTest {
    private fun checkScene(content: @Composable () -> Unit, test: ImageComposeScene.() -> Unit) {
        val scene = ImageComposeScene(300, 440) {
            val defaults = LocalViewConfiguration.current
            val fastPress = remember {
                object : ViewConfiguration by defaults { override val longPressTimeoutMillis = 40L }
            }
            CompositionLocalProvider(LocalViewConfiguration provides fastPress) {
                RevoTheme(RevoStyle(motion = RevoMotion.Off)) { Column { content() } }
            }
        }
        try {
            scene.settle()
            scene.test()
        } finally {
            scene.close()
        }
    }

    private fun ImageComposeScene.settle() = repeat(6) { render().close() }

    private fun ImageComposeScene.pointer(event: PointerEventType, x: Int, y: Int) {
        sendPointerEvent(event, Offset(x.toFloat(), y.toFloat()), type = PointerType.Touch)
        settle()
    }

    private fun ImageComposeScene.tap(x: Int, y: Int) {
        pointer(PointerEventType.Press, x, y)
        pointer(PointerEventType.Release, x, y)
    }

    private fun ImageComposeScene.key(key: Key) {
        sendKeyEvent(KeyEvent(key, KeyEventType.KeyDown))
        sendKeyEvent(KeyEvent(key, KeyEventType.KeyUp))
        settle()
    }

    private fun ImageComposeScene.typeLetter(letter: Char) {
        val native = NativeKey(java.awt.Canvas(), NativeKey.KEY_TYPED, 0, 0, NativeKey.VK_UNDEFINED, letter)
        sendKeyEvent(KeyEvent(Key.Unknown, KeyEventType.Unknown, letter.code, nativeEvent = native))
        settle()
    }

    @Test
    fun swatchHoverOnlyChangesTheEdgeAndLeavesTheSampleUnmodified() {
        val color = Color(0xFF377047)
        checkScene({
            RevoColorGrid(listOf(color, color), 1, {}, columns = 2)
        }) {
            fun sample(x: Int) = render().use { it.toComposeImageBitmap().toPixelMap()[x, 12] }
            val edge = sample(4)
            sendPointerEvent(PointerEventType.Move, Offset(72f, 12f), type = PointerType.Mouse)
            settle()
            assertNotEquals(edge, sample(4))
            assertEquals(color, sample(72))
            assertEquals(color, sample(220))
            sendPointerEvent(PointerEventType.Move, Offset(72f, 80f), type = PointerType.Mouse)
            settle()
            assertEquals(edge, sample(4))
        }
    }

    @Test
    fun activeGradientHandleStaysAlignedWithTheRampInBothDirections() {
        for (direction in LayoutDirection.entries) {
            val stops = ramp.insertStop(0.25f)
            var accent = Color.Unspecified
            checkScene({
                accent = RevoTheme.colors.accent
                CompositionLocalProvider(LocalLayoutDirection provides direction) {
                    RevoGradientEditor(stops, {}, 1, {})
                }
            }) {
                render().use {
                    val pixels = it.toComposeImageBitmap().toPixelMap()
                    val x = if (direction == LayoutDirection.Ltr) 80 else 220
                    assertEquals(accent.toArgb(), pixels[x, 34].toArgb())
                    assertNotEquals(accent.toArgb(), pixels[300 - x, 34].toArgb())
                    assertEquals(stops[1].color.toArgb(), pixels[x, 46].toArgb())
                }
            }
        }
    }

    @Test
    fun transparentIsSelectableAndEmptySlotsUseASeparateAction() {
        var pick = -1
        var empty = -1
        var held = -1
        checkScene({
            RevoColorGrid(
                listOf(null, Color.Transparent, Color.Cyan), pick, { pick = it }, columns = 3,
                onEmptyClick = { empty = it }, onLongPress = { held = it },
            )
        }) {
            tap(50, 17)
            assertEquals(0, empty)
            assertEquals(-1, pick)
            tap(150, 17)
            assertEquals(1, pick)
            pointer(PointerEventType.Press, 250, 17)
            Thread.sleep(80)
            pointer(PointerEventType.Release, 250, 17)
            assertEquals(2, held)
            assertEquals(1, pick)
        }
    }

    @Test
    fun searchingAndNavigatingDuplicatesRetainsOriginalIndices() {
        val options = listOf("Sky", "Day", "Night", "Day")
        assertEquals(listOf(1, 3), matchingOptions(options, " DA "))
        var choice = 0
        checkScene({
            RevoSearchableSelect(
                options, choice, { choice = it }, "Find", "Clear", "Empty",
                groupLabel = { if (it < 2) "One" else "Two" },
            )
        }) {
            tap(60, 22)
            typeLetter('d')
            key(Key.DirectionDown)
            key(Key.Enter)
            assertEquals(3, choice)
        }
    }

    @Test
    fun filteringToOneOrZeroResultsKeepsTheSearchFieldInPlaceAboveTheTrigger() {
        val options = List(15) { "Layer $it" } + "Blue"
        var choice = 0
        checkScene({
            Spacer(Modifier.height(360.dp))
            RevoSearchableSelect(options, choice, { choice = it }, "Find", "Clear", "No results")
        }) {
            fun menuTop() = render().use {
                val pixels = it.toComposeImageBitmap().toPixelMap()
                (0 until 360).firstOrNull { y -> pixels[90, y].alpha > 0.8f }
            }
            tap(60, 374)
            val opened = assertNotNull(menuTop())
            typeLetter('b')
            assertEquals(opened, menuTop())
            typeLetter('z')
            assertEquals(opened, menuTop())
            key(Key.Escape)
            assertEquals(opened, menuTop())
            typeLetter('b')
            key(Key.Enter)
            assertEquals(15, choice)
        }
    }

    @Test
    fun shortWindowKeepsSearchFocusedAndTheGroupedResultTappable() {
        val options = listOf("Blue", "Teal", "Amber", "Rose")
        var choice = 0
        var available by mutableIntStateOf(420)
        val scene = ImageComposeScene(600, 420) {
            val host = LocalWindowInfo.current
            // Simulate a host whose visible area shrinks while the popup window stays full-sized.
            val window = remember(host) {
                object : WindowInfo by host {
                    override val containerSize get() = IntSize(600, available)
                }
            }
            CompositionLocalProvider(LocalWindowInfo provides window) {
                RevoTheme(RevoStyle(motion = RevoMotion.Off)) {
                    RevoSearchableSelect(
                        options, choice, { choice = it }, "Find", "Clear", "Empty",
                        groupLabel = { if (it < 2) "Cool" else "Warm" },
                    )
                }
            }
        }
        try {
            with(scene) {
                settle()
                tap(60, 18)
                // A landscape keyboard can leave just 97 dp between the status bar and IME.
                Snapshot.withMutableSnapshot { available = 97 }
                settle()
                typeLetter('o')
                tap(340, 65)
                assertEquals(3, choice)
                tap(60, 18)
                typeLetter('t')
                Snapshot.withMutableSnapshot { available = 420 }
                settle()
                key(Key.Enter)
                assertEquals(1, choice)
            }
        } finally {
            scene.close()
        }
    }

    @Test
    fun keyboardNavigationScrollsDistantMatchesIntoTheVisibleList() {
        val options = List(40) { "Layer $it" }
        val rendered = mutableSetOf<Int>()
        var choice = 0
        checkScene({
            RevoSearchableSelect(
                options, choice, { choice = it }, "Find", "Clear", "Empty",
                groupLabel = { rendered += it; "Group ${it / 5}" },
            )
        }) {
            tap(60, 22)
            assertFalse(25 in rendered)
            repeat(25) { key(Key.DirectionDown) }
            assertTrue(25 in rendered, "Only rows $rendered were laid out")
            rendered.clear()
            repeat(18) { key(Key.DirectionUp) }
            assertTrue(7 in rendered, "Did not scroll back to row 7: $rendered")
            key(Key.Enter)
            assertEquals(7, choice)
        }
    }

    @Test
    fun swipeRevealsOnlyAndTappingAnActionClosesItOnce() {
        var side by mutableStateOf(RevoSwipeSide.Closed)
        var clicks = 0
        checkScene({
            RevoSwipeAction(
                side, { side = it },
                start = RevoSwipeOption("Star") { clicks++ },
                end = RevoSwipeOption("Delete", destructive = true) { clicks += 10 },
            ) { Spacer(Modifier.height(50.dp)) }
        }) {
            pointer(PointerEventType.Press, 250, 25)
            pointer(PointerEventType.Move, 200, 25)
            pointer(PointerEventType.Move, 80, 25)
            pointer(PointerEventType.Release, 80, 25)
            assertEquals(RevoSwipeSide.End, side)
            assertEquals(0, clicks)
            tap(260, 25)
            assertEquals(10, clicks)
            assertEquals(RevoSwipeSide.Closed, side)
            Snapshot.withMutableSnapshot { side = RevoSwipeSide.Start }
            settle()
            tap(140, 25)
            assertEquals(RevoSwipeSide.Closed, side)
            assertEquals(10, clicks)
        }
    }

    @Test
    fun drawerTilesHaveSeparateTargetsAndMirrorInRtl() {
        for (direction in LayoutDirection.entries) {
            var side by mutableStateOf(RevoSwipeSide.End)
            val events = mutableListOf<Int>()
            checkScene({
                CompositionLocalProvider(LocalLayoutDirection provides direction) {
                    RevoSwipeAction(
                        side, { side = it }, start = emptyList(),
                        end = List(3) { i -> RevoSwipeOption("Item $i", icon = {}) { events += i } },
                    ) { Spacer(Modifier.height(48.dp)) }
                }
            }) {
                for (i in 0..2) {
                    Snapshot.withMutableSnapshot { side = RevoSwipeSide.End }
                    settle()
                    val x = 300 - 132 + 22 + 44 * i
                    tap(if (direction == LayoutDirection.Ltr) x else 300 - x, 24)
                    assertEquals(RevoSwipeSide.Closed, side)
                }
                assertEquals(listOf(0, 1, 2), events)
            }
        }
    }

    @Test
    fun compactPaletteUsesTwoRowsAndFillerDoesNotSelectAColor() {
        var height = 0
        var chosen = -1
        checkScene({
            RevoColorGrid(
                List(9) { Color.Cyan }, -1, { chosen = it },
                Modifier.onSizeChanged { height = it.height },
            )
        }) {
            assertEquals(4 + 16 + 3 + 16 + 4, height)
            tap(22, 31)
            assertEquals(8, chosen)
            tap(180, 31)
            assertEquals(8, chosen)
        }
    }

    @Test
    fun everyPreviewIsExactlyOneRemoveAndInsert() {
        val original = (0..7).toList()
        for (from in original) for (to in original) {
            val expected = original.toMutableList()
            expected.add(to, expected.removeAt(from))
            assertEquals(expected, original.map { reorderSource(it, from, to) })
        }
    }

    @Test
    fun reorderingCommitsOnceOnReleaseAndCancelsWhenDisabled() {
        val moves = mutableListOf<Pair<Int, Int>>()
        var enabled by mutableStateOf(true)
        val values = mutableStateListOf("A", "B", "C", "D")
        val state = LazyGridState()
        checkScene({
            RevoReorderable(
                values, key = { it }, columns = 2, state = state, enabled = enabled,
                onMove = { from, to ->
                    moves.add(from to to)
                    values.add(to, values.removeAt(from))
                },
            ) { _, _ -> Spacer(Modifier.height(50.dp)) }
        }) {
            fun startDrag() {
                pointer(PointerEventType.Press, 70, 25)
                Thread.sleep(80)
                settle()
                pointer(PointerEventType.Move, 220, 75)
                assertEquals(listOf("B", "C", "D", "A"), state.layoutInfo.visibleItemsInfo.map { it.key })
                assertTrue(moves.isEmpty())
            }
            startDrag()
            Snapshot.withMutableSnapshot { enabled = false }
            settle()
            pointer(PointerEventType.Release, 220, 75)
            assertTrue(moves.isEmpty())
            Snapshot.withMutableSnapshot { enabled = true }
            settle()
            startDrag()
            pointer(PointerEventType.Release, 220, 75)
            assertEquals(listOf(0 to 3), moves)
            assertEquals(listOf("B", "C", "D", "A"), values.toList())
        }
    }

    @Test
    fun longPressNearBottomScrollsWhileHoldingAndDropsPastInitialViewport() {
        val state = LazyGridState()
        var destination = -1
        checkScene({
            RevoReorderable(
                (0..24).toList(), key = { it }, state = state, modifier = Modifier.height(150.dp),
                onMove = { _, to -> destination = to },
            ) { _, _ -> Spacer(Modifier.height(44.dp)) }
        }) {
            pointer(PointerEventType.Press, 70, 20)
            Thread.sleep(80)
            settle()
            pointer(PointerEventType.Move, 70, 142)
            val time = System.nanoTime()
            repeat(24) { render(time + it * 16_000_000L).close() }
            assertTrue(state.firstVisibleItemIndex > 0)
            assertEquals(-1, destination)
            pointer(PointerEventType.Release, 70, 142)
            assertTrue(destination > 2, "Dropped at $destination")
        }
    }

    @Test
    fun keycapWrapsLongChordsAndDisplaysAnEmptyRecordingState() {
        var recording by mutableStateOf(false)
        var height = 0
        checkScene({
            RevoKeycap(
                if (recording) emptyList() else listOf("Ctrl", "Shift", "Alt", "S"),
                Modifier.width(100.dp).onSizeChanged { height = it.height },
                recording, "…",
            )
        }) {
            val chordHeight = height
            Snapshot.withMutableSnapshot { recording = true }
            settle()
            assertTrue(height > 0 && height < chordHeight)
        }
    }

    private val ramp = listOf(RevoGradientStop(0f, Color.Black), RevoGradientStop(1f, Color.White))

    @Test
    fun gradientRejectsInvalidPositionsAndKeepsEndpoints() {
        assertFalse(ramp.reversed().validGradient())
        assertFalse(ramp.insertStop(0.5f).map { it.copy(position = Float.NaN) }.validGradient())
        assertSame(ramp, ramp.insertStop(-1f))
        assertSame(ramp, ramp.moveStop(0, 0.2f))
        val mid = ramp.insertStop(0.5f)
        assertEquals(0.5f, mid[1].color.red, 0.004f)
        assertTrue(mid.moveStop(1, 1.1f).validGradient())
        assertSame(mid, mid.moveStop(1, Float.NaN))
        assertSame(mid, mid.insertStop(0.5f))
    }

    @Test
    fun gradientInsertsMovesAndRemovesTheSameStop() {
        var stops by mutableStateOf(ramp)
        var selected by mutableIntStateOf(0)
        checkScene({
            RevoGradientEditor(stops, { stops = it }, selected, { selected = it })
        }) {
            tap(150, 20)
            assertEquals(1, selected)
            assertEquals(3, stops.size)
            pointer(PointerEventType.Press, 150, 46)
            pointer(PointerEventType.Move, 220, 46)
            pointer(PointerEventType.Release, 220, 46)
            assertEquals(0.75f, stops[1].position)
            tap(220, 46)
            tap(220, 46)
            assertEquals(ramp, stops)
            assertEquals(0, selected)
        }
    }

    @Test
    fun compareSliderClipsBothSlotsAndMirrorsTouchInput() {
        for (direction in LayoutDirection.entries) {
            var split by mutableFloatStateOf(Float.NaN)
            checkScene({
                CompositionLocalProvider(LocalLayoutDirection provides direction) {
                    RevoCompareSlider(
                        split, { split = it },
                        before = { Box(Modifier.fillMaxSize().background(Color.Red)) },
                        after = { Box(Modifier.fillMaxSize().background(Color.Blue)) },
                    )
                }
            }) {
                val rtl = direction == LayoutDirection.Rtl
                tap(75, 50)
                assertEquals(if (rtl) 0.75f else 0.25f, split)
                render().use {
                    val pixels = it.toComposeImageBitmap().toPixelMap()
                    assertEquals(if (rtl) Color.Blue else Color.Red, pixels[15, 22])
                    assertEquals(if (rtl) Color.Red else Color.Blue, pixels[120, 22])
                }
                pointer(PointerEventType.Press, 75, 50)
                pointer(PointerEventType.Move, 125, 50)
                pointer(PointerEventType.Move, 225, 50)
                pointer(PointerEventType.Release, 225, 50)
                assertEquals(if (rtl) 0.25f else 0.75f, split)
            }
        }
    }
}
