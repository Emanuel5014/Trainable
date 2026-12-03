package com.emanuel5014.trainable.ui.screens.exercise

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.emanuel5014.trainable.data.local.entity.CardioLogEntity
import com.emanuel5014.trainable.data.local.entity.SetLogEntity
import com.emanuel5014.trainable.domain.compare.Trend
import com.emanuel5014.trainable.domain.exercise.CardioHistory
import com.emanuel5014.trainable.domain.exercise.CardioPerformance
import com.emanuel5014.trainable.domain.exercise.CardioRecordKind
import com.emanuel5014.trainable.domain.exercise.ExerciseHistory
import com.emanuel5014.trainable.domain.exercise.ExerciseKind
import com.emanuel5014.trainable.domain.exercise.ExercisePerformance
import com.emanuel5014.trainable.domain.exercise.ExerciseRecordKind
import com.emanuel5014.trainable.domain.exercise.ExerciseTimeline
import com.emanuel5014.trainable.domain.exercise.ExerciseWorkout
import com.emanuel5014.trainable.domain.exercise.SetRun
import com.emanuel5014.trainable.domain.exercise.TimelineFilter
import com.emanuel5014.trainable.domain.session.WorkoutTitle
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.all
import com.emanuel5014.trainable.sharedui.resources.collapse
import com.emanuel5014.trainable.sharedui.resources.compare_reps_value
import com.emanuel5014.trainable.sharedui.resources.compare_warmup_set
import com.emanuel5014.trainable.sharedui.resources.exercise_detail_records
import com.emanuel5014.trainable.sharedui.resources.exercise_detail_sets
import com.emanuel5014.trainable.sharedui.resources.exercise_history_pr
import com.emanuel5014.trainable.sharedui.resources.exercise_history_show_sets
import com.emanuel5014.trainable.sharedui.resources.exercise_history_trend_down
import com.emanuel5014.trainable.sharedui.resources.exercise_history_trend_up
import com.emanuel5014.trainable.sharedui.resources.exercise_history_with_notes
import com.emanuel5014.trainable.sharedui.resources.exercise_record_best_e1rm
import com.emanuel5014.trainable.sharedui.resources.exercise_record_best_volume
import com.emanuel5014.trainable.sharedui.resources.exercise_record_cardio_best_speed
import com.emanuel5014.trainable.sharedui.resources.exercise_record_cardio_farthest
import com.emanuel5014.trainable.sharedui.resources.exercise_record_cardio_longest
import com.emanuel5014.trainable.sharedui.resources.exercise_record_heaviest
import com.emanuel5014.trainable.sharedui.resources.exercise_record_longest_hold
import com.emanuel5014.trainable.sharedui.resources.exercise_record_most_reps_interval
import com.emanuel5014.trainable.sharedui.resources.exercise_record_most_reps_session
import com.emanuel5014.trainable.sharedui.resources.exercise_record_most_reps_set
import com.emanuel5014.trainable.sharedui.resources.history_filter_none_shown
import com.emanuel5014.trainable.sharedui.resources.import_history_workouts_count
import com.emanuel5014.trainable.sharedui.resources.set_number
import com.emanuel5014.trainable.ui.components.LocalPrescriptionText
import com.emanuel5014.trainable.ui.components.LocalRpeSettings
import com.emanuel5014.trainable.ui.components.PrescriptionPill
import com.emanuel5014.trainable.ui.components.SegmentedShapes
import com.emanuel5014.trainable.ui.components.SetLogBadges
import com.emanuel5014.trainable.ui.components.cardioSetValueText
import com.emanuel5014.trainable.ui.components.deload.DeloadBadge
import com.emanuel5014.trainable.ui.components.distanceValueText
import com.emanuel5014.trainable.ui.components.setValueText
import com.emanuel5014.trainable.ui.screens.history.displayText
import com.emanuel5014.trainable.ui.theme.OnPrimary
import com.emanuel5014.trainable.ui.theme.OnSurface
import com.emanuel5014.trainable.ui.theme.OnSurfaceVariant
import com.emanuel5014.trainable.ui.theme.Primary
import com.emanuel5014.trainable.ui.theme.SurfaceContainerHigh
import com.emanuel5014.trainable.ui.theme.SurfaceContainerHighest
import com.emanuel5014.trainable.ui.theme.SurfaceContainerLow
import com.emanuel5014.trainable.ui.util.fullDate
import com.emanuel5014.trainable.ui.util.monthName
import com.emanuel5014.trainable.ui.util.shortDayName
import com.emanuel5014.trainable.util.WeightUnitConverter
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * One workout of the exercise in the Storico tab: the lifting or the cardio done in it, the records it holds and how its
 * figure moved since the time before in the same routine.
 */
internal class TimelineEntry(
    val workout: ExerciseWorkout,
    val records: List<StringResource>,
    val trend: Trend?
) : ExerciseWorkout by workout {
    /** Unique in the list: a workout can hold both sets and cardio of the same exercise. */
    val key: String = (if (workout is CardioPerformance) CARDIO_KEY else SETS_KEY) + workout.sessionId

    companion object {
        const val SETS_KEY = "s"
        const val CARDIO_KEY = "c"
    }
}

/** Every workout of the exercise, lifting and cardio together, newest first. */
internal fun timelineEntries(history: ExerciseHistory, cardio: CardioHistory?): List<TimelineEntry> {
    val sets = history.performances.map { performance ->
        TimelineEntry(
            workout = performance,
            records = history.records.bySession[performance.sessionId].orEmpty().map { it.label(history.kind) },
            trend = history.trends[performance.sessionId]
        )
    }
    if (cardio == null || cardio.performances.isEmpty()) return sets
    val runs = cardio.performances.map { performance ->
        TimelineEntry(performance, cardio.records.bySession[performance.sessionId].orEmpty().map { it.label() }, trend = null)
    }
    return if (sets.isEmpty()) runs else (sets + runs).sortedByDescending { it.timestamp }
}

private fun ExerciseRecordKind.label(kind: ExerciseKind): StringResource = when (this) {
    ExerciseRecordKind.HEAVIEST -> Res.string.exercise_record_heaviest
    ExerciseRecordKind.BEST_E1RM -> Res.string.exercise_record_best_e1rm
    ExerciseRecordKind.BEST_VOLUME -> Res.string.exercise_record_best_volume
    ExerciseRecordKind.MOST_REPS_IN_SET ->
        if (kind == ExerciseKind.TIME_AND_REPS) Res.string.exercise_record_most_reps_interval else Res.string.exercise_record_most_reps_set
    ExerciseRecordKind.MOST_REPS_IN_SESSION -> Res.string.exercise_record_most_reps_session
    ExerciseRecordKind.LONGEST_HOLD -> Res.string.exercise_record_longest_hold
}

private fun CardioRecordKind.label(): StringResource = when (this) {
    CardioRecordKind.LONGEST -> Res.string.exercise_record_cardio_longest
    CardioRecordKind.FARTHEST -> Res.string.exercise_record_cardio_farthest
    CardioRecordKind.BEST_SPEED -> Res.string.exercise_record_cardio_best_speed
}

/** A line of the Storico list: the head of a month, or a workout with its place among its month's workouts. */
internal sealed interface TimelineItem {
    data class Header(val year: Int, val month: Int, val count: Int) : TimelineItem
    class Row(val entry: TimelineEntry, val index: Int, val count: Int) : TimelineItem
}

internal fun timelineItems(entries: List<TimelineEntry>, timeZone: TimeZone): List<TimelineItem> = buildList {
    ExerciseTimeline.months(entries, timeZone).forEach { month ->
        add(TimelineItem.Header(month.year, month.month, month.workouts.size))
        month.workouts.forEachIndexed { index, entry -> add(TimelineItem.Row(entry, index, month.workouts.size)) }
    }
}

/**
 * The Storico tab: every workout of the exercise by month, one row each with its sets summed up by load. A tap opens the
 * row in place with every set as the workout wrote it. [leading] goes above the filters (the equipment the page is on).
 * [items] are the rows of [entries] as [filter] narrows them; [leadingCount] tells [listState] users how many lines come
 * before them.
 */
@Composable
internal fun ExerciseHistoryTab(
    entries: List<TimelineEntry>,
    items: List<TimelineItem>,
    kind: ExerciseKind,
    weightUnit: String,
    languageCode: String,
    filter: TimelineFilter,
    onFilter: (TimelineFilter) -> Unit,
    openKey: String?,
    onToggle: (String) -> Unit,
    listState: LazyListState,
    leading: (LazyListScope.() -> Unit)? = null
) {
    val routines = remember(entries) { ExerciseTimeline.routines(entries) }
    val anyRecord = remember(entries) { entries.any { it.records.isNotEmpty() } }
    val anyNote = remember(entries) { entries.any { it.hasNotes } }
    val currentYear = remember { Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).year }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        leading?.invoke(this)
        item(key = "timeline_filters") {
            // One workout leaves nothing to narrow; the slot stays, so the rows keep their place in the list
            if (entries.size > 1) TimelineFilterBar(
                routines = routines,
                showRecords = anyRecord,
                showNotes = anyNote,
                filter = filter,
                onFilter = onFilter,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
        if (items.isEmpty()) {
            item(key = "timeline_empty") {
                Text(
                    text = stringResource(Res.string.history_filter_none_shown),
                    style = MaterialTheme.typography.bodyLarge,
                    color = OnSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp, horizontal = 4.dp)
                )
            }
        }
        items(
            items = items,
            key = { item ->
                when (item) {
                    is TimelineItem.Header -> "m${item.year}-${item.month}"
                    is TimelineItem.Row -> item.entry.key
                }
            },
            contentType = { it is TimelineItem.Header }
        ) { item ->
            when (item) {
                is TimelineItem.Header -> TimelineMonthHeader(item, currentYear, languageCode)
                is TimelineItem.Row -> TimelineRow(
                    entry = item.entry,
                    index = item.index,
                    count = item.count,
                    open = item.entry.key == openKey,
                    kind = kind,
                    weightUnit = weightUnit,
                    languageCode = languageCode,
                    onClick = { onToggle(item.entry.key) }
                )
            }
        }
    }
}

/** How many lines [ExerciseHistoryTab] puts before its workouts, besides what its `leading` adds. */
internal const val TIMELINE_LINES_BEFORE_ITEMS = 1

/**
 * The filters of the Storico: the routines as one connected group (one at a time), then the records and the notes as
 * switches that add to it. A filter that could not narrow anything (one routine only, no notes) is not offered.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TimelineFilterBar(
    routines: List<WorkoutTitle>,
    showRecords: Boolean,
    showNotes: Boolean,
    filter: TimelineFilter,
    onFilter: (TimelineFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    val byRoutine = routines.size > 1
    if (!byRoutine && !showRecords && !showNotes) return
    Row(
        modifier = modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (byRoutine) {
            Row(horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
                ToggleButton(
                    checked = filter.routine == null,
                    onCheckedChange = { onFilter(filter.copy(routine = null)) },
                    shapes = ButtonGroupDefaults.connectedLeadingButtonShapes()
                ) { Text(stringResource(Res.string.all), fontWeight = FontWeight.ExtraBold) }
                routines.forEachIndexed { index, routine ->
                    ToggleButton(
                        checked = filter.routine == routine,
                        onCheckedChange = { onFilter(filter.copy(routine = routine)) },
                        shapes = if (index == routines.lastIndex) ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else ButtonGroupDefaults.connectedMiddleButtonShapes()
                    ) { Text(routine.displayText(), fontWeight = FontWeight.ExtraBold, maxLines = 1) }
                }
            }
            Spacer(Modifier.width(12.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (showRecords) {
                ToggleButton(checked = filter.recordsOnly, onCheckedChange = { onFilter(filter.copy(recordsOnly = it)) }) {
                    Text(stringResource(Res.string.exercise_detail_records), fontWeight = FontWeight.ExtraBold)
                }
            }
            if (showNotes) {
                ToggleButton(checked = filter.notesOnly, onCheckedChange = { onFilter(filter.copy(notesOnly = it)) }) {
                    Text(stringResource(Res.string.exercise_history_with_notes), fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

/** The head of a month: its name (with the year when not this year) and, on the right, how many workouts it has. */
@Composable
private fun TimelineMonthHeader(month: TimelineItem.Header, currentYear: Int, languageCode: String) {
    val name = remember(month.month, languageCode) { monthName(month.month) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { heading() }
            .padding(start = 6.dp, end = 6.dp, top = 14.dp, bottom = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = name + if (month.year != currentYear) " ${month.year}" else "",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = OnSurface,
            maxLines = 1,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = pluralStringResource(Res.plurals.import_history_workouts_count, month.count, month.count),
            style = MaterialTheme.typography.labelMedium,
            color = OnSurfaceVariant,
            maxLines = 1
        )
    }
}

/**
 * One workout, joined to its month's other workouts: the date tile, what the workout is called with what marks it (a
 * record, notes, a deload), its figure with the arrow of its trend, and its sets on one line. Open, it stands out of the
 * group and lists every set underneath.
 */
@Composable
private fun TimelineRow(
    entry: TimelineEntry,
    index: Int,
    count: Int,
    open: Boolean,
    kind: ExerciseKind,
    weightUnit: String,
    languageCode: String,
    onClick: () -> Unit
) {
    val corners = SegmentedShapes.corners(index, count, isActive = open)
    val shape = RoundedCornerShape(
        topStart = corners.topDp.dp, topEnd = corners.topDp.dp, bottomStart = corners.bottomDp.dp, bottomEnd = corners.bottomDp.dp
    )
    val date = remember(entry.timestamp) {
        Instant.fromEpochMilliseconds(entry.timestamp).toLocalDateTime(TimeZone.currentSystemDefault())
    }
    val dayName = remember(date.dayOfWeek, languageCode) { shortDayName(date.dayOfWeek) }
    val dateDescription = remember(entry.timestamp, languageCode) { fullDate(entry.timestamp) }
    val workout = entry.workout
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (open) SurfaceContainerHigh else SurfaceContainerLow)
            .clickable(
                onClickLabel = stringResource(if (open) Res.string.collapse else Res.string.exercise_history_show_sets),
                onClick = onClick
            )
            // A deload workout is listed, stepped back: its sets are not records
            .alpha(if (entry.isDeload) 0.7f else 1f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .width(48.dp)
                    .heightIn(min = 52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(SurfaceContainerHighest)
                    .clearAndSetSemantics { contentDescription = dateDescription },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = date.day.toString(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = OnSurface,
                    maxLines = 1
                )
                Text(text = dayName, style = MaterialTheme.typography.labelSmall, color = OnSurfaceVariant, maxLines = 1)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = entry.title.displayText(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = OnSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (entry.records.isNotEmpty()) {
                            PrescriptionPill(
                                text = stringResource(Res.string.exercise_history_pr),
                                containerColor = Primary,
                                contentColor = OnPrimary,
                                emphasized = true
                            )
                        }
                        if (entry.isDeload) DeloadBadge(showIcon = false)
                        if (entry.hasNotes) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Notes,
                                contentDescription = stringResource(Res.string.exercise_history_with_notes),
                                tint = OnSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    entryHeadline(workout, kind, weightUnit)?.let { headline ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            when (entry.trend) {
                                Trend.UP -> Icon(
                                    imageVector = Icons.Rounded.ArrowUpward,
                                    contentDescription = stringResource(Res.string.exercise_history_trend_up),
                                    tint = Primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Trend.DOWN -> Icon(
                                    imageVector = Icons.Rounded.ArrowDownward,
                                    contentDescription = stringResource(Res.string.exercise_history_trend_down),
                                    tint = OnSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                else -> Unit
                            }
                            Text(
                                text = headline,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = OnSurface,
                                maxLines = 1
                            )
                        }
                    }
                    if (open) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = null,
                            tint = OnSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Text(
                    text = entrySummary(workout, weightUnit),
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        AnimatedVisibility(visible = open, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            WorkoutSets(entry = entry, weightUnit = weightUnit)
        }
    }
}

/** The figure a workout is summed up by: its top weight, its reps, its longest hold, or its average speed. */
@Composable
private fun entryHeadline(workout: ExerciseWorkout, kind: ExerciseKind, weightUnit: String): String? = when (workout) {
    is ExercisePerformance -> when (kind) {
        ExerciseKind.STRENGTH -> workout.topWeightKg.takeIf { it > 0f }?.let { weightText(it, weightUnit) }
        ExerciseKind.BODYWEIGHT, ExerciseKind.TIME_AND_REPS -> workout.totalReps.takeIf { it > 0 }
            ?.let { stringResource(Res.string.compare_reps_value, it) }
        ExerciseKind.TIMED -> workout.longestHoldSeconds.takeIf { it > 0 }?.let { "${it}s" }
    }
    is CardioPerformance -> workout.averageSpeedKmh?.let { cardioSpeedText(it) }
    else -> null
}

/** The sets of a workout on one line: lifting by load ("62,5 ×7 · 67,5 ×4·4·4·4"), cardio as its time and distance. */
@Composable
internal fun entrySummary(workout: ExerciseWorkout, weightUnit: String): AnnotatedString = when (workout) {
    is ExercisePerformance -> {
        val runs = remember(workout) { ExerciseTimeline.setRuns(workout.sets) }
        setRunsText(runs, weightUnit)
    }
    is CardioPerformance -> {
        val text = if (workout.sets.size == 1) cardioSetValueText(workout.sets.first())
        else {
            val total = durationText(workout.totalSeconds) + if (workout.totalKm > 0f) " · " + distanceValueText(workout.totalKm) else ""
            total + " · " + pluralStringResource(Res.plurals.exercise_detail_sets, workout.sets.size, workout.sets.size)
        }
        AnnotatedString(text)
    }
    else -> AnnotatedString("")
}

/** [runs] as "62,5 ×7 · 67,5 ×4·4·4·4": the load stands out, the reps of its sets follow it. */
@Composable
internal fun setRunsText(runs: List<SetRun>, weightUnit: String): AnnotatedString {
    val strong = SpanStyle(color = OnSurface, fontWeight = FontWeight.Bold)
    val faint = SpanStyle(color = OnSurfaceVariant.copy(alpha = 0.5f))
    return remember(runs, weightUnit, strong, faint) {
        buildAnnotatedString {
            runs.forEachIndexed { index, run ->
                if (index > 0) withStyle(faint) { append(" · ") }
                val head = when {
                    run.intervalSeconds != null -> "${run.intervalSeconds}s"
                    run.weightKg > 0f -> WeightUnitConverter.format(WeightUnitConverter.convertDisplay(run.weightKg, weightUnit))
                    else -> ""
                }
                val values = "×" + run.values.joinToString("·") { if (run.inSeconds) "${it}s" else it.toString() }
                if (head.isEmpty()) {
                    // No load to lead with (push-ups): the reps are the figure
                    withStyle(strong) { append(values) }
                } else {
                    withStyle(strong) { append(head) }
                    // A no-break space: a load never ends a line away from its reps
                    append(" " + values)
                }
            }
        }
    }
}

/** Under an open row: the records the workout holds, then every set as the workout wrote it, run by run. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorkoutSets(entry: TimelineEntry, weightUnit: String) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        HorizontalDivider(color = OnSurfaceVariant.copy(alpha = 0.18f), modifier = Modifier.padding(bottom = 4.dp))
        if (entry.records.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                entry.records.forEach {
                    PrescriptionPill(text = stringResource(it), containerColor = Primary.copy(alpha = 0.16f), contentColor = Primary, emphasized = true)
                }
            }
        }
        when (val workout = entry.workout) {
            // An exercise done twice in the workout (warm-ups first, heavy sets last) lists each run on its own
            is ExercisePerformance -> workout.groups.forEachIndexed { index, run ->
                if (index > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = OnSurfaceVariant.copy(alpha = 0.18f))
                run.forEach { set -> PerformanceSetRow(set = set, weightUnit = weightUnit) }
            }
            // The same activity twice in the workout (a warm-up and a cool-down) lists each run on its own
            is CardioPerformance -> workout.runs.forEachIndexed { index, run ->
                if (index > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = OnSurfaceVariant.copy(alpha = 0.18f))
                run.forEach { set -> CardioSetRow(set = set) }
            }
        }
    }
}

@Composable
private fun PerformanceSetRow(set: SetLogEntity, weightUnit: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(Res.string.set_number, set.numeroSerie),
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnSurfaceVariant
                )
                if (set.isWarmup) PrescriptionPill(text = stringResource(Res.string.compare_warmup_set), containerColor = SurfaceContainerHighest)
            }
            Text(
                text = setValueText(set, weightUnit),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = OnSurface
            )
        }
        SetLogBadges(set = set, modifier = Modifier.padding(top = 2.dp))
        SetNote(set.note)
    }
}

@Composable
private fun CardioSetRow(set: CardioLogEntity) {
    val rpeScale = LocalRpeSettings.current.scale
    val rpeText = LocalPrescriptionText.current
    val rpe = set.rpe?.let { " · " + rpeText.rpeBadge(it, rpeScale) }.orEmpty()
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(Res.string.set_number, set.numeroSerie),
                style = MaterialTheme.typography.bodyMedium,
                color = OnSurfaceVariant
            )
            Text(
                text = cardioSetValueText(set) + rpe,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = OnSurface
            )
        }
        SetNote(set.note)
    }
}

@Composable
private fun SetNote(note: String?) {
    if (note.isNullOrBlank()) return
    Row(modifier = Modifier.padding(top = 2.dp, start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.Notes,
            contentDescription = null,
            tint = OnSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.size(12.dp)
        )
        Text(
            text = note,
            style = MaterialTheme.typography.labelSmall,
            color = OnSurfaceVariant,
            fontStyle = FontStyle.Italic,
            modifier = Modifier.padding(start = 4.dp)
        )
    }
}
