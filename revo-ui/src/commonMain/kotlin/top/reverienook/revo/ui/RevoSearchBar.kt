// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from ReveriePaint ui/home/SettingsSearch.kt
package top.reverienook.revo.ui

import androidx.compose.animation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Controlled query field. Clearing emits an empty string and the keyboard search action invokes [onSearch]. */
@Composable
fun RevoSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    clearDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onSearch: ((String) -> Unit)? = null,
) {
    SearchField(query, onQueryChange, placeholder, clearDescription, modifier, enabled, onSearch, compact = false)
}

@Composable
internal fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    clearDescription: String,
    modifier: Modifier,
    enabled: Boolean,
    onSearch: ((String) -> Unit)?,
    compact: Boolean,
) {
    val shape = if (compact) RevoSmoothCornerShape(RevoTheme.corners.md) else CircleShape
    val colors = RevoTheme.colors
    val motion = RevoTheme.motion
    val focusManager = LocalFocusManager.current
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val stroke = fieldEdge(source, enabled, focused)
    val surface by revoColor(
        if (enabled) colors.fieldSurface(focused) else colors.panelHi.copy(alpha = 0.5f),
        motion.colorSpec(), label = "searchSurface",
    )
    val ink = if (enabled) colors.text else colors.subText.copy(alpha = 0.5f)
    val hint = if (enabled) colors.icon else colors.subText
    val icon by revoColor(if (focused) colors.accent else hint, motion.colorSpec(), label = "searchIcon")
    BasicTextField(
        value = query, onValueChange = onQueryChange, singleLine = true, enabled = enabled,
        textStyle = TextStyle(color = ink, fontSize = if (compact) 13.sp else 14.sp),
        cursorBrush = SolidColor(colors.accent),
        interactionSource = source,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = {
            focusManager.clearFocus()
            onSearch?.invoke(query)
        }),
        modifier = modifier.fillMaxWidth().heightIn(min = if (compact) 40.dp else 44.dp)
            .fieldInteractions(source, enabled, query.isEmpty())
            .semantics { contentDescription = placeholder }
            .onPreviewKeyEvent {
                if (enabled && it.type == KeyEventType.KeyDown && it.key == Key.Escape && query.isNotEmpty()) {
                    onQueryChange("")
                    true
                } else false
            }
            .clip(shape).background(surface).glassBorder(shape, intensity = 0.6f)
            .border(1.dp, stroke, shape)
            .revoTraceBorder(enabled && focused, shape, width = 1.dp)
            .padding(start = if (compact) 12.dp else 14.dp, end = 6.dp),
    ) { field ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(if (compact) 16.dp else 18.dp)) {
                val line = 1.6.dp.toPx()
                drawCircle(icon, size.width * 0.31f, center * 0.85f, style = Stroke(line))
                drawLine(icon, center * 1.30f, center * 1.82f, line, StrokeCap.Round)
            }
            Spacer(Modifier.width(if (compact) 8.dp else 10.dp))
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text(
                        placeholder, color = hint, fontSize = if (compact) 12.5.sp else 14.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                field()
            }
            AnimatedVisibility(
                visible = query.isNotEmpty(),
                enter = if (motion == RevoMotion.Off) EnterTransition.None
                else fadeIn(motion.exitTween(120)) + scaleIn(motion.enterSpring(), initialScale = 0.6f),
                exit = if (motion == RevoMotion.Off) ExitTransition.None
                else fadeOut(motion.exitTween(90)) + scaleOut(motion.exitTween(90), targetScale = 0.6f),
            ) {
                RevoIconButton(
                    clearDescription, { onQueryChange("") }, size = 36.dp, iconSize = 18.dp,
                    enabled = enabled && query.isNotEmpty(), tint = colors.subText,
                ) { tint, size -> RevoCloseMark(tint, size) }
            }
        }
    }
}
