// SPDX-License-Identifier: GPL-3.0-or-later
package top.lanrhyme.revo.showcase

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.stringResource
import top.lanrhyme.revo.showcase.resources.*
import top.reverienook.revo.ui.*
import kotlin.math.roundToInt

@Composable
internal fun FloatingPanelSample() {
    val panel = rememberRevoFloatingPanelState(230.dp, 132.dp)
    var selected by rememberSaveable { mutableIntStateOf(0) }
    var opacity by rememberSaveable { mutableFloatStateOf(0.88f) }
    val colors = RevoTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        RevoGlassHost(
            Modifier.fillMaxWidth().height(236.dp).clip(RevoTheme.current.smoothCardShape),
            background = {
                Landscape(Modifier.fillMaxSize(), Postcard("", selected, stars = RevoTheme.current.dark))
            },
        ) {
            RevoFloatingPanel(
                gripDescription = stringResource(
                    if (panel.collapsed) Res.string.floating_expand else Res.string.floating_grip,
                ),
                modifier = Modifier.padding(8.dp),
                state = panel,
                minWidth = 204.dp,
                minHeight = 122.dp,
                resizeDescription = stringResource(Res.string.floating_resize),
                opacity = opacity,
                collapsedContent = {
                    Box(Modifier.revoPanelElement("ink").size(34.dp).background(swatches[selected].color, CircleShape))
                },
            ) {
                Column(
                    Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.SpaceEvenly,
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.revoPanelElement("ink").size(16.dp)
                                .background(swatches[selected].color, CircleShape),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            stringResource(Res.string.card_palette), Modifier.weight(1f), fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold, maxLines = 1,
                        )
                        Caption(stringResource(swatches[selected].name))
                    }
                    Row(
                        Modifier.fillMaxWidth().selectableGroup(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        swatches.forEachIndexed { i, swatch ->
                            RevoColorDot(
                                swatch.color, stringResource(swatch.name), { selected = i },
                                selected = selected == i, size = 30.dp,
                            )
                        }
                    }
                    val label = stringResource(Res.string.floating_opacity)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Caption(label)
                        Text(
                            stringResource(Res.string.progress_value, (opacity * 100).roundToInt()),
                            color = colors.accent, fontSize = 13.sp,
                        )
                    }
                    RevoSlider(
                        opacity, { opacity = it },
                        Modifier.height(24.dp).absolutePadding(right = 16.dp).semantics {
                            contentDescription = label
                        },
                        valueRange = 0.55f..1f,
                    )
                }
            }
        }
        Caption(stringResource(Res.string.floating_hint))
    }
}
