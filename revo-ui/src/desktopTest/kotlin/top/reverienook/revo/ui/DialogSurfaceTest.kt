// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class DialogSurfaceTest {
    @Test
    fun pressingDraggingAndReleasingAnywhereDoesNotMoveTheSurface() {
        for (motion in RevoMotion.entries) {
            val scene = ImageComposeScene(280, 180) {
                RevoTheme(RevoStyle(motion = motion)) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Box(Modifier.size(220.dp, 120.dp).revoDialogSurface().background(Color.Red))
                    }
                }
            }
            try {
                var frame = 0L
                fun bounds(): List<Int> {
                    repeat(12) { scene.render(++frame * 16_000_000L).close() }
                    return scene.render(++frame * 16_000_000L).use {
                        val pixels = it.toComposeImageBitmap().toPixelMap()
                        val x = (0 until pixels.width).filter { pixels[it, 90].red > 0.9f }
                        val y = (0 until pixels.height).filter { pixels[140, it].red > 0.9f }
                        listOf(x.first(), x.last(), y.first(), y.last())
                    }
                }
                repeat(5) { bounds() }
                val rest = bounds()
                assertEquals(listOf(30, 249, 30, 149), rest)
                scene.sendPointerEvent(PointerEventType.Press, Offset(227f, 51f), type = PointerType.Touch)
                assertEquals(rest, bounds())
                scene.sendPointerEvent(PointerEventType.Move, Offset(53f, 129f), type = PointerType.Touch)
                assertEquals(rest, bounds())
                scene.sendPointerEvent(PointerEventType.Release, Offset(53f, 129f), type = PointerType.Touch)
                assertEquals(rest, bounds())
            } finally {
                scene.close()
            }
        }
    }

    @Test
    fun modalControlsKeepTheirCenterAndStillClick() {
        var clicks = 0
        val scene = ImageComposeScene(300, 100) {
            RevoTheme {
                CompositionLocalProvider(LocalFixedSurface provides true) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        RevoButton({ clicks++ }, Modifier.size(220.dp, 56.dp)) {}
                    }
                }
            }
        }
        try {
            scene.render(0).close()
            scene.sendPointerEvent(PointerEventType.Press, Offset(230f, 50f), type = PointerType.Touch)
            for (frame in 1..24) scene.render(frame * 16_000_000L).close()
            scene.render(400_000_000L).use {
                val pixels = it.toComposeImageBitmap().toPixelMap()
                val x = (0 until 300).filter { pixels[it, 50].alpha > 0.5f }
                assertEquals(299, x.first() + x.last())
            }
            scene.sendPointerEvent(PointerEventType.Release, Offset(230f, 50f), type = PointerType.Touch)
            assertEquals(1, clicks)
        } finally {
            scene.close()
        }
    }

    @Test
    fun cornersAreSymmetricConvexAndRespectSquareEdgesAndPills() {
        fun outline(top: Int, bottom: Int = top, size: Size = Size(240f, 120f)) =
            RevoSmoothCornerShape(top.dp, top.dp, bottom.dp, bottom.dp).createOutline(size, LayoutDirection.Rtl, Density(1f))
        assertIs<Outline.Rectangle>(outline(0))
        assertIs<Outline.Rectangle>(outline(24, size = Size.Zero))
        assertIs<Outline.Rounded>(outline(100))
        for (r in listOf(1, 6, 18, 24, 40, 59)) {
            assertTrue(assertIs<Outline.Generic>(outline(r)).path.isConvex, "radius=$r")
            assertTrue(assertIs<Outline.Generic>(outline(r, 0)).path.isConvex, "sheet radius=$r")
        }
        val scene = ImageComposeScene(240, 120) {
            Box(Modifier.fillMaxSize().clip(RevoSmoothCornerShape(24.dp, 24.dp, 0.dp, 0.dp)).background(Color.Red))
        }
        try {
            scene.render().use {
                val pixels = it.toComposeImageBitmap().toPixelMap()
                assertEquals(0f, pixels[0, 0].alpha)
                assertEquals(1f, pixels[0, 119].alpha)
                assertEquals(1f, pixels[239, 119].alpha)
                for (y in 0..40) for (x in 0..40) {
                    assertEquals(pixels[x, y].alpha, pixels[239 - x, y].alpha, 0.12f)
                }
            }
        } finally {
            scene.close()
        }
    }

    @Test
    fun dockedEdgesStaySquareWhenLayoutDirectionChanges() {
        val shape = RevoSmoothCornerShape(topStart = 20.dp, bottomEnd = 14.dp)
        for (direction in listOf(LayoutDirection.Ltr, LayoutDirection.Rtl)) {
            val outline = shape.createOutline(Size(72f, 90f), direction, Density(1.5f))
            assertTrue(assertIs<Outline.Generic>(outline).path.isConvex)
            val scene = ImageComposeScene(72, 90) {
                CompositionLocalProvider(LocalLayoutDirection provides direction) {
                    Box(Modifier.fillMaxSize().clip(shape).background(Color.Red))
                }
            }
            try {
                scene.render().use {
                    val pixels = it.toComposeImageBitmap().toPixelMap()
                    val start = if (direction == LayoutDirection.Ltr) 0 else 71
                    val end = 71 - start
                    assertEquals(0f, pixels[start, 0].alpha)
                    assertEquals(1f, pixels[end, 0].alpha)
                    assertEquals(1f, pixels[start, 89].alpha)
                    assertEquals(0f, pixels[end, 89].alpha)
                }
            } finally {
                scene.close()
            }
        }
    }
}
