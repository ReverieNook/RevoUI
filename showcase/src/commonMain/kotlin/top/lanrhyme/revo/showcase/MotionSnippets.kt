// SPDX-License-Identifier: GPL-3.0-or-later
package top.lanrhyme.revo.showcase

import androidx.compose.ui.geometry.Offset
import top.reverienook.revo.ui.RevoEdge

internal fun panelSnippet(linked: Boolean = true, liquid: Boolean = true) = """
    val panel = rememberRevoFloatingPanelState(264.dp, 140.dp)
    var selected by remember { mutableIntStateOf(0) }
    val colors = listOf(RevoTheme.colors.accent, RevoTheme.colors.text)
    val linked = $linked
    @Composable
    fun Ink(compact: Boolean) {
        val travel = if (linked) Modifier.revoPanelElement("ink") else Modifier
        Box(
            travel.size(if (compact) 34.dp else 18.dp)
                .revoBounce(selected, enabled = $liquid)
                .background(colors[selected], CircleShape),
        )
    }
    Box(Modifier.fillMaxWidth().height(240.dp)) {
        RevoFloatingPanel(
            gripDescription = if (panel.collapsed) "Expand" else "Move or collapse",
            state = panel,
            opacity = 0.76f,
            collapsedContent = { Ink(true) },
        ) {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Ink(false)
                RevoTextButton({ selected = 1 - selected }) { Text("Change ink") }
            }
        }
    }
""".trimIndent()

internal fun flightSnippet(linked: Boolean = true, liquid: Boolean = true) = """
    var notes by remember { mutableStateOf(emptyList<Int>()) }
    val motion = RevoTheme.motion
    val linked = $linked
    RevoFlightHost {
        fun nextId() = (notes.firstOrNull() ?: 0) + 1
        fun send() {
            val id = nextId()
            if (linked) launchFlight(id)
            notes = listOf(id) + notes.take(3)
        }
        Column {
            Box(
                Modifier.fillMaxWidth().height(132.dp).clipToBounds(),
                contentAlignment = Alignment.BottomEnd,
            ) {
                notes.forEachIndexed { index, id ->
                    key(id) {
                        val rise by animateDpAsState(46.dp * index, motion.spatial(305))
                        Text(
                            "Note " + id,
                            Modifier.offset { IntOffset(0, -rise.roundToPx()) }
                                .flightTarget(id)
                                .background(RevoTheme.colors.panelHi, CircleShape)
                                .padding(10.dp),
                        )
                    }
                }
            }
            RevoGlassCard(maxOffset = ${if (liquid) 4 else 0}.dp, shape = CircleShape) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Note " + nextId(),
                        Modifier.flightSource().alpha(if (sourceClear) 1f else 0f).padding(10.dp),
                    )
                    Spacer(Modifier.weight(1f))
                    RevoTextButton(::send, Modifier.revoBounce(nextId(), enabled = $liquid)) {
                        Text("Send")
                    }
                }
            }
        }
    }
""".trimIndent()

internal val Component.defaultPeriod get() = if (this == Component.Spatial) 300 else 140

internal fun curveSnippet(entry: Component, duration: Int = entry.defaultPeriod, bounce: Int = 0): String {
    val spatial = entry == Component.Spatial
    val spec = if (spatial) {
        """
            val spec = motion.spatial<Float>(
                durationMillis = $duration,
                bounce = ${bounce / 100f}f,
                visibilityThreshold = 0.001f,
            )
        """.trimIndent()
    } else {
        """
            val spec = motion.effects<Float>(
                durationMillis = $duration,
            )
        """.trimIndent()
    }
    val effect = if (spatial) "translationX = 120.dp.toPx() * value" else "alpha = value.coerceIn(0f, 1f)"
    return "val motion = RevoTheme.motion\n" + spec + "\n" + """
        var end by remember {
            mutableStateOf(false)
        }
        val value by animateFloatAsState(
            if (end) 1f else 0f, spec,
            visibilityThreshold = 0.001f,
        )
        Column {
            Box(
                Modifier.size(24.dp)
                    .graphicsLayer {
                        $effect
                    }
                    .background(
                        RevoTheme.colors.accent,
                        CircleShape,
                    ),
            )
            RevoTextButton({ end = !end }) {
                Text("Toggle")
            }
        }
    """.trimIndent()
}

internal fun entranceSnippet(edge: RevoEdge) = """
    var replay by remember { mutableIntStateOf(0) }
    Column {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(4) { i ->
                Text(
                    (i + 1).toString(),
                    Modifier.revoEdgeEntrance(
                        active = { true },
                        replayKey = replay,
                        edge = RevoEdge.$edge,
                        delayMillis = i * 95,
                    ),
                )
            }
        }
        RevoTextButton({ replay++ }) { Text("Replay") }
    }
""".trimIndent()

internal fun numberSnippet(count: Int) = """
    var count by remember { mutableIntStateOf($count) }
    Column {
        RevoAnimatedNumber(
            count,
            color = RevoTheme.colors.accent,
        )
        RevoSlider(
            value = count.toFloat(),
            onValueChange = { count = it.roundToInt() },
            valueRange = 0f..200f,
        )
    }
""".trimIndent()

internal fun loadingSnippet(loading: Boolean) = """
    var loading by remember { mutableStateOf($loading) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (loading) RevoLoadingDots() else Text("Done")
        RevoSwitch(loading, { loading = it })
    }
""".trimIndent()

internal fun waveSnippet(origin: Offset) = """
    var show by remember { mutableStateOf(false) }
    RevoWaveReveal(
        visible = show,
        modifier = Modifier.fillMaxWidth().height(140.dp).clickable { show = !show },
        origin = Offset(${origin.x}f, ${origin.y}f),
        cornerRadius = RevoTheme.corners.card,
        background = { Text("Tap to reveal") },
    ) {
        Box(Modifier.fillMaxSize().background(RevoTheme.colors.panelHi)) {
            Text("Tap to return")
        }
    }
""".trimIndent()
