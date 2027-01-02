package com.emanuel5014.trainable.ui.redesign

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.domain.exercise.DurationDigits
import com.emanuel5014.trainable.domain.prescription.PrescriptionFormatter
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.firstOrNull
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle

/** The name of a strip, its [unit] quieter after it, and at the right what the number comes to ("= 105 kg"). */
@Composable
fun StripTitle(text: String, colors: RedesignColors, unit: String? = null, trailing: String? = null) = Row(
    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 2.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.CenterVertically
) {
    Row(Modifier.weight(1f)) {
        Text(text, fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold, color = colors.on)
        if (unit != null) Text(" · $unit", fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.Medium, color = colors.onVariant)
    }
    if (trailing != null) Text(trailing, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold, color = colors.onVariant)
}

/** A whole number with its name, slid to in [step]s; a tap on it types it, up to [typeUpTo]. */
@Composable
fun IntStrip(
    label: String,
    value: Int,
    range: IntRange,
    colors: RedesignColors,
    unit: String? = null,
    step: Int = 1,
    wide: Boolean = false,
    typeUpTo: Int = range.last,
    /** What is typed when it is not what is shown: a "1:30" is typed in seconds. */
    typedUnit: String? = unit,
    format: (Int) -> String = { it.toString() },
    /** What goes over the strip in place of its name. */
    title: (@Composable () -> Unit)? = null,
    onPick: (Int) -> Unit
) = Column {
    if (title != null) title() else StripTitle(label, colors, unit)
    NumberStrip(
        value, range, onPick, label, colors, Modifier.padding(bottom = 6.dp), step = step, wide = wide,
        typing = wholeTyping(if (typedUnit != null) "$label ($typedUnit)" else label, value, range.first..typeUpTo, typedUnit, onPick), format = format
    )
}

/** A number with decimals with its name, slid to in [step]s; a tap on it types it, up to [typeUpTo]. */
@Composable
fun DecimalStrip(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    step: Float,
    colors: RedesignColors,
    unit: String? = null,
    typeUpTo: Float = range.endInclusive,
    trailing: String? = null,
    /** A value this close to a step is that step. */
    near: Float = 0.02f,
    format: (Float) -> String = PrescriptionFormatter::number,
    /** What goes over the strip in place of its name. */
    title: (@Composable () -> Unit)? = null,
    onPick: (Float) -> Unit
) = Column {
    val steps = remember(range, step) { List(((range.endInclusive - range.start) / step).roundToInt() + 1) { range.start + it * step } }
    // A weight kept in kilograms and shown in pounds comes back a hair away from its step: it is that step
    val shown = steps.firstOrNull { abs(it - value) < near } ?: value
    if (title != null) title() else StripTitle(label, colors, unit, trailing)
    fun read(text: String) = text.replace(',', '.').toFloatOrNull()?.takeIf { it in range.start..typeUpTo }
    ValueStrip(
        valuesWith(steps, shown), shown, onPick, label, colors, Modifier.padding(bottom = 6.dp), wide = true,
        typing = StripTyping(
            if (unit != null) "$label ($unit)" else label, format(shown), unit, decimal = true, accept = { read(it) != null }, onConfirm = { read(it)?.let(onPick) }
        ),
        format = format
    )
}

private const val ClockStep = 15
private const val ClockEnd = 5 * 3600

/** A length of time with its name, slid to a quarter of a minute at a time; a tap on it types it like on a timer. */
@Composable
fun ClockStrip(label: String, seconds: Int, colors: RedesignColors, onPick: (Int) -> Unit) = Column {
    StripTitle(label, colors)
    NumberStrip(
        seconds, 0..ClockEnd, onPick, label, colors, Modifier.padding(bottom = 6.dp), step = ClockStep, wide = true,
        typing = StripTyping(
            label, DurationDigits.digitsOf(seconds), clock = true, accept = { it.isNotEmpty() }, onConfirm = { onPick(DurationDigits.seconds(it)) }
        ),
        format = DurationDigits::format
    )
}

/** The fill of a chip and the ink on it. */
private fun chipColors(selected: Boolean, colors: RedesignColors, onPage: Boolean = false): Pair<Color, Color> = when {
    !selected -> (if (onPage) colors.cardMid else if (colors.material) Color.Transparent else colors.track) to colors.on
    colors.material -> colors.done to colors.onDone
    else -> colors.action to colors.onAction
}

/** A chip whose value is typed: a tap sends it over the keyboard ([FlyingValue]), where it is a pill like the others. */
@Composable
fun TypedChip(label: String, selected: Boolean, colors: RedesignColors, typing: StripTyping) {
    val flight = remember { ValueFlight() }
    val (chip, ink) = chipColors(selected, colors)
    // Up there the fill gives way to that of the other pills, on which the cursor and the selection are seen
    val typed = flight.away && !flight.landing
    val body by animateColorAsState(if (typed) colors.track else chip, tween(if (typed) RedesignMotion.OPEN else RedesignMotion.CLOSE), label = "chipBody")
    val text by animateColorAsState(if (typed) colors.on else ink, tween(if (typed) RedesignMotion.OPEN else RedesignMotion.CLOSE), label = "chipInk")
    RedesignChip(label, selected, colors, Modifier.onGloballyPositioned(flight::placed).graphicsLayer { alpha = if (flight.away) 0f else 1f }, onClick = flight::start)
    FlyingValue(
        flight, initial = typing.initial, resting = label, description = typing.title, colors = colors, radius = if (colors.material) 8.dp else 22.dp,
        body = body, line = if (colors.material && !selected) colors.separator else Color.Transparent, decimal = typing.decimal, accept = typing.accept,
        onConfirm = typing.onConfirm
    ) { field, spread ->
        Box(Modifier.align(Alignment.Center)) {
            field(LocalTextStyle.current.merge(TextStyle(fontSize = 18.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, color = text)))
        }
        if (typing.unit != null) FlownUnit(typing.unit, colors, Modifier.align(Alignment.CenterEnd), spread)
    }
}

/** One of a group of words to turn on or off, or to choose among. [icon] follows the word (a cross that removes it). */
@Composable
fun RedesignChip(
    label: String,
    selected: Boolean,
    colors: RedesignColors,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    /** It lies on the page, where it is a surface like the cards. */
    onPage: Boolean = false,
    onClick: () -> Unit
) {
    val shape = if (colors.material) RoundedCornerShape(8.dp) else CircleShape
    val (body, solid) = chipColors(selected, colors, onPage)
    val ink = solid.let { if (enabled) it else it.copy(alpha = 0.4f) }
    Row(
        modifier = modifier
            .redesignButton(
                shape, body, border = if (colors.material && !selected && !onPage) BorderStroke(1.dp, colors.separator) else null,
                role = Role.Checkbox, enabled = enabled, onClick = onClick
            )
            .semantics { this.selected = selected }
            .heightIn(min = if (colors.material) 40.dp else Redesign.TopControl)
            .padding(start = 16.dp, end = if (icon != null) 12.dp else 16.dp, top = 8.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = ink)
        if (icon != null) Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(16.dp))
    }
}
