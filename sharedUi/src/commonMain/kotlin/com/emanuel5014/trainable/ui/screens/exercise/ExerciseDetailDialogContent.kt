package com.emanuel5014.trainable.ui.screens.exercise

import com.emanuel5014.trainable.ui.redesign.frostPage
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CallMerge
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.emanuel5014.trainable.ui.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.data.local.dao.MergePreview
import com.emanuel5014.trainable.data.local.entity.ExerciseEntity
import com.emanuel5014.trainable.domain.exercise.EquipmentFilter
import com.emanuel5014.trainable.domain.exercise.ExerciseForm
import com.emanuel5014.trainable.domain.exercise.ExerciseNames
import com.emanuel5014.trainable.domain.exercise.ExerciseTimeline
import com.emanuel5014.trainable.domain.exercise.ExerciseTraits
import com.emanuel5014.trainable.domain.exercise.TimelineFilter
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.cardio_category_locked_has_cardio
import com.emanuel5014.trainable.sharedui.resources.cardio_category_locked_has_sets
import com.emanuel5014.trainable.sharedui.resources.cardio_speed_value
import com.emanuel5014.trainable.sharedui.resources.edit_exercise_title
import com.emanuel5014.trainable.sharedui.resources.equipment_all
import com.emanuel5014.trainable.sharedui.resources.equipment_label
import com.emanuel5014.trainable.sharedui.resources.equipment_without
import com.emanuel5014.trainable.sharedui.resources.exercise_action_delete
import com.emanuel5014.trainable.sharedui.resources.exercise_action_edit
import com.emanuel5014.trainable.sharedui.resources.exercise_action_hide
import com.emanuel5014.trainable.sharedui.resources.exercise_action_merge
import com.emanuel5014.trainable.sharedui.resources.exercise_action_restore
import com.emanuel5014.trainable.sharedui.resources.exercise_deleted_badge
import com.emanuel5014.trainable.sharedui.resources.exercise_detail_history
import com.emanuel5014.trainable.sharedui.resources.exercise_detail_tab_summary
import com.emanuel5014.trainable.sharedui.resources.exercise_favorite_add
import com.emanuel5014.trainable.sharedui.resources.exercise_favorite_remove
import com.emanuel5014.trainable.sharedui.resources.exercise_media_add
import com.emanuel5014.trainable.sharedui.resources.exercise_merge_pick_hint
import com.emanuel5014.trainable.sharedui.resources.exercise_more_actions
import com.emanuel5014.trainable.sharedui.resources.exercise_msg_cannot_merge
import com.emanuel5014.trainable.sharedui.resources.exercise_msg_cannot_merge_cardio
import com.emanuel5014.trainable.sharedui.resources.exercise_msg_cannot_merge_workout
import com.emanuel5014.trainable.sharedui.resources.exercise_msg_cannot_restore_name
import com.emanuel5014.trainable.sharedui.resources.exercise_msg_deleted
import com.emanuel5014.trainable.sharedui.resources.exercise_msg_hidden
import com.emanuel5014.trainable.sharedui.resources.exercise_msg_merged
import com.emanuel5014.trainable.sharedui.resources.exercise_msg_restored
import com.emanuel5014.trainable.sharedui.resources.exercise_msg_saved
import com.emanuel5014.trainable.sharedui.resources.exercise_msg_undone
import com.emanuel5014.trainable.sharedui.resources.mph
import com.emanuel5014.trainable.ui.components.ExerciseFilterBar
import com.emanuel5014.trainable.ui.components.ExerciseFilterOption
import com.emanuel5014.trainable.ui.components.ExercisePickerBottomSheet
import com.emanuel5014.trainable.ui.components.ExerciseSetupSheet
import com.emanuel5014.trainable.ui.components.GymLoadingIndicator
import com.emanuel5014.trainable.ui.components.LocalDistanceUnit
import com.emanuel5014.trainable.ui.components.LocalExercisePlatformUi
import com.emanuel5014.trainable.ui.components.LocalShowMessage
import com.emanuel5014.trainable.ui.components.labelText
import com.emanuel5014.trainable.ui.redesign.RedesignMenu
import com.emanuel5014.trainable.ui.redesign.RedesignMenuAction
import com.emanuel5014.trainable.ui.redesign.RedesignSnackbarHost
import com.emanuel5014.trainable.ui.redesign.RedesignSwitch
import com.emanuel5014.trainable.ui.redesign.TopAction
import com.emanuel5014.trainable.ui.redesign.TopActions
import com.emanuel5014.trainable.ui.redesign.TraitPill
import com.emanuel5014.trainable.ui.redesign.redesignButton
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.screens.exercises.ExerciseFormPage
import com.emanuel5014.trainable.ui.screens.settings.SettingsLabel
import com.emanuel5014.trainable.ui.screens.settings.SettingsListPage
import com.emanuel5014.trainable.ui.screens.settings.settingsColors
import com.emanuel5014.trainable.util.DistanceUnitConverter
import com.emanuel5014.trainable.util.WeightUnitConverter
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

/** What the page asks or edits right now; at most one window is open. */
private enum class DetailWindow { Edit, Setup, PickMerge, Remove }

/**
 * Everything the app knows about one exercise: its media, records and every finished performance. A full-screen dialog
 * rather than a route, so opening it from a picker or from a workout in progress never loses what the user was doing.
 */
@Composable
fun ExerciseDetailDialogContent(
    exerciseId: Int,
    onDismiss: () -> Unit,
    controller: ExerciseDetailState
) {
    // After a merge the dialog goes on with the exercise the open one was merged into, whichever screen opened it
    var shownId by rememberSaveable(exerciseId) { mutableIntStateOf(exerciseId) }
    val state by controller.state.collectAsState()
    LaunchedEffect(shownId) { controller.load(shownId) }
    val isThisExercise = state.exerciseId == shownId
    // The exercise went away while the screen was opening: nothing to show
    LaunchedEffect(isThisExercise, state.notFound) { if (isThisExercise && state.notFound) onDismiss() }
    val exercise = state.exercise.takeIf { isThisExercise && !state.loading }
    val name = exercise?.let { ExerciseTranslations.translate(it.nome, state.languageCode) }.orEmpty()

    var mediaOpen by remember { mutableStateOf(false) }
    var window by remember { mutableStateOf<DetailWindow?>(null) }
    var mergeTarget by remember { mutableStateOf<ExerciseEntity?>(null) }
    var lastMergeTarget by remember { mutableStateOf("") }
    // Add or replace the image or GIF of the open exercise
    val mediaUi = LocalExercisePlatformUi.current
    val pickMedia = mediaUi.rememberMediaPicker { id, uri -> controller.attachMedia(id, uri) }
    mediaUi.ImportMessages(controller.mediaMessages)

    val snackbarHost = remember { SnackbarHostState() }
    val showMessage = LocalShowMessage.current
    val mergedInto by rememberUpdatedState(lastMergeTarget)
    LaunchedEffect(controller) {
        controller.messages.collect { message ->
            val text = when (message) {
                ExerciseDetailMessage.MERGED -> getString(Res.string.exercise_msg_merged, mergedInto)
                ExerciseDetailMessage.UNDONE -> getString(Res.string.exercise_msg_undone)
                ExerciseDetailMessage.HIDDEN -> getString(Res.string.exercise_msg_hidden)
                ExerciseDetailMessage.DELETED -> getString(Res.string.exercise_msg_deleted)
                ExerciseDetailMessage.RESTORED -> getString(Res.string.exercise_msg_restored)
                ExerciseDetailMessage.CANNOT_MERGE -> getString(Res.string.exercise_msg_cannot_merge)
                ExerciseDetailMessage.CANNOT_MERGE_CARDIO -> getString(Res.string.exercise_msg_cannot_merge_cardio)
                ExerciseDetailMessage.CANNOT_MERGE_WORKOUT -> getString(Res.string.exercise_msg_cannot_merge_workout)
                ExerciseDetailMessage.CANNOT_RESTORE_NAME -> getString(Res.string.exercise_msg_cannot_restore_name)
                ExerciseDetailMessage.SAVED -> getString(Res.string.exercise_msg_saved)
                ExerciseDetailMessage.CATEGORY_LOCKED_HAS_CARDIO -> getString(Res.string.cardio_category_locked_has_cardio)
                ExerciseDetailMessage.CATEGORY_LOCKED_HAS_SETS -> getString(Res.string.cardio_category_locked_has_sets)
            }
            // The screen closes with a deleted exercise, and a snackbar goes with it: a toast stays. A refused edit keeps
            // its form open over the screen, where a snackbar would be hidden: a toast too
            if (message == ExerciseDetailMessage.DELETED || message == ExerciseDetailMessage.CATEGORY_LOCKED_HAS_CARDIO ||
                message == ExerciseDetailMessage.CATEGORY_LOCKED_HAS_SETS
            ) showMessage(text)
            else snackbarHost.showSnackbar(text)
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = mediaUi.detailDialogProperties()) {
        Box(Modifier.frostPage()) { ExerciseDetailPage(
            state = state,
            exercise = exercise,
            name = name,
            snackbarHost = snackbarHost,
            onBack = onDismiss,
            onFavorite = controller::setFavorite,
            onOpenMedia = { mediaOpen = true },
            onAddMedia = { exercise?.let { pickMedia(it.id) } },
            onUndoMerge = controller::undoMerge,
            onRestore = controller::restore,
            onEquipmentFilter = controller::setEquipmentFilter,
            open = { window = it }
        ) }
    }

    if (exercise == null) return
    val mediaFile = exercise.mediaPath
    if (mediaOpen && mediaFile != null) mediaUi.MediaViewer(
        fileName = mediaFile,
        exerciseName = name,
        onDismiss = { mediaOpen = false },
        onReplace = { pickMedia(exercise.id) },
        onRemove = {
            controller.removeMedia()
            mediaOpen = false
        }
    )

    val close = { window = null }
    when (window) {
        DetailWindow.Setup -> {
            val equipment = state.filteredEquipment
            ExerciseSetupSheet(
                exerciseName = equipment?.let { "$name \u00B7 ${it.name}" } ?: name,
                initial = equipment?.setupNote?.takeIf { it.isNotBlank() } ?: exercise.setupNote,
                onSave = { text ->
                    controller.setSetupNote(text)
                    close()
                },
                onDismiss = close
            )
        }
        DetailWindow.Edit -> EditExercise(exercise, name, state.languageCode, controller, close)
        DetailWindow.PickMerge -> {
            val candidates by controller.mergeCandidates.collectAsState()
            ExercisePickerBottomSheet(
                exercises = candidates,
                categories = remember(candidates) { candidates.map { it.categoria }.distinct().sorted() },
                onExerciseSelected = { mergeTarget = it },
                onDismiss = close,
                languageCode = state.languageCode,
                pickOnly = true,
                hint = stringResource(Res.string.exercise_merge_pick_hint, name)
            )
        }
        DetailWindow.Remove -> {
            var willBeDeleted by remember { mutableStateOf<Boolean?>(null) }
            LaunchedEffect(exercise.id) { willBeDeleted = controller.willBeDeletedForGood() }
            RemoveExerciseDialog(
                name = name,
                willBeDeleted = willBeDeleted,
                onConfirm = {
                    close()
                    controller.remove()
                },
                onDismiss = close
            )
        }
        null -> Unit
    }

    mergeTarget?.let { winner ->
        var preview by remember { mutableStateOf<MergePreview?>(null) }
        LaunchedEffect(winner.id) {
            preview = null
            preview = controller.previewMerge(winner.id)
        }
        val winnerName = ExerciseTranslations.translate(winner.nome, state.languageCode)
        MergePreviewDialog(
            loserName = name,
            winnerName = winnerName,
            preview = preview,
            onConfirm = {
                lastMergeTarget = winnerName
                mergeTarget = null
                controller.merge(winner.id) { shownId = it }
            },
            onDismiss = { mergeTarget = null }
        )
    }
}

/** The form starts from what the exercise has now (a preset: its catalog values), and saves only what differs. */
@Composable
private fun EditExercise(exercise: ExerciseEntity, name: String, languageCode: String, controller: ExerciseDetailState, onDismiss: () -> Unit) {
    val categories by controller.categories.collectAsState()
    val namesInUse by controller.namesInUse.collectAsState()
    var retry by remember { mutableStateOf<ExerciseForm?>(null) }
    var round by remember { mutableIntStateOf(0) }
    val traits = ExerciseTraits.of(exercise)
    // A refused edit opens the form again with what was typed, back on the category the exercise has
    key(round) {
        ExerciseFormPage(
            title = stringResource(Res.string.edit_exercise_title),
            eyebrow = name,
            categories = categories,
            existingExercises = namesInUse,
            languageCode = languageCode,
            initial = retry ?: ExerciseForm(
                ExerciseNames.shownName(exercise, languageCode), exercise.categoria, exercise.descrizione.orEmpty(), traits.muscles, traits.equipment
            ),
            editingId = exercise.id,
            onConfirm = { form ->
                // The name in the form is the one the list shows: left alone, the stored name stays
                controller.save(form.copy(name = ExerciseNames.nameToStore(form.name, exercise, languageCode))) { block ->
                    if (block == null) onDismiss()
                    else {
                        retry = form.copy(category = exercise.categoria)
                        round++
                    }
                }
            },
            onDismiss = onDismiss
        )
    }
}

/** The two parts of the page: what the exercise is with its records, and every workout by month. */
private enum class DetailTab { Summary, History }

/**
 * The page: what the exercise is, then the Riepilogo or the Storico. An exercise never done has nothing for the Storico,
 * so it has no tabs.
 */
@Composable
private fun ExerciseDetailPage(
    state: ExerciseDetailUiState,
    exercise: ExerciseEntity?,
    name: String,
    snackbarHost: SnackbarHostState,
    onBack: () -> Unit,
    onFavorite: (Boolean) -> Unit,
    onOpenMedia: () -> Unit,
    onAddMedia: () -> Unit,
    onUndoMerge: (Int) -> Unit,
    onRestore: () -> Unit,
    onEquipmentFilter: (EquipmentFilter) -> Unit,
    open: (DetailWindow) -> Unit
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val timeZone = remember { TimeZone.currentSystemDefault() }
    val solid = rememberRedesignColors()
    var tab by rememberSaveable(state.exerciseId) { mutableStateOf(DetailTab.Summary) }
    var chosenFilter by remember(state.exerciseId) { mutableStateOf(TimelineFilter()) }
    // The workout open in the Storico, by the key of its row
    var openKey by rememberSaveable(state.exerciseId) { mutableStateOf<String?>(null) }

    val history = state.history
    val cardio = state.cardioHistory?.takeIf { it.performances.isNotEmpty() }
    val entries = remember(history, cardio) { history?.let { timelineEntries(it, cardio) }.orEmpty() }
    // A piece of equipment with no sets yet empties the history: the tabs stay, so the page does not jump
    val tabs = entries.isNotEmpty() || state.equipmentFilter != EquipmentFilter.All
    // A routine the workouts shown no longer have (the equipment changed) is no filter any more
    val filter = if (chosenFilter.routine != null && entries.none { it.routine == chosenFilter.routine }) chosenFilter.copy(routine = null) else chosenFilter
    val months = remember(entries, filter) {
        val records = entries.filter { it.records.isNotEmpty() }.map { it.sessionId }.toSet()
        ExerciseTimeline.months(ExerciseTimeline.filter(entries, filter, records), timeZone)
    }
    val showWorkout: (String) -> Unit = { key ->
        // Every filter off, so the workout is in the list whatever was chosen before
        chosenFilter = TimelineFilter()
        openKey = key
        tab = DetailTab.History
        scope.launch {
            val index = timelineIndex(ExerciseTimeline.months(entries, timeZone), key)
            if (index >= 0) listState.animateScrollToItem(LINES_BEFORE_TIMELINE + index)
        }
    }

    SettingsListPage(
        title = name,
        eyebrow = exercise?.let { ExerciseTranslations.translateCategory(it.categoria, state.languageCode) }.orEmpty(),
        subtitle = exercise?.descrizione,
        dimmed = exercise?.isDeleted == true,
        onBack = onBack,
        state = listState,
        spacing = 0.dp,
        snackbarHost = { RedesignSnackbarHost(snackbarHost, solid) },
        actions = { if (exercise != null) DetailActions(state.actions, exercise, onFavorite, onRestore, open) }
    ) {
        if (exercise == null || history == null) {
            if (!state.notFound) item(key = "loading") {
                Box(Modifier.fillMaxWidth().padding(top = 160.dp), contentAlignment = Alignment.Center) { GymLoadingIndicator() }
            }
            return@SettingsListPage
        }
        // These three are always there, empty or not: the Storico counts them to find a workout
        item(key = "traits") { ExerciseTraitsRow(exercise, onAddMedia) }
        item(key = "tabs") {
            if (tabs) RedesignSwitch(
                options = listOf(
                    DetailTab.Summary to stringResource(Res.string.exercise_detail_tab_summary),
                    DetailTab.History to stringResource(Res.string.exercise_detail_history) + " \u00B7 " + entries.size
                ),
                selected = tab, onSelect = { tab = it }, colors = solid, modifier = Modifier.padding(top = 16.dp), onPage = true
            )
        }
        if (tabs && tab == DetailTab.History) exerciseTimeline(
            entries = entries,
            months = months,
            kind = history.kind,
            weightUnit = state.weightUnit,
            languageCode = state.languageCode,
            filter = filter,
            onFilter = { chosenFilter = it },
            openKey = openKey,
            onToggle = { key -> openKey = if (openKey == key) null else key },
            colors = solid,
            equipment = { EquipmentFilterChips(state, onEquipmentFilter) }
        ) else exerciseSummary(
            state = state,
            exercise = exercise,
            entries = entries,
            onOpenMedia = onOpenMedia,
            onUndoMerge = onUndoMerge,
            onEditSetup = { open(DetailWindow.Setup) }.takeIf { state.actions.canEditSetup },
            equipment = { EquipmentFilterChips(state, onEquipmentFilter) },
            onShowWorkout = showWorkout
        )
    }
}

/** The head of the page, the traits and the tabs. */
private const val LINES_BEFORE_TIMELINE = 3

/** The star and the menu, in one capsule; nothing when the exercise offers no action. */
@Composable
private fun DetailActions(
    actions: ExerciseDetailActions,
    exercise: ExerciseEntity,
    onFavorite: (Boolean) -> Unit,
    onRestore: () -> Unit,
    open: (DetailWindow) -> Unit
) {
    if (actions == ExerciseDetailActions.NONE) return
    val colors = settingsColors()
    var menu by remember { mutableStateOf(false) }
    Box {
        TopActions(
            listOfNotNull(
                if (!actions.canFavorite) null else TopAction(
                    if (exercise.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    stringResource(if (exercise.isFavorite) Res.string.exercise_favorite_remove else Res.string.exercise_favorite_add),
                    tint = colors.accent.takeIf { exercise.isFavorite }
                ) { onFavorite(!exercise.isFavorite) },
                TopAction(Icons.Rounded.MoreVert, stringResource(Res.string.exercise_more_actions)) { menu = true }
            ),
            colors
        )
        Box(Modifier.align(Alignment.BottomEnd)) {
            val preset = exercise.id < ExerciseEntity.FIRST_CUSTOM_ID
            RedesignMenu(
                menu, onDismiss = { menu = false },
                listOfNotNull(
                    if (!actions.canEdit) null
                    else RedesignMenuAction(stringResource(Res.string.exercise_action_edit), Icons.Rounded.Edit) { open(DetailWindow.Edit) },
                    if (!actions.canMerge) null
                    else RedesignMenuAction(stringResource(Res.string.exercise_action_merge), Icons.Rounded.CallMerge) { open(DetailWindow.PickMerge) },
                    if (!actions.canRemove) null
                    else if (preset) RedesignMenuAction(stringResource(Res.string.exercise_action_hide), Icons.Rounded.VisibilityOff) { open(DetailWindow.Remove) }
                    else RedesignMenuAction(stringResource(Res.string.exercise_action_delete), Icons.Rounded.Delete, danger = true) { open(DetailWindow.Remove) },
                    if (!actions.canRestore) null
                    else RedesignMenuAction(stringResource(Res.string.exercise_action_restore), Icons.AutoMirrored.Rounded.Undo, onClick = onRestore)
                )
            )
        }
    }
}

/** What the exercise targets, read-only: its equipment first, then its muscles. Without a picture, the place to add one beside them. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExerciseTraitsRow(exercise: ExerciseEntity, onAddMedia: () -> Unit) {
    val colors = settingsColors()
    val traits = ExerciseTraits.of(exercise)
    val addMedia = exercise.mediaPath == null && !exercise.isDeleted
    if (!addMedia && traits.isEmpty && !exercise.isDeleted) return
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        if (addMedia) Box(
            Modifier.size(64.dp).redesignButton(CircleShape, colors.cardHigh, onClick = onAddMedia), contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.AddPhotoAlternate, contentDescription = stringResource(Res.string.exercise_media_add), tint = colors.on, modifier = Modifier.size(26.dp)
            )
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (exercise.isDeleted) TraitPill(stringResource(Res.string.exercise_deleted_badge), colors)
            traits.equipment?.let { TraitPill(stringResource(it.labelText()), colors, strong = true) }
            traits.muscles.forEach { TraitPill(stringResource(it.labelText()), colors, body = colors.cardMid) }
        }
    }
}

/**
 * The specific cables or machines of the exercise, as a filter both tabs carry: records, chart and history are of the sets
 * done on the one chosen. Nothing when the exercise has none.
 */
@Composable
private fun EquipmentFilterChips(state: ExerciseDetailUiState, onEquipmentFilter: (EquipmentFilter) -> Unit) {
    if (state.equipment.isEmpty()) return
    val filter = state.equipmentFilter
    Column(Modifier.padding(top = 22.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SettingsLabel(stringResource(Res.string.equipment_label))
        ExerciseFilterBar(
            options = buildList {
                add(ExerciseFilterOption(stringResource(Res.string.equipment_all), filter == EquipmentFilter.All) { onEquipmentFilter(EquipmentFilter.All) })
                state.equipment.forEach { item ->
                    add(ExerciseFilterOption(item.name, (filter as? EquipmentFilter.Item)?.id == item.id) { onEquipmentFilter(EquipmentFilter.Item(item.id)) })
                }
                if (state.hasSetsWithoutEquipment) {
                    add(ExerciseFilterOption(stringResource(Res.string.equipment_without), filter == EquipmentFilter.None) { onEquipmentFilter(EquipmentFilter.None) })
                }
            },
            onPage = true
        )
    }
}

/** Km/h with one decimal. */
internal expect fun speedText(kmh: Float): String

/** [kmh] in the user's distance unit: "12.3 km/h" or "7.6 mph". */
@Composable
internal fun cardioSpeedText(kmh: Float): String {
    val unit = LocalDistanceUnit.current
    val number = speedText(DistanceUnitConverter.toDisplay(kmh, unit))
    return if (DistanceUnitConverter.isMiles(unit)) number + " " + stringResource(Res.string.mph)
    else stringResource(Res.string.cardio_speed_value, number)
}
internal expect fun durationText(totalSeconds: Int): String

internal fun weightText(kg: Float, weightUnit: String): String =
    WeightUnitConverter.formatWithUnit(WeightUnitConverter.convertDisplay(kg, weightUnit), weightUnit)
