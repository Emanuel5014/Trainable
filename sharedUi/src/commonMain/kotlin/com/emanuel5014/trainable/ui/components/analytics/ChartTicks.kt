package com.emanuel5014.trainable.ui.components.analytics

import com.emanuel5014.trainable.ui.screens.analytics.AnalyticsChartPoint
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.number
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.time.Instant

/** A mark on the time axis: where it is and what it says. */
data class TimeTick(val timestamp: Long, val label: String)

/** Where the lines and the labels of a chart go. */
object ChartTicks {
    private const val DAY = 86_400_000L

    /** Up to this long the axis names days; past it, months. */
    private const val DAYS_SPAN = 62
    private const val MONTH_LABELS = 5

    /** More points than this make a saw of a line as wide as a phone. */
    private const val MAX_POINTS = 60

    /**
     * Round values that enclose [min]..[max], three to five of them: the lines of the chart, the first and the last being
     * its bottom and top. With [fromZero] the first is 0.
     */
    fun values(min: Float, max: Float, fromZero: Boolean = false): List<Float> {
        var low = if (fromZero) 0.0 else min.toDouble()
        var high = max.toDouble()
        if (high - low < 1e-3) {
            // A flat line sits in the middle of a span that makes sense for its size
            val room = maxOf(abs(high) * 0.04, 1.0)
            if (!fromZero) low -= room
            high += room
        }
        val rough = (high - low) / 3.0
        val magnitude = 10.0.pow(floor(log10(rough)))
        val step = listOf(1.0, 2.0, 2.5, 5.0, 10.0).first { it * magnitude >= rough - 1e-9 } * magnitude
        val first = floor(low / step + 1e-6).toLong()
        val last = ceil(high / step - 1e-6).toLong()
        return (first..last).map { (it * step).toFloat() }
    }

    /**
     * The points of a strength line thinned out when there are too many to tell apart: the best of every week, counted back
     * from the last one, which always stays. Each is still a real workout, so a touch on it tells the truth.
     */
    fun bestOfWeeks(points: List<AnalyticsChartPoint>): List<AnalyticsChartPoint> {
        if (points.size <= MAX_POINTS) return points
        val last = points.last()
        return points.dropLast(1).groupBy { (last.timestamp - it.timestamp) / (7 * DAY) }.values.map { week -> week.maxBy { it.value } } + last
    }

    /** At most [most] values that keep the shape of a long run: the best of each stretch, and the last as it is. */
    fun outline(values: List<Float>, most: Int = 16): List<Float> {
        if (values.size <= most) return values
        val stretch = (values.size - 2) / (most - 1) + 1
        return values.dropLast(1).chunked(stretch) { it.max() } + values.last()
    }

    /** The names under a chart from [from] to [to]: the first, middle and last day of a short one, otherwise its months. */
    fun times(from: Long, to: Long, zone: TimeZone, month: (Int) -> String, day: (Long) -> String): List<TimeTick> {
        if (to <= from) return listOf(TimeTick(from, day(from)))
        val days = ((to - from) / DAY).toInt()
        if (days > DAYS_SPAN) {
            val months = months(from, to, zone, month)
            if (months.size >= 2) return months
        }
        val marks = if (days >= 4) listOf(from, from + (to - from) / 2, to) else listOf(from, to)
        return marks.map { TimeTick(it, day(it)) }.distinctBy { it.label }
    }

    /** The starts of the months between two moments, thinned to a few; January is written as its year. */
    private fun months(from: Long, to: Long, zone: TimeZone, month: (Int) -> String): List<TimeTick> {
        val start = Instant.fromEpochMilliseconds(from).toLocalDateTime(zone).date
        val starts = buildList {
            var at = LocalDate(start.year, start.month, 1).plus(1, DateTimeUnit.MONTH)
            while (at.atStartOfDayIn(zone).toEpochMilliseconds() <= to) {
                add(at)
                at = at.plus(1, DateTimeUnit.MONTH)
            }
        }
        val every = listOf(1, 2, 3, 6, 12, 24, 36, 60).firstOrNull { starts.size <= MONTH_LABELS * it }
            ?: (starts.size / MONTH_LABELS.toFloat()).roundToInt()
        return starts
            .filter { (it.year * 12 + it.month.number - 1) % every == 0 }
            .map { TimeTick(it.atStartOfDayIn(zone).toEpochMilliseconds(), if (it.month.number == 1) "${it.year}" else month(it.month.number)) }
    }

    /** The point of [timestamps] closest to [wanted]. */
    fun nearest(timestamps: List<Long>, wanted: Long): Int =
        timestamps.indices.minByOrNull { abs(timestamps[it] - wanted) } ?: -1
}
