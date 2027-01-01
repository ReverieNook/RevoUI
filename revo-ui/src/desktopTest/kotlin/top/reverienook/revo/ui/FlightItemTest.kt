// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsContext
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.platform.LocalGraphicsContext
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.test.*

@OptIn(ExperimentalComposeUiApi::class)
class FlightItemTest {
    private class Stage : AutoCloseable {
        var expanded by mutableStateOf(false)
        var visible by mutableStateOf(true)
        var pair by mutableStateOf(false)
        var scroll by mutableIntStateOf(0)
        var motion by mutableStateOf(RevoMotion.Smooth)
        var period by mutableIntStateOf(320)
        var scale = 1f
        var clicks = 0
        private var now = 0L
        private val factor = object : MotionDurationScale {
            override val scaleFactor: Float get() = scale
        }
        private val scene = ImageComposeScene(242, 160, coroutineContext = factor) {
            RevoTheme(RevoStyle(motion = motion)) {
                RevoFlightHost(Modifier.fillMaxSize()) {
                    for (slot in listOf(false, true)) {
                        val x = if (slot) 174 else 12
                        val y = if (slot) 24 else 124
                        val size = if (slot) 40 else 20
                        BoxWithConstraints(Modifier.offset((x + scroll).dp, y.dp).size(56.dp, size.dp).clipToBounds()) {
                            if (visible && slot == expanded) {
                                Box(
                                    Modifier.flightItem(1, slot, period, if (pair) 22.dp else 0.dp)
                                        .size(size.dp).background(Color.Red)
                                        .clickable { clicks++ },
                                )
                            }
                            if (pair && slot != expanded) {
                                Box(Modifier.flightItem(2, slot, period, 22.dp).size(size.dp).background(Color.Blue))
                            }
                        }
                    }
                }
            }
        }

        fun frame(red: Boolean = true): IntRect? {
            Snapshot.sendApplyNotifications()
            return scene.render(++now * 8_000_000L).use { image ->
                val pixels = image.toComposeImageBitmap().toPixelMap()
                var left = pixels.width
                var top = pixels.height
                var right = -1
                var bottom = -1
                for (y in 0 until pixels.height) for (x in 0 until pixels.width) {
                    val pixel = pixels[x, y]
                    if (pixel.alpha < 0.6f || (if (red) pixel.red else pixel.blue) < 0.9f) continue
                    left = minOf(left, x)
                    top = minOf(top, y)
                    right = maxOf(right, x)
                    bottom = maxOf(bottom, y)
                }
                if (right == -1) return@use null
                IntRect(left, top, right + 1, bottom + 1).also {
                    assertTrue(it.width <= 41 && it.height <= 41, "Duplicated at $now: $it")
                }
            }
        }

        fun tile() = assertNotNull(frame(), "Missing tile at $now")

        fun tap(x: Float, y: Float) {
            scene.sendPointerEvent(PointerEventType.Press, Offset(x, y))
            scene.sendPointerEvent(PointerEventType.Release, Offset(x, y))
        }

        fun advance(n: Int = 84) = repeat(n) { scene.render(++now * 8_000_000L).close() }

        override fun close() = scene.close()
    }

    private val start = IntRect(12, 124, 32, 144)
    private val end = IntRect(174, 24, 214, 64)

    @Test
    fun aMovingItemKeepsItsInnerSizeWithPaddingAndDifferentParentClips() {
        var away by mutableStateOf(false)
        val scene = ImageComposeScene(220, 64) {
            RevoTheme {
                RevoFlightHost(Modifier.padding(horizontal = 10.dp)) {
                    Row {
                        repeat(2) { i ->
                            Box(Modifier.size(100.dp, 60.dp).clipToBounds(), Alignment.Center) {
                                if (away == (i == 1)) {
                                    Box(
                                        Modifier.padding(if (away) 12.dp else 4.dp)
                                            .flightItem("tile", i).size(20.dp).background(Color.Red),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        try {
            var time = 0L
            fun frame() = scene.render(++time * 8_000_000L).use { image ->
                val pixels = image.toComposeImageBitmap().toPixelMap()
                val red = (0 until pixels.width).filter { pixels[it, 30].alpha > 0.5f }
                assertTrue(red.size in 19..21, "Padding changed the visual at $time: $red")
                red.first()
            }
            repeat(3) { assertEquals(50, frame()) }
            away = true
            val path = List(92) { frame() }
            assertEquals(50, path.first())
            assertTrue(path.any { it in 85..116 })
            assertEquals(150, path.last())
        } finally {
            scene.close()
        }
    }

    @Test
    fun keyedRecompositionKeepsTheSameBackingLayersUntilRemovalOrHostDisposal() {
        val layers = mutableSetOf<GraphicsLayer>()
        var swap by mutableStateOf(false)
        var count by mutableIntStateOf(2)
        var motion by mutableStateOf(RevoMotion.Smooth)
        val scene = ImageComposeScene(180, 80) {
            val parent = LocalGraphicsContext.current
            val graphics = remember(parent) {
                object : GraphicsContext by parent {
                    override fun createGraphicsLayer() = parent.createGraphicsLayer().also { layers.add(it) }
                    override fun releaseGraphicsLayer(layer: GraphicsLayer) {
                        check(layers.remove(layer))
                        parent.releaseGraphicsLayer(layer)
                    }
                }
            }
            CompositionLocalProvider(LocalGraphicsContext provides graphics) {
                RevoTheme(RevoStyle(motion = motion)) {
                    RevoFlightHost {
                        Row {
                            repeat(count) { slot ->
                                val id = if (swap) 1 - slot else slot
                                Box(Modifier.size(90.dp, 80.dp), Alignment.Center) {
                                    key(id) {
                                        Spacer(
                                            Modifier.flightItem(id, slot, arcHeight = 20.dp)
                                                .size(if (slot == 0) 30.dp else 20.dp)
                                                .background(if (id == 0) Color.Red else Color.Blue),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        try {
            var now = 0L
            fun frame() = scene.render(++now * 16_000_000L)
            repeat(3) { frame().close() }
            val original = layers.toSet()
            assertEquals(2, original.size)
            repeat(54) { tick ->
                if (tick % 7 == 0) swap = !swap
                frame().use { image ->
                    val pixels = image.toComposeImageBitmap().toPixelMap()
                    var red = 0
                    var blue = 0
                    for (y in 0 until 80 step 2) for (x in 0 until 180 step 2) {
                        val pixel = pixels[x, y]
                        if (pixel.red > 0.8f) red++
                        if (pixel.blue > 0.8f) blue++
                    }
                    assertTrue(red > 65 && blue > 65, "At $tick red=$red blue=$blue")
                }
                assertEquals(original, layers)
            }
            count = 1
            repeat(4) { frame().close() }
            assertEquals(1, layers.size)
            motion = RevoMotion.Off
            repeat(4) { frame().close() }
            assertTrue(layers.isEmpty())
            motion = RevoMotion.Smooth
            repeat(2) { frame().close() }
            assertEquals(1, layers.size)
        } finally {
            scene.close()
        }
        assertTrue(layers.isEmpty())
    }

    @Test
    fun swappingKeysInsideUnchangedLayoutsReusesTheVisibleBoundsAndKeepsBothItemsVisible() {
        var swap by mutableStateOf(false)
        val scene = ImageComposeScene(240, 110) {
            RevoTheme {
                RevoFlightHost {
                    Row(Modifier.fillMaxSize()) {
                        repeat(2) { slot ->
                            val red = (slot == 0) != swap
                            Box(Modifier.width(120.dp).fillMaxHeight().clipToBounds(), Alignment.Center) {
                                Box(
                                    Modifier.flightItem(red, slot, arcHeight = 22.dp).size(30.dp)
                                        .background(if (red) Color.Red else Color.Blue),
                                )
                            }
                        }
                    }
                }
            }
        }
        try {
            var now = 0L
            fun center(): Offset = scene.render(++now * 8_000_000L).use { image ->
                val pixels = image.toComposeImageBitmap().toPixelMap()
                var xSum = 0
                var ySum = 0
                var reds = 0
                var blues = 0
                for (y in 0 until 110) for (x in 0 until 240) {
                    val pixel = pixels[x, y]
                    if (pixel.alpha < 0.5f) continue
                    if (pixel.red > 0.8f) {
                        xSum += x
                        ySum += y
                        reds++
                    } else if (pixel.blue > 0.8f) blues++
                }
                assertTrue(reds in 840..962 && blues in 840..962, "At $now red=$reds blue=$blues")
                Offset(xSum.toFloat() / reds, ySum.toFloat() / reds)
            }
            repeat(2) { assertEquals(59.5f, center().x) }
            swap = true
            val forward = List(36) { center() }
            assertEquals(59.5f, forward.first().x)
            assertTrue(forward.any { it.x in 101f..139f && it.y < 36f }, forward.take(20).toString())
            assertTrue(forward.last().x > 170f)
            swap = false
            val returning = List(100) { center() }
            assertTrue(returning.any { it.x in 101f..139f && it.y < 36f })
            swap = true
            repeat(100) { center() }
            assertEquals(179.5f, center().x)
            swap = false
            val reverse = List(65) { center() }
            assertTrue(reverse.any { it.x in 101f..139f && it.y > 73f })
            assertEquals(59.5f, reverse.last().x)
        } finally {
            scene.close()
        }
    }

    @Test
    fun transferCrossesClipsWithOneGrowingLayerAndOnlyTheDestinationIsClickable() {
        Stage().use { stage ->
            assertEquals(start, stage.tile())
            stage.expanded = true
            val path = List(24) { stage.tile() }
            assertEquals(start, path.first())
            assertTrue(path.any { it.left in 76..123 && it.width in 27..34 }, path.toString())
            assertTrue(path.zipWithNext().all { (a, b) -> b.left - a.left in 0..22 }, path.toString())
            stage.tap(20f, 134f)
            stage.tap(188f, 40f)
            assertEquals(1, stage.clicks)
            stage.advance()
            assertEquals(end, stage.tile())
            stage.expanded = false
            assertEquals(end, stage.tile())
            stage.advance()
            assertEquals(start, stage.tile())
        }
    }

    @Test
    fun reversalRetainsVelocityAndAnotherKeyCanPassInTheOppositeDirection() {
        Stage().use { stage ->
            stage.pair = true
            stage.advance(3)
            stage.expanded = true
            stage.advance(9)
            val forward = stage.tile()
            assertTrue(forward.left in 38..92, forward.toString())
            assertTrue(assertNotNull(stage.frame(false)).left in 70..152)
            stage.expanded = false
            val returning = List(40) { stage.tile() }
            assertTrue(returning.first().left > forward.left, "Velocity was lost: $forward, ${returning.take(4)}")
            assertTrue(returning.zipWithNext().all { (a, b) -> abs(b.left - a.left) <= 21 }, returning.toString())
            stage.advance()
            assertEquals(start, stage.tile())
            assertEquals(end, stage.frame(false))
        }
    }

    @Test
    fun sameSlotMovementIsImmediateAndDetachedKeysCannotReplay() {
        Stage().use { stage ->
            stage.advance(3)
            stage.scroll = 12
            assertEquals(IntRect(24, 124, 44, 144), stage.tile())
            stage.expanded = true
            stage.advance(9)
            stage.visible = false
            assertNull(stage.frame())
            stage.advance(3)
            stage.expanded = false
            stage.visible = true
            assertEquals(IntRect(24, 124, 44, 144), stage.tile())
        }
    }

    @Test
    fun disablingAMoveSnapsTheLayerEvenWithTheDestinationUnchanged() {
        for (disable in 0..2) Stage().use { stage ->
            stage.advance(3)
            stage.expanded = true
            stage.advance(12)
            assertTrue(stage.tile().left in 40..134)
            when (disable) {
                0 -> stage.motion = RevoMotion.Off
                1 -> stage.period = 0
                else -> stage.scale = 0f
            }
            stage.advance(2)
            assertEquals(end, stage.tile())
            stage.expanded = false
            assertEquals(start, stage.tile())
            stage.motion = RevoMotion.Smooth
            stage.period = 320
            stage.scale = 1f
            stage.advance(10)
            assertEquals(start, stage.tile())
        }
    }
}
