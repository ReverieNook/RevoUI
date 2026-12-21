// SPDX-License-Identifier: GPL-3.0-or-later
package top.lanrhyme.revo.showcase

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import top.lanrhyme.revo.showcase.resources.*
import top.reverienook.revo.ui.*
import kotlin.math.roundToInt

@Composable
internal fun LightGallery(wide: Boolean, feedback: RevoSnackbarHostState, onBlurChange: (Boolean) -> Unit) {
    var sky by rememberSaveable { mutableIntStateOf(1) }
    var halo by rememberSaveable { mutableStateOf(false) }
    var dust by rememberSaveable { mutableStateOf(false) }
    var intensity by rememberSaveable { mutableFloatStateOf(0.68f) }
    var busy by rememberSaveable { mutableStateOf(false) }
    var ready by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val message = stringResource(Res.string.preview_ready)
    val undo = stringResource(Res.string.undo)
    val scenes = listOf(Res.string.day, Res.string.dusk, Res.string.night).map { stringResource(it) }
    val icons = listOf(Res.drawable.ic_sun, Res.drawable.ic_sunset, Res.drawable.ic_moon)
    val scene: @Composable () -> Unit = {
        Title(Res.string.glass_navigation)
        RevoGlassHost(
            Modifier.fillMaxWidth().height(if (wide) 300.dp else 248.dp).clip(RevoTheme.current.cardShape),
            background = { LightScenery(sky, halo, dust, intensity) },
        ) {
            RevoNavigationBar(Modifier.align(Alignment.BottomCenter).padding(14.dp)) {
                scenes.forEachIndexed { index, label ->
                    RevoNavigationBarItem(sky == index, { sky = index }, label) {
                        Icon(painterResource(icons[index]), null, Modifier.size(20.dp))
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        ProgressDemo(intensity, { intensity = it }, busy, { busy = it })
    }
    val controls: @Composable () -> Unit = {
        LightLayers(halo, dust, { a, b -> halo = a; dust = b }, onBlurChange)
        Spacer(Modifier.height(20.dp))
        PreviewFeedback(scenes[sky], intensity, sky, halo, dust, ready) {
            feedback.dismiss()
            ready = !ready
            if (ready) scope.launch {
                if (feedback.showSnackbar(message, undo) == RevoSnackbarResult.ActionPerformed) ready = false
            }
        }
    }
    if (wide) {
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            Column(Modifier.weight(1.1f)) { scene() }
            Column(Modifier.weight(1f)) { controls() }
        }
    } else {
        scene()
        Spacer(Modifier.height(20.dp))
        controls()
    }
}

@Composable
private fun LightLayers(
    halo: Boolean,
    dust: Boolean,
    update: (Boolean, Boolean) -> Unit,
    onBlurChange: (Boolean) -> Unit,
) {
    val state = if (halo == dust) ToggleableState(halo) else ToggleableState.Indeterminate
    val blur = RevoTheme.current.blurEnabled
    val supported = RevoTheme.supportsBlur
    val blurLabel = stringResource(Res.string.blur)
    Title(Res.string.light_layers)
    RevoSettingCard {
        RevoListItem(
            stringResource(Res.string.all_layers),
            Modifier.revoHover().triStateToggleable(state, role = Role.Checkbox) {
                val next = state != ToggleableState.On
                update(next, next)
            },
            leadingContent = { RevoTriStateCheckbox(state, onClick = null) },
        )
        RevoDivider(Modifier.padding(horizontal = 18.dp))
        RevoListItem(
            stringResource(Res.string.halo),
            Modifier.revoHover().toggleable(halo, role = Role.Checkbox) { update(it, dust) },
            leadingContent = { RevoCheckbox(halo, onCheckedChange = null) },
        )
        RevoListItem(
            stringResource(Res.string.dust),
            Modifier.revoHover().toggleable(dust, role = Role.Checkbox) { update(halo, it) },
            leadingContent = { RevoCheckbox(dust, onCheckedChange = null) },
        )
        RevoDivider(Modifier.padding(horizontal = 18.dp))
        RevoListItem(
            blurLabel,
            supportingText = stringResource(if (supported) Res.string.navigation_blur else Res.string.unavailable),
            trailingContent = {
                RevoSwitch(
                    blur && supported, onBlurChange,
                    Modifier.semantics { contentDescription = blurLabel }, enabled = supported,
                )
            },
        )
    }
}

@Composable
private fun ProgressDemo(value: Float, change: (Float) -> Unit, busy: Boolean, onBusyChange: (Boolean) -> Unit) {
    val percent = stringResource(Res.string.progress_value, (value * 100).roundToInt())
    val label = stringResource(Res.string.light_intensity)
    val busyLabel = stringResource(Res.string.indeterminate)
    val progress = if (busy && LocalPageActive.current.value) null else value
    Title(Res.string.progress_indicators)
    RevoSettingCard {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(Modifier.size(74.dp), contentAlignment = Alignment.Center) {
                    RevoCircularProgressIndicator(progress, Modifier.fillMaxSize())
                    if (!busy) Text(percent, color = RevoTheme.colors.accent, fontWeight = FontWeight.SemiBold)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(busyLabel, Modifier.weight(1f), fontSize = 14.sp)
                        RevoSwitch(busy, onBusyChange, Modifier.semantics { contentDescription = busyLabel })
                    }
                    RevoLinearProgressIndicator(progress)
                }
            }
            RevoDivider()
            RevoSlider(value, change, Modifier.fillMaxWidth().semantics { contentDescription = label })
            Text(stringResource(Res.string.intensity_hint), color = RevoTheme.colors.subText, fontSize = 12.sp)
        }
    }
}

@Composable
private fun PreviewFeedback(
    name: String,
    level: Float,
    sky: Int,
    halo: Boolean,
    dust: Boolean,
    ready: Boolean,
    toggle: () -> Unit,
) {
    val loading = stringResource(Res.string.loading)
    Title(Res.string.loading_feedback)
    RevoSettingCard {
        Box(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp).fillMaxWidth().height(116.dp)) {
            if (ready) {
                Box(Modifier.fillMaxSize().clip(RoundedCornerShape(RevoTheme.corners.md))) {
                    LightScenery(sky, halo, dust, level)
                }
            } else {
                RevoSkeleton(Modifier.fillMaxSize(), animate = LocalPageActive.current.value)
            }
        }
        if (ready) {
            RevoListItem(
                name, Modifier.heightIn(min = 86.dp),
                supportingText = stringResource(Res.string.light_value, (level * 100).roundToInt()),
                leadingContent = {
                    val icon = when (sky) {
                        0 -> Res.drawable.ic_sun
                        1 -> Res.drawable.ic_sunset
                        else -> Res.drawable.ic_moon
                    }
                    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                        Icon(painterResource(icon), null, Modifier.size(24.dp))
                    }
                },
                trailingContent = { Icon(painterResource(Res.drawable.ic_check), null, Modifier.size(22.dp)) },
            )
        } else {
            Row(
                Modifier.fillMaxWidth().height(86.dp).padding(horizontal = 18.dp)
                    .semantics { contentDescription = loading },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                RevoSkeleton(Modifier.size(48.dp), CircleShape, animate = LocalPageActive.current.value)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RevoSkeleton(Modifier.fillMaxWidth(0.64f), animate = LocalPageActive.current.value)
                    RevoSkeleton(Modifier.fillMaxWidth(0.42f).height(10.dp), animate = LocalPageActive.current.value)
                }
            }
        }
        RevoButton(
            onClick = toggle,
            modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp).fillMaxWidth(),
        ) {
            Text(
                stringResource(if (ready) Res.string.hide_preview else Res.string.make_preview),
                Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
            )
        }
    }
}
