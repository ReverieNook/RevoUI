// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class AvatarMotionTest {
    private class Group(val direction: LayoutDirection = LayoutDirection.Ltr) : AutoCloseable {
        var limit by mutableIntStateOf(2)
        var count by mutableIntStateOf(8)
        var motion by mutableStateOf(RevoMotion.Smooth)
        var width = 0
        var hidden = -1
        private var now = 0L
        private val scene = ImageComposeScene(244, 44) {
            RevoTheme(RevoStyle(motion = motion)) {
                CompositionLocalProvider(LocalLayoutDirection provides direction) {
                    Row(Modifier.fillMaxWidth()) {
                        RevoAvatarGroup(
                            count, Modifier.onSizeChanged { width = it.width }, maxVisible = limit, size = 40.dp,
                            overflow = { n ->
                                hidden = n
                                Spacer(Modifier.fillMaxSize().background(Color.Red, CircleShape))
                            },
                        ) { index ->
                            assertTrue(index in 0 until count, "Stale index $index of $count")
                            Spacer(Modifier.fillMaxSize().background(Color.Blue, CircleShape))
                        }
                    }
                }
            }
        }

        fun frame(counter: Boolean = true): Int {
            now += 16_000_000L
            scene.render(now).close()
            return scene.render(now).use { image ->
                val pixels = image.toComposeImageBitmap().toPixelMap()
                fun color(x: Int) = pixels[if (direction == LayoutDirection.Ltr) x else 243 - x, 20]
                val red = (0..243).filter { color(it).red > 0.8f && color(it).alpha > 0.8f }
                if (!counter) {
                    assertTrue(red.isEmpty(), "The counter must be gone")
                    return@use width
                }
                assertEquals(40, red.size)
                assertEquals(width - 1, red.last())
                if (red.first() > 4) {
                    assertTrue(color(red.first() - 1).alpha < 0.1f, "No gap at $red")
                    // As the first sliver of an avatar appears, the two 2px gaps can touch.
                    val next = (3..5).any { color(red.first() - it).blue > 0.7f }
                    assertTrue(next, "Missing portrait before ${red.first()}")
                }
                width
            }
        }

        override fun close() = scene.close()
    }

    @Test
    fun theCounterRevealsPortraitsContinuouslyAndReversesWithoutAJump() {
        for (direction in LayoutDirection.entries) Group(direction).use { group ->
            repeat(3) { assertEquals(70, group.frame()) }
            assertEquals(7, group.hidden)
            group.limit = 6
            val expand = List(7) { group.frame() }
            assertEquals(3, group.hidden)
            assertTrue(expand.last() in 101..174, expand.toString())
            group.limit = 3
            val collapse = List(39) { group.frame() }
            assertEquals(6, group.hidden)
            val widths = expand + collapse
            assertTrue(widths.zipWithNext().all { (a, b) -> abs(b - a) <= 18 }, widths.toString())
            assertEquals(100, collapse.last())
        }
    }

    @Test
    fun theLastPortraitAndDefaultCounterShareOnePositionThroughTheFinalStep() {
        var limit by mutableIntStateOf(3)
        var width = 0
        MotionScene(200, 40) {
            Row(Modifier.fillMaxWidth()) {
                RevoAvatarGroup(5, Modifier.onSizeChanged { width = it.width }, maxVisible = limit, size = 40.dp) {
                    val color = if (it == 4) Color.Green else Color.Blue
                    Spacer(Modifier.fillMaxSize().background(color, CircleShape))
                }
            }
        }.use { scene ->
            fun sample(): Float {
                val pixels = scene.frame()
                val tip = pixels[width - 14, 28]
                assertTrue(tip.alpha > 0.96f)
                return tip.green - tip.red
            }
            scene.settle()
            assertTrue(sample() < 0.2f)
            assertEquals(100, width)
            limit = 5
            val opening = List(35) { sample() }
            assertTrue(opening.any { it in 0.25f..0.8f }, opening.toString())
            assertEquals(1f, opening.last(), 0.01f)
            assertEquals(160, width)
            limit = 2
            val closing = List(35) { sample() }
            assertTrue(closing.any { it in 0.25f..0.8f }, closing.toString())
            assertTrue(closing.last() < 0.2f)
            assertEquals(70, width)
            scene.motion = RevoMotion.Off
            limit = 5
            assertEquals(1f, sample())
            assertEquals(160, width)
        }
    }

    @Test
    fun removingPeopleWhileOpeningDoesNotRetainAnInvalidIndex() {
        Group().use { group ->
            group.frame()
            group.limit = 6
            repeat(8) { group.frame() }
            group.count = 2
            repeat(3) { assertEquals(70, group.frame(counter = false)) }
            group.count = 1
            assertEquals(40, group.frame(counter = false))
            group.count = 9
            group.motion = RevoMotion.Off
            assertEquals(190, group.frame())
            group.limit = 1
            assertEquals(40, group.frame())
            assertEquals(9, group.hidden)
            group.motion = RevoMotion.Smooth
            repeat(3) { assertEquals(40, group.frame()) }
        }
    }
}
