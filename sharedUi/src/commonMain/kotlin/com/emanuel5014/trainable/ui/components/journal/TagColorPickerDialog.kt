package com.emanuel5014.trainable.ui.components.journal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.apply
import com.emanuel5014.trainable.sharedui.resources.brightness
import com.emanuel5014.trainable.sharedui.resources.custom_color
import com.emanuel5014.trainable.sharedui.resources.hue
import com.emanuel5014.trainable.sharedui.resources.saturation
import com.emanuel5014.trainable.ui.redesign.ColorSlider
import com.emanuel5014.trainable.ui.redesign.DialogButtons
import com.emanuel5014.trainable.ui.redesign.HueTrack
import com.emanuel5014.trainable.ui.redesign.RedesignDialog
import com.emanuel5014.trainable.ui.redesign.inkOn
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.theme.fromHSV
import com.emanuel5014.trainable.ui.theme.toHSV
import org.jetbrains.compose.resources.stringResource

/** How far saturation and brightness can go: a tag name is written in its colour, so it must not fade into the surface. */
private const val MIN_SATURATION = 0.25f
private const val MIN_BRIGHTNESS = 0.35f

/**
 * A colour for a tag, picked freely with hue, saturation and brightness sliders. [initialColor] is where the sliders
 * start (the colour the tag has now); [onApply] gets the opaque ARGB of the chosen colour.
 */
@Composable
fun TagColorPickerDialog(initialColor: Color, onDismiss: () -> Unit, onApply: (argb: Int) -> Unit) {
    val initial = remember(initialColor) { initialColor.toHSV() }
    var hue by remember { mutableFloatStateOf(initial[0]) }
    var saturation by remember { mutableFloatStateOf(initial[1].coerceIn(MIN_SATURATION, 1f)) }
    var brightness by remember { mutableFloatStateOf(initial[2].coerceIn(MIN_BRIGHTNESS, 1f)) }
    val color = Color.fromHSV(hue, saturation, brightness)
    val argb = color.toArgb()
    val colors = rememberRedesignColors()
    RedesignDialog(
        title = stringResource(Res.string.custom_color), colors = colors, onDismiss = onDismiss,
        body = {
            Column(Modifier.padding(horizontal = 2.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(Modifier.size(80.dp).background(color, CircleShape), contentAlignment = Alignment.Center) {
                    Text(
                        "#" + (argb and 0xFFFFFF).toString(16).uppercase().padStart(6, '0'), fontSize = 13.sp, lineHeight = 17.sp,
                        fontWeight = FontWeight.Bold, color = inkOn(color), maxLines = 1
                    )
                }
                ColorSlider(stringResource(Res.string.hue), "${hue.toInt()}°", hue, { hue = it }, 0f..360f, HueTrack, color, colors)
                ColorSlider(
                    stringResource(Res.string.saturation), "${(saturation * 100).toInt()}%", saturation, { saturation = it }, MIN_SATURATION..1f,
                    Brush.horizontalGradient(listOf(Color.fromHSV(hue, MIN_SATURATION, brightness), Color.fromHSV(hue, 1f, brightness))), color, colors
                )
                ColorSlider(
                    stringResource(Res.string.brightness), "${(brightness * 100).toInt()}%", brightness, { brightness = it }, MIN_BRIGHTNESS..1f,
                    Brush.horizontalGradient(listOf(Color.fromHSV(hue, saturation, MIN_BRIGHTNESS), Color.fromHSV(hue, saturation, 1f))), color, colors
                )
            }
        }
    ) { DialogButtons(stringResource(Res.string.apply), colors, onDismiss = onDismiss, onConfirm = { onApply(argb) }) }
}
