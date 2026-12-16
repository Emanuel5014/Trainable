package com.emanuel5014.trainable.ui.redesign

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Inset = 4.dp

/**
 * One choice among a few, side by side. Ritmo: a track with the filled pill that slides to what is chosen. Material: the
 * segmented button, outlined, with a check on the chosen part. [onPage] when it lies on the page rather than on a card
 * or a sheet: it is then a surface like the cards.
 */
@Composable
fun <T> RedesignSwitch(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    colors: RedesignColors,
    modifier: Modifier = Modifier,
    onPage: Boolean = false
) {
    val index = options.indexOfFirst { it.first == selected }.coerceAtLeast(0)
    if (colors.material) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .height(Redesign.TopControl)
                .clip(CircleShape)
                .border(1.dp, colors.separator, CircleShape)
                .selectableGroup(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEachIndexed { i, (option, label) ->
                val on = i == index
                Segment(label, on, if (on) colors.onDone else colors.on, if (on) colors.done else Color.Transparent, check = on) { onSelect(option) }
            }
        }
        return
    }
    val at by animateFloatAsState(index.toFloat(), tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth), label = "switch")
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(Redesign.TopControl)
            .then(if (onPage) Modifier.redesignSurface(CircleShape, colors.cardMid) else Modifier.background(colors.track, CircleShape))
            .drawBehind {
                val inset = Inset.toPx()
                val width = (size.width - inset * 2) / options.size
                val tall = size.height - inset * 2
                drawRoundRect(colors.action, Offset(inset + width * at, inset), Size(width, tall), CornerRadius(tall / 2))
            }
            .padding(Inset)
            .selectableGroup(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEachIndexed { i, (option, label) ->
            Segment(label, i == index, if (i == index) colors.onAction else colors.on) { onSelect(option) }
        }
    }
}

@Composable
private fun RowScope.Segment(label: String, selected: Boolean, ink: Color, fill: Color = Color.Transparent, check: Boolean = false, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    // The pill that slides is already the answer to the touch; Material keeps its ripple
    val indication = if (fill != Color.Transparent || check) LocalIndication.current else null
    Row(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(CircleShape.takeIf { fill == Color.Transparent } ?: androidx.compose.ui.graphics.RectangleShape)
            .background(fill)
            .selectable(selected = selected, interactionSource = interaction, indication = indication, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (check) Icon(Icons.Rounded.Check, contentDescription = null, tint = ink, modifier = Modifier.size(18.dp))
        Text(label, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
