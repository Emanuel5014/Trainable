package com.emanuel5014.trainable.ui.screens.routines

import com.emanuel5014.trainable.ui.components.menu.rememberMenuKey
import com.emanuel5014.trainable.ui.components.menu.menuKey
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.local.relation.PlanWithDetails
import com.emanuel5014.trainable.domain.dashboard.WeekDay
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.dashboard_this_week
import com.emanuel5014.trainable.sharedui.resources.import_history_workouts_count
import com.emanuel5014.trainable.sharedui.resources.routine_group_collapse
import com.emanuel5014.trainable.sharedui.resources.routine_group_expand
import com.emanuel5014.trainable.sharedui.resources.routines_week_done
import com.emanuel5014.trainable.sharedui.resources.routines_week_rest
import com.emanuel5014.trainable.sharedui.resources.routines_week_today
import com.emanuel5014.trainable.ui.components.menu.ExpressiveMenu
import com.emanuel5014.trainable.ui.components.menu.ExpressiveMenuItem
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.util.narrowDayName
import com.emanuel5014.trainable.ui.util.shortDayName
import com.emanuel5014.trainable.ui.util.uppercaseUi
import kotlinx.datetime.isoDayNumber
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * "This week": how many workouts are planned and done, and the seven days with the planned ones filled, the trained
 * ones in the "done" colour and today standing out. A tap on its first line folds it into that line, which then says
 * what is on today; a tap on a day opens its routine, or a small menu when there are more.
 */
@Composable
internal fun RoutineWeek(
    plans: List<PlanWithDetails>,
    days: List<WeekDay>,
    collapsed: Boolean,
    onToggle: () -> Unit,
    onOpenPlan: (Int) -> Unit,
    colors: RedesignColors,
    modifier: Modifier = Modifier
) {
    val week = remember(plans) { routineWeek(plans) }
    fun plannedOn(day: WeekDay) = week[day.date.dayOfWeek.isoDayNumber - 1]
    Column(modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .redesignPress(
                    role = Role.Button,
                    onClickLabel = stringResource(if (collapsed) Res.string.routine_group_expand else Res.string.routine_group_collapse),
                    onClick = onToggle
                )
                .padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                stringResource(Res.string.dashboard_this_week), fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold,
                color = colors.onVariant, maxLines = 1
            )
            val planned = week.sumOf { it.size }
            val done = days.count { it.trained }
            Text(
                text = if (collapsed) {
                    val today = days.firstOrNull { it.isToday }?.let(::plannedOn)?.firstOrNull()
                    stringResource(Res.string.routines_week_today, today?.plan?.nome ?: stringResource(Res.string.routines_week_rest))
                } else {
                    pluralStringResource(Res.plurals.import_history_workouts_count, planned, planned) + " · " +
                        pluralStringResource(Res.plurals.routines_week_done, done, done)
                },
                fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold, color = colors.accent,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f)
            )
        }
        AnimatedVisibility(
            visible = !collapsed,
            enter = fadeIn(tween(RedesignMotion.OPEN)) + expandVertically(tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth)),
            exit = fadeOut(tween(RedesignMotion.CLOSE)) + shrinkVertically(tween(RedesignMotion.CLOSE, easing = RedesignMotion.Smooth))
        ) {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                days.forEach { day ->
                    val planned = plannedOn(day)
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        WeekDayColumn(day, planned, { plan -> plans.indexOfFirst { it.plan.id == plan.plan.id } + 1 }, colors, onOpenPlan)
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekDayColumn(
    day: WeekDay,
    plans: List<PlanWithDetails>,
    numberOf: (PlanWithDetails) -> Int,
    colors: RedesignColors,
    onOpenPlan: (Int) -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    val ahead = plans.isNotEmpty() && !day.trained
    val fill = when {
        day.isToday -> if (plans.isNotEmpty() || day.trained) colors.action else colors.track
        day.trained -> colors.done
        ahead -> colors.action
        else -> colors.track
    }
    val ink = when (fill) {
        colors.action -> colors.onAction
        colors.done -> colors.onDone
        else -> colors.onVariant
    }
    val name = shortDayName(day.date.dayOfWeek) + " " + day.date.day
    val description = if (plans.isEmpty()) name else name + ": " + plans.joinToString { it.plan.nome }
    val key = rememberMenuKey()
    @Composable
    fun Cell(modifier: Modifier = Modifier) = Column(
        modifier = modifier
            .width(38.dp)
            .clip(RoundedCornerShape(19.dp))
            .background(if (day.isToday) colors.track else Color.Transparent)
            .then(
                if (plans.isEmpty()) Modifier else Modifier.redesignPress(role = Role.Button) {
                    if (plans.size == 1) onOpenPlan(plans.first().plan.id) else menuOpen = !menuOpen
                }
            )
            .semantics(mergeDescendants = true) { contentDescription = description }
            .padding(start = 2.dp, end = 2.dp, top = 6.dp, bottom = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            narrowDayName(day.date.dayOfWeek).uppercaseUi(), fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold,
            color = if (day.isToday) colors.accent else colors.onVariant, maxLines = 1
        )
        Box(
            modifier = Modifier
                .size(Redesign.NumberCircle)
                .then(if (day.isToday) Modifier.border(1.dp, colors.accent, CircleShape).padding(3.dp) else Modifier)
                .background(fill, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (day.isToday && day.trained) Icon(Icons.Rounded.Check, contentDescription = null, tint = ink, modifier = Modifier.size(16.dp))
            else Text("${day.date.day}", fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = ink, maxLines = 1)
        }
    }
    Cell(Modifier.menuKey(key))
    // The day's routines as joined rows, each with its number
    ExpressiveMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }, key = key, keyContent = { Cell() }) {
        plans.forEachIndexed { i, plan ->
            ExpressiveMenuItem(
                text = plan.plan.nome,
                leading = {
                    Box(Modifier.size(28.dp).background(colors.tile, CircleShape), contentAlignment = Alignment.Center) {
                        Text("${numberOf(plan)}", fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = colors.onTile, maxLines = 1)
                    }
                },
                onClick = {
                    menuOpen = false
                    onOpenPlan(plan.plan.id)
                }
            )
        }
    }
}
