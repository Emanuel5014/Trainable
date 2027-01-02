package com.emanuel5014.trainable.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.domain.prescription.PrescriptionBlock
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.advanced_needs_block
import com.emanuel5014.trainable.sharedui.resources.cancel
import com.emanuel5014.trainable.sharedui.resources.prescription
import com.emanuel5014.trainable.sharedui.resources.prescription_sheet_subtitle
import com.emanuel5014.trainable.sharedui.resources.remove_prescription
import com.emanuel5014.trainable.sharedui.resources.save
import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetRoundButton
import com.emanuel5014.trainable.ui.redesign.SheetTitle
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import org.jetbrains.compose.resources.stringResource

/**
 * Edits the advanced prescription of one exercise of an already recorded session.
 * [initialBlocks] is what the exercise currently has (or a block seeded from its plain sets).
 * [onRemove] is offered when the exercise is already advanced and turns it back into plain sets.
 */
@Composable
fun ExercisePrescriptionSheet(
    exerciseId: Int,
    exerciseName: String,
    initialBlocks: List<PrescriptionBlock>,
    onDismiss: () -> Unit,
    onSave: (List<PrescriptionBlock>) -> Unit,
    onRemove: (() -> Unit)?,
    /** Replaces the default line under the name, for a screen where the change means something else. */
    subtitle: String? = null
) {
    val showMessage = LocalShowMessage.current
    val advancedNeedsBlock = stringResource(Res.string.advanced_needs_block)
    var blocksByWeek by remember { mutableStateOf(mapOf(1 to initialBlocks)) }

    val colors = rememberRedesignColors()

    RedesignSheet(
        colors = colors,
        onDismiss = onDismiss,
        header = { SheetTitle(stringResource(Res.string.prescription), exerciseName, colors) },
        footer = { close ->
            if (onRemove != null) SheetRoundButton(
                Icons.Rounded.Delete, stringResource(Res.string.remove_prescription), colors, danger = true, onClick = onRemove
            )
            SheetButton(stringResource(Res.string.cancel), colors, Modifier.weight(1f), height = 56.dp, onClick = close)
            SheetButton(stringResource(Res.string.save), colors, Modifier.weight(1f), main = true) {
                val blocks = blocksByWeek[1].orEmpty()
                if (blocks.isEmpty()) showMessage(advancedNeedsBlock) else onSave(blocks)
            }
        }
    ) {
        Text(
            subtitle ?: stringResource(Res.string.prescription_sheet_subtitle), fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium,
            color = colors.onVariant, modifier = Modifier.padding(horizontal = 8.dp)
        )
        AdvancedPrescriptionEditor(
            blocksByWeek = blocksByWeek,
            onBlocksByWeekChange = { blocksByWeek = it },
            exerciseId = exerciseId,
            exerciseName = exerciseName
        )
    }
}
