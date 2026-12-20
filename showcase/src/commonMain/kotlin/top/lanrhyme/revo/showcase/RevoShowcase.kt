// SPDX-License-Identifier: GPL-3.0-or-later
package top.lanrhyme.revo.showcase

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.painterResource
import top.lanrhyme.revo.showcase.resources.*
import top.reverienook.revo.ui.*
import kotlin.math.roundToInt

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
fun RevoShowcase(onDarkModeChange: (Boolean) -> Unit = {}) {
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
    val scroll = if (page == 0) galleryScroll else appearanceScroll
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

    RevoTheme(style) {
        BoxWithConstraints(
            Modifier.fillMaxSize().background(RevoTheme.colors.bg).safeDrawingPadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            val wide = maxWidth >= 780.dp
            val margin = if (wide) 28.dp else 16.dp
            Column(Modifier.widthIn(max = 1000.dp).fillMaxWidth().imePadding()) {
                Header(wide, page, { page = it }, { dark = !dark }) {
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
                Box(Modifier.fillMaxWidth().weight(1f)) {
                    Column(
                        Modifier.fillMaxWidth().verticalScroll(scroll)
                            .padding(start = margin, end = margin, bottom = margin),
                    ) {
                        if (page == 0) {
                            ComponentGallery(gallery, wide, glass)
                        } else {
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
                                )
                            }
                            val preview: @Composable () -> Unit = {
                                PreviewPanel(
                                    swatch = current,
                                    wide = wide,
                                    glass = glass,
                                    onGlassChange = { glass = it },
                                    onBlurChange = { blur = it },
                                    onNext = {
                                        selected = (selected + 1) % swatches.size
                                        wallpaper = false
                                    },
                                )
                            }
                            if (wide) {
                                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                                    Column(Modifier.weight(1f)) { appearance() }
                                    Column(Modifier.weight(1.12f)) { preview() }
                                }
                            } else {
                                preview()
                                Spacer(Modifier.height(20.dp))
                                appearance()
                            }
                        }
                    }
                    RevoTopRightScrollIndicator(scroll, endPadding = 3.dp)
                }
            }
        }
    }
}

@Composable
private fun Header(
    wide: Boolean,
    page: Int,
    onPageChange: (Int) -> Unit,
    onToggleDark: () -> Unit,
    onReset: () -> Unit,
) {
    val tabs = listOf(stringResource(Res.string.components), stringResource(Res.string.appearance))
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
            if (wide) RevoSegmentedBar(tabs, page, onPageChange, Modifier.width(268.dp))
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

// Grouped settings follow ReveriePaint's 3 dp gaps and smaller interior corners.
@Composable
internal fun SettingCard(first: Boolean = false, last: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    val corners = RevoTheme.corners
    val inside = 6.dp * corners.scale
    val top = if (first) corners.card else inside
    val bottom = if (last) corners.card else inside
    Surface(
        shape = RoundedCornerShape(top, top, bottom, bottom),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(content = content)
    }
}

@Composable
private fun SwitchRow(
    label: StringResource,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    Row(
        Modifier.fillMaxWidth().toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 18.dp).heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Label(label)
            if (!enabled) {
                Text(stringResource(Res.string.unavailable), fontSize = 12.sp, color = RevoTheme.colors.subText)
            }
        }
        RevoSwitch(
            checked, onChange,
            Modifier.focusProperties { canFocus = false }.clearAndSetSemantics {},
            enabled = enabled,
        )
    }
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
    Column(Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
        Label(label)
        Spacer(Modifier.height(8.dp))
        RevoSegmentedBar(labels.map { stringResource(it) }, index, onSelect)
    }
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
) {
    val style = RevoTheme.current
    Title(Res.string.appearance)
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        SettingCard(first = true) { SwitchRow(Res.string.dark_mode, style.dark, onDarkChange) }
        if (RevoTheme.supportsWallpaper) {
            SettingCard { SwitchRow(Res.string.wallpaper, style.followWallpaper, onWallpaperChange) }
        }
        SettingCard { Swatches(if (style.followWallpaper) -1 else selected, onSelect) }
        SettingCard {
            Choice(
                Res.string.style,
                listOf(Res.string.morandi, Res.string.neutral, Res.string.earth, Res.string.glow),
                style.palette.ordinal,
            ) { onPaletteChange(RevoPalette.entries[it]) }
        }
        SettingCard {
            Choice(
                Res.string.contrast,
                listOf(Res.string.soft, Res.string.standard, Res.string.high),
                style.contrast.ordinal,
            ) { onContrastChange(RevoContrast.entries[it]) }
        }
        SettingCard {
            Column(Modifier.padding(horizontal = 18.dp).padding(top = 12.dp, bottom = 4.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Label(Res.string.radius)
                    Text(
                        stringResource(Res.string.dp_value, style.corners.card.value.roundToInt()),
                        color = RevoTheme.colors.accent,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp,
                    )
                }
                val label = stringResource(Res.string.radius)
                RevoSlider(
                    value = style.corners.card.value,
                    onValueChange = { onRadiusChange(it.roundToInt()) },
                    valueRange = 0f..28.8f,
                    modifier = Modifier.semantics { contentDescription = label },
                )
            }
        }
        SettingCard(last = true) {
            Choice(
                Res.string.motion,
                listOf(Res.string.smooth, Res.string.fast, Res.string.off),
                style.motion.ordinal,
            ) { onMotionChange(RevoMotion.entries[it]) }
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
    glass: RevoGlass,
    onGlassChange: (RevoGlass) -> Unit,
    onBlurChange: (Boolean) -> Unit,
    onNext: () -> Unit,
) {
    val style = RevoTheme.current
    val colors = RevoTheme.colors
    Title(Res.string.preview)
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
    SettingCard(first = true) {
        SwitchRow(
            Res.string.blur,
            checked = style.blurEnabled && RevoTheme.supportsBlur,
            onChange = onBlurChange,
            enabled = RevoTheme.supportsBlur,
        )
    }
    Spacer(Modifier.height(3.dp))
    SettingCard(last = true) {
        Choice(
            Res.string.glass,
            listOf(Res.string.bar, Res.string.popup, Res.string.dock),
            glass.ordinal,
        ) { onGlassChange(RevoGlass.entries[it]) }
    }
}
