package com.emanuel5014.trainable.ui.screens.routines

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.data.local.entity.ExerciseEntity
import com.emanuel5014.trainable.data.local.entity.TIME_AND_REPS
import com.emanuel5014.trainable.data.local.relation.PlanExerciseWithDetails
import com.emanuel5014.trainable.domain.prescription.PrescriptionBlock
import com.emanuel5014.trainable.domain.prescription.RepRange
import com.emanuel5014.trainable.domain.prescription.RepsDraft
import com.emanuel5014.trainable.domain.prescription.StartingWeight
import com.emanuel5014.trainable.domain.prescription.TimeAndReps
import com.emanuel5014.trainable.domain.prescription.WeekShift
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.add
import com.emanuel5014.trainable.sharedui.resources.cancel
import com.emanuel5014.trainable.sharedui.resources.delete
import com.emanuel5014.trainable.sharedui.resources.duration
import com.emanuel5014.trainable.sharedui.resources.edit_exercise
import com.emanuel5014.trainable.sharedui.resources.exercise_add
import com.emanuel5014.trainable.sharedui.resources.exercise_details
import com.emanuel5014.trainable.sharedui.resources.exercise_duration_sets
import com.emanuel5014.trainable.sharedui.resources.exercise_rest
import com.emanuel5014.trainable.sharedui.resources.exercise_rest_between
import com.emanuel5014.trainable.sharedui.resources.exercise_sets_reps_time
import com.emanuel5014.trainable.sharedui.resources.exercise_sets_time
import com.emanuel5014.trainable.sharedui.resources.exercise_target_time
import com.emanuel5014.trainable.sharedui.resources.exercise_type
import com.emanuel5014.trainable.sharedui.resources.link_with_next
import com.emanuel5014.trainable.sharedui.resources.one_rep_max_weight
import com.emanuel5014.trainable.sharedui.resources.reps
import com.emanuel5014.trainable.sharedui.resources.reps_goal_label
import com.emanuel5014.trainable.sharedui.resources.save
import com.emanuel5014.trainable.sharedui.resources.select_exercise
import com.emanuel5014.trainable.sharedui.resources.sets
import com.emanuel5014.trainable.sharedui.resources.skip_this_week
import com.emanuel5014.trainable.sharedui.resources.skip_weeks_hint
import com.emanuel5014.trainable.sharedui.resources.starting_weight
import com.emanuel5014.trainable.sharedui.resources.starting_weight_hint
import com.emanuel5014.trainable.sharedui.resources.unlink_superset
import com.emanuel5014.trainable.sharedui.resources.update_exercise
import com.emanuel5014.trainable.sharedui.resources.week_short
import com.emanuel5014.trainable.ui.components.AdvancedPrescriptionEditor
import com.emanuel5014.trainable.ui.components.WeekEditing
import com.emanuel5014.trainable.ui.redesign.FieldLabel
import com.emanuel5014.trainable.ui.components.ExerciseTile
import com.emanuel5014.trainable.ui.redesign.DecimalStrip
import com.emanuel5014.trainable.ui.redesign.IntStrip
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetRoundButton
import com.emanuel5014.trainable.ui.redesign.SheetRowSeparator
import com.emanuel5014.trainable.ui.redesign.SheetRows
import com.emanuel5014.trainable.ui.redesign.SheetTitle
import com.emanuel5014.trainable.ui.redesign.SheetToggleRow
import com.emanuel5014.trainable.util.WeightUnitConverter
import org.jetbrains.compose.resources.stringResource

private const val STRENGTH = "strength"
private const val TIME_AND_WEIGHT = "time_and_weight"
private const val ADVANCED = "advanced"
private const val CARDIO = "cardio"

/** What the exercise sheet is editing. [editing] is null while an exercise is being added. */
@Stable
internal class RoutineExerciseForm(
    val editing: PlanExerciseWithDetails?,
    /** Advanced programming is on: an exercise in blocks opens on its blocks. */
    private val advancedOn: Boolean,
    planWeeks: Int,
    /** The week the blocks open on: the one the page shows. */
    week: Int,
    /** Where a new exercise starts from: the rest of the last one. */
    restBefore: Int?
) {
    private val plan = editing?.planExercise

    var exerciseId by mutableStateOf(editing?.exercise?.id)
    var type by mutableStateOf(
        when {
            editing == null -> STRENGTH
            editing.isAdvanced && advancedOn -> ADVANCED
            else -> editing.planExercise.exerciseType
        }
    )
        private set
    var sets by mutableIntStateOf(plan?.serieTarget?.coerceAtLeast(1) ?: 3)
    var reps by mutableStateOf(plan?.let { RepsDraft.from(it.repsTarget, it.repsMax) } ?: RepsDraft())

    /** Reps of a Time & Reps exercise; a plain one turned into it keeps its reps as the goal. */
    var repsGoal by mutableIntStateOf(plan?.let { TimeAndReps.goalOf(it.repsRange?.min?.toString() ?: it.repsTarget) } ?: TimeAndReps.DEFAULT_REPS_GOAL)
    var seconds by mutableIntStateOf(
        plan?.durataTargetSecondi?.takeIf { plan.exerciseType != CARDIO }
            // Only a hold's reps ("45s") hold its time: a plain exercise's "20" are reps, not seconds
            ?: plan?.repsTarget?.takeIf { plan.exerciseType == TIME_AND_WEIGHT }?.filter { it.isDigit() }?.toIntOrNull()
            ?: 45
    )
    var minutes by mutableIntStateOf(plan?.durataTargetSecondi?.takeIf { plan.exerciseType == CARDIO }?.let { it / 60 }?.coerceAtLeast(1) ?: 20)
    var cardioSets by mutableIntStateOf(plan?.serieTarget?.coerceIn(1, MaxSets) ?: 1)
    var rest by mutableIntStateOf(plan?.recuperoTarget ?: restBefore ?: 120)

    /** Kilograms, as stored: only a new choice replaces them, so a trip through pounds never nudges them. */
    var startingKg by mutableStateOf(plan?.weightPreset)

    var blocks by mutableStateOf(editing?.blocksByWeek.orEmpty())
    var skippedWeeks by mutableStateOf(editing?.excludedWeeks.orEmpty())
    var weeksCount by mutableIntStateOf(if (editing == null) planWeeks else maxOf(planWeeks, editing.blocksByWeek.keys.maxOrNull() ?: 1))
    val openWeek = week.coerceAtMost(weeksCount)

    val hasBlocks: Boolean get() = blocks.values.any { it.isNotEmpty() }

    fun pickType(to: String) {
        // The simple sets and reps become a first free block
        if (to == ADVANCED && type != ADVANCED && !hasBlocks) {
            blocks = blocks + (openWeek to listOf(PrescriptionBlock(sets = sets, reps = reps.target?.repsTarget ?: "5")))
        }
        type = to
    }

    /** A new exercise opens on the way it was added the last time. */
    fun startWith(id: Int, rememberedType: String) {
        exerciseId = id
        if (editing == null) type = rememberedType
    }

    fun deleteWeek(week: Int) {
        blocks = WeekShift.removeWeek(blocks, week)
        skippedWeeks = WeekShift.removeWeek(skippedWeeks, week)
        weeksCount = (weeksCount - 1).coerceAtLeast(1)
    }

    fun canSave(cardio: Boolean): Boolean = exerciseId != null && (cardio || type != STRENGTH || reps.isValid)

    /**
     * Writes it over [current] (the exercise as the routine has it now: its superset may have changed since the sheet
     * opened), or adds it. [category] is the one of a cardio exercise. False when an advanced one has no block yet.
     */
    fun save(state: RoutineDetailState, current: PlanExerciseWithDetails?, cardio: Boolean, category: String): Boolean {
        val id = exerciseId ?: return false
        val clearAdvanced = current != null && current.isAdvanced && advancedOn
        if (!cardio && type == ADVANCED) {
            if (!hasBlocks) return false
            state.saveAdvancedExercise(
                original = current?.planExercise, exerciseId = id, recuperoTarget = rest, blocksByWeek = blocks, excludedWeeks = skippedWeeks,
                weeksCount = weeksCount
            )
            return true
        }
        if (cardio) {
            if (current == null) state.addCardioExercise(
                exerciseId = id, cardioCategoria = category, durataTargetSecondi = minutes * 60, recuperoTarget = rest, sets = cardioSets
            ) else state.updateExercise(
                original = current.planExercise.copy(exerciseType = CARDIO, cardioCategoria = category, durataTargetSecondi = minutes * 60),
                exerciseId = id, serieTarget = cardioSets, repsTarget = "1", recuperoTarget = rest, excludedWeeks = skippedWeeks,
                clearAdvanced = clearAdvanced
            )
            return true
        }
        val target = reps.target
        val (repsTarget, repsMax) = when (type) {
            TIME_AND_WEIGHT -> "${seconds}s" to null
            TIME_AND_REPS -> repsGoal.toString() to null
            else -> (target ?: return false).let { it.repsTarget to it.repsMax }
        }
        val time = seconds.takeIf { type != STRENGTH }
        // Reps against the clock carry no weight
        val weight = startingKg.takeIf { type != TIME_AND_REPS }
        if (current == null) state.addExercise(
            exerciseId = id, serieTarget = sets, repsTarget = repsTarget, recuperoTarget = rest, exerciseType = type, durataTargetSecondi = time,
            excludedWeeks = skippedWeeks, repsMax = repsMax, weightPreset = weight
        ) else state.updateExercise(
            original = current.planExercise, exerciseId = id, serieTarget = sets, repsTarget = repsTarget, recuperoTarget = rest, exerciseType = type,
            durataTargetSecondi = time, excludedWeeks = skippedWeeks, clearAdvanced = clearAdvanced, repsMax = repsMax, weightPreset = weight
        )
        return true
    }
}

/** Adds an exercise to the routine or changes one: how it is done, the rest, the weeks it skips, its superset. */
@Composable
internal fun RoutineExerciseSheet(
    form: RoutineExerciseForm,
    exercise: ExerciseEntity?,
    languageCode: String,
    weightUnit: String,
    startingWeights: Boolean,
    advancedOn: Boolean,
    planWeeks: Int,
    currentWeek: Int,
    /** Whether it is joined to the one after it in a superset; null when there is none after it. */
    linkedToNext: Boolean?,
    colors: RedesignColors,
    onPickExercise: () -> Unit,
    /** Saves; false keeps the sheet open. */
    onSave: (cardio: Boolean) -> Boolean,
    onRemove: () -> Unit,
    onToggleLink: () -> Unit,
    onDeleteWeek: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val editing = form.editing != null
    val cardio = exercise?.categoria?.equals("Cardio", ignoreCase = true) == true || form.editing?.planExercise?.exerciseType == CARDIO
    val type = if (cardio) CARDIO else form.type
    RedesignSheet(
        colors = colors,
        onDismiss = onDismiss,
        header = {
            SheetTitle(
                stringResource(if (editing) Res.string.edit_exercise else Res.string.exercise_add),
                stringResource(if (editing) Res.string.update_exercise else Res.string.exercise_details), colors
            )
        },
        footer = { close ->
            if (editing) SheetRoundButton(Icons.Rounded.Delete, stringResource(Res.string.delete), colors, danger = true, onClick = onRemove)
            SheetButton(stringResource(Res.string.cancel), colors, Modifier.weight(1f), height = 56.dp, onClick = close)
            SheetButton(
                stringResource(if (editing) Res.string.save else Res.string.add), colors, Modifier.weight(1f), main = true, enabled = form.canSave(cardio)
            ) { if (onSave(cardio)) close() }
        },
        spacing = 8.dp
    ) {
        ExerciseChoice(
            title = exercise?.let { ExerciseTranslations.translate(it.nome, languageCode) } ?: stringResource(Res.string.select_exercise),
            subtitle = exercise?.let { ExerciseTranslations.translateCategory(it.categoria, languageCode) },
            tile = exercise?.let { { ExerciseTile(it, languageCode, colors, size = 36.dp) } },
            colors = colors, onClick = onPickExercise
        )
        if (!cardio) {
            FieldLabel(stringResource(Res.string.exercise_type), colors)
            TypeTiles(type, advancedOn, colors, form::pickType)
        }
        when (type) {
            CARDIO -> {
                FieldLabel(stringResource(Res.string.exercise_duration_sets), colors)
                SheetRows(colors) {
                    Strip(Res.string.duration, form.minutes, 1..MaxCardioMinutes, colors, unit = "min", typeUpTo = 999) { form.minutes = it }
                    SheetRowSeparator(colors, inset = 16.dp)
                    Strip(Res.string.sets, form.cardioSets, 1..MaxSets, colors) { form.cardioSets = it }
                }
            }
            ADVANCED -> AdvancedPrescriptionEditor(
                blocksByWeek = form.blocks,
                onBlocksByWeekChange = { form.blocks = it },
                exerciseId = form.exerciseId,
                exerciseName = exercise?.let { ExerciseTranslations.translate(it.nome, languageCode) },
                modifier = Modifier.padding(top = 8.dp),
                weeks = WeekEditing(
                    weeksCount = form.weeksCount,
                    onWeeksCountChange = { form.weeksCount = it },
                    persistedWeeksCount = planWeeks,
                    currentWeek = currentWeek,
                    excludedWeeks = form.skippedWeeks,
                    onExcludedWeeksChange = { form.skippedWeeks = it },
                    onDeleteWeek = { week ->
                        // A week the routine already has leaves every exercise; one only added here just disappears
                        if (week <= planWeeks) onDeleteWeek(week)
                        form.deleteWeek(week)
                    },
                    initialWeek = form.openWeek
                )
            )
            TIME_AND_WEIGHT -> {
                FieldLabel(stringResource(Res.string.exercise_sets_time), colors)
                SheetRows(colors) {
                    Strip(Res.string.sets, form.sets, 1..MaxSets, colors, typeUpTo = 99) { form.sets = it }
                    SheetRowSeparator(colors, inset = 16.dp)
                    Strip(Res.string.exercise_target_time, form.seconds, 5..MaxSeconds, colors, unit = "s", step = 5, typeUpTo = 3600) { form.seconds = it }
                }
                if (startingWeights) StartingWeightRows(form, weightUnit, colors)
            }
            TIME_AND_REPS -> {
                FieldLabel(stringResource(Res.string.exercise_sets_reps_time), colors)
                SheetRows(colors) {
                    Strip(Res.string.sets, form.sets, 1..MaxSets, colors, typeUpTo = 99) { form.sets = it }
                    SheetRowSeparator(colors, inset = 16.dp)
                    Strip(Res.string.reps_goal_label, form.repsGoal, 1..RepRange.MAX_REPS, colors, typeUpTo = 999) { form.repsGoal = it }
                    SheetRowSeparator(colors, inset = 16.dp)
                    Strip(Res.string.exercise_target_time, form.seconds, 5..MaxSeconds, colors, unit = "s", step = 5, typeUpTo = 3600) { form.seconds = it }
                }
            }
            else -> {
                RepsFields(form.reps, form.sets, colors, onReps = { form.reps = it }, onSets = { form.sets = it })
                if (startingWeights) StartingWeightRows(form, weightUnit, colors)
            }
        }
        FieldLabel(stringResource(Res.string.exercise_rest), colors)
        SheetRows(colors) {
            IntStrip(
                stringResource(Res.string.exercise_rest_between), form.rest, 0..MaxSeconds, colors, step = 15, wide = true, typeUpTo = 3600, typedUnit = "s",
                format = ::clock
            ) { form.rest = it }
        }
        if (advancedOn && planWeeks > 1 && type != ADVANCED) SkippedWeeks(form, planWeeks, colors)
        if (linkedToNext != null) SheetButton(
            stringResource(if (linkedToNext) Res.string.unlink_superset else Res.string.link_with_next), colors,
            Modifier.padding(top = 8.dp).fillMaxWidth(), icon = if (linkedToNext) Icons.Rounded.LinkOff else Icons.Rounded.Link,
            danger = linkedToNext, height = 48.dp, onClick = onToggleLink
        )
    }
}

/** The weight the first workout starts from, off until it is wanted. */
@Composable
private fun StartingWeightRows(form: RoutineExerciseForm, weightUnit: String, colors: RedesignColors) {
    val kg = form.startingKg
    val step = if (weightUnit == "kg") 2.5f else 5f
    fun pick(shown: Float) {
        form.startingKg = WeightUnitConverter.convertStorage(shown, weightUnit)
    }
    SheetRows(colors, Modifier.padding(top = 8.dp)) {
        SheetToggleRow(
            stringResource(Res.string.starting_weight), stringResource(Res.string.starting_weight_hint), kg != null, colors
        ) { on -> if (on) pick(step * 8) else form.startingKg = null }
        AnimatedVisibility(kg != null) {
            // Closing, the strip still shows what it had
            var shown by remember { mutableStateOf(step * 8) }
            if (kg != null) shown = WeightUnitConverter.convertDisplay(kg, weightUnit)
            Column {
                SheetRowSeparator(colors, inset = 16.dp)
                DecimalStrip(
                    stringResource(Res.string.one_rep_max_weight), shown, step..step * 160, step, colors, unit = weightUnit,
                    typeUpTo = StartingWeight.MAX_DISPLAY_WEIGHT, format = WeightUnitConverter::format, onPick = ::pick
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SkippedWeeks(form: RoutineExerciseForm, weeks: Int, colors: RedesignColors) {
    FieldLabel(stringResource(Res.string.skip_this_week), colors)
    SheetRows(colors) {
        FlowRow(
            Modifier.padding(start = 10.dp, end = 10.dp, top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            (1..weeks).forEach { week ->
                val skipped = week in form.skippedWeeks
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (skipped) colors.pick else colors.track)
                        .toggleable(skipped, role = Role.Checkbox) { form.skippedWeeks = if (skipped) form.skippedWeeks - week else form.skippedWeeks + week },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        stringResource(Res.string.week_short, week), fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold,
                        color = if (skipped) colors.onPick else colors.on, maxLines = 1
                    )
                }
            }
        }
        Text(
            stringResource(Res.string.skip_weeks_hint), fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, color = colors.onVariant,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp)
        )
    }
}
