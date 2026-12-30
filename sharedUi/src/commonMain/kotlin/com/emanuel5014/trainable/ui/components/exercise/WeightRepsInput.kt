package com.emanuel5014.trainable.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.util.lerp
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.custom
import com.emanuel5014.trainable.sharedui.resources.custom_reps
import com.emanuel5014.trainable.sharedui.resources.custom_weight
import com.emanuel5014.trainable.sharedui.resources.edit
import com.emanuel5014.trainable.sharedui.resources.reps
import com.emanuel5014.trainable.sharedui.resources.reps_unit
import com.emanuel5014.trainable.sharedui.resources.set_duration_label
import com.emanuel5014.trainable.sharedui.resources.target_seconds
import com.emanuel5014.trainable.ui.components.motion.RollingText
import com.emanuel5014.trainable.ui.redesign.FlyingValue
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.ValueFlight
import com.emanuel5014.trainable.ui.redesign.openRing
import com.emanuel5014.trainable.ui.redesign.redesignButton
import com.emanuel5014.trainable.ui.redesign.redesignClick
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.redesign.rememberRedesignPress
import com.emanuel5014.trainable.util.WeightUnitConverter
import kotlin.math.abs
import kotlin.math.round
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import org.jetbrains.compose.resources.stringResource

/** How tall a tile is when the hub is open, on its thin strip, and where there is no hub and the wheel is in the tile. */
private val OpenTile = 72.dp
private val StripTile = 56.dp
private val WheelTile = 220.dp
private val ColumnWheelTile = 264.dp
/**
 * In the open tile the name is as far from the top as the number is from the bottom. The digits have no descenders: to
 * look centred they go a little lower than their line.
 */
private val NameTop = 11.5.dp
private val NumberTop = 18.dp
private val DigitsDrop = 1.5.dp
private val UnitGap = 4.dp
private val TileShape = RoundedCornerShape(TileRadius)

private const val TIME_REPS_WHEEL_MAX = 300

/**
 * The weight and the reps of a set as two tiles. A tile turns under the finger: its wheel grows out of it over the hub
 * and goes back once the value is there; a tap opens it too, and the pencil types the value. Outside a hub the wheels
 * are always in the tiles. [expansion] is how open the hub is: on the thin strip the tiles are lower and the unit goes
 * beside the number.
 */
@Composable
fun WeightRepsInput(
    weight: Float,
    reps: Int,
    onWeightChange: (Float) -> Unit,
    onRepsChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    weightUnit: String = "kg",
    expansion: () -> Float = { 1f },
    /** Shown in place of the reps while they are not known yet (a set to failure). */
    repsText: String? = null
) = ValueTiles(modifier) {
    WeightTile(weight, onWeightChange, weightUnit, expansion)
    RepsTile(reps, onRepsChange, 100, expansion, repsText)
}

/** The weight and the time of a timed set. */
@Composable
fun WeightTimeInput(
    weight: Float,
    seconds: Int,
    onWeightChange: (Float) -> Unit,
    onSecondsChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    weightUnit: String = "kg",
    expansion: () -> Float = { 1f }
) = ValueTiles(modifier) {
    WeightTile(weight, onWeightChange, weightUnit, expansion)
    SecondsTile(seconds, onSecondsChange, expansion)
}

/** Interval and reps of a Time & Reps set (no weight): the duration wheel goes in 5 s steps, the reps one up to 300. */
@Composable
fun TimeRepsInput(
    seconds: Int,
    reps: Int,
    onSecondsChange: (Int) -> Unit,
    onRepsChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    expansion: () -> Float = { 1f }
) = ValueTiles(modifier) {
    SecondsTile(seconds, onSecondsChange, expansion)
    RepsTile(reps, onRepsChange, TIME_REPS_WHEEL_MAX, expansion)
}

@Composable
private fun ValueTiles(modifier: Modifier, content: @Composable RowScope.() -> Unit) =
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), content = content)

@Composable
private fun RowScope.WeightTile(
    weight: Float, onChange: (Float) -> Unit, weightUnit: String, expansion: () -> Float
) {
    val shown = remember(weight, weightUnit) { round(WeightUnitConverter.convertDisplay(weight, weightUnit) * 100) / 100f }
    val steps = remember(weightUnit) { if (weightUnit == "lb") List(2001) { it * 1f } else List(1001) { it * 0.5f } }
    val pick: (Float) -> Unit = { onChange(WeightUnitConverter.convertStorage(it, weightUnit)) }
    ValueTile(
        label = weightUnit.replaceFirstChar { it.uppercase() }, unit = weightUnit, value = shown, values = withValue(steps, shown),
        format = { WeightUnitConverter.format(it) }, onPick = pick, expansion = expansion,
        typeTitle = "${stringResource(Res.string.custom_weight)} ($weightUnit)", decimal = true,
        typed = { text -> text.replace(',', '.').toFloatOrNull() }
    )
}

@Composable
private fun RowScope.RepsTile(
    reps: Int, onChange: (Int) -> Unit, last: Int, expansion: () -> Float, text: String? = null
) {
    val steps = remember(last) { List(last + 1) { it.toFloat() } }
    ValueTile(
        label = stringResource(Res.string.reps), unit = stringResource(Res.string.reps_unit), value = reps.toFloat(), values = withValue(steps, reps.toFloat()),
        format = { it.toInt().toString() }, onPick = { onChange(it.toInt()) }, expansion = expansion,
        typeTitle = stringResource(Res.string.custom_reps), closedText = text, typed = { it.toIntOrNull()?.toFloat() }
    )
}

@Composable
private fun RowScope.SecondsTile(seconds: Int, onChange: (Int) -> Unit, expansion: () -> Float) {
    val steps = remember { (5..600 step 5).map { it.toFloat() } }
    ValueTile(
        label = stringResource(Res.string.set_duration_label), unit = "s", value = seconds.toFloat(), values = withValue(steps, seconds.toFloat()),
        format = { it.toInt().toString() }, onPick = { onChange(it.toInt()) }, expansion = expansion,
        typeTitle = stringResource(Res.string.target_seconds), typed = { text -> text.toIntOrNull()?.takeIf { it > 0 }?.toFloat() }
    )
}

/** [steps] with [value] in its place among them when it is not one of them. What was added stays: a wheel must not shift while it turns. */
@Composable
private fun withValue(steps: List<Float>, value: Float): List<Float> {
    val added = remember(steps) { mutableListOf<Float>() }
    if (value > 0f && steps.none { same(it, value) } && added.none { same(it, value) }) added += value
    return remember(steps, added.size) { if (added.isEmpty()) steps else (steps + added).sorted() }
}

private fun same(a: Float, b: Float) = abs(a - b) < 0.001f

@Composable
private fun RowScope.ValueTile(
    label: String,
    unit: String,
    value: Float,
    values: List<Float>,
    format: (Float) -> String,
    onPick: (Float) -> Unit,
    expansion: () -> Float,
    typeTitle: String,
    decimal: Boolean = false,
    closedText: String? = null,
    /** The number in a typed text, null when it cannot be taken. */
    typed: (String) -> Float?
) {
    val colors = rememberRedesignColors()
    val flight = remember { ValueFlight() }
    val e = expansion()
    val named = HubMotion.window(e, 0.15f, 0.5f)
    val type: () -> Unit = flight::start
    // The open tile grows with its texts, so the name and the number keep their distance
    val grow = LocalDensity.current.fontScale.coerceIn(1f, 1.25f)

    val stage = LocalHubStage.current
    val inColumn = inRoomyColumn
    val scope = rememberCoroutineScope()
    val chosen = values.indexOfFirst { same(it, value) }.coerceAtLeast(0)
    val wheel = remember { NumberWheel(scope, chosen) }
    SideEffect {
        wheel.values = values
        wheel.format = format
        wheel.unit = unit
        wheel.onPick = { if (!same(it, value)) onPick(it) }
    }
    LaunchedEffect(chosen, values) { wheel.follow(chosen) }
    if (stage != null) DisposableEffect(stage, wheel) {
        stage.wheels += wheel
        onDispose { stage.remove(wheel) }
    }
    val open = stage?.open === wheel && stage != null
    val turned by animateFloatAsState(if (open) 0f else 1f, tween(if (open) RedesignMotion.CLOSE else RedesignMotion.PAGE, easing = RedesignMotion.Fade), label = "tileNumber")

    Box(
        Modifier
            .weight(1f)
            .height(if (stage == null) { if (inColumn) ColumnWheelTile else WheelTile } else lerp(StripTile, OpenTile * grow, e))
            .onGloballyPositioned {
                wheel.tile = it.boundsInRoot()
                if (stage != null) flight.placed(it)
            }
            // While its value is typed over the keyboard the tile is up there
            .graphicsLayer { alpha = if (flight.away && stage != null) 0f else 1f }
            .semantics {
                // A screen reader moves the value a row at a time
                progressBarRangeInfo = ProgressBarRangeInfo(chosen.toFloat(), 0f..values.lastIndex.coerceAtLeast(1).toFloat(), (values.size - 2).coerceAtLeast(0))
                setProgress { to ->
                    wheel.turnTo(to.roundToInt())
                    true
                }
            }
            .then(
                if (stage == null) Modifier.background(colors.track, TileShape).clip(TileShape)
                    .turnsWheel(wheel) { rows -> if (rows == 0) type() else wheel.turnTo(wheel.at.roundToInt() + rows) }
                else Modifier
                    .redesignButton(TileShape, colors.track, onClickLabel = stringResource(Res.string.edit)) { if (open) stage.close() else stage.open(wheel) }
                    .turnsWheel(wheel, onTurn = { stage.open(wheel) }, onReleased = { stage.closeSoon() })
            )
    ) {
        if (stage == null) {
            // Only the chosen row goes up to be typed: the others leave it alone meanwhile
            val rows by animateFloatAsState(if (flight.away && !flight.landing) 0f else 1f, tween(RedesignMotion.CLOSE, easing = RedesignMotion.Fade), label = "wheelRows")
            WheelRows(wheel, colors, Modifier.fillMaxSize().graphicsLayer { alpha = rows })
            Box(Modifier.align(Alignment.Center).padding(horizontal = WheelBandInset).fillMaxWidth().height(WheelBand).onGloballyPositioned(flight::placed))
            if (inColumn) TileName(label, colors, grow) { 1f }
        } else {
            if (named > 0f) TileName(label, colors, grow) { named }
            ValueWithUnit(
                Modifier.align(Alignment.Center).padding(top = lerp(DigitsDrop, NumberTop * grow, named), start = 12.dp, end = 12.dp).graphicsLayer { alpha = turned },
                unitShown = 1f - named,
                value = {
                    // A value typed over the keyboard comes back with the pill: its digits do not roll a second time
                    val rolls = remember { floatArrayOf(value) }
                    if (flight.away) rolls[0] = value
                    key(rolls[0]) { RollingText(closedText ?: format(value), color = colors.on, travel = 0.55f, style = numberStyle(lerp(26f, 32f, e), colors)) }
                },
                unit = {
                    if (closedText == null && named < 1f) Text(
                        unit, Modifier.graphicsLayer { alpha = 1f - named }, color = colors.onVariant,
                        fontSize = tileSize(14f), lineHeight = tileSize(18f), fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false
                    )
                }
            )
        }
        if (named > 0.5f || stage == null) Box(
            Modifier
                .align(if (stage == null) Alignment.TopEnd else Alignment.CenterEnd).graphicsLayer { alpha = turned }
                .size(44.dp).testTag("wheel_edit").redesignClick(rememberRedesignPress(), role = Role.Button, onClick = type),
            contentAlignment = Alignment.Center
        ) { TilePencil(colors, stringResource(Res.string.custom)) }
    }

    val (line, tint) = colors.openRing()
    FlyingValue(
        flight, initial = format(value), resting = closedText ?: format(value), description = typeTitle, colors = colors,
        radius = if (stage == null) WheelBand / 2 else TileRadius, body = if (stage == null) tint else colors.track, line = if (stage == null) line else Color.Transparent,
        decimal = decimal, accept = { typed(it) != null }, onConfirm = { text -> typed(text)?.let(onPick) }
    ) { field, spread ->
        if (stage == null) {
            Box(Modifier.align(Alignment.Center)) { field(numberStyle(32f, colors, line = 38f)) }
            WheelUnit(unit, colors, Modifier.align(Alignment.CenterEnd).graphicsLayer { translationX = spread() }.padding(end = 22.dp - WheelBandInset))
        } else {
            TileName(label, colors, grow) { 1f }
            Box(Modifier.align(Alignment.Center).padding(top = NumberTop * grow, start = 12.dp, end = 12.dp)) { field(numberStyle(32f, colors)) }
            Box(Modifier.align(Alignment.CenterEnd).graphicsLayer { translationX = spread() }.size(44.dp), contentAlignment = Alignment.Center) { TilePencil(colors) }
        }
    }
}

@Composable
private fun numberStyle(size: Float, colors: RedesignColors, line: Float = 40f): TextStyle =
    LocalTextStyle.current.merge(TextStyle(fontSize = tileSize(size), lineHeight = tileSize(line), fontWeight = wheelWeight(colors), color = colors.on))

/** The name of the value at the top of an open tile. */
@Composable
private fun BoxScope.TileName(label: String, colors: RedesignColors, grow: Float, shown: () -> Float) = Text(
    label, fontSize = tileSize(12f), lineHeight = tileSize(16f), fontWeight = FontWeight.Bold, color = colors.onVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
    modifier = Modifier.align(Alignment.TopCenter).padding(top = NameTop * grow, start = 36.dp, end = 36.dp).graphicsLayer { alpha = shown() }
)

@Composable
private fun TilePencil(colors: RedesignColors, description: String? = null) =
    Icon(Icons.Rounded.Edit, contentDescription = description, tint = colors.onVariant, modifier = Modifier.size(16.dp))

/**
 * The value in the middle of the tile, its unit hanging on its right on the same baseline: so the number stays in place
 * while the hub opens and closes. Only when the unit would not fit does the number give way, as much as [unitShown].
 */
@Composable
private fun ValueWithUnit(modifier: Modifier, unitShown: Float, value: @Composable () -> Unit, unit: @Composable () -> Unit) {
    Layout(contents = listOf(value, unit), modifier = modifier.fillMaxWidth()) { (values, units), constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val number = values.first().measure(loose)
        val name = units.firstOrNull()?.measure(loose)
        val gap = UnitGap.roundToPx()
        val middle = (constraints.maxWidth - number.width) / 2
        val outside = if (name == null) 0 else (middle + number.width + gap + name.width - constraints.maxWidth).coerceAtLeast(0)
        val x = middle - (outside * unitShown).roundToInt()
        layout(constraints.maxWidth, number.height) {
            number.place(x, 0)
            name?.place(x + number.width + gap, number[FirstBaseline] - name[FirstBaseline])
        }
    }
}
