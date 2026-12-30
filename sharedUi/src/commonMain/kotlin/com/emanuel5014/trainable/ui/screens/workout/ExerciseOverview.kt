package com.emanuel5014.trainable.ui.screens.workout

import com.emanuel5014.trainable.ui.redesign.windowSides
import androidx.compose.runtime.SideEffect
import com.emanuel5014.trainable.ui.redesign.veil
import com.emanuel5014.trainable.ui.redesign.sheetBody
import com.emanuel5014.trainable.ui.redesign.sheetRim
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.unit.Density
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.superset
import com.emanuel5014.trainable.sharedui.resources.workout_overview_summary
import com.emanuel5014.trainable.ui.redesign.PageEyebrow
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.screens.history.displayText
import com.emanuel5014.trainable.ui.theme.Primary
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.compose.resources.stringResource

/** How long the finger rests on the exercise buttons before the list of the workout opens. */
private const val HOLD_MILLIS = 500L

/** The held button starts filling only after this, so a plain tap never flashes it. */
private const val FILL_DELAY_MILLIS = 100

/**
 * The list of every exercise of the workout, opened by holding a finger on the previous/next buttons of the hub.
 * It stays while the finger stays: sliding the finger over a line picks that exercise, and lifting it there goes to
 * it. Lifting it anywhere else (or on the exercise already shown) only closes the list.
 */
@Stable
class ExerciseOverviewState {
    /** The button that was held (root coordinates) while the list is open, null when it is closed. */
    var anchor by mutableStateOf<Rect?>(null)
        private set
    /** The last [anchor], kept so the list can shrink back into the button after it closes. */
    var lastAnchor by mutableStateOf(Rect.Zero)
        private set
    /** Where the buttons that open the list are, while they are on screen. */
    internal val buttons = mutableMapOf<HoldFill, Rect>()
    /** Where the finger is (root coordinates) once it has moved with the list open. */
    var finger by mutableStateOf<Offset?>(null)
        private set
    /** The exercise (its index in the workout) whose line is under the finger, null when it is on none. */
    var hovered by mutableStateOf<Int?>(null)
        private set
    /** How much of the list is there: the workout under it blurs with it. */
    internal var presence by mutableFloatStateOf(0f)
    var hapticEnabled = true
    /** Goes to the exercise at the given index: called when the finger lifts on its line. */
    var onSelect: (Int) -> Unit = {}

    /** The lines on screen, by exercise index: read when the finger moves, so they are always where they are drawn. */
    internal val lines = mutableMapOf<Int, LayoutCoordinates>()

    /** Where the finger went down (root coordinates) while a hold fills a button, null when no button is filling. */
    var holdPress by mutableStateOf<Offset?>(null)
        private set
    /** How full the held button is, 0 to 1: full when the list opens. */
    var holdFill by mutableFloatStateOf(0f)
        private set
    /** The fill fades out once the list has opened out of the button. */
    var holdFillAlpha by mutableFloatStateOf(1f)
        private set
    private var holdJob: Job? = null

    /** The finger went down on the buttons: the one under it fills up in the time the hold takes. */
    internal fun startHold(scope: CoroutineScope, at: Offset) {
        holdJob?.cancel()
        holdPress = at
        holdFillAlpha = 1f
        holdJob = scope.launch {
            animate(
                initialValue = holdFill,
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = HOLD_MILLIS.toInt() - FILL_DELAY_MILLIS,
                    delayMillis = FILL_DELAY_MILLIS,
                    easing = LinearEasing
                )
            ) { value, _ -> holdFill = value }
        }
    }

    /** The touch was a tap or a drag: the fill drains back out. */
    internal fun cancelHold(scope: CoroutineScope) {
        holdJob?.cancel()
        holdJob = scope.launch {
            animate(holdFill, 0f, animationSpec = tween(180)) { value, _ -> holdFill = value }
            holdPress = null
        }
    }

    /** The list opened: the full button fades back to itself while the list grows out of it. */
    internal fun finishHold(scope: CoroutineScope) {
        holdJob?.cancel()
        holdFill = 1f
        holdJob = scope.launch {
            animate(1f, 0f, animationSpec = tween(240)) { value, _ -> holdFillAlpha = value }
            resetHold()
        }
    }

    internal fun resetHold() {
        holdPress = null
        holdFill = 0f
        holdFillAlpha = 1f
    }

    /** Opens the list out of the button under the finger, [at]; beside them all, out of the nearest one. */
    fun open(at: Offset) {
        val from = buttons.values.minByOrNull { button ->
            (Offset(at.x.coerceIn(button.left, button.right), at.y.coerceIn(button.top, button.bottom)) - at).getDistanceSquared()
        } ?: Rect(at, 1f)
        lastAnchor = from
        anchor = from
        finger = null
        hovered = null
    }

    /**
     * The finger moved to [to]: the line under it. Only its height counts, so a finger off the side still picks, and
     * the thin gap between two lines belongs to the nearer one, so the pick never blinks off while the finger slides.
     */
    fun move(to: Offset) {
        finger = to
        var best: Int? = null
        var bestDistance = Float.MAX_VALUE
        lines.forEach { (index, coordinates) ->
            if (!coordinates.isAttached) return@forEach
            val bounds = coordinates.boundsInRoot()
            if (bounds.height <= 0f) return@forEach
            val distance = when {
                to.y < bounds.top -> bounds.top - to.y
                to.y >= bounds.bottom -> to.y - bounds.bottom
                else -> 0f
            }
            if (distance <= bounds.height * 0.15f && distance < bestDistance) {
                best = index
                bestDistance = distance
            }
        }
        hovered = best
    }

    /** The finger lifted: to the exercise under it, if any, and the list closes. */
    fun release() {
        val picked = hovered
        close()
        if (picked != null) onSelect(picked)
    }

    fun close() {
        anchor = null
        finger = null
        hovered = null
    }
}

val LocalExerciseOverview = staticCompositionLocalOf<ExerciseOverviewState?> { null }

/**
 * The fill inside one of the buttons that open the list when held: while the finger rests on it the button fills with
 * [color] towards its arrow ([towardsEnd] for "next", towards the start for "previous"), full when the list opens.
 * [modifier] goes on the button so its place is known; [draw] paints the fill in the button's own size, under its
 * content and clipped to its shape.
 */
@Stable
class HoldFill internal constructor(
    private val overview: ExerciseOverviewState,
    private val towardsEnd: Boolean,
    private val color: Color
) {
    val modifier: Modifier = Modifier.onGloballyPositioned { overview.buttons[this] = it.boundsInRoot() }

    internal fun gone() {
        overview.buttons.remove(this)
    }

    fun draw(scope: DrawScope) {
        val press = overview.holdPress ?: return
        val fraction = overview.holdFill
        if (fraction <= 0f) return
        val box = overview.buttons[this] ?: return
        if (!box.contains(press)) return
        with(scope) {
            val width = size.width * fraction
            val fromLeft = towardsEnd == (layoutDirection == LayoutDirection.Ltr)
            drawRect(
                color = color,
                topLeft = Offset(if (fromLeft) 0f else size.width - width, 0f),
                size = Size(width, size.height),
                alpha = overview.holdFillAlpha
            )
        }
    }
}

/** The [HoldFill] of a button inside [holdForExerciseOverview], or null where no list can open. */
@Composable
fun rememberHoldFill(towardsEnd: Boolean, color: Color): HoldFill? {
    val overview = LocalExerciseOverview.current ?: return null
    val fill = remember(overview, towardsEnd, color) { HoldFill(overview, towardsEnd, color) }
    DisposableEffect(fill) { onDispose { fill.gone() } }
    return fill
}

/**
 * The fill of a quiet button, whose text is light on a dark container: the theme's primary, but only faint when the
 * primary is itself light (dark themes from a wallpaper, Monochrome), or the text would vanish into it.
 */
@Composable
fun quietHoldFillColor(glass: Boolean): Color {
    val primary = Primary
    val alpha = when {
        primary.luminance() > 0.4f -> 0.32f
        glass -> 0.7f
        else -> 0.45f
    }
    return primary.copy(alpha = alpha)
}

/** For a container that clips its content to its shape (a [androidx.compose.material3.Surface]): the fill behind the content. */
fun Modifier.holdFill(fill: HoldFill?): Modifier =
    if (fill == null) this else this.then(fill.modifier).drawBehind { fill.draw(this) }

/**
 * Holding a finger still on these buttons for [HOLD_MILLIS] opens the exercise list; sliding it picks a line and lifting
 * it goes there (or only closes the list). A tap stays a tap and a drag (the hub, a swipe) stays a drag: the hold only
 * counts while the finger has not moved. Once the list is open the touch belongs to it, so lifting the finger never
 * also presses the button under it.
 */
@Composable
fun Modifier.holdForExerciseOverview(): Modifier {
    val overview = LocalExerciseOverview.current ?: return this
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val coordinates = remember { mutableStateOf<LayoutCoordinates?>(null) }
    return this
        .onGloballyPositioned { coordinates.value = it }
        .pointerInput(overview) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val slop = viewConfiguration.touchSlop
                coordinates.value?.takeIf { it.isAttached }?.let { overview.startHold(scope, it.localToRoot(down.position)) }
                // Non-null: the touch ended or became something else before the hold time
                val endedEarly = try {
                    withTimeoutOrNull(HOLD_MILLIS) {
                        var ended = false
                        while (!ended) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id }
                            ended = change == null || !change.pressed || event.changes.size > 1 ||
                                (change.position - down.position).getDistance() > slop
                        }
                        true
                    }
                } catch (e: CancellationException) {
                    // The buttons left the screen mid-hold: no half-filled button stays behind
                    overview.resetHold()
                    throw e
                }
                if (endedEarly != null) {
                    overview.cancelHold(scope)
                    return@awaitEachGesture
                }

                if (overview.hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                overview.finishHold(scope)
                overview.open(coordinates.value?.takeIf { it.isAttached }?.localToRoot(down.position) ?: overview.lastAnchor.center)
                var lifted = false
                try {
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        event.changes.forEach { it.consume() }
                        val change = event.changes.firstOrNull { it.id == down.id }
                        val node = coordinates.value
                        if (change != null && change.pressed && node != null && node.isAttached) {
                            overview.move(node.localToRoot(change.position))
                        }
                    } while (event.changes.any { it.pressed })
                    lifted = true
                } finally {
                    // A touch taken away (the screen left, the gesture cancelled) never jumps
                    if (lifted) overview.release() else overview.close()
                }
            }
        }
}

/** One line of the list: an exercise, or the exercises of a superset done together. */
private class OverviewGroup(val supersetId: String?, val items: List<IndexedValue<WorkoutExerciseState>>)

private fun groupsOf(exercises: List<WorkoutExerciseState>): List<OverviewGroup> {
    val groups = mutableListOf<OverviewGroup>()
    var current = mutableListOf<IndexedValue<WorkoutExerciseState>>()
    exercises.withIndex().forEach { item ->
        val id = item.value.supersetId
        val sameSuperset = id != null && current.isNotEmpty() && current.last().value.supersetId == id
        if (!sameSuperset && current.isNotEmpty()) {
            groups += OverviewGroup(current.first().value.supersetId.takeIf { current.size > 1 }, current)
            current = mutableListOf()
        }
        current += item
    }
    if (current.isNotEmpty()) groups += OverviewGroup(current.first().value.supersetId.takeIf { current.size > 1 }, current)
    return groups
}

internal fun WorkoutExerciseState.setsDone(): Int =
    if (isCardio) cardioSets.count { it.isCompleted } else sets.count { it.isCompleted }

internal fun WorkoutExerciseState.setsTotal(): Int = if (isCardio) cardioSets.size else sets.size

/**
 * The exercise list over the whole screen. The button that was held opens into a card in the middle of the screen, its
 * lines coming in one after the other, and the card closes back into it when the finger lifts.
 */
@Composable
fun ExerciseOverview(state: WorkoutState, overview: ExerciseOverviewState, languageCode: String) {
    val open = overview.anchor != null
    val progress by animateFloatAsState(
        targetValue = if (open) 1f else 0f,
        animationSpec = if (open) spring(dampingRatio = 0.72f, stiffness = 420f) else spring(dampingRatio = 1f, stiffness = 900f),
        label = "overview"
    )
    val linesProgress by animateFloatAsState(
        targetValue = if (open) 1f else 0f,
        animationSpec = tween(durationMillis = if (open) 480 else 120, easing = FastOutSlowInEasing),
        label = "overview_lines"
    )
    SideEffect { overview.presence = progress.coerceIn(0f, 1f) }
    if (!open && progress <= 0.001f) return

    val groups = remember(state.exercises) { groupsOf(state.exercises) }
    val setsDone = remember(state.exercises) { state.exercises.sumOf { it.setsDone() } }
    val setsTotal = remember(state.exercises) { state.exercises.sumOf { it.setsTotal() } }
    val currentGroup = groups.indexOfFirst { group -> group.items.any { it.index == state.currentExerciseIndex } }.coerceAtLeast(0)
    // The list cannot be scrolled with the finger held elsewhere: a long workout opens around the current exercise
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = (currentGroup - 2).coerceAtLeast(0))
    var place by remember { mutableStateOf(Rect.Zero) }
    var outline by remember { mutableStateOf(CardFromButton(0f, 0f)) }
    val listCoordinates = remember { mutableStateOf<LayoutCoordinates?>(null) }
    val density = LocalDensity.current
    val colors = rememberRedesignColors()
    val haptic = LocalHapticFeedback.current
    // A tick each time the finger reaches another line
    LaunchedEffect(overview.hovered) {
        if (overview.hovered != null && overview.hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
    }
    // A long workout scrolls while the finger rests near the top or bottom of the list. The bottom edge only counts
    // once the finger has been inside the list: it comes up from the buttons and must not drag the list on its way.
    LaunchedEffect(open) {
        if (!open) return@LaunchedEffect
        val edge = with(density) { 44.dp.toPx() }
        val maxStep = with(density) { 12.dp.toPx() }
        var inside = false
        while (true) {
            withFrameNanos { }
            val finger = overview.finger ?: continue
            val box = listCoordinates.value?.takeIf { it.isAttached }?.boundsInRoot() ?: continue
            if (finger.y > box.top + edge && finger.y < box.bottom - edge) inside = true
            if (!inside) continue
            val step = when {
                finger.y < box.top + edge -> -maxStep * ((box.top + edge - finger.y) / edge).coerceAtMost(1f)
                finger.y > box.bottom - edge -> maxStep * ((finger.y - (box.bottom - edge)) / edge).coerceAtMost(1f)
                else -> 0f
            }
            if (step != 0f && listState.scrollBy(step) != 0f) overview.move(finger)
        }
    }
    val anchor = overview.lastAnchor
    val p = progress
    val stagger = 0.1f

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background((if (colors.frosted) colors.veil else Color.Black.copy(alpha = 0.6f)).let { it.copy(alpha = it.alpha * p.coerceIn(0f, 1f)) }),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .padding(windowSides())
                .padding(horizontal = 24.dp)
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .heightIn(max = maxHeight * 0.72f)
                .onGloballyPositioned { place = Rect(it.positionInRoot(), it.size.toSize()) }
                .graphicsLayer {
                    if (place.isEmpty) {
                        alpha = 0f
                        return@graphicsLayer
                    }
                    // The edges of the button travel to those of the card; what is in the card grows with its width
                    val left = lerp(anchor.left, place.left, p)
                    val width = lerp(anchor.width, place.width, p)
                    val scale = width / place.width
                    transformOrigin = TransformOrigin(0f, 0f)
                    translationX = left - place.left
                    translationY = lerp(anchor.top, place.top, p) - place.top
                    scaleX = scale
                    scaleY = scale
                    outline = CardFromButton(
                        lerp(anchor.height, place.height, p) / scale, lerp(anchor.height / 2f, 36.dp.toPx(), p.coerceIn(0f, 1f)) / scale
                    )
                    alpha = (p * 5f).coerceIn(0f, 1f)
                    shape = outline
                    clip = true
                }
                .drawWithContent {
                    val edge = 1.dp.toPx()
                    drawRect(colors.sheetBody, size = Size(size.width, maxOf(size.height, outline.height)))
                    drawContent()
                    drawRoundRect(
                        colors.sheetRim, Offset(edge / 2, edge / 2), Size(size.width - edge, outline.height - edge), CornerRadius(outline.radius - edge / 2), Stroke(edge)
                    )
                }
                .padding(16.dp)
                // The words come once the button has opened enough for them
                .graphicsLayer { alpha = ((p - 0.25f) / 0.45f).coerceIn(0f, 1f) }
        ) {
            Text(
                state.title.displayText(), fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp, color = colors.on,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = 4.dp)
            )
            Text(
                stringResource(Res.string.workout_overview_summary, state.completedExercises, state.totalExercises, setsDone, setsTotal),
                fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant, modifier = Modifier.padding(horizontal = 6.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            LazyColumn(
                state = listState,
                userScrollEnabled = false,
                modifier = Modifier.onGloballyPositioned { listCoordinates.value = it },
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val lastStart = (groups.size - 1).coerceAtLeast(1) * stagger
                itemsIndexed(groups) { index, group ->
                    val local = ((linesProgress * (1f + lastStart)) - index * stagger).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier.graphicsLayer {
                            alpha = local
                            translationY = with(density) { 20.dp.toPx() } * (1f - local)
                        }
                    ) {
                        OverviewGroupView(group, state.currentExerciseIndex, overview, languageCode, colors)
                    }
                }
            }
        }
    }
}

/** The outline of the card of the list on its way from the button and back, in the card's own measures. */
private data class CardFromButton(val height: Float, val radius: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Rounded(RoundRect(0f, 0f, size.width, height, CornerRadius(radius)))
}

@Composable
private fun OverviewGroupView(group: OverviewGroup, currentIndex: Int, overview: ExerciseOverviewState, languageCode: String, colors: RedesignColors) {
    if (group.supersetId == null) {
        group.items.forEach { OverviewLine(it.index, it.value, it.index == currentIndex, overview, languageCode, colors) }
        return
    }
    Column(
        Modifier.fillMaxWidth().background(colors.rowBackground, RoundedCornerShape(26.dp)).padding(4.dp)
    ) {
        Row(Modifier.padding(start = 12.dp, top = 6.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Rounded.Link, contentDescription = null, tint = colors.onVariant, modifier = Modifier.size(14.dp))
            PageEyebrow(stringResource(Res.string.superset), colors)
        }
        group.items.forEach { OverviewLine(it.index, it.value, it.index == currentIndex, overview, languageCode, colors) }
    }
}

@Composable
private fun OverviewLine(
    index: Int,
    exercise: WorkoutExerciseState,
    isCurrent: Boolean,
    overview: ExerciseOverviewState,
    languageCode: String,
    colors: RedesignColors
) {
    val isHovered = overview.hovered == index
    // The line under the finger lifts a little and fills more, so it is clear where lifting it goes
    val lift by animateFloatAsState(if (isHovered) 1f else 0f, spring(dampingRatio = 0.6f, stiffness = 700f), label = "overview_line")
    DisposableEffect(index) { onDispose { overview.lines.remove(index) } }
    OverviewRow(
        index, exercise, isCurrent, languageCode, colors,
        Modifier
            .onGloballyPositioned { overview.lines[index] = it }
            .graphicsLayer {
                val scale = 1f + 0.035f * lift
                scaleX = scale
                scaleY = scale
            }
            .background(
                if (isHovered) colors.accent.copy(alpha = 0.24f) else if (isCurrent) colors.track else Color.Transparent, RoundedCornerShape(24.dp)
            )
    )
}

/** An exercise in the list of the workout: its number (a check once done), its name and how many of its sets are done. */
@Composable
internal fun OverviewRow(index: Int, exercise: WorkoutExerciseState, isCurrent: Boolean, languageCode: String, colors: RedesignColors, modifier: Modifier = Modifier) {
    val done = exercise.setsDone()
    val total = exercise.setsTotal()
    val isDone = total > 0 && done >= total
    Row(
        modifier.fillMaxWidth().height(50.dp).padding(start = 9.dp, end = 14.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            Modifier.size(32.dp).background(if (isDone) colors.done else if (isCurrent) colors.pick else colors.track, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (isDone) Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.onDone, modifier = Modifier.size(18.dp))
            else Text(
                "${index + 1}", fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = if (isCurrent) colors.onPick else colors.onVariant
            )
        }
        Text(
            ExerciseTranslations.translate(exercise.exercise.nome, languageCode), fontSize = 16.sp, lineHeight = 21.sp,
            fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight(650), color = if (isDone && !isCurrent) colors.onVariant else colors.on,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
        )
        Text(
            "$done/$total", fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = if (isCurrent) colors.on else colors.onVariant
        )
    }
}
