// SPDX-License-Identifier: GPL-3.0-or-later
package top.lanrhyme.revo.showcase

import androidx.compose.animation.animateColorAsState
import androidx.compose.runtime.getValue
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import top.reverienook.revo.ui.RevoTheme
import kotlin.random.Random

@Composable
internal fun RevoMark() {
    val primary = MaterialTheme.colorScheme.primary
    val ink = MaterialTheme.colorScheme.onPrimary
    Canvas(Modifier.size(40.dp).background(primary, RoundedCornerShape(12.dp))) {
        withTransform({ scale(size.width / 48f, size.height / 48f, Offset.Zero) }) {
            drawPath(
                Path().apply {
                    moveTo(7f, 29f)
                    cubicTo(12f, 28f, 15f, 11f, 25f, 11f)
                    quadraticTo(31f, 11f, 35f, 18f)
                    cubicTo(23f, 11f, 19f, 37f, 7f, 29f)
                },
                ink.copy(alpha = 0.72f),
            )
            drawPath(
                Path().apply {
                    moveTo(13f, 34f)
                    cubicTo(25f, 33f, 28f, 14f, 41f, 21f)
                    cubicTo(33f, 21f, 26f, 44f, 13f, 34f)
                },
                ink,
            )
        }
    }
}

@Composable
internal fun ResetGlyph() {
    val color = MaterialTheme.colorScheme.primary
    Canvas(Modifier.size(18.dp)) {
        val line = 1.7.dp.toPx()
        val r = size.width * 0.36f
        drawArc(
            color, -135f, 300f, false, center - Offset(r, r), Size(r * 2, r * 2),
            style = Stroke(line, cap = StrokeCap.Round),
        )
        val tip = center - Offset(r, r * 0.56f)
        drawLine(color, tip, tip + Offset(r * 0.6f, 0f), line, StrokeCap.Round)
        drawLine(color, tip, tip - Offset(0f, r * 0.6f), line, StrokeCap.Round)
    }
}

internal fun sunCenter(height: Int): Offset = Offset(0.67f, 0.50f - height * 0.0029f)

internal fun sceneCard(index: Int): Postcard = when (index) {
    0 -> Postcard("", sky = Sky.Day)
    1 -> Postcard("", 3, Sky.Dusk)
    else -> Postcard("", 1, Sky.Night, birds = false)
}

/** Deterministic scenery makes palette changes easy to compare across window sizes. */
@Composable
internal fun Landscape(modifier: Modifier, card: Postcard? = null) {
    val style = RevoTheme.current
    val seed = when {
        card != null -> swatches[card.swatch].color
        style.followWallpaper -> RevoTheme.colors.accent
        else -> style.accent
    }
    val accent by animateColorAsState(seed, style.motion.colorSpec(), label = "Landscape")
    val dark = when (card?.sky) {
        null, Sky.Auto -> style.dark
        Sky.Night -> true
        else -> false
    }
    val dusk = card?.sky == Sky.Dusk
    val ink = Color(0xFF11182C)
    val horizon = when {
        dark -> lerp(accent, ink, 0.30f)
        dusk -> Color(0xFFFFB68C)
        else -> Color(0xFFFFE4CC)
    }
    val sky = if (dark) lerp(accent, ink, 0.84f) else lerp(accent, Color.White, 0.18f)
    val light = if (dark) Color(0xFFFFF3D5) else Color(0xFFFFF9EA)

    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val water = h * 0.68f
        drawRect(Brush.verticalGradient(listOf(sky, horizon), endY = water))
        val random = Random(42)
        if (card?.stars ?: dark) repeat(52) {
            drawCircle(
                Color.White.copy(alpha = 0.25f + 0.6f * random.nextFloat()),
                (if (dark) 0.9.dp else 1.8.dp).toPx() * random.nextFloat(),
                Offset(random.nextFloat() * w, random.nextFloat() * water),
            )
        }

        val origin = sunCenter(card?.sunHeight ?: 50)
        val sun = Offset(origin.x * w, origin.y * h)
        val radius = size.minDimension * (0.045f + (card?.sunSize ?: 50) * 0.0014f)
        if (card?.sun != false) {
            drawCircle(
                Brush.radialGradient(listOf(light.copy(alpha = 0.38f), Color.Transparent), sun, 3f * radius),
                3f * radius, sun,
            )
            drawCircle(light, radius, sun)
        }
        withTransform({ scale(w / 480f, h / 300f, Offset.Zero) }) {
            // Layer the ridges from the horizon toward the viewer.
            drawPath(Path().apply {
                moveTo(0f, 85f)
                cubicTo(74f, 88f, 100f, 165f, 180f, 120f)
                cubicTo(256f, 74f, 266f, 184f, 363f, 135f)
                cubicTo(408f, 109f, 427f, 100f, 480f, 91f)
                lineTo(480f, 205f)
                lineTo(0f, 205f)
            }, lerp(accent, horizon, 0.35f))

            drawPath(Path().apply {
                moveTo(0f, 140f)
                cubicTo(74f, 125f, 82f, 99f, 170f, 153f)
                cubicTo(245f, 197f, 293f, 101f, 386f, 156f)
                cubicTo(420f, 176f, 470f, 140f, 480f, 136f)
                lineTo(480f, 205f)
                lineTo(0f, 205f)
            }, lerp(accent, ink, if (dark) 0.55f else 0.08f))

            drawPath(Path().apply {
                moveTo(0f, 86f)
                cubicTo(87f, 96f, 90f, 167f, 210f, 181f)
                cubicTo(368f, 201f, 358f, 140f, 480f, 122f)
                lineTo(480f, 205f)
                lineTo(0f, 205f)
            }, lerp(accent, ink, if (dark) 0.72f else 0.34f))
        }

        if (card?.birds ?: !dark) {
            // Keep the wings proportional when the landscape opens in a portrait window.
            val birdScale = minOf(w / 480f, h / 300f)
            withTransform({
                translate(w * 0.25f - 120f * birdScale, h * 0.21f - 63f * birdScale)
                scale(birdScale, birdScale, Offset.Zero)
            }) {
                for ((x, y) in listOf(104f to 63f, 123f to 56f, 142f to 73f)) {
                    drawPath(Path().apply {
                        moveTo(x - 6f, y - 2f)
                        quadraticTo(x - 2f, y - 2f, x, y + 2f)
                        quadraticTo(x + 2f, y - 2f, x + 6f, y - 3f)
                    }, if (dark) light else lerp(accent, ink, 0.65f), style = Stroke(1.8f, cap = StrokeCap.Round))
                }
            }
        }

        drawRect(
            Brush.verticalGradient(listOf(lerp(horizon, accent, 0.4f), sky), startY = water),
            topLeft = Offset(0f, water),
        )
        if (card?.sun != false) repeat(23) { index ->
            val spread = (1f - index / 26f) * w * 0.095f
            val x = sun.x + (random.nextFloat() - 0.5f) * spread
            val y = water + index * 0.013f * h
            val length = random.nextFloat() * spread
            drawLine(light.copy(alpha = 0.44f), Offset(x - length, y), Offset(x + length, y), 1.dp.toPx())
        }
        withTransform({ scale(w / 480f, h / 300f, Offset.Zero) }) {
            drawPath(Path().apply {
                moveTo(480f, 162f)
                cubicTo(427f, 174f, 432f, 204f, 368f, 211f)
                lineTo(480f, 216f)
            }, lerp(accent, ink, 0.63f))
            drawPath(Path().apply {
                moveTo(0f, 172f)
                cubicTo(105f, 175f, 83f, 224f, 269f, 246f)
                cubicTo(180f, 252f, 85f, 253f, 12f, 300f)
                lineTo(0f, 300f)
            }, lerp(accent, ink, if (dark) 0.9f else 0.64f))
        }
    }
}
