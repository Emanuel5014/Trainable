package com.emanuel5014.trainable.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.emanuel5014.trainable.data.model.AppStyle
import com.emanuel5014.trainable.data.model.ColorSource
import com.emanuel5014.trainable.data.model.RitmoPalette
import com.emanuel5014.trainable.data.model.ThemeSettings

/** The style in use and, under Ritmo, its colours: what a screen cannot read from the colour scheme alone. */
val LocalAppLook = staticCompositionLocalOf { ThemeSettings(appStyle = AppStyle.Default) }

/** Ritmo's fixed ink, the same for every palette. */
object RitmoInk {
    val OnDark = Color(0xFFF5F5F7)
    val OnLight = Color(0xFF0B0B10)
    val VariantDark = Color(0xFFA1A1AB)
    val VariantLight = Color(0xFF5C5C68)
    /** Destructive actions and the LIVE dot, nothing else. */
    val RedDark = Color(0xFFFF453A)
    val RedLight = Color(0xFFFF3B30)
}

/** The least contrast of accent text on a light page. */
private const val ACCENT_TEXT_CONTRAST = 4.6f

fun contrastRatio(a: Color, b: Color): Float {
    val la = a.luminance()
    val lb = b.luminance()
    return (maxOf(la, lb) + 0.05f) / (minOf(la, lb) + 0.05f)
}

/** [accent] darkened in steps of 7% black until it reads on white: the accent as text in the light mode. */
fun accentTextOnLight(accent: Color): Color {
    var step = 0f
    var color = accent
    while (contrastRatio(color, Color.White) < ACCENT_TEXT_CONTRAST && step < 1f) {
        step += 0.07f
        color = lerp(accent, Color.Black, step.coerceAtMost(1f))
    }
    return color
}

/** The accent that fills actions and tiles: the palette's own, or Monochrome's ink. */
fun ritmoAction(source: ColorSource.Ritmo, isDark: Boolean): Color =
    source.accent?.let { Color(it) } ?: if (isDark) Color.White else RitmoInk.OnLight

/**
 * White on every palette, as in the design: Lime, Mint and Sunset reach about 2.9:1, enough for bold text and icons.
 * Anything lighter (Monochrome dark, a pale custom accent) takes ink.
 */
fun ritmoOnAction(action: Color): Color =
    if (contrastRatio(action, Color.White) < 2.8f) RitmoInk.OnLight else Color.White

/** The two ends of the logo's gradient; Monochrome starts from its ink. */
fun ritmoGradient(source: ColorSource.Ritmo, isDark: Boolean): Pair<Color, Color> =
    if (source.accent == null) (if (isDark) Color.White else Color(0xFF1C1C1E)) to Color(RitmoPalette.Monochrome.end)
    else Color(source.start) to Color(source.end)

/**
 * Ritmo as a Material colour scheme, so the pages not redrawn yet follow it: black or white surfaces with neutral
 * steps above them, one accent for what is touched or active, and no second hue (the tertiary is a tone of it).
 */
internal fun ritmoColorScheme(source: ColorSource.Ritmo, isDark: Boolean): ColorScheme {
    val mono = source.accent == null
    val action = ritmoAction(source, isDark)
    val primary = if (isDark || mono) action else accentTextOnLight(action)
    val page = if (isDark) Color.Black else Color.White
    val on = if (isDark) RitmoInk.OnDark else RitmoInk.OnLight
    val card = if (isDark) Color(0xFF141416) else Color(0xFFF2F2F4)
    val wash = if (mono) (if (isDark) Color(0xFF2C2C2E) else Color(0xFFE3E3E7)) else action.copy(alpha = if (isDark) 0.28f else 0.16f).compositeOver(card)
    val onWash = if (mono) on else if (isDark) lerp(action, Color.White, 0.72f) else lerp(action, Color.Black, 0.62f)
    val tertiary = if (mono) Color(if (isDark) 0xFF8E8E93 else 0xFF6E6E73) else if (isDark) lerp(action, Color.White, 0.45f) else lerp(primary, Color.Black, 0.35f)
    val red = if (isDark) RitmoInk.RedDark else RitmoInk.RedLight
    fun pick(dark: Long, light: Long) = Color(if (isDark) dark else light)
    return ColorScheme(
        primary = primary,
        onPrimary = ritmoOnAction(primary),
        primaryContainer = wash,
        onPrimaryContainer = onWash,
        inversePrimary = if (isDark && !mono) accentTextOnLight(action) else if (mono) page else action,
        secondary = primary,
        onSecondary = ritmoOnAction(primary),
        secondaryContainer = wash,
        onSecondaryContainer = onWash,
        tertiary = tertiary,
        onTertiary = if (isDark) RitmoInk.OnLight else Color.White,
        tertiaryContainer = wash,
        onTertiaryContainer = onWash,
        background = page,
        onBackground = on,
        surface = page,
        onSurface = on,
        surfaceVariant = pick(0xFF1C1C1F, 0xFFECECEF),
        onSurfaceVariant = if (isDark) RitmoInk.VariantDark else RitmoInk.VariantLight,
        surfaceTint = primary,
        inverseSurface = on,
        inverseOnSurface = page,
        error = red,
        onError = Color.White,
        errorContainer = red.copy(alpha = if (isDark) 0.24f else 0.14f).compositeOver(card),
        onErrorContainer = pick(0xFFFFB4AE, 0xFFA3120B),
        outline = pick(0xFF6A6A72, 0xFF8E8E96),
        outlineVariant = pick(0xFF2C2C30, 0xFFD9D9DE),
        scrim = Color.Black,
        surfaceBright = pick(0xFF2C2C30, 0xFFFFFFFF),
        surfaceDim = pick(0xFF000000, 0xFFE3E3E7),
        surfaceContainer = card,
        surfaceContainerHigh = pick(0xFF1C1C1F, 0xFFECECEF),
        surfaceContainerHighest = pick(0xFF2A2A2E, 0xFFE3E3E7),
        surfaceContainerLow = pick(0xFF101012, 0xFFF6F6F8),
        surfaceContainerLowest = page,
        primaryFixed = wash,
        onPrimaryFixed = onWash,
        primaryFixedDim = wash,
        onPrimaryFixedVariant = onWash,
        secondaryFixed = wash,
        onSecondaryFixed = onWash,
        secondaryFixedDim = wash,
        onSecondaryFixedVariant = onWash,
        tertiaryFixed = wash,
        onTertiaryFixed = onWash,
        tertiaryFixedDim = wash,
        onTertiaryFixedVariant = onWash
    )
}
