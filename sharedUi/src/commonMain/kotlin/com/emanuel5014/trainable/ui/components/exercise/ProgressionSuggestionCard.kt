package com.emanuel5014.trainable.ui.components

import com.emanuel5014.trainable.ui.redesign.redesignSurface
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.domain.prescription.DoubleProgression
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.apply
import com.emanuel5014.trainable.sharedui.resources.progression_dismiss
import com.emanuel5014.trainable.sharedui.resources.progression_hit_max
import com.emanuel5014.trainable.sharedui.resources.progression_try_weight
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.util.WeightUnitConverter
import org.jetbrains.compose.resources.stringResource

/**
 * Double progression: every set of the last workout reached the top of the rep range, so the load can go up.
 * Applying puts the heavier weight on the sets still to do and sends their reps back to the bottom of the range;
 * the cross keeps the weight for this workout.
 */
@Composable
fun ProgressionSuggestionCard(
    suggestion: DoubleProgression.Suggestion,
    weightUnit: String,
    onApply: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    /** The body of the cards of the page. */
    body: Color = rememberRedesignColors().cardMid
) {
    val colors = rememberRedesignColors()
    val weight = WeightUnitConverter.formatWithUnit(WeightUnitConverter.convertDisplay(suggestion.topWeightKg, weightUnit), weightUnit)
    Row(
        modifier = modifier
            .redesignSurface(RoundedCornerShape(30.dp), colors.accent.copy(alpha = 0.14f).compositeOver(body))
            .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(Modifier.size(40.dp).background(colors.tile, CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.AutoMirrored.Rounded.TrendingUp, contentDescription = null, tint = colors.onTile, modifier = Modifier.size(22.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(Res.string.progression_hit_max, suggestion.reachedReps), fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium,
                color = colors.onVariant
            )
            Text(stringResource(Res.string.progression_try_weight, weight), fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.ExtraBold, color = colors.on)
        }
        SheetButton(stringResource(Res.string.apply), colors, main = true, height = 44.dp, onClick = onApply)
        Box(Modifier.size(40.dp).redesignPress(role = Role.Button, onClick = onDismiss), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.progression_dismiss), tint = colors.onVariant, modifier = Modifier.size(20.dp))
        }
    }
}
