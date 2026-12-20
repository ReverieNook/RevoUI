// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class RevoBounceTest {
    @Test
    fun stateChangeCompressesThenOvershootsAndSettles() {
        for (motion in listOf(RevoMotion.Smooth, RevoMotion.Fast)) {
            val frames = widths(motion)
            assertTrue(frames.min() < 40, "$motion compresses")
            assertTrue(frames.max() > 40, "$motion overshoots")
            assertEquals(40, frames.last())
        }
    }

    @Test
    fun disabledAndInvalidStrengthStayStill() {
        assertEquals(setOf(40), widths(RevoMotion.Off).toSet())
        assertEquals(setOf(40), widths(RevoMotion.Smooth, enabled = false).toSet())
        assertEquals(setOf(40), widths(RevoMotion.Smooth, strength = Float.NaN).toSet())
    }

    private fun widths(motion: RevoMotion, strength: Float = 0.22f, enabled: Boolean = true): List<Int> {
        var trigger by mutableIntStateOf(0)
        val scene = ImageComposeScene(80, 80) {
            RevoTheme(RevoStyle(motion = motion)) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(40.dp).revoBounce(trigger, strength, enabled).background(RevoTheme.colors.accent))
                }
            }
        }
        fun width(ms: Long): Int = scene.render(ms * 1_000_000L).use { image ->
            val pixels = image.toComposeImageBitmap().toPixelMap()
            (0 until 80).count { x -> pixels[x, 40].alpha > 0.5f }
        }
        return try {
            // Neither initial composition nor the following frames should pulse.
            for (frame in 1L..8L) assertEquals(40, width(frame * 16))
            trigger++
            (9L..75L).map { width(it * 16) }
        } finally {
            scene.close()
        }
    }
}
