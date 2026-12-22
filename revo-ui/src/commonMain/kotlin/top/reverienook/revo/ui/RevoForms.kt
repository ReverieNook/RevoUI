// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from ReveriePaint ui/components/ReComponents.kt
package top.reverienook.revo.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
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
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        singleLine = maxLines <= 1,
        maxLines = maxLines.coerceAtLeast(1),
        label = label?.let { { Text(it) } },
        keyboardActions = keyboardActions,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        trailingIcon = trailingIcon,
        shape = RoundedCornerShape(RevoTheme.corners.md),
        placeholder = { Text(placeholder, color = if (enabled) colors.icon else colors.subText) },
        colors =
            OutlinedTextFieldDefaults.colors(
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
            ),
        modifier = modifier.fillMaxWidth(),
    )
}
