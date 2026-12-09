package com.emanuel5014.trainable.ui.screens.workout

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.emanuel5014.trainable.data.local.entity.ExerciseEquipmentEntity
import com.emanuel5014.trainable.data.local.entity.SetLogEntity
import com.emanuel5014.trainable.data.repository.EQUIPMENT_NAME_MAX
import com.emanuel5014.trainable.domain.exercise.SetupNote
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.cancel
import com.emanuel5014.trainable.sharedui.resources.delete
import com.emanuel5014.trainable.sharedui.resources.equipment_add_cd
import com.emanuel5014.trainable.sharedui.resources.equipment_add_cd_chip
import com.emanuel5014.trainable.sharedui.resources.equipment_chip_cd
import com.emanuel5014.trainable.sharedui.resources.equipment_delete_message
import com.emanuel5014.trainable.sharedui.resources.equipment_delete_title
import com.emanuel5014.trainable.sharedui.resources.equipment_edit_hint
import com.emanuel5014.trainable.sharedui.resources.equipment_first_time
import com.emanuel5014.trainable.sharedui.resources.equipment_first_time_none
import com.emanuel5014.trainable.sharedui.resources.equipment_first_time_other
import com.emanuel5014.trainable.sharedui.resources.equipment_i_choose
import com.emanuel5014.trainable.sharedui.resources.equipment_label
import com.emanuel5014.trainable.sharedui.resources.equipment_name_label
import com.emanuel5014.trainable.sharedui.resources.equipment_new_label
import com.emanuel5014.trainable.sharedui.resources.equipment_new_placeholder
import com.emanuel5014.trainable.sharedui.resources.equipment_none
import com.emanuel5014.trainable.sharedui.resources.equipment_none_hint
import com.emanuel5014.trainable.sharedui.resources.equipment_not_used
import com.emanuel5014.trainable.sharedui.resources.equipment_rename_title
import com.emanuel5014.trainable.sharedui.resources.equipment_sheet_hint
import com.emanuel5014.trainable.sharedui.resources.equipment_sheet_title
import com.emanuel5014.trainable.sharedui.resources.equipment_start_from
import com.emanuel5014.trainable.sharedui.resources.equipment_weights_from
import com.emanuel5014.trainable.sharedui.resources.save
import com.emanuel5014.trainable.ui.components.GymInputField
import com.emanuel5014.trainable.ui.components.dialogs.ConfirmDeleteDialog
import com.emanuel5014.trainable.ui.components.formatWeight
import com.emanuel5014.trainable.ui.theme.OnPrimary
import com.emanuel5014.trainable.ui.theme.OnSurface
import com.emanuel5014.trainable.ui.theme.OnSurfaceVariant
import com.emanuel5014.trainable.ui.theme.Primary
import com.emanuel5014.trainable.ui.theme.Shapes
import com.emanuel5014.trainable.ui.theme.Surface as SurfaceColor
import com.emanuel5014.trainable.ui.theme.SurfaceContainer
import com.emanuel5014.trainable.ui.theme.SurfaceContainerHigh
import com.emanuel5014.trainable.ui.theme.SurfaceContainerHighest
import com.emanuel5014.trainable.ui.util.uppercaseUi
import org.jetbrains.compose.resources.stringResource

/**
 * The specific cable or machine of the exercise, under its name: filled with its name once one is chosen, else a faint
 * "+ Equipment" chip like the one of the machine setup.
 */
@Composable
fun EquipmentChip(name: String?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    if (name == null) {
        val description = stringResource(Res.string.equipment_add_cd_chip)
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = Color.Transparent,
            border = BorderStroke(1.dp, OnSurfaceVariant.copy(alpha = 0.45f)),
            modifier = modifier.semantics { contentDescription = description }
        ) {
            Row(
                modifier = Modifier.height(40.dp).padding(start = 12.dp, end = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = OnSurfaceVariant, modifier = Modifier.size(18.dp))
                Text(
                    text = stringResource(Res.string.equipment_label),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = OnSurfaceVariant
                )
            }
        }
        return
    }
    val description = stringResource(Res.string.equipment_chip_cd, name)
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Primary,
        contentColor = OnPrimary,
        modifier = modifier.semantics { contentDescription = description }
    ) {
        Row(
            modifier = Modifier.height(40.dp).padding(start = 12.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Rounded.FitnessCenter, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(
                text = name,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(18.dp))
        }
    }
}

/** "Weights from last time on Straight cable": says where the weights of the sets come from. */
@Composable
fun EquipmentWeightsLine(name: String, modifier: Modifier = Modifier) {
    Text(
        text = stringResource(Res.string.equipment_weights_from, name),
        style = MaterialTheme.typography.bodySmall,
        color = OnSurfaceVariant,
        modifier = modifier
    )
}

/**
 * The first time on a piece of equipment: nothing to copy, so the weights are left to the lifter, with what was last
 * done on another one ([fromName], null for none) offered as a start.
 */
@Composable
fun EquipmentStartCard(
    equipmentName: String,
    fromName: String?,
    start: EquipmentStart,
    weightUnit: String,
    onStart: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val weight = formatWeight(start.weightKg, weightUnit)
    val last = "$weight × ${start.reps}"
    Surface(shape = Shapes.large, color = SurfaceContainer, modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = stringResource(Res.string.equipment_first_time, equipmentName),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = OnSurface
            )
            Text(
                text = if (fromName != null) stringResource(Res.string.equipment_first_time_other, fromName, last)
                else stringResource(Res.string.equipment_first_time_none, last),
                style = MaterialTheme.typography.bodyMedium,
                color = OnSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(onClick = onStart, shape = CircleShape, color = SurfaceContainerHighest, contentColor = OnSurface) {
                    Box(modifier = Modifier.heightIn(min = 44.dp).padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(Res.string.equipment_start_from, weight).uppercaseUi(),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                OutlinedButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 44.dp)) {
                    Text(
                        text = stringResource(Res.string.equipment_i_choose).uppercaseUi(),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = OnSurface
                    )
                }
            }
        }
    }
}

/**
 * Which cable or machine the exercise is done on: one row per piece of equipment with its last working set and its
 * setup, "no specific equipment", and a field to add one. A long press renames or deletes one.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EquipmentSheet(
    exerciseName: String,
    items: List<ExerciseEquipmentEntity>,
    chosenId: Int?,
    lastSets: Map<Int, SetLogEntity>,
    weightUnit: String,
    onChoose: (Int?) -> Unit,
    onAdd: (String) -> Unit,
    onRename: (Int, String) -> Unit,
    onDelete: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var newName by rememberSaveable { mutableStateOf("") }
    var editing by remember { mutableStateOf<ExerciseEquipmentEntity?>(null) }
    var deleting by remember { mutableStateOf<ExerciseEquipmentEntity?>(null) }
    val add = {
        val name = newName.trim()
        if (name.isNotEmpty()) {
            onAdd(name)
            newName = ""
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = SurfaceColor,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = exerciseName.uppercaseUi(),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Black,
                    color = Primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(Res.string.equipment_sheet_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = OnSurface
                )
                Text(
                    text = stringResource(Res.string.equipment_sheet_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnSurfaceVariant
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items.forEach { item ->
                    val last = lastSets[item.id]
                    val parts = listOfNotNull(
                        last?.let { "${formatWeight(it.pesoSollevato, weightUnit)} × ${it.repsEffettive}" },
                        item.setupNote?.let { SetupNote.oneLine(it) }?.takeIf { it.isNotBlank() }
                    )
                    EquipmentRow(
                        title = item.name,
                        subtitle = parts.joinToString(" · ").ifEmpty { stringResource(Res.string.equipment_not_used) },
                        selected = item.id == chosenId,
                        onClick = { onChoose(item.id) },
                        onLongClick = { editing = item }
                    )
                }
                EquipmentRow(
                    title = stringResource(Res.string.equipment_none),
                    subtitle = stringResource(Res.string.equipment_none_hint),
                    selected = chosenId == null,
                    muted = true,
                    onClick = { onChoose(null) },
                    onLongClick = null
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(Res.string.equipment_new_label).uppercaseUi(),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = OnSurfaceVariant
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GymInputField(
                        value = newName,
                        onValueChange = { newName = it.take(EQUIPMENT_NAME_MAX) },
                        label = stringResource(Res.string.equipment_name_label),
                        placeholder = stringResource(Res.string.equipment_new_placeholder),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { add() }),
                        modifier = Modifier.weight(1f)
                    )
                    FilledIconButton(
                        onClick = add,
                        enabled = newName.isNotBlank(),
                        modifier = Modifier.size(56.dp),
                        colors = IconButtonDefaults.filledIconButtonColors(containerColor = Primary, contentColor = OnPrimary)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = stringResource(Res.string.equipment_add_cd))
                    }
                }
            }
            if (items.isNotEmpty()) {
                Text(
                    text = stringResource(Res.string.equipment_edit_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = OnSurfaceVariant
                )
            }
        }
    }

    editing?.let { item ->
        var name by remember(item.id) { mutableStateOf(item.name) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(stringResource(Res.string.equipment_rename_title)) },
            text = {
                GymInputField(
                    value = name,
                    onValueChange = { name = it.take(EQUIPMENT_NAME_MAX) },
                    label = stringResource(Res.string.equipment_name_label)
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRename(item.id, name)
                        editing = null
                    },
                    enabled = name.isNotBlank()
                ) { Text(stringResource(Res.string.save).uppercaseUi(), fontWeight = FontWeight.ExtraBold) }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        editing = null
                        deleting = item
                    }) { Text(stringResource(Res.string.delete).uppercaseUi(), color = MaterialTheme.colorScheme.error) }
                    TextButton(onClick = { editing = null }) { Text(stringResource(Res.string.cancel).uppercaseUi()) }
                }
            },
            containerColor = SurfaceContainerHigh
        )
    }

    deleting?.let { item ->
        ConfirmDeleteDialog(
            title = stringResource(Res.string.equipment_delete_title, item.name),
            message = stringResource(Res.string.equipment_delete_message),
            onConfirm = {
                onDelete(item.id)
                deleting = null
            },
            onDismiss = { deleting = null }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EquipmentRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    muted: Boolean = false
) {
    val shape = RoundedCornerShape(if (selected) 36.dp else 20.dp)
    Surface(
        shape = shape,
        color = if (selected) SurfaceContainerHighest else SurfaceContainerHigh,
        border = if (selected) BorderStroke(2.dp, Primary) else null,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { this.selected = selected }
    ) {
        Row(
            modifier = Modifier
                .combinedClickable(role = Role.RadioButton, onClick = onClick, onLongClick = onLongClick)
                .heightIn(min = 68.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(if (selected) Primary else SurfaceContainerHighest, RoundedCornerShape(if (selected) 20.dp else 14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (muted) Icons.Rounded.RemoveCircleOutline else Icons.Rounded.FitnessCenter,
                    contentDescription = null,
                    tint = if (selected) OnPrimary else OnSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (muted && !selected) OnSurfaceVariant else OnSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = OnSurfaceVariant, maxLines = 2)
            }
            if (selected) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = Primary, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(2.dp))
            }
        }
    }
}
