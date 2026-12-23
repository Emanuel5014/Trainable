package com.emanuel5014.trainable.ui.screens.history

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.emanuel5014.trainable.ui.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.data.local.entity.CardioExerciseLogs
import com.emanuel5014.trainable.data.local.entity.CardioLogEntity
import com.emanuel5014.trainable.data.local.entity.ExerciseEntity
import com.emanuel5014.trainable.data.local.entity.SetLogEntity
import com.emanuel5014.trainable.data.local.entity.SetLogKind
import com.emanuel5014.trainable.data.local.entity.groupedByExercise
import com.emanuel5014.trainable.data.local.entity.kind
import com.emanuel5014.trainable.data.local.entity.repsRange
import com.emanuel5014.trainable.data.local.entity.setsOf
import com.emanuel5014.trainable.data.local.entity.toPrescriptionBlocks
import com.emanuel5014.trainable.domain.exercise.CardioNames
import com.emanuel5014.trainable.domain.prescription.PrescriptionBlock
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.delete
import com.emanuel5014.trainable.sharedui.resources.delete_session
import com.emanuel5014.trainable.sharedui.resources.delete_session_message
import com.emanuel5014.trainable.sharedui.resources.edit_session_title
import com.emanuel5014.trainable.sharedui.resources.exercise_add
import com.emanuel5014.trainable.sharedui.resources.no_exercises_in_session
import com.emanuel5014.trainable.sharedui.resources.prescription_remove_sets_message
import com.emanuel5014.trainable.sharedui.resources.prescription_remove_sets_title
import com.emanuel5014.trainable.sharedui.resources.save
import com.emanuel5014.trainable.sharedui.resources.share_exercises
import com.emanuel5014.trainable.sharedui.resources.tap_plus_to_add
import com.emanuel5014.trainable.sharedui.resources.workout_exercise_delete_message
import com.emanuel5014.trainable.sharedui.resources.workout_exercise_delete_title
import com.emanuel5014.trainable.ui.components.CardioAddFlow
import com.emanuel5014.trainable.ui.components.CardioEntry
import com.emanuel5014.trainable.ui.components.CardioEntryMode
import com.emanuel5014.trainable.ui.components.CardioEntrySheet
import com.emanuel5014.trainable.ui.components.ExercisePrescriptionSheet
import com.emanuel5014.trainable.ui.components.GymLoadingIndicator
import com.emanuel5014.trainable.ui.components.LocalDistanceUnit
import com.emanuel5014.trainable.ui.components.LocalHapticsSetting
import com.emanuel5014.trainable.ui.components.SwapExerciseBottomSheet
import com.emanuel5014.trainable.ui.components.editableRpeScale
import com.emanuel5014.trainable.ui.components.journal.JournalRow
import com.emanuel5014.trainable.ui.components.journal.JournalSheet
import com.emanuel5014.trainable.ui.components.rememberLazyListReorderState
import com.emanuel5014.trainable.ui.components.reorderGestures
import com.emanuel5014.trainable.ui.components.reorderableItem
import com.emanuel5014.trainable.ui.redesign.PageEmpty
import com.emanuel5014.trainable.ui.redesign.RedesignConfirm
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetLabel
import com.emanuel5014.trainable.ui.redesign.TopCircleButton
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.screens.settings.SettingsListPage
import com.emanuel5014.trainable.ui.screens.settings.settingsColors
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import org.jetbrains.compose.resources.stringResource

/**
 * Stable lazy-list key of a row in the edit screen: exercises and cardio logs share one list. An exercise done twice in
 * the workout is two rows, so the second one carries its [EditExerciseState.instance]; the key does not use the order,
 * which changes whenever the user drags a row.
 */
fun getWorkoutItemKey(item: Any): String = when (item) {
    is EditExerciseState -> if (item.instance == 0) "exercise_${item.exercise.id}" else "exercise_${item.exercise.id}_${item.instance}"
    is CardioExerciseLogs -> "cardio_${item.first.id}"
    else -> item.toString()
}

@Composable
fun EditWorkoutContent(
    onNavigateBack: () -> Unit,
    model: EditWorkoutModel
) {
    val viewModel = model
    val state by viewModel.state.collectAsState()
    val languageCode by viewModel.languageCode.collectAsState(initial = "en")
    val setPerformanceEnabled by viewModel.setPerformanceEnabled.collectAsState()
    val hapticEnabled by LocalHapticsSetting.current.collectAsState(initial = true)

    val listState = rememberLazyListState()
    val mergedItems = remember(state.exercises, state.cardioLogs) {
        val items = mutableListOf<Pair<Int, Any>>()
        state.exercises.forEach { ex ->
            items.add(Pair(ex.sets.firstOrNull()?.ordineEsercizio ?: 0, ex as Any))
        }
        // The sets of a cardio exercise are one card
        state.cardioLogs.groupedByExercise().forEach { cardio ->
            items.add(Pair(cardio.order, cardio as Any))
        }
        items.sortBy { it.first }
        items.map { it.second }
    }
    // Exercises in the same superset are dragged and dropped as one block
    val supersetGroups = remember(mergedItems) {
        mergedItems.associate<Any, Any, String?> { item ->
            getWorkoutItemKey(item) to (item as? EditExerciseState)?.sets?.firstOrNull()?.supersetId
        }
    }
    val reorderState = rememberLazyListReorderState(
        lazyListState = listState,
        keys = { mergedItems.map(::getWorkoutItemKey) },
        groupOf = { supersetGroups[it] },
        hapticEnabled = hapticEnabled,
        onCommit = { newOrder ->
            val byKey = mergedItems.associateBy<Any, Any>(::getWorkoutItemKey)
            viewModel.updateItemsOrder(newOrder.mapNotNull { byKey[it] })
        }
    )

    var editingSet by remember { mutableStateOf<SetLogEntity?>(null) }
    var editingCardio by remember { mutableStateOf<CardioLogEntity?>(null) }
    var showExercisePicker by remember { mutableStateOf(false) }
    var exerciseToSwap by remember { mutableStateOf<ExerciseKey?>(null) }
    // A whole exercise (strength run or cardio block) waiting for the user to confirm its removal from this workout
    var exerciseToDelete by remember { mutableStateOf<ExerciseDeletion?>(null) }
    var showEditDetailsSheet by remember { mutableStateOf(false) }
    var showJournalSheet by remember { mutableStateOf(false) }
    // A cardio picked from the add sheet: its entry sheet is open (picker → sheet, without a date)
    var cardioToAdd by remember { mutableStateOf<ExerciseEntity?>(null) }
    var showDeleteSessionDialog by remember { mutableStateOf(false) }
    var exerciseToEditPrescription by remember { mutableStateOf<ExerciseKey?>(null) }
    var pendingPrescription by remember { mutableStateOf<Pair<ExerciseKey, List<PrescriptionBlock>>?>(null) }

    LaunchedEffect(reorderState.isDragging) {
        if (reorderState.isDragging) reorderState.driveWhileDragging()
    }
    val openPicker = {
        exerciseToSwap = null
        showExercisePicker = true
    }

    SettingsListPage(
        title = state.title.displayText(),
        onBack = onNavigateBack,
        eyebrow = stringResource(Res.string.edit_session_title),
        state = listState,
        spacing = JointGap,
        listModifier = Modifier.reorderGestures(reorderState),
        scrolls = !reorderState.isDragging,
        actions = {
            TopCircleButton(
                Icons.Outlined.Delete, stringResource(Res.string.delete), settingsColors(), tint = MaterialTheme.colorScheme.error
            ) { showDeleteSessionDialog = true }
        }
    ) {
        if (state.isLoading) {
            item(key = "loading") { Box(Modifier.fillParentMaxHeight(0.5f).fillMaxWidth(), contentAlignment = Alignment.Center) { GymLoadingIndicator() } }
            return@SettingsListPage
        }
        item(key = "details") {
            SessionDetailsCard(state.sessionTimestamp, state.sessionDurationMs, mergedItems.size, settingsColors()) { showEditDetailsSheet = true }
        }
        if (state.journalEnabled) item(key = "journal") {
            JournalRow(
                rating = state.journal.rating, tags = state.journalTags, note = state.journal.note, onClick = { showJournalSheet = true },
                modifier = Modifier.padding(top = CardGap - JointGap)
            )
        }
        if (mergedItems.isEmpty()) {
            item(key = "empty") {
                PageEmpty(
                    Icons.Rounded.Add, stringResource(Res.string.no_exercises_in_session), stringResource(Res.string.tap_plus_to_add), settingsColors(),
                    Modifier.padding(top = 56.dp)
                ) { SheetButton(stringResource(Res.string.exercise_add), settingsColors(), icon = Icons.Rounded.Add, main = true, onClick = openPicker) }
            }
            return@SettingsListPage
        }
        item(key = "exercises") {
            val colors = settingsColors()
            SheetLabel(stringResource(Res.string.share_exercises) + " · ${mergedItems.size}", colors, Modifier.padding(top = 16.dp)) {
                TopCircleButton(Icons.Rounded.Add, stringResource(Res.string.exercise_add), colors, onClick = openPicker)
            }
        }
        val shown = reorderState.ordered(mergedItems, ::getWorkoutItemKey)
        itemsIndexed(shown, key = { _, item -> getWorkoutItemKey(item) }) { index, item ->
            val key = getWorkoutItemKey(item)
            val superset = supersetGroups[key]
            val joinedAbove = superset != null && index > 0 && supersetGroups[getWorkoutItemKey(shown[index - 1])] == superset
            val joinedBelow = superset != null && index < shown.lastIndex && supersetGroups[getWorkoutItemKey(shown[index + 1])] == superset
            // The cards of a superset lie against each other, the others keep their distance
            val above = if (joinedAbove || index == 0) 0.dp else CardGap - JointGap
            val shape = joinedShape(joinedAbove, joinedBelow)
            val place = reorderableItem(
                state = reorderState, key = key, shape = shape, liftedElevation = 16.dp, ghostInsetTop = above
            ).padding(top = above)
            when (item) {
                is EditExerciseState -> ExerciseEditCard(
                    exerciseState = item,
                    languageCode = languageCode,
                    shape = shape,
                    modifier = place,
                    isFirst = index == 0,
                    isLast = index == shown.lastIndex,
                    isSuperset = superset != null,
                    isLinked = joinedBelow,
                    weightUnit = state.weightUnit,
                    programEdits = state.prescriptionEdits.forRunOf(item, state.exercises),
                    actions = object : ExerciseEditActions {
                        override fun editSet(set: SetLogEntity) { editingSet = set }
                        override fun addSet() = viewModel.addSet(item.key)
                        override fun moveSet(set: SetLogEntity, up: Boolean) = if (up) viewModel.moveSetUp(set) else viewModel.moveSetDown(set)
                        override fun move(up: Boolean) = if (up) viewModel.moveExerciseUp(item.key) else viewModel.moveExerciseDown(item.key)
                        override fun toggleSuperset() = viewModel.toggleSupersetWithNext(item.key)
                        override fun swap() {
                            exerciseToSwap = item.key
                            showExercisePicker = true
                        }
                        override fun editPrescription() { exerciseToEditPrescription = item.key }
                        override fun restore() = viewModel.restoreExercise(item.exercise.id)
                        override fun delete() {
                            exerciseToDelete = ExerciseDeletion(
                                name = ExerciseTranslations.translate(item.exercise.nome, languageCode),
                                delete = { viewModel.deleteExercise(item.key) }
                            )
                        }
                    }
                )
                is CardioExerciseLogs -> CardioEditCard(
                    cardio = item,
                    exercises = state.exercisesById,
                    languageCode = languageCode,
                    modifier = place,
                    isFirst = index == 0,
                    isLast = index == shown.lastIndex,
                    onEditSet = { editingCardio = it },
                    onAddSet = { viewModel.addCardioSet(item) },
                    onMove = { up -> viewModel.moveCardio(item, shown, if (up) -1 else 1) },
                    onRestoreExercise = { viewModel.restoreExercise(it) },
                    onDelete = {
                        exerciseToDelete = ExerciseDeletion(
                            name = CardioNames.of(item.first, state.exercisesById, languageCode),
                            delete = { viewModel.deleteCardioExercise(item) }
                        )
                    }
                )
            }
        }
    }

    if (editingSet != null) {
        EditSetSheet(
            set = editingSet!!,
            weightUnit = state.weightUnit,
            setPerformanceEnabled = setPerformanceEnabled,
            onDismiss = { editingSet = null },
            onConfirm = {
                viewModel.updateSet(it)
                editingSet = null
            },
            onDelete = {
                viewModel.deleteSet(it)
                editingSet = null
            }
        )
    }

    editingCardio?.let { log ->
        val siblings = state.cardioLogs.setsOf(log)
        // The set's own exercise names it, so a rename or a merge shows at once; it is never changed from here
        val linked = log.exerciseId?.let { state.exercisesById[it] }
            ?: ExerciseEntity(id = log.exerciseId ?: 0, nome = log.categoria, categoria = "Cardio")
        CardioEntrySheet(
            exercise = linked,
            mode = CardioEntryMode.EDIT_SET,
            initial = CardioEntry(log.durataSecondi, log.distanza, timestamp = null, note = log.note, rpe = log.rpe),
            distanceUnit = LocalDistanceUnit.current,
            rpeScale = editableRpeScale(hasValue = log.rpe != null),
            languageCode = languageCode,
            onChangeExercise = null,
            title = CardioNames.of(log, state.exercisesById, languageCode),
            onSave = { entry ->
                viewModel.updateCardioSetValues(log.id, entry.seconds, entry.distanceKm, entry.note, entry.rpe)
                editingCardio = null
            },
            onDismiss = { editingCardio = null },
            onDelete = if (siblings.size > 1) {
                {
                    viewModel.deleteCardioLog(log)
                    editingCardio = null
                }
            } else null,
            setNumber = if (siblings.size > 1) siblings.indexOfFirst { it.id == log.id } + 1 else null
        )
    }

    cardioToAdd?.let { picked ->
        CardioAddFlow(
            mode = CardioEntryMode.ADD_TO_WORKOUT,
            exercises = state.availableExercises,
            languageCode = languageCode,
            loadSuggestions = { viewModel.cardioSuggestions() },
            onAddCustomExercise = { name, category, traits, onCreated -> viewModel.addCustomExercise(name, category, traits, onCreated) },
            isNameOfHiddenNonCardio = { viewModel.isNameOfHiddenNonCardio(it) },
            onSave = { exercise, entry ->
                viewModel.addCardioLog(exercise, entry.distanceKm, entry.seconds, note = entry.note)
                cardioToAdd = null
            },
            onDismiss = { cardioToAdd = null },
            initialExercise = picked
        )
    }

    if (showJournalSheet) {
        JournalSheet(
            initial = state.journal,
            onSave = {
                viewModel.saveJournal(it)
                showJournalSheet = false
            },
            onDismiss = { showJournalSheet = false },
            hapticEnabled = hapticEnabled
        )
    }

    if (showEditDetailsSheet) {
        SessionDetailsSheet(
            currentName = state.editableName,
            namePlaceholder = state.title.displayText(),
            currentTimestamp = state.sessionTimestamp,
            currentDurationMs = state.sessionDurationMs,
            onDismiss = { showEditDetailsSheet = false },
            onConfirm = { newName, newTimestamp, newDurationMs ->
                viewModel.updateSessionDetails(newName, newTimestamp, newDurationMs)
                showEditDetailsSheet = false
            }
        )
    }

    if (showExercisePicker) {
        val exerciseStateToSwap = exerciseToSwap?.let { swapKey -> state.exercises.find { it.key == swapKey } }
        val currentSets = exerciseStateToSwap?.sets?.size ?: 3
        // A range the exercise was done against is offered again (its bottom and top), otherwise the first set's reps
        val currentRange = exerciseStateToSwap?.sets?.firstNotNullOfOrNull { it.repsRange }
        val currentReps = currentRange?.min?.toString() ?: exerciseStateToSwap?.sets?.firstOrNull()?.let {
            if (it.kind == SetLogKind.TIME_AND_WEIGHT) "${it.durataSecondi}" else "${it.repsEffettive}"
        } ?: "8"

        SwapExerciseBottomSheet(
            currentSets = currentSets,
            currentReps = currentReps,
            currentRepsMax = currentRange?.max,
            availableExercises = state.availableExercises,
            languageCode = languageCode,
            isAdding = exerciseToSwap == null,
            currentExerciseId = exerciseStateToSwap?.exercise?.id,
            categories = state.categories,
            onExerciseSelected = { exercise, sets, reps, rest, exerciseType, durataTargetSec ->
                val currentSwapKey = exerciseToSwap
                if (currentSwapKey != null) {
                    viewModel.swapExercise(currentSwapKey, exercise.id, exerciseType, durataTargetSec, repsRange = reps.range.takeIf { exerciseType == "strength" })
                } else {
                    viewModel.addExercise(exercise.id, sets, reps.repsTarget, exerciseType, durataTargetSec, repsMax = reps.repsMax)
                }
                exerciseToSwap = null
                showExercisePicker = false
            },
            // Adding: a cardio goes to its entry sheet (time, distance, note) instead of a planned duration
            onCardioPicked = if (exerciseToSwap == null) { exercise -> cardioToAdd = exercise } else null,
            // Only swapping gets here: when adding, onCardioPicked takes every cardio
            onCardioExerciseSelected = { exercise, durationMinutes, _, sets ->
                exerciseToSwap?.let { viewModel.swapExerciseWithCardio(it, exercise, durationMinutes, sets) }
                exerciseToSwap = null
                showExercisePicker = false
            },
            onAdvancedExerciseSelected = { exercise, blocks, _ ->
                val currentSwapKey = exerciseToSwap
                if (currentSwapKey != null) {
                    viewModel.swapExerciseAdvanced(currentSwapKey, exercise.id, blocks)
                } else {
                    viewModel.addAdvancedExercise(exercise.id, blocks)
                }
                exerciseToSwap = null
                showExercisePicker = false
            },
            initialBlocks = exerciseStateToSwap?.sets?.toPrescriptionBlocks().orEmpty(),
            onAddCustomExercise = { name, category, traits, onCreated ->
                viewModel.addCustomExercise(name, category, traits, onCreated)
            },
            onDismiss = {
                exerciseToSwap = null
                showExercisePicker = false
            }
        )
    }

    exerciseToEditPrescription?.let { editingKey ->
        val target = state.exercises.find { it.key == editingKey }
        if (target == null) {
            exerciseToEditPrescription = null
        } else {
            val currentBlocks = remember(target.sets) { target.sets.toPrescriptionBlocks() }
            val seeded = remember(target.sets) {
                // A plain exercise starts from one free block that matches its sets
                val reps = target.sets.map { it.repsEffettive }
                PrescriptionBlock(
                    sets = target.sets.size.coerceAtLeast(1),
                    reps = when {
                        reps.isEmpty() -> "5"
                        reps.distinct().size == 1 -> reps.first().toString()
                        else -> reps.joinToString("-")
                    }
                )
            }
            ExercisePrescriptionSheet(
                exerciseId = editingKey.exerciseId,
                exerciseName = ExerciseTranslations.translate(target.exercise.nome, languageCode),
                initialBlocks = currentBlocks.ifEmpty { listOf(seeded) },
                onDismiss = { exerciseToEditPrescription = null },
                onSave = { blocks ->
                    val removed = viewModel.removedSetsCount(editingKey, blocks)
                    if (removed > 0) {
                        pendingPrescription = editingKey to blocks
                    } else {
                        viewModel.applyPrescription(editingKey, blocks)
                        exerciseToEditPrescription = null
                    }
                },
                onRemove = if (currentBlocks.isNotEmpty()) {
                    {
                        viewModel.applyPrescription(editingKey, emptyList())
                        exerciseToEditPrescription = null
                    }
                } else null
            )
        }
    }

    val colors = rememberRedesignColors()
    pendingPrescription?.let { (exerciseKey, blocks) ->
        RedesignConfirm(
            stringResource(Res.string.prescription_remove_sets_title),
            stringResource(Res.string.prescription_remove_sets_message, viewModel.removedSetsCount(exerciseKey, blocks)),
            stringResource(Res.string.save), colors, onDismiss = { pendingPrescription = null }
        ) {
            viewModel.applyPrescription(exerciseKey, blocks)
            pendingPrescription = null
            exerciseToEditPrescription = null
        }
    }

    exerciseToDelete?.let { deletion ->
        RedesignConfirm(
            stringResource(Res.string.workout_exercise_delete_title), stringResource(Res.string.workout_exercise_delete_message, deletion.name),
            stringResource(Res.string.delete), colors, onDismiss = { exerciseToDelete = null }, danger = true
        ) {
            deletion.delete()
            exerciseToDelete = null
        }
    }

    if (showDeleteSessionDialog) {
        RedesignConfirm(
            stringResource(Res.string.delete_session), stringResource(Res.string.delete_session_message), stringResource(Res.string.delete), colors,
            onDismiss = { showDeleteSessionDialog = false }, danger = true
        ) {
            viewModel.deleteSession()
            showDeleteSessionDialog = false
            onNavigateBack()
        }
    }
}

/** Between two cards, and between two that are joined in a superset. */
private val CardGap = 12.dp
private val JointGap = 4.dp

/** A whole exercise of the workout the user asked to delete: [name] as the card shows it, [delete] once confirmed. */
private class ExerciseDeletion(val name: String, val delete: () -> Unit)
