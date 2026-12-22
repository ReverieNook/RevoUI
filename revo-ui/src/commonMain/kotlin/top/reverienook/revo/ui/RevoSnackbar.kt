// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.snap
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Outcome returned by [RevoSnackbarHostState.showSnackbar] after dismissal or an action. */
enum class RevoSnackbarResult { Dismissed, ActionPerformed }

internal class SnackbarEntry(val message: String, val actionLabel: String?, val durationMillis: Long) {
    val result = CompletableDeferred<RevoSnackbarResult>()
    fun dismiss() = result.complete(RevoSnackbarResult.Dismissed)
}

/** One host per state. Requests are queued in order and removed when their calling coroutine is cancelled. */
@Stable
class RevoSnackbarHostState {
    private val queue = Mutex()
    internal var current by mutableStateOf<SnackbarEntry?>(null)
        private set

    suspend fun showSnackbar(
        message: String,
        actionLabel: String? = null,
        durationMillis: Long = if (actionLabel == null) 4000 else 8000,
    ): RevoSnackbarResult = queue.withLock {
        val entry = SnackbarEntry(message, actionLabel, durationMillis.coerceAtLeast(0L))
        current = entry
        try {
            entry.result.await()
        } finally {
            current = null
        }
    }

    fun dismiss() {
        current?.dismiss()
    }
}

/** Displays the queue and handles timeouts. Mount one host per [state] while requests are active. */
@Composable
fun RevoSnackbarHost(state: RevoSnackbarHostState, modifier: Modifier = Modifier) {
    val entry = state.current
    val accessibility = LocalAccessibilityManager.current
    val motion = RevoTheme.motion
    LaunchedEffect(entry) {
        if (entry == null) return@LaunchedEffect
        val timeout = accessibility?.calculateRecommendedTimeoutMillis(
            entry.durationMillis, containsText = true, containsControls = entry.actionLabel != null,
        ) ?: entry.durationMillis
        delay(timeout)
        entry.dismiss()
    }
    AnimatedContent(
        targetState = entry,
        modifier = modifier,
        contentAlignment = Alignment.BottomCenter,
        transitionSpec = {
            val origin = TransformOrigin(0.5f, 1f)
            (motion.popupEnterTransition(origin) togetherWith motion.popupExitTransition(origin))
                .using(SizeTransform(clip = false) { _, _ -> snap() })
        },
        label = "snackbar",
    ) { item ->
        if (item != null) {
            RevoSnackbar(
                item.message,
                Modifier.semantics {
                    liveRegion = LiveRegionMode.Polite
                    dismiss { item.dismiss() }
                },
                action = item.actionLabel?.let { label ->
                    @Composable {
                        RevoTextButton({ item.result.complete(RevoSnackbarResult.ActionPerformed) }) {
                            Text(label)
                        }
                    }
                },
            )
        }
    }
}

/** Snackbar content for custom hosts. The caller controls duration and dismissal. */
@Composable
fun RevoSnackbar(
    message: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    val shape = RoundedCornerShape(RevoTheme.corners.panel)
    RevoGlassCard(modifier.widthIn(max = 460.dp).shadow(8.dp, shape), RevoGlass.Popup, shape) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 52.dp)
                .padding(start = 18.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(message, Modifier.weight(1f), fontSize = 14.sp, lineHeight = 19.sp)
            action?.invoke()
        }
    }
}
