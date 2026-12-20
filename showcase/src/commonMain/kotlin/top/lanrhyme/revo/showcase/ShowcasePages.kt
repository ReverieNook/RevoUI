// SPDX-License-Identifier: GPL-3.0-or-later
package top.lanrhyme.revo.showcase

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics

private val EmptyClip = GenericShape { _, _ -> }

internal val LocalPageActive = staticCompositionLocalOf<State<Boolean>> { mutableStateOf(true) }

/** Keep the four top-level pages measured and their draw layers attached across tab switches. */
@Composable
internal fun ShowcasePages(
    selected: IntState,
    modifier: Modifier,
    content: @Composable (Int) -> Unit,
) {
    val prepared = remember { mutableStateListOf(selected.intValue) }
    val pending by remember(selected) { derivedStateOf { selected.intValue.takeUnless { it in prepared } } }
    pending?.let { tab -> SideEffect { prepared.add(tab) } }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        for (tab in 0..3) {
            if (tab !in prepared) {
                withFrameNanos { }
                if (tab !in prepared) prepared.add(tab)
            }
        }
    }
    Box(modifier.clipToBounds()) {
        for (tab in 0..3) {
            if (tab !in prepared && tab != pending) continue
            key(tab) {
                val active = remember(selected) { derivedStateOf { selected.intValue == tab } }
                CompositionLocalProvider(LocalPageActive provides active) {
                    Box(
                        Modifier.matchParentSize()
                            .focusProperties { onEnter = { if (!active.value) cancelFocusChange() } }
                            .focusGroup()
                            .semantics { if (!active.value) hideFromAccessibility() }
                            .graphicsLayer {
                                // An empty clip excludes hidden controls from hit testing. Keep the transform
                                // fixed so Compose never recalculates the bounds of every descendant on a switch.
                                val visible = active.value
                                clip = !visible
                                shape = if (visible) RectangleShape else EmptyClip
                                alpha = if (visible) 1f else 0f
                            },
                    ) { content(tab) }
                }
            }
        }
    }
}
