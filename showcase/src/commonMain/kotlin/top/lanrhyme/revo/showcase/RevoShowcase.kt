// SPDX-License-Identifier: GPL-3.0-or-later
package top.lanrhyme.revo.showcase

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.painterResource
import top.lanrhyme.revo.showcase.resources.*
import top.reverienook.revo.ui.*
import kotlin.math.roundToInt

private val TwoPaneWidth = 780.dp

internal data class Swatch(val name: StringResource, val color: Color) {
    val hex = "#" + color.toArgb().toUInt().toString(16).takeLast(6).uppercase()
}

internal val swatches = listOf(
    Swatch(Res.string.blue, Color(0xFF879ED1)),
    Swatch(Res.string.violet, Color(0xFFA38BC8)),
    Swatch(Res.string.rose, Color(0xFFD58E9E)),
    Swatch(Res.string.amber, Color(0xFFE0A06F)),
    Swatch(Res.string.sage, Color(0xFF8BA887)),
    Swatch(Res.string.lagoon, Color(0xFF61A7AD)),
)

@Composable
fun RevoShowcase(
    previewBackHandler: @Composable (Boolean, () -> Unit) -> Unit = { _, _ -> },
    onDarkModeChange: (Boolean) -> Unit = {},
) {
    var dark by rememberSaveable { mutableStateOf(false) }
    var selected by rememberSaveable { mutableIntStateOf(0) }
    var radius by rememberSaveable { mutableIntStateOf(18) }
    var motion by rememberSaveable { mutableStateOf(RevoMotion.Smooth) }
    var palette by rememberSaveable { mutableStateOf(RevoPalette.Morandi) }
    var contrast by rememberSaveable { mutableStateOf(RevoContrast.Standard) }
    var glass by rememberSaveable { mutableStateOf(RevoGlass.Dock) }
    var blur by rememberSaveable { mutableStateOf(true) }
    var wallpaper by rememberSaveable { mutableStateOf(false) }
    var page by rememberSaveable { mutableIntStateOf(0) }
    val gallery = rememberGallery()
    val galleryScroll = rememberScrollState()
    val appearanceScroll = rememberScrollState()
    val motionScroll = rememberScrollState()
    val lightScroll = rememberScrollState()
    val feedback = remember { RevoSnackbarHostState() }
    val pages = rememberSaveableStateHolder()
    val scroll = when (page) {
        0 -> galleryScroll
        1 -> appearanceScroll
        2 -> motionScroll
        else -> lightScroll
    }
    val current = swatches[selected]
    LaunchedEffect(dark) { onDarkModeChange(dark) }
    val style = RevoStyle(
        dark = dark,
        accent = current.color,
        radius = radius.dp,
        motion = motion,
        palette = palette,
        contrast = contrast,
        blurEnabled = blur,
        followWallpaper = wallpaper,
    )

    val preview = remember { WavePreview() }
    previewBackHandler(preview.visible, preview::close)
    RevoTheme(style) {
        WavePreviewHost(preview) {
            val width = maxWidth
            val wide = width >= TwoPaneWidth
            val margin = if (wide) 28.dp else 16.dp
            Column(Modifier.widthIn(max = 1000.dp).fillMaxWidth().imePadding()) {
                Header(width, page, { page = it }, { dark = !dark }) {
                    dark = false
                    selected = 0
                    radius = 18
                    motion = RevoMotion.Smooth
                    palette = RevoPalette.Morandi
                    contrast = RevoContrast.Standard
                    glass = RevoGlass.Dock
                    blur = true
                    wallpaper = false
                }
                val appearance: @Composable () -> Unit = {
                    AppearancePanel(
                        selected = selected,
                        onSelect = { selected = it; wallpaper = false },
                        onDarkChange = { dark = it },
                        onRadiusChange = { radius = it },
                        onMotionChange = { motion = it },
                        onPaletteChange = { palette = it },
                        onContrastChange = { contrast = it },
                        onWallpaperChange = { wallpaper = it },
                        directory = page == 4,
                    )
                }
                val glassPreview: @Composable () -> Unit = {
                    PreviewPanel(
                        swatch = current,
                        wide = wide,
                        showTitle = page != 4,
                        glass = glass,
                        onGlassChange = { glass = it },
                        onBlurChange = { blur = it },
                        onNext = {
                            selected = (selected + 1) % swatches.size
                            wallpaper = false
                        },
                    )
                }
                if (page == 4) {
                    pages.SaveableStateProvider("settings") {
                        SettingsGallery(
                            wide, gallery, previewBackHandler, appearance, glassPreview, { motion = it },
                            Modifier.fillMaxWidth().weight(1f).padding(horizontal = margin),
                        )
                    }
                } else RevoSettingsScrollContainer(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    scrollState = scroll,
                    horizontalAlignment = Alignment.Start,
                    contentPadding = PaddingValues(start = margin, end = margin, bottom = margin),
                ) {
                    if (page == 0) {
                        ComponentGallery(gallery, wide, glass)
                    } else if (page == 2) {
                        pages.SaveableStateProvider("animations") {
                            AnimationGallery(wide, preview) { motion = it }
                        }
                    } else if (page == 3) {
                        pages.SaveableStateProvider("light") {
                            LightGallery(wide, feedback) { blur = it }
                        }
                    } else {
                        if (wide) {
                            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                                Column(Modifier.weight(1f)) { appearance() }
                                Column(Modifier.weight(1.12f)) { glassPreview() }
                            }
                        } else {
                            glassPreview()
                            Spacer(Modifier.height(20.dp))
                            appearance()
                        }
                    }
                }
            }
            if (page == 3) {
                RevoSnackbarHost(feedback, Modifier.align(Alignment.BottomCenter).padding(16.dp))
            }
        }
    }
}

@Composable
private fun Header(
    width: Dp,
    page: Int,
    onPageChange: (Int) -> Unit,
    onToggleDark: () -> Unit,
    onReset: () -> Unit,
) {
    val wide = width >= TwoPaneWidth
    val fullLabels = width >= 840.dp
    val tabs = listOf(
        if (fullLabels) Res.string.components else Res.string.controls_short,
        if (fullLabels) Res.string.appearance else Res.string.style_short,
        if (fullLabels) Res.string.animations else Res.string.motion_short,
        Res.string.light,
        Res.string.lists,
    ).map { stringResource(it) }
    val dark = RevoTheme.current.dark
    Column(
        Modifier.fillMaxWidth().padding(horizontal = if (wide) 28.dp else 16.dp, vertical = if (wide) 22.dp else 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                RevoMark()
                Spacer(Modifier.width(12.dp))
                Text(
                    stringResource(Res.string.brand),
                    color = RevoTheme.colors.text,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.8).sp,
                )
            }
            if (wide) {
                RevoSegmentedBar(tabs, page, onPageChange, Modifier.width(if (fullLabels) 442.dp else 386.dp))
            }
            Row(
                if (wide) Modifier.weight(1f) else Modifier,
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RevoIconButton(stringResource(Res.string.dark_mode), onToggleDark, selected = dark) { tint, size ->
                    val icon = if (dark) Res.drawable.ic_sun else Res.drawable.ic_moon
                    Icon(painterResource(icon), null, Modifier.size(size), tint)
                }
                if (page == 1) {
                    RevoButton(onClick = onReset, primary = false) {
                        ResetGlyph()
                        Text(stringResource(Res.string.reset))
                    }
                }
            }
        }
        if (!wide) RevoSegmentedBar(tabs, page, onPageChange)
    }
}

@Composable
internal fun Title(label: StringResource) {
    Text(
        stringResource(label),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = RevoTheme.colors.text,
        modifier = Modifier.padding(start = 4.dp, bottom = 10.dp),
    )
}

@Composable
private fun Label(label: StringResource, modifier: Modifier = Modifier) {
    Text(
        stringResource(label), modifier,
        color = RevoTheme.colors.text, fontSize = 14.sp, fontWeight = FontWeight.Medium,
    )
}

@Composable
private fun Choice(label: StringResource, labels: List<StringResource>, index: Int, onSelect: (Int) -> Unit) {
    RevoSettingSegment(stringResource(label), labels.map { stringResource(it) }, index, onSelect)
}

@Composable
internal fun MotionChoice(onMotionChange: (RevoMotion) -> Unit) {
    Choice(
        Res.string.motion,
        listOf(Res.string.smooth, Res.string.fast, Res.string.off),
        RevoTheme.motion.ordinal,
    ) { onMotionChange(RevoMotion.entries[it]) }
}

@Composable
private fun AppearancePanel(
    selected: Int,
    onSelect: (Int) -> Unit,
    onDarkChange: (Boolean) -> Unit,
    onRadiusChange: (Int) -> Unit,
    onMotionChange: (RevoMotion) -> Unit,
    onPaletteChange: (RevoPalette) -> Unit,
    onContrastChange: (RevoContrast) -> Unit,
    onWallpaperChange: (Boolean) -> Unit,
    directory: Boolean,
) {
    val style = RevoTheme.current
    val wallpaperSupported = RevoTheme.supportsWallpaper
    val palettes = listOf(Res.string.morandi, Res.string.neutral, Res.string.earth, Res.string.glow)
    val onStyle = { index: Int -> onPaletteChange(RevoPalette.entries[index]) }
    if (!directory) Title(Res.string.appearance)
    RevoSettingGroup(if (directory) stringResource(Res.string.display_group) else null) {
        item {
            RevoSettingSwitch(stringResource(Res.string.dark_mode), style.dark, onDarkChange)
        }
        if (wallpaperSupported) {
            item {
                RevoSettingSwitch(stringResource(Res.string.wallpaper), style.followWallpaper, onWallpaperChange)
            }
        }
        if (!directory) item { Swatches(if (style.followWallpaper) -1 else selected, onSelect) }
        item {
            if (directory) {
                RevoSettingDropdown(
                    stringResource(Res.string.style), palettes.map { stringResource(it) },
                    style.palette.ordinal, onStyle,
                )
            } else {
                Choice(Res.string.style, palettes, style.palette.ordinal, onStyle)
            }
        }
        item {
            Choice(
                Res.string.contrast,
                listOf(Res.string.soft, Res.string.standard, Res.string.high),
                style.contrast.ordinal,
            ) { onContrastChange(RevoContrast.entries[it]) }
        }
        item {
            RevoSettingSlider(
                stringResource(Res.string.radius), style.corners.card.value,
                stringResource(Res.string.dp_value, style.corners.card.value.roundToInt()),
                onValueChange = { onRadiusChange(it.roundToInt()) }, valueRange = 0f..28.8f,
            )
        }
        if (!directory) item { MotionChoice(onMotionChange) }
    }
    if (directory) {
        RevoSettingGroup(stringResource(Res.string.colors_group)) {
            item { Swatches(if (style.followWallpaper) -1 else selected, onSelect) }
        }
    }
}

@Composable
private fun Swatches(selected: Int, onSelect: (Int) -> Unit) {
    Column(Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
        Label(Res.string.accent)
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.SpaceBetween) {
            swatches.forEachIndexed { index, swatch ->
                val name = stringResource(swatch.name)
                val source = remember { MutableInteractionSource() }
                val active = index == selected
                Box(
                    Modifier.weight(1f, fill = false).size(48.dp)
                        .pressScale(source, 0.90f).liquidLean(source, 2.dp)
                        .clip(CircleShape).semantics { contentDescription = name }
                        .selectable(active, source, indication = null, role = Role.RadioButton) { onSelect(index) },
                    contentAlignment = Alignment.Center,
                ) {
                    val ring = if (active) Modifier.border(2.dp, RevoTheme.colors.accent, CircleShape) else Modifier
                    Box(
                        Modifier.widthIn(max = 42.dp).fillMaxWidth().aspectRatio(1f).then(ring)
                            .padding(5.dp).clip(CircleShape).liquidHighlight(source, Color.White)
                            .liquidSheen(active).background(swatch.color),
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewPanel(
    swatch: Swatch,
    wide: Boolean,
    showTitle: Boolean,
    glass: RevoGlass,
    onGlassChange: (RevoGlass) -> Unit,
    onBlurChange: (Boolean) -> Unit,
    onNext: () -> Unit,
) {
    val style = RevoTheme.current
    val colors = RevoTheme.colors
    if (showTitle) Title(Res.string.preview) else Spacer(Modifier.height(18.dp))
    RevoGlassHost(
        modifier = Modifier.fillMaxWidth().height(if (wide) 326.dp else 225.dp).clip(style.cardShape),
        background = { Landscape(Modifier.fillMaxSize()) },
    ) {
        RevoGlassSurface(
            modifier = Modifier.align(Alignment.BottomCenter).padding(14.dp).fillMaxWidth().liquidJelly(6.dp),
            glass = glass,
            shape = RoundedCornerShape(
                when (glass) {
                    RevoGlass.Bar -> style.corners.md
                    RevoGlass.Popup -> style.corners.dialog
                    RevoGlass.Dock -> style.corners.panel
                },
            ),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp).heightIn(min = 74.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val display = if (style.followWallpaper) Swatch(Res.string.wallpaper, colors.accent) else swatch
                Column(Modifier.weight(1f)) {
                    Text(stringResource(display.name), fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    Text(display.hex, fontSize = 12.sp, color = colors.subText)
                }
                RevoButton(onClick = onNext) { Text(stringResource(Res.string.next_color)) }
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    RevoSettingGroup {
        item {
            val supported = RevoTheme.supportsBlur
            RevoSettingSwitch(
                stringResource(Res.string.blur), style.blurEnabled && supported, onBlurChange,
                enabled = supported, summary = if (supported) "" else stringResource(Res.string.unavailable),
            )
        }
        item {
            Choice(
                Res.string.glass,
                listOf(Res.string.bar, Res.string.popup, Res.string.dock),
                glass.ordinal,
            ) { onGlassChange(RevoGlass.entries[it]) }
        }
    }
}
