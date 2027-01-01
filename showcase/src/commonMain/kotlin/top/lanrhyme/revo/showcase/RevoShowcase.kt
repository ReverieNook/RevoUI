// SPDX-License-Identifier: GPL-3.0-or-later
package top.lanrhyme.revo.showcase

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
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
    val page = rememberSaveable { mutableIntStateOf(0) }
    var example by rememberSaveable { mutableIntStateOf(0) }
    val gallery = rememberGallery()
    val galleryScroll = rememberScrollState()
    val appearanceScroll = rememberScrollState()
    val motionScroll = rememberScrollState()
    val lightScroll = rememberScrollState()
    val scenesScroll = rememberScrollState()
    val feedback = remember { RevoSnackbarHostState() }
    val pages = rememberSaveableStateHolder()
    val focus = LocalFocusManager.current
    val selectPage: (Int) -> Unit = { next ->
        if (page.intValue != next) {
            focus.clearFocus(force = true)
            feedback.dismiss()
            page.intValue = next
        }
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
    PageBackHandler(page, preview, previewBackHandler, selectPage)
    previewBackHandler(preview.visible, preview::close)
    RevoTheme(style) {
        WavePreviewHost(preview) {
            val width = maxWidth
            val height = maxHeight
            val wide = width >= TwoPaneWidth
            val margin = if (wide) 28.dp else 16.dp
            Column(Modifier.widthIn(max = 1000.dp).fillMaxWidth().galleryKeyboardPadding()) {
                Header(width, height, page, selectPage, { dark = !dark }) {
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
                ShowcasePages(page, Modifier.fillMaxWidth().weight(1f)) { tab ->
                    Column(Modifier.fillMaxSize()) {
                        if (tab == 2) {
                            RevoTabRow(
                                listOf(Res.string.lists, Res.string.settings_card, Res.string.light, Res.string.scenes)
                                    .map { stringResource(it) },
                                example, { example = it },
                                Modifier.padding(horizontal = margin).padding(bottom = 12.dp),
                            )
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
                                directory = tab == 2,
                            )
                        }
                        val glassPreview: @Composable () -> Unit = {
                            PreviewPanel(
                                swatch = current,
                                wide = wide,
                                showTitle = tab != 2,
                                glass = glass,
                                onGlassChange = { glass = it },
                                onBlurChange = { blur = it },
                                onNext = {
                                    selected = (selected + 1) % swatches.size
                                    wallpaper = false
                                },
                            )
                        }
                        if (tab == 0) {
                            ComponentCatalog(wide, feedback, Modifier.weight(1f).padding(horizontal = margin))
                        } else if (tab == 2 && example == 0) {
                            pages.SaveableStateProvider("settings") {
                                SettingsGallery(
                                    wide, gallery, previewBackHandler, appearance, glassPreview, { motion = it },
                                    Modifier.fillMaxWidth().weight(1f).padding(horizontal = margin),
                                )
                            }
                        } else RevoSettingsScrollContainer(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            scrollState = when (tab) {
                                1 -> motionScroll
                                2 -> when (example) {
                                    1 -> galleryScroll
                                    2 -> lightScroll
                                    else -> scenesScroll
                                }
                                else -> appearanceScroll
                            },
                            backgroundColor = RevoTheme.colors.bg,
                            horizontalAlignment = Alignment.Start,
                            contentPadding = PaddingValues(start = margin, end = margin, bottom = margin),
                        ) {
                            if (tab == 2 && example == 1) {
                                ComponentGallery(gallery, wide, glass)
                            } else if (tab == 1) {
                                AnimationGallery(wide, preview) { motion = it }
                            } else if (tab == 2 && example == 2) {
                                pages.SaveableStateProvider("light") {
                                    LightGallery(wide, feedback) { blur = it }
                                }
                            } else if (tab == 2 && example == 3) {
                                pages.SaveableStateProvider("scenes") {
                                    SceneGallery(wide, glass, if (wallpaper) null else selected) {
                                        selected = it
                                        wallpaper = false
                                    }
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
                }
            }
            RevoSnackbarHost(feedback, Modifier.align(Alignment.BottomCenter).padding(16.dp))
        }
    }
}

@Composable
private fun PageBackHandler(
    page: IntState,
    preview: WavePreview,
    handler: @Composable (Boolean, () -> Unit) -> Unit,
    select: (Int) -> Unit,
) {
    val canGoBack by remember(page, preview) { derivedStateOf { !preview.visible && page.intValue != 0 } }
    handler(canGoBack) { select(0) }
}

// A popup owns its keyboard through dismissal. The gallery can regain window focus
// several frames before the IME disappears, while its anchor must stay put.
@Composable
private fun Modifier.galleryKeyboardPadding(): Modifier {
    val window = LocalWindowInfo.current
    val density = LocalDensity.current
    val ime = WindowInsets.ime
    val bars = WindowInsets.systemBars
    val shown by remember(ime, bars, density) {
        derivedStateOf { ime.getBottom(density) > bars.getBottom(density) }
    }
    val inGallery = remember(shown) { !shown || window.isWindowFocused }
    return if (inGallery && window.isWindowFocused) imePadding() else this
}

// Follow the keyboard's real edge. A landscape IME can leave less than the height of
// the navigation bar. Slide the header out intact and keep the focused search field mounted.
internal fun Modifier.makeRoomForKeyboard(windowHeight: Dp) = clipToBounds().layout { child, bounds ->
    val header = child.measure(bounds.copy(maxHeight = Constraints.Infinity))
    val pageSpace = (windowHeight.roundToPx() - header.height).coerceIn(0, 160.dp.roundToPx())
    val height = bounds.constrainHeight((bounds.maxHeight - pageSpace).coerceIn(0, header.height))
    layout(header.width, height) {
        if (height > 0) header.placeRelative(0, height - header.height)
    }
}

@Composable
private fun Header(
    width: Dp,
    windowHeight: Dp,
    page: IntState,
    onPageChange: (Int) -> Unit,
    onToggleDark: () -> Unit,
    onReset: () -> Unit,
) {
    val wide = width >= TwoPaneWidth
    val compact = !wide && width < with(LocalDensity.current) { 64.dp + 300.sp.toDp() }
    val tabs = listOf(
        when {
            wide -> Res.string.components
            compact -> Res.string.catalog_tiny
            else -> Res.string.controls_short
        },
        if (wide) Res.string.animations else Res.string.motion_short,
        if (compact) Res.string.examples_short else Res.string.examples,
        Res.string.theme_page,
    ).map { stringResource(it) }
    val icons = listOf(Res.drawable.ic_shapes, Res.drawable.ic_play, Res.drawable.ic_layers, Res.drawable.ic_palette)
    val showIcons = if (tabs.any { it.length > 4 }) width >= 860.dp else width >= 340.dp
    val navigation: @Composable (Modifier) -> Unit = { modifier ->
        RevoNavigationBar(modifier) {
            tabs.forEachIndexed { index, label ->
                val selected = remember(page, index) { derivedStateOf { page.intValue == index } }
                RevoNavigationBarItem(selected, { onPageChange(index) }, label) {
                    if (showIcons) {
                        Icon(painterResource(icons[index]), null, Modifier.size(if (wide) 18.dp else 16.dp))
                    }
                }
            }
        }
    }
    Column(
        Modifier.fillMaxWidth().makeRoomForKeyboard(windowHeight)
            .padding(horizontal = if (wide) 28.dp else 16.dp, vertical = if (wide) 20.dp else 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                RevoMark()
                Spacer(Modifier.width(12.dp))
                Text(
                    stringResource(Res.string.brand),
                    color = RevoTheme.colors.text,
                    fontSize = if (compact) 20.sp else 26.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.8).sp,
                )
            }
            if (wide) navigation(Modifier.width(minOf(536.dp, width - 364.dp)))
            HeaderActions(page, onToggleDark, onReset, if (wide) Modifier.weight(1f) else Modifier)
        }
        if (!wide) navigation(Modifier)
    }
}

/** Changing tabs only repositions the controls. Keep the header height and the page viewport fixed. */
@Composable
private fun HeaderActions(
    page: IntState,
    onToggleDark: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier,
) {
    val dark = RevoTheme.current.dark
    Layout(
        modifier = modifier,
        content = {
            RevoIconButton(stringResource(Res.string.dark_mode), onToggleDark, selected = dark) { tint, size ->
                val icon = if (dark) Res.drawable.ic_sun else Res.drawable.ic_moon
                Icon(painterResource(icon), null, Modifier.size(size), tint)
            }
            RevoTextButton(onClick = onReset) {
                ResetGlyph()
                Text(stringResource(Res.string.reset))
            }
        },
    ) { children, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val toggle = children[0].measure(loose)
        val reset = children[1].measure(loose.offset(horizontal = -toggle.width))
        val width = (toggle.width + reset.width).coerceIn(constraints.minWidth, constraints.maxWidth)
        val height = maxOf(toggle.height, reset.height, constraints.minHeight)
        layout(width, height) {
            val showReset = page.intValue == 3
            val end = if (showReset) width - reset.width else width
            toggle.placeRelative(end - toggle.width, (height - toggle.height) / 2)
            if (showReset) reset.placeRelative(end, (height - reset.height) / 2)
        }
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
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            swatches.forEachIndexed { index, swatch ->
                RevoSettingColorSwatch(
                    color = swatch.color,
                    description = stringResource(swatch.name),
                    selected = selected == index,
                    onClick = { onSelect(index) },
                )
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
        modifier = Modifier.fillMaxWidth().height(if (wide) 326.dp else 225.dp).clip(style.smoothCardShape),
        background = { Landscape(Modifier.fillMaxSize()) },
    ) {
        RevoGlassCard(
            modifier = Modifier.align(Alignment.BottomCenter).padding(14.dp).fillMaxWidth(),
            glass = glass,
            shape = RevoSmoothCornerShape(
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
                RevoTextButton(onClick = onNext, primary = true) { Text(stringResource(Res.string.next_color)) }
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
