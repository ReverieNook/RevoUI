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
    HsvPicker(ComponentGroup.Input, Res.string.demo_hsvpicker),
    CurveEditor(ComponentGroup.Input, Res.string.demo_curveeditor),
    SegmentedBar(ComponentGroup.Navigation, Res.string.demo_segmentedbar),
    IconSegmentedBar(ComponentGroup.Navigation, Res.string.demo_iconsegmentedbar),
    GlassCard(ComponentGroup.Layout, Res.string.demo_glasscard),
    ColorGrid(ComponentGroup.Choice, Res.string.demo_colorgrid),
    SearchableSelect(ComponentGroup.Input, Res.string.demo_searchableselect),
    SwipeAction(ComponentGroup.Action, Res.string.demo_swipeaction),
    Reorderable(ComponentGroup.Layout, Res.string.demo_reorderable),
    GradientEditor(ComponentGroup.Input, Res.string.demo_gradienteditor),
    Keycap(ComponentGroup.Layout, Res.string.demo_keycap),
    CompareSlider(ComponentGroup.Input, Res.string.demo_compareslider),
    Tooltip(ComponentGroup.Feedback, Res.string.demo_tooltip),
    Select(ComponentGroup.Input, Res.string.demo_select),
    StepIndicator(ComponentGroup.Navigation, Res.string.demo_stepindicator),
    SplitButton(ComponentGroup.Action, Res.string.demo_splitbutton),
    RatingBar(ComponentGroup.Input, Res.string.demo_ratingbar),
    FilterChip(ComponentGroup.Choice, Res.string.demo_filterchip),
    Breadcrumbs(ComponentGroup.Navigation, Res.string.demo_breadcrumbs),
    Pagination(ComponentGroup.Navigation, Res.string.demo_pagination),
    Avatar(ComponentGroup.Layout, Res.string.demo_avatar),
    AvatarGroup(ComponentGroup.Layout, Res.string.demo_avatargroup),
    Banner(ComponentGroup.Feedback, Res.string.demo_banner),
    ScrollIndicator(ComponentGroup.Layout, Res.string.demo_scrollindicator),
    GlassBorder(ComponentGroup.Layout, Res.string.demo_glassborder),
    RangeSlider(ComponentGroup.Input, Res.string.demo_rangeslider),
    Stepper(ComponentGroup.Input, Res.string.demo_stepper),
    TextButton(ComponentGroup.Action, Res.string.demo_textbutton),
    Chip(ComponentGroup.Choice, Res.string.demo_chip),
    ChoiceGroup(ComponentGroup.Choice, Res.string.demo_choice_group),
    IconButton(ComponentGroup.Action, Res.string.demo_iconbutton),
    IconToggleButton(ComponentGroup.Action, Res.string.demo_icontogglebutton),
    Fab(ComponentGroup.Action, Res.string.demo_fab),
    HoldToConfirmButton(ComponentGroup.Action, Res.string.demo_holdtoconfirmbutton),
    RadioButton(ComponentGroup.Choice, Res.string.demo_radiobutton),
    TriStateCheckbox(ComponentGroup.Choice, Res.string.demo_tristatecheckbox),
    ColorDot(ComponentGroup.Choice, Res.string.demo_colordot),
    SettingColorSwatch(ComponentGroup.Choice, Res.string.demo_setting_color_swatch),
    NumberInput(ComponentGroup.Input, Res.string.demo_numberinput),
    QuickSlider(ComponentGroup.Input, Res.string.demo_quickslider),
    TextInput(ComponentGroup.Input, Res.string.demo_textinput),
    SearchBar(ComponentGroup.Input, Res.string.demo_searchbar),
    DropdownMenu(ComponentGroup.Input, Res.string.demo_dropdownmenu),
    TabRow(ComponentGroup.Navigation, Res.string.demo_tabrow),
    NavigationBar(ComponentGroup.Navigation, Res.string.demo_navigationbar),
    Carousel(ComponentGroup.Navigation, Res.string.demo_carousel),
    MediaCard(ComponentGroup.Layout, Res.string.demo_mediacard),
    FloatingPanel(ComponentGroup.Layout, Res.string.demo_floatingpanel),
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
    MenuItem(ComponentGroup.Action, Res.string.demo_menuitem),
    RadioRow(ComponentGroup.Choice, Res.string.demo_radiorow),
    SliderFineTunePopup(ComponentGroup.Input, Res.string.demo_sliderfinetunepopup),
    Divider(ComponentGroup.Layout, Res.string.demo_divider),
    SettingItem(ComponentGroup.Layout, Res.string.demo_settingitem),
    SettingDropdown(ComponentGroup.Input, Res.string.demo_settingdropdown),
    SettingSlider(ComponentGroup.Input, Res.string.demo_settingslider),
    SettingSegment(ComponentGroup.Choice, Res.string.demo_settingsegment),
    SettingInfoCard(ComponentGroup.Layout, Res.string.demo_settinginfocard),
    SettingsLayout(ComponentGroup.Layout, Res.string.demo_settingslayout),
    SettingsScrollContainer(ComponentGroup.Layout, Res.string.demo_settingsscrollcontainer),
    DialogSurface(ComponentGroup.Feedback, Res.string.demo_dialogsurface),
    Hover(ComponentGroup.Motion, Res.string.demo_hover),
    Glow(ComponentGroup.Motion, Res.string.demo_glow),
    Jelly(ComponentGroup.Motion, Res.string.demo_jelly),
    Highlight(ComponentGroup.Motion, Res.string.demo_highlight),
    Sheen(ComponentGroup.Motion, Res.string.demo_sheen),
    Expand(ComponentGroup.Motion, Res.string.demo_expand),
    PanelTransition(ComponentGroup.Motion, Res.string.demo_paneltransition),
    PanelElement(ComponentGroup.Motion, Res.string.demo_panel_element),
    FlightHost(ComponentGroup.Motion, Res.string.demo_flight_host),
    FlightItem(ComponentGroup.Motion, Res.string.demo_flight_item),
    PageWeight(ComponentGroup.Motion, Res.string.demo_page_weight),
    Spatial(ComponentGroup.Motion, Res.string.demo_spatial),
    Effects(ComponentGroup.Motion, Res.string.demo_effects),
    Trail(ComponentGroup.Motion, Res.string.demo_trail),
    Position(ComponentGroup.Motion, Res.string.demo_position),
    Angle(ComponentGroup.Motion, Res.string.demo_angle),
    CheckIcon(ComponentGroup.Motion, Res.string.demo_check_icon),
    ChevronIcon(ComponentGroup.Motion, Res.string.demo_chevron_icon),
    SelectionTrack(ComponentGroup.Motion, Res.string.demo_selection_track),
    Swap(ComponentGroup.Motion, Res.string.demo_swap),
    Placement(ComponentGroup.Motion, Res.string.demo_placement),
    Resize(ComponentGroup.Motion, Res.string.demo_resize),
    TraceBorder(ComponentGroup.Motion, Res.string.demo_trace_border),
    Shake(ComponentGroup.Motion, Res.string.demo_shake),
    EdgeEntrance(ComponentGroup.Motion, Res.string.demo_edgeentrance),
    Bounce(ComponentGroup.Motion, Res.string.demo_bounce);

    val relatedApis: List<String> get() = when (this) {
        SwipeAction -> listOf("RevoSwipeSide", "RevoSwipeOption")
        GradientEditor -> listOf("RevoGradientStop")
        Reorderable -> listOf("LazyGridState")
        Tooltip -> listOf("RevoTooltipPopup", "RevoTooltipPlacement")
        HsvPicker -> listOf("RevoHsv", "RevoHsvShape", "RevoChoiceGroup")
        CurveEditor -> listOf("RevoCurveStyle", "RevoCurveReference")
        Carousel -> listOf(
            "RevoTabRow", "rememberPagerState", "RevoPageIndicator", "revoScrollToPage", "revoPageWeight",
        )
        NavigationBar -> listOf("RevoNavigationBarItem")
        FlightItem -> listOf("RevoFlightHost", "RevoFlightScope", "key", "slot", "durationMillis", "arcHeight")
        PageWeight -> listOf(
            "RevoCarousel", "rememberPagerState", "graphicsLayer", "revoScrollToPage",
            "RevoSettingGroup", "RevoSettingGroupScope.page",
        )
        RangeSlider -> listOf("RevoChoiceGroup")
        GlassCard -> listOf("Modifier.liquidJelly")
        NumberInput -> listOf("RevoNumberInputPopup", "RevoNumberInputLabels")
        FloatingPanel -> listOf("RevoFloatingPanelState", "rememberRevoFloatingPanelState", "RevoPanelTransition")
        PanelElement -> listOf("RevoPanelTransition", "RevoFloatingPanel", "Modifier.revoBounce")
        FlightHost -> listOf(
            "RevoFlightScope", "Modifier.flightSource", "RevoFlightScope.launchFlight",
            "Modifier.flightTarget", "RevoFlightScope.sourceClear",
            "RevoGlassCard", "Modifier.revoBounce", "RevoTheme.motion.spatial",
        )
        Spatial -> listOf("RevoTheme.motion.spatial", "bounce", "visibilityThreshold")
        Effects -> listOf("RevoTheme.motion.effects", "colorSpec")
        Trail -> listOf("RevoTrail.head", "RevoTrail.tail", "RevoTrail.center", "headMillis", "tailMillis")
        Position -> listOf("tracking", "durationMillis", "visibilityThreshold", "detectHorizontalDragGestures")
        Angle -> listOf("targetDegrees", "tracking", "durationMillis", "rotationZ", "RevoChoiceGroup")
        CheckIcon -> listOf("checked", "tint", "size")
        ChevronIcon -> listOf("expanded", "RevoExpand")
        SelectionTrack -> listOf(
            "Modifier.selectionTarget", "RevoSelectionScope", "selectedKey", "itemColor", "durationMillis",
        )
        Swap -> listOf("RevoEdge", "distance", "targetState")
        Placement -> listOf("key", "durationMillis")
        Resize -> listOf("alignment", "durationMillis", "RevoGlassSurface")
        TraceBorder -> listOf("RevoSmoothCornerShape", "visible")
        Shake -> listOf("trigger", "distance")
        GlassSurface -> listOf("RevoGlassHost", "RevoTheme")
        ScrollIndicator -> listOf("RevoTopRightScrollIndicator", "ScrollState", "LazyListState", "LazyGridState")
        Button, TextButton -> listOf("Modifier.liquidHighlight", "Modifier.pressScale", "Modifier.pressGrow")
        Highlight -> listOf("Modifier.liquidLean", "Modifier.pressGrow", "Modifier.pressScale")
        Divider -> listOf("RevoSectionTitle", "RevoSettingRow")
        SettingItem -> listOf("RevoSettingCheckbox", "RevoSettingCard")
        SettingsLayout -> listOf("RevoSettingNavigation", "RevoSettingHeader")
        SettingsScrollContainer -> listOf("Modifier.verticalFeatherEdge")
        DialogSurface -> listOf("Modifier.revoDialogSurface")
        SettingGroup -> listOf("RevoSettingSwitch", "RevoSettingValue", "RevoSettingCategoryTitle")
        DropdownMenu -> listOf("RevoDropdownMenuItem", "RevoChevronIcon")
        Snackbar -> listOf("RevoSnackbarHost", "RevoSnackbarHostState")
        else -> emptyList()
    }

    val api: String get() = when (this) {
        FlightItem -> "Modifier.flightItem"
        PageWeight -> "PagerState.revoPageWeight"
        Trail -> "rememberRevoTrail"
        Position -> "rememberRevoPosition"
        Angle -> "rememberRevoAngle"
        Placement -> "Modifier.revoPlacement"
        Resize -> "Modifier.revoResize"
        TraceBorder -> "Modifier.revoTraceBorder"
        Shake -> "Modifier.revoShake"
        PanelElement -> "Modifier.revoPanelElement"
        Spatial -> "RevoMotion.spatial"
        Effects -> "RevoMotion.effects"
        Bounce -> "Modifier.revoBounce"
        GlassBorder -> "Modifier.glassBorder"
        Hover -> "Modifier.revoHover"
        Glow -> "Modifier.revoGlow"
        Jelly -> "Modifier.liquidJelly"
        Highlight -> "Modifier.liquidHighlight"
        Sheen -> "Modifier.liquidSheen"
        EdgeEntrance -> "Modifier.revoEdgeEntrance"
        else -> "Revo$name"
    }

    // Only link reusable APIs used by the control. The component snippet itself stays minimal.
    val motionExamples: List<Component> get() = when (this) {
        TabRow -> listOf(Trail, Bounce)
        Pagination -> listOf(Trail, Swap)
        ColorGrid -> listOf(Placement)
        SettingGroup -> listOf(PageWeight, Placement, Resize, TraceBorder, Swap)
        Panel -> listOf(Resize, Swap)
        ListItem, Banner, ConfirmDialog -> listOf(Resize)
        TextInput, SearchBar -> listOf(TraceBorder, Effects)
        Select, SearchableSelect -> listOf(ChevronIcon, CheckIcon, TraceBorder, Swap)
        DropdownMenu -> listOf(ChevronIcon, CheckIcon)
        SettingDropdown -> listOf(ChevronIcon, CheckIcon, Swap)
        SettingColorSwatch -> listOf(CheckIcon, TraceBorder, Bounce)
        Avatar -> listOf(Swap)
        AvatarGroup -> listOf(FlightItem, Swap)
        Carousel -> listOf(PageWeight, Spatial)
        Badge -> listOf(Swap, Bounce)
        StepIndicator -> listOf(CheckIcon, Spatial)
        NumberInput -> listOf(Shake)
        Keycap -> listOf(Swap, Shake)
        Breadcrumbs -> listOf(Swap, Highlight, Spatial)
        Button, TextButton, Fab, ColorDot, MenuItem -> listOf(Highlight)
        SplitButton -> listOf(ChevronIcon, Highlight)
        IconButton -> listOf(Highlight, Spatial)
        Checkbox, TriStateCheckbox, IconToggleButton -> listOf(Bounce, Sheen)
        RadioButton -> listOf(Bounce, Effects)
        Switch -> listOf(Spatial, Effects)
        Chip -> listOf(Sheen, Highlight)
        FilterChip -> listOf(CheckIcon, Sheen, Highlight)
        ChoiceGroup -> listOf(SelectionTrack, Sheen, Highlight)
        GlassCard -> listOf(Jelly)
        Stepper -> listOf(AnimatedNumber, Bounce)
        ExpandableCard -> listOf(Expand)
        FloatingPanel -> listOf(PanelTransition, PanelElement)
        AnimatedNumber, Swap -> listOf(Spatial, Effects)
        RatingBar -> listOf(Position, Spatial, Effects)
        Slider, RangeSlider, QuickSlider, CompareSlider, SwipeAction, SettingSlider -> listOf(Position, Spatial)
        HsvPicker -> listOf(Angle, Position, Spatial)
        CurveEditor, GradientEditor -> listOf(Position, Spatial)
        SegmentedBar, IconSegmentedBar, NavigationBar, SettingSegment, SelectionTrack, Position, Angle,
        CheckIcon, ChevronIcon,
        LinearProgressIndicator, CircularProgressIndicator, PageWeight, FlightItem, Reorderable,
        ScrollIndicator, Trail, Placement, Resize, Bounce, Shake, TraceBorder -> listOf(Spatial)
        Sheen, Highlight, HoldToConfirmButton -> listOf(Effects)
        else -> emptyList()
    }
}
