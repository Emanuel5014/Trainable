package com.emanuel5014.trainable.ui.screens.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.model.HomeWidget
import com.emanuel5014.trainable.domain.dashboard.HomeWidgetStats
import com.emanuel5014.trainable.domain.dashboard.WidgetSeries
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.nav_analytics
import com.emanuel5014.trainable.sharedui.resources.widget_add
import com.emanuel5014.trainable.sharedui.resources.widget_duration
import com.emanuel5014.trainable.sharedui.resources.widget_duration_caption
import com.emanuel5014.trainable.sharedui.resources.widget_frequency
import com.emanuel5014.trainable.sharedui.resources.widget_frequency_caption
import com.emanuel5014.trainable.sharedui.resources.widget_frequency_unit
import com.emanuel5014.trainable.sharedui.resources.widget_in_place
import com.emanuel5014.trainable.sharedui.resources.widget_minutes_unit
import com.emanuel5014.trainable.sharedui.resources.widget_no_data
import com.emanuel5014.trainable.sharedui.resources.widget_on_home
import com.emanuel5014.trainable.sharedui.resources.widget_record
import com.emanuel5014.trainable.sharedui.resources.widget_remove
import com.emanuel5014.trainable.sharedui.resources.widget_volume
import com.emanuel5014.trainable.sharedui.resources.widget_volume_caption
import com.emanuel5014.trainable.sharedui.resources.widget_week_of
import com.emanuel5014.trainable.sharedui.resources.widget_workouts
import com.emanuel5014.trainable.sharedui.resources.widgets_home_empty
import com.emanuel5014.trainable.sharedui.resources.widgets_manage
import com.emanuel5014.trainable.sharedui.resources.widgets_sheet_text
import com.emanuel5014.trainable.sharedui.resources.widgets_subtitle
import com.emanuel5014.trainable.sharedui.resources.widgets_title
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignCapsule
import com.emanuel5014.trainable.ui.redesign.RedesignCard
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.util.DateFormatter
import com.emanuel5014.trainable.ui.util.uppercaseUi
import com.emanuel5014.trainable.util.WeightUnitConverter
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

/** A widget's figure as it is written: the number and its unit. */
private class WidgetFigure(val value: String, val unit: String)

internal val HomeWidget.icon: ImageVector
    get() = when (this) {
        HomeWidget.Volume -> Icons.Rounded.BarChart
        HomeWidget.Record -> Icons.Rounded.EmojiEvents
        HomeWidget.Duration -> Icons.Rounded.Timer
        HomeWidget.Frequency -> Icons.Rounded.CalendarMonth
    }

internal val HomeWidget.title: StringResource
    get() = when (this) {
        HomeWidget.Volume -> Res.string.widget_volume
        HomeWidget.Record -> Res.string.widget_record
        HomeWidget.Duration -> Res.string.widget_duration
        HomeWidget.Frequency -> Res.string.widget_frequency
    }

/** Weights are shown in the user's unit; a week's volume in tonnes (thousands of pounds) once it gets that big. */
@Composable
private fun figure(widget: HomeWidget, value: Float, weightUnit: String): WidgetFigure = when (widget) {
    HomeWidget.Volume -> {
        val shown = WeightUnitConverter.convertDisplay(value, weightUnit)
        if (shown >= 1000f) {
            WidgetFigure(WeightUnitConverter.format((shown / 100f).roundToInt() / 10f), if (weightUnit == "lb") "k lb" else "t")
        } else {
            WidgetFigure(shown.roundToInt().toString(), weightUnit)
        }
    }
    HomeWidget.Record -> WidgetFigure(WeightUnitConverter.format(WeightUnitConverter.convertDisplay(value, weightUnit)), weightUnit)
    HomeWidget.Duration -> WidgetFigure(value.roundToInt().toString(), stringResource(Res.string.widget_minutes_unit))
    HomeWidget.Frequency -> WidgetFigure(value.roundToInt().toString(), stringResource(Res.string.widget_frequency_unit))
}

/** What one bar is worth, for the caption when it is tapped. */
@Composable
private fun barValue(widget: HomeWidget, value: Float, weightUnit: String): String = when (widget) {
    HomeWidget.Frequency -> value.roundToInt().let { pluralStringResource(Res.plurals.widget_workouts, it, it) }
    else -> figure(widget, value, weightUnit).let { "${it.value} ${it.unit}" }
}

/** "Widgets", the + that manages them and the grid of the ones on the Dashboard, two to a row. */
@Composable
internal fun WidgetsSection(
    widgets: List<HomeWidget>,
    stats: HomeWidgetStats,
    weightUnit: String,
    colors: RedesignColors,
    onManage: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(Res.string.widgets_title).uppercaseUi(),
                    fontSize = 22.sp,
                    lineHeight = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.on
                )
                Text(
                    text = stringResource(Res.string.widgets_subtitle),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onVariant
                )
            }
            val manage = stringResource(Res.string.widgets_manage)
            RedesignCapsule(
                body = colors.cardMid,
                modifier = Modifier.size(40.dp).clickable(role = Role.Button, onClickLabel = manage, onClick = onManage)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = manage, tint = colors.on, modifier = Modifier.size(22.dp))
            }
        }
        if (widgets.isEmpty()) {
            RedesignCard(
                body = colors.cardMid,
                radius = Redesign.RowRadius,
                onClick = onManage,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(Res.string.widgets_home_empty, stringResource(Res.string.nav_analytics)),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onVariant
                )
            }
        } else {
            widgets.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEach { widget ->
                        WidgetCard(widget, stats[widget], weightUnit, colors, Modifier.weight(1f))
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

/**
 * One statistics widget: its name, its figure and seven bars, the last one (or the tapped one) in the accent
 * colour. Tapping a bar writes its week or day and its value in the caption; tapping it again goes back.
 */
@Composable
internal fun WidgetCard(
    widget: HomeWidget,
    series: WidgetSeries?,
    weightUnit: String,
    colors: RedesignColors,
    modifier: Modifier = Modifier
) {
    val points = series?.points.orEmpty()
    var picked by remember(series) { mutableIntStateOf(-1) }
    val highlighted = if (picked in points.indices) picked else points.lastIndex
    val max = points.maxOfOrNull { it.value }?.takeIf { it > 0f } ?: 1f
    RedesignCard(
        body = colors.cardMid,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 14.dp),
        modifier = modifier.height(156.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(widget.icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = stringResource(widget.title).uppercaseUi(),
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.5.sp,
                color = colors.onVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(4.dp))
        val value = series?.value
        Row(verticalAlignment = Alignment.Bottom) {
            if (value == null) {
                Text("—", fontSize = 28.sp, lineHeight = 32.sp, fontWeight = FontWeight.ExtraBold, color = colors.onVariant)
            } else {
                val shown = figure(widget, value, weightUnit)
                Text(
                    text = shown.value,
                    fontSize = 28.sp,
                    lineHeight = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.on,
                    maxLines = 1
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = shown.unit,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.onVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
        }
        Spacer(Modifier.weight(1f))
        // The bars sit on a thin baseline; each takes the whole column's height as its target, so a tap is easy
        Row(
            modifier = Modifier.fillMaxWidth().height(34.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            if (points.isEmpty()) {
                repeat(7) {
                    Box(Modifier.weight(1f).height(3.dp).clip(RoundedCornerShape(2.dp)).background(colors.track))
                }
            } else {
                points.forEachIndexed { index, point ->
                    val fraction = (point.value / max).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                                picked = if (picked == index) -1 else index
                            },
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(fraction.coerceAtLeast(0.09f))
                                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 2.dp, bottomEnd = 2.dp))
                                .background(
                                    when {
                                        index == highlighted -> colors.accent
                                        point.value <= 0f -> colors.track
                                        else -> colors.on.copy(alpha = 0.16f)
                                    }
                                )
                        )
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.track))
        Spacer(Modifier.height(8.dp))
        val caption = when {
            series == null || value == null -> stringResource(Res.string.widget_no_data)
            picked in points.indices -> {
                val point = points[picked]
                val day = DateFormatter.formatShort(point.time)
                val label = if (series.weekly) stringResource(Res.string.widget_week_of, day) else day
                "$label · ${barValue(widget, point.value, weightUnit)}"
            }
            else -> when (widget) {
                HomeWidget.Volume -> stringResource(Res.string.widget_volume_caption)
                HomeWidget.Record -> series.exerciseName ?: stringResource(Res.string.widget_no_data)
                HomeWidget.Duration -> stringResource(Res.string.widget_duration_caption)
                HomeWidget.Frequency -> stringResource(Res.string.widget_frequency_caption)
            }
        }
        Text(
            text = caption,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (picked in points.indices) colors.accent else colors.onVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Where each widget lives: every one is either on the Dashboard or in Statistics, never both. Adding one here
 * takes it out of Statistics; removing it puts it back there.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WidgetsSheet(
    onHome: List<HomeWidget>,
    colors: RedesignColors,
    onToggle: (HomeWidget, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val statistics = stringResource(Res.string.nav_analytics)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 44.dp, topEnd = 44.dp),
        containerColor = colors.cardHigh
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Redesign.Margin)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(Res.string.widgets_manage).uppercaseUi(),
                    fontSize = 22.sp,
                    lineHeight = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.on
                )
                Text(
                    text = stringResource(Res.string.widgets_sheet_text, statistics),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.onVariant
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Redesign.RowRadius))
                    .background(colors.rowBackground)
            ) {
                HomeWidget.entries.forEachIndexed { index, widget ->
                    val home = widget in onHome
                    if (index > 0) {
                        Box(Modifier.fillMaxWidth().padding(start = 60.dp).height(1.dp).background(colors.separator))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(32.dp).clip(CircleShape).background(colors.gradient),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(widget.icon, contentDescription = null, tint = colors.onGradientStart, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = stringResource(widget.title),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.on,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (home) stringResource(Res.string.widget_on_home)
                                else stringResource(Res.string.widget_in_place, statistics),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (home) colors.track else colors.gradientStart)
                                .clickable(role = Role.Button) { onToggle(widget, !home) }
                                .padding(horizontal = 16.dp, vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(if (home) Res.string.widget_remove else Res.string.widget_add),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (home) colors.on else colors.onGradientStart
                            )
                        }
                    }
                }
            }
        }
    }
}
