package com.emanuel5014.trainable.ui.screens.analytics

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.analytics_no_data_range
import com.emanuel5014.trainable.sharedui.resources.overview_change_exercise
import com.emanuel5014.trainable.sharedui.resources.overview_empty
import com.emanuel5014.trainable.sharedui.resources.overview_lagging
import com.emanuel5014.trainable.sharedui.resources.overview_muscles
import com.emanuel5014.trainable.sharedui.resources.overview_no_gain
import com.emanuel5014.trainable.sharedui.resources.overview_one_rm
import com.emanuel5014.trainable.sharedui.resources.overview_sets
import com.emanuel5014.trainable.sharedui.resources.overview_show_all
import com.emanuel5014.trainable.sharedui.resources.overview_show_chart
import com.emanuel5014.trainable.sharedui.resources.overview_show_less
import com.emanuel5014.trainable.sharedui.resources.overview_stalled
import com.emanuel5014.trainable.sharedui.resources.overview_strength
import com.emanuel5014.trainable.sharedui.resources.overview_trends
import com.emanuel5014.trainable.sharedui.resources.overview_unchanged
import com.emanuel5014.trainable.ui.components.analytics.BarRow
import com.emanuel5014.trainable.ui.components.analytics.BarRows
import com.emanuel5014.trainable.ui.components.analytics.BigFigure
import com.emanuel5014.trainable.ui.components.analytics.ChangeChip
import com.emanuel5014.trainable.ui.components.analytics.ChangeTone
import com.emanuel5014.trainable.ui.components.analytics.ChartTicks
import com.emanuel5014.trainable.ui.components.analytics.Sparkline
import com.emanuel5014.trainable.ui.components.analytics.TrendChart
import com.emanuel5014.trainable.ui.components.analytics.changeIcon
import com.emanuel5014.trainable.ui.components.analytics.signedWeight
import com.emanuel5014.trainable.ui.components.analytics.tenths
import com.emanuel5014.trainable.ui.components.analytics.warning
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignCard
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.util.uppercaseUi
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** The small line that names a card. */
@Composable
internal fun CardLabel(text: String, colors: RedesignColors, modifier: Modifier = Modifier) = Text(
    text = if (colors.material) text else text.uppercaseUi(),
    fontSize = if (colors.material) 13.sp else 11.sp,
    lineHeight = 16.sp,
    fontWeight = FontWeight(650),
    letterSpacing = if (colors.material) 0.1.sp else 0.6.sp,
    color = colors.onVariant,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis,
    modifier = modifier.semantics { heading() }
)

/** The title over a part of the page, with a quiet note on its right. */
@Composable
internal fun PartTitle(title: String, note: String?, colors: RedesignColors, noteColor: Color, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title, fontSize = 27.sp, lineHeight = 32.sp, fontWeight = FontWeight.Normal, letterSpacing = (-0.5).sp, color = colors.on,
            maxLines = 2, modifier = Modifier.weight(1f).alignByBaseline().semantics { heading() }
        )
        if (note != null) Text(
            text = note, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = noteColor, maxLines = 1,
            modifier = Modifier.alignByBaseline()
        )
    }
}

/** What a card says when it has nothing to draw. */
@Composable
internal fun CardNote(text: String, colors: RedesignColors, modifier: Modifier = Modifier, height: Dp = 96.dp) {
    Box(modifier.fillMaxWidth().heightIn(min = height).padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
        Text(text, fontSize = 14.sp, lineHeight = 20.sp, color = colors.onVariant, textAlign = TextAlign.Center)
    }
}

/** A figure and how it changed beside it, going under it when both do not fit. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FigureWithChange(value: String, unit: String, change: String?, tone: ChangeTone, colors: RedesignColors, icon: ChangeTone = tone) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        BigFigure(value, unit, colors)
        if (change != null) ChangeChip(change, tone, colors, icon = changeIcon(icon))
    }
}

internal fun toneOf(change: Float): ChangeTone =
    if (OverviewCalculator.isFlat(change)) ChangeTone.Neutral else if (change > 0) ChangeTone.Up else ChangeTone.Down

/** The estimated 1RM of one exercise over the period; the capsule on the right changes the exercise. */
@Composable
internal fun StrengthCard(
    ui: AnalyticsOverviewUi,
    exerciseName: String?,
    weightUnit: String,
    colors: RedesignColors,
    onPickExercise: () -> Unit,
    modifier: Modifier = Modifier
) {
    RedesignCard(body = colors.cardHigh, modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 32.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CardLabel(stringResource(Res.string.overview_strength), colors)
            if (exerciseName != null) Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End) {
                ChoiceChip(exerciseName, stringResource(Res.string.overview_change_exercise, exerciseName), colors, onClick = onPickExercise)
            }
        }
        val trend = ui.strength
        when {
            ui.isLoading -> Box(Modifier.height(212.dp))
            exerciseName == null -> CardNote(stringResource(Res.string.overview_empty), colors)
            trend == null -> CardNote(stringResource(Res.string.analytics_no_data_range), colors, height = 160.dp)
            else -> {
                val change = if (trend.points.size < 2) null else if (OverviewCalculator.isFlat(trend.change)) stringResource(Res.string.overview_unchanged)
                else stringResource(ui.period.change, signedWeight(trend.change, weightUnit))
                FigureWithChange(tenths(trend.latest), weightUnit, change, toneOf(trend.change), colors)
                TrendChart(
                    points = remember(trend) { ChartTicks.bestOfWeeks(trend.points) },
                    colors = colors,
                    name = "${stringResource(Res.string.overview_strength)}, $exerciseName",
                    value = { "${tenths(it)} $weightUnit" },
                    axis = ::tenths,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }
        }
    }
}

/** How many sets each muscle group got over the period, and which ones were left behind. */
@Composable
internal fun MusclesCard(muscles: List<MuscleSets>, colors: RedesignColors, modifier: Modifier = Modifier) {
    RedesignCard(body = colors.cardHigh, modifier = modifier) {
        val total = muscles.sumOf { it.sets }
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            CardLabel(stringResource(Res.string.overview_muscles), colors, Modifier.weight(1f))
            Text(
                pluralStringResource(Res.plurals.overview_sets, total, total),
                fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = colors.accent
            )
        }
        BarRows(
            rows = muscles.map { BarRow(it.name, it.sets.toFloat(), "${it.sets}", "${it.name}: " + pluralStringResource(Res.plurals.overview_sets, it.sets, it.sets)) },
            colors = colors
        )
        val lagging = remember(muscles) { OverviewCalculator.lagging(muscles) }
        if (lagging != null) Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp)
                .background(colors.rowBackground, RoundedCornerShape(16.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = colors.warning, modifier = Modifier.size(20.dp))
            Text(
                stringResource(Res.string.overview_lagging, lagging.names.joinToString(", "), lagging.most),
                fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.on
            )
        }
    }
}

/** How the most trained exercises are going, the ones that grew first. A tap opens one in the strength chart. */
@Composable
internal fun TrendsSection(
    ui: AnalyticsOverviewUi,
    weightUnit: String,
    colors: RedesignColors,
    note: Color,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var all by rememberSaveable { mutableStateOf(false) }
    val comparable = remember(ui.trends) { ui.trends.count { it.points.size >= 2 } }
    val rows = remember(ui.trends, all) { OverviewCalculator.listed(ui.trends, if (all) Int.MAX_VALUE else OverviewCalculator.TRENDS_SHOWN) }
    Column(modifier.fillMaxWidth().animateContentSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PartTitle(stringResource(Res.string.overview_trends), stringResource(ui.period.last), colors, note, Modifier.padding(bottom = 2.dp))
        rows.forEachIndexed { index, trend -> TrendRow(index + 1, trend, weightUnit, colors) { onSelect(trend.exerciseId) } }
        if (comparable > OverviewCalculator.TRENDS_SHOWN) Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .clip(CircleShape)
                .redesignPress(role = Role.Button) { all = !all }
                .heightIn(min = Redesign.TopControl)
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                stringResource(if (all) Res.string.overview_show_less else Res.string.overview_show_all),
                fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.accent
            )
        }
    }
}

@Composable
private fun TrendRow(place: Int, trend: ExerciseTrend, weightUnit: String, colors: RedesignColors, onClick: () -> Unit) {
    val showLabel = stringResource(Res.string.overview_show_chart)
    RedesignCard(
        body = colors.cardMid,
        radius = 34.dp,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) { onClick(showLabel) { onClick(); true } },
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.heightIn(min = 48.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(36.dp).background(colors.tile, CircleShape), contentAlignment = Alignment.Center) {
                Text("$place", fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = colors.onTile)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    trend.name, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on,
                    maxLines = 2, overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (trend.isStalled) StalledChip(colors)
                    else {
                        val tone = toneOf(trend.change)
                        ChangeChip(if (tone == ChangeTone.Neutral) stringResource(Res.string.overview_unchanged) else signedWeight(trend.change, weightUnit), tone, colors)
                    }
                    Text(
                        text = if (trend.isStalled) pluralStringResource(Res.plurals.overview_no_gain, trend.workoutsSinceBest, trend.workoutsSinceBest)
                        else stringResource(Res.string.overview_one_rm, "${tenths(trend.latest)} $weightUnit"),
                        fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, color = colors.onVariant,
                        maxLines = 2, overflow = TextOverflow.Ellipsis
                    )
                }
            }
            val values = remember(trend) { trend.points.map { it.value } }
            Sparkline(values, if (trend.isStalled) colors.warning else colors.accent, Modifier.size(width = 64.dp, height = 28.dp))
        }
    }
}

@Composable
private fun StalledChip(colors: RedesignColors) {
    Row(
        modifier = Modifier.heightIn(min = 24.dp).background(colors.track, CircleShape).padding(start = 7.dp, end = 9.dp, top = 3.dp, bottom = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = colors.warning, modifier = Modifier.size(13.dp))
        Text(stringResource(Res.string.overview_stalled), fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = colors.on, maxLines = 1)
    }
}
