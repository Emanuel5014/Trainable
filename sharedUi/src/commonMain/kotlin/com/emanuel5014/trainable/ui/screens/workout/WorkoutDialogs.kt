package com.emanuel5014.trainable.ui.screens.workout

import androidx.compose.foundation.layout.fillMaxWidth
import com.emanuel5014.trainable.ui.redesign.PillWindowControl
import com.emanuel5014.trainable.ui.redesign.PillOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.ColumnScope
import com.emanuel5014.trainable.ui.redesign.themedControl
import com.emanuel5014.trainable.ui.redesign.TopActionIcon
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.PillWindowPlace
import com.emanuel5014.trainable.ui.redesign.PillWindow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.emanuel5014.trainable.ui.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.data.local.entity.ExerciseEntity
import com.emanuel5014.trainable.data.local.entity.SetLogEntity
import com.emanuel5014.trainable.domain.prescription.PrescriptionExpander
import com.emanuel5014.trainable.domain.prescription.ProgramEditScope
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.cancel_workout_message
import com.emanuel5014.trainable.sharedui.resources.cancel_workout_title
import com.emanuel5014.trainable.sharedui.resources.days_ago
import com.emanuel5014.trainable.sharedui.resources.delete
import com.emanuel5014.trainable.sharedui.resources.duration
import com.emanuel5014.trainable.sharedui.resources.finish_confirm
import com.emanuel5014.trainable.sharedui.resources.finish_workout_message
import com.emanuel5014.trainable.sharedui.resources.finish_workout_message_incomplete
import com.emanuel5014.trainable.sharedui.resources.finish_workout_title
import com.emanuel5014.trainable.sharedui.resources.new_one_rep_max_message
import com.emanuel5014.trainable.sharedui.resources.new_one_rep_max_title
import com.emanuel5014.trainable.sharedui.resources.not_now
import com.emanuel5014.trainable.sharedui.resources.program_edit_subtitle
import com.emanuel5014.trainable.sharedui.resources.rename_workout
import com.emanuel5014.trainable.sharedui.resources.routine_name
import com.emanuel5014.trainable.sharedui.resources.save
import com.emanuel5014.trainable.sharedui.resources.save_new_one_rep_max
import com.emanuel5014.trainable.sharedui.resources.start
import com.emanuel5014.trainable.sharedui.resources.today
import com.emanuel5014.trainable.sharedui.resources.warmup_stops_rest
import com.emanuel5014.trainable.sharedui.resources.warmup_timer
import com.emanuel5014.trainable.sharedui.resources.warmup_timer_description
import com.emanuel5014.trainable.sharedui.resources.yesterday
import com.emanuel5014.trainable.ui.components.ExercisePrescriptionSheet
import com.emanuel5014.trainable.ui.components.ExerciseSetupWindow
import com.emanuel5014.trainable.ui.components.SetupFace
import com.emanuel5014.trainable.ui.components.LoadPercentSheet
import com.emanuel5014.trainable.ui.components.LocalExercisePlatformUi
import com.emanuel5014.trainable.ui.components.PlateCalculatorSheet
import com.emanuel5014.trainable.ui.components.ProgramEditHistoryDialog
import com.emanuel5014.trainable.ui.components.ProgramEditScopeDialog
import com.emanuel5014.trainable.ui.components.QuickAddPicker
import com.emanuel5014.trainable.ui.components.RestStrip
import com.emanuel5014.trainable.ui.components.RestoreExerciseDialog
import com.emanuel5014.trainable.ui.components.SwapExerciseBottomSheet
import com.emanuel5014.trainable.ui.components.journal.FinishWorkoutSheet
import com.emanuel5014.trainable.ui.redesign.DialogButtons
import com.emanuel5014.trainable.ui.redesign.RedesignConfirm
import com.emanuel5014.trainable.ui.redesign.RedesignDialog
import com.emanuel5014.trainable.ui.redesign.RedesignField
import com.emanuel5014.trainable.ui.redesign.SheetRows
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.util.RestSeconds
import com.emanuel5014.trainable.util.WeightUnitConverter
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** The dialogs that can open before the workout has loaded (technique as done, media viewer, detail, rename, new 1RM, restore). */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WorkoutEarlyDialogs(
    state: WorkoutState,
    ui: WorkoutScreenUiState,
    viewModel: WorkoutModel,
    languageCode: String,
    exerciseMedia: Map<Int, String>,
    pickMedia: (Int) -> Unit,
    detailExerciseId: Int?,
    onDetailDismiss: () -> Unit
) {
    val colors = rememberRedesignColors()
    ui.techniqueDialogFor?.let { (exIndex, setIndex) ->
        state.exercises.getOrNull(exIndex)?.sets?.getOrNull(setIndex)?.let { set ->
            PerformedTechniqueDialog(
                planned = set.prescription?.techniques.orEmpty(),
                performed = set.performedTechniques,
                onDismiss = { ui.techniqueDialogFor = null },
                onSave = { techniques, applyToFollowing ->
                    viewModel.setPerformedTechniques(exIndex, setIndex, techniques, applyToFollowing)
                    ui.techniqueDialogFor = null
                }
            )
        }
    }

    ui.mediaViewer?.let { (exerciseId, exerciseName) ->
        val mediaFile = exerciseMedia[exerciseId]
        // The file disappears when the user removes it from the viewer: close it then
        LaunchedEffect(mediaFile) { if (mediaFile == null) ui.mediaViewer = null }
        if (mediaFile != null) {
            LocalExercisePlatformUi.current.MediaViewer(
                fileName = mediaFile,
                exerciseName = exerciseName,
                onDismiss = { ui.mediaViewer = null },
                onReplace = { pickMedia(exerciseId) },
                onRemove = { viewModel.removeExerciseMedia(exerciseId) }
            )
        }
    }

    ui.setupSheetFor?.let { (exerciseId, exerciseName) ->
        val setupNotes by viewModel.exerciseSetupNotes.collectAsState()
        val allEquipment by viewModel.equipment.collectAsState()
        // On a specific piece of equipment the setup is its own (it starts from the exercise's until it has one)
        val equipment = allEquipment.firstOrNull { it.id == ui.setupSheetEquipment }
        val saved = equipment?.setupNote?.takeIf { it.isNotBlank() } ?: setupNotes[exerciseId]
        ExerciseSetupWindow(
            origin = if (ui.setupFromLine) ui.setupLineOrigin else ui.setupOrigin,
            shape = if (ui.setupFromLine) SetupFace.Line else SetupFace.Pills,
            note = saved?.takeIf { it.isNotBlank() },
            exerciseName = equipment?.let { "$exerciseName · ${it.name}" } ?: exerciseName,
            initial = remember(exerciseId) { saved },
            onSave = { text -> if (equipment != null) viewModel.setEquipmentSetup(equipment.id, text) else viewModel.setExerciseSetup(exerciseId, text) },
            onClosed = { ui.setupSheetFor = null }
        )
    }

    detailExerciseId?.let { LocalExercisePlatformUi.current.ExerciseDetail(exerciseId = it, onDismiss = onDetailDismiss) }

    if (ui.showRenameDialog) RedesignDialog(
        stringResource(Res.string.rename_workout), colors, onDismiss = { ui.showRenameDialog = false },
        body = { RedesignField(ui.newSessionName, { ui.newSessionName = it }, stringResource(Res.string.routine_name), colors, Modifier.fillMaxWidth(), labelInside = true) }
    ) {
        DialogButtons(stringResource(Res.string.save), colors, onDismiss = { ui.showRenameDialog = false }, onConfirm = {
            viewModel.updateSessionName(ui.newSessionName)
            ui.showRenameDialog = false
        })
    }

    state.oneRepMaxSuggestions.firstOrNull()?.let { suggestion ->
        val fmt = { kg: Float -> WeightUnitConverter.formatWithUnit(WeightUnitConverter.convertDisplay(kg, state.weightUnit), state.weightUnit) }
        RedesignDialog(
            stringResource(Res.string.new_one_rep_max_title), colors, onDismiss = { viewModel.resolveOneRepMaxSuggestion(accept = false) },
            text = stringResource(
                Res.string.new_one_rep_max_message,
                fmt(suggestion.weightKg), suggestion.reps, suggestion.exerciseName, fmt(suggestion.currentKg), fmt(suggestion.suggestedKg)
            ),
            mark = { Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = colors.accent, modifier = Modifier.size(32.dp)) }
        ) {
            DialogButtons(
                stringResource(Res.string.save_new_one_rep_max), colors, dismissLabel = stringResource(Res.string.not_now),
                onDismiss = { viewModel.resolveOneRepMaxSuggestion(accept = false) }, onConfirm = { viewModel.resolveOneRepMaxSuggestion(accept = true) }
            )
        }
    }

    // The routine has exercises the user deleted from the exercise list: offer to add them back
    if (state.deletedExercises.isNotEmpty()) {
        RestoreExerciseDialog(
            exerciseNames = state.deletedExercises.map { ExerciseTranslations.translate(it.nome, languageCode) },
            onRestore = { viewModel.restoreDeletedExercises() },
            onSkip = { viewModel.dismissDeletedExercises() },
            onDismiss = { viewModel.dismissDeletedExercises() }
        )
    }
}

/** The dialogs and sheets of the loaded workout: warm-up timer, plate calculator, program editing, swap and add exercise, cancel, finish. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WorkoutDialogs(
    state: WorkoutState,
    ui: WorkoutScreenUiState,
    viewModel: WorkoutModel,
    currentExState: WorkoutExerciseState?,
    activeSet: WorkoutSetState?,
    activeSetIndex: Int,
    plateExercises: Map<Int, Float?>,
    languageCode: String,
    availableExercises: List<ExerciseEntity>,
    categories: List<String>,
    safeNavigateBack: () -> Unit
) {
    val colors = rememberRedesignColors()
    ui.equipmentSheetFor?.let { index ->
        // The exercise may be gone (removed meanwhile): the sheet closes instead
        val exState = state.exercises.getOrNull(index) ?: run {
            LaunchedEffect(index) { ui.equipmentSheetFor = null }
            return@let
        }
        val allEquipment by viewModel.equipment.collectAsState()
        val items = allEquipment.filter { it.exerciseId == exState.exercise.id }
        val lastSets by produceState(emptyMap<Int, SetLogEntity>(), exState.exercise.id, items.size) {
            value = viewModel.lastSetsOnEquipment(exState.exercise.id)
        }
        EquipmentWindow(
            origin = ui.equipmentOrigin,
            chosenName = allEquipment.firstOrNull { it.id == exState.equipmentId }?.name,
            items = items,
            chosenId = exState.equipmentId,
            lastSets = lastSets,
            weightUnit = state.weightUnit,
            onChoose = { id -> viewModel.chooseEquipment(index, id) },
            onAdd = { name -> viewModel.addEquipmentAndChoose(index, name) },
            onRename = { id, name -> viewModel.renameEquipment(id, name) },
            onDelete = { id -> viewModel.deleteEquipment(id) },
            onClosed = { ui.equipmentSheetFor = null }
        )
    }

    WarmupWindow(state, ui, viewModel, colors)

    if (ui.showPlateSheet && activeSet != null) {
        currentExState?.let { exState ->
            val exerciseId = exState.exercise.id
            PlateCalculatorSheet(
                exerciseName = ExerciseTranslations.translate(exState.exercise.nome, languageCode),
                weightKg = activeSet.weight,
                barKg = plateExercises[exerciseId],
                weightUnit = state.weightUnit,
                plates = state.availablePlates,
                onApply = { newWeightKg ->
                    viewModel.updateSetWeight(state.currentExerciseIndex, activeSetIndex, newWeightKg)
                },
                onBarChange = { barKg -> viewModel.setPlateCalculator(exerciseId, true, barKg) },
                onDisable = { viewModel.setPlateCalculator(exerciseId, false, plateExercises[exerciseId]) },
                onDismiss = { ui.showPlateSheet = false }
            )
        }
    }

    // --- Changing the program of an exercise during the workout ---
    ui.programEditFor?.let { exerciseIndex ->
        val exercise = state.exercises.getOrNull(exerciseIndex)
        if (exercise == null || !exercise.isAdvanced) {
            ui.programEditFor = null
        } else {
            val editedName = ExerciseTranslations.translate(exercise.exercise.nome, languageCode)
            ExercisePrescriptionSheet(
                exerciseId = exercise.exercise.id,
                exerciseName = editedName,
                initialBlocks = exercise.blocks,
                subtitle = stringResource(Res.string.program_edit_subtitle),
                onDismiss = { ui.programEditFor = null },
                onSave = { blocks ->
                    val canUpdateRoutine = exercise.planDetails != null && exercise.swappedExerciseId == null
                    when {
                        blocks == exercise.blocks -> ui.programEditFor = null
                        // An exercise that is not in the routine can only be a variation of this workout
                        !canUpdateRoutine -> {
                            viewModel.applyProgramEdit(exerciseIndex, blocks, ProgramEditScope.WORKOUT)
                            ui.programEditFor = null
                        }
                        else -> ui.pendingProgram = exerciseIndex to blocks
                    }
                },
                onRemove = null
            )
        }
    }

    ui.pendingProgram?.let { (exerciseIndex, blocks) ->
        val exercise = state.exercises.getOrNull(exerciseIndex)
        if (exercise == null) {
            ui.pendingProgram = null
        } else {
            ProgramEditScopeDialog(
                exerciseName = ExerciseTranslations.translate(exercise.exercise.nome, languageCode),
                week = state.programWeek,
                onChoose = { scope ->
                    viewModel.applyProgramEdit(exerciseIndex, blocks, scope)
                    ui.pendingProgram = null
                    ui.programEditFor = null
                },
                onDismiss = { ui.pendingProgram = null }
            )
        }
    }

    ui.loadSheetFor?.let { (exerciseIndex, blockIndex) ->
        val exercise = state.exercises.getOrNull(exerciseIndex)
        val toDo = exercise?.let { ProgramEditing.percentBlocksToDo(it.sets, it.blocks) }.orEmpty()
        if (exercise == null || toDo.isEmpty()) {
            ui.loadSheetFor = null
        } else {
            LoadPercentSheet(
                exerciseName = ExerciseTranslations.translate(exercise.exercise.nome, languageCode),
                blocks = exercise.blocks,
                activeBlockIndex = blockIndex,
                blocksToDo = toDo,
                setsToDoByBlock = exercise.sets.filter { !it.isCompleted && !it.isExtra }
                    .groupingBy { it.prescription?.blockIndex ?: -1 }.eachCount(),
                oneRepMaxKg = exercise.oneRepMaxKg,
                weightUnit = state.weightUnit,
                roundingIncrement = state.loadRoundingIncrement,
                programWeek = state.programWeek,
                canUpdatePlan = exercise.planDetails != null && exercise.swappedExerciseId == null,
                onApply = { blockIndices, delta, scope ->
                    viewModel.shiftLoad(exerciseIndex, blockIndices, delta, scope)
                    ui.loadSheetFor = null
                },
                onDismiss = { ui.loadSheetFor = null }
            )
        }
    }

    ui.programHistoryFor?.let { exerciseIndex ->
        val exercise = state.exercises.getOrNull(exerciseIndex)
        if (exercise == null || exercise.programEdits.isEmpty()) {
            ui.programHistoryFor = null
        } else {
            ProgramEditHistoryDialog(
                exerciseName = ExerciseTranslations.translate(exercise.exercise.nome, languageCode),
                edits = exercise.programEdits,
                weightUnit = state.weightUnit,
                onDismiss = { ui.programHistoryFor = null }
            )
        }
    }

    if (ui.showSwapExerciseSheet) {
        currentExState?.let { exState ->
            SwapExerciseBottomSheet(
                // A cardio exercise has no sets or reps to carry over
                currentSets = exState.sets.size.takeIf { it > 0 } ?: 3,
                currentReps = if (exState.isCardio) "8" else exState.currentReps.repsTarget,
                currentRepsMax = if (exState.isCardio) null else exState.currentReps.repsMax,
                availableExercises = availableExercises,
                languageCode = languageCode,
                onExerciseSelected = { newExercise, sets, reps, rest, exerciseType, durataTargetSec ->
                    viewModel.swapExercise(
                        state.currentExerciseIndex, newExercise.id, sets, reps.repsTarget, rest, exerciseType, durataTargetSec,
                        repsMax = reps.repsMax
                    )
                    ui.showSwapExerciseSheet = false
                },
                onAddCustomExercise = { nome, categoria, traits, onCreated ->
                    viewModel.addCustomExercise(nome, categoria, traits, onCreated)
                },
                onDismiss = { ui.showSwapExerciseSheet = false },
                categories = categories,
                onCardioExerciseSelected = { newExercise, durationMinutes, rest, sets ->
                    viewModel.swapToCardioExercise(state.currentExerciseIndex, newExercise.id, durationMinutes, rest, sets)
                    ui.showSwapExerciseSheet = false
                },
                onAdvancedExerciseSelected = { newExercise, blocks, rest ->
                    val (sets, reps) = com.emanuel5014.trainable.domain.prescription.PrescriptionExpander.legacyTargets(blocks)
                    viewModel.swapExercise(state.currentExerciseIndex, newExercise.id, sets, reps, rest, blocks = blocks)
                    ui.showSwapExerciseSheet = false
                },
                initialBlocks = exState.blocks,
                currentExerciseId = exState.exercise.id
            )
        }
    }

    if (ui.showOrganizeSheet && state.allowsExerciseChanges) {
        OrganizeExercisesSheet(
            state = state,
            languageCode = languageCode,
            onReorder = viewModel::reorderExercises,
            onRemove = viewModel::removeExercise,
            onLinkWithNext = viewModel::linkExerciseWithNext,
            onOpen = { index ->
                viewModel.goToExercise(index)
                ui.showOrganizeSheet = false
            },
            onAddExercise = {
                ui.showOrganizeSheet = false
                ui.showAddExerciseSheet = true
            },
            onDismiss = { ui.showOrganizeSheet = false }
        )
    }

    if (ui.showAddExerciseSheet) {
        // The picker shows how long ago each exercise was last done, and can add it again like any past time: in a
        // quick workout and in a routine alike
        val quickAdd = run {
            LaunchedEffect(Unit) { viewModel.loadQuickWorkoutHistory() }
            val lastDone by viewModel.exerciseLastDone.collectAsState()
            QuickAddPicker(
                lastDone = lastDone,
                note = { id -> lastDone[id]?.let { daysAgoText(it) } },
                onAdd = { exercises, typeFor, rest ->
                    viewModel.quickAddExercises(exercises, typeFor, rest)
                    ui.showAddExerciseSheet = false
                },
                pastTimes = viewModel::pastTimes,
                onAddFrom = { exercise, time, type, rest ->
                    viewModel.addExerciseFrom(exercise, time, type, rest)
                    ui.showAddExerciseSheet = false
                },
                weightUnit = state.weightUnit
            )
        }
        SwapExerciseBottomSheet(
            quickAdd = quickAdd,
            currentSets = 3,
            currentReps = "8",
            availableExercises = availableExercises,
            languageCode = languageCode,
            onExerciseSelected = { exercise, sets, reps, rest, exerciseType, durataTargetSec ->
                viewModel.addExerciseToActiveSession(exercise, sets, reps.repsTarget, rest, exerciseType = exerciseType, durataTargetSecondi = durataTargetSec, repsMax = reps.repsMax)
                ui.showAddExerciseSheet = false
            },
            onAddCustomExercise = { nome, categoria, traits, onCreated ->
                viewModel.addCustomExercise(nome, categoria, traits, onCreated)
            },
            onDismiss = {
                ui.showAddExerciseSheet = false
            },
            isAdding = true,
            categories = categories,
            onCardioExerciseSelected = { exercise, durationMinutes, rest, sets ->
                viewModel.addExerciseToActiveSession(exercise, 1, "1", rest, durationMinutes, cardioSetsCount = sets)
                ui.showAddExerciseSheet = false
            },
            onAdvancedExerciseSelected = { exercise, blocks, rest ->
                val (sets, reps) = com.emanuel5014.trainable.domain.prescription.PrescriptionExpander.legacyTargets(blocks)
                viewModel.addExerciseToActiveSession(exercise, sets, reps, rest, blocks = blocks)
                ui.showAddExerciseSheet = false
            }
        )
    }

    ActionWindow(
        ui.cancelOrigin, Icons.Rounded.DeleteOutline, colors.alive, stringResource(Res.string.cancel_workout_title),
        { stringResource(Res.string.cancel_workout_message) }, colors
    ) { window ->
        Spacer(Modifier.height(2.dp))
        DialogButtons(
            stringResource(Res.string.delete), colors, onDismiss = { window.close() },
            onConfirm = { window.close(after = { viewModel.cancelWorkout { safeNavigateBack() } }) }, danger = true
        )
    }

    if (ui.showFinishDialog) {
        val title = stringResource(Res.string.finish_workout_title)
        val message = stringResource(
            if (state.completedExercises == state.totalExercises) Res.string.finish_workout_message else Res.string.finish_workout_message_incomplete
        )
        val close = { ui.showFinishDialog = false }
        val finish = {
            viewModel.finishWorkout()
            close()
        }
        if (state.journalEnabled && state.journalPromptAtFinish) FinishWorkoutSheet(
            title = title, message = message, journal = state.journalDraft, onJournalChange = viewModel::updateJournalDraft,
            hapticEnabled = state.hapticEnabled, onFinish = finish, onCancel = close
        ) else RedesignConfirm(title, message, stringResource(Res.string.finish_confirm), colors, onDismiss = close, danger = true, onConfirm = finish)
    }
}

/** "today", "yesterday", "4 days ago" (calendar days in the phone's time zone). */
@Composable
internal fun daysAgoText(timestamp: Long): String {
    val zone = kotlinx.datetime.TimeZone.currentSystemDefault()
    val days = com.emanuel5014.trainable.ui.screens.physicalcheck.daysBetween(timestamp, kotlin.time.Clock.System.now().toEpochMilliseconds(), zone)
    return when {
        days <= 0 -> stringResource(Res.string.today)
        days == 1 -> stringResource(Res.string.yesterday)
        else -> pluralStringResource(Res.plurals.days_ago, days, days)
    }
}

/** The timer of the warm-up. */
@Composable
private fun WarmupWindow(state: WorkoutState, ui: WorkoutScreenUiState, viewModel: WorkoutModel, colors: RedesignColors) = ActionWindow(
    ui.warmupOrigin, Icons.Rounded.Timer, colors.themedControl().ink, stringResource(Res.string.warmup_timer),
    text = {
        // One countdown at a time: starting this one ends the rest. As it was on opening: it stays the same while it closes
        val stopsRest = remember { state.restTimerEndTime != null }
        listOfNotNull(
            stringResource(Res.string.warmup_timer_description), if (stopsRest) stringResource(Res.string.warmup_stops_rest) else null
        ).joinToString("\n")
    },
    colors
) { window ->
    SheetRows(colors, Modifier.padding(vertical = 10.dp)) {
        RestStrip(ui.warmupTimerDuration, { ui.warmupTimerDuration = it }, colors, stringResource(Res.string.duration), RestSeconds.WARMUP_STEPS)
    }
    DialogButtons(
        stringResource(Res.string.start), colors, onDismiss = { window.close() },
        onConfirm = { window.close { viewModel.startWarmupTimer(ui.warmupTimerDuration) } }
    )
}

/** A button of the top bar that opens into a window in the middle of the screen, which closes back into it. */
@Composable
private fun ActionWindow(
    origin: PillOrigin,
    icon: ImageVector,
    tint: Color,
    title: String,
    text: @Composable () -> String,
    colors: RedesignColors,
    content: @Composable ColumnScope.(PillWindowControl) -> Unit
) = PillWindow(
    origin, colors, radius = Redesign.TopControl / 2, title = title, place = PillWindowPlace.Center,
    face = { Box(contentAlignment = Alignment.Center) { Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(TopActionIcon)) } }
) { window ->
    Column(
        Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            title, fontSize = 19.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, color = colors.on, textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 6.dp).semantics { heading() }
        )
        Text(
            text(), fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, color = colors.onVariant, textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 6.dp)
        )
        content(window)
    }
}
