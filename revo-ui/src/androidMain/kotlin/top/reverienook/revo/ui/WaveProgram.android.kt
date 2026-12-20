// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import android.graphics.Bitmap
import android.graphics.RuntimeShader
import android.os.Build
import android.util.Log
import android.view.RoundedCorner
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
internal actual fun waveWindowRadius(): Dp {
    if (Build.VERSION.SDK_INT >= 31) {
        val insets = LocalView.current.rootWindowInsets
        val radius = maxOf(
            insets?.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)?.radius ?: 0,
            insets?.getRoundedCorner(RoundedCorner.POSITION_TOP_RIGHT)?.radius ?: 0,
        )
        if (radius > 0) return (radius / LocalDensity.current.density.coerceAtLeast(1f)).coerceIn(14f, 56f).dp
    }
    return 32.dp
}

internal actual fun ImageBitmap.readableWaveImage(): ImageBitmap {
    val bitmap = asAndroidBitmap()
    if (Build.VERSION.SDK_INT >= 26 && bitmap.config == Bitmap.Config.HARDWARE) {
        return checkNotNull(bitmap.copy(Bitmap.Config.ARGB_8888, false)).asImageBitmap()
    }
    return this
}

internal actual fun waveImage(pixels: IntArray, width: Int, height: Int): ImageBitmap =
    Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888).asImageBitmap()

internal actual fun Canvas.supportsWaveShaders(): Boolean = Build.VERSION.SDK_INT >= 33 &&
    nativeCanvas.isHardwareAccelerated

internal actual fun createWavePipeline(opening: Boolean): WavePipeline? {
    if (Build.VERSION.SDK_INT < 33) return null
    return try {
        WavePipeline(
            AndroidWaveProgram(LENS_SHADER_AGSL),
            if (opening) AndroidWaveProgram(LENS_SHADER_AGSL) else null,
            AndroidWaveProgram(BAND_SHADER_AGSL),
        )
    } catch (e: RuntimeException) {
        Log.w("RevoWave", "AGSL unavailable, using Canvas", e)
        null
    }
}

@RequiresApi(33)
private class AndroidWaveProgram(source: String) : WaveProgram {
    private val shader = RuntimeShader(source)
    private val paint = Paint()

    override fun bind(name: String, image: ImageBitmap) = shader.setInputShader(name, ImageShader(image))
    override fun setFloatUniform(name: String, x: Float) = shader.setFloatUniform(name, x)
    override fun setFloatUniform(name: String, x: Float, y: Float) = shader.setFloatUniform(name, x, y)
    override fun setFloatUniform(name: String, x: Float, y: Float, z: Float, w: Float) =
        shader.setFloatUniform(name, x, y, z, w)

    override fun draw(canvas: Canvas, width: Float, height: Float) {
        paint.shader = shader
        canvas.drawRect(0f, 0f, width, height, paint)
    }
}
