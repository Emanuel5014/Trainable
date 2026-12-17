package com.emanuel5014.trainable.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.domain.csvimport.CsvColumn
import com.emanuel5014.trainable.domain.csvimport.DateOrder
import com.emanuel5014.trainable.domain.csvimport.ExerciseUse
import com.emanuel5014.trainable.domain.csvimport.HistoryCsvColumns
import com.emanuel5014.trainable.domain.csvimport.ImportIssue
import com.emanuel5014.trainable.domain.csvimport.IssueCode
import com.emanuel5014.trainable.domain.csvimport.IssueSeverity
import com.emanuel5014.trainable.domain.csvimport.PlannedEntry
import com.emanuel5014.trainable.domain.csvimport.PlannedRoutine
import com.emanuel5014.trainable.domain.csvimport.PlannedWorkout
import com.emanuel5014.trainable.domain.csvimport.ResolvedExercise
import com.emanuel5014.trainable.domain.csvimport.RoutineStatus
import com.emanuel5014.trainable.domain.csvimport.RoutineTarget
import com.emanuel5014.trainable.domain.csvimport.RowKind
import com.emanuel5014.trainable.domain.csvimport.SystemPlanKind
import com.emanuel5014.trainable.domain.csvimport.PlannedSet
import com.emanuel5014.trainable.domain.session.WorkoutTitle
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.done
import com.emanuel5014.trainable.sharedui.resources.import_history_already_in_app
import com.emanuel5014.trainable.sharedui.resources.import_history_backup_tip
import com.emanuel5014.trainable.sharedui.resources.import_history_button
import com.emanuel5014.trainable.sharedui.resources.import_history_cardio_workouts
import com.emanuel5014.trainable.sharedui.resources.import_history_choose_another
import com.emanuel5014.trainable.sharedui.resources.import_history_choose_file
import com.emanuel5014.trainable.sharedui.resources.import_history_col_distance
import com.emanuel5014.trainable.sharedui.resources.import_history_col_duration
import com.emanuel5014.trainable.sharedui.resources.import_history_col_parts
import com.emanuel5014.trainable.sharedui.resources.import_history_col_reps
import com.emanuel5014.trainable.sharedui.resources.import_history_col_rpe
import com.emanuel5014.trainable.sharedui.resources.import_history_col_session_duration
import com.emanuel5014.trainable.sharedui.resources.import_history_col_set
import com.emanuel5014.trainable.sharedui.resources.import_history_col_superset
import com.emanuel5014.trainable.sharedui.resources.import_history_col_type
import com.emanuel5014.trainable.sharedui.resources.import_history_col_weight
import com.emanuel5014.trainable.sharedui.resources.import_history_column_date
import com.emanuel5014.trainable.sharedui.resources.import_history_column_exercise
import com.emanuel5014.trainable.sharedui.resources.import_history_column_measure
import com.emanuel5014.trainable.sharedui.resources.import_history_columns_optional
import com.emanuel5014.trainable.sharedui.resources.import_history_columns_required
import com.emanuel5014.trainable.sharedui.resources.import_history_columns_title
import com.emanuel5014.trainable.sharedui.resources.import_history_custom_workouts
import com.emanuel5014.trainable.sharedui.resources.import_history_dates_day_first
import com.emanuel5014.trainable.sharedui.resources.import_history_dates_guessed
import com.emanuel5014.trainable.sharedui.resources.import_history_dates_month_first
import com.emanuel5014.trainable.sharedui.resources.import_history_done_new_exercises
import com.emanuel5014.trainable.sharedui.resources.import_history_done_new_routines
import com.emanuel5014.trainable.sharedui.resources.import_history_done_skipped_duplicates
import com.emanuel5014.trainable.sharedui.resources.import_history_done_title
import com.emanuel5014.trainable.sharedui.resources.import_history_error_empty
import com.emanuel5014.trainable.sharedui.resources.import_history_error_import
import com.emanuel5014.trainable.sharedui.resources.import_history_error_no_rows
import com.emanuel5014.trainable.sharedui.resources.import_history_error_not_history
import com.emanuel5014.trainable.sharedui.resources.import_history_error_too_large
import com.emanuel5014.trainable.sharedui.resources.import_history_error_unreadable
import com.emanuel5014.trainable.sharedui.resources.import_history_exercise_matched
import com.emanuel5014.trainable.sharedui.resources.import_history_exercises_count
import com.emanuel5014.trainable.sharedui.resources.import_history_exercises_existing
import com.emanuel5014.trainable.sharedui.resources.import_history_exercises_new
import com.emanuel5014.trainable.sharedui.resources.import_history_fill_routines
import com.emanuel5014.trainable.sharedui.resources.import_history_fill_routines_desc
import com.emanuel5014.trainable.sharedui.resources.import_history_importing
import com.emanuel5014.trainable.sharedui.resources.import_history_intro
import com.emanuel5014.trainable.sharedui.resources.import_history_issue_future
import com.emanuel5014.trainable.sharedui.resources.import_history_issue_ignored
import com.emanuel5014.trainable.sharedui.resources.import_history_issue_invalid_date
import com.emanuel5014.trainable.sharedui.resources.import_history_issue_invalid_number
import com.emanuel5014.trainable.sharedui.resources.import_history_issue_line
import com.emanuel5014.trainable.sharedui.resources.import_history_issue_missing_cardio
import com.emanuel5014.trainable.sharedui.resources.import_history_issue_missing_date
import com.emanuel5014.trainable.sharedui.resources.import_history_issue_missing_duration
import com.emanuel5014.trainable.sharedui.resources.import_history_issue_missing_exercise
import com.emanuel5014.trainable.sharedui.resources.import_history_issue_missing_reps
import com.emanuel5014.trainable.sharedui.resources.import_history_issue_no_values
import com.emanuel5014.trainable.sharedui.resources.import_history_issue_not_cardio
import com.emanuel5014.trainable.sharedui.resources.import_history_issue_too_large
import com.emanuel5014.trainable.sharedui.resources.import_history_issue_unknown_type
import com.emanuel5014.trainable.sharedui.resources.import_history_issues_note
import com.emanuel5014.trainable.sharedui.resources.import_history_new_badge
import com.emanuel5014.trainable.sharedui.resources.import_history_new_categories
import com.emanuel5014.trainable.sharedui.resources.import_history_not_imported_columns
import com.emanuel5014.trainable.sharedui.resources.import_history_nothing
import com.emanuel5014.trainable.sharedui.resources.import_history_quick_workouts
import com.emanuel5014.trainable.sharedui.resources.import_history_reading
import com.emanuel5014.trainable.sharedui.resources.import_history_routine_empty
import com.emanuel5014.trainable.sharedui.resources.import_history_routine_with_exercises
import com.emanuel5014.trainable.sharedui.resources.import_history_routines_count
import com.emanuel5014.trainable.sharedui.resources.import_history_routines_declined
import com.emanuel5014.trainable.sharedui.resources.import_history_routines_existing
import com.emanuel5014.trainable.sharedui.resources.import_history_routines_new
import com.emanuel5014.trainable.sharedui.resources.import_history_routines_none
import com.emanuel5014.trainable.sharedui.resources.import_history_rows_skipped
import com.emanuel5014.trainable.sharedui.resources.import_history_rule_duplicates
import com.emanuel5014.trainable.sharedui.resources.import_history_rule_exercises
import com.emanuel5014.trainable.sharedui.resources.import_history_rule_routines
import com.emanuel5014.trainable.sharedui.resources.import_history_rules_title
import com.emanuel5014.trainable.sharedui.resources.import_history_section_exercises
import com.emanuel5014.trainable.sharedui.resources.import_history_section_issues
import com.emanuel5014.trainable.sharedui.resources.import_history_section_options
import com.emanuel5014.trainable.sharedui.resources.import_history_section_routines
import com.emanuel5014.trainable.sharedui.resources.import_history_section_workouts
import com.emanuel5014.trainable.sharedui.resources.import_history_sets_count
import com.emanuel5014.trainable.sharedui.resources.import_history_show_more
import com.emanuel5014.trainable.sharedui.resources.import_history_skip_duplicates
import com.emanuel5014.trainable.sharedui.resources.import_history_skip_duplicates_found
import com.emanuel5014.trainable.sharedui.resources.import_history_stat_exercises
import com.emanuel5014.trainable.sharedui.resources.import_history_stat_sets
import com.emanuel5014.trainable.sharedui.resources.import_history_stat_workouts
import com.emanuel5014.trainable.sharedui.resources.import_history_supersets_count
import com.emanuel5014.trainable.sharedui.resources.import_history_template_button
import com.emanuel5014.trainable.sharedui.resources.import_history_template_hint
import com.emanuel5014.trainable.sharedui.resources.import_history_template_title
import com.emanuel5014.trainable.sharedui.resources.import_history_title
import com.emanuel5014.trainable.sharedui.resources.import_history_undo
import com.emanuel5014.trainable.sharedui.resources.import_history_undo_confirm
import com.emanuel5014.trainable.sharedui.resources.import_history_undo_failed
import com.emanuel5014.trainable.sharedui.resources.import_history_undo_message
import com.emanuel5014.trainable.sharedui.resources.import_history_undo_title
import com.emanuel5014.trainable.sharedui.resources.import_history_undone
import com.emanuel5014.trainable.sharedui.resources.import_history_unknown_columns
import com.emanuel5014.trainable.sharedui.resources.import_history_volume
import com.emanuel5014.trainable.sharedui.resources.import_history_warnings
import com.emanuel5014.trainable.sharedui.resources.import_history_weights_assumed
import com.emanuel5014.trainable.sharedui.resources.import_history_weights_from_file
import com.emanuel5014.trainable.sharedui.resources.import_history_weights_in
import com.emanuel5014.trainable.sharedui.resources.import_history_workouts_count
import com.emanuel5014.trainable.ui.components.GymLoadingIndicator
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignCard
import com.emanuel5014.trainable.ui.redesign.RedesignConfirm
import com.emanuel5014.trainable.ui.redesign.RedesignDialog
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.RedesignToggle
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.screens.history.displayText
import com.emanuel5014.trainable.ui.util.PlatformBackHandler
import com.emanuel5014.trainable.util.WeightUnitConverter
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val PAGE = 30

/**
 * Settings -> Import CSV: reads a workout history in the shape the app exports, shows everything the import would do
 * (routines, exercises, workouts and their sets, what is skipped and why) and only then writes it.
 */
@Composable
fun HistoryImportContent(
    model: HistoryImportModel,
    language: String,
    onChoose: () -> Unit,
    onDownloadExample: () -> Unit,
    onNavigateBack: () -> Unit
) {
    val state by model.state.collectAsState()
    val appUnit by model.appWeightUnit.collectAsState()

    // Back from the preview (or an error) returns to the start instead of leaving; nothing can be left while it writes
    val restarts = state is HistoryImportState.Preview || state is HistoryImportState.Failed
    val back = { if (restarts) model.reset() else if (state !is HistoryImportState.Importing) onNavigateBack() }
    PlatformBackHandler(enabled = restarts) { model.reset() }
    PlatformBackHandler(enabled = state is HistoryImportState.Importing) { }

    // While it reads or writes, the page it started from stays under the window that says so
    var preview by remember { mutableStateOf<HistoryImportState.Preview?>(null) }
    LaunchedEffect(state) {
        when (val current = state) {
            is HistoryImportState.Preview -> preview = current
            is HistoryImportState.Importing -> Unit
            else -> preview = null
        }
    }
    val page = when (state) {
        HistoryImportState.Reading -> HistoryImportState.Idle
        is HistoryImportState.Importing -> preview ?: HistoryImportState.Idle
        else -> state
    }
    when (page) {
        is HistoryImportState.Preview -> PreviewPage(page, appUnit, language, model, back)
        is HistoryImportState.Failed -> ResultPage(back) { Failure(page.failure, onChoose) }
        is HistoryImportState.Done -> ResultPage(back) { Done(page, onUndo = model::undo, onFinish = onNavigateBack) }
        else -> IntroPage(onChoose, onDownloadExample, back)
    }

    when (val current = state) {
        HistoryImportState.Reading -> ProgressDialog(stringResource(Res.string.import_history_reading), detail = null)
        is HistoryImportState.Importing -> ProgressDialog(
            stringResource(Res.string.import_history_importing),
            detail = pluralStringResource(Res.plurals.import_history_workouts_count, current.workouts, current.workouts) +
                " · " + pluralStringResource(Res.plurals.import_history_sets_count, current.sets, current.sets)
        )
        else -> Unit
    }
}

// --- Start, progress, errors ---

@Composable
private fun IntroPage(onChoose: () -> Unit, onDownloadExample: () -> Unit, onBack: () -> Unit) = SettingsPage(
    stringResource(Res.string.import_history_title), onBack,
    floating = {
        SheetButton(stringResource(Res.string.import_history_choose_file), settingsColors(), icon = Icons.Rounded.FileOpen, main = true, onClick = onChoose)
    }
) {
    val colors = settingsColors()
    Text(
        stringResource(Res.string.import_history_intro), fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium,
        color = LocalSettingsLook.current?.note ?: colors.onVariant, modifier = Modifier.padding(horizontal = 4.dp)
    )
    SettingsPanel {
        PanelLabel(stringResource(Res.string.import_history_columns_title))
        BodyText(stringResource(Res.string.import_history_columns_required))
        BodyText(stringResource(Res.string.import_history_columns_optional), quiet = true)
    }
    SettingsPanel {
        PanelLabel(stringResource(Res.string.import_history_template_title))
        BodyText(stringResource(Res.string.import_history_template_hint))
        SheetButton(stringResource(Res.string.import_history_template_button), colors, icon = Icons.Rounded.Download, onClick = onDownloadExample)
    }
    SettingsPanel {
        PanelLabel(stringResource(Res.string.import_history_rules_title))
        listOf(Res.string.import_history_rule_exercises, Res.string.import_history_rule_routines, Res.string.import_history_rule_duplicates).forEach {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.padding(top = 8.dp).size(5.dp).background(colors.accent, CircleShape))
                BodyText(stringResource(it))
            }
        }
    }
    Row(Modifier.padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        val ink = LocalSettingsLook.current?.note ?: colors.onVariant
        Icon(Icons.Rounded.Info, contentDescription = null, tint = ink, modifier = Modifier.size(20.dp))
        Text(stringResource(Res.string.import_history_backup_tip), fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, color = ink)
    }
}

/** Reading and writing a history: what it is doing and for how long. It cannot be closed. */
@Composable
private fun ProgressDialog(title: String, detail: String?) {
    val colors = rememberRedesignColors()
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            elapsedSeconds++
        }
    }
    RedesignDialog(
        title, colors, onDismiss = {}, text = listOfNotNull(detail, "${elapsedSeconds}s").joinToString(" · "), mark = { GymLoadingIndicator() }
    ) { LinearProgressIndicator(Modifier.fillMaxWidth().padding(bottom = 8.dp), color = colors.accent, trackColor = colors.track) }
}

/** How it ended, in the middle of a page of its own. */
@Composable
private fun ResultPage(onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) =
    SettingsPage(stringResource(Res.string.import_history_title), onBack) {
        Column(
            Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 40.dp), horizontalAlignment = Alignment.CenterHorizontally, content = content
        )
    }

@Composable
private fun ColumnScope.Failure(failure: HistoryImportFailure, onChoose: () -> Unit) {
    val colors = settingsColors()
    val red = MaterialTheme.colorScheme.error
    ResultMark(Icons.Rounded.ErrorOutline, red.copy(alpha = 0.18f), red)
    Text(
        when (failure) {
            HistoryImportFailure.Empty -> stringResource(Res.string.import_history_error_empty)
            HistoryImportFailure.NoRows -> stringResource(Res.string.import_history_error_no_rows)
            HistoryImportFailure.Unreadable -> stringResource(Res.string.import_history_error_unreadable)
            is HistoryImportFailure.TooLarge -> stringResource(Res.string.import_history_error_too_large, failure.limitMb)
            is HistoryImportFailure.NotAHistory -> stringResource(
                Res.string.import_history_error_not_history, failure.missing.map { missingColumnName(it) }.distinct().joinToString(", ")
            )
        },
        fontSize = 17.sp, lineHeight = 23.sp, fontWeight = FontWeight.SemiBold, color = colors.on, textAlign = TextAlign.Center,
        modifier = Modifier.padding(top = 18.dp, bottom = 28.dp)
    )
    SheetButton(
        stringResource(Res.string.import_history_choose_another), colors, Modifier.fillMaxWidth(), icon = Icons.Rounded.FileOpen, main = true, onClick = onChoose
    )
}

@Composable
private fun ResultMark(icon: ImageVector, body: Color, ink: Color) = Box(Modifier.size(72.dp).background(body, CircleShape), contentAlignment = Alignment.Center) {
    Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(36.dp))
}

@Composable
private fun missingColumnName(column: CsvColumn): String = when (column) {
    CsvColumn.DATE -> stringResource(Res.string.import_history_column_date)
    CsvColumn.EXERCISE -> stringResource(Res.string.import_history_column_exercise)
    else -> stringResource(Res.string.import_history_column_measure)
}

// --- Preview ---

@Composable
private fun PreviewPage(preview: HistoryImportState.Preview, appUnit: String, language: String, model: HistoryImportModel, onBack: () -> Unit) {
    val plan = preview.plan
    val options = preview.options
    var issuesOpen by rememberSaveable { mutableStateOf(plan.errorCount > 0) }
    var routinesOpen by rememberSaveable { mutableStateOf(true) }
    var exercisesOpen by rememberSaveable { mutableStateOf(false) }
    var workoutsOpen by rememberSaveable { mutableStateOf(true) }
    var visibleIssues by rememberSaveable { mutableStateOf(PAGE) }
    var visibleExercises by rememberSaveable { mutableStateOf(PAGE) }
    var visibleWorkouts by rememberSaveable { mutableStateOf(PAGE) }
    val openWorkouts = remember { mutableStateListOf<String>() }

    SettingsListPage(
        stringResource(Res.string.import_history_title), onBack, spacing = 8.dp, footerHeight = 64.dp,
        footer = { bottom ->
            val count = plan.toImport.size
            Box(Modifier.fillMaxSize().padding(end = Redesign.Margin, bottom = bottom + 20.dp), contentAlignment = Alignment.BottomEnd) {
                SheetButton(
                    if (count > 0) pluralStringResource(Res.plurals.import_history_button, count, count) else stringResource(Res.string.import_history_nothing),
                    settingsColors(), icon = Icons.Rounded.Download, main = true, enabled = count > 0, onClick = model::startImport
                )
            }
        }
    ) {
        item(key = "summary") { SummaryCard(preview, appUnit) }
        preview.importError?.let { error ->
            item(key = "import_error") {
                Notice(Icons.Rounded.ErrorOutline, MaterialTheme.colorScheme.error, title = null, stringResource(Res.string.import_history_error_import, error))
            }
        }
        item(key = "options") { OptionsCard(preview, model) }

        if (plan.issues.isNotEmpty()) {
            item(key = "issues_header") {
                SectionToggle(
                    stringResource(Res.string.import_history_section_issues), issuesSummary(plan.skippedRows, plan.warningCount), issuesOpen,
                    warn = plan.errorCount > 0
                ) { issuesOpen = !issuesOpen }
            }
            if (issuesOpen) {
                item(key = "issues_note") { SettingsNote(stringResource(Res.string.import_history_issues_note)) }
                items(plan.issues.take(visibleIssues), key = { "issue_${it.line}_${it.code}_${it.column}_${it.value}" }) { issue ->
                    val isError = issue.severity == IssueSeverity.ERROR
                    Notice(
                        if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.Warning,
                        if (isError) MaterialTheme.colorScheme.error else settingsColors().accent,
                        stringResource(Res.string.import_history_issue_line, issue.line), issueText(issue)
                    )
                }
                if (plan.issues.size > visibleIssues) item(key = "issues_more") { ShowMore(plan.issues.size - visibleIssues) { visibleIssues += PAGE } }
            }
        }

        routinesSection(preview, routinesOpen, { routinesOpen = !routinesOpen }, model)

        if (plan.exercises.isNotEmpty()) {
            item(key = "exercises_header") {
                SectionToggle(
                    stringResource(Res.string.import_history_section_exercises),
                    pluralStringResource(Res.plurals.import_history_exercises_count, plan.exercises.size, plan.exercises.size), exercisesOpen
                ) { exercisesOpen = !exercisesOpen }
            }
            if (exercisesOpen) {
                if (plan.newCategories.isNotEmpty()) item(key = "new_categories") {
                    SettingsNote(stringResource(Res.string.import_history_new_categories, plan.newCategories.joinToString(", ")))
                }
                var lastNew: Boolean? = null
                plan.exercises.take(visibleExercises).forEach { use ->
                    val isNew = use.exercise is ResolvedExercise.New
                    if (isNew != lastNew) {
                        lastNew = isNew
                        item(key = "exercises_group_$isNew") {
                            GroupLabel(
                                if (isNew) Res.string.import_history_exercises_new else Res.string.import_history_exercises_existing,
                                count = if (isNew) plan.newExercises.size else plan.existingExercises.size
                            )
                        }
                    }
                    item(key = "exercise_${use.exercise.key}") { ExerciseCard(use, language) }
                }
                if (plan.exercises.size > visibleExercises) {
                    item(key = "exercises_more") { ShowMore(plan.exercises.size - visibleExercises) { visibleExercises += PAGE } }
                }
            }
        }

        if (plan.workouts.isNotEmpty()) {
            item(key = "workouts_header") {
                SectionToggle(
                    stringResource(Res.string.import_history_section_workouts),
                    pluralStringResource(Res.plurals.import_history_workouts_count, plan.workouts.size, plan.workouts.size), workoutsOpen
                ) { workoutsOpen = !workoutsOpen }
            }
            if (workoutsOpen) {
                val ordered = plan.workouts.asReversed()
                items(ordered.take(visibleWorkouts), key = { "workout_${it.key}" }) { workout ->
                    WorkoutCard(
                        workout, skipped = workout.isDuplicate && options.skipDuplicates, expanded = workout.key in openWorkouts, unit = appUnit, language = language
                    ) { if (workout.key in openWorkouts) openWorkouts.remove(workout.key) else openWorkouts.add(workout.key) }
                }
                if (ordered.size > visibleWorkouts) {
                    item(key = "workouts_more") { ShowMore(ordered.size - visibleWorkouts) { visibleWorkouts += PAGE } }
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(preview: HistoryImportState.Preview, appUnit: String) {
    val plan = preview.plan
    SettingsPanel {
        Text(
            preview.fileName, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, color = settingsColors().on, maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Stat(plan.toImport.size, Res.string.import_history_stat_workouts)
            Stat(plan.setCount, Res.string.import_history_stat_sets)
            Stat(plan.exercises.size, Res.string.import_history_stat_exercises)
        }
        val first = plan.firstDate
        val last = plan.lastDate
        val supersets = plan.toImport.sumOf { it.supersetCount }
        val lines = listOfNotNull(
            if (first != null && last != null) "${formatMediumDate(first)} – ${formatMediumDate(last)}" else null,
            if (plan.volumeKg > 0f) {
                stringResource(Res.string.import_history_volume, "${formatGroupedWhole(WeightUnitConverter.convertDisplay(plan.volumeKg, appUnit))} $appUnit")
            } else null,
            if (supersets > 0) pluralStringResource(Res.plurals.import_history_supersets_count, supersets, supersets) else null
        )
        if (lines.isNotEmpty()) BodyText(lines.joinToString("\n"), quiet = true)
    }
}

@Composable
private fun RowScope.Stat(value: Int, label: StringResource) {
    val colors = settingsColors()
    Column(
        Modifier.weight(1f).background(colors.track, RoundedCornerShape(18.dp)).padding(horizontal = 4.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(formatGroupedWhole(value.toFloat()), fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.ExtraBold, color = colors.on, maxLines = 1)
        Text(
            stringResource(label), fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant, maxLines = 2,
            textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun OptionsCard(preview: HistoryImportState.Preview, model: HistoryImportModel) = SettingsGroup(
    stringResource(Res.string.import_history_section_options), Modifier.padding(top = 12.dp)
) {
    val options = preview.options
    val history = preview.history
    SettingsCard(inset = 16.dp) {
        SettingsRow(
            stringResource(Res.string.import_history_weights_in),
            description = stringResource(if (preview.unitFromFile) Res.string.import_history_weights_from_file else Res.string.import_history_weights_assumed),
            trailing = { SettingsMiniSwitch(listOf("kg" to "kg", "lb" to "lb"), options.weightUnit, model::setWeightUnit) }
        )
        SettingsToggleRow(
            stringResource(Res.string.import_history_skip_duplicates), options.skipDuplicates, model::setSkipDuplicates,
            description = stringResource(Res.string.import_history_skip_duplicates_found, preview.plan.duplicates.size)
        )
        SettingsToggleRow(
            stringResource(Res.string.import_history_fill_routines), options.fillNewRoutines, model::setFillNewRoutines,
            description = stringResource(Res.string.import_history_fill_routines_desc)
        )
        if (history.dateOrderApplied || history.ignoredColumns.isNotEmpty() || history.unknownColumns.isNotEmpty()) Column(
            Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (history.dateOrderApplied) {
                BodyText(
                    stringResource(
                        if (history.dateOrder == DateOrder.DAY_FIRST) Res.string.import_history_dates_day_first else Res.string.import_history_dates_month_first
                    )
                )
                if (history.dateOrderGuessed) SmallText(stringResource(Res.string.import_history_dates_guessed), settingsColors().accent)
            }
            if (history.ignoredColumns.isNotEmpty()) {
                SmallText(stringResource(Res.string.import_history_not_imported_columns, history.ignoredColumns.joinToString(", ")))
            }
            if (history.unknownColumns.isNotEmpty()) {
                SmallText(stringResource(Res.string.import_history_unknown_columns, history.unknownColumns.joinToString(", ")))
            }
        }
    }
}

private fun LazyListScope.routinesSection(preview: HistoryImportState.Preview, open: Boolean, onToggle: () -> Unit, model: HistoryImportModel) {
    val plan = preview.plan
    if (plan.routines.size + plan.systemWorkouts.size == 0) return

    item(key = "routines_header") {
        SectionToggle(
            stringResource(Res.string.import_history_section_routines),
            pluralStringResource(Res.plurals.import_history_routines_count, plan.routines.size, plan.routines.size), open, onToggle = onToggle
        )
    }
    if (!open) return

    listOf(
        RoutineStatus.EXISTING to Res.string.import_history_routines_existing,
        RoutineStatus.NEW to Res.string.import_history_routines_new,
        RoutineStatus.DECLINED to Res.string.import_history_routines_declined
    ).forEach { (status, label) ->
        val routines = plan.routines.filter { it.status == status }
        if (routines.isEmpty()) return@forEach
        item(key = "routines_group_$status") { GroupLabel(label, routines.size) }
        items(routines, key = { "routine_${it.status}_${it.key}" }) { routine ->
            RoutineCard(routine, onCreateChange = { create -> model.setRoutineCreated(routine.key, create) })
        }
    }

    if (plan.systemWorkouts.isNotEmpty()) {
        item(key = "routines_group_system") { GroupLabel(Res.string.import_history_routines_none, null) }
        items(plan.systemWorkouts.entries.toList(), key = { "system_${it.key}" }) { (kind, count) ->
            val name = when (kind) {
                SystemPlanKind.QUICK -> Res.string.import_history_quick_workouts
                SystemPlanKind.CUSTOM -> Res.string.import_history_custom_workouts
                SystemPlanKind.CARDIO -> Res.string.import_history_cardio_workouts
            }
            ItemCard { ItemText(stringResource(name), pluralStringResource(Res.plurals.import_history_workouts_count, count, count)) }
        }
    }
}

@Composable
private fun RoutineCard(routine: PlannedRoutine, onCreateChange: (Boolean) -> Unit) {
    val range = if (routine.firstDate == routine.lastDate) formatMediumDate(routine.firstDate)
    else "${formatMediumDate(routine.firstDate)} – ${formatMediumDate(routine.lastDate)}"
    val workouts = pluralStringResource(Res.plurals.import_history_workouts_count, routine.workouts, routine.workouts)
    val detail = when {
        routine.status != RoutineStatus.NEW -> null
        routine.template.isEmpty() -> stringResource(Res.string.import_history_routine_empty)
        else -> pluralStringResource(Res.plurals.import_history_routine_with_exercises, routine.template.size, routine.template.size)
    }
    val create = routine.status == RoutineStatus.NEW
    ItemCard(
        if (routine.status == RoutineStatus.EXISTING) Modifier else Modifier.toggleable(create, role = Role.Switch, onValueChange = onCreateChange)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) { ItemText(routine.name, "$workouts · $range", detail) }
            if (routine.status != RoutineStatus.EXISTING) RedesignToggle(create, settingsColors(), onCheckedChange = null)
        }
    }
}

@Composable
private fun ExerciseCard(use: ExerciseUse, language: String) {
    val exercise = use.exercise
    val name = exercise.displayName(language)
    val category = when (exercise) {
        is ResolvedExercise.Existing -> ExerciseTranslations.translateCategory(exercise.exercise.categoria, language)
        is ResolvedExercise.New -> ExerciseTranslations.translateCategory(exercise.category, language)
    }
    // Show how the file wrote it when that is not what the exercise is called here
    val writtenAs = use.fileName.takeIf { exercise is ResolvedExercise.Existing && HistoryCsvColumns.fold(it) != HistoryCsvColumns.fold(name) }
    ItemCard {
        ItemText(
            name, "$category · ${pluralStringResource(Res.plurals.import_history_sets_count, use.sets, use.sets)}",
            writtenAs?.let { stringResource(Res.string.import_history_exercise_matched, it) }
        )
    }
}

private fun ResolvedExercise.displayName(language: String): String = when (this) {
    is ResolvedExercise.Existing -> ExerciseTranslations.translate(exercise.nome, language)
    is ResolvedExercise.New -> name
}

@Composable
private fun WorkoutCard(workout: PlannedWorkout, skipped: Boolean, expanded: Boolean, unit: String, language: String, onToggle: () -> Unit) {
    val colors = settingsColors()
    val routineName = when (val target = workout.routine) {
        is RoutineTarget.Existing -> target.plan.nome
        is RoutineTarget.Create -> target.name
        // Named as the history will name it: after what it holds (#75)
        is RoutineTarget.System -> WorkoutTitle.of(
            workout.sessionNote, target.kind.planName, isSystemPlan = true,
            hasStrength = workout.entries.any { it.kind != RowKind.CARDIO },
            hasCardio = workout.entries.any { it.kind == RowKind.CARDIO }
        ).displayText()
    }
    ItemCard(Modifier.clickable(role = Role.Button, onClick = onToggle), faded = skipped) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) {
                Text(formatMediumDate(workout.date), fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on)
                Text(
                    routineName, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = colors.accent, maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                SmallText(
                    listOfNotNull(
                        pluralStringResource(Res.plurals.import_history_exercises_count, workout.entries.size, workout.entries.size),
                        pluralStringResource(Res.plurals.import_history_sets_count, workout.setCount, workout.setCount),
                        workout.durationMs?.let { formatSeconds((it / 1000).toInt()) },
                        workout.supersetCount.takeIf { it > 0 }?.let { pluralStringResource(Res.plurals.import_history_supersets_count, it, it) }
                    ).joinToString(" · ")
                )
            }
            if (workout.isDuplicate) Badge(stringResource(Res.string.import_history_already_in_app))
            Chevron(expanded, colors.onVariant)
        }
        AnimatedVisibility(visible = expanded) {
            Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(colors.separator))
                workout.entries.forEach { entry -> EntryDetail(entry, unit, language) }
            }
        }
    }
}

@Composable
private fun EntryDetail(entry: PlannedEntry, unit: String, language: String) = Column {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            entry.exercise.displayName(language), fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold, color = settingsColors().on,
            modifier = Modifier.weight(1f, fill = false)
        )
        if (entry.exercise is ResolvedExercise.New) Badge(stringResource(Res.string.import_history_new_badge))
    }
    entry.sets.forEach { set -> SmallText("${set.number}.  ${setText(entry.kind, set, unit)}" + (set.note?.let { "  ·  $it" } ?: "")) }
}

private fun setText(kind: RowKind, set: PlannedSet, unit: String): String {
    fun weight() = WeightUnitConverter.format(WeightUnitConverter.convertDisplay(set.weightKg, unit)) + " " + unit
    val warm = if (set.warmup) " (W)" else ""
    return when (kind) {
        RowKind.STRENGTH -> "${weight()} × ${set.reps}$warm" + if (set.parts.size > 1) "  [${set.parts.joinToString("+")}]" else ""
        RowKind.TIME_AND_WEIGHT -> (if (set.weightKg > 0f) "${weight()} · " else "") + formatSeconds(set.durationSeconds ?: 0) + warm
        RowKind.TIME_AND_REPS -> "${formatSeconds(set.durationSeconds ?: 0)} × ${set.reps}"
        RowKind.CARDIO -> formatSeconds(set.durationSeconds ?: 0) + if (set.distanceKm > 0f) " · ${WeightUnitConverter.format(set.distanceKm)} km" else ""
    }
}

private fun formatSeconds(seconds: Int): String = when {
    seconds >= 3600 -> "${seconds / 3600} h ${(seconds % 3600) / 60} min"
    seconds >= 60 -> if (seconds % 60 == 0) "${seconds / 60} min" else "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')} min"
    else -> "$seconds s"
}

@Composable
private fun issueText(issue: ImportIssue): String = when (issue.code) {
    IssueCode.MISSING_DATE -> stringResource(Res.string.import_history_issue_missing_date)
    IssueCode.INVALID_DATE -> stringResource(Res.string.import_history_issue_invalid_date, issue.value)
    IssueCode.MISSING_EXERCISE -> stringResource(Res.string.import_history_issue_missing_exercise)
    IssueCode.INVALID_NUMBER -> stringResource(Res.string.import_history_issue_invalid_number, columnName(issue.column), issue.value)
    IssueCode.VALUE_TOO_LARGE -> stringResource(Res.string.import_history_issue_too_large, columnName(issue.column), issue.value)
    IssueCode.NO_VALUES -> stringResource(Res.string.import_history_issue_no_values)
    IssueCode.MISSING_REPS -> stringResource(Res.string.import_history_issue_missing_reps)
    IssueCode.MISSING_DURATION -> stringResource(Res.string.import_history_issue_missing_duration)
    IssueCode.MISSING_CARDIO_VALUES -> stringResource(Res.string.import_history_issue_missing_cardio)
    IssueCode.CARDIO_NOT_CARDIO_EXERCISE -> stringResource(Res.string.import_history_issue_not_cardio, issue.value)
    IssueCode.UNKNOWN_TYPE -> stringResource(Res.string.import_history_issue_unknown_type, issue.value)
    IssueCode.IGNORED_VALUE -> stringResource(Res.string.import_history_issue_ignored, columnName(issue.column), issue.value)
    IssueCode.FUTURE_DATE -> stringResource(Res.string.import_history_issue_future, issue.value)
}

@Composable
private fun columnName(column: CsvColumn?): String = when (column) {
    CsvColumn.WEIGHT -> stringResource(Res.string.import_history_col_weight)
    CsvColumn.REPS -> stringResource(Res.string.import_history_col_reps)
    CsvColumn.DURATION -> stringResource(Res.string.import_history_col_duration)
    CsvColumn.DISTANCE -> stringResource(Res.string.import_history_col_distance)
    CsvColumn.SET -> stringResource(Res.string.import_history_col_set)
    CsvColumn.RPE -> stringResource(Res.string.import_history_col_rpe)
    CsvColumn.PARTS -> stringResource(Res.string.import_history_col_parts)
    CsvColumn.TYPE -> stringResource(Res.string.import_history_col_type)
    CsvColumn.SESSION_DURATION -> stringResource(Res.string.import_history_col_session_duration)
    CsvColumn.SUPERSET -> stringResource(Res.string.import_history_col_superset)
    CsvColumn.DATE -> stringResource(Res.string.import_history_column_date)
    CsvColumn.EXERCISE -> stringResource(Res.string.import_history_column_exercise)
    else -> column?.name.orEmpty()
}

@Composable
private fun issuesSummary(skipped: Int, warnings: Int): String = listOfNotNull(
    pluralStringResource(Res.plurals.import_history_rows_skipped, skipped, skipped).takeIf { skipped > 0 },
    pluralStringResource(Res.plurals.import_history_warnings, warnings, warnings).takeIf { warnings > 0 }
).joinToString(" · ")

// --- Done ---

@Composable
private fun ColumnScope.Done(done: HistoryImportState.Done, onUndo: () -> Unit, onFinish: () -> Unit) {
    val colors = settingsColors()
    val result = done.result
    var confirmUndo by remember { mutableStateOf(false) }

    ResultMark(if (done.undone) Icons.AutoMirrored.Rounded.Undo else Icons.Rounded.Check, colors.pick, colors.onPick)
    Text(
        stringResource(if (done.undone) Res.string.import_history_undone else Res.string.import_history_done_title),
        fontSize = if (done.undone) 18.sp else 24.sp, lineHeight = if (done.undone) 24.sp else 30.sp, fontWeight = FontWeight.Bold, color = colors.on,
        textAlign = TextAlign.Center, modifier = Modifier.padding(top = 18.dp, bottom = 8.dp)
    )
    if (!done.undone) {
        Text(
            pluralStringResource(Res.plurals.import_history_workouts_count, result.workouts, result.workouts) + " · " +
                pluralStringResource(Res.plurals.import_history_sets_count, result.sets, result.sets),
            fontSize = 17.sp, lineHeight = 23.sp, fontWeight = FontWeight.Bold, color = colors.on, textAlign = TextAlign.Center
        )
        listOf(
            Res.plurals.import_history_done_new_exercises to result.newExercises, Res.plurals.import_history_done_new_routines to result.newRoutines,
            Res.plurals.import_history_done_skipped_duplicates to result.skippedDuplicates, Res.plurals.import_history_rows_skipped to result.skippedRows
        ).forEach { (text, count) ->
            if (count > 0) Text(
                pluralStringResource(text, count, count), fontSize = 15.sp, lineHeight = 24.sp, fontWeight = FontWeight.Medium, color = colors.onVariant,
                textAlign = TextAlign.Center
            )
        }
    }
    done.undoError?.let {
        Text(
            stringResource(Res.string.import_history_undo_failed, it), fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 12.dp)
        )
    }
    SheetButton(stringResource(Res.string.done), colors, Modifier.padding(top = 28.dp).fillMaxWidth(), main = true, onClick = onFinish)
    if (!done.undone) SheetButton(
        stringResource(Res.string.import_history_undo), colors, Modifier.padding(top = 10.dp), icon = Icons.AutoMirrored.Rounded.Undo, danger = true
    ) { confirmUndo = true }

    if (confirmUndo) RedesignConfirm(
        stringResource(Res.string.import_history_undo_title), stringResource(Res.string.import_history_undo_message),
        stringResource(Res.string.import_history_undo_confirm), rememberRedesignColors(), onDismiss = { confirmUndo = false }, danger = true
    ) {
        confirmUndo = false
        onUndo()
    }
}

// --- Small pieces ---

@Composable
private fun PanelLabel(text: String) {
    val colors = settingsColors()
    Text(
        text, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = if (colors.material) colors.accent else colors.onVariant,
        modifier = Modifier.semantics { heading() }
    )
}

@Composable
private fun BodyText(text: String, quiet: Boolean = false) {
    val colors = settingsColors()
    Text(text, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, color = if (quiet) colors.onVariant else colors.on)
}

@Composable
private fun SmallText(text: String, color: Color = settingsColors().onVariant) =
    Text(text, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, color = color)

/** One thing of the file: a routine, an exercise, a workout. */
@Composable
private fun ItemCard(touch: Modifier = Modifier, faded: Boolean = false, content: @Composable ColumnScope.() -> Unit) = RedesignCard(
    body = settingsColors().cardHigh, modifier = Modifier.fillMaxWidth(), radius = 22.dp, contentPadding = PaddingValues(0.dp)
) { Column(touch.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp).alpha(if (faded) 0.6f else 1f), content = content) }

@Composable
private fun ItemText(title: String, subtitle: String, extra: String? = null) {
    val colors = settingsColors()
    Text(title, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on, maxLines = 2, overflow = TextOverflow.Ellipsis)
    SmallText(subtitle)
    if (extra != null) Text(extra, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = colors.accent)
}

/** Something to know about the file, with the line it is on. */
@Composable
private fun Notice(icon: ImageVector, tint: Color, title: String?, text: String) = ItemCard {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.padding(top = 1.dp).size(18.dp))
        Column {
            if (title != null) SmallText(title)
            Text(text, fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold, color = settingsColors().on)
        }
    }
}

@Composable
private fun Chevron(open: Boolean, tint: Color) {
    val turn by animateFloatAsState(if (open) 180f else 0f, tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth), label = "chevron")
    Icon(Icons.Rounded.ExpandMore, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp).graphicsLayer { rotationZ = turn })
}

@Composable
private fun SectionToggle(title: String, summary: String, expanded: Boolean, warn: Boolean = false, onToggle: () -> Unit) {
    val note = LocalSettingsLook.current?.note ?: settingsColors().onVariant
    Row(
        Modifier.fillMaxWidth().padding(top = 16.dp).clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button, onClick = onToggle)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold,
                color = if (warn) MaterialTheme.colorScheme.error else settingsColors().on, modifier = Modifier.semantics { heading() }
            )
            SmallText(summary, note)
        }
        Chevron(expanded, note)
    }
}

@Composable
private fun GroupLabel(text: StringResource, count: Int?) =
    SettingsLabel(if (count != null) "${stringResource(text)} ($count)" else stringResource(text), Modifier.padding(top = 8.dp))

@Composable
private fun Badge(text: String) {
    val colors = settingsColors()
    Text(
        text, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = colors.on, maxLines = 1,
        modifier = Modifier.background(colors.track, CircleShape).padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

@Composable
private fun ShowMore(remaining: Int, onClick: () -> Unit) = Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
    SettingsTextAction(stringResource(Res.string.import_history_show_more, minOf(remaining, PAGE)), onClick = onClick)
}
