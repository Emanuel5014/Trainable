package com.emanuel5014.trainable.ui.screens.workout

import com.emanuel5014.trainable.ui.redesign.pageSides
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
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
import com.emanuel5014.trainable.ui.components.HubAction
import com.emanuel5014.trainable.ui.components.HubMorph
import com.emanuel5014.trainable.ui.components.HubPanel
import com.emanuel5014.trainable.ui.components.HubSheetState
import com.emanuel5014.trainable.ui.components.HubSlot
import com.emanuel5014.trainable.ui.components.HubSwap
import com.emanuel5014.trainable.ui.components.HubColumn
import com.emanuel5014.trainable.ui.components.LocalHubColumn
import com.emanuel5014.trainable.ui.components.LocalHubStage
import com.emanuel5014.trainable.ui.components.PlateCalculatorEnableChip
import com.emanuel5014.trainable.ui.components.PlateChip
import com.emanuel5014.trainable.ui.components.RestTimerSection
import com.emanuel5014.trainable.ui.components.TimeRepsInput
import com.emanuel5014.trainable.ui.components.TimerCard
import com.emanuel5014.trainable.ui.components.TimerSteps
import com.emanuel5014.trainable.ui.components.WeightRepsInput
import com.emanuel5014.trainable.ui.components.WeightTimeInput
import com.emanuel5014.trainable.ui.components.motion.RollingText
import com.emanuel5014.trainable.ui.components.motion.WorkoutMotion
import com.emanuel5014.trainable.ui.components.restAction
import com.emanuel5014.trainable.ui.components.setValueText
import com.emanuel5014.trainable.ui.guide.GuideTip
import com.emanuel5014.trainable.ui.guide.guideAnchor
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.RollingEyebrow
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.benchFold
import com.emanuel5014.trainable.ui.redesign.redesignButton
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.merge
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
    plateExercises: Map<Int, Float?>,
    /** Where the hub is when it has a column of its own beside the sets, as padding of the page; null at the bottom of the screen. */
    column: PaddingValues? = null
) {
    val isCardioActive = currentExState?.isCardio == true
    val isEmomActive = currentExState != null && usesEmomClock(currentExState)
    // While the minute clock or the cardio timer is on, its screen has everything the lifter needs.
    val showBottomHub = !(isEmomActive && state.emomRun != null) &&
        (!isCardioActive || currentExState.isCardioCompleted || !state.cardioOnTimer)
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
        // Cardio and the EMOM clock start from their own screens: the hub only navigates
        isCardioActive && !isDone -> HubMode.Cardio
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

    // The set in the panel: the one to do now, or the one tapped in the list
    val tapped = hubMode == HubMode.EditingSet
    val editedIndex = ui.editingSetIndex ?: ui.lastEditedIndex
    val shownIndex = if (tapped) editedIndex else activeSetIndex
    val shownSet = if (tapped) currentExState?.sets?.getOrNull(editedIndex) else activeSet
    val action = when (hubMode) {
        HubMode.Resting -> restAction(restSteps, colors, viewModel::skipRestTimer)
        HubMode.EditingSet -> HubAction(stringResource(Res.string.done), Icons.Rounded.Check) { ui.editingSetIndex = null }
        HubMode.Logging, HubMode.Editing -> HubAction(
            stringResource(Res.string.next_set_done), Icons.Rounded.Check, modifier = Modifier.guideAnchor(GuideTip.WorkoutSetDone)
        ) {
            val set = shownSet ?: return@HubAction
            // How many reps a set to failure had is known only now
            if (set.isAmrap && hubMode != HubMode.Editing) ui.isEditingValues = true
            else {
                val at = state.currentExerciseIndex
                if (currentExState?.isTimed == true) {
                    viewModel.skipTimerAndLogSet(at, shownIndex, set.weight, set.timeSeconds ?: currentExState.timeTargetSeconds ?: 45)
                } else viewModel.toggleSetComplete(at, shownIndex)
                ui.isEditingValues = false
            }
        }
        HubMode.MiniSet, HubMode.Completed, HubMode.Emom, HubMode.Cardio -> null
    }
    // After the last exercise of a quick workout the next step is another exercise: adding is the main action and
    // finishing stays one quiet tap away
    val addFirst = hubMode == HubMode.Completed && state.isQuickWorkout && state.currentExerciseIndex == state.exercises.lastIndex

    /** What the hub shows in each mode, over its button. */
    val content: @Composable (expansion: () -> Float) -> Unit = { expansion ->
        HubSwap(hubKey) { mode ->
            when (mode) {
                HubMode.Cardio -> if (state.allowsExerciseChanges) HubSlot(expansion = expansion, from = 0.55f, to = 0.8f, gapBelow = 10.dp) {
                    SheetButton(
                        stringResource(Res.string.add_exercise), colors, Modifier.fillMaxWidth(), icon = Icons.Rounded.Add, height = 48.dp
                    ) { ui.showAddExerciseSheet = true }
                }
                HubMode.Emom -> {}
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
                        colors = colors, expansion = expansion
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
                HubMode.Logging, HubMode.Editing, HubMode.EditingSet -> {
                    // Once logged it leaves as it was, without turning into the next set on its way out
                    val here = hubMode == HubMode.Logging || hubMode == HubMode.Editing || hubMode == HubMode.EditingSet
                    val held = remember { arrayOfNulls<SetOnPanel>(1) }
                    if (here && shownSet != null) held[0] = SetOnPanel(currentExState, shownSet, shownIndex)
                    held[0]?.let { on -> SetPanel(
                        hubMode = hubMode, expansion = expansion, state = state, ui = ui, viewModel = viewModel, currentExState = on.exercise,
                        set = on.set, index = on.index, isResting = isResting, restSteps = restSteps, plateExercises = plateExercises, colors = colors
                    ) }
                }
                HubMode.MiniSet -> state.miniSet?.let { run ->
                    state.exercises.getOrNull(run.exerciseIndex)?.sets?.getOrNull(run.setIndex)?.let { set ->
                        MiniSetEntry(set.setNumber, set.partsText(), run.missing, onLog = { viewModel.logMiniSet(it) }, onEnd = { viewModel.endMiniSet() })
                    }
                }
                HubMode.Completed -> Column(Modifier.fillMaxWidth()) {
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
                }
            }
        }
    }

    if (column != null) return HubColumn(Modifier.fillMaxSize().padding(column)) { roomy ->
        // In a low column the rest is in one row, as on the strip: its buttons stay in sight
        val bench = benchFold != null
        val shown by animateFloatAsState(if (roomy || bench || hubMode != HubMode.Resting) 1f else 0f, tween(RedesignMotion.PAGE, easing = RedesignMotion.Smooth), label = "columnHub")
        // Always as tall, so that what is in the middle stays where it is when there is nothing to say
        Box(Modifier.fillMaxWidth().heightIn(min = 32.dp)) {
            if (hubKey == HubMode.Logging && shownSet != null) SetHeading(hubMode, shownSet, currentExState, state, ui, colors)
        }
        WarmupCard(state, viewModel, colors, steps)
        Spacer(Modifier.weight(1f))
        HubMorph({ shown }, action, colors, Modifier.padding(vertical = 10.dp)) { content({ shown }) }
        Spacer(Modifier.weight(1f))
        WorkoutNav(if (isDone && !isEmomActive && !addFirst) HubNavEmphasis.Filled else HubNavEmphasis.Tonal, state, viewModel, languageCode) { ui.showFinishDialog = true }
    }

    // On the strip the way to the next exercise is gone: once this one is done it waits over the panel until the rest ends.
    // It is drawn before the panel, which opens over it.
    val moveOn = if (showBottomHub && hubMode == HubMode.Resting && isDone && !isEmomActive) state.nextToDo() else null
    val stripHeight = remember { mutableIntStateOf(0) }
    if (hubSheet.atStrip) SideEffect { stripHeight.intValue = panelHeight }
    MoveOnPill(
        moveOn?.let { state.exercises[it].exercise.nome }, languageCode, { hubSheet.expansion }, colors,
        Modifier.align(Alignment.BottomEnd)
            .offset { IntOffset(0, -minOf(panelHeight, stripHeight.intValue.takeIf { it > 0 } ?: panelHeight) - 12.dp.roundToPx()) }
            .padding(pageSides())
            .padding(horizontal = 20.dp)
    ) { state.nextToDo()?.let(viewModel::goToExercise) }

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
        WarmupCard(state, viewModel, colors, steps)

        HubMorph(expansion, action, colors) { content(expansion) }

        // Always the same two buttons: they leave last as the hub shrinks, or stay on the strip when there is nothing else in it
        val alone by animateFloatAsState(
            if (hubMode == HubMode.Completed || hubMode == HubMode.Emom || hubMode == HubMode.Cardio) 1f else 0f, tween(RedesignMotion.PAGE, easing = RedesignMotion.Smooth), label = "navAlone"
        )
        AnimatedVisibility(
            hubMode == HubMode.Completed || isEmomActive || !isDone || isResting,
            enter = expandVertically(tween(RedesignMotion.PAGE, easing = RedesignMotion.Smooth)) + fadeIn(tween(RedesignMotion.PAGE, easing = RedesignMotion.Smooth)),
            exit = shrinkVertically(tween(RedesignMotion.PAGE, easing = RedesignMotion.Smooth)) + fadeOut(tween(RedesignMotion.CLOSE))
        ) {
            HubSlot(expansion = { maxOf(expansion(), alone) }, from = 0f, to = 0.35f, gap = 12.dp * (1f - alone)) {
                WorkoutNav(if (isDone && !isEmomActive && !addFirst) HubNavEmphasis.Filled else HubNavEmphasis.Tonal, state, viewModel, languageCode) { ui.showFinishDialog = true }
            }
        }
    }
}

private class SetOnPanel(val exercise: WorkoutExerciseState?, val set: WorkoutSetState, val index: Int)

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
    position = state.currentExerciseIndex,
    languageCode = languageCode,
    onPrevious = { viewModel.previousExercise() }, onNext = { viewModel.nextExercise() }, onFinish = onFinish
)

/** What the editor of the hub shows: the set, where it stands in the list, and whether it was tapped in the list. */
private data class EditorTarget(val set: WorkoutSetState, val index: Int, val tapped: Boolean)

/**
 * The set being worked on: where it stands and its values. When the lifter edits it, or taps
 * another set of the list, what else can be said of the set comes under its values.
 */
@Composable
private fun SetPanel(
    hubMode: HubMode,
    expansion: () -> Float,
    state: WorkoutState,
    ui: WorkoutScreenUiState,
    viewModel: WorkoutModel,
    currentExState: WorkoutExerciseState?,
    set: WorkoutSetState,
    index: Int,
    isResting: Boolean,
    restSteps: TimerSteps,
    plateExercises: Map<Int, Float?>,
    colors: RedesignColors
) {
    val editing = hubMode == HubMode.Editing || hubMode == HubMode.EditingSet
    val tapped = hubMode == HubMode.EditingSet
    val exerciseIndex = state.currentExerciseIndex

    // The editor keeps what it showed while it closes, so its values do not jump to those of the active set
    val lastEditor = remember { arrayOfNulls<EditorTarget>(1) }
    val editor = if (editing) EditorTarget(set, index, tapped).also { lastEditor[0] = it } else lastEditor[0]

    // A wheel left open belongs to the set it was opened for
    val stage = LocalHubStage.current
    LaunchedEffect(exerciseIndex, index, tapped) { stage?.close() }

    Column {
        // The rest has no room of its own while a set is edited: it goes on in one row
        AnimatedVisibility(editing && isResting) {
            TimerCard(
                stringResource(Res.string.live_card_rest), state.remainingRestSeconds, state.totalRestSeconds, restSteps,
                stringResource(Res.string.skip_rest), viewModel::skipRestTimer, colors, Modifier.padding(bottom = 10.dp)
            )
        }
        // In a column of its own it is at the top of the hub
        if (!LocalHubColumn.current) HubSlot(expansion = expansion, from = 0.6f, to = 0.95f, gapBelow = 10.dp) {
            SetHeading(hubMode, set, currentExState, state, ui, colors)
        }
        SetValues(currentExState, set, index, tapped, editing, state, viewModel, expansion)
        AnimatedVisibility(
            visible = editing,
            enter = expandVertically(WorkoutMotion.spatial()) + fadeIn(WorkoutMotion.effects()),
            exit = shrinkVertically(WorkoutMotion.spatial()) + fadeOut(WorkoutMotion.effects())
        ) { if (editor != null) SetExtras(editor, currentExState, state, ui, viewModel, plateExercises, colors) }
        if (!editing) HubSlot(expansion = expansion, from = 0.45f, to = 0.7f, gap = 10.dp) {
            ActiveSetPlateChip(currentExState, set, state, plateExercises) { ui.showPlateSheet = true }
        }
    }
}

/** Where the [set] stands among those of its exercise, and the exercise in the workout; the way out of its editor while it is open. */
@Composable
private fun SetHeading(hubMode: HubMode, set: WorkoutSetState, exercise: WorkoutExerciseState?, state: WorkoutState, ui: WorkoutScreenUiState, colors: RedesignColors) =
    Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        RollingEyebrow(stringResource(Res.string.live_card_set_of, set.setNumber, exercise?.sets.orEmpty().size), colors, Modifier.weight(1f))
        if (hubMode == HubMode.Editing || hubMode == HubMode.EditingSet) Row(
            Modifier.heightIn(min = 32.dp)
                .redesignButton(CircleShape, onClick = { if (hubMode == HubMode.EditingSet) ui.editingSetIndex = null else ui.isEditingValues = false })
                .padding(start = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HeaderNote(stringResource(Res.string.collapse), colors)
            Icon(Icons.Rounded.ExpandMore, contentDescription = null, tint = colors.onVariant, modifier = Modifier.size(20.dp))
        } else HeaderNote(stringResource(Res.string.live_card_exercise_of, state.currentExerciseIndex + 1, state.exercises.size), colors)
    }

/** The warm-up while it runs, over what the hub shows. */
@Composable
private fun ColumnScope.WarmupCard(state: WorkoutState, viewModel: WorkoutModel, colors: RedesignColors, steps: ((Int) -> Unit) -> TimerSteps) = AnimatedVisibility(
    visible = state.warmupTimerEnabled && state.warmupTimerRemaining > 0,
    enter = fadeIn(WorkoutMotion.effects()) + expandVertically(WorkoutMotion.spatial(), expandFrom = Alignment.Top),
    exit = fadeOut(WorkoutMotion.effects()) + shrinkVertically(WorkoutMotion.spatial(), shrinkTowards = Alignment.Top)
) {
    TimerCard(
        stringResource(Res.string.warmup_label), state.warmupTimerRemaining, state.warmupTimerTotalSeconds, steps(viewModel::adjustWarmupTime),
        stringResource(Res.string.cancel), viewModel::skipWarmupTimer, colors, Modifier.padding(bottom = 10.dp)
    )
}

@Composable
private fun HeaderNote(text: String, colors: RedesignColors) =
    RollingText(text, style = LocalTextStyle.current.merge(TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold)), color = colors.onVariant)

/** The values of a set, as two tiles that change the active set or the one [tapped] in the list. */
@Composable
private fun SetValues(
    exercise: WorkoutExerciseState?,
    set: WorkoutSetState,
    index: Int,
    tapped: Boolean,
    editing: Boolean,
    state: WorkoutState,
    viewModel: WorkoutModel,
    expansion: () -> Float
) {
    val at = state.currentExerciseIndex
    val onWeight: (Float) -> Unit = { if (tapped) viewModel.editSetWeight(at, index, it) else viewModel.updateSetWeight(at, index, it) }
    val onReps: (Int) -> Unit = { if (tapped) viewModel.editSetReps(at, index, it) else viewModel.updateSetReps(at, index, it) }
    val onSeconds: (Int) -> Unit = { if (tapped) viewModel.editSetSeconds(at, index, it) else viewModel.updateSetTimeSeconds(at, index, it) }
    val modifier = Modifier.guideAnchor(GuideTip.WorkoutSetValues, enabled = !editing)
    when {
        exercise?.isTimeAndReps == true -> TimeRepsInput(
            set.timeSeconds ?: exercise.timeTargetSeconds ?: TimeAndReps.DEFAULT_SECONDS, set.reps, onSeconds, onReps, modifier, expansion
        )
        exercise?.isTimeAndWeight == true -> WeightTimeInput(
            set.weight, set.timeSeconds ?: exercise.timeTargetSeconds ?: 45, onWeight, onSeconds, modifier, state.weightUnit, expansion
        )
        else -> WeightRepsInput(
            set.weight, set.reps, onWeight, onReps, modifier, state.weightUnit, expansion,
            repsText = if (set.isAmrap && !set.isCompleted) stringResource(Res.string.max_label) else null
        )
    }
}

/** What comes under the values of a set being edited: its goal, its load, how it felt and how it was really done. */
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
