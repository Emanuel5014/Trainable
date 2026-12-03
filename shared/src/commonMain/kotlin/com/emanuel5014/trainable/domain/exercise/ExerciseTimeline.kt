package com.emanuel5014.trainable.domain.exercise

import com.emanuel5014.trainable.data.local.entity.SetLogEntity
import com.emanuel5014.trainable.data.local.entity.SetLogKind
import com.emanuel5014.trainable.data.local.entity.kind
import com.emanuel5014.trainable.domain.session.WorkoutTitle
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/**
 * A finished workout of one exercise, as the exercise's history lists it: lifting ([ExercisePerformance]) or cardio
 * ([CardioPerformance]).
 */
interface ExerciseWorkout {
    val sessionId: Int
    val timestamp: Long

    /** What the workout is called: the name the user gave it, else its routine's. */
    val title: WorkoutTitle

    /** The routine the workout was of, whatever the user called the workout; one with no routine is a quick or cardio one. */
    val routine: WorkoutTitle
    val isDeload: Boolean

    /** A set of the exercise has a note. */
    val hasNotes: Boolean
}

/** What the history of an exercise is narrowed to; everything off shows every workout. */
data class TimelineFilter(
    val routine: WorkoutTitle? = null,
    val recordsOnly: Boolean = false,
    val notesOnly: Boolean = false
) {
    val isOn: Boolean get() = routine != null || recordsOnly || notesOnly
}

/** The workouts of one month of an exercise's history, in the order given (newest first). */
data class TimelineMonth<T : ExerciseWorkout>(val year: Int, val month: Int, val workouts: List<T>)

/**
 * Consecutive working sets on the same load, as one item of a workout's one-line summary: "67,5 ×4·4·4·4". [values] are
 * the reps of each set, or the seconds held when [inSeconds]. [intervalSeconds] is the interval of Time & Reps sets, which
 * have no load ("45s ×20·18").
 */
data class SetRun(val weightKg: Float, val intervalSeconds: Int?, val inSeconds: Boolean, val values: List<Int>)

/** The history of an exercise as a list to browse: by month, narrowed by routine, to the records or to the workouts with notes. */
object ExerciseTimeline {

    /** The routines [workouts] were of, the one done most first; a tie keeps the one done most recently first. */
    fun routines(workouts: List<ExerciseWorkout>): List<WorkoutTitle> {
        val counts = LinkedHashMap<WorkoutTitle, Int>()
        workouts.forEach { counts[it.routine] = (counts[it.routine] ?: 0) + 1 }
        // sortedByDescending is stable: equal counts stay in the order met, newest first
        return counts.entries.sortedByDescending { it.value }.map { it.key }
    }

    /** [workouts] as [filter] narrows them; [recordSessions] are the workouts that hold a record. */
    fun <T : ExerciseWorkout> filter(workouts: List<T>, filter: TimelineFilter, recordSessions: Set<Int>): List<T> =
        if (!filter.isOn) workouts
        else workouts.filter {
            (filter.routine == null || it.routine == filter.routine) &&
                (!filter.recordsOnly || it.sessionId in recordSessions) &&
                (!filter.notesOnly || it.hasNotes)
        }

    /** Keeps the order given; a new month starts whenever the year or the month of the local date changes. */
    fun <T : ExerciseWorkout> months(workouts: List<T>, timeZone: TimeZone): List<TimelineMonth<T>> {
        val groups = mutableListOf<Pair<Pair<Int, Int>, MutableList<T>>>()
        for (workout in workouts) {
            val date = Instant.fromEpochMilliseconds(workout.timestamp).toLocalDateTime(timeZone)
            val key = date.year to date.month.ordinal + 1
            if (groups.lastOrNull()?.first == key) groups.last().second.add(workout) else groups.add(key to mutableListOf(workout))
        }
        return groups.map { (key, list) -> TimelineMonth(key.first, key.second, list) }
    }

    /**
     * The working sets of [sets] (in the order done) as runs on the same load. Warm-ups are left out, as in every figure of
     * the workout; when there are only warm-ups they are what is shown.
     */
    fun setRuns(sets: List<SetLogEntity>): List<SetRun> {
        val shown = sets.filter { !it.isWarmup }.ifEmpty { sets }
        val runs = mutableListOf<SetRun>()
        for (set in shown) {
            val kind = set.kind
            val weight = if (kind == SetLogKind.TIME_AND_REPS) 0f else set.pesoSollevato
            val interval = if (kind == SetLogKind.TIME_AND_REPS) set.durataSecondi ?: 0 else null
            val inSeconds = kind == SetLogKind.TIME_AND_WEIGHT
            val value = if (inSeconds) set.durataSecondi ?: 0 else set.repsEffettive
            val last = runs.lastOrNull()
            if (last != null && last.weightKg == weight && last.intervalSeconds == interval && last.inSeconds == inSeconds) {
                runs[runs.lastIndex] = last.copy(values = last.values + value)
            } else {
                runs.add(SetRun(weight, interval, inSeconds, listOf(value)))
            }
        }
        return runs
    }
}
