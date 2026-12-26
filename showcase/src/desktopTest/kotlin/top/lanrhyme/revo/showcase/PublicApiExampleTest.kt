// SPDX-License-Identifier: GPL-3.0-or-later
package top.lanrhyme.revo.showcase

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Density
import top.reverienook.revo.ui.RevoMotion
import top.reverienook.revo.ui.RevoSettingGroup
import top.reverienook.revo.ui.RevoSettingSlider
import top.reverienook.revo.ui.RevoSettingSwitch
import top.reverienook.revo.ui.RevoStyle
import top.reverienook.revo.ui.RevoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// A consumer outside :revo-ui also checks named arguments and omitted defaults, which ABI dumps cannot.
@Composable
private fun BrushSettings(
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    size: Float,
    onSizeChange: (Float) -> Unit,
) {
    RevoSettingGroup(title = "Brush") {
        item(key = "custom") {
            RevoSettingSwitch(title = "Custom size", checked = enabled, onCheckedChange = onEnabledChange)
        }
        if (enabled) {
            item(key = "size") {
                RevoSettingSlider(
                    title = "Size",
                    value = size,
                    valueText = "${size.toInt()} px",
                    onValueChange = onSizeChange,
                    valueRange = 1f..64f,
                )
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
class PublicApiExampleTest {
    @Test
    fun settingsFollowCallerStateAndRestoreTheirOriginalHeight() {
        val custom = mutableStateOf(false)
        val size = mutableStateOf(12f)
        var height = 0
        val scene = ImageComposeScene(320, 480, density = Density(1f)) {
            RevoTheme(style = RevoStyle(motion = RevoMotion.Off)) {
                Box(Modifier.onSizeChanged { height = it.height }) {
                    BrushSettings(custom.value, { custom.value = it }, size.value, { size.value = it })
                }
            }
        }
        try {
            scene.render(0L).close()
            val initial = height
            assertTrue(initial > 0)
            Snapshot.withMutableSnapshot { custom.value = true }
            scene.render(16_000_000L).close()
            assertTrue(height > initial)
            Snapshot.withMutableSnapshot { custom.value = false }
            scene.render(32_000_000L).close()
            assertEquals(initial, height)
        } finally {
            scene.close()
        }
    }
}
