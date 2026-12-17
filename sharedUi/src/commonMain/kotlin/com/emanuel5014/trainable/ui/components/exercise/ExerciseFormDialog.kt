package com.emanuel5014.trainable.ui.components

import androidx.compose.ui.draw.rotate
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.redesignButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.emanuel5014.trainable.ui.components.menu.MenuRowPosition
import com.emanuel5014.trainable.ui.components.menu.ExpressiveMenuItem
import com.emanuel5014.trainable.ui.components.menu.ExpressiveMenu
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.data.local.entity.ExerciseEntity
import com.emanuel5014.trainable.domain.exercise.Equipment
import com.emanuel5014.trainable.domain.exercise.ExerciseForm
import com.emanuel5014.trainable.domain.exercise.ExerciseNames
import com.emanuel5014.trainable.domain.exercise.ExerciseTraits
import com.emanuel5014.trainable.domain.exercise.Muscle
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.add
import com.emanuel5014.trainable.sharedui.resources.category
import com.emanuel5014.trainable.sharedui.resources.exercise_description
import com.emanuel5014.trainable.sharedui.resources.exercise_name
import com.emanuel5014.trainable.sharedui.resources.exercise_name_taken
import com.emanuel5014.trainable.sharedui.resources.exercise_traits_equipment
import com.emanuel5014.trainable.sharedui.resources.exercise_traits_muscles
import com.emanuel5014.trainable.sharedui.resources.exercise_traits_muscles_count
import com.emanuel5014.trainable.sharedui.resources.exercise_traits_not_set
import com.emanuel5014.trainable.sharedui.resources.save
import com.emanuel5014.trainable.ui.redesign.DialogButtons
import com.emanuel5014.trainable.ui.redesign.FieldLabel
import com.emanuel5014.trainable.ui.redesign.RedesignChip
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignDialog
import com.emanuel5014.trainable.ui.redesign.RedesignField
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import org.jetbrains.compose.resources.stringResource

/**
 * The form to create or edit an exercise, one for every screen that does either. The name is refused while it is that of
 * another exercise of the library ([ExerciseNames.isTaken]); [editingId] is the exercise being edited, which may keep its
 * own name. The category is picked among [categories] (new ones are made in the categories list of the exercises page).
 * [showDescription] is off where the caller has nowhere to keep a description. [showTraits] adds the equipment and the
 * muscles (up to [ExerciseTraits.MAX_MUSCLES]); it is off where the caller only asks for a name and a category.
 * [showEquipment] asks for the type of equipment alone: the pickers, where the form has to stay short.
 */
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

    val colors = rememberRedesignColors()
    RedesignDialog(
        title = title, colors = colors, onDismiss = onDismiss,
        body = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FieldLabel(stringResource(Res.string.exercise_name), colors)
                RedesignField(name, { name = it }, stringResource(Res.string.exercise_name), colors, placeholder = "")
                val problem = if (taken) stringResource(Res.string.exercise_name_taken) else refused
                if (problem != null) Text(
                    problem, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 16.dp).semantics { liveRegion = LiveRegionMode.Polite }
                )
                FormChoice(stringResource(Res.string.category), categories, category, colors, { ExerciseTranslations.translateCategory(it, languageCode) }) {
                    category = it
                }
                if (showEquipment) FormChoice(
                    stringResource(Res.string.exercise_traits_equipment), listOf<Equipment?>(null) + Equipment.entries, equipment, colors,
                    { stringResource(it?.labelText() ?: Res.string.exercise_traits_not_set) }
                ) { equipment = it }
                if (showTraits) MusclePicker(muscles, colors) { muscle -> muscles = if (muscle in muscles) muscles - muscle else muscles + muscle }
                if (showDescription) {
                    FieldLabel(stringResource(Res.string.exercise_description), colors)
                    RedesignField(
                        description, { description = it }, stringResource(Res.string.exercise_description), colors, placeholder = "", singleLine = false
                    )
                }
            }
        }
    ) {
        DialogButtons(
            stringResource(if (editingId != null) Res.string.save else Res.string.add), colors, onDismiss = onDismiss, enabled = canConfirm,
            onConfirm = {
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
        )
    }
}

/** A capsule with the [selected] one of [options], which opens them all. */
@Composable
private fun <T> FormChoice(
    label: String,
    options: List<T>,
    selected: T,
    colors: RedesignColors,
    name: @Composable (T) -> String,
    onSelect: (T) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    FieldLabel(label, colors)
    val turn by animateFloatAsState(
        if (open) 180f else 0f, tween(if (open) RedesignMotion.OPEN else RedesignMotion.CLOSE, easing = RedesignMotion.Open), label = "arrow"
    )
    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .redesignButton(RoundedCornerShape(22.dp), colors.track, role = Role.DropdownList) { open = true }
                .heightIn(min = 48.dp)
                .padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(name(selected), fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold, color = colors.on, modifier = Modifier.weight(1f))
            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = colors.onVariant, modifier = Modifier.size(22.dp).rotate(turn))
        }
        ExpressiveMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEachIndexed { i, option ->
                ExpressiveMenuItem(
                    text = name(option),
                    position = MenuRowPosition(i, options.size),
                    selected = option == selected,
                    onClick = {
                        open = false
                        onSelect(option)
                    }
                )
            }
        }
    }
}

/** The muscles to pick from, with how many of the [ExerciseTraits.MAX_MUSCLES] are taken; at the limit the others are off. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MusclePicker(selected: Set<Muscle>, colors: RedesignColors, onToggle: (Muscle) -> Unit) {
    Row(verticalAlignment = Alignment.Bottom) {
        FieldLabel(stringResource(Res.string.exercise_traits_muscles), colors, Modifier.weight(1f))
        Text(
            stringResource(Res.string.exercise_traits_muscles_count, selected.size, ExerciseTraits.MAX_MUSCLES), fontSize = 12.sp, lineHeight = 16.sp,
            fontWeight = FontWeight.Bold, color = colors.onVariant, modifier = Modifier.padding(end = 6.dp)
        )
    }
    val full = selected.size >= ExerciseTraits.MAX_MUSCLES
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Muscle.entries.forEach { muscle ->
            val on = muscle in selected
            RedesignChip(stringResource(muscle.labelText()), on, colors, enabled = on || !full) { onToggle(muscle) }
        }
    }
}
