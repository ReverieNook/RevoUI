// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from ReveriePaint ui/components/transition/DistortionWaveHost.kt
package top.reverienook.revo.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsContext
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalGraphicsContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
internal expect fun waveWindowRadius(): Dp

private val WaveCenter = Offset(0.5f, 0.5f)

internal fun Size.waveOrigin(origin: Offset): Offset {
    val point = if (origin.isSpecified && origin.x.isFinite() && origin.y.isFinite()) origin else WaveCenter
    return Offset(width * point.x.coerceIn(0f, 1f), height * point.y.coerceIn(0f, 1f))
}

internal fun WaveSize.sourceRect(origin: Offset, bounds: Rect?, density: Float): WaveRect {
    if (bounds != null && bounds.isFinite && !bounds.isEmpty) {
        return WaveRect(bounds.left, bounds.top, bounds.right, bounds.bottom).scaleBy(1f / density)
    }
    val center = Size(width, height).waveOrigin(origin)
    val half = defaultWaveSourceRect(this).width / 2f
    return WaveRect(center.x - half, center.y - half, center.x + half, center.y + half)
}

/**
 * Switch between two opaque scenes of the same size. The initial scene is shown immediately.
 * [sourceBounds] is the launching card in local pixels. Otherwise [origin] is a fraction of this
 * container, measured from its top left. [cornerRadius] aligns the trailing light with its edge.
 *
 * By default only the active scene is composed. [retainBackground] keeps an expensive background
 * measured but unplaced while covered. Pause its ongoing effects when using this option.
 * The host captures its own Compose drawing during a switch, never the surrounding window.
 */
@Composable
fun RevoWaveReveal(
    visible: Boolean,
    modifier: Modifier = Modifier,
    origin: Offset = WaveCenter,
    color: Color = RevoTheme.colors.accent,
    sourceBounds: Rect? = null,
    cornerRadius: Dp = Dp.Unspecified,
    retainBackground: Boolean = false,
    background: @Composable BoxScope.() -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    val theme = RevoTheme.current
    val density = LocalDensity.current.density
    val radius = if (cornerRadius.value.isFinite()) cornerRadius else waveWindowRadius()
    val accent = if (color == Color.Unspecified) RevoTheme.colors.accent else color
    val graphics = LocalGraphicsContext.current
    val stage = remember { WaveStage() }
    var viewport by remember { mutableStateOf(IntSize.Zero) }
    var shown by remember { mutableStateOf(visible) }

    LaunchedEffect(visible, theme.motion, density, viewport, graphics) {
        if (shown == visible) return@LaunchedEffect
        val speed = coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
        if (theme.motion == RevoMotion.Off || speed <= 0f || viewport.width < 16 || viewport.height < 16) {
            shown = visible
            return@LaunchedEffect
        }
        val size = WaveSize(viewport.width / density, viewport.height / density)
        val source = size.sourceRect(origin, sourceBounds, density)
        val style = DistortionWaveStyle.forSpeed(theme.motion, radius.value)
        val palette = DistortionWavePalette.fromMorandiAccent(
            WaveRgb(accent.red, accent.green, accent.blue), theme.dark,
        )
        val old = stage.capture(graphics)
        if (old != null) {
            val pipeline = if (stage.hardware) createWavePipeline(visible) else null
            val overlay = WaveOverlay(old, visible, size, source, style, palette, pipeline)
            stage.overlay = overlay
            shown = visible
            try {
                overlay.play(density, speed) { stage.capture(graphics) }
            } finally {
                if (stage.overlay === overlay) stage.overlay = null
                pipeline?.close()
            }
        } else {
            shown = visible
        }
    }

    Box(modifier.clipToBounds().onSizeChanged { viewport = it }.drawWithContent { stage.draw(this) }) {
        if (retainBackground) {
            // Avoid rebuilding the gallery and replaying its entrances on the first return frame.
            Box(
                Modifier.layout { measurable, constraints ->
                    val child = measurable.measure(constraints)
                    layout(child.width, child.height) {
                        if (!shown) child.place(0, 0)
                    }
                },
                content = background,
            )
        } else if (!shown) {
            background()
        }
        if (shown) content()
        // Release input as soon as the wave clears the screen, even while the rim is fading.
        val blocked by remember { derivedStateOf { stage.overlay?.blocksTouches == true } }
        if (blocked) {
            Box(Modifier.matchParentSize().pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) awaitPointerEvent().changes.forEach { it.consume() }
                }
            })
        }
    }
}

// Record only the requested frame. The old image stays above the new scene while it is captured.
private class WaveStage {
    private class Capture(val layer: GraphicsLayer) {
        val ready = CompletableDeferred<Unit>()
    }

    private var pending by mutableStateOf<Capture?>(null)
    var overlay by mutableStateOf<WaveOverlay?>(null)
    var hardware = false

    fun draw(scope: ContentDrawScope): Unit = with(scope) {
        val request = pending
        if (request != null && !request.ready.isCompleted) {
            hardware = drawContext.canvas.supportsWaveShaders()
            request.layer.record { scope.drawContent() }
            drawLayer(request.layer)
            request.ready.complete(Unit)
        } else {
            drawContent()
        }
        overlay?.draw(this)
    }

    suspend fun capture(graphics: GraphicsContext): ImageBitmap? {
        val request = Capture(graphics.createGraphicsLayer())
        pending = request
        return try {
            withTimeoutOrNull(750L) {
                request.ready.await()
                request.layer.toImageBitmap()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            println("RevoWave capture unavailable: $e")
            null
        } finally {
            if (pending === request) pending = null
            graphics.releaseGraphicsLayer(request.layer)
        }
    }
}

private class WaveOverlay(
    image: ImageBitmap,
    private val opening: Boolean,
    private val size: WaveSize,
    private val source: WaveRect,
    private val style: DistortionWaveStyle,
    private val palette: DistortionWavePalette,
    private val pipeline: WavePipeline?,
) {
    private var outgoing = WaveSnapshot(image)
    private var incoming: WaveSnapshot? = null
    private var front by mutableStateOf<WaveFront?>(null)
    private val packed = palette.packOklab()
    private val clip = Path()
    private val positions = FloatArray(2)
    private val particles = List(if (opening) style.particleCount else min(40, style.particleCount)) {
        WaveParticle(it, style)
    }

    val blocksTouches: Boolean get() = !opening || front?.hasCleared != true

    suspend fun play(density: Float, durationScale: Float, capture: suspend () -> ImageBitmap?) = coroutineScope {
        val old = if (pipeline != null) async(Dispatchers.Default) { prepare(outgoing.sharp, density) } else null
        val target = if (opening && pipeline != null) async {
            val image = capture() ?: return@async null
            withContext(Dispatchers.Default) { prepare(image, density) }
        } else null
        var elapsed = 0f
        if (opening) {
            // Slow captures extend the breathing phase, never skip ahead into the sweep.
            val start = withFrameNanos { it }
            do {
                val now = withFrameNanos { it }
                elapsed = (now - start) / 1_000_000_000f / durationScale
                front = WaveFront.gathering(elapsed, source, size, style)
            } while (elapsed < style.anticipation || old?.isActive == true || target?.isActive == true)
        }
        old?.await()?.let { outgoing = it }
        incoming = target?.await()
        if (opening) {
            drive(style.postLaunchDuration) {
                WaveFront.sweeping(it, elapsed, source, size, style)
            }
        } else {
            drive(style.returnDuration) { WaveFront.returning(it / style.returnDuration, source, size, style) }
        }
    }

    private fun prepare(image: ImageBitmap, density: Float) = try {
        SnapshotBlurHelper.prepare(image, density, style)
    } catch (e: Exception) {
        println("RevoWave blur unavailable: $e")
        WaveSnapshot(image)
    }

    private suspend fun drive(seconds: Float, atTime: (Float) -> WaveFront) {
        val duration = (seconds * 1000f).roundToInt()
        animate(0f, seconds, animationSpec = tween(duration, easing = LinearEasing)) { time, _ ->
            front = atTime(time)
        }
    }

    fun draw(scope: DrawScope) = with(scope) {
        val frame = front
        val canvas = drawContext.canvas
        if (frame == null) {
            drawImage(outgoing.sharp)
            return@with
        }
        if (pipeline != null && canvas.supportsWaveShaders()) {
            pipeline.draw(canvas, density, this@WaveOverlay.size, frame, style, packed, outgoing, incoming)
        } else {
            drawFallbackWaveFrame(size.width, size.height, density, frame, style, palette, outgoing, clip)
        }
        drawWaveParticles(particles, frame, density, positions)
    }
}
