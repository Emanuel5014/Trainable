package com.emanuel5014.trainable.ui.components

import com.emanuel5014.trainable.ui.glass.LocalPlatformGlass
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.add
import com.emanuel5014.trainable.sharedui.resources.cancel
import com.emanuel5014.trainable.sharedui.resources.category
import com.emanuel5014.trainable.sharedui.resources.exercise_description
import com.emanuel5014.trainable.sharedui.resources.exercise_name
import com.emanuel5014.trainable.sharedui.resources.exercise_name_taken
import com.emanuel5014.trainable.sharedui.resources.exercise_traits_equipment
import com.emanuel5014.trainable.sharedui.resources.exercise_traits_muscles
import com.emanuel5014.trainable.sharedui.resources.exercise_traits_muscles_count
import com.emanuel5014.trainable.sharedui.resources.exercise_traits_not_set
import com.emanuel5014.trainable.sharedui.resources.save
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.data.local.entity.ExerciseEntity
import com.emanuel5014.trainable.domain.exercise.Equipment
import com.emanuel5014.trainable.domain.exercise.ExerciseForm
import com.emanuel5014.trainable.domain.exercise.ExerciseNames
import com.emanuel5014.trainable.domain.exercise.ExerciseTraits
import com.emanuel5014.trainable.domain.exercise.Muscle
import com.emanuel5014.trainable.ui.theme.OnSurface
import com.emanuel5014.trainable.ui.theme.OnSurfaceVariant
import com.emanuel5014.trainable.ui.theme.Primary
import com.emanuel5014.trainable.ui.theme.Shapes
import com.emanuel5014.trainable.ui.theme.Spacing
import com.emanuel5014.trainable.ui.theme.SurfaceContainerHigh
import com.emanuel5014.trainable.ui.util.uppercaseUi

/**
 * The form to create or edit an exercise, one for every screen that does either. The name is refused while it is that of
 * another exercise of the library ([ExerciseNames.isTaken]); [editingId] is the exercise being edited, which may keep its
 * own name. The category is picked among [categories] (new ones are made in the categories list of the exercises page).
 * [showDescription] is off where the caller has nowhere to keep a description. [showTraits] adds the equipment and the
 * muscles (up to [ExerciseTraits.MAX_MUSCLES]); it is off where the caller only asks for a name and a category.
 * [showEquipment] asks for the type of equipment alone: the pickers, where the form has to stay short.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseFormDialog(
    title: String,
    categories: List<String>,
    existingExercises: List<ExerciseEntity>,
    languageCode: String,
    onConfirm: (ExerciseForm) -> Unit,
    onDismiss: () -> Unit,
    initial: ExerciseForm = ExerciseForm(),
    editingId: Int? = null,
    showDescription: Boolean = true,
    showTraits: Boolean = false,
    showEquipment: Boolean = showTraits,
    /** Why the caller refuses the typed name (the trimmed name), shown under it like a taken name; null when it does not. */
    nameRefusal: (String) -> String? = { null }
) {
    var name by remember { mutableStateOf(initial.name) }
    var category by remember { mutableStateOf(initial.category.ifBlank { categories.firstOrNull() ?: "Custom" }) }
    var description by remember { mutableStateOf(initial.description) }
    var equipment by remember { mutableStateOf(initial.equipment) }
    var muscles by remember { mutableStateOf(initial.muscles) }
    val taken = remember(name, existingExercises, languageCode, editingId) {
        ExerciseNames.isTaken(name, existingExercises, languageCode, editingId)
    }
    val refused = nameRefusal(name.trim())
    val canConfirm = name.isNotBlank() && !taken && refused == null

    AlertDialog(
        modifier = Modifier.imePadding(),
        onDismissRequest = onDismiss,
        title = { Text(text = title, color = OnSurface, fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.medium)
            ) {
                GymInputField(
                    value = name,
                    onValueChange = { name = it },
                    label = stringResource(Res.string.exercise_name),
                    supportingText = if (taken) stringResource(Res.string.exercise_name_taken) else refused,
                    isError = taken || refused != null,
                    modifier = Modifier.fillMaxWidth()
                )
                FormDropdown(
                    label = stringResource(Res.string.category),
                    value = ExerciseTranslations.translateCategory(category, languageCode)
                ) { close ->
                    categories.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(ExerciseTranslations.translateCategory(option, languageCode)) },
                            onClick = {
                                category = option
                                close()
                            }
                        )
                    }
                }
                if (showEquipment) {
                    FormDropdown(
                        label = stringResource(Res.string.exercise_traits_equipment),
                        value = stringResource(equipment?.labelText() ?: Res.string.exercise_traits_not_set)
                    ) { close ->
                        DropdownMenuItem(
                            text = { Text(stringResource(Res.string.exercise_traits_not_set)) },
                            onClick = {
                                equipment = null
                                close()
                            }
                        )
                        Equipment.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(stringResource(option.labelText())) },
                                onClick = {
                                    equipment = option
                                    close()
                                }
                            )
                        }
                    }
                }
                if (showTraits) {
                    MusclePicker(
                        selected = muscles,
                        onToggle = { muscle -> muscles = if (muscle in muscles) muscles - muscle else muscles + muscle }
                    )
                }
                if (showDescription) {
                    GymInputField(
                        value = description,
                        onValueChange = { description = it },
                        label = stringResource(Res.string.exercise_description),
                        singleLine = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            GymButton(
                onClick = {
                    if (canConfirm) {
                        onConfirm(
                            ExerciseForm(
                                name = name.trim(),
                                category = category,
                                description = description.trim(),
                                muscles = if (showTraits) muscles else emptySet(),
                                equipment = if (showEquipment) equipment else null
                            )
                        )
                    }
                },
                enabled = canConfirm
            ) {
                Text(
                    text = stringResource(if (editingId != null) Res.string.save else Res.string.add).uppercaseUi(),
                    fontWeight = FontWeight.ExtraBold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.cancel).uppercaseUi(), color = OnSurfaceVariant)
            }
        },
        containerColor = SurfaceContainerHigh,
        shape = Shapes.extraLarge
    )
}

/** A read-only field that opens a menu of [items]; the items get a function that closes the menu after a pick. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FormDropdown(label: String, value: String, items: @Composable (close: () -> Unit) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        Box(
            modifier = Modifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (!expanded) expanded = true
            }
        ) {
            OutlinedTextField(
                value = value,
                onValueChange = {},
                readOnly = true,
                enabled = true,
                label = { Text(label) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                modifier = Modifier
                    .menuAnchor(type = ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth(),
                shape = Shapes.large,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Primary,
                    unfocusedBorderColor = OnSurfaceVariant.copy(alpha = 0.5f)
                )
            )
        }
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            LocalPlatformGlass.current.NotAnOverlay()
            items { expanded = false }
        }
    }
}

/** The muscles to pick from, with how many of the [ExerciseTraits.MAX_MUSCLES] are taken; at the limit the others are off. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MusclePicker(selected: Set<Muscle>, onToggle: (Muscle) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(Res.string.exercise_traits_muscles),
                style = MaterialTheme.typography.labelLarge,
                color = OnSurfaceVariant
            )
            Text(
                text = stringResource(Res.string.exercise_traits_muscles_count, selected.size, ExerciseTraits.MAX_MUSCLES),
                style = MaterialTheme.typography.labelLarge,
                color = OnSurfaceVariant
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.small),
            verticalArrangement = Arrangement.spacedBy(Spacing.xtraSmall)
        ) {
            Muscle.entries.forEach { muscle ->
                val isSelected = muscle in selected
                FilterChip(
                    selected = isSelected,
                    onClick = { onToggle(muscle) },
                    enabled = isSelected || selected.size < ExerciseTraits.MAX_MUSCLES,
                    label = { Text(stringResource(muscle.labelText())) }
                )
            }
        }
    }
}
