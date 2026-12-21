package com.emanuel5014.trainable.ui.redesign

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.emanuel5014.trainable.data.model.GlassPart
import com.emanuel5014.trainable.ui.glass.LocalPlatformGlass
import com.emanuel5014.trainable.ui.screens.onboarding.rememberReduceMotion
import com.emanuel5014.trainable.ui.theme.LocalGlassSettings
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.map

private val SliderHeight = 40.dp

/**
 * The slider of the design: a track filled up to a round knob in Ritmo, which turns to glass under the finger, up to a
 * thin bar in Material 3. With a [track]
 * of its own (the hues, the strength of a colour) nothing is filled and the knob takes the colour it is on ([knob]).
 * [wavy] (Material only): what is behind the knob is a wave, as in Android's own music player, that travels while
 * [waveMoving] and lies flat when it stops or the knob is held; what is ahead of it a thin line.
 */
@Composable
fun RedesignSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    colors: RedesignColors,
    modifier: Modifier = Modifier,
    range: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    enabled: Boolean = true,
    track: List<Color>? = null,
    knob: Color? = null,
    onFinished: (() -> Unit)? = null,
    wavy: Boolean = false,
    waveMoving: Boolean = false
) {
    val touch = remember { MutableInteractionSource() }
    val glass = LocalPlatformGlass.current
    if (track == null && LocalGlassSettings.current.isOn(GlassPart.Sliders) && glass.hasGlassSlider) {
        glass.GlassSlider(
            value, onValueChange, modifier, enabled, range, steps, onFinished,
            SliderDefaults.colors(activeTrackColor = colors.action.compositeOver(colors.cardHigh), inactiveTrackColor = colors.track), touch
        )
        return
    }
    val pressed by touch.collectIsPressedAsState()
    val dragged by touch.collectIsDraggedAsState()
    // When the finger starts to move, Material ends the press a moment before the drag begins: in between the knob is
    // not let go of, or it would start to shrink back and grow again
    var held by remember { mutableStateOf(false) }
    val touched = pressed || dragged
    LaunchedEffect(touched) {
        if (!touched) delay(LET_GO_MS)
        held = touched
    }
    val grown by animateFloatAsState(if (held) 1f else 0f, tween(RedesignMotion.PAGE, easing = RedesignMotion.bouncy(colors.material)), label = "knob")
    val clear by animateFloatAsState(if (held && !colors.material) 1f else 0f, tween(RedesignMotion.OPEN, easing = RedesignMotion.Fade), label = "glass")
    val bar = colors.material && track == null
    val wave = bar && wavy
    val knobWidth = if (bar) 4.dp else KnobSize
    val thickness = if (bar) 16.dp else if (track != null) 12.dp else 8.dp
    var length by remember { mutableIntStateOf(0) }
    val still = rememberReduceMotion()
    val height by animateFloatAsState(if (wave && waveMoving && !held) 1f else 0f, tween(RedesignMotion.PAGE), label = "waveHeight")
    val phase = remember { mutableFloatStateOf(0f) }
    if (wave && waveMoving && !still) LaunchedEffect(Unit) {
        var last = withFrameMillis { it }
        while (true) withFrameMillis { now ->
            // One wavelength a second, as Material's own wavy indicators
            phase.floatValue = (phase.floatValue + (now - last) / 1000f * 2f * PI.toFloat()) % (2f * PI.toFloat())
            last = now
        }
    }
    Slider(
        value = value, onValueChange = onValueChange, modifier = modifier.height(SliderHeight).alpha(if (enabled) 1f else 0.4f), enabled = enabled,
        onValueChangeFinished = onFinished, interactionSource = touch, steps = steps, valueRange = range,
        thumb = { state ->
            if (wave) Box(Modifier.size(knobWidth, WaveKnobHeight).graphicsLayer { scaleY = 1f + 0.25f * grown }.background(colors.accent, CircleShape))
            else if (bar) Box(Modifier.size(knobWidth, SliderHeight).graphicsLayer { scaleX = 1f - 0.5f * grown }.background(colors.accent, CircleShape))
            else Knob(state.part, grown, clear, thickness, length, colors, track, knob)
        },
        track = { state ->
            // From edge to edge of the slider, not only between the two ends of the knob's middle
            Canvas(Modifier.fillMaxWidth().height(thickness).onSizeChanged { length = it.width }) {
                val over = knobWidth.toPx() / 2
                val at = state.part
                if (wave) drawWavyTrack(at, over, colors, height, phase.floatValue)
                else if (clear == 0f) drawTrack(at, over, size.width, colors, track, bar)
                else {
                    // What is under the glass is seen through it, blurred
                    val half = KnobSize.toPx() / 2 * (1f + KNOB_GROWTH * grown) - 0.5.dp.toPx()
                    val middle = Offset(size.width * at, size.height / 2)
                    val hole = Path().apply {
                        addRoundRect(RoundRect(Rect(middle, half), CornerRadius(knobCorner(grown).toPx())))
                    }
                    clipPath(hole, ClipOp.Difference) { drawTrack(at, over, size.width, colors, track, bar) }
                }
            }
        }
    )
}

private val KnobSize = 28.dp

/** How long the knob must be left alone to count as let go of. */
private const val LET_GO_MS = 90L
private val WaveKnobHeight = 20.dp
private val WaveLine = 4.dp
private val WaveHeight = 3.dp
private val WaveLength = 20.dp
private val WaveGap = 6.dp

/** The music's track: a wave up to the knob, [height] of its full height and moved along by [phase], then a thin line. */
private fun DrawScope.drawWavyTrack(at: Float, over: Float, colors: RedesignColors, height: Float, phase: Float) {
    val line = WaveLine.toPx()
    val middle = size.height / 2
    val knob = size.width * at
    val gap = WaveGap.toPx()
    val end = size.width + over
    val restStart = (knob + gap).coerceAtLeast(-over + line / 2)
    if (restStart < end - line / 2) drawLine(colors.track, Offset(restStart, middle), Offset(end - line / 2, middle), line, StrokeCap.Round)
    val waveEnd = knob - gap
    val start = -over + line / 2
    if (waveEnd <= start) return
    val amplitude = WaveHeight.toPx() * height
    val k = 2f * PI.toFloat() / WaveLength.toPx()
    val path = Path().apply {
        moveTo(start, middle + amplitude * sin(start * k - phase))
        var x = start
        while (x < waveEnd) {
            x = minOf(x + 2f, waveEnd)
            lineTo(x, middle + amplitude * sin(x * k - phase))
        }
    }
    drawPath(path, colors.accent, style = Stroke(line, cap = StrokeCap.Round))
}
private const val KNOB_GROWTH = 0.08f

private fun knobCorner(grown: Float): Dp = lerp(KnobSize / 2, 9.dp, grown)

/** Where it is between the ends of its range. */
private val SliderState.part: Float
    get() {
        val span = valueRange.endInclusive - valueRange.start
        return if (span > 0f) ((value - valueRange.start) / span).coerceIn(0f, 1f) else 0f
    }

/** The track of a slider whose knob's middle goes from 0 to [length], [over] more at both ends. */
private fun DrawScope.drawTrack(at: Float, over: Float, length: Float, colors: RedesignColors, track: List<Color>?, bar: Boolean) {
    val radius = CornerRadius(size.height / 2)
    val whole = Size(length + over * 2, size.height)
    translate(left = -over) {
        if (track != null) {
            // Each colour where the middle of the knob meets it
            drawRoundRect(Brush.horizontalGradient(track, startX = over, endX = over + length), size = whole, cornerRadius = radius)
            return@translate
        }
        drawRoundRect(colors.track, size = whole, cornerRadius = radius)
        if (at == 0f) return@translate
        val filled = Size(whole.width * at, size.height)
        if (bar) drawRoundRect(colors.accent, size = filled, cornerRadius = radius)
        else drawRoundRect(Brush.horizontalGradient(listOf(colors.gradientStart, colors.gradientEnd), endX = filled.width), size = filled, cornerRadius = radius)
    }
}

/**
 * The knob of Ritmo. While it is held ([grown], [clear]) the white disc squares up into a piece of frosted glass, with a
 * thin line around its edge that goes as far as the slider is ([at]).
 */
@Composable
private fun Knob(at: Float, grown: Float, clear: Float, thickness: Dp, length: Int, colors: RedesignColors, track: List<Color>?, knob: Color?) {
    val shape = RoundedCornerShape(knobCorner(grown))
    Box(Modifier.size(KnobSize).graphicsLayer { scaleX = 1f + KNOB_GROWTH * grown; scaleY = scaleX }) {
        // Only around the knob: the glass would show the shadow under it
        Box(
            Modifier.matchParentSize().drawWithContent {
                if (clear == 0f) drawContent()
                else clipPath(Path().apply { addRoundRect(RoundRect(size.toRect(), CornerRadius(knobCorner(grown).toPx()))) }, ClipOp.Difference) {
                    this@drawWithContent.drawContent()
                }
            }.shadow(4.dp, shape, clip = false)
        )
        KnobBody(at, grown, clear, thickness, length, colors, track, knob, Modifier.matchParentSize().clip(shape))
    }
}

@Composable
private fun KnobBody(
    at: Float, grown: Float, clear: Float, thickness: Dp, length: Int, colors: RedesignColors, track: List<Color>?, knob: Color?, modifier: Modifier
) {
    val ink = knob ?: colors.accent
    Box(modifier) {
        if (clear > 0f) Canvas(Modifier.matchParentSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
            drawBlurredTrack(at, thickness.toPx(), length.toFloat(), colors, track)
        }
        val body = lerp(1f, if (colors.dark) 0.38f else 0.55f, clear)
        Canvas(Modifier.matchParentSize()) { drawRect(Color.White, alpha = body) }
        if (knob != null) Box(Modifier.matchParentSize().graphicsLayer { alpha = 1f - clear }.padding(4.dp).background(knob, CircleShape))
        if (clear > 0f) {
            Canvas(Modifier.matchParentSize().graphicsLayer { alpha = 0.12f * clear; compositingStrategy = CompositingStrategy.Offscreen }) { drawInnerLight(at, ink) }
            Canvas(Modifier.matchParentSize().graphicsLayer { alpha = clear }) {
                val corner = knobCorner(grown).toPx()
                drawEdge(SolidColor(if (colors.dark) Color.White.copy(alpha = 0.35f) else Color.Black.copy(alpha = 0.06f)), 0.5.dp.toPx(), corner)
                rotate(-90f) { drawEdge(edgeLine(at, ink), 1.2.dp.toPx(), corner) }
            }
        }
    }
}

private fun DrawScope.drawEdge(brush: Brush, width: Float, corner: Float) = drawRoundRect(
    brush, Offset(width / 2, width / 2), Size(size.width - width, size.height - width), CornerRadius(corner - width / 2), style = Stroke(width)
)

/** The line starts at the top and is brightest at its end: a little at the start of the slider, the whole turn at its end. */
private fun DrawScope.edgeLine(at: Float, ink: Color): Brush {
    val end = endAngle(at)
    val rest = end + 10f
    fun light(part: Float) = ink.copy(alpha = ink.alpha * part)
    val stops = buildList {
        add(0f to light(0f))
        add(14f to light(0.30f))
        add(maxOf(14f, end - 40f) to light(0.45f))
        add(end to light(0.80f))
        if (rest < 360f) {
            add(rest to light(0f))
            add(360f to light(0f))
        } else add(360f to light(0.80f * (rest - 360f) / 10f))
    }
    return Brush.sweepGradient(*stops.map { (angle, color) -> angle / 360f to color }.toTypedArray())
}

/** The faint light the end of the line throws inside. */
private fun DrawScope.drawInnerLight(at: Float, ink: Color) {
    val none = ink.copy(alpha = 0f)
    rotate(endAngle(at) - 40f - 90f) {
        drawCircle(Brush.sweepGradient(0f to none, 40f / 360f to ink, 52f / 360f to none, 1f to none), size.maxDimension)
    }
    drawRect(Brush.radialGradient(0.64f to Color.Transparent, 1f to Color.Black, radius = size.width / 2), blendMode = BlendMode.DstIn)
}

private fun endAngle(at: Float) = 40f + at * 320f

/** The stretch of track under the knob as glass blurs it; drawn, since not every phone can blur. */
private fun DrawScope.drawBlurredTrack(at: Float, thickness: Float, length: Float, colors: RedesignColors, track: List<Color>?) {
    val blur = 6.dp.toPx()
    if (track != null) {
        val start = size.width / 2 - length * at
        drawRect(Brush.horizontalGradient(track, startX = start, endX = start + length))
    }
    else {
        val end = size.width * at
        drawRect(Brush.horizontalGradient(listOf(colors.gradientEnd, colors.track), startX = end - blur * 1.5f, endX = end + blur * 1.5f))
    }
    fun below(distance: Float) = 1f / (1f + exp(-1.7f * distance / blur))
    val light = (0..8).map { step ->
        val far = size.height * step / 8 - size.height / 2
        Color.Black.copy(alpha = (below(far + thickness / 2) - below(far - thickness / 2)).coerceIn(0f, 1f))
    }
    drawRect(Brush.verticalGradient(light), blendMode = BlendMode.DstIn)
}

/** Every hue, for the track of the slider that picks one. */
val HueTrack: List<Color> = (0..12).map { Color.hsv(it * 30f % 360f, 1f, 1f) }

/** A part of a colour (its hue, its strength) with its name and value over the slider. */
@Composable
fun ColorSlider(
    label: String,
    valueText: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    range: ClosedFloatingPointRange<Float>,
    track: List<Color>?,
    knob: Color?,
    colors: RedesignColors,
    modifier: Modifier = Modifier,
    onFinished: (() -> Unit)? = null
) = Column(modifier) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on)
        Text(valueText, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on)
    }
    RedesignSlider(
        value, onValueChange, colors, Modifier.semantics { contentDescription = label; stateDescription = valueText }, range,
        track = track, knob = knob, onFinished = onFinished
    )
}
