// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class WaveRenderingTest {
    private val style = DistortionWaveStyle.StudioNormal
    private val size = WaveSize(320f, 180f)
    private val palette = DistortionWavePalette.fromMorandiAccent(WaveRgb(0.5f, 0.6f, 0.8f), false)
    private val width = size.width.toInt()
    private val height = size.height.toInt()

    @Test
    fun twoBlurLevelsPreserveTheSharpSourceAndSoftenAnEdge() {
        val pixels = IntArray(width * height) { if (it % width < width / 2) Black else White }
        val snapshot = SnapshotBlurHelper.prepare(waveImage(pixels, width, height), 1f, style)
        fun transitionWidth(image: ImageBitmap): Int {
            val row = IntArray(image.width)
            image.readPixels(row, height = 1)
            return row.count { (it and 255) in 1..254 }
        }
        assertEquals(0, transitionWidth(snapshot.sharp))
        val near = transitionWidth(assertNotNull(snapshot.near))
        val far = transitionWidth(assertNotNull(snapshot.far))
        assertTrue(near in 1 until far)
    }

    @Test
    fun skiaPipelineShowsOldSceneThenRevealsNewSceneAndClearsTheRim() {
        val pipeline = assertNotNull(createWavePipeline(opening = true))
        fun solid(color: Int) = SnapshotBlurHelper.prepare(
            waveImage(IntArray(width * height) { color }, width, height), 1f, style,
        )
        val outgoing = solid(Black)
        val incoming = solid(White)
        fun render(front: WaveFront): IntArray {
            val target = ImageBitmap(width, height)
            Canvas(target).drawImage(incoming.sharp, Offset.Zero, Paint())
            val pixels = IntArray(width * height)
            pipeline.draw(Canvas(target), 1f, size, front, style, palette.packOklab(), outgoing, incoming)
            target.readPixels(pixels)
            return pixels
        }
        try {
            val held = render(WaveFront.gathering(0f, null, size, style))
            assertEquals(Black, held[width * height / 2 + width / 2])
            val sweep = render(WaveFront.sweeping(0.09f, style.anticipation, null, size, style))
            assertTrue(sweep.any { it != White && it != Black })
            assertTrue((sweep[width * height / 2 + width / 2] and 255) > (sweep[0] and 255))
            val end = render(WaveFront.sweeping(style.postLaunchDuration, style.anticipation, null, size, style))
            assertTrue(end.all { it == White })
        } finally {
            pipeline.close()
        }
    }

    private companion object {
        const val Black = -0x1000000
        const val White = -1
    }
}
