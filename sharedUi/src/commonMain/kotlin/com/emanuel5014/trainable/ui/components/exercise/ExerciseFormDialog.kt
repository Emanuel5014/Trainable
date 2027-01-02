package com.emanuel5014.trainable.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.data.local.entity.ExerciseEntity
import com.emanuel5014.trainable.domain.exercise.Equipment
import com.emanuel5014.trainable.domain.exercise.ExerciseForm
import com.emanuel5014.trainable.domain.exercise.ExerciseNames
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.add
import com.emanuel5014.trainable.sharedui.resources.category
import com.emanuel5014.trainable.sharedui.resources.exercise_name
import com.emanuel5014.trainable.sharedui.resources.exercise_name_taken
import com.emanuel5014.trainable.sharedui.resources.exercise_traits_equipment
import com.emanuel5014.trainable.sharedui.resources.exercise_traits_not_set
import com.emanuel5014.trainable.ui.redesign.DialogButtons
import com.emanuel5014.trainable.ui.redesign.FieldProblem
import com.emanuel5014.trainable.ui.redesign.LocalCardGlass
import com.emanuel5014.trainable.ui.redesign.RedesignDialog
import com.emanuel5014.trainable.ui.redesign.RedesignField
import com.emanuel5014.trainable.ui.redesign.RedesignMenu
import com.emanuel5014.trainable.ui.redesign.RedesignMenuAction
import com.emanuel5014.trainable.ui.redesign.SheetRows
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.screens.settings.LocalSettingsLook
import com.emanuel5014.trainable.ui.screens.settings.SeparatedRows
import com.emanuel5014.trainable.ui.screens.settings.SettingsRow
import com.emanuel5014.trainable.ui.screens.settings.settingsColors
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.stringResource

/**
 * The short form to create an exercise from a picker: the name, the category and the type of equipment; the whole one is
 * [com.emanuel5014.trainable.ui.screens.exercises.ExerciseFormPage]. The name is refused while it is that of another
 * exercise of the library ([ExerciseNames.isTaken]).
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
    /** Why the caller refuses the typed name (the trimmed name), shown under it like a taken name; null when it does not. */
    nameRefusal: (String) -> String? = { null }
) {
    var name by remember { mutableStateOf(initial.name) }
    var category by remember { mutableStateOf(initial.category.ifBlank { categories.firstOrNull() ?: "Custom" }) }
    var equipment by remember { mutableStateOf(initial.equipment) }
    val taken = remember(name, existingExercises, languageCode) { ExerciseNames.isTaken(name, existingExercises, languageCode, null) }
    val problem = if (taken) stringResource(Res.string.exercise_name_taken) else nameRefusal(name.trim())

    val colors = rememberRedesignColors()
    RedesignDialog(
        title = title, colors = colors, onDismiss = onDismiss,
        body = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                RedesignField(name, { name = it }, stringResource(Res.string.exercise_name), colors, labelInside = true)
                if (problem != null) FieldProblem(problem)
                SheetRows(colors) {
                    CompositionLocalProvider(LocalSettingsLook provides null, LocalCardGlass provides null) {
                        SeparatedRows { ExerciseKindRows(categories, category, equipment, languageCode, onCategory = { category = it }, onEquipment = { equipment = it }) }
                    }
                }
            }
        }
    ) {
        DialogButtons(
            stringResource(Res.string.add), colors, onDismiss = onDismiss, enabled = name.isNotBlank() && problem == null,
            onConfirm = { onConfirm(ExerciseForm(name = name.trim(), category = category, description = "", equipment = equipment)) }
        )
    }
}

/** The category and the type of equipment of an exercise, each with its menu. */
@Composable
internal fun ExerciseKindRows(
    categories: List<String>,
    category: String,
    equipment: Equipment?,
    languageCode: String,
    onCategory: (String) -> Unit,
    onEquipment: (Equipment?) -> Unit
) {
    PickRow(
        stringResource(Res.string.category), Icons.Rounded.Category, categories, category, { ExerciseTranslations.translateCategory(it, languageCode) }, onCategory
    )
    PickRow(
        stringResource(Res.string.exercise_traits_equipment), Icons.Rounded.FitnessCenter, listOf<Equipment?>(null) + Equipment.entries, equipment,
        { stringResource(it?.labelText() ?: Res.string.exercise_traits_not_set) }, onEquipment
    )
}

/** A row with what is chosen at its right; a tap opens the [options]. */
@Composable
private fun <T> PickRow(title: String, icon: ImageVector, options: List<T>, selected: T, name: @Composable (T) -> String, onSelect: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val colors = settingsColors()
    SettingsRow(title, icon = icon, onClick = { open = true }, trailing = {
        Text(
            name(selected), fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant, maxLines = 1,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 150.dp)
        )
        RedesignMenu(
            open, onDismiss = { open = false },
            options.map { option -> RedesignMenuAction(name(option), if (option == selected) Icons.Rounded.Check else null) { onSelect(option) } }
        )
    })
}
