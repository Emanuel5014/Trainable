package com.emanuel5014.trainable.ui.components

import androidx.compose.ui.unit.lerp
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.custom
import com.emanuel5014.trainable.sharedui.resources.custom_reps
import com.emanuel5014.trainable.sharedui.resources.custom_weight
import com.emanuel5014.trainable.sharedui.resources.edit
import com.emanuel5014.trainable.sharedui.resources.reps
import com.emanuel5014.trainable.sharedui.resources.set_duration_label
import com.emanuel5014.trainable.sharedui.resources.target_seconds
import com.emanuel5014.trainable.ui.components.motion.RollingText
import com.emanuel5014.trainable.ui.components.motion.WheelLens
import com.emanuel5014.trainable.ui.components.motion.WorkoutMotion
import com.emanuel5014.trainable.ui.redesign.Lens
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.TypeValueDialog
import com.emanuel5014.trainable.ui.redesign.WheelEdge
import com.emanuel5014.trainable.ui.redesign.redesignButton
import com.emanuel5014.trainable.ui.redesign.redesignClick
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.redesign.rememberRedesignPress
import com.emanuel5014.trainable.util.WeightUnitConverter
import kotlin.math.abs
import kotlin.math.round
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/** How tall a tile is when its wheel is open, when the hub is open and on the thin strip. */
private val WheelTile = 172.dp
private val OpenTile = 72.dp
private val StripTile = 56.dp
private val WheelRow = 44.dp
private val TileShape = RoundedCornerShape(28.dp)

private const val TIME_REPS_WHEEL_MAX = 300

/**
 * The weight and the reps of a set as two tiles. [open], each tile is a wheel to turn; closed it only shows its
 * number, and a tap calls [onOpen]. The pencil types a value in both. [expansion] is how open the hub that holds them
 * is: on the thin strip the tiles are lower and the unit goes beside the number.
 */
@Composable
fun WeightRepsInput(
    weight: Float,
    reps: Int,
    onWeightChange: (Float) -> Unit,
    onRepsChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    weightUnit: String = "kg",
    open: Boolean = true,
    onOpen: () -> Unit = {},
    expansion: () -> Float = { 1f },
    /** Shown in place of the reps while they are not known yet (a set to failure). */
    repsText: String? = null
) = ValueTiles(modifier) {
    WeightTile(weight, onWeightChange, weightUnit, open, onOpen, expansion)
    RepsTile(reps, onRepsChange, 100, open, onOpen, expansion, repsText)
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
    open: Boolean = true,
    onOpen: () -> Unit = {},
    expansion: () -> Float = { 1f }
) = ValueTiles(modifier) {
    WeightTile(weight, onWeightChange, weightUnit, open, onOpen, expansion)
    SecondsTile(seconds, onSecondsChange, open, onOpen, expansion)
}

/** Interval and reps of a Time & Reps set (no weight): the duration wheel goes in 5 s steps, the reps one up to 300. */
@Composable
fun TimeRepsInput(
    seconds: Int,
    reps: Int,
    onSecondsChange: (Int) -> Unit,
    onRepsChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    open: Boolean = true,
    onOpen: () -> Unit = {},
    expansion: () -> Float = { 1f }
) = ValueTiles(modifier) {
    SecondsTile(seconds, onSecondsChange, open, onOpen, expansion)
    RepsTile(reps, onRepsChange, TIME_REPS_WHEEL_MAX, open, onOpen, expansion)
}

@Composable
private fun ValueTiles(modifier: Modifier, content: @Composable RowScope.() -> Unit) =
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), content = content)

@Composable
private fun RowScope.WeightTile(
    weight: Float, onChange: (Float) -> Unit, weightUnit: String, open: Boolean, onOpen: () -> Unit, expansion: () -> Float
) {
    val shown = remember(weight, weightUnit) { round(WeightUnitConverter.convertDisplay(weight, weightUnit) * 100) / 100f }
    val steps = remember(weightUnit) { if (weightUnit == "lb") List(2001) { it * 1f } else List(1001) { it * 0.5f } }
    val pick: (Float) -> Unit = { onChange(WeightUnitConverter.convertStorage(it, weightUnit)) }
    ValueTile(
        label = weightUnit.replaceFirstChar { it.uppercase() }, unit = weightUnit, value = shown, values = withValue(steps, shown),
        format = { WeightUnitConverter.format(it) }, onPick = pick, open = open, onOpen = onOpen, expansion = expansion,
        typeTitle = "${stringResource(Res.string.custom_weight)} ($weightUnit)", decimal = true,
        typed = { text -> text.replace(',', '.').toFloatOrNull() }
    )
}

@Composable
private fun RowScope.RepsTile(
    reps: Int, onChange: (Int) -> Unit, last: Int, open: Boolean, onOpen: () -> Unit, expansion: () -> Float, text: String? = null
) {
    val steps = remember(last) { List(last + 1) { it.toFloat() } }
    ValueTile(
        label = stringResource(Res.string.reps), unit = "", value = reps.toFloat(), values = withValue(steps, reps.toFloat()),
        format = { it.toInt().toString() }, onPick = { onChange(it.toInt()) }, open = open, onOpen = onOpen, expansion = expansion,
        typeTitle = stringResource(Res.string.custom_reps), closedText = text, typed = { it.toIntOrNull()?.toFloat() }
    )
}

@Composable
private fun RowScope.SecondsTile(seconds: Int, onChange: (Int) -> Unit, open: Boolean, onOpen: () -> Unit, expansion: () -> Float) {
    val steps = remember { (5..600 step 5).map { it.toFloat() } }
    ValueTile(
        label = stringResource(Res.string.set_duration_label), unit = "s", value = seconds.toFloat(), values = withValue(steps, seconds.toFloat()),
        format = { it.toInt().toString() }, onPick = { onChange(it.toInt()) }, open = open, onOpen = onOpen, expansion = expansion,
        typeTitle = stringResource(Res.string.target_seconds), typed = { text -> text.toIntOrNull()?.takeIf { it > 0 }?.toFloat() }
    )
}

/** [steps] with [value] in its place among them when it is not one of them. */
@Composable
private fun withValue(steps: List<Float>, value: Float): List<Float> = remember(steps, value) {
    if (value <= 0f || steps.any { same(it, value) }) steps else (steps + value).sorted()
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
    open: Boolean,
    onOpen: () -> Unit,
    expansion: () -> Float,
    typeTitle: String,
    decimal: Boolean = false,
    closedText: String? = null,
    /** The number in a typed text, null when it cannot be taken. */
    typed: (String) -> Float?
) {
    val colors = rememberRedesignColors()
    var typing by remember { mutableStateOf(false) }
    val grown by animateFloatAsState(if (open) 1f else 0f, tween(RedesignMotion.PAGE, easing = RedesignMotion.spatial(colors.material)), label = "tileWheel")
    val press = rememberRedesignPress()
    val e = expansion()
    val named = HubMotion.window(e, 0.15f, 0.5f)
    val type: () -> Unit = { typing = true }

    Box(
        Modifier
            .weight(1f)
            .height(lerp(lerp(StripTile, OpenTile, e), WheelTile, grown))
            .then(
                if (open) Modifier.background(colors.track, TileShape).clip(TileShape)
                else Modifier.redesignButton(TileShape, colors.track, press = press, onClickLabel = stringResource(Res.string.edit), onClick = onOpen)
            )
    ) {
        if (named > 0f) Text(
            label, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = colors.onVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = lerp(8.dp, 14.dp, grown), start = 36.dp, end = 36.dp).graphicsLayer { alpha = named }
        )
        Crossfade(
            open, Modifier.fillMaxSize().padding(top = lerp(0.dp, lerp(20.dp, 32.dp, grown), named)),
            tween(RedesignMotion.OPEN), label = "tileValue"
        ) { wheel ->
            if (wheel) ValueWheel(value, values, format, onPick, type, colors)
            else Row(
                Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                RollingText(
                    closedText ?: format(value), Modifier.alignByBaseline(), color = colors.on,
                    style = LocalTextStyle.current.merge(TextStyle(fontSize = tileSize(lerp(26f, 32f, e)), lineHeight = tileSize(40f), fontWeight = FontWeight.Medium))
                )
                if (unit.isNotEmpty() && named < 1f) Text(
                    " $unit", Modifier.alignByBaseline().graphicsLayer { alpha = 1f - named }, color = colors.onVariant,
                    fontSize = tileSize(14f * (1f - named)), lineHeight = tileSize(18f), fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false
                )
            }
        }
        if (named > 0.5f) Box(
            Modifier
                .align(if (grown > 0.5f) Alignment.TopEnd else Alignment.CenterEnd)
                .size(44.dp).testTag("wheel_edit").redesignClick(rememberRedesignPress(), role = Role.Button, onClick = type),
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Rounded.Edit, contentDescription = stringResource(Res.string.custom), tint = colors.onVariant, modifier = Modifier.size(16.dp)) }
    }

    if (typing) TypeValueDialog(
        typeTitle, format(value), colors, decimal = decimal, accept = { typed(it) != null }, onDismiss = { typing = false }
    ) { text ->
        typed(text)?.let(onPick)
        typing = false
    }
}

/** A size that follows the text size of the phone only so far: the tile has no more room than that. */
@Composable
private fun tileSize(size: Float): TextUnit {
    val scale = LocalDensity.current.fontScale
    return (size * scale.coerceAtMost(1.25f) / scale).sp
}

/** Three rows of [values], the chosen one in the middle: a tap on it calls [onType], on another brings it to the middle. */
@OptIn(FlowPreview::class)
@Composable
private fun ValueWheel(
    value: Float,
    values: List<Float>,
    format: (Float) -> String,
    onPick: (Float) -> Unit,
    onType: () -> Unit,
    colors: RedesignColors
) {
    val haptic = LocalHapticFeedback.current
    val hapticEnabled by LocalHapticsSetting.current.collectAsState(initial = true)
    val pick by rememberUpdatedState(onPick)
    // The effect below outlives many values: it must compare with the value now, not the one it started with
    val current by rememberUpdatedState(value)
    val chosen = remember(values, value) { values.indexOfFirst { same(it, value) }.coerceAtLeast(0) }
    val list = key(values) { rememberLazyListState(initialFirstVisibleItemIndex = chosen) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(value, list) {
        val target = values.indexOfFirst { same(it, value) }
        if (target != -1 && target != list.middle() && !list.isScrollInProgress) list.scrollToItem(target)
    }
    LaunchedEffect(list) {
        snapshotFlow { list.middle() }.debounce(50L).distinctUntilChanged().collect { index ->
            val next = values.getOrNull(index ?: return@collect) ?: return@collect
            if (!same(next, current)) {
                pick(next)
                if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
    }

    // A little bounce of the lens each time a value settles
    val bounce = remember { Animatable(1f) }
    var first by remember { mutableStateOf(true) }
    LaunchedEffect(value) {
        if (!first) {
            bounce.snapTo(1.04f)
            bounce.animateTo(1f, WorkoutMotion.spatial())
        }
        first = false
    }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Lens(
            colors,
            Modifier.padding(top = WheelRow, start = 12.dp, end = 12.dp).fillMaxWidth().height(WheelRow).graphicsLayer {
                scaleX = bounce.value
                scaleY = bounce.value
            }
        )
        LazyColumn(
            state = list,
            flingBehavior = rememberSnapFlingBehavior(lazyListState = list),
            // Turning the wheel never pulls the hub that holds it, not even with a hard flick
            modifier = Modifier.keepsHubStill().nestedScroll(WheelEdge).fillMaxWidth().height(WheelRow * 3),
            contentPadding = PaddingValues(vertical = WheelRow)
        ) {
            items(values.size, key = { values[it].toString() }) { index ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(WheelRow)
                        .clickable(interactionSource = null, indication = null) {
                            if (index == chosen) onType() else scope.launch { list.animateScrollToItem(index) }
                        }
                        .graphicsLayer {
                            // The rows shrink and fade the further they are from the centre line
                            val info = list.layoutInfo
                            val row = info.visibleItemsInfo.firstOrNull { it.index == index }
                            val distance = if (row == null || row.size == 0) WHEEL_FAR_ROWS
                            else abs(row.offset + row.size / 2f - (info.viewportStartOffset + info.viewportEndOffset) / 2f) / row.size
                            val scale = WheelLens.scale(distance)
                            scaleX = scale
                            scaleY = scale
                            alpha = WheelLens.alpha(distance)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        format(values[index]), fontSize = tileSize(28f), lineHeight = tileSize(36f), color = colors.on, maxLines = 1, softWrap = false,
                        fontWeight = if (index == chosen) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

/** The row closest to the middle of the wheel. */
private fun LazyListState.middle(): Int? {
    val middle = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
    return layoutInfo.visibleItemsInfo.minByOrNull { abs(it.offset + it.size / 2 - middle) }?.index
}

/** Distance, in rows, past which a row is as small and faint as the lens makes it. */
private const val WHEEL_FAR_ROWS = 2f
