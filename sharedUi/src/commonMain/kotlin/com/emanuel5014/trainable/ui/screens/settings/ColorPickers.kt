package com.emanuel5014.trainable.ui.screens.settings

import com.emanuel5014.trainable.ui.theme.rememberThemePhotoPicker
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.theme_hex
import com.emanuel5014.trainable.sharedui.resources.theme_photo_colors
import com.emanuel5014.trainable.sharedui.resources.theme_photo_desc
import com.emanuel5014.trainable.sharedui.resources.theme_photo_pick
import com.emanuel5014.trainable.sharedui.resources.theme_save
import com.emanuel5014.trainable.sharedui.resources.theme_saved
import com.emanuel5014.trainable.sharedui.resources.theme_saved_name
import com.emanuel5014.trainable.sharedui.resources.theme_saved_remove
import com.emanuel5014.trainable.ui.redesign.ColorSlider
import com.emanuel5014.trainable.ui.redesign.FieldLabel
import com.emanuel5014.trainable.ui.redesign.HueTrack
import com.emanuel5014.trainable.ui.redesign.RedesignField
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.pressShrink
import com.emanuel5014.trainable.ui.redesign.redesignButton
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.redesign.rememberRedesignPress
import com.emanuel5014.trainable.ui.screens.settings.search.SettingKey
import com.emanuel5014.trainable.ui.screens.settings.search.settingsTarget
import com.emanuel5014.trainable.ui.theme.PhotoThemeColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** What both styles pick a colour with: circles, the named rows under them, sliders and a hex code. */

/** A colour to pick, ringed while it is the one in use. */
@Composable
internal fun ColorDot(fill: Color, label: String?, selected: Boolean, size: Dp = 46.dp, onClick: () -> Unit) {
    val colors = settingsColors()
    val press = rememberRedesignPress()
    Box(
        Modifier
            .size(size)
            .pressShrink(press)
            .border(2.dp, if (selected) colors.accent else Color.Transparent, CircleShape)
            .selectable(selected, press.interaction, null, role = Role.RadioButton, onClick = onClick)
            .then(if (label == null) Modifier else Modifier.semantics { contentDescription = label })
            .padding(if (selected) 5.dp else 2.dp)
            .background(fill, CircleShape)
    )
}

/** The four tones of a Material colour: primary, secondary, tertiary and the surface, a quarter each. */
@Composable
internal fun ToneCircle(tones: List<Color>, modifier: Modifier = Modifier) = Canvas(modifier.clip(CircleShape)) {
    if (tones.size < 4) drawRect(tones.firstOrNull() ?: Color.Gray)
    else tones.take(4).forEachIndexed { index, tone -> drawArc(tone, 180f + 90f * index, 90f, useCenter = true) }
}

/** A [ToneCircle] to pick, with a check on it while it is the one in use. */
@Composable
internal fun ToneDot(tones: List<Color>, selected: Boolean, label: String? = null, onClick: () -> Unit) {
    val colors = settingsColors()
    val press = rememberRedesignPress()
    Box(
        Modifier.size(50.dp).pressShrink(press).border(2.dp, if (selected) colors.accent else Color.Transparent, CircleShape)
            .selectable(selected, press.interaction, null, role = Role.RadioButton, onClick = onClick)
            .then(if (label == null) Modifier else Modifier.semantics { contentDescription = label })
            .padding(if (selected) 5.dp else 2.dp)
    ) { ToneCircle(tones, Modifier.fillMaxSize()) }
}

/** Half white and half black: the palette without a colour. */
internal val HalfAndHalf: Brush = Brush.linearGradient(0.5f to Color.White, 0.5f to Color.Black)

/** Where the colour comes from when it is none of the circles: its mark, its name and what it is. */
@Composable
internal fun ColorSourceRow(title: String, description: String, selected: Boolean, mark: @Composable () -> Unit, onClick: () -> Unit) {
    val colors = settingsColors()
    val press = rememberRedesignPress()
    val shape = RoundedCornerShape(26.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .pressShrink(press)
            .background(colors.track, shape)
            .border(1.5.dp, if (selected) colors.accent else Color.Transparent, shape)
            .selectable(selected, press.interaction, null, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape)) { mark() }
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on)
            Text(description, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium, color = colors.onVariant)
        }
        if (selected) PickedMark()
    }
}

/** The check on what is picked. */
@Composable
internal fun PickedMark(modifier: Modifier = Modifier) {
    val colors = settingsColors()
    Box(modifier.size(24.dp).background(colors.pick, CircleShape), contentAlignment = Alignment.Center) {
        Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.onPick, modifier = Modifier.size(16.dp))
    }
}

@Composable
internal fun ColorSourceMark(fill: Brush) = Box(Modifier.fillMaxSize().background(fill))

/** The colours found in the photo as the mark of "From a photo", or a picture while there is none. */
@Composable
internal fun PhotoMark(photoColors: List<Int>) {
    val colors = settingsColors()
    if (photoColors.isEmpty()) Box(Modifier.fillMaxSize().background(colors.pick), contentAlignment = Alignment.Center) {
        Icon(Icons.Rounded.Image, contentDescription = null, tint = colors.onPick, modifier = Modifier.size(20.dp))
    } else ToneCircle(List(4) { Color(photoColors[it % photoColors.size]) }, Modifier.fillMaxSize())
}

/** Asks for a photo and hands back the colours found in it; a photo without any changes nothing. */
@Composable
internal fun rememberPhotoColorsPicker(onColors: (List<Int>) -> Unit): () -> Unit {
    val scope = rememberCoroutineScope()
    val current by rememberUpdatedState(onColors)
    return rememberThemePhotoPicker { bitmap ->
        scope.launch {
            val found = withContext(Dispatchers.Default) { PhotoThemeColors.extract(bitmap) }
            if (found.isNotEmpty()) current(found)
        }
    }
}

/** The photo to take the colours from, and those found in it. [dot] draws each. */
@Composable
internal fun PhotoColors(found: List<Int>, onPick: () -> Unit, dot: @Composable (Int) -> Unit) {
    val colors = settingsColors()
    PickerHint(Res.string.theme_photo_desc)
    SheetButton(stringResource(Res.string.theme_photo_pick), colors, icon = Icons.Rounded.AddPhotoAlternate, onClick = onPick)
    if (found.isNotEmpty()) {
        PickerLabel(stringResource(Res.string.theme_photo_colors))
        Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(12.dp)) { found.forEach { dot(it) } }
    }
}

@Composable
internal fun PickerLabel(text: String) {
    val colors = settingsColors()
    Text(
        text, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = if (colors.material) colors.accent else colors.onVariant,
        modifier = Modifier.semantics { heading() }
    )
}

/** The name of a card of the page, and what is picked in it at the right. */
@Composable
internal fun PickerHeader(title: String, value: String? = null) = Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
    Box(Modifier.weight(1f)) { PickerLabel(title) }
    if (value != null) Text(value, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold, color = settingsColors().accent, maxLines = 1)
}

@Composable
internal fun PickerHint(text: StringResource) =
    Text(stringResource(text), fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, color = settingsColors().onVariant)

/** Something saved in "Saved themes": its name, what it is drawn with, and whether it is what is in use. */
internal class SavedColors(val name: String, val mark: Brush, val inUse: Boolean = false)

/**
 * The colours kept by name: a tap puts them back, the cross throws them away. [onSave] keeps the ones in use under the
 * name it is given; null where there is nothing new to keep.
 */
@Composable
internal fun SavedColorsPicker(saved: List<SavedColors>, onApply: (Int) -> Unit, onRemove: (Int) -> Unit, onSave: ((String) -> Unit)?) {
    val colors = settingsColors()
    // The first number that is free: one thrown away leaves its own to the next
    val names = saved.map { it.name }
    val nextName = (1..saved.size + 1).map { stringResource(Res.string.theme_saved_name, it) }.first { it !in names }
    Column(Modifier.settingsTarget(SettingKey.SavedThemes, corner = 16.dp, inset = (-8).dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PickerLabel(stringResource(Res.string.theme_saved))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            saved.forEachIndexed { index, item ->
                val remove = stringResource(Res.string.theme_saved_remove, item.name)
                Row(
                    Modifier.redesignButton(CircleShape, colors.track) { onApply(index) }
                        .border(1.5.dp, if (item.inUse) colors.accent else Color.Transparent, CircleShape)
                        .semantics { selected = item.inUse }.padding(start = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(24.dp).background(item.mark, CircleShape))
                    Text(item.name, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = colors.on, modifier = Modifier.padding(start = 8.dp))
                    Box(Modifier.size(40.dp).redesignPress(role = Role.Button) { onRemove(index) }, contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Close, contentDescription = remove, tint = colors.onVariant, modifier = Modifier.size(16.dp))
                    }
                }
            }
            if (onSave != null) SheetButton(stringResource(Res.string.theme_save), colors, icon = Icons.Rounded.Add, height = 40.dp) { onSave(nextName) }
        }
    }
}

/** A hex code to type; it applies as soon as it is a whole colour. */
@Composable
internal fun HexField(argb: Int, onHex: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = settingsColors()
    val shown = "#" + (argb and 0xFFFFFF).toString(16).uppercase().padStart(6, '0')
    var text by remember(shown) { mutableStateOf(shown) }
    val label = stringResource(Res.string.theme_hex)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FieldLabel(label, colors)
        RedesignField(
            value = text,
            onValueChange = { typed ->
                val clean = typed.uppercase().filter { it.isLetterOrDigit() || it == '#' }.take(7)
                text = if (clean.startsWith("#")) clean else "#$clean"
                parseHex(text)?.let(onHex)
            },
            label = label, colors = colors,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, autoCorrectEnabled = false, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { text = shown })
        )
    }
}

private fun parseHex(text: String): Int? {
    val digits = text.removePrefix("#")
    if (digits.length != 6) return null
    return digits.toIntOrNull(16)?.let { it or 0xFF000000.toInt() }
}

/** The hue of a colour, all the way round. */
@Composable
internal fun HueSlider(label: String, hue: Float, knob: Color, onChange: (Float) -> Unit, onFinished: () -> Unit) =
    ColorSlider(label, "${hue.toInt()}°", hue, onChange, 0f..360f, HueTrack, knob, settingsColors(), onFinished = onFinished)
