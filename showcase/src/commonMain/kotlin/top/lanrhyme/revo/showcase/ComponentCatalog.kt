// SPDX-License-Identifier: GPL-3.0-or-later
package top.lanrhyme.revo.showcase

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import top.lanrhyme.revo.showcase.resources.*
import top.reverienook.revo.ui.*

@Composable
internal fun ComponentCatalog(wide: Boolean, feedback: RevoSnackbarHostState, modifier: Modifier = Modifier) {
    var query by rememberSaveable { mutableStateOf("") }
    var group by rememberSaveable { mutableStateOf(ComponentGroup.All) }
    val grid = rememberLazyGridState()
    val focus = LocalFocusManager.current
    val term = query.trim().removeSuffix("()").removeSuffix("(")
    val entries = remember(group) {
        val items = Component.entries
        if (group == ComponentGroup.Layout) {
            items.sortedBy {
                when (it) {
                    Component.ScrollIndicator, Component.FloatingPanel -> 0
                    Component.GlassBorder -> 1
                    else -> 2
                }
            }
        } else items
    }
    val matches = entries.filter { entry ->
        if (group != ComponentGroup.All && entry.group != group) return@filter false
        if (term.isEmpty()) return@filter true
        val label = stringResource(entry.label)
        val alias = when (entry) {
            Component.Checkbox, Component.TriStateCheckbox -> stringResource(Res.string.catalog_checkbox_alias)
            Component.ScrollIndicator -> stringResource(Res.string.scroll_alias)
            Component.FloatingPanel -> stringResource(Res.string.floating_alias)
            Component.GlassBorder -> stringResource(Res.string.rim_alias)
            Component.GlassCard -> stringResource(Res.string.catalog_glass_alias)
            Component.TextButton -> stringResource(Res.string.catalog_light_alias)
            else -> ""
        }
        label.contains(term, ignoreCase = true) || entry.api.contains(term, ignoreCase = true) ||
            alias.contains(term, ignoreCase = true) || entry.relatedApis.any { it.contains(term, ignoreCase = true) } ||
            entry.motionExamples.any { it.api.contains(term, ignoreCase = true) }
    }
    val ordered = if (term.isEmpty()) matches else matches.sortedBy { !it.api.contains(term, ignoreCase = true) }
    Column(modifier.fillMaxWidth()) {
        CatalogToolbar(
            query, { query = it; grid.requestScrollToItem(0) },
            group, { group = it; grid.requestScrollToItem(0); focus.clearFocus() },
        )
        Spacer(Modifier.height(if (wide) 18.dp else 12.dp))
        if (matches.isEmpty()) {
            RevoEmptyState(
                stringResource(Res.string.catalog_empty), Modifier.fillMaxSize(),
                icon = { Icon(painterResource(Res.drawable.ic_info_circle), null) },
                action = {
                    RevoTextButton({
                        group = ComponentGroup.All
                        query = ""
                        focus.clearFocus()
                    }, primary = true) { Text(stringResource(Res.string.catalog_clear)) }
                },
            )
        } else {
            val heights = remember(ordered, wide) {
                if (wide) List(ordered.size) { mutableIntStateOf(0) } else emptyList()
            }
            Box(Modifier.fillMaxSize()) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(if (wide) 2 else 1),
                    modifier = Modifier.fillMaxSize().verticalFeatherEdge(grid, RevoTheme.colors.bg, 14.dp),
                    state = grid,
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    itemsIndexed(ordered, key = { _, entry -> entry.name }) { index, entry ->
                        val neighbor = heights.getOrNull(index xor 1)
                        val preview = if (neighbor == null) Modifier else Modifier.pairHeight(heights[index], neighbor)
                        SampleCard(entry, feedback, preview)
                    }
                }
                RevoTopRightScrollIndicator(grid)
            }
        }
    }
}

// Standalone filters sit directly on the page. Give them the same light backing as the samples.
@Composable
internal fun Modifier.toolbarPanel(): Modifier =
    if (RevoTheme.current.dark) this
    else background(RevoTheme.colors.panel, RevoTheme.current.smoothCardShape).padding(8.dp)

@Composable
private fun CatalogToolbar(
    query: String,
    onQueryChange: (String) -> Unit,
    group: ComponentGroup,
    onGroupChange: (ComponentGroup) -> Unit,
) {
    val focus = LocalFocusManager.current
    val groups = ComponentGroup.entries
    val labels = groups.map { category ->
        val label = stringResource(category.label)
        if (category == ComponentGroup.All) "$label  ${Component.entries.size}" else label
    }
    // Keep the complete set of filters visible, including with longer translations or larger text.
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val filtersWidth = remember(labels, measurer, density) {
        val style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        val textWidth = labels.sumOf { measurer.measure(it, style).size.width }
        with(density) { textWidth.toDp() } + 34.dp * labels.size
    }
    BoxWithConstraints(Modifier.fillMaxWidth().toolbarPanel()) {
        val menu = maxWidth < filtersWidth + 242.dp
        val hint = when {
            maxWidth < with(density) { 160.dp + 165.sp.toDp() } -> Res.string.catalog_search_field
            maxWidth < 430.dp -> Res.string.catalog_search_short
            else -> Res.string.catalog_search
        }
        Row(
            Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (menu) 10.dp else 18.dp),
        ) {
            RevoSearchBar(
                query, onQueryChange, stringResource(hint), stringResource(Res.string.clear_query),
                Modifier.weight(1f),
            )
            if (menu) {
                var expanded by remember { mutableStateOf(false) }
                Box {
                    RevoTextButton({ focus.clearFocus(); expanded = true }, primary = true) {
                        Text(labels[group.ordinal], maxLines = 1)
                        RevoChevronIcon(expanded, tint = RevoTheme.colors.onAccent)
                    }
                    RevoDropdownMenu(expanded, { expanded = false }) {
                        groups.forEachIndexed { i, category ->
                            RevoDropdownMenuItem(
                                labels[i], { onGroupChange(category); expanded = false }, selected = category == group,
                            )
                        }
                    }
                }
            } else {
                RevoChoiceGroup(labels, groups.indexOf(group), { onGroupChange(groups[it]) })
            }
        }
    }
}

// Report the natural height inside the extra space so a collapsed preview can shrink its row again.
internal fun Modifier.pairHeight(own: MutableIntState, neighbor: IntState): Modifier =
    layout { measurable, constraints ->
        val preview = measurable.measure(constraints)
        val height = maxOf(preview.height, neighbor.intValue).coerceAtMost(constraints.maxHeight)
        layout(preview.width, height) { preview.placeRelative(0, (height - preview.height) / 2) }
    }.onSizeChanged { own.intValue = it.height }

@Composable
private fun SampleCard(entry: Component, feedback: RevoSnackbarHostState, preview: Modifier) {
    if (entry == Component.Spatial || entry == Component.Effects) {
        MotionCurveCard(entry, preview = preview)
        return
    }
    if (entry in advancedMotions) {
        AdvancedMotionCard(entry, preview = preview)
        return
    }
    var revision by rememberSaveable { mutableIntStateOf(0) }
    val example = remember(entry, revision) { PreviewCode(entry) }
    RevoSettingCard {
        ApiHeader(entry, onReset = { revision++ }, sample = example::read)
        Box(
            preview.fillMaxWidth().heightIn(min = 110.dp).padding(horizontal = 18.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            key(revision) { ComponentSample(entry, feedback, example) }
        }
    }
}

// Keep state in its preview. Capture a reader instead of rebuilding Kotlin source on
// every drag sample. A reset creates a new reader together with the new preview.
internal class PreviewCode(private val entry: Component) {
    private var source by mutableStateOf<() -> String>({ entry.sample })

    @Composable
    fun bind(current: () -> String) {
        SideEffect { source = current }
    }

    fun read(): String = source()
}

@Composable
internal fun ApiHeader(
    entry: Component,
    modifier: Modifier = Modifier,
    title: String = stringResource(entry.label),
    onReset: (() -> Unit)? = null,
    sample: () -> String = { entry.sample },
) {
    var code by rememberSaveable(entry) { mutableStateOf(false) }
    var detail by rememberSaveable(entry) { mutableStateOf(entry) }
    fun open() {
        detail = entry
        code = true
    }
    val showCode = stringResource(Res.string.catalog_code, title)
    Row(
        modifier.fillMaxWidth().padding(start = 18.dp, top = 12.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            Modifier.weight(1f).clickable(onClickLabel = showCode, onClick = ::open),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(title, fontSize = 16.sp, color = RevoTheme.colors.text, fontWeight = FontWeight.SemiBold)
            BasicText(
                entry.api,
                style = TextStyle(
                    color = catalogCaptionColor(), fontFamily = FontFamily.Monospace, lineHeight = 16.sp,
                ),
                autoSize = TextAutoSize.StepBased(10.sp, 12.sp, 0.5.sp),
                maxLines = 1,
            )
        }
        RevoIconButton(showCode, ::open) { tint, size ->
            Icon(painterResource(Res.drawable.ic_code), null, Modifier.size(size), tint)
        }
    }
    // A short snippet and a long snippet share the same controls. Keep their hit targets
    // still when switching APIs, while leaving single examples free to wrap their content.
    val panel = Modifier.width(840.dp)
    val linked = remember(entry) { entry.motionExamples }
    RevoPanel(
        code, detail.api, stringResource(Res.string.close), { code = false },
        modifier = if (linked.isEmpty()) panel else panel.heightIn(max = 800.dp).fillMaxHeight(0.94f),
    ) {
        val reset: (() -> Unit)? = onReset?.let { action -> { action(); code = false } }
        val source = if (entry == detail) sample() else detail.motionSampleFor(entry)
        CodePanel(entry, detail, linked, source, if (entry == detail) reset else null) { detail = it }
    }
}

@Suppress("DEPRECATION")
@Composable
private fun CodePanel(
    origin: Component,
    entry: Component,
    linked: List<Component>,
    sample: String,
    onReset: (() -> Unit)?,
    onSelect: (Component) -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    var copied by remember(sample) { mutableStateOf(false) }
    var wrap by rememberSaveable { mutableStateOf(true) }
    val fontScale = LocalDensity.current.fontScale
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        RevoIconButton(stringResource(Res.string.catalog_wrap), { wrap = !wrap }, selected = wrap) { tint, size ->
            Icon(painterResource(Res.drawable.ic_wrap), null, Modifier.size(size), tint)
        }
        Spacer(Modifier.weight(1f))
        if (onReset != null) {
            val reset = stringResource(Res.string.catalog_reset)
            if (fontScale > 1.1f) {
                RevoIconButton(reset, onReset) { tint, size ->
                    Icon(painterResource(Res.drawable.ic_rotate_ccw), null, Modifier.size(size), tint)
                }
            } else RevoTextButton(onReset) { Text(reset) }
        }
        RevoTextButton({
            clipboard.setText(AnnotatedString(sample))
            copied = true
        }, primary = true) {
            val icon = if (copied) Res.drawable.ic_check else Res.drawable.ic_copy
            Icon(painterResource(icon), null, Modifier.size(16.dp).revoBounce(copied))
            RevoSwap(copied, distance = 4.dp) { done ->
                Text(stringResource(if (done) Res.string.catalog_copied else Res.string.catalog_copy))
            }
        }
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val items = remember(origin, linked) { listOf(origin) + linked }
        // Allow for one row per choice and some readable code. In short windows the
        // choices scroll with the snippet so the last line always remains reachable.
        val pin = linked.isNotEmpty() && maxHeight >= (196.dp + 56.dp * items.size) * fontScale.coerceAtLeast(1f)
        val compact = wrap && maxWidth < 560.dp * fontScale
        val scroll = Modifier.verticalScroll(key(entry) { rememberScrollState() })
        Column(
            Modifier.fillMaxWidth().then(if (pin) Modifier else scroll).padding(horizontal = 18.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (linked.isNotEmpty()) {
                Text(stringResource(Res.string.motion_used), color = catalogCaptionColor(), fontSize = 12.sp)
                RevoChoiceGroup(items.map { it.api }, items.indexOf(entry), { onSelect(items[it]) })
            }
            CodeSample(origin, entry, sample, wrap, compact, if (pin) scroll else Modifier)
        }
    }
}

@Composable
private fun CodeSample(
    origin: Component,
    entry: Component,
    sample: String,
    wrap: Boolean,
    compact: Boolean,
    modifier: Modifier,
) {
    val colors = RevoTheme.colors
    val display = remember(entry, sample, colors.accent, compact) {
        entry.highlightCalls(sample, colors.accent, compact)
    }
    val fontScale = LocalDensity.current.fontScale
    Column(
        modifier.fillMaxWidth().revoEdgeEntrance(
            active = { true }, replayKey = entry, distance = 6.dp, initialScale = 1f,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val hint = when (entry) {
            Component.Angle -> Res.string.angle_hint
            Component.CheckIcon -> Res.string.check_icon_hint
            Component.ChevronIcon -> Res.string.chevron_icon_hint
            Component.Position -> Res.string.position_hint
            Component.SelectionTrack -> Res.string.selection_track_hint
            Component.Trail -> Res.string.trail_hint
            Component.Swap -> Res.string.swap_hint
            Component.Placement -> Res.string.placement_hint
            Component.Resize -> Res.string.resize_hint
            Component.TraceBorder -> Res.string.trace_border_hint
            Component.Shake -> Res.string.shake_hint
            Component.PanelElement -> Res.string.panel_element_hint
            Component.FlightHost -> Res.string.flight_host_hint
            Component.FlightItem -> Res.string.flight_item_hint
            Component.PageWeight -> Res.string.page_weight_hint
            Component.Spatial -> when (origin) {
                Component.Spatial -> Res.string.spatial_hint
                Component.Switch -> Res.string.switch_spatial_hint
                Component.SegmentedBar, Component.IconSegmentedBar, Component.NavigationBar,
                Component.SettingSegment -> Res.string.lens_spatial_hint
                else -> Res.string.control_spatial_hint
            }
            Component.Effects -> when (origin) {
                Component.Effects -> Res.string.effects_hint
                Component.Switch -> Res.string.switch_effects_hint
                else -> Res.string.control_effects_hint
            }
            else -> Res.string.catalog_code_hint
        }
        Text(stringResource(hint), fontSize = 13.sp, color = catalogCaptionColor())
        key(entry) {
            SelectionContainer {
                val scroll = rememberScrollState()
                Text(
                    display,
                    Modifier.fillMaxWidth().background(colors.panelHi, RevoSmoothCornerShape(RevoTheme.corners.md))
                        .then(if (wrap) Modifier else Modifier.horizontalScroll(scroll)).padding(14.dp),
                    fontFamily = FontFamily.Monospace, fontSize = if (fontScale > 1.1f) 12.sp else 13.sp,
                    lineHeight = 20.sp, letterSpacing = 0.sp, color = colors.text,
                )
            }
        }
    }
}

private val identifier = Regex("[A-Za-z_][A-Za-z_0-9]*")
private val indentation = Regex("^ +", RegexOption.MULTILINE)

internal fun Component.highlightCalls(sample: String, accent: Color, compact: Boolean = false): AnnotatedString {
    val names = (relatedApis + api).map { it.substringAfterLast('.') }.toSet()
    val emphasis = SpanStyle(color = accent, fontWeight = FontWeight.Bold)
    return buildAnnotatedString {
        append(sample)
        // Narrow wrapped panels show one column per four spaces. Keep the original offsets
        // and whitespace intact, including when copying a selection instead of the whole sample.
        if (compact) {
            val indent = SpanStyle(fontSize = 0.25.em)
            for (run in indentation.findAll(sample)) addStyle(indent, run.range.first, run.range.last + 1)
        }
        for (token in identifier.findAll(sample)) {
            if (token.value in names) addStyle(emphasis, token.range.first, token.range.last + 1)
        }
    }
}
