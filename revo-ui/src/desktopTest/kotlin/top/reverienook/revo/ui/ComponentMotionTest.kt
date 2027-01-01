// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.test.*

class ComponentMotionTest {
    private val Color.marked: Boolean get() = alpha > 0.6f && red > green + 0.38f && red > blue + 0.38f

    @Test
    fun rangePresetsTravelAsAPairAndKeepTheSelectedRailBetweenTheHandles() {
        for (direction in LayoutDirection.entries) {
            var selection by mutableStateOf(0.1f..0.35f)
            MotionScene(240, 48, direction) {
                RevoRangeSlider(selection, { error("A preset must not dispatch an edit") })
            }.use { scene ->
                fun handles(): IntRange {
                    val image = scene.frame()
                    fun marked(x: Int, y: Int) = image[if (direction == LayoutDirection.Ltr) x else 239 - x, y].marked
                    val tips = (0..239).filter { marked(it, 16) }
                    assertTrue(tips.size in 4..10, "$tips")
                    val start = tips.first() + 2
                    val end = tips.last() - 1
                    assertTrue(marked((start + end) / 2, 24))
                    val rail = (0..239).filter { marked(it, 24) }
                    assertTrue(abs(rail.first() - tips.first()) <= 1 && abs(rail.last() - tips.last()) <= 1, "$tips")
                    assertTrue((start..end).count { !marked(it, 24) } in 2..6, "$tips $rail")
                    return start..end
                }
                scene.settle()
                val first = handles()
                assertTrue(first.first in 27..31 && first.last in 84..88, "$first")
                selection = 0.65f..0.9f
                val travel = List(6) { handles() }
                assertEquals(first, travel.first())
                assertTrue(travel.last().first in 80..142, "$travel")
                assertTrue(travel.all { it.last - it.first in 55..59 }, "$travel")
                selection = 0.2f..0.7f
                assertTrue(abs(handles().first - travel.last().first) < 26)
                scene.motion = RevoMotion.Off
                val rest = handles()
                assertTrue(rest.first in 50..54 && rest.last in 164..168, "$rest")
            }
        }
    }

    @Test
    fun rangePickupDuringAPresetMoveEditsTheHandleUnderThePointer() {
        for (direction in LayoutDirection.entries) {
            var range by mutableStateOf(0.1f..0.58f)
            var commits = 0
            MotionScene(240, 48, direction) {
                RevoRangeSlider(range, { range = it }, onValueChangeFinished = { commits++ })
            }.use { scene ->
                fun pointer(event: PointerEventType, x: Float) {
                    scene.pointer(event, if (direction == LayoutDirection.Ltr) x else 240f - x, 24f)
                    scene.frame()
                }
                scene.settle()
                range = 0.5f..1f
                scene.frame()
                val pixels = scene.frame()
                fun rightTip(frame: PixelMap) = (0..239).last {
                    frame[if (direction == LayoutDirection.Ltr) it else 239 - it, 16].marked
                }
                val handle = rightTip(pixels)
                assertTrue(handle in 136..163, "$handle")
                pointer(PointerEventType.Press, handle.toFloat())
                val held = rightTip(scene.frame(95))
                assertTrue(abs(held - handle) <= 2, "Handle escaped from $handle to $held")
                assertEquals(0.5f..1f, range, "Grabbing must not commit a preview")
                for (x in 1..5) pointer(PointerEventType.Move, handle + 9f * x)
                pointer(PointerEventType.Release, handle + 45f)
                assertTrue(range.endInclusive in 0.67f..0.91f, "$direction right thumb at $handle updated $range")
                assertEquals(0.5f, range.start)
                assertEquals(1, commits)
            }
        }
    }

    @Test
    fun coincidentRangeHandlesSeparateInEitherDirectionAndOnlyCommitHorizontalEdits() {
        for (direction in LayoutDirection.entries) {
            var range by mutableStateOf(0f..0f)
            var enabled by mutableStateOf(true)
            var commits = 0
            MotionScene(240, 48, direction) {
                RevoRangeSlider(
                    range, { range = it }, valueRange = -10f..10f, steps = 3, enabled = enabled,
                    onValueChangeFinished = { commits++ },
                )
            }.use { scene ->
                fun touch(event: PointerEventType, x: Float, y: Float = 24f) {
                    scene.pointer(event, if (direction == LayoutDirection.Ltr) x else 240f - x, y)
                    scene.frame()
                }
                scene.settle()
                touch(PointerEventType.Press, 120f)
                touch(PointerEventType.Move, 122f, 58f)
                touch(PointerEventType.Release, 122f, 58f)
                assertEquals(0, commits)
                assertEquals(0f..0f, range)
                for (sign in listOf(-1, 1)) {
                    range = 0f..0f
                    scene.settle()
                    touch(PointerEventType.Press, 120f)
                    touch(PointerEventType.Move, 120f + sign * 41f)
                    touch(PointerEventType.Release, 120f + sign * 56f)
                    assertEquals(if (sign < 0) -5f..0f else 0f..5f, range)
                }
                assertEquals(2, commits)
                // Small movement below slop should still count as a tap at the lifted position.
                touch(PointerEventType.Press, 10f)
                touch(PointerEventType.Move, 11f)
                touch(PointerEventType.Release, 11f)
                assertEquals(-10f..5f, range)
                assertEquals(3, commits)
                touch(PointerEventType.Press, 178f)
                touch(PointerEventType.Move, 126f)
                enabled = false
                scene.frame()
                val before = range
                touch(PointerEventType.Release, 90f)
                touch(PointerEventType.Press, 222f)
                touch(PointerEventType.Release, 222f)
                assertEquals(before, range)
                assertEquals(3, commits)
            }
        }
    }

    @Test
    fun rangeGestureUsesTheLastSampleEvenWhenReturningToTheStartingStopWithinOneFrame() {
        var range by mutableStateOf(0.25f..0.75f)
        val edits = mutableListOf<Float>()
        val commits = mutableListOf<Float>()
        MotionScene(240, 48) {
            RevoRangeSlider(
                range, { range = it; edits += it.start }, steps = 3,
                onValueChangeFinished = { commits += range.start },
            )
        }.use { scene ->
            scene.settle()
            scene.pointer(PointerEventType.Press, 63f, 24f)
            scene.pointer(PointerEventType.Move, 118f, 24f)
            scene.pointer(PointerEventType.Move, 122f, 24f)
            scene.pointer(PointerEventType.Release, 63f, 24f)
            scene.settle()
            assertEquals(listOf(0.5f, 0.25f), edits)
            assertEquals(listOf(0.25f), commits)
            assertEquals(0.25f..0.75f, range)
        }
    }

    @Test
    fun rangeHandlesFollowDirectManipulationAndDoNotFallBehindOnRelease() {
        for (direction in LayoutDirection.entries) {
            var selection by mutableStateOf(0.2f..0.8f)
            var commits = 0
            MotionScene(240, 48, direction) {
                RevoRangeSlider(selection, { selection = it }, onValueChangeFinished = { commits++ })
            }.use { scene ->
                fun move(event: PointerEventType, x: Float) {
                    scene.pointer(event, if (direction == LayoutDirection.Ltr) x else 240f - x, 24f)
                    val pixels = scene.frame()
                    val start = (0..239).first {
                        pixels[if (direction == LayoutDirection.Ltr) it else 239 - it, 16].marked
                    }
                    val expected = 6 + 228 * selection.start
                    assertTrue(abs(start + 2 - expected) < 2, "$event $direction $selection shown at $start")
                }
                scene.settle()
                move(PointerEventType.Press, 52f)
                move(PointerEventType.Move, 62f)
                move(PointerEventType.Move, 78f)
                move(PointerEventType.Move, 94f)
                move(PointerEventType.Move, 118f)
                move(PointerEventType.Move, 140f)
                move(PointerEventType.Release, 140f)
                assertTrue(selection.start > 0.48f, "$selection in $direction")
                assertEquals(1, commits)
            }
        }
    }

    @Test
    fun swipeCatchesTheVisibleEdgeDuringAFlightAndReleasesFromTheSamePixel() {
        for (direction in LayoutDirection.entries) {
            var side by mutableStateOf(RevoSwipeSide.Closed)
            MotionScene(260, 48, direction) {
                RevoSwipeAction(
                    side, { side = it }, start = RevoSwipeOption("Save") { error("Drag activated action") },
                ) { Box(Modifier.fillMaxSize().background(Color.Blue)) }
            }.use { scene ->
                fun opening(ms: Int): Int {
                    val frame = scene.frame(ms)
                    return (0..259).count { frame[it, 24] != Color.Blue }
                }
                fun touch(event: PointerEventType, x: Float) {
                    scene.pointer(event, if (direction == LayoutDirection.Ltr) x else 260f - x, 24f)
                }
                scene.settle()
                side = RevoSwipeSide.Start
                repeat(4) { scene.frame() }
                val first = opening(0)
                assertTrue(first in 14..42, "$first")
                touch(PointerEventType.Press, 90f)
                touch(PointerEventType.Move, 112f)
                val held = opening(0)
                assertTrue(held in first + 1..first + 23, "$first -> $held")
                touch(PointerEventType.Move, 125f)
                val last = opening(0)
                assertTrue(last - held in 12..14, "$held -> $last")
                touch(PointerEventType.Release, 125f)
                assertEquals(last, opening(0))
                scene.settle()
                assertEquals(66, opening(0))
            }
        }
    }

    @Test
    fun paginationTravelsAsOneStretchingPillAndKeepsFixedClickTargets() {
        for (direction in LayoutDirection.entries) {
            var page by mutableIntStateOf(0)
            MotionScene(308, 44, direction) {
                RevoPagination(page, 5, { page = it }, "Previous", "Next")
            }.use { scene ->
                fun pill(): IntRange {
                    val frame = scene.frame()
                    val pixels = (44..263).filter { frame[it, 10].marked }
                    assertTrue(pixels.isNotEmpty(), "No selection on page $page")
                    val range = pixels.first()..pixels.last()
                    assertEquals(range.count(), pixels.size, "Split indicator")
                    return range
                }
                scene.settle()
                val start = pill()
                assertTrue(abs(start.average() - (if (direction == LayoutDirection.Ltr) 66 else 242)) <= 1)
                page = 4
                val frames = List(6) { pill() }
                val travelled = frames.map { abs(it.average() - start.average()) }
                assertTrue(travelled.last() in 40.0..155.0, "$travelled")
                assertTrue(frames.maxOf { it.count() } > start.count() + 4)
                scene.pointer(PointerEventType.Press, 154f, 22f)
                scene.pointer(PointerEventType.Release, 154f, 22f)
                scene.frame()
                assertEquals(2, page)
                scene.motion = RevoMotion.Off
                assertTrue(abs(pill().average() - 154) <= 1)
            }
        }
    }

    @Test
    fun paletteOutlineMovesBetweenRowsAndLeavesSwatchesAndEmptySlotsIntact() {
        for (direction in LayoutDirection.entries) {
            var index by mutableIntStateOf(0)
            val swatches = List(6) { if (it == 4) null else Color.Blue }
            MotionScene(300, 48, direction) {
                RevoColorGrid(swatches, index, { index = it }, columns = 3)
            }.use { scene ->
                fun location(): Pair<Int, Int> {
                    val pixels = scene.frame()
                    for (y in 0..42) {
                        val x = (0..299).firstOrNull { pixels[it, y].marked } ?: continue
                        return x to y
                    }
                    return -1 to -1
                }
                scene.settle()
                val first = location()
                assertTrue(first.first in (if (direction == LayoutDirection.Ltr) 4..10 else 200..206), "$first")
                assertEquals(4, first.second)
                index = 5
                val travel = List(6) { location() }
                assertTrue(travel.any { it.first in 45..165 && it.second in 7..20 }, "$travel")
                scene.settle()
                val last = location()
                assertTrue(abs(last.first - first.first) in 193..200, "$last")
                assertEquals(23, last.second)
                index = 4
                assertEquals(-1 to -1, location())
                index = 2
                scene.motion = RevoMotion.Off
                assertEquals(last.first to 4, location())
                scene.pointer(PointerEventType.Move, 150f, 12f)
                assertEquals(Color.Blue, scene.frame()[150, 12])
            }
        }
    }

    @Test
    fun keyedSettingRowsKeepTheirOwnContentAcrossAReorder() {
        var order by mutableStateOf(listOf(0, 1, 2))
        val identities = mutableMapOf<Int, Any>()
        MotionScene(200, 128) {
            RevoSettingGroup {
                order.forEach { id ->
                    item(key = id) {
                        identities[id] = remember { Any() }
                        val color = if (id == 2) Color.Red else Color.Blue
                        Box(Modifier.fillMaxWidth().height(40.dp).background(color))
                    }
                }
            }
        }.use { scene ->
            fun top(): Int {
                val frame = scene.frame()
                return (0..127).firstOrNull { frame[100, it].marked } ?: -1
            }
            scene.settle()
            val before = identities.toMap()
            assertEquals(86, top())
            order = listOf(2, 0, 1)
            val frames = List(8) { top() }
            assertEquals(86, frames.first())
            assertTrue(frames.any { it in 52..82 }, "$frames")
            scene.settle()
            assertEquals(0, top())
            assertEquals(before, identities)
        }
    }

    @Test
    fun boundProgressAnimatesAndSwitchingOffOrReturningFromBusyIsImmediate() {
        var value by mutableStateOf<Float?>(0.2f)
        MotionScene(200, 16) {
            RevoLinearProgressIndicator(value, color = Color.Red, trackColor = Color.Transparent)
        }.use { scene ->
            fun amount() = scene.frame().let { pixels -> (0..199).count { pixels[it, 8].alpha > 0.6f } }
            scene.settle()
            assertTrue(amount() in 40..47)
            value = 0.9f
            val sizes = List(5) { amount() }
            assertTrue(sizes.last() in 88..160, "$sizes")
            assertEquals(sizes.sorted(), sizes)
            value = 0.4f
            scene.frame()
            scene.motion = RevoMotion.Off
            assertTrue(amount() in 80..86)
            scene.motion = RevoMotion.Fast
            value = null
            scene.frame()
            value = 1.2f
            assertEquals(200, amount())
            value = Float.NaN
            // Sample the first spring after the busy branch at display cadence. Large
            // time jumps can skip its entire descent while the effect is being attached.
            val reset = List(32) { amount() }
            assertTrue(reset.any { it in 1..199 }, reset.toString())
            assertTrue(reset.zipWithNext().all { (a, b) -> b <= a }, reset.toString())
            assertEquals(0, reset.last(), reset.toString())
        }
    }

    @Test
    fun rollingCounterGrowsAndShrinksContinuouslyAcrossLeadingPlacesAndSigns() {
        var number by mutableIntStateOf(99)
        var width = 0
        MotionScene(320, 60) {
            RevoAnimatedNumber(number, Modifier.onSizeChanged { width = it.width })
        }.use { scene ->
            fun sizes(target: Int): List<Int> {
                number = target
                return List(34) {
                    scene.frame()
                    width
                }
            }
            scene.settle()
            val twoDigits = width
            val up = sizes(100)
            val threeDigits = width
            assertTrue(threeDigits > twoDigits)
            assertTrue(up.any { it in (twoDigits + 1) until threeDigits }, "$up")
            val down = sizes(99)
            assertTrue(down.any { it in (twoDigits + 1) until threeDigits }, "$down")
            assertEquals(twoDigits, width)
            val sign = sizes(-99)
            assertTrue(sign.any { it in (twoDigits + 1) until sign.last() }, "$sign")
            number = Int.MIN_VALUE
            repeat(4) { scene.frame() }
            scene.motion = RevoMotion.Off
            number = 0
            scene.frame()
            assertTrue(width in 1 until twoDigits)
        }
    }

    @Test
    fun leadingPlacesDoNotDisappearInOneFrameWhenReversingAnUnfinishedCarry() {
        var number by mutableIntStateOf(9)
        var width = 0
        MotionScene(260, 60) {
            RevoAnimatedNumber(number, Modifier.onSizeChanged { width = it.width })
        }.use { scene ->
            scene.settle()
            val oneDigit = width
            number = 1000
            repeat(6) { scene.frame() }
            val middle = width
            assertTrue(middle > oneDigit + 15)
            number = 9
            scene.frame()
            assertTrue(abs(middle - width) < 12, "$middle to $width")
            scene.settle()
            assertEquals(oneDigit, width)
        }
    }

    @Test
    fun stepConnectorsAndRatingFillInOrderForBothDirections() {
        for (direction in LayoutDirection.entries) {
            var done by mutableStateOf(false)
            MotionScene(400, 108, direction) {
                Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                    RevoStepIndicator(listOf("a", "b", "c", "d"), if (done) 3 else 0, Modifier.height(64.dp))
                    RevoRatingBar(if (done) 5 else 0, {})
                }
            }.use { scene ->
                fun x(fromStart: Int) = if (direction == LayoutDirection.Ltr) fromStart else 399 - fromStart
                scene.settle()
                done = true
                val frames = List(9) { scene.frame() }
                assertTrue(frames.any { it[x(85), 20].marked && !it[x(315), 20].marked })
                assertTrue(frames.any { it[x(112), 86].marked && !it[x(288), 86].marked })
                scene.settle()
                val end = scene.frame()
                assertTrue(end[x(315), 20].marked && end[x(288), 86].marked)
            }
        }
    }

    @Test
    fun compareSplitTracksFingerImmediatelyAndSpringsOnProgrammaticChange() {
        for (direction in LayoutDirection.entries) {
            var position by mutableFloatStateOf(0.2f)
            MotionScene(200, 120, direction) {
                RevoCompareSlider(
                    position, { position = it },
                    before = { Box(Modifier.fillMaxSize().background(Color.Red)) },
                    after = { Box(Modifier.fillMaxSize().background(Color.Blue)) },
                )
            }.use { scene ->
                fun width() = scene.frame().let { pixels -> (0..199).count { pixels[it, 20].marked } }
                fun touch(type: PointerEventType, x: Float) {
                    scene.pointer(type, if (direction == LayoutDirection.Ltr) x else 200f - x, 60f)
                }
                scene.settle()
                position = 0.8f
                val amounts = List(4) { width() }
                assertTrue(amounts.last() in 65..130, "$amounts")
                touch(PointerEventType.Press, 160f)
                touch(PointerEventType.Move, 50f)
                assertTrue(width() in 46..52, "Dragged to $position")
                touch(PointerEventType.Move, 130f)
                assertTrue(width() in 126..132)
                touch(PointerEventType.Release, 130f)
                assertTrue(width() in 126..132)
                assertEquals(0.65f, position, 0.0001f)
            }
        }
    }

    @Test
    fun switchLiftsDuringTheCrossingAndSettlesBackToItsOriginalDiameter() {
        var checked by mutableStateOf(false)
        MotionScene(240, 140, density = 5f, primary = Color(0xFF455D8E)) {
            // A parent handling the click must get the same lift as a direct tap.
            RevoSwitch(checked, null)
        }.use { scene ->
            fun diameter(): Int {
                val frame = scene.frame()
                return (0..139).count { y ->
                    val color = frame[170, y]
                    color.alpha > 0.95f && color.red > 0.93f && color.green > 0.93f
                }
            }
            scene.settle()
            checked = true
            val crossing = List(16) { diameter() }
            scene.settle()
            val resting = diameter()
            assertTrue(resting in 108..111, "Rest diameter $resting")
            assertTrue(crossing.max() in (resting + 5)..(resting + 14), "$crossing")
            checked = false
            repeat(3) { scene.frame() }
            checked = true
            scene.motion = RevoMotion.Off
            assertEquals(resting, diameter())
        }
    }

    @Composable
    private fun FocusedSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
        val window = LocalWindowInfo.current
        val focused = remember(window) { object : WindowInfo by window { override val isWindowFocused = true } }
        CompositionLocalProvider(LocalWindowInfo provides focused) { RevoSwitch(checked, onChange) }
    }

    @Test
    fun tappedSwitchKeepsItsStretchAtTheMidpointAndSettlesAtTheStop() {
        // A 5x render resolves the thumb's silhouette independently of its pressure shadow.
        // A generic button bounce compresses the middle of the journey to about 24 dp.
        for (direction in LayoutDirection.entries) {
            var checked by mutableStateOf(false)
            MotionScene(240, 140, direction, density = 5f, primary = Color(0xFF455D8E)) {
                FocusedSwitch(checked) { checked = it }
            }.use { scene ->
                fun thumb(): List<Int> {
                    val pixels = scene.frame(17)
                    return (0..239).filter { index ->
                        val x = if (direction == LayoutDirection.Ltr) index else 239 - index
                        val color = pixels[x, 70]
                        color.alpha > 0.95f && minOf(color.red, color.green, color.blue) > 0.80f
                    }
                }
                scene.settle()
                scene.pointer(PointerEventType.Press, 120f, 70f)
                repeat(5) { scene.frame(17) }
                scene.pointer(PointerEventType.Release, 120f, 70f)
                val frames = List(9) { thumb() }
                val middle = frames[4]
                assertTrue(middle.average() in 110.0..135.0, "Crossing center ${middle.average()}")
                assertTrue(middle.size in 130..150, "Crossing width ${middle.size}")
                assertTrue(frames.last().average() in 161.0..172.0, "Approach ${frames.last().average()}")
                scene.settle()
                val end = thumb()
                assertTrue(end.size in 108..112 && end.average() in 168.0..171.0, "Resting thumb $end")
            }
        }
    }

    @Test
    fun switchFollowsDragAndSamplesReleaseWithoutAlsoToggling() {
        for (direction in LayoutDirection.entries) {
            var checked by mutableStateOf(false)
            val changes = mutableListOf<Boolean>()
            MotionScene(48, 28, direction) {
                FocusedSwitch(checked) {
                    checked = it
                    changes += it
                }
            }.use { scene ->
                fun x(fromStart: Int) = if (direction == LayoutDirection.Ltr) fromStart else 47 - fromStart
                fun touch(type: PointerEventType, offset: Int) = scene.pointer(type, x(offset).toFloat(), 14f)
                scene.settle()
                touch(PointerEventType.Press, 14)
                touch(PointerEventType.Move, 35)
                // Drag events change the target immediately. The visible thumb and tint
                // must travel towards it instead of teleporting on the first sample.
                assertFalse(scene.frame()[x(9), 14].marked)
                repeat(5) { scene.frame() }
                assertTrue(scene.frame()[x(9), 14].marked)
                assertTrue(changes.isEmpty())
                touch(PointerEventType.Release, 14)
                scene.settle()
                assertTrue(changes.isEmpty())
                assertFalse(scene.frame()[x(9), 14].marked)
                touch(PointerEventType.Press, 14)
                touch(PointerEventType.Move, 35)
                scene.frame()
                touch(PointerEventType.Release, 35)
                scene.settle()
                assertEquals(listOf(true), changes)
                touch(PointerEventType.Press, 34)
                touch(PointerEventType.Release, 34)
                scene.settle()
                assertEquals(listOf(true, false), changes)
            }
        }
    }

    @Test
    fun traceDrawsAlongTheActualOutlineAndReversesWithoutFlashingTheFullStroke() {
        var visible by mutableStateOf(false)
        var width by mutableStateOf(2.dp)
        MotionScene(184, 56) {
            Box(Modifier.fillMaxSize().revoTraceBorder(visible, RevoSmoothCornerShape(18.dp), Color.Red, width))
        }.use { scene ->
            fun PixelMap.coverage() = (0..183).count { this[it, 0].marked } +
                (0..183).count { this[it, 55].marked }
            scene.settle()
            assertEquals(0, scene.frame().coverage())
            visible = true
            val frames = List(6) { scene.frame().coverage() }
            assertTrue(frames.last() in 80..210, "$frames")
            visible = false
            assertTrue(scene.frame().coverage() < 250)
            scene.settle()
            assertEquals(0, scene.frame().coverage())
            visible = true
            scene.frame()
            scene.motion = RevoMotion.Off
            val shown = scene.frame()
            assertTrue(shown.coverage() > 260)
            assertEquals(0f, shown[0, 0].alpha)
            assertEquals(0f, shown[92, 28].alpha)
            width = Float.NaN.dp
            assertEquals(0, scene.frame().coverage())
        }
    }
}
