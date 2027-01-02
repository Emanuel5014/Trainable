package com.emanuel5014.trainable.ui.redesign

import androidx.compose.animation.togetherWith
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.EnterTransition
import kotlinx.datetime.number
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.calendar_next
import com.emanuel5014.trainable.sharedui.resources.calendar_pick_first_day
import com.emanuel5014.trainable.sharedui.resources.calendar_previous
import com.emanuel5014.trainable.sharedui.resources.ok
import com.emanuel5014.trainable.ui.screens.dashboard.firstDayOfWeek
import com.emanuel5014.trainable.ui.screens.onboarding.rememberReduceMotion
import com.emanuel5014.trainable.ui.util.DateFormatter
import com.emanuel5014.trainable.ui.util.fullDate
import com.emanuel5014.trainable.ui.util.monthName
import com.emanuel5014.trainable.ui.util.narrowDayName
import com.emanuel5014.trainable.ui.util.shortMonthName
import com.emanuel5014.trainable.ui.util.uppercaseUi
import kotlin.time.Clock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import org.jetbrains.compose.resources.stringResource

/** The widest a calendar gets: seven days a finger can hit. */
private val CalendarWidth = 356.dp
private val DayHeight = 44.dp
private val MonthHeight = 52.dp

private fun today(): LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault())

private fun LocalDate.millis(): Long = atStartOfDayIn(TimeZone.currentSystemDefault()).toEpochMilliseconds()

/** One day picked on the calendar, up to [last]. */
@Composable
fun DayCalendarDialog(
    title: String,
    initial: LocalDate,
    colors: RedesignColors,
    onDismiss: () -> Unit,
    /** The last day there is to pick: today for what already happened, null for any. */
    last: LocalDate? = remember { today() },
    onConfirm: (LocalDate) -> Unit
) {
    var picked by remember { mutableStateOf(initial) }
    RedesignDialog(
        title = title, colors = colors, onDismiss = onDismiss, text = fullDate(picked.millis()), width = CalendarWidth,
        body = { MonthPager(initial, last, colors, isPicked = { it == picked }, inRange = { false }) { picked = it } }
    ) {
        DialogButtons(stringResource(Res.string.ok), colors, onDismiss = onDismiss, onConfirm = { onConfirm(picked) })
    }
}

/** The days from one to another: the first tap is where it starts, the second where it ends. */
@Composable
fun RangeCalendarDialog(title: String, confirmLabel: String, colors: RedesignColors, onDismiss: () -> Unit, onConfirm: (from: LocalDate, to: LocalDate) -> Unit) {
    var from by remember { mutableStateOf<LocalDate?>(null) }
    var to by remember { mutableStateOf<LocalDate?>(null) }
    val start = from
    val end = to
    RedesignDialog(
        title = title, colors = colors, onDismiss = onDismiss, width = CalendarWidth,
        text = when {
            start == null -> stringResource(Res.string.calendar_pick_first_day)
            end == null -> "${DateFormatter.formatShort(start.millis())} \u2013 \u2026"
            else -> "${DateFormatter.formatShort(start.millis())} \u2013 ${DateFormatter.formatShort(end.millis())}"
        },
        body = {
            MonthPager(
                remember { today() }, null, colors, isPicked = { it == start || it == end },
                inRange = { start != null && end != null && it > start && it < end }
            ) { day ->
                when {
                    start == null || end != null -> { from = day; to = null }
                    day < start -> { from = day; to = start }
                    else -> to = day
                }
            }
        }
    ) {
        DialogButtons(
            confirmLabel, colors, onDismiss = onDismiss, enabled = start != null,
            // One day alone is a range too
            onConfirm = { if (start != null) onConfirm(start, end ?: start) }
        )
    }
}

/** A month with the way to the ones beside it; a tap on its name shows the twelve of the year. */
@Composable
private fun MonthPager(
    initial: LocalDate,
    last: LocalDate?,
    colors: RedesignColors,
    isPicked: (LocalDate) -> Boolean,
    inRange: (LocalDate) -> Boolean,
    onPick: (LocalDate) -> Unit
) {
    var month by remember { mutableStateOf(LocalDate(initial.year, initial.month, 1)) }
    var months by remember { mutableStateOf(false) }
    val step = if (months) DatePeriod(years = 1) else DatePeriod(months = 1)
    val next = month.plus(step)
    val canGoOn = last == null || (if (months) next.year <= last.year else next <= last)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        SheetRoundButton(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, stringResource(Res.string.calendar_previous), colors, size = 44.dp) { month = month.minus(step) }
        Box(
            Modifier.weight(1f).heightIn(min = 44.dp).redesignPress(role = Role.Button) { months = !months }, contentAlignment = Alignment.Center
        ) {
            Text(
                if (months) "${month.year}" else "${monthName(month.month.number)} ${month.year}".replaceFirstChar { it.uppercase() },
                fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, color = colors.on, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        SheetRoundButton(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight, stringResource(Res.string.calendar_next), colors, size = 44.dp, enabled = canGoOn
        ) { month = if (last != null && next > last) LocalDate(last.year, last.month, 1) else next }
    }
    val still = rememberReduceMotion()
    AnimatedContent(
        targetState = month to months,
        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
        transitionSpec = {
            val way = if (targetState.second != initialState.second) 0 else if (targetState.first > initialState.first) 1 else -1
            val move = tween<IntOffset>(RedesignMotion.OPEN, easing = RedesignMotion.Smooth)
            val shown = if (still) EnterTransition.None else slideInHorizontally(move) { it / 4 * way } + fadeIn(tween(RedesignMotion.OPEN))
            val gone = if (still) ExitTransition.None else slideOutHorizontally(move) { -it / 4 * way } + fadeOut(tween(RedesignMotion.CLOSE))
            shown togetherWith gone using SizeTransform(clip = false) { _, _ -> tween(if (still) 0 else RedesignMotion.OPEN, easing = RedesignMotion.Smooth) }
        },
        label = "month"
    ) { (shown, asYear) ->
        if (asYear) YearGrid(shown, last, colors) {
            month = it
            months = false
        } else MonthGrid(shown, last, colors, isPicked, inRange, onPick)
    }
}

@Composable
private fun YearGrid(shown: LocalDate, last: LocalDate?, colors: RedesignColors, onPick: (LocalDate) -> Unit) = Column {
    (1..12).chunked(3).forEach { row ->
        Row(Modifier.fillMaxWidth()) {
            row.forEach { number ->
                val first = LocalDate(shown.year, number, 1)
                val press = rememberRedesignPress()
                val enabled = last == null || first <= last
                Box(
                    Modifier.weight(1f).height(MonthHeight).padding(4.dp).pressShrink(press).clip(CircleShape)
                        .background(if (number == shown.month.number) colors.track else Color.Transparent)
                        .clickable(press.interaction, null, enabled = enabled, role = Role.Button) { onPick(first) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        shortMonthName(number), fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold,
                        color = if (enabled) colors.on else colors.on.copy(alpha = OffDay), maxLines = 1
                    )
                }
            }
        }
    }
}

/** How much is left of a day that cannot be picked. */
private const val OffDay = 0.3f

@Composable
private fun MonthGrid(
    month: LocalDate,
    last: LocalDate?,
    colors: RedesignColors,
    isPicked: (LocalDate) -> Boolean,
    inRange: (LocalDate) -> Boolean,
    onPick: (LocalDate) -> Unit
) {
    val firstDay = remember { firstDayOfWeek() }
    val today = remember { today() }
    val weekdays = remember(firstDay) { List(7) { DayOfWeek.entries[(firstDay.ordinal + it) % 7] } }
    val days = remember(month) { month.plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY).day }
    val empty = (month.dayOfWeek.ordinal - firstDay.ordinal + 7) % 7
    Column {
        Row(Modifier.fillMaxWidth().clearAndSetSemantics {}) {
            weekdays.forEach { day ->
                Text(
                    narrowDayName(day).uppercaseUi(), fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = colors.onVariant,
                    textAlign = TextAlign.Center, modifier = Modifier.weight(1f).padding(vertical = 6.dp)
                )
            }
        }
        repeat((empty + days + 6) / 7) { week ->
            Row(Modifier.fillMaxWidth()) {
                repeat(7) { column ->
                    val number = week * 7 + column - empty + 1
                    if (number !in 1..days) Box(Modifier.weight(1f).height(DayHeight))
                    else {
                        val date = LocalDate(month.year, month.month, number)
                        Day(date, number, isPicked(date), inRange(date), date == today, last == null || date <= last, colors, Modifier.weight(1f)) { onPick(date) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Day(
    date: LocalDate, number: Int, picked: Boolean, between: Boolean, today: Boolean, enabled: Boolean, colors: RedesignColors, modifier: Modifier, onClick: () -> Unit
) {
    val press = rememberRedesignPress()
    val at by animateFloatAsState(if (picked) 1f else 0f, tween(RedesignMotion.CLOSE), label = "day")
    val spoken = fullDate(date.millis())
    Box(
        modifier.height(DayHeight)
            .then(if (between) Modifier.padding(vertical = 4.dp).background(colors.track) else Modifier)
            .selectable(picked, press.interaction, null, enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = spoken },
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.size(40.dp).pressShrink(press).clip(CircleShape)
                .background(colors.action.copy(alpha = colors.action.alpha * at))
                .then(if (today && !picked) Modifier.border(1.dp, colors.onVariant.copy(alpha = 0.6f), CircleShape) else Modifier),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "$number", fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold,
                color = if (picked) colors.onAction else if (enabled) colors.on else colors.on.copy(alpha = OffDay), maxLines = 1,
                modifier = Modifier.clearAndSetSemantics {}
            )
        }
    }
}
