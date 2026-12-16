package com.emanuel5014.trainable.ui.components.analytics

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.charts_range
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.screens.analytics.AnalyticsChartPoint
import com.emanuel5014.trainable.ui.screens.onboarding.rememberReduceMotion
import com.emanuel5014.trainable.ui.util.formatDayMonth
import com.emanuel5014.trainable.ui.util.shortMonthName
import kotlinx.datetime.TimeZone
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private val Top = 14.dp
private val Dot = 6.dp
private val Ring = 2.5.dp
private val Line = 2.5.dp
private val Dash = floatArrayOf(2f, 4f)

/**
 * How something changed over time: a line in the theme's colour over its own fading area, quiet dashed lines with their
 * values on the right and the months under it. The last point carries the dot. A tap, or a finger along the line, moves it
 * to any other point and writes its day and value above it; lifting the finger after a drag, or tapping the same point
 * again, goes back to the last.
 *
 * The points stand where their day is, so a break from training shows as one.
 */
@Composable
fun TrendChart(
    points: List<AnalyticsChartPoint>,
    colors: RedesignColors,
    /** What the line is, for who does not see it. */
    name: String,
    /** A value with its unit. */
    value: (Float) -> String,
    modifier: Modifier = Modifier,
    /** A value on the axis. */
    axis: (Float) -> String = value,
    height: Dp = 150.dp,
    fromZero: Boolean = false,
    /** What the chart lies on: the ring that keeps the dot apart from the line. */
    ground: Color = colors.cardHigh.copy(alpha = 1f)
) {
    if (points.isEmpty()) return
    val first = points.first().timestamp
    val last = points.last().timestamp
    val ticks = remember(points, fromZero) { ChartTicks.values(points.minOf { it.value }, points.maxOf { it.value }, fromZero) }
    val times = remember(points) { ChartTicks.times(first, last, TimeZone.currentSystemDefault(), ::shortMonthName, ::formatDayMonth) }
    val measurer = rememberTextMeasurer()
    val label = TextStyle(fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant)
    val tip = label.copy(fontSize = 12.sp, lineHeight = 16.sp, color = colors.page)
    val axisLabels = ticks.map { measurer.measure(axis(it), label) }
    val density = LocalDensity.current
    val gutter = axisLabels.maxOf { it.size.width } + with(density) { 12.dp.toPx() }
    val footer = axisLabels.first().size.height + with(density) { 10.dp.toPx() }

    var picked by remember(points) { mutableIntStateOf(-1) }
    val shown = if (picked in points.indices) picked else points.lastIndex
    val haptic = LocalHapticFeedback.current
    val reduceMotion = rememberReduceMotion()
    // A new period or exercise draws the line again; coming back to it while scrolling does not
    var drawn by remember { mutableStateOf(points) }
    val reveal = remember { Animatable(1f) }
    LaunchedEffect(points) {
        if (drawn == points || reduceMotion) { drawn = points; reveal.snapTo(1f); return@LaunchedEffect }
        reveal.snapTo(0f)
        drawn = points
        reveal.animateTo(1f, tween(RedesignMotion.PAGE, easing = RedesignMotion.Smooth))
    }

    // Where a finger at [x] points; a chart of one day has a single place
    fun pointAt(x: Float, width: Int): Int {
        val inset = with(density) { (Dot + Ring).toPx() }
        val share = ((x - inset) / (width - gutter - inset * 2)).coerceIn(0f, 1f)
        return ChartTicks.nearest(points.map { it.timestamp }, first + ((last - first) * share.toDouble()).toLong())
    }

    val description = stringResource(Res.string.charts_range, name, value(points.first().value), value(points.last().value))
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .semantics {
                contentDescription = description
                stateDescription = "${formatDayMonth(points[shown].timestamp)}, ${value(points[shown].value)}"
                if (points.size > 1) {
                    progressBarRangeInfo = ProgressBarRangeInfo(shown.toFloat(), 0f..points.lastIndex.toFloat(), points.size - 2)
                    setProgress { wanted -> picked = wanted.roundToInt().coerceIn(points.indices); true }
                }
            }
            .then(
                if (points.size < 2) Modifier else Modifier
                    .pointerInput(points, gutter) {
                        detectTapGestures { at -> pointAt(at.x, size.width).let { picked = if (picked == it) -1 else it } }
                    }
                    .pointerInput(points, gutter) {
                        // Consumed here, so the finger along the line does not change tab
                        detectHorizontalDragGestures(
                            onDragStart = { picked = pointAt(it.x, size.width) },
                            onDragEnd = { picked = -1 },
                            onDragCancel = { picked = -1 }
                        ) { change, _ ->
                            change.consume()
                            val point = pointAt(change.position.x, size.width)
                            if (point != picked) {
                                picked = point
                                haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                            }
                        }
                    }
            )
    ) {
        val inset = (Dot + Ring).toPx()
        val right = size.width - gutter
        val top = Top.toPx()
        val bottom = size.height - footer
        val low = ticks.first()
        val span = (ticks.last() - low).takeIf { it > 0f } ?: 1f
        fun x(time: Long) = if (last == first) right - inset else inset + (right - inset * 2) * ((time - first).toDouble() / (last - first)).toFloat()
        fun y(v: Float) = bottom - (bottom - top) * ((v - low) / span)
        val places = points.map { Offset(x(it.timestamp), y(it.value)) }

        val dash = PathEffect.dashPathEffect(floatArrayOf(Dash[0].dp.toPx(), Dash[1].dp.toPx()))
        ticks.forEachIndexed { i, tick ->
            val at = y(tick)
            drawLine(colors.separator, Offset(0f, at), Offset(right, at), 1.dp.toPx(), pathEffect = dash)
            val text = axisLabels[i]
            drawText(text, topLeft = Offset(size.width - text.size.width, at - text.size.height / 2f))
        }
        var free = 0f
        times.forEach { time ->
            val text = measurer.measure(time.label, label)
            val left = (x(time.timestamp) - text.size.width / 2f).coerceIn(0f, right - text.size.width)
            // Two names too close leave only the first
            if (left >= free) {
                drawText(text, topLeft = Offset(left, size.height - text.size.height))
                free = left + text.size.width + 8.dp.toPx()
            }
        }

        if (places.size > 1) {
            clipRect(right = inset + (right - inset) * reveal.value) {
                val line = Path().apply {
                    moveTo(places.first().x, places.first().y)
                    places.drop(1).forEach { lineTo(it.x, it.y) }
                }
                val area = Path().apply {
                    addPath(line)
                    lineTo(places.last().x, bottom)
                    lineTo(places.first().x, bottom)
                    close()
                }
                drawPath(area, Brush.verticalGradient(listOf(colors.accent.copy(alpha = 0.32f), colors.accent.copy(alpha = 0f)), startY = places.minOf { it.y }, endY = bottom))
                drawPath(line, colors.accent, style = Stroke(Line.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }

        val place = places[shown]
        val picking = picked in points.indices
        if (picking) drawLine(colors.on.copy(alpha = 0.35f), Offset(place.x, top - 6.dp.toPx()), Offset(place.x, bottom), 1.dp.toPx())
        if (picking || reveal.value > 0.95f) {
            drawCircle(ground, Dot.toPx() + Ring.toPx() / 2, place)
            drawCircle(colors.accent, Dot.toPx() - Ring.toPx() / 2, place)
        }
        if (picking) drawTip(measurer, "${formatDayMonth(points[shown].timestamp)} · ${value(points[shown].value)}", tip, place, colors.on)
    }
}

/** The day and value of a point in a small bubble over it, kept inside the chart. */
private fun DrawScope.drawTip(measurer: TextMeasurer, text: String, style: TextStyle, at: Offset, fill: Color) {
    val words = measurer.measure(text, style)
    val box = Size(words.size.width + 20.dp.toPx(), words.size.height + 10.dp.toPx())
    val left = (at.x - box.width / 2).coerceIn(0f, (size.width - box.width).coerceAtLeast(0f))
    val over = at.y - 14.dp.toPx() - box.height
    val top = if (over >= -8.dp.toPx()) over else at.y + 14.dp.toPx()
    drawRoundRect(fill, Offset(left, top), box, CornerRadius(box.height / 2))
    drawText(words, topLeft = Offset(left + 10.dp.toPx(), top + 5.dp.toPx()))
}

/** The shape of a trend in a list row: the line alone, thinned to what fits, its last point marked. */
@Composable
fun Sparkline(history: List<Float>, color: Color, modifier: Modifier = Modifier) {
    if (history.size < 2) return
    val values = remember(history) { ChartTicks.outline(history) }
    Canvas(modifier) {
        val inset = 4.dp.toPx()
        val min = values.min()
        val span = values.max() - min
        val places = values.mapIndexed { i, v ->
            val share = if (span > 0f) (v - min) / span else 0.5f
            Offset(inset + (size.width - inset * 2) * i / values.lastIndex, size.height - inset - (size.height - inset * 2) * share)
        }
        val path = Path().apply {
            moveTo(places.first().x, places.first().y)
            places.drop(1).forEach { lineTo(it.x, it.y) }
        }
        drawPath(path, color, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawCircle(color, 3.dp.toPx(), places.last())
    }
}
