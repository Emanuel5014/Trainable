package com.emanuel5014.trainable.ui.screens.routines

import androidx.compose.runtime.DisposableEffect
import com.emanuel5014.trainable.ui.components.NavBarActionManager
import com.emanuel5014.trainable.ui.redesign.BarButtonOrigin
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.local.entity.WorkoutPlanEntity
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.auto_advance_week
import com.emanuel5014.trainable.sharedui.resources.auto_advance_week_desc
import com.emanuel5014.trainable.sharedui.resources.cancel
import com.emanuel5014.trainable.sharedui.resources.create
import com.emanuel5014.trainable.sharedui.resources.create_routine
import com.emanuel5014.trainable.sharedui.resources.date_set
import com.emanuel5014.trainable.sharedui.resources.edit_routine
import com.emanuel5014.trainable.sharedui.resources.expiration_date
import com.emanuel5014.trainable.sharedui.resources.new_routine
import com.emanuel5014.trainable.sharedui.resources.program_current_week
import com.emanuel5014.trainable.sharedui.resources.routine_name
import com.emanuel5014.trainable.sharedui.resources.routine_notes
import com.emanuel5014.trainable.sharedui.resources.save
import com.emanuel5014.trainable.sharedui.resources.schedule_days
import com.emanuel5014.trainable.sharedui.resources.start_date
import com.emanuel5014.trainable.sharedui.resources.update_plan
import com.emanuel5014.trainable.sharedui.resources.weekly_program
import com.emanuel5014.trainable.sharedui.resources.weekly_program_desc
import com.emanuel5014.trainable.sharedui.resources.weeks_count
import com.emanuel5014.trainable.ui.components.LocalAdvancedProgramming
import com.emanuel5014.trainable.ui.components.LocalHapticsSetting
import com.emanuel5014.trainable.ui.redesign.DateWheelDialog
import com.emanuel5014.trainable.ui.redesign.FieldLabel
import com.emanuel5014.trainable.ui.redesign.NumberStrip
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignDays
import com.emanuel5014.trainable.ui.redesign.RedesignField
import com.emanuel5014.trainable.ui.redesign.RedesignPickField
import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetRowSeparator
import com.emanuel5014.trainable.ui.redesign.SheetTitle
import com.emanuel5014.trainable.ui.redesign.SheetToggleRow
import com.emanuel5014.trainable.ui.util.DateFormatter
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.isoDayNumber
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

/** What the routine sheet is editing: empty for a new one, or the values of [plan]. */
@Stable
internal class RoutineForm(plan: WorkoutPlanEntity? = null) {
    var name by mutableStateOf(plan?.nome.orEmpty())
    var note by mutableStateOf(plan?.note.orEmpty())
    var start by mutableLongStateOf(plan?.dataInizio ?: Clock.System.now().toEpochMilliseconds())
    var end by mutableStateOf(plan?.dataFine)
    var days by mutableStateOf(scheduledDayIndexes(plan?.giorniSettimana).map { DayOfWeek.entries[it] }.toSet())
    var weeks by mutableIntStateOf(plan?.weeksCount ?: 1)
    var currentWeek by mutableIntStateOf(plan?.currentWeek ?: 1)
    var autoAdvance by mutableStateOf(plan?.autoAdvanceWeek ?: true)

    /** How many weeks turning the weekly programme on goes back to. */
    private val weeksWhenOn = maxOf(4, plan?.weeksCount ?: 1)

    val cleanName: String get() = name.trim()
    val cleanNote: String? get() = note.trim().ifBlank { null }

    /** The days as the routine keeps them ("1,4"), null when there are none. */
    val daysCsv: String? get() = days.map { it.isoDayNumber }.sorted().joinToString(",").ifEmpty { null }

    fun programme(on: Boolean) = pickWeeks(if (on) weeksWhenOn else 1)

    fun pickWeeks(count: Int) {
        weeks = count
        currentWeek = currentWeek.coerceAtMost(count)
    }
}

/** "New routine": from a quick workout ([onFromWorkout]) or from scratch. */
@Composable
internal fun NewRoutineSheet(colors: RedesignColors, onFromWorkout: () -> Unit, onCreate: (RoutineForm) -> Unit, onDismiss: () -> Unit) {
    val form = remember { RoutineForm() }
    val origin = remember { NavBarActionManager.buttonPlace?.let { BarButtonOrigin(it, { NavBarActionManager.buttonCorner }, NavBarActionManager.buttonWords) } }
    DisposableEffect(origin) {
        NavBarActionManager.openedInto = origin
        onDispose { NavBarActionManager.openedInto = null }
    }
    RedesignSheet(
        // It is the button over the bar that opens into the sheet
        origin = origin,
        colors = colors,
        onDismiss = onDismiss,
        header = { SheetTitle(stringResource(Res.string.create_routine), stringResource(Res.string.new_routine), colors) },
        footer = { close ->
            SheetButton(
                stringResource(Res.string.create), colors, Modifier.weight(1f), icon = Icons.Rounded.Check, main = true,
                enabled = form.cleanName.isNotEmpty()
            ) {
                onCreate(form)
                close()
            }
        }
    ) {
        RoutineFromWorkoutOption(colors, onFromWorkout)
        RoutineFields(form, colors)
    }
}

/** The same sheet for a routine that exists, with its weekly programme when advanced programming is on. */
@Composable
internal fun EditRoutineSheet(plan: WorkoutPlanEntity, maxWeeks: Int, colors: RedesignColors, onSave: (RoutineForm) -> Unit, onDismiss: () -> Unit) {
    val form = remember(plan.id) { RoutineForm(plan) }
    val advanced = LocalAdvancedProgramming.current
    RedesignSheet(
        colors = colors,
        onDismiss = onDismiss,
        header = { SheetTitle(stringResource(Res.string.edit_routine), stringResource(Res.string.update_plan), colors) },
        footer = { close ->
            SheetButton(stringResource(Res.string.cancel), colors, Modifier.weight(1f), height = 56.dp, onClick = close)
            SheetButton(
                stringResource(Res.string.save), colors, Modifier.weight(1f), icon = Icons.Rounded.Check, main = true,
                enabled = form.cleanName.isNotEmpty()
            ) {
                onSave(form)
                close()
            }
        }
    ) {
        RoutineFields(form, colors) { if (advanced) WeeklyProgramme(form, maxWeeks, colors) }
    }
}

@Composable
private fun ColumnScope.RoutineFields(form: RoutineForm, colors: RedesignColors, more: @Composable () -> Unit = {}) {
    val haptic = LocalHapticFeedback.current
    val hapticEnabled by LocalHapticsSetting.current.collectAsState(initial = true)
    var pickingStart by remember { mutableStateOf(false) }
    var pickingEnd by remember { mutableStateOf(false) }

    FieldLabel(stringResource(Res.string.routine_name), colors)
    RedesignField(form.name, { form.name = it }, stringResource(Res.string.routine_name), colors)
    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        RedesignPickField(stringResource(Res.string.start_date), DateFormatter.format(form.start), colors, Modifier.weight(1f)) {
            pickingStart = true
        }
        RedesignPickField(
            stringResource(Res.string.expiration_date), form.end?.let { DateFormatter.format(it) } ?: stringResource(Res.string.date_set),
            colors, Modifier.weight(1f), chosen = form.end != null
        ) { pickingEnd = true }
    }
    FieldLabel(stringResource(Res.string.schedule_days), colors)
    RedesignDays(form.days, colors) { day ->
        if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        form.days = if (day in form.days) form.days - day else form.days + day
    }
    more()
    FieldLabel(stringResource(Res.string.routine_notes), colors)
    RedesignField(form.note, { form.note = it }, stringResource(Res.string.routine_notes), colors, singleLine = false)

    if (pickingStart) DateWheelDialog(
        stringResource(Res.string.start_date), form.start, colors, onDismiss = { pickingStart = false }
    ) {
        form.start = it
        pickingStart = false
    }
    if (pickingEnd) DateWheelDialog(
        stringResource(Res.string.expiration_date), form.end ?: Clock.System.now().toEpochMilliseconds(), colors,
        onDismiss = { pickingEnd = false },
        onRemove = if (form.end == null) null else {
            {
                form.end = null
                pickingEnd = false
            }
        }
    ) {
        form.end = it
        pickingEnd = false
    }
}

@Composable
private fun WeeklyProgramme(form: RoutineForm, maxWeeks: Int, colors: RedesignColors) {
    Column(
        Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(colors.rowBackground)
    ) {
        SheetToggleRow(
            stringResource(Res.string.weekly_program), stringResource(Res.string.weekly_program_desc), form.weeks > 1, colors,
            onCheckedChange = form::programme
        )
        AnimatedVisibility(form.weeks > 1) {
            Column {
                // Closing, the card still shows what it had: one week is out of the wheel's range
                val weeks = form.weeks.coerceAtLeast(2)
                SheetRowSeparator(colors, inset = 16.dp)
                WheelLabel(stringResource(Res.string.weeks_count), colors)
                NumberStrip(weeks, 2..maxWeeks, { form.pickWeeks(it) }, stringResource(Res.string.weeks_count), colors)
                SheetRowSeparator(colors, inset = 16.dp)
                WheelLabel(stringResource(Res.string.program_current_week), colors)
                NumberStrip(
                    form.currentWeek.coerceAtMost(weeks), 1..weeks, { form.currentWeek = it }, stringResource(Res.string.program_current_week), colors
                )
                SheetRowSeparator(colors, inset = 16.dp)
                SheetToggleRow(
                    stringResource(Res.string.auto_advance_week), stringResource(Res.string.auto_advance_week_desc), form.autoAdvance, colors
                ) { form.autoAdvance = it }
            }
        }
    }
}

/** The name of a wheel inside a card, over it. */
@Composable
internal fun WheelLabel(text: String, colors: RedesignColors) = Text(
    text, fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold, color = colors.on,
    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp)
)
