package com.emanuel5014.trainable.ui.redesign

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.TextStyle
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.emanuel5014.trainable.data.model.AppStyle
import com.emanuel5014.trainable.data.model.ColorSource
import com.emanuel5014.trainable.data.model.ThemeSettings
import com.emanuel5014.trainable.ui.theme.LocalAppLook
import com.emanuel5014.trainable.ui.theme.RitmoInk
import com.emanuel5014.trainable.ui.theme.accentTextOnLight
import com.emanuel5014.trainable.ui.theme.contrastRatio
import com.emanuel5014.trainable.ui.theme.ritmoAction
import com.emanuel5014.trainable.ui.theme.ritmoGradient
import com.emanuel5014.trainable.ui.theme.ritmoOnAction

/**
 * The fixed measures of the redesign ("Linguaggio Trainable"): the same on every screen, never shrunk to fit. A
 * crowded screen loses content, not size.
 */
object Redesign {
    /** Side margins of a screen. */
    val Margin = 24.dp
    /** Between cards. */
    val Gap = 16.dp
    val CardRadius = 32.dp
    val BigCardRadius = 40.dp
    /** Rows and small cards. */
    val RowRadius = 24.dp
    val TileRadius = 16.dp
    val CardPadding = 16.dp
    /** Controls at the top: back, action capsules, the membership chip. */
    val TopControl = 44.dp
    /** Numbers and days in circles. */
    val NumberCircle = 34.dp
    /** Height of the top bar row, under the status bar. */
    val TopBarHeight = 44.dp
}

/**
 * The redesign's colours, for the style in use. Ritmo: black or white pages, neutral cards and the palette's full
 * colour on what is touched or done. Material: the same roles taken from the tonal colour scheme.
 */
@Immutable
data class RedesignColors(
    val dark: Boolean,
    /** The Material 3 skin; false is Ritmo. Layout and measures are the same. */
    val material: Boolean,
    /** Behind everything (under the background drawing). */
    val page: Color,
    val on: Color,
    val onVariant: Color,
    /** Coloured text and icons on neutral surfaces. */
    val accent: Color,
    val gradientStart: Color,
    val gradientEnd: Color,
    /** Text on the gradient or on [gradientStart]: white or near black, whichever reads better. */
    val onGradientStart: Color,
    val onGradientEnd: Color,
    /** The fill of what is pressed or selected: main buttons, today, the bar's indicator. */
    val action: Color,
    val onAction: Color,
    /** Squares behind icons and the widgets. */
    val tile: Color,
    val onTile: Color,
    /** What is picked among neutral tiles and circles: the [tile] colour, or a stronger one where that is as grey as they are. */
    val pick: Color,
    val onPick: Color,
    /** What is already done: past days, finished sets. */
    val done: Color,
    val onDone: Color,
    /** Solid bodies of the cards, when nothing is drawn behind them. */
    val cardMid: Color,
    val cardHigh: Color,
    /** The card over a background drawing: the same body, see-through over the frost. */
    val cardVeil: Color,
    /** Empty tracks of bars and rings, inactive circles. */
    val track: Color,
    val separator: Color,
    /** Rows grouped inside a sheet. */
    val rowBackground: Color,
    /** What opens over a page is see-through, over a page that is blurred ([LocalFrost]). */
    val frosted: Boolean = false,
    /** The page has a drawing or a photo behind it. */
    val drawn: Boolean = false
) {
    /** The small lines written straight on the page. The tone of Google's scheme is too close to a logo in the same colours. */
    val onPage: Color get() = if (material && drawn) on.copy(alpha = 0.85f) else accent
    val gradient: Brush get() = Brush.linearGradient(listOf(gradientStart, gradientEnd))
    val middle: Color get() = lerp(gradientStart, gradientEnd, 0.5f)
}

/** Black or white text on [color], picked by contrast as in the design (white unless it falls under 3.6:1). */
fun inkOn(color: Color): Color = if (1.05f / (color.luminance() + 0.05f) >= 3.6f) Color.White else RitmoInk.OnLight

@Composable
fun rememberRedesignColors(): RedesignColors {
    val scheme = MaterialTheme.colorScheme
    val look = LocalAppLook.current
    val frosted = LocalFrost.current
    return remember(scheme, look.appStyle, look.ritmoSource, frosted) {
        redesignColors(look, scheme, dark = scheme.surface.luminance() < 0.5f).copy(frosted = frosted)
    }
}

/** The colours of [look] in its [scheme], also where there is no composition: the launch screen, the web dashboard. */
fun redesignColors(look: ThemeSettings, scheme: ColorScheme, dark: Boolean): RedesignColors =
    if (look.appStyle == AppStyle.Material) materialRedesignColors(scheme, dark) else ritmoRedesignColors(look.ritmoSource, dark)

private fun materialRedesignColors(scheme: ColorScheme, dark: Boolean): RedesignColors {
    // In a theme of greys the primary container is the grey of the tracks: what is picked takes the primary to be seen
    val plain = contrastRatio(scheme.primaryContainer, scheme.surfaceContainerHighest) < 1.5f &&
        chroma(scheme.primaryContainer) < 0.04f
    return RedesignColors(
        dark = dark,
        material = true,
        // Light screens sit on a soft tone so the cards stand out, as in the design
        page = if (dark) scheme.surface else scheme.surfaceContainerLow,
        on = scheme.onSurface,
        onVariant = scheme.onSurfaceVariant,
        accent = scheme.primary,
        gradientStart = scheme.primary,
        gradientEnd = scheme.tertiary,
        onGradientStart = inkOn(scheme.primary),
        onGradientEnd = inkOn(scheme.tertiary),
        action = scheme.primary,
        onAction = scheme.onPrimary,
        tile = scheme.primaryContainer,
        onTile = scheme.onPrimaryContainer,
        pick = if (plain) scheme.primary else scheme.primaryContainer,
        onPick = if (plain) scheme.onPrimary else scheme.onPrimaryContainer,
        done = scheme.secondaryContainer,
        onDone = scheme.onSecondaryContainer,
        cardMid = if (dark) scheme.surfaceContainer else scheme.surfaceContainerLowest,
        cardHigh = if (dark) scheme.surfaceContainerHigh else scheme.surfaceContainerLowest,
        cardVeil = if (dark) scheme.surfaceContainerHigh.copy(alpha = 0.72f) else scheme.surfaceContainerLowest.copy(alpha = 0.76f),
        track = scheme.surfaceContainerHighest,
        separator = scheme.outlineVariant,
        rowBackground = scheme.onSurface.copy(alpha = if (dark) 0.06f else 0.04f)
    )
}

private fun chroma(color: Color) = maxOf(color.red, color.green, color.blue) - minOf(color.red, color.green, color.blue)

internal fun ritmoRedesignColors(source: ColorSource.Ritmo, dark: Boolean): RedesignColors {
    val mono = source.accent == null
    val action = ritmoAction(source, dark)
    val page = if (dark) Color.Black else Color.White
    val on = if (dark) RitmoInk.OnDark else RitmoInk.OnLight
    val (start, end) = ritmoGradient(source, dark)
    val done = if (mono) (if (dark) Color(0xFF636366) else Color(0xFFD1D1D6)) else action.copy(alpha = 0.42f).compositeOver(page)
    return RedesignColors(
        dark = dark,
        material = false,
        page = page,
        on = on,
        onVariant = if (dark) RitmoInk.VariantDark else RitmoInk.VariantLight,
        accent = if (dark || mono) action else accentTextOnLight(action),
        gradientStart = start,
        gradientEnd = end,
        onGradientStart = inkOn(start),
        onGradientEnd = inkOn(end),
        action = action,
        onAction = ritmoOnAction(action),
        tile = action,
        onTile = ritmoOnAction(action),
        pick = action,
        onPick = ritmoOnAction(action),
        done = done,
        onDone = if (contrastRatio(done, RitmoInk.OnLight) >= contrastRatio(done, Color.White)) RitmoInk.OnLight else Color.White,
        cardMid = if (dark) Color(0xFF141416) else Color(0xFFF2F2F4),
        cardHigh = if (dark) Color(0xFF141416) else Color(0xFFF2F2F4),
        // Over the bare page, where the drawing does not reach, the veil comes out as the solid card: a card never
        // disappears into a page of its own colour
        cardVeil = if (dark) Color(0xFF1D1D20).copy(alpha = 0.70f) else Color(0xFFEDEDF0).copy(alpha = 0.76f),
        track = on.copy(alpha = 0.10f),
        separator = on.copy(alpha = if (dark) 0.10f else 0.08f),
        rowBackground = on.copy(alpha = if (dark) 0.06f else 0.04f)
    )
}

/**
 * The line around what is still to be ticked or is being turned (the circle of a set to do, the chosen row of a wheel)
 * and the tint inside it.
 */
@Composable
fun RedesignColors.openRing(): Pair<Color, Color> = when {
    material -> MaterialTheme.colorScheme.outline to Color.Transparent
    chroma(action) < 0.04f -> on to Color.Transparent
    else -> accent to action.copy(alpha = 0.18f)
}

/** A control in the colour of the theme: the [line] around it, the [body] inside and its [ink]. */
@Immutable
class ThemedControl(val line: Color, val body: Color, val ink: Color)

/**
 * The controls of the workout over the page: a ring of the theme's colour with a breath of it inside, the plain ring in
 * a theme of greys; in Material the tonal body of its buttons, with no line.
 */
fun RedesignColors.themedControl(): ThemedControl = when {
    material -> ThemedControl(Color.Transparent, done, onDone)
    chroma(action) < 0.04f -> ThemedControl(on, Color.Transparent, on)
    else -> ThemedControl(accent, accent.copy(alpha = if (dark) 0.18f else 0.12f), accent)
}

/** The redesign's text starts from no letter spacing: Material's body style would give every line half a point. */
@Composable
fun RedesignText(content: @Composable () -> Unit) =
    ProvideTextStyle(TextStyle(letterSpacing = 0.sp), content)
