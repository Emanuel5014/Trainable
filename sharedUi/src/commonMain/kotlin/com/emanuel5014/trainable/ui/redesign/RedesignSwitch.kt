package com.emanuel5014.trainable.ui.redesign

import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
    // Five words in a line, or four with a long one, need all the room there is
    val tight = options.size > 4 || options.size == 4 && options.any { it.second.length > 9 }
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
                val ink by animateColorAsState(if (on) colors.onDone else colors.on, tween(RedesignMotion.OPEN), label = "ink")
                val fill by animateColorAsState(if (on) colors.done else colors.done.copy(alpha = 0f), tween(RedesignMotion.OPEN), label = "fill")
                Segment(label, on, ink, fill, check = on && !tight, tight = tight) { onSelect(option) }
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
            Segment(label, i == index, if (i == index) colors.onAction else colors.on, tight = tight) { onSelect(option) }
        }
    }
}

@Composable
private fun RowScope.Segment(
    label: String,
    selected: Boolean,
    ink: Color,
    fill: Color = Color.Transparent,
    check: Boolean = false,
    tight: Boolean = false,
    onClick: () -> Unit
) {
    val press = rememberRedesignPress()
    Row(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .background(fill)
            .selectable(selected = selected, interactionSource = press.interaction, indication = null, role = Role.Tab, onClick = onClick)
            .pressShrink(press)
            .padding(horizontal = if (tight) 2.dp else 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        AnimatedVisibility(
            visible = check,
            enter = fadeIn(tween(RedesignMotion.OPEN)) + expandHorizontally(tween(RedesignMotion.OPEN, easing = RedesignMotion.Open)),
            exit = fadeOut(tween(RedesignMotion.CLOSE)) + shrinkHorizontally(tween(RedesignMotion.CLOSE, easing = RedesignMotion.Close))
        ) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = ink, modifier = Modifier.padding(end = 6.dp).size(18.dp))
        }
        Text(
            label, fontSize = if (tight) 13.sp else 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = ink, maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
