// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from ReveriePaint model/FloatingWindowClamp.kt
package top.reverienook.revo.ui

import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

/** Width and height describe the glass body, excluding the external grip. */
@Composable
fun rememberRevoFloatingPanelState(
    initialWidth: Dp = 260.dp,
    initialHeight: Dp = 176.dp,
    initiallyCollapsed: Boolean = false,
): RevoFloatingPanelState = rememberSaveable(saver = RevoFloatingPanelState.Saver) {
    RevoFloatingPanelState(initialWidth, initialHeight, initiallyCollapsed)
}

/** Position, preferred body size and collapse state. Use [rememberRevoFloatingPanelState] in composition. */
@Stable
class RevoFloatingPanelState(
    initialWidth: Dp = 260.dp,
    initialHeight: Dp = 176.dp,
    initiallyCollapsed: Boolean = false,
) {
    var collapsed by mutableStateOf(initiallyCollapsed)

    /** Preferred size survives temporary constraints, e.g. a narrow split screen. */
    var size by mutableStateOf(
        DpSize(initialWidth.orDefault(260.dp), initialHeight.orDefault(176.dp)),
    )
        private set

    private var margins by mutableStateOf(DpOffset.Unspecified)
    private var right by mutableStateOf(false)
    private var bottom by mutableStateOf(false)
    private var compactAnchor by mutableStateOf(false)

    /** Return to the initial centered position without changing the preferred size. */
    fun resetPosition() {
        margins = DpOffset.Unspecified
        compactAnchor = false
    }

    // Resolve against the last dragged shape. During a transition only the measured width
    // changes the left edge, so the grip and the collapsed bubble share a top center.
    internal fun origin(bounds: PanelBounds, measured: DpSize): DpOffset {
        val reference = if (compactAnchor && bounds.canCollapse) bounds.bubble else bounds.expanded(size)
        val space = bounds.host - reference
        val inset = margins
        val x = when {
            inset == DpOffset.Unspecified -> space.width / 2
            right -> space.width - inset.x
            else -> inset.x
        }
        val y = when {
            inset == DpOffset.Unspecified -> space.height / 2
            bottom -> space.height - inset.y
            else -> inset.y
        }
        val left = x.coerceIn(0.dp, space.width) + (reference.width - measured.width) / 2
        return bounds.clamp(DpOffset(left, y.coerceIn(0.dp, space.height)), measured)
    }

    internal fun move(bounds: PanelBounds, compact: Boolean, delta: DpOffset) {
        val frame = if (compact) bounds.bubble else bounds.expanded(size)
        capture(bounds.host, frame, bounds.clamp(origin(bounds, frame) + delta, frame), compact)
    }

    // An edge-clamped expansion may shift the grip away from the last bubble position.
    internal fun settleExpanded(bounds: PanelBounds) {
        if (compactAnchor) move(bounds, false, DpOffset.Zero)
    }

    internal fun resize(bounds: PanelBounds, delta: DpOffset) {
        val frame = bounds.expanded(size)
        val at = origin(bounds, frame)
        val width = (frame.width + delta.x)
            .coerceIn(bounds.minimum.width, maxOf(bounds.minimum.width, bounds.host.width - at.x))
        val height = (frame.height + delta.y)
            .coerceIn(bounds.minimum.height, maxOf(bounds.minimum.height, bounds.host.height - at.y))
        size = DpSize(width, (height - bounds.grip).coerceAtLeast(0.dp))
        capture(bounds.host, DpSize(width, height), at, false)
    }

    private fun capture(host: DpSize, frame: DpSize, at: DpOffset, compact: Boolean) {
        val farX = (host.width - frame.width - at.x).coerceAtLeast(0.dp)
        val farY = (host.height - frame.height - at.y).coerceAtLeast(0.dp)
        right = farX < at.x
        bottom = farY < at.y
        margins = DpOffset(minOf(at.x, farX), minOf(at.y, farY))
        compactAnchor = compact
    }

    internal companion object {
        val Saver = listSaver<RevoFloatingPanelState, Any>(
            save = {
                val positioned = it.margins != DpOffset.Unspecified
                listOf(
                    it.size.width.value, it.size.height.value, it.collapsed,
                    it.right, it.bottom, it.compactAnchor,
                    if (positioned) it.margins.x.value else -1f, if (positioned) it.margins.y.value else -1f,
                )
            },
            restore = {
                RevoFloatingPanelState((it[0] as Float).dp, (it[1] as Float).dp, it[2] as Boolean).apply {
                    right = it[3] as Boolean
                    bottom = it[4] as Boolean
                    compactAnchor = it[5] as Boolean
                    val x = it[6] as Float
                    if (x >= 0f) margins = DpOffset(x.dp, (it[7] as Float).dp)
                }
            },
        )
    }
}

private fun Dp.orDefault(fallback: Dp): Dp = if (value.isFinite() && value > 0f) this else fallback

internal val PanelGripHeight = 15.dp

internal class PanelBounds(
    val host: DpSize,
    minWidth: Dp,
    minHeight: Dp,
    val canCollapse: Boolean,
) {
    val grip = minOf(host.height, PanelGripHeight)
    val minimum = DpSize(
        minOf(host.width, maxOf(64.dp, minWidth.orDefault(160.dp))),
        minOf(host.height, minHeight.orDefault(96.dp) + grip),
    )
    fun expanded(preferred: DpSize) = DpSize(
        preferred.width.coerceIn(minimum.width, host.width),
        (preferred.height + grip).coerceIn(minimum.height, host.height),
    )
    val bubble = minOf(46.dp, host.width, host.height).let { DpSize(it, it) }

    fun clamp(at: DpOffset, frame: DpSize) = DpOffset(
        at.x.coerceIn(0.dp, (host.width - frame.width).coerceAtLeast(0.dp)),
        at.y.coerceIn(0.dp, (host.height - frame.height).coerceAtLeast(0.dp)),
    )
}
