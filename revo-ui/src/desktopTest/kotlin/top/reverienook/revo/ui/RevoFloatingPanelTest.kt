// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.test.*

@OptIn(ExperimentalComposeUiApi::class)
class RevoFloatingPanelTest {
    @Test
    fun aSingleGlassBackgroundKeepsItsTintWhileTheContentChanges() {
        val panel = RevoFloatingPanelState(200.dp, 125.dp)
        val scene = ImageComposeScene(400, 300) {
            RevoTheme {
                RevoFloatingPanel("Grip", state = panel, opacity = 0.72f, collapsedContent = {}) {}
            }
        }
        try {
            var time = 0L
            fun render() = scene.render(++time * 16_000_000L).use {
                // y=110 is inside both the glass body and the bubble, clear of the moving grip.
                val pixel = it.toComposeImageBitmap().toPixelMap()[200, 110]
                assertEquals(0.72f, pixel.alpha, 0.01f, "frame $time")
            }
            repeat(3) { render() }
            for (compact in listOf(true, false)) {
                Snapshot.withMutableSnapshot { panel.collapsed = compact }
                repeat(46) { render() }
            }
        } finally {
            scene.close()
        }
    }

    private class Preview(val pointer: PointerType, motion: RevoMotion = RevoMotion.Off) {
        val panel = RevoFloatingPanelState(200.dp, 125.dp)
        val scroll = ScrollState(0)
        var extras by mutableStateOf(true)
        var background = 0
        var tapped = 0
        var compositions = 0
        var body = Offset.Unspecified
        var bubble = Offset.Unspecified
        var contentSize = IntSize.Zero
        var frame = 0L
        val scene = ImageComposeScene(400, 300) {
            RevoTheme(RevoStyle(motion = motion)) {
                Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
                    Box(Modifier.size(400.dp, 300.dp)) {
                        Box(Modifier.fillMaxSize().clickable { background++ })
                        RevoFloatingPanel(
                            "Grip", state = panel, resizeDescription = if (extras) "Resize" else null,
                            collapsedContent = if (extras) {
                                {
                                    Box(Modifier.fillMaxSize().onGloballyPositioned { bubble = it.positionInRoot() })
                                    Box(Modifier.revoPanelElement("ink").size(34.dp).background(Color.Red))
                                }
                            } else null,
                        ) {
                            SideEffect { compositions++ }
                            Box(
                                Modifier.fillMaxSize().onGloballyPositioned {
                                    body = it.positionInRoot()
                                    contentSize = it.size
                                }.clickable { tapped++ },
                            ) {
                                Box(Modifier.padding(12.dp).revoPanelElement("ink").size(18.dp).background(Color.Red))
                            }
                        }
                    }
                    Spacer(Modifier.height(400.dp))
                }
            }
        }

        fun render(n: Int = 1) = repeat(n) { scene.render(++frame * 16_000_000L).close() }

        fun checkInkOnDrag(start: Offset, moves: List<Offset>) {
            scene.sendPointerEvent(PointerEventType.Press, start, type = pointer)
            render()
            for (point in moves) {
                scene.sendPointerEvent(PointerEventType.Move, point, type = pointer)
                scene.render(++frame * 16_000_000L).use { image ->
                    val pixels = image.toComposeImageBitmap().toPixelMap()
                    val center = if (panel.collapsed) bubble + Offset(23f, 23f) else body + Offset(21f, 21f)
                    val y = center.y.toInt()
                    val ink = (0 until 400).filter { x ->
                        val pixel = pixels[x, y]
                        pixel.red > 0.95f && pixel.green < 0.1f && pixel.alpha > 0.9f
                    }
                    val label = "$pointer at $point expected $center ink=${ink.firstOrNull()}..${ink.lastOrNull()}"
                    assertEquals(if (panel.collapsed) 34 else 18, ink.size, label)
                    assertEquals(center.x, (ink.first() + ink.last() + 1) / 2f, 0.5f, label)
                }
            }
            scene.sendPointerEvent(PointerEventType.Release, moves.last(), type = pointer)
            render(4)
        }

        fun gesture(points: List<Offset>) {
            points.forEachIndexed { index, point ->
                val event = when (index) {
                    0 -> PointerEventType.Press
                    points.lastIndex -> PointerEventType.Release
                    else -> PointerEventType.Move
                }
                scene.sendPointerEvent(event, point, type = pointer)
                render()
            }
            render(4)
        }

        fun tap(x: Int, y: Int) = gesture(listOf(Offset(x.toFloat(), y.toFloat()), Offset(x.toFloat(), y.toFloat())))
    }

    private fun checkBoth(motion: RevoMotion = RevoMotion.Off, check: Preview.() -> Unit) {
        for (pointer in listOf(PointerType.Mouse, PointerType.Touch)) {
            val preview = Preview(pointer, motion)
            try {
                preview.render(4)
                preview.check()
            } finally {
                preview.scene.close()
            }
        }
    }

    @Test
    fun gripDragDoesNotScrollCollapseOrRecomposeContent() = checkBoth {
        assertEquals(Offset(100f, 95f), body)
        val initial = compositions
        gesture(listOf(Offset(200f, 90f), Offset(250f, 45f), Offset(275f, 30f), Offset(275f, 30f)))
        assertEquals(Offset(175f, 35f), body)
        assertEquals(initial, compositions)
        assertFalse(panel.collapsed)
        assertEquals(0, scroll.value)
        assertEquals(0, background)
    }

    @Test
    fun resizingMovesOnlyTheCornerAndDoesNotTapContent() = checkBoth {
        gesture(listOf(Offset(288f, 208f), Offset(313f, 229f), Offset(340f, 244f), Offset(340f, 244f)))
        assertEquals(DpSize(252.dp, 161.dp), panel.size)
        assertEquals(IntSize(252, 161), contentSize)
        assertEquals(Offset(100f, 95f), body)
        assertEquals(0, tapped)
        assertEquals(0, background)
    }

    @Test
    fun dragOnlyPanelLeavesTheCornerToItsContent() = checkBoth {
        extras = false
        render(4)
        tap(200, 90)
        assertFalse(panel.collapsed)
        tap(288, 208)
        assertEquals(1, tapped)
        gesture(listOf(Offset(200f, 90f), Offset(155f, 130f), Offset(155f, 130f)))
        assertEquals(Offset(55f, 135f), body)
        assertEquals(0, background)
    }

    @Test
    fun hostActionsInsideAndOutsideRemainIndependent() = checkBoth {
        tap(40, 56)
        tap(200, 149)
        assertFalse(panel.collapsed)
        assertEquals(1, tapped)
        assertEquals(1, background)
    }

    @Test
    fun bubbleCanMoveToEdgeAndReCollapseAtTheNewGrip() = checkBoth {
        tap(200, 90)
        assertTrue(panel.collapsed)
        assertEquals(Offset(177f, 80f), bubble)
        gesture(listOf(Offset(200f, 103f), Offset(395f, 290f), Offset(395f, 290f)))
        assertTrue(panel.collapsed)
        assertEquals(Offset(354f, 254f), bubble)
        tap(377, 277)
        assertFalse(panel.collapsed)
        assertEquals(Offset(200f, 175f), body)
        tap(300, 170)
        assertEquals(Offset(277f, 160f), bubble)
    }

    @Test
    fun swatchNeverLagsBehindTheBubbleOrHeaderWhenDraggedAcrossBothEdges() = checkBoth(RevoMotion.Smooth) {
        // Drag just as the outline appears settled, while the shared element is still animating.
        // Waiting for the transition to be fully idle masks a second spring following the pointer.
        tap(200, 90)
        render(24)
        assertTrue(panel.collapsed)
        checkInkOnDrag(
            Offset(200f, 103f),
            listOf(Offset(95f, 120f), Offset(28f, 40f), Offset(350f, 60f), Offset(378f, 85f), Offset(205f, 95f)),
        )
        tap(205, 95)
        render(24)
        assertFalse(panel.collapsed)
        checkInkOnDrag(
            body + Offset(100f, -7f),
            listOf(Offset(130f, 80f), Offset(250f, 115f), Offset(302f, 40f), Offset(180f, 55f)),
        )
    }

    @Test
    fun reversingAnAnimatedCollapseReturnsToTheSameGrip() = checkBoth(RevoMotion.Smooth) {
        val start = body
        tap(200, 90)
        assertTrue(panel.collapsed)
        panel.collapsed = false
        render(50)
        assertEquals(start, body)
        assertEquals(IntSize(200, 125), contentSize)
    }
}
