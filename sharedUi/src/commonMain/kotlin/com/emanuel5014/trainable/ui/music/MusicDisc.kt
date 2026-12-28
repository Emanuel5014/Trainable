package com.emanuel5014.trainable.ui.music

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.emanuel5014.trainable.ui.collectAsState
import com.emanuel5014.trainable.ui.redesign.PageShader
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.canShade
import com.emanuel5014.trainable.ui.redesign.sheetBody
import com.emanuel5014.trainable.ui.screens.onboarding.rememberReduceMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * The beat the disc keeps: a bar of four, one strong and one weak in turn. It is not the song's own, which iOS tells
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

/** How much of the bubble the cover keeps on its disc. */
private const val COVER_PART = 0.6875f
private val StillLine = 1.dp

/** The crests of Material's wave around the disc, and how many of them go by in a bar. */
private const val CRESTS = 9
private const val CRESTS_PER_BAR = 2

/**
 * The music's window ([rememberMusicAura]) made as small as a bubble, of this [size]. While something plays ([playing])
 * [content], the cover, draws in and what it lies on comes out around it: a body firm and dark at the top, lit by the
 * colours of the cover ([tints]) and melting into the page at the bottom, with dust in it, that beats. It is round in
 * Ritmo and has Google's wave, which travels, in Material. Silent, the cover has only a thin [line] around it.
 */
@Composable
internal fun MusicDisc(
    playing: Boolean, size: Dp, tints: List<CoverTint>, colors: RedesignColors, line: Color, shaded: Boolean = canShade, content: @Composable () -> Unit
) {
    val still = rememberReduceMotion()
    val out = animateFloatAsState(
        if (playing) 1f else 0f, if (still) snap() else tween(RedesignMotion.PAGE, easing = RedesignMotion.Smooth), label = "musicDisc"
    )
    val lights = rememberAuraLights(tints, colors)
    val seconds = remember { mutableFloatStateOf(0f) }
    val resumed by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
    val alive by remember { derivedStateOf { out.value > 0f } }
    // Until it is all back under the cover: it does not stop halfway through a beat
    if (alive && !still && resumed.isAtLeast(Lifecycle.State.STARTED)) LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        while (true) withFrameNanos { now ->
            seconds.floatValue += (now - last) / 1e9f
            last = now
        }
    }
    val body = colors.sheetBody.copy(alpha = 1f)
    val disc = remember(body, colors.dark, colors.material, still, shaded, lights) {
        Disc(out, lights, seconds, body, colors.dark, colors.material, beats = !still, shaded)
    }
    Box {
        // Time is read only while drawing: nothing is composed again at a beat
        Canvas(Modifier.size(size)) { with(disc) { draw() } }
        Box(Modifier.graphicsLayer {
            scaleX = lerp(1f, COVER_PART, out.value)
            scaleY = scaleX
        }) { content() }
        Canvas(Modifier.size(size)) {
            if (out.value < 1f) drawCircle(line, (this.size.minDimension - StillLine.toPx()) / 2, alpha = 1f - out.value, style = Stroke(StillLine.toPx()))
        }
    }
}

private class Disc(
    private val out: State<Float>, private val lights: List<State<Color>>, private val seconds: State<Float>, private val body: Color, private val dark: Boolean,
    private val material: Boolean, private val beats: Boolean, shaded: Boolean
) {
    private val program = if (shaded) PageShader(DISC) else null
    private val path = Path()
    private val tints = FloatArray(lights.size * 4)

    fun DrawScope.draw() {
        val out = out.value
        if (out <= 0f) return
        val time = seconds.value
        val bar = time * 1000f / MusicBeat.BAR_MS
        val beat = if (beats) MusicBeat.at(bar % 1f) * out else 0f
        val half = size.minDimension / 2
        // It comes out from under the cover, which draws in meanwhile
        val radius = lerp(half * 0.9f, half + 0.2.dp.toPx(), out) + 0.5.dp.toPx() * beat
        val wave = if (material) (0.7.dp.toPx() + 0.5.dp.toPx() * beat) * out else 0f
        val turn = 2f * PI.toFloat() * CRESTS_PER_BAR * (bar % 1f)
        val soft = 3.6.dp.toPx() * (1f + 0.2f * beat) * out
        val lit = (0.82f + 0.18f * beat) * out
        val sway = 0.1f * sin(2f * PI.toFloat() * time / SWAY_SECONDS)
        if (program != null) {
            lights.forEachIndexed { i, light ->
                val color = light.value
                tints[i * 4] = color.red
                tints[i * 4 + 1] = color.green
                tints[i * 4 + 2] = color.blue
                tints[i * 4 + 3] = 1f
            }
            program.set("place", center.x, center.y, half, sway)
            program.set("shape", radius, wave, CRESTS.toFloat(), turn)
            program.set("edge", 0.45.dp.toPx(), soft.coerceAtLeast(0.45.dp.toPx()), lit, out)
            program.set("body", body.red, body.green, body.blue, 0.92f)
            program.set("tints", *tints)
            val past = radius + wave + soft + 1.dp.toPx()
            drawRect(ShaderBrush(program.shader()), Offset(center.x - past, center.y - past), Size(past * 2, past * 2))
        } else layered(radius, wave, turn, soft, lit, out)
        dust(time, sway, out)
    }

    /** Where the system has no shaders: discs one in the other make the soft edge, lower and lower as the light does. */
    private fun DrawScope.layered(radius: Float, wave: Float, turn: Float, soft: Float, lit: Float, alpha: Float) {
        val across = lights.map { it.value }
        for (i in DISCS downTo 1) {
            val far = soft * i / DISCS
            outline(radius - soft * 0.4f + far * 0.7f, wave, turn, far * 0.5f)
            drawPath(path, Brush.horizontalGradient(across, center.x - radius, center.x + radius), alpha = 0.15f * alpha)
        }
        outline(radius - soft * 0.25f, wave, turn, 0f)
        drawPath(path, body, alpha = 0.92f * alpha)
        clipPath(path) {
            lights.forEachIndexed { i, light ->
                val middle = Offset(center.x + radius * (-0.9f + 0.6f * i), center.y + radius * 0.75f)
                val reach = radius * 1.05f
                drawCircle(Brush.radialGradient(0f to light.value, 0.45f to light.value.copy(alpha = 0.6f), 1f to light.value.copy(alpha = 0f), center = middle, radius = reach), reach, middle, alpha = lit)
            }
        }
    }

    private fun DrawScope.outline(radius: Float, wave: Float, turn: Float, lower: Float) {
        val steps = CRESTS * 12
        path.rewind()
        for (step in 0 until steps) {
            val angle = 2f * PI.toFloat() * step / steps
            val far = radius + wave * sin(CRESTS * angle - turn)
            val x = center.x + far * cos(angle)
            val y = center.y + lower + far * sin(angle)
            if (step == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
    }

    /** In drifts around the cover, none of it out of the disc. */
    private fun DrawScope.dust(time: Float, sway: Float, strength: Float) {
        val unit = size.minDimension / 32f
        val ink = if (dark) Color.White else Color.Black
        // Dark on light it would look like dirt
        val inked = if (dark) 0.45f else 0.25f
        val most = if (dark) 0.8f else 0.5f
        for (i in Specks.indices step 2) {
            val x = Specks[i] + 1.1f * sin(Specks[i + 1] * 0.35f + time * 0.6f)
            val y = Specks[i + 1] + 1.1f * cos(Specks[i] * 0.35f - time * 0.5f)
            val far = hypot(x, y)
            val between = ((far - 10.8f) / 1.2f).coerceIn(0f, 1f) * ((15.8f - far) / 1.4f).coerceIn(0f, 1f)
            if (between <= 0f) continue
            val drift = (0.6f + sin(x * 0.42f + 1.4f * sin(y * 0.33f + time * 0.4f) - time * 0.3f)).coerceIn(0f, 1f)
            val opacity = most * between * drift * strength
            if (opacity < 0.02f) continue
            drawCircle(lerp(lights.along(x / 34f + 0.5f + sway), ink, inked), 0.42f * unit, Offset(center.x + x * unit, center.y + y * unit), alpha = opacity)
        }
    }
}

private const val DISCS = 8
private const val SWAY_SECONDS = 9f

/** The dust around the cover, for a bubble 32 wide with its middle at 0: one speck in each square, out of line. */
private val Specks: FloatArray by lazy {
    val random = Random(7)
    val found = ArrayList<Float>()
    for (row in -9..9) for (column in -9..9) {
        val x = (column + 0.8f * (random.nextFloat() - 0.5f)) * 1.9f
        val y = (row + 0.8f * (random.nextFloat() - 0.5f)) * 1.9f
        if (hypot(x, y) in 9f..17.5f) {
            found += x
            found += y
        }
    }
    found.toFloatArray()
}

/**
 * `place` is the middle, half the bubble and how far the lights have swayed; `shape` the radius, the height of the wave,
 * its crests and their turn; `edge` how soft it is at the top and at the bottom, how lit, and how much there is of it all.
 */
private const val DISC = """
uniform float4 place;
uniform float4 shape;
uniform float4 edge;
uniform float4 body;
uniform float4 tints[4];

half4 main(float2 at) {
    float2 p = at - place.xy;
    float y = p.y / place.z;
    float down = smoothstep(-0.75, 1.0, y);
    // As the window: a hair at the top, a mist at the bottom
    float soft = mix(edge.x, edge.y, down * down);
    float d = length(p) - shape.x - shape.y * sin(shape.z * atan(p.y, p.x + 0.0001) - shape.w);
    float cover = 1.0 - smoothstep(-soft, soft, d);

    float u = clamp(p.x / (place.z * 2.125) + 0.5 + place.w, 0.0, 1.0) * 3.0;
    float3 light = mix(tints[0].rgb, tints[1].rgb, smoothstep(0.0, 1.0, u));
    light = mix(light, tints[2].rgb, smoothstep(1.0, 2.0, u));
    light = mix(light, tints[3].rgb, smoothstep(2.0, 3.0, u));

    float lit = smoothstep(-0.7, 0.6, y) * edge.z;
    float3 color = mix(body.rgb, light, lit);
    float a = mix(body.a, 1.0, lit) * cover * edge.w;
    return half4(half3(color * a), half(a));
}
"""
