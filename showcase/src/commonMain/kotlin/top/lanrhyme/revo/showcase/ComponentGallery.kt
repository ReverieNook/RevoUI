// SPDX-License-Identifier: GPL-3.0-or-later
package top.lanrhyme.revo.showcase

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import top.lanrhyme.revo.showcase.resources.*
import top.reverienook.revo.ui.*

internal enum class Sky(val label: StringResource) {
    Auto(Res.string.auto_sky), Day(Res.string.day), Dusk(Res.string.dusk), Night(Res.string.night)
}

internal data class Postcard(
    val name: String,
    val swatch: Int = 0,
    val sky: Sky = Sky.Auto,
    val sun: Boolean = true,
    val birds: Boolean = true,
    val stars: Boolean = false,
    val sunSize: Int = 50,
    val sunHeight: Int = 50,
)

@Stable
internal class GalleryState(initial: Postcard, saved: List<Postcard>) {
    var card by mutableStateOf(initial)
    val collection = saved.toMutableStateList()
    var sliderStyle by mutableStateOf(RevoQuickSliderStyle.PillKnob)

    companion object {
        // Store only primitives in the Android saved-state bundle. The first entry is the working copy.
        val saver = listSaver<GalleryState, Any>(
            save = { state ->
                listOf(state.sliderStyle.name) + (listOf(state.card) + state.collection).flatMap {
                    listOf(it.name, it.swatch, it.sky.name, it.sun, it.birds, it.stars, it.sunSize, it.sunHeight)
                }
            },
            restore = { values ->
                // Older bundles contain only six fields per card and no style.
                val legacy = values.size % 6 == 0
                val records = if (legacy) values.chunked(6) else values.drop(1).chunked(8)
                val cards = records.map {
                    Postcard(
                        it[0] as String, it[1] as Int, Sky.valueOf(it[2] as String),
                        it[3] as Boolean, it[4] as Boolean, it[5] as Boolean,
                        it.getOrNull(6) as? Int ?: 50, it.getOrNull(7) as? Int ?: 50,
                    )
                }
                GalleryState(cards.first(), cards.drop(1)).apply {
                    if (!legacy) sliderStyle = RevoQuickSliderStyle.valueOf(values.first() as String)
                }
            },
        )
    }
}

@Composable
internal fun rememberGallery(): GalleryState {
    val title = stringResource(Res.string.card_default)
    val sample = stringResource(Res.string.card_sample)
    return rememberSaveable(saver = GalleryState.saver) {
        GalleryState(
            Postcard(title),
            listOf(Postcard(sample, swatch = 1, sky = Sky.Night, birds = false, stars = true)),
        )
    }
}

private enum class Overlay { Details, Collection, Reset }

@Composable
internal fun ComponentGallery(state: GalleryState, wide: Boolean, glass: RevoGlass) {
    var overlay by remember { mutableStateOf<Overlay?>(null) }
    val card = state.card
    val defaultName = stringResource(Res.string.card_default)
    val displayName = card.name.ifBlank { stringResource(Res.string.untitled) }
    val dismiss = { overlay = null }
    val preview: @Composable () -> Unit = {
        Title(Res.string.live_preview)
        CardPreview(
            card, displayName, glass, wide,
            saved = card in state.collection,
            onSave = {
                if (card in state.collection) overlay = Overlay.Collection
                else state.collection.add(0, card)
            },
        )
        Spacer(Modifier.height(20.dp))
        SunControls(state)
    }
    val settings: @Composable () -> Unit = {
        CardEditor(card) { state.card = it }
        Spacer(Modifier.height(20.dp))
        Title(Res.string.overlays)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val actions = listOf(
                Triple(Res.string.details, Res.drawable.ic_info_circle, Overlay.Details),
                Triple(Res.string.collection, Res.drawable.ic_folder, Overlay.Collection),
                Triple(Res.string.restore_card, Res.drawable.ic_rotate_ccw, Overlay.Reset),
            )
            for ((label, icon, action) in actions) {
                RevoMenuItem(stringResource(label), { overlay = action }, Modifier.weight(1f).height(76.dp)) {
                    Glyph(icon)
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        Title(Res.string.hold_confirm)
        RevoSettingCard {
            val count = stringResource(Res.string.saved_count, state.collection.size)
            RevoSettingRow(count, Modifier.heightIn(min = 70.dp)) {
                RevoHoldToConfirmButton(
                    text = stringResource(Res.string.hold_clear),
                    enabled = state.collection.isNotEmpty(),
                    onConfirm = { state.collection.clear() },
                )
            }
        }
    }
    if (wide) {
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            Column(Modifier.weight(1.1f)) { preview() }
            Column(Modifier.weight(1f)) { settings() }
        }
    } else {
        preview()
        Spacer(Modifier.height(20.dp))
        settings()
    }

    when (overlay) {
        Overlay.Details -> Details(card, displayName, dismiss)
        Overlay.Reset -> RevoConfirmDialog(
            title = stringResource(Res.string.confirm_restore),
            message = stringResource(Res.string.restore_message),
            confirmText = stringResource(Res.string.restore),
            cancelText = stringResource(Res.string.cancel),
            isDestructive = true,
            icon = { Glyph(Res.drawable.ic_alert_triangle, 20.dp) },
            onConfirm = {
                state.card = Postcard(defaultName)
                dismiss()
            },
            onDismissRequest = dismiss,
        )
        else -> Unit
    }
    CollectionPanel(overlay == Overlay.Collection, state.collection, dismiss) {
        state.card = it
        dismiss()
    }
}

@Composable
private fun CardPreview(
    card: Postcard,
    name: String,
    glass: RevoGlass,
    wide: Boolean,
    saved: Boolean,
    onSave: () -> Unit,
) {
    val colors = RevoTheme.colors
    RevoGlassHost(
        modifier = Modifier.fillMaxWidth().height(if (wide) 376.dp else 230.dp).clip(RevoTheme.current.cardShape),
        background = { Landscape(Modifier.fillMaxSize(), card) },
    ) {
        RevoGlassSurface(
            Modifier.align(Alignment.BottomCenter).padding(14.dp).fillMaxWidth().liquidJelly(6.dp),
            glass = glass,
        ) {
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp).heightIn(min = 76.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        name, fontSize = 18.sp, fontWeight = FontWeight.Bold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        stringResource(
                            Res.string.card_caption, stringResource(swatches[card.swatch].name), skyName(card),
                        ),
                        fontSize = 13.sp, color = colors.subText, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                RevoFab(
                    stringResource(if (saved) Res.string.show_collection else Res.string.save_card),
                    onSave, size = 48.dp,
                ) {
                    Glyph(if (saved) Res.drawable.ic_check else Res.drawable.ic_plus, 24.dp)
                }
            }
        }
    }
}

@Composable
private fun skyName(card: Postcard): String {
    val sky = if (card.sky != Sky.Auto) card.sky else if (RevoTheme.current.dark) Sky.Night else Sky.Day
    return stringResource(sky.label)
}

@Composable
private fun CardEditor(card: Postcard, update: (Postcard) -> Unit) {
    Title(Res.string.input_selection)
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        RevoSettingCard(last = false) {
            RevoTextInput(
                value = card.name,
                onValueChange = { update(card.copy(name = it)) },
                label = stringResource(Res.string.card_name),
                placeholder = stringResource(Res.string.enter_name),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                trailingIcon = {
                    if (card.name.isNotEmpty()) {
                        val clear = stringResource(Res.string.clear_name)
                        RevoIconButton(clear, { update(card.copy(name = "")) }) { tint, size ->
                            Glyph(Res.drawable.ic_x, size, tint)
                        }
                    }
                },
            )
        }
        RevoSettingCard(first = false, last = false) {
            Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 14.dp)) {
                RevoSectionTitle(stringResource(Res.string.card_palette))
                Row(
                    Modifier.fillMaxWidth().selectableGroup().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    swatches.forEachIndexed { index, swatch ->
                        RevoColorDot(
                            color = swatch.color, description = stringResource(swatch.name),
                            onClick = { update(card.copy(swatch = index)) },
                            selected = card.swatch == index, modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                }
            }
        }
        RevoSettingCard(first = false, last = false) {
            RevoSettingRow(stringResource(Res.string.sky), Modifier.heightIn(min = 66.dp)) {
                var expanded by remember { mutableStateOf(false) }
                Box {
                    RevoButton({ expanded = true }, primary = false) {
                        Text(stringResource(card.sky.label))
                        RevoChevronIcon(expanded)
                    }
                    RevoDropdownMenu(expanded, { expanded = false }) {
                        for (sky in Sky.entries) {
                            RevoDropdownMenuItem(
                                text = stringResource(sky.label),
                                selected = sky == card.sky,
                                onClick = {
                                    update(card.copy(sky = sky))
                                    expanded = false
                                },
                            )
                        }
                    }
                }
            }
        }
        RevoSettingCard(first = false) {
            Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
                RevoSectionTitle(stringResource(Res.string.elements))
                FlowRow(
                    Modifier.padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RevoChip(
                        stringResource(Res.string.sun), { update(card.copy(sun = !card.sun)) }, selected = card.sun,
                    )
                    RevoChip(
                        stringResource(Res.string.birds), { update(card.copy(birds = !card.birds)) },
                        selected = card.birds,
                    )
                    RevoChip(
                        stringResource(Res.string.stars), { update(card.copy(stars = !card.stars)) },
                        selected = card.stars,
                    )
                }
            }
        }
    }
}

@Composable
private fun Details(card: Postcard, name: String, onClose: () -> Unit) {
    RevoDialogSurface(onClose, maxWidth = 380.dp) {
        val scroll = rememberScrollState()
        Column(Modifier.verticalFeatherEdge(scroll).verticalScroll(scroll)) {
            Landscape(Modifier.fillMaxWidth().height(150.dp).clip(RevoTheme.current.cardShape), card)
            Spacer(Modifier.height(14.dp))
            Text(name, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            RevoSettingRow(stringResource(Res.string.sky)) { Text(skyName(card)) }
            RevoSettingRow(stringResource(Res.string.card_palette)) {
                val color = swatches[card.swatch]
                Box(Modifier.size(14.dp).background(color.color, CircleShape))
                Spacer(Modifier.width(8.dp))
                Text(color.hex)
            }
            Spacer(Modifier.height(8.dp))
            RevoButton(onClose, Modifier.align(Alignment.End)) { Text(stringResource(Res.string.close)) }
        }
    }
}

@Composable
private fun CollectionPanel(
    visible: Boolean,
    cards: List<Postcard>,
    onClose: () -> Unit,
    onChoose: (Postcard) -> Unit,
) {
    RevoPanel(visible, stringResource(Res.string.collection), stringResource(Res.string.close), onClose) {
        if (cards.isEmpty()) {
            Text(
                stringResource(Res.string.no_cards), Modifier.padding(24.dp),
                color = RevoTheme.colors.subText, fontSize = 14.sp,
            )
        } else {
            var query by remember { mutableStateOf("") }
            val untitled = stringResource(Res.string.untitled)
            val results = cards.filter { it.name.ifBlank { untitled }.contains(query.trim(), ignoreCase = true) }
            RevoSearchBar(
                query, { query = it }, stringResource(Res.string.search_cards), stringResource(Res.string.clear_query),
                Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
            )
            val scroll = rememberLazyListState()
            LaunchedEffect(query) { scroll.scrollToItem(0) }
            Box(Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
                LazyColumn(Modifier.verticalFeatherEdge(scroll, 18.dp), state = scroll) {
                    if (results.isEmpty()) {
                        item {
                            Text(
                                stringResource(Res.string.no_matches), Modifier.padding(22.dp),
                                color = RevoTheme.colors.subText, fontSize = 14.sp,
                            )
                        }
                    }
                    items(results) { card ->
                        Row(
                            Modifier.fillMaxWidth().clickable { onChoose(card) }
                                .padding(horizontal = 20.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Landscape(Modifier.size(76.dp, 52.dp).clip(RoundedCornerShape(RevoTheme.corners.sm)), card)
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    card.name.ifBlank { untitled },
                                    fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(3.dp))
                                RevoBadge(skyName(card))
                            }
                        }
                    }
                }
                RevoTopRightScrollIndicator(scroll)
            }
        }
    }
}

@Composable
private fun Glyph(icon: DrawableResource, size: Dp = 22.dp, tint: Color = LocalContentColor.current) {
    Icon(painterResource(icon), null, Modifier.size(size), tint)
}
