package com.emanuel5014.trainable.domain.dashboard

import com.emanuel5014.trainable.data.local.dao.DailyVolume
import com.emanuel5014.trainable.data.local.dao.SessionBestWeight
import com.emanuel5014.trainable.data.local.dao.TrainedExerciseRow
import com.emanuel5014.trainable.data.local.entity.WorkoutSessionEntity
import com.emanuel5014.trainable.data.model.HomeWidget
import com.emanuel5014.trainable.domain.session.DeloadRules
import com.emanuel5014.trainable.domain.weekStartDate
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import kotlin.math.roundToInt

/** One bar of a widget: [time] is the first midnight of its week (weekly widgets) or when the workout started. */
data class WidgetPoint(val time: Long, val value: Float)

/**
 * What a widget shows: its figure ([value], null while there is nothing to show yet) and its bars, oldest first.
 * Weights are in kilograms, durations in minutes.
 */
data class WidgetSeries(
    val widget: HomeWidget,
    val value: Float?,
    val points: List<WidgetPoint>,
    /** The bars are weeks (Volume, Frequency) rather than single workouts (Record, Duration). */
    val weekly: Boolean,
    /** The exercise the Record widget follows. */
    val exerciseName: String? = null
)

/** Every widget's figures, ready for the Dashboard and for Statistics. */
data class HomeWidgetStats(val series: Map<HomeWidget, WidgetSeries> = emptyMap()) {
    operator fun get(widget: HomeWidget): WidgetSeries? = series[widget]
}

/** The widgets' figures from the history: pure, so the same numbers come out on every platform. */
object HomeWidgetCalculator {
    /** How many bars each widget has. */
    const val BARS = 7

    /** The first day of each of the last [BARS] weeks, oldest first: the current week is the last one. */
    fun weekStarts(today: LocalDate, firstDay: DayOfWeek): List<LocalDate> {
        val current = weekStartDate(today, firstDay)
        return (BARS - 1 downTo 0).map { current.minus(it * 7, DateTimeUnit.DAY) }
    }

    /** Midnight of the oldest week shown: the history the widgets need starts here. */
    fun firstMillis(today: LocalDate, firstDay: DayOfWeek, zone: TimeZone): Long =
        weekStarts(today, firstDay).first().atStartOfDayIn(zone).toEpochMilliseconds()

    private fun weekIndex(time: Long, weeks: List<LocalDate>, zone: TimeZone): Int? {
        val day = Instant.fromEpochMilliseconds(time).toLocalDateTime(zone).date
        val index = weeks.indexOfLast { it <= day }
        // Past the current week's last day would be the future: not on the chart either
        return index.takeIf { it >= 0 && day < weeks.last().plusDays(7) }
    }

    private fun LocalDate.plusDays(days: Int): LocalDate = minus(-days, DateTimeUnit.DAY)

    private fun weekPoints(weeks: List<LocalDate>, zone: TimeZone, values: FloatArray): List<WidgetPoint> =
        weeks.mapIndexed { i, start -> WidgetPoint(start.atStartOfDayIn(zone).toEpochMilliseconds(), values[i]) }

    /** Kilograms lifted each week; the figure is this week's. Null with no weight lifted in all the weeks shown. */
    fun volume(daily: List<DailyVolume>, weeks: List<LocalDate>, zone: TimeZone): WidgetSeries {
        val sums = FloatArray(weeks.size)
        daily.forEach { day -> weekIndex(day.timestamp, weeks, zone)?.let { sums[it] += day.volume } }
        val any = sums.any { it > 0f }
        return WidgetSeries(HomeWidget.Volume, if (any) sums.last() else null, weekPoints(weeks, zone, sums), weekly = true)
    }

    /** Workouts finished each week, deloads following the weekly-goal setting; the figure is the total. */
    fun frequency(sessions: List<WorkoutSessionEntity>, weeks: List<LocalDate>, zone: TimeZone, deloadCounts: Boolean): WidgetSeries {
        val counts = FloatArray(weeks.size)
        sessions.filter { it.isFinished && DeloadRules.countsAsTrained(it, deloadCounts) }
            .forEach { session -> weekIndex(session.timestamp, weeks, zone)?.let { counts[it] += 1f } }
        val total = counts.sum()
        return WidgetSeries(HomeWidget.Frequency, if (total > 0f) total else null, weekPoints(weeks, zone, counts), weekly = true)
    }

    /**
     * Minutes of the last [BARS] finished workouts that have a duration (deloads are out of the statistics); the
     * figure is their average, rounded to the minute.
     */
    fun duration(sessions: List<WorkoutSessionEntity>): WidgetSeries {
        val timed = sessions
            .filter { it.isFinished && !it.isDeload && (it.durationMs ?: 0L) >= MIN_DURATION_MS }
            .sortedBy { it.timestamp }
            .takeLast(BARS)
        val points = timed.map { WidgetPoint(it.timestamp, (it.durationMs!! / 60_000f)) }
        val average = points.takeIf { it.isNotEmpty() }?.let { list -> list.sumOf { it.value.toDouble() }.div(list.size).roundToInt().toFloat() }
        return WidgetSeries(HomeWidget.Duration, average, points, weekly = false)
    }

    /**
     * The best weight of [exercise] in its last workouts; the figure is its record ([personalBest]), or the best of
     * the bars when the record is not known.
     */
    fun record(exercise: TrainedExerciseRow?, best: List<SessionBestWeight>, personalBest: Float?): WidgetSeries {
        if (exercise == null || best.isEmpty()) return WidgetSeries(HomeWidget.Record, null, emptyList(), weekly = false)
        val points = best.sortedBy { it.timestamp }.takeLast(BARS).map { WidgetPoint(it.timestamp, it.weight) }
        val record = maxOf(personalBest ?: 0f, points.maxOf { it.value })
        return WidgetSeries(HomeWidget.Record, record, points, weekly = false, exerciseName = exercise.exerciseName)
    }

    /** A workout shorter than this was opened and closed, not trained: it would drag the average down. */
    const val MIN_DURATION_MS = 60_000L
}
