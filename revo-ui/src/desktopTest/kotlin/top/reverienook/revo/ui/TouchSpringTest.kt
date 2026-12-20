// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class TouchSpringTest {
    private fun ImageComposeScene.center(frame: Int): Float = render(frame * 16_000_000L).use { image ->
        val pixels = image.toComposeImageBitmap().toPixelMap()
        val bounds = (0 until pixels.width).filter { pixels[it, pixels.height / 2].alpha > 0.25f }
        (bounds.first() + bounds.last() + 1) / 2f
    }

    @Test
    fun buttonsFollowTheFingerReboundAndClickOnce() {
        for (compact in listOf(false, true)) {
            var clicks = 0
            val scene = ImageComposeScene(300, 100) {
                RevoTheme {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        val button = Modifier.size(220.dp, 56.dp)
                        if (compact) RevoTextButton({ clicks++ }, button) {}
                        else RevoButton({ clicks++ }, button, primary = false) {}
                    }
                }
            }
            try {
                assertEquals(150f, scene.center(0))
                scene.sendPointerEvent(PointerEventType.Press, Offset(230f, 50f))
                for (frame in 1..25) scene.center(frame)
                assertTrue(scene.center(26) >= 153f)
                val left = Offset(70f, 50f)
                scene.sendPointerEvent(PointerEventType.Move, left)
                for (frame in 27..51) scene.center(frame)
                assertTrue(scene.center(52) <= 147f)
                scene.sendPointerEvent(PointerEventType.Release, left)
                assertTrue((53..94).maxOf { scene.center(it) } > 150f)
                assertEquals(150f, scene.center(125))
                assertEquals(1, clicks)
            } finally {
                scene.close()
            }
        }
    }

    @Test
    fun disablingAnActiveButtonOrTurningMotionOffResetsTheLayer() {
        var enabled by mutableStateOf(true)
        var motion by mutableStateOf(RevoMotion.Smooth)
        var clicks = 0
        val scene = ImageComposeScene(300, 100) {
            RevoTheme(RevoStyle(motion = motion)) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    RevoButton({ clicks++ }, Modifier.size(220.dp, 56.dp), enabled = enabled) {}
                }
            }
        }
        try {
            val right = Offset(230f, 50f)
            scene.center(0)
            scene.sendPointerEvent(PointerEventType.Press, right)
            for (frame in 1..20) scene.center(frame)
            assertTrue(scene.center(21) > 153f)
            enabled = false
            for (frame in 22..24) scene.render(frame * 16_000_000L).close()
            assertEquals(150f, scene.center(25))
            scene.sendPointerEvent(PointerEventType.Release, right)
            enabled = true
            motion = RevoMotion.Off
            for (frame in 26..27) scene.render(frame * 16_000_000L).close()
            assertEquals(150f, scene.center(28))
            assertEquals(0, clicks)
            scene.sendPointerEvent(PointerEventType.Press, right)
            for (frame in 29..46) assertEquals(150f, scene.center(frame))
            scene.sendPointerEvent(PointerEventType.Release, right)
            assertEquals(150f, scene.center(47))
            assertEquals(1, clicks)
        } finally {
            scene.close()
        }
    }
}
