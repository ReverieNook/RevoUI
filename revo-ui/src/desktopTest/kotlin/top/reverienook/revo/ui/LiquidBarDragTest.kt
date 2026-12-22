// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class LiquidBarDragTest {
    private enum class Bar(val lastIndex: Int) { Text(2), Icons(3), Dock(2) }

    private fun checkGesture(
        bar: Bar,
        expected: List<Int>,
        points: List<Offset>,
        expectScroll: Boolean = false,
    ) {
        for (direction in LayoutDirection.entries) for (motion in RevoMotion.entries) {
            var selected by mutableIntStateOf(0)
            val commits = mutableListOf<Int>()
            val select: (Int) -> Unit = { selected = it; commits += it }
            lateinit var scroll: ScrollState
            val scene = ImageComposeScene(306, 320) {
                RevoTheme(RevoStyle(motion = motion)) {
                    CompositionLocalProvider(LocalLayoutDirection provides direction) {
                        scroll = rememberScrollState()
                        Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
                            Spacer(Modifier.height(130.dp))
                            when (bar) {
                                Bar.Dock -> RevoNavigationBar {
                                    repeat(3) { i ->
                                        RevoNavigationBarItem(selected == i, { select(i) }, i.toString()) {}
                                    }
                                }
                                Bar.Text -> RevoSegmentedBar(listOf("One", "Two", "Three"), selected, select)
                                Bar.Icons -> RevoIconSegmentedBar(
                                    listOf("Wheel", "Square", "Palettes", "Sliders"), selected, select,
                                    modifier = Modifier.height(32.dp), iconSize = 17.dp,
                                ) { _, _ -> }
                            }
                            Spacer(Modifier.height(600.dp))
                        }
                    }
                }
            }
            try {
                // Use the same clock for drawing and velocity tracking, even on a fast test worker.
                var timeMillis = 0L
                fun render() {
                    timeMillis += 16L
                    scene.render(timeMillis * 1_000_000L).close()
                }
                repeat(4) { render() }
                val message = "$bar $direction $motion"
                points.forEachIndexed { index, point ->
                    val type = when (index) {
                        0 -> PointerEventType.Press
                        points.lastIndex -> PointerEventType.Release
                        else -> PointerEventType.Move
                    }
                    val x = if (direction == LayoutDirection.Ltr) point.x else 306f - point.x
                    scene.sendPointerEvent(type, Offset(x, point.y), timeMillis = timeMillis, type = PointerType.Touch)
                    render()
                    if (index < points.lastIndex) assertTrue(commits.isEmpty(), message)
                }
                repeat(12) { render() }
                assertEquals(expected, commits, message)
                if (expectScroll) assertTrue(scroll.value > 0, message) else assertEquals(0, scroll.value, message)
            } finally {
                scene.close()
            }
        }
    }

    @Test
    fun fiveIconsLiftPreviewAndSettleWithoutSelectingDuringDrag() {
        for (motion in RevoMotion.entries) {
            var selected by mutableIntStateOf(2)
            val scene = ImageComposeScene(306, 36) {
                RevoTheme(RevoStyle(motion = motion, primary = Color.Red)) {
                    RevoIconSegmentedBar(List(5) { it.toString() }, selected, { selected = it }) { _, tint ->
                        Box(Modifier.fillMaxSize().background(tint))
                    }
                }
            }
            try {
                var frames = 0L
                fun frame() = scene.render(++frames * 16_000_000L)
                fun height() = frame().use { image ->
                    val pixels = image.toComposeImageBitmap().toPixelMap()
                    (0 until pixels.height).count { y ->
                        val c = pixels[153, y]
                        c.red - c.green > 0.08f
                    }
                }
                fun touch(type: PointerEventType, x: Float) {
                    scene.sendPointerEvent(type, Offset(x, 18f), timeMillis = frames * 16, type = PointerType.Touch)
                }
                repeat(4) { frame().close() }
                val rest = height()
                touch(PointerEventType.Press, 153f)
                val held = List(20) { height() }
                if (motion == RevoMotion.Off) assertTrue(held.all { it == rest })
                else assertTrue(held.max() > rest, "$motion $held")
                touch(PointerEventType.Move, 273f)
                repeat(35) { frame().close() }
                assertEquals(2, selected)
                frame().use {
                    val pixels = it.toComposeImageBitmap().toPixelMap()
                    assertEquals(Color.Red, pixels[273, 18])
                    assertTrue(pixels[153, 18] != Color.Red)
                }
                touch(PointerEventType.Release, 273f)
                repeat(60) { frame().close() }
                assertEquals(4, selected)
                selected = 2
                repeat(60) { frame().close() }
                assertEquals(rest, height())
            } finally {
                scene.close()
            }
        }
    }

    @Test
    fun crossingSlotsDoesNotRecomposeOrRemeasureTheirIcons() {
        var compositions = 0
        var measures = 0
        val scene = ImageComposeScene(306, 48) {
            RevoTheme {
                RevoNavigationBar {
                    repeat(3) { i ->
                        RevoNavigationBarItem(i == 0, {}, i.toString()) {
                            val tint = LocalContentColor.current
                            SideEffect { if (tint.alpha > 0f) compositions++ }
                            Box(Modifier.layout { measurable, constraints ->
                                measures++
                                val placeable = measurable.measure(constraints)
                                layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                            })
                        }
                    }
                }
            }
        }
        try {
            var frames = 0L
            fun render() = scene.render(++frames * 16_000_000L).close()
            repeat(4) { render() }
            scene.sendPointerEvent(PointerEventType.Press, Offset(53f, 24f), type = PointerType.Touch)
            repeat(3) { render() }
            val before = compositions to measures
            assertTrue(compositions > 0 && measures > 0)
            repeat(30) { i ->
                scene.sendPointerEvent(PointerEventType.Move, Offset(54f + i * 7f, 24f), type = PointerType.Touch)
                render()
            }
            assertEquals(before, compositions to measures)
            scene.sendPointerEvent(PointerEventType.Release, Offset(257f, 24f), type = PointerType.Touch)
        } finally {
            scene.close()
        }
    }

    @Test
    fun segmentCommitsAboveTrack() = acrossAndUp(Bar.Text)

    @Test
    fun dockCommitsAboveTrack() = acrossAndUp(Bar.Dock)

    @Test
    fun iconsCommitAboveTrack() = acrossAndUp(Bar.Icons)

    private fun acrossAndUp(bar: Bar) {
        checkGesture(
            bar, listOf(bar.lastIndex),
            listOf(
                Offset(53f, 150f), Offset(90f, 150f), Offset(154f, 50f), Offset(253f, 40f), Offset(253f, 40f),
            ),
        )
    }

    @Test
    fun releaseSamplesTheLastHorizontalPositionEvenIfNoMoveArrivedThere() {
        for (bar in Bar.entries) {
            checkGesture(
                bar, listOf(bar.lastIndex),
                listOf(Offset(53f, 150f), Offset(100f, 150f), Offset(150f, 256f), Offset(253f, 150f)),
            )
        }
    }

    @Test
    fun releaseBelowTrackUsesTheGrabOffsetAndClampsToLastSlot() {
        for (bar in Bar.entries) {
            checkGesture(
                bar, listOf(bar.lastIndex),
                listOf(Offset(85f, 150f), Offset(130f, 150f), Offset(182f, 245f), Offset(350f, 258f)),
            )
        }
    }

    @Test
    fun iconDragCanStartOnAnotherTabReverseOutsideAndReturn() {
        checkGesture(
            Bar.Icons, listOf(1),
            listOf(
                Offset(190f, 146f), Offset(265f, 146f), Offset(330f, 48f),
                Offset(116f, 48f), Offset(116f, 146f),
            ),
        )
    }

    @Test
    fun iconTapSelectsOnceAndDraggingBackToOriginDoesNotReselect() {
        checkGesture(Bar.Icons, listOf(2), listOf(Offset(190f, 146f), Offset(190f, 146f)))
        checkGesture(
            Bar.Icons, emptyList(),
            listOf(Offset(40f, 146f), Offset(212f, 146f), Offset(40f, 146f)),
        )
    }

    @Test
    fun scrollStartingOnBarStillBelongsToTheList() {
        for (bar in Bar.entries) {
            checkGesture(
                bar, emptyList(),
                listOf(
                    Offset(53f, 150f), Offset(54f, 102f), Offset(55f, 60f), Offset(200f, 24f), Offset(253f, 12f),
                ),
                expectScroll = true,
            )
        }
    }
}
