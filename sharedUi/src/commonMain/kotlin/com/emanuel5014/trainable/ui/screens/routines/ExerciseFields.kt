package com.emanuel5014.trainable.ui.screens.routines

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.domain.prescription.RepRange
import com.emanuel5014.trainable.domain.prescription.RepsDraft
import com.emanuel5014.trainable.domain.prescription.RepsError
import com.emanuel5014.trainable.domain.prescription.RepsMode
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.duration
import com.emanuel5014.trainable.sharedui.resources.exercise_duration_sets
import com.emanuel5014.trainable.sharedui.resources.exercise_rest
import com.emanuel5014.trainable.sharedui.resources.exercise_rest_between
import com.emanuel5014.trainable.sharedui.resources.exercise_sets_reps
import com.emanuel5014.trainable.sharedui.resources.exercise_sets_reps_time
import com.emanuel5014.trainable.sharedui.resources.exercise_sets_time
import com.emanuel5014.trainable.sharedui.resources.exercise_target_time
import com.emanuel5014.trainable.sharedui.resources.reps
import com.emanuel5014.trainable.sharedui.resources.reps_fixed_hint
import com.emanuel5014.trainable.sharedui.resources.reps_goal_label
import com.emanuel5014.trainable.sharedui.resources.reps_hint
import com.emanuel5014.trainable.sharedui.resources.reps_list_error
import com.emanuel5014.trainable.sharedui.resources.reps_maximum
import com.emanuel5014.trainable.sharedui.resources.reps_minimum
import com.emanuel5014.trainable.sharedui.resources.reps_mode_fixed
import com.emanuel5014.trainable.sharedui.resources.reps_mode_per_set
import com.emanuel5014.trainable.sharedui.resources.reps_mode_range
import com.emanuel5014.trainable.sharedui.resources.reps_number_error
import com.emanuel5014.trainable.sharedui.resources.reps_per_set_field
import com.emanuel5014.trainable.sharedui.resources.reps_range_error
import com.emanuel5014.trainable.sharedui.resources.reps_range_hint
import com.emanuel5014.trainable.sharedui.resources.reps_scheme
import com.emanuel5014.trainable.sharedui.resources.sets
import com.emanuel5014.trainable.ui.components.ExerciseTypeOption
import com.emanuel5014.trainable.ui.components.exerciseTypeOptions
import com.emanuel5014.trainable.ui.redesign.FieldLabel
import com.emanuel5014.trainable.ui.redesign.IntStrip
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignField
import com.emanuel5014.trainable.ui.redesign.RedesignSwitch
import com.emanuel5014.trainable.ui.redesign.SheetRowSeparator
import com.emanuel5014.trainable.ui.redesign.SheetRows
import com.emanuel5014.trainable.ui.redesign.redesignButton
import kotlinx.coroutines.flow.firstOrNull
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

internal const val MaxSets = 20
internal const val MaxCardioMinutes = 240
internal const val MaxSeconds = 600

/** "1:30" for ninety seconds. */
internal fun clock(seconds: Int): String = "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"

/** The exercise being written, with its [tile]; a tap picks another. */
@Composable
internal fun ExerciseChoice(
    title: String,
    subtitle: String?,
    tile: (@Composable () -> Unit)?,
    colors: RedesignColors,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .redesignButton(RoundedCornerShape(28.dp), colors.rowBackground, onClick = onClick)
            .heightIn(min = 60.dp)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (tile != null) tile()
        else Box(Modifier.size(36.dp).background(colors.tile, CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.FitnessCenter, contentDescription = null, tint = colors.onTile, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on)
            if (!subtitle.isNullOrBlank()) Text(
                subtitle, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium, color = colors.onVariant
            )
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.onVariant, modifier = Modifier.size(22.dp))
    }
}

/** How the exercise is done, two by two, and what the chosen way means. */
@Composable
internal fun TypeTiles(selected: String, advancedOn: Boolean, colors: RedesignColors, onSelect: (String) -> Unit) {
    val options = remember(advancedOn) { exerciseTypeOptions(advancedOn) }
    SheetRows(colors) {
        Column(Modifier.padding(6.dp).selectableGroup(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            options.chunked(if (options.size == 4) 2 else options.size).forEach { row ->
                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { TypeTile(it, it.type == selected, colors) { onSelect(it.type) } }
                }
            }
        }
        options.firstOrNull { it.type == selected }?.let { option ->
            Text(
                stringResource(option.hint), fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, color = colors.onVariant,
                modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 12.dp)
            )
        }
    }
}

@Composable
private fun RowScope.TypeTile(option: ExerciseTypeOption, selected: Boolean, colors: RedesignColors, onClick: () -> Unit) {
    val body by animateColorAsState(if (selected) colors.pick else colors.track, label = "type")
    val ink by animateColorAsState(if (selected) colors.onPick else colors.on, label = "type_ink")
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(RoundedCornerShape(22.dp))
            .background(body)
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 76.dp)
            .padding(horizontal = 6.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
    ) {
        Box(Modifier.size(30.dp).background(ink.copy(alpha = 0.16f), CircleShape), contentAlignment = Alignment.Center) {
            Icon(option.icon, contentDescription = null, tint = ink, modifier = Modifier.size(18.dp))
        }
        Text(
            stringResource(option.label), fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold, color = ink, textAlign = TextAlign.Center
        )
    }
}

/** The same reps in every set, a range to grow through, or a number for each set. */
@Composable
internal fun RepsFields(reps: RepsDraft, sets: Int, colors: RedesignColors, onReps: (RepsDraft) -> Unit, onSets: (Int) -> Unit) {
    val error = reps.error

    // The shortest rep can not be over the longest: the other end makes room
    fun pickMin(value: Int) {
        val max = reps.max.toIntOrNull()
        onReps(reps.withMin(value.toString()).let { if (max != null && max <= value) it.withMax((value + 1).toString()) else it })
    }

    fun pickMax(value: Int) {
        val min = reps.min.toIntOrNull()
        onReps(reps.withMax(value.toString()).let { if (min != null && min >= value) it.withMin((value - 1).toString()) else it })
    }

    FieldLabel(stringResource(Res.string.reps_scheme), colors)
    SheetRows(colors) {
        RedesignSwitch(
            options = listOf(
                RepsMode.FIXED to stringResource(Res.string.reps_mode_fixed),
                RepsMode.RANGE to stringResource(Res.string.reps_mode_range),
                RepsMode.PER_SET to stringResource(Res.string.reps_mode_per_set)
            ),
            selected = reps.mode,
            onSelect = { onReps(reps.withMode(it)) },
            colors = colors,
            modifier = Modifier.padding(6.dp)
        )
        Text(
            stringResource(
                when (error) {
                    RepsError.NOT_A_NUMBER -> Res.string.reps_number_error
                    RepsError.MAX_NOT_ABOVE_MIN -> Res.string.reps_range_error
                    RepsError.BAD_LIST -> Res.string.reps_list_error
                    null -> when (reps.mode) {
                        RepsMode.FIXED -> Res.string.reps_fixed_hint
                        RepsMode.RANGE -> Res.string.reps_range_hint
                        RepsMode.PER_SET -> Res.string.reps_hint
                    }
                }
            ),
            fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium,
            color = if (error != null) MaterialTheme.colorScheme.error else colors.onVariant,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 12.dp)
        )
    }
    FieldLabel(stringResource(Res.string.exercise_sets_reps), colors)
    SheetRows(colors) {
        Strip(Res.string.sets, sets, 1..MaxSets, colors, typeUpTo = 99, onPick = onSets)
        SheetRowSeparator(colors, inset = 16.dp)
        when (reps.mode) {
            RepsMode.FIXED -> Strip(Res.string.reps, reps.fixed.toIntOrNull() ?: RepsDraft.DEFAULT_REPS, 1..RepRange.MAX_REPS, colors) {
                onReps(reps.withFixed(it.toString()))
            }
            RepsMode.RANGE -> {
                Strip(Res.string.reps_minimum, reps.min.toIntOrNull() ?: 1, 1..RepRange.MAX_REPS - 1, colors, onPick = ::pickMin)
                SheetRowSeparator(colors, inset = 16.dp)
                Strip(Res.string.reps_maximum, reps.max.toIntOrNull() ?: 2, 2..RepRange.MAX_REPS, colors, onPick = ::pickMax)
            }
            RepsMode.PER_SET -> Column(Modifier.padding(start = 10.dp, end = 10.dp, bottom = 10.dp)) {
                FieldLabel(stringResource(Res.string.reps_per_set_field), colors, Modifier.padding(bottom = 6.dp))
                RedesignField(
                    reps.list,
                    { text ->
                        val typed = reps.withList(text)
                        onReps(typed)
                        // The list also says how many sets there are
                        typed.perSetCount?.let(onSets)
                    },
                    stringResource(Res.string.reps_per_set_field), colors, placeholder = "8-6-4-2"
                )
            }
        }
    }
}

/** A number of an exercise, slid to. */
@Composable
internal fun Strip(
    label: StringResource,
    value: Int,
    range: IntRange,
    colors: RedesignColors,
    unit: String? = null,
    step: Int = 1,
    typeUpTo: Int = range.last,
    onPick: (Int) -> Unit
) = IntStrip(stringResource(label), value, range, colors, unit = unit, step = step, typeUpTo = typeUpTo, onPick = onPick)

/** The sets of an exercise held for a time. */
@Composable
internal fun TimeFields(sets: Int, seconds: Int, colors: RedesignColors, onSets: (Int) -> Unit, onSeconds: (Int) -> Unit) {
    FieldLabel(stringResource(Res.string.exercise_sets_time), colors)
    SheetRows(colors) {
        Strip(Res.string.sets, sets, 1..MaxSets, colors, typeUpTo = 99, onPick = onSets)
        SheetRowSeparator(colors, inset = 16.dp)
        Strip(Res.string.exercise_target_time, seconds, 5..MaxSeconds, colors, unit = "s", step = 5, typeUpTo = 3600, onPick = onSeconds)
    }
}

/** The sets of an exercise done as many times as it goes in a time. */
@Composable
internal fun TimeAndRepsFields(
    sets: Int, repsGoal: Int, seconds: Int, colors: RedesignColors, onSets: (Int) -> Unit, onReps: (Int) -> Unit, onSeconds: (Int) -> Unit
) {
    FieldLabel(stringResource(Res.string.exercise_sets_reps_time), colors)
    SheetRows(colors) {
        Strip(Res.string.sets, sets, 1..MaxSets, colors, typeUpTo = 99, onPick = onSets)
        SheetRowSeparator(colors, inset = 16.dp)
        Strip(Res.string.reps_goal_label, repsGoal, 1..RepRange.MAX_REPS, colors, typeUpTo = 999, onPick = onReps)
        SheetRowSeparator(colors, inset = 16.dp)
        Strip(Res.string.exercise_target_time, seconds, 5..MaxSeconds, colors, unit = "s", step = 5, typeUpTo = 3600, onPick = onSeconds)
    }
}

/** How long a cardio lasts, and how many times. */
@Composable
internal fun CardioFields(minutes: Int, sets: Int, colors: RedesignColors, onMinutes: (Int) -> Unit, onSets: (Int) -> Unit) {
    FieldLabel(stringResource(Res.string.exercise_duration_sets), colors)
    SheetRows(colors) {
        Strip(Res.string.duration, minutes, 1..MaxCardioMinutes, colors, unit = "min", typeUpTo = 999, onPick = onMinutes)
        SheetRowSeparator(colors, inset = 16.dp)
        Strip(Res.string.sets, sets, 1..MaxSets, colors, onPick = onSets)
    }
}

/** The rest after a set. */
@Composable
internal fun RestFields(rest: Int, colors: RedesignColors, onRest: (Int) -> Unit) {
    FieldLabel(stringResource(Res.string.exercise_rest), colors)
    SheetRows(colors) {
        IntStrip(
            stringResource(Res.string.exercise_rest_between), rest, 0..MaxSeconds, colors, step = 15, wide = true, typeUpTo = 3600, typedUnit = "s",
            format = ::clock, onPick = onRest
        )
    }
}
