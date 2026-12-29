package com.emanuel5014.trainable.ui.screens.routines

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.emanuel5014.trainable.data.ai.ScanPhase
import com.emanuel5014.trainable.ui.collectAsState
import com.emanuel5014.trainable.ui.redesign.PageShader
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.canShade
import com.emanuel5014.trainable.ui.screens.onboarding.rememberReduceMotion
import com.materialkolor.hct.Hct
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/** A shape: how many lobes it has around and how deep they are, as a part of its width. */
internal class Form(val lobes: Float, val depth: Float)

/**
 * How the scan looks at a step: how much light there is, how much dust, how wide the shape is in dp and how full its
 * colour. The shape is never the same for long: it becomes each of [forms] in turn, taking [turn] ms from one to the next.
 */
private class Look(val energy: Float, val dust: Float, val radius: Float, val bright: Float, val turn: Int, vararg val forms: Form)

/** Dim and nearly a disc that breathes, then an oval that looks around, a clover that reads, a scalloped one that writes fast. */
private val Looks = arrayOf(
    Look(energy = 0.15f, dust = 0f, radius = 22f, bright = 0.55f, turn = 1500, Form(2f, 0f), Form(2f, 0.08f), Form(3f, 0.05f)),
    Look(energy = 0.35f, dust = 0.3f, radius = 23f, bright = 0.75f, turn = 1300, Form(2f, 0.16f), Form(3f, 0.1f), Form(2f, 0.1f), Form(4f, 0.07f)),
    Look(energy = 0.6f, dust = 0.7f, radius = 25f, bright = 0.9f, turn = 1100, Form(4f, 0.12f), Form(3f, 0.12f), Form(5f, 0.09f), Form(4f, 0.15f), Form(6f, 0.07f)),
    Look(energy = 0.7f, dust = 1f, radius = 26f, bright = 1f, turn = 800, Form(8f, 0.05f), Form(6f, 0.09f), Form(5f, 0.11f), Form(7f, 0.06f), Form(4f, 0.12f))
)

private fun ScanPhase.look() = Looks[
    when (this) {
        ScanPhase.LOADING_MODEL -> 0
        ScanPhase.CONNECTING -> 1
        ScanPhase.READING_SHEET -> 2
        ScanPhase.PARSING -> 3
    }
]

/** A shape on its way to the next one. */
internal class Turning(first: Form) {
    var from by mutableStateOf(first)
        private set
    var to by mutableStateOf(first)
        private set
    val at = Animatable(1f)

    suspend fun turnTo(next: Form, spec: AnimationSpec<Float>) {
        from = to
        to = next
        at.snapTo(0f)
        at.animateTo(1f, spec)
    }
}

/**
 * The four lights of the scan, left to right: the colours of the theme and no other, in a tone that shows on its
 * sheet. A theme of greys keeps them as they are, white on black or nearly black on white.
 */
internal fun scanLights(colors: RedesignColors): List<Color> = List(LIGHTS) { i ->
    val hct = Hct.fromInt(lerp(colors.gradientStart, colors.gradientEnd, i / (LIGHTS - 1f)).toArgb())
    val tone = when {
        hct.chroma < GREY -> hct.tone
        colors.dark -> hct.tone.coerceIn(52.0, 76.0)
        else -> hct.tone.coerceIn(48.0, 68.0)
    }
    Color(Hct.from(hct.hue, hct.chroma, (tone + SHADES[i]).coerceIn(0.0, 100.0)).toInt())
}

private const val GREY = 6.0

private val SHADES = doubleArrayOf(-3.0, 4.0, -1.0, 6.0)
private const val LIGHTS = 4

/**
 * What the scan shows of itself while it works: a shape of light where the indicator was, which turns and never stops
 * becoming another, and, behind the window, a cloth of dots seen only where a light falls on it. Both follow the
 * [phase], and grow and beat with the text the model has [written] so far, which is the only thing known of how far it is.
 */
@Composable
internal fun rememberScanLight(phase: ScanPhase, written: Int, colors: RedesignColors, shaded: Boolean = canShade): ScanLight {
    val still = rememberReduceMotion()
    val look = phase.look()
    // No one knows how long the answer will be: it only ever gets closer to full
    val soFar = if (phase == ScanPhase.PARSING) 1f - exp(-written / WRITTEN_MUCH) else 0f
    val change = if (still) snap() else tween<Float>(CHANGE_MS, easing = RedesignMotion.Smooth)
    val energy = animateFloatAsState(look.energy + 0.3f * soFar, change, label = "scanEnergy")
    val dust = animateFloatAsState(look.dust, change, label = "scanDust")
    val radius = animateFloatAsState(look.radius + 1.5f * soFar, change, label = "scanRadius")
    val bright = animateFloatAsState(look.bright, change, label = "scanBright")
    val turning = remember { Turning(look.forms[0]) }
    val lookNow = rememberUpdatedState(look)
    val bouncy = RedesignMotion.bouncy(colors.material)
    if (still) LaunchedEffect(look) { turning.turnTo(look.forms[0], snap()) }
    else LaunchedEffect(bouncy) {
        var step = 0
        var last = lookNow.value
        while (true) {
            // A step of the scan begins with its own first shape; one already on its way is let arrive first
            val now = lookNow.value
            step = if (now === last) step + 1 else 0
            last = now
            turning.turnTo(now.forms[step % now.forms.size], tween(now.turn, easing = bouncy))
            delay(REST_MS)
        }
    }

    // A beat for each piece of text that comes, one at a time: what comes meanwhile waits for the next
    val pulse = remember { Animatable(0f) }
    val writtenNow = rememberUpdatedState(written)
    if (!still) LaunchedEffect(Unit) {
        var seen = writtenNow.value
        snapshotFlow { writtenNow.value }.collect { now ->
            if (now > seen) {
                pulse.animateTo(1f, tween(PULSE_UP_MS, easing = LinearEasing))
                pulse.animateTo(0f, tween(PULSE_DOWN_MS, easing = RedesignMotion.Fade))
            }
            seen = now
        }
    }

    val seconds = remember { mutableFloatStateOf(0f) }
    val slow = remember { mutableFloatStateOf(0f) }
    val resumed by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
    if (!still && resumed.isAtLeast(Lifecycle.State.STARTED)) LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        while (true) withFrameNanos { now ->
            seconds.floatValue += (now - last) / 1e9f
            last = now
            // The cloth covers the screen and the model may need the same chip: it is drawn half as often
            if (seconds.floatValue - slow.floatValue >= CLOTH_STEP) slow.floatValue = seconds.floatValue
        }
    }
    val lights = remember(colors.gradientStart, colors.gradientEnd, colors.dark) { scanLights(colors) }
    return remember(lights, colors.dark, colors.page, shaded) {
        ScanLight(energy, dust, radius, bright, turning, pulse.asState(), seconds, slow, lights, colors.dark, colors.page, shaded)
    }
}

private const val CHANGE_MS = 700

/** How long a shape is itself before it goes on to the next. */
private const val REST_MS = 160L
private const val PULSE_UP_MS = 70
private const val PULSE_DOWN_MS = 380
private const val WRITTEN_MUCH = 600f
private const val CLOTH_STEP = 1f / 31f

/** Draws [backdrop] behind the window of the scan and [shape] in it. Time is read only while drawing. */
internal class ScanLight(
    private val energy: State<Float>, private val dust: State<Float>, private val radius: State<Float>, private val bright: State<Float>,
    private val turning: Turning, private val pulse: State<Float>, private val seconds: State<Float>, private val slow: State<Float>,
    private val lights: List<Color>, private val dark: Boolean, page: Color, shaded: Boolean
) {
    private val cloth = if (shaded) PageShader(CLOTH) else null
    private val form = if (shaded) PageShader(FORM) else null
    private val path = Path()
    private val tints = FloatArray(LIGHTS * 4).also {
        lights.forEachIndexed { i, light ->
            it[i * 4] = light.red
            it[i * 4 + 1] = light.green
            it[i * 4 + 2] = light.blue
            it[i * 4 + 3] = 1f
        }
    }

    /** What covers the page: nearly all of it, so that the cloth is alone there. */
    private val veil = if (dark) Color.Black.copy(alpha = 0.975f) else page.copy(alpha = 0.84f)

    fun DrawScope.backdrop() {
        val lit = energy.value.coerceIn(0f, 1f)
        if (cloth != null) {
            cloth.set("size", size.width, size.height)
            cloth.set("now", slow.value, lit, if (dark) 1f else 0f, 1.dp.toPx())
            cloth.set("veil", veil.red, veil.green, veil.blue, veil.alpha)
            cloth.set("tints", *tints)
            drawRect(ShaderBrush(cloth.shader()))
            return
        }
        // Where the system has no shaders: the veil, and the two lights with no cloth under them
        drawRect(veil)
        val time = slow.value
        for (k in 0 until 2) {
            val turn = time * (0.09f + 0.03f * k) + k * 3.1f
            val middle = Offset(
                size.width * (0.24f + 0.52f * k + 0.2f * sin(turn * 1.1f + k)), size.height * (0.26f + 0.5f * k + 0.14f * cos(turn * 0.8f + 2f * k))
            )
            val reach = size.width * 0.7f
            val color = lights[if (k == 0) 0 else LIGHTS - 1]
            drawCircle(
                Brush.radialGradient(0f to color, 0.5f to color.copy(alpha = 0.4f), 1f to color.copy(alpha = 0f), center = middle, radius = reach),
                reach, middle, alpha = 0.22f * (0.34f + 0.66f * lit)
            )
        }
    }

    fun DrawScope.shape() {
        val unit = 1.dp.toPx()
        val time = seconds.value
        val beat = pulse.value
        val wide = (radius.value + 1.5f * beat) * unit
        val turn = time * TURN
        val sway = 0.1f * sin(2f * PI.toFloat() * time / SWAY_SECONDS)
        if (form != null) {
            form.set("place", center.x, center.y, wide, turn)
            form.set("lobes", turning.from.lobes, turning.from.depth, turning.to.lobes, turning.to.depth)
            form.set("look", turning.at.value, unit, beat, bright.value)
            form.set("glow", energy.value, if (dark) 1f else 0f, sway, 1f)
            form.set("tints", *tints)
            drawRect(ShaderBrush(form.shader()))
        } else layered(wide, turn, unit)
        dust(wide, turn, sway, time, unit)
    }

    /** How far out the edge is at this [angle], for a shape 1 wide. */
    private fun edge(angle: Float): Float {
        val from = turning.from
        val to = turning.to
        return 1f + lerp(from.depth * cos(from.lobes * angle), to.depth * cos(to.lobes * angle), turning.at.value)
    }

    private fun DrawScope.outline(wide: Float, turn: Float) {
        path.rewind()
        for (step in 0 until STEPS) {
            val angle = 2f * PI.toFloat() * step / STEPS
            val far = wide * edge(angle + turn)
            val x = center.x + far * cos(angle)
            val y = center.y + far * sin(angle)
            if (step == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
    }

    /** Where the system has no shaders: the shape in the colours of the lights, and wider and wider fainter ones as its glow. */
    private fun DrawScope.layered(wide: Float, turn: Float, unit: Float) {
        val across = Brush.horizontalGradient(lights, center.x - wide * 1.2f, center.x + wide * 1.2f)
        val lit = energy.value
        for (i in HALOS downTo 1) {
            outline(wide + i * 2.2f * unit * (0.6f + lit), turn)
            drawPath(path, across, alpha = 0.05f * (0.4f + lit))
        }
        outline(wide, turn)
        drawPath(path, across, alpha = lerp(0.7f, 1f, bright.value))
    }

    /** In drifts in the shape, none of it out. */
    private fun DrawScope.dust(wide: Float, turn: Float, sway: Float, time: Float, unit: Float) {
        val strength = dust.value
        if (strength <= 0.01f) return
        val across = 2.4f * wide / unit
        for (i in Specks.indices step 2) {
            val x = Specks[i] + 0.9f * sin(Specks[i + 1] * 0.35f + time * 0.6f)
            val y = Specks[i + 1] + 0.9f * cos(Specks[i] * 0.35f - time * 0.5f)
            val far = hypot(x, y)
            val inside = ((wide / unit * edge(atan2(y, x) + turn) - 1.5f - far) / 3.5f).coerceIn(0f, 1f)
            if (inside <= 0f) continue
            val drift = (0.6f + sin(x * 0.42f + 1.4f * sin(y * 0.33f + time * 0.4f) - time * 0.3f)).coerceIn(0f, 1f)
            val opacity = 0.8f * inside * drift * strength
            if (opacity < 0.02f) continue
            val under = lightAt(x / across + 0.5f + sway)
            // Lighter than the light it is in, or darker where that is nearly white
            val ink = if (under.luminance() > 0.6f) Color.Black else Color.White
            drawCircle(lerp(under, ink, 0.6f), 0.55f * unit, Offset(center.x + x * unit, center.y + y * unit), alpha = opacity)
        }
    }

    private fun lightAt(x: Float): Color {
        val at = x.coerceIn(0f, 1f) * (LIGHTS - 1)
        val i = at.toInt().coerceAtMost(LIGHTS - 2)
        return lerp(lights[i], lights[i + 1], at - i)
    }
}

/** Radians a second. */
private const val TURN = 0.7f
private const val SWAY_SECONDS = 9f
private const val STEPS = 96
private const val HALOS = 6

/** The dust in the shape, in dp from its middle: one speck in each square, out of line. */
private val Specks: FloatArray by lazy {
    val random = Random(11)
    val found = ArrayList<Float>()
    for (row in -12..12) for (column in -12..12) {
        val x = (column + 0.8f * (random.nextFloat() - 0.5f)) * 2.6f
        val y = (row + 0.8f * (random.nextFloat() - 0.5f)) * 2.6f
        if (hypot(x, y) <= 31f) {
            found += x
            found += y
        }
    }
    found.toFloatArray()
}

/**
 * The shape of light. `place` is its middle, how wide it is and how far it has turned; `lobes` the two shapes it is
 * between (lobes and their depth, twice); `look` how far between them, the pixels of a dp, the beat and how full the
 * colour; `glow` how much light, whether the theme is dark, how far the lights have swayed and how much there is of it all.
 */
private const val FORM = """
uniform float4 place;
uniform float4 lobes;
uniform float4 look;
uniform float4 glow;
uniform float4 tints[4];

half4 main(float2 at) {
    float2 v = at - place.xy;
    float angle = atan(v.y, v.x + 0.0001) + place.w;
    float far = place.z * (1.0 + mix(lobes.y * cos(lobes.x * angle), lobes.w * cos(lobes.z * angle), look.x));
    float d = (length(v) - far) / look.y;
    float down = smoothstep(-1.0, 1.0, v.y / place.z);

    // As the music's disc: a hair at the top, a mist at the bottom
    float soft = mix(0.7, 3.4, down * down) * (1.0 + 0.25 * look.z);
    float cover = (1.0 - smoothstep(-soft, soft, d)) * mix(0.7, 1.0, look.w);

    float u = clamp(v.x / (2.4 * place.z) + 0.5 + glow.z, 0.0, 1.0) * 3.0;
    float3 light = mix(tints[0].rgb, tints[1].rgb, smoothstep(0.0, 1.0, u));
    light = mix(light, tints[2].rgb, smoothstep(1.0, 2.0, u));
    light = mix(light, tints[3].rgb, smoothstep(2.0, 3.0, u));

    // The light it gives to the sheet around it
    float past = max(d, 0.0);
    float halo = clamp(exp(-past * past / (40.0 + 150.0 * glow.x)) * (0.1 + 0.32 * glow.x) * (0.6 + 0.4 * down), 0.0, 1.0) * (1.0 - cover);
    float3 fill = mix(light, float3(1.0), mix(0.08, 0.2, glow.y) * (1.0 - down));
    float3 color = fill * cover + light * halo;
    return half4(half3(color * glow.w), half((cover + halo) * glow.w));
}
"""

/**
 * The veil over the page and, on it, a cloth of dots that lies back and waves slowly, seen only where one of two wide
 * lights falls on it; not all of it is in focus. `now` is the seconds, how much light there is, whether the theme is
 * dark and the pixels of a dp.
 */
private const val CLOTH = """
uniform float2 size;
uniform float4 now;
uniform float4 veil;
uniform float4 tints[4];

float hash(float2 p) {
    p = fract(p * float2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float noise(float2 p) {
    float2 i = floor(p);
    float2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + float2(1.0, 0.0)), f.x), mix(hash(i + float2(0.0, 1.0)), hash(i + float2(1.0, 1.0)), f.x), f.y);
}

float3 ramp(float u) {
    u = clamp(u, 0.0, 1.0) * 3.0;
    float3 c = mix(tints[0].rgb, tints[1].rgb, smoothstep(0.0, 1.0, u));
    c = mix(c, tints[2].rgb, smoothstep(1.0, 2.0, u));
    return mix(c, tints[3].rgb, smoothstep(2.0, 3.0, u));
}

float height(float2 w, float t) {
    return noise(w + float2(t, -t * 0.7)) + 0.5 * noise(w * 2.1 + float2(-t * 1.3, t));
}

half4 main(float2 at) {
    float t = now.x;
    float2 sz = size / now.w;
    float2 s = at / now.w;

    // Two wide lights that wander and are never round
    float lit = 0.0;
    float3 sum = float3(0.0);
    for (int i = 0; i < 2; i++) {
        float k = float(i);
        float ti = t * (0.09 + 0.03 * k) + k * 3.1;
        float2 c = sz * (float2(0.24 + 0.52 * k, 0.26 + 0.5 * k) + float2(0.2 * sin(ti * 1.1 + k), 0.14 * cos(ti * 0.8 + 2.0 * k)));
        float2 dv = (s - c) / float2(sz.x * 0.55, max(sz.y * 0.36, sz.x * 0.62));
        dv += 0.4 * (float2(noise(s * 0.008 + ti), noise(s * 0.008 - ti + 5.0)) - 0.5);
        float w = exp(-dot(dv, dv) * 2.2) * mix(1.0, 0.5 + 0.5 * now.y, k);
        lit += w;
        sum += ramp(0.2 + 0.6 * k) * w;
    }
    float3 col = sum / max(lit, 0.0001);
    float light = clamp(lit, 0.0, 1.0) * (0.34 + 0.66 * now.y);

    // The cloth: how high it is here, and which way it leans
    float2 w1 = s * 0.008;
    float tt = t * 0.12;
    float h = height(w1, tt);
    float2 lean = float2(height(w1 + float2(0.6, 0.0), tt), height(w1 + float2(0.0, 0.6), tt)) - h;

    // It lies back: far and fine at the top, near and wide at the bottom
    float v = s.y / sz.y;
    float far = 1.0 / (v + 1.4);
    float2 g = float2((s.x - sz.x * 0.5) * far * 0.389, far * sz.y * 0.935) + lean * 3.6;
    float2 cell = fract(float2(0.7071 * (g.x - g.y), 0.7071 * (g.x + g.y))) - 0.5;
    float dist = length(cell);
    float shade = clamp(0.55 + 2.2 * dot(lean, float2(-0.6, -0.8)), 0.0, 1.2);

    // Out of focus a dot is wider and fainter
    float blur = max(smoothstep(0.34, 0.72, noise(s * 0.007 + float2(t * 0.04, 3.0))), smoothstep(0.22, 0.0, v) * 0.5);
    float r0 = 0.25 * (0.8 + 0.35 * shade);
    float mask = (1.0 - smoothstep(r0 - 0.06 - blur * 0.24, r0 + 0.06 + blur * 0.24, dist)) * mix(1.0, 0.42, blur);
    float core = 1.0 - smoothstep(0.0, r0, dist);

    float haze = light * mix(0.26, 0.2, now.z);
    float dots = light * mask * (0.3 + 0.7 * shade);
    // On a dark page the middle of a dot shines, on a light one it is deeper
    float3 dot0 = mix(mix(col, col * 0.6, 0.85 * core), mix(col, float3(1.0), 0.3 * core * shade), now.z);
    float a = clamp(haze + dots * 0.85, 0.0, 0.95);
    float3 color = mix(col * 0.8, dot0, dots / (haze + dots + 0.0001));

    float under = veil.a * (1.0 - a);
    return half4(half3(color * a + veil.rgb * under), half(a + under));
}
"""
