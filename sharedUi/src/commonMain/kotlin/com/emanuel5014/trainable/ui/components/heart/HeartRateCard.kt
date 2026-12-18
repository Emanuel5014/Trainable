package com.emanuel5014.trainable.ui.components.heart

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.local.entity.SessionHeartDataEntity
import com.emanuel5014.trainable.domain.heart.HeartMath
import com.emanuel5014.trainable.domain.heart.HeartPoint
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.heart_active_kcal
import com.emanuel5014.trainable.sharedui.resources.heart_avg
import com.emanuel5014.trainable.sharedui.resources.heart_max
import com.emanuel5014.trainable.sharedui.resources.heart_refresh
import com.emanuel5014.trainable.sharedui.resources.heart_source
import com.emanuel5014.trainable.sharedui.resources.heart_title
import com.emanuel5014.trainable.sharedui.resources.heart_total_kcal
import com.emanuel5014.trainable.sharedui.resources.heart_zones
import com.emanuel5014.trainable.ui.components.GymLoadingIndicator
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetRoundButton
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import org.jetbrains.compose.resources.stringResource

/** Zones 1..5, from easy to all-out: one colour that grows stronger. */
internal fun zoneColors(accent: Color): List<Color> = listOf(0.3f, 0.46f, 0.62f, 0.8f, 1f).map { accent.copy(alpha = it) }

/** What the card says when there is nothing saved yet. */
data class HeartCardMessage(val text: String, val action: String?, val onAction: (() -> Unit)?)

/**
 * The heart rate of a workout: where it comes from, the average, the highest and the calories, the curve with its
 * average dashed and its range on the right, and the time in each zone. With no [data] it shows [message] (or a loader
 * while [syncing]).
 */
@Composable
fun HeartRateCard(
    data: SessionHeartDataEntity?,
    maxHeartRate: Int,
    syncing: Boolean,
    onRefresh: (() -> Unit)?,
    message: HeartCardMessage?,
    modifier: Modifier = Modifier
) {
    val colors = rememberRedesignColors()
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(colors.rowBackground).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (data != null) {
            HeartHeader(colors, data.source, syncing, onRefresh)
            HeartData(data, maxHeartRate, colors)
        } else if (message != null) HeartMessage(message, syncing, colors)
    }
}

@Composable
internal fun HeartBadge(colors: RedesignColors) = Box(Modifier.size(32.dp).background(colors.pick, CircleShape), contentAlignment = Alignment.Center) {
    Icon(Icons.Rounded.FavoriteBorder, contentDescription = null, tint = colors.onPick, modifier = Modifier.size(18.dp))
}

@Composable
private fun HeartMessage(message: HeartCardMessage, syncing: Boolean, colors: RedesignColors) = Column {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (message.action == null && syncing) Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) { GymLoadingIndicator(size = 24.dp) }
        else HeartBadge(colors)
        Text(
            message.text, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, color = colors.on,
            modifier = Modifier.weight(1f).align(Alignment.CenterVertically)
        )
    }
    if (message.action != null && message.onAction != null && !syncing) {
        SheetButton(message.action, colors, Modifier.align(Alignment.End).padding(top = 12.dp), onClick = message.onAction)
    }
}

@Composable
private fun HeartHeader(colors: RedesignColors, source: String?, syncing: Boolean, onRefresh: (() -> Unit)?) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        HeartBadge(colors)
        Column(Modifier.weight(1f)) {
            Text(stringResource(Res.string.heart_title), fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on)
            if (source != null) Text(
                stringResource(Res.string.heart_source, source), fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold,
                color = colors.onVariant, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        if (syncing) Box(Modifier.size(Redesign.TopControl), contentAlignment = Alignment.Center) { GymLoadingIndicator(size = 24.dp) }
        else if (onRefresh != null) SheetRoundButton(
            Icons.Rounded.Refresh, stringResource(Res.string.heart_refresh), colors, size = Redesign.TopControl, onClick = onRefresh
        )
    }
}

@Composable
private fun HeartData(data: SessionHeartDataEntity, maxHeartRate: Int, colors: RedesignColors) {
    val points = remember(data.samples) { HeartMath.decode(data.samples) }
    val durationSeconds = ((data.windowEnd - data.windowStart) / 1000L).toInt().coerceAtLeast(1)
    val kcal = data.activeKcal ?: data.totalKcal

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        HeartTile(colors, data.avgBpm?.toString() ?: "–", stringResource(Res.string.heart_avg), Modifier.weight(1f))
        HeartTile(colors, data.maxBpm?.toString() ?: "–", stringResource(Res.string.heart_max), Modifier.weight(1f))
        if (kcal != null) HeartTile(
            colors, kcal.roundToInt().toString(),
            stringResource(if (data.activeKcal != null) Res.string.heart_active_kcal else Res.string.heart_total_kcal), Modifier.weight(1f)
        )
    }
    if (points.size < 2) return
    Column {
        HeartCurve(
            points = points,
            durationSeconds = durationSeconds,
            average = data.avgBpm,
            color = colors.accent,
            // The curve is averaged into buckets: the labels name the real highest and lowest reading
            highestLabel = data.maxBpm,
            lowestLabel = data.minBpm,
            labelColor = colors.onVariant,
            modifier = Modifier.fillMaxWidth().height(104.dp)
        )
        Row(Modifier.fillMaxWidth().padding(top = 4.dp, end = CURVE_LABEL_GUTTER)) {
            listOf(0 to TextAlign.Start, durationSeconds / 2 to TextAlign.Center, durationSeconds to TextAlign.End).forEach { (seconds, align) ->
                Text(
                    clock(seconds), fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = colors.onVariant, textAlign = align,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
    val zones = remember(points, maxHeartRate, durationSeconds) { HeartMath.zoneSeconds(points, durationSeconds, maxHeartRate) }
    val total = zones.sum()
    // A band without a workout started reads every few minutes: its zones would cover a few minutes of an hour
    if (total > 0 && total * 2 >= durationSeconds) ZoneTimes(zones, colors)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ZoneTimes(zones: List<Int>, colors: RedesignColors) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(
        stringResource(Res.string.heart_zones), fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold,
        color = if (colors.material) colors.accent else colors.onVariant
    )
    val tones = zoneColors(colors.accent)
    ZoneBar(zones, height = 10.dp, tones, empty = colors.track)
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        zones.forEachIndexed { index, seconds ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).background(tones[index], CircleShape))
                Text("Z${index + 1}", fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.ExtraBold, color = colors.on)
                Text("${(seconds + 30) / 60}m", fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant)
            }
        }
    }
}

@Composable
private fun HeartTile(colors: RedesignColors, value: String, label: String, modifier: Modifier = Modifier) = Column(
    modifier.semantics(mergeDescendants = true) {}.clip(RoundedCornerShape(20.dp)).background(colors.rowBackground).padding(horizontal = 14.dp, vertical = 10.dp)
) {
    Text(label, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = colors.onVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    Text(value, fontSize = 24.sp, lineHeight = 29.sp, fontWeight = FontWeight.ExtraBold, color = colors.on, maxLines = 1)
}

/** The time in each zone as rounded segments with small gaps; [empty] fills the track when nothing is in a zone. */
@Composable
internal fun ZoneBar(zones: List<Int>, height: Dp, tones: List<Color>, empty: Color, modifier: Modifier = Modifier) {
    val filled = zones.any { it >= 30 }
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier.fillMaxWidth().height(height).clip(CircleShape).background(if (filled) Color.Transparent else empty)
    ) {
        zones.forEachIndexed { index, seconds ->
            // Under half a minute the legend reads 0: no sliver either
            if (seconds >= 30) Box(Modifier.weight(seconds.toFloat()).height(height).background(tones[index]))
        }
    }
}

/** Room on the right of the curve for its highest, average and lowest bpm. */
private val CURVE_LABEL_GUTTER = 28.dp

/**
 * The curve over the workout with the area under it lightly filled. With [labelColor] the average is dashed across
 * and the highest, average and lowest bpm are written in a gutter on the right. A gap much longer than the data's
 * usual spacing (and over 2 minutes) breaks the line.
 */
@Composable
internal fun HeartCurve(
    points: List<HeartPoint>,
    durationSeconds: Int,
    average: Int?,
    color: Color,
    labelColor: Color?,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 2.dp,
    highestLabel: Int? = null,
    lowestLabel: Int? = null
) {
    val highest = highestLabel ?: points.maxOf { it.bpm }
    val lowest = lowestLabel ?: points.minOf { it.bpm }
    val low = minOf(lowest, points.minOf { it.bpm }) - 5
    val high = maxOf(highest, points.maxOf { it.bpm }) + 5
    val breakGap = remember(points) { HeartMath.breakGapSeconds(points) }
    val measurer = rememberTextMeasurer()
    val labelStyle = LocalTextStyle.current.merge(fontSize = 11.sp, fontWeight = FontWeight.Bold, color = labelColor ?: Color.Transparent)

    Canvas(modifier) {
        val gutter = if (labelColor != null) CURVE_LABEL_GUTTER.toPx() else 0f
        val width = size.width - gutter
        val range = (high - low).coerceAtLeast(1).toFloat()
        fun x(point: HeartPoint) = width * point.offsetSeconds.coerceIn(0, durationSeconds) / durationSeconds
        fun y(bpm: Int) = size.height * (1f - (bpm - low) / range)

        if (labelColor != null && average != null) {
            drawLine(
                color = labelColor.copy(alpha = 0.55f),
                start = Offset(0f, y(average)),
                end = Offset(width, y(average)),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 4.dp.toPx()))
            )
        }

        val runs = mutableListOf<MutableList<HeartPoint>>()
        points.forEach { point ->
            val last = runs.lastOrNull()?.lastOrNull()
            if (last == null || point.offsetSeconds - last.offsetSeconds > breakGap) runs += mutableListOf(point) else runs.last() += point
        }
        runs.forEach { run ->
            if (run.size == 1) {
                drawCircle(color, radius = strokeWidth.toPx(), center = Offset(x(run[0]), y(run[0].bpm)))
                return@forEach
            }
            val line = Path().apply {
                moveTo(x(run[0]), y(run[0].bpm))
                run.drop(1).forEach { lineTo(x(it), y(it.bpm)) }
            }
            val area = Path().apply {
                addPath(line)
                lineTo(x(run.last()), size.height)
                lineTo(x(run[0]), size.height)
                close()
            }
            drawPath(area, Brush.verticalGradient(listOf(color.copy(alpha = 0.26f), color.copy(alpha = 0.1f))))
            drawPath(line, color, style = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }

        if (labelColor != null) {
            val minGap = 12.dp.toPx()
            val labels = buildList {
                add(highest to y(highest))
                if (average != null && abs(y(average) - y(highest)) > minGap && abs(y(average) - y(lowest)) > minGap) add(average to y(average))
                add(lowest to y(lowest))
            }
            labels.forEach { (bpm, centre) ->
                val text = measurer.measure(bpm.toString(), labelStyle)
                val top = (centre - text.size.height / 2f).coerceIn(0f, size.height - text.size.height)
                drawText(text, topLeft = Offset(size.width - text.size.width, top))
            }
        }
    }
}

private fun clock(seconds: Int): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    return "$h:${m.toString().padStart(2, '0')}"
}
