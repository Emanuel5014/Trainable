package com.emanuel5014.trainable.ui.music

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.emanuel5014.trainable.ui.collectAsState
import com.emanuel5014.trainable.ui.redesign.PageShader
import com.emanuel5014.trainable.ui.redesign.ParticleField
import com.emanuel5014.trainable.ui.redesign.PillAura
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.canShade
import com.emanuel5014.trainable.ui.redesign.inkOn
import com.emanuel5014.trainable.ui.redesign.sheetBody
import com.emanuel5014.trainable.ui.redesign.sheetRim
import com.emanuel5014.trainable.ui.screens.onboarding.rememberReduceMotion
import com.emanuel5014.trainable.ui.theme.PhotoThemeColors
import com.materialkolor.hct.Hct
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The colours of the [cover], best first; none until they are found. */
@Composable
internal fun rememberCoverTints(cover: ImageBitmap?): List<CoverTint> {
    val found by produceState(emptyList<CoverTint>(), cover) {
        value = cover?.let {
            withContext(Dispatchers.Default) {
                runCatching {
                    val small = PhotoThemeColors.small(it)
                    CoverPalette.of(IntArray(small.width * small.height).also { pixels -> small.readPixels(pixels) }, small.width)
                }.getOrNull()
            }
        }.orEmpty()
    }
    return found
}

/**
 * This colour in another tone, still itself: a little more vivid than in the cover, as light is, and more where a dark one
 * comes to the light, which would look duller than it does there. A grey stays a grey.
 */
private fun Hct.at(tone: Double): Color {
    val vivid = if (chroma < 6.0) 1.0 else 1.15 + (tone - this.tone).coerceIn(0.0, 60.0) / 120.0
    return Color(Hct.from(hue, chroma * vivid, tone).toInt())
}

/** The four lights of the window, left to right: the colours of the cover and no other, or [accent] where there is none. */
internal fun auraLights(tints: List<CoverTint>, accent: Color, dark: Boolean): List<Color> {
    val taken = lightsOf(tints, Lights.size).map { it.argb }.ifEmpty { List(Lights.size) { accent.toArgb() } }
    return taken.mapIndexed { i, argb ->
        val hct = Hct.fromInt(argb)
        // A cover in one colour has it in more than one shade
        hct.at((if (dark) hct.tone.coerceIn(48.0, 74.0) else hct.tone.coerceIn(60.0, 82.0)) + SHADES[i])
    }
}

/** [auraLights], turning into those of the next cover. */
@Composable
internal fun rememberAuraLights(tints: List<CoverTint>, colors: RedesignColors): List<State<Color>> {
    val lights = remember(tints, colors.accent, colors.dark) { auraLights(tints, colors.accent, colors.dark) }
    val now = lights.map { animateColorAsState(it, tween(RedesignMotion.PAGE), label = "auraLight") }
    return remember { now }
}

/** The colour of these lights at [x], from 0 to 1. */
internal fun List<State<Color>>.along(x: Float): Color {
    val at = x.coerceIn(0f, 1f) * (size - 1)
    val i = at.toInt().coerceAtMost(size - 2)
    return lerp(this[i].value, this[i + 1].value, at - i)
}

private val SHADES = doubleArrayOf(-3.0, 4.0, -1.0, 6.0)

/** The colours of the window's own controls: what the theme colours in the app has here the colour of the cover. */
@Composable
internal fun rememberCoverPanelColors(tints: List<CoverTint>, colors: RedesignColors): RedesignColors {
    val (first, second) = remember(tints, colors.dark) { controlColors(tints, colors.dark) } ?: (null to null)
    val action by animateColorAsState(first ?: colors.action, tween(RedesignMotion.PAGE), label = "coverAction")
    val end by animateColorAsState(second ?: colors.gradientEnd, tween(RedesignMotion.PAGE), label = "coverEnd")
    if (first == null) return colors
    return colors.copy(
        accent = action, action = action, onAction = inkOn(action), gradientStart = action, gradientEnd = end, onGradientStart = inkOn(action), onGradientEnd = inkOn(end)
    )
}

/** The colour of the controls and the one it turns into along a bar, both read well on the window. */
internal fun controlColors(tints: List<CoverTint>, dark: Boolean): Pair<Color, Color>? {
    val first = tints.firstOrNull() ?: return null
    val main = Hct.fromInt(first.argb)
    val next = tints.getOrNull(1)?.let { Hct.fromInt(it.argb) } ?: main
    return main.at(if (dark) 80.0 else 42.0) to next.at(if (dark) 84.0 else 50.0)
}

/**
 * The surface of the music's window: one body with no line around it, frosted as the other windows, sharp at the top and
 * softer and softer going down, where the colours of the cover rise in it and melt with its edge into the page. Dust drifts in it, by the edge. It opens
 * full of energy and settles; while the music plays the lights beat as [MusicDisc] does, paused it is a still, firm sheet.
 */
@Composable
internal fun rememberMusicAura(tints: List<CoverTint>, playing: Boolean, colors: RedesignColors, shaded: Boolean = canShade): PillAura {
    val still = rememberReduceMotion()
    val lights = rememberAuraLights(tints, colors)
    val alive = animateFloatAsState(if (playing) 1f else 0f, tween(RedesignMotion.PAGE), label = "auraAlive")
    val burst = remember { Animatable(0f) }
    LaunchedEffect(playing, still) {
        if (!playing || still) return@LaunchedEffect burst.snapTo(0f)
        burst.animateTo(1f, tween(BURST_UP_MS, easing = LinearEasing))
        burst.animateTo(0f, tween(BURST_DOWN_MS, easing = RedesignMotion.Smooth))
    }
    val density = LocalDensity.current.density
    val field = produceState<ParticleField?>(null, density) { value = withContext(Dispatchers.Default) { ParticleField(density) } }
    val seconds = remember { mutableFloatStateOf(0f) }
    val resumed by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
    val moving = !still && resumed.isAtLeast(Lifecycle.State.STARTED)
    if (moving) LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        while (true) withFrameNanos { now ->
            // Paused, the current slows down until it stops
            seconds.floatValue += (now - last) / 1e9f * alive.value
            last = now
        }
    }
    return remember(colors.sheetBody, colors.sheetRim, colors.dark, still) { MusicAura(field, lights, alive, burst.asState(), seconds, colors, beats = !still, shaded) }
}

private const val BURST_UP_MS = 420
private const val BURST_DOWN_MS = 1600

/** How much of the energy of the opening is left while the music plays. */
private const val STEADY = 0.55f

private class MusicAura(
    private val field: State<ParticleField?>, private val lights: List<State<Color>>, private val alive: State<Float>, private val burst: State<Float>,
    private val seconds: State<Float>, private val colors: RedesignColors, private val beats: Boolean, shaded: Boolean
) : PillAura {
    private val paint = Paint()
    private val program = if (shaded) PageShader(SURFACE) else null
    private val path = Path()
    private val spots = FloatArray(Lights.size * 4)
    private val tints = FloatArray(Lights.size * 4)

    override fun DrawScope.surface(corner: Float, at: Offset, open: Float, alpha: Float) {
        if (alpha <= 0f || size.width <= 0f || size.height <= 0f) return
        val time = seconds.value
        val beat = if (beats) MusicBeat.at(time * 1000f % MusicBeat.BAR_MS / MusicBeat.BAR_MS) * alive.value else 0f
        val energy = lerp(STEADY * alive.value, 1f, burst.value) * open
        val band = min(size.height * 0.62f, 190.dp.toPx())
        val glow = lerp(0.45f, 0.85f, alive.value) * open
        Lights.forEachIndexed { i, light ->
            val t = 2f * PI.toFloat() * time / DRIFT_SECONDS * light.speed + light.offset
            spots[i * 4] = size.width * (light.x + 0.12f * sin(t))
            spots[i * 4 + 1] = size.height + band * (0.06f + 0.10f * sin(t + i))
            spots[i * 4 + 2] = max(size.width * 0.42f, band * 1.1f) * (0.92f + 0.16f * beat)
            spots[i * 4 + 3] = glow * (0.85f + 0.15f * sin(t * 2f + i) + 0.25f * beat)
            val color = lights[i].value
            tints[i * 4] = color.red
            tints[i * 4 + 1] = color.green
            tints[i * 4 + 2] = color.blue
            tints[i * 4 + 3] = 1f
        }
        val firm = lerp(0.75f, 3.dp.toPx(), energy)
        val soft = lerp(0.75f, 22.dp.toPx(), energy) * (1f + 0.12f * beat)
        if (program != null) shaded(program, corner, band, firm, soft, energy, alpha) else layered(corner, soft, alpha)
        dust(corner, at, time, energy * alpha)
    }

    private fun DrawScope.shaded(program: PageShader, corner: Float, band: Float, firm: Float, soft: Float, energy: Float, alpha: Float) {
        val body = colors.sheetBody
        val rim = colors.sheetRim
        program.set("size", size.width, size.height)
        program.set("shape", corner, band, firm, soft)
        program.set("body", body.red, body.green, body.blue, body.alpha)
        program.set("rim", rim.red, rim.green, rim.blue, rim.alpha * (1f - energy / STEADY).coerceIn(0f, 1f))
        program.set("fade", alpha, 0.5.dp.toPx())
        program.set("spots", *spots)
        program.set("tints", *tints)
        val past = soft * 2f
        drawRect(ShaderBrush(program.shader()), Offset(-past, -past), Size(size.width + past * 2, size.height + past * 2))
    }

    /** Where the system has no shaders: sheets one in the other make the soft edge, and the lights are drawn on them. */
    private fun DrawScope.layered(corner: Float, soft: Float, alpha: Float) {
        val body = colors.sheetBody.copy(alpha = 1f)
        // All of them together let through what the body does
        val each = 1f - (1f - colors.sheetBody.alpha.coerceAtMost(0.985f)).pow(1f / SHEETS)
        for (i in 0 until SHEETS) {
            val out = soft * 0.6f * (1f - 2f * i / (SHEETS - 1))
            drawRoundRect(
                body, Offset(-out * 0.3f, -out * 0.15f), Size(size.width + out * 0.6f, size.height + out * 1.15f), CornerRadius((corner + out).coerceAtLeast(0f)),
                alpha = each * alpha
            )
        }
        path.rewind()
        path.addRoundRect(RoundRect(Rect(Offset.Zero, size), CornerRadius(corner)))
        clipPath(path) {
            Lights.indices.forEach { i ->
                val color = lights[i].value
                val middle = Offset(spots[i * 4], spots[i * 4 + 1])
                val radius = spots[i * 4 + 2]
                val strong = (spots[i * 4 + 3] * 0.6f * alpha).coerceIn(0f, 1f)
                drawCircle(Brush.radialGradient(0f to color.copy(alpha = strong), 0.5f to color.copy(alpha = strong * 0.35f), 1f to color.copy(alpha = 0f), center = middle, radius = radius), radius, middle)
            }
        }
    }

    private fun DrawScope.dust(corner: Float, at: Offset, time: Float, strength: Float) {
        val field = field.value ?: return
        if (strength <= 0f) return
        field.move(time, size, corner, at)
        // Lighter than the lights it comes out of (darker on a light page), and of the colour that is under it
        val ink = if (colors.dark) Color.White else Color.Black
        drawIntoCanvas { canvas ->
            field.draw(canvas, paint, 0.85f * strength) { x -> lerp(lights.along(x / size.width), ink, 0.3f) }
        }
    }
}

private const val SHEETS = 7
private const val DRIFT_SECONDS = 9f

private class Light(val x: Float, val speed: Int, val offset: Float)

private val Lights = listOf(Light(0.12f, 1, 0f), Light(0.38f, 2, 2.1f), Light(0.64f, 1, 4.2f), Light(0.88f, 2, 5.3f))

/**
 * Body, edge and lights in one go. `shape` is the corner, the height the lights reach, and how soft the edge is at the
 * top and at the bottom; `spots` are the lights (x, y, radius, strength) and `tints` their colours.
 */
private const val SURFACE = """
uniform float2 size;
uniform float4 shape;
uniform float4 body;
uniform float4 rim;
uniform float2 fade;
uniform float4 spots[4];
uniform float4 tints[4];

half4 main(float2 p) {
    float2 q = abs(p - size * 0.5) - size * 0.5 + shape.x;
    float d = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - shape.x;
    float down = clamp(p.y / size.y, 0.0, 1.0);

    // The edge: a hair at the top, a mist at the bottom
    float soft = mix(shape.z, shape.w, smoothstep(0.3, 1.0, down));
    float cover = 1.0 - smoothstep(-soft, soft, d);

    // The lights mix where they meet, and never add up to white
    float3 sum = float3(0.0);
    float weight = 0.0001;
    for (int i = 0; i < 4; i++) {
        float near = max(0.0, 1.0 - length((p - spots[i].xy) * float2(1.0, 1.25)) / spots[i].z);
        float w = near * near * spots[i].w;
        sum += tints[i].rgb * w;
        weight += w;
    }
    float rise = smoothstep(size.y - shape.y, size.y, p.y);
    // More of it right on the edge, where the body thins out
    float edge = smoothstep(-soft * 2.5 - 1.0, soft, d) * rise;
    float lit = clamp((1.0 - exp(-1.5 * weight)) * (0.25 + 0.6 * rise) + 0.25 * edge * min(1.0, weight * 2.0), 0.0, 1.0);

    // Frosted as every window: the page, blurred, is seen through the body and, less, through the lights
    float a = mix(body.a, mix(body.a, 1.0, 0.6), lit);
    float3 color = mix(body.rgb, sum / weight, lit);

    // At rest the sheet has the thin line of the others
    float line = rim.a * (1.0 - smoothstep(fade.y, fade.y + 1.0, abs(d + fade.y)));
    color = mix(color, rim.rgb, line);

    // A grain finer than the eye sees: no steps in the dark
    float grain = fract(sin(dot(p, float2(12.9898, 78.233))) * 43758.5453) - 0.5;
    color = clamp(color + grain / 160.0, 0.0, 1.0);
    a *= cover * fade.x;
    return half4(half3(color * a), half(a));
}
"""
