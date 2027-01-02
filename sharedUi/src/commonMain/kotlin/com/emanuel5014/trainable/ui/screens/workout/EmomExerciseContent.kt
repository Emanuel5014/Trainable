package com.emanuel5014.trainable.ui.screens.workout

import com.emanuel5014.trainable.ui.util.uppercaseUi
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.domain.emom.EmomClock
import com.emanuel5014.trainable.domain.emom.EmomPhase
import com.emanuel5014.trainable.domain.prescription.IntensityType
import com.emanuel5014.trainable.domain.prescription.PrescriptionFormatter
import com.emanuel5014.trainable.domain.prescription.Technique
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.adjust_set_number
import com.emanuel5014.trainable.sharedui.resources.done
import com.emanuel5014.trainable.sharedui.resources.emom_done
import com.emanuel5014.trainable.sharedui.resources.emom_hint_idle
import com.emanuel5014.trainable.sharedui.resources.emom_hint_work
import com.emanuel5014.trainable.sharedui.resources.emom_label_first
import com.emanuel5014.trainable.sharedui.resources.emom_label_next
import com.emanuel5014.trainable.sharedui.resources.emom_label_now
import com.emanuel5014.trainable.sharedui.resources.emom_log_manually
import com.emanuel5014.trainable.sharedui.resources.emom_round_progress
import com.emanuel5014.trainable.sharedui.resources.emom_status_get_ready
import com.emanuel5014.trainable.sharedui.resources.emom_status_go
import com.emanuel5014.trainable.sharedui.resources.emom_status_paused
import com.emanuel5014.trainable.sharedui.resources.emom_status_ready
import com.emanuel5014.trainable.sharedui.resources.emom_status_rest
import com.emanuel5014.trainable.sharedui.resources.emom_status_work
import com.emanuel5014.trainable.sharedui.resources.emom_stop
import com.emanuel5014.trainable.sharedui.resources.emom_then
import com.emanuel5014.trainable.sharedui.resources.extra_badge
import com.emanuel5014.trainable.sharedui.resources.max_label
import com.emanuel5014.trainable.sharedui.resources.swap_exercise
import com.emanuel5014.trainable.sharedui.resources.technique_emom
import com.emanuel5014.trainable.ui.components.LocalPrescriptionText
import com.emanuel5014.trainable.ui.components.WeightRepsInput
import com.emanuel5014.trainable.ui.components.rememberPrescriptionLabels
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetRoundButton
import com.emanuel5014.trainable.ui.redesign.SheetTitle
import com.emanuel5014.trainable.ui.redesign.SmallBadge
import com.emanuel5014.trainable.ui.redesign.TimerRing
import com.emanuel5014.trainable.ui.redesign.ThemedCircleButton
import com.emanuel5014.trainable.ui.redesign.redesignSurface
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.screens.dashboard.loadText
import com.emanuel5014.trainable.ui.screens.onboarding.rememberReduceMotion
import com.emanuel5014.trainable.ui.theme.Error
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import org.jetbrains.compose.resources.stringResource

/**
 * The screen of an EMOM exercise: a minute clock built on the timer of the timed sets, showing the set to do now, the
 * one coming next, and a countdown that gets the lifter ready for the top of every minute.
 */
@Composable
fun EmomExerciseContent(
    exerciseIndex: Int,
    exerciseState: WorkoutExerciseState,
    languageCode: String,
    state: WorkoutState,
    viewModel: WorkoutModel,
    onSwap: () -> Unit,
    onLogManually: () -> Unit,
    bottomPadding: Dp
) {
    val colors = rememberRedesignColors()
    val haptic = LocalHapticFeedback.current

    val run = state.emomRun?.takeIf { it.exerciseIndex == exerciseIndex }
    val sets = exerciseState.sets
    val startIndex = run?.startSetIndex ?: exerciseState.emomStartIndex ?: 0
    val roundCount = run?.roundCount ?: EmomClock.runLength(sets.map { it.isEmom }, startIndex)
    val roundsLogged = if (run != null) {
        (startIndex until startIndex + roundCount).count { sets.getOrNull(it)?.isCompleted == true }
    } else 0

    val isRunning = run != null && state.setTimerRunning
    val isPaused = run != null && state.setTimerPaused
    val elapsed = state.setTimerSeconds
    val snapshot = EmomClock.snapshot(elapsed, started = run != null, roundsLogged = roundsLogged, totalRounds = roundCount)

    // The set that matters now: the round on the clock, or the one coming up while resting.
    val focusIndex = startIndex + EmomClock.focusOffset(snapshot)
    val runEnd = startIndex + roundCount
    val focusSet = sets.getOrNull(focusIndex)?.takeIf { focusIndex < runEnd }
    val thenSet = sets.getOrNull(focusIndex + 1)?.takeIf { focusIndex + 1 < runEnd }

    val inCountdown = isRunning && EmomClock.isCountdownTick(elapsed)
    val clockColor by animateColorAsState(
        when {
            inCountdown -> Error
            isPaused || snapshot.phase == EmomPhase.Rest || snapshot.phase == EmomPhase.LeadIn -> colors.onVariant
            else -> colors.on
        }, tween(RedesignMotion.OPEN), label = "emomClock"
    )

    var editIndex by remember { mutableStateOf<Int?>(null) }
    editIndex?.let { index ->
        val set = sets.getOrNull(index)
        if (set == null || set.isCompleted) editIndex = null
        else RedesignSheet(
            colors, { editIndex = null },
            header = { SheetTitle(stringResource(Res.string.adjust_set_number, set.setNumber), colors) },
            footer = { close -> SheetButton(stringResource(Res.string.done), colors, Modifier.weight(1f), Icons.Rounded.Check, main = true, onClick = close) }
        ) {
            WeightRepsInput(
                set.weight, set.reps, { viewModel.updateSetWeight(exerciseIndex, index, it) }, { viewModel.updateSetReps(exerciseIndex, index, it) },
                weightUnit = state.weightUnit
            )
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize().padding(top = 2.dp, bottom = bottomPadding)) {
        TimerStage(
            viewport = maxHeight, ringSizes = 120.dp..208.dp,
            above = {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    ExerciseName(
                        ExerciseTranslations.translate(exerciseState.exercise.nome, languageCode), next = null, colors,
                        Modifier.fillMaxWidth().padding(start = Redesign.Margin)
                    )
                    // The exercise cannot be swapped while the clock is on it
                    Row(
                        Modifier.fillMaxWidth().turning(1).padding(horizontal = Redesign.Margin).heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SmallBadge(stringResource(Res.string.technique_emom), colors, strong = true, icon = Icons.Rounded.Timer)
                        if (roundCount > 0) SmallBadge(
                            stringResource(Res.string.emom_round_progress, (focusIndex - startIndex + 1).coerceIn(1, roundCount), roundCount), colors
                        )
                        Spacer(Modifier.weight(1f))
                        if (run == null) ThemedCircleButton(Icons.Rounded.SwapHoriz, stringResource(Res.string.swap_exercise), colors, onClick = onSwap)
                    }
                    if (focusSet != null) Box(Modifier.turning(2)) { RoundCard(focusSet, thenSet, snapshot.phase, state.weightUnit, colors) { editIndex = focusIndex } }
                }
            },
            ring = { size ->
                TimerRing(snapshot.progress, size, size * 0.045f, colors, moving = isRunning) {
                    TimerToggle(
                        isRunning, size = size * 0.6f, colors = colors,
                        onToggle = {
                            if (state.hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (isRunning) viewModel.pauseEmom() else viewModel.startEmom()
                        }
                    )
                }
            },
            clock = { scale ->
                Column(Modifier.padding(horizontal = Redesign.Margin), horizontalAlignment = Alignment.CenterHorizontally) {
                    StageClock(snapshot.secondsLeft, 58f * scale, clockColor, colors, Modifier.countdownPulse(elapsed, inCountdown))
                    StageWord(
                        stringResource(
                            when {
                                isPaused -> Res.string.emom_status_paused
                                snapshot.phase == EmomPhase.Idle -> Res.string.emom_status_ready
                                snapshot.phase == EmomPhase.LeadIn -> Res.string.emom_status_get_ready
                                snapshot.phase == EmomPhase.Rest -> Res.string.emom_status_rest
                                EmomClock.isGoFlash(elapsed) -> Res.string.emom_status_go
                                else -> Res.string.emom_status_work
                            }
                        ), clockColor, colors
                    )
                }
            },
            under = {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = Redesign.Margin).padding(top = 14.dp), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (roundCount > 0) Rounds(roundCount, colors) { round ->
                        when {
                            sets.getOrNull(startIndex + round)?.isCompleted == true -> colors.accent
                            run != null && startIndex + round == focusIndex -> colors.accent.copy(alpha = 0.5f)
                            else -> colors.track
                        }
                    }
                    EmomActions(
                        isPaused = isPaused, isWorking = isRunning && snapshot.phase == EmomPhase.Work, isIdle = run == null, colors = colors,
                        onStop = viewModel::stopEmom, onDone = viewModel::completeEmomRound, onLogManually = onLogManually
                    )
                }
            }
        )
    }
}

/** The set of the round, with the one after it; the pencil changes its values. */
@Composable
private fun RoundCard(set: WorkoutSetState, thenSet: WorkoutSetState?, phase: EmomPhase, weightUnit: String, colors: RedesignColors, onEdit: () -> Unit) {
    val prescriptionText = LocalPrescriptionText.current
    val labels = rememberPrescriptionLabels(weightUnit)
    val maxLabel = stringResource(Res.string.max_label)
    val prescription = set.prescription
    // A fixed weight is already in the load line; only %1RM and RPE add information.
    val detail = listOfNotNull(
        prescription
            ?.takeIf { it.intensityType == IntensityType.PERCENT || it.intensityType == IntensityType.RPE }
            ?.let { PrescriptionFormatter.intensity(it.intensityType, it.intensityValue, labels) }
    ) + prescription?.techniques.orEmpty().filter { it != Technique.Emom }.map { prescriptionText.technique(it) } +
        listOfNotNull(if (set.isExtra) stringResource(Res.string.extra_badge) else null)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Redesign.Margin)
            .redesignSurface(RoundedCornerShape(28.dp), workoutColors().cardMid)
            .padding(start = 18.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(
                    when (phase) {
                        EmomPhase.Work -> Res.string.emom_label_now
                        EmomPhase.Rest -> Res.string.emom_label_next
                        else -> Res.string.emom_label_first
                    }, set.setNumber
                ).let { if (colors.material) it else it.uppercaseUi() },
                fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight(650), letterSpacing = if (colors.material) 0.1.sp else 1.2.sp, color = colors.on
            )
            BasicText(
                set.loadText(weightUnit, maxLabel), maxLines = 1,
                style = LocalTextStyle.current.merge(fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.6).sp, color = colors.on),
                autoSize = TextAutoSize.StepBased(minFontSize = 16.sp, maxFontSize = 28.sp, stepSize = 2.sp)
            )
            if (detail.isNotEmpty()) Text(
                detail.joinToString(" · "), fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = colors.on, maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (thenSet != null) Text(
                stringResource(Res.string.emom_then, thenSet.loadText(weightUnit, maxLabel)), fontSize = 13.sp, lineHeight = 18.sp,
                fontWeight = FontWeight.SemiBold, color = colors.onVariant, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        SheetRoundButton(Icons.Rounded.Edit, stringResource(Res.string.adjust_set_number, set.setNumber), colors, onClick = onEdit)
    }
}

/** A short bar for each round: done, on the clock, still to do. */
@Composable
private fun Rounds(count: Int, colors: RedesignColors, color: (Int) -> Color) = Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
    repeat(count) { round ->
        val ink by animateColorAsState(color(round), tween(RedesignMotion.PAGE), label = "round")
        Box(Modifier.weight(1f).height(if (colors.material) 8.dp else 6.dp).background(ink, CircleShape))
    }
}

/** What can be done with the clock as it is now: log the round, stop it, or do without it. */
@Composable
private fun EmomActions(
    isPaused: Boolean,
    isWorking: Boolean,
    isIdle: Boolean,
    colors: RedesignColors,
    onStop: () -> Unit,
    onDone: () -> Unit,
    onLogManually: () -> Unit
) = Column(
    // Its room is kept while the lifter rests, so the ring does not move with every round
    Modifier.fillMaxWidth().heightIn(min = 92.dp).padding(bottom = 4.dp),
    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)
) {
    when {
        isPaused -> SheetButton(stringResource(Res.string.emom_stop), colors, Modifier.widthIn(min = 200.dp), Icons.Rounded.Stop, danger = true, height = 48.dp, onClick = onStop)
        isWorking -> SheetButton(stringResource(Res.string.emom_done), colors, Modifier.widthIn(min = 256.dp), Icons.Rounded.Check, main = true, height = 48.dp, onClick = onDone)
        isIdle -> SheetButton(stringResource(Res.string.emom_log_manually), colors, height = 44.dp, onClick = onLogManually)
    }
    val hint = when {
        isWorking -> stringResource(Res.string.emom_hint_work)
        isIdle -> stringResource(Res.string.emom_hint_idle, EmomClock.LEAD_IN_SECONDS)
        else -> null
    }
    if (hint != null) Text(
        hint, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant, textAlign = TextAlign.Center,
        modifier = Modifier.widthIn(max = 330.dp)
    )
}

/** Each of the last seconds before a round pulses the digits. */
@Composable
private fun Modifier.countdownPulse(elapsed: Int, active: Boolean): Modifier {
    val pulse = remember { Animatable(1f) }
    val still = rememberReduceMotion()
    LaunchedEffect(elapsed, active) {
        if (active && !still) {
            pulse.snapTo(1.18f)
            pulse.animateTo(1f, tween(600))
        } else pulse.snapTo(1f)
    }
    return graphicsLayer {
        scaleX = pulse.value
        scaleY = pulse.value
    }
}
