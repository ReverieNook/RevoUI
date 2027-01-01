// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SettingHighlightTest {
    private fun PixelMap.band(tint: Color) =
        (5..100).filter { y -> this[36, y] == tint }

    @Test
    fun theBandTracksPartialPagesAcrossUnequalRowsWithoutPaintingContentOrGaps() {
        lateinit var pager: PagerState
        MotionScene(140, 120) {
            pager = rememberPagerState { 2 }
            Column {
                RevoSettingGroup {
                    repeat(2) { index ->
                        page(index, pager) {
                            Box(Modifier.fillMaxWidth().height(if (index == 0) 40.dp else 64.dp)) {
                                Spacer(Modifier.size(12.dp).align(Alignment.Center).background(Color.Blue))
                            }
                        }
                    }
                }
                RevoCarousel(pager, Modifier.height(10.dp)) { Spacer(Modifier.fillMaxSize()) }
            }
        }.use { scene ->
            scene.settle()
            val start = scene.frame()
            val tint = start[36, 20]
            assertTrue(tint != start[36, 63])
            for (fraction in listOf(0.25f, 0.5f, 0.75f, 0.5f, 0.25f)) {
                val nearest = if (fraction > 0.5f) 1 else 0
                pager.requestScrollToPage(nearest, fraction - nearest)
                val pixels = scene.frame()
                val band = pixels.band(tint)
                assertTrue(abs(band.first() - 40f * fraction) <= 1.1f, band.toString())
                assertTrue(abs(band.last() + 1 - (43f + 64f * fraction)) <= 1.1f, band.toString())
                assertEquals(start[36, 0], pixels[36, (40f * fraction).toInt()], "Top rim follows the page")
                assertEquals(start[36, 54], pixels[36, 0], "No stale rim at the old selected position")
                assertEquals(Color.Blue, pixels[70, 20])
                assertEquals(Color.Blue, pixels[70, 75])
                assertEquals(0f, pixels[36, 41].alpha)
            }
            scene.motion = RevoMotion.Off
            assertEquals(start.band(tint), scene.frame().band(tint))
        }
    }

    @Test
    fun singleSelectionReversesAndMultipleHighlightsRemainIndependent() {
        var active by mutableStateOf(setOf(0))
        MotionScene(140, 120) {
            RevoSettingGroup {
                repeat(2) { index ->
                    item(index, index in active) { Spacer(Modifier.fillMaxWidth().height(50.dp)) }
                }
            }
        }.use { scene ->
            scene.settle()
            val start = scene.frame()
            val tint = start[36, 20]
            active = setOf(1)
            scene.frame()
            val forward = List(6) { scene.frame().band(tint).first() }
            assertTrue(forward.any { it in 12..40 }, forward.toString())
            assertTrue(forward.zipWithNext().all { (a, b) -> b >= a })
            active = setOf(0)
            val returning = List(18) { scene.frame().band(tint).first() }
            assertTrue(abs(returning.first() - forward.last()) < 10)
            assertTrue(returning.any { it in 10..30 })
            scene.settle()
            assertEquals(start.band(tint), scene.frame().band(tint))
            active = setOf(0, 1)
            scene.settle()
            val both = scene.frame()
            assertEquals(tint, both[36, 20])
            assertEquals(tint, both[36, 80])
            active = emptySet()
            scene.settle()
            assertTrue(scene.frame().band(tint).isEmpty())
        }
    }
}
