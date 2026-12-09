package com.emanuel5014.trainable.domain.session

/**
 * How many sets an exercise of the routine shows when a running workout is opened again. The sets still to do have no
 * row of their own: they come from the routine, unless sets were removed during the workout, and then from the count
 * kept at that moment ([com.emanuel5014.trainable.data.local.entity.SessionSetCountEntity]).
 */
object SessionSetCounts {

    /**
     * The sets of a plain exercise: [target] (the routine's, or the count kept after a removal), never fewer than the
     * rows already written reach, so a set added and not yet done (written with the next number) stays too.
     */
    fun plainSets(target: Int, rowNumbers: List<Int>): Int =
        maxOf(target, rowNumbers.size, rowNumbers.maxOrNull() ?: 0)

    /** The planned sets of an advanced block still to show after its [logged] rows: [planned] at most, [kept] if set. */
    fun plannedLeftInBlock(planned: Int, kept: Int?, logged: Int): Int =
        ((kept ?: planned).coerceAtMost(planned) - logged).coerceAtLeast(0)

    /** Whether a block done to a total of reps still shows the set that collects the reps left. */
    fun totalBlockContinues(kept: Int?, logged: Int): Boolean = kept == null || kept > logged
}
