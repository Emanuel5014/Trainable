package com.emanuel5014.trainable.ui.screens.workout

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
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
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.domain.exercise.DurationDigits
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.cardio_free_form
import com.emanuel5014.trainable.sharedui.resources.cardio_mark_completed
import com.emanuel5014.trainable.sharedui.resources.cardio_min_format
import com.emanuel5014.trainable.sharedui.resources.cardio_set_note
import com.emanuel5014.trainable.sharedui.resources.cardio_stop_save
import com.emanuel5014.trainable.sharedui.resources.cardio_target_label
import com.emanuel5014.trainable.sharedui.resources.cardio_timer_paused
import com.emanuel5014.trainable.sharedui.resources.cardio_timer_ready
import com.emanuel5014.trainable.sharedui.resources.cardio_timer_running
import com.emanuel5014.trainable.sharedui.resources.rpe_prompt
import com.emanuel5014.trainable.sharedui.resources.set_number
import com.emanuel5014.trainable.sharedui.resources.start
import com.emanuel5014.trainable.ui.components.LocalPrescriptionText
import com.emanuel5014.trainable.ui.components.RestRing
import com.emanuel5014.trainable.ui.components.distanceTargetText
import com.emanuel5014.trainable.ui.components.distanceValueText
import com.emanuel5014.trainable.ui.redesign.NoteText
import com.emanuel5014.trainable.ui.redesign.NoteWindow
import com.emanuel5014.trainable.ui.redesign.PillOrigin
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SmallBadge
import com.emanuel5014.trainable.ui.redesign.redesignButton
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.redesign.themedControl
import com.emanuel5014.trainable.ui.screens.onboarding.rememberReduceMotion
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.merge
import org.jetbrains.compose.resources.stringResource

/**
 * The screen of a cardio exercise: its name and targets, its sets in a line, the ring with the button that starts and
 * pauses the timer, and under it the time with what can be done with it. While the timer is on the bottom hub is away.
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
    /** Over the hub, and without it. */
    bottomPadding: Dp,
    alonePadding: Dp
) {
    val colors = rememberRedesignColors()
    val haptic = LocalHapticFeedback.current
    val buzz = { if (state.hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
    val name = ExerciseTranslations.translate(exerciseState.exercise.nome, languageCode)
    val sets = exerciseState.cardioSets
    var openedSet by remember(exerciseState.exercise.id) { mutableStateOf<Int?>(null) }
    openedSet?.let { index ->
        val set = sets.getOrNull(index)
        if (set == null) openedSet = null
        else CardioSetSheet(
            exerciseState, set, languageCode, state, onDismiss = { openedSet = null },
            onSave = { viewModel.editCardioSet(exerciseIndex, index, it.seconds, it.distanceKm, it.note, it.rpe) },
            onNote = { viewModel.updateCardioSetNote(exerciseIndex, index, it) },
            // Not the only one, nor the one on the timer
            onDelete = if (sets.size > 1 && !(index == exerciseState.activeCardioSetIndex && state.cardioOnTimer)) {
                { viewModel.removeCardioSet(exerciseIndex, index) }
            } else null
        )
    }
    // The set the note button and the note line are about: the one to do now, or the last one once all are done
    val noteIndex = exerciseState.activeCardioSetIndex.takeIf { it >= 0 } ?: sets.lastIndex
    val noteSet = sets.getOrNull(noteIndex)
    val noted = !noteSet?.note.isNullOrBlank()
    val noteOrigin = remember(exerciseState.exercise.id) { PillOrigin() }
    if (noteSet != null) NoteWindow(
        noteOrigin, noteSet.note.orEmpty(), { viewModel.updateCardioSetNote(exerciseIndex, noteIndex, it) }, stringResource(Res.string.cardio_set_note),
        stringResource(Res.string.set_number, noteSet.setNumber) + " · " + name, colors
    ) { Icon(CardioNoteIcon, contentDescription = null, tint = colors.themedControl().ink, modifier = Modifier.size(22.dp)) }

    val still = rememberReduceMotion()
    val alone by animateFloatAsState(
        if (state.cardioOnTimer && !exerciseState.isCardioCompleted) 1f else 0f,
        if (still) snap() else tween(RedesignMotion.PAGE, easing = RedesignMotion.Smooth), label = "cardioAlone"
    )
    val below = lerp(bottomPadding, alonePadding, alone)
    BoxWithConstraints(Modifier.fillMaxSize().padding(top = 2.dp, bottom = below)) {
        // The time grows when the hub leaves, where the screen is tall enough for it and the button under it
        val clockSize = lerp(46f, if (maxHeight + below - alonePadding < 580.dp) 46f else 58f, alone)
        TimerStage(
            viewport = maxHeight, ringSizes = 104.dp..264.dp,
            above = {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    val next = state.exercises.getOrNull(exerciseIndex + 1)?.exercise?.nome?.let { ExerciseTranslations.translate(it, languageCode) }
                    ExerciseName(name, next, colors, Modifier.fillMaxWidth().padding(start = Redesign.Margin)) { viewModel.nextExercise() }
                    Row(
                        Modifier.fillMaxWidth().turning(1).padding(horizontal = Redesign.Margin), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CardioPlan(exerciseState, colors, Modifier.weight(1f))
                        ExerciseTools(exerciseState, exerciseIndex, state, ui, viewModel, onOpenDetail, noteOrigin, noted)
                    }
                    Column(Modifier.turning(2)) {
                        CardioSetChips(exerciseState, workoutColors(), onOpen = { openedSet = it }, onAdd = {
                            buzz()
                            viewModel.addCardioSet(exerciseIndex)
                        })
                        // Right after a set is done, until the next one starts, how hard it felt is asked: the set opens to say it
                        val justDone = sets.indexOfLast { it.isCompleted }.takeIf { state.rpeEnabled && it >= 0 && !state.cardioOnTimer }
                        AnimatedVisibility(
                            noted || justDone != null,
                            enter = expandVertically(tween(RedesignMotion.PAGE, easing = RedesignMotion.Smooth)) + fadeIn(tween(RedesignMotion.PAGE, easing = RedesignMotion.Fade)),
                            exit = shrinkVertically(tween(RedesignMotion.PAGE, easing = RedesignMotion.Smooth)) + fadeOut(tween(RedesignMotion.CLOSE))
                        ) {
                            Row(
                                Modifier.padding(start = Redesign.Margin, end = Redesign.Margin, top = 10.dp), verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // As they were, while they go
                                val asked = remember { arrayOfNulls<CardioSetState>(1) }
                                if (justDone != null) asked[0] = sets[justDone]
                                val note = remember { arrayOf("") }
                                if (noted) note[0] = noteSet?.note.orEmpty()
                                if (note[0].isNotEmpty() && (noted || justDone == null)) NoteText(
                                    note[0], colors, Modifier.weight(1f, fill = false).redesignPress(role = Role.Button, onClick = noteOrigin::start),
                                    maxLines = if (justDone != null) 1 else 2
                                )
                                asked[0]?.takeIf { justDone != null || !noted }?.let { RpePrompt(it, state, short = noted, colors) { openedSet = justDone } }
                            }
                        }
                    }
                }
            },
            ring = { size ->
                if (exerciseState.isCardioCompleted) CardioResult(exerciseState, size, colors)
                else {
                    val target = exerciseState.cardioDurataTargetSeconds?.takeIf { it > 0 }
                    val seconds = exerciseState.cardioSeconds(state)
                    // Without a time to reach the ring goes round once a minute
                    RestRing(if (target != null) seconds.toFloat() / target else (seconds % 60) / 60f, size, colors, moving = state.cardioTimerRunning) {
                        TimerToggle(state.cardioTimerRunning, size = size * ToggleShare, colors = colors, onToggle = {
                            buzz()
                            if (state.cardioTimerRunning) viewModel.pauseCardioTimer() else viewModel.startCardioTimer()
                        })
                    }
                }
            },
            clock = { scale -> if (!exerciseState.isCardioCompleted) CardioTime(exerciseState, state, clockSize * scale, colors) },
            under = {
                if (exerciseState.isCardioCompleted) CardioTotals(exerciseState, colors)
                else CardioEnd(state) { ui.showCardioDoneSheet = true }
            }
        )
    }
}

/** "How hard was it?" on the set just done; once said, what was said. */
@Composable
private fun RpePrompt(set: CardioSetState, state: WorkoutState, short: Boolean, colors: RedesignColors, onClick: () -> Unit) = Row(
    Modifier.redesignButton(CircleShape, colors.track, onClick = onClick).heightIn(min = 34.dp).padding(horizontal = 12.dp),
    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)
) {
    Icon(Icons.Rounded.Speed, contentDescription = null, tint = colors.on, modifier = Modifier.size(16.dp))
    Text(
        listOfNotNull(
            if (short) null else stringResource(Res.string.set_number, set.setNumber),
            set.rpe?.let { LocalPrescriptionText.current.rpeBadge(it, state.rpeScale) } ?: stringResource(Res.string.rpe_prompt)
        ).joinToString(" · "), fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold, color = colors.on, maxLines = 1
    )
}

/** How much of the ring its button takes. */
private const val ToggleShare = 0.5f

/** The time of the set to do now: the timer's while it is on it. */
private fun WorkoutExerciseState.cardioSeconds(state: WorkoutState): Int = if (state.cardioOnTimer) state.cardioTimerSeconds else cardioElapsedSeconds

/** Under the ring: the time, and what the timer is doing. */
@Composable
private fun CardioTime(exercise: WorkoutExerciseState, state: WorkoutState, clockSize: Float, colors: RedesignColors) =
    Column(Modifier.fillMaxWidth().padding(horizontal = Redesign.Margin), horizontalAlignment = Alignment.CenterHorizontally) {
        val seconds = exercise.cardioSeconds(state)
        val ink by animateColorAsState(if (state.cardioTimerPaused) colors.onVariant else colors.on, tween(RedesignMotion.OPEN), label = "cardioClock")
        val quiet by animateColorAsState(if (state.cardioTimerRunning) colors.accent else colors.onVariant, tween(RedesignMotion.OPEN), label = "cardioWord")
        StageClock(seconds, clockSize, ink, colors)
        StageWord(
            stringResource(
                when {
                    state.cardioTimerRunning -> Res.string.cardio_timer_running
                    state.cardioTimerPaused -> Res.string.cardio_timer_paused
                    else -> Res.string.cardio_timer_ready
                }
            ), quiet, colors
        )
    }

/**
 * Under the time: the button that marks the set done without the timer or, paused, that stops it and saves. It keeps its
 * room while the time runs, so nothing moves when it starts or pauses.
 */
@Composable
private fun CardioEnd(state: WorkoutState, onEnd: () -> Unit) {
    val colors = rememberRedesignColors()
    Box(Modifier.padding(horizontal = Redesign.Margin).padding(top = 14.dp, bottom = 4.dp).height(48.dp), contentAlignment = Alignment.Center) {
        Ending(!state.cardioOnTimer) {
            SheetButton(stringResource(Res.string.cardio_mark_completed), colors, Modifier.widthIn(min = 220.dp), Icons.Rounded.Check, height = 48.dp, onClick = onEnd)
        }
        Ending(state.cardioTimerPaused) {
            SheetButton(
                stringResource(Res.string.cardio_stop_save), colors, Modifier.widthIn(min = 220.dp), Icons.Rounded.Stop, danger = true, height = 48.dp, onClick = onEnd
            )
        }
    }
}

@Composable
private fun Ending(visible: Boolean, content: @Composable () -> Unit) = AnimatedVisibility(
    visible, enter = fadeIn(tween(RedesignMotion.BACK, easing = RedesignMotion.Fade)) + scaleIn(tween(RedesignMotion.BACK, easing = RedesignMotion.Open), 0.9f),
    exit = fadeOut(tween(RedesignMotion.CLOSE)) + scaleOut(tween(RedesignMotion.CLOSE), 0.94f)
) { content() }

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

/** The ring once every set is done: how much of the targets was done, and a thumb for them where the button was. */
@Composable
private fun CardioResult(exercise: WorkoutExerciseState, size: Dp, colors: RedesignColors) {
    val goal = CardioGoal(exercise)
    val missed = goal.hasTarget && !goal.achieved
    RestRing(goal.progress, size, colors, moving = false) {
        TimerDisc(turning = true, size * ToggleShare, colors, body = if (missed) colors.track else colors.action) {
            Icon(
                if (!goal.hasTarget) Icons.Rounded.Check else if (missed) Icons.Rounded.ThumbDown else Icons.Rounded.ThumbUp, contentDescription = null,
                tint = if (missed) colors.onVariant else colors.onAction, modifier = Modifier.size(size * ToggleShare * 0.42f)
            )
        }
    }
}

/** Under the ring of a finished exercise: the whole time and distance, and the targets. */
@Composable
private fun CardioTotals(exercise: WorkoutExerciseState, colors: RedesignColors) = Column(
    Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)
) {
    val goal = CardioGoal(exercise)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        StageClock(goal.elapsed, 46f, colors.on, colors)
        if (goal.totalKm > 0f) Text(
            distanceValueText(goal.totalKm), fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight(650), color = colors.onVariant, maxLines = 1
        )
    }
    CardioTargets(exercise, colors)
}

/** Each target of a finished exercise, reached or not. */
@Composable
private fun CardioTargets(exercise: WorkoutExerciseState, colors: RedesignColors) {
    val goal = CardioGoal(exercise)
    if (!goal.hasTarget) return
    // Each set has its target, while the time over it is the one of all of them
    val times = if (exercise.cardioSets.size > 1) "${exercise.cardioSets.size} × " else ""
    FlowRow(
        Modifier.padding(horizontal = Redesign.Margin), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        goal.durationMet?.let { Target(times + DurationDigits.format(exercise.cardioDurataTargetSeconds ?: 0), it, colors) }
        goal.distanceMet?.let { Target(times + distanceTargetText(exercise.cardioDistanzaTargetKm ?: 0f), it, colors) }
    }
}

@Composable
private fun Target(text: String, met: Boolean, colors: RedesignColors) = SmallBadge(
    stringResource(Res.string.cardio_target_label) + " " + text, colors, strong = met, icon = if (met) Icons.Rounded.Check else Icons.Rounded.Close
)
