// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class PagerMotionTest {
    private class Pages(val direction: LayoutDirection = LayoutDirection.Ltr) : AutoCloseable {
        var count by mutableIntStateOf(3)
        var motion by mutableStateOf(RevoMotion.Smooth)
        lateinit var pager: PagerState
        var bar = IntRange.EMPTY
        var pill = IntRange.EMPTY
        var dots = emptyList<Int>()
        private var time = 0L
        private val scene = ImageComposeScene(300, 164) {
            RevoTheme(RevoStyle(motion = motion)) {
                CompositionLocalProvider(LocalLayoutDirection provides direction) {
                    pager = rememberPagerState { count }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        RevoTabRow(listOf("Day", "Dusk", "Night"), pager, Modifier.height(48.dp))
                        RevoCarousel(pager, Modifier.height(100.dp)) { Spacer(Modifier.fillMaxSize()) }
                        RevoPageIndicator(pager)
                    }
                }
            }
        }

        fun pointer(event: PointerEventType, x: Int, y: Int = 24, type: PointerType = PointerType.Mouse) {
            val point = Offset(if (direction == LayoutDirection.Ltr) x.toFloat() else 300f - x, y.toFloat())
            scene.sendPointerEvent(event, point, type = type)
            frame()
        }

        fun tap(x: Int) {
            pointer(PointerEventType.Press, x)
            pointer(PointerEventType.Release, x)
        }

        fun frame() {
            time += 16_000_000L
            scene.render(time).close()
            scene.render(time).use { image ->
                val pixels = image.toComposeImageBitmap().toPixelMap()
                fun pixel(x: Int, y: Int): Color = pixels[if (direction == LayoutDirection.Ltr) x else 299 - x, y]
                fun line(y: Int): IntRange {
                    val xs = (0..299).filter { pixel(it, y).alpha > 0.8f }
                    return if (xs.isEmpty()) IntRange.EMPTY else xs.first()..xs.last()
                }
                bar = line(46)
                pill = line(156)
                dots = (0..299).filter { pixel(it, 156).alpha in 0.15f..0.4f }
            }
        }

        fun assertAligned() {
            val position = pager.currentPage + pager.currentPageOffsetFraction
            fun IntRange.center() = (first + last + 1) / 2f
            assertEquals(50f + 100f * position, bar.center(), 1f, "bar: $bar at $position")
            assertEquals(134f + 16f * position, pill.center(), 1f, "pill: $pill at $position")
            val weight = (0 until count).sumOf { pager.revoPageWeight(it).toDouble() }
            assertEquals(1.0, weight, 0.001)
        }

        override fun close() = scene.close()
    }

    @Test
    fun draggingTheCarouselMovesBothIndicatorsEvenBeforeTheSelectedIndexChanges() {
        for (direction in LayoutDirection.entries) Pages(direction).use { pages ->
            repeat(3) { pages.frame() }
            pages.pointer(PointerEventType.Press, 250, 96)
            for (x in listOf(172, 96, 57, 112, 172)) {
                pages.pointer(PointerEventType.Move, x, 96)
                pages.assertAligned()
                assertEquals((250 - x) / 312f, pages.pager.revoPageWeight(1), 0.005f)
                assertTrue(pages.bar.count() > 48)
            }
            val beforeRelease = pages.pager.currentPageOffsetFraction
            pages.pointer(PointerEventType.Release, 172, 96)
            val target = pages.pager.targetPage
            repeat(36) {
                pages.frame()
                pages.assertAligned()
            }
            assertEquals(1, pages.pager.currentPage, "$direction offset=$beforeRelease target=$target")
            assertEquals(132..167, pages.bar)
        }
    }

    @Test
    fun draggingTheTabsScrubsThenSettlesWithoutFiringTheOriginalClick() {
        for (type in listOf(PointerType.Touch, PointerType.Mouse)) {
            for (direction in LayoutDirection.entries) Pages(direction).use { pages ->
                repeat(3) { pages.frame() }
                pages.pointer(PointerEventType.Press, 50, type = type)
                for (x in listOf(83, 120, 210, 185, 134)) {
                    pages.pointer(PointerEventType.Move, x, type = type)
                    pages.assertAligned()
                    assertTrue(abs(pages.bar.first + pages.bar.last + 1 - 2 * x) <= 3)
                }
                pages.pointer(PointerEventType.Release, 134, type = type)
                repeat(36) { pages.frame() }
                assertEquals(1, pages.pager.currentPage)
                assertEquals(0f, pages.pager.currentPageOffsetFraction, 0.002f)
            }
        }
    }

    @Test
    fun draggingAnInactiveTabCatchesTheFingerAndKeepsFollowingWhenItReverses() {
        for (direction in LayoutDirection.entries) Pages(direction).use { pages ->
            repeat(3) { pages.frame() }
            pages.pointer(PointerEventType.Press, 250)
            pages.pointer(PointerEventType.Move, 205)
            val travel = List(24) {
                pages.frame()
                pages.assertAligned()
                pages.bar.first + pages.bar.last + 1
            }
            assertTrue(travel.first() < 200 && travel.any { it in 220..350 }, travel.toString())
            assertTrue(abs(travel.last() - 410) <= 3, travel.toString())
            for (x in listOf(140, 88, 121, 172)) {
                pages.pointer(PointerEventType.Move, x)
                pages.assertAligned()
                assertTrue(abs(pages.bar.first + pages.bar.last + 1 - 2 * x) <= 3)
            }
            pages.pointer(PointerEventType.Release, 172)
            repeat(36) { pages.frame() }
            assertEquals(1, pages.pager.currentPage)
        }
    }

    @Test
    fun releasingBeforeCatchUpEndsChoosesTheTabUnderTheFinger() {
        for (motion in listOf(RevoMotion.Smooth, RevoMotion.Off)) Pages().use { pages ->
            pages.motion = motion
            repeat(3) { pages.frame() }
            pages.pointer(PointerEventType.Press, 240, type = PointerType.Touch)
            pages.pointer(PointerEventType.Move, 151, type = PointerType.Touch)
            if (motion == RevoMotion.Off) pages.assertAligned()
            pages.pointer(PointerEventType.Release, 151, type = PointerType.Touch)
            repeat(if (motion == RevoMotion.Off) 2 else 36) { pages.frame() }
            assertEquals(1, pages.pager.currentPage)
            assertEquals(132..167, pages.bar)
        }
    }

    @Test
    fun retargetingAndTurningMotionOffLeavesOnlyTheLastPageSelected() {
        Pages().use { pages ->
            repeat(3) { pages.frame() }
            pages.tap(250)
            repeat(6) {
                pages.frame()
                pages.assertAligned()
            }
            assertTrue(pages.bar.first in 60..220, pages.bar.toString())
            pages.tap(50)
            repeat(3) {
                pages.frame()
                pages.assertAligned()
            }
            pages.motion = RevoMotion.Off
            repeat(2) { pages.frame() }
            assertEquals(32..67, pages.bar)
            pages.tap(250)
            pages.frame()
            assertEquals(232..267, pages.bar)
            pages.count = 1
            repeat(3) { pages.frame() }
            assertEquals(132..167, pages.bar)
            assertTrue(pages.pill.isEmpty())
            pages.count = 0
            pages.frame()
            assertTrue(pages.bar.isEmpty())
            assertEquals(0f, pages.pager.revoPageWeight(0))
        }
    }

    @Test
    fun dotsTravelUnderTheStationaryMarkerInLongCarousels() {
        for (direction in LayoutDirection.entries) Pages(direction).use { pages ->
            pages.count = 12
            pages.frame()
            pages.pager.requestScrollToPage(5)
            repeat(3) { pages.frame() }
            val center = pages.pill
            val dots = pages.dots
            pages.pager.requestScrollToPage(5, 0.5f)
            repeat(2) { pages.frame() }
            assertTrue(pages.pill.count() > center.count())
            assertTrue(pages.dots.size > 20 && pages.dots.intersect(dots.toSet()).size < 5)
            pages.pager.requestScrollToPage(6)
            repeat(2) { pages.frame() }
            assertEquals(center, pages.pill)
            assertEquals(dots, pages.dots)
        }
    }
}
