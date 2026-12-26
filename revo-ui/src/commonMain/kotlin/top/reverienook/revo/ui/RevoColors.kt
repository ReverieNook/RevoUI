// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from ReveriePaint ui/theme/Theme.kt
package top.reverienook.revo.ui

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import com.materialkolor.hct.Hct
import com.materialkolor.scheme.SchemeMonochrome
import com.materialkolor.scheme.SchemeTonalSpot

// The compact dropdown trigger defines the resting tone of controls on a light card.
internal const val CompactSurfaceAlpha = 0.55f

/** Base surface palettes for light and dark themes. */
enum class RevoPalette { Morandi, Neutral, Earth, Glow }

/** Contrast preference used when resolving the theme palette. */
enum class RevoContrast { Soft, Standard, High }

/** Resolved semantic colors. Use [panel] for a group and [panelHi] for controls inside it. */
@Immutable
data class RevoColors(
    val bg: Color, // app / page background
    val panel: Color, // panels, rails, top bar
    val panelHi: Color, // neutral controls inside panels, including fields and tracks
    val accent: Color, // selection, primary actions
    val accentHi: Color = accent, // brighter accent (borders, pressed)
    val onAccent: Color = Color.White, // text/icon on accent (usually white)
    val text: Color, // primary text
    val subText: Color, // secondary text, labels
    val border: Color, // hairline separators
    val icon: Color, // idle icons
    val scrim: Color, // full-screen backdrop over the canvas
    val error: Color = Color(0xFFD46A6A), // destructive / error actions
    val hairline: Color = Color(0x1FFFFFFF), // functional subtle hairline dividers & strokes
    val warning: Color = Color(0xFFD97757), // warning / caution highlights
)

/** Neutral graphite surfaces with a misty blue default accent. */
private val MorandiDarkColors =
    RevoColors(
        bg = Color(0xFF141416), // Procreate deep graphite background
        panel = Color(0xFF1E1E22), // Sleek dark graphite panel (iPadOS dark chrome)
        panelHi = Color(0xFF2A2A2E), // Raised surfaces, cards, slider tracks
        accent = Color(0xFF879ED1), // Morandi signature periwinkle blue
        accentHi = Color(0xFFA5B8E2),
        onAccent = Color(0xFF262D38),
        text = Color(0xFFF5F5F7), // Crisp readable off-white text
        subText = Color(0xFF8E8E93), // Apple secondary label gray
        border = Color.Transparent, // Borderless studio aesthetic (relies on elevation & tonal steps)
        icon = Color(0xFF98989D), // Apple neutral silver icon
        scrim = Color(0x80000000),
        error = Color(0xFFD46A6A),
        hairline = Color(0x1FFFFFFF),
        warning = Color(0xFFD97757),
    )

/** Default iOS Light palette - soft Morandi warm studio workspace with balanced contrast. */
private val MorandiLightColors =
    RevoColors(
        bg = Color(0xFFF2F2F7), // iOS Grouped Background: refined light gray
        panel = Color(0xFFF7F7F9), // Soft warm off-white panels (eliminates harsh pure white glare)
        panelHi = Color(0xFFEAEAEE), // Refined raised surface gray
        accent = Color(0xFF879ED1), // Morandi signature periwinkle blue
        accentHi = Color(0xFF6F86B8),
        onAccent = Color(0xFF262D38),
        text = Color(0xFF242426), // Deep warm graphite text (replaces harsh #000000)
        subText = Color(0xFF8A8A8E), // Morandi balanced secondary label gray
        border = Color.Transparent, // Borderless studio aesthetic
        icon = Color(0xFF636366), // Balanced medium graphite icon (eliminates excessive contrast)
        scrim = Color(0x3D000000),
        error = Color(0xFFD04444),
        hairline = Color(0x1A000000),
        warning = Color(0xFFC25E3C),
    )

private fun blendColors(base: Color, tint: Color, tintWeight: Float): Color {
    val r = base.red * (1f - tintWeight) + tint.red * tintWeight
    val g = base.green * (1f - tintWeight) + tint.green * tintWeight
    val b = base.blue * (1f - tintWeight) + tint.blue * tintWeight
    return Color(red = r, green = g, blue = b, alpha = base.alpha)
}

// Keep each palette's tint. Only lift dim labels, using the brightest neutral control as the background.
private fun Color.readableOnDark(background: Color, text: Color): Color {
    val minimum = (background.luminance() + 0.05f) * 4.5f - 0.05f
    if (luminance() >= minimum) return this
    var low = 0f
    var high = 1f
    repeat(8) {
        val mid = (low + high) / 2f
        if (blendColors(this, text, mid).luminance() >= minimum) high = mid else low = mid
    }
    return blendColors(this, text, high)
}

private fun colorToHsl(color: Color): FloatArray {
    val r = color.red
    val g = color.green
    val b = color.blue
    val max = maxOf(r, maxOf(g, b))
    val min = minOf(r, minOf(g, b))
    val d = max - min
    val l = (max + min) / 2f
    var h = 0f
    var s = 0f

    if (d > 0.0001f) {
        s = if (l > 0.5f) d / (2f - max - min) else d / (max + min)
        h = when (max) {
            r -> ((g - b) / d + (if (g < b) 6f else 0f))
            g -> ((b - r) / d + 2f)
            else -> ((r - g) / d + 4f)
        } * 60f
    }
    return floatArrayOf(h, s, l)
}

private fun hslToColor(h: Float, s: Float, l: Float, alpha: Float = 1f): Color {
    val hNorm = ((h % 360f) + 360f) % 360f / 360f
    val sNorm = s.coerceIn(0f, 1f)
    val lNorm = l.coerceIn(0f, 1f)

    if (sNorm <= 0.0001f) {
        return Color(red = lNorm, green = lNorm, blue = lNorm, alpha = alpha)
    }

    val q = if (lNorm < 0.5f) lNorm * (1f + sNorm) else lNorm + sNorm - lNorm * sNorm
    val p = 2f * lNorm - q

    fun hueToRgb(t: Float): Float {
        var tc = t
        if (tc < 0f) tc += 1f
        if (tc > 1f) tc -= 1f
        return when {
            tc < 1f / 6f -> p + (q - p) * 6f * tc
            tc < 1f / 2f -> q
            tc < 2f / 3f -> p + (q - p) * (2f / 3f - tc) * 6f
            else -> p
        }
    }

    val r = hueToRgb(hNorm + 1f / 3f)
    val g = hueToRgb(hNorm)
    val b = hueToRgb(hNorm - 1f / 3f)
    return Color(red = r, green = g, blue = b, alpha = alpha)
}

private fun optimalTextColor(bg: Color): Color {
    val lum = bg.luminance()
    val hsl = colorToHsl(bg)
    val isLight = lum > 0.30f || hsl[2] > 0.55f
    if (!isLight) {
        return Color.White
    }
    val hue = hsl[0]
    val sat = hsl[1]
    val tintSat = (sat * 0.35f).coerceIn(0.08f, 0.22f)
    return hslToColor(hue, tintSat, 0.18f)
}

/** Resolve a user seed once, just as the system resolves a wallpaper into a Material primary. */
internal fun monetPrimary(seed: Color, isDark: Boolean): Color {
    val source = Hct.fromInt(seed.toArgb())
    // A gray seed has no meaningful hue. Expanding its chroma would invent a color.
    val scheme = if (source.chroma < 4.0) {
        SchemeMonochrome(source, isDark, contrastLevel = 0.0)
    } else {
        SchemeTonalSpot(source, isDark, contrastLevel = 0.0)
    }
    return Color(scheme.primary)
}

/**
 * Computes the semantic onAccent color for the given accent color.
 */
internal fun foreground(accent: Color): Color {
    val candidate = optimalTextColor(accent)
    val a = accent.luminance()
    val b = candidate.luminance()
    // Pre-resolved, mid-tone colors are not necessarily Material primary tones.
    if ((maxOf(a, b) + 0.05f) / (minOf(a, b) + 0.05f) >= 4.5f) return candidate
    return if (a > 0.179f) Color.Black else Color.White
}

/** Keep small labels readable even when the caller supplies a primary close to the surface color. */
internal fun RevoColors.tintedText(surface: Color, tint: Color = accent): Color {
    val fill = when {
        !surface.isSpecified -> panel
        surface.alpha < 1f -> surface.compositeOver(panel)
        else -> surface
    }
    val background = fill.luminance()
    fun readable(ink: Color): Boolean {
        val value = ink.luminance()
        return (maxOf(background, value) + 0.05f) >= 4.5f * (minOf(background, value) + 0.05f)
    }
    val tinted = blendColors(text, tint, 0.65f)
    return when {
        readable(tinted) -> tinted
        readable(text) -> text
        else -> foreground(fill)
    }
}

/** Apply the selected surface style and contrast to an already resolved Material primary. */
internal fun buildThemeColors(
    isDark: Boolean,
    accent: Color,
    contrast: RevoContrast = RevoContrast.Standard,
    style: RevoPalette = RevoPalette.Morandi,
): RevoColors {
    val hsl = colorToHsl(accent)
    val accentSat = hsl[1]
    val hue = if (accentSat == 0f) 220f else hsl[0]

    val baseColors: RevoColors = if (isDark) {
        when (style) {
            RevoPalette.Neutral -> {
                when (contrast) {
                    RevoContrast.Soft -> MorandiDarkColors.copy(
                        bg = Color(0xFF161619),
                        panel = Color(0xFF222226),
                        panelHi = Color(0xFF2D2D32),
                        text = Color(0xFFE2E2E6),
                        subText = Color(0xFF828286),
                        icon = Color(0xFF88888D),
                    )
                    RevoContrast.High -> MorandiDarkColors.copy(
                        bg = Color(0xFF101012),
                        panel = Color(0xFF161618),
                        panelHi = Color(0xFF242428),
                        text = Color(0xFFFFFFFF),
                        subText = Color(0xFF9E9EA4),
                        icon = Color(0xFFAFAFB5),
                    )
                    else -> MorandiDarkColors
                }
            }
            RevoPalette.Earth -> {
                // 大地暖调：底色向琥珀大地暖色相偏移 (~38°)，温润低饱和
                val earthHue = (hue * 0.25f + 38f * 0.75f) % 360f
                val earthSat = 0.11f
                when (contrast) {
                    RevoContrast.Soft -> RevoColors(
                        bg = hslToColor(earthHue, earthSat, 0.10f),
                        panel = hslToColor(earthHue, earthSat, 0.145f),
                        panelHi = hslToColor(earthHue, earthSat, 0.19f),
                        accent = accent,
                        text = Color(0xFFEDE8E0),
                        subText = Color(0xFF968F84),
                        border = hslToColor(earthHue, earthSat, 0.28f).copy(alpha = 0.25f),
                        icon = Color(0xFFA39C91),
                        scrim = Color(0x80000000),
                    )
                    RevoContrast.High -> RevoColors(
                        bg = hslToColor(earthHue, earthSat, 0.065f),
                        panel = hslToColor(earthHue, earthSat, 0.105f),
                        panelHi = hslToColor(earthHue, earthSat, 0.165f),
                        accent = accent,
                        text = Color(0xFFFAF6EE),
                        subText = Color(0xFFAA9F92),
                        border = hslToColor(earthHue, earthSat, 0.35f).copy(alpha = 0.35f),
                        icon = Color(0xFFB5ACA0),
                        scrim = Color(0x80000000),
                    )
                    else -> RevoColors(
                        bg = hslToColor(earthHue, earthSat, 0.08f),
                        panel = hslToColor(earthHue, earthSat, 0.125f),
                        panelHi = hslToColor(earthHue, earthSat, 0.18f),
                        accent = accent,
                        text = Color(0xFFF5F1E8),
                        subText = Color(0xFF9E978C),
                        border = hslToColor(earthHue, earthSat, 0.30f).copy(alpha = 0.30f),
                        icon = Color(0xFFA8A196),
                        scrim = Color(0x80000000),
                    )
                }
            }
            RevoPalette.Glow -> {
                // 明澈通透：极深纯粹黑阶，通透微冷高对比与光影质感
                val coolHue = if (accentSat > 0.05f) hue else 220f
                val glowSat = 0.08f
                when (contrast) {
                    RevoContrast.Soft -> RevoColors(
                        bg = hslToColor(coolHue, glowSat, 0.08f),
                        panel = hslToColor(coolHue, glowSat, 0.13f),
                        panelHi = hslToColor(coolHue, glowSat, 0.18f),
                        accent = accent,
                        text = Color(0xFFF2F4F8),
                        subText = Color(0xFF8C93A4),
                        border = Color(0x24FFFFFF),
                        icon = Color(0xFF98A0B2),
                        scrim = Color(0x80000000),
                    )
                    RevoContrast.High -> RevoColors(
                        bg = Color(0xFF0A0B0E),
                        panel = Color(0xFF13151A),
                        panelHi = Color(0xFF1F222A),
                        accent = accent,
                        text = Color(0xFFFFFFFF),
                        subText = Color(0xFFA6AFBF),
                        border = Color(0x38FFFFFF),
                        icon = Color(0xFFB8C0D2),
                        scrim = Color(0x80000000),
                    )
                    else -> RevoColors(
                        bg = Color(0xFF0F1014),
                        panel = Color(0xFF181A20),
                        panelHi = Color(0xFF242730),
                        accent = accent,
                        text = Color(0xFFF6F8FC),
                        subText = Color(0xFF939BAA),
                        border = Color(0x2BFFFFFF),
                        icon = Color(0xFFA0A8B8),
                        scrim = Color(0x80000000),
                    )
                }
            }
            RevoPalette.Morandi -> {
                // MORANDI_TINTED (默认 - 莫兰迪微浸润风格)
                // 按主色调色相推导低饱和表面 (8%~13% 饱和度上限)
                val tintSat = if (accentSat == 0f) 0f else (accentSat * 0.40f).coerceIn(0.08f, 0.13f)
                when (contrast) {
                    RevoContrast.Soft -> RevoColors(
                        bg = hslToColor(hue, tintSat, 0.10f),
                        panel = hslToColor(hue, tintSat, 0.145f),
                        panelHi = hslToColor(hue, tintSat, 0.19f),
                        accent = accent,
                        text = hslToColor(hue, 0.04f, 0.90f),
                        subText = hslToColor(hue, 0.08f, 0.55f),
                        border = hslToColor(hue, tintSat, 0.28f).copy(alpha = 0.25f),
                        icon = hslToColor(hue, 0.06f, 0.62f),
                        scrim = Color(0x80000000),
                    )
                    RevoContrast.High -> RevoColors(
                        bg = hslToColor(hue, tintSat, 0.065f),
                        panel = hslToColor(hue, tintSat, 0.105f),
                        panelHi = hslToColor(hue, tintSat, 0.16f),
                        accent = accent,
                        text = Color(0xFFFFFFFF),
                        subText = hslToColor(hue, 0.08f, 0.65f),
                        border = hslToColor(hue, tintSat, 0.35f).copy(alpha = 0.35f),
                        icon = hslToColor(hue, 0.08f, 0.72f),
                        scrim = Color(0x80000000),
                    )
                    else -> RevoColors(
                        bg = hslToColor(hue, tintSat, 0.08f),
                        panel = hslToColor(hue, tintSat, 0.125f),
                        panelHi = hslToColor(hue, tintSat, 0.175f),
                        accent = accent,
                        text = hslToColor(hue, 0.04f, 0.95f),
                        subText = hslToColor(hue, 0.08f, 0.60f),
                        border = hslToColor(hue, tintSat, 0.30f).copy(alpha = 0.30f),
                        icon = hslToColor(hue, 0.06f, 0.66f),
                        scrim = Color(0x80000000),
                    )
                }
            }
        }
    } else {
        // Light Mode
        when (style) {
            RevoPalette.Neutral -> {
                when (contrast) {
                    RevoContrast.Soft -> MorandiLightColors.copy(
                        panel = Color(0xFFF4F4F6),
                        panelHi = Color(0xFFE5E5E9),
                        text = Color(0xFF333336),
                        subText = Color(0xFF949498),
                        icon = Color(0xFF757579),
                    )
                    RevoContrast.High -> MorandiLightColors.copy(
                        panel = Color(0xFFFFFFFF),
                        panelHi = Color(0xFFE2E2E7),
                        text = Color(0xFF111113),
                        subText = Color(0xFF707075),
                        icon = Color(0xFF48484C),
                    )
                    else -> MorandiLightColors
                }
            }
            RevoPalette.Earth -> {
                val earthHue = (hue * 0.25f + 38f * 0.75f) % 360f
                val earthSat = 0.10f
                when (contrast) {
                    RevoContrast.Soft -> RevoColors(
                        bg = hslToColor(earthHue, earthSat, 0.94f),
                        panel = hslToColor(earthHue, earthSat * 0.7f, 0.97f),
                        panelHi = hslToColor(earthHue, earthSat, 0.90f),
                        accent = accent,
                        text = Color(0xFF38332C),
                        subText = Color(0xFF8F867B),
                        border = Color.Transparent,
                        icon = Color(0xFF736A5E),
                        scrim = Color(0x3D000000),
                    )
                    RevoContrast.High -> RevoColors(
                        bg = hslToColor(earthHue, earthSat, 0.92f),
                        panel = Color(0xFFFFFFFF),
                        panelHi = hslToColor(earthHue, earthSat, 0.88f),
                        accent = accent,
                        text = Color(0xFF1F1A14),
                        subText = Color(0xFF756C60),
                        border = Color.Transparent,
                        icon = Color(0xFF5A5145),
                        scrim = Color(0x3D000000),
                    )
                    else -> RevoColors(
                        bg = hslToColor(earthHue, earthSat, 0.93f),
                        panel = hslToColor(earthHue, earthSat * 0.6f, 0.965f),
                        panelHi = hslToColor(earthHue, earthSat, 0.89f),
                        accent = accent,
                        text = Color(0xFF2C2720),
                        subText = Color(0xFF857C70),
                        border = Color.Transparent,
                        icon = Color(0xFF696054),
                        scrim = Color(0x3D000000),
                    )
                }
            }
            RevoPalette.Glow -> {
                val coolHue = if (accentSat > 0.05f) hue else 220f
                val glowSat = 0.06f
                when (contrast) {
                    RevoContrast.Soft -> RevoColors(
                        bg = hslToColor(coolHue, glowSat, 0.95f),
                        panel = Color(0xFFFAFBFC),
                        panelHi = hslToColor(coolHue, glowSat, 0.92f),
                        accent = accent,
                        text = Color(0xFF2E333D),
                        subText = Color(0xFF838B9B),
                        border = Color.Transparent,
                        icon = Color(0xFF6B7485),
                        scrim = Color(0x3D000000),
                    )
                    RevoContrast.High -> RevoColors(
                        bg = hslToColor(coolHue, glowSat, 0.93f),
                        panel = Color(0xFFFFFFFF),
                        panelHi = hslToColor(coolHue, glowSat, 0.89f),
                        accent = accent,
                        text = Color(0xFF0F1217),
                        subText = Color(0xFF666E7E),
                        border = Color.Transparent,
                        icon = Color(0xFF4B5363),
                        scrim = Color(0x3D000000),
                    )
                    else -> RevoColors(
                        bg = hslToColor(coolHue, glowSat, 0.94f),
                        panel = Color(0xFFFFFFFF),
                        panelHi = hslToColor(coolHue, glowSat, 0.905f),
                        accent = accent,
                        text = Color(0xFF1E222A),
                        subText = Color(0xFF757D8E),
                        border = Color.Transparent,
                        icon = Color(0xFF5B6373),
                        scrim = Color(0x3D000000),
                    )
                }
            }
            RevoPalette.Morandi -> {
                // MORANDI_TINTED
                val tintSat = if (accentSat == 0f) 0f else (accentSat * 0.35f).coerceIn(0.06f, 0.11f)
                when (contrast) {
                    RevoContrast.Soft -> RevoColors(
                        bg = hslToColor(hue, tintSat, 0.95f),
                        panel = hslToColor(hue, tintSat * 0.6f, 0.975f),
                        panelHi = hslToColor(hue, tintSat, 0.915f),
                        accent = accent,
                        text = hslToColor(hue, 0.08f, 0.22f),
                        subText = hslToColor(hue, 0.06f, 0.55f),
                        border = Color.Transparent,
                        icon = hslToColor(hue, 0.06f, 0.44f),
                        scrim = Color(0x3D000000),
                    )
                    RevoContrast.High -> RevoColors(
                        bg = hslToColor(hue, tintSat, 0.92f),
                        panel = Color(0xFFFFFFFF),
                        panelHi = hslToColor(hue, tintSat, 0.88f),
                        accent = accent,
                        text = Color(0xFF111114),
                        subText = hslToColor(hue, 0.08f, 0.45f),
                        border = Color.Transparent,
                        icon = hslToColor(hue, 0.08f, 0.35f),
                        scrim = Color(0x3D000000),
                    )
                    else -> RevoColors(
                        bg = hslToColor(hue, tintSat, 0.94f),
                        panel = hslToColor(hue, tintSat * 0.5f, 0.97f),
                        panelHi = hslToColor(hue, tintSat, 0.90f),
                        accent = accent,
                        text = hslToColor(hue, 0.08f, 0.16f),
                        subText = hslToColor(hue, 0.06f, 0.52f),
                        border = Color.Transparent,
                        icon = hslToColor(hue, 0.06f, 0.40f),
                        scrim = Color(0x3D000000),
                    )
                }
            }
        }
    }

    val accentHi = if (isDark) {
        blendColors(accent, Color.White, 0.18f)
    } else {
        blendColors(accent, Color.Black, 0.14f)
    }
    val hairlineAlpha = if (isDark) {
        when (contrast) {
            RevoContrast.Soft -> 0.09f
            RevoContrast.High -> 0.16f
            else -> 0.12f
        }
    } else {
        when (contrast) {
            RevoContrast.Soft -> 0.07f
            RevoContrast.High -> 0.13f
            else -> 0.10f
        }
    }
    val hairline = baseColors.text.copy(alpha = hairlineAlpha)
    val errorColor = if (isDark) Color(0xFFD46A6A) else Color(0xFFD04444)
    val warningColor = if (isDark) Color(0xFFD97757) else Color(0xFFC25E3C)
    // Resolve once against a panel. A second alpha pass would wash out buttons and nested controls.
    val controlFill = if (isDark) {
        blendColors(baseColors.panelHi, baseColors.text, 0.045f)
    } else {
        baseColors.panelHi.copy(alpha = CompactSurfaceAlpha).compositeOver(baseColors.panel)
    }
    return baseColors.copy(
        panelHi = controlFill,
        subText = if (isDark) baseColors.subText.readableOnDark(controlFill, baseColors.text) else baseColors.subText,
        accent = accent,
        accentHi = accentHi,
        onAccent = foreground(accent),
        error = errorColor,
        hairline = hairline,
        warning = warningColor,
    )
}
