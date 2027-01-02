package com.emanuel5014.trainable.ui.redesign

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

/** The colours of what stands on black in every theme: a photo on the whole screen, its editor. */
val StageBody = Color(0xFF2A2A2E)
val StageRed = Color(0xFFFF8A80)

/** A round button over a photo on black. */
@Composable
fun StageButton(
    icon: ImageVector, description: String, modifier: Modifier = Modifier, body: Color = StageBody, ink: Color = Color.White, onClick: () -> Unit
) = Box(modifier.size(Redesign.TopControl).redesignButton(CircleShape, body, onClick = onClick), contentAlignment = Alignment.Center) {
    Icon(icon, contentDescription = description, tint = ink, modifier = Modifier.size(22.dp))
}

/** The theme's colours on black: in a light theme those too dark to be seen there become white. */
@Composable
fun rememberStageColors(): RedesignColors {
    val colors = rememberRedesignColors()
    return remember(colors) {
        fun seen(color: Color) = color.compositeOver(Color.Black).luminance() >= 0.05f
        val action = seen(colors.action)
        colors.copy(
            track = StageBody, on = Color.White,
            action = if (action) colors.action else Color.White, onAction = if (action) colors.onAction else Color.Black,
            accent = if (seen(colors.accent)) colors.accent else Color.White,
            gradientStart = if (seen(colors.gradientStart)) colors.gradientStart else Color.White,
            gradientEnd = if (seen(colors.gradientEnd)) colors.gradientEnd else Color.White
        )
    }
}
