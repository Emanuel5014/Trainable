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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.model.GlassPart
import com.emanuel5014.trainable.ui.glass.LocalPlatformGlass
import com.emanuel5014.trainable.ui.theme.LocalGlassSettings
import kotlinx.coroutines.flow.map

private val SliderHeight = 40.dp

/**
 * The slider of the design: a track filled up to a round knob in Ritmo, up to a thin bar in Material 3. With a [track]
 * of its own (the hues, the strength of a colour) nothing is filled and the knob takes the colour it is on ([knob]).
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
    track: Brush? = null,
    knob: Color? = null,
    onFinished: (() -> Unit)? = null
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
    val held by animateFloatAsState(if (pressed || dragged) 1f else 0f, tween(RedesignMotion.OPEN, easing = RedesignMotion.bouncy(colors.material)), label = "knob")
    val bar = colors.material && track == null
    Slider(
        value = value, onValueChange = onValueChange, modifier = modifier.height(SliderHeight).alpha(if (enabled) 1f else 0.4f), enabled = enabled,
        onValueChangeFinished = onFinished, interactionSource = touch, steps = steps, valueRange = range,
        thumb = {
            if (bar) Box(Modifier.size(width = 4.dp, height = SliderHeight).graphicsLayer { scaleX = 1f - 0.5f * held }.background(colors.accent, CircleShape))
            else Box(
                Modifier.size(28.dp).graphicsLayer { scaleX = 1f + 0.12f * held; scaleY = scaleX }
                    .shadow(4.dp, CircleShape).background(Color.White, CircleShape)
                    .then(if (knob == null) Modifier else Modifier.padding(4.dp).background(knob, CircleShape))
            )
        },
        track = { state ->
            Canvas(Modifier.fillMaxWidth().height(if (bar) 16.dp else if (track != null) 12.dp else 8.dp)) {
                val radius = CornerRadius(size.height / 2)
                if (track != null) {
                    drawRoundRect(track, cornerRadius = radius)
                    return@Canvas
                }
                val span = state.valueRange.endInclusive - state.valueRange.start
                val at = if (span > 0f) ((state.value - state.valueRange.start) / span).coerceIn(0f, 1f) else 0f
                val filled = Size(size.width * at, size.height)
                drawRoundRect(colors.track, cornerRadius = radius)
                if (at > 0f) {
                    if (bar) drawRoundRect(colors.accent, size = filled, cornerRadius = radius)
                    else drawRoundRect(Brush.horizontalGradient(listOf(colors.gradientStart, colors.gradientEnd), endX = filled.width), size = filled, cornerRadius = radius)
                }
            }
        }
    )
}

/** Every hue, for the track of the slider that picks one. */
val HueTrack: Brush = Brush.horizontalGradient((0..12).map { Color.hsv(it * 30f % 360f, 1f, 1f) })

/** A part of a colour (its hue, its strength) with its name and value over the slider. */
@Composable
fun ColorSlider(
    label: String,
    valueText: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    range: ClosedFloatingPointRange<Float>,
    track: Brush?,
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
