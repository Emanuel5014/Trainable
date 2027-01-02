package com.emanuel5014.trainable.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * How many sets an exercise of the routine is left with in a running workout after one of its sets was removed. The
 * sets still to do have no row, so without this a workout opened again would give back every set the routine
 * prescribes. One row per plan exercise, or per block of it for an advanced exercise ([PLAIN] otherwise).
 *
 * An exercise that is in the workout more than once has one more row ([ORDER]): not a count, but the execution order its
 * rows are written with, which tells them from the rows of the other one.
 */
@Entity(
    tableName = "session_set_counts",
    primaryKeys = ["session_id", "plan_exercise_id", "block_index"],
    foreignKeys = [
        ForeignKey(
            entity = WorkoutSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["session_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("session_id")]
)
data class SessionSetCountEntity(
    @ColumnInfo(name = "session_id")
    val sessionId: Int,
    /** The exercise of the routine; a swapped-in or added exercise has a row for each of its sets instead. */
    @ColumnInfo(name = "plan_exercise_id")
    val planExerciseId: Int,
    /** The block of an advanced exercise, [PLAIN] for the sets of a plain one. */
    @ColumnInfo(name = "block_index")
    val blockIndex: Int = PLAIN,
    @ColumnInfo(name = "set_count")
    val setCount: Int
) {
    companion object {
        const val PLAIN = -1

        /** The [setCount] is the execution order of the exercise's rows. Older versions of the app ignore it. */
        const val ORDER = -2
    }
}
