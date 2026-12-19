package com.emanuel5014.trainable.ui.screens.analytics

import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.redesign.Redesign
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clip
import androidx.compose.material3.Icon
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.ui.components.analytics.BigFigure
import com.emanuel5014.trainable.ui.components.analytics.ChangeChip
import com.emanuel5014.trainable.ui.components.analytics.ChangeTone
import com.emanuel5014.trainable.ui.components.analytics.changeIcon
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.util.uppercaseUi
import kotlin.math.abs

/** The small line that names a card. */
@Composable
internal fun CardLabel(text: String, colors: RedesignColors, modifier: Modifier = Modifier) = Text(
    text = if (colors.material) text else text.uppercaseUi(),
    fontSize = if (colors.material) 13.sp else 11.sp,
    lineHeight = 16.sp,
    fontWeight = FontWeight(650),
    letterSpacing = if (colors.material) 0.1.sp else 0.6.sp,
    color = colors.onVariant,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis,
    modifier = modifier.semantics { heading() }
)

/** What a card says when it has nothing to draw. */
@Composable
internal fun CardNote(text: String, colors: RedesignColors, modifier: Modifier = Modifier, height: Dp = 96.dp) {
    Box(modifier.fillMaxWidth().heightIn(min = height).padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
        Text(text, fontSize = 14.sp, lineHeight = 20.sp, color = colors.onVariant, textAlign = TextAlign.Center)
    }
}

/** A figure and how it changed beside it, going under it when both do not fit. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FigureWithChange(value: String, unit: String, change: String?, tone: ChangeTone, colors: RedesignColors, icon: ChangeTone = tone) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        BigFigure(value, unit, colors)
        if (change != null) ChangeChip(change, tone, colors, icon = changeIcon(icon))
    }
}

/** Under this two weights are the same: an estimate comes out of a formula, not off a bar. */
private const val SAME_WEIGHT = 0.05f

/** Whether a change is too small to be written as one. */
internal fun isFlat(change: Float): Boolean = abs(change) < SAME_WEIGHT

internal fun toneOf(change: Float): ChangeTone =
    if (isFlat(change)) ChangeTone.Neutral else if (change > 0) ChangeTone.Up else ChangeTone.Down

/** Closes the list of the charts: the place where the next one goes. */
@Composable
internal fun AddChartTile(label: String, colors: RedesignColors, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(Redesign.CardRadius)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .redesignPress(role = Role.Button, onClick = onClick)
            .drawBehind {
                val line = 1.5.dp.toPx()
                drawRoundRect(
                    color = colors.onVariant.copy(alpha = 0.5f),
                    topLeft = Offset(line / 2, line / 2),
                    size = Size(size.width - line, size.height - line),
                    cornerRadius = CornerRadius(Redesign.CardRadius.toPx() - line / 2),
                    style = Stroke(line, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx())))
                )
            }
            .heightIn(min = 72.dp)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.Add, contentDescription = null, tint = colors.on, modifier = Modifier.size(20.dp))
        Text(label, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on)
    }
}
