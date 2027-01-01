// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from ReveriePaint ui/components/ReDropdown.kt
package top.reverienook.revo.ui

import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberTransition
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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import kotlin.math.abs
import kotlin.math.roundToInt

private val DROPDOWN_FEATHER = 28.dp

internal data class MenuPlacement(
    val offset: IntOffset,
    val below: Boolean,
    val origin: TransformOrigin,
    val alignedRight: Boolean,
    val height: Int,
)

/** Position the visible card, excluding the shadow padding around the popup. */
internal fun placeMenu(
    anchor: IntRect,
    window: IntSize,
    menu: IntSize,
    direction: LayoutDirection,
    margin: Int,
    gap: Int,
    visibleY: IntRange? = null,
    opening: MenuPlacement? = null,
): MenuPlacement {
    val width = menu.width.coerceAtLeast(1)
    // The platform can shorten the popup before the IME has moved. Keep its opening
    // attachment and footprint, letting the moving edge push the field only as needed.
    val height = maxOf(menu.height, opening?.height ?: 1)
    val left = anchor.left
    val right = anchor.right - width
    val maxX = (window.width - width - margin).coerceAtLeast(margin)
    val alignRight = opening?.alignedRight ?: when (direction) {
        LayoutDirection.Rtl -> right in margin..maxX
        LayoutDirection.Ltr -> left !in margin..maxX
    }
    val x = (if (alignRight) right else left).coerceIn(margin, maxX)
    val minY = (visibleY?.first ?: 0) + margin
    val bottom = visibleY?.last ?: window.height
    val spaceBelow = bottom - anchor.bottom - margin
    val spaceAbove = anchor.top - minY
    val below = opening?.below ?: (spaceBelow >= height + gap || spaceBelow >= spaceAbove)
    val maxY = (bottom - height - margin).coerceAtLeast(minY)
    val y = (if (below) anchor.bottom + gap else anchor.top - height - gap).coerceIn(minY, maxY)
    val centerX = (anchor.left + anchor.right) * 0.5f
    val pivotX = ((centerX - x) / width).coerceIn(0.08f, 0.92f)
    return MenuPlacement(IntOffset(x, y), below, TransformOrigin(pivotX, if (below) 0f else 1f), alignRight, height)
}

// A focusable popup receives only the part of the IME that overlaps its own window.
// Sample the host instead, in the same coordinates as the trigger. The provider's
// windowSize may stay at its original value for the entire keyboard transition.
@Composable
private fun searchMenuBounds(): IntRange? {
    val height = LocalWindowInfo.current.containerSize.height
    if (height <= 0) return null
    val density = LocalDensity.current
    val bars = WindowInsets.systemBars
    val top = bars.getTop(density).coerceIn(0, height)
    val inset = maxOf(bars.getBottom(density), WindowInsets.ime.getBottom(density))
    val bottom by revoFloat(
        (height - inset).toFloat(), RevoTheme.motion.spatial(205, visibilityThreshold = 1f), "searchMenuBottom",
    )
    return top..bottom.roundToInt().coerceIn(top, height)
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
    scrollState: ScrollState? = null,
    header: (@Composable ColumnScope.() -> Unit)? = null,
    verticalPadding: Dp,
    scrollContent: Boolean = true,
    avoidIme: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    require(minWidth >= 0.dp && maxWidth >= minWidth)
    // Defer animation and placement state until the menu opens, keeping it through exit.
    val motion = RevoTheme.motion
    // Forget the old transition when closing instantly. Re-enabling motion must not mount
    // an invisible, focusable popup to finish an exit that was already dismissed.
    if (!expanded && motion == RevoMotion.Off) return
    val visibility = remember { MutableTransitionState(false) }
    if (!expanded && !visibility.currentState && visibility.isIdle) return

    val scroll = scrollState ?: rememberScrollState()
    var positioned by remember { mutableStateOf(false) }
    var resolvedOrigin by remember { mutableStateOf(TransformOrigin.Center) }

    visibility.targetState = expanded && positioned
    val transition = rememberTransition(visibility, "dropdown")
    val progress by transition.animateFloat(
        transitionSpec = { if (targetState) motion.popupSpring() else motion.popupExitSpec() },
        label = "menuBounds",
    ) { if (it) 1f else 0f }
    val opacity by transition.animateFloat(
        transitionSpec = { motion.effects(if (targetState) 115 else 105) },
        label = "menuOpacity",
    ) { if (it) 1f else 0f }

    val colors = RevoTheme.colors
    val density = LocalDensity.current
    val isDark = colors.panel.luminance() < 0.5f
    val shadowPadH = 12.dp
    // The platform can cap the whole popup (including the shadow) at the keyboard.
    val shadowPadV = if (avoidIme) 8.dp else 14.dp
    val shadowPadHPx = with(density) { shadowPadH.roundToPx() }
    val shadowPadVPx = with(density) { shadowPadV.roundToPx() }
    val marginPx = with(density) { 8.dp.roundToPx() }
    val gapPx = with(density) { 4.dp.roundToPx() }
    val visibleY = if (avoidIme) searchMenuBounds() else null
    val maxHeight = if (visibleY == null) 420.dp else with(density) {
        (visibleY.last - visibleY.first - 2 * marginPx).coerceAtLeast(1).toDp().coerceAtMost(420.dp)
    }
    // Give the field and results room to sit side by side as the keyboard comes up.
    // Drive both dimensions from the same animated edge, including a mid-flight reversal.
    val menuWidth = if (avoidIme) {
        lerp(maxWidth, maxOf(maxWidth, 440.dp), ((190.dp - maxHeight) / 70.dp).coerceIn(0f, 1f))
    } else maxWidth

    val opening = if (avoidIme) remember(density, LocalLayoutDirection.current) {
        mutableStateOf<MenuPlacement?>(null)
    } else null
    val positionProvider = remember(marginPx, gapPx, shadowPadHPx, shadowPadVPx, transformOrigin, visibleY, opening) {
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
                val placement = placeMenu(
                    anchorBounds, windowSize, visible, layoutDirection, marginPx, gapPx, visibleY, opening?.value,
                )
                if (opening != null && opening.value == null && visible.width > 1 && visible.height > 1) {
                    opening.value = placement
                }
                resolvedOrigin = transformOrigin ?: placement.origin
                positioned = true
                return placement.offset - IntOffset(shadowPadHPx, shadowPadVPx)
            }
        }
    }

    val startCorner = RevoTheme.corners.sm
    val endCorner = RevoTheme.corners.lg
    val morphCorner by remember(startCorner, endCorner, transition) {
        derivedStateOf { lerp(startCorner, endCorner, progress.coerceIn(0f, 1f)) }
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
                        // Use the same transform in both directions, including a mid-exit reopen.
                        val p = if (positioned) progress.coerceIn(0f, 1f) else 0f
                        scaleX = motion.popupStartScale + (1f - motion.popupStartScale) * p
                        scaleY = scaleX
                        this.transformOrigin = resolvedOrigin
                        alpha = if (positioned) opacity.coerceIn(0f, 1f) else 0f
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
                        .widthIn(min = minWidth, max = menuWidth)
                        .then(if (scrollContent) Modifier.width(IntrinsicSize.Max) else Modifier.width(menuWidth))
                        .then(modifier)
                        .heightIn(max = maxHeight)
                        .then(
                            if (scrollContent) Modifier.verticalFeatherEdge(
                                scroll,
                                backgroundColor = if (glass) Color.Unspecified else RevoTheme.popupSurface,
                                edgeHeight = DROPDOWN_FEATHER,
                            ).verticalScroll(scroll) else Modifier,
                        )
                        .padding(vertical = verticalPadding),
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
    DropdownItem(
        text, onClick, modifier, leadingIcon, trailingIcon, isDestructive, selected, enabled,
        textColor, iconColor, fontSize,
    )
}

@Composable
internal fun DropdownItem(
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
    fontSize: TextUnit,
    compact: Boolean = false,
    highlighted: Boolean = false,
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
    val targetItemBg = when {
        selected -> colors.accent.copy(alpha = 0.12f)
        highlighted -> colors.panelHi
        else -> Color.Transparent
    }

    val animatedTextColor by revoColor(
        targetValue = targetTextColor,
        animationSpec = RevoTheme.motion.colorSpec(),
        label = "reDropdownItemText",
    )
    val animatedIconColor by revoColor(
        targetValue = targetIconColor,
        animationSpec = RevoTheme.motion.colorSpec(),
        label = "reDropdownItemIcon",
    )
    val animatedBg by revoColor(
        targetValue = targetItemBg,
        animationSpec = RevoTheme.motion.colorSpec(),
        label = "reDropdownItemBg",
    )

    val itemShape = RevoTheme.corners.smoothShape(if (compact) 8.dp else 10.dp)
    val hover = when {
        RevoTheme.current.dark && isDestructive -> colors.error
        !RevoTheme.current.dark && selected -> Color.White
        else -> Color.Unspecified
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .controlPadding(horizontal = 6.dp, vertical = if (compact) 1.dp else 2.dp)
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
            .heightIn(min = if (compact) 36.dp else 42.dp)
            .controlPadding(horizontal = 10.dp, vertical = if (compact) 6.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            CompositionLocalProvider(LocalContentColor provides animatedIconColor, content = leadingIcon)
            Spacer(Modifier.width(10.dp))
        }
        Text(
            text = text,
            color = animatedTextColor,
            fontSize = fontSize,
            lineHeight = if (compact) 18.sp else TextUnit.Unspecified,
            fontWeight = when {
                selected -> FontWeight.SemiBold
                compact -> FontWeight.Normal
                else -> FontWeight.Medium
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (trailingIcon != null) {
            Spacer(Modifier.width(10.dp))
            CompositionLocalProvider(LocalContentColor provides animatedIconColor, content = trailingIcon)
        } else {
            val check = rememberCheckProgress(selected)
            // The gap and glyph share a single slot. A row at rest with no check keeps its full label width.
            CheckStroke(
                check, colors.accent,
                Modifier.clipToBounds().layout { child, bounds ->
                    val glyph = child.measure(bounds)
                    val extent = glyph.width + 10.dp.roundToPx()
                    val fraction = (check.value * 1.8f).coerceIn(0f, 1f)
                    val width = bounds.constrainWidth((extent * fraction).roundToInt())
                    layout(width, glyph.height) { glyph.placeRelative(width - glyph.width, 0) }
                }.size(16.dp),
            )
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
    val direction by revoFloat(
        targetValue = if (expanded) -1f else 1f,
        animationSpec = RevoTheme.motion.chevronSpec(),
        label = "chevronBend",
    )
    Spacer(
        modifier.size(size).drawWithCache {
            val unit = this.size.minDimension / 24f
            val path = Path()
            val stroke = Stroke(1.7f * unit, cap = StrokeCap.Round, join = StrokeJoin.Round)
            onDrawBehind {
                if (unit <= 0f) return@onDrawBehind
                // Fold through a horizontal line instead of pointing sideways during expansion.
                val bend = direction.coerceIn(-1f, 1f)
                val half = (6f + 1.5f * (1f - abs(bend))) * unit
                val dy = 3f * unit * bend
                path.rewind()
                path.moveTo(center.x - half, center.y - dy)
                path.lineTo(center.x, center.y + dy)
                path.lineTo(center.x + half, center.y - dy)
                drawPath(path, tint, style = stroke)
            }
        },
    )
}
