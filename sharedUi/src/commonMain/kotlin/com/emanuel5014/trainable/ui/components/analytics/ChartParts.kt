package com.emanuel5014.trainable.ui.components.analytics

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.util.WeightUnitConverter
import kotlin.math.abs
import kotlin.math.roundToInt

/** What deserves a look without being wrong: an exercise that stalls, a muscle left behind. Always beside an icon and words. */
val RedesignColors.warning: Color get() = if (dark) Color(0xFFFFB340) else Color(0xFFB25000)

/** A weight to a tenth, as an estimate or an average deserves: "91,8", "120". */
fun tenths(value: Float): String = WeightUnitConverter.format((value * 10).roundToInt() / 10f)

/** "+7,8 kg", "\u22125 kg": how a weight already in [unit] changed. */
fun signedWeight(change: Float, unit: String): String = (if (change < 0) "\u2212" else "+") + tenths(abs(change)) + " " + unit

/** A number for an axis: past ten thousand in thousands ("12,5k"). */
fun axisNumber(value: Float): String = if (value >= 1_000f) tenths(value / 1000f) + "k" else tenths(value)

/** Which way a figure went. [Neutral] has no better side (the body weight), whatever its arrow. */
enum class ChangeTone { Up, Down, Neutral }

/** The change of a figure in a small capsule: the theme's colour when it grew, quiet when it did not. */
@Composable
fun ChangeChip(text: String, tone: ChangeTone, colors: RedesignColors, modifier: Modifier = Modifier, icon: ImageVector? = changeIcon(tone)) {
    val up = tone == ChangeTone.Up
    val fill = when {
        !up -> colors.track
        colors.material -> colors.done
        else -> colors.accent.copy(alpha = if (colors.dark) 0.20f else 0.13f)
    }
    val ink = if (!up) colors.on.copy(alpha = 0.78f) else if (colors.material) colors.onDone else colors.accent
    Row(
        modifier = modifier
            .heightIn(min = 24.dp)
            .background(fill, CircleShape)
            .padding(start = if (icon != null) 7.dp else 9.dp, end = 9.dp, top = 3.dp, bottom = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(13.dp))
        Text(text, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

fun changeIcon(tone: ChangeTone): ImageVector = when (tone) {
    ChangeTone.Up -> Icons.AutoMirrored.Rounded.CallMade
    ChangeTone.Down -> Icons.AutoMirrored.Rounded.CallReceived
    ChangeTone.Neutral -> Icons.Rounded.Remove
}

/** A figure with its unit smaller beside it. */
@Composable
fun BigFigure(value: String, unit: String, colors: RedesignColors, modifier: Modifier = Modifier, size: TextUnit = 44.sp, color: Color = colors.on) {
    Row(modifier) {
        Text(
            text = value,
            fontSize = size,
            lineHeight = size * 1.1f,
            fontWeight = if (colors.material) FontWeight.Bold else FontWeight(450),
            letterSpacing = size * -0.035f,
            color = color,
            maxLines = 1,
            modifier = Modifier.alignByBaseline()
        )
        if (unit.isNotEmpty()) Text(
            text = unit,
            fontSize = (size.value * 0.42f).coerceAtLeast(13f).sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.onVariant,
            maxLines = 1,
            modifier = Modifier.padding(start = 4.dp).alignByBaseline()
        )
    }
}

/** A filled track. [share] of it is full, never less than its own round end when there is something. */
@Composable
fun ChartBar(share: Float, fill: Color, colors: RedesignColors, modifier: Modifier = Modifier, height: Dp = 12.dp) {
    val shown by animateFloatAsState(share.coerceIn(0f, 1f), tween(RedesignMotion.PAGE, easing = RedesignMotion.Smooth), label = "bar")
    Box(modifier.fillMaxWidth().height(height).clip(CircleShape).background(colors.track)) {
        if (share > 0f) Box(Modifier.fillMaxHeight().fillMaxWidth(shown).widthIn(min = height).background(fill, CircleShape))
    }
}

/** One bar of [BarRows]. */
data class BarRow(val name: String, val amount: Float, val value: String, val description: String = "$name: $value")

/** Amounts side by side: the name, a bar as long as its share of the largest, the number. */
@Composable
fun BarRows(rows: List<BarRow>, colors: RedesignColors, modifier: Modifier = Modifier) {
    val most = rows.maxOfOrNull { it.amount }?.takeIf { it > 0f } ?: 1f
    val measurer = rememberTextMeasurer()
    val style = TextStyle(fontSize = 14.sp, lineHeight = 18.sp, letterSpacing = 0.sp, fontWeight = FontWeight.Bold)
    val density = LocalDensity.current
    // The names share one column, as wide as the longest but never more than a third of a phone
    val (names, values) = remember(rows, density) {
        with(density) {
            rows.maxOf { measurer.measure(it.name, style, maxLines = 1).size.width }.toDp().coerceAtMost(120.dp) + 1.dp to
                rows.maxOf { measurer.measure(it.value, style, maxLines = 1).size.width }.toDp() + 1.dp
        }
    }
    Column(modifier.fillMaxWidth()) {
        rows.forEach { row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 30.dp)
                    .clearAndSetSemantics { contentDescription = row.description },
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(row.name, style = style, color = colors.on, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(names))
                ChartBar(row.amount / most, colors.accent, colors, Modifier.weight(1f))
                Text(row.value, style = style, color = colors.on, textAlign = TextAlign.End, maxLines = 1, modifier = Modifier.width(values))
            }
        }
    }
}
