package com.emanuel5014.trainable.ui.screens.workout

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.cardio_remove_set
import com.emanuel5014.trainable.sharedui.resources.cardio_set_note
import com.emanuel5014.trainable.sharedui.resources.delete
import com.emanuel5014.trainable.sharedui.resources.distance
import com.emanuel5014.trainable.sharedui.resources.duration
import com.emanuel5014.trainable.sharedui.resources.emom_action_pause
import com.emanuel5014.trainable.sharedui.resources.emom_action_resume
import com.emanuel5014.trainable.sharedui.resources.live_card_set_of
import com.emanuel5014.trainable.sharedui.resources.next_set_done
import com.emanuel5014.trainable.sharedui.resources.remove_set_confirm
import com.emanuel5014.trainable.sharedui.resources.save
import com.emanuel5014.trainable.sharedui.resources.set_mark_done
import com.emanuel5014.trainable.sharedui.resources.set_number
import com.emanuel5014.trainable.sharedui.resources.start
import com.emanuel5014.trainable.ui.components.CardioEntry
import com.emanuel5014.trainable.ui.components.CardioEntryMode
import com.emanuel5014.trainable.ui.components.CardioEntrySheet
import com.emanuel5014.trainable.ui.components.HubAction
import com.emanuel5014.trainable.ui.components.HubSide
import com.emanuel5014.trainable.ui.components.LocalDistanceUnit
import com.emanuel5014.trainable.ui.components.PaceLine
import com.emanuel5014.trainable.ui.components.distanceOnStrip
import com.emanuel5014.trainable.ui.components.distanceUnitLabel
import com.emanuel5014.trainable.ui.redesign.ClockStrip
import com.emanuel5014.trainable.ui.redesign.DecimalStrip
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignConfirm
import com.emanuel5014.trainable.ui.redesign.RedesignField
import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.RollingEyebrow
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetRoundButton
import com.emanuel5014.trainable.ui.redesign.SheetRowSeparator
import com.emanuel5014.trainable.ui.redesign.SheetRows
import com.emanuel5014.trainable.ui.redesign.SheetTitle
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.util.DistanceUnitConverter
import org.jetbrains.compose.resources.stringResource

/**
 * A set of the list opened: the values of a done one, as the history edits them; of one still to do only its note.
 * [onDelete] is null when the set cannot go.
 */
@Composable
internal fun CardioSetSheet(
    exercise: WorkoutExerciseState,
    set: CardioSetState,
    languageCode: String,
    state: WorkoutState,
    onDismiss: () -> Unit,
    onSave: (CardioEntry) -> Unit,
    onNote: (String) -> Unit,
    onDelete: (() -> Unit)?
) {
    if (set.isCompleted) return CardioEntrySheet(
        exercise = exercise.exercise, mode = CardioEntryMode.EDIT_SET,
        initial = CardioEntry(set.elapsedSeconds, set.distanceKm, null, set.note, set.rpe),
        distanceUnit = LocalDistanceUnit.current, rpeScale = if (state.rpeEnabled || set.rpe != null) state.rpeScale else null,
        languageCode = languageCode, onChangeExercise = null,
        onSave = {
            onSave(it)
            onDismiss()
        },
        onDismiss = onDismiss, onDelete = onDelete?.let { delete -> { delete(); onDismiss() } }, setNumber = set.setNumber
    )
    val colors = rememberRedesignColors()
    var note by remember { mutableStateOf(set.note.orEmpty()) }
    var confirmDelete by remember { mutableStateOf(false) }
    RedesignSheet(
        colors, onDismiss,
        header = { SheetTitle(stringResource(Res.string.set_number, set.setNumber), ExerciseTranslations.translate(exercise.exercise.nome, languageCode), colors) },
        footer = { close ->
            if (onDelete != null) SheetRoundButton(Icons.Outlined.Delete, stringResource(Res.string.cardio_remove_set), colors, danger = true) { confirmDelete = true }
            SheetButton(stringResource(Res.string.save), colors, Modifier.weight(1f), Icons.Rounded.Check, main = true) {
                onNote(note)
                close()
            }
        }
    ) {
        RedesignField(
            note, { note = it }, stringResource(Res.string.cardio_set_note), colors, labelInside = true, singleLine = false, minLines = 2,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
        )
    }
    // Deleting a set asks first, as it does in the open workout
    if (confirmDelete) RedesignConfirm(
        stringResource(Res.string.cardio_remove_set), stringResource(Res.string.remove_set_confirm), stringResource(Res.string.delete), colors,
        onDismiss = { confirmDelete = false }, danger = true
    ) {
        confirmDelete = false
        onDelete?.invoke()
        onDismiss()
    }
}

/**
 * Logs the set to do now: the time on the timer, or, when the timer was not used, the one it was planned with, and
 * the distance. Both can be corrected before they are saved.
 */
@Composable
internal fun CardioDoneSheet(exercise: WorkoutExerciseState, timerSeconds: Int, languageCode: String, onDone: (km: Float, seconds: Int) -> Unit, onDismiss: () -> Unit) {
    val set = exercise.activeCardioSet ?: return
    val colors = rememberRedesignColors()
    val unit = LocalDistanceUnit.current
    var seconds by remember { mutableIntStateOf(timerSeconds.takeIf { it > 0 } ?: exercise.cardioDurataTargetSeconds ?: 0) }
    // Left untouched, the stored km are saved exactly
    var distance by remember { mutableStateOf<Float?>(null) }
    val km = distance?.let { DistanceUnitConverter.toStorage(it, unit) } ?: set.distanceKm
    RedesignSheet(
        colors, onDismiss,
        header = {
            SheetTitle(
                stringResource(Res.string.live_card_set_of, set.setNumber, exercise.cardioSets.size),
                ExerciseTranslations.translate(exercise.exercise.nome, languageCode), colors
            )
        },
        footer = { close ->
            SheetButton(stringResource(Res.string.next_set_done), colors, Modifier.weight(1f), Icons.Rounded.Check, main = true, enabled = seconds > 0) {
                onDone(km, seconds)
                close()
            }
        }
    ) {
        SheetRows(colors) {
            ClockStrip(stringResource(Res.string.duration), seconds, colors) { seconds = it }
            SheetRowSeparator(colors, inset = 16.dp)
            DecimalStrip(
                stringResource(Res.string.distance), distance ?: DistanceUnitConverter.toDisplay(set.distanceKm, unit), 0f..100f, 0.05f, colors,
                unit = distanceUnitLabel(unit), typeUpTo = 9999f, near = 0.0004f, format = ::distanceOnStrip
            ) { distance = it }
        }
        PaceLine(seconds, km, unit, colors)
    }
}

/** The cardio set being done: where it stands. */
@Composable
internal fun CardioPanel(exercise: WorkoutExerciseState, colors: RedesignColors) {
    val set = exercise.activeCardioSet ?: return
    RollingEyebrow(stringResource(Res.string.live_card_set_of, set.setNumber, exercise.cardioSets.size), colors, Modifier.fillMaxWidth().padding(horizontal = 6.dp))
}

/** The button of the cardio timer, with the one that ends the set beside it. */
@Composable
internal fun cardioAction(
    exercise: WorkoutExerciseState, state: WorkoutState, viewModel: WorkoutModel, ui: WorkoutScreenUiState, colors: RedesignColors
): HubAction? {
    val set = exercise.activeCardioSet ?: return null
    val haptic = LocalHapticFeedback.current
    val buzz = { if (state.hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
    return HubAction(
        stringResource(
            when {
                state.cardioTimerRunning -> Res.string.emom_action_pause
                state.cardioTimerPaused -> Res.string.emom_action_resume
                else -> Res.string.start
            }
        ),
        if (state.cardioTimerRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, strip = 48.dp,
        end = HubSide(48.dp) {
            SheetRoundButton(Icons.Rounded.Check, stringResource(Res.string.set_mark_done, set.setNumber), colors, size = 48.dp) {
                buzz()
                if (state.cardioTimerRunning) viewModel.pauseCardioTimer()
                ui.showCardioDoneSheet = true
            }
        }
    ) {
        buzz()
        if (state.cardioTimerRunning) viewModel.pauseCardioTimer() else viewModel.startCardioTimer()
    }
}
