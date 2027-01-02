package com.emanuel5014.trainable.ui.redesign

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing

/**
 * The motion of the redesign: pages and presses move in [PAGE] ms, what opens takes [OPEN] and closes in [CLOSE],
 * what is alive breathes every [BREATH]. A sheet takes [BACK] to become the bar's button again.
 */
object RedesignMotion {
    const val PAGE = 600
    const val OPEN = 220
    const val CLOSE = 180
    const val BACK = 340
    const val BREATH = 2800

    /** What moves from a place to another. */
    val Smooth = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)

    /** What comes in: the elements of a section, the title. */
    val Enter = CubicBezierEasing(0.12f, 0.86f, 0.22f, 1f)

    /** What goes away with the page it is on. */
    val Leave = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)

    /** Colours, fades and the press itself. */
    val Fade = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    /** Windows: menus, sheets, dialogs, previews and their veils. */
    val Open = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)
    val Close = CubicBezierEasing(0.4f, 0f, 1f, 1f)

    /** A sheet that closes into its button: it lets go gently and lands slowly. */
    val Back = CubicBezierEasing(0.3f, 0f, 0.1f, 1f)

    /** Material's springs over a fixed time, as the design plays them. */
    private val MaterialSpatial = sampled(
        0f, 0.06f, 0.194f, 0.354f, 0.511f, 0.648f, 0.761f, 0.848f, 0.912f, 0.956f, 0.984f, 1.002f, 1.011f, 1.015f, 1.015f,
        1.014f, 1.011f, 1.009f, 1.007f, 1.005f, 1.003f, 1.002f, 1.001f, 1.001f, 1f, 1f, 1f, 1f, 1f
    )
    private val MaterialBouncy = sampled(
        0f, 0.103f, 0.327f, 0.576f, 0.791f, 0.947f, 1.042f, 1.086f, 1.094f, 1.081f, 1.058f, 1.035f, 1.016f, 1.003f, 0.995f,
        0.991f, 0.991f, 0.993f, 0.995f, 0.997f, 0.999f, 1f, 1.001f, 1.001f, 1.001f, 1.001f, 1f, 1f, 1f
    )

    /** Bars, arcs and places. */
    fun spatial(material: Boolean): Easing = if (material) MaterialSpatial else Smooth

    /** Shapes and sizes: they go a little past their end in Material, never in Ritmo. */
    fun bouncy(material: Boolean): Easing = if (material) MaterialBouncy else Smooth

    private fun sampled(vararg points: Float) = Easing { fraction ->
        val at = fraction.coerceIn(0f, 1f) * (points.size - 1)
        val i = at.toInt().coerceAtMost(points.size - 2)
        points[i] + (points[i + 1] - points[i]) * (at - i)
    }
}
