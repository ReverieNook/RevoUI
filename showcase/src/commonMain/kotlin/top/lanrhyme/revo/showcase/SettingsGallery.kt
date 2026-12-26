// SPDX-License-Identifier: GPL-3.0-or-later
package top.lanrhyme.revo.showcase

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import top.lanrhyme.revo.showcase.resources.*
import top.reverienook.revo.ui.*

private enum class Section(
    val title: StringResource,
    val summary: StringResource,
    val icon: DrawableResource,
) {
    Theme(Res.string.settings_theme, Res.string.theme_hint, Res.drawable.ic_palette),
    Glass(Res.string.settings_glass, Res.string.glass_hint, Res.drawable.ic_layers),
    Motion(Res.string.settings_motion, Res.string.motion_hint, Res.drawable.ic_clock),
    Postcard(Res.string.settings_card, Res.string.postcard_hint, Res.drawable.ic_image),
}

@Composable
internal fun SettingsGallery(
    wide: Boolean,
    gallery: GalleryState,
    backHandler: @Composable (Boolean, () -> Unit) -> Unit,
    appearance: @Composable () -> Unit,
    glass: @Composable () -> Unit,
    onMotionChange: (RevoMotion) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selected by rememberSaveable { mutableStateOf(Section.Theme) }
    var showDetail by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    val directoryScroll = rememberScrollState()
    val sections = rememberSaveableStateHolder()
    val focus = LocalFocusManager.current
    val back = { showDetail = false }
    backHandler(!wide && showDetail && LocalPageActive.current.value, back)
    RevoSettingsLayout(
        wide, showDetail, modifier,
        directory = {
            RevoSettingsScrollContainer(
                backgroundColor = RevoTheme.colors.bg,
                scrollState = directoryScroll, horizontalAlignment = Alignment.Start,
                contentPadding = PaddingValues(bottom = 28.dp),
            ) {
                RevoSettingHeader(stringResource(Res.string.settings))
                RevoSearchBar(
                    query, { query = it }, stringResource(Res.string.settings_search),
                    stringResource(Res.string.clear_query), Modifier.padding(top = 8.dp).toolbarPanel(),
                )
                Directory(query.trim(), gallery.collection.size, if (wide) selected else null) {
                    focus.clearFocus()
                    selected = it
                    showDetail = true
                }
            }
        },
        detail = {
            Column {
                RevoSettingHeader(
                    stringResource(selected.title),
                    navigationIcon = if (wide) null else {
                        { BackButton(back) }
                    },
                )
                sections.SaveableStateProvider(selected.name) {
                    RevoSettingsScrollContainer(
                        backgroundColor = RevoTheme.colors.bg, contentPadding = PaddingValues(bottom = 28.dp),
                    ) {
                        when (selected) {
                            Section.Theme -> appearance()
                            Section.Glass -> glass()
                            Section.Motion -> MotionSettings(onMotionChange)
                            Section.Postcard -> PostcardSettings(gallery)
                        }
                    }
                }
            }
        },
    )
}

@Composable
private fun BackButton(onClick: () -> Unit) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    RevoIconButton(
        stringResource(Res.string.settings_back), onClick,
        Modifier.background(RevoTheme.colors.panel, CircleShape).clip(CircleShape),
    ) { color, size ->
        Icon(
            painterResource(Res.drawable.ic_arrow_left), null,
            Modifier.size(size).scale(if (rtl) -1f else 1f, 1f), color,
        )
    }
}

@Composable
private fun Directory(query: String, count: Int, selected: Section?, onSelect: (Section) -> Unit) {
    val matches = Section.entries.filter {
        stringResource(it.title).contains(query, ignoreCase = true) ||
            stringResource(it.summary).contains(query, ignoreCase = true)
    }
    val collection = stringResource(Res.string.collection)
    val showCount = collection.contains(query, ignoreCase = true)
    if (matches.isEmpty() && !showCount) {
        Text(
            stringResource(Res.string.settings_none), Modifier.padding(18.dp),
            color = RevoTheme.colors.subText, fontSize = 14.sp,
        )
        return
    }
    fun RevoSettingGroupScope.link(section: Section) {
        item(key = section) {
            RevoSettingNavigation(
                stringResource(section.title), onClick = { onSelect(section) },
                summary = stringResource(section.summary),
                icon = { Icon(painterResource(section.icon), null) },
                selected = section == selected,
                badge = if (section == Section.Glass) stringResource(Res.string.settings_new) else null,
            )
        }
    }
    RevoSettingGroup(stringResource(Res.string.settings_interface)) {
        matches.filter { it != Section.Postcard }.forEach { link(it) }
    }
    RevoSettingGroup(stringResource(Res.string.settings_creation)) {
        if (Section.Postcard in matches) link(Section.Postcard)
        if (showCount) {
            item(key = "collection") {
                RevoSettingValue(
                    collection, stringResource(Res.string.saved_count, count),
                    icon = { Icon(painterResource(Res.drawable.ic_folder), null) },
                )
            }
        }
    }
}

@Composable
private fun MotionSettings(onMotionChange: (RevoMotion) -> Unit) {
    var count by rememberSaveable { mutableIntStateOf(99) }
    val choices = listOf(
        Res.string.smooth to Res.string.motion_smooth,
        Res.string.fast to Res.string.motion_fast,
        Res.string.off to Res.string.motion_off,
    )
    RevoSettingGroup(stringResource(Res.string.motion), Modifier.selectableGroup()) {
        choices.forEachIndexed { index, (title, summary) ->
            item {
                val motion = RevoMotion.entries[index]
                RevoRadioRow(
                    stringResource(title), RevoTheme.motion == motion, { onMotionChange(motion) },
                    summary = stringResource(summary), modifier = Modifier.padding(vertical = 4.dp),
                )
            }
        }
    }
    RevoSettingGroup(stringResource(Res.string.rolling_digits)) {
        item {
            RevoSettingItem(stringResource(Res.string.settings_count)) {
                RevoStepper(
                    count, { count = it }, stringResource(Res.string.decrease), stringResource(Res.string.increase),
                    valueRange = 0..999,
                )
            }
        }
    }
    Spacer(Modifier.height(14.dp))
    RevoSettingInfoCard(stringResource(Res.string.settings_motion), stringResource(Res.string.motion_apply))
}

@Composable
private fun PostcardSettings(gallery: GalleryState) {
    val card = gallery.card
    Spacer(Modifier.height(18.dp))
    Landscape(Modifier.fillMaxWidth().height(150.dp).clip(RevoTheme.current.smoothCardShape), card)
    RevoSettingGroup(stringResource(Res.string.elements)) {
        item(key = "sky") {
            RevoSettingDropdown(
                stringResource(Res.string.sky), Sky.entries.map { stringResource(it.label) }, card.sky.ordinal,
                onSelect = { gallery.card = gallery.card.copy(sky = Sky.entries[it]) },
            )
        }
        item(key = "birds") {
            RevoSettingCheckbox(stringResource(Res.string.birds), card.birds, { gallery.card = card.copy(birds = it) })
        }
        item(key = "stars") {
            RevoSettingCheckbox(stringResource(Res.string.stars), card.stars, { gallery.card = card.copy(stars = it) })
        }
        item(key = "sun") {
            RevoSettingSwitch(stringResource(Res.string.sun), card.sun, { gallery.card = card.copy(sun = it) })
        }
        if (card.sun) {
            item(key = "size") {
                RevoSettingItem(stringResource(Res.string.sun_size)) {
                    RevoStepper(
                        card.sunSize, { gallery.card = gallery.card.copy(sunSize = it) },
                        stringResource(Res.string.decrease), stringResource(Res.string.increase),
                    )
                }
            }
        }
    }
}
