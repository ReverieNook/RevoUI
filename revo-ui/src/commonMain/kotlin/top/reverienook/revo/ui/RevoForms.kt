// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from ReveriePaint ui/components/ReComponents.kt
package top.reverienook.revo.ui

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.LayoutModifier
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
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

/** Controlled text field. Values of [maxLines] below two select single-line input. */
@OptIn(ExperimentalMaterial3Api::class)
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
    val hint: @Composable () -> Unit = { Text(placeholder, color = if (enabled) colors.icon else colors.subText) }
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.accent,
        unfocusedBorderColor = Color.Transparent,
        disabledBorderColor = Color.Transparent,
        focusedContainerColor = colors.fieldSurface(true),
        unfocusedContainerColor = colors.fieldSurface(false),
        disabledContainerColor = colors.panelHi.copy(alpha = 0.5f),
        focusedLabelColor = colors.accent,
        unfocusedLabelColor = colors.icon,
        focusedTrailingIconColor = colors.accent,
        unfocusedTrailingIconColor = colors.icon,
        cursorColor = colors.accent,
        focusedTextColor = colors.text,
        unfocusedTextColor = colors.text,
    )
    if (maxLines > 1) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = false,
            maxLines = maxLines,
            label = label?.let { { Text(it) } },
            keyboardActions = keyboardActions,
            visualTransformation = visualTransformation,
            keyboardOptions = keyboardOptions,
            trailingIcon = trailingIcon,
            shape = shape,
            placeholder = hint,
            colors = fieldColors,
            modifier = modifier.fillMaxWidth(),
        )
        return
    }

    // Material's fixed vertical insets can consume the entire height of a compact field.
    // Keep its decoration and default minimum size, letting the single line center itself.
    val source = remember { MutableInteractionSource() }
    val style = LocalTextStyle.current
    val ink = if (enabled) colors.text else fieldColors.disabledTextColor
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth()
            .then(if (label != null) Modifier.semantics(mergeDescendants = true) {} else Modifier),
        enabled = enabled,
        singleLine = true,
        textStyle = style.copy(color = style.color.takeOrElse { ink }),
        keyboardActions = keyboardActions,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        cursorBrush = SolidColor(fieldColors.cursorColor),
        interactionSource = source,
    ) { inner ->
        SingleLineFieldLayout(label) { floatingLabel ->
            OutlinedTextFieldDefaults.DecorationBox(
                value = value,
                innerTextField = inner,
                enabled = enabled,
                singleLine = true,
                visualTransformation = visualTransformation,
                interactionSource = source,
                label = floatingLabel?.let { { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
                placeholder = hint,
                trailingIcon = trailingIcon,
                colors = fieldColors,
                contentPadding = OutlinedTextFieldDefaults.contentPadding(top = 0.dp, bottom = 0.dp),
                container = {
                    OutlinedTextFieldDefaults.Container(enabled, false, source, colors = fieldColors, shape = shape)
                },
            )
        }
    }
}

private val FieldLabelHeight = 16.sp
private val FieldLineHeight = 24.sp

/** Reserve space for the floating label, or place it next to the editor when two lines cannot fit. */
@Composable
private fun SingleLineFieldLayout(label: String?, content: @Composable (String?) -> Unit) {
    val field = Modifier.fillMaxWidth().defaultMinSize(minHeight = OutlinedTextFieldDefaults.MinHeight)
    if (label == null) {
        Box(field, propagateMinConstraints = true) { content(null) }
        return
    }
    BoxWithConstraints(LabeledFieldSize, propagateMinConstraints = true) {
        val labelHeight = with(LocalDensity.current) { FieldLabelHeight.toDp() }
        val lineHeight = with(LocalDensity.current) { FieldLineHeight.toDp() }
        if (maxHeight < labelHeight + lineHeight + 2.dp) {
            val labelWidth = maxWidth * 0.36f
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    label, Modifier.widthIn(max = labelWidth).padding(end = 6.dp),
                    color = RevoTheme.colors.subText, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Box(field, propagateMinConstraints = true) { content(null) }
            }
        } else {
            Box(Modifier.padding(top = labelHeight / 2).then(field), propagateMinConstraints = true) {
                content(label)
            }
        }
    }
}

// Menus query intrinsic width before the real constraints are available. The responsive
// BoxWithConstraints cannot answer those queries, so report the natural floating-label size.
private object LabeledFieldSize : LayoutModifier {
    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints) =
        measurable.measure(constraints).let { child ->
            layout(child.width, child.height) { child.placeRelative(0, 0) }
        }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurable: IntrinsicMeasurable, height: Int) =
        OutlinedTextFieldDefaults.MinWidth.roundToPx()

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurable: IntrinsicMeasurable, height: Int) =
        minIntrinsicWidth(measurable, height)

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurable: IntrinsicMeasurable, width: Int) =
        maxOf(OutlinedTextFieldDefaults.MinHeight.roundToPx(), FieldLineHeight.roundToPx()) +
            (FieldLabelHeight.toDp() / 2).roundToPx()

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurable: IntrinsicMeasurable, width: Int) =
        minIntrinsicHeight(measurable, width)
}
