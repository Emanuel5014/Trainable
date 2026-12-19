package com.emanuel5014.trainable.ui.redesign

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * The rows of a card while they are dragged: the list on screen, ahead of the saved one until the drop. [block] says
 * which rows move together with the one at an index (the exercises of a superset); on its own, just that row.
 */
@Stable
internal class RowOrder<T>(
    private val scope: CoroutineScope,
    saved: List<T>,
    private val idOf: (T) -> Int,
    private val block: (index: Int, items: List<T>) -> IntRange
) {
    val items = mutableStateListOf<T>().apply { addAll(saved) }

    /** The row under the finger, or still sliding into its place after the drop. */
    var draggedId by mutableStateOf<Int?>(null)
        private set
    var offset by mutableFloatStateOf(0f)
        private set

    /** The finger is up: the row is no longer lifted, but still on its way. */
    var settling by mutableStateOf(false)
        private set

    private val heights = mutableMapOf<Int, Int>()
    private var job: Job? = null

    val draggedRange: IntRange? get() = draggedId?.let { id -> indexOf(id).takeIf { it >= 0 }?.let { block(it, items) } }

    fun indexOf(id: Int) = items.indexOfFirst { idOf(it) == id }

    fun measured(id: Int, height: Int) {
        heights[id] = height
    }

    /** Takes the saved list, unless a row is in the user's hand. */
    fun sync(saved: List<T>) {
        if (draggedId != null) return
        items.clear()
        items.addAll(saved)
    }

    fun lift(id: Int) {
        job?.cancel()
        settling = false
        draggedId = id
        offset = 0f
    }

    /** Follows the finger; true when the block passed another one. */
    fun drag(by: Float): Boolean {
        offset += by
        val range = draggedRange ?: return false
        val other = when {
            offset > 0 && range.last < items.lastIndex -> block(range.last + 1, items)
            offset < 0 && range.first > 0 -> block(range.first - 1, items)
            else -> return false
        }
        val pitch = other.sumOf { heights[idOf(items[it])] ?: 0 }.toFloat()
        if (abs(offset) <= pitch / 2f) return false
        val down = offset > 0
        pass(range, other, down)
        offset += if (down) -pitch else pitch
        return true
    }

    fun drop() {
        settling = true
        job?.cancel()
        job = scope.launch {
            animate(offset, 0f, animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)) { at, _ -> offset = at }
            draggedId = null
            offset = 0f
            settling = false
        }
    }

    /** Moves the block of [id] past its neighbour without a drag (an arrow, a screen reader's action); false at the ends. */
    fun step(id: Int, down: Boolean): Boolean {
        val range = indexOf(id).takeIf { it >= 0 }?.let { block(it, items) } ?: return false
        if (if (down) range.last >= items.lastIndex else range.first <= 0) return false
        pass(range, block(if (down) range.last + 1 else range.first - 1, items), down)
        return true
    }

    private fun pass(range: IntRange, other: IntRange, down: Boolean) {
        val moving = range.map { items[it] }
        items.removeRange(range.first, range.last + 1)
        items.addAll(if (down) range.first + (other.last - other.first + 1) else other.first, moving)
    }
}

@Composable
internal fun <T> rememberRowOrder(
    saved: List<T>?,
    idOf: (T) -> Int,
    block: (index: Int, items: List<T>) -> IntRange = { index, _ -> index..index }
): RowOrder<T> {
    val scope = rememberCoroutineScope()
    // Full from the moment it is loaded: the sync comes a frame late, and the page would show itself empty
    val order = remember(saved != null) { RowOrder(scope, saved.orEmpty(), idOf, block) }
    LaunchedEffect(saved, order.draggedId == null) { if (saved != null) order.sync(saved) }
    return order
}
