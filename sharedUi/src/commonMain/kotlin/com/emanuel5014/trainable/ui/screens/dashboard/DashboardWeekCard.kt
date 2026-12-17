package com.emanuel5014.trainable.ui.screens.dashboard

import androidx.compose.material3.LocalTextStyle
import com.emanuel5014.trainable.ui.components.motion.RollingText
import com.emanuel5014.trainable.ui.redesign.turnsInto
import com.emanuel5014.trainable.ui.redesign.animatedAmount
import com.emanuel5014.trainable.ui.screens.onboarding.rememberReduceMotion
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.sharedui.resources.widget_goal_title
import com.emanuel5014.trainable.sharedui.resources.home_suggested
import com.emanuel5014.trainable.sharedui.resources.home_today_routine
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.State
import androidx.compose.material3.toShape
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.domain.dashboard.WeekDay
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.dashboard_this_week
import com.emanuel5014.trainable.sharedui.resources.goal_met
import com.emanuel5014.trainable.sharedui.resources.resume_workout
import com.emanuel5014.trainable.sharedui.resources.started
import com.emanuel5014.trainable.sharedui.resources.workout_remaining
import com.emanuel5014.trainable.sharedui.resources.workouts_remaining
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignCard
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.screens.history.MonthCalendar
import com.emanuel5014.trainable.ui.screens.history.displayText
import com.emanuel5014.trainable.ui.screens.history.title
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
    /** The workout to do next breathes in the ring while the Dashboard is on screen. */
    isActive: Boolean = true,
    bottom: (@Composable ColumnScope.() -> Unit)? = null
) {
    val remaining = (weeklyGoal - workoutsThisWeek).coerceAtLeast(0)
    RedesignCard(body = colors.cardHigh, modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GoalRing(done = workoutsThisWeek, goal = weeklyGoal, colors = colors, isActive = isActive)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(Res.string.widget_goal_title),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.SemiBold,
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
                    lineHeight = 22.sp,
                    fontWeight = FontWeight(650),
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
            Spacer(Modifier.height(16.dp))
            bottom()
        }
    }
}

/**
 * The weekly goal, with "done/goal" inside: in Ritmo a ring of [goal] segments, the done ones in the accent colour and
 * the next one thicker and breathing; in Material the wavy ring.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun GoalRing(done: Int, goal: Int, colors: RedesignColors, isActive: Boolean, modifier: Modifier = Modifier) {
    val segments = goal.coerceAtLeast(1)
    val filled = done.coerceIn(0, segments)
    val reached = animatedAmount(filled.toFloat(), colors.material, delay = 300)
    Box(modifier.size(76.dp), contentAlignment = Alignment.Center) {
        if (colors.material) {
            val stroke = with(LocalDensity.current) { Stroke(7.dp.toPx(), cap = StrokeCap.Round) }
            CircularWavyProgressIndicator(
                progress = { (reached.value / segments).coerceIn(0f, 1f) },
                modifier = Modifier.size(76.dp),
                color = colors.accent,
                trackColor = colors.track,
                stroke = stroke,
                trackStroke = stroke,
                gapSize = 5.dp,
                amplitude = { p -> if (p <= 0.02f || p >= 0.98f) 0f else 1f },
                wavelength = 20.dp,
                waveSpeed = 0.dp
            )
            Text("$done/$goal", fontSize = 22.sp, lineHeight = 26.sp, fontWeight = FontWeight.Medium, color = colors.on, maxLines = 1)
        } else {
            val breathes = filled < segments && isActive && !rememberReduceMotion()
            val breath = if (breathes) rememberInfiniteTransition(label = "goal").animateFloat(
                0f, 1f, infiniteRepeatable(tween(RedesignMotion.BREATH / 2, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "goalBreath"
            ) else null
            SegmentedRing(segments, filled, reached, colors, breath)
            Row {
                val figure = LocalTextStyle.current.copy(fontSize = 28.sp, lineHeight = 32.sp, letterSpacing = (-0.5).sp)
                RollingText("$done", Modifier.alignByBaseline(), figure, colors.on, FontWeight(650))
                Text(
                    "/$goal", fontSize = 13.sp, lineHeight = 32.sp, fontWeight = FontWeight(650), letterSpacing = (-0.5).sp, color = colors.onVariant,
                    maxLines = 1, modifier = Modifier.alignByBaseline()
                )
            }
        }
    }
}

@Composable
/** [reached] goes to [filled] as the ring fills, a segment after the other. */
private fun SegmentedRing(segments: Int, filled: Int, reached: State<Float>, colors: RedesignColors, breath: State<Float>?) {
    Canvas(Modifier.size(76.dp)) {
        val widest = 10.dp.toPx()
        val thin = 8.dp.toPx()
        val radius = (size.minDimension - widest) / 2f
        val topLeft = Offset(center.x - radius, center.y - radius)
        val arcSize = Size(radius * 2f, radius * 2f)
        val t = breath?.value ?: 0f
        if (segments == 1) {
            drawArc(colors.track, -90f, 360f, false, topLeft, arcSize, style = Stroke(thin))
            if (filled == 1) drawArc(colors.accent, -90f, 360f * reached.value.coerceIn(0f, 1f), false, topLeft, arcSize, style = Stroke(thin))
            else drawArc(colors.accent.copy(alpha = 0.25f + 0.35f * t), -90f, 360f, false, topLeft, arcSize, style = Stroke(thin))
            return@Canvas
        }
        // The round caps reach past each arc's ends: leave them room so the visible gap stays the same
        val gap = min(16f, 140f / segments)
        val cap = (widest / 2f) / radius * 180f / PI.toFloat()
        val sweep = (360f / segments - gap - 2f * cap).coerceAtLeast(0.5f)
        for (i in 0 until segments) {
            val start = -90f + i * 360f / segments + gap / 2f + cap
            val (color, width) = when {
                i < filled -> colors.track to thin
                i == filled -> lerp(colors.track, colors.accent, 0.35f + 0.45f * t) to thin + (widest - thin) * t
                else -> colors.track to thin
            }
            val part = if (i < filled) (reached.value - i).coerceIn(0f, 1f) else 0f
            if (part < 1f) drawArc(color, start, sweep, false, topLeft, arcSize, style = Stroke(width, cap = StrokeCap.Round))
            if (part > 0f) drawArc(colors.accent, start, sweep * part, false, topLeft, arcSize, style = Stroke(thin, cap = StrokeCap.Round))
        }
    }
}

/** The seven days of the week: the trained ones in the "done" colour, today in the full one. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DayStrip(days: List<WeekDay>, colors: RedesignColors) {
    val letters = remember { MonthCalendar.narrowWeekdayNames() }
    val label = stringResource(Res.string.dashboard_this_week)
    // Material marks today with its own shape too, not only with the colour
    Row(
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        days.forEach { day ->
            val fill = when {
                day.isToday -> colors.action
                day.trained -> colors.done
                else -> colors.track
            }
            val ink = when {
                day.isToday -> colors.onAction
                day.trained -> colors.onDone
                else -> colors.onVariant
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = letters.getOrElse(day.date.dayOfWeek.isoDayNumber - 1) { "" }.uppercaseUi(),
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (day.isToday) colors.accent else colors.onVariant
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier.size(Redesign.NumberCircle).then(if (day.isToday && colors.material) Modifier.turnsInto(MaterialShapes.Cookie9Sided) else Modifier.clip(CircleShape)).background(fill),
                    contentAlignment = Alignment.Center
                ) {
                    if (day.trained && day.isToday) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = ink, modifier = Modifier.size(18.dp))
                    } else {
                        Text(text = "${day.date.day}", fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight(650), color = ink)
                    }
                }
            }
        }
    }
}

/** How a kind of action looks: unfinished workouts keep their amber, routines take the tile colour of the theme. */
private class RowLook(val icon: ImageVector, val lead: Color, val onLead: Color, val label: String)

@Composable
private fun rowLook(action: DashboardAction, colors: RedesignColors): RowLook = when (action) {
    is DashboardAction.Resume -> RowLook(Icons.Rounded.PlayArrow, ResumeAmber, ResumeInk, stringResource(Res.string.resume_workout))
    is DashboardAction.Today -> RowLook(Icons.Rounded.Event, colors.tile, colors.onTile, stringResource(Res.string.home_today_routine))
    is DashboardAction.Suggested -> RowLook(Icons.Rounded.FitnessCenter, colors.tile, colors.onTile, stringResource(Res.string.home_suggested))
}

@Composable
private fun DashboardAction.rowTitle(): String = when (this) {
    is DashboardAction.Resume -> session.title.displayText()
    is DashboardAction.Today -> plan.nome
    is DashboardAction.Suggested -> plan.nome
}

/**
 * One thing to start or continue: its tile, the kind ("Suggested routine"), the name and [meta] under it: what a
 * routine holds, or when an unfinished workout started (two can share a name). In selection mode the tile shows
 * whether it is picked.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun DashboardActionLine(
    action: DashboardAction,
    meta: String?,
    colors: RedesignColors,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    isSelectionMode: Boolean = false
) {
    val look = rowLook(action, colors)
    val tile = if (colors.material && action !is DashboardAction.Resume) MaterialShapes.Clover4Leaf.toShape()
    else RoundedCornerShape(Redesign.TileRadius)
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(tile)
                .background(look.lead.copy(alpha = if (isSelectionMode && !isSelected) 0.4f else 1f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isSelected) Icons.Rounded.Check else look.icon,
                contentDescription = null,
                tint = look.onLead,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = look.label,
                fontSize = 11.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.onVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = action.rowTitle(),
                fontSize = 18.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight(650),
                color = colors.on,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!meta.isNullOrBlank()) {
                Text(
                    text = meta,
                    fontSize = 13.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.onVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** An action on its own card, above or under the week card: same line, a smaller card. Picked cards take the accent. */
@Composable
internal fun DashboardActionCard(
    action: DashboardAction,
    meta: String?,
    colors: RedesignColors,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    RedesignCard(
        body = if (isSelected) lerp(colors.cardMid, colors.accent, 0.18f) else colors.cardMid,
        radius = Redesign.CardRadius,
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = modifier.fillMaxWidth()
    ) {
        DashboardActionLine(action, meta, colors, isSelected = isSelected, isSelectionMode = isSelectionMode)
    }
}
