package com.emanuel5014.trainable.domain.exercise

import com.emanuel5014.trainable.domain.session.WorkoutTitle
import com.emanuel5014.trainable.data.local.entity.SetLogEntity
import com.emanuel5014.trainable.data.local.entity.SetLogKind
import com.emanuel5014.trainable.data.local.entity.isInParts
import com.emanuel5014.trainable.data.local.entity.isTimeAndReps
import com.emanuel5014.trainable.data.local.entity.kind
import com.emanuel5014.trainable.data.local.relation.ExerciseSetWithSession
import com.emanuel5014.trainable.domain.compare.Trend
import com.emanuel5014.trainable.domain.prescription.LoadCalculator
import com.emanuel5014.trainable.ui.screens.analytics.AnalyticsChartPoint

/**
 * The estimated 1RM the way Analytics computes it: a single is its own 1RM, otherwise Epley, with no cap on the reps.
 * A warm-up, a timed set, a set done in parts and a set with no reps say nothing about it (0).
 */
fun SetLogEntity.estimatedOneRepMaxKg(): Float =
    if (isWarmup || kind != SetLogKind.STRENGTH || repsEffettive <= 0 || isInParts) 0f
    else LoadCalculator.epley(pesoSollevato, repsEffettive)

/**
 * What one workout did for one exercise. Warm-ups are kept in [sets] but never count in the figures. An exercise done
 * more than once in the workout (warm-ups first, heavy sets at the end) is still one performance: [sets] lists the
 * runs one after the other, in the order they were done, and [groups] tells them apart.
 */
data class ExercisePerformance(
    override val sessionId: Int,
    override val timestamp: Long,
    val sessionNote: String?,
    val planName: String,
    val sets: List<SetLogEntity>,
    /** What the workout is called (it has sets of this exercise, so it is never a cardio workout). */
    override val title: WorkoutTitle = WorkoutTitle.Named(sessionNote?.takeIf { it.isNotBlank() } ?: planName),
    /** A deload workout: listed, but its sets are not records and not on the chart. */
    override val isDeload: Boolean = false,
    override val routine: WorkoutTitle = WorkoutTitle.Named(planName)
) : ExerciseWorkout {
    override val hasNotes: Boolean = sets.any { !it.note.isNullOrBlank() }

    /** The sets of each run of the exercise, every run numbered from its own first set. */
    val groups: List<List<SetLogEntity>> = sets.groupBy { it.ordineEsercizio }.values.toList()

    val workingSets: List<SetLogEntity> = sets.filter { !it.isWarmup }

    val topWeightKg: Float = workingSets.maxOfOrNull { it.pesoSollevato } ?: 0f

    val bestE1rmKg: Float = workingSets.maxOfOrNull { it.estimatedOneRepMaxKg() } ?: 0f

    val volumeKg: Float = workingSets.filter { it.durataSecondi == null }.sumOf { (it.pesoSollevato * it.repsEffettive).toDouble() }.toFloat()

    val totalReps: Int = workingSets.filter { it.durataSecondi == null || it.isTimeAndReps }.sumOf { it.repsEffettive }

    val longestHoldSeconds: Int = workingSets.maxOfOrNull { it.durataSecondi ?: 0 } ?: 0

    /** The one figure a workout of an exercise of [kind] is summed up by: its top weight, its reps or its longest hold. */
    fun headline(kind: ExerciseKind): Float = when (kind) {
        ExerciseKind.STRENGTH -> topWeightKg
        ExerciseKind.BODYWEIGHT, ExerciseKind.TIME_AND_REPS -> totalReps.toFloat()
        ExerciseKind.TIMED -> longestHoldSeconds.toFloat()
    }
}

data class RecordSet(val set: SetLogEntity, val timestamp: Long)

/** [sessionId]: the workout the value is of. */
data class RecordValue(val value: Float, val timestamp: Long, val sessionId: Int = NO_SESSION) {
    companion object {
        const val NO_SESSION = -1
    }
}

/** The records an exercise keeps, by name. */
enum class ExerciseRecordKind { HEAVIEST, BEST_E1RM, BEST_VOLUME, MOST_REPS_IN_SET, MOST_REPS_IN_SESSION, LONGEST_HOLD }

/** What the progress chart of a weighted exercise draws, one point per workout. */
enum class ProgressMetric { E1RM, TOP_WEIGHT, VOLUME }

/** How far back the progress chart goes; [days] null is everything. */
enum class ProgressPeriod(val days: Int?) {
    THREE_MONTHS(92), SIX_MONTHS(183), YEAR(366), ALL(null);

    /** The points of [points] no older than the period, counted back from [nowMillis]. */
    fun keep(points: List<AnalyticsChartPoint>, nowMillis: Long): List<AnalyticsChartPoint> {
        val span = days ?: return points
        val from = nowMillis - span * 86_400_000L
        return points.filter { it.timestamp >= from }
    }
}

/** The personal records of an exercise; which ones are filled depends on its [ExerciseKind], the others are null. */
data class ExerciseRecords(
    val sessionCount: Int,
    val workingSetCount: Int,
    val firstTimestamp: Long?,
    val lastTimestamp: Long?,
    val heaviest: RecordSet?,
    val bestE1rm: RecordValue?,
    val bestVolume: RecordValue?,
    val mostRepsInSet: RecordSet?,
    val mostRepsInSession: RecordValue?,
    val longestHold: RecordSet?
) {
    /** The records each workout holds, by its session id: what the history marks on a workout's row. */
    val bySession: Map<Int, List<ExerciseRecordKind>> = buildMap<Int, MutableList<ExerciseRecordKind>> {
        fun mark(sessionId: Int?, kind: ExerciseRecordKind) {
            if (sessionId != null && sessionId != RecordValue.NO_SESSION) getOrPut(sessionId) { mutableListOf() }.add(kind)
        }
        mark(heaviest?.set?.sessionId, ExerciseRecordKind.HEAVIEST)
        mark(bestE1rm?.sessionId, ExerciseRecordKind.BEST_E1RM)
        mark(bestVolume?.sessionId, ExerciseRecordKind.BEST_VOLUME)
        mark(mostRepsInSet?.set?.sessionId, ExerciseRecordKind.MOST_REPS_IN_SET)
        mark(mostRepsInSession?.sessionId, ExerciseRecordKind.MOST_REPS_IN_SESSION)
        mark(longestHold?.set?.sessionId, ExerciseRecordKind.LONGEST_HOLD)
    }
}

/** Every finished performance of one exercise, its records and the points of its progress chart (weights in kg). */
data class ExerciseHistory(
    val kind: ExerciseKind,
    /** Newest first. */
    val performances: List<ExercisePerformance>,
    val records: ExerciseRecords,
    /** Best estimated 1RM of each session, oldest first; only for [ExerciseKind.STRENGTH]. */
    val chartPoints: List<AnalyticsChartPoint>
) {
    /**
     * One point per workout for the progress chart, oldest first, weights in kg. Deload workouts and workouts with nothing
     * to say for [metric] (only warm-ups, only sets in parts for the 1RM) give no point. Empty unless [ExerciseKind.STRENGTH].
     */
    fun progressPoints(metric: ProgressMetric): List<AnalyticsChartPoint> {
        if (kind != ExerciseKind.STRENGTH) return emptyList()
        if (metric == ProgressMetric.E1RM) return chartPoints
        val value: (ExercisePerformance) -> Float = if (metric == ProgressMetric.TOP_WEIGHT) { p -> p.topWeightKg } else { p -> p.volumeKg }
        return performances
            .filter { !it.isDeload && value(it) > 0f }
            .sortedWith(compareBy({ it.timestamp }, { it.sessionId }))
            .map { AnalyticsChartPoint(timestamp = it.timestamp, value = value(it), id = it.sessionId) }
    }

    /**
     * For each workout, by session id, how its headline figure ([ExercisePerformance.headline]) moved since the time
     * before in the same routine: heavier, lighter or the same. A workout with no earlier one in its routine, a deload
     * workout and one with no figure have no entry; deload workouts are never what a workout is compared with.
     */
    val trends: Map<Int, Trend> by lazy {
        val result = HashMap<Int, Trend>()
        val counted = performances.filter { !it.isDeload && it.headline(kind) > 0f }
        counted.forEachIndexed { index, performance ->
            // Newest first: the time before is further down the list
            val before = (index + 1 until counted.size).firstOrNull { counted[it].routine == performance.routine } ?: return@forEachIndexed
            val now = performance.headline(kind)
            val then = counted[before].headline(kind)
            result[performance.sessionId] = if (now > then) Trend.UP else if (now < then) Trend.DOWN else Trend.SAME
        }
        result
    }

    companion object {
        /** [rows] are the sets of the exercise, the newest workout first; within a workout they are put in the order done. */
        fun of(rows: List<ExerciseSetWithSession>): ExerciseHistory {
            val bySession = LinkedHashMap<Int, MutableList<ExerciseSetWithSession>>()
            rows.forEach { bySession.getOrPut(it.setLog.sessionId) { mutableListOf() }.add(it) }
            val performances = bySession.values.map { group ->
                val first = group.first()
                ExercisePerformance(
                    sessionId = first.setLog.sessionId,
                    timestamp = first.sessionTimestamp,
                    sessionNote = first.sessionNote,
                    planName = first.planName,
                    sets = group.map { it.setLog }.sortedWith(compareBy({ it.ordineEsercizio }, { it.numeroSerie })),
                    title = WorkoutTitle.of(first.sessionNote, first.planName, first.planIsSystem, hasStrength = true, hasCardio = false),
                    isDeload = first.sessionIsDeload,
                    // A name the user gave the workout does not take it out of its routine
                    routine = WorkoutTitle.of(null, first.planName, first.planIsSystem, hasStrength = true, hasCardio = false)
                )
            }
            val allSets = rows.map { it.setLog }
            val kind = ExerciseKind.of(allSets.filter { !it.isWarmup }.ifEmpty { allSets })
            // Deload workouts stay in the list but say nothing about records or progress
            val counted = performances.filter { !it.isDeload }
            return ExerciseHistory(kind, performances, recordsOf(kind, counted, performances), chartPointsOf(kind, counted))
        }

        private fun recordsOf(kind: ExerciseKind, performances: List<ExercisePerformance>, all: List<ExercisePerformance>): ExerciseRecords {
            val timestamps = all.map { it.timestamp }
            val strength = kind == ExerciseKind.STRENGTH
            return ExerciseRecords(
                sessionCount = performances.size,
                workingSetCount = performances.sumOf { it.workingSets.size },
                firstTimestamp = timestamps.minOrNull(),
                lastTimestamp = timestamps.maxOrNull(),
                heaviest = if (strength) {
                    performances.bestSet(
                        include = { it.durataSecondi == null && it.pesoSollevato > 0f },
                        order = compareBy({ it.set.pesoSollevato }, { it.set.repsEffettive }, { it.timestamp })
                    )
                } else null,
                bestE1rm = if (strength) performances.bestValue { it.bestE1rmKg } else null,
                bestVolume = if (strength) performances.bestValue { it.volumeKg } else null,
                mostRepsInSet = when (kind) {
                    ExerciseKind.BODYWEIGHT -> performances.bestSet(
                        include = { it.durataSecondi == null && it.repsEffettive > 0 },
                        order = compareBy({ it.set.repsEffettive }, { it.timestamp })
                    )
                    ExerciseKind.TIME_AND_REPS -> performances.bestSet(
                        include = { it.isTimeAndReps },
                        order = compareBy({ it.set.repsEffettive }, { it.timestamp })
                    )
                    else -> null
                },
                mostRepsInSession = if (kind == ExerciseKind.BODYWEIGHT) performances.bestValue { it.totalReps.toFloat() } else null,
                longestHold = if (kind == ExerciseKind.TIMED) {
                    performances.bestSet(
                        include = { it.durataSecondi != null },
                        order = compareBy({ it.set.durataSecondi }, { it.set.pesoSollevato }, { it.timestamp })
                    )
                } else null
            )
        }

        private fun chartPointsOf(kind: ExerciseKind, performances: List<ExercisePerformance>): List<AnalyticsChartPoint> =
            if (kind != ExerciseKind.STRENGTH) emptyList()
            else performances
                .filter { it.bestE1rmKg > 0f }
                .sortedWith(compareBy({ it.timestamp }, { it.sessionId }))
                .map { AnalyticsChartPoint(timestamp = it.timestamp, value = it.bestE1rmKg, id = it.sessionId) }

        /** The best working set that passes [include], the more recent one winning a tie of [order]. */
        private fun List<ExercisePerformance>.bestSet(include: (SetLogEntity) -> Boolean, order: Comparator<RecordSet>): RecordSet? =
            flatMap { performance -> performance.workingSets.filter(include).map { RecordSet(it, performance.timestamp) } }
                .maxWithOrNull(order)

        /** The session with the highest [score], when above zero; the more recent one wins a tie. */
        private fun List<ExercisePerformance>.bestValue(score: (ExercisePerformance) -> Float): RecordValue? =
            filter { score(it) > 0f }
                .maxWithOrNull(compareBy({ score(it) }, { it.timestamp }))
                ?.let { RecordValue(score(it), it.timestamp, it.sessionId) }
    }
}
