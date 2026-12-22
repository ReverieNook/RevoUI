// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.asComposeImageBitmap
import androidx.compose.ui.graphics.asComposeShader
import androidx.compose.ui.graphics.skiaShader
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.ImageInfo
import org.jetbrains.skia.RuntimeEffect
import org.jetbrains.skia.RuntimeShaderBuilder

@Composable
internal actual fun waveWindowRadius(): Dp = 32.dp

internal actual fun ImageBitmap.readableWaveImage(): ImageBitmap = this

internal actual fun argbImage(pixels: IntArray, width: Int, height: Int): ImageBitmap {
    val bytes = ByteBuffer.allocate(pixels.size * 4).order(ByteOrder.LITTLE_ENDIAN)
    bytes.asIntBuffer().put(pixels)
    val info = ImageInfo(width, height, ColorType.BGRA_8888, ColorAlphaType.UNPREMUL)
    val bitmap = Bitmap()
    check(bitmap.installPixels(info, bytes.array(), width * 4))
    return bitmap.asComposeImageBitmap()
}

// RuntimeEffects are immutable. Only the builders are scoped to an individual transition.
private val lens by lazy { RuntimeEffect.makeForShader(LENS_SHADER_AGSL) }
private val band by lazy { RuntimeEffect.makeForShader(BAND_SHADER_AGSL) }

internal actual fun Canvas.supportsWaveShaders(): Boolean = true

internal actual fun createWavePipeline(opening: Boolean): WavePipeline? = try {
    val lensEffect = lens
    val bandEffect = band
    WavePipeline(
        DesktopWaveProgram(lensEffect),
        if (opening) DesktopWaveProgram(lensEffect) else null,
        DesktopWaveProgram(bandEffect),
    )
} catch (e: Exception) {
    System.err.println("RevoWave: SkSL unavailable, using Canvas ($e)")
    null
}

private class DesktopWaveProgram(effect: RuntimeEffect) : WaveProgram {
    private val builder = RuntimeShaderBuilder(effect)
    private val paint = Paint()

    override fun bind(name: String, image: ImageBitmap) {
        ImageShader(image).skiaShader.use { builder.child(name, it) }
    }

    override fun setFloatUniform(name: String, x: Float) = builder.uniform(name, x)
    override fun setFloatUniform(name: String, x: Float, y: Float) = builder.uniform(name, x, y)
    override fun setFloatUniform(name: String, x: Float, y: Float, z: Float, w: Float) =
        builder.uniform(name, x, y, z, w)

    override fun draw(canvas: Canvas, width: Float, height: Float) {
        builder.makeShader().use {
            paint.shader = it.asComposeShader()
            canvas.drawRect(0f, 0f, width, height, paint)
            paint.shader = null
        }
    }

    override fun close() = builder.close()
}
