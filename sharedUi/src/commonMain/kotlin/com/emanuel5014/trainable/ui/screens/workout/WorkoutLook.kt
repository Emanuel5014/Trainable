package com.emanuel5014.trainable.ui.screens.workout

import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.util.lerp
import com.emanuel5014.trainable.ui.glass.CardGlassSource
import com.emanuel5014.trainable.ui.glass.LocalPlatformGlass
import com.emanuel5014.trainable.ui.redesign.LocalCardGlass
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.screens.onboarding.rememberReduceMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

/** How the page of a workout looks: its [colors], and what its cards frost; they are plain without the [glow] (0). */
internal class WorkoutLook(val colors: RedesignColors, val glow: Float, val cardGlass: CardGlassSource?)

/**
 * The page of a workout has a background of its own, a [glow] of the theme's colours, or nothing at all. Its cards let
 * the glow through: there is nothing in it to blur, so only the glass of the cards costs more than a see-through body.
 */
@Composable
internal fun rememberWorkoutLook(glow: Float): WorkoutLook {
    val solid = rememberRedesignColors()
    val lens = LocalPlatformGlass.current.rememberCardSource()
    return remember(solid, lens, glow) {
        val veiled = glow > 0f && lens == null
        val colors = when {
            !veiled -> solid
            solid.material -> solid.copy(cardMid = solid.cardMid.copy(alpha = MaterialVeil), cardHigh = solid.cardHigh.copy(alpha = MaterialVeil))
            else -> solid.copy(cardMid = solid.cardVeil, cardHigh = solid.cardVeil)
        }
        WorkoutLook(colors, glow, lens ?: if (veiled) SeeThroughCards else null)
    }
}

private const val MaterialVeil = 0.72f

private object SeeThroughCards : CardGlassSource {
    override fun record(modifier: Modifier): Modifier = modifier

    @Composable
    override fun frost(modifier: Modifier, shape: () -> Shape, body: Color): Modifier =
        modifier.drawBehind { drawOutline(shape().createOutline(size, layoutDirection, this), body) }
}

private val LocalWorkoutLook = staticCompositionLocalOf<WorkoutLook?> { null }

/** What lies on the page of a workout, over its background: its cards frost it. Not the panel below, nor what opens over the page. */
@Composable
internal fun OnWorkoutPage(look: WorkoutLook, content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalWorkoutLook provides look, LocalCardGlass provides look.cardGlass, content = content)

/** The colours of the page of a workout: see-through cards over a background. */
@Composable
internal fun workoutColors(): RedesignColors = LocalWorkoutLook.current?.colors ?: rememberRedesignColors()

/** The page of a workout under everything else. While the lifter is [resting] its glow goes down. */
@Composable
internal fun WorkoutBackground(look: WorkoutLook, resting: Boolean, modifier: Modifier = Modifier) {
    val colors = look.colors
    if (look.glow <= 0f) {
        Spacer(modifier.fillMaxSize().background(colors.page))
        return
    }
    val rest by animateFloatAsState(if (resting) 1f else 0f, tween(GlowRestMillis, easing = RedesignMotion.Fade), label = "glowRest")
    var seconds by remember { mutableFloatStateOf(0f) }
    if (!rememberReduceMotion()) LaunchedEffect(Unit) {
        // So slow that a few steps a second are enough: the screen is on for the whole workout. Off screen no frame comes
        var last = withFrameMillis { it }
        while (true) {
            delay(GlowStepMillis)
            val now = withFrameMillis { it }
            seconds += (now - last).coerceAtMost(200L) / 1000f
            last = now
        }
    }
    val bright = if (colors.dark) GlowDark else GlowLight
    val low = if (colors.dark) GlowDarkResting else GlowLightResting
    // A light theme colour, the white of a theme of greys above all, shines more than the others in the dark
    val calm = if (colors.dark) lerp(1f, GlowCalm, colors.gradientStart.luminance()) else 1f
    val force = look.glow * GlowMost * calm
    Spacer(modifier.fillMaxSize().background(colors.page).clipToBounds().drawBehind {
        drawGlow(colors, seconds) { (lerp(bright[it], low[it], rest) * force).coerceAtMost(1f) }
    })
}

/** Three large soft lights: one at the top left, one at the right, and one at the bottom that turns from a colour to the other. */
private fun DrawScope.drawGlow(colors: RedesignColors, seconds: Float, strength: (Int) -> Float) {
    val unit = size.width / 390f
    fun wave(period: Float) = EaseInOut.transform(1f - kotlin.math.abs(1f - (seconds / (period / 2f)) % 2f))
    val from = colors.gradientStart
    val to = colors.gradientEnd
    val first = wave(9f)
    light(from, strength(0), Offset(120f + 40f * first, 140f + 60f * first) * unit, 300f * (1f + 0.18f * first) * unit)
    val second = wave(11f)
    light(to, strength(1), Offset(310f - 50f * second, 480f - 40f * second) * unit, 310f * (1.1f - 0.18f * second) * unit)
    val turn = (seconds / 14f % 1f) * 2f * PI.toFloat()
    val middle = Offset(200f * unit, size.height + 60f * unit)
    val arm = Offset(cos(turn), sin(turn) * 0.7f) * (130f * unit)
    light(from, strength(2), middle + arm, 330f * unit)
    light(lerp(from, to, 0.8f), strength(2), middle - arm, 330f * unit)
}

private fun DrawScope.light(color: Color, strength: Float, center: Offset, radius: Float) = drawCircle(
    Brush.radialGradient(
        // Falls off as a blurred disc does, with no edge to be seen
        0f to color.copy(alpha = strength), 0.25f to color.copy(alpha = strength * 0.82f), 0.5f to color.copy(alpha = strength * 0.45f),
        0.75f to color.copy(alpha = strength * 0.13f), 1f to color.copy(alpha = 0f), center = center, radius = radius
    ), radius, center
)

private const val GlowRestMillis = 600
private const val GlowStepMillis = 40L

/** What the lights below are multiplied by at the strongest the user can ask for. */
private const val GlowMost = 2.4f

/** What is left of them in the dark with a white theme colour. */
private const val GlowCalm = 0.65f

/** How strong the three lights are, one to the other. */
private val GlowDark = floatArrayOf(0.30f, 0.18f, 0.24f)
private val GlowDarkResting = floatArrayOf(0.13f, 0.14f, 0.14f)
private val GlowLight = floatArrayOf(0.22f, 0.15f, 0.18f)
private val GlowLightResting = floatArrayOf(0.11f, 0.12f, 0.11f)
