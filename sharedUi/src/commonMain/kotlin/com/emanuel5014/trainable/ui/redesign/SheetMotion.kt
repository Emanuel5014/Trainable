package com.emanuel5014.trainable.ui.redesign

import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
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
import androidx.compose.ui.util.lerp

/**
 * What moves a sheet and its veil: a window has to be ready at once, so it opens in [RedesignMotion.OPEN] and goes in
 * [RedesignMotion.CLOSE]. One that grows out of a button ([SheetOrigin]) is in its place from the start.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
internal class SheetMotionScheme(private val inPlace: Boolean) : MotionScheme {
    private fun <T> opens(): FiniteAnimationSpec<T> = tween(RedesignMotion.OPEN, easing = RedesignMotion.Open)
    private fun <T> closes(): FiniteAnimationSpec<T> = tween(RedesignMotion.CLOSE, easing = RedesignMotion.Close)

    override fun <T> defaultSpatialSpec(): FiniteAnimationSpec<T> = if (inPlace) snap() else opens()
    override fun <T> fastSpatialSpec(): FiniteAnimationSpec<T> = opens()
    override fun <T> slowSpatialSpec(): FiniteAnimationSpec<T> = opens()
    override fun <T> defaultEffectsSpec(): FiniteAnimationSpec<T> = opens()
    override fun <T> fastEffectsSpec(): FiniteAnimationSpec<T> = closes()
    override fun <T> slowEffectsSpec(): FiniteAnimationSpec<T> = opens()
}

/** The button a sheet grows out of and goes back into: [button] is its place in the window. */
@Stable
class SheetOrigin(
    private val button: Rect,
    /** The button's corner right now, in px: it may still be under the finger. */
    private val cornerNow: () -> Float,
    /** Draws the button's own icon and words from its top left corner, as visible as it is told. */
    private val words: (DrawScope.(Float) -> Unit)?
) {
    private var corner = 0f
    internal val grown = Animatable(0f)


    private var ready by mutableStateOf(false)
    private var closing = false

    /** True while the growing sheet stands in for the button, which steps aside. */
    internal val overButton: Boolean get() = ready && grown.value < 1f

    internal suspend fun open() {
        // The sheet's first frames are the heavy ones: the button stays on screen until they are done
        repeat(3) { withFrameNanos { } }
        corner = cornerNow()
        ready = true
        grown.animateTo(1f, tween(RedesignMotion.OPEN, easing = RedesignMotion.Open))
    }

    internal suspend fun close() {
        closing = true
        grown.animateTo(0f, tween(RedesignMotion.CLOSE, easing = RedesignMotion.Leave))
    }

    /** What is left of the button while the sheet grows out of it: its colour, and the words that fade in place. */
    internal fun drawButton(scope: DrawScope, colour: Color, window: IntSize) {
        val t = grown.value
        if (t >= 1f) return
        scope.drawRect(colour.copy(alpha = colour.alpha * (1f - t)))
        val shown = 1f - t * 2f
        if (shown > 0f && words != null) with(scope) {
            translate(button.left - (window.width - size.width) / 2f, button.top + size.height - window.height) { words.invoke(this, shown) }
        }
    }

    /** The sheet's outline as it grows; [window] tells where the button is from the sheet, which lies at its bottom. */
    internal fun shape(full: Shape, radius: Dp, window: IntSize): Shape = object : Shape {
        override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
            if (!ready) return Outline.Rectangle(Rect.Zero)
            val t = grown.value
            if (t >= 1f) return full.createOutline(size, layoutDirection, density)
            val from = button.translate(-(window.width - size.width) / 2f, size.height - window.height)
            val rest = if (closing) button.height / 2f else corner
            val top = lerp(rest, with(density) { radius.toPx() }, t)
            val bottom = lerp(rest, 0f, t)
            return Outline.Rounded(
                RoundRect(
                    lerp(from.left, 0f, t), lerp(from.top, 0f, t), lerp(from.right, size.width, t), lerp(from.bottom, size.height, t),
                    CornerRadius(top), CornerRadius(top), CornerRadius(bottom), CornerRadius(bottom)
                )
            )
        }
    }
}
