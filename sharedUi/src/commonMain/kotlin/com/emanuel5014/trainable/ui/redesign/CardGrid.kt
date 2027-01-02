package com.emanuel5014.trainable.ui.redesign

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.move_down
import com.emanuel5014.trainable.sharedui.resources.move_up
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/** One column of a [CardGrid], in px. */
internal data class GridColumn(val left: Int, val width: Int)

/** Where the cards of a [CardGrid] go, apart from the screen so that it can be tested. */
internal object CardGridMath {
    /** [count] columns of one width in [width]. */
    fun even(width: Int, count: Int, gap: Int): List<GridColumn> {
        val cell = ((width - gap * (count - 1)) / count).coerceAtLeast(0)
        return List(count) { GridColumn(it * (cell + gap), cell) }
    }

    /** The tops of cards [heights] tall: they go to the [columns] in turn, each right under the one before it in its column. */
    fun tops(heights: List<Int>, columns: Int, gap: Int): List<Int> {
        val next = IntArray(columns)
        return heights.mapIndexed { index, height ->
            val column = index % columns
            next[column].also { next[column] = it + height + gap }
        }
    }

    /** How much to scroll in a frame for a finger [at] a place between [top] and [bottom]: more the further it is past them, up to [most]. */
    fun scrollStep(at: Float, top: Float, bottom: Float, most: Float): Float = when {
        at < top -> ((at - top) / 6f).coerceAtLeast(-most)
        at > bottom -> ((at - bottom) / 6f).coerceAtMost(most)
        else -> 0f
    }
}

/** What is going on in a [CardGrid], for the page it is in. */
@Stable
internal class CardGridState<T : Any> {
    internal val drag = GridDrag<T>()

    /** Whether a card is in the hand. */
    val isDragging: Boolean get() = drag.held != null

    /** How far down the grid [card] starts, in px; null when it is not there. */
    fun topOf(card: T): Int? = drag.places[card]?.top?.toInt()
}

/** The page a [CardGrid] scrolls with: a card held near its [top] or its [bottom] scrolls it. */
@Stable
internal class GridPage(val scroll: ScrollState, val top: Dp, val bottom: Dp, val area: () -> LayoutCoordinates?)

/**
 * Cards in columns, each as tall as it needs. Held a moment, a card lifts and follows the finger; the others make room
 * where it passes, and where it is let go it stays ([onMove]). The order shown is the one let go until the saved one
 * comes back, so the cards never jump back for a moment. With a screen reader, Move up / Move down do the same.
 */
@Composable
internal fun <T : Any> CardGrid(
    cards: List<T>,
    onMove: (List<T>) -> Unit,
    modifier: Modifier = Modifier,
    state: CardGridState<T> = remember { CardGridState() },
    /** The columns in the width the grid has: two of one width, unless said otherwise. */
    columns: Density.(width: Int) -> List<GridColumn> = { CardGridMath.even(it, 2, 12.dp.roundToPx()) },
    gap: Dp = 12.dp,
    page: GridPage? = null,
    hapticEnabled: Boolean = true,
    /** What takes the first place and keeps it. */
    first: (@Composable () -> Unit)? = null,
    card: @Composable (T, Modifier) -> Unit
) {
    val feedback = LocalHapticFeedback.current
    val ticks by rememberUpdatedState(hapticEnabled)
    val haptic: (HapticFeedbackType) -> Unit = { if (ticks) feedback.performHapticFeedback(it) }
    val drag = state.drag
    var letGo by remember { mutableStateOf<List<T>?>(null) }
    LaunchedEffect(cards) { letGo = null }
    val shown = when {
        drag.held != null -> drag.order
        else -> letGo?.takeIf { it.toSet() == cards.toSet() } ?: cards
    }
    // A finger's gesture outlives many compositions: it reads what is there now, not what was when it began
    val shownNow by rememberUpdatedState(shown)
    val cardsNow by rememberUpdatedState(cards)
    val move by rememberUpdatedState(onMove)
    val save: (List<T>) -> Unit = { order ->
        if (order != cardsNow) {
            letGo = order
            move(order)
        }
    }
    val up = stringResource(Res.string.move_up)
    val down = stringResource(Res.string.move_down)

    var area by remember { mutableStateOf<LayoutCoordinates?>(null) }
    if (page != null) {
        val density = LocalDensity.current
        LaunchedEffect(drag.held, page) {
            if (drag.held == null) return@LaunchedEffect
            val step = with(density) { 12.dp.toPx() }
            while (true) {
                withFrameNanos { }
                val view = page.area()?.takeIf { it.isAttached } ?: continue
                val grid = area?.takeIf { it.isAttached } ?: continue
                val at = view.localPositionOf(grid, drag.point).y
                val over = with(density) { CardGridMath.scrollStep(at, page.top.toPx(), view.size.height - page.bottom.toPx(), step) }
                // Only once the finger has moved: a card held where it is must not take the page with it
                if (over == 0f || !drag.moved) continue
                if (drag.follow(Offset(0f, page.scroll.dispatchRawDelta(over)))) haptic(HapticFeedbackType.SegmentTick)
            }
        }
    }

    Layout(
        modifier = modifier.onGloballyPositioned { area = it },
        content = {
            if (first != null) Box { first() }
            shown.forEachIndexed { index, item ->
                key(item) {
                    val held = drag.held == item
                    val lift by animateFloatAsState(if (held) 1f else 0f, tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth), label = "lift")
                    // Let go, it glides from under the finger to its place
                    val settle = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
                    val scope = rememberCoroutineScope()
                    card(
                        item,
                        Modifier
                            .zIndex(if (held || lift > 0f) 1f else 0f)
                            .glidesToPlace(index, enabled = !held, along = drag.held != null)
                            .graphicsLayer {
                                val now = if (held) drag.offset(item) else settle.value
                                translationX = now.x
                                translationY = now.y
                                scaleX = 1f + 0.04f * lift
                                scaleY = scaleX
                                // Lifted off the others, so that two cards of one colour never read as one
                                if (lift > 0f) {
                                    shape = RoundedCornerShape(Redesign.CardRadius)
                                    shadowElevation = 14.dp.toPx() * lift
                                }
                            }
                            .pointerInput(item) {
                                awaitEachGesture {
                                    val first = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                    // Held still: a finger that moves first scrolls the page or picks a bar, as before
                                    val stillHeld = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                                        while (true) {
                                            val event = awaitPointerEvent(PointerEventPass.Initial)
                                            val change = event.changes.firstOrNull { it.id == first.id } ?: return@withTimeoutOrNull false
                                            if (!change.pressed || change.isConsumed) return@withTimeoutOrNull false
                                            if ((change.position - first.position).getDistance() > viewConfiguration.touchSlop) {
                                                return@withTimeoutOrNull false
                                            }
                                        }
                                        @Suppress("UNREACHABLE_CODE") false
                                    } == null
                                    if (!stillHeld || drag.held != null) return@awaitEachGesture
                                    drag.lift(item, shownNow, first.position)
                                    haptic(HapticFeedbackType.LongPress)
                                    try {
                                        while (true) {
                                            val event = awaitPointerEvent(PointerEventPass.Initial)
                                            val change = event.changes.firstOrNull { it.id == first.id } ?: break
                                            // Taken here, before the bars, the page and the tabs see it
                                            val step = change.positionChange()
                                            event.changes.forEach { it.consume() }
                                            if (!change.pressed) break
                                            if (drag.follow(step)) haptic(HapticFeedbackType.SegmentTick)
                                        }
                                    } finally {
                                        val from = drag.offset(item)
                                        save(drag.drop())
                                        scope.launch {
                                            settle.snapTo(from)
                                            settle.animateTo(Offset.Zero, tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth))
                                        }
                                    }
                                }
                            }
                            .semantics {
                                customActions = listOfNotNull(
                                    if (index > 0) CustomAccessibilityAction(up) {
                                        save(shown.toMutableList().apply { add(index - 1, removeAt(index)) }); true
                                    } else null,
                                    if (index < shown.lastIndex) CustomAccessibilityAction(down) {
                                        save(shown.toMutableList().apply { add(index + 1, removeAt(index)) }); true
                                    } else null
                                )
                            }
                    )
                }
            }
        }
    ) { measurables, constraints ->
        val between = gap.roundToPx()
        val cells = columns(constraints.maxWidth)
        val placeables = measurables.mapIndexed { index, measurable -> measurable.measure(Constraints.fixedWidth(cells[index % cells.size].width)) }
        val tops = CardGridMath.tops(placeables.map { it.height }, cells.size, between)
        val fixed = if (first != null) 1 else 0
        drag.lay(
            shown,
            placeables.indices.drop(fixed).map { index ->
                Rect(
                    Offset(cells[index % cells.size].left.toFloat(), tops[index].toFloat()),
                    Size(placeables[index].width.toFloat(), placeables[index].height.toFloat())
                )
            }
        )
        layout(constraints.maxWidth, placeables.indices.maxOfOrNull { tops[it] + placeables[it].height } ?: 0) {
            placeables.forEachIndexed { index, placeable -> placeable.place(cells[index % cells.size].left, tops[index]) }
        }
    }
}

/** The card in the hand: where it was taken, how far the finger has gone, and the order it makes. */
internal class GridDrag<T : Any> {
    var held by mutableStateOf<T?>(null)
        private set
    val order = mutableStateListOf<T>()

    /** Where the held card was when it was taken, where in it the finger is, and how far that has gone since. */
    private var start = Offset.Zero
    private var grab = Offset.Zero
    private var finger by mutableStateOf(Offset.Zero)
    var moved = false
        private set

    /** The places of the grid, in order, as last laid out (before the cards are drawn, so in step with [order]). */
    private var slots: List<Rect> = emptyList()
    var places: Map<T, Rect> = emptyMap()
        private set

    /** Where the finger is in the grid. */
    val point: Offset get() = start + grab + finger

    fun lay(cards: List<T>, slots: List<Rect>) {
        this.slots = slots
        places = cards.zip(slots).toMap()
    }

    /** How far [card] is drawn from the place it has in the grid now, to be under the finger. */
    fun offset(card: T): Offset {
        val place = slots.getOrNull(order.indexOf(card))?.topLeft ?: return Offset.Zero
        return start + finger - place
    }

    fun lift(card: T, shown: List<T>, at: Offset) {
        val now = shown.toList()
        order.clear()
        order.addAll(now)
        start = slots.getOrNull(order.indexOf(card))?.topLeft ?: Offset.Zero
        grab = at
        finger = Offset.Zero
        moved = false
        held = card
    }

    /** The finger moved by [step]; true when the card has taken another place. */
    fun follow(step: Offset): Boolean {
        val card = held ?: return false
        finger += step
        if (step != Offset.Zero) moved = true
        val from = order.indexOf(card)
        val size = slots.getOrNull(from)?.size ?: return false
        val center = start + finger + Offset(size.width / 2f, size.height / 2f)
        val to = slots.indices.minByOrNull { (slots[it].center - center).getDistanceSquared() } ?: return false
        if (to == from) return false
        order.add(to, order.removeAt(from))
        return true
    }

    /** The order as the finger leaves it. */
    fun drop(): List<T> {
        val left = order.toList()
        held = null
        return left
    }
}

/**
 * A card of the grid slides to its new place when its [index] changes, instead of jumping there; and [along] with the one
 * in the hand, which moves the cards after it also when they keep their turn.
 */
@Composable
private fun Modifier.glidesToPlace(index: Int, enabled: Boolean, along: Boolean): Modifier {
    val move = remember { GridMove() }
    val scope = rememberCoroutineScope()
    return this
        .onPlaced {
            val place = it.positionInParent()
            val was = move.place
            if (enabled && move.index >= 0 && (along || move.index != index) && was != null && was != place) {
                val from = move.shift.value + (was - place)
                move.job?.cancel()
                move.job = scope.launch {
                    move.shift.snapTo(from)
                    move.shift.animateTo(Offset.Zero, tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth))
                }
            }
            move.index = index
            move.place = place
        }
        .graphicsLayer {
            translationX += move.shift.value.x
            translationY += move.shift.value.y
        }
}

private class GridMove {
    val shift = Animatable(Offset.Zero, Offset.VectorConverter)
    var index = -1
    var place: Offset? = null
    var job: Job? = null
}
