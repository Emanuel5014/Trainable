package com.emanuel5014.trainable.ui.redesign

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.DrawStyle
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.util.lerp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.emanuel5014.trainable.domain.exercise.DurationDigits
import com.emanuel5014.trainable.ui.glass.LocalPlatformGlass
import com.emanuel5014.trainable.ui.screens.onboarding.rememberReduceMotion
import kotlin.math.roundToInt
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private const val FLY_MS = 420
private const val LAND_MS = 250
private const val VEIL_IN_MS = 220
private const val VEIL_OUT_MS = 180

/** Where on its way the pill is at its narrowest, and how much narrower and taller it is there. */
private const val MIDWAY = 0.42f
private const val MID_WIDTH = 0.84f
private const val MID_HEIGHT = 1.16f

private const val FLOWN_SCALE = 1.3f
private val FlownLow = 56.dp
private val FlownTall = 96.dp
private val FlownWide = 232.dp
private val FlownMargin = 24.dp
private val FlownTop = 54.dp
private val OverKeyboard = 44.dp

/** Less than this at the bottom is not a keyboard, only its bar. */
private val KeyboardLeast = 120.dp
private const val KEYBOARD_GUESS = 0.4f

/** How much of the screen the keyboard took the last time, in pixels: the pill goes straight to its place. */
private var lastKeyboard = 0

/** The blur of the app while a value is typed over it, from 0 to 1. The root of the app and its windows draw it ([frostedUnder]). */
object PageBlur {
    internal var amount by mutableFloatStateOf(0f)
}

internal val PageBlurRadius = 20.dp

/** The window the pill flies in: it covers the whole screen, without a veil or an entrance of its own. */
internal expect fun flyingWindowProperties(): DialogProperties

/** Inside that window: takes away what the platform puts around a dialog, its entrance too when [still]. */
@Composable
internal expect fun BareWindow(still: Boolean = true)

/** The room the keyboard takes at the bottom, in pixels, already while it is on its way when the platform knows it. */
@Composable
internal expect fun keyboardRoom(): Int

/** A value that can leave its place to be typed over the keyboard, shared by the place ([place]) and [FlyingValue]. */
@Stable
class ValueFlight {
    /** From the tap on the value until it is back. */
    var open by mutableStateOf(false)
        private set

    /** The value is up there: its own place stays empty. */
    var away by mutableStateOf(false)
        internal set

    /** It is on its way back. */
    var landing by mutableStateOf(false)
        internal set

    private var place: LayoutCoordinates? = null

    fun start() {
        open = true
    }

    internal fun end() {
        open = false
        away = false
        landing = false
    }

    fun placed(at: LayoutCoordinates) {
        place = at
    }

    /** Where the value stands on the screen, null once it is gone from it. */
    internal fun bounds(): Rect? = place?.takeIf { it.isAttached }?.let { Rect(it.positionOnScreen(), it.size.toSize()) }?.takeIf { it.width > 0f && it.height > 0f }
}

/**
 * Types a value over the keyboard: the pill that shows it leaves its place, a little narrower and taller on the way,
 * and stops larger over the keyboard with the whole value selected, while the page blurs behind it. The keyboard's
 * action, the keyboard going away or a touch outside take the value, and the pill goes back with it; the back gesture
 * leaves it as it was.
 *
 * [content] draws what is in the pill as it is in its place; `field` puts the number there, `spread` is how many pixels
 * what stands at the right end has to move to follow the width of the pill.
 */
@Composable
fun FlyingValue(
    flight: ValueFlight,
    /** What is typed over. */
    initial: String,
    /** What the pill shows when it goes back, the new value once it was taken. */
    resting: String,
    description: String,
    colors: RedesignColors,
    radius: Dp,
    body: Color,
    line: Color = Color.Transparent,
    decimal: Boolean = false,
    /** A length of time: its digits come in from the right, grouped like on a timer. What is taken is only the digits. */
    clock: Boolean = false,
    /** What stands faint in the pill while nothing is written in it. */
    hint: String? = null,
    accept: (String) -> Boolean,
    onConfirm: (String) -> Unit,
    content: @Composable BoxScope.(field: @Composable (TextStyle) -> Unit, spread: () -> Float) -> Unit
) {
    if (!flight.open) return
    val start = remember(flight) { flight.bounds() }
    if (start == null) {
        LaunchedEffect(flight) { flight.end() }
        return
    }
    val close = remember { arrayOf<(Boolean) -> Unit>({}) }
    Dialog(onDismissRequest = { close[0](false) }, properties = flyingWindowProperties()) {
        BareWindow()
        LocalPlatformGlass.current.NoOverlayBlur()
        // The text style is the one around the place it leaves: the same letters, the same distances
        Flight(flight, start, initial, resting, description, colors, radius, body, line, decimal, clock, hint, accept, onConfirm, { close[0] = it }, content)
    }
}

@Composable
private fun Flight(
    flight: ValueFlight, from: Rect, initial: String, resting: String, description: String, colors: RedesignColors, radius: Dp, body: Color, line: Color,
    decimal: Boolean, clock: Boolean, hint: String?, accept: (String) -> Boolean, onConfirm: (String) -> Unit, onClose: ((Boolean) -> Unit) -> Unit,
    content: @Composable BoxScope.(field: @Composable (TextStyle) -> Unit, spread: () -> Float) -> Unit
) {
    val scope = rememberCoroutineScope()
    val still = rememberReduceMotion()
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val currentAccept by rememberUpdatedState(accept)
    val currentConfirm by rememberUpdatedState(onConfirm)

    var text by remember { mutableStateOf(TextFieldValue(initial, TextRange(0, initial.length))) }
    var touched by remember { mutableStateOf(false) }
    var closing by remember { mutableStateOf(false) }
    /** Where this window is on the screen, and the place to go back to. */
    var origin by remember { mutableStateOf<Offset?>(null) }
    var home by remember { mutableStateOf(from) }
    /** The place is empty and the pill takes over: its first frames, with the field not settled yet, are not shown. */
    var up by remember { mutableStateOf(false) }

    val flown = remember { Animatable(0f) }
    val veil = remember { Animatable(0f) }
    val frost = remember { Animatable(0f) }
    val there = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        snapshotFlow { origin }.filterNotNull().first()
        withFrameNanos {}
        flight.away = true
        up = true
        focus.requestFocus()
        if (still) {
            flown.snapTo(1f)
            veil.snapTo(1f)
            frost.snapTo(1f)
            PageBlur.amount = 1f
            return@LaunchedEffect
        }
        launch { flown.animateTo(1f, tween(FLY_MS, easing = RedesignMotion.Smooth)) }
        launch { veil.animateTo(1f, tween(VEIL_IN_MS, easing = RedesignMotion.Leave)) { PageBlur.amount = value } }
        launch { frost.animateTo(1f, tween(FLY_MS * 7 / 10, delayMillis = FLY_MS * 3 / 10, easing = RedesignMotion.Leave)) }
    }
    DisposableEffect(Unit) {
        onDispose {
            PageBlur.amount = 0f
            flight.end()
        }
    }

    fun close(take: Boolean) {
        if (closing) return
        closing = true
        if (take && touched && currentAccept(text.text)) currentConfirm(text.text)
        keyboard?.hide()
        scope.launch {
            // The place it left shows the new value before the pill goes back to it
            withFrameNanos {}
            withFrameNanos {}
            if (!still) {
                val back = flight.bounds()
                if (back != null) home = back
                flight.landing = true
                coroutineScope {
                    launch { flown.animateTo(0f, tween(LAND_MS, easing = RedesignMotion.Smooth)) }
                    launch { veil.animateTo(0f, tween(VEIL_OUT_MS, easing = RedesignMotion.Leave)) { PageBlur.amount = value } }
                    launch { frost.animateTo(0f, tween(LAND_MS * 7 / 10, easing = RedesignMotion.Leave)) }
                    if (back == null) launch { there.animateTo(0f, tween(LAND_MS, easing = RedesignMotion.Leave)) }
                }
            }
            PageBlur.amount = 0f
            // The value is in its place again under the pill, then the pill goes
            flight.away = false
            withFrameNanos {}
            withFrameNanos {}
            flight.end()
        }
    }
    onClose(::close)

    val density = LocalDensity.current
    val statusBar = WindowInsets.statusBars.getTop(density)
    BoxWithConstraints(Modifier.fillMaxSize().onGloballyPositioned { origin = it.positionOnScreen() }) {
        val screen = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
        val least = with(density) { KeyboardLeast.roundToPx() }
        val guess = lastKeyboard.takeIf { it in least until (screen.height * 0.7f).toInt() } ?: (screen.height * KEYBOARD_GUESS).roundToInt()
        var room by remember { mutableIntStateOf(guess) }
        val shownRoom = remember { Animatable(guess.toFloat()) }
        val now = keyboardRoom()
        var seen by remember { mutableStateOf(false) }
        LaunchedEffect(now) {
            if (now > least) {
                seen = true
                // It may still be coming up
                delay(50)
                lastKeyboard = now
                room = now
                shownRoom.animateTo(now.toFloat(), tween(LAND_MS, easing = RedesignMotion.Smooth))
            } else if (now == 0 && seen) close(true)
        }

        val corner = with(density) { radius.toPx() }
        val end = remember(screen, from, room, density) { with(density) { flownPlace(from, screen, room.toFloat(), maxOf(FlownTop.toPx(), statusBar + 8.dp.toPx()), this) } }
        val scale = end.height / from.height
        val inside = end.width / scale
        fun pill(): Pair<Rect, Float> {
            // On its way back it follows its place: a sheet comes down with the keyboard
            val at = ((if (flight.landing) flight.bounds() else null) ?: home).translate(-(origin ?: Offset.Zero))
            return flyingShape(at, end.translate(0f, room - shownRoom.value), corner, minOf(end.height / 2, corner * scale), flown.value)
        }

        Box(
            Modifier.fillMaxSize()
                .drawBehind { drawRect(Color.Black, alpha = veil.value * if (colors.material) 0.32f else 0.24f) }
                .pointerInput(Unit) { detectTapGestures { close(true) } }
        )
        Box(Modifier.fillMaxSize().drawBehind {
            // As soon as its place is full again only the words lie over it: two bodies would shine
            if (!up || !flight.away) return@drawBehind
            val (rect, round) = pill()
            fill(rect, round, colors.sheet, frost.value * there.value)
            fill(rect, round, body, there.value)
            fill(rect, round, colors.sheetRim, frost.value * there.value, Stroke(0.5.dp.toPx()))
            if (line.alpha > 0f) fill(rect, round, line, there.value, Stroke(1.dp.toPx()))
        })
        // The text has been in its final place from the start and only its drawing flies: iOS would otherwise push the
        // window up for a field that starts out under the keyboard
        Box(
            Modifier
                .layout { measurable, _ ->
                    val placed = measurable.measure(Constraints.fixed(inside.roundToInt(), from.height.roundToInt()))
                    layout(screen.width.roundToInt(), screen.height.roundToInt()) {
                        placed.placeWithLayer((end.center.x - placed.width / 2f).roundToInt(), (end.center.y - placed.height / 2f).roundToInt()) {
                            scaleX = scale
                            scaleY = scale
                        }
                    }
                }
                .drawWithContent {
                    if (!up) return@drawWithContent
                    val (rect, _) = pill()
                    withTransform({
                        translate((rect.center.x - end.center.x) / scale, (rect.center.y - end.center.y) / scale)
                        scale(lerp(1f, scale, flown.value) / scale, lerp(1f, scale, flown.value) / scale, size.center)
                    }) { this@drawWithContent.drawContent() }
                }
                .graphicsLayer { alpha = there.value }
                .pointerInput(Unit) { detectTapGestures {} }
        ) {
            content(
                { style ->
                    val shown = if (closing) resting else text.text
                    if (shown.isEmpty() && hint != null) Text(
                        hint, Modifier.fillMaxWidth(), style = style, color = colors.onVariant.copy(alpha = HINT_ALPHA), textAlign = TextAlign.Center,
                        maxLines = 1, softWrap = false
                    )
                    if (closing) Text(resting, Modifier.fillMaxWidth(), style = style, textAlign = TextAlign.Center, maxLines = 1, softWrap = false)
                    else CompositionLocalProvider(LocalTextSelectionColors provides TextSelectionColors(colors.action, colors.action.copy(alpha = 0.36f))) {
                        // A lower line, or the selection would reach the name over the number; the digits stay where they were
                        val tight = remember(style) { style.copy(lineHeight = style.fontSize * TIGHT_LINE, textAlign = TextAlign.Center) }
                        val measurer = rememberTextMeasurer()
                        val drop = remember(measurer, style) {
                            fun middle(of: TextStyle) = measurer.measure("0", of).let { it.firstBaseline - it.size.height / 2f }
                            (middle(style) - middle(tight)).roundToInt()
                        }
                        BasicTextField(
                            value = text,
                            onValueChange = { typed ->
                                val kept = if (clock) DurationDigits.clean(typed.text)
                                else typed.text.filter { it.isDigit() || (decimal && it in ".,") }.take(MOST_DIGITS)
                                if (kept != text.text) touched = true
                                text = when {
                                    kept != typed.text -> typed.copy(text = kept, selection = TextRange(kept.length))
                                    // The digits of a clock only come in from the right
                                    clock && typed.selection.collapsed -> typed.copy(selection = TextRange(kept.length))
                                    else -> typed
                                }
                            },
                            modifier = Modifier.offset { IntOffset(0, drop) }.fillMaxWidth().focusRequester(focus).semantics { contentDescription = description },
                            singleLine = true,
                            textStyle = tight,
                            cursorBrush = SolidColor(colors.action),
                            keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number, imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions { close(true) },
                            visualTransformation = if (clock) ClockTransformation else VisualTransformation.None
                        )
                    }
                },
                { (pill().first.width / lerp(1f, scale, flown.value) - inside) / 2 }
            )
        }
    }
}

/** Shows the typed digits grouped like a clock ("3215" as 32:15); the cursor is before the first one or after the last. */
private object ClockTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val shown = DurationDigits.grouped(text.text)
        return TransformedText(AnnotatedString(shown), object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int = if (offset == 0) 0 else shown.length
            override fun transformedToOriginal(offset: Int): Int = if (offset == 0) 0 else text.length
        })
    }
}

/** How faint what is not a value yet is. */
internal const val HINT_ALPHA = 0.5f

private const val MOST_DIGITS = 7
private const val TIGHT_LINE = 1.08f

private fun DrawScope.fill(rect: Rect, radius: Float, color: Color, alpha: Float, style: DrawStyle = Fill) =
    drawRoundRect(color, rect.topLeft, rect.size, CornerRadius(radius), style, alpha.coerceIn(0f, 1f))

/** Where the pill that was at [from] stops: in the middle, larger, over a keyboard that takes [keyboard] of the [screen]. */
internal fun flownPlace(from: Rect, screen: Size, keyboard: Float, top: Float, density: Density): Rect = with(density) {
    val height = (from.height * FLOWN_SCALE).coerceIn(FlownLow.toPx(), FlownTall.toPx())
    val width = minOf(screen.width - 2 * FlownMargin.toPx(), maxOf(from.width * height / from.height, FlownWide.toPx()))
    Rect(Offset((screen.width - width) / 2, maxOf(top, screen.height - keyboard - OverKeyboard.toPx() - height)), Size(width, height))
}

/** The pill at [t] between its place ([start]) and the keyboard ([end]): narrower and taller on the way, with round ends. */
internal fun flyingShape(start: Rect, end: Rect, startRadius: Float, endRadius: Float, t: Float): Pair<Rect, Float> {
    val size = Size(start.width * MID_WIDTH, start.height * MID_HEIGHT)
    val corner = Offset(
        (start.left + end.left) / 2 + (start.width - size.width) / 2 + (end.width - start.width) / 4, (start.top + end.top) / 2
    )
    val middle = Rect(corner, size)
    return if (t < MIDWAY) (t / MIDWAY).let { lerp(start, middle, it) to lerp(startRadius, size.height / 2, it) }
    else ((t - MIDWAY) / (1f - MIDWAY)).let { lerp(middle, end, it) to lerp(size.height / 2, endRadius, it) }
}
