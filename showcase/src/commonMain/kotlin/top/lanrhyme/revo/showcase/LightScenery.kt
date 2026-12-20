// SPDX-License-Identifier: GPL-3.0-or-later
package top.lanrhyme.revo.showcase

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import top.reverienook.revo.ui.RevoTheme
import top.reverienook.revo.ui.revoGlow
import kotlin.random.Random

/** Layered, translucent ribbons behind the glass dock. All dimensions follow the preview bounds. */
@Composable
internal fun LightScenery(sky: Int, halo: Boolean, dust: Boolean, level: Float) {
    val motion = RevoTheme.motion
    val ink = Color(0xFF151C39)
    val light = Color(0xFFFFF8DE)
    val top by animateColorAsState(
        when (sky) {
            0 -> swatches[5].color
            1 -> lerp(swatches[1].color, ink, 0.46f)
            else -> ink
        },
        motion.colorSpec(), label = "sky",
    )
    val horizon by animateColorAsState(
        when (sky) {
            0 -> lerp(swatches[4].color, light, 0.6f)
            1 -> lerp(swatches[2].color, Color(0xFFFFBA83), 0.58f)
            else -> swatches[0].color
        },
        motion.colorSpec(), label = "horizon",
    )
    val x by animateFloatAsState(
        when (sky) {
            0 -> 0.30f
            1 -> 0.64f
            else -> 0.51f
        },
        motion.enterSpring(), label = "sunlight",
    )
    val glow by animateFloatAsState(if (halo) 1f else 0f, motion.colorSpec(), label = "glow")
    val opacity by animateFloatAsState(if (dust) 1f else 0f, motion.colorSpec(), label = "specks")
    val particles = remember {
        val random = Random(17)
        List(48) { Offset(random.nextFloat(), random.nextFloat() * 0.78f) }
    }
    val source = Offset(x, 0.34f)
    val sun = lerp(horizon, light, 0.68f + 0.32f * level)
    val gradient = Brush.verticalGradient(listOf(top, horizon, top))
    Canvas(
        Modifier.fillMaxSize().background(gradient).revoGlow(sun, glow * level * 0.95f, source),
    ) {
        if (size.minDimension <= 0f) return@Canvas
        val center = Offset(size.width * source.x, size.height * source.y)
        val radius = size.minDimension * 0.115f
        if (glow > 0f) {
            val haloBrush = Brush.radialGradient(
                0f to light, 0.30f to sun, 0.63f to horizon.copy(alpha = 0.6f), 1f to Color.Transparent,
                center = center, radius = radius * 3.3f,
            )
            drawCircle(haloBrush, radius * 3.3f, center, glow * level)
            drawCircle(light, radius * 1.35f, center, glow * level * 0.52f, style = Stroke(radius * 0.014f))
        }
        drawCircle(light, radius, center)
        withTransform({ scale(size.width / 480f, size.height / 300f, Offset.Zero) }) {
            repeat(6) { i ->
                val y = i * 19f
                val wave = Path().apply {
                    moveTo(-10f, 72f + y * 1.52f)
                    cubicTo(108f, 21f + y * 2.96f, 231f, 290f - y * 0.30f, 490f, 88f + y * 1.62f)
                    lineTo(490f, 320f)
                    lineTo(-10f, 320f)
                    close()
                }
                drawPath(
                    wave,
                    Brush.verticalGradient(
                        listOf(
                            lerp(horizon, sun, 0.36f).copy(alpha = 0.45f),
                            lerp(top, ink, 0.22f).copy(alpha = 0.72f),
                            ink.copy(alpha = 0.9f),
                        ),
                        startY = 76f + y, endY = 320f,
                    ),
                )
                if (glow > 0f) {
                    val edge = Brush.horizontalGradient(
                        listOf(sun.copy(alpha = 0.13f), sun, sun.copy(alpha = 0.21f)),
                        startX = i * 41f - 90f, endX = i * 41f + 260f,
                    )
                    drawPath(wave, edge, alpha = level * glow * 0.14f, style = Stroke(11f))
                    drawPath(wave, edge, alpha = (0.24f + 0.76f * level) * glow, style = Stroke(1.2f))
                }
            }
        }
        // Light crossing the lower folds is visible through the frosted navigation bar.
        if (glow > 0f) {
            val lower = Offset(size.width * (1f - x), size.height * 0.88f)
            val spread = radius * 3.9f
            drawCircle(
                Brush.radialGradient(listOf(horizon, Color.Transparent), lower, spread),
                spread, lower, glow * level * 0.88f,
            )
        }
        if (opacity > 0f) particles.forEachIndexed { i, point ->
            val r = radius * (0.022f + (i % 4) * 0.009f)
            val pos = Offset(point.x * size.width, point.y * size.height)
            val alpha = opacity * (0.35f + level * 0.65f)
            drawCircle(light, r * 2.5f, pos, alpha * 0.12f)
            drawCircle(light, r, pos, alpha)
        }
        drawRect(ink, alpha = (1f - level) * (1f - level) * 0.65f)
    }
}
