// SPDX-License-Identifier: GPL-3.0-or-later
package top.lanrhyme.revo.showcase

/** Short, copyable bodies for a composable inside RevoTheme. */
internal val Component.sample: String
    get() = when (this) {
        Component.Button -> """
            var count by remember { mutableIntStateOf(0) }
            RevoButton({ count++ }) {
                Text("Clicks " + count)
            }
        """
        Component.TextButton -> """
            var count by remember { mutableIntStateOf(0) }
            RevoTextButton({ count++ }, primary = true) {
                Text("Add " + count)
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
        Component.Switch -> """
            var on by remember { mutableStateOf(true) }
            RevoSwitch(on, { on = it })
        """
        Component.Checkbox -> """
            var checked by remember { mutableStateOf(false) }
            RevoCheckbox(checked, { checked = it })
        """
        Component.Slider -> """
            var level by remember { mutableFloatStateOf(0.62f) }
            RevoSlider(level, { level = it })
        """
        Component.SegmentedBar -> """
            var index by remember { mutableIntStateOf(0) }
            RevoSegmentedBar(
                listOf("Day", "Dusk", "Night"),
                index, { index = it },
            )
        """
        Component.Chip -> """
            var active by remember { mutableStateOf(true) }
            RevoChip("Glass", { active = !active }, selected = active)
        """
        Component.RangeSlider -> """
            var range by remember { mutableStateOf(20f..76f) }
            RevoRangeSlider(
                range, { range = it },
                valueRange = 0f..100f,
            )
        """
        Component.Stepper -> """
            var value by remember { mutableIntStateOf(12) }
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
            var index by remember { mutableIntStateOf(0) }
            Row(Modifier.selectableGroup()) {
                repeat(3) { i ->
                    RevoRadioButton(index == i, { index = i })
                }
            }
        """
        Component.TriStateCheckbox -> """
            var state by remember {
                mutableStateOf(ToggleableState.Indeterminate)
            }
            RevoTriStateCheckbox(state, {
                state = if (state == ToggleableState.On) {
                    ToggleableState.Off
                } else ToggleableState.On
            })
        """
        Component.ColorDot -> """
            var chosen by remember { mutableStateOf(false) }
            RevoColorDot(
                RevoTheme.colors.accent, "Accent",
                { chosen = !chosen }, selected = chosen,
            )
        """
        Component.QuickSlider -> """
            var opacity by remember { mutableFloatStateOf(0.5f) }
            RevoQuickSlider(
                opacity, { opacity = it }, "Opacity",
                (opacity * 100).roundToInt().toString() + "%",
                Modifier.fillMaxWidth(),
            )
        """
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
                RevoDropdownMenu(open, { open = false }) {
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
            var tab by remember { mutableIntStateOf(0) }
            RevoTabRow(listOf("All", "Saved"), tab, { tab = it })
        """
        Component.NavigationBar -> """
            var page by remember { mutableIntStateOf(0) }
            RevoNavigationBar {
                RevoNavigationBarItem(page == 0, { page = 0 }, "Home") {
                    Text("H")
                }
                RevoNavigationBarItem(page == 1, { page = 1 }, "Saved") {
                    Text("S")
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
            RevoSettingGroup("Lighting") {
                item { RevoSettingSwitch("Sun", on, { on = it }) }
                if (on) item { RevoSettingValue("Size", "50%") }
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
        Component.LinearProgressIndicator -> """
            RevoLinearProgressIndicator(0.6f, Modifier.fillMaxWidth())
        """
        Component.CircularProgressIndicator -> """
            RevoCircularProgressIndicator(0.6f)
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
        Component.Bounce -> """
            var count by remember { mutableIntStateOf(0) }
            Text(
                count.toString(),
                Modifier.clickable { count++ }.revoBounce(count, strength = 0.2f),
            )
        """
    }.trimIndent()
