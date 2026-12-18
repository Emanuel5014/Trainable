package com.emanuel5014.trainable.ui.screens.exercise

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.emanuel5014.trainable.domain.exercise.TimelineMonth
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.all
import com.emanuel5014.trainable.sharedui.resources.collapse
import com.emanuel5014.trainable.sharedui.resources.compare_reps_value
import com.emanuel5014.trainable.sharedui.resources.compare_warmup_set
import com.emanuel5014.trainable.sharedui.resources.deload_badge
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
import com.emanuel5014.trainable.ui.components.SetLogBadges
import com.emanuel5014.trainable.ui.components.cardioSetValueText
import com.emanuel5014.trainable.ui.components.distanceValueText
import com.emanuel5014.trainable.ui.components.setValueText
import com.emanuel5014.trainable.ui.redesign.PageChips
import com.emanuel5014.trainable.ui.redesign.RedesignChip
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.SheetRowSeparator
import com.emanuel5014.trainable.ui.redesign.SmallBadge
import com.emanuel5014.trainable.ui.redesign.pageGroup
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.screens.history.displayText
import com.emanuel5014.trainable.ui.screens.settings.SettingsLabel
import com.emanuel5014.trainable.ui.screens.settings.SettingsPanel
import com.emanuel5014.trainable.ui.screens.settings.settingsColors
import com.emanuel5014.trainable.ui.util.fullDate
import com.emanuel5014.trainable.ui.util.monthName
import com.emanuel5014.trainable.ui.util.shortDayName
import com.emanuel5014.trainable.ui.util.uppercaseUi
import com.emanuel5014.trainable.util.WeightUnitConverter
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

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

/** Where the workout [key] is in the list that [exerciseTimeline] makes of [months], -1 when it is not there. */
internal fun timelineIndex(months: List<TimelineMonth<TimelineEntry>>, key: String): Int {
    var line = TIMELINE_LINES_BEFORE_MONTHS
    months.forEach { month ->
        val at = month.workouts.indexOfFirst { it.key == key }
        if (at >= 0) return line + 1 + at
        line += 1 + month.workouts.size
    }
    return -1
}

/** The equipment and the filters. */
private const val TIMELINE_LINES_BEFORE_MONTHS = 2

/**
 * The Storico: every workout of the exercise by month, one row each with its sets summed up by load. A tap opens the row
 * in place with every set as the workout wrote it. [months] are the [entries] as [filter] narrows them; [equipment] goes
 * above the filters.
 */
internal fun LazyListScope.exerciseTimeline(
    entries: List<TimelineEntry>,
    months: List<TimelineMonth<TimelineEntry>>,
    kind: ExerciseKind,
    weightUnit: String,
    languageCode: String,
    filter: TimelineFilter,
    onFilter: (TimelineFilter) -> Unit,
    openKey: String?,
    onToggle: (String) -> Unit,
    colors: RedesignColors,
    equipment: @Composable () -> Unit
) {
    item(key = "equipment") { equipment() }
    // One workout leaves nothing to narrow; the slot stays, so the rows keep their place in the list
    item(key = "timeline_filters") { if (entries.size > 1) TimelineFilters(entries, filter, onFilter, colors) }
    if (months.isEmpty()) item(key = "timeline_empty") {
        SettingsPanel(Modifier.padding(top = 22.dp)) {
            Text(
                stringResource(Res.string.history_filter_none_shown), fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold,
                color = settingsColors().onVariant
            )
        }
    }
    months.forEach { month ->
        item(key = "m${month.year}-${month.month}") {
            val currentYear = remember { Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).year }
            val name = remember(month.month, languageCode) { monthName(month.month) }
            val count = month.workouts.size
            SettingsLabel(
                name + (if (month.year != currentYear) " ${month.year}" else "") + " \u00B7 " +
                    pluralStringResource(Res.plurals.import_history_workouts_count, count, count),
                Modifier.animateItem().padding(top = 22.dp, bottom = 8.dp)
            )
        }
        pageGroup(month.workouts, key = { it.key }, colors = colors, inset = 16.dp) { entry ->
            TimelineRow(entry, entry.key == openKey, kind, weightUnit, languageCode, colors) { onToggle(entry.key) }
        }
    }
}

/**
 * The filters: the routines in one line (one at a time), then the records and the notes, which add to it. A filter that
 * could not narrow anything (one routine only, no notes) is not offered.
 */
@Composable
private fun TimelineFilters(entries: List<TimelineEntry>, filter: TimelineFilter, onFilter: (TimelineFilter) -> Unit, colors: RedesignColors) {
    val routines = remember(entries) { ExerciseTimeline.routines(entries) }
    val records = remember(entries) { entries.any { it.records.isNotEmpty() } }
    val notes = remember(entries) { entries.any { it.hasNotes } }
    if (routines.size <= 1 && !records && !notes) return
    Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (routines.size > 1) PageChips {
            RedesignChip(stringResource(Res.string.all), filter.routine == null, colors, onPage = true) { onFilter(filter.copy(routine = null)) }
            routines.forEach { routine ->
                RedesignChip(routine.displayText(), filter.routine == routine, colors, onPage = true) { onFilter(filter.copy(routine = routine)) }
            }
        }
        if (records || notes) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (records) RedesignChip(stringResource(Res.string.exercise_detail_records), filter.recordsOnly, colors, onPage = true) {
                onFilter(filter.copy(recordsOnly = !filter.recordsOnly))
            }
            if (notes) RedesignChip(stringResource(Res.string.exercise_history_with_notes), filter.notesOnly, colors, onPage = true) {
                onFilter(filter.copy(notesOnly = !filter.notesOnly))
            }
        }
    }
}

/**
 * One workout: the date tile, what the workout is called with what marks it (a record, notes, a deload), its figure with
 * the arrow of its trend, and its sets on one line. Open, it lists every set underneath.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TimelineRow(
    entry: TimelineEntry,
    open: Boolean,
    kind: ExerciseKind,
    weightUnit: String,
    languageCode: String,
    colors: RedesignColors,
    onClick: () -> Unit
) {
    val turn by animateFloatAsState(if (open) 180f else 0f, tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth), label = "arrow")
    Column(
        Modifier
            .fillMaxWidth()
            .redesignPress(onClickLabel = stringResource(if (open) Res.string.collapse else Res.string.exercise_history_show_sets), onClick = onClick)
            // A deload workout is listed, stepped back: its sets are not records
            .alpha(if (entry.isDeload) 0.7f else 1f)
            .padding(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            SmallDayTile(entry.timestamp, languageCode, colors, filled = open)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(3.dp),
                    itemVerticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        entry.title.displayText(), fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on, maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (entry.records.isNotEmpty()) SmallBadge(stringResource(Res.string.exercise_history_pr), colors, strong = true)
                    if (entry.isDeload) SmallBadge(stringResource(Res.string.deload_badge), colors, outlined = true)
                    if (entry.hasNotes) Icon(
                        Icons.AutoMirrored.Rounded.Notes, contentDescription = stringResource(Res.string.exercise_history_with_notes), tint = colors.onVariant,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Text(
                    entrySummary(entry.workout, weightUnit, colors), fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold,
                    color = colors.onVariant, maxLines = 2, overflow = TextOverflow.Ellipsis
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                entryHeadline(entry.workout, kind, weightUnit)?.let { headline ->
                    when (entry.trend) {
                        Trend.UP -> Icon(
                            Icons.Rounded.ArrowUpward, contentDescription = stringResource(Res.string.exercise_history_trend_up), tint = colors.accent,
                            modifier = Modifier.size(15.dp)
                        )
                        Trend.DOWN -> Icon(
                            Icons.Rounded.ArrowDownward, contentDescription = stringResource(Res.string.exercise_history_trend_down), tint = colors.onVariant,
                            modifier = Modifier.size(15.dp)
                        )
                        else -> Unit
                    }
                    Text(headline, fontSize = 15.sp, lineHeight = 18.sp, fontWeight = FontWeight.ExtraBold, color = colors.on, maxLines = 1)
                }
                Icon(
                    Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = colors.onVariant,
                    modifier = Modifier.size(18.dp).graphicsLayer { rotationZ = turn }
                )
            }
        }
        AnimatedVisibility(
            visible = open,
            enter = expandVertically(tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth)) + fadeIn(tween(RedesignMotion.OPEN)),
            exit = shrinkVertically(tween(RedesignMotion.CLOSE, easing = RedesignMotion.Smooth)) + fadeOut(tween(RedesignMotion.CLOSE))
        ) { WorkoutSets(entry, weightUnit, colors) }
    }
}

/** The day of a workout in a list of rows: the number over the short weekday. */
@Composable
internal fun SmallDayTile(timestamp: Long, languageCode: String, colors: RedesignColors, filled: Boolean) {
    val date = remember(timestamp) { Instant.fromEpochMilliseconds(timestamp).toLocalDateTime(TimeZone.currentSystemDefault()) }
    val dayName = remember(date.dayOfWeek, languageCode) { shortDayName(date.dayOfWeek) }
    val description = remember(timestamp, languageCode) { fullDate(timestamp) }
    val body by animateColorAsState(if (filled) colors.pick else colors.track, tween(RedesignMotion.OPEN), label = "day")
    val ink = if (filled) colors.onPick else colors.on
    Column(
        Modifier.width(44.dp).heightIn(min = 48.dp).background(body, RoundedCornerShape(16.dp)).clearAndSetSemantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(date.day.toString(), fontSize = 18.sp, lineHeight = 20.sp, fontWeight = FontWeight.Black, color = ink, maxLines = 1)
        Text(dayName, fontSize = 11.sp, lineHeight = 13.sp, fontWeight = FontWeight.ExtraBold, color = ink.copy(alpha = 0.8f), maxLines = 1)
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
internal fun entrySummary(workout: ExerciseWorkout, weightUnit: String, colors: RedesignColors): AnnotatedString = when (workout) {
    is ExercisePerformance -> {
        val runs = remember(workout) { ExerciseTimeline.setRuns(workout.sets) }
        setRunsText(runs, weightUnit, colors)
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
internal fun setRunsText(runs: List<SetRun>, weightUnit: String, colors: RedesignColors): AnnotatedString {
    val strong = SpanStyle(color = colors.on, fontWeight = FontWeight.Bold)
    val faint = SpanStyle(color = colors.onVariant.copy(alpha = 0.5f))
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
private fun WorkoutSets(entry: TimelineEntry, weightUnit: String, colors: RedesignColors) {
    Column(Modifier.fillMaxWidth().padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (entry.records.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            entry.records.forEach { SmallBadge(stringResource(it), colors, strong = true) }
        }
        when (val workout = entry.workout) {
            // An exercise done twice in the workout (warm-ups first, heavy sets last) lists each run on its own
            is ExercisePerformance -> workout.groups.forEachIndexed { index, run ->
                if (index > 0) SheetRowSeparator(colors, inset = 0.dp)
                run.forEach { set ->
                    SetLine(set.numeroSerie, setValueText(set, weightUnit), colors, warmup = set.isWarmup, note = set.note) { SetLogBadges(set = set) }
                }
            }
            // The same activity twice in the workout (a warm-up and a cool-down) lists each run on its own
            is CardioPerformance -> workout.runs.forEachIndexed { index, run ->
                if (index > 0) SheetRowSeparator(colors, inset = 0.dp)
                run.forEach { set ->
                    val rpe = set.rpe?.let { " \u00B7 " + LocalPrescriptionText.current.rpeBadge(it, LocalRpeSettings.current.scale) }.orEmpty()
                    SetLine(set.numeroSerie, cardioSetValueText(set) + rpe, colors, note = set.note)
                }
            }
        }
    }
}

/** One set of a workout already done: its number in a circle (R for a warm-up), its value at the right, what marks it and its note under. */
@Composable
internal fun SetLine(
    number: Int,
    value: String,
    colors: RedesignColors,
    warmup: Boolean = false,
    note: String? = null,
    badges: @Composable () -> Unit = {}
) = Column(Modifier.fillMaxWidth()) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        val label = stringResource(Res.string.set_number, number)
        Box(Modifier.size(28.dp).background(if (warmup) colors.track else colors.pick, CircleShape), contentAlignment = Alignment.Center) {
            Text(
                if (warmup) stringResource(Res.string.compare_warmup_set).take(1).uppercaseUi() else number.toString(), fontSize = 12.sp, lineHeight = 15.sp,
                fontWeight = FontWeight.ExtraBold, color = if (warmup) colors.on else colors.onPick, maxLines = 1, modifier = Modifier.clearAndSetSemantics {}
            )
        }
        Box(Modifier.weight(1f)) {
            if (warmup) SmallBadge(stringResource(Res.string.compare_warmup_set), colors)
            else Text(label, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = colors.on)
        }
        Text(value, fontSize = 15.sp, lineHeight = 19.sp, fontWeight = FontWeight.ExtraBold, color = colors.on, textAlign = TextAlign.End)
    }
    Column(Modifier.padding(start = 38.dp)) {
        badges()
        if (!note.isNullOrBlank()) Text(
            note, fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium, fontStyle = FontStyle.Italic, color = colors.onVariant,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}
