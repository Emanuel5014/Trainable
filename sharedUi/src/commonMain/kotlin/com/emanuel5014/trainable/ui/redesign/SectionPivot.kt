package com.emanuel5014.trainable.ui.redesign

import com.emanuel5014.trainable.ui.components.NavBarActionManager
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.TargetedFlingBehavior
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.requireLayoutCoordinates
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.emanuel5014.trainable.data.model.AppStyle
import com.emanuel5014.trainable.ui.components.BottomBarManager
import com.emanuel5014.trainable.ui.components.ProvideMainPager
import com.emanuel5014.trainable.ui.screens.onboarding.rememberReduceMotion
import com.emanuel5014.trainable.ui.splash.SplashLanding
import com.emanuel5014.trainable.ui.theme.LocalAppLook
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sign

/** The numbers of the change of section, apart from the screen so they can be tested. Times in ms, distances in dp. */
object PivotMath {
    /** The whole of it, the fade of the background last. */
    const val TOTAL = 740f
    const val ACTION = 420f
    const val STEP = 22f
    const val MAX_STEPS = 8
    const val MATERIAL_DELAY = 60f
    const val MATERIAL_TRAVEL = 56f
    const val LEAVE = 340f
    const val LEAVE_TRAVEL = 48f
    const val SMALL_TITLE_TRAVEL = 44f

    /** A drag this long changes section when the finger leaves. */
    const val THRESHOLD = 56f

    /** A quick flick (dp/s) changes it sooner, once past [FLICK_TRAVEL]. */
    const val FLICK = 500f
    const val FLICK_TRAVEL = 14f

    /** Where [time] is between [from] and [from] + [length], from 0 to 1. */
    fun part(time: Float, from: Float, length: Float): Float = ((time - from) / length).coerceIn(0f, 1f)

    /** The way to go (-1 back, 0 stay, 1 on) for a finger that moved the page by [travel] with [speed], both towards the next section. */
    fun release(travel: Float, speed: Float): Int {
        val way = sign(travel).toInt()
        return when {
            // Thrown back the way it came: the user changed their mind
            abs(speed) >= FLICK && sign(speed).toInt() != way -> 0
            abs(travel) >= THRESHOLD -> way
            abs(speed) >= FLICK && abs(travel) >= FLICK_TRAVEL -> way
            else -> 0
        }
    }

    /** The section [way] steps from [section] among [count], going round: after the last one comes the first. */
    fun next(section: Int, way: Int, count: Int): Int = ((section + way) % count + count) % count
}

/** What a section is doing while they change. */
internal enum class PivotRole { Hidden, Shown, Entering, Leaving }

/**
 * The change of section, as the design draws it: the pages never slide. The finger moves the content and the title of the one
 * on screen; on release the strip of the titles goes on to the next one, the old content goes away a little further
 * and every element of the new page comes in by itself, from the top down.
 *
 * The pager underneath still owns the gesture and the page number, for the nav bar, the rows and the guide; its
 * pages are held still and only told when to go ([SectionPager]). Everything that moves reads [time], in the drawing phase.
 */
@Stable
class SectionPivot internal constructor(private val pager: PagerState, private val scope: CoroutineScope) {
    internal var density: Density = Density(1f)
    internal var material = false
    internal var reduceMotion = false
    internal val pages = List(pager.pageCount) { PivotPage(this, it) }

    /** The section on top, and the one it took the place of while that is still going away. */
    var shown by mutableIntStateOf(pager.currentPage)
        private set
    internal var leaving by mutableIntStateOf(-1)
        private set
    internal var way by mutableIntStateOf(1)
        private set
    internal var time by mutableFloatStateOf(PivotMath.TOTAL)
        private set

    /** How far the finger (or the way back from it) has moved the section on top, in px. */
    internal val drag: Float get() = if (held) base - travelled() - past else rest

    /** The strip of the titles while two sections change: where it started from, and how far it goes ([TitleStripMath]). */
    private var titlesFrom = 0f
    private var titlesStep = 0f
    private var neighbours = true
    private var heldInk = 1f
    private var comingInk = 0f
    private var heldSight = 1f
    private var heldAfter = 0f
    private var onwards = false

    private var held by mutableStateOf(false)
    private var flinging by mutableStateOf(false)
    private var rest by mutableFloatStateOf(0f)
    private var past by mutableFloatStateOf(0f)
    private var base = 0f
    private var clock: Job? = null
    private var back: Job? = null

    internal fun role(page: Int): PivotRole = when (page) {
        shown -> if (leaving >= 0) PivotRole.Entering else PivotRole.Shown
        leaving -> PivotRole.Leaving
        else -> PivotRole.Hidden
    }

    private val pageWidth get() = pager.layoutInfo.pageSize.coerceAtLeast(1)

    /** Where the pager put [page], to hold it still. */
    internal fun pagerOffset(page: Int): Int =
        (page - pager.currentPage) * pager.layoutInfo.pageSize - (pager.currentPageOffsetFraction * pager.layoutInfo.pageSize).roundToInt()

    private fun travelled(): Float = (pager.currentPage + pager.currentPageOffsetFraction - shown) * pageWidth

    /** A finger has taken the pages, from the pager itself or from a row that gives its swipe to it. */
    fun grab() {
        if (held) return
        back?.cancel()
        base = travelled() + rest
        past = 0f
        held = true
    }

    /** What the pager could not scroll, at the two ends: the sections go round, so the content follows there too. */
    fun pullPast(delta: Float) {
        if (held) past += delta
    }

    /** The finger is gone at [velocity] px/s towards the next section: where the pages go from here. */
    private fun letGo(velocity: Float): Int {
        rest = drag
        held = false
        val px = density.density
        val step = PivotMath.release(-rest / px, velocity / px)
        if (step != 0) {
            val target = PivotMath.next(shown, step, pager.pageCount)
            change(target, step)
            return target
        }
        back?.cancel()
        back = scope.launch { animate(rest, 0f, animationSpec = tween(RedesignMotion.PAGE, easing = RedesignMotion.Enter)) { value, _ -> rest = value } }
        return shown
    }

    private fun titlesTurn(): Float = if (leaving < 0) 1f else RedesignMotion.Smooth.transform(PivotMath.part(time, 0f, TitleStripMath.LENGTH))

    /** Where the strip is from the place of the title of [shown]. */
    private fun titlesShift(): Float = drag + if (leaving < 0) 0f else titlesFrom * (1f - titlesTurn())

    internal fun titlesShift(page: Int): Float = when (role(page)) {
        PivotRole.Hidden -> 0f
        PivotRole.Leaving -> titlesShift() - titlesStep
        else -> titlesShift()
    }

    /** How close the finger has brought the title before or after that of [shown]. */
    private fun titlesNear(): Float {
        val at = drag
        if (at == 0f) return 0f
        val way = if (at < 0f) 1 else -1
        val own = pages[shown]
        val coming = own.neighbour(way)
        return TitleStripMath.near(at, TitleStripMath.step(
            way, true, own.titleWidth, own.headWidth, coming.titleWidth, coming.headWidth, TitleStripMath.GAP * density.density, pageWidth
        ))
    }

    internal fun titleInk(page: Int, title: StripTitle): TitleInk = when (role(page)) {
        PivotRole.Entering -> {
            val held = TitleStripMath.shown(title, drag / density.density, titlesNear())
            if (title == StripTitle.Before || title == StripTitle.After) held
            else {
                // Taken by the finger again while it was still coming in: both at once
                val own = TitleStripMath.entering(title, way, neighbours, titlesTurn(), heldSight, heldInk, comingInk, heldAfter)
                own.copy(ink = if (title == StripTitle.Own) own.ink * held.ink else max(own.ink, held.ink))
            }
        }
        PivotRole.Leaving -> TitleStripMath.leaving(title, way, neighbours, titlesTurn(), pages[shown].titlesInSight(), heldInk)
        else -> TitleStripMath.shown(title, drag / density.density, titlesNear())
    }

    /** The strip goes on from where it is, also when it was still on its way to the section that now leaves. */
    private fun holdTitles(target: Int, direction: Int) {
        val at = titlesShift()
        val old = pages[shown]
        val new = pages[target]
        heldInk = titleInk(shown, StripTitle.Own).ink
        heldSight = old.titlesInSight()
        heldAfter = TitleStripMath.uncovered(at / density.density)
        neighbours = target == PivotMath.next(shown, direction, pager.pageCount)
        comingInk = if (neighbours) titleInk(shown, if (direction > 0) StripTitle.Next else StripTitle.Before).ink else 0f
        titlesStep = direction * TitleStripMath.step(
            direction, neighbours, old.titleWidth, old.headWidth, new.titleWidth, new.headWidth, TitleStripMath.GAP * density.density, pageWidth
        )
        titlesFrom = titlesStep + at
    }

    /** The grey title was tapped: the section comes from there, also from the last one to the first. */
    internal fun towardsNext() {
        onwards = true
    }

    private fun change(target: Int, direction: Int) {
        back?.cancel()
        pages[shown].hold()
        holdTitles(target, direction)
        way = direction
        leaving = shown
        shown = target
        rest = 0f
        clock?.cancel()
        if (reduceMotion) {
            time = PivotMath.TOTAL
            leaving = -1
            return
        }
        time = 0f
        pages[target].line()
        clock = scope.launch {
            val start = withFrameNanos { it }
            while (time < PivotMath.TOTAL) withFrameNanos { now -> time = ((now - start) / 1_000_000f).coerceAtMost(PivotMath.TOTAL) }
            leaving = -1
        }
    }

    /** Keeps up with the pager: the finger on it, and whoever scrolls it to another page (the bar, the titles, the guide). */
    internal suspend fun watch() {
        snapshotFlow {
            when {
                held || flinging -> -1
                pager.isScrollInProgress -> pager.targetPage
                pager.currentPageOffsetFraction == 0f -> pager.currentPage
                else -> -1
            }
        }.collect { target ->
            if (target < 0 || target == shown) return@collect
            val asked = onwards && target == PivotMath.next(shown, 1, pager.pageCount)
            onwards = false
            change(target, if (asked || target > shown) 1 else -1)
        }
    }

    internal suspend fun watchFinger() {
        pager.interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is DragInteraction.Start -> grab()
                // Every drag ends in a fling; one cut short before it must not leave the page in the middle
                is DragInteraction.Stop, is DragInteraction.Cancel -> scope.launch {
                    repeat(2) { withFrameNanos { } }
                    if (held && !flinging && !pager.isScrollInProgress) pager.scroll { with(fling) { performFling(0f) } }
                }
            }
        }
    }

    /** Ends every swipe: it decides the section at once and takes the pager there out of sight. */
    val fling: TargetedFlingBehavior = object : TargetedFlingBehavior {
        override suspend fun ScrollScope.performFling(initialVelocity: Float, onRemainingDistanceUpdated: (Float) -> Unit): Float {
            // A list that stops at its top or bottom offers the pager what is left of its fling, and springs back only once
            // the pager is done: with the pages in their place there is nothing to wait for
            if (!held && pager.currentPage == shown && abs(pager.currentPageOffsetFraction) * pageWidth < 0.5f) return initialVelocity
            flinging = true
            try {
                // Without a finger on the pages this only finishes a move that was stopped
                val target = if (held) letGo(initialVelocity) else shown
                val rest = ((target - pager.currentPage) - pager.currentPageOffsetFraction) * pageWidth
                onRemainingDistanceUpdated(rest)
                var gone = 0f
                animate(0f, rest, animationSpec = tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth)) { value, _ ->
                    gone += scrollBy(value - gone)
                }
                onRemainingDistanceUpdated(0f)
            } finally {
                flinging = false
            }
            return 0f
        }
    }
}

/** One section inside [SectionPivot]: what its elements need to come in and go out. */
@Stable
internal class PivotPage(val pivot: SectionPivot, val index: Int) {
    var coordinates: LayoutCoordinates? = null

    /** The big title, for the sections that show it beside their own. */
    var title by mutableStateOf("")

    /** Width of the big title, and of it with the grey one: how far the strip goes to the next one. */
    var titleWidth = 0
    var headWidth = 0

    /** How much of the big title is still there while the page scrolls under the bar. */
    var titlesInSight: () -> Float = { 1f }

    /** Width of the control at the right of the top bar; 0 when the section has none. */
    var actionWidth by mutableIntStateOf(0)
    val items = mutableListOf<PivotItemNode>()
    val role: PivotRole get() = pivot.role(index)

    fun neighbour(way: Int): PivotPage = pivot.pages[PivotMath.next(index, way, pivot.pages.size)]
    fun titleShift(): Float = pivot.titlesShift(index)
    fun titleInk(title: StripTitle): TitleInk = pivot.titleInk(index, title)

    /** Gives every element on screen its turn, from the top down. */
    fun line() {
        val page = coordinates?.takeIf { it.isAttached } ?: return
        val seen = items.mapNotNull { item -> item.locate(page)?.let { item to it } }
            .sortedWith(compareBy({ it.second.y }, { it.second.x }))
        seen.forEachIndexed { turn, (item, _) -> item.turn = min(turn, PivotMath.MAX_STEPS) }
    }

    /** The elements start to leave from where they are, also when they were still coming in. */
    fun hold() = items.forEach { it.hold() }
}

internal val LocalPivotPage = staticCompositionLocalOf<PivotPage?> { null }

/**
 * The sections drawn all at once, one over the other, while the launch screen still covers them (iOS): what a page
 * needs to be drawn (its recorded layers, the GPU programs of its cards and texts) is made there, not at the first
 * change of section. Never on while the pages can be seen.
 */
object SectionWarmUp {
    var active by mutableStateOf(false)

    /**
     * Whether a section out of sight is left out of the drawing. Where every frame is recorded as one picture (iOS) a
     * layer with no alpha is still gone through at each frame, four pages of work for nothing; Android skips it by itself.
     */
    var leavesHiddenOut = false
}

/**
 * The sections of the app one over the other, changed by a swipe anywhere, the bar or the grey title ([SectionPivot]).
 * They are all kept composed, as in any pager of tabs; but each time the pager comes back (the way back from a page
 * builds it again) only the section on screen is made at once, and the ones out of sight follow one step at a time
 * when the page that leaves is gone: five sections built in the first frame of the way back held it still.
 */
@Composable
fun SectionPager(state: PagerState, modifier: Modifier = Modifier, page: @Composable (Int) -> Unit) {
    val scope = rememberCoroutineScope()
    val pivot = remember(state, scope) { SectionPivot(state, scope) }
    val density = LocalDensity.current
    val material = LocalAppLook.current.appStyle == AppStyle.Material
    val reduceMotion = rememberReduceMotion()
    SideEffect {
        pivot.density = density
        pivot.material = material
        pivot.reduceMotion = reduceMotion
    }
    LaunchedEffect(pivot) { pivot.watch() }
    LaunchedEffect(pivot) { pivot.watchFinger() }
    val all = state.pageCount - 1
    var beside by remember { mutableIntStateOf(if (SectionWarmUp.active) all else 0) }
    LaunchedEffect(SectionWarmUp.active) {
        if (SectionWarmUp.active) beside = all
    }
    LaunchedEffect(Unit) {
        if (beside < all) delay(RedesignMotion.PAGE + SECTIONS_WAIT)
        while (beside < all) {
            beside++
            repeat(SECTIONS_APART) { withFrameNanos { } }
        }
    }
    LaunchedEffect(pivot) {
        try {
            snapshotFlow { pivot.shown }.collect { NavBarActionManager.section = it }
        } finally {
            NavBarActionManager.section = null
        }
    }
    val ends = remember(pivot) {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.x != 0f) pivot.pullPast(-available.x)
                return Offset.Zero
            }
        }
    }
    // Rows with quick swipe actions hand fast flicks back to this pager
    ProvideMainPager(state, pivot) {
        HorizontalPager(
            state = state,
            modifier = modifier.fillMaxSize().nestedScroll(ends),
            userScrollEnabled = !BottomBarManager.swipeLocked,
            beyondViewportPageCount = if (SectionWarmUp.active) all else beside,
            flingBehavior = pivot.fling,
            overscrollEffect = null
        ) { index ->
            val own = pivot.pages[index]
            Box(
                Modifier
                    .zIndex(if (pivot.shown == index) 1f else 0f)
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints)
                        layout(placeable.width, placeable.height) {
                            // Held still under the finger; the others stay where the pager keeps them, off the screen
                            val x = if (own.role == PivotRole.Hidden && !SectionWarmUp.active) 0 else -pivot.pagerOffset(index)
                            placeable.place(x, 0)
                        }
                    }
                    .drawWithContent {
                        if (!SectionWarmUp.leavesHiddenOut || own.role != PivotRole.Hidden || SectionWarmUp.active) drawContent()
                    }
                    .graphicsLayer { alpha = if (own.role == PivotRole.Hidden && !SectionWarmUp.active) 0f else 1f }
                    .onPlaced { own.coordinates = it }
            ) { CompositionLocalProvider(LocalPivotPage provides own) { page(index) } }
        }
    }
}

/** After the page that leaves is gone (ms), and the frames between a step of the sections out of sight and the next. */
private const val SECTIONS_WAIT = 150L
private const val SECTIONS_APART = 4

/** What moves and fades for one element of a section that comes in or goes out. */
internal class PivotItemNode(var page: PivotPage?, var still: Boolean) : Modifier.Node(), LayoutModifierNode {
    var turn = PivotMath.MAX_STEPS
    private var left = 0f
    private var width = 0f
    private var screen = 0f
    private var heldX = 0f
    private var heldAlpha = 1f

    override fun onAttach() {
        page?.items?.add(this)
    }

    override fun onDetach() {
        page?.items?.remove(this)
    }

    fun move(to: PivotPage?) {
        if (to === page) return
        page?.items?.remove(this)
        page = to
        if (isAttached) to?.items?.add(this)
    }

    /** Where the element is inside its page, or null when it cannot be seen. */
    fun locate(page: LayoutCoordinates): Offset? {
        val own = requireLayoutCoordinates().takeIf { it.isAttached } ?: return null
        val at = page.localPositionOf(own, Offset.Zero)
        left = at.x
        width = own.size.width.toFloat()
        screen = page.size.width.toFloat()
        turn = PivotMath.MAX_STEPS
        return at.takeIf { it.y < page.size.height && it.y + own.size.height > 0 }
    }

    fun hold() {
        heldX = shiftNow()
        heldAlpha = alphaNow()
    }

    private fun enter(pivot: SectionPivot): Float {
        val delay = turn * PivotMath.STEP + if (pivot.material) PivotMath.MATERIAL_DELAY else 0f
        return RedesignMotion.Enter.transform(PivotMath.part(pivot.time, delay, if (pivot.material) 450f else 420f))
    }

    private fun shiftNow(): Float {
        val page = page ?: return 0f
        val pivot = page.pivot
        return when (page.role) {
            PivotRole.Hidden -> 0f
            PivotRole.Shown -> pivot.drag
            PivotRole.Entering -> {
                // Ritmo comes from right outside the screen, Material from close by with a fade
                val from = when {
                    pivot.material -> PivotMath.MATERIAL_TRAVEL * pivot.density.density
                    pivot.way > 0 -> max(width, screen - left)
                    else -> max(width, left + width)
                }
                pivot.drag + pivot.way * from * (1f - enter(pivot))
            }
            PivotRole.Leaving -> if (still) heldX else heldX - pivot.way * PivotMath.LEAVE_TRAVEL * pivot.density.density *
                RedesignMotion.Leave.transform(PivotMath.part(pivot.time, 0f, PivotMath.LEAVE))
        }
    }

    private fun alphaNow(): Float {
        val page = page ?: return 1f
        val pivot = page.pivot
        return when (page.role) {
            PivotRole.Entering -> if (!pivot.material) 1f else
                RedesignMotion.Enter.transform(PivotMath.part(pivot.time, turn * PivotMath.STEP + PivotMath.MATERIAL_DELAY, 280f))
            PivotRole.Leaving -> heldAlpha * (
                if (still) 1f - LinearOutSlowInEasing.transform(PivotMath.part(pivot.time, 0f, 200f))
                else 1f - RedesignMotion.Leave.transform(PivotMath.part(pivot.time, 0f, PivotMath.LEAVE * 0.62f))
            )
            else -> 1f
        }
    }

    private val layer: GraphicsLayerScope.() -> Unit = {
        // Whole pixels: between two of them the rounded corners inside (a cover in its row in its card) are measured a hair
        // off, each in its own way, and the GPU wants a program for every mix: on iOS the page stops while one is compiled
        translationX = shiftNow().roundToInt().toFloat()
        alpha = alphaNow()
        // The first page of all comes up as the launch screen's logo lands
        if (page?.role == PivotRole.Shown) {
            val risen = SplashLanding.rise(SplashLanding.time, turn)
            if (risen < 1f) {
                translationY = SplashLanding.RISE.dp.toPx() * (1f - risen)
                alpha *= (risen * 1.15f).coerceAtMost(1f)
            }
        }
    }

    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) { placeable.placeWithLayer(0, 0, layerBlock = layer) }
    }
}

private data class PivotItemElement(val page: PivotPage, val still: Boolean) : ModifierNodeElement<PivotItemNode>() {
    override fun create() = PivotItemNode(page, still)
    override fun update(node: PivotItemNode) {
        node.still = still
        node.move(page)
    }
    override fun InspectorInfo.inspectableProperties() { name = "pivotItem" }
}

/**
 * One element of a section (a card, a row, a heading): it comes in on its own when the section opens, and goes out with
 * it. A [still] one fades where it is instead of going along.
 */
fun Modifier.pivotItem(still: Boolean = false): Modifier = composed { LocalPivotPage.current?.let { PivotItemElement(it, still) } ?: Modifier }

/** The drawing behind a section: it stays while the old one's elements leave, then the new one fades over it. */
fun Modifier.pivotBackground(): Modifier = pivotLayer { page ->
    if (page.role == PivotRole.Entering) alpha = PivotMath.part(page.pivot.time, 360f, 360f)
}

/** What belongs to the top of the screen and does not travel: gone at once with the old section, there at once in the new one. */
internal fun Modifier.pivotStill(length: Float = 110f): Modifier = pivotLayer { page ->
    if (page.role == PivotRole.Leaving) alpha = 1f - LinearOutSlowInEasing.transform(PivotMath.part(page.pivot.time, 0f, length))
}

/** The logo is the same in every section: the old one leaves its place to the new without a fade. */
internal fun Modifier.pivotLogo(): Modifier = pivotLayer { page -> if (page.role == PivotRole.Leaving) alpha = 0f }

/**
 * The small title in the top bar, once the big one has scrolled away: the new one comes from the side the pages come from
 * while the old one goes on the same way.
 */
internal fun Modifier.pivotSmallTitle(): Modifier = pivotLayer { page ->
    val pivot = page.pivot
    val travel = pivot.way * PivotMath.SMALL_TITLE_TRAVEL.dp.toPx()
    when (page.role) {
        PivotRole.Entering -> {
            val t = RedesignMotion.Smooth.transform(PivotMath.part(pivot.time, 0f, TitleStripMath.LENGTH))
            translationX = travel * (1f - t)
            alpha = t
        }
        PivotRole.Leaving -> {
            translationX = -travel * RedesignMotion.Smooth.transform(PivotMath.part(pivot.time, 0f, TitleStripMath.LENGTH))
            alpha = 1f - LinearOutSlowInEasing.transform(PivotMath.part(pivot.time, 0f, 220f))
        }
        else -> Unit
    }
}

private fun Modifier.pivotLayer(block: GraphicsLayerScope.(PivotPage) -> Unit): Modifier = composed {
    val page = LocalPivotPage.current ?: return@composed Modifier
    Modifier.graphicsLayer { block(page) }
}

/**
 * The control at the right of a section's top bar, [width] wide. Between two sections that both have one it is the same
 * shape getting wider or closing into a circle; where only one has it, it grows in or shrinks out in place.
 */
internal fun Modifier.pivotAction(width: Dp): Modifier = composed {
    val page = LocalPivotPage.current
    if (page == null) Modifier.layout { measurable, constraints ->
        val w = width.roundToPx()
        val placeable = measurable.measure(constraints.copy(minWidth = w, maxWidth = w))
        layout(w, placeable.height) { placeable.place(0, 0) }
    } else Modifier
        .graphicsLayer {
            val pivot = page.pivot
            when (page.role) {
                PivotRole.Entering -> if (pivot.pages[pivot.leaving].actionWidth == 0) {
                    val t = RedesignMotion.Enter.transform(PivotMath.part(pivot.time, 60f, 300f))
                    grown(0.8f + 0.2f * t, t)
                }
                PivotRole.Leaving -> if (pivot.pages[pivot.shown].actionWidth == 0) {
                    val t = LinearOutSlowInEasing.transform(PivotMath.part(pivot.time, 0f, 200f))
                    grown(1f - 0.2f * t, 1f - t)
                } else alpha = 1f - LinearOutSlowInEasing.transform(PivotMath.part(pivot.time, 0f, 110f))
                else -> Unit
            }
        }
        .layout { measurable, constraints ->
            val own = width.roundToPx()
            page.actionWidth = own
            val old = if (page.role == PivotRole.Entering) page.pivot.pages[page.pivot.leaving].actionWidth else 0
            val w = if (old == 0) own
            else (old + (own - old) * RedesignMotion.Enter.transform(PivotMath.part(page.pivot.time, 0f, PivotMath.ACTION))).roundToInt()
            val placeable = measurable.measure(constraints.copy(minWidth = w, maxWidth = w))
            // It keeps to the right edge while its width changes
            layout(own, placeable.height) { placeable.place(own - w, 0) }
        }
}

private fun GraphicsLayerScope.grown(scale: Float, alpha: Float) {
    transformOrigin = TransformOrigin.Center
    scaleX = scale
    scaleY = scale
    this.alpha = alpha
}

/** What is inside the control of [pivotAction]: it comes back once the shape is nearly its own. */
internal fun Modifier.pivotActionContent(): Modifier = pivotLayer { page ->
    val pivot = page.pivot
    if (page.role == PivotRole.Entering) {
        val old = pivot.pages[pivot.leaving].actionWidth
        if (old > 0 && old != page.actionWidth) alpha = LinearOutSlowInEasing.transform(PivotMath.part(pivot.time, if (page.actionWidth > old) 231f else 110f, 220f))
    }
}
