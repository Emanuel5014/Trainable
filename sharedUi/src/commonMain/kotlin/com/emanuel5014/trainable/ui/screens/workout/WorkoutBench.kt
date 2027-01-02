package com.emanuel5014.trainable.ui.screens.workout

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import com.emanuel5014.trainable.ui.components.LargeRestRing
import com.emanuel5014.trainable.ui.redesign.Fold
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.pageSides
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import kotlin.math.roundToInt

/*
 * The workout on a phone that stands half open on a bench: what is looked at is on the half that stands, over the fold,
 * and what is touched on the one that lies, under it.
 */

/** From how wide the window is for the rest to be beside the sets; in a narrower one (a phone that folds in two) it is over them. */
private val RestBeside = 560.dp

/** The room of the rest beside the sets and over them, and how large its ring is there. */
private val RestWidth = 252.dp
private val RestHeight = 148.dp
private val LargestRing = 232.dp
private val SmallestRing = 96.dp

/** Between the fold and the panel under it. */
private val FoldGap = 12.dp
private val FoldFade = 28.dp

/** How much of the rest is there, beside or over the sets, which move over for it. */
@Stable
internal class BenchRestRoom(val beside: Boolean, val from: Dp, private val shown: State<Float>) {
    val presence: Float get() = shown.value

    /** What the sets have left, their own sides included. */
    fun room(): Modifier = Modifier.layout { measurable, constraints ->
        val taken = ((if (beside) RestWidth else RestHeight).toPx() * presence).roundToInt()
        val x = if (beside) taken else 0
        val y = if (beside) 0 else taken
        val sets = measurable.measure(constraints.copy(
            minWidth = 0, minHeight = 0, maxWidth = (constraints.maxWidth - x).coerceAtLeast(0), maxHeight = (constraints.maxHeight - y).coerceAtLeast(0)
        ))
        layout(constraints.maxWidth, constraints.maxHeight) { sets.placeRelative(x, y) }
    }
}

/** On the name and the tools of the exercise: over the sets the rest takes their place too, and leaves the set to do next whole. */
internal fun Modifier.givesWayTo(rest: BenchRestRoom): Modifier = if (rest.beside) this else clipToBounds().layout { measurable, constraints ->
    val header = measurable.measure(constraints)
    layout(header.width, (header.height * (1f - rest.presence)).roundToInt()) { header.place(0, 0) }
}.graphicsLayer { alpha = 1f - rest.presence }

@Composable
internal fun rememberBenchRest(bench: Fold?, resting: Boolean): BenchRestRoom {
    val shown = animateFloatAsState(if (bench != null && resting) 1f else 0f, tween(RedesignMotion.PAGE, easing = RedesignMotion.Smooth), label = "benchRest")
    val beside = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() } >= RestBeside
    val from = pageSides().calculateStartPadding(LocalLayoutDirection.current)
    return remember(beside, from) { BenchRestRoom(beside, from, shown) }
}

/** Ends at the fold. */
@Composable
internal fun Modifier.over(bench: Fold): Modifier {
    val window = LocalWindowInfo.current.containerSize.height
    return padding(bottom = with(LocalDensity.current) { (window - bench.from).coerceAtLeast(0f).toDp() })
}

/** What runs on under the fold fades before it. */
internal fun Modifier.fadesAtTheFold(): Modifier = graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
    drawContent()
    val from = size.height - FoldFade.toPx()
    drawRect(
        Brush.verticalGradient(listOf(Color.Black, Color.Transparent), startY = from, endY = size.height),
        topLeft = Offset(0f, from), size = Size(size.width, size.height - from), blendMode = BlendMode.DstIn
    )
}

/** The time left of the rest, large on the half that stands; [place] is that of the page. */
@Composable
internal fun BenchRest(bench: Fold, room: BenchRestRoom, state: WorkoutState, place: Modifier) {
    // As it was, while it goes
    val last = remember { intArrayOf(0, 0) }
    if (state.remainingRestSeconds > 0) {
        last[0] = state.remainingRestSeconds
        last[1] = state.totalRestSeconds
    }
    if (room.presence == 0f) return
    val colors = rememberRedesignColors()
    BoxWithConstraints(place.over(bench).fillMaxSize().graphicsLayer { alpha = room.presence }) {
        val area = if (room.beside) Modifier.padding(start = room.from + Redesign.Margin).size(RestWidth - Redesign.Margin, maxHeight) else Modifier.size(maxWidth, RestHeight)
        val side = (minOf(if (room.beside) maxHeight else RestHeight, RestWidth - Redesign.Margin) - 16.dp).coerceIn(SmallestRing, LargestRing)
        Box(area, contentAlignment = Alignment.Center) {
            LargeRestRing(last[0], last[1], side, colors, Modifier.graphicsLayer {
                val grown = 0.9f + 0.1f * room.presence
                scaleX = grown
                scaleY = grown
            })
        }
    }
}

/** Where the panel is on the half that lies, as padding of the whole window. */
@Composable
internal fun underTheFold(bench: Fold, bottomInset: Dp): PaddingValues {
    val sides = pageSides()
    val direction = LocalLayoutDirection.current
    return PaddingValues(
        start = sides.calculateStartPadding(direction) + Redesign.Margin, end = sides.calculateEndPadding(direction) + Redesign.Margin,
        top = with(LocalDensity.current) { bench.to.toDp() } + FoldGap, bottom = maxOf(bottomInset, 8.dp) + 12.dp
    )
}
