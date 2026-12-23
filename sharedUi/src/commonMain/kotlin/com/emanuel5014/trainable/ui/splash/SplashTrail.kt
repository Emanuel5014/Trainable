package com.emanuel5014.trainable.ui.splash

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import com.emanuel5014.trainable.data.model.ThemeSettings
import com.emanuel5014.trainable.ui.redesign.LOGO_BOX
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.logoPaths
import com.emanuel5014.trainable.ui.redesign.redesignColors
import kotlin.math.floor
import kotlin.math.min

/** What the launch screen is painted with: the page, the gradient of the logo ([start] → [end]) and the [ink] of its faint outline. */
data class SplashLook(val page: Color, val start: Color, val end: Color, val ink: Color, val dark: Boolean)

/** The launch screen in the colours the app itself will have. */
fun splashLook(theme: ThemeSettings, scheme: ColorScheme, dark: Boolean): SplashLook = redesignColors(theme, scheme, dark).let {
    SplashLook(it.page, it.gradientStart, it.gradientEnd, it.on, dark)
}

fun lerp(from: SplashLook, to: SplashLook, fraction: Float) = SplashLook(
    lerp(from.page, to.page, fraction), lerp(from.start, to.start, fraction), lerp(from.end, to.end, fraction), lerp(from.ink, to.ink, fraction),
    if (fraction < 0.5f) from.dark else to.dark
)

/**
 * The trail of light: over a faint outline of the logo a light goes once around each of its two strokes with its tail
 * behind it, and when the round is done the strokes light up. Times in ms, lengths in parts of the outline. Android 12+
 * plays it before any of the app runs, from the numbers in tools/splash_icon.py: keep the two the same.
 */
object SplashTrail {
    /** All of it: the system gives the animated icon no more than a second. */
    const val DURATION = 1000L
    /** The layers the tail is made of, each shorter, stronger and wider than the one before: the last is the light itself. */
    const val LAYERS = 7
    /** The strokes of [logoPaths]: the leg on the right, and the T. */
    const val LEG = 0
    const val T = 1
    /** The width of the outline and of the thinnest part of the tail, in the logo's box. */
    const val GHOST_WIDTH = 13f

    private val Turn = CubicBezierEasing(0.45f, 0f, 0.35f, 1f)
    private fun part(millis: Float, from: Float, length: Float) = ((millis - from) / length).coerceIn(0f, 1f)

    /** How much of the round is done. */
    fun turn(millis: Float): Float = Turn.transform(part(millis, 40f, 860f))

    /** The two lights do not start from the same height. */
    fun head(stroke: Int, turn: Float): Float = turn * 1.12f + if (stroke == LEG) 0.3f else 0f

    /** The length of a layer of the tail, which grows as the light sets off. */
    fun length(layer: Int, turn: Float): Float = 0.42f * min(1f, turn * 3f) * (1f - layer / LAYERS.toFloat())
    fun width(layer: Int): Float = 12f + layer * 2.2f
    fun alpha(layer: Int, millis: Float): Float = (if (layer == LAYERS - 1) 1f else 0.2f + layer * 0.05f) * (1f - part(millis, 800f, 180f))
    fun ghost(dark: Boolean, millis: Float): Float = (if (dark) 0.22f else 0.16f) * part(millis, 0f, 160f) * (1f - part(millis, 820f, 160f))
    fun fill(stroke: Int, millis: Float): Float = RedesignMotion.Fade.transform(part(millis, if (stroke == T) 640f else 680f, 320f))
}

private val measures by lazy { logoPaths.map { path -> PathMeasure().apply { setPath(path, false) } } }
private val piece = Path()

/** The logo at [millis] of the trail, in a square [box] wide with its corner at [at]: at the end, as in the app's top bar. */
fun DrawScope.drawSplashLogo(look: SplashLook, millis: Float, at: Offset, box: Float) {
    if (box <= 0f) return
    val gradient = Brush.linearGradient(listOf(look.start, look.end), Offset.Zero, Offset(LOGO_BOX, LOGO_BOX))
    withTransform({
        translate(at.x, at.y)
        scale(box / LOGO_BOX, box / LOGO_BOX, Offset.Zero)
    }) {
        val ghost = SplashTrail.ghost(look.dark, millis)
        val turn = SplashTrail.turn(millis)
        logoPaths.forEachIndexed { stroke, path ->
            if (ghost > 0f) drawPath(path, look.ink, alpha = ghost, style = Stroke(SplashTrail.GHOST_WIDTH))
            for (layer in 0 until SplashTrail.LAYERS) {
                val alpha = SplashTrail.alpha(layer, millis)
                val length = SplashTrail.length(layer, turn)
                if (alpha <= 0f || length <= 0.002f) continue
                measures[stroke].around(SplashTrail.head(stroke, turn) - length, length)
                drawPath(piece, gradient, alpha = alpha, style = Stroke(SplashTrail.width(layer), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            val fill = SplashTrail.fill(stroke, millis)
            if (fill > 0f) drawPath(path, gradient, alpha = fill)
        }
    }
}

/** Puts in [piece] the part of the outline that starts at [from] and is [length] long: past the end it goes on from the start. */
private fun PathMeasure.around(from: Float, length: Float) {
    val whole = this.length
    val start = from - floor(from)
    val end = start + length
    piece.reset()
    getSegment(start * whole, min(1f, end) * whole, piece, true)
    if (end > 1f) getSegment(0f, (end - 1f) * whole, piece, true)
}
