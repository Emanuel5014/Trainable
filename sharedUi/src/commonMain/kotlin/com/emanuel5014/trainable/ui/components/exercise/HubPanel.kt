package com.emanuel5014.trainable.ui.components

import com.emanuel5014.trainable.ui.redesign.pageSides
import com.emanuel5014.trainable.ui.redesign.sheetBody
import com.emanuel5014.trainable.ui.glass.LocalPanelFrost
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.util.fastAny
import androidx.compose.ui.util.lerp
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.hub_panel_collapse
import com.emanuel5014.trainable.sharedui.resources.hub_panel_expand
import com.emanuel5014.trainable.ui.glass.LocalPanelGlass
import com.emanuel5014.trainable.ui.guide.GuideTip
import com.emanuel5014.trainable.ui.guide.guideAnchor
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.redesign.sheet
import com.emanuel5014.trainable.ui.redesign.sheetRim
import com.kyant.shapes.RoundedRectangle
import com.kyant.shapes.UnevenRoundedRectangle
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

private val GRABBER_HEIGHT = 32.dp
private val PANEL_RADIUS = 36.dp
/** The panel runs to the sides and to the bottom of the screen, under the system's own bar, whatever it is made of. */
private val PANEL_SHAPE = RoundedCornerShape(topStart = PANEL_RADIUS, topEnd = PANEL_RADIUS)
private val GLASS_PANEL_SHAPE = UnevenRoundedRectangle(topStart = PANEL_RADIUS, topEnd = PANEL_RADIUS, bottomEnd = 0.dp, bottomStart = 0.dp)

/**
 * How high from the bottom of the screen Android takes a swipe up for itself. The number wheels and the previous/next
 * buttons are dragged too: they end over it, or the phone would go to its recent apps instead.
 */
private val GESTURE_ZONE = 32.dp

/** How far the glass goes past the screen, so that only its top edge is lit. */
private val GLASS_PANEL_BLEED = 4.dp

/**
 * Where the bottom hub of the workout screen is: [expansion] is 1 when it is open and 0 when it is a thin strip,
 * and in between while the lifter drags it or it settles. [detent] is the step the lifter chose; while the hub
 * is [locked] (the lifter has to type something) it stays open without forgetting that choice.
 */
@Stable
class HubSheetState internal constructor(
    private val scope: CoroutineScope,
    initialDetent: Float,
    private val fallbackOpenPx: Int,
    private val fallbackStripPx: Int,
    private val minTravelPx: Float,
    private val flingVelocityPx: Float
) {
    var expansion by mutableFloatStateOf(initialDetent)
        private set
    var detent by mutableFloatStateOf(initialDetent)
        private set
    var locked by mutableStateOf(false)
        private set

    /** Whether it is all the way down. */
    val atStrip: Boolean by derivedStateOf { expansion <= MEASURE_TOLERANCE }

    private var openPx = 0
    private var stripPx = 0
    private var job: Job? = null

    /** How far the finger has to move to go from one step to the other, from the heights measured so far. */
    private val travelPx: Float
        get() = HubMotion.travelPx(
            openPx = openPx.takeIf { it > 0 } ?: fallbackOpenPx,
            stripPx = stripPx.takeIf { it > 0 } ?: fallbackStripPx,
            minPx = minTravelPx
        )

    internal fun dragStarted() {
        job?.cancel()
    }

    internal fun dragBy(deltaPx: Float) {
        job?.cancel()
        expansion = HubMotion.dragExpansion(expansion, deltaPx, travelPx, locked)
    }

    /** Whether the finger pulled a locked hub down from open, so the rest of the gesture belongs to the hub. */
    internal val pulledWhileLocked: Boolean
        get() = locked && expansion < HubMotion.OPEN

    /**
     * The finger lifted at [velocityPxPerSec] (positive is down). A locked hub pulled down far enough, or flicked
     * down, calls [onDismiss], which is expected to unlock it; it goes back open meanwhile.
     */
    internal fun settle(velocityPxPerSec: Float, onDismiss: (() -> Unit)? = null) {
        if (locked && onDismiss != null && HubMotion.lockedReleaseDismisses(expansion, velocityPxPerSec, flingVelocityPx)) {
            onDismiss()
        }
        val target = HubMotion.releaseTarget(expansion, velocityPxPerSec, flingVelocityPx, locked)
        if (!locked) detent = target
        animateTo(target, velocity = -velocityPxPerSec / travelPx)
    }

    /** The pill was tapped. */
    fun toggle() {
        if (locked) return
        detent = HubMotion.tapTarget(detent, locked)
        animateTo(detent)
    }

    internal fun setLocked(value: Boolean) {
        if (locked == value) return
        locked = value
        animateTo(HubMotion.restingTarget(detent, value))
    }

    /** The window took another shape (the phone was folded or opened): the hub goes where it rests in the new one. */
    fun restAt(step: Float) {
        detent = step
        animateTo(HubMotion.restingTarget(step, locked))
    }

    /** Learns the two heights of the hub, so a drag can follow the finger closely. */
    internal fun onMeasured(heightPx: Int) {
        when {
            expansion >= 1f - MEASURE_TOLERANCE -> openPx = heightPx
            expansion <= MEASURE_TOLERANCE -> stripPx = heightPx
        }
    }

    /** At an even pace: the parts of the hub leave one after the other, each easing in its own stretch. A flick is faster. */
    private fun animateTo(target: Float, velocity: Float = 0f) {
        job?.cancel()
        job = scope.launch {
            animate(expansion, target, animationSpec = tween(HubMotion.settleMillis(expansion, target, velocity), easing = LinearEasing)) { value, _ -> expansion = value }
        }
    }

    private companion object {
        const val MEASURE_TOLERANCE = 0.02f
    }
}

/** The hub of this screen, which starts as a strip in a [tight] window and open in any other. */
@Composable
fun rememberHubSheetState(tight: Boolean = false): HubSheetState {
    val start = if (tight) HubMotion.STRIP else HubMotion.OPEN
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    // The step the lifter chose also survives a rotation of the phone
    val sheet = rememberSaveable(
        saver = Saver<HubSheetState, Float>(
            save = { it.detent },
            restore = { createHubSheetState(scope, it, density) }
        )
    ) { createHubSheetState(scope, start, density) }
    // What was chosen in one shape of the window says nothing about another
    var shapedTight by rememberSaveable { mutableStateOf(tight) }
    LaunchedEffect(tight) {
        if (shapedTight == tight) return@LaunchedEffect
        shapedTight = tight
        sheet.restAt(start)
    }
    return sheet
}

private fun createHubSheetState(scope: CoroutineScope, detent: Float, density: Density) = HubSheetState(
    scope = scope,
    initialDetent = detent,
    fallbackOpenPx = with(density) { 230.dp.roundToPx() },
    fallbackStripPx = with(density) { 100.dp.roundToPx() },
    minTravelPx = with(density) { 60.dp.toPx() },
    flingVelocityPx = with(density) { 600.dp.toPx() }
)

/**
 * The bottom hub: a sheet with a pill on top that the lifter drags between open and a thin strip. [content] gets
 * the live expansion (read it inside a layout or a small scope, it changes on every frame of a drag) and uses it
 * to reshape itself. [locked] opens the hub and holds it there, e.g. while the lifter types a weight.
 * [onDismissInput] closes what a locked hub asks for: the lifter swipes down on the hub, on its pill or on its content.
 */
@Composable
fun HubPanel(
    sheet: HubSheetState,
    visible: Boolean,
    locked: Boolean,
    hapticEnabled: Boolean,
    horizontalPadding: Dp,
    onHeightChanged: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onDismissInput: (() -> Unit)? = null,
    content: @Composable ColumnScope.(expansion: () -> Float) -> Unit
) {
    val stageScope = rememberCoroutineScope()
    val stage = remember { HubStage(stageScope) }
    // A number wheel needs the room of the open hub: the strip opens for it and comes back afterwards
    val turning by remember { derivedStateOf { stage.open != null } }
    LaunchedEffect(locked, turning) { sheet.setLocked(locked || turning) }
    val expansion: () -> Float = remember(sheet) { { sheet.expansion } }
    val focusManager = LocalFocusManager.current
    val currentDismiss by rememberUpdatedState(onDismissInput)
    val closeEditor: () -> Unit = remember {
        {
            // The keyboard of a field in the editor goes with it
            focusManager.clearFocus()
            currentDismiss?.invoke()
        }
    }
    val dismiss = if (onDismissInput == null) null else closeEditor
    val wheelTouch = remember { HubWheelTouch() }
    val pullToDismiss = remember(sheet) { HubPullToDismiss(sheet, wheelTouch) }
    SideEffect { pullToDismiss.onDismiss = dismiss }

    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(expandFrom = Alignment.Bottom) + fadeIn(),
        exit = shrinkVertically(shrinkTowards = Alignment.Bottom) + fadeOut(),
        modifier = modifier
    ) {
        Box {
            val glass = LocalPanelGlass.current
            val frost = LocalPanelFrost.current
            val shape = if (glass == null) PANEL_SHAPE else GLASS_PANEL_SHAPE
            val colors = rememberRedesignColors()
            if (glass != null) Box(Modifier.matchParentSize().bleeds(GLASS_PANEL_BLEED).then(glass.frost(Modifier, shape, colors.sheet, GLASS_PANEL_BLEED)))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hub_panel")
                    .onSizeChanged {
                        sheet.onMeasured(it.height)
                        onHeightChanged(it.height)
                    }
                    .then(if (glass == null) frost?.frost(Modifier, { shape }, colors.sheetBody) ?: Modifier else Modifier)
                    .then(if (glass == null) Modifier.topRim(colors.sheetRim) else Modifier),
                color = if (glass == null && frost == null) colors.sheet else Color.Transparent,
                shape = shape
            ) {
                Box(Modifier.closesWheel(stage)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(pageSides()).windowInsetsPadding(hubInsets())) {
                        HubGrabber(sheet = sheet, hapticEnabled = hapticEnabled, onDismiss = dismiss)
                        // The open hub takes the room it needs; only when that is more than the screen has does its content scroll under the pill
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                // A swipe down on the content of a locked hub pulls the hub, once the content is at its top
                                .nestedScroll(pullToDismiss)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = horizontalPadding)
                        ) {
                            CompositionLocalProvider(LocalHubWheelTouch provides wheelTouch, LocalHubStage provides stage) { content(expansion) }
                            Spacer(modifier = Modifier.hubSpace(expansion, closed = maxOf(8.dp, GESTURE_ZONE - classicNavSystemInset()), open = 16.dp))
                        }
                    }
                    HubWheels(stage, PANEL_RADIUS, colors, Modifier.matchParentSize().padding(pageSides()).windowInsetsPadding(hubInsets(atLeast = GESTURE_ZONE - WheelMargin)))
                }
            }
        }
    }
}

/** Whether what is composed is in the hub of a wide window, a column of its own ([HubColumn]) with room for everything. */
internal val LocalHubColumn = staticCompositionLocalOf { false }

/** The same, in a column tall enough for the large things: the number wheels always open, the ring of the rest over its words. */
internal val inRoomyColumn: Boolean @Composable get() = LocalHubColumn.current && LocalHubStage.current == null

/** How tall the column has to be for the number wheels to stay open in it. */
private val COLUMN_WHEELS = 480.dp
private val COLUMN_SHAPE = RoundedCornerShape(PANEL_RADIUS)
private val GLASS_COLUMN_SHAPE = RoundedRectangle(PANEL_RADIUS)

/**
 * The hub beside the sets, in a window wide enough for two columns: a card as tall as the page, always open. Its number
 * wheels are always there too, unless the card is too low for them: they then open over it as they do in [HubPanel].
 * [content] is told whether it has that room.
 */
@Composable
fun HubColumn(modifier: Modifier = Modifier, content: @Composable ColumnScope.(roomy: Boolean) -> Unit) {
    val stageScope = rememberCoroutineScope()
    val stage = remember { HubStage(stageScope) }
    val glass = LocalPanelGlass.current
    val frost = LocalPanelFrost.current
    val colors = rememberRedesignColors()
    BoxWithConstraints(modifier.testTag("hub_column")) {
        val height = maxHeight
        val wheels = height >= COLUMN_WHEELS
        if (glass != null) Box(Modifier.matchParentSize().then(glass.frost(Modifier, GLASS_COLUMN_SHAPE, colors.sheet, 0.dp)))
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .then(if (glass == null) frost?.frost(Modifier, { COLUMN_SHAPE }, colors.sheetBody) ?: Modifier else Modifier)
                .then(if (glass == null) Modifier.border(0.5.dp, colors.sheetRim, COLUMN_SHAPE) else Modifier),
            color = if (glass == null && frost == null) colors.sheet else Color.Transparent,
            shape = COLUMN_SHAPE
        ) {
            Box(Modifier.closesWheel(stage)) {
                CompositionLocalProvider(LocalHubColumn provides true, LocalHubStage provides stage.takeUnless { wheels }) {
                    Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).heightIn(min = height)
                            .padding(horizontal = 16.dp, vertical = if (wheels) 18.dp else 10.dp)
                    ) { content(wheels) }
                }
                if (!wheels) HubWheels(stage, PANEL_RADIUS, colors, Modifier.matchParentSize())
            }
        }
    }
}

/**
 * What the hub keeps free of the system's bar at the bottom: only the room of the gesture handle, so that its buttons
 * stay close to the edge of the phone; the whole bar where it has buttons.
 */
@Composable
private fun hubInsets(atLeast: Dp = 0.dp): WindowInsets =
    WindowInsets(bottom = maxOf(classicNavSystemInset(), atLeast))

/** A thin line along the top edge and its corners: the sides and the bottom are those of the screen. */
private fun Modifier.topRim(color: Color): Modifier = drawWithContent {
    drawContent()
    val line = 0.5.dp.toPx()
    val past = 1.dp.toPx()
    drawRoundRect(
        color, Offset(-past, line / 2), Size(size.width + 2 * past, size.height + PANEL_RADIUS.toPx() * 2), CornerRadius(PANEL_RADIUS.toPx()), Stroke(line)
    )
}

/** Larger than its place by [by] at the sides and at the bottom. */
private fun Modifier.bleeds(by: Dp): Modifier = layout { measurable, constraints ->
    val extra = by.roundToPx()
    val placeable = measurable.measure(Constraints.fixed(constraints.maxWidth + 2 * extra, constraints.maxHeight + extra))
    layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(-extra, 0) }
}

/** A touch on the hub outside its open number wheel puts the wheel back, and still does what it is on. */
private fun Modifier.closesWheel(stage: HubStage): Modifier {
    var place: LayoutCoordinates? = null
    return onGloballyPositioned { place = it }.pointerInput(stage) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val at = place?.takeIf { it.isAttached }?.localToRoot(down.position) ?: return@awaitEachGesture
            if (stage.open != null && !stage.openBounds.contains(at)) stage.close()
        }
    }
}

/**
 * Whether a finger is on one of the number wheels inside the hub. A wheel is turned with the same vertical drag
 * that pulls the hub, so while one is touched the hub leaves the whole gesture to it, however hard the lifter
 * flicks; only the pill still moves the hub.
 */
internal class HubWheelTouch {
    private var fingers = 0
    val active: Boolean get() = fingers > 0

    fun down() { fingers++ }
    fun up() { fingers = (fingers - 1).coerceAtLeast(0) }
}

internal val LocalHubWheelTouch = staticCompositionLocalOf<HubWheelTouch?> { null }

/**
 * Marks a control of the hub that turns under a vertical drag, like a number wheel: from the moment a finger lands
 * on it until the last one lifts, a drag on the content never pulls the hub. Outside a hub it does nothing.
 */
@Composable
internal fun Modifier.keepsHubStill(): Modifier {
    val touch = LocalHubWheelTouch.current ?: return this
    return pointerInput(touch) {
        awaitEachGesture {
            // The Initial pass sees the finger before the wheel and the hub do anything with it
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            touch.down()
            try {
                do {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                } while (event.changes.fastAny { it.pressed })
            } finally {
                // Also when the wheel leaves the screen in the middle of the gesture
                touch.up()
            }
        }
    }
}

/**
 * Lets a swipe down on the content of a locked hub pull the hub as the pill does, and close its editor when the
 * finger lifts far enough down ([HubSheetState.settle]). An open hub, or one without [onDismiss], leaves every
 * gesture to its content, and so does a hub whose number wheel is being turned ([wheelTouch]).
 */
private class HubPullToDismiss(
    private val sheet: HubSheetState,
    private val wheelTouch: HubWheelTouch
) : NestedScrollConnection {
    var onDismiss: (() -> Unit)? = null

    /**
     * Whether this gesture is pulling the hub. It is not enough that a locked hub is below open: it is also there
     * while it opens, and a fling of a wheel at that moment must not close the editor.
     */
    private var pulling = false

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        // Back up first: the hub the finger pulled down returns before the content scrolls again
        if (source != NestedScrollSource.UserInput || !pulling || !sheet.pulledWhileLocked || available.y >= 0f) return Offset.Zero
        sheet.dragBy(available.y)
        return Offset(0f, available.y)
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput || wheelTouch.active || onDismiss == null || !sheet.locked || available.y <= 0f) {
            return Offset.Zero
        }
        if (!pulling) sheet.dragStarted()
        pulling = true
        sheet.dragBy(available.y)
        return Offset(0f, available.y)
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        if (!pulling) return Velocity.Zero
        pulling = false
        sheet.settle(available.y, onDismiss)
        return available
    }
}

/** The pill on top of the hub: drag it, or tap it to switch step. A locked hub pulled down closes its editor ([onDismiss]). */
@Composable
private fun HubGrabber(sheet: HubSheetState, hapticEnabled: Boolean, onDismiss: (() -> Unit)?) {
    val haptic = LocalHapticFeedback.current
    val hapticOn by rememberUpdatedState(hapticEnabled)
    val dragState = rememberDraggableState { delta ->
        val before = sheet.expansion
        sheet.dragBy(delta)
        // A tick as the hub passes the point where letting go would switch step
        if (hapticOn && !sheet.locked && (before < 0.5f) != (sheet.expansion < 0.5f)) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }
    val label = stringResource(if (sheet.detent >= 0.5f) Res.string.hub_panel_collapse else Res.string.hub_panel_expand)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(GRABBER_HEIGHT)
            .draggable(
                state = dragState,
                orientation = Orientation.Vertical,
                onDragStarted = { sheet.dragStarted() },
                onDragStopped = { velocity -> sheet.settle(velocity, onDismiss) }
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = !sheet.locked,
                onClickLabel = label,
                role = Role.Button,
                onClick = sheet::toggle
            ),
        contentAlignment = Alignment.Center
    ) {
        // The guide rings the handle with a little room around it, not the whole width it can be touched on
        Box(
            Modifier.width(92.dp).height(GRABBER_HEIGHT - 8.dp).guideAnchor(GuideTip.WorkoutHubPill, enabled = !sheet.locked),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(rememberRedesignColors().onVariant.copy(alpha = 0.4f))
            )
        }
    }
}

/**
 * Part of the hub that leaves as it shrinks: fully there from [to] up, gone at [from] and below, and in
 * between it collapses and fades with the finger. [gap] and [gapBelow] are the space above and under it, which
 * go with it (nothing is left over when the content itself is empty).
 */
@Composable
fun HubSlot(
    expansion: () -> Float,
    from: Float,
    to: Float,
    modifier: Modifier = Modifier,
    gap: Dp = 0.dp,
    gapBelow: Dp = 0.dp,
    content: @Composable () -> Unit
) {
    // Once it is gone it is not composed at all, so nothing invisible can be reached by touch or by a screen reader
    val gone by remember(expansion, from) { derivedStateOf { expansion() <= from } }
    if (gone) return
    Box(modifier = modifier.hubSlotLayout(expansion, from, to, gap, gapBelow)) { content() }
}

// No clip: one placed after the layout only cut the content at its own edges (never the collapsing slot), and so it
// cut the glass buttons of the workout nav as they swelled and stretched under the finger
private fun Modifier.hubSlotLayout(expansion: () -> Float, from: Float, to: Float, gap: Dp, gapBelow: Dp): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
        val t = HubMotion.eased(expansion(), from, to)
        val gapPx = if (placeable.height > 0) gap.roundToPx() else 0
        val gapBelowPx = if (placeable.height > 0) gapBelow.roundToPx() else 0
        layout(placeable.width, ((placeable.height + gapPx + gapBelowPx) * t).roundToInt()) {
            placeable.placeWithLayer(0, gapPx) { alpha = t }
        }
    }

private fun Modifier.hubSpace(expansion: () -> Float, closed: Dp, open: Dp): Modifier =
    layout { _, constraints ->
        layout(constraints.minWidth, lerp(closed, open, expansion()).roundToPx()) {}
    }
