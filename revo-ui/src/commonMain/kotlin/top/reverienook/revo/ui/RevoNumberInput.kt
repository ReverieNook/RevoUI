// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Localized descriptions for the action column. */
data class RevoNumberInputLabels(
    val backspace: String,
    val clear: String,
    val cancel: String,
    val confirm: String,
    val moveLeft: String,
    val moveRight: String,
)

internal data class NumberDraft(val text: String, val replace: Boolean = true, val cursor: Int = text.length) {
    fun edit(key: Char, decimals: Int): NumberDraft {
        when (key) {
            '<' -> return copy(replace = false, cursor = (cursor - 1).coerceAtLeast(0))
            '>' -> return copy(replace = false, cursor = (cursor + 1).coerceAtMost(text.length))
            'H' -> return copy(replace = false, cursor = 0)
            'E' -> return copy(replace = false, cursor = text.length)
            'B', 'D' -> {
                val at = if (key == 'B') cursor - 1 else cursor
                if (at !in text.indices) return this
                return NumberDraft(text.removeRange(at, at + 1), false, at)
            }
            'C' -> return NumberDraft("", false)
            '-' -> return if (text.startsWith('-')) {
                NumberDraft(text.drop(1), false, (cursor - 1).coerceAtLeast(0))
            } else {
                NumberDraft("-$text", false, cursor + 1)
            }
        }
        val base = if (replace) "" else text
        val start = if (base.startsWith('-')) 1 else 0
        val at = if (replace) 0 else cursor.coerceAtLeast(start)
        val insert = when (key) {
            '.' -> when {
                decimals == 0 || '.' in base -> return this
                at == start -> "0."
                else -> "."
            }
            in '0'..'9' -> key.toString()
            else -> return this
        }
        val replaceZero = key != '.' && at == start + 1 && base[start] == '0' &&
            (at == base.length || base[at] == '.')
        val prefix = if (replaceZero) start else at
        val next = base.replaceRange(prefix, at, insert)
        if (next.count { it in '0'..'9' } > 12 || next.substringAfter('.', "").length > decimals) return this
        return NumberDraft(next, false, prefix + insert.length)
    }

    fun value(range: ClosedFloatingPointRange<Double>, decimals: Int): Double? {
        val unsigned = text.removePrefix("-")
        if (unsigned.count { it in '0'..'9' } > 12) return null
        if (unsigned.any { it !in '0'..'9' && it != '.' }) return null
        if ('.' in text && (decimals == 0 || text.substringAfter('.').length > decimals)) return null
        return text.toDoubleOrNull()?.takeIf { it.isFinite() && it in range }
    }
}

// Map hardware keys to the same edits as the touch grid. Do not intercept host shortcuts.
private fun KeyEvent.numberKey(): Char? {
    if (isCtrlPressed || isAltPressed || isMetaPressed) return null
    val character = utf16CodePoint.toChar()
    if (character in '0'..'9') return character
    if (isShiftPressed) return null
    return when (key) {
        Key.Zero, Key.NumPad0 -> '0'
        Key.One, Key.NumPad1 -> '1'
        Key.Two, Key.NumPad2 -> '2'
        Key.Three, Key.NumPad3 -> '3'
        Key.Four, Key.NumPad4 -> '4'
        Key.Five, Key.NumPad5 -> '5'
        Key.Six, Key.NumPad6 -> '6'
        Key.Seven, Key.NumPad7 -> '7'
        Key.Eight, Key.NumPad8 -> '8'
        Key.Nine, Key.NumPad9 -> '9'
        Key.Period, Key.Comma, Key.NumPadDot, Key.NumPadComma -> '.'
        Key.Minus, Key.NumPadSubtract -> '-'
        Key.DirectionLeft -> '<'
        Key.DirectionRight -> '>'
        Key.MoveHome -> 'H'
        Key.MoveEnd -> 'E'
        Key.Backspace -> 'B'
        Key.Delete -> 'D'
        Key.Clear, Key.C -> 'C'
        Key.Enter, Key.NumPadEnter -> '='
        Key.Escape -> 'X'
        else -> null
    }
}

/**
 * Inline keypad without a text field or IME. Supply plain decimal [initialText] without a unit.
 * The keypad requests hardware keyboard focus on opening. Enter confirms and Escape cancels.
 * The first digit replaces it. Only confirmation commits a value. Up to 12 digits including decimals.
 */
@Composable
fun RevoNumberInput(
    initialText: String,
    onConfirm: (Double) -> Unit,
    onCancel: () -> Unit,
    labels: RevoNumberInputLabels,
    modifier: Modifier = Modifier,
    range: ClosedFloatingPointRange<Double> = 0.0..Double.MAX_VALUE,
    decimals: Int = 0,
    unit: String = "",
    preview: (@Composable (Double) -> Unit)? = null,
) {
    NumberPad(
        initialText, onConfirm, onCancel, labels,
        modifier.clip(RevoTheme.current.smoothCardShape).background(RevoTheme.colors.panel),
        range, decimals, unit, preview, active = true,
    )
}

@Composable
private fun NumberPad(
    initialText: String,
    onConfirm: (Double) -> Unit,
    onCancel: () -> Unit,
    labels: RevoNumberInputLabels,
    modifier: Modifier,
    range: ClosedFloatingPointRange<Double>,
    decimals: Int,
    unit: String,
    preview: (@Composable (Double) -> Unit)?,
    active: Boolean,
) {
    require(decimals in 0..11 && !range.isEmpty())
    var draft by remember(initialText, range, decimals) { mutableStateOf(NumberDraft(initialText)) }
    val focus = remember { FocusRequester() }
    var pending by remember(active) { mutableStateOf<Key?>(null) }
    var rejections by remember(active, draft) { mutableIntStateOf(0) }
    // A fast reopen can reuse the popup while its exit animation is still running.
    LaunchedEffect(active) {
        if (active) {
            draft = NumberDraft(initialText)
            focus.requestFocus()
        }
    }

    fun handleKey(event: KeyEvent): Boolean {
        val key = event.numberKey() ?: return false
        if (!active) return true
        if (key == '=' || key == 'X') {
            // Activate once on release, ignoring repeats and the key-up that opened the popup.
            if (event.type == KeyEventType.KeyDown) {
                pending = event.key
            } else if (event.type == KeyEventType.KeyUp && pending == event.key) {
                pending = null
                if (key == 'X') onCancel()
                else {
                    val value = draft.value(range, decimals)
                    if (value == null) rejections++ else onConfirm(value)
                }
            }
        } else if (event.type == KeyEventType.KeyDown) {
            if (key == '-' && range.start >= 0.0) return true
            draft = if (key == '-' && draft.replace) NumberDraft("-", false) else draft.edit(key, decimals)
        }
        return true
    }

    val number = draft.value(range, decimals)
    val colors = RevoTheme.colors
    val gap = Arrangement.spacedBy(2.dp)
    val rowHeight = with(LocalDensity.current) { maxOf(42.dp, 24.sp.toDp() + 4.dp) }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            modifier.width(PadWidth)
                .focusRequester(focus)
                .onFocusChanged { if (!it.hasFocus) pending = null }
                .onKeyEvent(::handleKey)
                .focusable(),
            verticalArrangement = gap,
        ) {
            Row(
                Modifier.height(rowHeight),
                horizontalArrangement = gap,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NumberKey('X', labels.cancel, true, Modifier.width(40.dp)) { if (active) onCancel() }
                Row(
                    Modifier.weight(1f).fillMaxHeight()
                        .background(colors.panelHi)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
                ) {
                    if (number != null && preview != null) {
                        Box(Modifier.size(28.dp), Alignment.Center) { preview(number) }
                    }
                    NumberReadout(
                        draft, number != null,
                        Modifier.weight(1f, fill = false).revoShake(rejections.takeIf { it > 0 }, 3.dp),
                    )
                    if (unit.isNotEmpty()) Text(unit, color = colors.subText, fontSize = 12.sp, maxLines = 1)
                }
                NumberKey('=', labels.confirm, number != null, Modifier.width(40.dp)) {
                    if (active) number?.let(onConfirm)
                }
            }
            for (row in listOf("789B", "456C", "123<", ".0->")) {
                Row(Modifier.height(rowHeight), horizontalArrangement = gap) {
                    for (key in row) {
                        val description = when (key) {
                            'B' -> labels.backspace
                            'C' -> labels.clear
                            '<' -> labels.moveLeft
                            '>' -> labels.moveRight
                            else -> null
                        }
                        val enabled = when (key) {
                            'B', '<' -> draft.cursor > 0
                            '>' -> draft.cursor < draft.text.length
                            'C' -> draft.text.isNotEmpty()
                            '.' -> decimals > 0 && (draft.replace || '.' !in draft.text)
                            '-' -> range.start < 0
                            else -> true
                        }
                        NumberKey(key, description, enabled, Modifier.weight(1f)) {
                            if (active) {
                                focus.requestFocus()
                                draft = draft.edit(key, decimals)
                            }
                        }
                    }
                }
            }
        }
    }
}

private val PadWidth = 196.dp

@Composable
private fun NumberReadout(draft: NumberDraft, valid: Boolean, modifier: Modifier) {
    val colors = RevoTheme.colors
    val scroll = rememberScrollState()
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val caret = layout?.takeIf { it.layoutInput.text.text == draft.text }?.getCursorRect(draft.cursor)
    val inset = with(LocalDensity.current) { 2.dp.roundToPx() }
    LaunchedEffect(caret, scroll.viewportSize, inset) {
        val x = caret?.left?.toInt() ?: return@LaunchedEffect
        val width = scroll.viewportSize - 2 * inset
        if (width > 0) scroll.scrollTo(scroll.value.coerceIn(x - width + 1, x))
    }
    Text(
        draft.text,
        modifier.padding(horizontal = 1.dp).horizontalScroll(scroll).padding(horizontal = 2.dp)
            .drawBehind {
                if (caret != null && !draft.replace) {
                    drawLine(colors.accent, caret.topLeft, caret.bottomLeft, 1.5.dp.toPx())
                }
            },
        onTextLayout = { layout = it },
        color = when {
            !valid -> colors.error
            draft.replace -> colors.accent
            else -> colors.text
        },
        fontSize = if (draft.text.length > 6) 15.sp else 20.sp,
        fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false,
    )
}

/** Place in the same Box as the trigger. The host closes the popup on confirm or dismissal. */
@Composable
fun RevoNumberInputPopup(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    initialText: String,
    onConfirm: (Double) -> Unit,
    labels: RevoNumberInputLabels,
    range: ClosedFloatingPointRange<Double> = 0.0..Double.MAX_VALUE,
    decimals: Int = 0,
    unit: String = "",
    preview: (@Composable (Double) -> Unit)? = null,
) {
    DropdownSurface(
        expanded, onDismissRequest, minWidth = PadWidth, maxWidth = PadWidth, glass = true, verticalPadding = 0.dp,
    ) {
        NumberPad(
            initialText, onConfirm, onDismissRequest, labels, Modifier, range, decimals, unit, preview,
            active = expanded,
        )
    }
}

@Composable
private fun NumberKey(key: Char, description: String?, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = RevoTheme.colors
    val source = remember { MutableInteractionSource() }
    val background = when {
        key == '=' && enabled -> colors.accent
        description != null -> colors.panelHi
        else -> RevoTheme.compactSurface
    }
    val hover = when {
        key != '=' -> colors.accent
        colors.onAccent == Color.White -> Color.Black
        else -> Color.White
    }
    val tint = when {
        !enabled -> colors.subText.copy(alpha = 0.4f)
        key == '=' -> colors.onAccent
        description != null -> colors.accent
        else -> colors.text
    }
    Box(
        modifier.fillMaxHeight().semantics { if (description != null) contentDescription = description }
            .clickable(source, null, enabled, role = Role.Button, onClick = onClick)
            .pressScale(source).clipToBounds().liquidHighlight(source).background(background)
            .revoHover(enabled, color = hover),
        contentAlignment = Alignment.Center,
    ) {
        when (key) {
            '<', '>' -> RevoChevronIcon(false, Modifier.rotate(if (key == '<') 90f else -90f), tint, 24.dp)
            'B', 'X', '=' -> ActionGlyph(key, tint)
            else -> Text(if (key == '-') "±" else key.toString(), color = tint, fontSize = 19.sp, maxLines = 1)
        }
    }
}

@Composable
private fun ActionGlyph(key: Char, tint: Color) {
    Canvas(Modifier.size(22.dp)) {
        val u = size.width / 24f
        val path = Path().apply {
            when (key) {
                '=' -> {
                    moveTo(4 * u, 12 * u)
                    lineTo(10 * u, 18 * u)
                    lineTo(20 * u, 6 * u)
                }
                else -> {
                    if (key == 'B') {
                        moveTo(2 * u, 12 * u)
                        lineTo(8 * u, 4 * u)
                        lineTo(22 * u, 4 * u)
                        lineTo(22 * u, 20 * u)
                        lineTo(8 * u, 20 * u)
                        close()
                    }
                    val x = if (key == 'B') 14 * u else 12 * u
                    val r = if (key == 'B') 3 * u else 6 * u
                    moveTo(x - r, 12 * u - r)
                    lineTo(x + r, 12 * u + r)
                    moveTo(x - r, 12 * u + r)
                    lineTo(x + r, 12 * u - r)
                }
            }
        }
        drawPath(path, tint, style = Stroke(2 * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
