// SPDX-License-Identifier: GPL-3.0-or-later
package top.lanrhyme.revo.showcase

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import top.reverienook.revo.ui.RevoTheme
import top.reverienook.revo.ui.revoGlow
import kotlin.random.Random

/** The light example is the only scene with optional overlays. */
@Composable
internal fun LightScenery(sky: Int, halo: Boolean, dust: Boolean, level: Float) {
    val card = sceneCard(sky)
    val motion = RevoTheme.motion
    val glow by animateFloatAsState(if (halo) 1f else 0f, motion.colorSpec(), label = "glow")
    val opacity by animateFloatAsState(if (dust) 1f else 0f, motion.colorSpec(), label = "specks")
    val light = Color(0xFFFFF8DE)
    val shade = (1f - level) * (1f - level) * 0.65f
    Box(Modifier.fillMaxSize()) {
        Landscape(Modifier.fillMaxSize(), card)
        Box(
            Modifier.matchParentSize().background(Color.Black.copy(alpha = shade))
                .revoGlow(light, glow * level * 0.72f, sunCenter(card.sunHeight)),
        )
        if (opacity > 0f) {
            val particles = remember {
                val random = Random(17)
                List(48) { Offset(random.nextFloat(), random.nextFloat() * 0.78f) }
            }
            Canvas(Modifier.matchParentSize()) {
                val alpha = opacity * (0.35f + level * 0.65f)
                particles.forEachIndexed { i, point ->
                    val r = size.minDimension * (0.0025f + (i % 4) * 0.001f)
                    val pos = Offset(point.x * size.width, point.y * size.height)
                    drawCircle(light, r * 2.5f, pos, alpha * 0.12f)
                    drawCircle(light, r, pos, alpha)
                }
            }
        }
    }
}
