package com.emanuel5014.trainable.ui.screens.workout

import androidx.compose.material.icons.outlined.Edit
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.local.entity.ExerciseEquipmentEntity
import com.emanuel5014.trainable.data.local.entity.SetLogEntity
import com.emanuel5014.trainable.data.repository.EQUIPMENT_NAME_MAX
import com.emanuel5014.trainable.domain.exercise.SetupNote
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.delete
import com.emanuel5014.trainable.sharedui.resources.equipment_add_cd
import com.emanuel5014.trainable.sharedui.resources.equipment_add_cd_chip
import com.emanuel5014.trainable.sharedui.resources.equipment_chip_cd
import com.emanuel5014.trainable.sharedui.resources.equipment_delete_message
import com.emanuel5014.trainable.sharedui.resources.equipment_delete_title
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
import com.emanuel5014.trainable.ui.components.formatWeight
import com.emanuel5014.trainable.ui.redesign.DialogButtons
import com.emanuel5014.trainable.ui.redesign.PillOrigin
import com.emanuel5014.trainable.ui.redesign.PillWindow
import com.emanuel5014.trainable.ui.redesign.RedesignCard
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignConfirm
import com.emanuel5014.trainable.ui.redesign.RedesignDialog
import com.emanuel5014.trainable.ui.redesign.RedesignField
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetRoundButton
import com.emanuel5014.trainable.ui.redesign.deform
import com.emanuel5014.trainable.ui.redesign.pressShrink
import com.emanuel5014.trainable.ui.redesign.redesignButton
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.redesign.rememberRedesignPress
import org.jetbrains.compose.resources.stringResource

/** Height of the pills under the name of the exercise. */
private val PillHeight = 44.dp

/** "+ Equipment", "+ Setup": what can be added to the exercise on screen, only outlined until there is one. */
@Composable
internal fun AddPill(label: String, description: String, colors: RedesignColors, modifier: Modifier = Modifier, onClick: () -> Unit) = Row(
    modifier = modifier
        .semantics(mergeDescendants = true) { contentDescription = description }
        .redesignButton(CircleShape, Color.Transparent, border = BorderStroke(1.dp, colors.onVariant.copy(alpha = 0.45f)), onClick = onClick)
        .heightIn(min = PillHeight)
        .padding(start = 12.dp, end = 16.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
    Icon(Icons.Rounded.Add, contentDescription = null, tint = colors.onVariant, modifier = Modifier.size(18.dp))
    Text(label, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.onVariant, maxLines = 1)
}

/** The specific cable or machine of the exercise, under its name: filled with its name once one is chosen, else "+ Equipment". */
@Composable
fun EquipmentChip(name: String?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = rememberRedesignColors()
    if (name == null) {
        AddPill(stringResource(Res.string.equipment_label), stringResource(Res.string.equipment_add_cd_chip), colors, modifier, onClick)
        return
    }
    val description = stringResource(Res.string.equipment_chip_cd, name)
    Row(
        modifier = modifier
            .semantics(mergeDescendants = true) { contentDescription = description }
            .redesignButton(CircleShape, colors.action, onClick = onClick)
            .heightIn(min = PillHeight)
            .padding(start = 14.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(Icons.Rounded.FitnessCenter, contentDescription = null, tint = colors.onAction, modifier = Modifier.size(18.dp))
        Text(
            name, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.onAction, maxLines = 1,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false)
        )
        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = colors.onAction, modifier = Modifier.size(20.dp))
    }
}

/** [EquipmentChip] once it has opened into its window: the same words in the window's ink; the plus turns into a cross, the arrow over. */
@Composable
private fun EquipmentChipOpen(name: String?, colors: RedesignColors, open: () -> Float) {
    if (name == null) AddPillOpen(stringResource(Res.string.equipment_label), colors, open)
    else Row(
        modifier = Modifier.heightIn(min = PillHeight).padding(start = 14.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(Icons.Rounded.FitnessCenter, contentDescription = null, tint = colors.on, modifier = Modifier.size(18.dp))
        Text(
            name, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on, maxLines = 1,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false)
        )
        Icon(
            Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = colors.on,
            modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = 180f * open() }
        )
    }
}

/** [AddPill] once it has opened into its window. */
@Composable
internal fun AddPillOpen(label: String, colors: RedesignColors, open: () -> Float) = Row(
    modifier = Modifier.heightIn(min = PillHeight).padding(start = 12.dp, end = 16.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
    Icon(
        Icons.Rounded.Add, contentDescription = null, tint = colors.on, modifier = Modifier.size(18.dp).graphicsLayer { rotationZ = 45f * open() }
    )
    Text(label, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on, maxLines = 1)
}

/** "Weights from last time on Straight cable": says where the weights of the sets come from. */
@Composable
fun EquipmentWeightsLine(name: String, modifier: Modifier = Modifier) = Text(
    stringResource(Res.string.equipment_weights_from, name), fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold,
    color = rememberRedesignColors().onVariant, modifier = modifier
)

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
    val colors = rememberRedesignColors()
    val weight = formatWeight(start.weightKg, weightUnit)
    val last = "$weight × ${start.reps}"
    RedesignCard(workoutColors().cardMid, modifier.fillMaxWidth(), radius = 28.dp, contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    stringResource(Res.string.equipment_first_time, equipmentName), fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold,
                    color = colors.on
                )
                Text(
                    if (fromName != null) stringResource(Res.string.equipment_first_time_other, fromName, last)
                    else stringResource(Res.string.equipment_first_time_none, last),
                    fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium, color = colors.onVariant
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SheetButton(stringResource(Res.string.equipment_i_choose), colors, Modifier.weight(1f), height = 48.dp, onClick = onDismiss)
                SheetButton(stringResource(Res.string.equipment_start_from, weight), colors, Modifier.weight(1f), main = true, height = 48.dp, onClick = onStart)
            }
        }
    }
}

/**
 * Which cable or machine the exercise is done on: one row per piece of equipment with its last working set and its
 * setup, "no specific equipment", and a field to add one. The pencil renames or deletes one. The chip itself opens into
 * it, and closes back with what was chosen ([chosenName]).
 */
@Composable
fun EquipmentWindow(
    origin: PillOrigin,
    chosenName: String?,
    items: List<ExerciseEquipmentEntity>,
    chosenId: Int?,
    lastSets: Map<Int, SetLogEntity>,
    weightUnit: String,
    onChoose: (Int?) -> Unit,
    onAdd: (String) -> Unit,
    onRename: (Int, String) -> Unit,
    onDelete: (Int) -> Unit,
    onClosed: () -> Unit
) {
    val colors = rememberRedesignColors()
    var newName by rememberSaveable { mutableStateOf("") }
    var editing by remember { mutableStateOf<ExerciseEquipmentEntity?>(null) }
    var deleting by remember { mutableStateOf<ExerciseEquipmentEntity?>(null) }
    PillWindow(
        origin, colors, radius = PillHeight / 2, title = stringResource(Res.string.equipment_sheet_title),
        face = { EquipmentChip(chosenName, onClick = {}) },
        header = { open -> EquipmentChipOpen(chosenName, colors, open) },
        onClosed = onClosed
    ) { window ->
        val add = {
            val name = newName.trim()
            if (name.isNotEmpty()) window.close {
                onAdd(name)
                newName = ""
            }
        }
        Column(Modifier.padding(start = 8.dp, end = 8.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                stringResource(Res.string.equipment_sheet_hint), fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium,
                color = colors.onVariant, modifier = Modifier.padding(start = 18.dp, end = 18.dp, bottom = 8.dp)
            )
            items.forEach { item ->
                val last = lastSets[item.id]
                val parts = listOfNotNull(
                    last?.let { "${formatWeight(it.pesoSollevato, weightUnit)} × ${it.repsEffettive}" },
                    item.setupNote?.let { SetupNote.oneLine(it) }?.takeIf { it.isNotBlank() }
                )
                EquipmentRow(
                    title = item.name,
                    subtitle = parts.joinToString(" · ").ifEmpty { stringResource(Res.string.equipment_not_used) },
                    icon = Icons.Rounded.FitnessCenter,
                    selected = item.id == chosenId,
                    colors = colors,
                    onEdit = { editing = item },
                    onClick = { window.close { onChoose(item.id) } }
                )
            }
            EquipmentRow(
                title = stringResource(Res.string.equipment_none),
                subtitle = stringResource(Res.string.equipment_none_hint),
                icon = Icons.Rounded.Block,
                selected = chosenId == null,
                colors = colors,
                onClick = { window.close { onChoose(null) } }
            )
            Row(
                Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RedesignField(
                    newName, { newName = it.take(EQUIPMENT_NAME_MAX) }, stringResource(Res.string.equipment_new_label), colors, Modifier.weight(1f),
                    placeholder = stringResource(Res.string.equipment_new_placeholder), labelInside = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { add() })
                )
                SheetRoundButton(Icons.Rounded.Add, stringResource(Res.string.equipment_add_cd), colors, enabled = newName.isNotBlank(), size = 56.dp) { add() }
            }
        }
    }

    editing?.let { item ->
        var name by remember(item.id) { mutableStateOf(item.name) }
        RedesignDialog(
            stringResource(Res.string.equipment_rename_title), colors, { editing = null },
            body = {
                RedesignField(name, { name = it.take(EQUIPMENT_NAME_MAX) }, stringResource(Res.string.equipment_name_label), colors, labelInside = true)
            }
        ) {
            DialogButtons(
                stringResource(Res.string.save), colors,
                onDismiss = {
                    editing = null
                    deleting = item
                },
                onConfirm = {
                    onRename(item.id, name)
                    editing = null
                },
                dismissLabel = stringResource(Res.string.delete), dismissDanger = true, enabled = name.isNotBlank()
            )
        }
    }

    deleting?.let { item ->
        RedesignConfirm(
            stringResource(Res.string.equipment_delete_title, item.name), stringResource(Res.string.equipment_delete_message),
            stringResource(Res.string.delete), colors, { deleting = null }, danger = true
        ) {
            onDelete(item.id)
            deleting = null
        }
    }
}

@Composable
private fun EquipmentRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    colors: RedesignColors,
    onEdit: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    val press = rememberRedesignPress()
    val fill by animateColorAsState(if (selected) colors.pick else colors.track, tween(RedesignMotion.OPEN), label = "equipmentRow")
    val ink = if (selected) colors.onPick else colors.on
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressShrink(press)
            .clip(press.deform(CircleShape))
            .background(fill)
            .selectable(selected, press.interaction, null, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 60.dp)
            .padding(start = 10.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.size(40.dp).background(if (selected) ink.copy(alpha = 0.12f) else colors.tile, CircleShape), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = if (selected) ink else colors.onTile, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold, color = ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                subtitle, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium,
                color = if (selected) ink.copy(alpha = 0.7f) else colors.onVariant, maxLines = 2, overflow = TextOverflow.Ellipsis
            )
        }
        if (onEdit != null) Box(Modifier.size(44.dp).redesignPress(role = Role.Button, onClick = onEdit), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Edit, contentDescription = stringResource(Res.string.equipment_rename_title), tint = ink, modifier = Modifier.size(20.dp))
        }
    }
}
