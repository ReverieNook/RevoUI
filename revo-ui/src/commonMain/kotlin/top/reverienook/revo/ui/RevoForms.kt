// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from ReveriePaint ui/components/ReComponents.kt
package top.reverienook.revo.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.LayoutModifier
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import androidx.compose.ui.unit.sp

/** Section label styled with the current theme. */
@Composable
fun RevoSectionTitle(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text,
        color = RevoTheme.colors.subText,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        modifier = modifier.padding(top = 10.dp, bottom = 4.dp),
    )
}

/** A label and a trailing control. The caller supplies any row interaction through [modifier]. */
@Composable
fun RevoSettingRow(
    label: String,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit,
) {
    val colors = RevoTheme.colors
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, Modifier.weight(1f).padding(end = 8.dp), color = colors.text, fontSize = 14.sp)
        trailing()
    }
}

// Shared with the search field so both remain distinct on a panel without a permanent outline.
internal fun RevoColors.fieldSurface(focused: Boolean): Color =
    if (focused) lerp(panelHi, accent, 0.08f) else panelHi

@Composable
internal fun Modifier.fieldInteractions(
    source: MutableInteractionSource,
    enabled: Boolean,
    empty: Boolean,
): Modifier {
    val focus = remember { FocusRequester() }
    var childFocused by remember { mutableStateOf(false) }
    // Clicking a trailing clear button can transfer focus to it before it disappears.
    val clearedFromAction = childFocused && empty && enabled
    LaunchedEffect(empty) {
        if (clearedFromAction) focus.requestFocus()
    }
    return hoverable(source, enabled).focusRequester(focus)
        .onFocusChanged { childFocused = it.hasFocus && !it.isFocused }
}

@Composable
internal fun fieldEdge(source: MutableInteractionSource, enabled: Boolean, focused: Boolean): Color {
    val hovered by source.collectIsHoveredAsState()
    return animateColorAsState(
        RevoTheme.colors.accent.copy(alpha = when {
            enabled && focused -> 1f
            enabled && hovered -> 0.35f
            else -> 0f
        }),
        RevoTheme.motion.colorSpec(), label = "inputEdge",
    ).value
}

/** Controlled text field. Values of [maxLines] below two select single-line input. */
@Composable
fun RevoTextInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    enabled: Boolean = true,
    maxLines: Int = 1,
    label: String? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    val colors = RevoTheme.colors
    val shape = RevoSmoothCornerShape(RevoTheme.corners.md)
    val motion = RevoTheme.motion
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val lines = maxLines.coerceAtLeast(1)
    val singleLine = lines == 1
    val caption = label?.takeIf { it.isNotBlank() }
    val surface by animateColorAsState(
        if (enabled) colors.fieldSurface(focused) else colors.panelHi.copy(alpha = 0.5f),
        motion.colorSpec(), label = "inputSurface",
    )
    val edge = fieldEdge(source, enabled, focused)
    val detail by animateColorAsState(
        when {
            !enabled -> colors.subText.copy(alpha = 0.6f)
            focused -> colors.accent
            else -> colors.icon
        },
        motion.colorSpec(), label = "inputLabel",
    )
    val inherited = LocalTextStyle.current
    val style = inherited.copy(
        color = if (enabled) inherited.color.takeOrElse { colors.text } else colors.text.copy(alpha = 0.45f),
        fontSize = 14.sp, lineHeight = FieldLineHeight,
    )
    val decoration = if (caption == null) Modifier else {
        Modifier.then(LabeledFieldSize).semantics(mergeDescendants = true) {}
    }
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth().then(decoration).fieldInteractions(source, enabled, value.isEmpty()),
        enabled = enabled,
        singleLine = singleLine,
        maxLines = lines,
        textStyle = style,
        keyboardActions = keyboardActions,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        cursorBrush = SolidColor(colors.accent),
        interactionSource = source,
    ) { inner ->
        Row(
            Modifier.fillMaxWidth()
                .heightIn(min = if (caption == null) 44.dp else LabeledFieldHeight)
                .clip(shape).background(surface).border(1.dp, edge, shape)
                .padding(start = 14.dp, end = if (trailingIcon == null) 14.dp else 6.dp),
            verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
        ) {
            Box(Modifier.weight(1f).fieldInsets(singleLine)) {
                FieldLayout(caption, detail) {
                    FieldEditor(
                        inner, if (value.isEmpty()) placeholder else "",
                        style.copy(color = if (enabled) colors.icon else colors.subText.copy(alpha = 0.6f)),
                        lines,
                    )
                }
            }
            if (trailingIcon != null) {
                Box(Modifier.padding(start = 6.dp, top = if (singleLine) 0.dp else 6.dp)) {
                    CompositionLocalProvider(LocalContentColor provides detail, content = trailingIcon)
                }
            }
        }
    }
}

private val LabeledFieldHeight = 64.dp
private val FieldLabelHeight = 16.sp
private val FieldLineHeight = 20.sp
// Leave room for tall fallback fonts so replacing a hint with a masked value does not resize the field.
private val FieldLineBox = 24.sp

// Short single lines center themselves. Scrolling text needs a stable inset even when
// the last line fills the viewport, otherwise it runs into the rounded corners.
private fun Modifier.fieldInsets(singleLine: Boolean): Modifier {
    if (singleLine) return controlPadding(vertical = 8.dp)
    return layout { measurable, constraints ->
        val room = (constraints.maxHeight - FieldLineHeight.roundToPx()).coerceAtLeast(0)
        val inset = minOf(12.dp.roundToPx(), room / 2)
        val child = measurable.measure(constraints.offset(vertical = -2 * inset))
        layout(child.width, child.height + 2 * inset) { child.placeRelative(0, inset) }
    }
}

@Composable
private fun FieldEditor(inner: @Composable () -> Unit, hint: String, style: TextStyle, lines: Int) {
    val lineBox = with(LocalDensity.current) { FieldLineBox.toDp() }
    Box(
        Modifier.fillMaxWidth().heightIn(min = lineBox),
        contentAlignment = if (lines == 1) Alignment.CenterStart else Alignment.TopStart,
    ) {
        if (hint.isNotEmpty()) {
            Text(hint, style = style, maxLines = lines, overflow = TextOverflow.Ellipsis)
        }
        inner()
    }
}

// Keep the label inside the surface. Only move it beside the editor when two lines cannot fit.
@Composable
private fun FieldLayout(label: String?, tint: Color, editor: @Composable () -> Unit) {
    if (label == null) {
        editor()
        return
    }
    BoxWithConstraints {
        val stackedHeight = with(LocalDensity.current) { FieldLabelHeight.toDp() + FieldLineBox.toDp() + 2.dp }
        val caption: @Composable (Modifier) -> Unit = { modifier ->
            Text(
                label, modifier, color = tint, fontSize = 12.sp, lineHeight = FieldLabelHeight,
                fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        if (maxHeight < stackedHeight) {
            val labelWidth = maxWidth * 0.36f
            Row(verticalAlignment = Alignment.CenterVertically) {
                caption(Modifier.widthIn(max = labelWidth).padding(end = 8.dp))
                editor()
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                caption(Modifier)
                editor()
            }
        }
    }
}

// Menus query intrinsic width before the real constraints are available. The responsive
// BoxWithConstraints cannot answer those queries, so report the natural two-line size.
private object LabeledFieldSize : LayoutModifier {
    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints) =
        measurable.measure(constraints).let { child ->
            layout(child.width, child.height) { child.placeRelative(0, 0) }
        }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurable: IntrinsicMeasurable, height: Int) =
        280.dp.roundToPx()

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurable: IntrinsicMeasurable, height: Int) =
        minIntrinsicWidth(measurable, height)

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurable: IntrinsicMeasurable, width: Int) =
        maxOf(
            LabeledFieldHeight.roundToPx(),
            FieldLabelHeight.roundToPx() + FieldLineBox.roundToPx() + 18.dp.roundToPx(),
        )

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurable: IntrinsicMeasurable, width: Int) =
        minIntrinsicHeight(measurable, width)
}
