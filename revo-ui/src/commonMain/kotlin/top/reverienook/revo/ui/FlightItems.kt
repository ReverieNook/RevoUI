// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.animation.core.FloatSpringSpec
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.GraphicsContext
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** The host owns the layer so an item can change parents without releasing its backing store. */
internal class FlightItems(
    private val scope: CoroutineScope,
    private val graphics: GraphicsContext,
    private val invalidate: () -> Unit,
) {
    private val items = mutableMapOf<Any, Item>()
    private val active = mutableListOf<Item>()
    private var frames: Job? = null
    private val scale get() = scope.coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f

    @Composable
    fun attach(modifier: Modifier, host: RevoFlightScope, key: Any, slot: Any, period: Int, arc: Float): Modifier {
        val motion = RevoTheme.motion
        if (motion == RevoMotion.Off || period <= 0) return modifier
        val spring = remember(motion, period) { FloatSpringSpec(1f, motion.spatialStiffness(period)) }
        val token = remember { Any() }
        return modifier.then(ItemLayer(this, key, token)).onGloballyPositioned { coordinates ->
            val item = items[key] ?: return@onGloballyPositioned
            if (item.owner?.token !== token) return@onGloballyPositioned
            val bounds = host.boundsOf(coordinates)
            val previous = item.bounds
            val from = item.slot
            val transfer = from != slot
            item.slot = slot
            item.bounds = bounds
            item.contentSize = coordinates.size
            if (previous == null || bounds == null || !scale.isFinite() || scale <= 0f) {
                finish(item)
            } else if ((transfer && previous != bounds) || item.flight != null) {
                val flight = item.flight ?: Travel(previous, bounds, arc, from).also {
                    item.flight = it
                    active.add(item)
                }
                flight.aim(bounds, spring, slot)
                if (transfer) {
                    item.refresh()
                    invalidate()
                }
                runFrames()
            }
        }
    }

    private fun attach(key: Any, owner: ItemNode) {
        val item = items.getOrPut(key) { Item(graphics.createGraphicsLayer()) }
        item.owner = owner
        if (item.flight != null) invalidate()
    }

    private fun detach(key: Any, owner: ItemNode) {
        val item = items[key] ?: return
        if (item.owner !== owner) return
        item.owner = null
        if (item.flight != null) invalidate()
        scope.launch {
            // The other parent can subcompose during this same layout pass.
            withFrameNanos { }
            if (item.owner == null && items[key] === item) {
                finish(item)
                items.remove(key)
                graphics.releaseGraphicsLayer(item.layer)
            }
        }
    }

    private data class ItemLayer(val host: FlightItems, val key: Any, val token: Any) :
        ModifierNodeElement<ItemNode>() {
        override fun create() = ItemNode(this)
        override fun update(node: ItemNode) = node.update(this)
        override fun InspectorInfo.inspectableProperties() {
            name = "flightItem"
            properties["key"] = key
        }
    }

    // Invalidate the cached destination and overlay together on both handoffs. A draw
    // observation alone can be delivered a frame later than a sibling's clipped layer.
    private class ItemNode(private var binding: ItemLayer) : Modifier.Node(), DrawModifierNode {
        val token get() = binding.token

        override fun onAttach() = binding.host.attach(binding.key, this)
        override fun onDetach() = binding.host.detach(binding.key, this)

        fun update(next: ItemLayer) {
            if (isAttached) binding.host.detach(binding.key, this)
            binding = next
            if (isAttached) binding.host.attach(binding.key, this)
        }

        override fun ContentDrawScope.draw() {
            val item = binding.host.items[binding.key]
            if (item == null || item.owner !== this@ItemNode) return drawContent()
            // A clipped Android child can record *after* its host's display list. Keep one
            // recorded layer across the exchange, including the last frame before takeoff.
            item.layer.record { this@draw.drawContent() }
            if (item.flight == null) drawLayer(item.layer)
        }
    }

    private fun runFrames() {
        if (frames?.isActive == true) return
        frames = scope.launch {
            var previous = withFrameNanos { it }
            while (active.isNotEmpty()) {
                withFrameNanos { now ->
                    val speed = scale
                    val delta = frameDelta(now - previous, speed)
                    previous = now
                    for (i in active.lastIndex downTo 0) {
                        val item = active[i]
                        if (speed <= 0f || !speed.isFinite() || item.flight?.step(delta) != true) {
                            item.flight = null
                            item.refresh()
                            active.removeAt(i)
                        }
                    }
                    invalidate()
                }
            }
        }
    }

    private fun finish(item: Item) {
        if (item.flight == null) return
        item.flight = null
        item.refresh()
        active.remove(item)
        invalidate()
    }

    fun stop() {
        frames?.cancel()
        for (item in active) {
            item.flight = null
            item.refresh()
        }
        active.clear()
    }

    fun dispose() {
        frames?.cancel()
        active.clear()
        for (item in items.values) graphics.releaseGraphicsLayer(item.layer)
        items.clear()
    }

    fun draw(canvas: DrawScope) = with(canvas) {
        for (i in active.indices) {
            val item = active[i]
            if (item.owner == null) continue
            val flight = item.flight ?: continue
            // The destination's layer may still report the previous size until Android
            // records that child later in this frame. Its new layout is already measured.
            val content = item.contentSize
            if (content.width <= 0 || content.height <= 0) continue
            withTransform({
                translate(flight.left, flight.top)
                scale(flight.width.position / content.width, flight.height.position / content.height, Offset.Zero)
            }) { drawLayer(item.layer) }
        }
    }

    private class Item(val layer: GraphicsLayer) {
        var slot: Any? = null
        var bounds: Rect? = null
        var contentSize = IntSize.Zero
        var owner: ItemNode? = null
        var flight: Travel? = null

        fun refresh() {
            owner?.let { if (it.isAttached) it.invalidateDraw() }
        }
    }

    // The four axes keep their screen position and velocity when a move is reversed or redirected.
    private class Travel(origin: Rect, goal: Rect, heightPx: Float, private val originSlot: Any?) {
        private val x = RevoSpringAxis(0.1f).apply { position = origin.left }
        private val y = RevoSpringAxis(0.1f).apply { position = origin.top }
        val width = RevoSpringAxis(0.1f).apply { position = origin.width }
        val height = RevoSpringAxis(0.1f).apply { position = origin.height }
        private lateinit var spring: FloatSpringSpec
        private val progress = RevoSpringAxis(0.0001f)
        private val arc: Offset
        private val bend: Float get() = 4f * progress.position * (1f - progress.position)
        val left get() = x.position + arc.x * bend
        val top get() = y.position + arc.y * bend

        init {
            val delta = goal.center - origin.center
            val length = delta.getDistance()
            val ratio = if (length > 0f) (heightPx / length).coerceIn(-0.25f, 0.25f) else 0f
            arc = Offset(delta.y, -delta.x) * ratio
        }

        fun aim(rect: Rect, spec: FloatSpringSpec, slot: Any) {
            x.target = rect.left
            y.target = rect.top
            width.target = rect.width
            height.target = rect.height
            // Retrace the same side on reversal. Flipping the normal mid-flight would throw
            // the item across the path, and a timer would let a late reversal cut the corner.
            progress.target = if (slot == originSlot) 0f else 1f
            spring = spec
        }

        fun step(dt: Long): Boolean {
            val curved = (arc.x != 0f || arc.y != 0f) && progress.step(spring, dt)
            val moving = x.step(spring, dt) or y.step(spring, dt) or
                width.step(spring, dt) or height.step(spring, dt)
            return moving || curved
        }
    }
}
