// SPDX-License-Identifier: GPL-3.0-or-later
package top.lanrhyme.revo.showcase

internal fun switchSnippet(first: Boolean = true, second: Boolean = false) = """
    var first by remember { mutableStateOf($first) }
    var second by remember { mutableStateOf($second) }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        RevoSwitch(first, { first = it })
        RevoSwitch(second, { second = it })
        RevoSwitch(false, {}, enabled = false)
    }
""".trimIndent()

internal fun chevronSnippet(expanded: Boolean = false) = """
    var expanded by remember { mutableStateOf($expanded) }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        RevoTextButton({ expanded = !expanded }) {
            Text(if (expanded) "Collapse" else "Expand")
            RevoChevronIcon(expanded, size = 20.dp)
        }
        RevoExpand(expanded) { Text("Details", Modifier.padding(8.dp)) }
    }
""".trimIndent()

internal fun checkboxesSnippet(mask: Int = 5) = """
    val checked = remember { mutableStateListOf(${choices(mask)}) }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        checked.forEachIndexed { i, active ->
            RevoCheckbox(active, { checked[i] = it })
        }
    }
""".trimIndent()

internal fun filterChipsSnippet(mask: Int = 5) = """
    val selected = remember { mutableStateListOf(${choices(mask)}) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("Day", "Dusk", "Night").forEachIndexed { i, name ->
            RevoFilterChip(name, selected[i], { selected[i] = it })
        }
    }
""".trimIndent()

private fun choices(mask: Int) = (0..2).joinToString { (mask and (1 shl it) != 0).toString() }

internal fun sliderSnippet(value: Float = 0.62f) = """
    var level by remember { mutableFloatStateOf(${value.literal()}) }
    RevoSlider(level, { level = it })
""".trimIndent()

internal fun quickSliderSnippet(value: Float = 0.62f) = """
    var opacity by remember { mutableFloatStateOf(${value.literal()}) }
    RevoQuickSlider(
        opacity, { opacity = it }, "Opacity",
        (opacity * 100).roundToInt().toString() + "%",
        Modifier.fillMaxWidth(),
    )
""".trimIndent()

internal fun rangeSliderSnippet(low: Float = 20f, high: Float = 76f) = """
    val presets = listOf(0f..35f, 20f..76f, 65f..100f)
    var range by remember { mutableStateOf(${low.literal()}..${high.literal()}) }
    Column {
        RevoChoiceGroup(
            listOf("Shadows", "Midtones", "Highlights"),
            selectedIndex = presets.indexOf(range),
            onSelect = { range = presets[it] },
        )
        RevoRangeSlider(range, { range = it }, valueRange = 0f..100f)
    }
""".trimIndent()
