// SPDX-License-Identifier: GPL-3.0-or-later
package top.lanrhyme.revo.showcase

private val timesOfDay = listOf("Day", "Dusk", "Night")

internal fun carouselSnippet(selected: Int = 0, labels: List<String> = timesOfDay) = """
    val labels = listOf(${labels.joinToString { it.quoted() }})
    val pager = rememberPagerState(initialPage = $selected) { labels.size }
    val motion = RevoTheme.motion
    val animate = motion != RevoMotion.Off
    val scope = rememberCoroutineScope()
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        RevoTabRow(labels, pager)
        RevoCarousel(pager, Modifier.height(110.dp)) { page ->
            Box(Modifier.fillMaxSize().clickable {
                val next = (page + 1) % labels.size
                scope.launch { pager.revoScrollToPage(next, motion) }
            }, Alignment.Center) {
                Text(labels[page], Modifier.graphicsLayer {
                    val weight = pager.revoPageWeight(page)
                    scaleX = if (animate) 1f + 0.08f * (1f - weight) else 1f
                    scaleY = scaleX
                })
            }
        }
        RevoPageIndicator(pager)
    }
""".trimIndent()

internal fun reorderSnippet(
    order: List<Int> = listOf(0, 1, 2),
    enabled: List<Boolean> = listOf(true, true, false),
    names: List<String> = timesOfDay,
) = """
    val names = listOf(${names.joinToString { it.quoted() }})
    val order = remember { mutableStateListOf(${order.joinToString()}) }
    val enabled = remember { mutableStateListOf(${enabled.joinToString()}) }
    RevoReorderable(
        order, key = { it }, columns = 1,
        onMove = { from, to -> order.add(to, order.removeAt(from)) },
    ) { id, held ->
        val lift by rememberRevoPosition(
            if (held) 1f else 0f, tracking = false, durationMillis = 205,
        )
        Row(
            Modifier.fillMaxWidth().height(48.dp)
                .background(RevoTheme.colors.accent.copy(alpha = 0.09f * lift)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(names[id], Modifier.weight(1f))
            RevoSwitch(enabled[id], { enabled[id] = it })
        }
    }
""".trimIndent()

internal fun flightItemSnippet(first: Int) = """
    var first by remember { mutableIntStateOf($first) }
    val colors = RevoTheme.colors
    val shape = RevoTheme.current.smoothCardShape
    RevoGlassHost(
        Modifier.fillMaxWidth().height(128.dp).clip(shape),
        background = { Box(Modifier.fillMaxSize().background(colors.panelHi)) },
    ) {
        RevoFlightHost(
            Modifier.align(Alignment.Center).widthIn(max = 480.dp),
        ) {
            Row(Modifier.fillMaxWidth()) {
                repeat(2) { slot ->
                    val id = if (slot == 0) first else 1 - first
                    val face = Modifier
                        .padding(9.dp)
                        .flightItem(
                            key = id, slot = slot,
                            durationMillis = $DemoFlightMillis,
                            arcHeight = 28.dp,
                        )
                    val tint = if (id == 0) colors.accent else colors.warning
                    Box(Modifier.weight(1f).fillMaxHeight(), Alignment.Center) {
                        RevoGlassSurface(
                            Modifier.clip(CircleShape)
                                .clickable { first = 1 - first },
                            shape = CircleShape,
                        ) {
                            key(id) {
                                RevoAvatar(
                                    if (id == 0) "A" else "B",
                                    modifier = face, tint = tint,
                                    size = if (slot == 0) 56.dp else 40.dp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
""".trimIndent()

internal fun pageWeightSnippet(selected: Int) = """
    val palette = RevoTheme.colors
    val colors = listOf(palette.accent, palette.warning, palette.icon)
    val labels = listOf("Accent", "Warning", "Icon")
    val pager = rememberPagerState(initialPage = $selected) { colors.size }
    val motion = RevoTheme.motion
    val animate = motion != RevoMotion.Off
    val scope = rememberCoroutineScope()
    fun select(index: Int) {
        scope.launch { pager.revoScrollToPage(index, motion) }
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        RevoCarousel(pager, Modifier.height(76.dp)) { page ->
            Box(Modifier.fillMaxSize().background(colors[page]))
        }
        RevoSettingGroup(modifier = Modifier.selectableGroup()) {
            colors.forEachIndexed { index, tint ->
                page(index, pager) {
                    val selected = pager.currentPage == index
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            .selectable(selected, role = Role.RadioButton) {
                                select(index)
                            }.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(Modifier.size(38.dp).graphicsLayer {
                            val weight = when {
                                animate -> pager.revoPageWeight(index)
                                selected -> 1f
                                else -> 0f
                            }
                            scaleX = 0.70f + weight * 0.30f
                            scaleY = scaleX
                            alpha = 0.54f + weight * 0.46f
                        }.background(tint, CircleShape))
                        Text(labels[index], Modifier.weight(1f))
                        RevoRadioButton(selected, onClick = null)
                    }
                }
            }
        }
    }
""".trimIndent()

internal fun avatarGroupSnippet(order: List<Int> = (0..8).toList(), limit: Int = 1) = """
    val order = remember { mutableStateListOf(${order.joinToString()}) }
    val limits = listOf(2, 4, 6)
    var limit by remember { mutableIntStateOf($limit) }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        RevoFlightHost {
            @Composable
            fun Member(slot: Int) {
                val id = order[slot]
                val face = Modifier.flightItem(
                    key = id, slot = slot,
                    durationMillis = $DemoFlightMillis,
                    arcHeight = 28.dp,
                )
                val size = if (slot == 0) 52.dp else 36.dp
                Box(Modifier.size(size).clickable {
                    val other = if (slot == 0) 1 else slot
                    val old = order[0]
                    order[0] = order[other]
                    order[other] = old
                }) {
                    key(id) {
                        RevoAvatar(
                            ('A' + id).toString(), modifier = face, size = size,
                        )
                    }
                }
            }
            Row(
                Modifier.height(100.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                Member(0)
                RevoAvatarGroup(
                    count = order.size - 1,
                    maxVisible = limits[limit], size = 36.dp,
                ) {
                    Member(it + 1)
                }
            }
        }
        RevoChoiceGroup(limits.map { it.toString() }, limit, { limit = it })
    }
""".trimIndent()

internal fun breadcrumbSnippet(
    depth: Int = 3,
    path: List<String> = listOf("Gallery", "Landscapes", "Lakes", "Seasons", "Dusk"),
    more: String = "Parent folders",
    up: String = "Go up",
    down: String = "Go deeper",
) = """
    val path = listOf(${path.joinToString { it.quoted() }})
    var depth by remember { mutableIntStateOf($depth) }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        RevoBreadcrumbs(
            path.take(depth), { depth = it + 1 },
            ${more.quoted()}, Modifier.fillMaxWidth(),
        )
        Row {
            RevoTextButton({ depth-- }, enabled = depth > 1) {
                Text(${up.quoted()})
            }
            RevoTextButton({ depth++ }, enabled = depth < path.size) {
                Text(${down.quoted()})
            }
        }
    }
""".trimIndent()

internal fun keycapSnippet(
    mode: Int = 0,
    placeholder: String = "Recording",
    labels: List<String> = listOf("Assigned", "Recording", "Conflict"),
) = """
    var mode by remember { mutableIntStateOf($mode) }
    val keys = when (mode) {
        1 -> emptyList()
        2 -> listOf("Ctrl", "Z")
        else -> listOf("Ctrl", "Shift", "S")
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        RevoKeycap(
            keys, recording = mode == 1, placeholder = ${placeholder.quoted()},
            conflict = mode == 2,
        )
        RevoChoiceGroup(
            listOf(${labels.joinToString { it.quoted() }}), mode, { mode = it },
        )
    }
""".trimIndent()
