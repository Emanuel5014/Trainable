package com.emanuel5014.trainable.ui.screens.exercise

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.local.entity.ExerciseEntity
import com.emanuel5014.trainable.domain.exercise.CardioHistory
import com.emanuel5014.trainable.domain.exercise.ExerciseHistory
import com.emanuel5014.trainable.domain.exercise.ExerciseKind
import com.emanuel5014.trainable.domain.exercise.ProgressMetric
import com.emanuel5014.trainable.domain.exercise.ProgressPeriod
import com.emanuel5014.trainable.domain.exercise.SetupNote
import com.emanuel5014.trainable.platform.formatLocalDecimals
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.add
import com.emanuel5014.trainable.sharedui.resources.analytics_estimated_1rm_short
import com.emanuel5014.trainable.sharedui.resources.analytics_no_data_range
import com.emanuel5014.trainable.sharedui.resources.deload_records_note
import com.emanuel5014.trainable.sharedui.resources.edit
import com.emanuel5014.trainable.sharedui.resources.exercise_detail_cardio_total
import com.emanuel5014.trainable.sharedui.resources.exercise_detail_empty
import com.emanuel5014.trainable.sharedui.resources.exercise_detail_last_time
import com.emanuel5014.trainable.sharedui.resources.exercise_detail_records
import com.emanuel5014.trainable.sharedui.resources.exercise_detail_sessions
import com.emanuel5014.trainable.sharedui.resources.exercise_detail_sets
import com.emanuel5014.trainable.sharedui.resources.exercise_progress_metric_1rm
import com.emanuel5014.trainable.sharedui.resources.exercise_progress_metric_max
import com.emanuel5014.trainable.sharedui.resources.exercise_progress_period_1y
import com.emanuel5014.trainable.sharedui.resources.exercise_progress_period_3m
import com.emanuel5014.trainable.sharedui.resources.exercise_progress_period_6m
import com.emanuel5014.trainable.sharedui.resources.exercise_progress_period_all
import com.emanuel5014.trainable.sharedui.resources.exercise_progress_title
import com.emanuel5014.trainable.sharedui.resources.exercise_record_longest_hold
import com.emanuel5014.trainable.sharedui.resources.exercise_record_most_reps_interval
import com.emanuel5014.trainable.sharedui.resources.exercise_record_short_cardio_farthest
import com.emanuel5014.trainable.sharedui.resources.exercise_record_short_cardio_longest
import com.emanuel5014.trainable.sharedui.resources.exercise_record_short_cardio_speed
import com.emanuel5014.trainable.sharedui.resources.exercise_record_short_heaviest
import com.emanuel5014.trainable.sharedui.resources.exercise_record_short_reps_session
import com.emanuel5014.trainable.sharedui.resources.exercise_record_short_reps_set
import com.emanuel5014.trainable.sharedui.resources.exercise_setup_detail_empty
import com.emanuel5014.trainable.sharedui.resources.exercise_setup_detail_hint
import com.emanuel5014.trainable.sharedui.resources.exercise_setup_title
import com.emanuel5014.trainable.sharedui.resources.volume
import com.emanuel5014.trainable.ui.components.LocalExercisePlatformUi
import com.emanuel5014.trainable.ui.components.analytics.ChartTicks
import com.emanuel5014.trainable.ui.components.analytics.TrendChart
import com.emanuel5014.trainable.ui.components.analytics.axisNumber
import com.emanuel5014.trainable.ui.components.analytics.tenths
import com.emanuel5014.trainable.ui.components.distanceValueText
import com.emanuel5014.trainable.ui.components.setValueText
import com.emanuel5014.trainable.ui.redesign.RedesignCard
import com.emanuel5014.trainable.ui.redesign.RedesignSwitch
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.TraitPill
import com.emanuel5014.trainable.ui.redesign.redesignButton
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.screens.history.displayText
import com.emanuel5014.trainable.ui.screens.settings.RowIcon
import com.emanuel5014.trainable.ui.screens.settings.SettingsCard
import com.emanuel5014.trainable.ui.screens.settings.SettingsGroup
import com.emanuel5014.trainable.ui.screens.settings.SettingsLabel
import com.emanuel5014.trainable.ui.screens.settings.SettingsNote
import com.emanuel5014.trainable.ui.screens.settings.SettingsPanel
import com.emanuel5014.trainable.ui.screens.settings.settingsColors
import com.emanuel5014.trainable.ui.util.formatDayMonth
import com.emanuel5014.trainable.util.WeightUnitConverter
import kotlin.math.roundToInt
import kotlin.time.Clock
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The Riepilogo: the picture, what was merged, the last time, the records, the progress and how the machine is set. A tap
 * on the last time or on a record goes to that workout in the Storico.
 */
internal fun LazyListScope.exerciseSummary(
    state: ExerciseDetailUiState,
    exercise: ExerciseEntity,
    entries: List<TimelineEntry>,
    onOpenMedia: () -> Unit,
    onUndoMerge: (Int) -> Unit,
    onEditSetup: (() -> Unit)?,
    equipment: @Composable () -> Unit,
    onShowWorkout: (String) -> Unit
) {
    val history = state.history ?: return
    val cardio = state.cardioHistory?.takeIf { it.performances.isNotEmpty() }
    exercise.mediaPath?.let { media ->
        item(key = "media") {
            LocalExercisePlatformUi.current.MediaCard(media, onOpenMedia, Modifier.padding(top = 16.dp).fillMaxWidth().height(200.dp))
        }
    }
    if (state.merges.asWinner.isNotEmpty() || state.merges.asLoser != null) {
        item(key = "merges") { MergeRows(state.merges, state.languageCode, onUndoMerge, Modifier.padding(top = 16.dp)) }
    }
    item(key = "equipment") { equipment() }
    item(key = "last_time") {
        SettingsGroup(stringResource(Res.string.exercise_detail_last_time), Modifier.padding(top = 22.dp)) {
            val last = entries.firstOrNull()
            if (last != null) LastTimeCard(last, state.weightUnit) { onShowWorkout(last.key) }
            else SettingsPanel {
                Text(
                    stringResource(Res.string.exercise_detail_empty), fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold,
                    color = settingsColors().onVariant
                )
            }
        }
    }
    if (cardio != null) item(key = "cardio_records") { CardioRecords(cardio, onShowWorkout) }
    if (history.performances.isNotEmpty()) {
        item(key = "records") { SetRecords(history, state.weightUnit, onShowWorkout) }
        if (history.progressPoints(ProgressMetric.TOP_WEIGHT).size >= 2) item(key = "progress") { ProgressCard(history, state.weightUnit) }
    }
    // The machine setup (issue #67): shown when there is one, offered when it can be written; with one piece of
    // equipment shown, that one's (the exercise's until it has its own)
    val setupNote = (state.filteredEquipment?.setupNote ?: exercise.setupNote)?.takeIf { it.isNotBlank() }
    if (setupNote != null || onEditSetup != null) item(key = "setup") { SetupCard(setupNote, onEditSetup) }
}

/** The newest workout of the exercise: when, under what name, and its sets on one line. A tap opens it in the Storico. */
@Composable
private fun LastTimeCard(entry: TimelineEntry, weightUnit: String, onClick: () -> Unit) = SettingsCard {
    val colors = settingsColors()
    Row(
        Modifier.fillMaxWidth().redesignPress(role = Role.Button, onClick = onClick).padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RowIcon(rememberVectorPainter(Icons.Rounded.CalendarMonth))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                formatDayMonth(entry.timestamp) + " \u00B7 " + entry.title.displayText(), fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold,
                color = colors.on, maxLines = 2, overflow = TextOverflow.Ellipsis
            )
            Text(
                entrySummary(entry.workout, weightUnit, colors), fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant,
                maxLines = 2, overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** One record: what it is, its [figure] with its [unit], how ([how], the reps of a weight) and when; [sessionKey] is the row of its workout in the Storico. */
private class RecordTile(val label: String, val figure: String, val unit: String, val how: String?, val timestamp: Long, val sessionKey: String)

/** The records as tiles of one card, every tile as tall as the tallest. */
@Composable
private fun RecordTiles(tiles: List<RecordTile>, onShowWorkout: (String) -> Unit) {
    if (tiles.isEmpty()) return
    val colors = settingsColors()
    RedesignCard(body = colors.cardHigh, modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(10.dp)) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            tiles.forEach { tile ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .redesignButton(RoundedCornerShape(22.dp), colors.track) { onShowWorkout(tile.sessionKey) }
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        tile.label, fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.Bold, color = colors.onVariant, maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.weight(1f))
                    BasicText(
                        buildAnnotatedString {
                            append(tile.figure)
                            if (tile.unit.isNotEmpty()) withStyle(
                                SpanStyle(fontSize = 0.55.em, fontWeight = FontWeight.Bold, letterSpacing = 0.sp, color = colors.onVariant)
                            ) { append(" " + tile.unit) }
                        },
                        style = LocalTextStyle.current.merge(lineHeight = 27.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp, color = colors.on),
                        maxLines = 1, softWrap = false,
                        autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = 22.sp, stepSize = 0.5.sp)
                    )
                    Text(
                        listOfNotNull(tile.how, formatDayMonth(tile.timestamp)).joinToString(" \u00B7 "), fontSize = 12.sp, lineHeight = 15.sp,
                        fontWeight = FontWeight.SemiBold, color = colors.onVariant, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/** The records under their name, and what they are the best of. */
@Composable
private fun RecordsGroup(tiles: List<RecordTile>, total: String, deload: Boolean, onShowWorkout: (String) -> Unit) =
    Column(Modifier.padding(top = 22.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SettingsLabel(stringResource(Res.string.exercise_detail_records))
        RecordTiles(tiles, onShowWorkout)
        SettingsNote(total)
        // Why a deload workout is not among them
        if (deload) SettingsNote(stringResource(Res.string.deload_records_note))
    }

@Composable
private fun SetRecords(history: ExerciseHistory, weightUnit: String, onShowWorkout: (String) -> Unit) {
    val records = history.records
    fun key(sessionId: Int) = TimelineEntry.SETS_KEY + sessionId
    fun weight(kg: Float) = WeightUnitConverter.format(WeightUnitConverter.convertDisplay(kg, weightUnit))
    val tiles = buildList {
        when (history.kind) {
            ExerciseKind.STRENGTH -> {
                records.heaviest?.let {
                    add(
                        RecordTile(
                            stringResource(Res.string.exercise_record_short_heaviest), weight(it.set.pesoSollevato), weightUnit, "\u00D7 ${it.set.repsEffettive}",
                            it.timestamp, key(it.set.sessionId)
                        )
                    )
                }
                records.bestE1rm?.let {
                    add(RecordTile(stringResource(Res.string.analytics_estimated_1rm_short), weight(it.value), weightUnit, null, it.timestamp, key(it.sessionId)))
                }
                records.bestVolume?.let {
                    val volume = formatLocalDecimals(WeightUnitConverter.convertDisplay(it.value, weightUnit).toDouble(), 0)
                    add(RecordTile(stringResource(Res.string.volume), volume, weightUnit, null, it.timestamp, key(it.sessionId)))
                }
            }
            ExerciseKind.BODYWEIGHT -> {
                records.mostRepsInSet?.let {
                    add(
                        RecordTile(
                            stringResource(Res.string.exercise_record_short_reps_set), it.set.repsEffettive.toString(), "", null, it.timestamp, key(it.set.sessionId)
                        )
                    )
                }
                records.mostRepsInSession?.let {
                    add(
                        RecordTile(
                            stringResource(Res.string.exercise_record_short_reps_session), it.value.toInt().toString(), "", null, it.timestamp, key(it.sessionId)
                        )
                    )
                }
            }
            ExerciseKind.TIMED -> records.longestHold?.let {
                add(RecordTile(stringResource(Res.string.exercise_record_longest_hold), setValueText(it.set, weightUnit), "", null, it.timestamp, key(it.set.sessionId)))
            }
            ExerciseKind.TIME_AND_REPS -> records.mostRepsInSet?.let {
                add(
                    RecordTile(
                        stringResource(Res.string.exercise_record_most_reps_interval), setValueText(it.set, weightUnit), "", null, it.timestamp, key(it.set.sessionId)
                    )
                )
            }
        }
    }
    val sessions = pluralStringResource(Res.plurals.exercise_detail_sessions, records.sessionCount, records.sessionCount)
    val sets = pluralStringResource(Res.plurals.exercise_detail_sets, records.workingSetCount, records.workingSetCount)
    RecordsGroup(tiles, "$sessions \u00B7 $sets", history.performances.any { it.isDeload }, onShowWorkout)
}

@Composable
private fun CardioRecords(cardio: CardioHistory, onShowWorkout: (String) -> Unit) {
    val records = cardio.records
    fun tile(label: String, value: String, timestamp: Long, sessionId: Int) =
        RecordTile(label, value.substringBeforeLast(' '), value.substringAfterLast(' ', ""), null, timestamp, TimelineEntry.CARDIO_KEY + sessionId)
    val tiles = listOfNotNull(
        records.longestSession?.let { tile(stringResource(Res.string.exercise_record_short_cardio_longest), durationText(it.value.roundToInt()), it.timestamp, it.sessionId) },
        records.farthestSession?.let { tile(stringResource(Res.string.exercise_record_short_cardio_farthest), distanceValueText(it.value), it.timestamp, it.sessionId) },
        records.bestSpeed?.let { tile(stringResource(Res.string.exercise_record_short_cardio_speed), cardioSpeedText(it.value), it.timestamp, it.sessionId) }
    )
    val sessions = pluralStringResource(Res.plurals.exercise_detail_sessions, records.sessionCount, records.sessionCount)
    val sets = pluralStringResource(Res.plurals.exercise_detail_sets, records.setCount, records.setCount)
    val total = durationText(records.totalSeconds.toInt()) + if (records.totalKm > 0f) " \u00B7 " + distanceValueText(records.totalKm) else ""
    RecordsGroup(
        tiles, "$sessions \u00B7 $sets \u00B7 " + stringResource(Res.string.exercise_detail_cardio_total, total), cardio.performances.any { it.isDeload }, onShowWorkout
    )
}

/**
 * The progress of a weighted exercise, one point per workout: the estimated 1RM, the top weight or the volume, over the
 * last months or since the first workout. The figure beside the name is the newest point's.
 */
@Composable
private fun ProgressCard(history: ExerciseHistory, weightUnit: String) {
    var metric by rememberSaveable { mutableStateOf(ProgressMetric.E1RM) }
    var period by rememberSaveable { mutableStateOf(ProgressPeriod.ALL) }
    val now = remember { Clock.System.now().toEpochMilliseconds() }
    // The points carry kilograms: the chart and its figure are drawn in the unit the user chose
    val shown = remember(history, metric, period, weightUnit) {
        period.keep(history.progressPoints(metric), now).map { it.copy(value = WeightUnitConverter.convertDisplay(it.value, weightUnit)) }
    }
    val colors = settingsColors()
    val whole = metric == ProgressMetric.VOLUME
    val figure: (Float) -> String = { if (whole) formatLocalDecimals(it.toDouble(), 0) else tenths(it) }
    RedesignCard(body = colors.cardHigh, modifier = Modifier.padding(top = 16.dp).fillMaxWidth(), contentPadding = PaddingValues(10.dp)) {
        Row(Modifier.padding(horizontal = 6.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(Res.string.exercise_progress_title), fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = colors.onVariant,
                modifier = Modifier.weight(1f).semantics { heading() }
            )
            Text(
                shown.lastOrNull()?.let { "${figure(it.value)} $weightUnit" } ?: "\u2013", fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.5).sp, color = colors.on, maxLines = 1
            )
        }
        RedesignSwitch(
            options = listOf(
                ProgressMetric.E1RM to stringResource(Res.string.exercise_progress_metric_1rm),
                ProgressMetric.TOP_WEIGHT to stringResource(Res.string.exercise_progress_metric_max),
                ProgressMetric.VOLUME to stringResource(Res.string.volume)
            ),
            selected = metric,
            onSelect = { metric = it },
            colors = colors,
            modifier = Modifier.padding(top = 6.dp)
        )
        if (shown.isEmpty()) Text(
            stringResource(Res.string.analytics_no_data_range), fontSize = 15.sp, lineHeight = 20.sp, color = colors.onVariant,
            modifier = Modifier.padding(vertical = 32.dp, horizontal = 6.dp)
        ) else TrendChart(
            points = remember(shown) { ChartTicks.bestOfWeeks(shown) },
            colors = colors,
            name = stringResource(Res.string.exercise_progress_title),
            value = { "${figure(it)} $weightUnit" },
            axis = ::axisNumber,
            modifier = Modifier.padding(top = 14.dp, start = 6.dp, end = 6.dp)
        )
        RedesignSwitch(
            options = listOf(
                ProgressPeriod.THREE_MONTHS to stringResource(Res.string.exercise_progress_period_3m),
                ProgressPeriod.SIX_MONTHS to stringResource(Res.string.exercise_progress_period_6m),
                ProgressPeriod.YEAR to stringResource(Res.string.exercise_progress_period_1y),
                ProgressPeriod.ALL to stringResource(Res.string.exercise_progress_period_all)
            ),
            selected = period,
            onSelect = { period = it },
            colors = colors,
            modifier = Modifier.padding(top = 12.dp)
        )
    }
}

/** The machine setup with the button that edits it; empty, a line on what it is for and an Add button. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SetupCard(note: String?, onEdit: (() -> Unit)?) {
    val colors = settingsColors()
    RedesignCard(body = colors.cardHigh, modifier = Modifier.padding(top = 16.dp).fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            RowIcon(rememberVectorPainter(Icons.Rounded.Tune))
            Text(
                stringResource(Res.string.exercise_setup_title), fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on,
                modifier = Modifier.weight(1f).semantics { heading() }
            )
            if (onEdit != null) SheetButton(
                stringResource(if (note != null) Res.string.edit else Res.string.add), colors, icon = if (note != null) Icons.Rounded.Edit else Icons.Rounded.Add,
                onClick = onEdit
            )
        }
        if (note != null) FlowRow(
            Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)
        ) { SetupNote.chips(note).forEach { TraitPill(it, colors) } }
        Text(
            stringResource(if (note != null) Res.string.exercise_setup_detail_hint else Res.string.exercise_setup_detail_empty), fontSize = 13.sp, lineHeight = 18.sp,
            fontWeight = FontWeight.Medium, color = colors.onVariant, modifier = Modifier.padding(top = 12.dp)
        )
    }
}
