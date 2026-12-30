package com.emanuel5014.trainable.ui.redesign

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.emanuel5014.trainable.ui.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.confirm
import com.emanuel5014.trainable.sharedui.resources.date_wheel_day
import com.emanuel5014.trainable.sharedui.resources.date_wheel_month
import com.emanuel5014.trainable.sharedui.resources.date_wheel_year
import com.emanuel5014.trainable.sharedui.resources.hours
import com.emanuel5014.trainable.sharedui.resources.minutes
import com.emanuel5014.trainable.sharedui.resources.remove
import com.emanuel5014.trainable.ui.components.LocalHapticsSetting
import com.emanuel5014.trainable.ui.components.WheelTick
import com.emanuel5014.trainable.ui.util.fullDate
import com.emanuel5014.trainable.ui.util.shortMonthName
import com.emanuel5014.trainable.ui.util.uppercaseUi
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.time.Instant
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.TextStyle

private val StripItem = 60.dp
private val StripItemWide = 100.dp
private val WheelItem = 48.dp
private const val WheelRows = 5

/** A wheel at its end keeps the rest of the drag: the sheet that holds it must not move or close. */
internal object WheelEdge : NestedScrollConnection {
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset = available
    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity = available
}

/** The index in the middle of a list whose items are all the same size, and how far from the middle an item is, in items. */
private fun LazyListState.centred(): Int {
    val size = layoutInfo.visibleItemsInfo.firstOrNull()?.size ?: return firstVisibleItemIndex
    return firstVisibleItemIndex + if (firstVisibleItemScrollOffset * 2 > size) 1 else 0
}

private fun LazyListState.distance(index: Int): Float {
    val size = layoutInfo.visibleItemsInfo.firstOrNull()?.size ?: return if (index == firstVisibleItemIndex) 0f else 2f
    return abs(index - firstVisibleItemIndex - firstVisibleItemScrollOffset.toFloat() / size)
}

/** Keeps a wheel and its value together: what passes the middle is chosen, a value set from outside is scrolled to. */
@Composable
private fun rememberWheelState(selected: Int, count: Int, onSelect: (Int) -> Unit): LazyListState {
    val list = rememberLazyListState(initialFirstVisibleItemIndex = selected)
    val current by rememberUpdatedState(selected)
    val last by rememberUpdatedState(count - 1)
    val select by rememberUpdatedState(onSelect)
    val haptic = LocalHapticFeedback.current
    val hapticOn by LocalHapticsSetting.current.collectAsState(initial = true)
    val ticks by rememberUpdatedState(hapticOn)
    LaunchedEffect(list) {
        snapshotFlow { list.centred() }.distinctUntilChanged().drop(1).collect { index ->
            // Only what the finger turns: a scroll to a value set from outside is not a choice
            if (index in 0..last && index != current && list.isScrollInProgress) {
                if (ticks) haptic.performHapticFeedback(WheelTick)
                select(index)
            }
        }
    }
    LaunchedEffect(selected, count) {
        if (!list.isScrollInProgress && list.centred() != selected) list.scrollToItem(selected)
    }
    return list
}

private fun Modifier.lens(list: LazyListState, index: Int, shrink: Float, fade: Float) = graphicsLayer {
    val far = list.distance(index)
    val scale = (1f - shrink * far).coerceAtLeast(0.5f)
    scaleX = scale
    scaleY = scale
    alpha = (1f - fade * far).coerceIn(0f, 1f)
}

/** How the number of a strip is typed: over [initial], taken when [accept] says that the text can be. */
class StripTyping(
    val title: String,
    val initial: String,
    /** Shown beside the number while it is typed. */
    val unit: String? = null,
    val decimal: Boolean = false,
    /** A length of time, typed like on a timer: the text is only its digits. */
    val clock: Boolean = false,
    val accept: (String) -> Boolean,
    val onConfirm: (String) -> Unit
)

/** Types a whole number of [range]. */
fun wholeTyping(title: String, value: Int, range: IntRange, unit: String? = null, onPick: (Int) -> Unit) = StripTyping(
    title, value.toString(), unit, accept = { text -> text.toIntOrNull()?.let { it in range } == true }, onConfirm = { onPick(it.toInt()) }
)

/**
 * A number picked by sliding: the chosen one in the middle in its capsule, the others smaller and fainter the further
 * they are. A tap on one brings it to the middle; with [typing] a tap on the chosen one types it, its capsule flying
 * over the keyboard ([FlyingValue]).
 */
@Composable
fun NumberStrip(
    value: Int,
    range: IntRange,
    onValueChange: (Int) -> Unit,
    description: String,
    colors: RedesignColors,
    modifier: Modifier = Modifier,
    step: Int = 1,
    wide: Boolean = false,
    typing: StripTyping? = null,
    format: (Int) -> String = { it.toString() }
) {
    val values = valuesWith(remember(range, step) { range.step(step).toList() }, value)
    ValueStrip(values, value, onValueChange, description, colors, modifier, wide, typing, format)
}

/**
 * [steps] with [value] in its place among them when it is not one of them (typed, or saved by an older version). What
 * was added once stays: the strip must not shift under the finger that slides away from it.
 */
@Composable
internal fun <T : Comparable<T>> valuesWith(steps: List<T>, value: T): List<T> {
    val added = remember(steps) { mutableListOf<T>() }
    if (value !in steps && value !in added) added += value
    return remember(steps, added.size) { if (added.isEmpty()) steps else (steps + added).sorted() }
}

/** The same strip over any [values] in order; [wide] gives room to longer ones ("22,5", "1:30"). */
@Composable
fun <T> ValueStrip(
    values: List<T>,
    value: T,
    onValueChange: (T) -> Unit,
    description: String,
    colors: RedesignColors,
    modifier: Modifier = Modifier,
    wide: Boolean = false,
    typing: StripTyping? = null,
    format: (T) -> String
) {
    val count = values.size
    val selected = values.indexOf(value).coerceAtLeast(0)
    val pick: (Int) -> Unit = { index -> values.getOrNull(index)?.let(onValueChange) }
    val list = rememberWheelState(selected, count, pick)
    val scope = rememberCoroutineScope()
    val item = if (wide) StripItemWide else StripItem
    val flight = remember { ValueFlight() }
    // Only the chosen one goes up to be typed: the others leave it alone meanwhile
    val others by animateFloatAsState(if (flight.away && !flight.landing) 0f else 1f, tween(RedesignMotion.CLOSE, easing = RedesignMotion.Fade), label = "stripOthers")
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .clearAndSetSemantics {
                contentDescription = description
                stateDescription = format(value)
                progressBarRangeInfo = ProgressBarRangeInfo(selected.toFloat(), 0f..(count - 1).coerceAtLeast(1).toFloat(), (count - 2).coerceAtLeast(0))
                setProgress { to ->
                    pick(to.roundToInt().coerceIn(0, count - 1))
                    true
                }
                if (typing != null) onClick { flight.start(); true }
            },
        contentAlignment = Alignment.Center
    ) {
        Lens(
            colors, Modifier.size(width = item + 8.dp, height = LensHeight).onGloballyPositioned(flight::placed).graphicsLayer { alpha = if (flight.away) 0f else 1f }
        )
        LazyRow(
            state = list,
            flingBehavior = rememberSnapFlingBehavior(list),
            modifier = Modifier.nestedScroll(WheelEdge).fillMaxSize(),
            contentPadding = PaddingValues(horizontal = (maxWidth - item) / 2),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(count) { index ->
                Box(
                    modifier = Modifier
                        .size(width = item, height = StripItem)
                        .clickable(interactionSource = null, indication = null) {
                            if (index == selected) { if (typing != null) flight.start() } else scope.launch { list.animateScrollToItem(index) }
                        }
                        .graphicsLayer { alpha = if (index != selected) others else if (flight.away) 0f else 1f }
                        .lens(list, index, shrink = 0.24f, fade = if (wide) 0.45f else 0.36f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        format(values[index]), fontSize = 34.sp, lineHeight = 40.sp,
                        fontWeight = if (index == selected) FontWeight.Bold else FontWeight.Medium, color = colors.on,
                        maxLines = 1, softWrap = false
                    )
                }
            }
        }
    }
    if (typing != null) FlyingValue(
        flight, initial = typing.initial, resting = format(value), description = typing.title, colors = colors, radius = LensRadius, body = lensBody(colors),
        line = colors.accent, decimal = typing.decimal, clock = typing.clock, hint = if (typing.initial.isEmpty()) format(value) else null,
        accept = typing.accept, onConfirm = typing.onConfirm
    ) { field, spread ->
        Box(Modifier.align(Alignment.Center)) {
            field(LocalTextStyle.current.merge(TextStyle(fontSize = 34.sp, lineHeight = 40.sp, fontWeight = FontWeight.Bold, color = colors.on)))
        }
        if (typing.unit != null) FlownUnit(typing.unit, colors, Modifier.align(Alignment.CenterEnd), spread)
    }
}

private val LensHeight = 56.dp
private val LensRadius = 28.dp
private val UnitComesIn = 16.dp

/** The unit of a number that has none in its place: it comes in as the pill widens, and follows its end. */
@Composable
internal fun FlownUnit(unit: String, colors: RedesignColors, modifier: Modifier, spread: () -> Float) = PillUnit(
    unit, colors, modifier.graphicsLayer {
        translationX = spread()
        alpha = (1f + spread() / UnitComesIn.toPx()).coerceIn(0f, 1f)
    }.padding(end = 16.dp)
)

@Composable
private fun PillUnit(unit: String, colors: RedesignColors, modifier: Modifier) =
    Text(unit, modifier, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = colors.onVariant, maxLines = 1, softWrap = false)

/**
 * A number that is only typed: a pill with it in the middle and its [unit] at the end, [hint] while there is none. A tap
 * sends the pill over the keyboard ([FlyingValue]).
 */
@Composable
fun TypedNumberField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    unit: String,
    colors: RedesignColors,
    modifier: Modifier = Modifier,
    hint: String = "0",
    accept: (String) -> Boolean
) {
    val flight = remember { ValueFlight() }
    val shape = RoundedCornerShape(LensRadius)
    val number = LocalTextStyle.current.merge(TextStyle(fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.Bold, color = colors.on))
    Box(
        modifier
            .height(LensHeight)
            .onGloballyPositioned(flight::placed)
            .graphicsLayer { alpha = if (flight.away) 0f else 1f }
            .redesignButton(shape, colors.track, onClick = flight::start)
            .clearAndSetSemantics {
                contentDescription = "$label, $unit"
                stateDescription = value
            }
    ) {
        Text(
            value.ifEmpty { hint }, Modifier.align(Alignment.Center).padding(horizontal = UnitRoom), style = number,
            color = if (value.isEmpty()) colors.onVariant.copy(alpha = HINT_ALPHA) else colors.on, maxLines = 1, softWrap = false
        )
        PillUnit(unit, colors, Modifier.align(Alignment.CenterEnd).padding(end = 18.dp))
    }
    FlyingValue(
        flight, initial = value, resting = value, description = label, colors = colors, radius = LensRadius, body = colors.track, decimal = true, hint = hint,
        accept = accept, onConfirm = onValueChange
    ) { field, spread ->
        Box(Modifier.align(Alignment.Center).padding(horizontal = UnitRoom)) { field(number) }
        PillUnit(unit, colors, Modifier.align(Alignment.CenterEnd).graphicsLayer { translationX = spread() }.padding(end = 18.dp))
    }
}

private val UnitRoom = 40.dp

/** A time of day picked on two wheels, the hours and the minutes; [text] says of which day. */
@Composable
fun TimeWheelDialog(
    title: String,
    text: String?,
    hour: Int,
    minute: Int,
    colors: RedesignColors,
    onDismiss: () -> Unit,
    onConfirm: (hour: Int, minute: Int) -> Unit
) {
    var hours by remember { mutableIntStateOf(hour) }
    var minutes by remember { mutableIntStateOf(minute) }
    RedesignDialog(
        title = title, colors = colors, onDismiss = onDismiss, text = text,
        body = {
            Box(contentAlignment = Alignment.Center) {
                Lens(colors, Modifier.fillMaxWidth().padding(horizontal = 4.dp).height(56.dp))
                Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    WheelColumn(remember { twoDigits(24) }, hours, { hours = it }, stringResource(Res.string.hours), colors, Modifier.weight(1f))
                    Text(":", fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.SemiBold, color = colors.on)
                    WheelColumn(remember { twoDigits(60) }, minutes, { minutes = it }, stringResource(Res.string.minutes), colors, Modifier.weight(1f))
                }
            }
        }
    ) { DialogButtons(stringResource(Res.string.confirm), colors, onDismiss = onDismiss, onConfirm = { onConfirm(hours, minutes) }) }
}

private fun twoDigits(count: Int) = List(count) { it.toString().padStart(2, '0') }

@Composable
internal fun Lens(colors: RedesignColors, modifier: Modifier) {
    val shape = RoundedCornerShape(LensRadius)
    Box(modifier.background(lensBody(colors), shape).border(1.dp, colors.accent, shape))
}

private fun lensBody(colors: RedesignColors) = colors.accent.copy(alpha = 0.16f)

/** One column of a wheel: five rows, the chosen one in the middle. */
@Composable
private fun WheelColumn(
    labels: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    description: String,
    colors: RedesignColors,
    modifier: Modifier
) {
    val list = rememberWheelState(selected, labels.size, onSelect)
    val scope = rememberCoroutineScope()
    LazyColumn(
        state = list,
        flingBehavior = rememberSnapFlingBehavior(list),
        modifier = modifier
            .nestedScroll(WheelEdge)
            .height(WheelItem * WheelRows)
            .clearAndSetSemantics {
                contentDescription = description
                stateDescription = labels[selected]
                progressBarRangeInfo = ProgressBarRangeInfo(selected.toFloat(), 0f..labels.lastIndex.toFloat(), (labels.size - 2).coerceAtLeast(0))
                setProgress { to -> onSelect(to.roundToInt().coerceIn(labels.indices)); true }
            },
        contentPadding = PaddingValues(vertical = WheelItem * (WheelRows / 2)),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        items(labels.size) { index ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(WheelItem)
                    .clickable(interactionSource = null, indication = null) { scope.launch { list.animateScrollToItem(index) } }
                    .lens(list, index, shrink = 0.16f, fade = 0.4f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    labels[index], fontSize = 28.sp, lineHeight = 34.sp, color = colors.on, maxLines = 1, softWrap = false,
                    fontWeight = if (index == selected) FontWeight.SemiBold else FontWeight.Normal
                )
            }
        }
    }
}

/** How many years the wheel offers before and after the date it opens on. */
private const val YearsAround = 10

/**
 * A date picked on three wheels. [initialMillis] and the answer are the start of a day in the device's time zone.
 * With [onRemove] the date can also be taken away (an expiry).
 */
@Composable
fun DateWheelDialog(
    title: String,
    initialMillis: Long,
    colors: RedesignColors,
    onDismiss: () -> Unit,
    onRemove: (() -> Unit)? = null,
    onConfirm: (Long) -> Unit
) {
    val zone = remember { TimeZone.currentSystemDefault() }
    val start = remember(initialMillis) { Instant.fromEpochMilliseconds(initialMillis).toLocalDateTime(zone).date }
    var year by remember { mutableIntStateOf(start.year) }
    var month by remember { mutableIntStateOf(start.month.number) }
    var day by remember { mutableIntStateOf(start.day) }
    val days = remember(year, month) { LocalDate(year, month, 1).plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY).day }
    val date = LocalDate(year, month, day.coerceAtMost(days))
    val millis = date.atStartOfDayIn(zone).toEpochMilliseconds()
    val firstYear = start.year - YearsAround
    RedesignDialog(
        title = title, colors = colors, onDismiss = onDismiss, text = fullDate(millis),
        body = {
            val names = listOf(Res.string.date_wheel_day, Res.string.date_wheel_month, Res.string.date_wheel_year).map { stringResource(it) }
            Box(contentAlignment = Alignment.Center) {
                Lens(colors, Modifier.fillMaxWidth().padding(horizontal = 4.dp).height(56.dp))
                Row(Modifier.padding(horizontal = 8.dp)) {
                    WheelColumn(List(days) { "${it + 1}" }, date.day - 1, { day = it + 1 }, names[0], colors, Modifier.weight(1f))
                    WheelColumn(remember { List(12) { shortMonthName(it + 1) } }, month - 1, { month = it + 1 }, names[1], colors, Modifier.weight(1.2f))
                    WheelColumn(
                        remember(firstYear) { List(YearsAround * 2 + 1) { "${firstYear + it}" } }, year - firstYear,
                        { year = firstYear + it }, names[2], colors, Modifier.weight(1.4f)
                    )
                }
            }
            Row(Modifier.padding(horizontal = 8.dp).clearAndSetSemantics {}) {
                names.zip(listOf(1f, 1.2f, 1.4f)).forEach { (name, weight) ->
                    Column(Modifier.weight(weight), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Text(
                            if (colors.material) name else name.uppercaseUi(), fontSize = 11.sp, lineHeight = 14.sp,
                            fontWeight = FontWeight.SemiBold, letterSpacing = if (colors.material) 0.sp else 0.8.sp, color = colors.onVariant, maxLines = 1
                        )
                    }
                }
            }
        }
    ) {
        if (onRemove != null) DialogButtons(
            confirmLabel = stringResource(Res.string.confirm), colors = colors, onDismiss = onRemove, onConfirm = { onConfirm(millis) },
            dismissLabel = stringResource(Res.string.remove), dismissDanger = true
        ) else DialogButtons(
            confirmLabel = stringResource(Res.string.confirm), colors = colors, onDismiss = onDismiss, onConfirm = { onConfirm(millis) }
        )
    }
}
