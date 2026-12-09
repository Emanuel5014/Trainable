package com.emanuel5014.trainable.data.local.relation

/**
 * When an exercise was last done in a finished workout that was not a deload: a working set of a strength exercise, or a
 * completed set of a cardio one. The quick workout picker lists the most recent on top and shows "4 days ago" under each.
 */
data class ExerciseLastDone(
    val exerciseId: Int,
    val timestamp: Long
)
