package com.emanuel5014.trainable.ui.screens.workout

import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.domain.exercise.DurationDigits
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.cardio_add_set
import com.emanuel5014.trainable.sharedui.resources.cardio_remove_set
import com.emanuel5014.trainable.sharedui.resources.cardio_set_note
import com.emanuel5014.trainable.sharedui.resources.delete
import com.emanuel5014.trainable.sharedui.resources.distance
import com.emanuel5014.trainable.sharedui.resources.duration
import com.emanuel5014.trainable.sharedui.resources.live_card_set_of
import com.emanuel5014.trainable.sharedui.resources.next_set_done
import com.emanuel5014.trainable.sharedui.resources.remove_set_confirm
import com.emanuel5014.trainable.sharedui.resources.save
import com.emanuel5014.trainable.sharedui.resources.set_note_placeholder
import com.emanuel5014.trainable.sharedui.resources.set_number
import com.emanuel5014.trainable.ui.components.CardioEntry
import com.emanuel5014.trainable.ui.components.CardioEntryMode
import com.emanuel5014.trainable.ui.components.CardioEntrySheet
import com.emanuel5014.trainable.ui.components.LocalDistanceUnit
import com.emanuel5014.trainable.ui.components.PaceLine
import com.emanuel5014.trainable.ui.components.distanceOnStrip
import com.emanuel5014.trainable.ui.components.distanceUnitLabel
import com.emanuel5014.trainable.ui.components.distanceValueText
import com.emanuel5014.trainable.ui.redesign.ClockStrip
import com.emanuel5014.trainable.ui.redesign.DecimalStrip
import com.emanuel5014.trainable.ui.redesign.NoteField
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignConfirm
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetRoundButton
import com.emanuel5014.trainable.ui.redesign.SheetRowSeparator
import com.emanuel5014.trainable.ui.redesign.SheetRows
import com.emanuel5014.trainable.ui.redesign.SheetTitle
import com.emanuel5014.trainable.ui.redesign.redesignButton
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.screens.onboarding.rememberReduceMotion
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
        NoteField(note, { note = it }, stringResource(Res.string.cardio_set_note), colors, placeholder = stringResource(Res.string.set_note_placeholder), minLines = 3)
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

/**
 * The sets of the exercise in one line: the done ones with their time and distance, the one to do now lit, the others
 * to do, and the button that adds one. A tap opens the set: its note, and its values once it is done.
 */
@Composable
internal fun CardioSetChips(exercise: WorkoutExerciseState, page: RedesignColors, onOpen: (Int) -> Unit, onAdd: () -> Unit) {
    val scroll = rememberScrollState()
    val still = rememberReduceMotion()
    // The set to do now, or the last one, comes into view with the done one before it
    val shown = exercise.activeCardioSetIndex.takeIf { it >= 0 } ?: exercise.cardioSets.lastIndex
    var activeAt by remember { mutableIntStateOf(0) }
    val peek = with(LocalDensity.current) { 72.dp.roundToPx() }
    LaunchedEffect(shown, scroll.maxValue) {
        // Once the line has the size it has now
        withFrameNanos { }
        val to = (activeAt - peek).coerceIn(0, scroll.maxValue)
        if (still) scroll.scrollTo(to) else scroll.animateScrollTo(to, tween(RedesignMotion.PAGE, easing = RedesignMotion.Smooth))
    }
    Row(
        Modifier.fillMaxWidth().horizontalScroll(scroll).padding(horizontal = Redesign.Margin),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically
    ) {
        exercise.cardioSets.forEachIndexed { index, set ->
            val active = index == exercise.activeCardioSetIndex
            val ink = if (set.isCompleted) page.onDone else if (active) page.on else page.onVariant
            Row(
                Modifier
                    .onPlaced { if (index == shown) activeAt = it.positionInParent().x.toInt() }
                    .redesignButton(
                        CircleShape, if (set.isCompleted) page.done else if (active) page.accent.copy(alpha = 0.15f) else page.cardHigh,
                        border = if (active) BorderStroke(1.dp, page.accent.copy(alpha = 0.6f)) else null, frosted = !set.isCompleted && !active
                    ) { onOpen(index) }
                    .heightIn(min = ChipHeight)
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically
            ) {
                if (set.isCompleted) Icon(Icons.Rounded.Check, contentDescription = null, tint = ink, modifier = Modifier.size(18.dp))
                Text(
                    if (!set.isCompleted) stringResource(Res.string.set_number, set.setNumber)
                    else listOfNotNull("${set.setNumber}", DurationDigits.format(set.elapsedSeconds), set.distanceKm.takeIf { it > 0f }?.let { distanceValueText(it) }).joinToString(" · "),
                    fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = ink, maxLines = 1
                )
                if (!set.note.isNullOrBlank()) Icon(
                    Icons.AutoMirrored.Rounded.Notes, contentDescription = stringResource(Res.string.cardio_set_note), tint = ink, modifier = Modifier.size(16.dp)
                )
                if (set.rpe != null) Icon(Icons.Rounded.Speed, contentDescription = null, tint = ink, modifier = Modifier.size(16.dp))
            }
        }
        Box(
            Modifier.redesignButton(CircleShape, page.cardHigh, frosted = true, onClick = onAdd).size(ChipHeight), contentAlignment = Alignment.Center
        ) { Icon(Icons.Rounded.Add, contentDescription = stringResource(Res.string.cardio_add_set), tint = page.on, modifier = Modifier.size(20.dp)) }
    }
}

private val ChipHeight = 44.dp
