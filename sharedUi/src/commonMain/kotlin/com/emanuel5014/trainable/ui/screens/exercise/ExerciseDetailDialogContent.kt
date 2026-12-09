package com.emanuel5014.trainable.ui.screens.exercise

import com.emanuel5014.trainable.domain.exercise.EquipmentFilter
import com.emanuel5014.trainable.sharedui.resources.equipment_without
import com.emanuel5014.trainable.sharedui.resources.equipment_all
import com.emanuel5014.trainable.sharedui.resources.equipment_label
import com.emanuel5014.trainable.ui.components.ExerciseFilterOption
import com.emanuel5014.trainable.ui.components.ExerciseFilterBar
import androidx.compose.ui.draw.alpha
import com.emanuel5014.trainable.sharedui.resources.deload_records_note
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
import com.emanuel5014.trainable.sharedui.resources.edit_exercise_title
import com.emanuel5014.trainable.sharedui.resources.exercise_action_delete
import com.emanuel5014.trainable.sharedui.resources.exercise_action_edit
import com.emanuel5014.trainable.sharedui.resources.exercise_action_hide
import com.emanuel5014.trainable.sharedui.resources.exercise_action_merge
import com.emanuel5014.trainable.sharedui.resources.exercise_action_restore
import com.emanuel5014.trainable.sharedui.resources.exercise_detail_history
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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.rememberCoroutineScope
import com.emanuel5014.trainable.domain.exercise.ExerciseTimeline
import com.emanuel5014.trainable.domain.exercise.TimelineFilter
import com.emanuel5014.trainable.sharedui.resources.exercise_detail_tab_summary
import com.emanuel5014.trainable.ui.components.PagerSegmentedTabs
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import com.emanuel5014.trainable.ui.components.FavoriteToggle
import com.emanuel5014.trainable.ui.components.ExerciseFormDialog
import com.emanuel5014.trainable.domain.exercise.ExerciseForm
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.ui.components.LocalDistanceUnit
import com.emanuel5014.trainable.util.DistanceUnitConverter
import com.emanuel5014.trainable.sharedui.resources.mph
import com.emanuel5014.trainable.data.local.dao.MergePreview
import com.emanuel5014.trainable.data.local.entity.ExerciseEntity
import com.emanuel5014.trainable.domain.exercise.ExerciseNames
import com.emanuel5014.trainable.domain.exercise.ExerciseTraits
import com.emanuel5014.trainable.ui.components.GymCard
import com.emanuel5014.trainable.ui.components.PrescriptionPill
import com.emanuel5014.trainable.ui.components.ExercisePickerBottomSheet
import com.emanuel5014.trainable.ui.components.labelText
import com.emanuel5014.trainable.ui.theme.OnSurface
import com.emanuel5014.trainable.ui.theme.OnSurfaceVariant
import com.emanuel5014.trainable.ui.theme.Primary
import com.emanuel5014.trainable.ui.theme.Surface
import com.emanuel5014.trainable.ui.theme.SurfaceContainerHigh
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

/**
 * The body of the detail screen; the dialog around it is [ExerciseDetailDialog]. Two tabs: Riepilogo (what the exercise
 * is, its last time, records and progress) and Storico (every workout by month). An exercise never done has nothing for
 * the Storico, so it shows the Riepilogo alone.
 */
@Composable
fun ExerciseDetailContent(
    state: ExerciseDetailUiState,
    onOpenMedia: () -> Unit,
    onAddMedia: () -> Unit,
    onUndoMerge: (Int) -> Unit,
    onEditSetup: (() -> Unit)? = null,
    onEquipmentFilter: (EquipmentFilter) -> Unit = {}
) {
    val history = state.history ?: return
    val cardio = state.cardioHistory?.takeIf { it.performances.isNotEmpty() }
    val entries = remember(history, cardio) { timelineEntries(history, cardio) }
    // A piece of equipment with no sets yet empties the history: the tabs stay, so the page does not jump
    if (entries.isEmpty() && state.equipmentFilter == EquipmentFilter.All) {
        ExerciseSummaryTab(state, entries, onOpenMedia, onAddMedia, onUndoMerge, onEditSetup, onEquipmentFilter, onShowWorkout = null)
        return
    }

    val pagerState = rememberPagerState(pageCount = { 2 })
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val timeZone = remember { TimeZone.currentSystemDefault() }
    var chosenFilter by remember(state.exerciseId) { mutableStateOf(TimelineFilter()) }
    // The workout open in the Storico, by the key of its row
    var openKey by rememberSaveable(state.exerciseId) { mutableStateOf<String?>(null) }
    // A routine the workouts shown no longer have (the equipment changed) is no filter any more
    val filter = if (chosenFilter.routine != null && entries.none { it.routine == chosenFilter.routine }) chosenFilter.copy(routine = null) else chosenFilter
    val items = remember(entries, filter) {
        val records = entries.filter { it.records.isNotEmpty() }.map { it.sessionId }.toSet()
        timelineItems(ExerciseTimeline.filter(entries, filter, records), timeZone)
    }
    val hasEquipment = state.equipment.isNotEmpty()
    val showWorkout: (String) -> Unit = { key ->
        // Every filter off, so the workout is in the list whatever was chosen before
        chosenFilter = TimelineFilter()
        openKey = key
        scope.launch {
            pagerState.animateScrollToPage(STORICO_PAGE)
            val index = timelineItems(entries, timeZone).indexOfFirst { it is TimelineItem.Row && it.entry.key == key }
            if (index >= 0) listState.animateScrollToItem((if (hasEquipment) 1 else 0) + TIMELINE_LINES_BEFORE_ITEMS + index)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PagerSegmentedTabs(
            titles = listOf(
                stringResource(Res.string.exercise_detail_tab_summary),
                stringResource(Res.string.exercise_detail_history) + " · " + entries.size
            ),
            pagerState = pagerState,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 8.dp)
        )
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            beyondViewportPageCount = 1,
            verticalAlignment = Alignment.Top
        ) { page ->
            if (page == STORICO_PAGE) {
                ExerciseHistoryTab(
                    entries = entries,
                    items = items,
                    kind = history.kind,
                    weightUnit = state.weightUnit,
                    languageCode = state.languageCode,
                    filter = filter,
                    onFilter = { chosenFilter = it },
                    openKey = openKey,
                    onToggle = { key -> openKey = if (openKey == key) null else key },
                    listState = listState,
                    leading = if (hasEquipment) ({ equipmentFilterItem(state, onEquipmentFilter) }) else null
                )
            } else {
                ExerciseSummaryTab(state, entries, onOpenMedia, onAddMedia, onUndoMerge, onEditSetup, onEquipmentFilter, onShowWorkout = showWorkout)
            }
        }
    }
}

private const val STORICO_PAGE = 1

/**
 * The specific cables or machines of the exercise, as a filter both tabs carry: records, chart and history are of the sets
 * done on the one chosen. Nothing when the exercise has none.
 */
internal fun LazyListScope.equipmentFilterItem(state: ExerciseDetailUiState, onEquipmentFilter: (EquipmentFilter) -> Unit) {
    if (state.equipment.isEmpty()) return
    item(key = "equipment_filter") {
        val filter = state.equipmentFilter
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionTitle(stringResource(Res.string.equipment_label), Modifier.padding(start = 6.dp))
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

/** What the exercise targets, read-only: its equipment first, then its muscles in canonical order, wrapping onto more lines. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ExerciseTraitChips(traits: ExerciseTraits, modifier: Modifier = Modifier) {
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

/** Under the records when the exercise has a deload workout: why it is not among them. */
@Composable
internal fun DeloadRecordsNote(modifier: Modifier = Modifier.padding(top = 4.dp)) {
    Text(
        text = stringResource(Res.string.deload_records_note),
        style = MaterialTheme.typography.bodySmall,
        color = OnSurfaceVariant,
        modifier = modifier
    )
}

/** The machine setup as chips with the button that edits it; empty, a line on what it is for and an Add button. */
@Composable
internal fun SetupCard(note: String?, onEdit: (() -> Unit)?) {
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
internal fun SectionTitle(text: String, modifier: Modifier = Modifier.padding(bottom = 8.dp)) {
    Text(
        text = text.uppercaseUi(),
        style = MaterialTheme.typography.labelMedium,
        color = OnSurfaceVariant,
        fontWeight = FontWeight.ExtraBold,
        modifier = modifier
    )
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
