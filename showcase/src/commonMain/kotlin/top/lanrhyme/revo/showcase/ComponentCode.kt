// SPDX-License-Identifier: GPL-3.0-or-later
package top.lanrhyme.revo.showcase

/** Short, copyable bodies for a composable inside RevoTheme. */
internal val Component.sample: String
    get() = sampleAt()

internal fun Component.sampleAt(selection: Int? = null): String =
    when (this) {
        Component.ColorGrid -> """
            var picked by remember { mutableIntStateOf(0) }
            val palette = listOf(Color(0xFF879ED1), Color(0xFFD58E9E), Color.Transparent)
            RevoColorGrid(palette, picked, { picked = it }, columns = 3)
        """
        Component.SearchableSelect -> searchMenuSnippet()
        Component.SwipeAction -> """
            var side by remember { mutableStateOf(RevoSwipeSide.Closed) }
            var saved by remember { mutableStateOf(false) }
            RevoSwipeAction(
                side, { side = it },
                end = RevoSwipeOption(if (saved) "Unstar" else "Star") { saved = !saved },
            ) { Text(if (saved) "★ Sunset" else "Sunset", Modifier.padding(12.dp)) }
        """
        Component.Reorderable -> """
            val order = remember { mutableStateListOf("Sky", "Mountains", "Lake") }
            RevoReorderable(
                order, key = { it }, columns = 1,
                onMove = { from, to -> order.add(to, order.removeAt(from)) },
            ) { name, held ->
                Text(name, Modifier.padding(12.dp),
                    color = if (held) RevoTheme.colors.accent else RevoTheme.colors.text)
            }
        """
        Component.GradientEditor -> gradientEditorSnippet()
        Component.Keycap -> """
            RevoKeycap(listOf("Ctrl", "Shift", "S"))
        """
        Component.CompareSlider -> """
            var split by remember { mutableFloatStateOf(0.5f) }
            RevoCompareSlider(
                split, { split = it },
                before = { Box(Modifier.fillMaxSize().background(Color(0xFF879ED1))) },
                after = { Box(Modifier.fillMaxSize().background(Color(0xFFD58E9E))) },
            )
        """
        Component.Tooltip -> """
            var show by remember { mutableStateOf(false) }
            var saved by remember { mutableStateOf(false) }
            LaunchedEffect(show) {
                if (show) {
                    kotlinx.coroutines.delay(1500)
                    show = false
                }
            }
            Box {
                val hint = if (saved) "Remove from favorites" else "Add to favorites"
                RevoTooltip(hint, enabled = !show) {
                    RevoIconToggleButton(hint, saved, { saved = it; show = true }) {
                        Text(if (saved) "★" else "☆")
                    }
                }
                RevoTooltipPopup(show, if (saved) "Saved" else "Removed", RevoTooltipPlacement.End) {
                    show = false
                }
            }
        """
        Component.Select -> """
            var format by remember { mutableIntStateOf(${selection ?: 0}) }
            RevoSelect(listOf("PNG", "JPEG", "WebP"), format, { format = it })
        """
        Component.StepIndicator -> """
            var step by remember { mutableIntStateOf(${selection ?: 1}) }
            RevoStepIndicator(listOf("Edit", "Preview", "Export"), step) { step = it }
        """
        Component.SplitButton -> """
            var expanded by remember { mutableStateOf(false) }
            var format by remember { mutableStateOf("PNG") }
            var count by remember { mutableIntStateOf(0) }
            Box {
                RevoSplitButton(
                    { count++ }, "Format", expanded, { expanded = !expanded },
                ) { Text("Export " + format + " (" + count + ")") }
                RevoDropdownMenu(expanded, { expanded = false }) {
                    for (item in listOf("PNG", "JPEG", "WebP")) {
                        RevoDropdownMenuItem(
                            item, { format = item; expanded = false }, selected = item == format,
                        )
                    }
                }
            }
        """
        Component.RatingBar -> """
            var rating by remember { mutableIntStateOf(${selection ?: 4}) }
            RevoRatingBar(rating, { rating = it })
        """
        Component.FilterChip -> filterChipsSnippet()
        Component.Breadcrumbs -> """
            val path = listOf("Gallery", "Landscapes", "Lakes", "Seasons", "Dusk")
            var depth by remember { mutableIntStateOf(path.size) }
            RevoBreadcrumbs(path.take(depth), { depth = it + 1 }, "Parent folders")
        """
        Component.Pagination -> """
            var page by remember { mutableIntStateOf(1) }
            RevoPagination(page, 12, { page = it }, "Previous page", "Next page")
        """
        Component.Avatar -> """
            RevoAvatar("RN", description = "Reverie Nook", size = 48.dp)
        """
        Component.AvatarGroup -> """
            val names = listOf("A", "B", "C", "D", "E", "F")
            RevoAvatarGroup(count = names.size, maxVisible = 4) { index ->
                RevoAvatar(names[index])
            }
        """
        Component.Banner -> """
            var visible by remember { mutableStateOf(true) }
            RevoExpand(visible) {
                RevoBanner(
                    "Draft saved",
                    message = "Continue editing in your gallery",
                    trailing = {
                        RevoTextButton({ visible = false }) { Text("OK") }
                    },
                )
            }
        """
        Component.Button -> """
            var count by remember { mutableIntStateOf(0) }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RevoButton({ count++ }) { Text("Add " + count) }
                RevoButton({ count++ }, primary = false) { Text("Secondary") }
            }
        """
        Component.TextButton -> """
            var count by remember { mutableIntStateOf(0) }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RevoTextButton({ count++ }, primary = true) { Text("Add " + count) }
                RevoTextButton({ count = 0 }) { Text("Reset") }
            }
        """
        Component.GlassCard -> """
            RevoGlassHost(
                Modifier.fillMaxWidth().height(100.dp),
                background = {
                    Box(Modifier.fillMaxSize().background(RevoTheme.colors.accent))
                },
            ) {
                RevoGlassCard(Modifier.align(Alignment.Center).fillMaxWidth(0.72f)) {
                    Text("Press and drag", Modifier.align(Alignment.Center).padding(12.dp))
                }
            }
        """
        Component.Switch -> switchSnippet()
        Component.Checkbox -> checkboxesSnippet()
        Component.Slider -> sliderSnippet()
        Component.CurveEditor -> curveEditorSnippet()
        Component.HsvPicker -> hsvSnippet()
        Component.SegmentedBar -> """
            var index by remember { mutableIntStateOf(${selection ?: 0}) }
            RevoSegmentedBar(
                listOf("Day", "Dusk", "Night"),
                index, { index = it },
            )
        """
        Component.IconSegmentedBar -> """
            var tab by remember { mutableIntStateOf(${selection ?: 0}) }
            val icons = listOf(
                Res.drawable.ic_tabler_color_wheel,
                Res.drawable.ic_tabler_color_square,
                Res.drawable.ic_grid,
                Res.drawable.ic_sliders,
            )
            RevoIconSegmentedBar(
                listOf("Wheel", "Square", "Palettes", "Sliders"),
                tab, { tab = it },
            ) { i, tint ->
                Icon(painterResource(icons[i]), null, tint = tint)
            }
        """
        Component.Chip -> """
            var active by remember { mutableStateOf(true) }
            RevoChip("Glass", { active = !active }, selected = active)
        """
        Component.ChoiceGroup -> """
            var format by remember { mutableIntStateOf(${selection ?: 0}) }
            RevoChoiceGroup(
                labels = listOf("PNG", "JPEG", "WebP", "SVG", "AVIF"),
                selectedIndex = format,
                onSelect = { format = it },
            )
        """
        Component.RangeSlider -> rangeSliderSnippet()
        Component.Stepper -> """
            var value by remember { mutableIntStateOf(${selection ?: 12}) }
            RevoStepper(value, { value = it }, "Less", "More")
        """
        Component.IconButton -> """
            var count by remember { mutableIntStateOf(0) }
            RevoIconButton("Add", { count++ }) { tint, _ ->
                Text("+", color = tint)
            }
        """
        Component.IconToggleButton -> """
            var saved by remember { mutableStateOf(false) }
            RevoIconToggleButton("Save", saved, { saved = it }) {
                Text(if (saved) "★" else "☆")
            }
        """
        Component.Fab -> """
            var count by remember { mutableIntStateOf(0) }
            RevoFab("Add", { count++ }) { Text("+") }
        """
        Component.HoldToConfirmButton -> """
            var done by remember { mutableStateOf(false) }
            RevoHoldToConfirmButton(
                if (done) "Confirmed" else "Hold to confirm",
                { done = true }, enabled = !done,
            )
        """
        Component.RadioButton -> """
            var index by remember { mutableIntStateOf(${selection ?: 1}) }
            Row(Modifier.selectableGroup()) {
                repeat(3) { i ->
                    RevoRadioButton(index == i, { index = i })
                }
            }
        """
        Component.TriStateCheckbox -> """
            val values = listOf(ToggleableState.Off, ToggleableState.Indeterminate, ToggleableState.On)
            var step by remember { mutableIntStateOf(${selection ?: 1}) }
            RevoTriStateCheckbox(values[step], { step = (step + 1) % values.size })
        """
        Component.SettingColorSwatch -> """
            val colors = listOf(
                Color(0xFF879ED1), Color(0xFFA38BC8), Color(0xFFD58E9E),
                Color(0xFFE0A06F), Color(0xFF8BA887),
            )
            var picked by remember { mutableIntStateOf(${selection ?: 0}) }
            Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.SpaceEvenly) {
                colors.forEachIndexed { i, color ->
                    RevoSettingColorSwatch(
                        color, if (i == 4) "Custom" else "Color " + (i + 1),
                        { picked = i }, selected = picked == i, custom = i == 4,
                    )
                }
            }
        """
        Component.ColorDot -> """
            var chosen by remember { mutableStateOf(false) }
            RevoColorDot(
                RevoTheme.colors.accent, "Accent",
                { chosen = !chosen }, selected = chosen,
            )
        """
        Component.QuickSlider -> quickSliderSnippet()
        Component.TextInput -> """
            var text by remember { mutableStateOf("") }
            RevoTextInput(text, { text = it }, "Title")
        """
        Component.SearchBar -> """
            var query by remember { mutableStateOf("") }
            RevoSearchBar(query, { query = it }, "Search", "Clear")
        """
        Component.DropdownMenu -> """
            var open by remember { mutableStateOf(false) }
            var value by remember { mutableStateOf("Day") }
            Box {
                RevoTextButton({ open = true }) { Text(value) }
                RevoDropdownMenu(open, { open = false }, glass = true) {
                    for (label in listOf("Day", "Night")) {
                        RevoDropdownMenuItem(label, {
                            value = label
                            open = false
                        }, selected = label == value)
                    }
                }
            }
        """
        Component.TabRow -> """
            var tab by remember { mutableIntStateOf(${selection ?: 0}) }
            RevoTabRow(listOf("Day", "Dusk", "Night"), tab, { tab = it })
        """
        Component.NavigationBar -> """
            var page by remember { mutableIntStateOf(${selection ?: 0}) }
            RevoNavigationBar {
                listOf("Day", "Dusk", "Night").forEachIndexed { i, label ->
                    RevoNavigationBarItem(page == i, { page = i }, label) { Text(label.take(1)) }
                }
            }
        """
        Component.Carousel -> """
            val pager = rememberPagerState { 3 }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                RevoCarousel(pager, Modifier.height(140.dp)) { page ->
                    Box(Modifier.fillMaxSize(), Alignment.Center) {
                        Text("Page " + (page + 1))
                    }
                }
                RevoPageIndicator(pager)
            }
        """
        Component.MediaCard -> """
            RevoMediaCard("Dusk", Modifier.height(180.dp)) {
                Box(Modifier.fillMaxSize().background(RevoTheme.colors.accent))
            }
        """
        Component.FloatingPanel -> """
            val panel = rememberRevoFloatingPanelState(230.dp, 132.dp)
            val ink = RevoTheme.colors.accent
            Box(Modifier.fillMaxWidth().height(236.dp)) {
                RevoFloatingPanel(
                    gripDescription = if (panel.collapsed) "Expand" else "Move or collapse",
                    state = panel,
                    resizeDescription = "Resize",
                    collapsedContent = {
                        Box(Modifier.revoPanelElement("ink").size(34.dp).background(ink, CircleShape))
                    },
                ) {
                    Row(Modifier.padding(12.dp)) {
                        Box(Modifier.revoPanelElement("ink").size(16.dp).background(ink, CircleShape))
                        Text("Palette")
                    }
                }
            }
        """
        Component.PanelElement -> panelSnippet()
        Component.FlightHost -> flightSnippet()
        Component.Spatial, Component.Effects -> curveSnippet(this)
        Component.ChevronIcon -> chevronSnippet()
        Component.Angle, Component.CheckIcon,
        Component.Trail, Component.Position, Component.SelectionTrack, Component.Swap, Component.Placement,
        Component.Resize, Component.Shake, Component.TraceBorder -> advancedMotionSnippet(this)
        Component.GlassSurface -> """
            RevoGlassHost(
                Modifier.fillMaxWidth().height(140.dp),
                background = {
                    Box(Modifier.fillMaxSize().background(RevoTheme.colors.accent))
                },
            ) {
                RevoGlassSurface(Modifier.align(Alignment.Center)) {
                    Text("Glass", Modifier.padding(20.dp))
                }
            }
        """
        Component.ListItem -> """
            var on by remember { mutableStateOf(true) }
            RevoListItem(
                "Blur", supportingText = "Navigation bar",
                trailingContent = { RevoSwitch(on, { on = it }) },
            )
        """
        Component.SettingGroup -> """
            var on by remember { mutableStateOf(true) }
            RevoSettingGroup("Lighting", Modifier.revoResize()) {
                item(key = "sun") { RevoSettingSwitch("Sun", on, { on = it }) }
                if (on) item(key = "size") { RevoSettingValue("Size", "50%") }
                item(key = "sky", highlighted = !on) {
                    RevoSettingValue("Sky", if (on) "Day" else "Night")
                }
            }
        """
        Component.ExpandableCard -> """
            var open by remember { mutableStateOf(false) }
            RevoExpandableCard("Details", open, { open = it }) {
                Text("More information")
            }
        """
        Component.EmptyState -> """
            RevoEmptyState("No results", description = "Try another filter")
        """
        Component.Badge -> """
            RevoBadge("3")
        """
        Component.LinearProgressIndicator, Component.CircularProgressIndicator -> """
            var step by remember { mutableIntStateOf(3) }
            var busy by remember { mutableStateOf(false) }
            Column {
                $api(if (busy) null else step / 5f)
                Row {
                    RevoTextButton({ step = (step + 1) % 6 }, enabled = !busy) {
                        Text("Next")
                    }
                    RevoChip("Indeterminate", { busy = !busy }, selected = busy)
                }
            }
        """
        Component.Skeleton -> """
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RevoSkeleton(Modifier.fillMaxWidth())
                RevoSkeleton(Modifier.fillMaxWidth(0.6f))
            }
        """
        Component.LoadingDots -> """
            RevoLoadingDots()
        """
        Component.Snackbar -> """
            val host = remember { RevoSnackbarHostState() }
            val scope = rememberCoroutineScope()
            Box(Modifier.fillMaxSize()) {
                RevoButton({ scope.launch { host.showSnackbar("Saved") } }) {
                    Text("Save")
                }
                RevoSnackbarHost(host, Modifier.align(Alignment.BottomCenter))
            }
        """
        Component.ConfirmDialog -> """
            var open by remember { mutableStateOf(false) }
            RevoButton({ open = true }) { Text("Apply") }
            if (open) {
                RevoConfirmDialog(
                    "Apply changes?", "Your settings will update.",
                    "Apply", "Cancel", { open = false }, { open = false },
                )
            }
        """
        Component.Panel -> """
            var open by remember { mutableStateOf(false) }
            RevoButton({ open = true }) { Text("Open") }
            RevoPanel(open, "Details", "Close", { open = false }) {
                Text("Panel content", Modifier.padding(16.dp))
            }
        """
        Component.AnimatedNumber -> """
            var count by remember { mutableIntStateOf(99) }
            RevoAnimatedNumber(count, Modifier.clickable { count++ })
        """
        Component.EdgeReveal -> """
            var show by remember { mutableStateOf(true) }
            Column {
                RevoButton({ show = !show }) { Text("Toggle") }
                RevoEdgeReveal(show) { Text("Details") }
            }
        """
        Component.WaveReveal -> """
            var show by remember { mutableStateOf(false) }
            RevoWaveReveal(
                show,
                Modifier.fillMaxWidth().height(140.dp).clickable { show = !show },
                background = { Text("Tap to reveal") },
            ) {
                Box(Modifier.fillMaxSize().background(RevoTheme.colors.panelHi)) {
                    Text("Tap to return")
                }
            }
        """
        Component.ScrollIndicator -> """
            val scroll = rememberScrollState()
            Box(Modifier.fillMaxWidth().height(168.dp)) {
                Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
                    repeat(30) { Text("Item " + (it + 1), Modifier.padding(8.dp)) }
                }
                RevoScrollIndicator(scroll, Modifier.align(Alignment.TopEnd), alwaysVisible = true)
            }
        """
        Component.GlassBorder -> """
            val shape = RevoTheme.current.smoothCardShape
            Box(
                Modifier.fillMaxWidth().height(84.dp)
                    .liquidJelly(4.dp, shape)
                    .background(RevoTheme.colors.accent, shape)
                    .glassBorder(shape, width = 0.75.dp, intensity = 1f),
                contentAlignment = Alignment.Center,
            ) {
                Text("Press and drag", color = RevoTheme.colors.onAccent)
            }
        """
        Component.MenuItem -> """
            var count by remember { mutableIntStateOf(0) }
            RevoMenuItem("Add " + count, { count++ }) { Text("+") }
        """
        Component.RadioRow -> """
            var index by remember { mutableIntStateOf(0) }
            Column(Modifier.selectableGroup()) {
                listOf("Day", "Dusk", "Night").forEachIndexed { i, name ->
                    RevoRadioRow(name, index == i, { index = i })
                }
            }
        """
        Component.NumberInput -> """
            var size by remember { mutableStateOf("26") }
            var open by remember { mutableStateOf(false) }
            Box {
                RevoTextButton({ open = true }) { Text(size + " px") }
                RevoNumberInputPopup(
                    expanded = open, onDismissRequest = { open = false },
                    initialText = size,
                    onConfirm = { size = it.toString().removeSuffix(".0"); open = false },
                    labels = RevoNumberInputLabels("Backspace", "Clear", "Cancel", "Confirm", "Left", "Right"),
                    range = 0.1..100.0, decimals = 1, unit = "px",
                )
            }
        """
        Component.SliderFineTunePopup -> """
            var open by remember { mutableStateOf(false) }
            var value by remember { mutableFloatStateOf(0.5f) }
            val label = (value * 100).roundToInt().toString() + "%"
            Box {
                RevoTextButton({ open = true }) { Text(label) }
                RevoSliderFineTunePopup(
                    open, { open = false }, "Size", label, value, { value = it },
                    onStep = { up ->
                        value = (value + if (up) 0.01f else -0.01f).coerceIn(0f, 1f)
                    },
                    decreaseLabel = "Less", increaseLabel = "More",
                )
            }
        """
        Component.Divider -> """
            var enabled by remember { mutableStateOf(true) }
            Column {
                RevoSectionTitle("Theme")
                RevoDivider()
                RevoSettingRow("Blur") { RevoSwitch(enabled, { enabled = it }) }
            }
        """
        Component.SettingItem -> """
            var on by remember { mutableStateOf(true) }
            RevoSettingCard {
                RevoSettingItem("Glass", summary = "Background effects")
                RevoDivider()
                RevoSettingCheckbox("Blur", on, { on = it })
            }
        """
        Component.SettingDropdown -> """
            var index by remember { mutableIntStateOf(0) }
            RevoSettingDropdown("Palette", listOf("Day", "Dusk", "Night"), index, { index = it })
        """
        Component.SettingSlider -> """
            var value by remember { mutableFloatStateOf(0.5f) }
            val label = (value * 100).roundToInt().toString() + "%"
            RevoSettingSlider("Size", value, label, { value = it })
        """
        Component.SettingSegment -> """
            var index by remember { mutableIntStateOf(1) }
            RevoSettingSegment("Palette", listOf("Day", "Dusk", "Night"), index, { index = it })
        """
        Component.SettingInfoCard -> """
            RevoSettingInfoCard("Glass", "Background blur and surface tint")
        """
        Component.SettingsLayout -> """
            var detail by remember { mutableStateOf(false) }
            var blur by remember { mutableStateOf(true) }
            BoxWithConstraints(Modifier.fillMaxWidth().height(160.dp)) {
                val wide = maxWidth >= 480.dp
                RevoSettingsLayout(
                    wide, detail,
                    directory = {
                        Column {
                            RevoSettingHeader("Theme")
                            RevoSettingNavigation("Glass", { detail = true })
                        }
                    },
                    detail = {
                        Column {
                            RevoSettingSwitch("Blur", blur, { blur = it })
                            if (!wide) RevoTextButton({ detail = false }) { Text("Back") }
                        }
                    },
                )
            }
        """
        Component.SettingsScrollContainer -> """
            RevoSettingsScrollContainer(Modifier.fillMaxWidth().height(180.dp)) {
                repeat(24) { Text("Row " + (it + 1), Modifier.padding(10.dp)) }
            }
        """
        Component.DialogSurface -> """
            var open by remember { mutableStateOf(false) }
            RevoButton({ open = true }) { Text("Show dialog") }
            if (open) {
                RevoDialogSurface({ open = false }) {
                    RevoSettingHeader("Preview")
                    RevoTextButton({ open = false }) { Text("Close") }
                }
            }
        """
        Component.Hover -> """
            val source = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
            var count by remember { mutableIntStateOf(0) }
            val shape = RevoTheme.current.smoothCardShape
            Box(
                Modifier.fillMaxWidth().height(76.dp)
                    .clickable(source, indication = null) { count++ }
                    .pressScale(source).background(RevoTheme.colors.panelHi, shape)
                    .revoHover(shape = shape),
                contentAlignment = Alignment.Center,
            ) { Text("Hover or tap · " + count) }
        """
        Component.Glow -> """
            var strength by remember { mutableFloatStateOf(0.45f) }
            Column {
                Box(Modifier.fillMaxWidth().height(80.dp).revoGlow(intensity = strength))
                RevoSlider(strength, { strength = it })
            }
        """
        Component.Jelly -> """
            val shape = RevoTheme.current.smoothCardShape
            Box(
                Modifier.fillMaxWidth().height(80.dp)
                    .liquidJelly(6.dp, shape)
                    .background(RevoTheme.colors.panelHi, shape),
                contentAlignment = Alignment.Center,
            ) { Text("Press and drag") }
        """
        Component.Highlight -> highlightSnippet()
        Component.Sheen -> """
            var pulse by remember { mutableIntStateOf(0) }
            Text(
                "Tap to try",
                Modifier.background(RevoTheme.colors.accent)
                    .liquidSheen(pulse).clickable { pulse++ }.padding(18.dp),
                color = RevoTheme.colors.onAccent,
            )
        """
        Component.Expand -> """
            var expanded by remember { mutableStateOf(false) }
            Column {
                RevoTextButton({ expanded = !expanded }) { Text("Toggle") }
                RevoExpand(expanded) { Text("Details") }
            }
        """
        Component.PanelTransition -> """
            var compact by remember { mutableStateOf(false) }
            Box(Modifier.height(100.dp), contentAlignment = Alignment.TopCenter) {
                RevoPanelTransition(
                    collapsed = compact,
                    modifier = Modifier.clickable { compact = !compact },
                    collapsedContent = { Text("Aa", Modifier.padding(12.dp)) },
                ) {
                    Text("Typography", Modifier.padding(24.dp))
                }
            }
        """
        Component.EdgeEntrance -> """
            var replay by remember { mutableIntStateOf(0) }
            Column {
                Text("Preview", Modifier.revoEdgeEntrance(active = { true }, replayKey = replay))
                RevoTextButton({ replay++ }) { Text("Replay") }
            }
        """
        Component.Bounce -> bounceSnippet()
    }.trimIndent()
