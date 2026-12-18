package com.emanuel5014.trainable.ui.screens.history

import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.Bolt
import com.emanuel5014.trainable.data.local.entity.kind
import com.emanuel5014.trainable.data.local.entity.isInParts
import com.emanuel5014.trainable.data.local.entity.performed
import com.emanuel5014.trainable.data.local.entity.pauses
import com.emanuel5014.trainable.data.local.entity.parts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.emanuel5014.trainable.data.local.entity.SetLogEntity
import com.emanuel5014.trainable.data.local.entity.SetLogKind
import com.emanuel5014.trainable.data.local.entity.asKind
import com.emanuel5014.trainable.data.local.entity.encodePerformed
import com.emanuel5014.trainable.domain.exercise.DurationDigits
import com.emanuel5014.trainable.domain.prescription.SetPerformance
import com.emanuel5014.trainable.domain.prescription.TechniqueCodec
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.assisted_reps_label
import com.emanuel5014.trainable.sharedui.resources.cancel
import com.emanuel5014.trainable.sharedui.resources.cardio_remove_set
import com.emanuel5014.trainable.sharedui.resources.delete
import com.emanuel5014.trainable.sharedui.resources.duration
import com.emanuel5014.trainable.sharedui.resources.edit_exercise_title
import com.emanuel5014.trainable.sharedui.resources.mini_set_parts_label
import com.emanuel5014.trainable.sharedui.resources.one_rep_max_weight
import com.emanuel5014.trainable.sharedui.resources.partial_reps_label
import com.emanuel5014.trainable.sharedui.resources.parts_error
import com.emanuel5014.trainable.sharedui.resources.pause_field_hint
import com.emanuel5014.trainable.sharedui.resources.pause_field_label
import com.emanuel5014.trainable.sharedui.resources.performed_technique_badge
import com.emanuel5014.trainable.sharedui.resources.performed_technique_none
import com.emanuel5014.trainable.sharedui.resources.performed_technique_title
import com.emanuel5014.trainable.sharedui.resources.remove_set_confirm
import com.emanuel5014.trainable.sharedui.resources.reps
import com.emanuel5014.trainable.sharedui.resources.routine_notes
import com.emanuel5014.trainable.sharedui.resources.save
import com.emanuel5014.trainable.ui.components.LocalPrescriptionText
import com.emanuel5014.trainable.ui.components.RpeSelector
import com.emanuel5014.trainable.ui.components.editableRpeScale
import com.emanuel5014.trainable.ui.components.exerciseTypeOptions
import com.emanuel5014.trainable.ui.redesign.DecimalStrip
import com.emanuel5014.trainable.ui.redesign.FieldProblem
import com.emanuel5014.trainable.ui.redesign.IntStrip
import com.emanuel5014.trainable.ui.redesign.NumberStrip
import com.emanuel5014.trainable.ui.redesign.RedesignChip
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignConfirm
import com.emanuel5014.trainable.ui.redesign.RedesignField
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetRoundButton
import com.emanuel5014.trainable.ui.redesign.SheetRowSeparator
import com.emanuel5014.trainable.ui.redesign.SheetRows
import com.emanuel5014.trainable.ui.redesign.SheetTitle
import com.emanuel5014.trainable.ui.redesign.StripTitle
import com.emanuel5014.trainable.ui.redesign.TypeValueDialog
import com.emanuel5014.trainable.ui.redesign.bleed
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.screens.workout.PerformedTechniqueDialog
import com.emanuel5014.trainable.util.WeightUnitConverter
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.stringResource

/** The furthest the weight strip slides to, in the unit shown; a heavier one is typed. */
private const val HeaviestSlid = 500f
private const val HeaviestTyped = 2000f
private const val MostReps = 100
private const val LongestSlid = 600
private const val LongestTyped = 35999

/** Changes a set already done: what was lifted and how, its effort and its note. What is left as it was stays exactly as stored. */
@Composable
fun EditSetSheet(
    set: SetLogEntity,
    weightUnit: String,
    setPerformanceEnabled: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (SetLogEntity) -> Unit,
    onDelete: (SetLogEntity) -> Unit
) {
    val colors = rememberRedesignColors()
    // Null until it is changed: a weight kept in kilograms never goes through pounds and back for nothing
    var weight by remember { mutableStateOf<Float?>(null) }
    var reps by remember { mutableIntStateOf(set.repsEffettive) }
    var seconds by remember { mutableIntStateOf(set.durataSecondi ?: 45) }
    var note by remember { mutableStateOf(set.note ?: "") }
    var kind by remember { mutableStateOf(set.kind) }
    var rpe by remember { mutableStateOf(set.rpe) }
    val extras = remember { SetExtras(set) }
    // With the setting off a set carries only its note, but one saved with these details can still fix them
    val showExtras = remember(set) {
        setPerformanceEnabled || set.isInParts || set.assistedReps > 0 || set.partialReps > 0 || set.performedTechniques != null
    }
    var confirmDelete by remember { mutableStateOf(false) }
    val valid = kind.isTimed || !extras.partsInvalid

    fun edited(): SetLogEntity = set.copy(
        pesoSollevato = weight?.let { WeightUnitConverter.convertStorage(it, weightUnit) } ?: set.pesoSollevato,
        repsEffettive = if (kind == SetLogKind.TIME_AND_WEIGHT) 0 else reps,
        durataSecondi = if (kind.isTimed) seconds else null,
        note = note.ifBlank { null },
        rpe = rpe
    ).asKind(kind).let { if (it.kind.isTimed) it.copy(repParts = null, intraRests = null, assistedReps = 0, partialReps = 0) else extras.over(it) }

    RedesignSheet(
        colors, onDismiss,
        header = { SheetTitle(stringResource(Res.string.edit_exercise_title), colors) },
        footer = { close ->
            SheetRoundButton(Icons.Outlined.Delete, stringResource(Res.string.cardio_remove_set), colors, danger = true) { confirmDelete = true }
            SheetButton(stringResource(Res.string.cancel), colors, Modifier.weight(1f), height = 52.dp, onClick = close)
            SheetButton(stringResource(Res.string.save), colors, Modifier.weight(1f), main = true, enabled = valid) { onConfirm(edited()) }
        }
    ) { _ ->
        Row(Modifier.bleed(20.dp).horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            exerciseTypeOptions(showAdvanced = false).forEach { option ->
                val its = SetLogKind.ofExerciseType(option.type)
                RedesignChip(stringResource(option.label), its == kind, colors) { kind = its }
            }
        }
        SheetRows(colors) {
            val inParts = !kind.isTimed && extras.parts != null
            if (kind != SetLogKind.TIME_AND_REPS) {
                DecimalStrip(
                    stringResource(Res.string.one_rep_max_weight), weight ?: WeightUnitConverter.convertDisplay(set.pesoSollevato, weightUnit),
                    0f..HeaviestSlid, 0.5f, colors, unit = weightUnit, typeUpTo = HeaviestTyped, format = WeightUnitConverter::format
                ) { weight = it }
                SheetRowSeparator(colors, inset = 16.dp)
            }
            if (kind.isTimed) {
                IntStrip(
                    stringResource(Res.string.duration), seconds, 5..LongestSlid, colors, step = 5, wide = true, typeUpTo = LongestTyped, typedUnit = "s",
                    format = DurationDigits::format
                ) { seconds = it }
                if (kind == SetLogKind.TIME_AND_REPS) SheetRowSeparator(colors, inset = 16.dp)
            }
            // A set in parts has their sum as its reps
            if (kind != SetLogKind.TIME_AND_WEIGHT) Locked(inParts) {
                IntStrip(stringResource(Res.string.reps), extras.parts?.sum()?.takeIf { inParts } ?: reps, 0..MostReps, colors, typeUpTo = 999) { reps = it }
            }
        }
        if (showExtras && !kind.isTimed) ExtrasFields(extras, set, colors)
        editableRpeScale(hasValue = set.rpe != null)?.let { scale -> RpeSelector(rpe, { rpe = it }, scale) }
        RedesignField(
            note, { note = it }, stringResource(Res.string.routine_notes), colors, labelInside = true, singleLine = false, minLines = 2,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
        )
    }
    // Deleting a set asks first, as it does in the open workout
    if (confirmDelete) RedesignConfirm(
        stringResource(Res.string.cardio_remove_set), stringResource(Res.string.remove_set_confirm), stringResource(Res.string.delete), colors,
        onDismiss = { confirmDelete = false }, danger = true
    ) {
        confirmDelete = false
        onDelete(set)
    }
}

/** How the set really went, as it is being written: its parts with their pauses, the helped and partial reps, the technique as done. */
@Stable
private class SetExtras(set: SetLogEntity) {
    var partsText by mutableStateOf(set.parts.joinToString("+"))
    var assisted by mutableIntStateOf(set.assistedReps)
    var partial by mutableIntStateOf(set.partialReps)
    var performed by mutableStateOf(set.performed)

    /** The pause (seconds) after each part but the last, kept as written so a half-typed parts field loses nothing. */
    private var pauseTexts by mutableStateOf(set.pauses.map { it.toString() })

    private val read get() = partsText.takeIf { it.isNotBlank() }?.let(SetPerformance::parseParts)
    val partsInvalid get() = partsText.isNotBlank() && read == null

    /** The reps of every part; null when the set was done in one go. */
    val parts: List<Int>? get() = read?.takeIf { it.size > 1 }

    fun pause(index: Int): Int = pauseTexts.getOrNull(index)?.toIntOrNull() ?: 0

    fun setPause(index: Int, seconds: Int) {
        val gaps = (parts?.size ?: return) - 1
        pauseTexts = List(gaps) { if (it == index) (if (seconds > 0) seconds.toString() else "") else pauseTexts.getOrElse(it) { "" } }
    }

    fun over(set: SetLogEntity): SetLogEntity {
        val parts = parts
        return set.copy(
            repParts = parts?.let(SetPerformance::encodeParts),
            repsEffettive = parts?.sum() ?: set.repsEffettive,
            intraRests = parts?.let { SetPerformance.encodePauses(SetPerformance.pausesFromInput(pauseTexts, it.size - 1)) },
            assistedReps = assisted,
            partialReps = partial,
            performedTechniques = encodePerformed(performed)
        )
    }
}

@Composable
private fun ExtrasFields(extras: SetExtras, set: SetLogEntity, colors: RedesignColors) {
    RedesignField(
        extras.partsText, { text -> extras.partsText = text.filter { it.isDigit() || it == '+' || it == ' ' } },
        stringResource(Res.string.mini_set_parts_label), colors, labelInside = true
    )
    if (extras.partsInvalid) FieldProblem(stringResource(Res.string.parts_error))
    SheetRows(colors) {
        extras.parts?.let { parts ->
            repeat(parts.size - 1) { index ->
                PauseStrip(stringResource(Res.string.pause_field_label, index + 1), stringResource(Res.string.pause_field_hint, parts[index], parts[index + 1]), extras.pause(index), colors) {
                    extras.setPause(index, it)
                }
                SheetRowSeparator(colors, inset = 16.dp)
            }
        }
        IntStrip(stringResource(Res.string.assisted_reps_label), extras.assisted, 0..20, colors, typeUpTo = 99) { extras.assisted = it }
        SheetRowSeparator(colors, inset = 16.dp)
        IntStrip(stringResource(Res.string.partial_reps_label), extras.partial, 0..20, colors, typeUpTo = 99) { extras.partial = it }
    }
    val planned = remember(set) { TechniqueCodec.decode(set.techniques) }
    if (planned.isEmpty()) return
    var editing by remember { mutableStateOf(false) }
    val techniques = LocalPrescriptionText.current
    SheetButton(
        extras.performed?.let { done ->
            if (done.isEmpty()) stringResource(Res.string.performed_technique_none)
            else stringResource(Res.string.performed_technique_badge, done.joinToString(" · ") { techniques.technique(it) })
        } ?: stringResource(Res.string.performed_technique_title),
        colors, icon = Icons.Rounded.Bolt
    ) { editing = true }
    if (editing) PerformedTechniqueDialog(
        planned = planned, performed = extras.performed, onDismiss = { editing = false }, showApplyToFollowing = false,
        onSave = { done, _ ->
            extras.performed = done
            editing = false
        }
    )
}

/** The seconds of rest between two parts; a dash when they were not written down. */
@Composable
private fun PauseStrip(label: String, between: String, seconds: Int, colors: RedesignColors, onPick: (Int) -> Unit) = Column {
    var typing by remember { mutableStateOf(false) }
    StripTitle(label, colors, trailing = between)
    NumberStrip(
        seconds, 0..300, onPick, label, colors, Modifier.padding(bottom = 6.dp), step = 5, onType = { typing = true },
        format = { if (it == 0) "–" else it.toString() }
    )
    if (typing) TypeValueDialog(
        label, if (seconds == 0) "–" else seconds.toString(), colors, accept = { (it.toIntOrNull() ?: -1) in 0..9999 }, onDismiss = { typing = false }
    ) {
        onPick(it.toInt())
        typing = false
    }
}

/** What follows something else and cannot be changed by itself: fainter, and deaf to the finger. */
@Composable
private fun Locked(locked: Boolean, content: @Composable () -> Unit) = Box {
    val alpha by animateFloatAsState(if (locked) 0.45f else 1f, tween(RedesignMotion.OPEN), label = "locked")
    Box(Modifier.graphicsLayer { this.alpha = alpha }) { content() }
    if (locked) Box(Modifier.matchParentSize().pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } })
}
