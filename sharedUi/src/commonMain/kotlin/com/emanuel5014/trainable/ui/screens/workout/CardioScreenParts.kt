package com.emanuel5014.trainable.ui.screens.workout

import androidx.compose.foundation.shape.RoundedCornerShape
import com.emanuel5014.trainable.ui.components.SetCardRadius
import com.emanuel5014.trainable.ui.redesign.redesignSurface
import com.emanuel5014.trainable.ui.redesign.LocalCardGlass
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.domain.exercise.DurationDigits
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.cardio_add_set
import com.emanuel5014.trainable.sharedui.resources.cardio_free_form
import com.emanuel5014.trainable.sharedui.resources.cardio_min_format
import com.emanuel5014.trainable.sharedui.resources.cardio_target_label
import com.emanuel5014.trainable.sharedui.resources.cardio_timer_paused
import com.emanuel5014.trainable.sharedui.resources.cardio_timer_ready
import com.emanuel5014.trainable.sharedui.resources.cardio_timer_running
import com.emanuel5014.trainable.sharedui.resources.dashboard_live_of_total
import com.emanuel5014.trainable.sharedui.resources.emom_action_pause
import com.emanuel5014.trainable.sharedui.resources.set_number
import com.emanuel5014.trainable.sharedui.resources.start
import com.emanuel5014.trainable.ui.components.GroupPosition
import com.emanuel5014.trainable.ui.components.SetLogRow
import com.emanuel5014.trainable.ui.components.distanceTargetText
import com.emanuel5014.trainable.ui.components.distanceValueText
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.SheetLabel
import com.emanuel5014.trainable.ui.redesign.SmallBadge
import com.emanuel5014.trainable.ui.redesign.TimerRing
import com.emanuel5014.trainable.ui.redesign.pressShrink
import com.emanuel5014.trainable.ui.redesign.redesignClick
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.redesign.rememberRedesignPress
import com.emanuel5014.trainable.ui.util.uppercaseUi
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.merge
import org.jetbrains.compose.resources.stringResource

/**
 * The screen of a cardio exercise: its name and targets, a row for each set, and the ring of the set on the timer, or,
 * once all are done, how they went against the targets. The bottom hub starts and pauses the timer.
 */
@Composable
fun CardioExerciseContent(
    exerciseIndex: Int,
    exerciseState: WorkoutExerciseState,
    languageCode: String,
    state: WorkoutState,
    ui: WorkoutScreenUiState,
    viewModel: WorkoutModel,
    onOpenDetail: (Int) -> Unit,
    bottomPadding: Dp
) {
    val colors = rememberRedesignColors()
    val haptic = LocalHapticFeedback.current
    val buzz = { if (state.hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
    val name = ExerciseTranslations.translate(exerciseState.exercise.nome, languageCode)
    val onTimer = state.cardioTimerRunning || state.cardioTimerPaused
    var openedSet by remember(exerciseState.exercise.id) { mutableStateOf<Int?>(null) }
    openedSet?.let { index ->
        val set = exerciseState.cardioSets.getOrNull(index)
        if (set == null) openedSet = null
        else CardioSetSheet(
            exerciseState, set, languageCode, state, onDismiss = { openedSet = null },
            onSave = { viewModel.editCardioSet(exerciseIndex, index, it.seconds, it.distanceKm, it.note, it.rpe) },
            onNote = { viewModel.updateCardioSetNote(exerciseIndex, index, it) },
            // Not the only one, nor the one on the timer
            onDelete = if (exerciseState.cardioSets.size > 1 && !(index == exerciseState.activeCardioSetIndex && onTimer)) {
                { viewModel.removeCardioSet(exerciseIndex, index) }
            } else null
        )
    }

    BoxWithConstraints(Modifier.fillMaxSize().padding(top = 2.dp, bottom = bottomPadding)) {
        TimerStage(
            viewport = maxHeight, ringSizes = 156.dp..224.dp,
            above = {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    val next = state.exercises.getOrNull(exerciseIndex + 1)?.exercise?.nome?.let { ExerciseTranslations.translate(it, languageCode) }
                    ExerciseName(name, next, colors, Modifier.fillMaxWidth().padding(start = Redesign.Margin)) { viewModel.nextExercise() }
                    Row(
                        Modifier.fillMaxWidth().turning(1).padding(horizontal = Redesign.Margin), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CardioPlan(exerciseState, colors, Modifier.weight(1f))
                        ExerciseTools(exerciseState, exerciseIndex, state, ui, viewModel, onOpenDetail)
                    }
                    Column(Modifier.turning(2), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    CardioSets(
                        exerciseState, state, colors,
                        onOpen = { openedSet = it },
                        onNote = { index, note -> viewModel.updateCardioSetNote(exerciseIndex, index, note) },
                        onDone = {
                            buzz()
                            if (state.cardioTimerRunning) viewModel.pauseCardioTimer()
                            ui.showCardioDoneSheet = true
                        },
                        onAdd = {
                            buzz()
                            viewModel.addCardioSet(exerciseIndex)
                        }
                    )
                    // Right after a set is done, until the next one starts, how hard it felt is asked under the sets
                    val justDone = exerciseState.cardioSets.indexOfLast { it.isCompleted }
                    if (state.rpeEnabled && justDone >= 0 && !onTimer) Column(
                        Modifier.padding(horizontal = Redesign.Margin), verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SheetLabel(stringResource(Res.string.set_number, exerciseState.cardioSets[justDone].setNumber), colors)
                        RpeInput(state, exerciseState.cardioSets[justDone].rpe) { viewModel.updateCardioSetRpe(exerciseIndex, justDone, it) }
                    }
                    }
                }
            },
            ring = { size ->
                if (exerciseState.isCardioCompleted) CardioResult(exerciseState, size, colors)
                else CardioClock(exerciseState, state, size, colors) {
                    buzz()
                    if (state.cardioTimerRunning) viewModel.pauseCardioTimer() else viewModel.startCardioTimer()
                }
            },
            under = { if (exerciseState.isCardioCompleted) CardioTargets(exerciseState, colors) }
        )
    }
}

/** "20 min", "12:30" or "5 km": what each set aims for; null when it is free. */
@Composable
private fun WorkoutExerciseState.cardioTargetText(): String? {
    val time = cardioDurataTargetSeconds?.takeIf { it > 0 }?.let {
        if (it % 60 == 0) stringResource(Res.string.cardio_min_format, it / 60) else workoutTime(it / 60, it % 60)
    }
    val distance = cardioDistanzaTargetKm?.takeIf { it > 0f }?.let { distanceTargetText(it) }
    return listOfNotNull(time, distance).joinToString(" · ").ifEmpty { null }
}

/** How much the exercise asks for, large: "2 × 20 min". */
@Composable
private fun CardioPlan(exercise: WorkoutExerciseState, colors: RedesignColors, modifier: Modifier) {
    val target = exercise.cardioTargetText() ?: stringResource(Res.string.cardio_free_form)
    val count = exercise.cardioSets.size
    BasicText(
        smallUnitAtEnd(if (count > 1) "$count × $target" else target, 0.55f, colors),
        style = LocalTextStyle.current.merge(fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.6).sp, color = colors.on),
        autoSize = TextAutoSize.StepBased(minFontSize = 16.sp, maxFontSize = 30.sp, stepSize = 2.sp), maxLines = 1, modifier = modifier.heightIn(max = 40.dp)
    )
}

/** The unit a value ends with, smaller and quiet. */
private fun smallUnitAtEnd(value: String, scale: Float, colors: RedesignColors): AnnotatedString = buildAnnotatedString {
    append(value)
    val at = value.lastIndexOf(' ')
    if (at > 0 && value.drop(at + 1).none { it.isDigit() }) addStyle(SpanStyle(fontSize = scale.em, letterSpacing = 0.em, color = colors.onVariant), at, value.length)
}

/** The sets of the exercise in one card, and the button that adds one. */
@Composable
private fun CardioSets(
    exercise: WorkoutExerciseState,
    state: WorkoutState,
    colors: RedesignColors,
    onOpen: (Int) -> Unit,
    onNote: (Int, String) -> Unit,
    onDone: () -> Unit,
    onAdd: () -> Unit
) = Column(Modifier.fillMaxWidth().padding(horizontal = Redesign.Margin), verticalArrangement = Arrangement.spacedBy(10.dp)) {
    val target = exercise.cardioTargetText() ?: stringResource(Res.string.cardio_free_form)
    val page = workoutColors()
    val frosted = LocalCardGlass.current != null
    Column(if (frosted) Modifier.redesignSurface(RoundedCornerShape(SetCardRadius), page.cardMid) else Modifier) {
        exercise.cardioSets.forEachIndexed { index, set ->
            val active = index == exercise.activeCardioSetIndex
            val done = listOfNotNull(DurationDigits.format(set.elapsedSeconds), set.distanceKm.takeIf { it > 0f }?.let { distanceValueText(it) }).joinToString(" · ")
            val value = if (set.isCompleted) done else target
            SetLogRow(
                onCard = frosted,
                setNumber = set.setNumber, weight = 0f, reps = 0, note = set.note, isWarmup = false, isCompleted = set.isCompleted,
                onToggleComplete = { if (active) onDone() else onOpen(index) },
                onNoteChange = { onNote(index, it) },
                onLongClick = { onOpen(index) }, onEdit = { onOpen(index) },
                isActive = active,
                valueText = value, valueUnit = value.substringAfterLast(' ', ""),
                position = GroupPosition(index, exercise.cardioSets.size),
                previousDone = exercise.cardioSets.getOrNull(index - 1)?.isCompleted == true, nextLit = index + 1 == exercise.activeCardioSetIndex
            )
        }
    }
    if (!state.cardioTimerRunning) ListButton(
        Icons.Rounded.Add, stringResource(Res.string.cardio_add_set), page, Modifier.fillMaxWidth(), onClick = onAdd
    )
}

/** The ring of the set on the timer, its time in the middle; a tap starts it and pauses it. */
@Composable
private fun CardioClock(exercise: WorkoutExerciseState, state: WorkoutState, size: Dp, colors: RedesignColors, onToggle: () -> Unit) {
    val target = exercise.cardioDurataTargetSeconds?.takeIf { it > 0 }
    val onTimer = state.cardioTimerRunning || state.cardioTimerPaused
    val seconds = if (onTimer) state.cardioTimerSeconds else exercise.cardioElapsedSeconds
    // Without a time to reach the ring goes round once a minute
    val progress = if (target != null) seconds.toFloat() / target else (seconds % 60) / 60f
    val word = when {
        target != null && !state.cardioTimerPaused -> stringResource(Res.string.dashboard_live_of_total, DurationDigits.format(target))
            .let { if (colors.material) it else it.uppercaseUi() }
        state.cardioTimerRunning -> stringResource(Res.string.cardio_timer_running)
        state.cardioTimerPaused -> stringResource(Res.string.cardio_timer_paused)
        else -> stringResource(Res.string.cardio_timer_ready)
    }
    val label = stringResource(if (state.cardioTimerRunning) Res.string.emom_action_pause else Res.string.start)
    val ink by animateColorAsState(if (state.cardioTimerPaused) colors.onVariant else colors.on, tween(RedesignMotion.OPEN), label = "cardioClock")
    val press = rememberRedesignPress()
    TimerRing(
        progress, size, size * 0.04f, colors, Modifier.pressShrink(press).redesignClick(press, Role.Button, onClickLabel = label, onClick = onToggle),
        moving = state.cardioTimerRunning
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            StageClock(seconds, size.value * if (seconds >= 3600) 0.2f else 0.27f, ink, colors)
            StageWord(word, colors.onVariant, colors)
        }
    }
}

/** Where a finished cardio exercise stands against its targets (several sets add up, and each one has to reach them). */
class CardioGoal(exerciseState: WorkoutExerciseState) {
    val elapsed = exerciseState.cardioTotalSeconds
    val totalKm = exerciseState.cardioTotalKm
    /** Null without a target. */
    val durationMet = exerciseState.cardioDurataTargetSeconds?.takeIf { it > 0 }?.let { target -> exerciseState.cardioSets.all { it.elapsedSeconds >= target } }
    val distanceMet = exerciseState.cardioDistanzaTargetKm?.takeIf { it > 0f }?.let { target -> exerciseState.cardioSets.all { it.distanceKm >= target } }
    val hasTarget = durationMet != null || distanceMet != null
    val achieved = durationMet == true || distanceMet == true
    val progress = exerciseState.cardioDurataTargetSeconds?.takeIf { it > 0 }?.let { target ->
        (elapsed.toFloat() / (target.toFloat() * exerciseState.cardioSets.size)).coerceIn(0f, 1f)
    } ?: 1f
}

/** The ring once every set is done: the total time and distance, and a thumb for the targets. */
@Composable
private fun CardioResult(exercise: WorkoutExerciseState, size: Dp, colors: RedesignColors) {
    val goal = CardioGoal(exercise)
    TimerRing(goal.progress, size, size * 0.04f, colors, moving = false) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (goal.hasTarget) Icon(
                if (goal.achieved) Icons.Rounded.ThumbUp else Icons.Rounded.ThumbDown, contentDescription = null,
                tint = if (goal.achieved) colors.accent else colors.onVariant, modifier = Modifier.size(size * 0.14f)
            )
            StageClock(goal.elapsed, size.value * if (goal.elapsed >= 3600) 0.19f else 0.24f, colors.on, colors)
            if (goal.totalKm > 0f) Text(
                distanceValueText(goal.totalKm), fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight(650), color = colors.onVariant, maxLines = 1
            )
        }
    }
}

/** Each target of a finished exercise, reached or not. */
@Composable
private fun CardioTargets(exercise: WorkoutExerciseState, colors: RedesignColors) {
    val goal = CardioGoal(exercise)
    if (!goal.hasTarget) return
    FlowRow(
        Modifier.padding(horizontal = Redesign.Margin), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        goal.durationMet?.let { Target(DurationDigits.format(exercise.cardioDurataTargetSeconds ?: 0), it, colors) }
        goal.distanceMet?.let { Target(distanceTargetText(exercise.cardioDistanzaTargetKm ?: 0f), it, colors) }
    }
}

@Composable
private fun Target(text: String, met: Boolean, colors: RedesignColors) = SmallBadge(
    stringResource(Res.string.cardio_target_label) + " " + text, colors, strong = met, icon = if (met) Icons.Rounded.Check else Icons.Rounded.Close
)
