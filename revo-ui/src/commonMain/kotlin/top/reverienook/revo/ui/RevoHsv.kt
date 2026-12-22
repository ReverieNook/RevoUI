// SPDX-License-Identifier: GPL-3.0-or-later
// Geometry adapted from ReveriePaint ui/painting/panels/{ColorComponents,ColorWheelPage}.kt
package top.reverienook.revo.ui

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.max
import kotlin.math.round
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Hue in degrees, saturation and value in 0..1. Keep hue even when the output is gray or black. */
@Immutable
data class RevoHsv(val hue: Float, val saturation: Float, val value: Float) {
    fun toColor(): Color = normalized().let { Color.hsv(it.hue, it.saturation, it.value) }

    internal fun normalized(): RevoHsv {
        if (hue >= 0f && hue < 360f && saturation in 0f..1f && value in 0f..1f) return this
        val degrees = if (hue.isFinite()) hue % 360f else 0f
        return RevoHsv(if (degrees < 0f) (degrees + 360f) % 360f else degrees, saturation.unit(), value.unit())
    }

    companion object {
        /** [fallbackHue] preserves the user's last hue when importing an achromatic color. */
        fun fromColor(color: Color, fallbackHue: Float = 0f): RevoHsv {
            if (color == Color.Unspecified) return RevoHsv(fallbackHue, 0f, 0f).normalized()
            val r = color.red
            val g = color.green
            val b = color.blue
            val v = maxOf(r, g, b)
            val delta = v - minOf(r, g, b)
            if (delta == 0f || v <= 0f) return RevoHsv(fallbackHue, 0f, v).normalized()
            val sector = when (v) {
                r -> (g - b) / delta
                g -> (b - r) / delta + 2f
                else -> (r - g) / delta + 4f
            }
            return RevoHsv(sector * 60f, delta / v, v).normalized()
        }
    }
}

/** Geometry of the saturation and value field inside the hue ring. */
enum class RevoHsvShape { Square, Triangle, Circle }

private fun Float.unit() = if (isFinite()) coerceIn(0f, 1f) else 0f
private val root2 = sqrt(2f)
private val halfRoot3 = sqrt(3f) / 2f

// All coordinates are relative to the center, in units of the inner radius.
internal fun RevoHsv.position(shape: RevoHsvShape): Offset {
    val u = 2f * saturation - 1f
    val w = 1f - 2f * value
    return when (shape) {
        RevoHsvShape.Square -> Offset(u / root2, w / root2)
        RevoHsvShape.Circle -> Offset(u * sqrt(1f - w * w / 2f), w * sqrt(1f - u * u / 2f))
        RevoHsvShape.Triangle -> Offset(
            1.5f * saturation * value - 0.5f,
            (1f - 2f * value + saturation * value) * halfRoot3,
        )
    }
}

internal fun RevoHsvShape.saturationValue(point: Offset): Offset = when (this) {
    RevoHsvShape.Square -> Offset(((1f + point.x * root2) / 2f).unit(), ((1f - point.y * root2) / 2f).unit())
    RevoHsvShape.Triangle -> {
        val chroma = (point.x + 0.5f) / 1.5f
        val white = (1f - chroma - point.y / halfRoot3) / 2f
        val v = (chroma + white).unit()
        Offset(if (v > 0f) (chroma / v).unit() else 0f, v)
    }
    RevoHsvShape.Circle -> {
        val length = max(1f, point.getDistance())
        val x = point.x / length
        val y = point.y / length
        val diff = x * x - y * y
        val u = inverseAxis(x, diff)
        val w = inverseAxis(y, -diff)
        Offset(((u + 1f) / 2f).unit(), ((1f - w) / 2f).unit())
    }
}

private fun inverseAxis(x: Float, diff: Float): Float {
    val twice = 2f * root2 * x
    return (sqrt(max(0f, 2f + twice + diff)) - sqrt(max(0f, 2f - twice + diff))) / 2f
}

internal fun RevoHsv.pick(point: Offset, ring: Boolean, shape: RevoHsvShape, snap: Boolean): RevoHsv {
    if (ring) {
        if (point == Offset.Zero) return this
        val degrees = (atan2(point.y, point.x) * (180f / PI.toFloat()) + 180f) % 360f
        return copy(hue = if (snap) (round(degrees / 60f) * 60f) % 360f else degrees).normalized()
    }
    val (s, v) = shape.saturationValue(point)
    if (snap && shape == RevoHsvShape.Triangle) {
        when {
            (1f - s) * v >= 0.65f -> return RevoHsv(hue, 0f, 1f)
            s * v >= 0.65f -> return RevoHsv(hue, 1f, 1f)
            1f - v >= 0.65f -> return RevoHsv(hue, 0f, 0f)
        }
    } else if (snap) {
        when {
            s <= 0.28f && v >= 0.72f -> return RevoHsv(hue, 0f, 1f)
            s >= 0.72f && v >= 0.72f -> return RevoHsv(hue, 1f, 1f)
            v <= 0.22f -> return RevoHsv(hue, s, 0f)
        }
    }
    return RevoHsv(hue, s, v)
}

private val triangleMask by lazy { makeMask(RevoHsvShape.Triangle) }
private val circleMask by lazy { makeMask(RevoHsvShape.Circle) }

internal fun RevoHsvShape.mask(): ImageBitmap? = when (this) {
    RevoHsvShape.Square -> null
    RevoHsvShape.Triangle -> triangleMask
    RevoHsvShape.Circle -> circleMask
}

// HSV = pure hue * S * V + white * (1 - S) * V. A fixed grayscale overlay with alpha
// 1 - S * V produces that mixture over any hue. No bitmap rebuild while dragging the ring.
private fun makeMask(shape: RevoHsvShape): ImageBitmap {
    val side = 192
    val pixels = IntArray(side * side)
    for (y in 0 until side) for (x in 0 until side) {
        val (s, v) = shape.saturationValue(Offset((2 * x + 1f) / side - 1f, (2 * y + 1f) / side - 1f))
        val alpha = 1f - s * v
        val gray = if (alpha > 0f) ((1f - s) * v / alpha).unit() else 0f
        pixels[y * side + x] = ((alpha * 255).roundToInt() shl 24) or ((gray * 255).roundToInt() * 0x010101)
    }
    return argbImage(pixels, side, side)
}
