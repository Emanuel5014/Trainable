package com.emanuel5014.trainable.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.local.entity.OneRepMaxEntity
import com.emanuel5014.trainable.domain.prescription.LoadCalculator
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.edit_one_rep_max
import com.emanuel5014.trainable.sharedui.resources.one_rep_max
import com.emanuel5014.trainable.sharedui.resources.one_rep_max_estimated
import com.emanuel5014.trainable.sharedui.resources.one_rep_max_weight
import com.emanuel5014.trainable.sharedui.resources.save
import com.emanuel5014.trainable.sharedui.resources.set_one_rep_max
import com.emanuel5014.trainable.sharedui.resources.source_manual
import com.emanuel5014.trainable.sharedui.resources.source_tested
import com.emanuel5014.trainable.sharedui.resources.use_estimate
import com.emanuel5014.trainable.ui.redesign.DecimalStrip
import com.emanuel5014.trainable.ui.redesign.DialogButtons
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignDialog
import com.emanuel5014.trainable.ui.redesign.RedesignSwitch
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetRows
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.util.WeightUnitConverter
import org.jetbrains.compose.resources.stringResource

/**
 * The 1RM an exercise's percentages are computed from, with a quick "use estimate" action when there's no 1RM yet but
 * the logs allow an Epley estimate.
 */
@Composable
fun OneRepMaxCard(
    oneRepMaxKg: Float?,
    estimatedKg: Float?,
    weightUnit: String,
    onEdit: () -> Unit,
    onUseEstimate: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = rememberRedesignColors()
    val estimate = estimatedKg?.takeIf { it > 0f }
    SheetRows(colors, modifier) {
        Row(
            modifier = Modifier.fillMaxWidth().redesignPress(role = Role.Button, onClick = onEdit).padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(36.dp).background(colors.tile, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = colors.onTile, modifier = Modifier.size(20.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(stringResource(Res.string.one_rep_max), fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = colors.accent)
                Text(
                    oneRepMaxKg?.let { formatWeight(it, weightUnit) } ?: stringResource(Res.string.set_one_rep_max), fontSize = 20.sp, lineHeight = 26.sp,
                    fontWeight = FontWeight.Bold, color = colors.on
                )
                if (estimate != null) Text(
                    stringResource(Res.string.one_rep_max_estimated, formatWeight(estimate, weightUnit)), fontSize = 13.sp, lineHeight = 17.sp,
                    fontWeight = FontWeight.Medium, color = colors.onVariant
                )
            }
            if (oneRepMaxKg == null && estimate != null) SheetButton(stringResource(Res.string.use_estimate), colors) { onUseEstimate(estimate) }
            else Box(Modifier.size(Redesign.TopControl).background(colors.track, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Edit, contentDescription = stringResource(Res.string.edit_one_rep_max), tint = colors.on, modifier = Modifier.size(20.dp))
            }
        }
    }
}

/** Records a new 1RM (slid to or typed in the display unit, stored in kg). [estimatedKg] is where a first one starts from. */
@Composable
fun OneRepMaxDialog(
    title: String,
    initialKg: Float?,
    weightUnit: String,
    onDismiss: () -> Unit,
    onConfirm: (weightKg: Float, source: String) -> Unit,
    text: String? = null,
    estimatedKg: Float? = null
) {
    val colors = rememberRedesignColors()
    val step = if (weightUnit == "kg") 2.5f else 5f
    var value by remember {
        mutableStateOf(
            initialKg?.let { WeightUnitConverter.convertDisplay(it, weightUnit) }
                ?: estimatedKg?.takeIf { it > 0f }?.let { LoadCalculator.roundTo(WeightUnitConverter.convertDisplay(it, weightUnit), step) }
                ?: (step * 24)
        )
    }
    var source by remember { mutableStateOf(OneRepMaxEntity.SOURCE_TESTED) }
    RedesignDialog(
        title = title, colors = colors, onDismiss = onDismiss, text = text,
        body = {
            DecimalStrip(
                stringResource(Res.string.one_rep_max_weight), value, step..step * 200, step, colors, unit = weightUnit, typeUpTo = 1000f,
                format = WeightUnitConverter::format
            ) { value = it }
            RedesignSwitch(
                options = listOf(
                    OneRepMaxEntity.SOURCE_TESTED to stringResource(Res.string.source_tested),
                    OneRepMaxEntity.SOURCE_MANUAL to stringResource(Res.string.source_manual)
                ),
                selected = source, onSelect = { source = it }, colors = colors, modifier = Modifier.padding(top = 8.dp)
            )
        }
    ) {
        DialogButtons(stringResource(Res.string.save), colors, onDismiss = onDismiss, onConfirm = {
            // Left as it was, the stored kilograms are kept: a round trip through pounds would nudge them
            val untouched = initialKg != null && WeightUnitConverter.convertDisplay(initialKg, weightUnit) == value
            onConfirm(if (untouched) initialKg!! else WeightUnitConverter.convertStorage(value, weightUnit), source)
        })
    }
}
