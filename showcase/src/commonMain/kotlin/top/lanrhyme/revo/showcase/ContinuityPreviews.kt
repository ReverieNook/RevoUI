// SPDX-License-Identifier: GPL-3.0-or-later
package top.lanrhyme.revo.showcase

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import top.lanrhyme.revo.showcase.resources.*
import top.reverienook.revo.ui.*

@Composable
internal fun FlightItemPreview(first: Int, swap: () -> Unit) {
    val names = options()
    val action = stringResource(Res.string.flight_item_swap)
    val shape = RevoSmoothCornerShape(RevoTheme.corners.md)
    RevoGlassHost(
        Modifier.fillMaxWidth().height(128.dp).clip(shape),
        background = { Landscape(Modifier.fillMaxSize(), sceneCard(1)) },
    ) {
        RevoFlightHost(Modifier.align(Alignment.Center).widthIn(max = 480.dp)) {
            Row(Modifier.fillMaxWidth()) {
                repeat(2) { slot ->
                    val id = if (slot == 0) first else 1 - first
                    Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                        RevoGlassSurface(
                            Modifier.clip(CircleShape).revoHover(shape = CircleShape)
                                .clickable(onClickLabel = action, role = Role.Button, onClick = swap),
                            shape = CircleShape,
                        ) {
                            key(id) {
                                RevoAvatar(
                                    names[id * 2], size = if (slot == 0) 56.dp else 40.dp,
                                    modifier = Modifier.padding(9.dp).flightItem(id, slot, DemoFlightMillis, 28.dp),
                                ) {
                                    Landscape(Modifier.fillMaxSize(), sceneCard(id * 2))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun PageWeightPreview(pager: PagerState, select: (Int) -> Unit) {
    val names = options()
    val animate = RevoTheme.motion != RevoMotion.Off

    @Composable
    fun Preview(modifier: Modifier) {
        RevoCarousel(pager, modifier) { page ->
            Landscape(Modifier.fillMaxSize().clip(RevoTheme.current.smoothCardShape), sceneCard(page))
        }
    }

    @Composable
    fun Pages(modifier: Modifier) {
        RevoSettingGroup(modifier = modifier.selectableGroup()) {
            names.forEachIndexed { index, label ->
                page(index, pager) {
                    val selected = index == pager.currentPage
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp).revoHover()
                            .selectable(selected, role = Role.RadioButton) { select(index) }
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Landscape(Modifier.size(38.dp).graphicsLayer {
                            val weight = if (animate) pager.revoPageWeight(index) else if (selected) 1f else 0f
                            scaleX = 0.70f + weight * 0.30f
                            scaleY = scaleX
                            alpha = 0.54f + weight * 0.46f
                        }.clip(CircleShape), sceneCard(index))
                        Text(label, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        RevoRadioButton(selected, onClick = null)
                    }
                }
            }
        }
    }

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth >= 392.dp) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Preview(Modifier.weight(1.2f).height(150.dp))
                Pages(Modifier.weight(1f))
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Preview(Modifier.height(98.dp))
                Pages(Modifier.fillMaxWidth())
            }
        }
    }
}
