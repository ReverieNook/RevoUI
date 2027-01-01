// SPDX-License-Identifier: GPL-3.0-or-later
package top.lanrhyme.revo.showcase

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import top.lanrhyme.revo.showcase.resources.*
import top.reverienook.revo.ui.*
import kotlin.math.roundToInt

private data class Scene(
    val title: StringResource,
    val swatch: Int,
    val brightness: Int,
    val sky: Sky,
)

private val scenes = listOf(
    Scene(Res.string.scene_amber, 3, 82, Sky.Dusk),
    Scene(Res.string.scene_sage, 4, 74, Sky.Day),
    Scene(Res.string.scene_lagoon, 5, 96, Sky.Day),
    Scene(Res.string.scene_rose, 2, 61, Sky.Dusk),
    Scene(Res.string.scene_blue, 0, 43, Sky.Night),
    Scene(Res.string.scene_violet, 1, 28, Sky.Night),
)

@Composable
internal fun SceneGallery(wide: Boolean, glass: RevoGlass, selectedColor: Int?, onApply: (Int) -> Unit) {
    var starred by rememberSaveable { mutableStateOf(emptyList<Int>()) }
    var onlyStars by rememberSaveable { mutableStateOf(false) }
    var lower by rememberSaveable { mutableIntStateOf(0) }
    var upper by rememberSaveable { mutableIntStateOf(100) }
    val results = scenes.filter { (!onlyStars || it.swatch in starred) && it.brightness in lower..upper }
    val pager = rememberPagerState { results.size }
    val index = pager.currentPage.coerceIn(0, results.lastIndex.coerceAtLeast(0))
    val scope = rememberCoroutineScope()
    val motion = RevoTheme.motion
    val navigate: (Int) -> Unit = { page -> scope.launch { pager.revoScrollToPage(page, motion) } }
    val reset = {
        lower = 0
        upper = 100
    }

    val preview: @Composable () -> Unit = {
        Title(Res.string.scene_carousel)
        if (results.isEmpty()) {
            val noStars = onlyStars && starred.isEmpty()
            RevoEmptyState(
                stringResource(if (noStars) Res.string.scene_empty_star else Res.string.scene_unmatched),
                Modifier.heightIn(min = if (wide) 396.dp else 242.dp)
                    .clip(RevoTheme.current.smoothCardShape).background(RevoTheme.colors.panel),
                description = stringResource(if (noStars) Res.string.scene_star_hint else Res.string.scene_empty_hint),
                icon = {
                    val icon = if (noStars) Res.drawable.ic_star else Res.drawable.ic_image
                    Icon(painterResource(icon), null)
                },
                action = {
                    RevoTextButton({
                        if (noStars) onlyStars = false
                        reset()
                    }, primary = true) {
                        Text(stringResource(if (noStars) Res.string.scene_browse else Res.string.scene_reset))
                    }
                },
            )
        } else {
            RevoCarousel(pager, Modifier.height(if (wide) 426.dp else 260.dp), key = { results[it].swatch }) { page ->
                val scene = results[page]
                val name = stringResource(scene.title)
                RevoMediaCard(
                    title = name,
                    modifier = Modifier.fillMaxSize(),
                    subtitle = stringResource(
                        Res.string.card_caption, stringResource(swatches[scene.swatch].name),
                        stringResource(Res.string.progress_value, scene.brightness),
                    ),
                    glass = glass,
                    trailing = {
                        RevoIconToggleButton(
                            description = stringResource(Res.string.scene_star, name),
                            checked = scene.swatch in starred,
                            onCheckedChange = { checked ->
                                starred = if (checked) starred + scene.swatch else starred - scene.swatch
                            },
                        ) { Icon(painterResource(Res.drawable.ic_star), null, Modifier.size(22.dp)) }
                    },
                ) { SceneArt(scene) }
            }
            if (results.size > 1) SceneControls(pager, index, results.size, navigate)
            else Spacer(Modifier.height(14.dp))
            val swatch = results[index].swatch
            val color = swatches[swatch]
            val applied = selectedColor == swatch
            RevoSettingCard {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(Modifier.size(24.dp).background(color.color, CircleShape))
                    Text(color.hex, Modifier.weight(1f), color = RevoTheme.colors.subText, fontSize = 13.sp)
                    val label = if (applied) Res.string.scene_applied else Res.string.scene_apply
                    val action = stringResource(label, stringResource(color.name))
                    if (applied) {
                        RevoBadge(action, icon = { Icon(painterResource(Res.drawable.ic_check), null) })
                    } else {
                        RevoTextButton({ onApply(swatch) }, primary = true) { Text(action) }
                    }
                }
            }
        }
    }

    val controls: @Composable () -> Unit = {
        Title(Res.string.scene_filter)
        RevoSettingCard {
            RevoTabRow(
                listOf(
                    stringResource(Res.string.scene_all, scenes.size),
                    stringResource(Res.string.scene_starred, starred.size),
                ),
                selectedIndex = if (onlyStars) 1 else 0, onSelect = { onlyStars = it == 1 },
            )
            Row(
                Modifier.fillMaxWidth().padding(start = 18.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(Res.string.scene_brightness), Modifier.weight(1f),
                    fontSize = 14.sp, fontWeight = FontWeight.Medium,
                )
                Text(
                    stringResource(Res.string.scene_range, lower, upper), color = RevoTheme.colors.accent,
                    fontWeight = FontWeight.SemiBold, fontSize = 13.sp,
                )
                RevoIconButton(
                    stringResource(Res.string.scene_reset), reset, enabled = lower != 0 || upper != 100,
                ) { tint, size -> Icon(painterResource(Res.drawable.ic_rotate_ccw), null, Modifier.size(size), tint) }
            }
            RevoRangeSlider(
                lower.toFloat()..upper.toFloat(),
                onValueChange = {
                    lower = it.start.roundToInt()
                    upper = it.endInclusive.roundToInt()
                },
                modifier = Modifier.padding(horizontal = 14.dp).padding(bottom = 10.dp),
                valueRange = 0f..100f,
            )
        }
        RevoSettingGroup(stringResource(Res.string.scene_matches, results.size), Modifier.selectableGroup()) {
            results.forEachIndexed { i, scene ->
                page(i, pager, key = scene.swatch) {
                    RevoListItem(
                        stringResource(scene.title),
                        modifier = Modifier.revoHover().selectable(i == index, role = Role.RadioButton) { navigate(i) },
                        leadingContent = {
                            Box(Modifier.size(66.dp, 42.dp).graphicsLayer {
                                val weight = if (motion == RevoMotion.Off) 1f else pager.revoPageWeight(i)
                                scaleX = 0.92f + 0.08f * weight
                                scaleY = scaleX
                            }.clip(RevoSmoothCornerShape(RevoTheme.corners.sm))) {
                                SceneArt(scene)
                            }
                        },
                        trailingContent = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                if (scene.swatch in starred) {
                                    Icon(painterResource(Res.drawable.ic_star), null, Modifier.size(16.dp))
                                }
                                Text(
                                    stringResource(Res.string.progress_value, scene.brightness),
                                    fontSize = 13.sp, color = RevoTheme.colors.subText,
                                )
                                RevoRadioButton(i == index, onClick = null)
                            }
                        },
                    )
                }
            }
        }
    }
    if (wide) {
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            Column(Modifier.weight(1.1f)) { preview() }
            Column(Modifier.weight(1f)) { controls() }
        }
    } else {
        preview()
        Spacer(Modifier.height(20.dp))
        controls()
    }
}

@Composable
private fun SceneControls(pager: PagerState, index: Int, count: Int, navigate: (Int) -> Unit) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Row(
        Modifier.fillMaxWidth().height(64.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        @Composable
        fun Arrow(next: Boolean) {
            val page = if (next) index + 1 else index - 1
            val label = stringResource(if (next) Res.string.scene_next else Res.string.scene_previous)
            RevoIconButton(label, { navigate(page) }, enabled = page in 0 until count) { tint, size ->
                Icon(
                    painterResource(Res.drawable.ic_arrow_left), null,
                    Modifier.size(size).rotate(if (next != rtl) 180f else 0f), tint,
                )
            }
        }
        Arrow(false)
        RevoPageIndicator(pager)
        Arrow(true)
    }
}

@Composable
private fun SceneArt(scene: Scene) {
    val light = scene.brightness / 100f
    val night = scene.sky == Sky.Night
    val card = Postcard("", scene.swatch, scene.sky, stars = night, birds = !night)
    Landscape(Modifier.fillMaxSize(), card)
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = (1f - light) * 0.22f)))
}
