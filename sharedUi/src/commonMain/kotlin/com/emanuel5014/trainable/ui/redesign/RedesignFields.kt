package com.emanuel5014.trainable.ui.redesign

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.util.lerp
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

/** A small button written on the page that takes something away. */
@Composable
fun PageDangerButton(label: String, colors: RedesignColors, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier
            .redesignButton(CircleShape, if (colors.material) scheme.errorContainer else colors.cardMid, onClick = onClick)
            .heightIn(min = Redesign.TopControl)
            .padding(horizontal = 18.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.ExtraBold, color = if (colors.material) scheme.onErrorContainer else scheme.error
        )
    }
}

/** Under a field: why what was typed is refused. */
@Composable
fun FieldProblem(text: String, modifier: Modifier = Modifier) = Row(
    modifier.padding(horizontal = 12.dp).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
    horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically
) {
    val red = MaterialTheme.colorScheme.error
    Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = red, modifier = Modifier.size(16.dp))
    Text(text, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = red)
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
    /** The label goes up inside the field once it is in use, instead of standing over it. */
    labelInside: Boolean = false,
    /** How many lines it is tall before anything is typed. */
    minLines: Int = 1,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    /** The filled field in Material too ([NoteField]). */
    soft: Boolean = !colors.material,
    trailing: (@Composable () -> Unit)? = null
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(if (soft) 22.dp else 4.dp)
    val line = when {
        focused -> colors.accent
        !soft -> MaterialTheme.colorScheme.outline
        else -> Color.Transparent
    }
    // The cursor starts after what is already written, ready to go on
    var typed by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    var last by remember(value) { mutableStateOf(value) }
    // Where the text comes back rewritten (the colour code gets its #), a cursor at the end stays at the end
    val atEnd = value != typed.text && typed.selection == TextRange(typed.text.length)
    BasicTextField(
        value = if (atEnd) TextFieldValue(value, TextRange(value.length)) else typed.copy(text = value),
        onValueChange = {
            typed = it
            val changed = it.text != last
            last = it.text
            if (changed) onValueChange(it.text)
        },
        modifier = modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused }.semantics { contentDescription = label },
        singleLine = singleLine,
        minLines = minLines,
        textStyle = LocalTextStyle.current.merge(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold, color = colors.on),
        cursorBrush = SolidColor(colors.accent),
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        visualTransformation = visualTransformation
    ) { field ->
        Row(
            modifier = Modifier
                .clip(shape)
                .background(if (soft) colors.track else Color.Transparent)
                .border(if (focused && !soft) 2.dp else 1.dp, line, shape)
                .heightIn(min = if (labelInside) 56.dp else 48.dp)
                .padding(horizontal = 16.dp, vertical = if (labelInside) 9.dp else 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top
        ) {
            val up = labelInside && (focused || value.isNotEmpty())
            Column(Modifier.weight(1f)) {
                if (up) Text(
                    label, fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold, color = if (focused) colors.accent else colors.onVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Box {
                    if (value.isEmpty() && (!up || placeholder != label)) Text(
                        placeholder, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.Medium, color = colors.onVariant,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    field()
                }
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
    /** What it is set to, at the end of the row. */
    value: String? = null,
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
        if (value != null) Text(value, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant, textAlign = TextAlign.End)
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
