package com.emanuel5014.trainable.ui.screens.analytics

import com.emanuel5014.trainable.data.local.dao.CategoryVolumeRow
import com.emanuel5014.trainable.data.local.dao.ExerciseProgressRow
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.overview_change_1y
import com.emanuel5014.trainable.sharedui.resources.overview_change_3m
import com.emanuel5014.trainable.sharedui.resources.overview_change_4w
import com.emanuel5014.trainable.sharedui.resources.overview_last_1y
import com.emanuel5014.trainable.sharedui.resources.overview_last_3m
import com.emanuel5014.trainable.sharedui.resources.overview_last_4w
import com.emanuel5014.trainable.sharedui.resources.overview_period_1y
import com.emanuel5014.trainable.sharedui.resources.overview_period_3m
import com.emanuel5014.trainable.sharedui.resources.overview_period_4w
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import org.jetbrains.compose.resources.StringResource
import kotlin.math.abs

/** How far back the top of the Statistics page looks: the strength chart, the sets per muscle and the trends together. */
enum class OverviewPeriod(
    val label: StringResource,
    /** "Last 3 months". */
    val last: StringResource,
    /** "%1$s in 3 months", after a change. */
    val change: StringResource,
    private val amount: Int,
    private val unit: DateTimeUnit.DateBased
) {
    FourWeeks(Res.string.overview_period_4w, Res.string.overview_last_4w, Res.string.overview_change_4w, 4, DateTimeUnit.WEEK),
    ThreeMonths(Res.string.overview_period_3m, Res.string.overview_last_3m, Res.string.overview_change_3m, 3, DateTimeUnit.MONTH),
    OneYear(Res.string.overview_period_1y, Res.string.overview_last_1y, Res.string.overview_change_1y, 1, DateTimeUnit.YEAR);

    fun startMillis(today: LocalDate, zone: TimeZone): Long = today.minus(amount, unit).atStartOfDayIn(zone).toEpochMilliseconds()
}

/** The estimated 1RM of one exercise over the period, a point per workout, in the user's unit. */
data class ExerciseTrend(
    val exerciseId: Int,
    val name: String,
    /** Oldest first, never empty. */
    val points: List<AnalyticsChartPoint>
) {
    val latest: Float = points.last().value

    /** From the first workout of the period to the last. */
    val change: Float = latest - points.first().value

    /** How many workouts in a row, up to the last one, did no better than what had already been done in the period. */
    val workoutsSinceBest: Int = run {
        var best = 0
        points.forEachIndexed { i, point -> if (point.value > points[best].value + SAME_STRENGTH) best = i }
        points.lastIndex - best
    }

    val isStalled: Boolean get() = workoutsSinceBest >= STALL_WORKOUTS

    companion object {
        /** Workouts without a better one before an exercise is called stalled. */
        const val STALL_WORKOUTS = 3

        /** Under this two estimates are the same: they come out of a formula, not off a bar. */
        const val SAME_STRENGTH = 0.05f
    }
}

/** The sets done for a muscle group over the period. */
data class MuscleSets(val name: String, val sets: Int)

/** The groups with under half the sets of [most], the group with the most. */
data class LaggingMuscles(val names: List<String>, val most: String)

data class AnalyticsOverviewUi(
    val period: OverviewPeriod = OverviewPeriod.ThreeMonths,
    /** Every exercise with an estimated 1RM in the period, the most trained first. */
    val trends: List<ExerciseTrend> = emptyList(),
    /** The exercise picked for the strength chart; null until one is. */
    val pickedExerciseId: Int? = null,
    val muscles: List<MuscleSets> = emptyList(),
    val isLoading: Boolean = true
) {
    /** The exercise of the strength chart: the picked one, also with nothing to draw, otherwise the most trained. */
    val strengthExerciseId: Int? get() = pickedExerciseId ?: trends.firstOrNull()?.exerciseId
    val strength: ExerciseTrend? get() = trends.firstOrNull { it.exerciseId == strengthExerciseId }
}

object OverviewCalculator {
    /** The exercises the trends list shows before "Show all". */
    const val TRENDS_SHOWN = 5

    /** Groups named at most in the note under the sets per muscle. */
    private const val LAGGING_SHOWN = 2

    /**
     * Groups the [rows] by exercise, the one done in the most workouts first (the latest done on a tie), with the names
     * through [name] and the weights through [convert].
     */
    fun trends(rows: List<ExerciseProgressRow>, name: (String) -> String, convert: (Float) -> Float): List<ExerciseTrend> =
        rows.groupBy { it.exerciseId }
            .map { (id, ofExercise) ->
                ExerciseTrend(
                    exerciseId = id,
                    name = name(ofExercise.first().exerciseName),
                    points = ofExercise.sortedWith(compareBy({ it.timestamp }, { it.sessionId }))
                        .map { AnalyticsChartPoint(timestamp = it.timestamp, value = convert(it.maxValue), id = it.sessionId) }
                )
            }
            .sortedWith(compareByDescending<ExerciseTrend> { it.points.size }.thenByDescending { it.points.last().timestamp })

    /**
     * The trends as they are listed: only exercises with two workouts to compare, the [limit] most trained ones, from
     * the one that grew the most; the stalled ones close the list.
     */
    fun listed(trends: List<ExerciseTrend>, limit: Int = TRENDS_SHOWN): List<ExerciseTrend> =
        trends.filter { it.points.size >= 2 }
            .take(limit)
            .sortedWith(compareBy<ExerciseTrend> { it.isStalled }.thenByDescending { it.change })

    /** Sets per muscle group, most first. Cardio is not a muscle. */
    fun muscles(rows: List<CategoryVolumeRow>, name: (String) -> String): List<MuscleSets> =
        rows.filter { !it.category.equals("Cardio", ignoreCase = true) && it.volume > 0f }
            .map { MuscleSets(name(it.category), it.volume.toInt()) }
            .sortedByDescending { it.sets }

    /** The least trained groups, when they got less than half the sets of the most trained one; null when none did. */
    fun lagging(muscles: List<MuscleSets>): LaggingMuscles? {
        val most = muscles.firstOrNull() ?: return null
        val behind = muscles.drop(1).filter { it.sets * 2 < most.sets }.takeLast(LAGGING_SHOWN)
        return if (behind.isEmpty()) null else LaggingMuscles(behind.map { it.name }, most.name)
    }

    /** Whether a change is too small to be written as one. */
    fun isFlat(change: Float): Boolean = abs(change) < ExerciseTrend.SAME_STRENGTH
}
