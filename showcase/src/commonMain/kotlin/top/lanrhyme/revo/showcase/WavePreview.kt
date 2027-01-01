// SPDX-License-Identifier: GPL-3.0-or-later
package top.lanrhyme.revo.showcase

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import top.lanrhyme.revo.showcase.resources.Res
import top.lanrhyme.revo.showcase.resources.close
import top.lanrhyme.revo.showcase.resources.ic_x
import top.reverienook.revo.ui.RevoIconButton
import top.reverienook.revo.ui.RevoTheme
import top.reverienook.revo.ui.RevoWaveReveal

internal class WavePreview {
    var visible by mutableStateOf(false)
        private set
    var source: Rect? = null
        private set
    var card = Postcard("")
        private set

    fun open(bounds: Rect, scene: Postcard) {
        source = bounds
        card = scene
        visible = true
    }

    // Retain the card and its bounds until the return wave has taken its snapshot.
    fun close() {
        visible = false
    }
}

@Composable
internal fun WavePreviewHost(preview: WavePreview, content: @Composable BoxWithConstraintsScope.() -> Unit) {
    RevoWaveReveal(
        visible = preview.visible,
        modifier = Modifier.fillMaxSize(),
        sourceBounds = preview.source,
        retainBackground = true,
        background = {
            BoxWithConstraints(
                Modifier.fillMaxSize().background(RevoTheme.colors.bg)
                    .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout)),
                contentAlignment = Alignment.TopCenter,
                content = content,
            )
        },
    ) {
        val focus = remember { FocusRequester() }
        val close = stringResource(Res.string.close)
        LaunchedEffect(Unit) { focus.requestFocus() }
        Box(
            Modifier.fillMaxSize().focusRequester(focus).onPreviewKeyEvent {
                if (it.key == Key.Escape && it.type == KeyEventType.KeyDown) {
                    preview.close()
                    true
                } else false
            }.clickable(onClickLabel = close, onClick = preview::close),
        ) {
            Landscape(Modifier.fillMaxSize(), preview.card)
            Box(Modifier.align(Alignment.TopEnd).safeDrawingPadding().padding(16.dp)) {
                RevoIconButton(
                    close, preview::close, Modifier.background(RevoTheme.colors.panel.copy(alpha = 0.9f), CircleShape),
                ) { tint, size ->
                    Icon(painterResource(Res.drawable.ic_x), null, Modifier.size(size), tint)
                }
            }
        }
    }
}
