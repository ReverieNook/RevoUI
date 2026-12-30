// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.animation.core.FloatSpringSpec
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.coroutines.coroutineContext
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Common ancestor for a source and newly inserted destinations in the same Compose window.
 * The destination is measured in its final layout and drawn once, above intermediate clips.
 * The host owns all in-flight state. A removed item, missing match or disabled motion never
 * delays an action or replays an old flight when a list item scrolls back into view.
 */
@Composable
fun RevoFlightHost(
    modifier: Modifier = Modifier,
    content: @Composable RevoFlightScope.() -> Unit,
) {
    val motion = RevoTheme.motion
    val coroutineScope = rememberCoroutineScope()
    val flights = remember(coroutineScope) { RevoFlightScope(coroutineScope) }
    SideEffect { flights.motion = motion }
    Box(
        modifier.onGloballyPositioned { flights.host = it }.drawWithContent {
            drawContent()
            // The host and target must drop their overlay in the same draw, including when
            // a nested layer has already returned to drawing its own content.
            if (motion != RevoMotion.Off) flights.draw(this)
        },
    ) { flights.content() }
}

/** A single launch site with independently keyed destinations inside [RevoFlightHost]. */
@Stable
class RevoFlightScope internal constructor(
    private val scope: CoroutineScope,
) {
    internal var host: LayoutCoordinates? = null
    internal var motion = RevoMotion.Off
        set(value) {
            field = value
            if (value == RevoMotion.Off && active.isNotEmpty()) {
                for (flight in active) flight.done = true
                active.clear()
            }
        }
    private var source: LayoutCoordinates? = null
    private val active = mutableStateListOf<Flight>()

    /** Use this for a replacement hint. Keep real input and actions enabled during a flight. */
    val sourceClear: Boolean get() = active.none { it.coveringSource }

    /** Mark one launch site. Align its top left with the equivalent part of the destination. */
    fun Modifier.flightSource(): Modifier = onGloballyPositioned { source = it }

    /**
     * Capture the current source immediately before inserting an item with a new, stable [key].
     * Unmatched launches expire after the next layout opportunity.
     */
    fun launchFlight(key: Any) {
        if (motion == RevoMotion.Off || active.any { it.key == key }) return
        if ((scope.coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f) <= 0f) return
        val bounds = boundsOf(source) ?: return
        val flight = Flight(key, bounds)
        // Invalidate the host before layout, including when a clipped list owns a separate layer.
        active.add(flight)
        scope.launch {
            repeat(2) { withFrameNanos { } }
            if (flight.layer == null) {
                flight.done = true
                active.remove(flight)
            }
        }
    }

    /** Attach to the newly composed item, outside its decoration and inside any placement offset. */
    @Composable
    fun Modifier.flightTarget(key: Any): Modifier {
        val flight = remember(this@RevoFlightScope, key) {
            active.firstOrNull { it.key == key && it.layer == null }
        } ?: return this
        val speed = RevoTheme.motion
        if (flight.done || speed == RevoMotion.Off) return this
        val layer = rememberGraphicsLayer()
        val clearance = with(LocalDensity.current) { 4.dp.toPx() }
        DisposableEffect(flight) {
            flight.layer = layer
            onDispose {
                active.remove(flight)
                flight.layer = null
                flight.done = true
            }
        }
        LaunchedEffect(flight, speed) {
            flight.travel(speed, clearance)
            flight.done = true
        }
        return onGloballyPositioned { flight.target = boundsOf(it) }.drawWithContent {
            if (flight.target == null) drawContent()
            else layer.record { this@drawWithContent.drawContent() }
        }
    }

    internal fun draw(canvas: DrawScope) = with(canvas) {
        for (i in active.indices) {
            val flight = active[i]
            val layer = flight.layer ?: continue
            if (flight.target == null) continue
            val at = flight.position
            translate(at.x, at.y) { drawLayer(layer) }
        }
    }

    private fun boundsOf(child: LayoutCoordinates?): Rect? {
        val root = host ?: return null
        if (!root.isAttached || child == null || !child.isAttached) return null
        if (root.findRootCoordinates() !== child.findRootCoordinates()) return null
        if (root.localBoundingBoxOf(child, clipBounds = true).isEmpty) return null
        val bounds = root.localBoundingBoxOf(child, clipBounds = false)
        return bounds.takeIf { it.isFinite && !it.isEmpty }
    }
}

private class Flight(val key: Any, private val origin: Rect) {
    var layer: GraphicsLayer? = null
    var coveringSource by mutableStateOf(true)
        private set
    var target by mutableStateOf<Rect?>(null)
    private var left by mutableFloatStateOf(origin.left)
    private var top by mutableFloatStateOf(origin.top)
    val position get() = Offset(left, top)
    private var velocity = Offset.Zero
    var done by mutableStateOf(false)

    // Sample both axes against the latest layout. A second insertion can move a live destination.
    // Reuse the current velocity on each step so a relayout never restarts the entrance.
    suspend fun travel(motion: RevoMotion, clearance: Float) {
        val horizontal = FloatSpringSpec(1f, motion.spatialStiffness(360))
        val vertical = FloatSpringSpec(1f, motion.spatialStiffness(255))
        val factor = coroutineContext[MotionDurationScale]
        val minWait = motion.staggerDelay(80) * 1_000_000L
        val exclusion = origin.inflate(clearance)
        var elapsed = 0L
        var previous = withFrameNanos { it }
        var anchor = position
        var initialVelocity = velocity
        var destination = target?.topLeft ?: return
        var segmentStart = 0L
        do {
            val settled = withFrameNanos { now ->
                val speed = factor?.scaleFactor ?: 1f
                val end = target ?: return@withFrameNanos true
                if (!speed.isFinite() || speed <= 0f) return@withFrameNanos true
                if (destination != end.topLeft) {
                    val delta = end.topLeft - destination
                    // Ride a smoothly scrolling list. Applying another spring to animated placement
                    // makes the outgoing row lag behind and collide with the next arrival.
                    val step = end.minDimension * 0.5f
                    if (abs(delta.x) <= step && abs(delta.y) <= step) {
                        anchor += delta
                    } else {
                        // A discrete insertion or reflow gets a new target with continuous velocity.
                        anchor = position
                        initialVelocity = velocity
                        segmentStart = elapsed
                    }
                    destination = end.topLeft
                }
                elapsed += ((now - previous) / speed).toLong().coerceAtLeast(0)
                previous = now
                val t = elapsed - segmentStart
                left = horizontal.getValueFromNanos(t, anchor.x, end.left, initialVelocity.x)
                top = vertical.getValueFromNanos(t, anchor.y, end.top, initialVelocity.y)
                velocity = Offset(
                    horizontal.getVelocityFromNanos(t, anchor.x, end.left, initialVelocity.x),
                    vertical.getVelocityFromNanos(t, anchor.y, end.top, initialVelocity.y),
                )
                if (coveringSource && elapsed >= minWait &&
                    (top + end.height <= exclusion.top || top >= exclusion.bottom ||
                        left + end.width <= exclusion.left || left >= exclusion.right)
                ) {
                    coveringSource = false
                }
                // Bound the lifetime even if the parent is scrolling continuously.
                (abs(left - end.left) < 0.5f && abs(top - end.top) < 0.5f) || elapsed >= 1_200_000_000L
            }
        } while (!settled)
    }
}
