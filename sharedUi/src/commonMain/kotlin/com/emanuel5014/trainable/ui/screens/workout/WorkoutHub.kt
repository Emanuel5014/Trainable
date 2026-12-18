package com.emanuel5014.trainable.ui.screens.workout

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.domain.prescription.TimeAndReps
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.add_exercise
import com.emanuel5014.trainable.sharedui.resources.amrap_enter_reps
import com.emanuel5014.trainable.sharedui.resources.cancel
import com.emanuel5014.trainable.sharedui.resources.collapse
import com.emanuel5014.trainable.sharedui.resources.done
import com.emanuel5014.trainable.sharedui.resources.live_card_exercise_of
import com.emanuel5014.trainable.sharedui.resources.live_card_rest
import com.emanuel5014.trainable.sharedui.resources.live_card_set_of
import com.emanuel5014.trainable.sharedui.resources.max_label
import com.emanuel5014.trainable.sharedui.resources.mini_set_so_far
import com.emanuel5014.trainable.sharedui.resources.mini_set_title
import com.emanuel5014.trainable.sharedui.resources.next_set_done
import com.emanuel5014.trainable.sharedui.resources.reps_goal
import com.emanuel5014.trainable.sharedui.resources.rest_next_set
import com.emanuel5014.trainable.sharedui.resources.rest_then
import com.emanuel5014.trainable.sharedui.resources.skip_rest
import com.emanuel5014.trainable.sharedui.resources.warmup_label
import com.emanuel5014.trainable.ui.components.HubMainButton
import com.emanuel5014.trainable.ui.components.HubMorph
import com.emanuel5014.trainable.ui.components.HubPanel
import com.emanuel5014.trainable.ui.components.HubSheetState
import com.emanuel5014.trainable.ui.components.HubSlot
import com.emanuel5014.trainable.ui.components.PlateCalculatorEnableChip
import com.emanuel5014.trainable.ui.components.PlateChip
import com.emanuel5014.trainable.ui.components.RestTimerSection
import com.emanuel5014.trainable.ui.components.TimeRepsInput
import com.emanuel5014.trainable.ui.components.TimerCard
import com.emanuel5014.trainable.ui.components.TimerSteps
import com.emanuel5014.trainable.ui.components.WeightRepsInput
import com.emanuel5014.trainable.ui.components.WeightTimeInput
import com.emanuel5014.trainable.ui.components.motion.WorkoutMotion
import com.emanuel5014.trainable.ui.components.setValueText
import com.emanuel5014.trainable.ui.guide.GuideTip
import com.emanuel5014.trainable.ui.guide.guideAnchor
import com.emanuel5014.trainable.ui.redesign.PageEyebrow
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.redesignButton
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import kotlinx.coroutines.flow.firstOrNull
import org.jetbrains.compose.resources.stringResource

/** The bottom hub of the workout: the card of the active set, its editor, the rest card and the way to the next exercise. */
@Composable
fun BoxScope.WorkoutHub(
    state: WorkoutState,
    ui: WorkoutScreenUiState,
    viewModel: WorkoutModel,
    currentExState: WorkoutExerciseState?,
    activeSet: WorkoutSetState?,
    activeSetIndex: Int,
    isExerciseCompleted: Boolean,
    setBeingEdited: WorkoutSetState?,
    usesEmomClock: (WorkoutExerciseState) -> Boolean,
    hubSheet: HubSheetState,
    onHubHeightChanged: (Int) -> Unit,
    languageCode: String,
    plateExercises: Map<Int, Float?>
) {
    val isCardioActive = currentExState?.isCardio == true
    val isEmomActive = currentExState != null && usesEmomClock(currentExState)
    // While the minute clock runs, its screen has everything the lifter needs.
    val showBottomHub = !(isEmomActive && state.emomRun != null)
    val isDone = if (isCardioActive) currentExState.isCardioCompleted else isExerciseCompleted
    val isResting = state.remainingRestSeconds > 0
    val hubMode = when {
        // The pause of a mini-set is over: how many reps did it have?
        state.miniSet?.awaitingReps == true -> HubMode.MiniSet
        // A set being edited wins over the rest card, which stays visible in a slim form
        setBeingEdited != null && !isCardioActive && !isEmomActive -> HubMode.EditingSet
        // The next set can be prepared while the rest runs: its editor wins too, the countdown stays on its card
        ui.isEditingValues && !isCardioActive && !isEmomActive && activeSet != null && !activeSet.isCompleted -> HubMode.Editing
        isResting -> HubMode.Resting
        isCardioActive && !isDone -> HubMode.Cardio
        // The EMOM clock starts from its own screen: the hub only navigates
        isEmomActive -> HubMode.Emom
        activeSet == null || activeSet.isCompleted -> HubMode.Completed
        else -> HubMode.Logging
    }
    // These ask the lifter to type something: the hub opens by itself and goes back to the strip afterwards
    val hubNeedsInput = hubMode == HubMode.MiniSet || hubMode == HubMode.EditingSet || hubMode == HubMode.Editing
    // Logging and the two editors share one panel, so changing between them does not swap the content of the hub
    val hubKey = if (hubMode == HubMode.Editing || hubMode == HubMode.EditingSet) HubMode.Logging else hubMode

    var panelHeight by remember { mutableIntStateOf(0) }
    val colors = rememberRedesignColors()
    val steps = { onAdjust: (Int) -> Unit ->
        TimerSteps(state.timerSubtractSeconds.takeIf { state.showTimerSubtract }, state.timerAddSeconds.takeIf { state.showTimerAdd }, onAdjust)
    }
    val restSteps = steps(viewModel::adjustRestTime)

    HubPanel(
        sheet = hubSheet,
        visible = showBottomHub,
        locked = hubNeedsInput,
        hapticEnabled = state.hapticEnabled,
        horizontalPadding = 16.dp,
        onHeightChanged = {
            panelHeight = it
            onHubHeightChanged(it)
        },
        modifier = Modifier.align(Alignment.BottomCenter),
        // A swipe down on the hub closes the editor of a set; the reps of a mini-set still have to be given
        onDismissInput = when (hubMode) {
            HubMode.EditingSet -> ({ ui.editingSetIndex = null })
            HubMode.Editing -> ({ ui.isEditingValues = false })
            else -> null
        }
    ) { expansion ->
        AnimatedVisibility(
            visible = state.warmupTimerEnabled && state.warmupTimerRemaining > 0,
            enter = fadeIn(WorkoutMotion.effects()) + expandVertically(WorkoutMotion.spatial(), expandFrom = Alignment.Top),
            exit = fadeOut(WorkoutMotion.effects()) + shrinkVertically(WorkoutMotion.spatial(), shrinkTowards = Alignment.Top)
        ) {
            TimerCard(
                stringResource(Res.string.warmup_label), state.warmupTimerRemaining, state.warmupTimerTotalSeconds, steps(viewModel::adjustWarmupTime),
                stringResource(Res.string.cancel), viewModel::skipWarmupTimer, colors, Modifier.padding(bottom = 10.dp)
            )
        }

        AnimatedContent(
            targetState = hubKey,
            label = "HubTransition",
            transitionSpec = {
                (fadeIn() + expandVertically(expandFrom = Alignment.Bottom))
                    .togetherWith(fadeOut() + shrinkVertically(shrinkTowards = Alignment.Bottom))
            }
        ) { mode ->
            when (mode) {
                HubMode.Cardio -> currentExState?.let { CardioPanel(it, state, viewModel, ui, colors, expansion) }
                HubMode.Emom -> WorkoutNav(HubNavEmphasis.Tonal, state, viewModel, languageCode) { ui.showFinishDialog = true }
                HubMode.Resting -> Column {
                    val miniSet = state.miniSet
                    val resting = miniSet?.let { state.exercises.getOrNull(it.exerciseIndex)?.sets?.getOrNull(it.setIndex) }
                    val following = state.nextToDo()?.let { ExerciseTranslations.translate(state.exercises[it].exercise.nome, languageCode) }
                    val next = activeSet?.takeIf { !it.isCompleted }
                    RestTimerSection(
                        remainingSeconds = state.remainingRestSeconds,
                        totalRestSeconds = state.totalRestSeconds,
                        title = when {
                            resting != null -> stringResource(Res.string.mini_set_title, resting.setNumber)
                            next != null -> stringResource(Res.string.rest_next_set, next.setNumber)
                            else -> following
                        },
                        detail = when {
                            resting != null -> stringResource(Res.string.mini_set_so_far, resting.partsText())
                            next != null && currentExState != null -> listOfNotNull(
                                next.valueText(currentExState, state.weightUnit), following?.let { stringResource(Res.string.rest_then, it) }
                            ).joinToString(" · ")
                            else -> null
                        },
                        steps = restSteps, onSkip = viewModel::skipRestTimer, colors = colors, expansion = expansion
                    )
                    val offer = state.miniSetOffer
                    if (resting == null && offer != null) HubSlot(expansion = expansion, from = 0.45f, to = 0.7f, gap = 10.dp) {
                        MiniSetOfferButton(missing = offer.missing, onClick = { viewModel.startMiniSet(offer.exerciseIndex, offer.setIndex) })
                    }
                    // The rest is the time to load the bar for the next set
                    HubSlot(expansion = expansion, from = 0.45f, to = 0.7f, gap = 10.dp) {
                        ActiveSetPlateChip(currentExState, activeSet, state, plateExercises) { ui.showPlateSheet = true }
                    }
                }
                // Logging, editing the active set and editing a tapped set are one panel: the values stay, the editor opens around them
                HubMode.Logging, HubMode.Editing, HubMode.EditingSet -> SetPanel(
                    hubMode = hubMode, expansion = expansion, state = state, ui = ui, viewModel = viewModel, currentExState = currentExState,
                    activeSet = activeSet, activeSetIndex = activeSetIndex, isResting = isResting, restSteps = restSteps, plateExercises = plateExercises,
                    colors = colors
                )
                HubMode.MiniSet -> state.miniSet?.let { run ->
                    state.exercises.getOrNull(run.exerciseIndex)?.sets?.getOrNull(run.setIndex)?.let { set ->
                        MiniSetEntry(set.setNumber, set.partsText(), run.missing, onLog = { viewModel.logMiniSet(it) }, onEnd = { viewModel.endMiniSet() })
                    }
                }
                HubMode.Completed -> {
                    // After the last exercise of a quick workout the next step is another exercise: adding is the main
                    // action and finishing stays one quiet tap away
                    val addFirst = state.isQuickWorkout && state.currentExerciseIndex == state.exercises.lastIndex
                    Column(Modifier.fillMaxWidth()) {
                        // The last set of the workout has no rest to offer it in
                        state.miniSetOffer?.let { offer ->
                            HubSlot(expansion = expansion, from = 0.55f, to = 0.8f, gapBelow = 10.dp) {
                                MiniSetOfferButton(missing = offer.missing, onClick = { viewModel.startMiniSet(offer.exerciseIndex, offer.setIndex) })
                            }
                        }
                        // On the strip Add is gone
                        if (state.allowsExerciseChanges) HubSlot(expansion = expansion, from = 0.55f, to = 0.8f, gapBelow = 10.dp) {
                            SheetButton(
                                stringResource(Res.string.add_exercise), colors, Modifier.fillMaxWidth(), icon = Icons.Rounded.Add, main = addFirst, height = 48.dp
                            ) { ui.showAddExerciseSheet = true }
                        }
                        WorkoutNav(if (addFirst) HubNavEmphasis.Tonal else HubNavEmphasis.Filled, state, viewModel, languageCode) { ui.showFinishDialog = true }
                    }
                }
            }
        }

        // The first thing to leave when the hub shrinks: the strip keeps only the main action
        if ((!isDone && !isEmomActive) || isResting) HubSlot(expansion = expansion, from = 0.7f, to = 0.95f, gap = 12.dp) {
            WorkoutNav(if (isDone) HubNavEmphasis.Filled else HubNavEmphasis.Tonal, state, viewModel, languageCode) { ui.showFinishDialog = true }
        }
    }

    // On the strip the way to the next exercise is gone: once this one is done it waits over the panel until the rest ends
    val onStrip by remember(hubSheet) { derivedStateOf { hubSheet.expansion < 0.4f } }
    val moveOn = if (showBottomHub && onStrip && hubMode == HubMode.Resting && isDone && !isEmomActive) state.nextToDo() else null
    var lastMoveOn by remember { mutableIntStateOf(0) }
    if (moveOn != null) SideEffect { lastMoveOn = moveOn }
    AnimatedVisibility(
        moveOn != null, enter = fadeIn(WorkoutMotion.effects()) + slideInVertically(WorkoutMotion.spatial()) { it / 2 },
        exit = fadeOut(WorkoutMotion.effects()) + slideOutVertically(WorkoutMotion.spatial()) { it / 2 },
        modifier = Modifier.align(Alignment.BottomCenter).offset { IntOffset(0, -panelHeight - 12.dp.roundToPx()) }.padding(horizontal = 24.dp)
    ) {
        state.exercises.getOrNull(moveOn ?: lastMoveOn)?.let { exercise ->
            MoveOnPill(exercise.exercise.nome, languageCode) { state.nextToDo()?.let(viewModel::goToExercise) }
        }
    }
}

/** The exercise after the one shown that still has something to do, starting over from the first; null when there is none. */
internal fun WorkoutState.nextToDo(): Int? {
    val others = (currentExerciseIndex + 1..exercises.lastIndex) + (0 until currentExerciseIndex)
    return others.firstOrNull { index ->
        exercises[index].let { if (it.isCardio) !it.isCardioCompleted else it.sets.any { set -> !set.isCompleted } }
    }
}

/** The reps of a set done in parts ("5+2+1"). */
private fun WorkoutSetState.partsText(): String = repParts.ifEmpty { listOf(reps) }.joinToString("+")

/** What a set asks, as the list writes it ("72,5 kg × 8"). */
@Composable
private fun WorkoutSetState.valueText(exercise: WorkoutExerciseState, weightUnit: String): String = setValueText(
    kind = exercise.setKind, weightKg = weight, reps = reps,
    seconds = if (exercise.isTimed) timeSeconds ?: exercise.timeTargetSeconds ?: 45 else null,
    weightUnit = weightUnit, repsText = if (isAmrap) stringResource(Res.string.max_label) else null
)

/** The [HubNav] of the exercise on screen. */
@Composable
internal fun WorkoutNav(emphasis: HubNavEmphasis, state: WorkoutState, viewModel: WorkoutModel, languageCode: String, onFinish: () -> Unit) = HubNav(
    emphasis = emphasis,
    previousName = state.exercises.getOrNull(state.currentExerciseIndex - 1)?.exercise?.nome,
    nextName = state.exercises.getOrNull(state.currentExerciseIndex + 1)?.exercise?.nome,
    isLast = state.currentExerciseIndex == state.exercises.lastIndex,
    languageCode = languageCode,
    onPrevious = { viewModel.previousExercise() }, onNext = { viewModel.nextExercise() }, onFinish = onFinish
)

/** What the editor of the hub shows: the set, where it stands in the list, and whether it was tapped in the list. */
private data class EditorTarget(val set: WorkoutSetState, val index: Int, val tapped: Boolean)

/**
 * The set being worked on: where it stands, its values, the button that logs it. When the lifter edits it, or taps
 * another set of the list, the values open into their wheels and what else can be said of the set comes under them.
 */
@Composable
private fun SetPanel(
    hubMode: HubMode,
    expansion: () -> Float,
    state: WorkoutState,
    ui: WorkoutScreenUiState,
    viewModel: WorkoutModel,
    currentExState: WorkoutExerciseState?,
    activeSet: WorkoutSetState?,
    activeSetIndex: Int,
    isResting: Boolean,
    restSteps: TimerSteps,
    plateExercises: Map<Int, Float?>,
    colors: RedesignColors
) {
    val editing = hubMode == HubMode.Editing || hubMode == HubMode.EditingSet
    val tapped = hubMode == HubMode.EditingSet
    val editedIndex = ui.editingSetIndex ?: ui.lastEditedIndex
    val index = if (tapped) editedIndex else activeSetIndex
    val set = (if (tapped) currentExState?.sets?.getOrNull(editedIndex) else activeSet) ?: return
    val exerciseIndex = state.currentExerciseIndex

    // The editor keeps what it showed while it closes, so its values do not jump to those of the active set
    val lastEditor = remember { arrayOfNulls<EditorTarget>(1) }
    val editor = if (editing) EditorTarget(set, index, tapped).also { lastEditor[0] = it } else lastEditor[0]
    val closeEditor = { if (tapped) ui.editingSetIndex = null else ui.isEditingValues = false }

    val log: () -> Unit = {
        if (currentExState?.isTimed == true) {
            viewModel.skipTimerAndLogSet(exerciseIndex, index, set.weight, set.timeSeconds ?: currentExState.timeTargetSeconds ?: 45)
        } else viewModel.toggleSetComplete(exerciseIndex, index)
    }

    Column {
        // The rest has no room of its own while a set is edited: it goes on in one row
        AnimatedVisibility(editing && isResting) {
            TimerCard(
                stringResource(Res.string.live_card_rest), state.remainingRestSeconds, state.totalRestSeconds, restSteps,
                stringResource(Res.string.skip_rest), viewModel::skipRestTimer, colors, Modifier.padding(bottom = 10.dp)
            )
        }
        HubSlot(expansion = expansion, from = 0.45f, to = 0.75f, gapBelow = 10.dp) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                PageEyebrow(stringResource(Res.string.live_card_set_of, set.setNumber, currentExState?.sets.orEmpty().size), colors, Modifier.weight(1f))
                if (editing) Row(
                    Modifier.heightIn(min = 32.dp).redesignButton(CircleShape, onClick = closeEditor).padding(start = 10.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HeaderNote(stringResource(Res.string.collapse), colors)
                    Icon(Icons.Rounded.ExpandMore, contentDescription = null, tint = colors.onVariant, modifier = Modifier.size(20.dp))
                } else HeaderNote(stringResource(Res.string.live_card_exercise_of, exerciseIndex + 1, state.exercises.size), colors)
            }
        }
        HubMorph(
            expansion, compact = 56.dp,
            main = {
                Column {
                    SetValues(currentExState, set, index, tapped, editing, state, viewModel, expansion) { ui.isEditingValues = true }
                    AnimatedVisibility(
                        visible = editing,
                        enter = expandVertically(WorkoutMotion.spatial()) + fadeIn(WorkoutMotion.effects()),
                        exit = shrinkVertically(WorkoutMotion.spatial()) + fadeOut(WorkoutMotion.effects())
                    ) { if (editor != null) SetExtras(editor, currentExState, state, ui, viewModel, plateExercises, colors) }
                    if (!editing) HubSlot(expansion = expansion, from = 0.45f, to = 0.7f, gap = 10.dp) {
                        ActiveSetPlateChip(currentExState, set, state, plateExercises) { ui.showPlateSheet = true }
                    }
                }
            },
            action = {
                if (tapped) HubMainButton(stringResource(Res.string.done), Icons.Rounded.Check, colors, expansion, onClick = closeEditor)
                else HubMainButton(
                    stringResource(Res.string.next_set_done), Icons.Rounded.Check, colors, expansion, Modifier.guideAnchor(GuideTip.WorkoutSetDone)
                ) {
                    // How many reps a set to failure had is known only now
                    if (set.isAmrap && !editing) ui.isEditingValues = true
                    else {
                        log()
                        ui.isEditingValues = false
                    }
                }
            }
        )
    }
}

@Composable
private fun HeaderNote(text: String, colors: RedesignColors) =
    Text(text, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant, maxLines = 1)

/** The values of a set, as two tiles; [editing], two wheels that change the active set or the one [tapped] in the list. */
@Composable
private fun SetValues(
    exercise: WorkoutExerciseState?,
    set: WorkoutSetState,
    index: Int,
    tapped: Boolean,
    editing: Boolean,
    state: WorkoutState,
    viewModel: WorkoutModel,
    expansion: () -> Float,
    onOpen: () -> Unit
) {
    val at = state.currentExerciseIndex
    val onWeight: (Float) -> Unit = { if (tapped) viewModel.editSetWeight(at, index, it) else viewModel.updateSetWeight(at, index, it) }
    val onReps: (Int) -> Unit = { if (tapped) viewModel.editSetReps(at, index, it) else viewModel.updateSetReps(at, index, it) }
    val onSeconds: (Int) -> Unit = { if (tapped) viewModel.editSetSeconds(at, index, it) else viewModel.updateSetTimeSeconds(at, index, it) }
    val modifier = Modifier.guideAnchor(GuideTip.WorkoutSetValues, enabled = !editing)
    when {
        exercise?.isTimeAndReps == true -> TimeRepsInput(
            set.timeSeconds ?: exercise.timeTargetSeconds ?: TimeAndReps.DEFAULT_SECONDS, set.reps, onSeconds, onReps, modifier, editing, onOpen, expansion
        )
        exercise?.isTimeAndWeight == true -> WeightTimeInput(
            set.weight, set.timeSeconds ?: exercise.timeTargetSeconds ?: 45, onWeight, onSeconds, modifier, state.weightUnit, editing, onOpen, expansion
        )
        else -> WeightRepsInput(
            set.weight, set.reps, onWeight, onReps, modifier, state.weightUnit, editing, onOpen, expansion,
            repsText = if (set.isAmrap && !set.isCompleted) stringResource(Res.string.max_label) else null
        )
    }
}

/** What comes under the wheels of a set being edited: its goal, its load, how it felt and how it was really done. */
@Composable
private fun SetExtras(
    editor: EditorTarget,
    exercise: WorkoutExerciseState?,
    state: WorkoutState,
    ui: WorkoutScreenUiState,
    viewModel: WorkoutModel,
    plateExercises: Map<Int, Float?>,
    colors: RedesignColors
) {
    val (set, index, tapped) = editor
    val at = state.currentExerciseIndex
    Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (exercise?.isTimed != true) {
            val goal = listOfNotNull(
                if (set.isAmrap && !tapped) stringResource(Res.string.amrap_enter_reps) else null,
                if (!tapped) set.repsRange?.let { stringResource(Res.string.reps_goal, it.text) } else null
            )
            if (goal.isNotEmpty()) Text(
                goal.joinToString(" · "), Modifier.fillMaxWidth(), fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold,
                color = colors.onVariant, textAlign = TextAlign.Center
            )
            if (!tapped && state.plateCalculatorEnabled && exercise != null) {
                val id = exercise.exercise.id
                if (id in plateExercises) PlateChip(set.weight, plateExercises[id], state.weightUnit, state.availablePlates, { ui.showPlateSheet = true })
                else PlateCalculatorEnableChip(onClick = {
                    viewModel.setPlateCalculator(id, true, null)
                    ui.showPlateSheet = true
                })
            }
            SetPercentChip(exercise, set) { ui.loadSheetFor = at to set.prescription?.blockIndex }
        }
        RpeInput(state, set.rpe) { if (tapped) viewModel.editSetRpe(at, index, it) else viewModel.updateSetRpe(at, index, it) }
        if (exercise?.isTimed != true && state.setPerformanceEnabled) {
            SetExtrasRow(
                assisted = set.assistedReps,
                partial = set.partialReps,
                onAssistedChange = { viewModel.updateSetAssistedReps(at, index, it) },
                onPartialChange = { viewModel.updateSetPartialReps(at, index, it) },
                onEditTechnique = if (set.prescription?.techniques.isNullOrEmpty()) null else ({ ui.techniqueDialogFor = at to index }),
                techniqueChanged = set.performedTechniques != null
            )
            // A set already done can still be finished after a short pause
            if (tapped && set.isCompleted && !set.isEmom) MiniSetOfferButton(missing = 0, onClick = {
                ui.editingSetIndex = null
                viewModel.startMiniSet(at, index)
            })
        }
    }
}
