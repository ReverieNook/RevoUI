// SPDX-License-Identifier: GPL-3.0-or-later
package top.lanrhyme.revo.showcase

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.TargetBasedAnimation
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.stringResource
import top.lanrhyme.revo.showcase.resources.*
import top.reverienook.revo.ui.*
import kotlin.math.roundToInt

@Composable
internal fun MotionCurveCard(entry: Component, modifier: Modifier = Modifier, preview: Modifier = Modifier) {
    val spatial = entry == Component.Spatial
    val motion = RevoTheme.motion
    var duration by rememberSaveable(entry) { mutableIntStateOf(entry.defaultPeriod) }
    var bounce by rememberSaveable(entry) { mutableIntStateOf(0) }
    var replay by remember { mutableIntStateOf(0) }
    val animation = remember(entry, motion, duration, bounce) {
        val spec = if (spatial) motion.spatial(duration, bounce / 100f, visibilityThreshold = 0.001f)
        else motion.effects<Float>(duration)
        TargetBasedAnimation(spec, Float.VectorConverter, 0f, 1f)
    }
    val enabled = motion != RevoMotion.Off
    val play = stringResource(Res.string.replay_motion)
    RevoSettingCard(modifier) {
        ApiHeader(entry, onReset = {
            duration = entry.defaultPeriod
            bounce = 0
            replay++
        }) { curveSnippet(entry, duration, bounce) }
        Column(
            preview.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CurvePreview(
                animation, spatial, replay,
                Modifier.fillMaxWidth().height(136.dp)
                    .background(RevoTheme.colors.panelHi, RevoSmoothCornerShape(RevoTheme.corners.md))
                    .clickable(enabled, onClickLabel = play) { replay++ },
            )
            CurveParameter(
                name = "durationMillis",
                label = stringResource(if (spatial) Res.string.motion_period else Res.string.motion_fade_time),
                display = stringResource(Res.string.motion_elapsed, duration),
                value = duration,
                range = if (spatial) 120f..600f else 60f..400f,
                onChange = { duration = (it / 10f).roundToInt() * 10 },
                onFinish = { replay++ },
            )
            if (spatial) {
                CurveParameter(
                    "bounce", stringResource(Res.string.motion_bounce), (bounce / 100f).toString(),
                    bounce, 0f..45f, { bounce = it }, { replay++ },
                )
            } else {
                Text(
                    stringResource(Res.string.motion_bounded), color = catalogCaptionColor(),
                    fontSize = 13.sp, lineHeight = 18.sp, modifier = Modifier.heightIn(min = 58.dp),
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (enabled) stringResource(Res.string.motion_settle, animation.durationNanos / 1_000_000L)
                    else stringResource(Res.string.motion_still),
                    Modifier.weight(1f), color = catalogCaptionColor(), fontSize = 13.sp, lineHeight = 18.sp,
                )
                RevoTextButton({ replay++ }, enabled = enabled) {
                    ResetGlyph()
                    Text(play)
                }
            }
        }
    }
}

@Composable
private fun CurveParameter(
    name: String,
    label: String,
    display: String,
    value: Int,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Int) -> Unit,
    onFinish: () -> Unit,
) {
    Column {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text(
                name, Modifier.weight(1f), color = RevoTheme.colors.text,
                fontFamily = FontFamily.Monospace, fontSize = 12.sp, lineHeight = 16.sp,
            )
            Text(display, color = RevoTheme.colors.accent, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
        }
        RevoSlider(
            value.toFloat(), { onChange(it.roundToInt()) },
            Modifier.fillMaxWidth().height(34.dp).semantics { contentDescription = label },
            valueRange = range, onValueChangeFinished = onFinish,
        )
    }
}

@Composable
private fun CurvePreview(
    animation: TargetBasedAnimation<Float, AnimationVector1D>,
    spatial: Boolean,
    replay: Int,
    modifier: Modifier,
) {
    val colors = RevoTheme.colors
    val time = remember(animation) { Animatable(1f) }
    val active by LocalPageActive.current
    val nanos = animation.durationNanos
    var previousReplay by remember { mutableIntStateOf(replay) }
    LaunchedEffect(replay, animation, active) {
        val requested = previousReplay != replay
        previousReplay = replay
        if (requested && nanos > 0L && active) {
            time.snapTo(0f)
            time.animateTo(1f, tween((nanos / 1_000_000).toInt(), easing = LinearEasing))
        } else time.snapTo(1f)
    }
    // Use round time ticks. Keep a common scale for short responses at both theme speeds.
    val windowMillis = maxOf((nanos + 99_999_999L) / 100_000_000 * 100, if (spatial) 600L else 300L)
    Box(modifier.drawWithCache {
        val inset = 16.dp.toPx()
        val width = (size.width - 2 * inset).coerceAtLeast(0f)
        val baseline = size.height - 56.dp.toPx()
        val height = (baseline - inset) / 1.16f
        val track = size.height - 21.dp.toPx()
        val window = windowMillis * 1_000_000L
        fun point(t: Long) = Offset(
            inset + width * t / window,
            baseline - animation.getValueFromNanos(t) * height,
        )
        val path = Path().apply {
            moveTo(inset, baseline)
            for (i in 0..160) {
                val p = point(window * i / 160)
                lineTo(p.x, p.y)
            }
        }
        val dash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
        val stroke = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round)
        val line = 1.dp.toPx()
        onDrawBehind {
            val t = (time.value * nanos).toLong().coerceAtMost(nanos)
            val value = animation.getValueFromNanos(t)
            val goal = baseline - height
            val end = inset + width
            for (i in 0..4) {
                val x = inset + width * i / 4
                drawLine(colors.hairline, Offset(x, inset), Offset(x, baseline), line)
            }
            drawLine(colors.border, Offset(inset, baseline), Offset(end, baseline), line)
            drawLine(colors.subText, Offset(inset, goal), Offset(end, goal), line, pathEffect = dash)
            drawPath(path, colors.accent, style = stroke)
            drawCircle(colors.accent, 5.dp.toPx(), point(t))
            drawCircle(colors.onAccent, 2.dp.toPx(), point(t))
            if (spatial) {
                val travel = width / 1.16f
                drawLine(colors.hairline, Offset(inset, track), Offset(inset + travel, track), 3.dp.toPx())
                drawCircle(colors.border, 9.dp.toPx(), Offset(inset + travel, track), style = Stroke(line))
                drawCircle(colors.accent, 8.dp.toPx(), Offset(inset + travel * value, track))
            } else {
                drawLine(
                    colors.accent, Offset(inset, track), Offset(end, track), 14.dp.toPx(),
                    cap = StrokeCap.Round, alpha = value.coerceIn(0f, 1f),
                )
            }
        }
    }) {
        Row(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 13.dp, vertical = 33.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            for (tick in 0..2) {
                Text(
                    stringResource(Res.string.motion_elapsed, windowMillis * tick / 2),
                    fontFamily = FontFamily.Monospace, color = catalogCaptionColor(), fontSize = 10.sp,
                    lineHeight = 12.sp,
                )
            }
        }
    }
}
