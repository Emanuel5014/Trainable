package com.emanuel5014.trainable.ui.screens.analytics

import com.emanuel5014.trainable.ui.components.rememberBarButtonOrigin
import com.emanuel5014.trainable.ui.redesign.deform
import com.emanuel5014.trainable.ui.redesign.pressShrink
import com.emanuel5014.trainable.ui.redesign.redesignClick
import com.emanuel5014.trainable.ui.redesign.rememberRedesignPress
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.local.entity.WorkoutPlanEntity
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.add
import com.emanuel5014.trainable.sharedui.resources.analytics_add_1rm_graphic
import com.emanuel5014.trainable.sharedui.resources.analytics_already_added
import com.emanuel5014.trainable.sharedui.resources.analytics_body_weight
import com.emanuel5014.trainable.sharedui.resources.analytics_body_weight_history
import com.emanuel5014.trainable.sharedui.resources.analytics_category_volume_widget
import com.emanuel5014.trainable.sharedui.resources.analytics_clear
import com.emanuel5014.trainable.sharedui.resources.analytics_gallery_desc_body_weight
import com.emanuel5014.trainable.sharedui.resources.analytics_gallery_desc_calendar
import com.emanuel5014.trainable.sharedui.resources.analytics_gallery_desc_category_volume
import com.emanuel5014.trainable.sharedui.resources.analytics_gallery_desc_comparison
import com.emanuel5014.trainable.sharedui.resources.analytics_gallery_desc_exercise_chart
import com.emanuel5014.trainable.sharedui.resources.analytics_gallery_desc_progress_cards
import com.emanuel5014.trainable.sharedui.resources.analytics_gallery_desc_volume
import com.emanuel5014.trainable.sharedui.resources.analytics_progress_cards
import com.emanuel5014.trainable.sharedui.resources.analytics_remove
import com.emanuel5014.trainable.sharedui.resources.analytics_select_date
import com.emanuel5014.trainable.sharedui.resources.analytics_time_period_comparison
import com.emanuel5014.trainable.sharedui.resources.analytics_time_range
import com.emanuel5014.trainable.sharedui.resources.analytics_total_volume
import com.emanuel5014.trainable.sharedui.resources.analytics_workout_calendar
import com.emanuel5014.trainable.sharedui.resources.body_weight_delete_message
import com.emanuel5014.trainable.sharedui.resources.body_weight_delete_title
import com.emanuel5014.trainable.sharedui.resources.body_weight_log
import com.emanuel5014.trainable.sharedui.resources.cancel
import com.emanuel5014.trainable.sharedui.resources.charts_gallery_text
import com.emanuel5014.trainable.sharedui.resources.charts_go_to
import com.emanuel5014.trainable.sharedui.resources.charts_pick_exercise
import com.emanuel5014.trainable.sharedui.resources.charts_pick_routine
import com.emanuel5014.trainable.sharedui.resources.confirm
import com.emanuel5014.trainable.sharedui.resources.new_chart
import com.emanuel5014.trainable.sharedui.resources.overview_show_all
import com.emanuel5014.trainable.sharedui.resources.save
import com.emanuel5014.trainable.ui.components.dialogs.ConfirmDeleteDialog
import com.emanuel5014.trainable.ui.components.CategoryAvatar
import com.emanuel5014.trainable.ui.components.ExerciseEmptyState
import com.emanuel5014.trainable.ui.components.ExerciseRow
import com.emanuel5014.trainable.ui.components.ExerciseSearchField
import com.emanuel5014.trainable.ui.components.PickerRowGap
import com.emanuel5014.trainable.ui.components.SelectedCheckBadge
import com.emanuel5014.trainable.ui.components.pickerBottomInset
import com.emanuel5014.trainable.ui.components.pickerGroup
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.RedesignSwitch
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetLabel
import com.emanuel5014.trainable.ui.redesign.SheetTitle
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.theme.Error
import com.emanuel5014.trainable.ui.util.DateFormatter
import com.emanuel5014.trainable.util.WeightUnitConverter
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import kotlin.time.Instant

private class GalleryLook(val name: StringResource, val description: StringResource, val icon: ImageVector, val next: StringResource = Res.string.add)

private fun GalleryWidget.look(): GalleryLook = when (this) {
    GalleryWidget.Calendar -> GalleryLook(Res.string.analytics_workout_calendar, Res.string.analytics_gallery_desc_calendar, Icons.Rounded.DateRange)
    GalleryWidget.BodyWeight -> GalleryLook(Res.string.analytics_body_weight, Res.string.analytics_gallery_desc_body_weight, Icons.Rounded.MonitorWeight)
    GalleryWidget.CategoryVolume -> GalleryLook(Res.string.analytics_category_volume_widget, Res.string.analytics_gallery_desc_category_volume, Icons.Rounded.BarChart)
    GalleryWidget.Volume -> GalleryLook(Res.string.analytics_total_volume, Res.string.analytics_gallery_desc_volume, Icons.Rounded.FitnessCenter, Res.string.charts_pick_routine)
    GalleryWidget.ProgressCards -> GalleryLook(Res.string.analytics_progress_cards, Res.string.analytics_gallery_desc_progress_cards, Icons.Rounded.EmojiEvents)
    GalleryWidget.ExerciseChart -> GalleryLook(Res.string.analytics_add_1rm_graphic, Res.string.analytics_gallery_desc_exercise_chart, Icons.AutoMirrored.Rounded.ShowChart, Res.string.charts_pick_exercise)
    GalleryWidget.PeriodComparison -> GalleryLook(Res.string.analytics_time_period_comparison, Res.string.analytics_gallery_desc_comparison, Icons.AutoMirrored.Rounded.CompareArrows)
}

/** The charts the page can take, one to choose, and the button that goes on with it. One already there is shown instead. */
@Composable
internal fun ChartGallerySheet(
    entries: List<GalleryEntry>,
    colors: RedesignColors,
    /** The button over the bar opened it: it grows out of that and goes back into it. */
    fromButton: Boolean,
    onPick: (GalleryWidget) -> Unit,
    onShowPresent: (key: String) -> Unit,
    onDismiss: () -> Unit
) {
    // What was chosen happens on the page, once the sheet is out of its way
    var afterwards by remember { mutableStateOf<(() -> Unit)?>(null) }
    var chosen by rememberSaveable { mutableStateOf(GalleryWidget.ExerciseChart) }
    val entry = entries.first { it.type == chosen }
    RedesignSheet(
        origin = rememberBarButtonOrigin(fromButton),
        colors = colors,
        onDismiss = {
            onDismiss()
            afterwards?.invoke()
            afterwards = null
        },
        header = { SheetTitle(stringResource(Res.string.new_chart), colors) },
        footer = { close ->
            SheetButton(
                label = stringResource(if (entry.presentKey != null) Res.string.charts_go_to else chosen.look().next),
                colors = colors, main = true, modifier = Modifier.weight(1f)
            ) {
                val present = entry.presentKey
                val type = chosen
                afterwards = { if (present != null) onShowPresent(present) else onPick(type) }
                close()
            }
        }
    ) {
        Text(
            stringResource(Res.string.charts_gallery_text), fontSize = 14.sp, lineHeight = 20.sp, color = colors.onVariant,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
        RowGroup(colors, Modifier.selectableGroup()) {
            entries.forEachIndexed { i, item ->
                if (i > 0) RowLine(colors, 66)
                val look = item.type.look()
                ChoiceRow(
                    name = stringResource(look.name),
                    description = stringResource(if (item.presentKey != null) Res.string.analytics_already_added else look.description),
                    icon = look.icon,
                    selected = item.type == chosen,
                    colors = colors
                ) { chosen = item.type }
            }
        }
    }
}

/** Rows joined in one block of a sheet. */
@Composable
private fun RowGroup(colors: RedesignColors, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) =
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(colors.rowBackground), content = content)

@Composable
private fun RowLine(colors: RedesignColors, start: Int = 16) =
    Box(Modifier.fillMaxWidth().padding(start = start.dp).height(1.dp).background(colors.separator))

/** One of a few, with the circle that fills on the chosen one. */
@Composable
private fun ChoiceRow(
    name: String,
    selected: Boolean,
    colors: RedesignColors,
    description: String? = null,
    icon: ImageVector? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (description != null) 68.dp else 56.dp)
            .redesignPress(role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) Box(Modifier.size(40.dp).background(colors.track, CircleShape), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = colors.on, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(name, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (description != null) Text(description, fontSize = 13.sp, lineHeight = 17.sp, color = colors.onVariant)
        }
        Box(
            modifier = Modifier
                .size(24.dp)
                .then(if (selected) Modifier.background(colors.action, CircleShape) else Modifier.border(2.dp, colors.onVariant.copy(alpha = 0.5f), CircleShape)),
            contentAlignment = Alignment.Center
        ) {
            if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.onAction, modifier = Modifier.size(16.dp))
        }
    }
}

/**
 * Picks exercises among the ones with a record: one at a time (the sheet closes), or, with [onClear], as many as wanted,
 * each tap putting one in or out. The rows are the ones of the other exercise pickers.
 */
@Composable
internal fun ChartExercisesSheet(
    title: String,
    exercises: List<PersonalBestUiModel>,
    selectedIds: Set<Int>,
    colors: RedesignColors,
    onPick: (Int) -> Unit,
    onDismiss: () -> Unit,
    onClear: (() -> Unit)? = null
) {
    var query by remember { mutableStateOf("") }
    val shown = remember(query, exercises) {
        if (query.isBlank()) exercises
        else exercises.filter { it.exerciseName.contains(query.trim(), ignoreCase = true) || it.category.contains(query.trim(), ignoreCase = true) }
    }
    RedesignSheet(
        colors = colors,
        onDismiss = onDismiss,
        header = {
            SheetTitle(title, colors, Modifier.weight(1f))
            if (onClear != null && selectedIds.isNotEmpty()) SheetButton("${stringResource(Res.string.analytics_clear)} (${selectedIds.size})", colors, onClick = onClear)
        },
        scrolls = false
    ) { close ->
        ExerciseSearchField(query = query, onQueryChange = { query = it }, modifier = Modifier.padding(horizontal = 20.dp))
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f, fill = false).heightIn(min = 160.dp),
            verticalArrangement = Arrangement.spacedBy(PickerRowGap),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 20.dp + pickerBottomInset())
        ) {
            if (shown.isEmpty()) item(key = "empty") { ExerciseEmptyState() }
            pickerGroup(shown, "exercise", { it.exerciseId }) { exercise, shape ->
                val isSelected = exercise.exerciseId in selectedIds
                ExerciseRow(
                    name = exercise.exerciseName,
                    category = exercise.category,
                    onClick = {
                        onPick(exercise.exerciseId)
                        if (onClear == null) close()
                    },
                    thumbnail = { if (isSelected) SelectedCheckBadge() else CategoryAvatar(exercise.categoryKey, exercise.category) },
                    containerColor = if (isSelected) colors.accent.copy(alpha = 0.16f) else colors.rowBackground,
                    shape = shape,
                    modifier = Modifier.semantics { selected = isSelected }
                )
            }
        }
    }
}

/** The routine a tonnage chart follows, and how far back. */
@Composable
internal fun RoutineChartSheet(
    plans: List<WorkoutPlanEntity>,
    planId: Int,
    period: AnalyticsTimeRange,
    isNew: Boolean,
    colors: RedesignColors,
    onDismiss: () -> Unit,
    onConfirm: (Int, AnalyticsTimeRange) -> Unit
) {
    var chosen by remember { mutableStateOf(planId) }
    var range by remember { mutableStateOf(period) }
    RedesignSheet(
        colors = colors,
        onDismiss = onDismiss,
        header = { SheetTitle(stringResource(Res.string.charts_pick_routine), colors) },
        footer = { close ->
            SheetButton(
                stringResource(if (isNew) Res.string.add else Res.string.save), colors, main = true, modifier = Modifier.weight(1f),
                enabled = plans.any { it.id == chosen }
            ) { onConfirm(chosen, range); close() }
        }
    ) {
        SheetLabel(stringResource(Res.string.analytics_time_range), colors)
        RedesignSwitch(AnalyticsTimeRange.entries.map { it to stringResource(it.labelResId) }, range, { range = it }, colors)
        RowGroup(colors, Modifier.padding(top = 4.dp).selectableGroup()) {
            plans.forEachIndexed { i, plan ->
                if (i > 0) RowLine(colors)
                ChoiceRow(plan.nome, plan.id == chosen, colors) { chosen = plan.id }
            }
        }
    }
}

private const val WEIGHTS_SHOWN = 8

/** Logs the body weight of a day, and lists the ones already logged, each to be taken away. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BodyWeightSheet(
    input: String,
    log: List<AnalyticsChartPoint>,
    weightUnit: String,
    colors: RedesignColors,
    onInputChange: (String) -> Unit,
    onSave: (Long) -> Unit,
    onDelete: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val today = remember { Clock.System.now().toEpochMilliseconds() }
    // Null is now; another day is logged at its noon
    var day by remember { mutableStateOf<Long?>(null) }
    var pickDay by remember { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<AnalyticsChartPoint?>(null) }
    var all by remember { mutableStateOf(false) }
    val valid = (input.replace(',', '.').toFloatOrNull() ?: 0f) > 0f
    val label = stringResource(Res.string.analytics_body_weight)

    RedesignSheet(
        colors = colors,
        onDismiss = onDismiss,
        header = { SheetTitle(stringResource(Res.string.body_weight_log), colors) }
    ) { close ->
        val save = { if (valid) { onSave(day ?: Clock.System.now().toEpochMilliseconds()); close() } }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(colors.rowBackground)
                .padding(start = 20.dp, end = 14.dp, top = 14.dp, bottom = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(Modifier.weight(1f)) {
                val figure = LocalTextStyle.current.merge(fontSize = 44.sp, lineHeight = 52.sp, fontWeight = FontWeight.Medium, letterSpacing = (-1.2).sp, color = colors.on)
                BasicTextField(
                    value = input,
                    onValueChange = onInputChange,
                    singleLine = true,
                    textStyle = figure,
                    cursorBrush = SolidColor(colors.accent),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { save() }),
                    modifier = Modifier.weight(1f, fill = false).widthIn(min = 64.dp).alignByBaseline().semantics { contentDescription = "$label, $weightUnit" },
                    decorationBox = { field ->
                        Box {
                            if (input.isEmpty()) Text(
                                log.firstOrNull()?.let { WeightUnitConverter.format(it.value) } ?: "0", style = figure,
                                color = colors.onVariant.copy(alpha = 0.5f), maxLines = 1
                            )
                            field()
                        }
                    }
                )
                Text(
                    weightUnit, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant,
                    modifier = Modifier.padding(start = 6.dp).alignByBaseline()
                )
            }
            ChoiceChip(DateFormatter.formatShort(day ?: today), stringResource(Res.string.analytics_select_date), colors) { pickDay = true }
        }
        SheetButton(stringResource(Res.string.save), colors, Modifier.fillMaxWidth(), main = true, enabled = valid) { save() }

        if (log.isNotEmpty()) {
            SheetLabel(stringResource(Res.string.analytics_body_weight_history), colors, Modifier.padding(top = 10.dp))
            RowGroup(colors) {
                val rows = if (all) log else log.take(WEIGHTS_SHOWN)
                rows.forEachIndexed { i, entry ->
                    if (i > 0) RowLine(colors)
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = 16.dp, end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            DateFormatter.format(entry.timestamp), fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium,
                            color = colors.onVariant, modifier = Modifier.weight(1f)
                        )
                        Text(WeightUnitConverter.formatWithUnit(entry.value, weightUnit), fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on)
                        DeleteCircle(colors, Modifier.padding(start = 6.dp)) { toDelete = entry }
                    }
                }
            }
            if (log.size > WEIGHTS_SHOWN && !all) SheetButton(
                "${stringResource(Res.string.overview_show_all)} (${log.size})", colors, Modifier.align(Alignment.CenterHorizontally)
            ) { all = true }
        }
    }

    toDelete?.let { entry ->
        ConfirmDeleteDialog(
            title = stringResource(Res.string.body_weight_delete_title),
            message = stringResource(
                Res.string.body_weight_delete_message,
                WeightUnitConverter.formatWithUnit(entry.value, weightUnit),
                DateFormatter.formatShort(entry.timestamp)
            ),
            onConfirm = { toDelete = null; onDelete(entry.id) },
            onDismiss = { toDelete = null }
        )
    }
    if (pickDay) {
        val picker = rememberDatePickerState(
            initialSelectedDateMillis = day ?: today,
            // The picker counts its days in UTC
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= today + 14 * 3_600_000L
            }
        )
        DatePickerDialog(
            onDismissRequest = { pickDay = false },
            confirmButton = {
                TextButton(onClick = {
                    pickDay = false
                    day = picker.selectedDateMillis?.let(::pickedNoon)
                }) { Text(stringResource(Res.string.confirm)) }
            },
            dismissButton = { TextButton(onClick = { pickDay = false }) { Text(stringResource(Res.string.cancel)) } }
        ) { DatePicker(state = picker) }
    }
}

/** The moment a weight of the day picked is logged at: now for today, otherwise the noon of that day here. */
private fun pickedNoon(utcMillis: Long): Long? {
    val zone = TimeZone.currentSystemDefault()
    val date = Instant.fromEpochMilliseconds(utcMillis).toLocalDateTime(TimeZone.UTC).date
    if (date == Clock.System.now().toLocalDateTime(zone).date) return null
    return date.atTime(LocalTime(12, 0)).toInstant(zone).toEpochMilliseconds()
}

/** The small red button that takes a row away, 44 dp to the touch. */
@Composable
internal fun DeleteCircle(colors: RedesignColors, modifier: Modifier = Modifier, description: String = stringResource(Res.string.analytics_remove), onClick: () -> Unit) {
    val press = rememberRedesignPress()
    Box(
        modifier = modifier.size(Redesign.TopControl).redesignClick(press, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.pressShrink(press).size(32.dp).background(colors.track, press.deform(CircleShape)), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = description, tint = Error, modifier = Modifier.size(18.dp))
        }
    }
}
