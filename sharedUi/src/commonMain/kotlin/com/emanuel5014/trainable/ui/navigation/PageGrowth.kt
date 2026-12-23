package com.emanuel5014.trainable.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.util.lerp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.navigation.NavBackStackEntry
import com.emanuel5014.trainable.ui.screens.onboarding.rememberReduceMotion
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * A page that opens out of what was tapped on the one before (a routine on the Dashboard or in Routines) and, if
 * asked, closes back into it, as a sheet out of its button (the + of the widgets): the card's outline opens to the whole
 * screen in the redesign's own motion, what the card shows fades in the middle of it and the page comes up in it from a
 * little smaller than the card. What it opens out of is marked with [pageOrigin] under a key, so that it is found again where it is
 * when the page closes, even though the page under has been drawn anew meanwhile.
 *
 * The NavHost asks [enter], [exit], [popEnter] and [popExit] for its transitions, and the page is drawn in
 * [GrowingPage]; its growth follows the NavHost's own transition, so the back gesture of Android moves it as well.
 */
object PageGrowth {
    private class Growth(
        val key: String, val corner: Dp, val fill: Color, val page: Color, val material: Boolean, val closesBack: Boolean, val start: Rect
    ) {
        /** Grown once: coming back to it from a page above, it is simply there. */
        var done = false
    }

    private class Launch(val growth: Growth, val at: TimeMark)

    /** Whether the page has what it shows: one still loading tells it with [Loading]. */
    private class Readiness {
        var ready by mutableStateOf(true)
    }

    private val LocalReadiness = staticCompositionLocalOf<Readiness?> { null }

    /** At most this long a growth waits for its page to load. */
    private const val READY_MS = 1500L

    /**
     * Said by a page while it is [loading] what it shows: if it is growing out of a card, it waits for it, so the
     * card opens on the page itself rather than on its loading, and the heavy first frame of it comes before the motion.
     */
    @Composable
    fun Loading(loading: Boolean) {
        val readiness = LocalReadiness.current ?: return
        SideEffect { readiness.ready = !loading }
    }

    private val places = HashMap<String, LayoutCoordinates>()
    private val pictures = HashMap<String, GraphicsLayer>()

    /** The card the page is standing in for, hidden on the page under while it is the page. */
    private var covering by mutableStateOf<String?>(null)
    /** The page that hid it last. */
    private var coveringFor: String? = null
    private var pending: Launch? = null
    private val grown = HashMap<String, Growth>()
    private val closing = HashSet<String>()

    /** A launch not followed by a navigation soon after (a dialog came in between) is forgotten. */
    private const val LAUNCH_MS = 1000L

    /** At most this long the NavHost waits for the motion; far more than it ever needs. */
    private const val HOLD_MS = 4000
    /** As a sheet out of its button ([com.emanuel5014.trainable.ui.redesign.IconButtonOrigin]). */
    private const val OPEN_MS = RedesignMotion.PAGE
    private const val CLOSE_MS = RedesignMotion.BACK

    internal fun placed(key: String, at: LayoutCoordinates) {
        places[key] = at
    }

    internal fun pictured(key: String, picture: GraphicsLayer?) {
        if (picture == null) pictures -= key else pictures[key] = picture
    }

    internal fun covers(key: String) = covering == key

    private fun bounds(key: String): Rect? =
        places[key]?.takeIf { it.isAttached && it.size.width > 0 && it.size.height > 0 }?.let { Rect(it.positionOnScreen(), it.size.toSize()) }

    /**
     * The next page opens out of what is marked [key], a shape of [corner] filled with [fill] on a [page] of that
     * colour, moving as [material] does; with [closesBack] it also closes back into it. Called right before navigating;
     * nothing happens if the mark is not on the screen.
     */
    fun launch(key: String, corner: Dp, fill: Color, page: Color, material: Boolean, closesBack: Boolean) {
        val at = bounds(key) ?: return
        pending = Launch(Growth(key, corner, fill, page, material, closesBack, at), TimeSource.Monotonic.markNow())
    }

    private fun claim(target: NavBackStackEntry) {
        val launch = pending ?: return
        pending = null
        if (launch.at.elapsedNow().inWholeMilliseconds <= LAUNCH_MS && target.id !in grown) grown[target.id] = launch.growth
    }

    private fun growing(entry: NavBackStackEntry) = grown[entry.id]?.done == false
    private fun closesBack(entry: NavBackStackEntry) = grown[entry.id]?.closesBack == true

    fun AnimatedContentTransitionScope<NavBackStackEntry>.enter(otherwise: EnterTransition): EnterTransition {
        claim(targetState)
        return if (growing(targetState)) EnterTransition.None else otherwise
    }

    fun AnimatedContentTransitionScope<NavBackStackEntry>.exit(otherwise: ExitTransition): ExitTransition {
        claim(targetState)
        // Going on to another page from it is not closing it
        closing -= initialState.id
        return if (growing(targetState)) ExitTransition.KeepUntilTransitionsFinished else otherwise
    }

    fun AnimatedContentTransitionScope<NavBackStackEntry>.popEnter(otherwise: EnterTransition): EnterTransition =
        if (closesBack(initialState)) EnterTransition.None else otherwise

    fun AnimatedContentTransitionScope<NavBackStackEntry>.popExit(otherwise: ExitTransition): ExitTransition {
        if (!closesBack(initialState)) return otherwise
        closing += initialState.id
        return ExitTransition.KeepUntilTransitionsFinished
    }

    /** The page of [entry], grown out of what it was opened from, if it was; drawn as it is otherwise. */
    @OptIn(ExperimentalAnimationApi::class)
    @Composable
    fun AnimatedVisibilityScope.GrowingPage(entry: NavBackStackEntry, content: @Composable () -> Unit) {
        // Claimed by the NavHost's transitions, which it asks before it draws the page
        val growth = grown[entry.id]
        val still = rememberReduceMotion()
        var stopped by remember { mutableStateOf(false) }
        DisposableEffect(entry) {
            val watch = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_STOP) stopped = true
                if (event == Lifecycle.Event.ON_START) stopped = false
                if (event == Lifecycle.Event.ON_DESTROY) {
                    grown -= entry.id
                    closing -= entry.id
                }
            }
            entry.lifecycle.addObserver(watch)
            onDispose { entry.lifecycle.removeObserver(watch) }
        }
        if (growth == null || still) {
            growth?.done = true
            return content()
        }
        fun wanted(state: EnterExitState) = when (state) {
            EnterExitState.PreEnter -> if (growth.done) 1f else 0f
            EnterExitState.Visible -> 1f
            EnterExitState.PostExit -> if (entry.id in closing) 0f else 1f
        }
        // The back gesture moves the NavHost's transition by hand: then the page follows it, as the finger goes
        @Suppress("RestrictedApi")
        val seeking = transition.isSeeking
        val byHand by transition.animateFloat(
            transitionSpec = { tween(if (targetState == EnterExitState.PostExit) CLOSE_MS else OPEN_MS, easing = RedesignMotion.Fade) },
            label = "pageGrowthByHand"
        ) { wanted(it) }
        // Otherwise the page moves on its own clock, once the screen draws smoothly again: the first frame of a page
        // (and of the one under it, when it closes) can take longer than the whole motion, which would go unseen
        val shown = remember { Animatable(wanted(transition.currentState)) }
        val readiness = remember { Readiness() }
        // Back while it is still opening: the NavHost does not turn to the page under then, it winds its transition
        // back for as long as it has run and drops the page at the end, telling nothing here. The entry stopping
        // while it comes in says so, and the page closes into what it came out of in that time
        val turned = remember { booleanArrayOf(false) }
        if (!stopped) turned[0] = false
        else if (transition.currentState == EnterExitState.PreEnter && transition.targetState == EnterExitState.Visible) turned[0] = true
        val back = turned[0]
        var backDone by remember { mutableStateOf(false) }
        val want = if (back) 0f else wanted(transition.targetState)
        var reached by remember { mutableFloatStateOf(shown.value) }
        val moving = !seeking && (reached != want || back && !backDone)
        // Holds the NavHost's transition, and with it this page and the one under, until the motion has been seen
        @Suppress("UNUSED_VARIABLE")
        val hold by transition.animateFloat(
            transitionSpec = { if (moving) tween(HOLD_MS) else snap() },
            label = "pageGrowthHold"
        ) { state -> if (moving && state == transition.targetState) 1f else 0f }
        LaunchedEffect(seeking) {
            if (seeking) snapshotFlow { byHand }.collect { shown.snapTo(it) }
        }
        LaunchedEffect(want, seeking) {
            if (seeking) return@LaunchedEffect
            if (shown.value != want) {
                if (want == 1f) withTimeoutOrNull(READY_MS) { snapshotFlow { readiness.ready }.first { it } }
                // Turned back, the page under is there already and there is no time to wait
                if (!back) waitForSmoothFrames()
                covering = growth.key
                coveringFor = entry.id
                if (want == 1f) shown.animateTo(1f, tween(OPEN_MS, easing = RedesignMotion.spatial(growth.material)))
                else shown.animateTo(0f, tween(if (back) (CLOSE_MS * shown.value.coerceIn(0f, 1f)).toInt() else CLOSE_MS, easing = RedesignMotion.Back))
                // The card is itself again: it is drawn on the page under before this one goes, or iOS leaves a hole
                if (covering == growth.key) covering = null
                repeat(3) { withFrameNanos { } }
            }
            reached = want
            backDone = back
            if (want == 1f) growth.done = true
        }
        // Dropped before its motion ended (turned back right after the tap): the card must not stay hidden
        DisposableEffect(entry) {
            onDispose { if (coveringFor == entry.id && covering == growth.key) covering = null }
        }
        // Read while drawing only, so the motion does not compose the page again on every frame
        val progress: () -> Float = { if (seeking) byHand else shown.value }
        val opening = want == 1f
        var page by remember { mutableStateOf<LayoutCoordinates?>(null) }
        // The outline now, in this page: from the card (where it is now, so it closes into it even if the page under
        // has moved) to the whole page
        fun DrawScope.outline(grown: Float, area: LayoutCoordinates): Rect {
            val from = (bounds(growth.key) ?: growth.start).translate(-area.positionOnScreen())
            return lerp(from, Rect(Offset.Zero, size), grown)
        }
        Box(
            Modifier
                .fillMaxSize()
                .onGloballyPositioned { page = it }
                .drawWithContent {
                    val grown = progress()
                    if (grown >= 1f) return@drawWithContent drawContent()
                    // Not placed yet: nothing to show, rather than the whole page
                    val area = page?.takeIf { it.isAttached } ?: return@drawWithContent
                    val at = outline(grown, area)
                    val corner = lerp(growth.corner.toPx(), 0f, grown.coerceIn(0f, 1f))
                    clipPath(Path().apply { addRoundRect(RoundRect(at, CornerRadius(corner))) }) {
                        // The card's colour gives way to the page's, and the page comes up in it
                        drawRect(androidx.compose.ui.graphics.lerp(growth.fill, growth.page, grown.coerceIn(0f, 1f)), at.topLeft, at.size)
                        this@drawWithContent.drawContent()
                        // What the card shows fades in the middle of the outline, as a button's icon does
                        val picture = pictures[growth.key]?.takeIf { !it.isReleased }
                        val left = cardAlpha(grown, opening)
                        if (picture != null && left > 0f) {
                            val card = picture.size
                            translate(at.center.x - card.width / 2f, at.center.y - card.height / 2f) {
                                drawContext.canvas.saveLayer(Rect(0f, 0f, card.width.toFloat(), card.height.toFloat()), Paint().apply { alpha = left })
                                drawLayer(picture)
                                drawContext.canvas.restore()
                            }
                        }
                    }
                }
        ) {
            Box(
                Modifier.fillMaxSize().graphicsLayer {
                    val grown = progress()
                    if (grown >= 1f) return@graphicsLayer
                    val area = page?.takeIf { it.isAttached }
                    if (area == null) {
                        alpha = 0f
                        return@graphicsLayer
                    }
                    // From a little narrower than the card to the whole page, as a sheet's content out of its button; a card
                    // is much wider than tall, so the page keeps its proportions, starts from its top and the outline cuts the rest
                    val from = (bounds(growth.key) ?: growth.start)
                    val at = lerp(from.translate(-area.positionOnScreen()), Rect(Offset.Zero, size), grown)
                    val scale = at.width / size.width * lerp(0.86f, 1f, grown.coerceIn(0f, 1f))
                    alpha = contentAlpha(grown, opening)
                    transformOrigin = TransformOrigin(0f, 0f)
                    scaleX = scale
                    scaleY = scale
                    // The same margin at the sides and at the top
                    val margin = (at.width - size.width * scale) / 2f
                    translationX = at.left + margin
                    translationY = at.top + margin
                }
            ) { CompositionLocalProvider(LocalReadiness provides readiness) { content() } }
        }
    }

    /** The page comes up quickly once the outline leaves the card, and goes before it is the card again. */
    private fun contentAlpha(grown: Float, opening: Boolean) =
        (if (opening) grown / 0.2f else (grown - 0.15f) / 0.2f).coerceIn(0f, 1f)

    /** The card's own drawing goes at once, and is back only at the end. */
    private fun cardAlpha(grown: Float, opening: Boolean) =
        (if (opening) 1f - grown / 0.15f else 1f - (grown - 0.02f) / 0.15f).coerceIn(0f, 1f)

    /** Waits until two frames in a row come quickly (a page being built makes them slow), at most a few frames. */
    private suspend fun waitForSmoothFrames() {
        var last = withFrameNanos { it }
        var smooth = 0
        repeat(8) {
            val now = withFrameNanos { it }
            smooth = if (now - last < SMOOTH_FRAME_NS) smooth + 1 else 0
            last = now
            if (smooth >= 2) return
        }
    }

    private const val SMOOTH_FRAME_NS = 34_000_000L
}

/**
 * On what a page opens out of, under the [key] given to [PageGrowth.launch]: its place and its drawing, which the page
 * shows as it grows out of it. While the page stands in for it, it is not drawn here.
 */
@Composable
fun Modifier.pageOrigin(key: String): Modifier {
    if (rememberReduceMotion()) return this
    val picture = rememberGraphicsLayer()
    DisposableEffect(key, picture) {
        PageGrowth.pictured(key, picture)
        onDispose { PageGrowth.pictured(key, null) }
    }
    return onGloballyPositioned { PageGrowth.placed(key, it) }
        .drawWithContent {
            picture.record { this@drawWithContent.drawContent() }
            if (!PageGrowth.covers(key)) drawLayer(picture)
        }
}
