package com.emanuel5014.trainable.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.plate_add_hint
import com.emanuel5014.trainable.sharedui.resources.plate_apply
import com.emanuel5014.trainable.sharedui.resources.plate_bar
import com.emanuel5014.trainable.sharedui.resources.plate_bar_dialog_title
import com.emanuel5014.trainable.sharedui.resources.plate_bar_none
import com.emanuel5014.trainable.sharedui.resources.plate_bar_other
import com.emanuel5014.trainable.sharedui.resources.plate_calculator
import com.emanuel5014.trainable.sharedui.resources.plate_calculator_use
import com.emanuel5014.trainable.sharedui.resources.plate_cannot_load
import com.emanuel5014.trainable.sharedui.resources.plate_chip_bar_only
import com.emanuel5014.trainable.sharedui.resources.plate_chip_below_bar
import com.emanuel5014.trainable.sharedui.resources.plate_chip_per_side
import com.emanuel5014.trainable.sharedui.resources.plate_chip_per_side_plain
import com.emanuel5014.trainable.sharedui.resources.plate_chip_short
import com.emanuel5014.trainable.sharedui.resources.plate_edited
import com.emanuel5014.trainable.sharedui.resources.plate_lighter_than_bar
import com.emanuel5014.trainable.sharedui.resources.plate_no_plates
import com.emanuel5014.trainable.sharedui.resources.plate_none
import com.emanuel5014.trainable.sharedui.resources.plate_per_side
import com.emanuel5014.trainable.sharedui.resources.plate_remove
import com.emanuel5014.trainable.sharedui.resources.plate_reset
import com.emanuel5014.trainable.sharedui.resources.plate_tap_to_remove
import com.emanuel5014.trainable.sharedui.resources.plate_total_weight
import com.emanuel5014.trainable.sharedui.resources.plate_turn_off
import com.emanuel5014.trainable.ui.redesign.DecimalStrip
import com.emanuel5014.trainable.ui.redesign.RedesignChip
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetLabel
import com.emanuel5014.trainable.ui.redesign.SheetRows
import com.emanuel5014.trainable.ui.redesign.SheetTitle
import com.emanuel5014.trainable.ui.redesign.TypeValueDialog
import com.emanuel5014.trainable.ui.redesign.redesignButton
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.theme.Error
import com.emanuel5014.trainable.util.PlateCalculator
import com.emanuel5014.trainable.util.WeightUnitConverter
import kotlin.math.abs
import kotlin.math.round
import kotlin.math.sqrt
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import org.jetbrains.compose.resources.stringResource

// Plate colours follow the competition standard (red, blue, yellow, green, white, black, silver)
private val PlatePalette = listOf(
    Color(0xFFD32F2F),
    Color(0xFF1976D2),
    Color(0xFFF9A825),
    Color(0xFF388E3C),
    Color(0xFFF5F5F5),
    Color(0xFF37474F),
    Color(0xFF9E9E9E),
    Color(0xFF7B1FA2),
    Color(0xFF00897B)
)
// The 2 kg plate sits between 2.5 and 1.25 kg, so it gets its own colour there and the rest keep theirs
private val PlatePaletteKg = PlatePalette.take(6) + Color(0xFFEF6C00) + PlatePalette.drop(6)
private val SteelColor = Color(0xFF5F5F66)
private val SteelTipColor = Color(0xFFB4B4BC)

private fun plateColor(plate: Float, unit: String): Color {
    val choices = PlateCalculator.plateChoices(unit)
    val palette = if (unit == "lb") PlatePalette else PlatePaletteKg
    val index = choices.indexOfFirst { abs(it - plate) < 0.001f }
    return palette[(if (index >= 0) index else 6).coerceAtMost(palette.lastIndex)]
}

/** Heavier plates are taller and thicker, but never so small that they cannot be tapped. */
private fun plateHeight(plate: Float, heaviest: Float): Dp =
    (28f + 52f * sqrt((plate / heaviest).coerceIn(0f, 1f))).dp

private fun plateThickness(plate: Float, heaviest: Float): Dp =
    (6f + 12f * sqrt((plate / heaviest).coerceIn(0f, 1f))).dp

private fun format(value: Float): String = WeightUnitConverter.format(value)

private fun displayOf(kg: Float, unit: String): Float =
    round(WeightUnitConverter.convertDisplay(kg, unit) * 100f) / 100f

/** Weight of the bar in the display unit, falling back to the usual Olympic bar. */
private fun barDisplay(barKg: Float?, unit: String): Float =
    barKg?.let { displayOf(it, unit) } ?: PlateCalculator.defaultBar(unit)

/** "2×20 + 5 + 1,25": identical plates are grouped, heaviest first. */
private fun groupPlates(plates: List<Float>): String =
    plates.groupingBy { it }.eachCount().entries
        .sortedByDescending { it.key }
        .joinToString(" + ") { (plate, count) -> if (count > 1) "$count×${format(plate)}" else format(plate) }

/**
 * One line that says what to load on each side of the bar for [weightKg], e.g. "2×20 + 5 per side · bar 20 kg".
 * Tapping it opens the calculator.
 */
@Composable
fun PlateChip(
    weightKg: Float,
    barKg: Float?,
    weightUnit: String,
    plates: List<Float>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bar = barDisplay(barKg, weightUnit)
    val total = displayOf(weightKg, weightUnit)
    val result = remember(total, bar, plates) { PlateCalculator.solve(total, bar, plates) }
    val barText = "${format(bar)} $weightUnit"
    val loaded = groupPlates(result.platesPerSide)
    val barless = !PlateCalculator.hasBar(bar)
    val text = when {
        result.belowBar -> stringResource(Res.string.plate_chip_below_bar, barText)
        result.isExact && result.platesPerSide.isEmpty() ->
            if (barless) stringResource(Res.string.plate_none) else stringResource(Res.string.plate_chip_bar_only, barText)
        // The usual bar is taken for granted, and no bar has nothing to mention; any other bar is worth a mention
        result.isExact && (barless || abs(bar - PlateCalculator.defaultBar(weightUnit)) < 0.01f) ->
            stringResource(Res.string.plate_chip_per_side_plain, loaded)
        result.isExact -> stringResource(Res.string.plate_chip_per_side, loaded, barText)
        else -> stringResource(Res.string.plate_chip_short, loaded.ifEmpty { "–" }, "${format(result.missing)} $weightUnit")
    }
    val short = !result.belowBar && !result.isExact
    val colors = rememberRedesignColors()
    HubChip(
        text, Icons.Rounded.FitnessCenter, colors, modifier, onClick = onClick,
        ink = if (short) Error else if (result.belowBar) colors.onVariant else colors.on
    )
}

/** Shown where the weight is edited for an exercise that does not use the calculator yet. */
@Composable
fun PlateCalculatorEnableChip(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = rememberRedesignColors()
    HubChip(stringResource(Res.string.plate_calculator_use), Icons.Rounded.FitnessCenter, colors, modifier, ink = colors.onVariant, onClick = onClick)
}

/**
 * Bottom sheet that works out the plates for a weight and lets the lifter change them. Everything shown is in
 * [weightUnit]; only [onApply] and [onBarChange] hand back kg, the unit weights are stored in.
 *
 * @param plates the plates the gym has, in [weightUnit].
 * @param onApply sets the weight of the set (kg) to what is on the bar.
 * @param onBarChange remembers the weight of the bar (kg) for this exercise.
 * @param onDisable turns the calculator off for this exercise.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlateCalculatorSheet(
    exerciseName: String,
    weightKg: Float,
    barKg: Float?,
    weightUnit: String,
    plates: List<Float>,
    onApply: (Float) -> Unit,
    onBarChange: (Float) -> Unit,
    onDisable: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = rememberRedesignColors()
    var bar by remember { mutableFloatStateOf(barDisplay(barKg, weightUnit)) }
    var total by remember { mutableFloatStateOf(displayOf(weightKg, weightUnit)) }
    // null while the plates are the suggested ones, a list once a plate is added or removed by hand
    var manual by remember { mutableStateOf<List<Float>?>(null) }
    var typingBar by remember { mutableStateOf(false) }

    val suggested = remember(total, bar, plates) { PlateCalculator.solve(total, bar, plates) }
    val shown = manual ?: suggested.platesPerSide
    val loadedTotal = PlateCalculator.total(bar, shown)
    val step = (plates.minOrNull() ?: 1f).times(2f).coerceAtLeast(0.5f)
    val maxTotal = if (weightUnit == "lb") 2200f else 1000f
    val presets = PlateCalculator.barPresets(weightUnit)

    fun editByHand(updated: List<Float>) {
        manual = updated
        total = PlateCalculator.total(bar, updated)
    }

    fun chooseBar(value: Float) {
        bar = value
        manual = null
        onBarChange(if (value == 0f) 0f else WeightUnitConverter.convertStorage(value, weightUnit))
    }

    RedesignSheet(
        colors, onDismiss,
        header = { SheetTitle(stringResource(Res.string.plate_calculator), exerciseName, colors) },
        footer = { close ->
            SheetButton(
                stringResource(Res.string.plate_apply, "${format(loadedTotal)} $weightUnit"), colors, Modifier.fillMaxWidth(), main = true
            ) {
                onApply(WeightUnitConverter.convertStorage(loadedTotal, weightUnit))
                close()
            }
        }
    ) { close ->
        SheetRows(colors) {
            DecimalStrip(stringResource(Res.string.plate_total_weight), total, 0f..maxTotal, step, colors, unit = weightUnit) {
                total = it
                manual = null
            }
        }

        SheetLabel(stringResource(Res.string.plate_bar), colors)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val barless = !PlateCalculator.hasBar(bar)
            val custom = !barless && presets.none { abs(it - bar) < 0.001f }
            presets.forEach { preset ->
                RedesignChip("${format(preset)} $weightUnit", abs(preset - bar) < 0.001f, colors) { chooseBar(preset) }
            }
            RedesignChip(stringResource(Res.string.plate_bar_none), barless, colors) { chooseBar(0f) }
            RedesignChip(if (custom) "${format(bar)} $weightUnit" else stringResource(Res.string.plate_bar_other), custom, colors) { typingBar = true }
        }

        PlateBarbell(plates = shown, weightUnit = weightUnit, colors = colors, onRemove = { index -> editByHand(shown.filterIndexed { i, _ -> i != index }) })

        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (manual == null && suggested.belowBar) PlateNote(stringResource(Res.string.plate_lighter_than_bar), colors.onVariant)
            else {
                Text(
                    stringResource(Res.string.plate_per_side, "${format((loadedTotal - bar) / 2f)} $weightUnit"),
                    fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight(650), color = colors.on, textAlign = TextAlign.Center
                )
                PlateNote(
                    when {
                        shown.isNotEmpty() -> groupPlates(shown)
                        PlateCalculator.hasBar(bar) -> stringResource(Res.string.plate_no_plates)
                        else -> stringResource(Res.string.plate_none)
                    }, colors.onVariant
                )
            }
            if (manual == null && !suggested.belowBar && !suggested.isExact) {
                PlateNote(stringResource(Res.string.plate_cannot_load, "${format(suggested.missing)} $weightUnit"), Error)
            }
            if (manual != null) {
                PlateNote(stringResource(Res.string.plate_edited), colors.onVariant)
                RedesignChip(stringResource(Res.string.plate_reset), false, colors, Modifier.padding(top = 6.dp)) { manual = null }
            }
        }

        SheetLabel(stringResource(Res.string.plate_add_hint), colors)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            plates.forEach { plate -> PlateAddChip(plate, weightUnit, colors) { editByHand((shown + plate).sortedDescending()) } }
        }
        PlateNote(stringResource(Res.string.plate_tap_to_remove), colors.onVariant)
        SheetButton(stringResource(Res.string.plate_turn_off), colors, Modifier.fillMaxWidth()) {
            onDisable()
            close()
        }
    }

    if (typingBar) TypeValueDialog(
        "${stringResource(Res.string.plate_bar_dialog_title)} ($weightUnit)", format(bar), colors, decimal = true,
        accept = { PlateCalculator.parseBar(it) != null }, onDismiss = { typingBar = false }
    ) { text ->
        PlateCalculator.parseBar(text)?.let(::chooseBar)
        typingBar = false
    }
}

@Composable
private fun PlateNote(text: String, color: Color) =
    Text(text, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, color = color, textAlign = TextAlign.Center)

@Composable
private fun PlateAddChip(plate: Float, weightUnit: String, colors: RedesignColors, onClick: () -> Unit) = Row(
    Modifier.height(44.dp).redesignButton(CircleShape, colors.track, onClick = onClick).padding(horizontal = 14.dp),
    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
    Box(Modifier.size(14.dp).clip(CircleShape).background(plateColor(plate, weightUnit)).border(BorderStroke(1.dp, colors.separator), CircleShape))
    Text("+ ${format(plate)}", fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight(650), color = colors.on)
}

/** One side of the bar: the plates heaviest first against the collar, on a bar that runs on. A tap removes a plate. */
@Composable
private fun PlateBarbell(
    plates: List<Float>,
    weightUnit: String,
    colors: RedesignColors,
    onRemove: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val heaviest = PlateCalculator.plateChoices(weightUnit).first()
    val removeLabel = stringResource(Res.string.plate_remove)
    val lead = 20.dp
    val stop = 8.dp

    Box(modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(colors.rowBackground)) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp)
        ) {
            val slot = if (plates.isEmpty()) 0.dp else ((maxWidth - lead - stop - 16.dp) / plates.size).coerceIn(14.dp, 30.dp)
            val showLabels = slot >= 24.dp

            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(84.dp)
                        .drawBehind {
                            val thickness = 10.dp.toPx()
                            drawRect(
                                color = SteelColor,
                                topLeft = Offset(0f, (size.height - thickness) / 2f),
                                size = Size(size.width, thickness)
                            )
                        },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Spacer(modifier = Modifier.width(lead))
                    Box(
                        modifier = Modifier
                            .width(stop)
                            .height(44.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(SteelTipColor)
                    )
                    plates.forEachIndexed { index, plate ->
                        Box(
                            modifier = Modifier
                                .width(slot)
                                .height(84.dp)
                                .clickable(role = Role.Button, onClickLabel = removeLabel) { onRemove(index) }
                                .semantics { contentDescription = "${format(plate)} $weightUnit" },
                            contentAlignment = Alignment.Center
                        ) {
                            val shape = RoundedCornerShape(3.dp)
                            Box(
                                modifier = Modifier
                                    .width(minOf(plateThickness(plate, heaviest), slot - 2.dp))
                                    .height(plateHeight(plate, heaviest))
                                    .clip(shape)
                                    .background(plateColor(plate, weightUnit))
                                    .border(BorderStroke(1.dp, colors.separator), shape)
                            )
                        }
                    }
                }
                if (showLabels) {
                    Row(modifier = Modifier.padding(top = 4.dp)) {
                        Spacer(modifier = Modifier.width(lead + stop))
                        plates.forEach { plate ->
                            Text(
                                text = format(plate),
                                fontSize = 11.sp, lineHeight = 15.sp, fontWeight = FontWeight.Bold, color = colors.onVariant,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                modifier = Modifier.width(slot)
                            )
                        }
                    }
                }
            }
        }
    }
}
