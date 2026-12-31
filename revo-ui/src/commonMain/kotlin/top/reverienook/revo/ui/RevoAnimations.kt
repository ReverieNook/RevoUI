// SPDX-License-Identifier: GPL-3.0-or-later
// Edge motion adapted from ReveriePaint ui/components/transition/PaintingChromeMotion.kt
// Expansion adapted from ReveriePaint ui/theme/Motion.kt
package top.reverienook.revo.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

/** The edge used by entrance and reveal effects. Start and End are relative to the layout direction. */
enum class RevoEdge { Top, Bottom, Start, End }

internal fun RevoMotion.staggerDelay(millis: Int): Int = when (this) {
    RevoMotion.Smooth -> millis.coerceAtLeast(0)
    RevoMotion.Fast -> millis.coerceAtLeast(0) / 2
    RevoMotion.Off -> 0
}

/** Slide, scale and fade from a logical edge. Only entrances are delayed, including the first one. */
@Composable
fun RevoEdgeReveal(
    visible: Boolean,
    modifier: Modifier = Modifier,
    edge: RevoEdge = RevoEdge.Bottom,
    delayMillis: Int = 0,
    distance: Dp = 26.dp,
    initialScale: Float = 0.94f,
    content: @Composable BoxScope.() -> Unit,
) {
    val motion = RevoTheme.motion
    val state = remember { MutableTransitionState(visible && motion == RevoMotion.Off) }
    val wait = motion.staggerDelay(delayMillis)
    LaunchedEffect(visible, wait) {
        if (visible && !state.targetState && state.isIdle && wait > 0) delay(wait.toLong())
        state.targetState = visible
    }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val scale = initialScale.takeIf { it.isFinite() }?.coerceIn(0f, 2f) ?: 0.94f
    val travel = distance.takeIf { it.value.isFinite() && it >= 0.dp } ?: 0.dp
    AnimatedVisibility(state, modifier, enter = EnterTransition.None, exit = ExitTransition.None) {
        val progress by transition.animateFloat(
            transitionSpec = {
                if (targetState == EnterExitState.Visible) motion.enterSpring() else motion.spatial(180)
            },
            label = "edgeReveal",
        ) { if (it == EnterExitState.Visible) 1f else 0f }
        Box(Modifier.edgeLayer(edge, rtl, travel, scale) { progress }, content = content)
    }
}

/**
 * Replay an entrance on a retained page without removing or remeasuring its content.
 * The parent controls visibility and input. Unlike [RevoEdgeReveal], this only changes drawing.
 */
@Composable
fun Modifier.revoEdgeEntrance(
    active: () -> Boolean,
    edge: RevoEdge = RevoEdge.Bottom,
    delayMillis: Int = 0,
    replayKey: Any? = Unit,
    distance: Dp = 26.dp,
    initialScale: Float = 0.94f,
): Modifier {
    val motion = RevoTheme.motion
    if (motion == RevoMotion.Off) return this
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val scale = initialScale.takeIf { it.isFinite() }?.coerceIn(0f, 2f) ?: 0.94f
    val travel = distance.takeIf { it.value.isFinite() && it >= 0.dp } ?: 0.dp
    val progress = remember { Animatable(0f) }
    val current by rememberUpdatedState(active)
    LaunchedEffect(edge, motion, replayKey, delayMillis) {
        snapshotFlow { current() }.collectLatest { visible ->
            progress.snapTo(0f)
            if (visible) {
                delay(motion.staggerDelay(delayMillis).toLong())
                progress.animateTo(1f, motion.enterSpring())
            }
        }
    }
    return edgeLayer(edge, rtl, travel, scale) { progress.value }
}

private fun Modifier.edgeLayer(
    edge: RevoEdge,
    rtl: Boolean,
    travel: Dp,
    scale: Float,
    progress: () -> Float,
): Modifier = graphicsLayer {
    val p = progress()
    val delta = travel.toPx() * (1f - p)
    val start = if (rtl) delta else -delta
    translationX = when (edge) {
        RevoEdge.Start -> start
        RevoEdge.End -> -start
        else -> 0f
    }
    translationY = when (edge) {
        RevoEdge.Top -> -delta
        RevoEdge.Bottom -> delta
        else -> 0f
    }
    alpha = p.coerceIn(0f, 1f)
    scaleX = scale + (1f - scale) * p
    scaleY = scaleX
}

/** Use this when surrounding items should move with the expanding content. */
@Composable
fun RevoExpand(
    expanded: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable AnimatedVisibilityScope.() -> Unit,
) {
    val motion = RevoTheme.motion
    AnimatedVisibility(
        visible = expanded, modifier = modifier,
        enter = motion.expandEnter(), exit = motion.collapseExit(),
        content = content,
    )
}

internal fun String.digitFromRight(place: Int): Char? =
    if (place in indices) this[lastIndex - place] else null

/** Roll changed decimal digits in the direction of the change. Screen readers receive a single value. */
@Composable
fun RevoAnimatedNumber(
    value: Int,
    modifier: Modifier = Modifier,
    color: Color = RevoTheme.colors.text,
    style: TextStyle = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 28.sp, fontFeatureSettings = "tnum"),
) {
    val motion = RevoTheme.motion
    val number = value.toString()
    val semantics = modifier.clearAndSetSemantics { text = AnnotatedString(number) }
    if (motion == RevoMotion.Off) {
        Text(number, semantics, color, style = style, maxLines = 1)
        return
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        // Share the transition across columns. Leading places enter from zero width and
        // stay mounted until the outgoing digit (or minus sign) has finished rolling away.
        val counter = updateTransition(value, label = "revoCounter")
        val places = maxOf(number.length, counter.currentState.toString().length)
        Row(semantics, verticalAlignment = Alignment.CenterVertically) {
            for (place in places - 1 downTo 0) {
                key(place) {
                    val width = counter.animateFloat(
                        transitionSpec = { motion.spatial(245) }, label = "placeWidth",
                    ) { if (place < it.toString().length) 1f else 0f }
                    counter.AnimatedContent(
                        modifier = Modifier.clipToBounds().layout { measurable, constraints ->
                            val digit = measurable.measure(constraints)
                            val w = (digit.width * width.value.coerceIn(0f, 1f)).roundToInt()
                            layout(w, digit.height) { digit.placeRelative(w - digit.width, 0) }
                        },
                        contentKey = { it.toString().digitFromRight(place) },
                        contentAlignment = Alignment.CenterEnd,
                        transitionSpec = {
                            val sign = if (targetState > initialState) 1 else -1
                            val enter = slideInVertically(motion.spatial(300)) { it * sign } +
                                fadeIn(motion.effects())
                            val exit = slideOutVertically(motion.spatial(300)) { -it * sign } +
                                fadeOut(motion.effects(110))
                            (enter togetherWith exit).using(null)
                        },
                    ) { target ->
                        val char = target.toString().digitFromRight(place)
                        if (char != null) Text(char.toString(), color = color, style = style, maxLines = 1)
                    }
                }
            }
        }
    }
}
