package com.emanuel5014.trainable.ui.components

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * The numbers behind the bottom hub of the workout screen, which the lifter can drag between two steps.
 *
 * "Expansion" is 1 when the hub is open and 0 when it is a thin strip; everything in between is the hub
 * following the finger. All the functions are plain math so they can be tested without a screen.
 */
object HubMotion {
    const val OPEN = 1f
    const val STRIP = 0f

    /** How much a locked hub (one that needs its inputs) gives under the finger, as a share of the travel. */
    const val LOCKED_GIVE = 0.06f

    /** How much of the finger's movement a locked hub follows. */
    const val LOCKED_RESISTANCE = 0.3f

    /**
     * How present an element of the hub is: 0 while the hub is at [from] or lower, 1 from [to] up, a straight
     * line in between. Elements that matter less get a higher window so they leave first when the hub shrinks.
     */
    fun window(expansion: Float, from: Float, to: Float): Float {
        if (to <= from) return if (expansion >= to) 1f else 0f
        return ((expansion - from) / (to - from)).coerceIn(0f, 1f)
    }

    /** The same as [window], leaving and arriving softly: the hub moves at an even pace and its parts ease on their own. */
    fun eased(expansion: Float, from: Float, to: Float): Float = window(expansion, from, to).let { it * it * (3f - 2f * it) }

    /** How long the hub takes from [from] to [to], in ms: a flick ([velocity], in travels per second) gets there sooner. */
    fun settleMillis(from: Float, to: Float, velocity: Float = 0f): Int {
        val calm = SETTLE_MILLIS * abs(to - from)
        val flicked = if (velocity * (to - from) > 0f) abs((to - from) / velocity) * 1000f else calm
        return minOf(calm, flicked).roundToInt().coerceAtLeast(SHORTEST_SETTLE_MILLIS)
    }

    private const val SETTLE_MILLIS = 560f
    private const val SHORTEST_SETTLE_MILLIS = 220

    /** The expansion after the finger moved by [dragDeltaPx] (positive is down, which shrinks the hub). */
    fun dragExpansion(current: Float, dragDeltaPx: Float, travelPx: Float, locked: Boolean): Float {
        if (travelPx <= 0f) return current
        val moved = -dragDeltaPx / travelPx
        return if (locked) {
            (current + moved * LOCKED_RESISTANCE).coerceIn(OPEN - LOCKED_GIVE, OPEN)
        } else {
            (current + moved).coerceIn(STRIP, OPEN)
        }
    }

    /**
     * The step the hub settles on when the finger lifts. A fast fling decides by its direction, a slow release by
     * whichever step is closer. A locked hub always goes back open.
     * [velocityPxPerSec] is positive when the finger was moving down.
     */
    fun releaseTarget(expansion: Float, velocityPxPerSec: Float, flingVelocityPxPerSec: Float, locked: Boolean): Float = when {
        locked -> OPEN
        abs(velocityPxPerSec) >= flingVelocityPxPerSec -> if (velocityPxPerSec < 0f) OPEN else STRIP
        expansion >= 0.5f -> OPEN
        else -> STRIP
    }

    /** How much of [LOCKED_GIVE] the lifter has to pull a locked hub down for letting go to close its editor. */
    const val LOCKED_DISMISS_SHARE = 0.6f

    /**
     * Whether letting go of a locked hub that was pulled down closes what it asks for (the editor of a set):
     * pulled far enough, or flicked down fast. [velocityPxPerSec] is positive when the finger was moving down.
     */
    fun lockedReleaseDismisses(expansion: Float, velocityPxPerSec: Float, flingVelocityPxPerSec: Float): Boolean =
        velocityPxPerSec >= flingVelocityPxPerSec || expansion <= OPEN - LOCKED_GIVE * LOCKED_DISMISS_SHARE

    /** The step chosen by tapping the pill: the other one, unless the hub is locked. */
    fun tapTarget(detent: Float, locked: Boolean): Float = when {
        locked -> detent
        detent >= 0.5f -> STRIP
        else -> OPEN
    }

    /** Where the hub rests: open while locked, otherwise at the step the lifter chose. */
    fun restingTarget(detent: Float, locked: Boolean): Float = if (locked) OPEN else detent

    /** How far the finger travels between the two steps, never less than [minPx] so a drag stays controllable. */
    fun travelPx(openPx: Int, stripPx: Int, minPx: Float): Float = (openPx - stripPx).toFloat().coerceAtLeast(minPx)
}
