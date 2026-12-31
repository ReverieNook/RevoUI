// SPDX-License-Identifier: GPL-3.0-or-later
package top.lanrhyme.revo.showcase

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import top.lanrhyme.revo.showcase.resources.*
import top.reverienook.revo.ui.*
import kotlin.math.roundToInt

private const val SunHeight = 62

@Composable
internal fun AnimationGallery(
    wide: Boolean,
    preview: WavePreview,
    onMotionChange: (RevoMotion) -> Unit,
) {
    var night by rememberSaveable { mutableStateOf(false) }
    var origin by rememberSaveable { mutableIntStateOf(0) }
    var expanded by rememberSaveable { mutableStateOf(true) }
    var edge by rememberSaveable { mutableStateOf(RevoEdge.Bottom) }
    var loading by rememberSaveable { mutableStateOf(true) }
    val origins = listOf(
        Res.string.from_sun to sunCenter(SunHeight),
        Res.string.center to Offset(0.5f, 0.5f),
        Res.string.lower_left to Offset(0f, 1f),
    )
    val wave: @Composable () -> Unit = {
        WaveScene(night, { night = !night }, origins[origin].second, wide, preview::open)
        Spacer(Modifier.height(12.dp))
        RevoExpandableCard(
            title = stringResource(Res.string.wave_origin), expanded = expanded,
            onExpandedChange = { expanded = it },
            summary = if (expanded) "" else stringResource(origins[origin].first),
        ) {
            Column(Modifier.selectableGroup().padding(bottom = 6.dp)) {
                origins.forEachIndexed { i, option ->
                    RevoRadioRow(stringResource(option.first), i == origin, { origin = i })
                }
            }
        }
    }
    val examples: @Composable () -> Unit = {
        StaggeredCards(edge) { edge = it }
        Spacer(Modifier.height(20.dp))
        NumberDemo()
        Spacer(Modifier.height(20.dp))
        RevoSettingCard {
            ApiHeader(Component.LoadingDots, title = stringResource(Res.string.pulsing_dots)) {
                loadingSnippet(loading)
            }
            val status = stringResource(if (loading) Res.string.loading else Res.string.completed)
            RevoSettingRow(status, Modifier.heightIn(min = 74.dp)) {
                RevoSwap(loading, contentAlignment = Alignment.Center) { active ->
                    if (active) GalleryLoadingDots(preview)
                    else Icon(
                        painterResource(Res.drawable.ic_check), null, Modifier.size(22.dp),
                        tint = RevoTheme.colors.accent,
                    )
                }
                Spacer(Modifier.width(18.dp))
                val label = stringResource(Res.string.simulate_loading)
                RevoSwitch(loading, { loading = it }, Modifier.semantics { contentDescription = label })
            }
        }
    }
    Title(Res.string.motion_lab)
    MotionPlayground(wide, onMotionChange)
    Spacer(Modifier.height(20.dp))
    Title(Res.string.motion_curves)
    if (wide) {
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            MotionCurveCard(Component.Spatial, Modifier.weight(1f))
            MotionCurveCard(Component.Effects, Modifier.weight(1f))
        }
    } else {
        MotionCurveCard(Component.Spatial)
        Spacer(Modifier.height(16.dp))
        MotionCurveCard(Component.Effects)
    }
    Spacer(Modifier.height(20.dp))
    Title(Res.string.motion_advanced)
    AdvancedMotionGallery(wide)
    Spacer(Modifier.height(20.dp))
    Title(Res.string.motion_transitions)
    if (wide) {
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            Column(Modifier.weight(1.1f)) { wave() }
            Column(Modifier.weight(1f)) { examples() }
        }
    } else {
        wave()
        Spacer(Modifier.height(20.dp))
        examples()
    }
}

@Composable
private fun GalleryLoadingDots(preview: WavePreview) {
    RevoLoadingDots(animate = LocalPageActive.current.value && !preview.visible)
}

@Composable
private fun WaveScene(
    night: Boolean,
    toggle: () -> Unit,
    origin: Offset,
    wide: Boolean,
    onPreview: (Rect, Postcard) -> Unit,
) {
    var bounds by remember { mutableStateOf(Rect.Zero) }
    val title = stringResource(if (night) Res.string.show_day else Res.string.show_night)
    val colors = RevoTheme.colors
    val daytime = Postcard("", sky = Sky.Day, sunHeight = SunHeight)
    val evening = Postcard("", swatch = 1, sky = Sky.Night, birds = false, stars = true, sunHeight = SunHeight)
    RevoSettingCard {
        ApiHeader(Component.WaveReveal, title = stringResource(Res.string.wave_reveal)) { waveSnippet(origin) }
        Spacer(Modifier.height(12.dp))
        Box(
            Modifier.fillMaxWidth().height(if (wide) 252.dp else 202.dp)
                .onGloballyPositioned { bounds = Rect(it.positionInRoot(), it.size.toSize()) }
                .clip(RevoTheme.current.smoothCardShape).clickable(onClickLabel = title, onClick = toggle),
        ) {
            RevoWaveReveal(
                night, Modifier.fillMaxSize(), origin,
                cornerRadius = RevoTheme.corners.card,
                background = { Landscape(Modifier.fillMaxSize(), daytime) },
            ) {
                Landscape(Modifier.fillMaxSize(), evening)
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
        ) {
            RevoBadge(
                stringResource(if (night) Res.string.night else Res.string.day),
                contentColor = colors.text,
            ) {
                val icon = if (night) Res.drawable.ic_moon else Res.drawable.ic_sun
                Icon(painterResource(icon), null, Modifier.fillMaxSize())
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RevoTextButton({ onPreview(bounds, if (night) evening else daytime) }) {
                    Text(stringResource(Res.string.full_screen))
                }
                RevoTextButton(toggle, primary = true) { Text(title) }
            }
        }
    }
}

@Composable
private fun StaggeredCards(edge: RevoEdge, onSelect: (RevoEdge) -> Unit) {
    var replay by remember { mutableIntStateOf(0) }
    val enabled = RevoTheme.motion != RevoMotion.Off
    val scenes = remember {
        listOf(
            Postcard("", 4, Sky.Day, sunHeight = 45),
            Postcard("", 0, Sky.Day, sunHeight = 98),
            Postcard("", 2, Sky.Dusk, sunHeight = 32),
            Postcard("", 1, Sky.Night, birds = false, stars = true, sunHeight = 80),
        )
    }
    RevoSettingCard {
        ApiHeader(Component.EdgeEntrance, title = stringResource(Res.string.staggered)) { entranceSnippet(edge) }
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(Modifier.fillMaxWidth().clip(RevoTheme.current.smoothCardShape), Arrangement.spacedBy(7.dp)) {
                scenes.forEachIndexed { i, card ->
                    Box(Modifier.weight(1f).height(124.dp)) {
                        val active = LocalPageActive.current
                        Landscape(
                            Modifier.fillMaxSize().revoEdgeEntrance(
                                active = { active.value }, replayKey = replay, edge = edge, delayMillis = i * 95,
                            ).clip(RevoSmoothCornerShape(RevoTheme.corners.md)),
                            card,
                        )
                    }
                }
            }
            val labels = listOf(Res.string.from_top, Res.string.from_bottom, Res.string.from_start, Res.string.from_end)
            RevoSegmentedBar(labels.map { stringResource(it) }, edge.ordinal, { onSelect(RevoEdge.entries[it]) })
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    stringResource(if (enabled) Res.string.motion_play else Res.string.motion_disabled),
                    Modifier.weight(1f), color = RevoTheme.colors.subText, fontSize = 13.sp, lineHeight = 18.sp,
                )
                RevoTextButton({ replay++ }, enabled = enabled) {
                    ResetGlyph()
                    Text(stringResource(Res.string.replay_motion))
                }
            }
        }
    }
}

@Composable
private fun NumberDemo() {
    var count by rememberSaveable { mutableIntStateOf(99) }
    val colors = RevoTheme.colors
    val label = stringResource(Res.string.number_range)
    @Composable
    fun StepButton(step: Int) {
        val add = step > 0
        val description = stringResource(if (add) Res.string.increase else Res.string.decrease)
        val icon = if (add) Res.drawable.ic_plus else Res.drawable.ic_minus
        RevoIconButton(
            description, { count = (count + step).coerceIn(0, 200) },
            Modifier.background(colors.panelHi, RevoSmoothCornerShape(RevoTheme.corners.md)),
            enabled = count + step in 0..200,
        ) { tint, size -> Icon(painterResource(icon), null, Modifier.size(size), tint) }
    }
    RevoSettingCard {
        ApiHeader(
            Component.AnimatedNumber, title = stringResource(Res.string.rolling_digits), onReset = { count = 99 },
        ) { numberSnippet(count) }
        Column(Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly, Alignment.CenterVertically) {
                Spacer(Modifier.weight(0.3f))
                StepButton(-1)
                Box(Modifier.weight(1f).heightIn(min = 72.dp), contentAlignment = Alignment.Center) {
                    RevoAnimatedNumber(
                        count, color = colors.accent,
                        style = TextStyle(
                            fontWeight = FontWeight.SemiBold, fontSize = 42.sp, fontFeatureSettings = "tnum",
                        ),
                    )
                }
                StepButton(1)
                Spacer(Modifier.weight(0.3f))
            }
            RevoSlider(
                count.toFloat(), { count = it.roundToInt() }, Modifier.semantics { contentDescription = label },
                valueRange = 0f..200f,
            )
            Text(stringResource(Res.string.roll_hint), fontSize = 13.sp, color = colors.subText)
        }
    }
}
