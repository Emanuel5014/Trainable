package com.emanuel5014.trainable.ui.screens.exercise

import com.emanuel5014.trainable.domain.exercise.EquipmentFilter
import com.emanuel5014.trainable.sharedui.resources.equipment_without
import com.emanuel5014.trainable.sharedui.resources.equipment_all
import com.emanuel5014.trainable.sharedui.resources.equipment_label
import com.emanuel5014.trainable.ui.components.ExerciseFilterOption
import com.emanuel5014.trainable.ui.components.ExerciseFilterBar
import androidx.compose.ui.draw.alpha
import com.emanuel5014.trainable.sharedui.resources.deload_records_note
import com.emanuel5014.trainable.ui.components.deload.DeloadBadge
import androidx.compose.material3.TextButton
import com.emanuel5014.trainable.ui.components.ExerciseSetupCard
import com.emanuel5014.trainable.ui.components.ExerciseSetupSheet
import com.emanuel5014.trainable.sharedui.resources.exercise_setup_title
import com.emanuel5014.trainable.sharedui.resources.exercise_setup_detail_hint
import com.emanuel5014.trainable.sharedui.resources.exercise_setup_detail_empty
import com.emanuel5014.trainable.sharedui.resources.edit
import com.emanuel5014.trainable.sharedui.resources.add
import com.emanuel5014.trainable.ui.glass.LocalPlatformGlass
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.back
import com.emanuel5014.trainable.sharedui.resources.cardio_category_locked_has_cardio
import com.emanuel5014.trainable.sharedui.resources.cardio_category_locked_has_sets
import com.emanuel5014.trainable.sharedui.resources.cardio_speed_value
import com.emanuel5014.trainable.sharedui.resources.compare_reps_value
import com.emanuel5014.trainable.sharedui.resources.compare_warmup_set
import com.emanuel5014.trainable.sharedui.resources.edit_exercise_title
import com.emanuel5014.trainable.sharedui.resources.exercise_action_delete
import com.emanuel5014.trainable.sharedui.resources.exercise_action_edit
import com.emanuel5014.trainable.sharedui.resources.exercise_action_hide
import com.emanuel5014.trainable.sharedui.resources.exercise_action_merge
import com.emanuel5014.trainable.sharedui.resources.exercise_action_restore
import com.emanuel5014.trainable.sharedui.resources.exercise_detail_cardio_total
import com.emanuel5014.trainable.sharedui.resources.exercise_detail_empty
import com.emanuel5014.trainable.sharedui.resources.exercise_detail_history
import com.emanuel5014.trainable.sharedui.resources.exercise_detail_last
import com.emanuel5014.trainable.sharedui.resources.exercise_detail_progress
import com.emanuel5014.trainable.sharedui.resources.exercise_detail_records
import com.emanuel5014.trainable.sharedui.resources.exercise_detail_sessions
import com.emanuel5014.trainable.sharedui.resources.exercise_detail_sets
import com.emanuel5014.trainable.sharedui.resources.exercise_detail_top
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
import com.emanuel5014.trainable.sharedui.resources.exercise_record_best_e1rm
import com.emanuel5014.trainable.sharedui.resources.exercise_record_best_volume
import com.emanuel5014.trainable.sharedui.resources.exercise_record_cardio_best_speed
import com.emanuel5014.trainable.sharedui.resources.exercise_record_cardio_farthest
import com.emanuel5014.trainable.sharedui.resources.exercise_record_cardio_longest
import com.emanuel5014.trainable.sharedui.resources.exercise_record_heaviest
import com.emanuel5014.trainable.sharedui.resources.exercise_record_longest_hold
import com.emanuel5014.trainable.sharedui.resources.exercise_record_most_reps_interval
import com.emanuel5014.trainable.sharedui.resources.exercise_record_most_reps_session
import com.emanuel5014.trainable.sharedui.resources.exercise_record_most_reps_set
import com.emanuel5014.trainable.sharedui.resources.set_number

import androidx.compose.foundation.layout.Arrangement
import com.emanuel5014.trainable.ui.components.FavoriteToggle
import com.emanuel5014.trainable.ui.theme.Shapes
import com.emanuel5014.trainable.ui.components.ExerciseFormDialog
import com.emanuel5014.trainable.domain.exercise.ExerciseForm
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.data.local.entity.CardioLogEntity
import com.emanuel5014.trainable.data.local.entity.SetLogEntity
import com.emanuel5014.trainable.domain.exercise.CardioPerformance
import com.emanuel5014.trainable.domain.exercise.CardioRecords
import com.emanuel5014.trainable.ui.components.LocalRpeSettings
import com.emanuel5014.trainable.ui.components.LocalDistanceUnit
import com.emanuel5014.trainable.ui.components.distanceValueText
import com.emanuel5014.trainable.util.DistanceUnitConverter
import com.emanuel5014.trainable.sharedui.resources.mph
import com.emanuel5014.trainable.ui.components.cardioSetValueText
import com.emanuel5014.trainable.ui.components.LocalPrescriptionText
import kotlin.math.roundToInt
import com.emanuel5014.trainable.data.local.dao.MergePreview
import com.emanuel5014.trainable.data.local.entity.ExerciseEntity
import com.emanuel5014.trainable.domain.exercise.ExerciseHistory
import com.emanuel5014.trainable.domain.exercise.ExerciseKind
import com.emanuel5014.trainable.domain.exercise.ExerciseNames
import com.emanuel5014.trainable.domain.exercise.ExercisePerformance
import com.emanuel5014.trainable.domain.exercise.ExerciseTraits
import com.emanuel5014.trainable.ui.components.DeletedExercisePill
import com.emanuel5014.trainable.ui.components.GymCard
import com.emanuel5014.trainable.ui.components.PrescriptionPill
import com.emanuel5014.trainable.ui.components.SetLogBadges
import com.emanuel5014.trainable.ui.components.ExercisePickerBottomSheet
import com.emanuel5014.trainable.ui.components.labelText
import com.emanuel5014.trainable.ui.components.setValueText
import com.emanuel5014.trainable.ui.components.analytics.AnalyticsLineChart
import com.emanuel5014.trainable.ui.screens.analytics.AnalyticsChartPoint
import com.emanuel5014.trainable.ui.screens.history.displayText
import com.emanuel5014.trainable.ui.theme.OnSurface
import com.emanuel5014.trainable.ui.theme.OnSurfaceVariant
import com.emanuel5014.trainable.ui.theme.Primary
import com.emanuel5014.trainable.ui.theme.Surface
import com.emanuel5014.trainable.ui.theme.SurfaceContainerHigh
import com.emanuel5014.trainable.ui.util.DateFormatter
import com.emanuel5014.trainable.util.WeightUnitConverter
import com.emanuel5014.trainable.ui.util.uppercaseUi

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
    val candidates by controller.mergeCandidates.collectAsState()
    LaunchedEffect(shownId) { controller.load(shownId) }
    val isThisExercise = state.exerciseId == shownId
    // The exercise went away while the screen was opening: nothing to show
    LaunchedEffect(isThisExercise, state.notFound) { if (isThisExercise && state.notFound) onDismiss() }
    var mediaOpen by remember { mutableStateOf(false) }
    val exercise = state.exercise.takeIf { isThisExercise && !state.loading }
    val languageCode = state.languageCode
    val name = exercise?.let { ExerciseTranslations.translate(it.nome, languageCode) }.orEmpty()

    var pickerOpen by remember { mutableStateOf(false) }
    var mergeTarget by remember { mutableStateOf<ExerciseEntity?>(null) }
    var preview by remember { mutableStateOf<MergePreview?>(null) }
    var removeOpen by remember { mutableStateOf(false) }
    var willBeDeleted by remember { mutableStateOf<Boolean?>(null) }
    var lastMergeTarget by remember { mutableStateOf("") }
    var editOpen by remember { mutableStateOf(false) }
    var setupOpen by remember { mutableStateOf(false) }
    var editRetry by remember { mutableStateOf<ExerciseForm?>(null) }
    var editRound by remember { mutableIntStateOf(0) }
    val categories by controller.categories.collectAsState()
    val namesInUse by controller.namesInUse.collectAsState()
    // Add or replace the image or GIF of the open exercise
    val mediaUi = com.emanuel5014.trainable.ui.components.LocalExercisePlatformUi.current
    val pickMedia = mediaUi.rememberMediaPicker { exerciseId, uri -> controller.attachMedia(exerciseId, uri) }
    mediaUi.ImportMessages(controller.mediaMessages)

    val snackbarHost = remember { SnackbarHostState() }
    val showMessage = com.emanuel5014.trainable.ui.components.LocalShowMessage.current
    val mergedInto by rememberUpdatedState(lastMergeTarget)
    LaunchedEffect(controller) {
        controller.messages.collect { message ->
            val text = when (message) {
                ExerciseDetailMessage.MERGED -> org.jetbrains.compose.resources.getString(Res.string.exercise_msg_merged, mergedInto)
                ExerciseDetailMessage.UNDONE -> org.jetbrains.compose.resources.getString(Res.string.exercise_msg_undone)
                ExerciseDetailMessage.HIDDEN -> org.jetbrains.compose.resources.getString(Res.string.exercise_msg_hidden)
                ExerciseDetailMessage.DELETED -> org.jetbrains.compose.resources.getString(Res.string.exercise_msg_deleted)
                ExerciseDetailMessage.RESTORED -> org.jetbrains.compose.resources.getString(Res.string.exercise_msg_restored)
                ExerciseDetailMessage.CANNOT_MERGE -> org.jetbrains.compose.resources.getString(Res.string.exercise_msg_cannot_merge)
                ExerciseDetailMessage.CANNOT_MERGE_CARDIO -> org.jetbrains.compose.resources.getString(Res.string.exercise_msg_cannot_merge_cardio)
                ExerciseDetailMessage.CANNOT_MERGE_WORKOUT -> org.jetbrains.compose.resources.getString(Res.string.exercise_msg_cannot_merge_workout)
                ExerciseDetailMessage.CANNOT_RESTORE_NAME -> org.jetbrains.compose.resources.getString(Res.string.exercise_msg_cannot_restore_name)
                ExerciseDetailMessage.SAVED -> org.jetbrains.compose.resources.getString(Res.string.exercise_msg_saved)
                ExerciseDetailMessage.CATEGORY_LOCKED_HAS_CARDIO -> org.jetbrains.compose.resources.getString(Res.string.cardio_category_locked_has_cardio)
                ExerciseDetailMessage.CATEGORY_LOCKED_HAS_SETS -> org.jetbrains.compose.resources.getString(Res.string.cardio_category_locked_has_sets)
            }
            // The screen closes with a deleted exercise, and a snackbar goes with it: a toast stays. A refused edit keeps
            // its form open over the screen, where a snackbar would be hidden: a toast too
            if (message == ExerciseDetailMessage.DELETED || message == ExerciseDetailMessage.CATEGORY_LOCKED_HAS_CARDIO ||
                message == ExerciseDetailMessage.CATEGORY_LOCKED_HAS_SETS
            ) showMessage(text)
            else snackbarHost.showSnackbar(text)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = mediaUi.detailDialogProperties()
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = Surface) {
            ExerciseDetailScaffold(
                title = name,
                dimmed = exercise?.isDeleted == true,
                onBack = onDismiss,
                snackbarHost = snackbarHost,
                actions = {
                    if (exercise != null) {
                        if (state.actions.canFavorite) FavoriteToggle(exercise.isFavorite, controller::setFavorite)
                        ExerciseActionsMenu(
                            actions = state.actions,
                            isPreset = exercise.id < ExerciseEntity.FIRST_CUSTOM_ID,
                            onEdit = { editOpen = true },
                            onMerge = { pickerOpen = true },
                            onRemove = { removeOpen = true },
                            onRestore = controller::restore
                        )
                    }
                }
            ) {
                if (exercise != null) {
                    ExerciseDetailContent(
                        state = state,
                        onOpenMedia = { mediaOpen = true },
                        onAddMedia = { pickMedia(exercise.id) },
                        onUndoMerge = controller::undoMerge,
                        onEditSetup = { setupOpen = true }.takeIf { state.actions.canEditSetup },
                        onEquipmentFilter = controller::setEquipmentFilter
                    )
                } else if (!state.notFound) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                }
            }
        }
    }

    if (setupOpen && exercise != null) {
        val equipment = state.filteredEquipment
        ExerciseSetupSheet(
            exerciseName = equipment?.let { "$name · ${it.name}" } ?: name,
            initial = equipment?.setupNote?.takeIf { it.isNotBlank() } ?: exercise.setupNote,
            onSave = { text ->
                controller.setSetupNote(text)
                setupOpen = false
            },
            onDismiss = { setupOpen = false }
        )
    }

    val mediaFile = exercise?.mediaPath
    if (mediaOpen && exercise != null && mediaFile != null) {
        mediaUi.MediaViewer(
            fileName = mediaFile,
            exerciseName = name,
            onDismiss = { mediaOpen = false },
            onReplace = { pickMedia(exercise.id) },
            onRemove = {
                controller.removeMedia()
                mediaOpen = false
            }
        )
    }

    if (editOpen && exercise != null) {
        // The form starts from what the exercise has now (a preset: its catalog values), and saves only what differs
        val traits = ExerciseTraits.of(exercise)
        // A refused edit opens the form again with what was typed, back on the category the exercise has
        key(editRound) {
            ExerciseFormDialog(
                title = stringResource(Res.string.edit_exercise_title),
                categories = categories,
                existingExercises = namesInUse,
                languageCode = languageCode,
                initial = editRetry ?: ExerciseForm(
                    ExerciseNames.shownName(exercise, languageCode), exercise.categoria, exercise.descrizione.orEmpty(),
                    traits.muscles, traits.equipment
                ),
                editingId = exercise.id,
                showTraits = true,
                onConfirm = { form ->
                    // The name in the form is the one the list shows: left alone, the stored name stays
                    controller.save(form.copy(name = ExerciseNames.nameToStore(form.name, exercise, languageCode))) { block ->
                        if (block == null) {
                            editOpen = false
                            editRetry = null
                        } else {
                            editRetry = form.copy(category = exercise.categoria)
                            editRound++
                        }
                    }
                },
                onDismiss = {
                    editOpen = false
                    editRetry = null
                }
            )
        }
    }

    if (pickerOpen && exercise != null) {
        ExercisePickerBottomSheet(
            exercises = candidates,
            categories = remember(candidates) { candidates.map { it.categoria }.distinct().sorted() },
            onExerciseSelected = { mergeTarget = it },
            onDismiss = { pickerOpen = false },
            languageCode = languageCode,
            pickOnly = true,
            hint = stringResource(Res.string.exercise_merge_pick_hint, name)
        )
    }

    mergeTarget?.let { winner ->
        LaunchedEffect(winner.id) {
            preview = null
            preview = controller.previewMerge(winner.id)
        }
        MergePreviewDialog(
            loserName = name,
            winnerName = ExerciseTranslations.translate(winner.nome, languageCode),
            preview = preview,
            onConfirm = {
                lastMergeTarget = ExerciseTranslations.translate(winner.nome, languageCode)
                mergeTarget = null
                controller.merge(winner.id) { shownId = it }
            },
            onDismiss = { mergeTarget = null }
        )
    }

    if (removeOpen && exercise != null) {
        LaunchedEffect(exercise.id) { willBeDeleted = controller.willBeDeletedForGood() }
        RemoveExerciseDialog(
            name = name,
            willBeDeleted = willBeDeleted,
            onConfirm = {
                removeOpen = false
                willBeDeleted = null
                controller.remove()
            },
            onDismiss = {
                removeOpen = false
                willBeDeleted = null
            }
        )
    }
}

/** The ⋮ menu of the detail screen; nothing is drawn when the exercise offers no action. */
@Composable
private fun ExerciseActionsMenu(
    actions: ExerciseDetailActions,
    isPreset: Boolean,
    onEdit: () -> Unit,
    onMerge: () -> Unit,
    onRemove: () -> Unit,
    onRestore: () -> Unit
) {
    if (actions == ExerciseDetailActions.NONE) return
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = stringResource(Res.string.exercise_more_actions),
                tint = OnSurface
            )
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            LocalPlatformGlass.current.NotAnOverlay()
            if (actions.canEdit) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.exercise_action_edit)) },
                    onClick = {
                        open = false
                        onEdit()
                    }
                )
            }
            if (actions.canMerge) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.exercise_action_merge)) },
                    onClick = {
                        open = false
                        onMerge()
                    }
                )
            }
            if (actions.canRemove) {
                DropdownMenuItem(
                    text = { Text(stringResource(if (isPreset) Res.string.exercise_action_hide else Res.string.exercise_action_delete)) },
                    onClick = {
                        open = false
                        onRemove()
                    }
                )
            }
            if (actions.canRestore) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.exercise_action_restore)) },
                    onClick = {
                        open = false
                        onRestore()
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExerciseDetailScaffold(
    title: String,
    dimmed: Boolean,
    onBack: () -> Unit,
    snackbarHost: SnackbarHostState,
    actions: @Composable RowScope.() -> Unit,
    content: @Composable () -> Unit
) {
    Scaffold(
        containerColor = Surface,
        snackbarHost = { SnackbarHost(snackbarHost) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = title,
                        fontWeight = FontWeight.Black,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(Res.string.back),
                            tint = OnSurface
                        )
                    }
                },
                actions = actions,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Surface,
                    titleContentColor = if (dimmed) OnSurfaceVariant.copy(alpha = 0.7f) else OnSurface,
                    navigationIconContentColor = OnSurface,
                    actionIconContentColor = OnSurface
                )
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) { content() }
    }
}

/** The body of the detail screen; the dialog around it is [ExerciseDetailDialog]. */
@Composable
fun ExerciseDetailContent(
    state: ExerciseDetailUiState,
    onOpenMedia: () -> Unit,
    onAddMedia: () -> Unit,
    onUndoMerge: (Int) -> Unit,
    onEditSetup: (() -> Unit)? = null,
    onEquipmentFilter: (EquipmentFilter) -> Unit = {}
) {
    val mediaUi = com.emanuel5014.trainable.ui.components.LocalExercisePlatformUi.current
    val exercise = state.exercise ?: return
    val history = state.history ?: return
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "media") {
            val mediaFile = exercise.mediaPath
            if (mediaFile != null) {
                mediaUi.MediaCard(
                    fileName = mediaFile,
                    onOpen = onOpenMedia,
                    modifier = Modifier.fillMaxWidth().height(240.dp)
                )
            } else {
                AddMediaCard(onClick = onAddMedia, modifier = Modifier.fillMaxWidth())
            }
        }
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = ExerciseTranslations.translateCategory(exercise.categoria, state.languageCode).uppercaseUi(),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (exercise.isDeleted) OnSurfaceVariant.copy(alpha = 0.7f) else Primary,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (exercise.isDeleted) DeletedExercisePill()
                }
                exercise.descrizione?.takeIf { it.isNotBlank() }?.let {
                    Text(text = it, style = MaterialTheme.typography.bodyMedium, color = OnSurfaceVariant)
                }
                ExerciseTraits.of(exercise).takeUnless { it.isEmpty }?.let { ExerciseTraitChips(it) }
            }
        }
        if (state.merges.asWinner.isNotEmpty() || state.merges.asLoser != null) {
            item(key = "merges") { MergeRows(state = state.merges, languageCode = state.languageCode, onUndo = onUndoMerge) }
        }
        // The specific cables or machines: records, chart and history of the sets done on one of them
        if (state.equipment.isNotEmpty()) {
            item(key = "equipment_filter") {
                val filter = state.equipmentFilter
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionTitle(stringResource(Res.string.equipment_label))
                    ExerciseFilterBar(
                        options = buildList {
                            add(ExerciseFilterOption(stringResource(Res.string.equipment_all), filter == EquipmentFilter.All) { onEquipmentFilter(EquipmentFilter.All) })
                            state.equipment.forEach { item ->
                                add(ExerciseFilterOption(item.name, (filter as? EquipmentFilter.Item)?.id == item.id) { onEquipmentFilter(EquipmentFilter.Item(item.id)) })
                            }
                            if (state.hasSetsWithoutEquipment) {
                                add(ExerciseFilterOption(stringResource(Res.string.equipment_without), filter == EquipmentFilter.None) { onEquipmentFilter(EquipmentFilter.None) })
                            }
                        }
                    )
                }
            }
        }
        // The machine setup (issue #67): shown when there is one, offered when it can be written; with one piece of
        // equipment shown, that one's (the exercise's until it has its own)
        val setupNote = (state.filteredEquipment?.setupNote ?: exercise.setupNote)?.takeIf { it.isNotBlank() }
        if (setupNote != null || onEditSetup != null) {
            item(key = "setup") { SetupCard(note = setupNote, onEdit = onEditSetup) }
        }
        // Cardio keeps its workouts apart from the sets: shown for any exercise that has cardio logs linked to it
        val cardio = state.cardioHistory?.takeIf { it.performances.isNotEmpty() }
        if (cardio == null && history.performances.isEmpty()) {
            item(key = "empty") {
                Text(
                    text = stringResource(Res.string.exercise_detail_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = OnSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            }
        }
        if (cardio != null) {
            item(key = "cardio_records") { CardioRecordsCard(records = cardio.records, hasDeload = cardio.performances.any { it.isDeload }) }
            item(key = "cardio_history_title") { SectionTitle(stringResource(Res.string.exercise_detail_history)) }
            items(cardio.performances, key = { "cardio_${it.sessionId}" }) { performance ->
                CardioPerformanceCard(performance = performance)
            }
        }
        if (history.performances.isNotEmpty()) {
            item(key = "records") { RecordsCard(history = history, weightUnit = state.weightUnit) }
            if (history.kind == ExerciseKind.STRENGTH && history.chartPoints.size >= 2) {
                item(key = "progress") { ProgressCard(points = history.chartPoints, weightUnit = state.weightUnit) }
            }
            item(key = "history_title") { SectionTitle(stringResource(Res.string.exercise_detail_history)) }
            items(history.performances, key = { it.sessionId }) { performance ->
                PerformanceCard(performance = performance, kind = history.kind, weightUnit = state.weightUnit)
            }
        }
    }
}

/** What the exercise targets, read-only: its equipment first, then its muscles in canonical order, wrapping onto more lines. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExerciseTraitChips(traits: ExerciseTraits, modifier: Modifier = Modifier) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        traits.equipment?.let {
            PrescriptionPill(text = stringResource(it.labelText()), containerColor = Primary.copy(alpha = 0.16f), contentColor = Primary)
        }
        traits.muscles.forEach { PrescriptionPill(text = stringResource(it.labelText())) }
    }
}

/** Stands where the media goes while the exercise has none: one tap to pick an image or a GIF. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AddMediaCard(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val cookie = MaterialShapes.Cookie9Sided.toShape()
    val label = stringResource(Res.string.exercise_media_add)
    Column(
        modifier = modifier
            .clip(Shapes.large)
            .background(SurfaceContainerHigh)
            .clickable(onClickLabel = label, onClick = onClick)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(cookie)
                .background(Primary.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.AddPhotoAlternate,
                contentDescription = null,
                tint = Primary,
                modifier = Modifier.size(28.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = OnSurface
        )
    }
}

@Composable
private fun ProgressCard(points: List<AnalyticsChartPoint>, weightUnit: String) {
    // The points carry kilograms: the chart and its figure are drawn in the unit the user chose
    val shown = remember(points, weightUnit) { points.map { it.copy(value = WeightUnitConverter.convertDisplay(it.value, weightUnit)) } }
    GymCard(containerColor = SurfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        SectionTitle(stringResource(Res.string.exercise_detail_progress))
        Text(
            text = WeightUnitConverter.formatWithUnit(shown.last().value, weightUnit),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = OnSurface
        )
        AnalyticsLineChart(
            points = shown,
            modifier = Modifier.padding(top = 8.dp),
            showValueLabels = shown.size <= MAX_LABELLED_POINTS
        )
    }
}

/** One workout of the exercise: when and under what name, its best figure, and every set as the history writes it. */
@Composable
private fun PerformanceCard(performance: ExercisePerformance, kind: ExerciseKind, weightUnit: String) {
    val summary = when (kind) {
        ExerciseKind.STRENGTH -> performance.topWeightKg.takeIf { it > 0f }
            ?.let { stringResource(Res.string.exercise_detail_top, weightText(it, weightUnit)) }
        ExerciseKind.BODYWEIGHT, ExerciseKind.TIME_AND_REPS -> performance.totalReps.takeIf { it > 0 }
            ?.let { stringResource(Res.string.compare_reps_value, it) }
        ExerciseKind.TIMED -> performance.longestHoldSeconds.takeIf { it > 0 }?.let { "${it}s" }
    }
    // A deload workout is listed, stepped back: its sets are not records
    GymCard(containerColor = SurfaceContainerHigh, modifier = Modifier.fillMaxWidth().alpha(if (performance.isDeload) 0.7f else 1f)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = DateFormatter.format(performance.timestamp),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = OnSurface
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = performance.title.displayText(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Primary,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (performance.isDeload) DeloadBadge()
                }
            }
            summary?.let { PrescriptionPill(text = it, containerColor = Primary.copy(alpha = 0.12f), contentColor = Primary, emphasized = true) }
        }
        Column(modifier = Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            // An exercise done twice in the workout (warm-ups first, heavy sets last) lists each run on its own
            performance.groups.forEachIndexed { index, run ->
                if (index > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = Surface.copy(alpha = 0.5f))
                run.forEach { set -> PerformanceSetRow(set = set, weightUnit = weightUnit) }
            }
        }
    }
}

@Composable
private fun PerformanceSetRow(set: SetLogEntity, weightUnit: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(Res.string.set_number, set.numeroSerie),
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnSurfaceVariant
                )
                if (set.isWarmup) PrescriptionPill(text = stringResource(Res.string.compare_warmup_set))
            }
            Text(
                text = setValueText(set, weightUnit),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = OnSurface
            )
        }
        SetLogBadges(set = set, modifier = Modifier.padding(top = 2.dp))
        if (!set.note.isNullOrBlank()) {
            Row(modifier = Modifier.padding(top = 2.dp, start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Notes,
                    contentDescription = null,
                    tint = OnSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = set.note.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = OnSurfaceVariant,
                    fontStyle = FontStyle.Italic,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
        }
    }
}

/** One workout of a cardio exercise: when and under what name, its average speed, and every set as the history writes it. */
@Composable
private fun CardioPerformanceCard(performance: CardioPerformance) {
    val summary = performance.averageSpeedKmh?.let { cardioSpeedText(it) }
    GymCard(containerColor = SurfaceContainerHigh, modifier = Modifier.fillMaxWidth().alpha(if (performance.isDeload) 0.7f else 1f)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = DateFormatter.format(performance.timestamp),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = OnSurface
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = performance.title.displayText(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Primary,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (performance.isDeload) DeloadBadge()
                }
            }
            summary?.let { PrescriptionPill(text = it, containerColor = Primary.copy(alpha = 0.12f), contentColor = Primary, emphasized = true) }
        }
        Column(modifier = Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            // The same activity twice in the workout (a warm-up and a cool-down) lists each run on its own
            performance.runs.forEachIndexed { index, run ->
                if (index > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = Surface.copy(alpha = 0.5f))
                run.forEach { set -> CardioSetRow(set = set) }
            }
        }
    }
}

@Composable
private fun CardioSetRow(set: CardioLogEntity) {
    val rpeScale = LocalRpeSettings.current.scale
    val rpeText = LocalPrescriptionText.current
    val rpe = set.rpe?.let { " · " + rpeText.rpeBadge(it, rpeScale) }.orEmpty()
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(Res.string.set_number, set.numeroSerie),
                style = MaterialTheme.typography.bodyMedium,
                color = OnSurfaceVariant
            )
            Text(
                text = cardioSetValueText(set) + rpe,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = OnSurface
            )
        }
        if (!set.note.isNullOrBlank()) {
            Row(modifier = Modifier.padding(top = 2.dp, start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Notes,
                    contentDescription = null,
                    tint = OnSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = set.note.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = OnSurfaceVariant,
                    fontStyle = FontStyle.Italic,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun CardioRecordsCard(records: CardioRecords, hasDeload: Boolean = false) {
    GymCard(containerColor = SurfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        SectionTitle(stringResource(Res.string.exercise_detail_records))
        records.longestSession?.let {
            RecordRow(stringResource(Res.string.exercise_record_cardio_longest), durationText(it.value.roundToInt()), it.timestamp)
        }
        records.farthestSession?.let {
            RecordRow(stringResource(Res.string.exercise_record_cardio_farthest), distanceValueText(it.value), it.timestamp)
        }
        records.bestSpeed?.let {
            RecordRow(stringResource(Res.string.exercise_record_cardio_best_speed), cardioSpeedText(it.value), it.timestamp)
        }
        val sessions = pluralStringResource(Res.plurals.exercise_detail_sessions, records.sessionCount, records.sessionCount)
        val sets = pluralStringResource(Res.plurals.exercise_detail_sets, records.setCount, records.setCount)
        val last = records.lastTimestamp?.let { stringResource(Res.string.exercise_detail_last, DateFormatter.format(it)) }
        Text(
            text = listOfNotNull("$sessions · $sets", last).joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = OnSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp)
        )
        val total = durationText(records.totalSeconds.toInt()) +
            if (records.totalKm > 0f) " · " + distanceValueText(records.totalKm) else ""
        Text(
            text = stringResource(Res.string.exercise_detail_cardio_total, total),
            style = MaterialTheme.typography.bodySmall,
            color = OnSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )
        if (hasDeload) DeloadRecordsNote()
    }
}

/** Under the records when the exercise has a deload workout: why it is not among them. */
@Composable
private fun DeloadRecordsNote() {
    Text(
        text = stringResource(Res.string.deload_records_note),
        style = MaterialTheme.typography.bodySmall,
        color = OnSurfaceVariant,
        modifier = Modifier.padding(top = 4.dp)
    )
}

@Composable
private fun RecordsCard(history: ExerciseHistory, weightUnit: String) {
    val records = history.records
    GymCard(containerColor = SurfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        SectionTitle(stringResource(Res.string.exercise_detail_records))
        when (history.kind) {
            ExerciseKind.STRENGTH -> {
                records.heaviest?.let { RecordRow(stringResource(Res.string.exercise_record_heaviest), setValueText(it.set, weightUnit), it.timestamp) }
                records.bestE1rm?.let { RecordRow(stringResource(Res.string.exercise_record_best_e1rm), weightText(it.value, weightUnit), it.timestamp) }
                records.bestVolume?.let { RecordRow(stringResource(Res.string.exercise_record_best_volume), weightText(it.value, weightUnit), it.timestamp) }
            }
            ExerciseKind.BODYWEIGHT -> {
                records.mostRepsInSet?.let {
                    RecordRow(stringResource(Res.string.exercise_record_most_reps_set), stringResource(Res.string.compare_reps_value, it.set.repsEffettive), it.timestamp)
                }
                records.mostRepsInSession?.let {
                    RecordRow(stringResource(Res.string.exercise_record_most_reps_session), stringResource(Res.string.compare_reps_value, it.value.toInt()), it.timestamp)
                }
            }
            ExerciseKind.TIMED -> records.longestHold?.let {
                RecordRow(stringResource(Res.string.exercise_record_longest_hold), setValueText(it.set, weightUnit), it.timestamp)
            }
            ExerciseKind.TIME_AND_REPS -> records.mostRepsInSet?.let {
                RecordRow(stringResource(Res.string.exercise_record_most_reps_interval), setValueText(it.set, weightUnit), it.timestamp)
            }
        }
        val sessions = pluralStringResource(Res.plurals.exercise_detail_sessions, records.sessionCount, records.sessionCount)
        val sets = pluralStringResource(Res.plurals.exercise_detail_sets, records.workingSetCount, records.workingSetCount)
        val last = records.lastTimestamp?.let { stringResource(Res.string.exercise_detail_last, DateFormatter.format(it)) }
        Text(
            text = listOfNotNull("$sessions · $sets", last).joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = OnSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp)
        )
        if (history.performances.any { it.isDeload }) DeloadRecordsNote()
    }
}

/** The machine setup as chips with the button that edits it; empty, a line on what it is for and an Add button. */
@Composable
private fun SetupCard(note: String?, onEdit: (() -> Unit)?) {
    GymCard(containerColor = SurfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionTitle(stringResource(Res.string.exercise_setup_title), Modifier.weight(1f).padding(bottom = 0.dp))
            if (onEdit != null) {
                TextButton(onClick = onEdit) {
                    Text(
                        stringResource(if (note != null) Res.string.edit else Res.string.add).uppercaseUi(),
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
        if (note != null) {
            ExerciseSetupCard(note = note, onClick = onEdit, modifier = Modifier.padding(top = 4.dp))
        }
        Text(
            text = stringResource(if (note != null) Res.string.exercise_setup_detail_hint else Res.string.exercise_setup_detail_empty),
            style = MaterialTheme.typography.bodySmall,
            color = OnSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier.padding(bottom = 8.dp)) {
    Text(
        text = text.uppercaseUi(),
        style = MaterialTheme.typography.labelMedium,
        color = OnSurfaceVariant,
        fontWeight = FontWeight.ExtraBold,
        modifier = modifier
    )
}

@Composable
private fun RecordRow(label: String, value: String, timestamp: Long) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = OnSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Column(horizontalAlignment = Alignment.End) {
            Text(text = value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = OnSurface)
            Text(text = DateFormatter.format(timestamp), style = MaterialTheme.typography.labelSmall, color = OnSurfaceVariant)
        }
    }
}

/** Past this many sessions the value badges of the chart overlap, so it is drawn without them. */
private const val MAX_LABELLED_POINTS = 8

/** Km/h with one decimal. */
internal expect fun speedText(kmh: Float): String

/** [kmh] in the user's distance unit: "12.3 km/h" or "7.6 mph". */
@Composable
private fun cardioSpeedText(kmh: Float): String {
    val unit = LocalDistanceUnit.current
    val number = speedText(DistanceUnitConverter.toDisplay(kmh, unit))
    return if (DistanceUnitConverter.isMiles(unit)) number + " " + stringResource(Res.string.mph)
    else stringResource(Res.string.cardio_speed_value, number)
}
internal expect fun durationText(totalSeconds: Int): String

private fun weightText(kg: Float, weightUnit: String): String =
    WeightUnitConverter.formatWithUnit(WeightUnitConverter.convertDisplay(kg, weightUnit), weightUnit)
