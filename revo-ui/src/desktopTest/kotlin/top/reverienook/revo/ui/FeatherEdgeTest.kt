// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class FeatherEdgeTest {
    @Test
    fun solidEdgeOverlayMatchesTheCompositedScrollMask() {
        val background = Color(0xff6883a6)
        fun stripe(opaque: Boolean): List<Color> {
            val scene = ImageComposeScene(100, 100) {
                RevoTheme(RevoStyle(motion = RevoMotion.Off)) {
                    val scroll = rememberScrollState(40)
                    Box(Modifier.fillMaxSize().background(background)) {
                        val fade = if (opaque) Modifier.verticalFeatherEdge(scroll, background)
                        else Modifier.verticalFeatherEdge(scroll)
                        Box(Modifier.fillMaxSize().then(fade).verticalScroll(scroll)) {
                            Box(Modifier.height(200.dp).fillMaxSize().background(Color.White))
                        }
                    }
                }
            }
            return try {
                repeat(4) { scene.render(it * 16_000_000L).close() }
                scene.render(100_000_000L).use { image ->
                    val pixels = image.toComposeImageBitmap().toPixelMap()
                    List(100) { y -> pixels[50, y] }
                }
            } finally {
                scene.close()
            }
        }
        val masked = stripe(false)
        val solid = stripe(true)
        assertTrue(solid.first().red < 0.5f && solid.last().red < 0.5f)
        assertEquals(Color.White, solid[50])
        for (i in solid.indices) {
            assertEquals(masked[i].red, solid[i].red, 0.01f)
            assertEquals(masked[i].green, solid[i].green, 0.01f)
            assertEquals(masked[i].blue, solid[i].blue, 0.01f)
        }
    }
}
