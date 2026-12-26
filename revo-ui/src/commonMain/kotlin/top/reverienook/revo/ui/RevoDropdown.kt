// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from ReveriePaint ui/components/ReDropdown.kt
package top.reverienook.revo.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties

private val DROPDOWN_FEATHER = 28.dp

internal data class MenuPlacement(val offset: IntOffset, val below: Boolean, val origin: TransformOrigin)

/** Position the visible card, excluding the shadow padding around the popup. */
internal fun placeMenu(
    anchor: IntRect,
    window: IntSize,
    menu: IntSize,
    direction: LayoutDirection,
    margin: Int,
    gap: Int,
): MenuPlacement {
    val width = menu.width.coerceAtLeast(1)
    val height = menu.height.coerceAtLeast(1)
    val left = anchor.left
    val right = anchor.right - width
    val maxX = (window.width - width - margin).coerceAtLeast(margin)
    val preferred = if (direction == LayoutDirection.Rtl) right else left
    val alternate = if (direction == LayoutDirection.Rtl) left else right
    val x = (if (preferred in margin..maxX) preferred else alternate).coerceIn(margin, maxX)
    val spaceBelow = window.height - anchor.bottom - margin
    val spaceAbove = anchor.top - margin
    val below = spaceBelow >= height + gap || spaceBelow >= spaceAbove
    val maxY = (window.height - height - margin).coerceAtLeast(margin)
    val y = (if (below) anchor.bottom + gap else anchor.top - height - gap).coerceIn(margin, maxY)
    val centerX = (anchor.left + anchor.right) * 0.5f
    val pivotX = ((centerX - x) / width).coerceIn(0.08f, 0.92f)
    return MenuPlacement(IntOffset(x, y), below, TransformOrigin(pivotX, if (below) 0f else 1f))
}

/** Place in a Box with the trigger. The default shape and pivot animate from the anchor. */
@Composable
fun RevoDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape? = null,
    transformOrigin: TransformOrigin? = null,
    minWidth: Dp = 160.dp,
    maxWidth: Dp = 280.dp,
    glass: Boolean = false,
    scrollState: ScrollState = rememberScrollState(),
    header: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    DropdownSurface(
        expanded, onDismissRequest, modifier, shape, transformOrigin, minWidth, maxWidth, glass,
        scrollState, header, verticalPadding = 4.dp, content = content,
    )
}

@Composable
internal fun DropdownSurface(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape? = null,
    transformOrigin: TransformOrigin? = null,
    minWidth: Dp = 160.dp,
    maxWidth: Dp = 280.dp,
    glass: Boolean = false,
    scrollState: ScrollState = rememberScrollState(),
    header: (@Composable ColumnScope.() -> Unit)? = null,
    verticalPadding: Dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    require(minWidth >= 0.dp && maxWidth >= minWidth)
    val motion = RevoTheme.motion
    val progress = remember { Animatable(0f) }
    var keepMounted by remember { mutableStateOf(expanded) }
    var positioned by remember { mutableStateOf(false) }
    var anchorSize by remember { mutableStateOf(IntSize.Zero) }
    var menuSize by remember { mutableStateOf(IntSize.Zero) }
    var openBelow by remember { mutableStateOf(true) }

    var resolvedOrigin by remember { mutableStateOf(TransformOrigin.Center) }

    LaunchedEffect(expanded, positioned, motion) {
        if (expanded) {
            keepMounted = true
            if (!positioned) return@LaunchedEffect
            if (motion == RevoMotion.Off) {
                progress.snapTo(1f)
            } else {
                progress.animateTo(1f, motion.popupSpring())
            }
        } else if (keepMounted) {
            if (!positioned || motion == RevoMotion.Off) {
                progress.snapTo(0f)
            } else {
                progress.animateTo(0f, motion.popupExitSpec())
            }
            keepMounted = false
            positioned = false
        }
    }

    if (!expanded && !keepMounted) {
        return
    }

    val colors = RevoTheme.colors
    val density = LocalDensity.current
    val isDark = colors.panel.luminance() < 0.5f
    val shadowPadH = 12.dp
    val shadowPadV = 14.dp
    val shadowPadHPx = with(density) { shadowPadH.roundToPx() }
    val shadowPadVPx = with(density) { shadowPadV.roundToPx() }
    val marginPx = with(density) { 8.dp.roundToPx() }
    val gapPx = with(density) { 4.dp.roundToPx() }

    val positionProvider = remember(marginPx, gapPx, shadowPadHPx, shadowPadVPx, transformOrigin) {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize,
            ): IntOffset {
                val visible = IntSize(
                    (popupContentSize.width - shadowPadHPx * 2).coerceAtLeast(1),
                    (popupContentSize.height - shadowPadVPx * 2).coerceAtLeast(1),
                )
                val placement = placeMenu(anchorBounds, windowSize, visible, layoutDirection, marginPx, gapPx)
                anchorSize = IntSize(anchorBounds.width, anchorBounds.height)
                menuSize = visible
                openBelow = placement.below
                resolvedOrigin = transformOrigin ?: placement.origin
                positioned = true
                return placement.offset - IntOffset(shadowPadHPx, shadowPadVPx)
            }
        }
    }

    val startCorner = RevoTheme.corners.sm
    val endCorner = RevoTheme.corners.lg
    val morphCorner by remember(startCorner, endCorner) {
        derivedStateOf { lerp(startCorner, endCorner, progress.value.coerceIn(0f, 1f)) }
    }
    val effectiveShape = shape ?: RevoSmoothCornerShape(morphCorner)
    val spotShadowColor = Color.Black.copy(alpha = if (isDark) 0.36f else 0.14f)

    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = { if (expanded) onDismissRequest() },
        properties = PopupProperties(focusable = true),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = shadowPadH, vertical = shadowPadV),
        ) {
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        val p = progress.value
                        val aw = anchorSize.width.toFloat()
                        val ah = anchorSize.height.toFloat()
                        val mw = menuSize.width.coerceAtLeast(1).toFloat()
                        val mh = menuSize.height.coerceAtLeast(1).toFloat()
                        val startScaleX = if (aw > 0f && menuSize.width > 0) {
                            (aw / mw).coerceIn(0.38f, 0.88f)
                        } else {
                            0.55f
                        }
                        val startScaleY = if (ah > 0f && menuSize.height > 0) {
                            (ah / mh).coerceIn(0.18f, 0.52f)
                        } else {
                            0.30f
                        }
                        scaleX = startScaleX + (1f - startScaleX) * p
                        scaleY = startScaleY + (1f - startScaleY) * p
                        this.transformOrigin = resolvedOrigin
                        alpha = if (!positioned) {
                            0f
                        } else if (expanded) {
                            (p / 0.30f).coerceIn(0f, 1f)
                        } else {
                            (p / 0.45f).coerceIn(0f, 1f)
                        }
                    }
                    .shadow(
                        elevation = 12.dp,
                        shape = effectiveShape,
                        spotColor = spotShadowColor,
                        ambientColor = Color.Black.copy(alpha = if (isDark) 0.16f else 0.06f),
                        clip = false,
                    )
                    .then(
                        if (glass) {
                            Modifier.glassSurface(RevoGlass.Popup, effectiveShape)
                        } else {
                            Modifier.clip(effectiveShape).background(RevoTheme.popupSurface)
                                .border(0.75.dp, colors.hairline, effectiveShape)
                        },
                    ),
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(min = minWidth, max = maxWidth)
                        .width(IntrinsicSize.Max)
                        .then(modifier)
                        .heightIn(max = 420.dp)
                        // 内容超出最大高度时上下边缘羽化, 让人一眼看出"还能继续滑"
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            val feather = minOf(DROPDOWN_FEATHER.toPx(), size.height / 2f)
                            if (scrollState.value > 0) {
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(Color.Transparent, Color.Black),
                                        startY = 0f,
                                        endY = feather,
                                    ),
                                    size = Size(size.width, feather),
                                    blendMode = BlendMode.DstIn,
                                )
                            }
                            if (scrollState.value < scrollState.maxValue) {
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(Color.Black, Color.Transparent),
                                        startY = size.height - feather,
                                        endY = size.height,
                                    ),
                                    topLeft = Offset(0f, size.height - feather),
                                    size = Size(size.width, feather),
                                    blendMode = BlendMode.DstIn,
                                )
                            }
                        }
                        .verticalScroll(scrollState)
                        .padding(vertical = verticalPadding)
                        .graphicsLayer {
                            val p = progress.value
                            alpha = if (!positioned) 0f else ((p - 0.14f) / 0.50f).coerceIn(0f, 1f)
                            val slidePx = (if (openBelow) -8.dp else 8.dp).toPx()
                            translationY = (1f - p.coerceIn(0f, 1.05f)) * slidePx
                        },
                ) {
                    CompositionLocalProvider(LocalFixedSurface provides true) {
                        if (header != null) {
                            header()
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = colors.hairline,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                        content()
                    }
                }
            }
        }
    }
}

/**
 * 统一弹出菜单项：修正圆角裁剪与点击波纹次序、最小 42dp 触控高度、语义错误色与单选对勾。
 */
@Composable
fun RevoDropdownMenuItem(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    isDestructive: Boolean = false,
    selected: Boolean = false,
    enabled: Boolean = true,
    textColor: Color? = null,
    iconColor: Color? = null,
    fontSize: TextUnit = 13.5.sp,
) {
    val colors = RevoTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val targetTextColor = when {
        textColor != null -> textColor
        isDestructive -> colors.error
        selected -> colors.accent
        else -> colors.text
    }
    val targetIconColor = when {
        iconColor != null -> iconColor
        isDestructive -> colors.error
        selected -> colors.accent
        else -> colors.icon
    }
    val targetItemBg = if (selected) colors.accent.copy(alpha = 0.12f) else Color.Transparent

    val animatedTextColor by animateColorAsState(
        targetValue = targetTextColor,
        animationSpec = RevoTheme.motion.colorSpec(),
        label = "reDropdownItemText",
    )
    val animatedIconColor by animateColorAsState(
        targetValue = targetIconColor,
        animationSpec = RevoTheme.motion.colorSpec(),
        label = "reDropdownItemIcon",
    )
    val animatedBg by animateColorAsState(
        targetValue = targetItemBg,
        animationSpec = RevoTheme.motion.colorSpec(),
        label = "reDropdownItemBg",
    )

    val itemShape = RevoTheme.corners.smoothShape(10.dp)
    val hover = when {
        RevoTheme.current.dark && isDestructive -> colors.error
        !RevoTheme.current.dark && selected -> Color.White
        else -> Color.Unspecified
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .controlPadding(horizontal = 6.dp, vertical = 2.dp)
            .then(if (enabled) Modifier.pressScale(interaction, pressedScale = 0.97f) else Modifier)
            .graphicsLayer { if (!enabled) alpha = 0.4f }
            .clip(itemShape)
            .background(animatedBg)
            .revoHover(enabled, color = hover)
            .semantics { this.selected = selected }
            .clickable(
                role = Role.Button,
                enabled = enabled,
                interactionSource = interaction,
                indication = LocalIndication.current,
                onClick = onClick,
            )
            .heightIn(min = 42.dp)
            .controlPadding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (leadingIcon != null) {
            CompositionLocalProvider(LocalContentColor provides animatedIconColor, content = leadingIcon)
        }
        Text(
            text = text,
            color = animatedTextColor,
            fontSize = fontSize,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (trailingIcon != null) {
            CompositionLocalProvider(LocalContentColor provides animatedIconColor, content = trailingIcon)
        } else if (selected) {
            MenuMark(isCheck = true, colors.accent, Modifier.size(16.dp))
        }
    }
}

/** Disclosure arrow driven by [expanded]. The surrounding control owns the click action. */
@Composable
fun RevoChevronIcon(
    expanded: Boolean,
    modifier: Modifier = Modifier,
    tint: Color = RevoTheme.colors.icon,
    size: Dp = 14.dp,
) {
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = RevoTheme.motion.chevronSpec(),
        label = "reChevronRotation",
    )
    MenuMark(isCheck = false, tint, modifier.size(size).graphicsLayer { rotationZ = rotation })
}

@Composable
internal fun MenuMark(isCheck: Boolean, tint: Color, modifier: Modifier) {
    Canvas(modifier) {
        val unit = size.minDimension / 24f
        val path = Path().apply {
            if (isCheck) {
                moveTo(5 * unit, 12 * unit)
                lineTo(10 * unit, 17 * unit)
                lineTo(20 * unit, 7 * unit)
            } else {
                moveTo(6 * unit, 9 * unit)
                lineTo(12 * unit, 15 * unit)
                lineTo(18 * unit, 9 * unit)
            }
        }
        drawPath(path, tint, style = Stroke(1.7f * unit, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
