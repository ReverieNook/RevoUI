// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from ReveriePaint ui/components/ReDialogs.kt and ReComponents.kt
package top.reverienook.revo.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/** Applies the dialog background and optional glass border without opening a window. */
@Composable
fun Modifier.revoDialogSurface(
    shape: Shape = RevoSmoothCornerShape(RevoTheme.corners.dialog),
    containerColor: Color = RevoTheme.popupSurface,
    useGlassBorder: Boolean = true,
): Modifier {
    val colors = RevoTheme.colors
    val isDark = colors.panel.luminance() < 0.5f
    val motion = RevoTheme.motion
    val enter = remember { Animatable(if (motion == RevoMotion.Off) 1f else 0f) }
    LaunchedEffect(motion) {
        if (motion == RevoMotion.Off) {
            enter.snapTo(1f)
        } else {
            enter.animateTo(1f, motion.popupSpring())
        }
    }
    return this
        .graphicsLayer {
            val p = enter.value.coerceIn(0f, 1f)
            scaleX = motion.popupStartScale + (1f - motion.popupStartScale) * p
            scaleY = scaleX
            alpha = p
        }
        .shadow(
            elevation = if (isDark) 24.dp else 18.dp,
            shape = shape,
            spotColor = Color.Black.copy(alpha = if (isDark) 0.46f else 0.16f),
            ambientColor = Color.Black.copy(alpha = 0.10f),
            clip = false,
        )
        .clip(shape)
        .background(containerColor)
        .then(if (useGlassBorder) Modifier.glassBorder(shape) else Modifier)
}

/** A modal window with a separate hit target for the backdrop, outside the card's semantics. */
@Composable
private fun ModalWindow(
    onDismissRequest: () -> Unit,
    alignment: Alignment,
    dismissOnBackdropTap: Boolean,
    content: @Composable BoxScope.() -> Unit,
) {
    val dismiss by rememberUpdatedState(onDismissRequest)
    val colors = RevoTheme.colors
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = dismissOnBackdropTap,
        ),
    ) {
        CompositionLocalProvider(LocalContentColor provides colors.text, LocalFixedSurface provides true) {
            Box(Modifier.fillMaxSize().imePadding(), contentAlignment = alignment) {
                if (dismissOnBackdropTap) {
                    Box(Modifier.matchParentSize().pointerInput(Unit) { detectTapGestures { dismiss() } })
                }
                content()
            }
        }
    }
}

// Hit test the card before its backdrop without consuming input intended for child controls.
private fun Modifier.modalContent() = pointerInput(Unit) {
    awaitPointerEventScope { while (true) awaitPointerEvent() }
}

/** Centered modal container. Remove it from composition in [onDismissRequest] to close it. */
@Composable
fun RevoDialogSurface(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    minWidth: Dp = 280.dp,
    maxWidth: Dp = 440.dp,
    shape: Shape = RevoSmoothCornerShape(RevoTheme.corners.dialog),
    containerColor: Color = RevoTheme.popupSurface,
    dismissOnBackdropTap: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalWindow(onDismissRequest, Alignment.Center, dismissOnBackdropTap) {
        Column(
            Modifier.padding(20.dp)
                .widthIn(min = minWidth.coerceAtMost(maxWidth), max = maxWidth)
                .then(modifier).fillMaxWidth()
                .revoDialogSurface(shape, containerColor)
                .modalContent()
                .padding(22.dp),
            content = content,
        )
    }
}

/** A two-action dialog. The caller decides whether to close it after [onConfirm]. */
@Composable
fun RevoConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    cancelText: String,
    onConfirm: () -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    isDestructive: Boolean = false,
    confirmEnabled: Boolean = true,
    icon: (@Composable () -> Unit)? = null,
) {
    val colors = RevoTheme.colors
    val accent = if (isDestructive) colors.error else colors.accent
    RevoDialogSurface(onDismissRequest, modifier, maxWidth = 360.dp) {
        Column(Modifier.revoResize().verticalScroll(rememberScrollState())) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) {
                    Box(
                        Modifier.size(38.dp).background(accent.copy(alpha = 0.14f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        CompositionLocalProvider(LocalContentColor provides accent, content = icon)
                    }
                    Spacer(Modifier.width(12.dp))
                }
                Text(title, color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(14.dp))
            Text(message, color = colors.subText, fontSize = 13.5.sp, lineHeight = 19.sp)
            Spacer(Modifier.height(22.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RevoTextButton(onDismissRequest, contentColor = colors.subText) {
                    Text(cancelText)
                }
                RevoTextButton(onConfirm, primary = true, enabled = confirmEnabled, containerColor = accent) {
                    Text(confirmText, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/** Keep this composable mounted and change [visible] so the exit transition can finish. */
@Composable
fun RevoPanel(
    visible: Boolean,
    title: String,
    closeDescription: String,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    opacity: Float = 0.95f,
    content: @Composable ColumnScope.() -> Unit,
) {
    val motion = RevoTheme.motion
    val state = remember { MutableTransitionState(false) }
    state.targetState = visible
    if (!visible && state.isIdle && !state.currentState) return
    val colors = RevoTheme.colors
    val shape = RevoSmoothCornerShape(topStart = RevoTheme.corners.dialog, topEnd = RevoTheme.corners.dialog)
    ModalWindow(onDismissRequest, Alignment.BottomCenter, dismissOnBackdropTap = true) {
        AnimatedVisibility(
            visibleState = state,
            enter = if (motion == RevoMotion.Off) EnterTransition.None
            else fadeIn(motion.effects(115)) + slideInVertically(motion.popupSpring()) { it / 5 },
            exit = if (motion == RevoMotion.Off) ExitTransition.None
            else fadeOut(motion.effects(105)) + slideOutVertically(motion.popupExitSpec()) { it / 5 },
        ) {
            Column(
                modifier.widthIn(max = 560.dp).fillMaxWidth().clip(shape)
                    .background(colors.panel.copy(alpha = opacity.coerceIn(0f, 1f)))
                    .modalContent().revoResize(Alignment.TopCenter).navigationBarsPadding().padding(bottom = 12.dp),
            ) {
                Box(
                    Modifier.padding(top = 8.dp, bottom = 2.dp).align(Alignment.CenterHorizontally)
                        .size(36.dp, 4.dp).background(colors.hairline, CircleShape),
                )
                Row(
                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RevoSwap(title, Modifier.weight(1f), distance = 6.dp) { label ->
                        Text(label, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    }
                    RevoIconButton(closeDescription, onDismissRequest) { tint, size ->
                        RevoCloseMark(tint, size)
                    }
                }
                content()
            }
        }
    }
}

@Composable
internal fun RevoCloseMark(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val a = Offset(this.size.width, this.size.height) * 0.28f
        val b = a.copy(y = -a.y)
        drawLine(tint, center - a, center + a, 1.8.dp.toPx(), StrokeCap.Round)
        drawLine(tint, center - b, center + b, 1.8.dp.toPx(), StrokeCap.Round)
    }
}
