package com.emanuel5014.trainable.ui.screens.dashboard

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.emanuel5014.trainable.data.model.HomeWidget
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.move_down
import com.emanuel5014.trainable.sharedui.resources.move_up

private const val COLUMNS = 2

/**
 * The Dashboard's widgets, two to a row. Held a moment, a widget lifts and follows the finger; the others make room
 * where it passes, and where it is let go it stays ([onMove]). The order shown is the one let go until the saved one
 * comes back, so the widgets never jump back for a moment. With a screen reader, Move up / Move down do the same.
 */
@Composable
internal fun WidgetGrid(
    widgets: List<HomeWidget>,
    onMove: (List<HomeWidget>) -> Unit,
    card: @Composable (HomeWidget, Modifier) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val drag = remember { WidgetDrag() }
    var letGo by remember { mutableStateOf<List<HomeWidget>?>(null) }
    LaunchedEffect(widgets) { letGo = null }
    val shown = when {
        drag.held != null -> drag.order
        else -> letGo?.takeIf { it.toSet() == widgets.toSet() } ?: widgets
    }
    val move by rememberUpdatedState(onMove)
    val save: (List<HomeWidget>) -> Unit = { order ->
        if (order != widgets) {
            letGo = order
            move(order)
        }
    }
    val up = stringResource(Res.string.move_up)
    val down = stringResource(Res.string.move_down)

    Layout(
        content = {
            shown.forEachIndexed { index, widget ->
                key(widget) {
                    val held = drag.held == widget
                    val lift by animateFloatAsState(if (held) 1f else 0f, tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth), label = "lift")
                    // Let go, it glides from under the finger to its place
                    val settle = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
                    val scope = rememberCoroutineScope()
                    card(
                        widget,
                        Modifier
                            .zIndex(if (held || lift > 0f) 1f else 0f)
                            .glidesToPlace(index, enabled = !held)
                            .graphicsLayer {
                                val now = if (held) drag.offset(widget) else settle.value
                                translationX = now.x
                                translationY = now.y
                                scaleX = 1f + 0.04f * lift
                                scaleY = scaleX
                                // Lifted off the others, so that two widgets of one colour never read as one
                                if (lift > 0f) {
                                    shape = RoundedCornerShape(Redesign.CardRadius)
                                    shadowElevation = 14.dp.toPx() * lift
                                }
                            }
                            .pointerInput(widget) {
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
                                    drag.lift(widget, shown)
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    try {
                                        while (true) {
                                            val event = awaitPointerEvent(PointerEventPass.Initial)
                                            val change = event.changes.firstOrNull { it.id == first.id } ?: break
                                            // Taken here, before the bars, the page and the tabs see it
                                            val step = change.positionChange()
                                            event.changes.forEach { it.consume() }
                                            if (!change.pressed) break
                                            if (drag.follow(step)) haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                        }
                                    } finally {
                                        val from = drag.offset(widget)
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
        val gap = 12.dp.roundToPx()
        val width = constraints.maxWidth
        val cell = ((width - gap * (COLUMNS - 1)) / COLUMNS).coerceAtLeast(0)
        val placeables = measurables.map { it.measure(Constraints.fixedWidth(cell)) }
        val rows = placeables.chunked(COLUMNS)
        val tops = rows.runningFold(0) { top, row -> top + (row.maxOf { it.height }) + gap }
        val height = if (rows.isEmpty()) 0 else tops[rows.size] - gap
        drag.slots = placeables.mapIndexed { index, placeable ->
            val left = (index % COLUMNS) * (cell + gap)
            Rect(Offset(left.toFloat(), tops[index / COLUMNS].toFloat()), Size(cell.toFloat(), placeable.height.toFloat()))
        }
        layout(width, height) {
            placeables.forEachIndexed { index, placeable ->
                placeable.place(drag.slots[index].left.toInt(), drag.slots[index].top.toInt())
            }
        }
    }
}

/** The widget in the hand: where it was taken, how far the finger has gone, and the order it makes. */
private class WidgetDrag {
    var held by mutableStateOf<HomeWidget?>(null)
        private set
    val order = mutableStateListOf<HomeWidget>()

    /** Where the held widget was when it was taken, and how far the finger has taken it since. */
    private var start = Offset.Zero
    private var finger by mutableStateOf(Offset.Zero)

    /** The places of the grid, in order, as last laid out (before the widgets are drawn, so in step with [order]). */
    var slots: List<Rect> = emptyList()

    /** How far [widget] is drawn from the place it has in the grid now, to be under the finger. */
    fun offset(widget: HomeWidget): Offset {
        val place = slots.getOrNull(order.indexOf(widget))?.topLeft ?: return Offset.Zero
        return start + finger - place
    }

    fun lift(widget: HomeWidget, shown: List<HomeWidget>) {
        order.clear()
        order.addAll(shown)
        val index = order.indexOf(widget)
        start = slots.getOrNull(index)?.topLeft ?: Offset.Zero
        finger = Offset.Zero
        held = widget
    }

    /** The finger moved by [step]; true when the widget has taken another place. */
    fun follow(step: Offset): Boolean {
        val widget = held ?: return false
        finger += step
        val from = order.indexOf(widget)
        val size = slots.getOrNull(from)?.size ?: return false
        val center = start + finger + Offset(size.width / 2f, size.height / 2f)
        val to = slots.indices.minByOrNull { (slots[it].center - center).getDistanceSquared() } ?: return false
        if (to == from) return false
        order.add(to, order.removeAt(from))
        return true
    }

    /** The order as the finger leaves it. */
    fun drop(): List<HomeWidget> {
        val left = order.toList()
        held = null
        return left
    }
}

/** A widget of the grid slides to its new place when its [index] changes, instead of jumping there. */
@Composable
private fun Modifier.glidesToPlace(index: Int, enabled: Boolean): Modifier {
    val move = remember { GridMove() }
    val scope = rememberCoroutineScope()
    return this
        .onPlaced {
            val place = it.positionInParent()
            val was = move.place
            if (enabled && move.index >= 0 && move.index != index && was != null && was != place) {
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
