package com.emanuel5014.trainable.ui.redesign

import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.VectorizedFiniteAnimationSpec
import androidx.compose.animation.core.TwoWayConverter
import androidx.compose.animation.core.AnimationVector
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Stable
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp

/**
 * What moves a sheet and its veil: a window has to be ready at once, so it opens in [RedesignMotion.OPEN] and goes in
 * [RedesignMotion.CLOSE]. One that grows out of a button ([SheetOrigin]) is in its place from the start.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
internal class SheetMotionScheme(private val inPlace: Boolean) : MotionScheme {
    private fun <T> opens(): FiniteAnimationSpec<T> = tween(RedesignMotion.OPEN, easing = RedesignMotion.Open)
    private fun <T> closes(): FiniteAnimationSpec<T> = tween(RedesignMotion.CLOSE, easing = RedesignMotion.Close)

    override fun <T> defaultSpatialSpec(): FiniteAnimationSpec<T> = if (inPlace) snap() else NoTimeInPlace(opens())
    override fun <T> fastSpatialSpec(): FiniteAnimationSpec<T> = opens()
    override fun <T> slowSpatialSpec(): FiniteAnimationSpec<T> = opens()
    override fun <T> defaultEffectsSpec(): FiniteAnimationSpec<T> = opens()
    override fun <T> fastEffectsSpec(): FiniteAnimationSpec<T> = closes()
    override fun <T> slowEffectsSpec(): FiniteAnimationSpec<T> = opens()
}

/**
 * [spec] for what has somewhere to go, no time at all otherwise: the sheet runs its movement at the end of every fling of
 * what is in it, also when it is in its place, and the list waits for it before it springs back.
 */
private data class NoTimeInPlace<T>(val spec: FiniteAnimationSpec<T>) : FiniteAnimationSpec<T> {
    override fun <V : AnimationVector> vectorize(converter: TwoWayConverter<T, V>): VectorizedFiniteAnimationSpec<V> {
        val moves = spec.vectorize(converter)
        return object : VectorizedFiniteAnimationSpec<V> by moves {
            override fun getDurationNanos(initialValue: V, targetValue: V, initialVelocity: V): Long =
                if (initialValue == targetValue) 0L else moves.getDurationNanos(initialValue, targetValue, initialVelocity)
        }
    }
}

/** The button a sheet grows out of and goes back into. */
@Stable
abstract class SheetOrigin {
    /** How much of the sheet is there: the page darkens with it. */
    internal abstract val presence: Float

    /** The sheet is there but has not started yet: its first frames are being made. */
    internal abstract val waiting: Boolean

    internal abstract suspend fun open()
    internal abstract suspend fun close()

    /** The sheet goes down under a finger instead of back into the button. */
    internal open suspend fun slidesAway() {}

    /** Where the top of the sheet is in the window, in px, once it is open. */
    internal open fun follows(top: () -> Float) {}

    /** The sheet's outline as it grows; [window] tells where the button is from the sheet, which lies at its bottom. */
    internal abstract fun shape(full: Shape, radius: Dp, window: IntSize): Shape

    /** What is left of the button in the growing sheet, whose own content comes up in it. [button] is its colour. */
    internal abstract fun Modifier.grows(button: Color, window: IntSize): Modifier

    /** True when the content itself grows with the outline, and its rim with it. */
    internal open val scalesContent: Boolean get() = false
}

/** The sheet stays over the button it has become until the page has drawn that again, or iOS leaves a hole for a moment. */
private suspend fun buttonIsDrawn() = repeat(5) { withFrameNanos { } }

/** The wide button over the bar, with its words: [button] is its place in the window. */
@Stable
class BarButtonOrigin(
    private val button: Rect,
    /** The button's corner right now, in px: it may still be under the finger. */
    private val cornerNow: () -> Float,
    /** Draws the button's own icon and words from its top left corner, as visible as it is told. */
    private val words: (DrawScope.(Float) -> Unit)?,
    /** The button's body, when it is not the one of the app's main buttons. */
    private val body: Color = Color.Unspecified
) : SheetOrigin() {
    private var corner = 0f
    private val grown = Animatable(0f)
    override val presence: Float get() = grown.value

    private var ready by mutableStateOf(false)
    private var givenBack by mutableStateOf(false)
    private var covered by mutableStateOf(false)
    override val waiting: Boolean get() = !ready

    private var sheetTop: (() -> Float)? = null
    private var bottom = 0f

    /**
     * How much of the button is on the page, 1 when all of it: none for as long as the sheet is what it has become, see-through
     * as that may be. The sheet closes back into it; one that goes down under a finger gives it back as it uncovers it.
     */
    internal val buttonPresence: Float
        get() = when {
            !covered || givenBack -> 1f
            grown.value < 1f || bottom <= button.top -> 0f
            else -> (((sheetTop?.invoke() ?: 0f) - button.top) / (bottom - button.top)).coerceIn(0f, 1f)
        }

    override fun follows(top: () -> Float) { sheetTop = top }

    override suspend fun open() {
        // The sheet's first frames are the heavy ones: the button stays on screen until they are done
        repeat(3) { withFrameNanos { } }
        corner = cornerNow()
        ready = true
        coroutineScope {
            // It is drawn in a window of its own, a frame or two later than the page would let the button go
            launch {
                repeat(3) { withFrameNanos { } }
                covered = true
            }
            grown.animateTo(1f, tween(RedesignMotion.OPEN, easing = RedesignMotion.Open))
        }
    }

    override suspend fun close() {
        covered = true
        // Not under the finger any more
        corner = cornerNow()
        grown.animateTo(0f, tween(RedesignMotion.BACK, easing = RedesignMotion.Back))
        givenBack = true
        buttonIsDrawn()
    }

    /** The colour of the button gives way to the sheet, and the content comes up in it. */
    override fun Modifier.grows(button: Color, window: IntSize): Modifier = drawBehind {
        bottom = window.height.toFloat()
        drawButton(this, if (body.isSpecified) body else button, window)
    }
        .graphicsLayer { alpha = ((grown.value - 0.25f) / 0.6f).coerceIn(0f, 1f) }

    /** What is left of the button while the sheet grows out of it: its colour, and the words that fade in place. */
    private fun drawButton(scope: DrawScope, colour: Color, window: IntSize) {
        val t = grown.value
        if (t >= 1f) return
        scope.drawRect(colour.copy(alpha = colour.alpha * (1f - t)))
        val shown = 1f - t * 2f
        if (shown > 0f && words != null) with(scope) {
            translate(button.left - (window.width - size.width) / 2f, button.top + size.height - window.height) { words.invoke(this, shown) }
        }
    }

    override fun shape(full: Shape, radius: Dp, window: IntSize): Shape = object : Shape {
        override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
            if (!ready) return Outline.Rectangle(Rect.Zero)
            val t = grown.value
            if (t >= 1f) return full.createOutline(size, layoutDirection, density)
            val from = button.translate(-(window.width - size.width) / 2f, size.height - window.height)
            val top = lerp(corner, with(density) { radius.toPx() }, t)
            val bottom = lerp(corner, 0f, t)
            return Outline.Rounded(
                RoundRect(
                    lerp(from.left, 0f, t), lerp(from.top, 0f, t), lerp(from.right, size.width, t), lerp(from.bottom, size.height, t),
                    CornerRadius(top), CornerRadius(top), CornerRadius(bottom), CornerRadius(bottom)
                )
            )
        }
    }
}

/**
 * A small round button on the page, with an icon and no words, as the design plays it: its circle itself opens into the
 * sheet, the icon fades in the middle of it and the content opens with the outline, from the size of the button. Going
 * back, the content is gone before the outline is small and the icon comes last.
 */
@Stable
class IconButtonOrigin(
    private val material: Boolean,
    /** Where the button is in the window now. */
    private val button: () -> Rect,
    /** Draws the button's icon, and what it has of its own around it, from its top left corner. */
    private val icon: DrawScope.(alpha: Float) -> Unit,
    /** The colour of its circle, which turns into the sheet's, and its rim. */
    private val body: Color,
    private val rim: Color
) : SheetOrigin() {
    /** The share of the time gone, on the way out of the button or back into it. */
    private val time = Animatable(0f)
    private var from = Rect.Zero
    private var full = Size.Zero
    private var corner = 0f
    private var ready by mutableStateOf(false)
    private var closing by mutableStateOf(false)
    override val waiting: Boolean get() = !ready

    /** Where the way back starts, when the sheet was not all open yet. */
    private var start = 1f

    /** When the outline is nearly the button again, as a share of the way back. */
    private var small = 1f
    private val back = Animatable(0f)

    private val grown: Float
        get() = if (closing) start * (1f - RedesignMotion.Leave.transform(time.value)) else RedesignMotion.spatial(material).transform(time.value)
    private val open: Boolean get() = !closing && time.value >= 1f

    override val presence: Float get() = grown.coerceIn(0f, 1f)
    override val scalesContent: Boolean get() = true

    /** The button's own drawing on the page: away for as long as it is the sheet. */
    internal val buttonAlpha: Float get() = if (ready) back.value else 1f

    override suspend fun open() {
        // The sheet's first frames are the heavy ones: the button stays on screen until they are done
        repeat(3) { withFrameNanos { } }
        from = button()
        ready = true
        time.animateTo(1f, tween(RedesignMotion.PAGE, easing = LinearEasing))
    }

    override suspend fun close() {
        start = grown
        from = button()
        small = (0..STEPS).firstOrNull { step ->
            val part = start * (1f - RedesignMotion.Leave.transform(step / STEPS.toFloat()))
            lerp(from.width, full.width, part) * lerp(from.height, full.height, part) <= 2.2f * from.width * from.height
        }?.let { it / STEPS.toFloat() } ?: 1f
        time.snapTo(0f)
        closing = true
        back.snapTo(0f)
        time.animateTo(1f, tween(BACK, easing = LinearEasing))
        back.snapTo(1f)
        buttonIsDrawn()
    }

    override suspend fun slidesAway() {
        back.animateTo(1f, tween(RedesignMotion.OPEN, easing = RedesignMotion.Open))
    }

    private val iconAlpha: Float
        get() = (if (closing) (time.value - small - 0.02f) / 0.18f else 1f - time.value / 0.15f).coerceIn(0f, 1f)
    private val contentAlpha: Float
        get() = (if (closing) (small - time.value) / 0.2f else time.value / 0.2f).coerceIn(0f, 1f)

    /** The outline now, in the sheet of [size] that lies at the bottom of [window]. */
    private fun place(size: Size, window: IntSize): Rect {
        val t = grown
        val at = from.translate(-(window.width - size.width) / 2f, size.height - window.height)
        return Rect(lerp(at.left, 0f, t), lerp(at.top, 0f, t), lerp(at.right, size.width, t), lerp(at.bottom, size.height, t))
    }

    private fun outline(size: Size, window: IntSize): Outline.Rounded {
        val at = place(size, window)
        val round = lerp(from.height / 2f, corner, grown)
        val top = CornerRadius(round)
        // Round as long as it hangs over the page: they only flatten as they reach the bottom edge
        val bottom = CornerRadius((size.height - at.bottom).coerceIn(0f, round))
        return Outline.Rounded(RoundRect(at, top, top, bottom, bottom))
    }

    override fun shape(full: Shape, radius: Dp, window: IntSize): Shape = object : Shape {
        override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
            this@IconButtonOrigin.full = size
            corner = with(density) { radius.toPx() }
            return when {
                !ready -> Outline.Rectangle(Rect.Zero)
                open -> full.createOutline(size, layoutDirection, density)
                else -> outline(size, window)
            }
        }
    }

    override fun Modifier.grows(button: Color, window: IntSize): Modifier = drawWithContent {
        if (!ready || open) {
            drawContent()
            return@drawWithContent
        }
        val at = place(size, window)
        val left = (1f - grown).coerceIn(0f, 1f)
        drawRect(body.copy(alpha = body.alpha * left), at.topLeft, at.size)
        drawContent()
        val shown = iconAlpha
        if (shown > 0f) {
            // Half of the line is outside the outline, which cuts it
            if (rim.alpha > 0f) drawOutline(outline(size, window), rim.copy(alpha = rim.alpha * shown), style = Stroke(2.dp.toPx()))
            translate(at.center.x - from.width / 2f, at.center.y - from.height / 2f) { icon(shown) }
        }
    }.graphicsLayer {
        if (!ready || open) return@graphicsLayer
        val at = place(size, window)
        alpha = contentAlpha
        scaleX = lerp(0.86f * from.width / size.width, 1f, grown)
        scaleY = lerp(0.86f * from.height / size.height, 1f, grown)
        translationX = at.center.x - size.width / 2f
        translationY = at.center.y - size.height / 2f
    }

    private companion object {
        const val BACK = 260
        const val STEPS = 100
    }
}
