package com.emanuel5014.trainable.ui.components

import kotlin.math.exp
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.TimerRing
import com.emanuel5014.trainable.ui.redesign.rememberBreath
import com.emanuel5014.trainable.ui.screens.onboarding.rememberReduceMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.flow.map

/** The ring of a rest at its full size, and its measures as parts of that size. */
internal val RestRingSize = 124.dp
private const val RING_RADIUS = 100f / 240f
private const val TRACK_WIDTH = 3f / 240f
private const val TAIL_WIDTH = 2.5f / 240f
private const val HEAD_WIDTH = 11f / 240f
/** How much thicker the arc gets as it breathes in. */
private const val BREATH_WIDTH = 2f / 240f
private const val GLOW_WIDTH = 9f / 240f
private const val GLOW_BLUR = 5f / 240f
private const val DISC = 84f / 124f

/**
 * The ring of a rest, [progress] of it full. In Ritmo it is the trail of a comet, thin where it starts and thick at
 * its head, with a glow that breathes around it and a thin circle inside that lights up with it; in Material it is
 * Google's wave.
 *
 * A timer that can be paused is not always [moving]: its light goes round the ring as it starts, twice and slower and
 * slower until it is the head of the arc, once as it stops, and then the glow rests too.
 */
@Composable
internal fun RestRing(
    progress: Float, size: Dp, colors: RedesignColors, modifier: Modifier = Modifier, moving: Boolean = true, content: @Composable () -> Unit
) {
    if (colors.material) {
        Box(modifier.size(size), contentAlignment = Alignment.Center) {
            TimerRing(progress, size * 0.9f, size * 0.05f, colors, moving = moving, content = content)
        }
        return
    }
    val still = rememberReduceMotion()
    val before = remember { floatArrayOf(progress) }
    val shown by animateFloatAsState(
        progress.coerceIn(0f, 1f),
        when {
            still -> snap()
            // Back for the next minute of a timer without an end, or for more rest: it does not take a whole second
            progress < before[0] -> tween(RedesignMotion.BACK, easing = RedesignMotion.Smooth)
            else -> tween(if (moving) 1000 else 300, easing = LinearEasing)
        }, label = "restRing"
    )
    SideEffect { before[0] = progress }
    val alive by animateFloatAsState(if (moving) 1f else 0f, if (still) snap() else tween(RedesignMotion.PAGE, easing = RedesignMotion.Fade), label = "restRingAlive")
    val breath = rememberBreath(moving || alive > 0f)
    val path = remember { Path() }
    val lap = remember { Animatable(1f) }
    val lapPath = remember { Path() }
    var was by remember { mutableStateOf(moving) }
    LaunchedEffect(moving) {
        if (was == moving) return@LaunchedEffect
        was = moving
        if (still) return@LaunchedEffect
        lap.snapTo(0f)
        lap.animateTo(1f, tween(if (moving) START_MS else STOP_MS, easing = LinearEasing))
    }
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val side = this.size.width
            val breathing = if (breath != null) BreathEasing.transform(breath.value) * alive else 0f
            drawCircle(colors.on.copy(alpha = 0.14f), side * RING_RADIUS, style = Stroke(side * TRACK_WIDTH))
            drawCircle(Color.Black.copy(alpha = if (colors.dark) 0.2f else 0.03f), side * DISC / 2)
            if (shown > 0.002f) {
                glow(shown, (if (breath != null) 0.18f + 0.57f * breathing else 0.35f) * lerp(0.5f, 1f, alive), colors.accent)
                comet(path, shown, side * BREATH_WIDTH * breathing, colors.accent)
                if (breathing > 0f) innerCircle(shown, breathing, colors.accent)
            }
            if (lap.value < 1f) lap(lapPath, lap.value, if (moving) 2 else 1, shown, colors)
        }
        content()
    }
}

private val BreathEasing = CubicBezierEasing(0.45f, 0f, 0.55f, 1f)

private const val START_MS = 1500
private const val STOP_MS = 900
private val StartEasing = CubicBezierEasing(0.3f, 0f, 0.15f, 1f)

/** The light of a timer that starts or stops, at [t] of its [laps]: it ends on the head of the arc, where the time is. */
private fun DrawScope.lap(path: Path, t: Float, laps: Int, shown: Float, colors: RedesignColors) {
    val round = StartEasing.transform(t)
    val tail = lerp(0.42f, 0.06f, round)
    val light = lerp(colors.accent, if (colors.dark) Color.White else colors.accent, 0.35f)
    rotate(360f * (shown - tail - (1f - round) * laps)) {
        comet(path, tail, 0f, light.copy(alpha = minOf(t / 0.08f, (1f - t) / 0.3f, 1f)), span = tail)
    }
}

/**
 * An arc clockwise from the top, [shown] of the whole circle: its tail is at the top, its head where the time is. It
 * gets as thin as it can be [span] of the circle behind the head.
 */
private fun DrawScope.comet(path: Path, shown: Float, more: Float, color: Color, span: Float = 1f) {
    val side = size.width
    val radius = side * RING_RADIUS
    // As thick as the head there, and thinner the further behind it
    fun half(behind: Float) = (side * (HEAD_WIDTH - (HEAD_WIDTH - TAIL_WIDTH) * (behind / span)) + more) / 2
    fun at(part: Float, distance: Float): Offset {
        val angle = (part * 2 * PI - PI / 2).toFloat()
        return Offset(center.x + distance * cos(angle), center.y + distance * sin(angle))
    }
    val steps = (shown * 120).toInt() + 1
    path.rewind()
    for (i in 0..steps) {
        val part = shown * i / steps
        val point = at(part, radius + half(shown - part))
        if (i == 0) path.moveTo(point.x, point.y) else path.lineTo(point.x, point.y)
    }
    for (i in steps downTo 0) {
        val part = shown * i / steps
        val point = at(part, radius - half(shown - part))
        path.lineTo(point.x, point.y)
    }
    path.close()
    drawPath(path, color)
    drawCircle(color, half(shown), at(0f, radius))
    drawCircle(color, half(0f), at(shown, radius))
}

/** How much light of a blurred line is left at some distances from it, from the furthest one in; as parts of the ring. */
private val GlowSteps: List<Pair<Float, Float>> = (12 downTo 0).map { step ->
    val far = step * 1.35f / 240f
    fun normal(x: Float): Float = (1 / (1 + exp(-1.7f * x)))
    far to normal((GLOW_WIDTH / 2 - far) / GLOW_BLUR) - normal((-GLOW_WIDTH / 2 - far) / GLOW_BLUR)
}

/** The blurred light along the arc: drawn as lines one over the other, since not every phone can blur. */
private fun DrawScope.glow(shown: Float, strength: Float, color: Color) {
    val side = size.width
    val radius = side * RING_RADIUS
    var under = 0f
    for ((far, light) in GlowSteps) {
        val wanted = light * strength
        val alpha = 1f - (1f - wanted) / (1f - under)
        under = wanted
        drawArc(
            color.copy(alpha = alpha.coerceIn(0f, 1f)), -90f, 360f * shown, useCenter = false, topLeft = Offset(center.x - radius, center.y - radius),
            size = Size(radius * 2, radius * 2), style = Stroke(far * 2 * side + side * TRACK_WIDTH, cap = StrokeCap.Round)
        )
    }
}

/** The thin circle inside the ring, brightest by the head of the arc, with a faint light inwards. */
private fun DrawScope.innerCircle(shown: Float, strength: Float, color: Color) {
    val radius = size.width * DISC / 2
    drawCircle(
        Brush.radialGradient(0.64f to Color.Transparent, 1f to color.copy(alpha = 0.12f * strength), center = center, radius = radius), radius
    )
    rotate(360f * shown - 90f) {
        // It follows the arc back from the head, which is where the sweep starts and ends
        drawCircle(
            Brush.sweepGradient(
                0f to color.copy(alpha = 0.15f * strength), 1f - shown.coerceIn(0.02f, 0.98f) to color.copy(alpha = 0.15f * strength), 1f to color.copy(alpha = 0.9f * strength)
            ),
            radius, style = Stroke(1.dp.toPx())
        )
    }
}
