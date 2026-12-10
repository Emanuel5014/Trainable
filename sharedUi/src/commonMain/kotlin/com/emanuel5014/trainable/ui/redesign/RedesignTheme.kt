package com.emanuel5014.trainable.ui.redesign

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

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
 * The redesign's colours, taken from the app theme: neutral surfaces, full colour in the content. One gradient
 * ([gradientStart] → [gradientEnd], the theme's primary and tertiary) for the logo on the background, the main
 * buttons, the number circles, the rings and the chips.
 */
@Immutable
data class RedesignColors(
    val dark: Boolean,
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
    /** Solid bodies of the cards; the glass makes them see-through. */
    val cardMid: Color,
    val cardHigh: Color,
    /** Empty tracks of bars and rings, inactive circles. */
    val track: Color,
    val separator: Color,
    /** Rows grouped inside a sheet. */
    val rowBackground: Color
) {
    val gradient: Brush get() = Brush.linearGradient(listOf(gradientStart, gradientEnd))
    val middle: Color get() = lerp(gradientStart, gradientEnd, 0.5f)
}

/** Black or white text on [color], picked by contrast as in the design (white unless it falls under 3.6:1). */
fun inkOn(color: Color): Color = if (1.05f / (color.luminance() + 0.05f) >= 3.6f) Color.White else Color(0xFF0B0B10)

@Composable
fun rememberRedesignColors(): RedesignColors {
    val scheme = MaterialTheme.colorScheme
    return remember(scheme) {
        val dark = scheme.surface.luminance() < 0.5f
        RedesignColors(
            dark = dark,
            // Light screens sit on a soft grey so the white cards stand out, as in the design
            page = if (dark) scheme.surface else scheme.surfaceContainerLow,
            on = scheme.onSurface,
            onVariant = scheme.onSurfaceVariant,
            accent = scheme.primary,
            gradientStart = scheme.primary,
            gradientEnd = scheme.tertiary,
            onGradientStart = inkOn(scheme.primary),
            onGradientEnd = inkOn(scheme.tertiary),
            cardMid = if (dark) scheme.surfaceContainer else scheme.surfaceContainerLowest,
            cardHigh = if (dark) scheme.surfaceContainerHigh else scheme.surfaceContainerLowest,
            track = scheme.onSurface.copy(alpha = if (dark) 0.10f else 0.07f),
            separator = scheme.onSurface.copy(alpha = 0.10f),
            rowBackground = scheme.onSurface.copy(alpha = if (dark) 0.05f else 0.04f)
        )
    }
}
