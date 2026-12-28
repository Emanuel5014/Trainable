package com.emanuel5014.trainable.ui.music

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.emanuel5014.trainable.ui.collectAsState
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.screens.onboarding.rememberReduceMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The beat the ring keeps: a bar of four, one strong and one weak in turn. It is not the song's own, which iOS tells
 * nobody and Android only to an app that may record.
 */
object MusicBeat {
    const val BEATS = 4
    const val BAR_MS = BEATS * RedesignMotion.PAGE
    private const val RISE = 0.18f
    private val strength = floatArrayOf(1f, 0.5f, 0.8f, 0.5f)

    /** How hard it beats at [bar] (0..1) of the bar: up at once, down slowly, still again when the next one comes. */
    fun at(bar: Float): Float {
        val beats = bar.coerceIn(0f, 1f) * BEATS
        val beat = beats.toInt() % BEATS
        val since = beats - beats.toInt()
        val hit = if (since < RISE) since / RISE else 1f - (since - RISE) / (1f - RISE)
        return strength[beat] * if (since < RISE) hit * (2f - hit) else hit * hit
    }
}

/** How much of the bubble the cover keeps inside the ring; the hollows of the wave come nearer to it. */
private const val COVER_PART = 0.78f
private const val COVER_PART_IN_WAVE = 0.73f
private val StillLine = 1.dp
private val RingLine = 2.dp

/** The crests of Material's wave around the ring, and how many of them go by in a bar. */
private const val CRESTS = 9
private const val CRESTS_PER_BAR = 2

/**
 * The outline of the music bubble. While something plays ([playing]) [content] draws in and the line becomes a ring that
 * beats around it: a plain one that swells in Ritmo, Google's wave, which travels too, in Material. Silent, it is a thin line.
 */
@Composable
internal fun MusicRing(playing: Boolean, size: Dp, colors: RedesignColors, line: Color, content: @Composable () -> Unit) {
    val still = rememberReduceMotion()
    val ring = animateFloatAsState(
        if (playing) 1f else 0f, if (still) snap() else tween(RedesignMotion.PAGE, easing = RedesignMotion.Smooth), label = "musicRing"
    )
    val resumed by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
    val alive by remember { derivedStateOf { ring.value > 0f } }
    // Until the line is thin again: the ring does not stop halfway through a beat
    val bar = if (alive && !still && resumed.isAtLeast(Lifecycle.State.STARTED)) rememberInfiniteTransition(label = "beat").animateFloat(
        0f, 1f, infiniteRepeatable(tween(MusicBeat.BAR_MS, easing = LinearEasing)), label = "beat"
    ) else null
    val path = remember { Path() }
    Box {
        Box(Modifier.graphicsLayer {
            scaleX = lerp(1f, if (colors.material) COVER_PART_IN_WAVE else COVER_PART, ring.value)
            scaleY = scaleX
        }) { content() }
        // Read only while drawing: nothing is composed again at a beat
        Canvas(Modifier.size(size)) {
            val at = bar?.value ?: 0f
            val beat = (if (bar != null) MusicBeat.at(at) else 0f) * ring.value
            if (colors.material) drawWave(path, ring.value, beat, at, line) else drawBeat(ring.value, beat, line)
        }
    }
}

private fun DrawScope.drawBeat(ring: Float, beat: Float, line: Color) {
    val width = lerp(StillLine.toPx(), RingLine.toPx(), ring) + 0.75.dp.toPx() * beat
    drawCircle(line, size.minDimension / 2 - lerp(StillLine.toPx(), RingLine.toPx(), ring) / 2 + 1.25.dp.toPx() * beat, style = Stroke(width))
}

private fun DrawScope.drawWave(path: Path, ring: Float, beat: Float, bar: Float, line: Color) {
    val width = lerp(StillLine.toPx(), RingLine.toPx(), ring)
    val radius = size.minDimension / 2 - width / 2
    if (ring == 0f) return drawCircle(line, radius, style = Stroke(width))
    val height = 0.75.dp.toPx() * ring + 0.75.dp.toPx() * beat
    val turn = 2f * PI.toFloat()
    val steps = CRESTS * 16
    path.rewind()
    for (step in 0 until steps) {
        val angle = turn * step / steps
        val far = radius + height * sin(CRESTS * angle - turn * CRESTS_PER_BAR * bar)
        val x = center.x + far * cos(angle)
        val y = center.y + far * sin(angle)
        if (step == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, line, style = Stroke(width))
}
