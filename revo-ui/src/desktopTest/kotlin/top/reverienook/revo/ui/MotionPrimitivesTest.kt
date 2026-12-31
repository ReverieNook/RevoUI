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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.test.*
import kotlinx.coroutines.Dispatchers

@OptIn(ExperimentalComposeUiApi::class)
internal class MotionScene(
    width: Int,
    height: Int,
    direction: LayoutDirection = LayoutDirection.Ltr,
    density: Float = 1f,
    primary: Color = Color.Red,
    content: @Composable () -> Unit,
) : AutoCloseable {
    var motion by mutableStateOf(RevoMotion.Smooth)
    var scale = 1f
    private val duration = object : MotionDurationScale {
        override val scaleFactor: Float get() = scale
    }
    private var time = 0L
    // Keep pointer dispatch and recomposition on the render thread, as in ImageComposeScene's default.
    private val scene = ImageComposeScene(
        width, height, density = Density(density), coroutineContext = Dispatchers.Unconfined + duration,
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides direction) {
            RevoTheme(RevoStyle(motion = motion, primary = primary)) { content() }
        }
    }

    fun frame(ms: Int = 16): PixelMap {
        time += ms * 1_000_000L
        Snapshot.sendApplyNotifications()
        scene.render(time).close()
        return scene.render(time).use { it.toComposeImageBitmap().toPixelMap() }
    }

    fun settle() = repeat(4) { frame(180) }

    fun pointer(type: PointerEventType, x: Float, y: Float) {
        scene.sendPointerEvent(type, Offset(x, y))
    }

    override fun close() = scene.close()
}

class MotionPrimitivesTest {
    @Test
    fun positionKeepsAStableReaderAcrossSpeedChangesAndRetainsMomentumOnReversal() {
        var target by mutableFloatStateOf(12f)
        var tracking by mutableStateOf(false)
        var period by mutableIntStateOf(300)
        lateinit var position: State<Float>
        MotionScene(8, 8) {
            position = rememberRevoPosition(target, tracking, period, visibilityThreshold = Float.NaN)
        }.use { scene ->
            scene.settle()
            val reader = position
            target = 112f
            repeat(4) { scene.frame() }
            val crossing = reader.value
            assertTrue(crossing in 22f..82f)
            target = 0f
            scene.frame(0)
            assertEquals(crossing, reader.value, 0.01f)
            scene.frame(4)
            assertTrue(reader.value > crossing, "The old velocity should carry over into the turn")
            scene.settle()
            assertEquals(0f, reader.value)
            tracking = true
            target = 75f
            scene.frame()
            assertSame(reader, position)
            assertEquals(75f, reader.value)
            tracking = false
            scene.motion = RevoMotion.Fast
            target = 30f
            scene.frame()
            assertSame(reader, position)
            assertTrue(reader.value in 30f..75f)
            period = 0
            scene.frame(0)
            assertEquals(30f, reader.value)
            target = Float.NaN
            scene.frame(0)
            assertEquals(0f, reader.value)
            period = 220
            target = 1f
            scene.scale = 0f
            repeat(2) { scene.frame() }
            assertEquals(1f, reader.value)
        }
    }

    @Test
    fun aDragCanTakeOverAFlightAndReleaseOnTheSameFrameWithoutRewinding() {
        var target by mutableFloatStateOf(0f)
        var tracking by mutableStateOf(false)
        lateinit var position: State<Float>
        MotionScene(8, 8) {
            position = rememberRevoPosition(target, tracking)
        }.use { scene ->
            scene.settle()
            target = 1f
            repeat(4) { scene.frame() }
            assertTrue(position.value in 0.1f..0.8f)
            tracking = true
            scene.frame(0)
            assertEquals(1f, position.value)
            tracking = false
            scene.frame(0)
            assertEquals(1f, position.value)
            scene.frame()
            assertEquals(1f, position.value)
        }
    }

    @Test
    fun aCancelledDragReturnsFromItsLastVisibleSampleEvenWithoutAnotherClockTick() {
        var target by mutableFloatStateOf(0.8f)
        var tracking by mutableStateOf(false)
        lateinit var position: State<Float>
        MotionScene(8, 8) {
            position = rememberRevoPosition(target, tracking)
        }.use { scene ->
            scene.settle()
            tracking = true
            target = 0.36f
            scene.frame(0)
            assertEquals(0.36f, position.value)
            tracking = false
            target = 0.8f
            scene.frame(0)
            assertEquals(0.36f, position.value)
            repeat(4) { scene.frame() }
            assertTrue(position.value in 0.46f..0.77f)
            scene.motion = RevoMotion.Off
            scene.frame(0)
            assertEquals(0.8f, position.value)
            scene.motion = RevoMotion.Smooth
            scene.frame()
            assertEquals(0.8f, position.value)
        }
    }

    @Test
    fun trailRetargetsWithoutTeleportingAndOffCancelsEveryChannel() {
        var target by mutableFloatStateOf(0f)
        var period by mutableIntStateOf(210)
        lateinit var trail: RevoTrail
        lateinit var value: State<Float>
        lateinit var tint: State<Color>
        MotionScene(32, 32) {
            trail = rememberRevoTrail(target, period)
            value = revoFloat(target, RevoTheme.motion.spatial(340), "test")
            tint = revoColor(if (target > 0f) Color.Red else Color.Blue, label = "test")
        }.use { scene ->
            scene.settle()
            target = 100f
            repeat(5) { scene.frame() }
            assertTrue(trail.head > trail.tail && trail.tail > 0f)
            assertTrue(value.value in 1f..98f)
            val center = trail.center
            target = -10f
            scene.frame()
            assertTrue(abs(trail.center - center) < 24f)
            scene.motion = RevoMotion.Off
            scene.frame()
            assertEquals(-10f, trail.head)
            assertEquals(-10f, trail.tail)
            assertEquals(-10f, value.value)
            assertEquals(Color.Blue, tint.value)
            scene.motion = RevoMotion.Fast
            scene.frame()
            assertEquals(-10f, trail.center)
            period = 0
            target = 50f
            scene.frame()
            assertEquals(50f, trail.head)
            target = Float.NaN
            scene.settle()
            assertEquals(0f, trail.center)
        }
    }

    @Test
    fun movingItemKeepsVelocityAndClickBoundsWhileItsParentMovesImmediately() {
        var gap by mutableIntStateOf(10)
        var parent by mutableIntStateOf(0)
        var clicks = 0
        MotionScene(270, 44) {
            Row(Modifier.offset(x = parent.dp)) {
                Spacer(Modifier.width(gap.dp))
                Box(Modifier.revoPlacement().size(32.dp).background(Color.Red).clickable { clicks++ })
            }
        }.use { scene ->
            fun left(): Int {
                val pixels = scene.frame()
                return (0 until 270).first { pixels[it, 16].alpha > 0.5f }
            }
            scene.settle()
            assertEquals(10, left())
            gap = 190
            val path = List(7) { left() }
            assertEquals(10, path.first(), "$path")
            assertTrue(path.last() in 45..165, "$path")
            val x = path.last() + 16f
            scene.pointer(PointerEventType.Press, x, 16f)
            scene.pointer(PointerEventType.Release, x, 16f)
            scene.frame(0) // Dispatch the tap without advancing the spring.
            assertEquals(1, clicks)
            gap = 25
            val back = List(42) { left() }
            assertTrue((path + back).zipWithNext().all { (a, b) -> abs(a - b) <= 30 }, "$path $back")
            assertEquals(25, back.last())
            parent = 50
            assertEquals(75, left())
            gap = 160
            scene.frame()
            scene.motion = RevoMotion.Off
            assertEquals(210, left())
        }
    }

    @Test
    fun placementStopsEvenDuringALongSpringWhenTheSystemDisablesMotion() {
        var gap by mutableIntStateOf(0)
        MotionScene(180, 24) {
            Row {
                Spacer(Modifier.width(gap.dp))
                Box(Modifier.revoPlacement(durationMillis = 10_000).size(20.dp).background(Color.Red))
            }
        }.use { scene ->
            scene.settle()
            gap = 140
            repeat(4) { scene.frame() }
            scene.scale = 0f
            assertEquals(Color.Red, scene.frame()[150, 10])
            gap = 20
            assertEquals(Color.Red, scene.frame()[30, 10])
        }
    }

    @Test
    fun resizingAroundCenterKeepsTheChildAlignedDuringAReversalAndStopsImmediately() {
        var target by mutableIntStateOf(40)
        var width = 0
        var enabled by mutableStateOf(true)
        MotionScene(220, 48) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Box(
                    Modifier.onSizeChanged { width = it.width }.background(Color.Red)
                        .revoResize(Alignment.Center, enabled = enabled).size(target.dp, 32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.size(8.dp).background(Color.Blue))
                }
            }
        }.use { scene ->
            fun measure(): Int {
                val frame = scene.frame()
                assertEquals(Color.Blue, frame[110, 24])
                return width
            }
            scene.settle()
            assertEquals(40, measure())
            target = 200
            val widths = List(6) { measure() }
            assertTrue(widths.last() in 70..165, "$widths")
            target = 60
            assertTrue(abs(measure() - widths.last()) < 26)
            scene.motion = RevoMotion.Off
            assertEquals(60, measure())
            scene.motion = RevoMotion.Smooth
            target = 180
            enabled = false
            assertEquals(180, measure())
        }
    }

    @Test
    fun shakeIsAnImpulseWithNoInitialMotionOrEchoWhenCleared() {
        var error by mutableStateOf<Int?>(null)
        MotionScene(120, 48) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Box(Modifier.revoShake(error, 8.dp).size(24.dp).background(Color.Red))
            }
        }.use { scene ->
            fun left(): Int {
                val pixels = scene.frame()
                return (0 until 120).first { pixels[it, 24].alpha > 0.5f }
            }
            repeat(5) { assertEquals(48, left()) }
            error = 1
            val path = List(45) { left() }
            assertTrue(path.min() in 40..44 && path.max() in 49..53, "$path")
            assertEquals(48, path.last())
            error = null
            repeat(6) { assertEquals(48, left()) }
            error = 2
            repeat(4) { left() }
            scene.motion = RevoMotion.Off
            assertEquals(48, left())
            error = 3
            repeat(8) { assertEquals(48, left()) }
        }
    }

    @Test
    fun swapShowsBothLayersThenDisposesStaleContentOnReversalOrOff() {
        val mounted = mutableSetOf<Int>()
        var label by mutableIntStateOf(0)
        MotionScene(120, 48) {
            RevoSwap(label, edge = RevoEdge.End) { n ->
                DisposableEffect(n) {
                    mounted.add(n)
                    onDispose { mounted.remove(n) }
                }
                Box(Modifier.size((48 + n * 24).dp, 40.dp).background(if (n == 0) Color.Red else Color.Blue))
            }
        }.use { scene ->
            scene.settle()
            assertEquals(setOf(0), mounted)
            label = 1
            repeat(3) { scene.frame() }
            assertEquals(setOf(0, 1), mounted)
            label = 0
            scene.settle()
            assertEquals(setOf(0), mounted)
            assertEquals(Color.Red, scene.frame()[24, 20])
            label = 2
            scene.frame()
            scene.motion = RevoMotion.Off
            assertEquals(Color.Blue, scene.frame()[80, 20])
            assertEquals(setOf(2), mounted)
        }
        assertTrue(mounted.isEmpty())
    }
}
