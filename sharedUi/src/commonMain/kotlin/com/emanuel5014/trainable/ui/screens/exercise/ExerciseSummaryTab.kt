package com.emanuel5014.trainable.ui.screens.exercise

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.domain.exercise.CardioHistory
import com.emanuel5014.trainable.domain.exercise.EquipmentFilter
import com.emanuel5014.trainable.domain.exercise.ExerciseHistory
import com.emanuel5014.trainable.domain.exercise.ExerciseKind
import com.emanuel5014.trainable.domain.exercise.ExerciseTraits
import com.emanuel5014.trainable.domain.exercise.ProgressMetric
import com.emanuel5014.trainable.domain.exercise.ProgressPeriod
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.analytics_estimated_1rm_short
import com.emanuel5014.trainable.sharedui.resources.analytics_no_data_range
import com.emanuel5014.trainable.sharedui.resources.compare_reps_value
import com.emanuel5014.trainable.sharedui.resources.exercise_detail_cardio_total
import com.emanuel5014.trainable.sharedui.resources.exercise_detail_empty
import com.emanuel5014.trainable.sharedui.resources.exercise_detail_last_time
import com.emanuel5014.trainable.sharedui.resources.exercise_detail_records
import com.emanuel5014.trainable.sharedui.resources.exercise_detail_sessions
import com.emanuel5014.trainable.sharedui.resources.exercise_detail_sets
import com.emanuel5014.trainable.sharedui.resources.exercise_media_add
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
import com.emanuel5014.trainable.sharedui.resources.volume
import com.emanuel5014.trainable.ui.components.DeletedExercisePill
import com.emanuel5014.trainable.ui.components.GymCard
import com.emanuel5014.trainable.ui.components.LocalExercisePlatformUi
import com.emanuel5014.trainable.ui.components.analytics.AnalyticsLineChart
import com.emanuel5014.trainable.ui.components.distanceValueText
import com.emanuel5014.trainable.ui.components.setValueText
import com.emanuel5014.trainable.ui.screens.history.displayText
import com.emanuel5014.trainable.ui.theme.OnPrimary
import com.emanuel5014.trainable.ui.theme.OnSurface
import com.emanuel5014.trainable.ui.theme.OnSurfaceVariant
import com.emanuel5014.trainable.ui.theme.Primary
import com.emanuel5014.trainable.ui.theme.Shapes
import com.emanuel5014.trainable.ui.theme.SurfaceContainerHigh
import com.emanuel5014.trainable.ui.theme.SurfaceContainerHighest
import com.emanuel5014.trainable.ui.util.DateFormatter
import com.emanuel5014.trainable.ui.util.uppercaseUi
import com.emanuel5014.trainable.util.WeightUnitConverter
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt
import kotlin.time.Clock

/**
 * The Riepilogo tab: what the exercise is, the last time it was done, its records and its progress. A tap on the last
 * time or on a record goes to that workout in the Storico ([onShowWorkout], null when the page has no Storico).
 */
@Composable
internal fun ExerciseSummaryTab(
    state: ExerciseDetailUiState,
    entries: List<TimelineEntry>,
    onOpenMedia: () -> Unit,
    onAddMedia: () -> Unit,
    onUndoMerge: (Int) -> Unit,
    onEditSetup: (() -> Unit)?,
    onEquipmentFilter: (EquipmentFilter) -> Unit,
    onShowWorkout: ((String) -> Unit)?
) {
    val mediaUi = LocalExercisePlatformUi.current
    val exercise = state.exercise ?: return
    val history = state.history ?: return
    val cardio = state.cardioHistory?.takeIf { it.performances.isNotEmpty() }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        val mediaFile = exercise.mediaPath
        if (mediaFile != null) {
            item(key = "media") {
                mediaUi.MediaCard(fileName = mediaFile, onOpen = onOpenMedia, modifier = Modifier.fillMaxWidth().height(200.dp))
            }
        }
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    // Without a picture the place for one is a small button, not a card as tall as the records
                    if (mediaFile == null) AddMediaButton(onClick = onAddMedia)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = ExerciseTranslations.translateCategory(exercise.categoria, state.languageCode).uppercaseUi(),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (exercise.isDeleted) OnSurfaceVariant.copy(alpha = 0.7f) else Primary,
                                fontWeight = FontWeight.ExtraBold
                            )
                            if (exercise.isDeleted) DeletedExercisePill()
                        }
                        ExerciseTraits.of(exercise).takeUnless { it.isEmpty }?.let { ExerciseTraitChips(it) }
                    }
                }
                exercise.descrizione?.takeIf { it.isNotBlank() }?.let {
                    Text(text = it, style = MaterialTheme.typography.bodyMedium, color = OnSurfaceVariant)
                }
            }
        }
        if (state.merges.asWinner.isNotEmpty() || state.merges.asLoser != null) {
            item(key = "merges") { MergeRows(state = state.merges, languageCode = state.languageCode, onUndo = onUndoMerge) }
        }
        equipmentFilterItem(state, onEquipmentFilter)
        if (entries.isEmpty()) {
            item(key = "empty") {
                Text(
                    text = stringResource(Res.string.exercise_detail_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = OnSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            }
        } else {
            item(key = "last_time") {
                val last = entries.first()
                LastTimeCard(entry = last, weightUnit = state.weightUnit, onClick = onShowWorkout?.let { show -> { show(last.key) } })
            }
        }
        if (cardio != null) {
            item(key = "cardio_records") { CardioRecords(cardio = cardio, onShowWorkout = onShowWorkout) }
        }
        if (history.performances.isNotEmpty()) {
            item(key = "records") { SetRecords(history = history, weightUnit = state.weightUnit, onShowWorkout = onShowWorkout) }
            if (history.progressPoints(ProgressMetric.TOP_WEIGHT).size >= 2) {
                item(key = "progress") { ProgressCard(history = history, weightUnit = state.weightUnit) }
            }
        }
        // The machine setup (issue #67): shown when there is one, offered when it can be written; with one piece of
        // equipment shown, that one's (the exercise's until it has its own)
        val setupNote = (state.filteredEquipment?.setupNote ?: exercise.setupNote)?.takeIf { it.isNotBlank() }
        if (setupNote != null || onEditSetup != null) {
            item(key = "setup") { SetupCard(note = setupNote, onEdit = onEditSetup) }
        }
    }
}

/** Stands where the picture goes while the exercise has none: one tap to pick an image or a GIF. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AddMediaButton(onClick: () -> Unit) {
    val label = stringResource(Res.string.exercise_media_add)
    Box(
        modifier = Modifier
            .size(64.dp)
            .clip(MaterialShapes.Cookie9Sided.toShape())
            .background(Primary.copy(alpha = 0.16f))
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = Icons.Rounded.AddPhotoAlternate, contentDescription = label, tint = Primary, modifier = Modifier.size(26.dp))
    }
}

/** The newest workout of the exercise: when, under what name, and its sets on one line. A tap opens it in the Storico. */
@Composable
private fun LastTimeCard(entry: TimelineEntry, weightUnit: String, onClick: (() -> Unit)?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(Shapes.large)
            .background(SurfaceContainerHigh)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(start = 20.dp, end = 12.dp, top = 16.dp, bottom = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            SectionTitle(stringResource(Res.string.exercise_detail_last_time), Modifier)
            Text(
                text = DateFormatter.format(entry.timestamp) + " · " + entry.title.displayText(),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = OnSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = entrySummary(entry.workout, weightUnit),
                style = MaterialTheme.typography.bodyMedium,
                color = OnSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (onClick != null) {
            Icon(imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = OnSurfaceVariant)
        }
    }
}

/** One record as a tile: what it is, its value and the day it was set; [sessionKey] is the row of its workout in the Storico. */
private class RecordTile(val label: String, val value: String, val timestamp: Long, val sessionKey: String?)

@Composable
private fun RecordTiles(tiles: List<RecordTile>, onShowWorkout: ((String) -> Unit)?) {
    if (tiles.isEmpty()) return
    // Every tile as tall as the tallest: a label on two lines does not leave its neighbours shorter
    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        tiles.forEach { tile ->
            val open = if (onShowWorkout != null && tile.sessionKey != null) ({ onShowWorkout(tile.sessionKey) }) else null
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(20.dp))
                    .background(SurfaceContainerHigh)
                    .then(if (open != null) Modifier.clickable(role = Role.Button, onClick = open) else Modifier)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = tile.label.uppercaseUi(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = OnSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                val valueStyle = MaterialTheme.typography.titleLarge
                Text(
                    text = tile.value,
                    style = valueStyle,
                    fontWeight = FontWeight.ExtraBold,
                    color = OnSurface,
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = valueStyle.fontSize, stepSize = 0.5.sp)
                )
                Text(
                    text = DateFormatter.format(tile.timestamp),
                    style = MaterialTheme.typography.labelSmall,
                    color = OnSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun SetRecords(history: ExerciseHistory, weightUnit: String, onShowWorkout: ((String) -> Unit)?) {
    val records = history.records
    fun key(sessionId: Int) = TimelineEntry.SETS_KEY + sessionId
    val tiles = buildList {
        when (history.kind) {
            ExerciseKind.STRENGTH -> {
                records.heaviest?.let {
                    add(RecordTile(stringResource(Res.string.exercise_record_short_heaviest), setValueText(it.set, weightUnit), it.timestamp, key(it.set.sessionId)))
                }
                records.bestE1rm?.let {
                    add(RecordTile(stringResource(Res.string.analytics_estimated_1rm_short), weightText(it.value, weightUnit), it.timestamp, key(it.sessionId)))
                }
                records.bestVolume?.let {
                    add(RecordTile(stringResource(Res.string.volume), weightText(it.value, weightUnit), it.timestamp, key(it.sessionId)))
                }
            }
            ExerciseKind.BODYWEIGHT -> {
                records.mostRepsInSet?.let {
                    add(
                        RecordTile(
                            stringResource(Res.string.exercise_record_short_reps_set),
                            stringResource(Res.string.compare_reps_value, it.set.repsEffettive), it.timestamp, key(it.set.sessionId)
                        )
                    )
                }
                records.mostRepsInSession?.let {
                    add(
                        RecordTile(
                            stringResource(Res.string.exercise_record_short_reps_session),
                            stringResource(Res.string.compare_reps_value, it.value.toInt()), it.timestamp, key(it.sessionId)
                        )
                    )
                }
            }
            ExerciseKind.TIMED -> records.longestHold?.let {
                add(RecordTile(stringResource(Res.string.exercise_record_longest_hold), setValueText(it.set, weightUnit), it.timestamp, key(it.set.sessionId)))
            }
            ExerciseKind.TIME_AND_REPS -> records.mostRepsInSet?.let {
                add(RecordTile(stringResource(Res.string.exercise_record_most_reps_interval), setValueText(it.set, weightUnit), it.timestamp, key(it.set.sessionId)))
            }
        }
    }
    Column {
        SectionTitle(stringResource(Res.string.exercise_detail_records), Modifier.padding(start = 6.dp, bottom = 8.dp))
        RecordTiles(tiles, onShowWorkout)
        val sessions = pluralStringResource(Res.plurals.exercise_detail_sessions, records.sessionCount, records.sessionCount)
        val sets = pluralStringResource(Res.plurals.exercise_detail_sets, records.workingSetCount, records.workingSetCount)
        Text(
            text = "$sessions · $sets",
            style = MaterialTheme.typography.bodySmall,
            color = OnSurfaceVariant,
            modifier = Modifier.padding(start = 6.dp, top = 8.dp)
        )
        if (history.performances.any { it.isDeload }) DeloadRecordsNote(Modifier.padding(start = 6.dp, top = 4.dp))
    }
}

@Composable
private fun CardioRecords(cardio: CardioHistory, onShowWorkout: ((String) -> Unit)?) {
    val records = cardio.records
    fun key(sessionId: Int) = TimelineEntry.CARDIO_KEY + sessionId
    val tiles = buildList {
        records.longestSession?.let {
            add(RecordTile(stringResource(Res.string.exercise_record_short_cardio_longest), durationText(it.value.roundToInt()), it.timestamp, key(it.sessionId)))
        }
        records.farthestSession?.let {
            add(RecordTile(stringResource(Res.string.exercise_record_short_cardio_farthest), distanceValueText(it.value), it.timestamp, key(it.sessionId)))
        }
        records.bestSpeed?.let {
            add(RecordTile(stringResource(Res.string.exercise_record_short_cardio_speed), cardioSpeedText(it.value), it.timestamp, key(it.sessionId)))
        }
    }
    Column {
        SectionTitle(stringResource(Res.string.exercise_detail_records), Modifier.padding(start = 6.dp, bottom = 8.dp))
        RecordTiles(tiles, onShowWorkout)
        val sessions = pluralStringResource(Res.plurals.exercise_detail_sessions, records.sessionCount, records.sessionCount)
        val sets = pluralStringResource(Res.plurals.exercise_detail_sets, records.setCount, records.setCount)
        val total = durationText(records.totalSeconds.toInt()) +
            if (records.totalKm > 0f) " · " + distanceValueText(records.totalKm) else ""
        Text(
            text = "$sessions · $sets · " + stringResource(Res.string.exercise_detail_cardio_total, total),
            style = MaterialTheme.typography.bodySmall,
            color = OnSurfaceVariant,
            modifier = Modifier.padding(start = 6.dp, top = 8.dp)
        )
        if (cardio.performances.any { it.isDeload }) DeloadRecordsNote(Modifier.padding(start = 6.dp, top = 4.dp))
    }
}

/**
 * The progress of a weighted exercise, one point per workout: the estimated 1RM, the top weight or the volume, over the
 * last months or since the first workout. The figure above the chart is the newest point's.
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
    GymCard(containerColor = SurfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        SectionTitle(stringResource(Res.string.exercise_progress_title), Modifier.padding(bottom = 2.dp))
        Text(
            text = shown.lastOrNull()?.let { WeightUnitConverter.formatWithUnit(it.value, weightUnit) } ?: "–",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = OnSurface
        )
        SegmentedChoice(
            options = listOf(
                ProgressMetric.E1RM to stringResource(Res.string.exercise_progress_metric_1rm),
                ProgressMetric.TOP_WEIGHT to stringResource(Res.string.exercise_progress_metric_max),
                ProgressMetric.VOLUME to stringResource(Res.string.volume)
            ),
            selected = metric,
            onSelect = { metric = it },
            modifier = Modifier.padding(top = 12.dp)
        )
        if (shown.isEmpty()) {
            Text(
                text = stringResource(Res.string.analytics_no_data_range),
                style = MaterialTheme.typography.bodyMedium,
                color = OnSurfaceVariant,
                modifier = Modifier.padding(vertical = 32.dp)
            )
        } else {
            AnalyticsLineChart(
                points = shown,
                modifier = Modifier.padding(top = 8.dp),
                showValueLabels = shown.size <= MAX_LABELLED_POINTS
            )
        }
        SegmentedChoice(
            options = listOf(
                ProgressPeriod.THREE_MONTHS to stringResource(Res.string.exercise_progress_period_3m),
                ProgressPeriod.SIX_MONTHS to stringResource(Res.string.exercise_progress_period_6m),
                ProgressPeriod.YEAR to stringResource(Res.string.exercise_progress_period_1y),
                ProgressPeriod.ALL to stringResource(Res.string.exercise_progress_period_all)
            ),
            selected = period,
            onSelect = { period = it },
            modifier = Modifier.padding(top = 12.dp)
        )
    }
}

/** A small one-of-many choice inside a card: a track with the chosen option filled. */
@Composable
private fun <T> SegmentedChoice(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(SurfaceContainerHighest)
            .padding(3.dp)
            .selectableGroup()
    ) {
        options.forEach { (value, label) ->
            val on = value == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 40.dp)
                    .clip(CircleShape)
                    .background(if (on) Primary else Color.Transparent)
                    .selectable(selected = on, role = Role.RadioButton, onClick = { onSelect(value) })
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                val style = MaterialTheme.typography.labelLarge
                Text(
                    text = label,
                    style = style,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (on) OnPrimary else OnSurfaceVariant,
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = style.fontSize, stepSize = 0.5.sp)
                )
            }
        }
    }
}

/** Past this many sessions the value badges of the chart overlap, so it is drawn without them. */
private const val MAX_LABELLED_POINTS = 8
