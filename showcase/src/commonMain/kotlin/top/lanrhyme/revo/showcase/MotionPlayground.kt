// SPDX-License-Identifier: GPL-3.0-or-later
package top.lanrhyme.revo.showcase

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import top.lanrhyme.revo.showcase.resources.*
import top.reverienook.revo.ui.*

private data class ColorNote(val id: Int, val swatch: Int)

private val noteNames = listOf(
    Res.string.scene_blue, Res.string.scene_violet, Res.string.scene_rose,
    Res.string.scene_amber, Res.string.scene_sage, Res.string.scene_lagoon,
)

@Composable
internal fun MotionPlayground(wide: Boolean, onMotionChange: (RevoMotion) -> Unit) {
    val panel = rememberRevoFloatingPanelState(264.dp, 140.dp)
    var selected by rememberSaveable { mutableIntStateOf(0) }
    var landscape by rememberSaveable { mutableIntStateOf(0) }
    var sky by rememberSaveable { mutableStateOf(Sky.Dusk) }
    var linked by rememberSaveable { mutableStateOf(true) }
    var liquid by rememberSaveable { mutableStateOf(true) }
    var notes by remember { mutableStateOf(listOf(ColorNote(0, 3), ColorNote(-1, 1))) }
    var burst by remember { mutableStateOf(false) }
    val active by LocalPageActive.current
    val motion = RevoTheme.motion
    val currentMotion by rememberUpdatedState(motion)
    val enabled = motion != RevoMotion.Off
    RevoSettingCard {
        if (wide) {
            Row {
                ApiHeader(Component.PanelElement, Modifier.weight(0.48f)) { panelSnippet(linked, liquid) }
                ApiHeader(Component.FlightHost, Modifier.weight(0.52f)) { flightSnippet(linked, liquid) }
            }
        } else {
            ApiHeader(Component.PanelElement) { panelSnippet(linked, liquid) }
            ApiHeader(Component.FlightHost) { flightSnippet(linked, liquid) }
        }
        Spacer(Modifier.height(12.dp))
        RevoFlightHost(Modifier.fillMaxWidth()) {
            fun send() {
                val note = ColorNote(notes.first().id + 1, selected)
                if (linked) launchFlight(note.id)
                notes = listOf(note) + notes.take(3)
                selected = (selected + 1) % swatches.size
            }

            LaunchedEffect(burst, active) {
                if (burst && active) {
                    repeat(3) { index ->
                        if (index > 0) {
                            when (currentMotion) {
                                RevoMotion.Smooth -> delay(245)
                                RevoMotion.Fast -> delay(135)
                                RevoMotion.Off -> Unit
                            }
                        }
                        send()
                    }
                }
                burst = false
            }
            Column {
                RevoGlassHost(
                    Modifier.fillMaxWidth().height(if (wide) 284.dp else 418.dp)
                        .clip(RevoTheme.current.smoothCardShape),
                    background = {
                        Crossfade(sky, animationSpec = motion.effects(230), label = "light") { time ->
                            Landscape(
                                Modifier.fillMaxSize(),
                                Postcard("", landscape, time, stars = time == Sky.Night, sunHeight = 94),
                            )
                        }
                    },
                ) {
                    val palette = if (wide) Modifier.fillMaxWidth(0.48f) else Modifier.height(194.dp)
                    Box(palette.align(if (wide) Alignment.CenterStart else Alignment.TopCenter)) {
                        PalettePanel(
                            panel, selected, { selected = it; landscape = it }, sky, { sky = it }, linked, liquid,
                        )
                    }
                    val inbox = if (wide) Modifier.fillMaxWidth(0.52f) else Modifier.fillMaxWidth()
                    ColorNotes(
                        notes, selected, liquid, ::send,
                        inbox.align(Alignment.BottomEnd).padding(14.dp),
                    )
                }
                FlowRow(
                    Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PaletteToggle(panel)
                    RevoTextButton({ burst = true }, primary = true, enabled = !burst) {
                        Text(stringResource(Res.string.motion_burst))
                    }
                }
            }
        }
        @Composable
        fun Switches(modifier: Modifier) {
            RevoSettingSwitch(
                stringResource(Res.string.motion_connected), linked, { linked = it }, modifier,
                enabled = enabled,
            )
            RevoSettingSwitch(
                stringResource(Res.string.motion_liquid), liquid, { liquid = it }, modifier,
                enabled = enabled,
            )
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            // Reserve space for each switch, its insets and a scaled label.
            val pairWidth = with(LocalDensity.current) { 192.dp + 168.sp.toDp() }
            if (maxWidth >= pairWidth) Row { Switches(Modifier.weight(1f)) }
            else Column { Switches(Modifier.fillMaxWidth()) }
        }
        MotionChoice(onMotionChange)
    }
}

@Composable
private fun PaletteToggle(panel: RevoFloatingPanelState) {
    RevoTextButton({ panel.collapsed = !panel.collapsed }) {
        Text(stringResource(if (panel.collapsed) Res.string.motion_full else Res.string.motion_compact))
    }
}

@Composable
internal fun PanelElementSample() {
    val panel = rememberRevoFloatingPanelState(264.dp, 140.dp)
    var selected by rememberSaveable { mutableIntStateOf(0) }
    var sky by rememberSaveable { mutableStateOf(Sky.Dusk) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        RevoGlassHost(
            Modifier.fillMaxWidth().height(224.dp).clip(RevoTheme.current.smoothCardShape),
            background = { Landscape(Modifier.fillMaxSize(), Postcard("", selected, sky)) },
        ) {
            PalettePanel(panel, selected, { selected = it }, sky, { sky = it }, linked = true, liquid = true)
        }
        PaletteToggle(panel)
    }
}

@Composable
internal fun FlightSample() {
    var notes by remember { mutableStateOf(listOf(ColorNote(0, 3), ColorNote(-1, 1))) }
    RevoGlassHost(
        Modifier.fillMaxWidth().height(224.dp).clip(RevoTheme.current.smoothCardShape),
        background = { Landscape(Modifier.fillMaxSize(), Postcard("", sky = Sky.Dusk)) },
    ) {
        RevoFlightHost {
            val selected = notes.first().id % swatches.size
            ColorNotes(notes, selected, liquid = true, send = {
                val id = notes.first().id + 1
                launchFlight(id)
                notes = listOf(ColorNote(id, selected)) + notes.take(3)
            }, modifier = Modifier.fillMaxWidth().padding(12.dp))
        }
    }
}

@Composable
private fun PalettePanel(
    panel: RevoFloatingPanelState,
    selected: Int,
    select: (Int) -> Unit,
    sky: Sky,
    setSky: (Sky) -> Unit,
    linked: Boolean,
    liquid: Boolean,
) {
    val ink = swatches[selected]
    @Composable
    fun Ink(compact: Boolean) {
        val travel = if (linked) Modifier.revoPanelElement("ink") else Modifier
        Box(
            travel.size(if (compact) 34.dp else 18.dp)
                .revoBounce(selected, enabled = liquid).background(ink.color, CircleShape),
        )
    }
    RevoFloatingPanel(
        stringResource(if (panel.collapsed) Res.string.floating_expand else Res.string.floating_grip),
        Modifier.padding(8.dp), panel, minWidth = 200.dp, minHeight = 136.dp, opacity = 0.76f,
        collapsedContent = { Ink(true) },
    ) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.SpaceEvenly,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Ink(false)
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(ink.name), Modifier.weight(1f), fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Caption(ink.hex)
            }
            val skies = listOf(Sky.Day, Sky.Dusk, Sky.Night)
            RevoSegmentedBar(skies.map { stringResource(it.label) }, skies.indexOf(sky), { setSky(skies[it]) })
            Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.SpaceBetween) {
                swatches.forEachIndexed { index, swatch ->
                    RevoColorDot(
                        swatch.color, stringResource(swatch.name), { select(index) },
                        selected = selected == index, size = 34.dp,
                    )
                }
            }
        }
    }
}

@Composable
private fun RevoFlightScope.ColorNotes(
    notes: List<ColorNote>,
    selected: Int,
    liquid: Boolean,
    send: () -> Unit,
    modifier: Modifier,
) {
    val colors = RevoTheme.colors
    val motion = RevoTheme.motion
    Column(modifier, horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.fillMaxWidth().height(132.dp).clipToBounds(), contentAlignment = Alignment.BottomEnd) {
            notes.forEachIndexed { index, note ->
                key(note.id) {
                    val rise by animateDpAsState(46.dp * index, motion.spatial(305), label = "noteRise")
                    val tint = remember { Animatable(if (note.id <= 0 || motion == RevoMotion.Off) 1f else 0f) }
                    LaunchedEffect(motion) {
                        if (motion == RevoMotion.Off) tint.snapTo(1f)
                        else if (tint.value < 1f) tint.animateTo(1f, motion.effects(120))
                    }
                    NoteLabel(
                        note.swatch,
                        Modifier.offset { IntOffset(0, -rise.roundToPx()) }.flightTarget(note.id)
                            .drawBehind {
                                drawRoundRect(
                                    colors.panel.copy(alpha = 0.9f * tint.value),
                                    cornerRadius = CornerRadius(size.height * 0.5f),
                                )
                            },
                    )
                }
            }
        }
        RevoGlassCard(
            Modifier.fillMaxWidth().height(56.dp), shape = CircleShape,
            maxOffset = if (liquid) 4.dp else 0.dp,
        ) {
            Row(Modifier.fillMaxSize().padding(horizontal = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                val clear = sourceClear
                val visibility by animateFloatAsState(
                    if (clear) 1f else 0f,
                    if (clear) motion.effects(120) else snap(),
                    label = "nextNote",
                )
                Box(Modifier.weight(1f)) {
                    NoteLabel(
                        selected,
                        Modifier.flightSource().graphicsLayer { alpha = if (clear) visibility else 0f },
                    )
                }
                RevoIconButton(
                    stringResource(Res.string.motion_send), send,
                    Modifier.revoBounce(notes.first().id, enabled = liquid)
                        .background(colors.accent, CircleShape),
                    size = 42.dp, tint = colors.onAccent, iconSize = 23.dp,
                ) { tint, size ->
                    Icon(
                        painterResource(Res.drawable.ic_arrow_left), null,
                        Modifier.size(size).graphicsLayer { rotationZ = 90f }, tint = tint,
                    )
                }
            }
        }
    }
}

@Composable
private fun NoteLabel(swatch: Int, modifier: Modifier) {
    Row(
        modifier.height(38.dp).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(14.dp).background(swatches[swatch].color, CircleShape))
        Text(
            stringResource(noteNames[swatch]), color = RevoTheme.colors.text, fontSize = 14.sp,
            fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}
