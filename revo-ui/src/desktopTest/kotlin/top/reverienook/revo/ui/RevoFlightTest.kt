// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.test.*

@OptIn(ExperimentalComposeUiApi::class)
class RevoFlightTest {
    private class Stage(val animateRows: Boolean) {
        var scale = 1f
        private val duration = object : MotionDurationScale {
            override val scaleFactor: Float get() = scale
        }
        var motion by mutableStateOf(RevoMotion.Smooth)
        var hasSource by mutableStateOf(true)
        var items by mutableStateOf(listOf<Int>())
        lateinit var flights: RevoFlightScope
        private var time = 0L
        private val scene = ImageComposeScene(200, 160, coroutineContext = duration) {
            RevoTheme(RevoStyle(motion = motion)) {
                RevoFlightHost(Modifier.fillMaxSize()) {
                    flights = this
                    Box(Modifier.fillMaxSize()) {
                        // The real item is clipped to the list except during the flight.
                        Box(Modifier.offset(70.dp, 10.dp).size(120.dp, 62.dp).clipToBounds()) {
                            items.forEachIndexed { index, id ->
                                key(id) {
                                    val color = if (id == 1) Color.Red else Color.Blue
                                    val goal = (40 - 28 * index).dp
                                    val rise = if (animateRows) animateDpAsState(goal, motion.spatial(305)) else null
                                    Box(Modifier.offset { IntOffset(60, (rise?.value ?: goal).roundToPx()) }
                                        .flightTarget(id).size(14.dp).background(color))
                                }
                            }
                        }
                        if (hasSource) Box(Modifier.offset(12.dp, 124.dp).size(14.dp).flightSource())
                    }
                }
            }
        }

        fun render(n: Int = 1) = repeat(n) { scene.render(++time * 8_000_000L).close() }

        // Sample every 8 ms so even two coalesced draws fit within one 60 Hz frame.
        fun positions(): Map<Int, IntOffset> {
            Snapshot.sendApplyNotifications()
            return scene.render(++time * 8_000_000L).use { image ->
                val pixels = image.toComposeImageBitmap().toPixelMap()
                val left = mutableMapOf<Int, IntOffset>()
                for (y in 0 until 160) for (x in 0 until 200) {
                    val pixel = pixels[x, y]
                    if (pixel.alpha < 0.7f) continue
                    val id = if (pixel.red > 0.8f) 1 else 2
                    val first = left.getOrPut(id) { IntOffset(x, y) }
                    assertTrue(abs(first.x - x) <= 14 && y - first.y <= 14, "duplicate $id at $x,$y and $first")
                }
                left
            }
        }

        fun send(id: Int) = Snapshot.withMutableSnapshot {
            flights.launchFlight(id)
            items = listOf(id) + items
        }

        fun close() = scene.close()
    }

    private fun stage(animateRows: Boolean = false, check: Stage.() -> Unit) {
        val stage = Stage(animateRows)
        try {
            stage.render(4)
            stage.check()
        } finally {
            stage.close()
        }
    }

    @Test
    fun launchedItemCrossesListClipAndFollowsAnInterruptedDestination() = stage {
        send(1)
        assertFalse(flights.sourceClear)
        val first = List(16) { positions()[1] }
        assertEquals(IntOffset(12, 124), first.first(), "$first")
        assertTrue(first.all { it != null }, "$first")
        assertTrue(first.last()!!.x in 34..115, "$first")
        assertTrue(flights.sourceClear)
        send(2)
        val rest = List(80) { positions() }
        assertEquals(IntOffset(12, 124), rest.first()[2], "$rest")
        assertTrue(rest.all { it.size == 2 }, "$rest")
        val path = first.filterNotNull() + rest.map { it.getValue(1) }
        assertTrue(path.zipWithNext().all { (a, b) -> abs(a.x - b.x) < 24 && abs(a.y - b.y) < 19 }, "$path")
        assertEquals(mapOf(1 to IntOffset(130, 22), 2 to IntOffset(130, 50)), rest.last())
        assertTrue(flights.sourceClear)
    }

    @Test
    fun animatedPlacementCarriesAnUnfinishedFlightWithoutASecondSpring() = stage(animateRows = true) {
        send(1)
        render(18)
        send(2)
        val separation = List(60) {
            val points = positions()
            points.getValue(2).y - points.getValue(1).y
        }
        assertTrue(separation.min() >= 21, "$separation")
        assertEquals(28, separation.last())
    }

    @Test
    fun disablingBeforeTheFirstLayoutClearsPendingFlights() = stage {
        send(1)
        Snapshot.withMutableSnapshot { motion = RevoMotion.Off }
        assertEquals(IntOffset(130, 50), positions()[1])
        assertTrue(flights.sourceClear)
        Snapshot.withMutableSnapshot { motion = RevoMotion.Smooth }
        assertEquals(IntOffset(130, 50), positions()[1])
    }

    @Test
    fun missingTargetsExpireAndRemovedItemsCannotReplay() = stage {
        flights.launchFlight(1)
        render(4)
        assertTrue(flights.sourceClear)
        Snapshot.withMutableSnapshot { items = listOf(1) }
        assertEquals(IntOffset(130, 50), positions()[1])
        send(2)
        render(3)
        Snapshot.withMutableSnapshot { items = emptyList() }
        render(2)
        assertTrue(flights.sourceClear)
        Snapshot.withMutableSnapshot { items = listOf(2) }
        assertEquals(IntOffset(130, 50), positions()[2])
    }

    @Test
    fun systemMotionScaleCanStopAnActiveFlightAndSuppressNewOnes() = stage {
        send(1)
        render(7)
        assertFalse(flights.sourceClear)
        scale = 0f
        render(3)
        assertTrue(flights.sourceClear)
        assertEquals(IntOffset(130, 50), positions()[1])
        send(2)
        assertTrue(flights.sourceClear)
        assertEquals(IntOffset(130, 50), positions()[2])
    }

    @Test
    fun offSettlesRunningItemsAndMissingSourcesNeverHideNewContent() = stage {
        send(1)
        render(4)
        Snapshot.withMutableSnapshot { motion = RevoMotion.Off }
        assertEquals(IntOffset(130, 50), positions()[1])
        assertTrue(flights.sourceClear)
        send(2)
        assertEquals(IntOffset(130, 50), positions()[2])
        Snapshot.withMutableSnapshot {
            motion = RevoMotion.Smooth
            hasSource = false
            items = emptyList()
        }
        render(2)
        send(1)
        assertTrue(flights.sourceClear)
        assertEquals(IntOffset(130, 50), positions()[1])
    }
}
