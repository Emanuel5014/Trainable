package com.emanuel5014.trainable.ui.components.journal

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.domain.journal.TagContrast
import com.emanuel5014.trainable.domain.journal.TagPalette
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.redesignButton
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.theme.Error
import com.emanuel5014.trainable.ui.theme.OnSecondaryContainer
import com.emanuel5014.trainable.ui.theme.OnSurfaceVariant
import com.emanuel5014.trainable.ui.theme.OnTertiaryContainer
import com.emanuel5014.trainable.ui.theme.Primary
import com.emanuel5014.trainable.ui.theme.SurfaceContainerHigh
import com.emanuel5014.trainable.ui.theme.Tertiary

/**
 * The colour of a tag: the one the lifter picked freely ([customColor], lightened or darkened only as far as it needs
 * to read on a card) or else the palette slot, taken from the theme so dynamic colour and the dark theme keep working.
 */
@Composable
fun tagColor(colorIndex: Int, customColor: Int? = null): Color {
    if (customColor != null) return Color(TagContrast.readableOn(customColor, SurfaceContainerHigh.toArgb()))
    return when (colorIndex.coerceIn(0, TagPalette.SIZE - 1)) {
        0 -> Primary
        1 -> Tertiary
        2 -> Error
        3 -> OnSecondaryContainer
        4 -> OnSurfaceVariant
        else -> OnTertiaryContainer
    }
}

internal val TagChipHeight = 40.dp

/** A tag that can be switched on and off: always a dot of its colour, and a check mark and a fuller body while on. */
@Composable
fun TagChip(
    name: String,
    colorIndex: Int,
    customColor: Int?,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = rememberRedesignColors()
    val body by animateColorAsState(if (selected) colors.accent.copy(alpha = 0.22f) else colors.track, tween(RedesignMotion.OPEN), label = "tagBody")
    Row(
        modifier = modifier
            .redesignButton(CircleShape, body, role = Role.Checkbox, onClick = onClick)
            .semantics { this.selected = selected }
            .height(TagChipHeight)
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AnimatedVisibility(selected, enter = fadeIn() + expandHorizontally(), exit = fadeOut() + shrinkHorizontally()) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.on, modifier = Modifier.size(16.dp))
        }
        Box(Modifier.size(10.dp).background(tagColor(colorIndex, customColor), CircleShape))
        Text(
            name, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, color = colors.on, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 200.dp)
        )
    }
}

/** A tag as a small read-only pill with a dot of its colour, for lists and cards. */
@Composable
fun TagBadge(name: String, colorIndex: Int, customColor: Int?, modifier: Modifier = Modifier, large: Boolean = false) {
    val color = tagColor(colorIndex, customColor)
    Row(
        modifier = modifier
            .background(color.copy(alpha = 0.26f), CircleShape)
            .padding(horizontal = if (large) 12.dp else 9.dp, vertical = if (large) 7.dp else 3.dp),
        horizontalArrangement = Arrangement.spacedBy(if (large) 6.dp else 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(if (large) 8.dp else 6.dp).background(color, CircleShape))
        Text(
            name, fontSize = if (large) 14.sp else 12.sp, lineHeight = if (large) 18.sp else 16.sp, fontWeight = FontWeight.Bold, color = rememberRedesignColors().on,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = if (large) 220.dp else 130.dp)
        )
    }
}
