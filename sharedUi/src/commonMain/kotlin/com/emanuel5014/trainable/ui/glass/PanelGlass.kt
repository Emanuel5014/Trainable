package com.emanuel5014.trainable.ui.glass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp

/**
 * The frosted glass of the workout's bottom panel, over a copy of the exercise content the screen records. Provided
 * by the workout screen while the user has this part of the glass on; null otherwise (and on iOS).
 */
interface PanelGlass {
    /** The frosted panel body, which goes [bleed] past the sides and the bottom of the screen; the panel's own fill is clear meanwhile. */
    @Composable
    fun frost(modifier: Modifier, shape: Shape, tint: Color, bleed: Dp): Modifier
}

val LocalPanelGlass = staticCompositionLocalOf<PanelGlass?> { null }

/** The same content under the plain frost of the redesign, with the panel where it always is; null with [LocalPanelGlass] or no frost. */
val LocalPanelFrost = staticCompositionLocalOf<CardGlassSource?> { null }
