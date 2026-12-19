package com.emanuel5014.trainable.ui.components

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.ui.components.motion.WheelLens
import com.emanuel5014.trainable.ui.components.motion.WheelTurn
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.RedesignText
import com.emanuel5014.trainable.ui.redesign.openRing
import com.emanuel5014.trainable.ui.redesign.sheet
import com.emanuel5014.trainable.ui.redesign.sheetRim
import com.emanuel5014.trainable.ui.components.LocalHapticsSetting
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch

/** The height of a row of a number wheel, and of the capsule around the chosen one. */
internal val WheelRow = 44.dp
internal val WheelBand = 52.dp
/** From the edge of the wheel to that capsule, whose corners so run along those of the wheel. */
internal val WheelBandInset = 8.dp

/** How far an open wheel goes past its tile on each side (half the gap between two), and how far it stays from the edges of the hub. */
private val WheelOut = 4.dp
private val WheelMargin = 8.dp
internal val TileRadius = 28.dp
/** The hub can be much taller, with the editor of a set in it: the wheel then stays around its tile. */
private val WheelMaxHeight = 264.dp

/** How long an open wheel stays after it was turned, so the value can be seen. */
private const val WHEEL_STAYS_MS = 650L

/** A number wheel: the [values] it turns over and where it is, in rows from the first. */
@Stable
internal class NumberWheel(private val scope: CoroutineScope, start: Int) {
    var at by mutableFloatStateOf(start.toFloat())
        private set
    var values by mutableStateOf(emptyList<Float>())
    var format by mutableStateOf<(Float) -> String>({ it.toString() })
    var unit by mutableStateOf("")
    /** The place on the screen of the tile it opens from. */
    var tile by mutableStateOf(Rect.Zero)
    /** Whether the lifter turns it, with the finger or with a push that is not over. */
    var turning by mutableStateOf(false)
        private set
    /** The finger lifted, or a row was tapped: the value the wheel goes to. */
    var onPick: (Float) -> Unit = {}

    /** The row it rests on, or is on its way to. */
    private var target = start
    private var job: Job? = null

    /** A finger is on it: it stops where it is. */
    fun hold() {
        job?.cancel()
        turning = true
    }

    fun dragBy(rows: Float) {
        at = (at - rows).coerceIn(-WheelTurn.GIVE, values.lastIndex + WheelTurn.GIVE)
    }

    /** The finger lifted while it pulled the rows at [velocity], in rows a second: the wheel runs on and stops on a row. */
    fun release(velocity: Float = 0f) = turnTo(WheelTurn.landing(at, velocity, values.lastIndex))

    fun turnTo(index: Int) {
        target = index.coerceIn(0, values.lastIndex.coerceAtLeast(0))
        val end = target.toFloat()
        values.getOrNull(target)?.let(onPick)
        job?.cancel()
        turning = true
        job = scope.launch {
            animate(at, end, animationSpec = tween(WheelTurn.millis(end - at), easing = WheelTurnEasing)) { value, _ -> at = value }
            turning = false
        }
    }

    /** The value changed somewhere else. */
    fun follow(index: Int) {
        if (turning && index == target) return
        job?.cancel()
        turning = false
        target = index
        at = index.toFloat()
    }
}

private val WheelTurnEasing = Easing { 1f - (1f - it) * (1f - it) * (1f - it) }

/**
 * What the bottom hub draws over its content: the number wheels of its tiles, one open at a time, and the rings that
 * the clock of a rest sends out in Material.
 */
@Stable
internal class HubStage(private val scope: CoroutineScope) {
    val wheels = mutableStateListOf<NumberWheel>()
    var open by mutableStateOf<NumberWheel?>(null)
        private set
    /** Where the open wheel is on the screen. */
    var openBounds = Rect.Zero

    private var closing: Job? = null

    fun open(wheel: NumberWheel) {
        closing?.cancel()
        open = wheel
    }

    fun close(after: Long = 0L) {
        closing?.cancel()
        if (after == 0L) open = null
        else closing = scope.launch {
            delay(after)
            open = null
        }
    }

    /** The wheel was turned: it shows where it stopped for a moment and goes back into its tile. */
    fun closeSoon() = close(WHEEL_STAYS_MS)

    fun remove(wheel: NumberWheel) {
        wheels.remove(wheel)
        if (open === wheel) close()
    }
}

internal val LocalHubStage = staticCompositionLocalOf<HubStage?> { null }

/**
 * Turns [wheel] with a vertical drag. [onTurn] is told when the drag starts, [onReleased] when the finger lifts after
 * one, [onTap] when it lifts without: how many rows from the middle it was.
 */
@Composable
internal fun Modifier.turnsWheel(wheel: NumberWheel, onTurn: () -> Unit = {}, onReleased: () -> Unit = {}, onTap: ((rows: Int) -> Unit)? = null): Modifier {
    val turn by rememberUpdatedState(onTurn)
    val released by rememberUpdatedState(onReleased)
    val tap by rememberUpdatedState(onTap)
    val place = remember { arrayOfNulls<LayoutCoordinates>(1) }
    return onGloballyPositioned { place[0] = it }.keepsHubStill().pointerInput(wheel) {
        val slop = WHEEL_SLOP.toPx()
        val row = WheelRow.toPx()
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            // What the finger is on can move under it, while the hub opens: the drag is measured on the screen
            fun onScreen(position: Offset) = place[0]?.takeIf { it.isAttached }?.localToRoot(position) ?: position
            val start = onScreen(down.position)
            val speed = VelocityTracker().apply { addPosition(down.uptimeMillis, start) }
            var last = start.y
            var dragging = false
            var done = false
            if (tap != null) wheel.hold()
            try {
                while (!done) {
                    val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                    val now = onScreen(change.position)
                    speed.addPosition(change.uptimeMillis, now)
                    if (!change.pressed) {
                        if (dragging) {
                            change.consume()
                            wheel.release(speed.calculateVelocity().y / row)
                            released()
                            done = true
                        } else if (!change.isConsumed) tap?.let {
                            change.consume()
                            it(((change.position.y - size.height / 2f) / row).roundToInt())
                            done = true
                        }
                        break
                    }
                    if (!dragging) {
                        if (change.isConsumed) break
                        val moved = now - start
                        if (abs(moved.y) > slop && abs(moved.y) > abs(moved.x)) {
                            dragging = true
                            last = now.y
                            wheel.hold()
                            turn()
                        }
                    }
                    if (dragging) {
                        change.consume()
                        wheel.dragBy((now.y - last) / row)
                        last = now.y
                    }
                }
            } finally {
                // Something else took the finger: the wheel does not stay between two rows
                if (!done && (dragging || tap != null)) {
                    wheel.release()
                    released()
                }
            }
        }
    }
}

private val WHEEL_SLOP = 6.dp

/** A tick for each row that passes the middle while the lifter turns the wheel. */
@Composable
private fun WheelTicks(wheel: NumberWheel) {
    val haptic = LocalHapticFeedback.current
    val on by LocalHapticsSetting.current.collectAsState(initial = true)
    val ticks by rememberUpdatedState(on)
    LaunchedEffect(wheel) {
        snapshotFlow { wheel.at.roundToInt() }.distinctUntilChanged().drop(1).collect {
            if (ticks && wheel.turning) haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
        }
    }
}

/** The weight of the number in a tile and on its wheel. */
internal fun wheelWeight(colors: RedesignColors) = if (colors.material) FontWeight.Normal else FontWeight(350)

/** A size that follows the text size of the phone only so far: a tile and a wheel have no more room than that. */
@Composable
internal fun tileSize(size: Float): TextUnit {
    val scale = LocalDensity.current.fontScale
    return (size * scale.coerceAtMost(1.25f) / scale).sp
}

/** The rows of [wheel], the chosen one in its capsule with the unit; the others shrink and fade away from it. */
@Composable
internal fun WheelRows(wheel: NumberWheel, colors: RedesignColors, modifier: Modifier = Modifier) = Box(modifier, contentAlignment = Alignment.Center) {
    WheelTicks(wheel)
    val (line, tint) = colors.openRing()
    val band = RoundedCornerShape(WheelBand / 2)
    Box(Modifier.padding(horizontal = WheelBandInset).fillMaxWidth().height(WheelBand).background(tint, band).border(1.dp, line, band))
    val middle by remember(wheel) { derivedStateOf { wheel.at.roundToInt() } }
    val style = LocalTextStyle.current.merge(
        TextStyle(fontSize = tileSize(32f), lineHeight = tileSize(38f), fontWeight = wheelWeight(colors))
    )
    Box(
        Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
            drawContent()
            drawRect(
                Brush.verticalGradient(0f to Color.Transparent, WHEEL_FADE to Color.Black, 1f - WHEEL_FADE to Color.Black, 1f to Color.Transparent),
                blendMode = BlendMode.DstIn
            )
        },
        contentAlignment = Alignment.Center
    ) {
        for (index in middle - WHEEL_SIDE..middle + WHEEL_SIDE) key(index) {
            wheel.values.getOrNull(index)?.let { value ->
                Text(
                    wheel.format(value), style = style, color = colors.on, maxLines = 1, softWrap = false,
                    modifier = Modifier.graphicsLayer {
                        val far = index - wheel.at
                        translationY = far * WheelRow.toPx()
                        scaleX = WheelLens.scale(far)
                        scaleY = scaleX
                        alpha = WheelLens.alpha(far)
                    }
                )
            }
        }
    }
    WheelUnit(wheel.unit, colors, Modifier.align(Alignment.CenterEnd).padding(end = 22.dp))
}

@Composable
internal fun WheelUnit(unit: String, colors: RedesignColors, modifier: Modifier) =
    Text(unit, modifier, fontSize = tileSize(13f), lineHeight = tileSize(17f), fontWeight = FontWeight.SemiBold, color = colors.onVariant, maxLines = 1)

/** How many rows there are on each side of the chosen one, and how much of the wheel fades at its ends. */
private const val WHEEL_SIDE = 3
private const val WHEEL_FADE = 0.26f

/** Over the content of the hub: the wheel of the tile being changed, which grows out of it and goes back into it. [radius] is that of the hub. */
@Composable
internal fun HubWheels(stage: HubStage, radius: Dp, colors: RedesignColors, modifier: Modifier = Modifier) {
    var area by remember { mutableStateOf(Rect.Zero) }
    Box(modifier.padding(WheelMargin).onGloballyPositioned { area = it.boundsInRoot() }) {
        stage.wheels.forEach { wheel -> key(wheel) { HubWheel(stage, wheel, { area }, radius - WheelMargin, colors) } }
    }
}

@Composable
private fun HubWheel(stage: HubStage, wheel: NumberWheel, area: () -> Rect, radius: Dp, colors: RedesignColors) {
    val open = stage.open === wheel
    val grown by animateFloatAsState(if (open) 1f else 0f, tween(RedesignMotion.PAGE, easing = RedesignMotion.spatial(colors.material)), label = "wheelGrown")
    val shown by animateFloatAsState(if (open) 1f else 0f, tween(RedesignMotion.PAGE, easing = RedesignMotion.Fade), label = "wheelShown")
    if (!open && shown <= 0.004f) return
    val density = LocalDensity.current
    val place = { area().let { around -> with(density) { wheelPlace(wheel.tile, around, WheelOut.toPx(), WheelMaxHeight.toPx()) } } }
    val shape = remember(wheel, density, radius) {
        GrownShape(
            grown = { grown }, open = with(density) { radius.toPx() }, closed = with(density) { TileRadius.toPx() },
            tile = { place().let { wheel.tile.translate(-it.left, -it.top) } }
        )
    }
    val rim = colors.sheetRim
    Box(
        Modifier
            .layout { measurable, _ ->
                val at = place()
                val placed = measurable.measure(Constraints.fixed(at.width.roundToInt().coerceAtLeast(0), at.height.roundToInt().coerceAtLeast(0)))
                val origin = area().topLeft
                layout(placed.width, placed.height) { placed.place((at.left - origin.x).roundToInt(), (at.top - origin.y).roundToInt()) }
            }
            .onGloballyPositioned { if (stage.open === wheel) stage.openBounds = it.boundsInRoot() }
            .graphicsLayer {
                alpha = shown.coerceIn(0f, 1f)
                clip = true
                this.shape = shape
            }
            .drawWithContent {
                drawRect(if (colors.material) colors.page else colors.sheet)
                drawContent()
                val edge = shape.rounded(size)
                drawRoundRect(rim, Offset(edge.left, edge.top), Size(edge.width, edge.height), edge.topLeftCornerRadius, Stroke(1.dp.toPx()))
            }
            // The tile speaks for it
            .clearAndSetSemantics { testTag = "hub_wheel" }
            .then(
                if (!open) Modifier
                else Modifier.turnsWheel(wheel, onTurn = { stage.open(wheel) }, onReleased = { stage.closeSoon() }) { rows ->
                    wheel.turnTo(wheel.at.roundToInt() + rows)
                    if (rows == 0) stage.close() else stage.closeSoon()
                }
            )
    ) { RedesignText { WheelRows(wheel, colors, Modifier.fillMaxSize()) } }
}

/** The place of an open wheel: a little wider than its [tile] where [area] has room, as tall as it allows, around the tile when that is more than [tallest]. */
internal fun wheelPlace(tile: Rect, area: Rect, out: Float, tallest: Float): Rect {
    val height = minOf(area.height, tallest)
    val top = (tile.center.y - height / 2).coerceIn(area.top, (area.bottom - height).coerceAtLeast(area.top))
    return Rect(maxOf(tile.left - out, area.left), top, minOf(tile.right + out, area.right), top + height)
}

/** The tile ([grown] 0) that becomes the whole wheel (1). */
private class GrownShape(private val grown: () -> Float, private val open: Float, private val closed: Float, private val tile: () -> Rect) : Shape {
    fun rounded(size: Size): RoundRect {
        val t = grown()
        val bounds = lerp(tile(), Rect(Offset.Zero, size), t)
        val radius = closed + (open - closed) * t
        return RoundRect(bounds, CornerRadius(radius))
    }

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline = Outline.Rounded(rounded(size))
}
