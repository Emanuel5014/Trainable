package com.emanuel5014.trainable.ui.screens.workout

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import com.emanuel5014.trainable.ui.redesign.RedesignMotion

/**
 * How an exercise takes the place of another: the old one is gone at once, the name of the new one slides in from where
 * it peeked beside the old name, and the rest comes in from the side of the screen, a part just after the other.
 */
@Stable
internal class PageTurn {
    /** Where the page is under the finger that swipes it, in px. */
    var drag by mutableFloatStateOf(0f)
    /** The size of the page, in px. */
    var width = 0
    /** How far the name that peeks is from the start of the one shown; null when none does. Set by the name itself. */
    var peekAt: Float? = null

    var page = -1
        private set
    private var clock by mutableFloatStateOf(TOTAL)
    private var way = 1
    private var carried = 0f
    private var cameFrom: Float? = null
    private var neighbour = false

    /** The exercise now shown. Called while composing, so its first frame is already where it starts from. */
    fun show(index: Int, still: Boolean) {
        if (index == page) return
        if (page >= 0) {
            way = if (index > page) 1 else -1
            neighbour = index - page == way
            cameFrom = peekAt
            carried = drag
            clock = if (still) TOTAL else 0f
        }
        peekAt = null
        drag = 0f
        page = index
    }

    /** Whether an exercise has already taken the place of another. */
    val turned: Boolean get() = clock < TOTAL

    suspend fun run() {
        if (clock < TOTAL) animate(clock, TOTAL, animationSpec = tween((TOTAL - clock).toInt(), easing = LinearEasing)) { value, _ -> clock = value }
    }

    /** What is still to go of the part that starts [part] steps after the first, from 1 to 0. */
    private fun left(part: Int) = 1f - RedesignMotion.Enter.transform(((clock - part * STEP) / RedesignMotion.PAGE).coerceIn(0f, 1f))

    fun offset(part: Int): Float = left(part) * (way * width + carried)

    fun nameOffset(): Float {
        val step = (if (way > 0) cameFrom else peekAt).takeIf { neighbour } ?: width.toFloat()
        return left(0) * (way * step + carried)
    }

    /** How much the name is still the one that peeked, and the one that peeks still the name: they trade their inks. */
    fun nameInk(): Float = if (way > 0 && neighbour && cameFrom != null) left(0) else 0f
    fun peekInk(): Float = if (way < 0 && neighbour) left(0) else 0f

    private companion object {
        const val STEP = 35f
        const val TOTAL = RedesignMotion.PAGE + 2 * STEP
    }
}

internal val LocalPageTurn = staticCompositionLocalOf<PageTurn?> { null }

/** A part of the page of an exercise, which comes in [part] steps after the first one. */
@Composable
internal fun Modifier.turning(part: Int): Modifier {
    val turn = LocalPageTurn.current ?: return this
    return graphicsLayer { translationX = turn.offset(part) }
}
