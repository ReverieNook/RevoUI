// SPDX-License-Identifier: GPL-3.0-or-later
package top.lanrhyme.revo.showcase

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import top.reverienook.revo.ui.RevoMotion
import top.reverienook.revo.ui.RevoSnackbarHostState
import top.reverienook.revo.ui.RevoStyle
import top.reverienook.revo.ui.RevoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class ComponentCatalogTest {
    @Test
    fun catalogEntriesHaveDistinctNamesAndUsableSnippets() {
        val entries = Component.entries
        assertEquals(entries.size, entries.map { it.api }.distinct().size)
        for (entry in entries) {
            assertTrue(entry.api.substringAfterLast('.') in entry.sample, entry.api)
        }
        assertTrue("RevoTopRightScrollIndicator" in Component.ScrollIndicator.relatedApis)
        assertEquals("Modifier.glassBorder", Component.GlassBorder.api)
    }

    @Test
    fun everyPreviewFitsInACompactCard() {
        val selected = mutableStateOf(Component.Button)
        val host = RevoSnackbarHostState()
        var height = 0
        val scene = ImageComposeScene(268, 480) {
            RevoTheme(RevoStyle(blurEnabled = false, motion = RevoMotion.Off)) {
                key(selected.value) {
                    Box(Modifier.fillMaxWidth().onSizeChanged { height = it.height }) {
                        ComponentSample(selected.value, host)
                    }
                }
            }
        }
        try {
            var frame = 0L
            for (entry in Component.entries) {
                selected.value = entry
                height = 0
                repeat(2) { scene.render(++frame * 16_000_000L).close() }
                assertTrue(height in 1..479, "${entry.api} height=$height")
            }
        } finally {
            scene.close()
        }
    }
}
