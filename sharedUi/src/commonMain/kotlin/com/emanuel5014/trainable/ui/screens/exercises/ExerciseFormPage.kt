package com.emanuel5014.trainable.ui.screens.exercises

import androidx.compose.foundation.layout.Box
import com.emanuel5014.trainable.ui.redesign.frostPage
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.emanuel5014.trainable.data.local.entity.ExerciseEntity
import com.emanuel5014.trainable.domain.exercise.ExerciseForm
import com.emanuel5014.trainable.domain.exercise.ExerciseNames
import com.emanuel5014.trainable.domain.exercise.ExerciseTraits
import com.emanuel5014.trainable.domain.exercise.Muscle
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.add
import com.emanuel5014.trainable.sharedui.resources.exercise_description
import com.emanuel5014.trainable.sharedui.resources.exercise_name
import com.emanuel5014.trainable.sharedui.resources.exercise_name_taken
import com.emanuel5014.trainable.sharedui.resources.exercise_traits_muscles
import com.emanuel5014.trainable.sharedui.resources.exercise_traits_muscles_count
import com.emanuel5014.trainable.sharedui.resources.save
import com.emanuel5014.trainable.ui.components.ExerciseKindRows
import com.emanuel5014.trainable.ui.components.LocalExercisePlatformUi
import com.emanuel5014.trainable.ui.components.labelText
import com.emanuel5014.trainable.ui.redesign.FieldProblem
import com.emanuel5014.trainable.ui.redesign.RedesignChip
import com.emanuel5014.trainable.ui.redesign.RedesignField
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.screens.settings.SettingsCard
import com.emanuel5014.trainable.ui.screens.settings.SettingsLabel
import com.emanuel5014.trainable.ui.screens.settings.SettingsPage
import com.emanuel5014.trainable.ui.screens.settings.SettingsPanel
import com.emanuel5014.trainable.ui.screens.settings.settingsColors
import kotlinx.coroutines.flow.firstOrNull
import org.jetbrains.compose.resources.stringResource

/**
 * The page to create or edit an exercise: its name, category and equipment, up to [ExerciseTraits.MAX_MUSCLES] muscles and
 * a description. The name is refused while it is that of another exercise of the library ([ExerciseNames.isTaken]);
 * [editingId] is the exercise being edited, which may keep its own name. It opens over whatever asked for it.
 */
@Composable
fun ExerciseFormPage(
    title: String,
    eyebrow: String,
    categories: List<String>,
    existingExercises: List<ExerciseEntity>,
    languageCode: String,
    onConfirm: (ExerciseForm) -> Unit,
    onDismiss: () -> Unit,
    initial: ExerciseForm = ExerciseForm(),
    editingId: Int? = null
) = Dialog(onDismissRequest = onDismiss, properties = LocalExercisePlatformUi.current.detailDialogProperties()) {
    var name by rememberSaveable { mutableStateOf(initial.name) }
    var category by rememberSaveable { mutableStateOf(initial.category.ifBlank { categories.firstOrNull() ?: "Custom" }) }
    var description by rememberSaveable { mutableStateOf(initial.description) }
    var equipment by rememberSaveable { mutableStateOf(initial.equipment) }
    var muscles by remember { mutableStateOf(initial.muscles) }
    val taken = remember(name, existingExercises, languageCode, editingId) {
        ExerciseNames.isTaken(name, existingExercises, languageCode, editingId)
    }
    Box(Modifier.frostPage()) {
    SettingsPage(
        title = title, eyebrow = eyebrow, onBack = onDismiss,
        floating = {
            SheetButton(
                stringResource(if (editingId != null) Res.string.save else Res.string.add), settingsColors(), icon = Icons.Rounded.Check, main = true,
                enabled = name.isNotBlank() && !taken
            ) {
                onConfirm(
                    ExerciseForm(name = name.trim(), category = category, description = description.trim(), muscles = muscles, equipment = equipment)
                )
            }
        }
    ) {
        val colors = settingsColors()
        SettingsPanel(spacing = 8.dp) {
            RedesignField(name, { name = it }, stringResource(Res.string.exercise_name), colors, labelInside = true)
            if (taken) FieldProblem(stringResource(Res.string.exercise_name_taken))
        }
        SettingsCard { ExerciseKindRows(categories, category, equipment, languageCode, onCategory = { category = it }, onEquipment = { equipment = it }) }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SettingsLabel(stringResource(Res.string.exercise_traits_muscles), Modifier.weight(1f))
                Text(
                    stringResource(Res.string.exercise_traits_muscles_count, muscles.size, ExerciseTraits.MAX_MUSCLES), fontSize = 12.sp, lineHeight = 16.sp,
                    fontWeight = FontWeight.ExtraBold, color = colors.accent, modifier = Modifier.padding(end = 4.dp)
                )
            }
            MuscleChips(muscles) { muscle -> muscles = if (muscle in muscles) muscles - muscle else muscles + muscle }
        }
        SettingsPanel {
            RedesignField(
                description, { description = it }, stringResource(Res.string.exercise_description), colors, labelInside = true, singleLine = false, minLines = 3,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
            )
        }
    }
    }
}

/** The muscles to pick from; once [ExerciseTraits.MAX_MUSCLES] are taken the others are off. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MuscleChips(selected: Set<Muscle>, onToggle: (Muscle) -> Unit) {
    val solid = rememberRedesignColors()
    val full = selected.size >= ExerciseTraits.MAX_MUSCLES
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Muscle.entries.forEach { muscle ->
            val on = muscle in selected
            RedesignChip(stringResource(muscle.labelText()), on, solid, enabled = on || !full, onPage = true) { onToggle(muscle) }
        }
    }
}
