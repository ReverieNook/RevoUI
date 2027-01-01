// SPDX-License-Identifier: GPL-3.0-or-later
package top.lanrhyme.revo.showcase

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import top.lanrhyme.revo.showcase.resources.*
import top.reverienook.revo.ui.*
import kotlin.math.roundToInt

@Composable
internal fun options() = listOf(Res.string.day, Res.string.dusk, Res.string.night).map { stringResource(it) }

@Composable
private fun Samples(content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
internal fun catalogCaptionColor() =
    if (RevoTheme.current.dark) RevoTheme.colors.subText else RevoTheme.colors.icon

@Composable
internal fun Caption(text: String) {
    Text(text, fontSize = 13.sp, color = catalogCaptionColor())
}

@Composable
internal fun ComponentSample(entry: Component, feedback: RevoSnackbarHostState, code: PreviewCode) {
    val title = stringResource(entry.label)
    val colors = RevoTheme.colors
    val scope = rememberCoroutineScope()
    when (entry) {
        Component.ColorGrid -> ColorGridSample()
        Component.SearchableSelect -> SearchableSelectSample(code)
        Component.SwipeAction -> SwipeActionSample()
        Component.Reorderable -> ReorderableSample(code)
        Component.GradientEditor -> GradientEditorSample(code)
        Component.Keycap -> KeycapSample(code)
        Component.CompareSlider -> CompareSliderSample()
        Component.Tooltip -> TooltipSample()
        Component.Select -> SelectSample(code)
        Component.StepIndicator -> StepIndicatorSample(code)
        Component.SplitButton -> SplitButtonSample()
        Component.RatingBar -> RatingSample(title, code)
        Component.FilterChip -> FilterChipSample(code)
        Component.Breadcrumbs -> BreadcrumbSample(code)
        Component.Pagination -> PaginationSample()
        Component.Avatar -> AvatarSample()
        Component.AvatarGroup -> AvatarGroupSample(code)
        Component.Banner -> BannerSample()
        Component.Button -> {
            var count by rememberSaveable { mutableIntStateOf(0) }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Samples {
                    RevoButton({ count++ }) { Text(stringResource(Res.string.catalog_primary)) }
                    RevoButton({ count++ }, primary = false) { Text(stringResource(Res.string.catalog_secondary)) }
                }
                Caption(stringResource(Res.string.catalog_clicks, count))
            }
        }
        Component.TextButton -> {
            var count by rememberSaveable { mutableIntStateOf(0) }
            Samples {
                RevoTextButton({ count++ }, primary = true) {
                    Icon(painterResource(Res.drawable.ic_plus), null, Modifier.size(16.dp))
                    Text(stringResource(Res.string.catalog_add))
                }
                RevoTextButton({ count = 0 }) { Text(stringResource(Res.string.reset)) }
                RevoBadge(count.toString())
            }
        }
        Component.ScrollIndicator -> ScrollIndicatorSample()
        Component.FloatingPanel -> FloatingPanelSample()
        Component.PanelElement -> PanelElementSample()
        Component.FlightHost -> FlightSample()
        Component.Spatial, Component.Effects -> MotionCurveCard(entry)
        Component.FlightItem, Component.PageWeight, Component.Angle, Component.CheckIcon,
        Component.Trail, Component.Position, Component.SelectionTrack, Component.Swap, Component.Placement,
        Component.Resize, Component.Shake, Component.TraceBorder -> AdvancedMotionCard(entry)
        Component.GlassBorder -> GlassBorderSample()
        Component.MenuItem -> MenuItemSample()
        Component.RadioRow -> RadioRowSample()
        Component.NumberInput -> {
            var size by rememberSaveable { mutableStateOf("26") }
            var open by remember { mutableStateOf(false) }
            val ink = RevoTheme.colors.text
            Box {
                RevoTextButton({ open = true }) {
                    Text("$size px")
                    RevoChevronIcon(open)
                }
                RevoNumberInputPopup(
                    expanded = open,
                    onDismissRequest = { open = false },
                    initialText = size,
                    onConfirm = {
                        size = it.toString().removeSuffix(".0")
                        open = false
                    },
                    labels = RevoNumberInputLabels(
                        stringResource(Res.string.number_backspace), stringResource(Res.string.number_clear),
                        stringResource(Res.string.cancel), stringResource(Res.string.catalog_confirm),
                        stringResource(Res.string.number_left), stringResource(Res.string.number_right),
                    ),
                    range = 0.1..100.0, decimals = 1, unit = "px",
                ) { diameter ->
                    Box(Modifier.size((diameter * 0.28).coerceAtLeast(1.0).dp)
                        .background(ink, androidx.compose.foundation.shape.CircleShape))
                }
            }
        }
        Component.SliderFineTunePopup -> FineTuneSample()
        Component.Divider -> DividerSample()
        Component.SettingItem -> SettingItemSample()
        Component.SettingDropdown -> SettingDropdownSample()
        Component.SettingSlider -> SettingSliderSample()
        Component.SettingSegment -> SettingSegmentSample()
        Component.SettingInfoCard -> RevoSettingInfoCard(
            stringResource(Res.string.settings_glass), stringResource(Res.string.glass_hint),
        )
        Component.SettingsLayout -> SettingsLayoutSample()
        Component.SettingsScrollContainer -> ScrollContainerSample()
        Component.DialogSurface -> DialogSample()
        Component.Hover -> HoverSample()
        Component.Glow -> GlowSample()
        Component.Jelly -> JellySample()
        Component.Highlight -> HighlightSample()
        Component.Sheen -> SheenSample()
        Component.Expand -> ExpandSample()
        Component.PanelTransition -> PanelTransitionSample()
        Component.EdgeEntrance -> EntranceSample()
        Component.GlassCard -> {
            val hint = if (RevoTheme.motion == RevoMotion.Off) Res.string.settings_glass else Res.string.glass_drag
            RevoGlassHost(
                Modifier.fillMaxWidth().height(82.dp).clip(RevoTheme.current.smoothCardShape),
                background = { Landscape(Modifier.fillMaxSize()) },
            ) {
                RevoGlassCard(Modifier.align(Alignment.Center).fillMaxWidth(0.72f)) {
                    Text(
                        stringResource(hint), Modifier.align(Alignment.Center).padding(vertical = 13.dp),
                        fontSize = 14.sp, fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
        Component.Switch -> {
            var first by rememberSaveable { mutableStateOf(true) }
            var second by rememberSaveable { mutableStateOf(false) }
            code.bind { switchSnippet(first, second) }
            Samples {
                for (i in 0..2) {
                    val checked = when (i) {
                        0 -> first
                        1 -> second
                        else -> false
                    }
                    val label = stringResource(
                        when {
                            i == 2 -> Res.string.catalog_disabled
                            checked -> Res.string.switch_on
                            else -> Res.string.switch_off
                        },
                    )
                    Column(
                        Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        RevoSwitch(
                            checked, { if (i == 0) first = it else second = it },
                            Modifier.semantics { contentDescription = label }, enabled = i != 2,
                        )
                        Caption(label)
                    }
                }
            }
        }
        Component.Checkbox, Component.RadioButton -> {
            var toggles by rememberSaveable { mutableIntStateOf(5) }
            var selected by rememberSaveable { mutableIntStateOf(1) }
            val radio = entry == Component.RadioButton
            code.bind { if (radio) entry.sampleAt(selected) else checkboxesSnippet(toggles) }
            val group = if (radio) Modifier.selectableGroup() else Modifier
            Row(group.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                options().forEachIndexed { i, option ->
                    val mask = 1 shl i
                    val select = { if (radio) selected = i else toggles = toggles xor mask }
                    val active = if (radio) selected == i else toggles and mask != 0
                    val source = remember { MutableInteractionSource() }
                    val target = if (radio) {
                        Modifier.selectable(
                            active, role = Role.RadioButton, interactionSource = source, onClick = select,
                        )
                    } else {
                        Modifier.toggleable(active, role = Role.Checkbox, interactionSource = source) { select() }
                    }
                    Column(
                        Modifier.weight(1f).pressScale(source, 0.93f)
                            .revoHover(shape = RevoTheme.current.smoothCardShape).then(target).padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        if (radio) RevoRadioButton(active, null) else RevoCheckbox(active, null)
                        Caption(option)
                    }
                }
            }
        }
        Component.TriStateCheckbox -> {
            var step by rememberSaveable { mutableIntStateOf(1) }
            code.bind { entry.sampleAt(step) }
            val values = listOf(ToggleableState.Off, ToggleableState.Indeterminate, ToggleableState.On)
            val labels = listOf(Res.string.switch_off, Res.string.catalog_partial, Res.string.catalog_checked)
            Samples {
                RevoTriStateCheckbox(values[step], { step = (step + 1) % values.size }, Modifier.semantics {
                    contentDescription = title
                })
                Caption(stringResource(labels[step]))
            }
        }
        Component.Slider, Component.QuickSlider -> {
            var value by rememberSaveable { mutableFloatStateOf(0.62f) }
            code.bind { if (entry == Component.Slider) sliderSnippet(value) else quickSliderSnippet(value) }
            val label = stringResource(Res.string.progress_value, (value * 100).roundToInt())
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (entry == Component.Slider) {
                    RevoSlider(value, { value = it }, Modifier.semantics { contentDescription = title })
                } else {
                    RevoQuickSlider(value, { value = it }, title, label, Modifier.fillMaxWidth())
                }
                Caption(label)
            }
        }
        Component.RangeSlider -> {
            var low by rememberSaveable { mutableFloatStateOf(20f) }
            var high by rememberSaveable { mutableFloatStateOf(76f) }
            code.bind { rangeSliderSnippet(low, high) }
            val presets = listOf(0f..35f, 20f..76f, 65f..100f)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                RevoChoiceGroup(
                    listOf(
                        stringResource(Res.string.range_shadows),
                        stringResource(Res.string.range_midtones),
                        stringResource(Res.string.range_highlights),
                    ),
                    selectedIndex = presets.indexOf(low..high),
                    onSelect = { low = presets[it].start; high = presets[it].endInclusive },
                )
                RevoRangeSlider(
                    low..high, { low = it.start; high = it.endInclusive }, valueRange = 0f..100f,
                )
                Caption(stringResource(Res.string.scene_range, low.roundToInt(), high.roundToInt()))
            }
        }
        Component.ChoiceGroup -> {
            var selection by rememberSaveable { mutableIntStateOf(0) }
            code.bind { entry.sampleAt(selection) }
            RevoChoiceGroup(listOf("PNG", "JPEG", "WebP", "SVG", "AVIF"), selection, { selection = it })
        }
        Component.Chip -> {
            var selection by rememberSaveable { mutableIntStateOf(1) }
            val chips = listOf(Res.string.catalog_chip_a, Res.string.catalog_chip_b, Res.string.catalog_chip_c)
            Samples {
                chips.forEachIndexed { i, name ->
                    val mask = 1 shl i
                    RevoChip(
                        stringResource(name), { selection = selection xor mask }, selected = selection and mask != 0,
                    )
                }
            }
        }
        Component.Stepper -> {
            var count by rememberSaveable { mutableIntStateOf(12) }
            code.bind { entry.sampleAt(count) }
            RevoStepper(count, { count = it }, stringResource(Res.string.decrease), stringResource(Res.string.increase))
        }
        Component.IconButton -> {
            var selected by rememberSaveable { mutableIntStateOf(0) }
            val icons = listOf(Res.drawable.ic_sun, Res.drawable.ic_sunset, Res.drawable.ic_moon)
            Samples {
                options().forEachIndexed { index, label ->
                    RevoIconButton(label, { selected = index }, selected = selected == index) { tint, size ->
                        Icon(painterResource(icons[index]), null, Modifier.size(size), tint)
                    }
                }
            }
        }
        Component.IconToggleButton -> {
            var checked by rememberSaveable { mutableStateOf(false) }
            RevoIconToggleButton(stringResource(Res.string.catalog_favorite), checked, { checked = it }) {
                Icon(painterResource(Res.drawable.ic_star), null)
            }
        }
        Component.Fab -> {
            var count by rememberSaveable { mutableIntStateOf(0) }
            Samples {
                RevoFab(stringResource(Res.string.catalog_add), { count++ }) {
                    Icon(painterResource(Res.drawable.ic_plus), null, Modifier.size(22.dp))
                }
                Caption(stringResource(Res.string.catalog_clicks, count))
            }
        }
        Component.AnimatedNumber -> {
            var count by rememberSaveable { mutableIntStateOf(99) }
            Samples {
                RevoIconButton(stringResource(Res.string.decrease), { count-- }) { tint, size ->
                    Icon(painterResource(Res.drawable.ic_minus), null, Modifier.size(size), tint)
                }
                RevoAnimatedNumber(count, color = colors.accent)
                RevoIconButton(stringResource(Res.string.increase), { count++ }) { tint, size ->
                    Icon(painterResource(Res.drawable.ic_plus), null, Modifier.size(size), tint)
                }
            }
        }
        Component.HoldToConfirmButton -> {
            var confirmed by rememberSaveable { mutableStateOf(false) }
            if (confirmed) {
                RevoButton({ confirmed = false }, primary = false) { Text(stringResource(Res.string.reset)) }
            } else {
                RevoHoldToConfirmButton(stringResource(Res.string.catalog_press), { confirmed = true })
            }
        }
        Component.ChevronIcon -> {
            var expanded by rememberSaveable { mutableStateOf(false) }
            code.bind { chevronSnippet(expanded) }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                RevoTextButton({ expanded = !expanded }) {
                    Text(stringResource(if (expanded) Res.string.panel_collapse else Res.string.panel_expand))
                    RevoChevronIcon(expanded, size = 20.dp)
                }
                RevoExpand(expanded) {
                    Text(stringResource(Res.string.chevron_icon_try), Modifier.padding(8.dp), color = colors.subText)
                }
            }
        }
        Component.SettingColorSwatch -> {
            var picked by rememberSaveable { mutableIntStateOf(0) }
            code.bind { entry.sampleAt(picked) }
            Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.SpaceEvenly) {
                swatches.take(5).forEachIndexed { i, swatch ->
                    val label = if (i == 4) Res.string.custom_swatch else swatch.name
                    RevoSettingColorSwatch(
                        swatch.color, stringResource(label), { picked = i }, selected = picked == i, custom = i == 4,
                    )
                }
            }
        }
        Component.ColorDot -> {
            var selected by rememberSaveable { mutableIntStateOf(1) }
            Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.SpaceEvenly) {
                swatches.forEachIndexed { i, swatch ->
                    RevoColorDot(
                        swatch.color, stringResource(swatch.name), { selected = i }, selected = selected == i,
                    )
                }
            }
        }
        Component.TextInput, Component.SearchBar -> {
            var text by rememberSaveable { mutableStateOf("") }
            if (entry == Component.TextInput) {
                RevoTextInput(text, { text = it }, stringResource(Res.string.catalog_input_hint))
            } else {
                RevoSearchBar(
                    text, { text = it }, stringResource(Res.string.catalog_search_field),
                    stringResource(Res.string.clear_query),
                )
            }
        }
        Component.DropdownMenu -> {
            var open by remember { mutableStateOf(false) }
            var selected by rememberSaveable { mutableIntStateOf(0) }
            val labels = options()
            Box {
                RevoTextButton({ open = true }) {
                    Text(labels[selected])
                    RevoChevronIcon(open)
                }
                RevoDropdownMenu(open, { open = false }, glass = true) {
                    labels.forEachIndexed { i, text ->
                        RevoDropdownMenuItem(text, { selected = i; open = false }, selected = i == selected)
                    }
                }
            }
        }
        Component.HsvPicker -> HsvPickerSample(code)
        Component.CurveEditor -> CurveEditorSample(code)
        Component.IconSegmentedBar -> {
            var selected by rememberSaveable { mutableIntStateOf(0) }
            code.bind { entry.sampleAt(selected) }
            val tabs = listOf(
                Res.string.color_wheel to Res.drawable.ic_tabler_color_wheel,
                Res.string.color_square to Res.drawable.ic_tabler_color_square,
                Res.string.color_palettes to Res.drawable.ic_grid,
                Res.string.color_sliders to Res.drawable.ic_sliders,
            )
            RevoIconSegmentedBar(tabs.map { stringResource(it.first) }, selected, { selected = it }) { i, tint ->
                Icon(painterResource(tabs[i].second), contentDescription = null, tint = tint)
            }
        }
        Component.SegmentedBar, Component.TabRow, Component.NavigationBar -> {
            var selected by rememberSaveable { mutableIntStateOf(0) }
            code.bind { entry.sampleAt(selected) }
            val labels = options()
            when (entry) {
                Component.SegmentedBar -> RevoSegmentedBar(labels, selected, { selected = it })
                Component.TabRow -> RevoTabRow(labels, selected, { selected = it })
                else -> {
                    val icons = listOf(Res.drawable.ic_sun, Res.drawable.ic_sunset, Res.drawable.ic_moon)
                    RevoGlassHost(
                        Modifier.fillMaxWidth().height(112.dp).clip(RevoTheme.current.smoothCardShape),
                        background = { Landscape(Modifier.fillMaxSize(), sceneCard(selected)) },
                    ) {
                        RevoNavigationBar(Modifier.align(Alignment.Center).padding(12.dp)) {
                            labels.forEachIndexed { i, name ->
                                RevoNavigationBarItem(selected == i, { selected = i }, name) {
                                    Icon(painterResource(icons[i]), null, Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
        Component.Carousel -> {
            val labels = options()
            val state = rememberPagerState { labels.size }
            code.bind { carouselSnippet(state.currentPage, labels) }
            val motion = RevoTheme.motion
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                RevoTabRow(labels, state)
                RevoCarousel(state, Modifier.height(110.dp)) { page ->
                    Box(Modifier.fillMaxSize().clip(RevoTheme.current.smoothCardShape).clickable {
                        scope.launch { state.revoScrollToPage((page + 1) % labels.size, motion) }
                    }) {
                        Landscape(Modifier.fillMaxSize().graphicsLayer {
                            val weight = if (motion == RevoMotion.Off) 1f else state.revoPageWeight(page)
                            scaleX = 1f + 0.08f * (1f - weight)
                            scaleY = scaleX
                        }, sceneCard(page))
                    }
                }
                RevoPageIndicator(state)
                Caption(stringResource(Res.string.carousel_scrub))
            }
        }
        Component.MediaCard -> {
            var checked by rememberSaveable { mutableStateOf(false) }
            RevoMediaCard(
                stringResource(Res.string.scene_amber), Modifier.height(162.dp),
                subtitle = stringResource(Res.string.dusk),
                trailing = {
                    RevoIconToggleButton(stringResource(Res.string.catalog_favorite), checked, { checked = it }) {
                        Icon(painterResource(Res.drawable.ic_star), null)
                    }
                },
            ) { Landscape(Modifier.fillMaxSize(), sceneCard(1)) }
        }
        Component.GlassSurface -> {
            RevoGlassHost(
                Modifier.fillMaxWidth().height(162.dp).clip(RevoTheme.current.smoothCardShape),
                background = { Landscape(Modifier.fillMaxSize()) },
            ) {
                RevoGlassSurface(Modifier.align(Alignment.Center)) {
                    Text(stringResource(Res.string.settings_glass), Modifier.padding(20.dp))
                }
            }
        }
        Component.ListItem -> {
            var on by rememberSaveable { mutableStateOf(true) }
            RevoListItem(
                stringResource(Res.string.blur), supportingText = stringResource(Res.string.navigation_blur),
                leadingContent = { Icon(painterResource(Res.drawable.ic_layers), null) },
                trailingContent = {
                    RevoSwitch(on, { on = it }, Modifier.semantics { contentDescription = title })
                },
            )
        }
        Component.SettingGroup -> {
            var on by rememberSaveable { mutableStateOf(true) }
            Box(Modifier.background(colors.bg, RevoTheme.current.smoothCardShape).padding(5.dp)) {
                RevoSettingGroup(stringResource(Res.string.settings_card), Modifier.revoResize()) {
                    item(key = "sun") { RevoSettingSwitch(stringResource(Res.string.sun), on, { on = it }) }
                    if (on) item(key = "size") { RevoSettingValue(stringResource(Res.string.sun_size), "50%") }
                    item(key = "sky", highlighted = !on) {
                        val sky = stringResource(if (on) Res.string.day else Res.string.night)
                        RevoSettingValue(stringResource(Res.string.sky), sky)
                    }
                }
            }
        }
        Component.ExpandableCard -> {
            var expanded by rememberSaveable { mutableStateOf(false) }
            RevoExpandableCard(
                title, expanded, { expanded = it }, summary = stringResource(Res.string.catalog_expand),
            ) {
                Landscape(Modifier.fillMaxWidth().height(90.dp))
            }
        }
        Component.EmptyState -> RevoEmptyState(
            stringResource(Res.string.catalog_no_data), icon = { Icon(painterResource(Res.drawable.ic_folder), null) },
        )
        Component.Badge -> {
            var number by rememberSaveable { mutableIntStateOf(3) }
            Samples {
                RevoBadge(number.toString())
                RevoIconButton(stringResource(Res.string.increase), { number++ }) { tint, size ->
                    Icon(painterResource(Res.drawable.ic_plus), null, Modifier.size(size), tint)
                }
            }
        }
        Component.LinearProgressIndicator, Component.CircularProgressIndicator -> {
            var busy by rememberSaveable { mutableStateOf(false) }
            var step by rememberSaveable { mutableIntStateOf(3) }
            val value = if (busy && LocalPageActive.current.value) null else step / 5f
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (entry == Component.LinearProgressIndicator) RevoLinearProgressIndicator(value)
                else RevoCircularProgressIndicator(value)
                Samples {
                    RevoIconButton(
                        stringResource(Res.string.progress_next), { step = (step + 1) % 6 }, enabled = !busy,
                    ) { tint, size ->
                        Icon(painterResource(Res.drawable.ic_plus), null, Modifier.size(size), tint)
                    }
                    if (!busy) RevoSwap(step) { Text(stringResource(Res.string.progress_value, it * 20)) }
                    RevoChip(stringResource(Res.string.indeterminate), { busy = !busy }, selected = busy)
                }
            }
        }
        Component.Skeleton -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            RevoSkeleton(Modifier.fillMaxWidth(0.8f), animate = LocalPageActive.current.value)
            RevoSkeleton(Modifier.fillMaxWidth(), animate = LocalPageActive.current.value)
            RevoSkeleton(Modifier.fillMaxWidth(0.5f), animate = LocalPageActive.current.value)
        }
        Component.LoadingDots -> RevoLoadingDots(animate = LocalPageActive.current.value)
        Component.Snackbar -> {
            val message = stringResource(Res.string.catalog_message_text)
            RevoButton({ scope.launch { feedback.showSnackbar(message) } }) {
                Text(stringResource(Res.string.catalog_message))
            }
        }
        Component.ConfirmDialog, Component.Panel -> {
            var open by remember { mutableStateOf(false) }
            val dialog = entry == Component.ConfirmDialog
            RevoButton({ open = true }) {
                Text(stringResource(if (dialog) Res.string.catalog_alert else Res.string.catalog_sheet))
            }
            if (dialog && open) {
                RevoConfirmDialog(
                    title, stringResource(Res.string.catalog_question), stringResource(Res.string.catalog_confirm),
                    stringResource(Res.string.cancel), { open = false }, { open = false },
                )
            } else if (!dialog) {
                RevoPanel(open, title, stringResource(Res.string.close), { open = false }) {
                    Landscape(
                        Modifier.fillMaxWidth().padding(16.dp).height(180.dp).clip(RevoTheme.current.smoothCardShape),
                    )
                }
            }
        }
        Component.EdgeReveal -> {
            var show by rememberSaveable { mutableStateOf(true) }
            Samples {
                Box(Modifier.size(80.dp, 44.dp), contentAlignment = Alignment.Center) {
                    RevoEdgeReveal(show) { RevoMark() }
                }
                RevoButton({ show = !show }, primary = false) { Text(stringResource(Res.string.catalog_reveal)) }
            }
        }
        Component.WaveReveal -> {
            var night by rememberSaveable { mutableStateOf(false) }
            RevoWaveReveal(
                night,
                Modifier.fillMaxWidth().height(126.dp).clip(RevoTheme.current.smoothCardShape)
                    .clickable(onClickLabel = title) { night = !night },
                background = { Landscape(Modifier.fillMaxSize(), Postcard("", sky = Sky.Day)) },
            ) { Landscape(Modifier.fillMaxSize(), Postcard("", sky = Sky.Night, stars = true)) }
        }
        Component.Bounce -> {
            var pulse by rememberSaveable { mutableIntStateOf(0) }
            Samples {
                Box(Modifier.revoBounce(pulse, strength = DemoBounceStrength)) { RevoMark() }
                RevoButton({ pulse++ }) { Text(stringResource(Res.string.catalog_bounce)) }
            }
        }
    }
}
