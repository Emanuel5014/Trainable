package com.emanuel5014.trainable.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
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
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.redesignButton

/**
 * The one look of the rows of the bottom hub that open something from a set (the load percentage, the plates, the
 * mini-set offer, the technique): a pill at least 44 dp tall, the width of the hub.
 */
@Composable
fun HubChip(
    text: String,
    icon: ImageVector,
    colors: RedesignColors,
    modifier: Modifier = Modifier,
    /** The colour of a text that warns of something. */
    ink: Color = colors.on,
    chevron: Boolean = true,
    onClick: () -> Unit
) = Row(
    modifier.fillMaxWidth().heightIn(min = 44.dp).redesignButton(CircleShape, colors.track, onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp)
) {
    Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(18.dp))
    Text(
        text, Modifier.weight(1f), fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight(650), color = ink,
        maxLines = 2, overflow = TextOverflow.Ellipsis
    )
    if (chevron) Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = ink, modifier = Modifier.size(20.dp))
}
