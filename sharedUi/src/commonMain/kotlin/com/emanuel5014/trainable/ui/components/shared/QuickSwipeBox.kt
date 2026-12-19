package com.emanuel5014.trainable.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.Stable
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.gestures.stopScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorPainter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import com.emanuel5014.trainable.ui.redesign.PivotMath
import com.emanuel5014.trainable.ui.redesign.SectionPivot
import com.emanuel5014.trainable.ui.components.motion.toComposePath
import com.emanuel5014.trainable.ui.screens.onboarding.rememberReduceMotion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin

/**
 * The pager of the four main tabs with a scope that lives as long as it. A row that hands a flick to the pager also
 * settles it in this scope: in the row's own scope the settle stopped half way when the row left the screen first.
 */
private class MainPagerHost(val state: PagerState, val scope: CoroutineScope, val pivot: SectionPivot?)

/** Null outside the main tabs: there a row only has its own actions. */
private val LocalMainPager = staticCompositionLocalOf<MainPagerHost?> { null }

/**
 * Gives the pager of the four main tabs to the rows with quick swipe actions inside [content], so a fast flick on a
 * row changes tab instead of firing the action.
 */
@Composable
fun ProvideMainPager(state: PagerState, pivot: SectionPivot? = null, content: @Composable () -> Unit) {
    val scope = rememberCoroutineScope()
    val host = remember(state, scope, pivot) { MainPagerHost(state, scope, pivot) }
    CompositionLocalProvider(LocalMainPager provides host, content = content)
}

/** What a horizontal swipe on a row with quick actions is for. */
enum class QuickSwipeIntent { UNDECIDED, ROW, PAGE }

/** What happens when the finger leaves a row that was being dragged. */
enum class QuickSwipeRelease { ACTION, PAGE, BACK }

/**
 * The rules that tell a tab-changing flick from a quick action, in dp so they can be tested without a screen.
 *
 * A page swipe is a fast flick, long or short; a quick action is a drag that is followed with the finger and stopped
 * where it is. So the speed of the first few dp decides, and the action needs a real distance and fires only when the
 * finger is lifted, and not while it is still running: that is a page swipe that started slowly.
 */
object QuickSwipeMath {
    /** Distance past the touch slop over which the opening speed is judged. */
    const val DECISION_DP = 24f

    /** Opening speed that means "change tab" (a deliberate drag is well under it). */
    const val PAGE_FLICK_DP_PER_S = 500f

    /** Release speed that still means "change tab", however far the row has gone. */
    const val LATE_FLICK_DP_PER_S = 600f

    /** Share of the row width the row must be dragged for the action. */
    const val ACTION_FRACTION = 0.4f

    /** The action never needs less than this, even on a narrow row. */
    const val MIN_ACTION_DP = 96f

    fun actionThresholdDp(rowWidthDp: Float): Float = maxOf(MIN_ACTION_DP, rowWidthDp * ACTION_FRACTION)

    /**
     * The speed of an opening, in dp/s: the better of the average since the finger came down ([totalDp] in [totalMs]) and
     * that of the part past the touch slop alone ([movedDp] in [movedMs]), since a finger often rests a moment before it goes.
     */
    fun openingSpeed(totalDp: Float, totalMs: Long, movedDp: Float, movedMs: Long): Float =
        maxOf(totalDp / (totalMs.coerceAtLeast(1L) / 1000f), if (movedMs > 0L) movedDp / (movedMs / 1000f) else 0f)

    /**
     * Decides the gesture while it opens. [travelDp] is the distance past the touch slop, [speedDpPerS] its [openingSpeed], [directionHasAction] whether the row has an action that way and [canPage] whether a
     * pager can take the gesture.
     */
    fun opening(travelDp: Float, speedDpPerS: Float, directionHasAction: Boolean, canPage: Boolean): QuickSwipeIntent =
        when {
            !directionHasAction -> if (canPage) QuickSwipeIntent.PAGE else QuickSwipeIntent.ROW
            !canPage -> QuickSwipeIntent.ROW
            travelDp < DECISION_DP -> QuickSwipeIntent.UNDECIDED
            speedDpPerS >= PAGE_FLICK_DP_PER_S -> QuickSwipeIntent.PAGE
            else -> QuickSwipeIntent.ROW
        }

    /** Where a row that resists is when the finger is at [finger] px: with it up to [threshold], at half its pace after. */
    fun resisted(finger: Float, threshold: Float): Float =
        if (abs(finger) <= threshold) finger else (threshold + (abs(finger) - threshold) / 2f) * if (finger < 0f) -1f else 1f

    /**
     * Decides what lifting the finger does to a row moved by [offsetDp] (signed). [velocityDpPerS] is the signed
     * release speed along the same axis.
     */
    fun release(offsetDp: Float, thresholdDp: Float, velocityDpPerS: Float, canPage: Boolean): QuickSwipeRelease =
        when {
            offsetDp != 0f && abs(velocityDpPerS) >= LATE_FLICK_DP_PER_S && (velocityDpPerS > 0f) != (offsetDp > 0f) -> QuickSwipeRelease.BACK
            canPage && abs(velocityDpPerS) >= LATE_FLICK_DP_PER_S -> QuickSwipeRelease.PAGE
            offsetDp != 0f && abs(offsetDp) >= thresholdDp -> QuickSwipeRelease.ACTION
            else -> QuickSwipeRelease.BACK
        }
}


/**
 * One quick action of a row: its icon, the label read by screen readers, and the colour pair it is drawn with
 * ([color] for the shape, [onColor] for the icon on it, [container] and [onContainer] for the flood behind).
 */
data class QuickSwipeAction(
    val icon: ImageVector,
    val label: String,
    val color: Color,
    val onColor: Color,
    val container: Color,
    val onContainer: Color = onColor
)

/** Delete in the theme's error colours. */
@Composable
fun quickSwipeDanger(icon: ImageVector, label: String): QuickSwipeAction = with(MaterialTheme.colorScheme) {
    QuickSwipeAction(icon, label, error, onError, errorContainer, onErrorContainer)
}

/** Archive, edit and the other non-destructive actions in the theme's primary colours. */
@Composable
fun quickSwipePrimary(icon: ImageVector, label: String): QuickSwipeAction = with(MaterialTheme.colorScheme) {
    QuickSwipeAction(icon, label, primary, onPrimary, primaryContainer, onPrimaryContainer)
}

/** Where a row under the finger is, for what draws it: read in the layout or drawing phase, never recomposing. */
@Stable
class QuickSwipeState internal constructor() {
    /** How far the row has gone, in px; positive to the right. */
    var offset by mutableFloatStateOf(0f)
        internal set
    var width by mutableIntStateOf(0)
        internal set

    /** Far enough: lifting the finger now fires the action. */
    var armed by mutableStateOf(false)
        internal set

    /** Which side was last uncovered (-1 right, 1 left), so what springs back keeps its side at 0. */
    var side by mutableFloatStateOf(1f)
        internal set
    internal var settleJob: Job? = null
}

/**
 * The gesture of a row with quick actions, its size and its actions for screen readers, all in one modifier. With
 * [resisting] the row trails behind the finger past the threshold. [onFired] runs as the action fires, before it.
 */
@Composable
private fun rememberQuickSwipe(
    state: QuickSwipeState,
    startToEnd: QuickSwipeAction?,
    endToStart: QuickSwipeAction?,
    onSwiped: (SwipeToDismissBoxValue) -> Unit,
    settle: AnimationSpec<Float>,
    resisting: Boolean = false,
    onFired: () -> Unit = {}
): Modifier {
    val pagerHost = LocalMainPager.current
    val pager = pagerHost?.state
    val pivot = pagerHost?.pivot
    val pagerFling = pivot?.fling ?: pager?.let { PagerDefaults.flingBehavior(it) }
    val density = LocalDensity.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val haptic = LocalHapticFeedback.current
    val hapticEnabled by LocalHapticsSetting.current.collectAsState(initial = true)
    val scope = rememberCoroutineScope()
    val currentOnSwiped by rememberUpdatedState(onSwiped)
    val currentOnFired by rememberUpdatedState(onFired)
    val currentHaptic by rememberUpdatedState(hapticEnabled)
    val enableStartToEnd = startToEnd != null
    val enableEndToStart = endToStart != null

    fun directionOf(dx: Float): SwipeToDismissBoxValue =
        if ((dx > 0f) != isRtl) SwipeToDismissBoxValue.StartToEnd else SwipeToDismissBoxValue.EndToStart

    fun hasAction(direction: SwipeToDismissBoxValue) = when (direction) {
        SwipeToDismissBoxValue.StartToEnd -> enableStartToEnd
        SwipeToDismissBoxValue.EndToStart -> enableEndToStart
        SwipeToDismissBoxValue.Settled -> false
    }

    fun settleRow() {
        state.settleJob?.cancel()
        val from = state.offset
        if (from == 0f) return
        state.settleJob = scope.launch {
            animate(from, 0f, animationSpec = settle) { value, _ -> state.offset = value }
        }
    }

    /**
     * Lets the pager fling with [velocity] (px/s, pager direction) and snap to a whole page. It runs in the pager's
     * scope, so it finishes even if this row leaves the screen or its gesture is cut short meanwhile.
     */
    fun settlePager(velocity: Float) {
        val tabs = pager ?: return
        val fling = pagerFling ?: return
        (pagerHost?.scope ?: scope).launch {
            tabs.scroll { with(fling) { performFling(velocity) } }
        }
    }

    val gestures = if (!enableStartToEnd && !enableEndToStart) Modifier else Modifier.pointerInput(
        enableStartToEnd, enableEndToStart, pager, isRtl
    ) {
        fun Float.toDp() = this / density.density
        // A positive pager delta goes to the next tab, which is a finger moving towards the start
        fun pagerDelta(dx: Float) = if (isRtl) dx else -dx

        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val tracker = VelocityTracker()
            tracker.addPointerInputChange(down)
            var overSlop = 0f
            val start = awaitHorizontalTouchSlopOrCancellation(down.id) { change, over ->
                change.consume()
                overSlop = over
            } ?: return@awaitEachGesture
            tracker.addPointerInputChange(start)

            state.settleJob?.cancel()
            val canPage = pager != null && pagerFling != null && !BottomBarManager.swipeLocked
            val thresholdPx = QuickSwipeMath.actionThresholdDp(state.width.toFloat().toDp()) * density.density
            // How far the finger is, which the row may trail behind
            var finger = state.offset
            val openingDirection = directionOf(overSlop)
            var intent = QuickSwipeIntent.UNDECIDED
            var travel = 0f
            // Movement the row has shown, handed to the pager if the gesture turns out to be a flick
            var pendingPagerDelta = 0f

            fun moveRow(dx: Float) {
                val raw = finger + dx
                val maxEnd = if (hasAction(SwipeToDismissBoxValue.StartToEnd)) state.width.toFloat() else 0f
                val maxStart = if (hasAction(SwipeToDismissBoxValue.EndToStart)) state.width.toFloat() else 0f
                // In RTL the start side is on the right, so the bounds swap
                val upper = if (isRtl) maxStart else maxEnd
                val lower = if (isRtl) -maxEnd else -maxStart
                finger = raw.coerceIn(lower, upper)
                state.offset = if (resisting) QuickSwipeMath.resisted(finger, thresholdPx) else finger
                if (finger != 0f) state.side = if (finger > 0f) 1f else -1f
                val nowArmed = abs(finger) >= thresholdPx
                if (nowArmed != state.armed) {
                    state.armed = nowArmed
                    if (currentHaptic) haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                }
            }

            fun movePager(dx: Float) {
                pivot?.grab()
                val delta = pagerDelta(dx)
                pivot?.pullPast(delta - pager!!.dispatchRawDelta(delta)) ?: pager!!.dispatchRawDelta(delta)
            }

            fun handle(dx: Float, uptime: Long) {
                if (intent == QuickSwipeIntent.UNDECIDED) {
                    travel += abs(dx)
                    val speed = QuickSwipeMath.openingSpeed(
                        totalDp = (abs(start.position.x - down.position.x) + travel).toDp(), totalMs = uptime - down.uptimeMillis,
                        movedDp = (travel - abs(overSlop)).toDp(), movedMs = uptime - start.uptimeMillis
                    )
                    intent = QuickSwipeMath.opening(travel.toDp(), speed, hasAction(openingDirection), canPage)
                    if (intent == QuickSwipeIntent.PAGE) {
                        movePager(pendingPagerDelta + dx)
                        settleRow()
                        return
                    }
                    pendingPagerDelta += dx
                    moveRow(dx)
                    return
                }
                when (intent) {
                    QuickSwipeIntent.PAGE -> movePager(dx)
                    else -> moveRow(dx)
                }
            }

            // A settle the finger stopped must be finished by this gesture, whatever the row does
            val stoppedPager = canPage && pager!!.isScrollInProgress
            if (stoppedPager) scope.launch { pager!!.stopScroll() }
            var released = false
            try {
                handle(overSlop, start.uptimeMillis)
                val ended = horizontalDrag(start.id) { change ->
                    tracker.addPointerInputChange(change)
                    handle(change.positionChange().x, change.uptimeMillis)
                    change.consume()
                }

                val velocityX = if (ended) tracker.calculateVelocity().x else 0f
                val outcome = when (intent) {
                    QuickSwipeIntent.PAGE -> QuickSwipeRelease.PAGE
                    else -> QuickSwipeMath.release(finger.toDp(), thresholdPx.toDp(), velocityX.toDp(), canPage)
                }
                released = true
                state.armed = false
                when (outcome) {
                    QuickSwipeRelease.ACTION -> {
                        currentOnFired()
                        if (stoppedPager) settlePager(0f)
                        currentOnSwiped(directionOf(finger))
                    }
                    QuickSwipeRelease.PAGE -> {
                        // The sections only go with a finger that has them: the row kept this one until now
                        if (intent != QuickSwipeIntent.PAGE && pivot != null) {
                            pivot.grab()
                            pivot.pullPast(pagerDelta(velocityX).sign * (PivotMath.FLICK_TRAVEL + 1f) * density.density)
                        }
                        settlePager(pagerDelta(velocityX))
                    }
                    QuickSwipeRelease.BACK -> if (stoppedPager) settlePager(0f)
                }
                settleRow()
            } finally {
                // Cut short (the row's actions changed, it left the screen...): nothing may stay half way
                if (!released) {
                    state.armed = false
                    if (stoppedPager || intent == QuickSwipeIntent.PAGE) settlePager(0f)
                    settleRow()
                }
            }
        }
    }

    // Screen readers cannot swipe: the same actions as custom actions
    val a11y = Modifier.semantics {
        customActions = listOfNotNull(
            startToEnd?.let { CustomAccessibilityAction(it.label) { currentOnSwiped(SwipeToDismissBoxValue.StartToEnd); true } },
            endToStart?.let { CustomAccessibilityAction(it.label) { currentOnSwiped(SwipeToDismissBoxValue.EndToStart); true } }
        )
    }

    return Modifier.onSizeChanged { state.width = it.width }.then(gestures).then(a11y)
}

/** Where the icon sits, measured from the edge the row uncovers. */
private val IconInset = 40.dp

/**
 * A row with quick swipe actions that leaves fast flicks to the main tabs (see [QuickSwipeMath]).
 *
 * Replaces SwipeToDismissBox, which fired after 56dp or on any flick over 125dp/s and so took most tab swipes that
 * started on a row. A null action turns that direction off.
 *
 * Behind the row the action's icon sits in a Material shape that grows and turns with the finger. Past the
 * threshold it pops into a cookie that keeps turning and pulsing while its container colour floods the row from the
 * icon; firing the action sends out a ring as the row springs back. All of it is drawn, so dragging never recomposes.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun QuickSwipeBox(
    startToEnd: QuickSwipeAction?,
    endToStart: QuickSwipeAction?,
    onSwiped: (SwipeToDismissBoxValue) -> Unit,
    shape: Shape,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val reduceMotion = rememberReduceMotion()
    val scope = rememberCoroutineScope()
    val state = remember { QuickSwipeState() }

    // Drawn values: read only in drawBehind
    val flood = remember { Animatable(0f) }
    val pop = remember { Animatable(1f) }
    val burst = remember { Animatable(1f) }
    var spin by remember { mutableFloatStateOf(0f) }

    val surface = MaterialTheme.colorScheme.surfaceContainerLow
    val startPainter = startToEnd?.let { rememberVectorPainter(it.icon) }
    val endPainter = endToStart?.let { rememberVectorPainter(it.icon) }
    val morph = remember { Morph(MaterialShapes.Circle, MaterialShapes.Cookie9Sided) }
    val swipe = rememberQuickSwipe(
        state, startToEnd, endToStart, onSwiped,
        settle = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow),
        onFired = {
            if (!reduceMotion) scope.launch {
                burst.snapTo(0f)
                burst.animateTo(1f, tween(600, easing = FastOutSlowInEasing))
            }
        }
    )

    // Past the threshold: the shape pops, floods the row and keeps turning; back under it, everything settles
    LaunchedEffect(state.armed) {
        launch {
            flood.animateTo(
                if (state.armed) 1f else 0f,
                spring(dampingRatio = 0.75f, stiffness = if (state.armed) 260f else 400f)
            )
        }
        if (reduceMotion) return@LaunchedEffect
        if (state.armed) {
            launch {
                pop.snapTo(1.22f)
                pop.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = 500f))
            }
            var last = withFrameNanos { it }
            while (isActive) {
                withFrameNanos { now ->
                    spin += (now - last) / 1_000_000_000f * 126f
                    last = now
                }
            }
        } else {
            pop.snapTo(0.92f)
            pop.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 500f))
        }
    }

    Box(modifier = modifier.then(swipe)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(shape)
                .drawBehind {
                    val x = state.offset
                    val ring = burst.value
                    val ringRunning = ring < 1f
                    if (abs(x) < 0.5f && !ringRunning) return@drawBehind
                    val leftSide = (if (x != 0f) x > 0f else state.side > 0f)
                    // A finger moving right uncovers the left edge: that is StartToEnd in LTR, EndToStart in RTL
                    val startSide = leftSide != isRtl
                    val action = (if (startSide) startToEnd else endToStart) ?: return@drawBehind
                    val painter = (if (startSide) startPainter else endPainter) ?: return@drawBehind
                    val threshold = QuickSwipeMath.actionThresholdDp(size.width.toDp().value).dp.toPx()
                    val progress = (abs(x) / threshold).coerceIn(0f, 1f)
                    drawSwipeAction(
                        action, painter, morph,
                        center = Offset(if (leftSide) IconInset.toPx() else size.width - IconInset.toPx(), size.height / 2f),
                        progress = progress, flood = flood.value, pop = pop.value, spin = spin, ring = ring,
                        surface = surface
                    )
                }
        )
        Box(modifier = Modifier.offset { IntOffset(state.offset.roundToInt(), 0) }) {
            content()
        }
    }
}

private val ShrinkGap = 6.dp
private val ShrinkFade = 32.dp
private val ShrinkIcon = 24.dp

/**
 * A card with quick swipe actions whose text never moves: its [surface] draws back from the finger's side and the
 * action grows as a pill in the room it leaves, the two always filling the row together. Where the surface has gone
 * the content fades out. Past the threshold the pill lights up and the finger meets resistance. Fast flicks go to the
 * main tabs, as in [QuickSwipeBox].
 */
@Composable
fun ShrinkSwipeBox(
    startToEnd: QuickSwipeAction?,
    endToStart: QuickSwipeAction?,
    onSwiped: (SwipeToDismissBoxValue) -> Unit,
    radius: Dp,
    modifier: Modifier = Modifier,
    /** Fills the box it is given: the card's body, in its own shape. A plain row can let it show only as it moves. */
    surface: @Composable (QuickSwipeState) -> Unit,
    content: @Composable () -> Unit
) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val state = remember { QuickSwipeState() }
    val swipe = rememberQuickSwipe(
        state, startToEnd, endToStart, onSwiped, settle = tween(380, easing = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)), resisting = true
    )
    val lit by animateFloatAsState(if (state.armed) 1f else 0f, tween(160), label = "swipeLit")
    val startPainter = startToEnd?.let { rememberVectorPainter(it.icon) }
    val endPainter = endToStart?.let { rememberVectorPainter(it.icon) }
    Box(modifier.then(swipe)) {
        // The card's body, without the side the finger has opened
        Box(
            Modifier
                .matchParentSize()
                .layout { measurable, constraints ->
                    val x = state.offset.roundToInt()
                    val body = measurable.measure(Constraints.fixed((constraints.maxWidth - abs(x)).coerceAtLeast(0), constraints.maxHeight))
                    layout(constraints.maxWidth, constraints.maxHeight) { body.place(x.coerceAtLeast(0), 0) }
                }
        ) { surface(state) }
        Box(
            Modifier
                .matchParentSize()
                .drawBehind {
                    val x = state.offset
                    val room = abs(x) - ShrinkGap.toPx()
                    if (room <= 1f) return@drawBehind
                    val left = x > 0f
                    val startSide = left != isRtl
                    val action = (if (startSide) startToEnd else endToStart) ?: return@drawBehind
                    val painter = (if (startSide) startPainter else endPainter) ?: return@drawBehind
                    val from = if (left) 0f else size.width - room
                    val corner = minOf(radius.toPx(), room / 2f, size.height / 2f)
                    drawRoundRect(
                        lerp(action.container, action.color, lit),
                        topLeft = Offset(from, 0f), size = Size(room, size.height), cornerRadius = CornerRadius(corner)
                    )
                    val icon = ShrinkIcon.toPx()
                    val shown = ((room - icon) / icon).coerceIn(0f, 1f)
                    if (shown > 0f) translate(from + (room - icon) / 2f, (size.height - icon) / 2f) {
                        scale(0.7f + 0.3f * shown + 0.12f * lit, pivot = Offset(icon / 2f, icon / 2f)) {
                            with(painter) {
                                draw(Size(icon, icon), alpha = shown, colorFilter = ColorFilter.tint(lerp(action.onContainer, action.onColor, lit)))
                            }
                        }
                    }
                }
        )
        Box(
            Modifier
                .graphicsLayer { compositingStrategy = if (state.offset != 0f) CompositingStrategy.Offscreen else CompositingStrategy.Auto }
                .drawWithContent {
                    drawContent()
                    val x = state.offset
                    if (x == 0f) return@drawWithContent
                    // Nothing is cut: the text goes out over the last dp before the edge that draws back
                    val fade = ShrinkFade.toPx()
                    val edge = if (x > 0f) x else size.width + x
                    val mask = if (x > 0f) Brush.horizontalGradient(listOf(Color.Transparent, Color.Black), startX = edge, endX = edge + fade)
                    else Brush.horizontalGradient(listOf(Color.Black, Color.Transparent), startX = edge - fade, endX = edge)
                    drawRect(mask, blendMode = BlendMode.DstIn)
                }
        ) { content() }
    }
}

/** One frame of the action behind the row (see [QuickSwipeBox]). */
private fun DrawScope.drawSwipeAction(
    action: QuickSwipeAction,
    painter: VectorPainter,
    morph: Morph,
    center: Offset,
    progress: Float,
    flood: Float,
    pop: Float,
    spin: Float,
    ring: Float,
    surface: Color
) {
    drawRect(surface)

    // The container colour spreads from the icon, then floods the whole row once armed
    val small = 26.dp.toPx() * progress
    val full = hypot(size.width, size.height)
    val floodRadius = small + (full - small) * flood
    if (floodRadius > 0f) {
        drawCircle(action.container.copy(alpha = 0.55f + 0.45f * flood), floodRadius, center)
    }

    // Ring sent out when the action fires
    val ringOn = ring < 1f
    if (ringOn) {
        val fade = 1f - ring
        drawCircle(
            action.color.copy(alpha = fade),
            radius = 24.dp.toPx() + 120.dp.toPx() * ring,
            center = center,
            style = Stroke(width = 6.dp.toPx() * fade)
        )
    }

    // Circle under the threshold, cookie over it; it grows and turns with the finger and pulses while armed
    val pulse = 1f + 0.03f * flood * sin(spin / 180f * PI.toFloat() * 4f)
    val grow = if (ringOn) 1f + 0.6f * ring else 1f
    val radius = (16.dp.toPx() + 8.dp.toPx() * progress) * pop * pulse * grow
    val shapeAlpha = if (ringOn) 1f - ring else 1f
    val path = morph.toComposePath(flood.coerceIn(0f, 1f))
    path.transform(Matrix().apply { scale(radius * 2f, radius * 2f) })
    path.translate(center - Offset(radius, radius))
    rotate(progress * 90f + spin, pivot = center) {
        drawPath(path, action.color.copy(alpha = action.color.alpha * shapeAlpha))
    }

    // The icon stays upright on top
    val iconSize = 24.dp.toPx()
    val iconAlpha = (progress / 0.15f).coerceIn(0f, 1f) * shapeAlpha
    if (iconAlpha > 0f) {
        translate(center.x - iconSize / 2f, center.y - iconSize / 2f) {
            scale(pop, pivot = Offset(iconSize / 2f, iconSize / 2f)) {
                with(painter) {
                    draw(Size(iconSize, iconSize), alpha = iconAlpha, colorFilter = ColorFilter.tint(action.onColor))
                }
            }
        }
    }
}
