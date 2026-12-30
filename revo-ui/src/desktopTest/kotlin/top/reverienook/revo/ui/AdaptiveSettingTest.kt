// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
    fun wideActionWrapsInVerticalScrollAndStaysInlineInHorizontalScroll() {
        for (vertical in listOf(true, false)) {
            var title = Rect.Zero
            var action = Rect.Zero
            val scene = ImageComposeScene(180, 160, Density(1f)) {
                val scroll = rememberScrollState()
                Box(if (vertical) Modifier.verticalScroll(scroll) else Modifier.horizontalScroll(scroll)) {
                    AdaptiveActionRow(
                        labelLength = 8,
                        trailing = {
                            Box(Modifier.size(120.dp, 84.dp).onGloballyPositioned { action = it.boundsInRoot() })
                        },
                    ) {
                        Box(Modifier.size(40.dp, 24.dp).onGloballyPositioned { title = it.boundsInRoot() })
                    }
                }
            }
            try {
                scene.render().close()
                assertEquals(40f, title.width)
                assertEquals(120f, action.width)
                if (vertical) assertEquals(title.bottom + 6f, action.top)
                else assertEquals(title.right + 12f, action.left)
            } finally {
                scene.close()
            }
        }
    }

    @Test
    fun wideActionsStackInsideScrollingContainersAtLargeFontScale() {
        val actions = Array(3) { Rect.Zero }
        val rows = Array(3) { Rect.Zero }
        val scene = ImageComposeScene(720, 1560, Density(2.25f, 1.3f)) {
            RevoTheme(RevoStyle(motion = RevoMotion.Off)) {
                Column(Modifier.width(288.dp).verticalScroll(rememberScrollState())) {
                    for (i in actions.indices) {
                        val row = Modifier.onGloballyPositioned { rows[i] = it.boundsInRoot() }
                        val button = Modifier.size(206.dp, 32.dp).onGloballyPositioned {
                            actions[i] = it.boundsInRoot()
                        }
                        when (i) {
                            0 -> RevoSettingItem("Preview motion", row) { Box(button) }
                            1 -> RevoBanner("Send across containers", row, trailing = { Box(button) })
                            else -> RevoSnackbar("Changes applied", row) { Box(button) }
                        }
                    }
                }
            }
        }
        try {
            scene.render().close()
            for (i in actions.indices) {
                assertTrue(actions[i].center.y > rows[i].center.y)
                assertTrue(actions[i].bottom <= rows[i].bottom)
                assertEquals(464f, actions[i].width)
            }
        } finally {
            scene.close()
        }
    }

    @Test
    fun horizontalScrollLeavesTheLabelWidthUnbounded() {
        var width = 0
        val scene = ImageComposeScene(268, 120) {
            RevoTheme {
                Box(Modifier.horizontalScroll(rememberScrollState())) {
                    AdaptiveActionRow(8, { Box(Modifier.size(70.dp, 36.dp)) }) {
                        Box(Modifier.size(212.dp, 32.dp).onSizeChanged { width = it.width })
                    }
                }
            }
        }
        try {
            scene.render().close()
            assertEquals(212, width)
        } finally {
            scene.close()
        }
    }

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
    fun noticesMoveWideActionsBelowTheTextWhenWidthOrFontScaleRequiresIt() {
        for (direction in LayoutDirection.entries) {
            for (scale in listOf(1f, 1.4f)) {
                val widths = listOf(280, 248, 184)
                val bounds = Array(widths.size * 2) { Rect.Zero }
                val actions = Array(bounds.size) { Rect.Zero }
                val scene = ImageComposeScene(280, 1200, Density(1f, scale)) {
                    RevoTheme(RevoStyle(motion = RevoMotion.Off)) {
                        CompositionLocalProvider(LocalLayoutDirection provides direction) {
                            Column {
                                for (i in bounds.indices) {
                                    val slot = Modifier.width(widths[i / 2].dp)
                                        .onGloballyPositioned { bounds[i] = it.boundsInRoot() }
                                    val action = Modifier.size(128.dp, 36.dp)
                                        .onGloballyPositioned { actions[i] = it.boundsInRoot() }
                                    if (i % 2 == 0) {
                                        RevoSnackbar("File saved", slot) { Box(action) }
                                    } else {
                                        RevoBanner("File saved", slot, "Local copy", trailing = { Box(action) })
                                    }
                                }
                            }
                        }
                    }
                }
                try {
                    scene.render().close()
                    for (i in bounds.indices) {
                        val width = widths[i / 2]
                        val stacked = width == 184 || (width == 248 && scale > 1f)
                        val action = actions[i]
                        assertEquals(128f, action.width)
                        assertEquals(36f, action.height)
                        if (stacked) assertTrue(action.center.y > bounds[i].center.y + 10f)
                        else assertEquals(bounds[i].center.y, action.center.y, 1f)
                        val end = if (direction == LayoutDirection.Ltr) bounds[i].right - action.right
                        else action.left - bounds[i].left
                        assertEquals(if (i % 2 == 0) 10f else 4f, end)
                    }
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
