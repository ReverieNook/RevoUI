// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class AdaptiveSettingTest {
    @Test
    fun onlyWideActionsWrapBelowTheLabelWhenSpaceRunsOut() {
        for (direction in LayoutDirection.entries) {
            for (scale in listOf(1f, 2f)) {
                var icon = Rect.Zero
                var action = Rect.Zero
                var toggle = Rect.Zero
                var secondIcon = Rect.Zero
                val scene = ImageComposeScene(320, 600, Density(1f, scale)) {
                    CompositionLocalProvider(LocalLayoutDirection provides direction) {
                        RevoTheme(RevoStyle(motion = RevoMotion.Off)) {
                            Column {
                                RevoSettingItem("Pressure", icon = {
                                    Box(Modifier.size(22.dp).onGloballyPositioned { icon = it.boundsInRoot() })
                                }) {
                                    Box(
                                        Modifier.size(120.dp, 32.dp).onGloballyPositioned { action = it.boundsInRoot() },
                                    )
                                }
                                RevoSettingItem("Pressure", icon = {
                                    Box(Modifier.size(22.dp).onGloballyPositioned { secondIcon = it.boundsInRoot() })
                                }) {
                                    Box(Modifier.size(48.dp, 24.dp).onGloballyPositioned { toggle = it.boundsInRoot() })
                                }
                            }
                        }
                    }
                }
                try {
                    scene.render().close()
                    if (scale == 1f) assertEquals(icon.center.y, action.center.y, 1f)
                    else assertTrue(action.top > icon.bottom)
                    assertEquals(secondIcon.center.y, toggle.center.y, 1f)
                    if (direction == LayoutDirection.Ltr) assertEquals(302f, action.right)
                    else assertEquals(18f, action.left)
                } finally {
                    scene.close()
                }
            }
        }
    }

    @Test
    fun keypadAndSegmentLabelsGainHeightOnlyAtLargeScales() {
        for (scale in listOf(1f, 1.35f, 2f)) {
            var pad = 0
            var segments = 0
            val scene = ImageComposeScene(320, 500, Density(1f, scale)) {
                RevoTheme(RevoStyle(motion = RevoMotion.Off)) {
                    Column {
                        RevoSegmentedBar(listOf("Ink", "Pen"), 0, {}, Modifier.onSizeChanged { segments = it.height })
                        RevoNumberInput(
                            "26", {}, {}, RevoNumberInputLabels("Delete", "Clear", "Cancel", "OK", "Left", "Right"),
                            Modifier.onSizeChanged { pad = it.height },
                        )
                    }
                }
            }
            try {
                scene.render().close()
                if (scale < 1.5f) {
                    assertEquals(218, pad)
                    assertEquals(38, segments)
                } else {
                    assertTrue(pad >= 5 * 48 + 8)
                    assertTrue(segments >= 46)
                }
            } finally {
                scene.close()
            }
        }
    }
}
