package com.emanuel5014.trainable.ui.screens.history.export

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.emanuel5014.trainable.ui.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.repository.UserPreferencesRepository
import com.emanuel5014.trainable.data.repository.WorkoutRepository
import com.emanuel5014.trainable.domain.csvimport.CsvRowKinds
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.csv_export_add_exercise
import com.emanuel5014.trainable.sharedui.resources.csv_export_all
import com.emanuel5014.trainable.sharedui.resources.csv_export_all_exercises
import com.emanuel5014.trainable.sharedui.resources.csv_export_all_exercises_hint
import com.emanuel5014.trainable.sharedui.resources.csv_export_button
import com.emanuel5014.trainable.sharedui.resources.csv_export_deload
import com.emanuel5014.trainable.sharedui.resources.csv_export_deload_hint
import com.emanuel5014.trainable.sharedui.resources.csv_export_done_count
import com.emanuel5014.trainable.sharedui.resources.csv_export_empty
import com.emanuel5014.trainable.sharedui.resources.csv_export_exercise_workouts
import com.emanuel5014.trainable.sharedui.resources.csv_export_exercises
import com.emanuel5014.trainable.sharedui.resources.csv_export_include
import com.emanuel5014.trainable.sharedui.resources.csv_export_last_3_months
import com.emanuel5014.trainable.sharedui.resources.csv_export_last_year
import com.emanuel5014.trainable.sharedui.resources.csv_export_no_exercises
import com.emanuel5014.trainable.sharedui.resources.csv_export_pick_exercises
import com.emanuel5014.trainable.sharedui.resources.csv_export_pick_hint
import com.emanuel5014.trainable.sharedui.resources.csv_export_routines
import com.emanuel5014.trainable.sharedui.resources.csv_export_rows
import com.emanuel5014.trainable.sharedui.resources.csv_export_subtitle
import com.emanuel5014.trainable.sharedui.resources.csv_export_title
import com.emanuel5014.trainable.sharedui.resources.csv_export_type
import com.emanuel5014.trainable.sharedui.resources.csv_export_type_all
import com.emanuel5014.trainable.sharedui.resources.csv_export_type_cardio
import com.emanuel5014.trainable.sharedui.resources.csv_export_type_strength
import com.emanuel5014.trainable.sharedui.resources.csv_export_warmup
import com.emanuel5014.trainable.sharedui.resources.csv_export_warmup_hint
import com.emanuel5014.trainable.sharedui.resources.csv_export_workouts
import com.emanuel5014.trainable.sharedui.resources.data_backup
import com.emanuel5014.trainable.sharedui.resources.done
import com.emanuel5014.trainable.sharedui.resources.history_filter_any_time
import com.emanuel5014.trainable.sharedui.resources.history_filter_last_30_days
import com.emanuel5014.trainable.sharedui.resources.history_filter_period
import com.emanuel5014.trainable.sharedui.resources.history_filter_reset
import com.emanuel5014.trainable.sharedui.resources.history_filter_this_year
import com.emanuel5014.trainable.sharedui.resources.no_routine
import com.emanuel5014.trainable.sharedui.resources.search_exercises
import com.emanuel5014.trainable.ui.components.SheetSearchField
import com.emanuel5014.trainable.ui.components.sheetGroup
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.RedesignSwitch
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetTitle
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.screens.history.ChipGroup
import com.emanuel5014.trainable.ui.screens.history.CustomRangeRow
import com.emanuel5014.trainable.ui.screens.history.FilterOptionChip
import com.emanuel5014.trainable.ui.screens.history.HistoryDateRangeDialog
import com.emanuel5014.trainable.ui.screens.history.RoutinePickerChoice
import com.emanuel5014.trainable.ui.screens.history.RoutinePickerSection
import com.emanuel5014.trainable.ui.screens.history.SectionLabel
import com.emanuel5014.trainable.ui.screens.settings.RowTextInset
import com.emanuel5014.trainable.ui.screens.settings.SettingsChoiceRow
import com.emanuel5014.trainable.ui.screens.settings.SettingsRow
import com.emanuel5014.trainable.ui.screens.settings.SettingsSheetRows
import com.emanuel5014.trainable.ui.screens.settings.SettingsToggleRow
import com.emanuel5014.trainable.ui.screens.settings.formatGroupedWhole
import com.emanuel5014.trainable.ui.util.DateFormatter
import kotlin.time.Clock
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Saves a CSV the user names the place of: Android's file picker, iOS's document picker. */
fun interface CsvFileSaver {
    /** Asks where to save [fileName], then writes what [csv] returns there; [onSaved] runs once it is written. */
    fun save(fileName: String, csv: suspend () -> String, onSaved: () -> Unit)
}

/** What the export reads the history from and writes it with (on iOS a repository that names the techniques). */
class HistoryCsvExportDeps(
    val repository: WorkoutRepository,
    val preferences: UserPreferencesRepository
)

/**
 * The CSV export sheet of Settings, starting from the whole history. The file has the format of the whole-history
 * export, so it can be imported back.
 */
@Composable
fun HistoryCsvExportHost(
    deps: HistoryCsvExportDeps,
    languageCode: String,
    saver: CsvFileSaver,
    onDismiss: () -> Unit,
    initial: HistoryCsvSelection = HistoryCsvSelection()
) {
    val scope = rememberCoroutineScope()
    val noRoutine = stringResource(Res.string.no_routine)
    val state = remember(deps, languageCode) {
        HistoryCsvExportState(deps.repository, deps.preferences, languageCode, initial, scope, noRoutine)
    }
    HistoryCsvExportSheet(state = state, saver = saver, onDismiss = onDismiss)
}

@Composable
fun HistoryCsvExportSheet(state: HistoryCsvExportState, saver: CsvFileSaver, onDismiss: () -> Unit) {
    val ui by state.ui.collectAsState()
    val colors = rememberRedesignColors()
    val selection = ui.selection
    var pickingDates by remember { mutableStateOf(false) }
    var pickingExercises by rememberSaveable { mutableStateOf(false) }

    RedesignSheet(
        colors = colors,
        onDismiss = onDismiss,
        header = {
            SheetTitle(stringResource(Res.string.data_backup), stringResource(Res.string.csv_export_title), colors, Modifier.weight(1f))
            if (selection != HistoryCsvSelection()) ResetButton(state::reset)
        },
        footer = { close ->
            SheetButton(
                stringResource(Res.string.csv_export_button), colors, Modifier.weight(1f), icon = Icons.Rounded.FileDownload, main = true,
                enabled = ui.workouts > 0 && !ui.exporting && !ui.loading
            ) { saver.save(ui.fileName, { state.csv() }, close) }
        },
        spacing = 0.dp
    ) {
        Text(
            stringResource(Res.string.csv_export_subtitle), fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium, color = colors.onVariant,
            modifier = Modifier.padding(horizontal = 6.dp)
        )
        RoutinesSection(ui, state::update)
        PeriodSection(selection, state::update) { pickingDates = true }
        ExercisesSection(ui, state::update) { pickingExercises = true }
        SectionLabel(stringResource(Res.string.csv_export_type))
        RedesignSwitch(
            listOf(
                CsvRowKinds.ALL to stringResource(Res.string.csv_export_type_all),
                CsvRowKinds.STRENGTH to stringResource(Res.string.csv_export_type_strength),
                CsvRowKinds.CARDIO to stringResource(Res.string.csv_export_type_cardio)
            ),
            selection.rows.kinds, { kind -> state.update { it.copy(rows = it.rows.copy(kinds = kind)) } }, colors
        )
        IncludeSection(ui, state::update)
        FileSummary(ui, colors)
    }

    if (pickingExercises) ExercisesSheet(ui, state::update) { pickingExercises = false }
    if (pickingDates) HistoryDateRangeDialog(
        onDismiss = { pickingDates = false },
        onPicked = { from, to -> state.update { it.copy(startDate = from, endDate = to) } }
    )
}

/** Takes every choice away. */
@Composable
private fun ResetButton(onClick: () -> Unit) = Box(
    modifier = Modifier.height(Redesign.TopControl).clip(CircleShape).redesignPress(role = Role.Button, onClick = onClick).padding(horizontal = 14.dp),
    contentAlignment = Alignment.Center
) {
    Text(
        stringResource(Res.string.history_filter_reset), fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.ExtraBold,
        color = MaterialTheme.colorScheme.error
    )
}

/** The export's choice of routines: any mix of routines, whole groups and "no routine"; none at all is every workout. */
private class MultiRoutineChoice(
    private val selection: HistoryCsvSelection,
    private val onChange: ((HistoryCsvSelection) -> HistoryCsvSelection) -> Unit
) : RoutinePickerChoice {
    override fun groupPicked(groupId: Int) = groupId in selection.groupIds
    override fun routinePicked(planId: Int) = planId in selection.planIds
    override val noRoutinePicked get() = selection.noRoutine
    override fun toggleGroup(groupId: Int) = onChange { it.copy(groupIds = it.groupIds.toggle(groupId)) }
    override fun toggleRoutine(planId: Int) = onChange { it.copy(planIds = it.planIds.toggle(planId)) }
    override fun toggleNoRoutine() = onChange { it.copy(noRoutine = !it.noRoutine) }
}

@Composable
private fun RoutinesSection(ui: HistoryCsvExportUi, onChange: ((HistoryCsvSelection) -> HistoryCsvSelection) -> Unit) {
    val selection = ui.selection
    RoutinePickerSection(
        title = stringResource(Res.string.csv_export_routines),
        blocks = ui.routineBlocks,
        noRoutineWorkouts = ui.noRoutineWorkouts,
        choice = MultiRoutineChoice(selection, onChange),
        lead = {
            // Nothing picked is every routine: this chip says so and takes the picks away
            ChipGroup(label = null) {
                FilterOptionChip(stringResource(Res.string.csv_export_all), ui.anyRoutineWorkouts, selection.anyRoutine) {
                    onChange { it.copy(planIds = emptySet(), groupIds = emptySet(), noRoutine = false) }
                }
            }
        }
    )
}

@Composable
private fun PeriodSection(
    selection: HistoryCsvSelection,
    onChange: ((HistoryCsvSelection) -> HistoryCsvSelection) -> Unit,
    onCustomRange: () -> Unit
) {
    val zone = remember { TimeZone.currentSystemDefault() }
    val today = remember { Clock.System.todayIn(zone) }
    val current = ExportPeriods.of(selection, today, zone)
    val shortcuts = listOf(
        ExportPeriod.ALL to Res.string.history_filter_any_time,
        ExportPeriod.LAST_30_DAYS to Res.string.history_filter_last_30_days,
        ExportPeriod.LAST_3_MONTHS to Res.string.csv_export_last_3_months,
        ExportPeriod.THIS_YEAR to Res.string.history_filter_this_year,
        ExportPeriod.LAST_YEAR to Res.string.csv_export_last_year
    )
    Column {
        SectionLabel(stringResource(Res.string.history_filter_period))
        ChipGroup(label = null) {
            shortcuts.forEach { (period, label) ->
                FilterOptionChip(stringResource(label), null, current == period) {
                    onChange { it.withPeriod(ExportPeriods.range(period, today, zone)) }
                }
            }
        }
        val start = selection.startDate
        val end = selection.endDate
        CustomRangeRow(
            range = if (current == ExportPeriod.CUSTOM && start != null && end != null) {
                "${DateFormatter.formatShort(start)} – ${DateFormatter.formatShort(end)}"
            } else null,
            onClick = onCustomRange,
            onClear = { onChange { it.withPeriod(null) } }
        )
    }
}

@Composable
private fun ExercisesSection(
    ui: HistoryCsvExportUi,
    onChange: ((HistoryCsvSelection) -> HistoryCsvSelection) -> Unit,
    onPickExercises: () -> Unit
) {
    Column {
        SectionLabel(stringResource(Res.string.csv_export_exercises))
        if (ui.pickedExercises.isEmpty()) SettingsSheetRows {
            SettingsRow(
                stringResource(Res.string.csv_export_all_exercises), icon = Icons.Rounded.FitnessCenter,
                description = stringResource(Res.string.csv_export_all_exercises_hint), onClick = onPickExercises
            )
        } else ChipGroup(label = null) {
            ui.pickedExercises.forEach { exercise ->
                key("e${exercise.id}") {
                    FilterOptionChip(exercise.name, exercise.workouts, true) {
                        onChange { it.copy(rows = it.rows.copy(exerciseIds = it.rows.exerciseIds - exercise.id)) }
                    }
                }
            }
            FilterOptionChip(stringResource(Res.string.csv_export_add_exercise), null, false, leadingIcon = Icons.Rounded.Add, onClick = onPickExercises)
        }
    }
}

@Composable
private fun IncludeSection(ui: HistoryCsvExportUi, onChange: ((HistoryCsvSelection) -> HistoryCsvSelection) -> Unit) {
    val rows = ui.selection.rows
    Column {
        SectionLabel(stringResource(Res.string.csv_export_include))
        SettingsSheetRows(inset = RowTextInset) {
            SettingsToggleRow(
                stringResource(Res.string.csv_export_deload), rows.includeDeload, { on -> onChange { it.copy(rows = it.rows.copy(includeDeload = on)) } },
                icon = Icons.Rounded.Spa, description = pluralStringResource(Res.plurals.csv_export_deload_hint, ui.deloadWorkouts, ui.deloadWorkouts)
            )
            SettingsToggleRow(
                stringResource(Res.string.csv_export_warmup), rows.includeWarmup, { on -> onChange { it.copy(rows = it.rows.copy(includeWarmup = on)) } },
                icon = Icons.Rounded.WbSunny, description = pluralStringResource(Res.plurals.csv_export_warmup_hint, ui.warmupSets, ui.warmupSets)
            )
        }
    }
}

/** What the file will hold and its name, or that nothing is left to save. */
@Composable
private fun FileSummary(ui: HistoryCsvExportUi, colors: RedesignColors) = Column(
    Modifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, top = 18.dp), horizontalAlignment = Alignment.CenterHorizontally
) {
    Text(
        pluralStringResource(Res.plurals.csv_export_workouts, ui.workouts, ui.workouts) + " · " +
            pluralStringResource(Res.plurals.csv_export_rows, ui.rows, formatGroupedWhole(ui.rows.toFloat())),
        fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold, color = colors.on,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
    )
    val note = if (ui.workouts > 0) ui.fileName else if (ui.loading) "" else stringResource(Res.string.csv_export_empty)
    Text(note, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, color = colors.onVariant, textAlign = TextAlign.Center)
}

// --- Picking exercises ----------------------------------------------------------------------------------------------

@Composable
private fun ExercisesSheet(
    ui: HistoryCsvExportUi,
    onChange: ((HistoryCsvSelection) -> HistoryCsvSelection) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = rememberRedesignColors()
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    val picked = ui.selection.rows.exerciseIds
    // The categories of these exercises, the most used first
    val categories = remember(ui.exercises) {
        ui.exercises.groupingBy { it.category }.eachCount().entries.sortedByDescending { it.value }.map { it.key }.filter { it.isNotBlank() }
    }
    val shown = remember(ui.exercises, query, category) {
        val text = query.trim()
        ui.exercises.filter { (category == null || it.category == category) && (text.isEmpty() || it.name.contains(text, ignoreCase = true)) }
    }
    RedesignSheet(
        colors = colors,
        onDismiss = onDismiss,
        header = {
            SheetTitle(stringResource(Res.string.csv_export_title), stringResource(Res.string.csv_export_pick_exercises), colors, Modifier.weight(1f))
            if (picked.isNotEmpty()) ResetButton { onChange { it.copy(rows = it.rows.copy(exerciseIds = emptySet())) } }
        },
        scrolls = false
    ) { close ->
        val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() / 2 + 20.dp
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 16.dp)
        ) {
            item(key = "header") {
                Column(Modifier.padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        stringResource(Res.string.csv_export_pick_hint), fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium,
                        color = colors.onVariant, modifier = Modifier.padding(horizontal = 6.dp)
                    )
                    SheetSearchField(query, { query = it }, stringResource(Res.string.search_exercises), colors)
                    if (categories.size > 1) Row(
                        Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterOptionChip(stringResource(Res.string.csv_export_all), null, category == null) { category = null }
                        categories.forEach { name -> FilterOptionChip(name, null, category == name) { category = if (category == name) null else name } }
                    }
                }
            }
            if (shown.isEmpty()) item(key = "empty") {
                Text(
                    stringResource(Res.string.csv_export_no_exercises), fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium,
                    color = colors.onVariant, modifier = Modifier.padding(horizontal = 6.dp, vertical = 24.dp)
                )
            }
            sheetGroup(shown, "exercise", { it.id }, colors, separatorInset = 16.dp) { exercise ->
                SettingsChoiceRow(
                    exercise.name, exercise.id in picked, several = true,
                    description = exercise.category + " · " + pluralStringResource(Res.plurals.csv_export_exercise_workouts, exercise.workouts, exercise.workouts)
                ) { onChange { it.copy(rows = it.rows.copy(exerciseIds = it.rows.exerciseIds.toggle(exercise.id))) } }
            }
        }
        SheetButton(
            if (picked.isEmpty()) stringResource(Res.string.done) else pluralStringResource(Res.plurals.csv_export_done_count, picked.size, picked.size),
            colors, Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = bottom), icon = Icons.Rounded.Check, main = true, onClick = close
        )
    }
}

private fun Set<Int>.toggle(id: Int): Set<Int> = if (id in this) this - id else this + id
