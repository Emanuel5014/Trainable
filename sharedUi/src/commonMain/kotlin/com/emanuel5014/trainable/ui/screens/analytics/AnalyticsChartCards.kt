package com.emanuel5014.trainable.ui.screens.analytics

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.local.entity.ExerciseEquipmentEntity
import com.emanuel5014.trainable.domain.exercise.EquipmentFilter
import com.emanuel5014.trainable.domain.prescription.LoadCalculator
import com.emanuel5014.trainable.platform.formatLocalDecimals
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.analytics_body_weight
import com.emanuel5014.trainable.sharedui.resources.analytics_category_volume
import com.emanuel5014.trainable.sharedui.resources.analytics_choose_exercises
import com.emanuel5014.trainable.sharedui.resources.analytics_estimated_1rm
import com.emanuel5014.trainable.sharedui.resources.analytics_max_progress
import com.emanuel5014.trainable.sharedui.resources.analytics_no_data_range
import com.emanuel5014.trainable.sharedui.resources.analytics_record_reps
import com.emanuel5014.trainable.sharedui.resources.analytics_select_exercises_desc
import com.emanuel5014.trainable.sharedui.resources.analytics_time_period_comparison
import com.emanuel5014.trainable.sharedui.resources.analytics_time_range_all
import com.emanuel5014.trainable.sharedui.resources.analytics_total_volume
import com.emanuel5014.trainable.sharedui.resources.analytics_training_days
import com.emanuel5014.trainable.sharedui.resources.body_weight_empty
import com.emanuel5014.trainable.sharedui.resources.body_weight_log
import com.emanuel5014.trainable.sharedui.resources.calendar_next_month
import com.emanuel5014.trainable.sharedui.resources.calendar_previous_month
import com.emanuel5014.trainable.sharedui.resources.charts_volume_last
import com.emanuel5014.trainable.sharedui.resources.compare_avg_weight
import com.emanuel5014.trainable.sharedui.resources.compare_exercises_detail
import com.emanuel5014.trainable.sharedui.resources.compare_sessions
import com.emanuel5014.trainable.sharedui.resources.compare_sets
import com.emanuel5014.trainable.sharedui.resources.compare_volume
import com.emanuel5014.trainable.sharedui.resources.equipment_all
import com.emanuel5014.trainable.sharedui.resources.equipment_without
import com.emanuel5014.trainable.sharedui.resources.import_history_workouts_count
import com.emanuel5014.trainable.sharedui.resources.overview_one_rm
import com.emanuel5014.trainable.sharedui.resources.overview_sets
import com.emanuel5014.trainable.sharedui.resources.workout_logs
import com.emanuel5014.trainable.ui.components.analytics.BarRow
import com.emanuel5014.trainable.ui.components.analytics.BarRows
import com.emanuel5014.trainable.ui.components.analytics.BigFigure
import com.emanuel5014.trainable.ui.components.analytics.ChangeChip
import com.emanuel5014.trainable.ui.components.analytics.ChangeTone
import com.emanuel5014.trainable.ui.components.analytics.ChartTicks
import com.emanuel5014.trainable.ui.components.analytics.ChartBar
import com.emanuel5014.trainable.ui.components.analytics.TrendChart
import com.emanuel5014.trainable.ui.components.analytics.axisNumber
import com.emanuel5014.trainable.ui.components.analytics.signedWeight
import com.emanuel5014.trainable.ui.components.analytics.tenths
import com.emanuel5014.trainable.ui.components.ExerciseFilterBar
import com.emanuel5014.trainable.ui.components.ExerciseFilterOption
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignCard
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.util.DateFormatter
import com.emanuel5014.trainable.ui.util.narrowDayName
import com.emanuel5014.trainable.util.WeightUnitConverter
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * A chart the user put on the page: what it is ([label]), what it is about ([title], the exercise or the routine), its own
 * period and the menu that edits or removes it. While [held] it wears the theme's outline.
 */
@Composable
internal fun ChartCard(
    label: String,
    colors: RedesignColors,
    modifier: Modifier = Modifier,
    title: String? = null,
    held: Boolean = false,
    period: AnalyticsTimeRange? = null,
    onPeriodChange: (AnalyticsTimeRange) -> Unit = {},
    onEdit: (() -> Unit)? = null,
    onRemove: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    RedesignCard(
        body = colors.cardHigh,
        modifier = modifier.then(
            if (held) Modifier.border(1.5.dp, colors.accent.copy(alpha = 0.5f), RoundedCornerShape(Redesign.CardRadius)) else Modifier
        )
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                CardLabel(label, colors)
                if (title != null) Text(
                    title, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, color = colors.on,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
            WidgetHeaderActions(
                period, onPeriodChange, widgetMenuActions(onEdit = onEdit, onRemove = onRemove), colors,
                // The dots are a 44 dp touch around a small icon: their empty side goes into the card's margin
                Modifier.padding(start = 8.dp).offset(x = 10.dp)
            )
        }
        content()
    }
}

/** A quiet full-width action at the end of a card. */
@Composable
private fun CardAction(label: String, icon: ImageVector, colors: RedesignColors, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Redesign.TopControl)
            .clip(CircleShape)
            .background(colors.track)
            .redesignPress(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = colors.on, modifier = Modifier.size(20.dp))
        Text(label, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight(650), color = colors.on, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** The best estimated 1RM of an exercise workout by workout, on all its equipment or on one piece of it. */
@Composable
internal fun ExerciseChartCard(
    widget: AnalyticsWidget.Exercise,
    weightUnit: String,
    equipmentOptions: List<ExerciseEquipmentEntity>,
    colors: RedesignColors,
    held: Boolean,
    onRemove: () -> Unit,
    onPeriodChange: (AnalyticsTimeRange) -> Unit,
    onEquipmentChange: (EquipmentFilter) -> Unit
) {
    ChartCard(
        stringResource(Res.string.analytics_estimated_1rm), colors, title = widget.exerciseName, held = held,
        period = widget.timeRange, onPeriodChange = onPeriodChange, onRemove = onRemove
    ) {
        if (equipmentOptions.isNotEmpty()) ExerciseFilterBar(
            options = buildList {
                add(ExerciseFilterOption(stringResource(Res.string.equipment_all), widget.equipment == EquipmentFilter.All) { onEquipmentChange(EquipmentFilter.All) })
                equipmentOptions.forEach { item ->
                    add(ExerciseFilterOption(item.name, (widget.equipment as? EquipmentFilter.Item)?.id == item.id) { onEquipmentChange(EquipmentFilter.Item(item.id)) })
                }
                add(ExerciseFilterOption(stringResource(Res.string.equipment_without), widget.equipment == EquipmentFilter.None) { onEquipmentChange(EquipmentFilter.None) })
            },
            modifier = Modifier.padding(vertical = 6.dp)
        )
        if (widget.history.isEmpty()) CardNote(stringResource(Res.string.analytics_no_data_range), colors)
        else {
            val change = widget.history.last().value - widget.history.first().value
            FigureWithChange(
                value = tenths(widget.history.last().value),
                unit = weightUnit,
                change = if (OverviewCalculator.isFlat(change)) null else signedWeight(change, weightUnit),
                tone = toneOf(change),
                colors = colors
            )
            TrendChart(
                points = remember(widget.history) { ChartTicks.bestOfWeeks(widget.history) }, colors = colors, name = widget.exerciseName,
                value = { "${tenths(it)} $weightUnit" }, axis = ::tenths, modifier = Modifier.padding(top = 10.dp)
            )
        }
    }
}

/** The weight lifted in each workout of a routine. */
@Composable
internal fun VolumeChartCard(
    widget: AnalyticsWidget.Volume,
    weightUnit: String,
    colors: RedesignColors,
    held: Boolean,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
    onPeriodChange: (AnalyticsTimeRange) -> Unit
) {
    ChartCard(
        stringResource(Res.string.compare_volume), colors, title = widget.planName, held = held,
        period = widget.timeRange, onPeriodChange = onPeriodChange, onEdit = onEdit, onRemove = onRemove
    ) {
        if (widget.history.isEmpty()) CardNote(stringResource(Res.string.analytics_no_data_range), colors)
        else {
            val latest = widget.history.last().value
            val first = widget.history.first().value
            val percent = if (first > 0f) (latest - first) / first * 100f else 0f
            FigureWithChange(
                value = formatLocalDecimals(latest.toDouble(), 0), unit = weightUnit,
                change = if (abs(percent) < 0.1f) null else formatAnalyticsChange(percent), tone = toneOf(percent), colors = colors
            )
            Text(
                stringResource(Res.string.charts_volume_last), fontSize = 13.sp, lineHeight = 17.sp,
                fontWeight = FontWeight.Medium, color = colors.onVariant
            )
            TrendChart(
                points = widget.history, colors = colors, name = "${stringResource(Res.string.analytics_total_volume)}, ${widget.planName}",
                value = { "${formatLocalDecimals(it.toDouble(), 0)} $weightUnit" }, axis = ::axisNumber, modifier = Modifier.padding(top = 10.dp)
            )
        }
    }
}

/** The body weight over time and the way to log one. Going up is neither good nor bad: its change stays neutral. */
@Composable
internal fun BodyWeightCard(
    widget: AnalyticsWidget.BodyWeight,
    weightUnit: String,
    colors: RedesignColors,
    held: Boolean,
    onLog: () -> Unit,
    onRemove: () -> Unit,
    onPeriodChange: (AnalyticsTimeRange) -> Unit
) {
    val history = widget.history
    val label = stringResource(Res.string.analytics_body_weight)
    ChartCard(label, colors, held = held, period = widget.timeRange, onPeriodChange = onPeriodChange, onRemove = onRemove) {
        if (history.isNotEmpty()) {
            val change = history.last().value - history.first().value
            FigureWithChange(
                value = tenths(history.last().value), unit = weightUnit,
                change = if (OverviewCalculator.isFlat(change)) null else signedWeight(change, weightUnit),
                tone = ChangeTone.Neutral, colors = colors, icon = toneOf(change)
            )
        }
        if (history.size >= 2) TrendChart(
            points = history, colors = colors, name = label,
            value = { "${WeightUnitConverter.format(it)} $weightUnit" }, axis = ::tenths, modifier = Modifier.padding(top = 10.dp)
        ) else CardNote(stringResource(if (history.isEmpty() && widget.timeRange != AnalyticsTimeRange.All) Res.string.analytics_no_data_range else Res.string.body_weight_empty), colors)
        CardAction(stringResource(Res.string.body_weight_log), Icons.Rounded.Add, colors, Modifier.padding(top = 14.dp), onLog)
    }
}

/** The sets per muscle over the card's own period: this week, this month, six months or always. */
@Composable
internal fun MusclesChartCard(
    widget: AnalyticsWidget.CategoryVolume,
    colors: RedesignColors,
    held: Boolean,
    onRemove: () -> Unit,
    onPeriodChange: (AnalyticsTimeRange) -> Unit
) {
    val range = if (widget.timeRange == AnalyticsTimeRange.All) stringResource(Res.string.analytics_time_range_all)
    else "${DateFormatter.formatShort(widget.startDate)} – ${DateFormatter.formatShort(Clock.System.now().toEpochMilliseconds())}"
    ChartCard(
        stringResource(Res.string.analytics_category_volume), colors, title = range, held = held,
        period = widget.timeRange, onPeriodChange = onPeriodChange, onRemove = onRemove
    ) {
        if (widget.history.isEmpty()) CardNote(stringResource(Res.string.analytics_no_data_range), colors)
        else BarRows(
            rows = widget.history.map {
                val sets = it.volume.toInt()
                BarRow(it.category, it.volume, "$sets", "${it.category}: " + pluralStringResource(Res.plurals.overview_sets, sets, sets))
            },
            colors = colors,
            modifier = Modifier.padding(top = 10.dp)
        )
    }
}

/** A month of training days, the days with a workout filled. */
@Composable
internal fun CalendarCard(workoutDates: List<Long>, weekStart: DayOfWeek, colors: RedesignColors, held: Boolean, onRemove: () -> Unit) {
    val zone = TimeZone.currentSystemDefault()
    val today = Clock.System.todayIn(zone)
    val thisMonth = LocalDate(today.year, today.month, 1)
    var month by remember { mutableStateOf(thisMonth) }
    val trained = remember(workoutDates) { workoutDates.mapTo(HashSet()) { Instant.fromEpochMilliseconds(it).toLocalDateTime(zone).date } }
    val count = remember(month, trained) { trained.count { it.year == month.year && it.month == month.month } }
    // Six weeks, always, so the card keeps its height from month to month
    val first = remember(month, weekStart) { month.minus((month.dayOfWeek.ordinal - weekStart.ordinal + 7) % 7, DateTimeUnit.DAY) }
    // Only the weeks with a day of the month in them: four to six
    val weeks = remember(first, month) { (first.daysUntil(month.plus(1, DateTimeUnit.MONTH)) + 6) / 7 }
    ChartCard(
        label = stringResource(Res.string.workout_logs), colors = colors, title = analyticsMonthTitle(month.year, month.month.number),
        held = held, onRemove = onRemove
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = pluralStringResource(Res.plurals.import_history_workouts_count, count, count),
                fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = colors.accent, modifier = Modifier.weight(1f)
            )
            MonthArrow(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, stringResource(Res.string.calendar_previous_month), colors) {
                month = month.minus(1, DateTimeUnit.MONTH)
            }
            MonthArrow(Icons.AutoMirrored.Rounded.KeyboardArrowRight, stringResource(Res.string.calendar_next_month), colors, enabled = month < thisMonth) {
                month = month.plus(1, DateTimeUnit.MONTH)
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 4.dp).clearAndSetSemantics {}) {
            repeat(7) { i ->
                Text(
                    narrowDayName(DayOfWeek.entries[(weekStart.ordinal + i) % 7]), fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold,
                    color = colors.onVariant, textAlign = TextAlign.Center, modifier = Modifier.weight(1f)
                )
            }
        }
        val trainedLabel = stringResource(Res.string.workout_logs)
        repeat(weeks) { week ->
            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                repeat(7) { i ->
                    val day = first.plus(week * 7 + i, DateTimeUnit.DAY)
                    val done = day in trained
                    val inMonth = day.month == month.month
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(Redesign.NumberCircle)
                                .then(if (done) Modifier.background(colors.action.copy(alpha = if (inMonth) 1f else 0.35f), CircleShape) else Modifier)
                                .then(if (day == today) Modifier.border(1.5.dp, if (done) colors.on else colors.accent, CircleShape) else Modifier)
                                .clearAndSetSemantics { contentDescription = "${day.day}" + if (done) ", $trainedLabel" else "" },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "${day.day}", fontSize = 14.sp, lineHeight = 18.sp,
                                fontWeight = if (done || day == today) FontWeight.Bold else FontWeight.Medium,
                                color = when {
                                    done && inMonth -> colors.onAction
                                    inMonth -> colors.on
                                    else -> colors.onVariant.copy(alpha = 0.45f)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthArrow(icon: ImageVector, description: String, colors: RedesignColors, enabled: Boolean = true, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(Redesign.TopControl)) {
        Icon(icon, contentDescription = description, tint = colors.on.copy(alpha = if (enabled) 1f else 0.3f), modifier = Modifier.size(26.dp))
    }
}

/** A period beside the one before it: the theme's colour is now, the quiet grey is then. */
@Composable
internal fun ComparisonCard(
    widget: AnalyticsWidget.TimePeriodComparison,
    weightUnit: String,
    colors: RedesignColors,
    held: Boolean,
    onRemove: () -> Unit,
    onPeriodChange: (AnalyticsTimeRange) -> Unit
) {
    val now = widget.period1Metrics
    val then = widget.period2Metrics
    val before = colors.on.copy(alpha = 0.30f)
    val weight: (Float) -> String = { "${formatLocalDecimals(WeightUnitConverter.convertDisplay(it, weightUnit).toDouble(), 0)} $weightUnit" }
    val average: (Float) -> String = { "${tenths(WeightUnitConverter.convertDisplay(it, weightUnit))} $weightUnit" }
    val whole: (Float) -> String = { "${it.toInt()}" }
    ChartCard(
        stringResource(Res.string.analytics_time_period_comparison), colors, held = held,
        period = widget.timeRange, onPeriodChange = onPeriodChange, onRemove = onRemove
    ) {
        Column(Modifier.padding(top = 2.dp, bottom = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            PeriodKey(widget.period1Name, widget.period1DateRange, colors.accent, colors)
            PeriodKey(widget.period2Name, widget.period2DateRange, before, colors)
        }
        PairBars(stringResource(Res.string.compare_volume), now.volume, then.volume, before, colors, weight)
        PairBars(stringResource(Res.string.compare_sessions), now.sessionCount.toFloat(), then.sessionCount.toFloat(), before, colors, whole)
        PairBars(stringResource(Res.string.compare_sets), now.setCount.toFloat(), then.setCount.toFloat(), before, colors, whole)
        PairBars(stringResource(Res.string.analytics_training_days), now.trainingDays.toFloat(), then.trainingDays.toFloat(), before, colors, whole)
        PairBars(stringResource(Res.string.compare_avg_weight), now.avgWeight, then.avgWeight, before, colors, average)

        val exercises = remember(widget) {
            val earlier = widget.period2Exercises.associate { it.exerciseName to it.max1rm }
            val later = widget.period1Exercises.associate { it.exerciseName to it.max1rm }
            (later.keys + earlier.keys)
                .map { Triple(it, later[it] ?: 0f, earlier[it] ?: 0f) }
                .sortedByDescending { (_, to, from) -> percentChange(to, from) }
                .take(5)
        }
        if (exercises.isNotEmpty()) {
            Box(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 12.dp).height(1.dp).background(colors.separator))
            Row(Modifier.padding(bottom = 4.dp)) {
                CardLabel(stringResource(Res.string.compare_exercises_detail), colors, Modifier.weight(1f))
                CardLabel("1RM", colors)
            }
            exercises.forEach { (name, to, from) ->
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 40.dp), horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        name, fontSize = 15.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold, color = colors.on,
                        maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
                    )
                    Text(average(to), fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = colors.on, maxLines = 1)
                    PercentChip(to, from, colors)
                }
            }
        }
    }
}

private fun percentChange(now: Float, before: Float): Float = if (before > 0f) (now - before) / before * 100f else 0f

/** The change in percent; nothing to compare with says nothing. */
@Composable
private fun PercentChip(now: Float, before: Float, colors: RedesignColors) {
    if (before <= 0f) return
    val percent = percentChange(now, before)
    val flat = abs(percent) < 0.1f
    ChangeChip(formatAnalyticsChange(if (flat) 0f else percent), if (flat) ChangeTone.Neutral else toneOf(percent), colors)
}

@Composable
private fun PeriodKey(name: String, dates: String, color: Color, colors: RedesignColors) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).background(color, CircleShape))
        Spacer(Modifier.width(8.dp))
        Text(name, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold, color = colors.on, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Text(dates, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, color = colors.onVariant, maxLines = 1)
    }
}

/** One measure in the two periods: a bar each, against the larger of the two. */
@Composable
private fun PairBars(label: String, now: Float, before: Float, beforeColor: Color, colors: RedesignColors, format: (Float) -> String) {
    val most = maxOf(now, before).takeIf { it > 0f } ?: 1f
    Column(Modifier.fillMaxWidth().padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.heightIn(min = 24.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = colors.on, modifier = Modifier.weight(1f))
            PercentChip(now, before, colors)
        }
        listOf(now to colors.accent, before to beforeColor).forEachIndexed { i, (amount, color) ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                ChartBar(amount / most, color, colors, Modifier.weight(1f), height = 10.dp)
                Text(
                    format(amount), fontSize = 13.sp, lineHeight = 17.sp, fontWeight = if (i == 0) FontWeight.Bold else FontWeight.Medium,
                    color = if (i == 0) colors.on else colors.onVariant, textAlign = TextAlign.End, maxLines = 1, modifier = Modifier.width(84.dp)
                )
            }
        }
    }
}

/** The heaviest set of the chosen exercises, a tile each, to scroll sideways. */
@Composable
internal fun RecordsSection(
    exercises: List<PersonalBestUiModel>,
    weightUnit: String,
    colors: RedesignColors,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val name = stringResource(Res.string.analytics_max_progress)
    if (exercises.isEmpty()) {
        ChartCard(name, colors, modifier.padding(horizontal = Redesign.Margin), onRemove = onRemove) {
            CardNote(stringResource(Res.string.analytics_select_exercises_desc), colors)
            CardAction(stringResource(Res.string.analytics_choose_exercises), Icons.Rounded.Add, colors, onClick = onEdit)
        }
        return
    }
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(start = Redesign.Margin + 4.dp, end = Redesign.Margin),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CardLabel(name, colors, Modifier.weight(1f))
            WidgetHeaderActions(null, {}, widgetMenuActions(onEdit = onEdit, onRemove = onRemove), colors)
        }
        LazyRow(contentPadding = PaddingValues(horizontal = Redesign.Margin), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(exercises, key = { it.exerciseId }) { RecordTile(it, weightUnit, colors) }
        }
    }
}

@Composable
private fun RecordTile(exercise: PersonalBestUiModel, weightUnit: String, colors: RedesignColors) {
    val weight = WeightUnitConverter.convertDisplay(exercise.maxWeightKg, weightUnit)
    RedesignCard(body = colors.cardHigh, modifier = Modifier.width(176.dp)) {
        Text(exercise.category, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, color = colors.accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            exercise.exerciseName, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on,
            minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis
        )
        BigFigure(WeightUnitConverter.format(weight), weightUnit, colors, Modifier.padding(top = 8.dp), size = 34.sp)
        Text(
            stringResource(Res.string.analytics_record_reps, exercise.reps), fontSize = 13.sp, lineHeight = 17.sp,
            fontWeight = FontWeight.Medium, color = colors.onVariant, maxLines = 1
        )
        Box(Modifier.padding(top = 10.dp).background(colors.track, CircleShape).padding(horizontal = 10.dp, vertical = 5.dp)) {
            Text(
                stringResource(Res.string.overview_one_rm, "${tenths(LoadCalculator.epley(weight, exercise.reps))} $weightUnit"),
                fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = colors.on, maxLines = 1
            )
        }
    }
}
