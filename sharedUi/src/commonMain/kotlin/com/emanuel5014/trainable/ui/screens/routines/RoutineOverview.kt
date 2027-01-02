package com.emanuel5014.trainable.ui.screens.routines

import com.emanuel5014.trainable.ui.redesign.dayInk
import com.emanuel5014.trainable.ui.redesign.dayChip
import com.emanuel5014.trainable.ui.redesign.redesignButton
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.emanuel5014.trainable.ui.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.local.entity.WorkoutPlanEntity
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.current_badge
import com.emanuel5014.trainable.sharedui.resources.delete_week
import com.emanuel5014.trainable.sharedui.resources.expires
import com.emanuel5014.trainable.sharedui.resources.routine_header_collapse
import com.emanuel5014.trainable.sharedui.resources.routine_header_expand
import com.emanuel5014.trainable.sharedui.resources.set_as_current_week
import com.emanuel5014.trainable.sharedui.resources.start_date
import com.emanuel5014.trainable.sharedui.resources.week_of
import com.emanuel5014.trainable.sharedui.resources.week_short
import com.emanuel5014.trainable.ui.components.LocalHapticsSetting
import com.emanuel5014.trainable.ui.redesign.PageEyebrow
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignCard
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.util.DateFormatter
import com.emanuel5014.trainable.ui.util.narrowDayName
import com.emanuel5014.trainable.ui.util.shortDayName
import com.emanuel5014.trainable.ui.util.uppercaseUi
import kotlinx.datetime.DayOfWeek
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

private val Opening = fadeIn(tween(RedesignMotion.OPEN)) + expandVertically(tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth))
private val Closing = fadeOut(tween(RedesignMotion.CLOSE)) + shrinkVertically(tween(RedesignMotion.CLOSE, easing = RedesignMotion.Smooth))

/**
 * What the routine is: its dates and the days it is trained on. Open it also shows the note and the muscles, and the
 * photos above it; a tap on the card opens and closes it.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RoutineOverviewCard(
    plan: WorkoutPlanEntity,
    muscles: List<String>,
    expanded: Boolean,
    onToggle: () -> Unit,
    colors: RedesignColors,
    modifier: Modifier = Modifier
) {
    val days = scheduledDayIndexes(plan.giorniSettimana)
    val note = plan.note?.takeIf { it.isNotBlank() }
    val turn by animateFloatAsState(if (expanded) 180f else 0f, tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth), label = "chevron")
    val toggleLabel = stringResource(if (expanded) Res.string.routine_header_collapse else Res.string.routine_header_expand)
    RedesignCard(colors.cardMid, modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp), onClick = onToggle) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).background(colors.tile, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = colors.onTile, modifier = Modifier.size(21.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(Res.string.start_date), fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold,
                    color = colors.onVariant
                )
                Text(DateFormatter.format(plan.dataInizio), fontSize = 21.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold, color = colors.on)
                plan.dataFine?.let { end ->
                    val over = end < Clock.System.now().toEpochMilliseconds()
                    Text(
                        stringResource(Res.string.expires) + " " + DateFormatter.format(end), fontSize = 13.sp, lineHeight = 17.sp,
                        fontWeight = FontWeight.Bold, color = if (over) MaterialTheme.colorScheme.error else colors.onVariant
                    )
                }
            }
            Box(
                Modifier.size(40.dp).background(colors.track, CircleShape).semantics { contentDescription = toggleLabel }, contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = colors.on,
                    modifier = Modifier.size(24.dp).graphicsLayer { rotationZ = turn }
                )
            }
        }
        if (days.isNotEmpty()) {
            CardLine(colors)
            val size by animateDpAsState(if (expanded) 40.dp else 28.dp, tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth), label = "days")
            val names = DayOfWeek.entries.filter { it.ordinal in days }.map { shortDayName(it) }.joinToString(", ")
            Row(
                Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = names }, horizontalArrangement = Arrangement.SpaceBetween
            ) {
                DayOfWeek.entries.forEach { day ->
                    val on = day.ordinal in days
                    Box(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .widthIn(max = size)
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .dayChip(on, colors),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            narrowDayName(day).uppercaseUi(), fontSize = if (expanded) 15.sp else 12.sp, lineHeight = if (expanded) 18.sp else 15.sp,
                            fontWeight = FontWeight.Bold, color = colors.dayInk(on), maxLines = 1
                        )
                    }
                }
            }
        }
        AnimatedVisibility(expanded && (note != null || muscles.isNotEmpty()), enter = Opening, exit = Closing) {
            Column {
                CardLine(colors)
                if (note != null) Text(
                    note, fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.Medium, color = colors.on, modifier = Modifier.padding(horizontal = 4.dp)
                )
                if (muscles.isNotEmpty()) FlowRow(
                    modifier = Modifier.padding(top = if (note != null) 12.dp else 0.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    muscles.forEach {
                        Text(
                            it, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = if (colors.material) colors.onDone else colors.on,
                            modifier = Modifier
                                .background(if (colors.material) colors.done else colors.track, CircleShape)
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CardLine(colors: RedesignColors) = Box(Modifier.padding(vertical = 12.dp).fillMaxWidth().height(1.dp).background(colors.separator))

/** The weeks of a routine with a weekly programme: which one the page shows, which one is the current one. */
@Composable
internal fun RoutineWeeksCard(
    week: Int,
    weeksCount: Int,
    currentWeek: Int,
    onWeek: (Int) -> Unit,
    onSetCurrent: () -> Unit,
    onDelete: () -> Unit,
    colors: RedesignColors,
    modifier: Modifier = Modifier,
    strip: Modifier = Modifier
) {
    RedesignCard(colors.cardMid, modifier.fillMaxWidth(), contentPadding = PaddingValues(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 6.dp, end = 2.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PageEyebrow(stringResource(Res.string.week_of, week, weeksCount), colors, Modifier.weight(1f))
            if (week == currentWeek) RowPill(stringResource(Res.string.current_badge), colors)
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .redesignButton(CircleShape, colors.track, onClick = onDelete),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Delete, contentDescription = stringResource(Res.string.delete_week), tint = colors.on, modifier = Modifier.size(20.dp))
            }
        }
        WeekStrip(week, weeksCount, currentWeek, onWeek, colors, strip)
        AnimatedVisibility(week != currentWeek, enter = Opening, exit = Closing) {
            SheetButton(stringResource(Res.string.set_as_current_week), colors, Modifier.padding(top = 8.dp).fillMaxWidth(), onClick = onSetCurrent)
        }
    }
}

/** W1…Wn in one track, a dot under [currentWeek]; more than fit go on past the edge. */
@Composable
internal fun WeekStrip(
    week: Int,
    weeksCount: Int,
    currentWeek: Int?,
    onWeek: (Int) -> Unit,
    colors: RedesignColors,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val hapticEnabled by LocalHapticsSetting.current.collectAsState(initial = true)
    val current = stringResource(Res.string.current_badge)
    val scroll = rememberScrollState()
    val density = LocalDensity.current
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(Redesign.TopControl)
            .clip(CircleShape)
            .then(if (colors.material) Modifier.border(1.dp, colors.separator, CircleShape) else Modifier.background(colors.track))
    ) {
        val each = maxOf(maxWidth / weeksCount, 60.dp)
        // The week on screen is kept in the middle of a long programme
        LaunchedEffect(week, weeksCount, each) {
            scroll.animateScrollTo(with(density) { (each * (week - 0.5f) - maxWidth / 2).roundToPx() }.coerceAtLeast(0))
        }
        Row(Modifier.horizontalScroll(scroll).selectableGroup()) {
            (1..weeksCount).forEach { number ->
                val on = number == week
                val ink = when {
                    on && colors.material -> colors.onDone
                    on -> colors.onAction
                    else -> colors.on
                }
                Box(
                    modifier = Modifier
                        .width(each)
                        .fillMaxHeight()
                        .then(if (colors.material) Modifier else Modifier.padding(4.dp).clip(CircleShape))
                        .background(if (!on) Color.Transparent else if (colors.material) colors.done else colors.action)
                        .selectable(on, role = Role.Tab) {
                            if (!on && hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onWeek(number)
                        }
                        .semantics { if (number == currentWeek) stateDescription = current },
                    contentAlignment = Alignment.Center
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (on && colors.material) Icon(Icons.Rounded.Check, contentDescription = null, tint = ink, modifier = Modifier.size(16.dp))
                        Text(
                            stringResource(Res.string.week_short, number), fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = ink,
                            maxLines = 1
                        )
                    }
                    if (number == currentWeek) Box(
                        Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp).size(4.dp).background(if (on) ink else colors.accent, CircleShape)
                    )
                }
            }
        }
    }
}
