package com.emanuel5014.trainable.ui.screens.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.domain.dashboard.WeekDay
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.dashboard_this_week
import com.emanuel5014.trainable.sharedui.resources.goal_met
import com.emanuel5014.trainable.sharedui.resources.resume_workout
import com.emanuel5014.trainable.sharedui.resources.started
import com.emanuel5014.trainable.sharedui.resources.suggested_plan
import com.emanuel5014.trainable.sharedui.resources.today_workout
import com.emanuel5014.trainable.sharedui.resources.weekly_goal
import com.emanuel5014.trainable.sharedui.resources.workout_remaining
import com.emanuel5014.trainable.sharedui.resources.workouts_remaining
import com.emanuel5014.trainable.ui.components.PrescriptionPill
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignCard
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.screens.history.MonthCalendar
import com.emanuel5014.trainable.ui.screens.history.displayText
import com.emanuel5014.trainable.ui.screens.history.title
import com.emanuel5014.trainable.ui.util.DateFormatter
import com.emanuel5014.trainable.ui.util.uppercaseUi
import kotlinx.datetime.isoDayNumber
import org.jetbrains.compose.resources.stringResource
import kotlin.math.PI
import kotlin.math.min

/**
 * "This week": the weekly goal as a ring of one segment per workout, the seven days with the trained ones filled,
 * and under a line the next thing to do ([bottom]), if any.
 */
@Composable
internal fun WeekCard(
    colors: RedesignColors,
    workoutsThisWeek: Int,
    weeklyGoal: Int,
    cardioThisWeek: Int,
    days: List<WeekDay>,
    modifier: Modifier = Modifier,
    bottom: (@Composable ColumnScope.() -> Unit)? = null
) {
    val remaining = (weeklyGoal - workoutsThisWeek).coerceAtLeast(0)
    RedesignCard(body = colors.cardHigh, modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GoalRing(done = workoutsThisWeek, goal = weeklyGoal, colors = colors)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(Res.string.weekly_goal).uppercaseUi(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.5.sp,
                    color = colors.onVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when {
                        remaining == 0 -> stringResource(Res.string.goal_met)
                        remaining == 1 -> stringResource(Res.string.workout_remaining, remaining)
                        else -> stringResource(Res.string.workouts_remaining, remaining)
                    },
                    fontSize = 17.sp,
                    lineHeight = 21.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.accent
                )
                if (cardioThisWeek > 0) {
                    Text(
                        text = "+ $cardioThisWeek CARDIO",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.onVariant
                    )
                }
            }
        }
        if (days.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            DayStrip(days, colors)
        }
        if (bottom != null) {
            Spacer(Modifier.height(16.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.separator))
            Spacer(Modifier.height(12.dp))
            bottom()
        }
    }
}

/** The weekly goal as a ring of [goal] segments, the done ones in the gradient, with "done/goal" inside. */
@Composable
private fun GoalRing(done: Int, goal: Int, colors: RedesignColors, modifier: Modifier = Modifier) {
    val segments = goal.coerceAtLeast(1)
    val filled = done.coerceIn(0, segments)
    val brush = colors.gradient
    val track = colors.track
    Box(modifier.size(76.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(76.dp)) {
            val stroke = 7.dp.toPx()
            val radius = (size.minDimension - stroke) / 2f
            val topLeft = Offset(center.x - radius, center.y - radius)
            val arcSize = Size(radius * 2f, radius * 2f)
            if (segments == 1) {
                drawArc(if (filled == 1) brush else Brush.linearGradient(listOf(track, track)), -90f, 360f, false, topLeft, arcSize, style = Stroke(stroke))
                return@Canvas
            }
            // The round caps reach past each arc's ends: leave them room so the visible gap stays the same
            val gap = min(16f, 140f / segments)
            val cap = (stroke / 2f) / radius * 180f / PI.toFloat()
            val sweep = (360f / segments - gap - 2f * cap).coerceAtLeast(0.5f)
            for (i in 0 until segments) {
                val start = -90f + i * 360f / segments + gap / 2f + cap
                if (i < filled) {
                    drawArc(brush, start, sweep, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
                } else {
                    drawArc(track, start, sweep, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
                }
            }
        }
        Text(
            text = buildAnnotatedString {
                append("$done")
                withStyle(SpanStyle(color = colors.onVariant, fontSize = 14.sp)) { append("/$goal") }
            },
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold,
            color = colors.on
        )
    }
}

/** The seven days of the week: the trained ones filled with the gradient's end, today with its start. */
@Composable
private fun DayStrip(days: List<WeekDay>, colors: RedesignColors) {
    val letters = remember { MonthCalendar.narrowWeekdayNames() }
    val label = stringResource(Res.string.dashboard_this_week)
    Row(
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        days.forEach { day ->
            val fill = when {
                day.isToday -> colors.gradientStart
                day.trained -> colors.gradientEnd
                else -> colors.track
            }
            val ink = when {
                day.isToday -> colors.onGradientStart
                day.trained -> colors.onGradientEnd
                else -> colors.onVariant
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = letters.getOrElse(day.date.dayOfWeek.isoDayNumber - 1) { "" }.uppercaseUi(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (day.isToday) colors.accent else colors.onVariant
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier.size(Redesign.NumberCircle).clip(CircleShape).background(fill),
                    contentAlignment = Alignment.Center
                ) {
                    if (day.trained && day.isToday) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = ink, modifier = Modifier.size(18.dp))
                    } else {
                        Text(text = "${day.date.day}", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = ink)
                    }
                }
            }
        }
    }
}

/** How a kind of action looks: unfinished workouts keep their amber, routines take the theme's gradient. */
private class RowLook(val icon: ImageVector, val lead: Brush, val onLead: Color, val label: String)

@Composable
private fun rowLook(action: DashboardAction, colors: RedesignColors): RowLook = when (action) {
    is DashboardAction.Resume -> RowLook(
        Icons.Rounded.PlayArrow,
        Brush.linearGradient(listOf(ResumeAmber, ResumeAmber)),
        ResumeInk,
        stringResource(Res.string.resume_workout)
    )
    is DashboardAction.Today -> RowLook(Icons.Rounded.Event, colors.gradient, colors.onGradientStart, stringResource(Res.string.today_workout))
    is DashboardAction.Suggested -> RowLook(Icons.Rounded.FitnessCenter, colors.gradient, colors.onGradientStart, stringResource(Res.string.suggested_plan))
}

@Composable
private fun DashboardAction.rowTitle(): String = when (this) {
    is DashboardAction.Resume -> session.title.displayText()
    is DashboardAction.Today -> plan.nome
    is DashboardAction.Suggested -> plan.nome
}

/** The line under the name: when an unfinished workout started (two can share a name), a routine's note. */
@Composable
private fun DashboardAction.rowMeta(): String? = when (this) {
    is DashboardAction.Resume -> stringResource(Res.string.started, DateFormatter.format(session.session.timestamp))
    is DashboardAction.Today -> plan.note?.takeIf { it.isNotBlank() }
    is DashboardAction.Suggested -> plan.note?.takeIf { it.isNotBlank() }
}

/**
 * One thing to start or continue: the gradient tile with its icon, the kind ("Today's workout"), the name, a line
 * under it and the week of the routine. In selection mode the tile shows whether it is picked.
 */
@Composable
internal fun DashboardActionLine(
    action: DashboardAction,
    weekPill: String?,
    colors: RedesignColors,
    isSelected: Boolean = false,
    isSelectionMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val look = rowLook(action, colors)
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(Redesign.TileRadius))
                .background(look.lead, alpha = if (isSelectionMode && !isSelected) 0.4f else 1f),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isSelected) Icons.Rounded.Check else look.icon,
                contentDescription = null,
                tint = look.onLead,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = look.label.uppercaseUi(),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
                color = colors.onVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = action.rowTitle().uppercaseUi(),
                fontSize = 18.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                color = colors.on,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            action.rowMeta()?.let { meta ->
                Text(
                    text = meta,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.onVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (weekPill != null) {
            PrescriptionPill(
                text = weekPill,
                containerColor = colors.accent.copy(alpha = 0.12f),
                contentColor = colors.accent,
                emphasized = true
            )
            Spacer(Modifier.width(4.dp))
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = colors.onVariant)
    }
}

/** An action on its own card, under the week card: same line, a smaller card. Picked cards take the accent. */
@Composable
internal fun DashboardActionCard(
    action: DashboardAction,
    weekPill: String?,
    colors: RedesignColors,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    RedesignCard(
        body = if (isSelected) lerp(colors.cardMid, colors.accent, 0.18f) else colors.cardMid,
        radius = Redesign.RowRadius,
        contentPadding = PaddingValues(12.dp),
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = modifier.fillMaxWidth()
    ) {
        DashboardActionLine(action, weekPill, colors, isSelected, isSelectionMode)
    }
}
