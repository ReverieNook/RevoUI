// SPDX-License-Identifier: GPL-3.0-or-later
package top.lanrhyme.revo.showcase

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import top.reverienook.revo.ui.RevoEdge
import top.reverienook.revo.ui.RevoMotion
import top.reverienook.revo.ui.RevoSnackbarHostState
import top.reverienook.revo.ui.RevoStyle
import top.reverienook.revo.ui.RevoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class ComponentCatalogTest {
    @Test
    fun catalogEntriesHaveDistinctNamesAndUsableSnippets() {
        val entries = Component.entries
        assertEquals(entries.size, entries.map { it.api }.distinct().size)
        for (entry in entries) {
            assertTrue(entry.api.substringAfterLast('.') in entry.sample, entry.api)
        }
        assertTrue("RevoTopRightScrollIndicator" in Component.ScrollIndicator.relatedApis)
        assertEquals("Modifier.glassBorder", Component.GlassBorder.api)
    }

    @Test
    fun motionCardsExposeTheMatchingFunctionsAndCurrentArguments() {
        val flight = Component.FlightHost
        val highlighted = flight.highlightCalls(flight.sample, Color.Blue)
        assertEquals(flight.sample, highlighted.text)
        val marked = highlighted.spanStyles.map { highlighted.text.substring(it.start, it.end) }
        for (api in listOf("flightSource", "launchFlight", "flightTarget", "sourceClear")) {
            assertTrue(flight.relatedApis.any { it.substringAfterLast('.') == api } && api in marked, api)
        }
        assertTrue(flight.sample.indexOf("launchFlight(id)") < flight.sample.indexOf("notes = listOf(id)"))
        assertTrue("key(id)" in flight.sample)
        assertTrue("RevoFloatingPanel" in Component.PanelElement.sample)
        assertTrue("revoPanelElement(\"ink\")" in Component.PanelElement.sample)
        assertTrue("val linked = false" in flightSnippet(linked = false))
        assertTrue("enabled = false" in panelSnippet(liquid = false))
        val travel = curveSnippet(Component.Spatial, 430, 27)
        assertTrue("durationMillis = 430" in travel && "bounce = 0.27f" in travel)
        val fade = curveSnippet(Component.Effects, 250)
        assertTrue("durationMillis = 250" in fade && "bounce" !in fade)
        assertTrue("edge = RevoEdge.Start" in entranceSnippet(RevoEdge.Start))
        assertTrue("mutableIntStateOf(108)" in numberSnippet(108))
    }

    @Test
    fun embeddedMotionLinksAndSnippetsUseTheActualCurrentSelection() {
        val entries = Component.entries
        for (entry in entries) {
            val links = entry.motionExamples
            assertEquals(links.distinct(), links, entry.api)
            assertTrue(links.all { it != entry && it.group == ComponentGroup.Motion }, entry.api)
        }
        assertEquals(listOf(Component.Trail, Component.Swap), Component.Pagination.motionExamples)
        assertTrue(Component.Resize in Component.Panel.motionExamples)
        assertTrue(Component.TraceBorder in Component.TextInput.motionExamples)
        assertTrue(Component.Shake in Component.NumberInput.motionExamples)
        assertTrue(Component.Placement in Component.SettingGroup.motionExamples)
        assertTrue("headMillis = 195, tailMillis = 305" in Component.Trail.motionSampleFor(Component.Pagination))
        val spring = Component.Spatial.motionSampleFor(Component.Switch)
        assertTrue("durationMillis = 276" in spring && "bounce = 0.32f" in spring)
        assertTrue("distance = 3.dp" in Component.Shake.motionSampleFor(Component.NumberInput))
        assertTrue("val period = 225" in Component.Placement.motionSampleFor(Component.ColorGrid))
        assertEquals(12, advancedMotions.distinct().size)
        for (entry in advancedMotions) {
            assertTrue(entries.any { entry in it.motionExamples }, entry.api)
            val code = advancedMotionSnippet(entry, 1, listOf(2, 0, 1))
            val highlighted = entry.highlightCalls(code, Color.Blue)
            val tokens = highlighted.spanStyles.map { code.substring(it.start, it.end) }
            assertTrue(entry.api.substringAfterLast('.') in tokens, entry.api)
            when (entry) {
                Component.FlightItem -> {
                    assertTrue("mutableIntStateOf(1)" in code)
                    assertTrue(listOf("RevoFlightHost", "key", "slot", "durationMillis", "arcHeight").all {
                        it in tokens
                    })
                }
                Component.PageWeight -> {
                    assertTrue("initialPage = 1" in code)
                    val calls = listOf("RevoCarousel", "graphicsLayer", "revoScrollToPage", "RevoSettingGroup", "page")
                    assertTrue(calls.all { it in tokens })
                }
                Component.Placement -> assertTrue("listOf(3, 1, 2)" in code && "key" in tokens)
                Component.Resize -> assertTrue("mutableStateOf(true)" in code && "alignment" in tokens)
                Component.Trail -> assertTrue(listOf("head", "tail", "center").all { it in tokens })
                Component.Position -> {
                    assertTrue("mutableIntStateOf(1)" in code)
                    val params = listOf("tracking", "durationMillis", "detectHorizontalDragGestures")
                    assertTrue(params.all { it in tokens })
                }
                Component.SelectionTrack -> {
                    assertTrue("mutableIntStateOf(1)" in code)
                    assertTrue("selectedKey" in tokens && "selectionTarget" in tokens)
                }
                Component.Angle -> {
                    assertTrue("mutableIntStateOf(1)" in code)
                    assertTrue(listOf("targetDegrees", "rotationZ", "tracking").all { it in tokens })
                }
                Component.CheckIcon -> {
                    assertTrue("mutableStateOf(false)" in code)
                    assertTrue("checked" in tokens && "tint" in tokens)
                }
                else -> assertTrue("mutableIntStateOf(1)" in code)
            }
        }
    }

    @Test
    fun linkedCurvesMatchTheirGalleryExamplesAndControls() {
        fun checkPeriod(entry: Component, parameter: String) {
            val start = entry.sample.substringAfter("$parameter = ")
            val period = start.takeWhile { it.isDigit() }.toInt()
            assertTrue(Component.Spatial in entry.motionExamples)
            val curve = Component.Spatial.motionSampleFor(entry)
            assertTrue("durationMillis = $period," in curve, entry.api)
        }
        checkPeriod(Component.Placement, "period")
        checkPeriod(Component.FlightItem, "durationMillis")
        checkPeriod(Component.Trail, "headMillis")
        checkPeriod(Component.Resize, "durationMillis")
        checkPeriod(Component.Position, "durationMillis")
        checkPeriod(Component.Angle, "durationMillis")
        checkPeriod(Component.SelectionTrack, "durationMillis")
        assertEquals(listOf(Component.Spatial), Component.TraceBorder.motionExamples)
        assertTrue("durationMillis = 160" in Component.Effects.motionSampleFor(Component.Switch))
        assertTrue("strength = 0.06f" in Component.Bounce.motionSampleFor(Component.Badge))
        assertTrue("strength = 0.14f" in Component.Bounce.motionSampleFor(Component.Checkbox))
        assertTrue("radius = 18.dp" in Component.Highlight.motionSampleFor(Component.IconButton))
        assertTrue("pressGrow(source, 0.03f)" in Component.Highlight.motionSampleFor(Component.Button))
    }

    @Test
    fun controlExamplesUseTheSameHandoffAndLensPeriodsAsTheirComponent() {
        val handoffs = mapOf(
            Component.Slider to 220, Component.QuickSlider to 220, Component.SettingSlider to 220,
            Component.RangeSlider to 220, Component.CompareSlider to 220, Component.SwipeAction to 240,
            Component.RatingBar to 295,
            Component.CurveEditor to 260, Component.GradientEditor to 260,
        )
        val lenses = mapOf(
            Component.SegmentedBar to 280, Component.IconSegmentedBar to 280,
            Component.SettingSegment to 280, Component.NavigationBar to 300,
        )
        for ((control, period) in handoffs + lenses) {
            assertTrue(Component.Spatial in control.motionExamples, control.api)
            assertTrue("durationMillis = $period," in Component.Spatial.motionSampleFor(control), control.api)
            if (control in handoffs) {
                assertTrue(Component.Position in control.motionExamples, control.api)
                assertTrue("durationMillis = $period," in Component.Position.motionSampleFor(control), control.api)
            }
        }
        assertTrue(Component.SelectionTrack in Component.ChoiceGroup.motionExamples)
        assertTrue("presets.indexOf(range)" in Component.RangeSlider.sample)
    }

    @Test
    fun editorAndSelectionLinksUseTheControlsActualMotion() {
        val wheel = Component.HsvPicker
        assertTrue(Component.Angle in wheel.motionExamples && Component.Position in wheel.motionExamples)
        assertTrue("durationMillis = 250," in Component.Angle.motionSampleFor(wheel))
        assertTrue("durationMillis = 220," in Component.Position.motionSampleFor(wheel))
        assertTrue("350, 10, 155" in wheel.sample)
        assertTrue("onSelectionChange" in Component.CurveEditor.sample)
        assertTrue(Component.GradientEditor.sample.split("RevoGradientStop(").size - 1 >= 3)
        assertTrue("% values.size" in Component.TriStateCheckbox.sample)
        for (control in listOf(Component.StepIndicator, Component.SettingColorSwatch, Component.FilterChip)) {
            assertTrue(Component.CheckIcon in control.motionExamples, control.api)
        }
        assertTrue(Component.Swap !in Component.StepIndicator.motionExamples)
        assertTrue(Component.ChevronIcon in Component.DropdownMenu.motionExamples)
        assertTrue("durationMillis = 270," in Component.Spatial.motionSampleFor(Component.CheckIcon))
        assertTrue("durationMillis = 220," in Component.Spatial.motionSampleFor(Component.ChevronIcon))
        assertTrue("strength = 0.16f" in Component.Bounce.motionSampleFor(Component.SettingColorSwatch))
    }

    @Test
    fun landscapeKeyboardMovesTheHeaderWithoutSquashingItOrClippingTheSearchField() {
        val available = mutableStateOf(312)
        var visible = -1
        var header = -1
        var search = -1
        val scene = ImageComposeScene(720, 312) {
            Column(Modifier.height(available.value.dp)) {
                Spacer(
                    Modifier.fillMaxWidth().onSizeChanged { visible = it.height }
                        .makeRoomForKeyboard(312.dp).onSizeChanged { header = it.height }.height(132.dp),
                )
                Spacer(Modifier.height(60.dp).onSizeChanged { search = it.height })
            }
        }
        try {
            for (space in listOf(312, 288, 201, 160, 97, 200, 312)) {
                Snapshot.withMutableSnapshot { available.value = space }
                repeat(2) { scene.render().close() }
                assertEquals((space - 160).coerceIn(0, 132), visible)
                assertEquals(132, header)
                assertEquals(60, search)
            }
        } finally {
            scene.close()
        }
    }

    @Test
    fun everyPreviewFitsInACompactCard() {
        checkPreviews(dark = false, fontScale = 1f)
        checkPreviews(dark = true, fontScale = 1.3f)
    }

    private fun checkPreviews(dark: Boolean, fontScale: Float) {
        val selected = mutableStateOf(Component.Button)
        val host = RevoSnackbarHostState()
        var height = 0
        val scene = ImageComposeScene(268, 480, density = Density(1f, fontScale)) {
            RevoTheme(RevoStyle(dark = dark, blurEnabled = false, motion = RevoMotion.Off)) {
                key(selected.value) {
                    Box(Modifier.fillMaxWidth().onSizeChanged { height = it.height }) {
                        ComponentSample(selected.value, host, remember { PreviewCode(selected.value) })
                    }
                }
            }
        }
        try {
            var frame = 0L
            for (entry in Component.entries) {
                height = 0
                Snapshot.withMutableSnapshot { selected.value = entry }
                repeat(2) { scene.render(++frame * 16_000_000L).close() }
                assertTrue(height in 1..479, "${entry.api} height=$height dark=$dark fontScale=$fontScale")
            }
        } finally {
            scene.close()
        }
    }
}
