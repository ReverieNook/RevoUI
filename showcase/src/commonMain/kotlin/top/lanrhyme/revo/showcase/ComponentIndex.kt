// SPDX-License-Identifier: GPL-3.0-or-later
package top.lanrhyme.revo.showcase

import org.jetbrains.compose.resources.StringResource
import top.lanrhyme.revo.showcase.resources.*

internal enum class ComponentGroup(val label: StringResource) {
    All(Res.string.group_all),
    Action(Res.string.group_action),
    Choice(Res.string.group_choice),
    Input(Res.string.group_input),
    Navigation(Res.string.group_navigation),
    Layout(Res.string.group_layout),
    Feedback(Res.string.group_feedback),
    Motion(Res.string.group_motion),
}

internal enum class Component(val group: ComponentGroup, val label: StringResource) {
    Button(ComponentGroup.Action, Res.string.demo_button),
    Switch(ComponentGroup.Choice, Res.string.demo_switch),
    Checkbox(ComponentGroup.Choice, Res.string.demo_checkbox),
    Slider(ComponentGroup.Input, Res.string.demo_slider),
    SegmentedBar(ComponentGroup.Navigation, Res.string.demo_segmentedbar),
    GlassCard(ComponentGroup.Layout, Res.string.demo_glasscard),
    RangeSlider(ComponentGroup.Input, Res.string.demo_rangeslider),
    Stepper(ComponentGroup.Input, Res.string.demo_stepper),
    TextButton(ComponentGroup.Action, Res.string.demo_textbutton),
    Chip(ComponentGroup.Choice, Res.string.demo_chip),
    IconButton(ComponentGroup.Action, Res.string.demo_iconbutton),
    IconToggleButton(ComponentGroup.Action, Res.string.demo_icontogglebutton),
    Fab(ComponentGroup.Action, Res.string.demo_fab),
    HoldToConfirmButton(ComponentGroup.Action, Res.string.demo_holdtoconfirmbutton),
    RadioButton(ComponentGroup.Choice, Res.string.demo_radiobutton),
    TriStateCheckbox(ComponentGroup.Choice, Res.string.demo_tristatecheckbox),
    ColorDot(ComponentGroup.Choice, Res.string.demo_colordot),
    QuickSlider(ComponentGroup.Input, Res.string.demo_quickslider),
    TextInput(ComponentGroup.Input, Res.string.demo_textinput),
    SearchBar(ComponentGroup.Input, Res.string.demo_searchbar),
    DropdownMenu(ComponentGroup.Input, Res.string.demo_dropdownmenu),
    TabRow(ComponentGroup.Navigation, Res.string.demo_tabrow),
    NavigationBar(ComponentGroup.Navigation, Res.string.demo_navigationbar),
    Carousel(ComponentGroup.Navigation, Res.string.demo_carousel),
    MediaCard(ComponentGroup.Layout, Res.string.demo_mediacard),
    GlassSurface(ComponentGroup.Layout, Res.string.demo_glasssurface),
    ListItem(ComponentGroup.Layout, Res.string.demo_listitem),
    SettingGroup(ComponentGroup.Layout, Res.string.demo_settinggroup),
    ExpandableCard(ComponentGroup.Layout, Res.string.demo_expandablecard),
    EmptyState(ComponentGroup.Layout, Res.string.demo_emptystate),
    Badge(ComponentGroup.Feedback, Res.string.demo_badge),
    LinearProgressIndicator(ComponentGroup.Feedback, Res.string.demo_linearprogressindicator),
    CircularProgressIndicator(ComponentGroup.Feedback, Res.string.demo_circularprogressindicator),
    Skeleton(ComponentGroup.Feedback, Res.string.demo_skeleton),
    LoadingDots(ComponentGroup.Feedback, Res.string.demo_loadingdots),
    Snackbar(ComponentGroup.Feedback, Res.string.demo_snackbar),
    ConfirmDialog(ComponentGroup.Feedback, Res.string.demo_confirmdialog),
    Panel(ComponentGroup.Feedback, Res.string.demo_panel),
    AnimatedNumber(ComponentGroup.Motion, Res.string.demo_animatednumber),
    EdgeReveal(ComponentGroup.Motion, Res.string.demo_edgereveal),
    WaveReveal(ComponentGroup.Motion, Res.string.demo_wavereveal),
    Bounce(ComponentGroup.Motion, Res.string.demo_bounce);

    val relatedApis: List<String> get() = when (this) {
        Carousel -> listOf("RevoPageIndicator", "revoScrollToPage")
        NavigationBar -> listOf("RevoNavigationBarItem")
        GlassCard -> listOf("Modifier.liquidJelly")
        GlassSurface -> listOf("RevoGlassHost")
        Button, TextButton -> listOf("Modifier.liquidHighlight")
        SettingGroup -> listOf("RevoSettingSwitch", "RevoSettingValue")
        DropdownMenu -> listOf("RevoDropdownMenuItem")
        Snackbar -> listOf("RevoSnackbarHost", "RevoSnackbarHostState")
        else -> emptyList()
    }

    val api: String get() = if (this == Bounce) "Modifier.revoBounce" else "Revo$name"
}
