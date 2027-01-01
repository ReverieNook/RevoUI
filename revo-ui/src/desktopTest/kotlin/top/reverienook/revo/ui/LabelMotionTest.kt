// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class LabelMotionTest {
    private class Stage(
        direction: LayoutDirection = LayoutDirection.Ltr,
        content: @Composable (Modifier) -> Unit,
    ) : AutoCloseable {
        var motion by mutableStateOf(RevoMotion.Smooth)
        private var width = 0
        private var time = 0L
        private val scene = ImageComposeScene(480, 80) {
            RevoTheme(RevoStyle(motion = motion)) {
                CompositionLocalProvider(LocalLayoutDirection provides direction) {
                    Box { content(Modifier.onSizeChanged { width = it.width }) }
                }
            }
        }

        fun frame(): Int {
            time += 16_000_000L
            scene.render(time).close()
            return width
        }

        fun tap(x: Int) {
            val point = Offset(x.toFloat(), 22f)
            scene.sendPointerEvent(PointerEventType.Press, point)
            scene.sendPointerEvent(PointerEventType.Release, point)
            frame()
        }

        override fun close() = scene.close()
    }

    @Test
    fun thePathRetiresOnlyItsSuffixAndRetiredParentsStopHandlingInput() {
        val path = listOf("A", "B", "C", "D")
        var depth by mutableIntStateOf(4)
        val visits = mutableListOf<Int>()
        Stage { modifier ->
            RevoBreadcrumbs(path.take(depth), { visits.add(it); depth = it + 1 }, "More", modifier)
        }.use { stage ->
            val full = stage.frame()
            stage.tap(80)
            stage.tap(138)
            assertEquals(listOf(1), visits)
            val widths = List(40) { stage.frame() }
            val short = widths.last()
            assertTrue(short in 65..105)
            assertTrue(widths.any { it in short + 4..full - 4 }, widths.toString())
            stage.tap(80)
            assertEquals(listOf(1), visits)
            Snapshot.withMutableSnapshot { depth = 4 }
            val opening = List(7) { stage.frame() }
            Snapshot.withMutableSnapshot { depth = 2 }
            val retreat = List(36) { stage.frame() }
            assertTrue(abs(opening.last() - retreat.first()) < 30, "Opening $opening, retreat $retreat")
            assertEquals(short, retreat.last())
            stage.tap(20)
            assertEquals(listOf(1, 0), visits)
            Snapshot.withMutableSnapshot { stage.motion = RevoMotion.Off }
            assertTrue(stage.frame() < short)
            Snapshot.withMutableSnapshot { depth = 4 }
            assertEquals(full, stage.frame())
        }
    }

    @Test
    fun deepLeafReplacementAndTheOverflowButtonFitAfterWidthAndPathChanges() {
        for (direction in LayoutDirection.entries) {
            var max by mutableIntStateOf(242)
            var path by mutableStateOf(listOf("Root", "Album", "Series", "Folder", "A"))
            Stage(direction) { modifier ->
                RevoBreadcrumbs(path, {}, "More", modifier.widthIn(max = max.dp))
            }.use { stage ->
                repeat(3) { stage.frame() }
                val short = stage.frame()
                Snapshot.withMutableSnapshot { path = path.dropLast(1) + "Spring" }
                val widths = List(60) { stage.frame() }
                assertTrue(widths.any { it in short + 2 until widths.last() }, widths.toString())
                // Publish the new constraint before advancing the manual frame clock.
                Snapshot.withMutableSnapshot { max = 96 }
                val narrow = List(6) { stage.frame() }
                assertTrue(narrow.all { it in 44..96 }, "$direction width before ${widths.last()}, now $narrow")
                Snapshot.withMutableSnapshot { path = listOf("Root") }
                repeat(36) { assertTrue(stage.frame() in 1..96) }
                Snapshot.withMutableSnapshot { path = emptyList() }
                stage.frame()
            }
        }
    }

    @Test
    fun changingAChordOrRecordingStateResizesContinuouslyButTintChangesLeaveItsSizeAlone() {
        var recording by mutableStateOf(false)
        var conflict by mutableStateOf(false)
        Stage { modifier ->
            RevoKeycap(
                if (recording) emptyList() else listOf("Ctrl", "Shift", "S"),
                modifier, recording, "…", conflict,
            )
        }.use { stage ->
            val chord = stage.frame()
            Snapshot.withMutableSnapshot { recording = true }
            val widths = List(42) { stage.frame() }
            assertTrue(widths.last() < chord / 2)
            assertTrue(widths.any { it in widths.last() + 3..chord - 3 }, widths.toString())
            Snapshot.withMutableSnapshot { recording = false }
            repeat(6) { stage.frame() }
            Snapshot.withMutableSnapshot { stage.motion = RevoMotion.Off }
            assertEquals(chord, stage.frame())
            Snapshot.withMutableSnapshot {
                stage.motion = RevoMotion.Fast
                conflict = true
            }
            repeat(22) { assertEquals(chord, stage.frame()) }
        }
    }
}
