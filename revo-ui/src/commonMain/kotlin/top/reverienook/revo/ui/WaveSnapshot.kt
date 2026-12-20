// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from ReveriePaint ui/components/transition/DistortionWaveShaders.kt
package top.reverienook.revo.ui

import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt

internal expect fun ImageBitmap.readableWaveImage(): ImageBitmap
internal expect fun waveImage(pixels: IntArray, width: Int, height: Int): ImageBitmap

internal class WaveSnapshot(
    val sharp: ImageBitmap,
    val near: ImageBitmap? = null,
    val far: ImageBitmap? = null,
)

internal object SnapshotBlurHelper {
    private const val BLUR_SCALE = 0.22f
    private const val MAX_BLUR_EDGE = 480

    // Called once per captured scene on a worker, never in the draw pass.
    fun prepare(src: ImageBitmap, density: Float, style: DistortionWaveStyle): WaveSnapshot {
        val sw = src.width
        val sh = src.height
        val longEdge = max(sw, sh).toFloat()
        val effectiveScale = (MAX_BLUR_EDGE / longEdge).coerceAtMost(BLUR_SCALE).coerceAtLeast(0.08f)
        val bw = ceil(sw * effectiveScale).toInt().coerceIn(8, MAX_BLUR_EDGE)
        val bh = ceil(sh * effectiveScale).toInt().coerceIn(8, MAX_BLUR_EDGE)

        val downscaled = ImageBitmap(bw, bh)
        Canvas(downscaled).drawImageRect(
            src.readableWaveImage(), IntOffset.Zero, IntSize(sw, sh), IntOffset.Zero, IntSize(bw, bh),
            Paint().apply { filterQuality = FilterQuality.Low },
        )
        val base = IntArray(bw * bh)
        downscaled.readPixels(base)
        val scale = effectiveScale * density.coerceAtLeast(1f)
        val scratch = IntArray(base.size)
        val near = base.copyOf()
        boxBlur3Pass(near, scratch, bw, bh, sigmaToBoxRadius(style.nearBlur * scale))
        boxBlur3Pass(base, scratch, bw, bh, sigmaToBoxRadius(style.blur * scale))
        return WaveSnapshot(src, waveImage(near, bw, bh), waveImage(base, bw, bh))
    }

    private fun sigmaToBoxRadius(sigmaPx: Float): Int {
        if (sigmaPx <= 0.6f) return 1
        val r = ((sqrt((4.0 * sigmaPx * sigmaPx + 1.0)) - 1.0) * 0.5).roundToInt()
        return r.coerceIn(1, 24)
    }

    private fun boxBlur3Pass(pixels: IntArray, tmp: IntArray, w: Int, h: Int, radius: Int) {
        if (radius <= 0 || w <= 1 || h <= 1) return
        repeat(3) {
            blurHorizontal(pixels, tmp, w, h, radius)
            blurVertical(tmp, pixels, w, h, radius)
        }
    }

    private fun blurHorizontal(src: IntArray, dst: IntArray, w: Int, h: Int, radius: Int) {
        val div = radius * 2 + 1
        val maxX = w - 1
        for (y in 0 until h) {
            val row = y * w
            var aSum = 0
            var rSum = 0
            var gSum = 0
            var bSum = 0
            for (k in -radius..radius) {
                val px = src[row + k.coerceIn(0, maxX)]
                aSum += (px ushr 24) and 0xFF
                rSum += (px ushr 16) and 0xFF
                gSum += (px ushr 8) and 0xFF
                bSum += px and 0xFF
            }
            for (x in 0 until w) {
                dst[row + x] =
                    ((aSum / div) shl 24) or
                    ((rSum / div) shl 16) or
                    ((gSum / div) shl 8) or
                    (bSum / div)
                val addIdx = (x + radius + 1).coerceAtMost(maxX)
                val subIdx = (x - radius).coerceAtLeast(0)
                val addPx = src[row + addIdx]
                val subPx = src[row + subIdx]
                aSum += ((addPx ushr 24) and 0xFF) - ((subPx ushr 24) and 0xFF)
                rSum += ((addPx ushr 16) and 0xFF) - ((subPx ushr 16) and 0xFF)
                gSum += ((addPx ushr 8) and 0xFF) - ((subPx ushr 8) and 0xFF)
                bSum += (addPx and 0xFF) - (subPx and 0xFF)
            }
        }
    }

    private fun blurVertical(src: IntArray, dst: IntArray, w: Int, h: Int, radius: Int) {
        val div = radius * 2 + 1
        val maxY = h - 1
        for (x in 0 until w) {
            var aSum = 0
            var rSum = 0
            var gSum = 0
            var bSum = 0
            for (k in -radius..radius) {
                val px = src[k.coerceIn(0, maxY) * w + x]
                aSum += (px ushr 24) and 0xFF
                rSum += (px ushr 16) and 0xFF
                gSum += (px ushr 8) and 0xFF
                bSum += px and 0xFF
            }
            for (y in 0 until h) {
                dst[y * w + x] =
                    ((aSum / div) shl 24) or
                    ((rSum / div) shl 16) or
                    ((gSum / div) shl 8) or
                    (bSum / div)
                val addY = (y + radius + 1).coerceAtMost(maxY)
                val subY = (y - radius).coerceAtLeast(0)
                val addPx = src[addY * w + x]
                val subPx = src[subY * w + x]
                aSum += ((addPx ushr 24) and 0xFF) - ((subPx ushr 24) and 0xFF)
                rSum += ((addPx ushr 16) and 0xFF) - ((subPx ushr 16) and 0xFF)
                gSum += ((addPx ushr 8) and 0xFF) - ((subPx ushr 8) and 0xFF)
                bSum += (addPx and 0xFF) - (subPx and 0xFF)
            }
        }
    }
}
