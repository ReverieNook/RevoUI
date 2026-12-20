// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from ReveriePaint ui/components/transition/DistortionWaveShaders.kt
package top.reverienook.revo.ui

import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap

internal interface WaveProgram {
    fun bind(name: String, image: ImageBitmap)
    fun setFloatUniform(name: String, x: Float)
    fun setFloatUniform(name: String, x: Float, y: Float)
    fun setFloatUniform(name: String, x: Float, y: Float, z: Float, w: Float)
    fun draw(canvas: Canvas, width: Float, height: Float)
    fun close() {}
}

internal expect fun createWavePipeline(opening: Boolean): WavePipeline?
internal expect fun Canvas.supportsWaveShaders(): Boolean

/** Each side owns its uniforms and textures so a deferred draw never sees the other side's inputs. */
internal class WavePipeline(
    private val outgoingLens: WaveProgram,
    private val incomingLens: WaveProgram?,
    private val bandShader: WaveProgram,
) {
    private val lumpsScratch = FloatArray(WaveRim.COUNT * 3)
    private var boundOutgoing: WaveSnapshot? = null
    private var boundIncoming: WaveSnapshot? = null

    fun draw(
        canvas: Canvas,
        density: Float,
        sizeDp: WaveSize,
        front: WaveFront,
        style: DistortionWaveStyle,
        packed: FloatArray,
        outgoing: WaveSnapshot,
        incoming: WaveSnapshot?,
    ) {
        if (!front.hasCleared) {
            if (front.launched && !front.reversing && incoming != null && incomingLens != null) {
                drawLens(canvas, density, sizeDp, front, style, incoming, incomingLens, SIDE_FORWARD_INCOMING)
            }
            val side = if (front.reversing) SIDE_RETURN_OUTGOING else SIDE_FORWARD_OUTGOING
            drawLens(canvas, density, sizeDp, front, style, outgoing, outgoingLens, side)
        }
        drawBand(canvas, density, sizeDp, front, style, packed)
    }

    private fun drawLens(
        canvas: Canvas,
        density: Float,
        sizeDp: WaveSize,
        front: WaveFront,
        style: DistortionWaveStyle,
        pyramid: WaveSnapshot,
        s: WaveProgram,
        sideMode: Float,
    ) {
        val sharp = pyramid.sharp
        val near = pyramid.near ?: sharp
        val far = pyramid.far ?: near
        val isOutgoing = s === outgoingLens
        val bound = if (isOutgoing) boundOutgoing else boundIncoming
        if (bound !== pyramid) {
            s.bind("uSharp", sharp)
            s.bind("uNear", near)
            s.bind("uFar", far)
            if (isOutgoing) boundOutgoing = pyramid else boundIncoming = pyramid
        }
        val invW = 1f / sizeDp.width.coerceAtLeast(1f)
        val invH = 1f / sizeDp.height.coerceAtLeast(1f)
        s.setFloatUniform("uSize", sizeDp.width, sizeDp.height)
        s.setFloatUniform("uDensity", density.coerceAtLeast(0.5f))
        s.setFloatUniform("uSharpScale", sharp.width * invW, sharp.height * invH)
        s.setFloatUniform("uNearScale", near.width * invW, near.height * invH)
        s.setFloatUniform("uFarScale", far.width * invW, far.height * invH)
        s.setFloatUniform("uFront", front.originX, front.originY, front.radius, front.cardCornerRadius)
        s.setFloatUniform("uBox", front.boxHalfX, front.boxHalfY, front.holdRelease, front.outgoingCoverMul)
        s.setFloatUniform("uCard", front.cardCenterX, front.cardCenterY, front.cardHalfX, front.cardHalfY)
        s.setFloatUniform("uShape", front.time, front.swell, front.energy, front.gravity)
        s.setFloatUniform("uLens", style.amplitude, style.lensWidth, style.aberration, sideMode)
        s.setFloatUniform(
            "uBlur",
            style.blur,
            style.nearBlur,
            style.blurAhead,
            style.blurBehind,
        )
        s.setFloatUniform("uFlags", if (front.launched) 1f else 0f, if (pyramid.near != null) 1f else 0f)

        s.draw(canvas, sizeDp.width * density, sizeDp.height * density)
    }

    private fun drawBand(
        canvas: Canvas,
        density: Float,
        sizeDp: WaveSize,
        front: WaveFront,
        style: DistortionWaveStyle,
        packed: FloatArray,
    ) {
        if (front.glow <= 0.0005f && front.rim <= 0.0005f) return
        WaveRim.computeLumps(
            out = lumpsScratch,
            time = front.time,
            size = sizeDp,
            cornerRadius = style.cornerRadius,
            pulse = style.rimPulse,
        )

        val s = bandShader
        s.setFloatUniform("uSize", sizeDp.width, sizeDp.height)
        s.setFloatUniform("uDensity", density.coerceAtLeast(0.5f))
        s.setFloatUniform("uFront", front.originX, front.originY, front.radius, front.cardCornerRadius)
        s.setFloatUniform("uBox", front.boxHalfX, front.boxHalfY, front.holdRelease, 0f)
        s.setFloatUniform("uCard", front.cardCenterX, front.cardCenterY, front.cardHalfX, front.cardHalfY)
        s.setFloatUniform("uShape", front.time, front.swell, style.lead, style.tail)
        s.setFloatUniform("uGlow", front.glow, front.rim, front.clearRadius, front.hairClearRadius)
        s.setFloatUniform("uRimA", style.strength, style.rimWidth, style.rimSoftness, style.cornerRadius)
        s.setFloatUniform("uRimB", style.rimUnevenness, style.rimPulse, style.hairlineWidth, style.hairlineOpacity)
        s.setFloatUniform("uRimC", style.hairlineWhite, packed[40], 0f, 0f)

        s.setFloatUniform("uP0", packed[0], packed[1], packed[2], 0f)
        s.setFloatUniform("uP1", packed[4], packed[5], packed[6], 0f)
        s.setFloatUniform("uP2", packed[8], packed[9], packed[10], 0f)
        s.setFloatUniform("uP3", packed[12], packed[13], packed[14], 0f)
        s.setFloatUniform("uP4", packed[16], packed[17], packed[18], 0f)
        s.setFloatUniform("uP5", packed[20], packed[21], packed[22], 0f)
        s.setFloatUniform("uP6", packed[24], packed[25], packed[26], 0f)
        s.setFloatUniform("uP7", packed[28], packed[29], packed[30], 0f)
        s.setFloatUniform("uAhead", packed[32], packed[33], packed[34], 0f)
        s.setFloatUniform("uBehind", packed[36], packed[37], packed[38], 0f)

        s.setFloatUniform("uL0", lumpsScratch[0], lumpsScratch[1], lumpsScratch[2], 0f)
        s.setFloatUniform("uL1", lumpsScratch[3], lumpsScratch[4], lumpsScratch[5], 0f)
        s.setFloatUniform("uL2", lumpsScratch[6], lumpsScratch[7], lumpsScratch[8], 0f)
        s.setFloatUniform("uL3", lumpsScratch[9], lumpsScratch[10], lumpsScratch[11], 0f)
        s.setFloatUniform("uL4", lumpsScratch[12], lumpsScratch[13], lumpsScratch[14], 0f)
        s.setFloatUniform("uL5", lumpsScratch[15], lumpsScratch[16], lumpsScratch[17], 0f)
        s.setFloatUniform("uL6", lumpsScratch[18], lumpsScratch[19], lumpsScratch[20], 0f)

        s.draw(canvas, sizeDp.width * density, sizeDp.height * density)
    }

    fun close() {
        outgoingLens.close()
        incomingLens?.close()
        bandShader.close()
    }

    private companion object {
        const val SIDE_FORWARD_OUTGOING = 1f
        const val SIDE_FORWARD_INCOMING = -1f
        const val SIDE_RETURN_OUTGOING = -2f
    }
}
