package com.emanuel5014.trainable.ui.redesign

import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.util.lerp
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.model.GlassPart
import com.emanuel5014.trainable.ui.glass.LocalPlatformGlass
import com.emanuel5014.trainable.ui.theme.LocalGlassSettings
import com.emanuel5014.trainable.ui.util.narrowDayName
import com.emanuel5014.trainable.ui.util.shortDayName
import com.emanuel5014.trainable.ui.util.uppercaseUi
import kotlinx.datetime.DayOfWeek

/** What deletes or takes away: its fill and the ink on it. */
@Composable
fun RedesignColors.danger(): Pair<Color, Color> {
    val scheme = MaterialTheme.colorScheme
    return if (material) scheme.errorContainer to scheme.onErrorContainer else scheme.error to inkOn(scheme.error)
}

/** A line to type in. Ritmo: a filled pill; Material: its outlined field. [label] is also what a screen reader hears. */
@Composable
fun RedesignField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    colors: RedesignColors,
    modifier: Modifier = Modifier,
    placeholder: String = label,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailing: (@Composable () -> Unit)? = null
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(if (colors.material) 4.dp else 22.dp)
    val line = when {
        focused -> colors.accent
        colors.material -> MaterialTheme.colorScheme.outline
        else -> Color.Transparent
    }
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused }.semantics { contentDescription = label },
        singleLine = singleLine,
        textStyle = LocalTextStyle.current.merge(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold, color = colors.on),
        cursorBrush = SolidColor(colors.accent),
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        visualTransformation = visualTransformation
    ) { field ->
        Row(
            modifier = Modifier
                .clip(shape)
                .background(if (colors.material) Color.Transparent else colors.track)
                .border(if (focused && colors.material) 2.dp else 1.dp, line, shape)
                .heightIn(min = 48.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.weight(1f)) {
                if (value.isEmpty()) Text(
                    placeholder, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.Medium, color = colors.onVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                field()
            }
            trailing?.invoke()
        }
    }
}

/** The name of what is under it in a sheet (a field, a choice): quieter than [SheetLabel], with more room over it. */
@Composable
fun FieldLabel(text: String, colors: RedesignColors, modifier: Modifier = Modifier) = Text(
    text, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, color = if (colors.material) colors.accent else colors.onVariant,
    modifier = modifier.padding(start = 6.dp, end = 6.dp, top = 8.dp).semantics { heading() }
)

/** A value that opens something to change it, with its name over it: the dates of a routine. */
@Composable
fun RedesignPickField(
    label: String,
    value: String,
    colors: RedesignColors,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Rounded.CalendarMonth,
    /** False while nothing is chosen: the value is then only an invitation. */
    chosen: Boolean = true,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .redesignButton(RoundedCornerShape(22.dp), colors.track, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(start = 16.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                label, fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(
                value, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = if (chosen) colors.on else colors.onVariant,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        Icon(icon, contentDescription = null, tint = if (chosen) colors.accent else colors.onVariant, modifier = Modifier.size(20.dp))
    }
}

/** The seven days to pick from; [onToggle] null only shows them. */
@Composable
fun RedesignDays(selected: Set<DayOfWeek>, colors: RedesignColors, modifier: Modifier = Modifier, onToggle: ((DayOfWeek) -> Unit)? = null) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        DayOfWeek.entries.forEach { day ->
            val on = day in selected
            val name = shortDayName(day)
            val press = rememberRedesignPress()
            val shape = press.deform(CircleShape)
            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .padding(horizontal = 2.dp)
                    .widthIn(max = 44.dp)
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .pressShrink(press)
                    .clip(shape)
                    .background(if (on) colors.pick else colors.track)
                    .then(
                        if (onToggle == null) Modifier
                        else Modifier.toggleable(on, press.interaction, null, role = Role.Checkbox, onValueChange = { onToggle(day) })
                    )
                    .semantics { contentDescription = name },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    narrowDayName(day).uppercaseUi(), fontSize = 15.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold,
                    color = if (on) colors.onPick else colors.onVariant, maxLines = 1
                )
            }
        }
    }
}

private val ToggleWidth = 52.dp
private val ToggleHeight = 32.dp
private val ToggleInset = 3.dp
private val PressedKnob = 28.dp

/** On or off: the glass switch when the user has it on, otherwise the theme's colour with its ink as the knob. */
@Composable
fun RedesignToggle(
    checked: Boolean,
    colors: RedesignColors,
    modifier: Modifier = Modifier,
    /** The touch of the row it belongs to, when the whole row is the switch. */
    press: RedesignPress = rememberRedesignPress(),
    onCheckedChange: ((Boolean) -> Unit)?
) {
    if (onCheckedChange != null && LocalGlassSettings.current.isOn(GlassPart.Switches) && LocalPlatformGlass.current.hasGlassToggle) {
        LocalPlatformGlass.current.GlassToggle(checked, onCheckedChange, background = colors.sheet, enabled = true)
        return
    }
    val at by animateFloatAsState(if (checked) 1f else 0f, tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth), label = "toggle")
    val knob = ToggleHeight - ToggleInset * 2
    Box(
        modifier = modifier
            .size(ToggleWidth, ToggleHeight)
            .clip(CircleShape)
            .background(lerp(colors.track, colors.action, at))
            .then(if (onCheckedChange == null) Modifier else Modifier.toggleable(checked, press.interaction, null, role = Role.Switch, onValueChange = onCheckedChange)),
        contentAlignment = Alignment.CenterStart
    ) {
        val ink = lerp(colors.onVariant, colors.onAction, at)
        Canvas(Modifier.matchParentSize()) {
            // Pressed, Ritmo's knob stretches towards the middle and Material's grows to almost fill its track
            val tall = if (colors.material) lerp(knob.toPx(), PressedKnob.toPx(), press.value) else knob.toPx()
            val wide = if (colors.material) tall else tall * (1f + 0.25f * press.value)
            val inset = (size.height - tall) / 2
            val left = inset + (size.width - inset * 2 - wide) * at
            drawRoundRect(ink, Offset(left, inset), Size(wide, tall), CornerRadius(tall / 2))
        }
    }
}

/** Rows grouped in a sheet: one rounded body, a line between two of them ([SheetRowSeparator]). */
@Composable
fun SheetRows(colors: RedesignColors, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) =
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(colors.rowBackground), content = content)

/** An action of a sheet; [filled] puts its icon on the theme's colour and [danger] paints it red. */
@Composable
fun SheetRow(
    icon: ImageVector,
    label: String,
    colors: RedesignColors,
    hint: String? = null,
    filled: Boolean = false,
    danger: Boolean = false,
    chevron: Boolean = false,
    onClick: () -> Unit
) {
    val red = MaterialTheme.colorScheme.error
    val (body, ink) = when {
        filled && danger -> red to inkOn(red)
        filled -> colors.pick to colors.onPick
        else -> colors.track to (if (danger) red else colors.on)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .redesignPress(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(32.dp).background(body, CircleShape), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(18.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(label, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = if (danger) red else colors.on)
            if (hint != null) Text(hint, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium, color = colors.onVariant)
        }
        if (chevron) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.onVariant, modifier = Modifier.size(22.dp))
        }
    }
}

/** Something to turn on or off in a sheet, with what it does under it. */
@Composable
fun SheetToggleRow(
    label: String,
    hint: String?,
    checked: Boolean,
    colors: RedesignColors,
    modifier: Modifier = Modifier,
    /** From the edge of what holds it to its text; a window has a margin of its own. */
    inset: Dp = 16.dp,
    onCheckedChange: (Boolean) -> Unit
) {
    val press = rememberRedesignPress()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .toggleable(checked, interactionSource = press.interaction, indication = null, role = Role.Switch, onValueChange = onCheckedChange)
            .heightIn(min = 56.dp)
            .padding(start = inset, end = minOf(inset, 12.dp), top = 12.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold, color = colors.on)
            if (hint != null) Text(hint, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium, color = colors.onVariant)
        }
        // The whole row is the switch: the glass one, which can also be dragged, keeps its own gesture
        val glass = LocalGlassSettings.current.isOn(GlassPart.Switches) && LocalPlatformGlass.current.hasGlassToggle
        RedesignToggle(checked, colors, press = press, onCheckedChange = if (glass) onCheckedChange else null)
    }
}

@Composable
fun SheetRowSeparator(colors: RedesignColors, inset: Dp = 60.dp) =
    Box(Modifier.fillMaxWidth().padding(start = inset).height(1.dp).background(colors.separator))
