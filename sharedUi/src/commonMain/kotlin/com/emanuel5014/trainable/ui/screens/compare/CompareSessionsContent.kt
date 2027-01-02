package com.emanuel5014.trainable.ui.screens.compare

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.SyncAlt
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.emanuel5014.trainable.ui.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.data.local.relation.SessionWithDetails
import com.emanuel5014.trainable.domain.compare.CardioComparison
import com.emanuel5014.trainable.domain.compare.ComparedMetric
import com.emanuel5014.trainable.domain.compare.ComparedSet
import com.emanuel5014.trainable.domain.compare.ExerciseComparison
import com.emanuel5014.trainable.domain.compare.MetricKind
import com.emanuel5014.trainable.domain.compare.Outcome
import com.emanuel5014.trainable.domain.compare.SessionComparison
import com.emanuel5014.trainable.domain.compare.Trend
import com.emanuel5014.trainable.domain.exercise.CardioNames
import com.emanuel5014.trainable.domain.exercise.ExerciseKind
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.compare_avg_rpe
import com.emanuel5014.trainable.sharedui.resources.compare_best_1rm
import com.emanuel5014.trainable.sharedui.resources.compare_cardio
import com.emanuel5014.trainable.sharedui.resources.compare_distance
import com.emanuel5014.trainable.sharedui.resources.compare_duration
import com.emanuel5014.trainable.sharedui.resources.compare_exercises
import com.emanuel5014.trainable.sharedui.resources.compare_exercises_detail
import com.emanuel5014.trainable.sharedui.resources.compare_max_weight
import com.emanuel5014.trainable.sharedui.resources.compare_not_performed
import com.emanuel5014.trainable.sharedui.resources.compare_pace
import com.emanuel5014.trainable.sharedui.resources.compare_reps_value
import com.emanuel5014.trainable.sharedui.resources.compare_sessions_title
import com.emanuel5014.trainable.sharedui.resources.compare_summary
import com.emanuel5014.trainable.sharedui.resources.compare_swap_sessions
import com.emanuel5014.trainable.sharedui.resources.compare_time_under_tension
import com.emanuel5014.trainable.sharedui.resources.compare_total_reps
import com.emanuel5014.trainable.sharedui.resources.compare_verdict
import com.emanuel5014.trainable.sharedui.resources.compare_volume
import com.emanuel5014.trainable.sharedui.resources.compare_vs
import com.emanuel5014.trainable.sharedui.resources.compare_warmup_set
import com.emanuel5014.trainable.sharedui.resources.compare_working_sets
import com.emanuel5014.trainable.sharedui.resources.error
import com.emanuel5014.trainable.sharedui.resources.nav_history
import com.emanuel5014.trainable.sharedui.resources.week_short
import com.emanuel5014.trainable.ui.components.GymLoadingIndicator
import com.emanuel5014.trainable.ui.components.LocalAdvancedProgramming
import com.emanuel5014.trainable.ui.components.LocalDistanceUnit
import com.emanuel5014.trainable.ui.components.SetLogBadges
import com.emanuel5014.trainable.ui.redesign.FieldProblem
import com.emanuel5014.trainable.ui.redesign.RedesignCard
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.SheetRowSeparator
import com.emanuel5014.trainable.ui.redesign.SmallBadge
import com.emanuel5014.trainable.ui.redesign.TopCircleButton
import com.emanuel5014.trainable.ui.screens.history.displayText
import com.emanuel5014.trainable.ui.screens.history.title
import com.emanuel5014.trainable.ui.screens.settings.SettingsLabel
import com.emanuel5014.trainable.ui.screens.settings.SettingsListPage
import com.emanuel5014.trainable.ui.screens.settings.formatGroupedWhole
import com.emanuel5014.trainable.ui.screens.settings.settingsColors
import com.emanuel5014.trainable.ui.util.DateFormatter
import com.emanuel5014.trainable.ui.util.uppercaseUi
import com.emanuel5014.trainable.util.DistanceUnitConverter
import com.emanuel5014.trainable.util.WeightUnitConverter
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.filter
import org.jetbrains.compose.resources.stringResource

@Composable
fun CompareSessionsContent(
    sessionId1: Int,
    sessionId2: Int,
    onNavigateBack: () -> Unit,
    viewModel: CompareSessionsModel
) {
    LaunchedEffect(sessionId1, sessionId2) { viewModel.loadSessions(sessionId1, sessionId2) }
    val uiState by viewModel.uiState.collectAsState()
    var swapped by rememberSaveable { mutableStateOf(false) }
    val first = uiState.session1
    val second = uiState.session2
    val comparison = remember(first, second, swapped) {
        if (first == null || second == null) null
        else if (swapped) Compared(second, first) else Compared(first, second)
    }
    SettingsListPage(
        title = stringResource(Res.string.compare_sessions_title), onBack = onNavigateBack, eyebrow = stringResource(Res.string.nav_history),
        actions = {
            TopCircleButton(Icons.Rounded.SyncAlt, stringResource(Res.string.compare_swap_sessions), settingsColors()) { swapped = !swapped }
        }
    ) {
        when {
            uiState.isLoading -> item { Box(Modifier.fillParentMaxHeight(0.5f).fillMaxWidth(), contentAlignment = Alignment.Center) { GymLoadingIndicator() } }
            uiState.error != null -> item { FieldProblem(uiState.error ?: stringResource(Res.string.error)) }
            comparison != null -> comparisonItems(comparison, uiState)
        }
    }
}

private class Compared(val a: SessionWithDetails, val b: SessionWithDetails) {
    val result = SessionComparison.of(a, b)
}

private fun LazyListScope.comparisonItems(compared: Compared, uiState: CompareSessionsUiState) {
    val result = compared.result
    item(key = "sessions") { SessionsCard(compared, settingsColors()) }
    if (result.summary.isNotEmpty()) {
        item(key = "summary_label") { SettingsLabel(stringResource(Res.string.compare_summary)) }
        item(key = "summary") { SummaryCard(result.summary, uiState.weightUnit, settingsColors()) }
    }
    if (result.cardio.isNotEmpty()) {
        item(key = "cardio_label") { SettingsLabel(stringResource(Res.string.compare_cardio)) }
        items(result.cardio) { CardioCard(it, CardioNames.of(it.exerciseId, it.label, uiState.exercises, uiState.languageCode), settingsColors()) }
    }
    if (result.exercises.isNotEmpty()) {
        item(key = "exercises_label") { SettingsLabel(stringResource(Res.string.compare_exercises_detail)) }
        items(result.exercises, key = { it.exerciseId }) { ExerciseCard(it, uiState.weightUnit, uiState.languageCode, settingsColors()) }
    }
}

/** The second workout: always the same grey, next to the theme's colour of the first. */
private val RedesignColors.other: Color get() = onVariant

// ---- header ------------------------------------------------------------------------------------

@Composable
private fun SessionsCard(compared: Compared, colors: RedesignColors) = Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    RedesignCard(colors.cardMid, Modifier.fillMaxWidth(), contentPadding = PaddingValues(0.dp)) {
        SessionRow("A", colors.pick, colors.onPick, compared.a, colors)
        SheetRowSeparator(colors, inset = 16.dp)
        SessionRow("B", colors.other, if (colors.dark) Color.Black else Color.White, compared.b, colors)
    }
    val aAhead = compared.result.summary.count { it.outcome == Outcome.BETTER }
    val bAhead = compared.result.summary.count { it.outcome == Outcome.WORSE }
    if (aAhead + bAhead > 0) Text(
        stringResource(Res.string.compare_verdict, aAhead, bAhead), fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold,
        color = colors.on.copy(alpha = 0.7f), modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun SessionRow(letter: String, body: Color, ink: Color, session: SessionWithDetails, colors: RedesignColors) {
    val week = session.session.programWeek.takeIf { LocalAdvancedProgramming.current }
    val length = session.session.durationMs?.takeIf { it > 0 }
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(32.dp).background(body, CircleShape), contentAlignment = Alignment.Center) {
            Text(letter, fontSize = 15.sp, lineHeight = 18.sp, fontWeight = FontWeight.ExtraBold, color = ink)
        }
        Column(Modifier.weight(1f)) {
            // The workout's own name, else its routine's, else what it holds (#75)
            Text(
                session.title.displayText(), fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on,
                maxLines = 2, overflow = TextOverflow.Ellipsis
            )
            Text(DateFormatter.format(session.session.timestamp), fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant)
        }
        if (week != null) SmallBadge(stringResource(Res.string.week_short, week), colors, strong = true)
        if (length != null) SmallBadge(formatDuration((length / 1000).toInt()), colors)
    }
}

// ---- summary -----------------------------------------------------------------------------------

@Composable
private fun SummaryCard(metrics: List<ComparedMetric>, weightUnit: String, colors: RedesignColors) =
    RedesignCard(colors.cardMid, Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp)) {
        metrics.forEachIndexed { index, metric ->
            if (index > 0) SheetRowSeparator(colors, inset = 0.dp)
            MetricBars(metric, weightUnit, colors)
        }
    }

/** One metric: its name and change, then a bar per session with the value at the end. */
@Composable
private fun MetricBars(metric: ComparedMetric, weightUnit: String, colors: RedesignColors) {
    val top = max(metric.a ?: 0f, metric.b ?: 0f).coerceAtLeast(0.0001f)
    val distance = LocalDistanceUnit.current
    Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.padding(vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(Modifier.padding(bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                metricLabel(metric.kind), fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold, color = colors.on, modifier = Modifier.weight(1f)
            )
            DeltaChip(metric, colors)
        }
        BarLine("A", (metric.a ?: 0f) / top, colors.accent, formatMetric(metric.kind, metric.a, weightUnit, distance), colors)
        BarLine("B", (metric.b ?: 0f) / top, colors.other, formatMetric(metric.kind, metric.b, weightUnit, distance), colors)
    }
}

@Composable
private fun BarLine(letter: String, fraction: Float, bar: Color, value: String, colors: RedesignColors) =
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(letter, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.ExtraBold, color = colors.onVariant, modifier = Modifier.width(12.dp))
        Box(Modifier.weight(1f).height(8.dp).background(colors.track, CircleShape)) {
            if (fraction > 0f) Box(Modifier.fillMaxWidth(fraction.coerceIn(0.03f, 1f)).fillMaxHeight().background(bar, CircleShape))
        }
        Text(
            value, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on, textAlign = TextAlign.End, maxLines = 1,
            modifier = Modifier.widthIn(min = 84.dp)
        )
    }

// ---- cardio ------------------------------------------------------------------------------------

@Composable
private fun CardioCard(cardio: CardioComparison, name: String, colors: RedesignColors) =
    RedesignCard(colors.cardMid, Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
        Text(name, fontSize = 18.sp, lineHeight = 23.sp, fontWeight = FontWeight.Bold, color = colors.on, modifier = Modifier.padding(horizontal = 4.dp))
        val rows = listOf(
            ComparedMetric(MetricKind.CARDIO_DISTANCE, cardio.a?.distanceKm, cardio.b?.distanceKm),
            ComparedMetric(MetricKind.CARDIO_DURATION, cardio.a?.durationSeconds?.toFloat(), cardio.b?.durationSeconds?.toFloat()),
            ComparedMetric(MetricKind.CARDIO_PACE, cardio.a?.paceSecondsPerKm, cardio.b?.paceSecondsPerKm)
        ).filter { it.a != null || it.b != null }
        val distance = LocalDistanceUnit.current
        ComparisonTable("", rows.size, colors, { metricLabel(rows[it].kind) }, labelWidth = 92.dp) { row, isA ->
            CellText(formatMetric(rows[row].kind, if (isA) rows[row].a else rows[row].b, "kg", distance), colors)
            if (isA) DeltaChip(rows[row], colors)
        }
    }

/** A panel with a column per workout under the names of its rows. */
@Composable
private fun ComparisonTable(
    corner: String,
    rows: Int,
    colors: RedesignColors,
    label: @Composable (Int) -> String,
    labelWidth: Dp,
    cell: @Composable (row: Int, isA: Boolean) -> Unit
) = Column(Modifier.padding(top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(colors.rowBackground).padding(horizontal = 14.dp, vertical = 4.dp)) {
    @Composable
    fun heading(text: String, modifier: Modifier) =
        Text(text, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.ExtraBold, color = colors.onVariant, modifier = modifier)
    Row(Modifier.padding(vertical = 8.dp)) {
        heading(corner, Modifier.width(labelWidth))
        heading("A", Modifier.weight(1f))
        heading("B", Modifier.weight(1f))
    }
    repeat(rows) { row ->
        SheetRowSeparator(colors, inset = 0.dp)
        Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.padding(vertical = 10.dp), verticalAlignment = Alignment.Top) {
            Text(
                label(row), fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.onVariant,
                modifier = Modifier.width(labelWidth).padding(end = 8.dp)
            )
            listOf(true, false).forEach { isA ->
                Column(Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) { cell(row, isA) }
            }
        }
    }
}

@Composable
private fun CellText(text: String, colors: RedesignColors, quiet: Boolean = false) = Text(
    text, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = if (quiet) FontWeight.Medium else FontWeight.Bold, color = if (quiet) colors.onVariant else colors.on
)

// ---- exercises ---------------------------------------------------------------------------------

@Composable
private fun ExerciseCard(comparison: ExerciseComparison, weightUnit: String, languageCode: String, colors: RedesignColors) =
    RedesignCard(colors.cardMid, Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
        val headline = comparison.headline
        Row(
            Modifier.padding(horizontal = 4.dp).semantics(mergeDescendants = true) {},
            horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    ExerciseTranslations.translateCategory(comparison.category, languageCode), fontSize = 13.sp, lineHeight = 17.sp,
                    fontWeight = FontWeight.SemiBold, color = colors.onVariant
                )
                Text(
                    ExerciseTranslations.translate(comparison.exerciseName, languageCode), fontSize = 18.sp, lineHeight = 23.sp,
                    fontWeight = FontWeight.Bold, color = colors.on
                )
            }
            if (headline != null) DeltaChip(headline, colors)
        }
        if (headline != null) Headline(headline, weightUnit, colors)
        ComparisonTable("#", comparison.rows.size, colors, { row -> comparison.rows[row].let { if (it.isWarmup) stringResource(Res.string.compare_warmup_set).take(1).uppercaseUi() else "${it.index}" } }, labelWidth = 34.dp) { index, isA ->
            val row = comparison.rows[index]
            val set = if (isA) row.a else row.b
            val skipped = (if (isA) comparison.a else comparison.b) == null
            when {
                set != null -> {
                    CellText(setValueText(set, comparison.kind, weightUnit), colors, quiet = set.isWarmup)
                    SetLogBadges(set.log)
                }
                // A workout without the exercise says so once; one with fewer sets leaves its places empty
                skipped -> if (index == 0) CellText(stringResource(Res.string.compare_not_performed), colors, quiet = true)
                else -> CellText("—", colors, quiet = true)
            }
        }
    }

/** "Max weight   72.5 kg vs 70 kg". */
@Composable
private fun Headline(metric: ComparedMetric, weightUnit: String, colors: RedesignColors) {
    val distance = LocalDistanceUnit.current
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.padding(start = 4.dp, end = 4.dp, top = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically
    ) {
        Text(metricLabel(metric.kind), fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant, modifier = Modifier.weight(1f))
        CellText(formatMetric(metric.kind, metric.a, weightUnit, distance), colors)
        Text(stringResource(Res.string.compare_vs), fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = colors.onVariant)
        CellText(formatMetric(metric.kind, metric.b, weightUnit, distance), colors)
    }
}

@Composable
private fun setValueText(set: ComparedSet, kind: ExerciseKind, weightUnit: String): String {
    val load = WeightUnitConverter.formatWithUnit(WeightUnitConverter.convertDisplay(set.weightKg, weightUnit), weightUnit)
    return when {
        kind == ExerciseKind.TIME_AND_REPS && set.durationSeconds != null ->
            formatDuration(set.durationSeconds!!) + " · " + stringResource(Res.string.compare_reps_value, set.reps)
        set.durationSeconds != null -> formatDuration(set.durationSeconds!!) + if (set.weightKg > 0f) " · $load" else ""
        kind == ExerciseKind.BODYWEIGHT || set.weightKg <= 0f -> stringResource(Res.string.compare_reps_value, set.reps)
        else -> "$load × ${set.reps}"
    }
}

// ---- shared pieces -----------------------------------------------------------------------------

/** Arrow and percentage of a difference, stronger when the first workout did better. */
@Composable
private fun DeltaChip(metric: ComparedMetric, colors: RedesignColors) {
    if (!metric.isComparable) return
    val text = when {
        metric.trend == Trend.SAME -> "0%"
        metric.percent != null -> formatSignedPercent(metric.percent!!)
        else -> ""
    }
    val icon = when (metric.trend) {
        Trend.UP -> Icons.Rounded.ArrowUpward
        Trend.DOWN -> Icons.Rounded.ArrowDownward
        Trend.SAME -> null
    }
    SmallBadge(text, colors, strong = metric.outcome == Outcome.BETTER, icon = icon)
}

@Composable
private fun metricLabel(kind: MetricKind): String = stringResource(
    when (kind) {
        MetricKind.DURATION -> Res.string.compare_duration
        MetricKind.VOLUME -> Res.string.compare_volume
        MetricKind.WORKING_SETS -> Res.string.compare_working_sets
        MetricKind.TOTAL_REPS -> Res.string.compare_total_reps
        MetricKind.EXERCISES -> Res.string.compare_exercises
        MetricKind.MAX_WEIGHT -> Res.string.compare_max_weight
        MetricKind.BEST_E1RM -> Res.string.compare_best_1rm
        MetricKind.AVG_RPE -> Res.string.compare_avg_rpe
        MetricKind.TIME_UNDER_TENSION -> Res.string.compare_time_under_tension
        MetricKind.CARDIO_DISTANCE -> Res.string.compare_distance
        MetricKind.CARDIO_DURATION -> Res.string.compare_duration
        MetricKind.CARDIO_PACE -> Res.string.compare_pace
    }
)

private fun formatMetric(kind: MetricKind, value: Float?, weightUnit: String, distanceUnit: String = DistanceUnitConverter.KM): String {
    if (value == null) return "—"
    return when (kind) {
        MetricKind.VOLUME ->
            formatGroupedWhole(WeightUnitConverter.convertDisplay(value, weightUnit)) + " " + weightUnit
        MetricKind.MAX_WEIGHT, MetricKind.BEST_E1RM ->
            WeightUnitConverter.formatWithUnit(WeightUnitConverter.convertDisplay(value, weightUnit), weightUnit)
        MetricKind.DURATION, MetricKind.CARDIO_DURATION, MetricKind.TIME_UNDER_TENSION -> formatDuration(value.roundToInt())
        MetricKind.WORKING_SETS, MetricKind.TOTAL_REPS, MetricKind.EXERCISES -> value.roundToInt().toString()
        MetricKind.AVG_RPE -> formatOneDecimal(value)
        MetricKind.CARDIO_DISTANCE ->
            WeightUnitConverter.format(DistanceUnitConverter.toDisplay(value, distanceUnit)) + " " + DistanceUnitConverter.unitLabel(distanceUnit)
        MetricKind.CARDIO_PACE -> {
            // Seconds per km; a mile takes 1.609344 times as long
            val total = (if (DistanceUnitConverter.isMiles(distanceUnit)) value * DistanceUnitConverter.KM_PER_MILE else value).roundToInt()
            "${total / 60}:${(total % 60).pad2()} /${DistanceUnitConverter.unitLabel(distanceUnit)}"
        }
    }
}

/** "1h 05m", "32m 10s", "45s". */
private fun formatDuration(totalSeconds: Int): String {
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    val s = totalSeconds % 60
    return when {
        h > 0 -> "${h}h ${m.pad2()}m"
        m > 0 -> if (s > 0) "${m}m ${s.pad2()}s" else "${m}m"
        else -> "${s}s"
    }
}

private fun Int.pad2(): String = toString().padStart(2, '0')
