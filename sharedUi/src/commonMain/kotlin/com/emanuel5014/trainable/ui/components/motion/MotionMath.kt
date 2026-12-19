package com.emanuel5014.trainable.ui.components.motion

import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * The numbers behind the motion of the workout screen. Plain math, so it can be tested without a screen.
 */

/** How a row of a number wheel shrinks and fades the further it is from the middle. */
object WheelLens {
    // At the middle, one row away, two, and from three on
    private val scales = floatArrayOf(1f, 0.75f, 0.6f, 0.6f)
    private val alphas = floatArrayOf(1f, 0.55f, 0.28f, 0.12f)

    /** Scale of a row [distance] rows away from the middle (the side does not matter). */
    fun scale(distance: Float): Float = between(scales, distance)

    /** Opacity of a row [distance] rows away from the middle. */
    fun alpha(distance: Float): Float = between(alphas, distance)

    private fun between(steps: FloatArray, distance: Float): Float {
        val at = min(abs(distance), steps.lastIndex.toFloat())
        val i = min(at.toInt(), steps.lastIndex - 1)
        return steps[i] + (steps[i + 1] - steps[i]) * (at - i)
    }
}

/** How a number wheel runs on when the finger lifts. */
object WheelTurn {
    /** How far past its first and its last row it can be pulled, in rows. */
    const val GIVE = 0.4f

    /** The row it stops on, let go [at] while the finger pulled the rows at [velocity] rows a second (positive is down, to the rows before). */
    fun landing(at: Float, velocity: Float, last: Int): Int = (at - velocity * 0.22f).roundToInt().coerceIn(0, last.coerceAtLeast(0))

    /** How long it takes to run over [rows]. */
    fun millis(rows: Float): Int = min(620f, 260f + abs(rows) * 53f).roundToInt()
}

/** A pressed button of the workout tightens its corners and shrinks a little. */
object PressMorph {
    const val PRESSED_CORNER_DP = 10f
    const val PRESSED_SCALE = 0.96f

    /** Corner radius while [pressed] (0 at rest, 1 fully pressed) of a button whose corners are [restDp] at rest. */
    fun cornerDp(restDp: Float, pressed: Float): Float = restDp + (PRESSED_CORNER_DP - restDp) * pressed.coerceIn(0f, 1f)

    fun scale(pressed: Float): Float = 1f + (PRESSED_SCALE - 1f) * pressed.coerceIn(0f, 1f)
}
