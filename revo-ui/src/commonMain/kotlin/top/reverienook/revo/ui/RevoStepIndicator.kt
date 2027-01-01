// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/**
 * A short sequence of labeled steps. [currentStep] is zero-based and clamped to the list.
 * Omit [onStepClick] for read-only progress. Narrow layouts put the labels next to the markers.
 */
@Composable
fun RevoStepIndicator(
    steps: List<String>,
    currentStep: Int,
    modifier: Modifier = Modifier,
    onStepClick: ((Int) -> Unit)? = null,
) {
    if (steps.isEmpty()) return
    val current = currentStep.coerceIn(steps.indices)
    val position = revoFloat(
        current.toFloat(), RevoTheme.motion.spatial(315, visibilityThreshold = 0.0005f), label = "stepPosition",
    )
    BoxWithConstraints(modifier.fillMaxWidth().selectableGroup()) {
        val minStepWidth = 72.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)
        val vertical = !constraints.hasBoundedWidth || maxWidth / steps.size < minStepWidth
        if (vertical) {
            Column {
                steps.forEachIndexed { index, label ->
                    Step(label, index, steps.lastIndex, current, position, onStepClick, true, Modifier.fillMaxWidth())
                }
            }
        } else {
            Row {
                steps.forEachIndexed { index, label ->
                    Step(label, index, steps.lastIndex, current, position, onStepClick, false, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun Step(
    label: String,
    index: Int,
    last: Int,
    current: Int,
    position: State<Float>,
    onClick: ((Int) -> Unit)?,
    vertical: Boolean,
    modifier: Modifier,
) {
    val colors = RevoTheme.colors
    // Clicks and semantics refer to the requested step immediately. The markers advance
    // with the connecting line, including when it reverses before reaching the last step.
    val selectedStep = index == current
    val active by remember(position, index, last) {
        derivedStateOf { position.value.roundToInt().coerceIn(0, last) == index }
    }
    val complete by remember(position, index, last) {
        derivedStateOf { index < last && position.value >= index + 0.5f }
    }
    val completedFill = lerp(colors.panelHi, colors.accent, 0.16f)
    val fill by revoColor(
        if (complete) completedFill else colors.panelHi,
        RevoTheme.motion.colorSpec(), label = "stepFill",
    )
    val ink by revoColor(
        if (complete) colors.tintedText(completedFill) else colors.subText,
        RevoTheme.motion.colorSpec(), label = "stepInk",
    )
    val reveal = revoFloat(if (active) 1f else 0f, RevoTheme.motion.spatial(185), label = "stepReveal")
    val interaction = if (onClick == null) {
        Modifier.semantics(mergeDescendants = true) { selected = selectedStep }
    } else {
        val source = remember { MutableInteractionSource() }
        Modifier.revoHover(shape = RevoSmoothCornerShape(RevoTheme.corners.md))
            .selectable(selectedStep, source, indication = null, role = Role.Tab) { if (!selectedStep) onClick(index) }
            .pressScale(source, pressedScale = 0.96f)
    }
    val diameter = 28.dp * LocalDensity.current.fontScale.coerceIn(1f, 1.6f)
    val pendingLine = lerp(colors.panelHi, colors.subText, 0.22f)
    val item = modifier.drawBehind {
        val x = if (vertical) (diameter / 2 + 6.dp).toPx() else size.width / 2
        val y = if (vertical) size.height / 2 else (diameter / 2 + 6.dp).toPx()
        val center = Offset(if (layoutDirection == LayoutDirection.Rtl) size.width - x else x, y)
        val axis = when {
            vertical -> Offset(0f, 1f)
            layoutDirection == LayoutDirection.Rtl -> Offset(-1f, 0f)
            else -> Offset(1f, 0f)
        }
        val edge = if (vertical) size.height / 2 else size.width / 2
        val gap = (diameter / 2 + 4.dp).toPx()
        // The two adjacent markers draw opposite halves of one continuous line.
        fun connector(from: Float, to: Float, amount: Float) {
            val start = center + axis * from
            val width = 2.dp.toPx()
            drawLine(pendingLine, start, center + axis * to, width, StrokeCap.Round)
            if (amount > 0f) {
                val end = from + (to - from) * amount.coerceAtMost(1f)
                drawLine(colors.accent, start, center + axis * end, width, StrokeCap.Round)
            }
        }
        if (edge > gap) {
            val offset = (position.value - index) * 2f
            if (index > 0) connector(-edge, -gap, offset + 1f)
            if (index < last) connector(gap, edge, offset)
        }
    }.then(interaction).padding(6.dp)
    @Composable
    fun Number(tint: Color, modifier: Modifier = Modifier) {
        Text(
            (index + 1).toString(), modifier, color = tint, fontSize = 13.sp, lineHeight = 16.sp,
            fontWeight = FontWeight.SemiBold, maxLines = 1,
        )
    }
    @Composable
    fun Marker() {
        Box(
            Modifier.size(diameter).background(fill, CircleShape).clearAndSetSemantics {},
            contentAlignment = Alignment.Center,
        ) {
            val check = rememberCheckProgress(complete)
            Number(ink, Modifier.graphicsLayer { alpha = (1f - check.value * 3f).coerceIn(0f, 1f) })
            CheckStroke(check, ink, Modifier.size(diameter * 0.68f))
            // Reveal the number and its contrasting surface through the same mask. Independently
            // tweening dark-on-light to light-on-dark makes the glyph disappear halfway through.
            val visible by remember(reveal) { derivedStateOf { reveal.value > 0f } }
            if (visible) {
                Box(
                    Modifier.matchParentSize().drawWithCache {
                        val mask = Path()
                        onDrawWithContent {
                            val radius = size.minDimension * 0.5f * reveal.value.coerceIn(0f, 1f)
                            if (radius <= 0f) return@onDrawWithContent
                            mask.rewind()
                            mask.addOval(Rect(center, radius))
                            clipPath(mask) {
                                drawRect(colors.accent)
                                this@onDrawWithContent.drawContent()
                            }
                        }
                    },
                    contentAlignment = Alignment.Center,
                ) { Number(colors.onAccent) }
            }
        }
    }
    @Composable
    fun Label() {
        val tint by revoColor(
            if (active) colors.accent else if (complete) colors.text else colors.subText,
            label = "stepLabel",
        )
        Text(
            label, color = tint,
            fontSize = 13.sp, lineHeight = 18.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
            textAlign = if (vertical) TextAlign.Start else TextAlign.Center,
            maxLines = if (vertical) 2 else 1, overflow = TextOverflow.Ellipsis,
        )
    }
    if (vertical) {
        Row(item.heightIn(min = 36.dp), verticalAlignment = Alignment.CenterVertically) {
            Marker()
            Spacer(Modifier.width(12.dp))
            Label()
        }
    } else {
        Column(item, horizontalAlignment = Alignment.CenterHorizontally) {
            Marker()
            Spacer(Modifier.height(6.dp))
            Label()
        }
    }
}
