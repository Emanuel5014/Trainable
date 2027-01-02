package com.emanuel5014.trainable.ui.screens.exercises

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.emanuel5014.trainable.ui.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.data.local.entity.ExerciseEntity
import com.emanuel5014.trainable.domain.exercise.ExerciseFilter
import com.emanuel5014.trainable.domain.exercise.ExerciseForm
import com.emanuel5014.trainable.domain.exercise.ExerciseListFilter
import com.emanuel5014.trainable.domain.exercise.ExerciseTraits
import com.emanuel5014.trainable.domain.exercise.TraitFilter
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.all
import com.emanuel5014.trainable.sharedui.resources.custom_categories
import com.emanuel5014.trainable.sharedui.resources.custom_categories_desc
import com.emanuel5014.trainable.sharedui.resources.editable_preset_exercises
import com.emanuel5014.trainable.sharedui.resources.editable_preset_exercises_desc
import com.emanuel5014.trainable.sharedui.resources.exercise_media_count
import com.emanuel5014.trainable.sharedui.resources.exercise_media_desc
import com.emanuel5014.trainable.sharedui.resources.exercise_media_filter_hidden
import com.emanuel5014.trainable.sharedui.resources.exercise_media_filter_with
import com.emanuel5014.trainable.sharedui.resources.exercise_media_filter_without
import com.emanuel5014.trainable.sharedui.resources.exercise_media_large
import com.emanuel5014.trainable.sharedui.resources.exercise_media_large_desc
import com.emanuel5014.trainable.sharedui.resources.exercise_media_remove_all
import com.emanuel5014.trainable.sharedui.resources.exercise_media_remove_all_message
import com.emanuel5014.trainable.sharedui.resources.exercise_media_remove_all_title
import com.emanuel5014.trainable.sharedui.resources.exercise_media_show
import com.emanuel5014.trainable.sharedui.resources.exercises_manage_desc
import com.emanuel5014.trainable.sharedui.resources.exercises_title
import com.emanuel5014.trainable.sharedui.resources.filter_custom
import com.emanuel5014.trainable.sharedui.resources.filter_favorites
import com.emanuel5014.trainable.sharedui.resources.new_exercise
import com.emanuel5014.trainable.sharedui.resources.reset
import com.emanuel5014.trainable.sharedui.resources.reset_exercise_names
import com.emanuel5014.trainable.sharedui.resources.reset_exercise_names_confirm
import com.emanuel5014.trainable.sharedui.resources.reset_exercise_names_message
import com.emanuel5014.trainable.ui.components.ExerciseEmptyState
import com.emanuel5014.trainable.ui.components.ExerciseFilterBar
import com.emanuel5014.trainable.ui.components.ExerciseFilterOption
import com.emanuel5014.trainable.ui.components.ExerciseSearchWithTraitFilter
import com.emanuel5014.trainable.ui.components.GymLoadingIndicator
import com.emanuel5014.trainable.ui.components.LocalExercisePlatformUi
import com.emanuel5014.trainable.ui.components.LocalShowMessage
import com.emanuel5014.trainable.ui.components.exerciseRowEquipment
import com.emanuel5014.trainable.ui.redesign.PageDangerButton
import com.emanuel5014.trainable.ui.redesign.RedesignConfirm
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.pageGroup
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.screens.settings.LocalSettingsLook
import com.emanuel5014.trainable.ui.screens.settings.SettingsCard
import com.emanuel5014.trainable.ui.screens.settings.SettingsLabel
import com.emanuel5014.trainable.ui.screens.settings.SettingsListPage
import com.emanuel5014.trainable.ui.screens.settings.SettingsNest
import com.emanuel5014.trainable.ui.screens.settings.SettingsPanel
import com.emanuel5014.trainable.ui.screens.settings.SettingsReveal
import com.emanuel5014.trainable.ui.screens.settings.SettingsRow
import com.emanuel5014.trainable.ui.screens.settings.SettingsToggleRow
import com.emanuel5014.trainable.ui.screens.settings.search.SettingKey
import com.emanuel5014.trainable.ui.screens.settings.search.settingsTarget
import com.emanuel5014.trainable.ui.screens.settings.settingsColors
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** What the page is asking about right now; at most one window is open. */
private enum class ExercisesWindow { Categories, ResetNames, RemoveMedia }

/**
 * Where the exercises are managed: the media switches, what can be changed in the library, then the list with its search
 * and filters. A tap on a picture opens or adds the media, the rest of a row opens the exercise.
 */
@Composable
fun ExercisesContent(
    onNavigateBack: () -> Unit,
    controller: ExercisesState
) {
    val exercises by controller.exercises.collectAsState()
    val categories by controller.categories.collectAsState()
    val namesInUse by controller.namesInUse.collectAsState()
    val mediaEnabled by controller.mediaEnabled.collectAsState()
    val largePreview by controller.largePreview.collectAsState()
    val languageCode by controller.languageCode.collectAsState()
    val editablePresets by controller.editablePresetExercises.collectAsState()
    val customCategories by controller.customCategories.collectAsState()

    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(ExerciseFilter.ALL) }
    var traitFilter by remember { mutableStateOf(TraitFilter.NONE) }
    var viewerExerciseId by rememberSaveable { mutableStateOf<Int?>(null) }
    var detailExerciseId by rememberSaveable { mutableStateOf<Int?>(null) }
    var window by remember { mutableStateOf<ExercisesWindow?>(null) }
    // What the new exercise starts with: the search that found nothing, or empty from the button; null while not creating
    var newExerciseName by rememberSaveable { mutableStateOf<String?>(null) }
    val showMessage = LocalShowMessage.current
    val resetDoneText = stringResource(Res.string.reset_exercise_names)

    // A new exercise opens its detail, where the media is added
    LaunchedEffect(controller) { controller.createdExerciseId.collect { detailExerciseId = it } }

    val mediaUi = LocalExercisePlatformUi.current
    val pickMedia = mediaUi.rememberMediaPicker { exerciseId, uri -> controller.attach(exerciseId, uri) }
    mediaUi.ImportMessages(controller.messages)

    val all = exercises
    val library = remember(all) { all.orEmpty().filter { !it.isDeleted } }
    val hiddenCount = all.orEmpty().size - library.size
    val withMediaCount = library.count { it.mediaPath != null }
    val groups = remember(all, query, filter, languageCode, traitFilter) {
        ExerciseListFilter.groups(all.orEmpty(), query, filter, languageCode, traitFilter)
    }
    // The rows have the style's solid colours, also over a drawing
    val solid = rememberRedesignColors()

    SettingsListPage(
        title = stringResource(Res.string.exercises_title),
        subtitle = stringResource(Res.string.exercises_manage_desc),
        onBack = onNavigateBack,
        spacing = 0.dp,
        // Not before the list is there: the name check of the form needs it
        floating = if (all == null) null else {
            { SheetButton(stringResource(Res.string.new_exercise), settingsColors(), icon = Icons.Rounded.Add, main = true) { newExerciseName = "" } }
        }
    ) {
        item(key = "media") {
            SettingsCard {
                SettingsNest(open = mediaEnabled, parent = {
                    SettingsToggleRow(
                        stringResource(Res.string.exercise_media_show), mediaEnabled, controller::setMediaEnabled, icon = Icons.Rounded.Image,
                        description = stringResource(Res.string.exercise_media_desc), modifier = Modifier.settingsTarget(SettingKey.ExerciseMedia)
                    )
                }) {
                    SettingsToggleRow(
                        stringResource(Res.string.exercise_media_large), largePreview, controller::setLargePreview, nested = true,
                        description = stringResource(Res.string.exercise_media_large_desc), modifier = Modifier.settingsTarget(SettingKey.LargePreview)
                    )
                }
            }
        }
        item(key = "library") {
            SettingsCard(Modifier.padding(top = 16.dp)) {
                SettingsToggleRow(
                    stringResource(Res.string.editable_preset_exercises), editablePresets, controller::setEditablePresetExercises, icon = Icons.Rounded.Edit,
                    description = stringResource(Res.string.editable_preset_exercises_desc), modifier = Modifier.settingsTarget(SettingKey.EditablePresets)
                )
                SettingsReveal(editablePresets) {
                    SettingsRow(
                        stringResource(Res.string.reset_exercise_names), Modifier.settingsTarget(SettingKey.ResetExerciseNames), icon = Icons.Rounded.RestartAlt,
                        danger = true, onClick = { window = ExercisesWindow.ResetNames }
                    )
                }
                SettingsRow(
                    stringResource(Res.string.custom_categories), icon = Icons.Rounded.Category, description = stringResource(Res.string.custom_categories_desc),
                    onClick = { window = ExercisesWindow.Categories }, modifier = Modifier.settingsTarget(SettingKey.CustomCategories)
                )
            }
        }
        item(key = "summary") {
            MediaSummary(withMediaCount, library.size, Modifier.padding(top = 14.dp)) { window = ExercisesWindow.RemoveMedia }
        }
        item(key = "search") {
            ExerciseSearchWithTraitFilter(
                query = query,
                onQueryChange = { query = it },
                traitFilter = traitFilter,
                onTraitFilterChange = { traitFilter = it },
                resultCount = groups.sumOf { it.entries.size },
                languageCode = languageCode,
                modifier = Modifier.padding(top = 16.dp),
                onPage = true
            )
        }
        item(key = "filters") {
            ExerciseFilterBar(
                options = ExerciseListFilter.filtersToShow(hiddenCount, library.count { it.isFavorite }, filter).map { option ->
                    ExerciseFilterOption(label = stringResource(labelOf(option)), checked = option == filter) { filter = option }
                },
                modifier = Modifier.padding(top = 12.dp),
                onPage = true
            )
        }

        if (all == null) item(key = "loading") {
            Box(Modifier.fillMaxWidth().padding(vertical = 40.dp), contentAlignment = Alignment.Center) { GymLoadingIndicator() }
        } else if (groups.isEmpty()) item(key = "empty") {
            SettingsPanel(Modifier.padding(top = 18.dp)) {
                ExerciseEmptyState(
                    onReset = if (traitFilter.isActive) ({ traitFilter = TraitFilter.NONE }) else null,
                    createName = query,
                    onCreate = { newExerciseName = query.trim() }
                )
            }
        }

        groups.forEach { group ->
            item(key = "category_${group.category}") { SettingsLabel(group.category, Modifier.animateItem().padding(top = 22.dp, bottom = 8.dp)) }
            pageGroup(group.entries, key = { it.exercise.id }, colors = solid) { entry ->
                val exercise = entry.exercise
                ExerciseListRow(
                    name = entry.name,
                    category = group.category,
                    mediaFile = exercise.mediaPath,
                    isCustom = exercise.id >= ExerciseEntity.FIRST_CUSTOM_ID,
                    isHidden = exercise.isDeleted,
                    onThumbnailClick = { if (exercise.mediaPath != null) viewerExerciseId = exercise.id else pickMedia(exercise.id) },
                    onClick = { detailExerciseId = exercise.id },
                    // A hidden exercise is not for picking media: its detail is where it is restored
                    mediaAction = filter != ExerciseFilter.HIDDEN,
                    isFavorite = exercise.isFavorite,
                    equipment = exerciseRowEquipment(exercise)
                )
            }
        }
    }

    // What opens over the page

    viewerExerciseId?.let { exerciseId ->
        val exercise = all.orEmpty().firstOrNull { it.id == exerciseId }
        val mediaFile = exercise?.mediaPath
        // The file goes away when it is removed from the viewer: close it then
        LaunchedEffect(mediaFile) { if (mediaFile == null) viewerExerciseId = null }
        if (exercise != null && mediaFile != null) mediaUi.MediaViewer(
            fileName = mediaFile,
            exerciseName = ExerciseTranslations.translate(exercise.nome, languageCode),
            onDismiss = { viewerExerciseId = null },
            onReplace = { pickMedia(exerciseId) },
            onRemove = { controller.remove(exerciseId) }
        )
    }

    detailExerciseId?.let { mediaUi.ExerciseDetail(exerciseId = it, onDismiss = { detailExerciseId = null }) }

    newExerciseName?.let { name ->
        ExerciseFormPage(
            title = stringResource(Res.string.new_exercise),
            eyebrow = stringResource(Res.string.exercises_title),
            categories = categories,
            initial = ExerciseForm(name = name),
            existingExercises = namesInUse,
            languageCode = languageCode,
            onConfirm = { form ->
                newExerciseName = null
                controller.createExercise(form.name, form.category, form.description, ExerciseTraits(form.muscles, form.equipment))
            },
            onDismiss = { newExerciseName = null }
        )
    }

    val dismiss = { window = null }
    when (window) {
        ExercisesWindow.Categories -> CategoriesSheet(
            categories = customCategories, onAdd = controller::addCategory, onEdit = controller::updateCategory, onDelete = controller::deleteCategory,
            onDismiss = dismiss
        )
        ExercisesWindow.ResetNames -> RedesignConfirm(
            stringResource(Res.string.reset_exercise_names_confirm), stringResource(Res.string.reset_exercise_names_message),
            stringResource(Res.string.reset), solid, dismiss, danger = true
        ) {
            dismiss()
            controller.resetPresetExerciseNames { showMessage(resetDoneText) }
        }
        ExercisesWindow.RemoveMedia -> RedesignConfirm(
            stringResource(Res.string.exercise_media_remove_all_title), stringResource(Res.string.exercise_media_remove_all_message),
            stringResource(Res.string.exercise_media_remove_all), solid, dismiss, danger = true
        ) {
            dismiss()
            controller.removeAll()
        }
        null -> Unit
    }
}

/** How many exercises have a picture, and the way to take them all off. */
@Composable
private fun MediaSummary(withMedia: Int, total: Int, modifier: Modifier, onRemoveAll: () -> Unit) {
    val colors = rememberRedesignColors()
    Row(
        modifier.fillMaxWidth().heightIn(min = 44.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            stringResource(Res.string.exercise_media_count, withMedia, total), fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold,
            color = LocalSettingsLook.current?.note ?: colors.onVariant, modifier = Modifier.weight(1f).padding(start = 4.dp)
        )
        if (withMedia > 0) PageDangerButton(stringResource(Res.string.exercise_media_remove_all), colors, onClick = onRemoveAll)
    }
}

private fun labelOf(filter: ExerciseFilter): StringResource = when (filter) {
    ExerciseFilter.ALL -> Res.string.all
    ExerciseFilter.FAVORITES -> Res.string.filter_favorites
    ExerciseFilter.CUSTOM -> Res.string.filter_custom
    ExerciseFilter.WITH_MEDIA -> Res.string.exercise_media_filter_with
    ExerciseFilter.WITHOUT_MEDIA -> Res.string.exercise_media_filter_without
    ExerciseFilter.HIDDEN -> Res.string.exercise_media_filter_hidden
}
