// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from ReveriePaint ui/components/ReComponents.kt
package top.reverienook.revo.ui

import kotlin.math.abs
import kotlin.math.pow

/** Track and thumb appearance for RevoQuickSlider. All styles use the same normalized fraction. */
enum class RevoQuickSliderStyle { Classic, PillKnob, PillFill, Capy }

internal const val PillPadding = 3f
internal const val CapyPadding = 1.5f
internal const val CapyThumb = 6.5f

internal fun Float.unitFraction() = if (isFinite()) coerceIn(0f, 1f) else 0f

internal fun knobDiameter(thickness: Float) = (thickness - 6f).coerceAtLeast(12f)

internal val RevoQuickSliderStyle.thumbPadding: Float
    get() = when (this) {
        RevoQuickSliderStyle.PillKnob -> PillPadding
        RevoQuickSliderStyle.Capy -> CapyPadding
        else -> 0f
    }

/** Use the resting thumb for hit testing so stretching never moves the target under the pointer. */
internal fun RevoQuickSliderStyle.dragFraction(
    touchPx: Float,
    lengthPx: Float,
    thicknessDp: Float,
    density: Float,
    reversed: Boolean,
): Float {
    if (lengthPx <= 0f || !lengthPx.isFinite() || !touchPx.isFinite()) return 0f
    val inset = density * when (this) {
        RevoQuickSliderStyle.Classic -> 0f
        RevoQuickSliderStyle.PillKnob -> PillPadding + knobDiameter(thicknessDp) / 2f
        RevoQuickSliderStyle.PillFill -> PillPadding
        RevoQuickSliderStyle.Capy -> CapyPadding + CapyThumb / 2f
    }
    val span = lengthPx - 2f * inset
    val raw = if (span >= 1f) (touchPx - inset) / span else touchPx / lengthPx
    return (if (reversed) 1f - raw else raw).unitFraction()
}

internal fun RevoQuickSliderStyle.fillFraction(
    fraction: Float,
    length: Float,
    thumbLength: Float,
): Float {
    val f = fraction.unitFraction()
    if (this == RevoQuickSliderStyle.Classic || this == RevoQuickSliderStyle.PillFill) return f
    if (length <= 0f || f <= 0.001f) return 0f
    if (f >= 0.999f) return 1f
    val inset = (thumbPadding + thumbLength / 2f).coerceAtMost(length / 2f)
    return ((inset + f * (length - 2f * inset)) / length).unitFraction()
}

internal fun quickDragSpeed(previous: Float, deltaDp: Float, elapsedMillis: Long): Float {
    val dt = elapsedMillis.coerceIn(4L, 64L)
    val velocity = abs(deltaDp) * 1000f / dt
    return maxOf(previous * 0.7f.pow(dt / 16f), ((velocity - 60f) / 45f).coerceIn(0f, 16f))
}

/** Speed in between pointer samples. Keep the same relaxation time at every refresh rate. */
internal fun decayQuickDrag(speed: Float, nanos: Long): Float {
    val next = speed * 0.82f.pow(nanos.coerceAtLeast(0L) / 16_000_000f)
    return if (next >= 0.05f) next else 0f
}
