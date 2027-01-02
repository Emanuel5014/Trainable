package com.emanuel5014.trainable.ui.redesign

import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.util.lerp
import androidx.compose.ui.window.Dialog
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.close
import com.emanuel5014.trainable.ui.glass.LocalPlatformGlass
import com.emanuel5014.trainable.ui.screens.onboarding.rememberReduceMotion
import kotlin.math.roundToInt
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

private val OpenRadius = 36.dp

/** The room the window keeps from the edges of the screen, and from the keyboard. */
private val ScreenEdge = 16.dp
private val SideEdge = 4.dp

/** How far from the sides a window at the bottom of the screen stays. */
private val FloatingWindowSide = 20.dp

/** The same for one in the middle of it, and as wide as that one gets. */
private val CenteredWindowSide = 24.dp
private val MaxCenteredWidth = 360.dp

/** One that opens around a pill at the top of the screen. */
private val IslandSide = 16.dp
private val MaxIslandWidth = 400.dp

/** As wide as it gets on a large screen. */
private val MaxWindowWidth = 480.dp

/** Between the pill, still at the top of its window, and what it has opened. */
private val HeaderGap = 6.dp

private val CloseEasing = CubicBezierEasing(0.3f, 0.7f, 0.2f, 1f)

/** Something on the page (a pill, a chip, a row) that opens into a [PillWindow] and is closed back into. */
@Stable
class PillOrigin {
    var open by mutableStateOf(false)
        private set

    /** The window stands in for it: its own place stays empty. */
    internal var away by mutableStateOf(false)

    /** The text of the page it is on, which its words keep in the window. */
    internal var text = TextStyle.Default

    /** What is marked with it: more than one while one gives way to another. */
    private val places = ArrayList<LayoutCoordinates>()

    fun start() {
        open = true
    }

    internal fun end() {
        open = false
        away = false
    }

    internal fun placed(at: LayoutCoordinates) {
        places.removeAll { it === at || !it.isAttached }
        places += at
    }

    /** Where it is on the screen, null once it is gone from it. */
    internal fun bounds(): Rect? =
        places.lastOrNull { it.isAttached && it.size.width > 0 && it.size.height > 0 }?.let { Rect(it.positionOnScreen(), it.size.toSize()) }
}

/** On what opens into the window of [origin]. */
@Composable
fun Modifier.pillOrigin(origin: PillOrigin): Modifier {
    val text = LocalTextStyle.current
    SideEffect { origin.text = text }
    return onGloballyPositioned(origin::placed).graphicsLayer { alpha = if (origin.away) 0f else 1f }
}

/** Where a [PillWindow] is once it is open. */
enum class PillWindowPlace {
    /** Over its pill, whose words stay at the top of it. */
    Over,

    /**
     * Up from something that floats at the bottom of the screen, frosted as the window is, in the time the bar's button
     * takes to open.
     */
    Up,

    /** In the middle of the screen, as wide as a question, from a button anywhere on it. */
    Center,

    /** Down from a pill at the top of the screen, which stays in the middle of its upper edge: the phone's own island, as it opens. */
    Island
}

/** A body of its own for a [PillWindow], in place of the plain sheet, its line and its shadow. */
interface PillAura {
    /**
     * Drawn under the window, in its coordinates and free to go past its edges. [at] is where the window is on the
     * screen, [open] goes from the pill (0) to the window (1), [alpha] is how much of it is there.
     */
    fun DrawScope.surface(corner: Float, at: Offset, open: Float, alpha: Float)
}

/** The ways out of a [PillWindow]. */
@Stable
class PillWindowControl internal constructor(
    private val closing: (before: () -> Unit, after: () -> Unit) -> Unit, private val leaving: (then: () -> Unit) -> Unit
) {
    /** Back into the pill, which already shows what [before] has changed; [after] comes once it is a pill again. */
    fun close(after: () -> Unit = {}, before: () -> Unit = {}) = closing(before, after)

    /** The window goes away where it is, over what [then] opens. */
    fun leave(then: () -> Unit) = leaving(then)
}

/**
 * The window a pill becomes: from its own place, size, corners and look it widens into the window, and closes back into
 * the pill as it is by then. What was under it blurs as under every other window of the app.
 *
 * [face] is the pill as it is on the page, [header] what it turns into: the same words in the window's ink, which stay
 * at the top and close it. Without a header the face only gives way to the [content].
 */
@Composable
fun PillWindow(
    origin: PillOrigin,
    colors: RedesignColors,
    /** The corners of the pill. */
    radius: Dp,
    /** What a screen reader calls the window. */
    title: String,
    face: @Composable () -> Unit,
    onClosed: () -> Unit = {},
    place: PillWindowPlace = PillWindowPlace.Over,
    header: (@Composable (open: () -> Float) -> Unit)? = null,
    aura: PillAura? = null,
    content: @Composable ColumnScope.(PillWindowControl) -> Unit
) {
    if (!origin.open) return
    val start = remember(origin) { origin.bounds() }
    if (start == null) {
        LaunchedEffect(origin) {
            origin.end()
            onClosed()
        }
        return
    }
    val dismiss = remember { arrayOf({}) }
    Dialog(onDismissRequest = { dismiss[0]() }, properties = flyingWindowProperties()) {
        BareWindow()
        LocalPlatformGlass.current.NoOverlayBlur()
        RedesignText { Grown(origin, start, colors, radius, title, face, onClosed, place, header, aura, { dismiss[0] = it }, content) }
    }
}

@Composable
private fun Grown(
    origin: PillOrigin, start: Rect, colors: RedesignColors, radius: Dp, title: String, face: @Composable () -> Unit, onClosed: () -> Unit,
    place: PillWindowPlace, header: (@Composable (open: () -> Float) -> Unit)?, aura: PillAura?, onDismiss: (() -> Unit) -> Unit,
    content: @Composable ColumnScope.(PillWindowControl) -> Unit
) {
    val scope = rememberCoroutineScope()
    val still = rememberReduceMotion()
    val keyboard = LocalSoftwareKeyboardController.current
    val density = LocalDensity.current
    val upwards = place == PillWindowPlace.Up
    val centered = place == PillWindowPlace.Center
    /** It crosses the screen instead of opening where it is. */
    val travels = upwards || centered
    val island = place == PillWindowPlace.Island

    /** Where this window is on the screen, and the place to go back to. */
    var where by remember { mutableStateOf<Offset?>(null) }
    var home by remember { mutableStateOf(start) }
    var up by remember { mutableStateOf(false) }
    var closing by remember { mutableStateOf(false) }

    val grown = remember { Animatable(0f) }
    val words = remember { Animatable(0f) }
    val veil = remember { Animatable(0f) }
    val there = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        snapshotFlow { where }.filterNotNull().first()
        withFrameNanos {}
        // Seen in the window before it goes from the page: the two are not drawn together
        up = true
        withFrameNanos {}
        withFrameNanos {}
        origin.away = true
        if (still) {
            grown.snapTo(1f)
            words.snapTo(1f)
            veil.snapTo(1f)
            return@LaunchedEffect
        }
        launch { veil.animateTo(1f, tween(RedesignMotion.OPEN, easing = RedesignMotion.Open)) }
        launch { words.animateTo(1f, if (travels || island) tween(240, delayMillis = 110, easing = LinearEasing) else tween(120, delayMillis = 70, easing = LinearEasing)) }
        if (travels || island) grown.animateTo(1f, tween(RedesignMotion.PAGE, easing = RedesignMotion.spatial(colors.material)))
        else grown.animateTo(1f, tween(RedesignMotion.OPEN, easing = RedesignMotion.Open))
    }
    DisposableEffect(Unit) { onDispose { origin.end() } }

    suspend fun goAway() {
        // Seen again on the page under the window, then the window goes
        origin.away = false
        withFrameNanos {}
        withFrameNanos {}
        origin.end()
        onClosed()
    }
    val control = remember {
        PillWindowControl(
            closing = closing@{ before, after ->
                if (closing) return@closing
                closing = true
                keyboard?.hide()
                before()
                scope.launch {
                    // The page has what changed before the window looks for its place in it
                    withFrameNanos {}
                    withFrameNanos {}
                    val back = origin.bounds()
                    if (back != null) home = back
                    // What was saved may change the pill a moment later: the window follows it
                    val follow = launch { while (true) { withFrameNanos {}; origin.bounds()?.let { if (it != home) home = it } } }
                    if (!still) coroutineScope {
                        val length = when (place) {
                            PillWindowPlace.Over -> RedesignMotion.CLOSE
                            PillWindowPlace.Up -> 260
                            PillWindowPlace.Center, PillWindowPlace.Island -> RedesignMotion.BACK
                        }
                        val easing = when (place) {
                            PillWindowPlace.Over -> CloseEasing
                            PillWindowPlace.Up -> RedesignMotion.Leave
                            PillWindowPlace.Center, PillWindowPlace.Island -> RedesignMotion.Back
                        }
                        launch { veil.animateTo(0f, tween(length, easing = RedesignMotion.Leave)) }
                        launch { words.animateTo(0f, tween(100, easing = LinearEasing)) }
                        if (back == null) launch { there.animateTo(0f, tween(length, easing = RedesignMotion.Leave)) }
                        else launch { grown.animateTo(0f, tween(length, easing = easing)) }
                    }
                    follow.cancel()
                    goAway()
                    after()
                }
            },
            leaving = leaving@{ then ->
                if (closing) return@leaving
                closing = true
                keyboard?.hide()
                then()
                scope.launch {
                    if (!still) coroutineScope {
                        launch { veil.animateTo(0f, tween(RedesignMotion.CLOSE, easing = RedesignMotion.Leave)) }
                        launch { there.animateTo(0f, tween(RedesignMotion.CLOSE, easing = RedesignMotion.Leave)) }
                    }
                    goAway()
                }
            }
        )
    }
    onDismiss { control.close() }

    val frost = rememberFrostLayer(veil = true) { veil.value }
    val bars = WindowInsets.statusBars.getTop(density) to WindowInsets.navigationBars.getBottom(density)
    val safe = WindowInsets.safeDrawing
    val direction = LocalLayoutDirection.current
    val keys = keyboardRoom()
    val room = remember { Animatable(0f) }
    LaunchedEffect(keys) { room.animateTo(keys.toFloat(), tween(250, easing = RedesignMotion.Smooth)) }

    val fold = LocalFold.current
    BoxWithConstraints(Modifier.fillMaxSize().onGloballyPositioned { where = it.positionOnScreen() }) {
        val screen = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
        val inset = if (travels) 0.dp else if (island) 12.dp else maxOf(8.dp, OpenRadius - radius)
        /** How tall the open window is, as it was last measured. */
        val full = remember { floatArrayOf(0f) }
        // iOS pushes the whole window up for a field the keyboard would cover: the window stays where it is on the screen
        fun pushed() = where?.y ?: 0f
        // On a bench it stays on its pill's half; one in the middle goes to the lower one, or over the keyboard
        val lower = fold?.across == true && (if (centered) keys == 0 else start.center.y - pushed() > fold.middle)
        val upper = fold?.across == true && !lower
        fun top() = with(density) { maxOf(bars.first + 8.dp.toPx(), if (lower) fold!!.to + ScreenEdge.toPx() else 0f) } - pushed()
        // What floats by the edge of the screen already keeps clear of the system's bar
        fun bottom() = with(density) {
            minOf(screen.height - maxOf(room.value, if (upwards) 0f else bars.second.toFloat()), if (upper) fold!!.from else screen.height) - ScreenEdge.toPx()
        } - pushed()
        val (left, width) = with(density) {
            val margin = Redesign.Margin.toPx()
            val at = start.translate(-(where ?: Offset.Zero))
            val side = when (place) {
                PillWindowPlace.Over -> maxOf(SideEdge.toPx(), minOf(margin, at.left) - inset.toPx())
                PillWindowPlace.Up -> FloatingWindowSide.toPx()
                PillWindowPlace.Center -> CenteredWindowSide.toPx()
                PillWindowPlace.Island -> IslandSide.toPx()
            }
            // What the system leaves of the width: on the iPhone Duo its strip is on one side
            val book = fold?.takeIf { !it.across }
            // In a book it stays on its pill's page; one in the middle goes to the right one
            val onRight = book != null && (centered || at.center.x > book.middle)
            val from = maxOf(safe.getLeft(density, direction).toFloat(), if (onRight) book!!.to else 0f)
            val room = minOf(screen.width - safe.getRight(density, direction), if (book != null && !onRight) book.from else screen.width) - from
            val wide = minOf(room - side * 2, (if (centered) MaxCenteredWidth else if (island) MaxIslandWidth else MaxWindowWidth).toPx())
            val x = when (place) {
                PillWindowPlace.Over -> at.left - inset.toPx()
                PillWindowPlace.Up -> at.right - wide
                PillWindowPlace.Center -> from + (room - wide) / 2
                PillWindowPlace.Island -> at.center.x - wide / 2
            }
            x.coerceIn(from + side, maxOf(from + side, from + room - side - wide)).let { if (wide >= room - side * 2) from + side else it } to wide
        }
        fun rect(): Rect {
            val from = home.translate(-(where ?: Offset.Zero))
            val ins = with(density) { inset.toPx() }
            val y = when (place) {
                PillWindowPlace.Over, PillWindowPlace.Island -> from.top - ins
                PillWindowPlace.Up -> from.bottom - full[0]
                PillWindowPlace.Center -> (if (fold?.across == true) (top() + bottom() - full[0]) / 2 else (screen.height - full[0]) / 2 - pushed())
            }.coerceAtMost(bottom() - full[0]).coerceAtLeast(top())
            val t = grown.value
            return Rect(lerp(from.left, left, t), lerp(from.top, y, t), lerp(from.right, left + width, t), lerp(from.bottom, y + full[0], t))
        }
        val shape = remember(radius, density) { PillShape(with(density) { radius.toPx() }, with(density) { OpenRadius.toPx() }) { grown.value } }
        fun bodyAlpha() = if (upwards) 1f else (grown.value / 0.55f).coerceIn(0f, 1f)
        val close = stringResource(Res.string.close)

        Box(
            Modifier.fillMaxSize()
                .drawBehind { if (!colors.frosted) drawRect(Color.Black, alpha = veil.value * if (colors.material) 0.32f else 0.28f) }
                .pointerInput(Unit) { detectTapGestures { control.close() } }
        )
        // Gone, it is not there for a finger either
        val faceShown by remember { derivedStateOf { grown.value < 0.5f } }
        Layout(
            content = {
                Box(Modifier.graphicsLayer { alpha = (1f - grown.value * 2f).coerceIn(0f, 1f) }.clearAndSetSemantics {}, propagateMinConstraints = true) {
                    if (faceShown) ProvideTextStyle(origin.text) { face() }
                }
                Box(
                    Modifier
                        .graphicsLayer { alpha = (grown.value * 2f).coerceIn(0f, 1f) }
                        .then(if (header != null) Modifier.clickable(interactionSource = null, indication = null, onClickLabel = close) { control.close() } else Modifier)
                ) { if (header != null) ProvideTextStyle(origin.text) { header { grown.value } } }
                Column(
                    Modifier
                        .graphicsLayer { alpha = words.value }
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .animateContentSize(tween(RedesignMotion.OPEN, easing = RedesignMotion.Open))
                ) { content(control) }
            },
            modifier = Modifier
                .layout { measurable, _ ->
                    val window = measurable.measure(Constraints(maxWidth = width.roundToInt(), maxHeight = (bottom() - top()).roundToInt().coerceAtLeast(0)))
                    layout(constraints.maxWidth, constraints.maxHeight) { rect().let { window.place(it.left.roundToInt(), it.top.roundToInt()) } }
                }
                .then(if (aura == null) Modifier else Modifier.drawBehind {
                    val corner = minOf(lerp(radius.toPx(), OpenRadius.toPx(), grown.value), size.minDimension / 2)
                    if (up) with(aura) { surface(corner, rect().topLeft, grown.value.coerceIn(0f, 1f), bodyAlpha() * there.value) }
                })
                .graphicsLayer { alpha = if (up) there.value else 0f }
                .then(if (aura != null || colors.frosted || colors.dark) Modifier else Modifier.graphicsLayer {
                    shadowElevation = 16.dp.toPx() * grown.value
                    this.shape = shape
                })
                .clip(shape)
                .then(if (aura != null) Modifier else Modifier
                    .drawBehind { drawRect(colors.sheetBody, alpha = bodyAlpha()) }
                    .border(0.5.dp, colors.sheetRim.copy(alpha = colors.sheetRim.alpha * veil.value), shape))
                .pointerInput(Unit) { detectTapGestures {} }
                .then(if (frost != null) Modifier.frostedUnder(frost) else Modifier)
                .semantics { paneTitle = title }
        ) { (pill, head, body), constraints ->
            val ins = inset.roundToPx()
            val wide = width.roundToInt()
            val shownHead = if (header == null) null else head.measure(Constraints(maxWidth = wide - ins * 2))
            val headRoom = if (shownHead == null) 0 else ins + shownHead.height + HeaderGap.roundToPx()
            val shownBody = body.measure(Constraints(minWidth = wide, maxWidth = wide, maxHeight = (constraints.maxHeight - headRoom).coerceAtLeast(0)))
            full[0] = (headRoom + shownBody.height).toFloat()
            val shownPill = pill.measure(Constraints.fixed(home.width.roundToInt(), home.height.roundToInt()))
            val now = rect()
            layout(now.width.roundToInt().coerceAtLeast(0), now.height.roundToInt().coerceAtLeast(0)) {
                val moved = (ins * grown.value).roundToInt()
                shownBody.place(0, headRoom)
                // Going across the screen its words keep to the middle of what is opening
                if (centered) shownPill.place((now.width.roundToInt() - shownPill.width) / 2, (now.height.roundToInt() - shownPill.height) / 2)
                else if (island) shownPill.place((now.width.roundToInt() - shownPill.width) / 2, moved)
                else shownPill.place(moved, moved)
                shownHead?.place(if (island) (now.width.roundToInt() - shownHead.width) / 2 else moved, moved)
            }
        }
    }
}

/** From the corners of the pill to the window's. */
private class PillShape(private val rest: Float, private val full: Float, private val grown: () -> Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density) =
        Outline.Rounded(
            RoundRect(
                0f, 0f, size.width, size.height, CornerRadius(minOf(lerp(rest, full, grown()), size.minDimension / 2))
            )
        )
}
