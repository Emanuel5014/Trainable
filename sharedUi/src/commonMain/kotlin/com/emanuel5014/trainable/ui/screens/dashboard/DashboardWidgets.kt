package com.emanuel5014.trainable.ui.screens.dashboard

import androidx.compose.material3.toPath
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.toSize
import com.emanuel5014.trainable.ui.redesign.IconButtonOrigin
import com.emanuel5014.trainable.ui.screens.onboarding.rememberReduceMotion
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.draw.drawBehind
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateColorAsState
import androidx.compose.runtime.key
import androidx.compose.material3.LocalTextStyle
import com.emanuel5014.trainable.ui.components.motion.RollingText
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.growsIn
import com.emanuel5014.trainable.ui.redesign.animatedAmount
import com.emanuel5014.trainable.ui.redesign.redesignButton
import androidx.compose.foundation.BorderStroke
import com.emanuel5014.trainable.ui.redesign.pivotItem
import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.SheetTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material.icons.rounded.Home
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.border
import androidx.compose.foundation.background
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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.model.HomeWidget
import com.emanuel5014.trainable.domain.dashboard.HomeWidgetStats
import com.emanuel5014.trainable.domain.dashboard.WidgetSeries
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.tab_analytics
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
import com.emanuel5014.trainable.ui.redesign.RedesignCard
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.util.DateFormatter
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

private val PlusIcon = 22.dp

private fun plusBody(colors: RedesignColors): Color = colors.accent.copy(alpha = if (colors.dark) 0.18f else 0.12f)

/** Where the + is, for the sheet that grows out of it; without one when motion is reduced. */
private class PlusOrigin {
    var place = Rect.Zero
    var origin: () -> IconButtonOrigin? = { null }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun rememberPlusOrigin(colors: RedesignColors): PlusOrigin {
    val plus = remember { PlusOrigin() }
    val icon = rememberVectorPainter(Icons.Rounded.Add)
    val shape = MaterialShapes.Clover8Leaf.toPath()
    val still = rememberReduceMotion()
    plus.origin = {
        val draw: DrawScope.(Float) -> Unit = { alpha ->
            val area = plus.place.size
            if (colors.material) {
                // Its shape stays in the middle of the circle that opens, and fades with the icon
                val clover = Path().apply {
                    addPath(shape)
                    transform(Matrix().apply { scale(area.width, area.height) })
                    translate(area.center - getBounds().center)
                }
                drawPath(clover, colors.done, alpha)
            }
            val side = PlusIcon.toPx()
            translate((area.width - side) / 2f, (area.height - side) / 2f) {
                with(icon) { draw(Size(side, side), alpha, ColorFilter.tint(if (colors.material) colors.onDone else colors.accent)) }
            }
        }
        if (still || plus.place.isEmpty) null
        else IconButtonOrigin(
            material = colors.material, button = { plus.place }, icon = draw,
            body = if (colors.material) Color.Transparent else plusBody(colors),
            rim = if (colors.material) Color.Transparent else colors.accent
        )
    }
    return plus
}

/** "Widgets", the + that manages them and the grid of the ones on the Dashboard, two to a row. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun WidgetsSection(
    widgets: List<HomeWidget>,
    stats: HomeWidgetStats,
    weightUnit: String,
    colors: RedesignColors,
    /** The sheet the + has opened into, while it is there. */
    openedInto: IconButtonOrigin?,
    onManage: (IconButtonOrigin?) -> Unit,
    modifier: Modifier = Modifier,
    note: Color = colors.onVariant
) {
    val plus = rememberPlusOrigin(colors)
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.pivotItem(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(Res.string.widgets_title),
                    fontSize = 27.sp,
                    lineHeight = 30.sp,
                    fontWeight = if (colors.material) FontWeight.Medium else FontWeight(350),
                    color = colors.on,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = stringResource(Res.string.widgets_subtitle),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = note
                )
            }
            val manage = stringResource(Res.string.widgets_manage)
            Box(
                modifier = Modifier
                    .size(Redesign.TopControl)
                    .onGloballyPositioned { plus.place = Rect(it.positionInWindow(), it.size.toSize()) }
                    .graphicsLayer { alpha = openedInto?.buttonAlpha ?: 1f }
                    .redesignButton(
                        CircleShape, if (colors.material) colors.done else plusBody(colors),
                        border = if (colors.material) null else BorderStroke(1.dp, colors.accent),
                        polygon = MaterialShapes.Clover8Leaf, onClickLabel = manage, onClick = { onManage(plus.origin()) }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.Add, contentDescription = manage, tint = if (colors.material) colors.onDone else colors.accent,
                    modifier = Modifier.size(PlusIcon)
                )
            }
        }
        if (widgets.isEmpty()) {
            RedesignCard(body = colors.cardMid, onClick = { onManage(plus.origin()) }, modifier = Modifier.pivotItem().fillMaxWidth()) {
                Text(
                    text = stringResource(Res.string.widgets_home_empty, stringResource(Res.string.tab_analytics)),
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.onVariant
                )
            }
        } else {
            widgets.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEach { widget ->
                        key(widget) { WidgetCard(widget, stats[widget], weightUnit, colors, Modifier.weight(1f).pivotItem().growsIn(colors.material)) }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

/**
 * One statistics widget, filled with the theme's colour: its name, its figure and seven bars, the last one in full
 * ink. A tap on a bar, or a finger along them, writes its week or day and its value in the caption; lifting the finger
 * after a drag, or tapping the same bar again, goes back to the figure of today.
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
    val ink = colors.onTile
    val quiet = ink.copy(alpha = 0.85f)
    RedesignCard(
        body = colors.tile,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 14.dp),
        // Its three lines of text grow with the system's font size, and the card with them
        modifier = modifier.height(156.dp + 64.dp * (LocalDensity.current.fontScale - 1f).coerceAtLeast(0f))
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(widget.icon, contentDescription = null, tint = ink, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = stringResource(widget.title),
                fontSize = 11.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight(650),
                color = quiet,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(4.dp))
        val value = series?.value
        Row(verticalAlignment = Alignment.Bottom) {
            if (value == null) {
                Text("\u2014", fontSize = 28.sp, lineHeight = 32.sp, fontWeight = FontWeight(650), color = quiet)
            } else {
                val shown = figure(widget, value, weightUnit)
                RollingText(
                    text = shown.value,
                    modifier = Modifier.alignByBaseline(),
                    style = LocalTextStyle.current.copy(fontSize = 28.sp, lineHeight = 32.sp, letterSpacing = (-0.5).sp),
                    color = ink,
                    fontWeight = FontWeight(650)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = shown.unit,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = quiet,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.alignByBaseline()
                )
            }
        }
        Spacer(Modifier.weight(1f))
        val bars = if (colors.material) ink.copy(alpha = 0.35f) else ink.copy(alpha = 0.40f)
        val haptic = LocalHapticFeedback.current
        Row(
            modifier = Modifier.fillMaxWidth().height(34.dp).then(
                if (points.isEmpty()) Modifier else Modifier
                    .pointerInput(points) {
                        val barAt = { x: Float -> (x / size.width * points.size).toInt().coerceIn(points.indices) }
                        detectTapGestures { at -> barAt(at.x).let { picked = if (picked == it) -1 else it } }
                    }
                    .pointerInput(points) {
                        val barAt = { x: Float -> (x / size.width * points.size).toInt().coerceIn(points.indices) }
                        // Consumed here, so the finger along the bars does not change tab
                        detectHorizontalDragGestures(
                            onDragStart = { picked = barAt(it.x) },
                            onDragEnd = { picked = -1 },
                            onDragCancel = { picked = -1 }
                        ) { change, _ ->
                            change.consume()
                            val bar = barAt(change.position.x)
                            if (bar != picked) {
                                picked = bar
                                haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                            }
                        }
                    }
            ),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            val shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 2.dp, bottomEnd = 2.dp)
            if (points.isEmpty()) {
                repeat(7) { Box(Modifier.weight(1f).height(3.dp).clip(shape).background(bars)) }
            } else {
                points.forEachIndexed { index, point ->
                    val fraction = (point.value / max).coerceIn(0f, 1f)
                    val tall = animatedAmount(fraction.coerceAtLeast(0.09f), colors.material, delay = 300 + index * 40)
                    val body by animateColorAsState(if (index == highlighted) ink else bars, tween(RedesignMotion.OPEN, easing = RedesignMotion.Fade), label = "bar")
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .drawBehind {
                                // Grows from the base, a little past its end in Material
                                val height = size.height * tall.value.coerceIn(0f, 1f)
                                if (height <= 0f) return@drawBehind
                                val top = minOf(4.dp.toPx(), height / 2)
                                val foot = minOf(2.dp.toPx(), height / 2)
                                drawPath(
                                    Path().apply {
                                        addRoundRect(
                                            RoundRect(
                                                0f, size.height - height, size.width, size.height, CornerRadius(top), CornerRadius(top),
                                                CornerRadius(foot), CornerRadius(foot)
                                            )
                                        )
                                    },
                                    body
                                )
                            }
                    )
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(ink.copy(alpha = 0.30f)))
        Spacer(Modifier.height(8.dp))
        val caption = when {
            series == null || value == null -> stringResource(Res.string.widget_no_data)
            picked in points.indices -> {
                val point = points[picked]
                val day = DateFormatter.formatShort(point.time)
                val label = if (series.weekly) stringResource(Res.string.widget_week_of, day) else day
                "$label \u00B7 ${barValue(widget, point.value, weightUnit)}"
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
            lineHeight = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (picked in points.indices) ink else quiet,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Where each widget lives: every one is either on the Dashboard or in Statistics, never both. Adding one here
 * takes it out of Statistics; removing it puts it back there.
 */
@Composable
internal fun WidgetsSheet(
    onHome: List<HomeWidget>,
    colors: RedesignColors,
    /** The + it grows out of. */
    origin: IconButtonOrigin?,
    onToggle: (HomeWidget, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val statistics = stringResource(Res.string.tab_analytics)
    RedesignSheet(
        colors = colors, onDismiss = onDismiss, origin = origin,
        header = { SheetTitle(stringResource(Res.string.widgets_title), colors) }
    ) {
        Text(
            text = stringResource(Res.string.widgets_sheet_text, statistics),
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Medium,
            color = colors.onVariant,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(colors.rowBackground)
        ) {
            HomeWidget.entries.forEachIndexed { index, widget ->
                val home = widget in onHome
                if (index > 0) {
                    Box(Modifier.fillMaxWidth().padding(start = 60.dp).height(1.dp).background(colors.separator))
                }
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(32.dp).clip(CircleShape).background(colors.tile),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(widget.icon, contentDescription = null, tint = colors.onTile, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = stringResource(widget.title),
                            fontSize = 16.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.on,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (home) Icons.Rounded.Home else Icons.Rounded.BarChart, contentDescription = null,
                                tint = colors.onVariant, modifier = Modifier.size(12.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (home) stringResource(Res.string.widget_on_home)
                                else stringResource(Res.string.widget_in_place, statistics),
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.onVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .heightIn(min = 32.dp)
                            .redesignButton(
                                CircleShape, if (home) Color.Transparent else colors.action,
                                border = if (home) BorderStroke(1.dp, colors.separator) else null
                            ) { onToggle(widget, !home) }
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(if (home) Res.string.widget_remove else Res.string.widget_add),
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight(650),
                            color = if (home) colors.on else colors.onAction
                        )
                    }
                }
            }
        }
    }
}
