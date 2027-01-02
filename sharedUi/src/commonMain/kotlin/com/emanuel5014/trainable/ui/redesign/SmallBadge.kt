package com.emanuel5014.trainable.ui.redesign

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** What marks a row beside its name. [strong] is a record or what is on; [outlined] steps back from the rest. */
@Composable
fun SmallBadge(text: String, colors: RedesignColors, modifier: Modifier = Modifier, strong: Boolean = false, outlined: Boolean = false, /** Steps back from the value it marks. */ quiet: Boolean = false, icon: ImageVector? = null) {
    val body = when {
        outlined -> Color.Transparent
        !strong -> colors.track
        colors.material -> colors.done
        else -> colors.accent.copy(alpha = 0.16f)
    }
    val ink = when {
        quiet && !strong -> colors.onVariant
        !strong -> colors.on
        else -> if (colors.material) colors.onDone else colors.accent
    }
    Row(
        modifier
            .heightIn(min = 22.dp)
            .background(body, CircleShape)
            .then(if (outlined) Modifier.border(1.5.dp, colors.onVariant, CircleShape) else Modifier)
            .padding(horizontal = 9.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(13.dp))
        // A long one (a custom technique as it was done) goes to a second line instead of losing its end
        Text(
            text, fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.3.sp, maxLines = 2,
            overflow = TextOverflow.Ellipsis, color = ink
        )
    }
}

/** Something a thing is or has, to read only: what an exercise works, how a machine is set. */
@Composable
fun TraitPill(text: String, colors: RedesignColors, modifier: Modifier = Modifier, strong: Boolean = false, body: Color = colors.track) = Box(
    modifier
        .heightIn(min = 32.dp)
        .background(if (!strong) body else if (colors.material) colors.done else colors.accent.copy(alpha = 0.16f), CircleShape)
        .padding(horizontal = 12.dp, vertical = 7.dp),
    contentAlignment = Alignment.Center
) {
    Text(
        text, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold,
        color = if (!strong) colors.on else if (colors.material) colors.onDone else colors.accent
    )
}
