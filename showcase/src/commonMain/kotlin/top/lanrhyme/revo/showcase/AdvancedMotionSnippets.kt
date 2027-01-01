// SPDX-License-Identifier: GPL-3.0-or-later
package top.lanrhyme.revo.showcase

internal val advancedMotions = listOf(
    Component.FlightItem, Component.PageWeight,
    Component.Trail, Component.Swap, Component.Placement, Component.TraceBorder, Component.Shake, Component.Resize,
    Component.Position, Component.SelectionTrack, Component.Angle, Component.CheckIcon,
)

// The gallery shows a pronounced example. Links from a control use the timing of its
// primary movement instead, e.g. opening the switch spring shows 276 ms and 0.32.
internal fun Component.motionSampleFor(control: Component): String = when (this) {
    in advancedMotions -> advancedMotionSnippet(this, control = control)
    Component.Bounce -> bounceSnippet(control)
    Component.Highlight -> highlightSnippet(control)
    Component.Spatial -> when (control) {
        Component.Switch -> curveSnippet(this, 276, 32)
        Component.Slider, Component.QuickSlider, Component.CompareSlider,
        Component.SettingSlider, Component.RangeSlider -> curveSnippet(this, 220)
        Component.SegmentedBar, Component.IconSegmentedBar, Component.SettingSegment -> curveSnippet(this, 280)
        Component.NavigationBar, Component.Carousel, Component.PageWeight -> curveSnippet(this, 300)
        Component.FlightItem -> curveSnippet(this, DemoFlightMillis)
        Component.Reorderable -> curveSnippet(this, 255)
        Component.Breadcrumbs -> curveSnippet(this, 265)
        Component.SelectionTrack -> curveSnippet(this, DemoSelectionMillis)
        Component.Position -> curveSnippet(this, DemoPositionMillis)
        Component.Angle -> curveSnippet(this, DemoAngleMillis)
        Component.CheckIcon -> curveSnippet(this, 270)
        Component.ChevronIcon -> curveSnippet(this, 220)
        Component.CurveEditor, Component.GradientEditor -> curveSnippet(this, 260)
        Component.SwipeAction -> curveSnippet(this, 240)
        Component.IconButton -> curveSnippet(this, 260, 25)
        Component.ScrollIndicator -> curveSnippet(this, 225, 10)
        Component.RatingBar -> curveSnippet(this, 295)
        Component.HsvPicker -> curveSnippet(this, 225, 24)
        Component.LinearProgressIndicator, Component.CircularProgressIndicator -> curveSnippet(this, 235)
        Component.StepIndicator -> curveSnippet(this, 315)
        Component.Swap -> curveSnippet(this, 235)
        Component.Placement -> curveSnippet(this, DemoPlacementMillis)
        Component.Resize -> curveSnippet(this, DemoResizeMillis)
        Component.TraceBorder -> curveSnippet(this, 340)
        Component.Bounce -> curveSnippet(this, 255, 60)
        Component.Shake -> curveSnippet(this, 175, 65)
        Component.Trail -> curveSnippet(this, DemoTrailHeadMillis)
        else -> sample
    }
    Component.Effects -> when (control) {
        Component.Switch -> curveSnippet(this, 160)
        Component.RatingBar -> curveSnippet(this, 100)
        Component.Sheen -> curveSnippet(this, 420)
        Component.Highlight -> curveSnippet(this, 110)
        Component.Swap -> curveSnippet(this, 135)
        else -> sample
    }
    else -> sample
}

internal const val DemoBounceStrength = 0.22f

internal fun bounceSnippet(control: Component? = null): String {
    val strength = when (control) {
        Component.Checkbox, Component.TriStateCheckbox, Component.RadioButton -> 0.14f
        Component.SettingColorSwatch -> 0.16f
        Component.IconToggleButton -> 0.10f
        Component.Badge -> 0.06f
        Component.Stepper -> 0.11f
        Component.TabRow -> 0.045f
        else -> DemoBounceStrength
    }
    return """
        var count by remember { mutableIntStateOf(0) }
        Text(
            count.toString(),
            Modifier.clickable { count++ }.revoBounce(count, strength = ${strength}f),
        )
    """.trimIndent()
}

internal fun highlightSnippet(control: Component? = null): String {
    val (press, light) = when (control) {
        Component.Button, Component.SplitButton -> "pressGrow(source, 0.03f)" to "Color.White, radius = 40.dp"
        Component.TextButton -> "pressScale(source, 0.94f)" to "radius = 30.dp"
        Component.Fab -> "pressGrow(source, 0.06f)" to "Color.White, radius = 56.dp * 0.7f"
        Component.ColorDot -> "pressScale(source, 0.88f)" to "Color.White, radius = 40.dp * 0.7f"
        Component.MenuItem -> "pressScale(source, 0.93f)" to "radius = 30.dp"
        Component.Breadcrumbs -> "pressScale(source, 0.94f)" to "colors.accent, radius = 24.dp"
        Component.Chip, Component.FilterChip, Component.ChoiceGroup -> "pressScale(source, 0.93f)" to "radius = 26.dp"
        Component.IconButton -> "pressScale(source, 0.90f)" to "radius = 18.dp, drawBehindContent = true"
        else -> "pressGrow(source).liquidLean(source)" to "colors.onAccent, maxAlpha = 0.38f"
    }
    val primary = control == null || control == Component.Button || control == Component.SplitButton ||
        control == Component.ColorDot || control == Component.Fab
    return """
        val colors = RevoTheme.colors
        val source = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
        var count by remember { mutableIntStateOf(0) }
        Box(
            Modifier.fillMaxWidth().height(74.dp)
                .clickable(source, indication = null) { count++ }
                .$press.clip(RevoTheme.current.smoothCardShape)
                .background(colors.${if (primary) "accent" else "panelHi"})
                .liquidHighlight(source, $light),
            contentAlignment = Alignment.Center,
        ) { Text(count.toString(), color = colors.${if (primary) "onAccent" else "text"}) }
    """.trimIndent()
}

internal fun advancedMotionSnippet(
    entry: Component,
    value: Int = 0,
    order: List<Int> = swatches.indices.toList(),
    control: Component? = null,
): String = when (entry) {
    Component.FlightItem -> flightItemSnippet(value)
    Component.PageWeight -> pageWeightSnippet(value)
    Component.Angle -> """
        val directions = listOf(350, 10, 155)
        var index by remember { mutableIntStateOf($value) }
        val angle by rememberRevoAngle(
            targetDegrees = directions[index].toFloat(),
            tracking = false,
            durationMillis = ${if (control == Component.HsvPicker) 250 else DemoAngleMillis},
        )
        val colors = RevoTheme.colors
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(84.dp).background(colors.panelHi, CircleShape)) {
                Spacer(Modifier.matchParentSize()
                    .graphicsLayer { rotationZ = angle }
                    .drawBehind {
                        val tip = Offset(center.x, 16.dp.toPx())
                        drawLine(colors.accent, center, tip, 3.dp.toPx(), StrokeCap.Round)
                        drawCircle(colors.accent, 5.dp.toPx())
                    })
            }
            Spacer(Modifier.width(16.dp))
            RevoChoiceGroup(
                directions.map { it.toString() + "°" },
                index, { index = it }, Modifier.weight(1f, fill = false),
            )
        }
    """.trimIndent()
    Component.CheckIcon -> """
        var checked by remember { mutableStateOf(${value == 0}) }
        Row(
            Modifier.fillMaxWidth().toggleable(checked, role = Role.Checkbox) { checked = it }
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RevoCheckIcon(checked, tint = RevoTheme.colors.accent, size = 36.dp)
            Spacer(Modifier.width(14.dp))
            Text("Lock transparency")
        }
    """.trimIndent()
    Component.Position -> """
        var stop by remember { mutableIntStateOf($value) }
        var drag by remember { mutableStateOf<Float?>(null) }
        val position by rememberRevoPosition(
            targetValue = drag ?: stop.toFloat(),
            tracking = drag != null,
            durationMillis = ${when (control) {
                Component.SwipeAction -> 240
                Component.RatingBar -> 295
                Component.Slider, Component.SettingSlider, Component.RangeSlider,
                Component.QuickSlider, Component.CompareSlider, Component.HsvPicker -> 220
                Component.CurveEditor, Component.GradientEditor -> 260
                else -> DemoPositionMillis
            }},
        )
        val ink = RevoTheme.colors.accent
        val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
        Row(
            Modifier.fillMaxWidth().height(88.dp)
                .pointerInput(rtl) {
                    try {
                        detectHorizontalDragGestures(
                            onDragStart = { drag = position },
                            onDragCancel = { drag = null },
                            onDragEnd = {
                                drag?.let { stop = it.roundToInt() }
                                drag = null
                            },
                        ) { _, dx ->
                            val delta = (if (rtl) -dx else dx) * 3f / size.width.coerceAtLeast(1)
                            drag = ((drag ?: position) + delta).coerceIn(0f, 2f)
                        }
                    } finally {
                        drag = null
                    }
                }.drawBehind {
                    val step = size.width / 3f
                    fun point(i: Float) = Offset((0.5f + if (rtl) 2f - i else i) * step, center.y)
                    drawLine(ink.copy(alpha = 0.3f), point(0f), point(2f), 2.dp.toPx())
                    repeat(3) { drawCircle(ink, 3.dp.toPx(), point(it.toFloat())) }
                    drawCircle(ink, minOf(19.dp.toPx(), step * 0.36f), point(position))
                },
        ) {
            repeat(3) { index ->
                Spacer(Modifier.weight(1f).fillMaxHeight().clickable { stop = index })
            }
        }
    """
    Component.SelectionTrack -> """
        val sizes = listOf("1:1", "3:2", "16:9", "9:16", "2:3", "4:5")
        var selected by remember { mutableIntStateOf($value) }
        RevoSelectionTrack(
            selectedKey = selected,
            durationMillis = $DemoSelectionMillis,${if (control == Component.ChoiceGroup) {
                "\n            color = androidx.compose.ui.graphics.lerp(" +
                    "\n                RevoTheme.colors.panelHi, RevoTheme.colors.accent, 0.22f," +
                    "\n            )," +
                    "\n            itemColor = RevoTheme.colors.panelHi,"
            } else ""}
        ) {
            FlowRow(
                maxItemsInEachRow = 3,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                sizes.forEachIndexed { index, label ->
                    Text(
                        label,
                        Modifier.selectionTarget(index)
                            .clickable { selected = index }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                    )
                }
            }
        }
    """
    Component.Trail -> """
        var stop by remember { mutableIntStateOf($value) }
        val trail = rememberRevoTrail(
            stop.toFloat(), ${when (control) {
                Component.Pagination -> "headMillis = 195, tailMillis = 305"
                Component.TabRow -> "headMillis = 210, tailMillis = 355"
                else -> "headMillis = $DemoTrailHeadMillis, tailMillis = $DemoTrailTailMillis"
            }},
        )
        val accent = RevoTheme.colors.accent
        val ink = RevoTheme.colors.onAccent
        Row(
            Modifier.fillMaxWidth().height(52.dp).drawBehind {
                val step = size.width / 5
                fun x(slot: Float): Float {
                    val px = (slot + 0.5f) * step
                    return if (layoutDirection == LayoutDirection.Rtl) size.width - px else px
                }
                val idle = accent.copy(alpha = 0.25f)
                repeat(5) { drawCircle(idle, 4.dp.toPx(), Offset(x(it.toFloat()), center.y)) }
                drawLine(
                    accent, Offset(x(trail.head), center.y), Offset(x(trail.tail), center.y),
                    strokeWidth = 24.dp.toPx(), cap = StrokeCap.Round,
                )
                drawCircle(accent, 12.dp.toPx(), Offset(x(trail.head), center.y))
                drawCircle(ink, 4.dp.toPx(), Offset(x(trail.center), center.y))
            },
        ) {
            repeat(5) { index ->
                Box(Modifier.weight(1f).fillMaxHeight().clickable { stop = index })
            }
        }
    """
    Component.Swap -> """
        val labels = listOf("Day", "Dusk", "Night")
        var sky by remember { mutableIntStateOf($value) }
        RevoSwap(
            targetState = sky,
            modifier = Modifier.clickable { sky = (sky + 1) % labels.size },
            edge = RevoEdge.${when (control) {
                null, Component.Pagination, Component.Breadcrumbs -> "End"
                else -> "Bottom"
            }},
            distance = ${when (control) {
                null -> 16
                Component.Select, Component.SearchableSelect, Component.Panel -> 6
                Component.Badge, Component.StepIndicator, Component.Avatar, Component.AvatarGroup, Component.Keycap -> 5
                else -> 8
            }}.dp,
            contentAlignment = Alignment.Center,
        ) { index ->
            Text(labels[index], Modifier.padding(16.dp))
        }
    """
    Component.Placement -> """
        var order by remember {
            mutableStateOf(listOf(${order.joinToString { (it + 1).toString() }}))
        }
        val period = ${when (control) {
            Component.ColorGrid -> 225
            Component.SettingGroup -> 300
            else -> DemoPlacementMillis
        }}
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            order.forEach { id ->
                key(id) {
                    val colors = RevoTheme.colors
                    val fill = if (order.first() == id) colors.accent else colors.panelHi
                    Box(
                        Modifier.weight(1f).zIndex(if (order.first() == id) 1f else 0f)
                            .revoPlacement(durationMillis = period)
                            .height(56.dp)
                            .background(fill, RevoSmoothCornerShape(10.dp))
                            .clickable {
                                order = listOf(id) + (order - id)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        val ink = if (order.first() == id) colors.onAccent else colors.text
                        Text(id.toString(), color = ink)
                    }
                }
            }
        }
    """
    Component.Resize -> """
        var open by remember { mutableStateOf(${value == 1}) }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            RevoGlassSurface(
                modifier = Modifier.clickable { open = !open },
                shape = CircleShape,
            ) {
                Box(
                    Modifier.revoResize(alignment = Alignment.Center, durationMillis = $DemoResizeMillis)
                        .width(if (open) 204.dp else 48.dp).height(48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(Modifier.requiredWidth(204.dp)) {
                        repeat(5) { index ->
                            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                Text((index + 1).toString())
                            }
                        }
                    }
                }
            }
        }
    """
    Component.TraceBorder -> """
        var tool by remember { mutableIntStateOf($value) }
        val shape = RevoSmoothCornerShape(RevoTheme.corners.md)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Edit", "Preview", "Export").forEachIndexed { index, label ->
                val selected = index == tool
                val colors = RevoTheme.colors
                val fill = if (selected) colors.accent.copy(alpha = 0.12f) else colors.panelHi
                Box(
                    Modifier.weight(1f).height(72.dp)
                        .clip(shape).background(fill)
                        .revoTraceBorder(visible = selected, shape = shape, width = ${if (control == null) 2 else 1}.dp)
                        .clickable { tool = index },
                    contentAlignment = Alignment.Center,
                ) { Text(label) }
            }
        }
    """
    Component.Shake -> """
        var attempts by remember { mutableIntStateOf($value) }
        Column {
            Row(
                Modifier.revoShake(
                    trigger = attempts.takeIf { it > 0 },
                    distance = ${when (control) {
                        Component.Keycap -> 4
                        Component.NumberInput -> 3
                        else -> 7
                    }}.dp,
                ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RevoKeycap(listOf("Ctrl", "S"))
                if (attempts > 0) {
                    Text("Shortcut in use", color = RevoTheme.colors.error)
                }
            }
            RevoTextButton({ attempts++ }) { Text("Assign") }
            RevoTextButton({ attempts = 0 }) { Text("Reset") }
        }
    """
    else -> error("No component motion example for $entry")
}.trimIndent()
