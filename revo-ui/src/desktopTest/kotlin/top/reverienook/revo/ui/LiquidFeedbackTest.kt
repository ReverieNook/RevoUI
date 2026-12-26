// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class LiquidFeedbackTest {
    private fun ImageComposeScene.frame(timeMs: Long): PixelMap =
        render(timeMs * 1_000_000L).use { it.toComposeImageBitmap().toPixelMap() }

    private fun PixelMap.bounds(y: Int) =
        (0 until width).filter { x -> this[x, y].alpha > 0.5f }.let { it.first()..it.last() }

    @Test
    fun onlyTheCurrentPressDrivesScaleAndHighlight() {
        val source = mutableStateOf(MutableInteractionSource())
        val scene = ImageComposeScene(120, 60) {
            RevoTheme(RevoStyle(motion = RevoMotion.Fast)) {
                Box(
                    Modifier.fillMaxSize().pressScale(source.value, 0.8f)
                        .liquidHighlight(source.value, Color.White, maxAlpha = 0.6f).background(Color.Black),
                )
            }
        }
        try {
            val center = Offset(60f, 30f)
            val first = PressInteraction.Press(center)
            val second = PressInteraction.Press(center)
            scene.frame(0)
            source.value.tryEmit(first)
            scene.frame(16)
            source.value.tryEmit(second)
            scene.frame(32)
            source.value.tryEmit(PressInteraction.Cancel(first))
            for (i in 3L..25L) scene.frame(i * 16)
            val held = scene.frame(420)
            assertTrue(held.bounds(30).first >= 10)
            assertTrue(held[60, 30].red > 0.4f)
            Snapshot.withMutableSnapshot { source.value = MutableInteractionSource() }
            val reset = scene.frame(440)
            assertEquals(0..119, reset.bounds(30))
            assertEquals(Color.Black, reset[60, 30])
        } finally {
            scene.close()
        }
    }

    @Test
    fun restingGlassHasNoLightGradientOfItsOwn() {
        for (dark in listOf(false, true)) {
            val scene = ImageComposeScene(240, 80) {
                RevoTheme(RevoStyle(dark = dark)) {
                    RevoGlassCard(Modifier.fillMaxSize()) {}
                }
            }
            try {
                val frame = scene.frame(0)
                val center = frame[120, 40]
                assertTrue(center.alpha > 0.9f)
                assertEquals(center, frame[60, 12])
                assertEquals(center, frame[180, 68])
            } finally {
                scene.close()
            }
        }
    }

    @Test
    fun pressedNavigationKeepsTheSelectionFlushWithBothEdges() {
        for (dark in listOf(false, true)) {
            var clicks = 0
            val scene = ImageComposeScene(320, 80) {
                RevoTheme(RevoStyle(dark = dark)) {
                    RevoSettingCard {
                        RevoSettingNavigation("Selected", { clicks++ }, Modifier.fillMaxSize(), selected = true)
                    }
                }
            }
            try {
                val point = Offset(150f, 40f)
                val resting = scene.frame(0)[2, 40]
                scene.sendPointerEvent(PointerEventType.Press, point, type = PointerType.Touch)
                for (frame in 1L..36L) {
                    val pixels = scene.frame(frame * 16)
                    assertEquals(resting, pixels[2, 40], "Left edge at frame $frame, dark=$dark")
                    assertEquals(resting, pixels[317, 40], "Right edge at frame $frame, dark=$dark")
                }
                scene.sendPointerEvent(PointerEventType.Release, point, type = PointerType.Touch)
                for (frame in 37L..66L) {
                    val pixels = scene.frame(frame * 16)
                    assertEquals(resting, pixels[2, 40])
                    assertEquals(resting, pixels[317, 40])
                }
                assertEquals(1, clicks)
            } finally {
                scene.close()
            }
        }
    }

    @Test
    fun buttonsHaveDistinctPressedSizesAndReturnToRest() {
        for ((variant, pressedWidth) in listOf("primary" to 206, "secondary" to 194, "text" to 188)) {
            val scene = ImageComposeScene(250, 80) {
                RevoTheme(RevoStyle(motion = RevoMotion.Smooth)) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        val button = Modifier.size(200.dp, 48.dp)
                        if (variant == "text") RevoTextButton({}, button) {}
                        else RevoButton({}, button, primary = variant == "primary") {}
                    }
                }
            }
            try {
                val point = Offset(125f, 40f)
                val initial = scene.frame(0).bounds(40)
                scene.sendPointerEvent(PointerEventType.Press, point)
                for (i in 1L..36L) scene.render(i * 16_000_000L).close()
                assertEquals(pressedWidth, scene.frame(600).bounds(40).count(), variant)
                scene.sendPointerEvent(PointerEventType.Release, point)
                for (i in 39L..78L) scene.render(i * 16_000_000L).close()
                assertEquals(initial, scene.frame(1300).bounds(40), variant)
            } finally {
                scene.close()
            }
        }
    }

    @Test
    fun tapBetweenFramesStillShowsLightAndFadesOut() {
        var clicks = 0
        val scene = ImageComposeScene(200, 80) {
            RevoTheme(RevoStyle(motion = RevoMotion.Smooth)) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    RevoTextButton(
                        { clicks++ }, Modifier.size(160.dp, 44.dp), containerColor = Color.Black,
                    ) {}
                }
            }
        }
        try {
            val point = Offset(100f, 40f)
            val initial = scene.frame(0)[100, 40]
            // A touch ends on release. A mouse remaining over the button returns to hover.
            scene.sendPointerEvent(PointerEventType.Press, point, type = PointerType.Touch)
            scene.sendPointerEvent(PointerEventType.Release, point, type = PointerType.Touch)
            val glow = (1L..32L).map { scene.frame(it * 16)[100, 40].red }
            assertEquals(1, clicks)
            assertTrue(glow.max() > initial.red + 0.09f)
            assertEquals(initial.red, glow.last(), 0.005f)
        } finally {
            scene.close()
        }
    }

    @Test
    fun rapidCenterTapInScrollableGridHasAVisibleStrokeAndRebound() {
        for (card in listOf(false, true)) {
            var clicks = 0
            val scene = ImageComposeScene(300, 100) {
                RevoTheme(RevoStyle(motion = RevoMotion.Smooth)) {
                    LazyVerticalGrid(columns = GridCells.Fixed(1)) {
                        item {
                            Box(Modifier.size(300.dp, 100.dp), contentAlignment = Alignment.Center) {
                                val modifier = Modifier.size(240.dp, 56.dp)
                                if (card) {
                                    RevoGlassCard(modifier) { Box(Modifier.fillMaxSize().clickable { clicks++ }) }
                                } else {
                                    RevoButton({ clicks++ }, modifier) {}
                                }
                            }
                        }
                        item { Box(Modifier.size(300.dp)) }
                    }
                }
            }
            try {
                val initial = scene.frame(0).bounds(50).count()
                val point = Offset(150f, 50f)
                scene.sendPointerEvent(PointerEventType.Press, point)
                scene.sendPointerEvent(PointerEventType.Release, point)
                val widths = (1L..70L).map { scene.frame(it * 16).bounds(50).count() }
                assertEquals(1, clicks)
                assertTrue(widths.min() < initial && widths.max() > initial, "card=$card, widths=$widths")
                assertTrue(widths.count { it != initial } > 6)
                assertEquals(initial, widths.last())
            } finally {
                scene.close()
            }
        }
    }

    @Test
    fun glassCardTracksDragSpringsBackAndPassesTapsToChildren() {
        var taps = 0
        val scene = ImageComposeScene(320, 120) {
            RevoTheme(RevoStyle(motion = RevoMotion.Smooth)) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    RevoGlassCard(Modifier.size(260.dp, 80.dp)) {
                        Box(Modifier.fillMaxSize().clickable { taps++ })
                    }
                }
            }
        }
        try {
            val right = Offset(260f, 60f)
            val left = Offset(60f, 60f)
            val initial = scene.frame(0).bounds(60)
            fun center(timeMs: Long) = scene.frame(timeMs).bounds(60).let { (it.first + it.last) / 2f }
            scene.sendPointerEvent(PointerEventType.Press, right)
            for (i in 1L..24L) scene.render(i * 16_000_000L).close()
            assertTrue(center(400) > 164f)
            scene.sendPointerEvent(PointerEventType.Move, left)
            for (i in 26L..49L) scene.render(i * 16_000_000L).close()
            assertTrue(center(800) < 156f)
            scene.sendPointerEvent(PointerEventType.Release, left)
            assertTrue((51L..74L).map { center(it * 16) }.max() > 160f)
            assertEquals(initial, scene.frame(2000).bounds(60))
            val before = taps
            scene.sendPointerEvent(PointerEventType.Press, left)
            scene.sendPointerEvent(PointerEventType.Release, left)
            assertEquals(before + 1, taps)
        } finally {
            scene.close()
        }
    }
}
