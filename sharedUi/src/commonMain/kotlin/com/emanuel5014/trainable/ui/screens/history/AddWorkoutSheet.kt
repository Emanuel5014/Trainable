package com.emanuel5014.trainable.ui.screens.history

import androidx.compose.runtime.derivedStateOf
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.data.local.entity.WorkoutPlanEntity
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.active_routines
import com.emanuel5014.trainable.sharedui.resources.add_empty_workout
import com.emanuel5014.trainable.sharedui.resources.add_workout_exercise_count
import com.emanuel5014.trainable.sharedui.resources.add_workout_last_done
import com.emanuel5014.trainable.sharedui.resources.archived_routines_header
import com.emanuel5014.trainable.sharedui.resources.custom_workout
import com.emanuel5014.trainable.sharedui.resources.hide_archived_routines
import com.emanuel5014.trainable.sharedui.resources.no_active_routines
import com.emanuel5014.trainable.sharedui.resources.no_active_routines_message
import com.emanuel5014.trainable.sharedui.resources.no_results_filters
import com.emanuel5014.trainable.sharedui.resources.search_routines
import com.emanuel5014.trainable.sharedui.resources.show_archived_routines
import com.emanuel5014.trainable.ui.components.LocalPlanImage
import com.emanuel5014.trainable.ui.components.SheetSearchField
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.SmallBadge
import com.emanuel5014.trainable.ui.redesign.pageGroup
import com.emanuel5014.trainable.ui.redesign.redesignButton
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.redesign.sheet
import com.emanuel5014.trainable.ui.util.DateFormatter
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The "add workout" sheet of the history: an empty workout on top, then the routines the way they are meant to be
 * picked: the ones in use first, with what each contains and when it was last done, and the archived ones in a
 * section of their own that stays closed until asked for (or until a search finds something in it).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AddWorkoutSheetContent(
    plans: List<WorkoutPlanEntity>,
    summaries: Map<Int, PlanSummary>,
    lastDoneByPlan: Map<Int, Long>,
    languageCode: String,
    onPlanSelected: (Int) -> Unit,
    onEmptyWorkoutClick: () -> Unit
) {
    val colors = rememberRedesignColors()
    val items = remember(plans, summaries, lastDoneByPlan, languageCode) {
        plans.map { plan ->
            val summary = summaries[plan.id]
            AddWorkoutPlan(
                plan = plan,
                summary = summary,
                muscleLabels = summary?.muscleGroups.orEmpty().map { ExerciseTranslations.translateCategory(it, languageCode) },
                lastDone = lastDoneByPlan[plan.id]
            )
        }
    }
    var query by remember { mutableStateOf("") }
    var archivedOpen by remember { mutableStateOf(false) }

    val routineCount = remember(items) { AddWorkoutPlans.routineCount(items) }
    val showSearch = routineCount > AddWorkoutPlans.SEARCH_MIN_ROUTINES
    val activeQuery = if (showSearch) query.trim() else ""
    val groups = remember(items, activeQuery) { AddWorkoutPlans.group(items, activeQuery) }
    // A search shows what it found in the archive without making the user open it first
    val archivedVisible = archivedOpen || activeQuery.isNotEmpty()

    val listState = rememberLazyListState()
    // The search stays pinned under the empty-workout row: typing brings the results up under it
    val searchIndex = 1
    LaunchedEffect(activeQuery) {
        if (activeQuery.isNotEmpty()) listState.scrollToItem(searchIndex)
    }

    LazyColumn(Modifier.fillMaxWidth(), listState, contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp)) {
        item(key = "empty-workout") { EmptyWorkoutRow(colors, onEmptyWorkoutClick) }

        if (showSearch) stickyHeader(key = "search") {
            val pinned by remember { derivedStateOf { listState.firstVisibleItemIndex >= searchIndex } }
            Box(Modifier.fillMaxWidth().background(if (pinned || !colors.frosted) colors.sheet else Color.Transparent).padding(top = 12.dp, bottom = 4.dp)) {
                SheetSearchField(query, { query = it }, stringResource(Res.string.search_routines), colors)
            }
        }

        when {
            routineCount == 0 -> item(key = "none") { EmptyMessage(stringResource(Res.string.no_active_routines_message), colors) }
            groups.isEmpty -> item(key = "no-results") { EmptyMessage(stringResource(Res.string.no_results_filters), colors) }
            else -> {
                if (groups.active.isNotEmpty() || activeQuery.isEmpty()) {
                    item(key = "active-header") { SectionHeader(stringResource(Res.string.active_routines), groups.active.size, colors) }
                    if (groups.active.isEmpty()) item(key = "active-empty") { EmptyMessage(stringResource(Res.string.no_active_routines), colors) }
                    pageGroup(groups.active, { "active-${it.plan.id}" }, colors, inset = 76.dp, body = colors.rowBackground) { item ->
                        PlanRow(item, archived = false, colors) { onPlanSelected(item.plan.id) }
                    }
                }
                if (groups.archived.isNotEmpty()) {
                    item(key = "archived-header") {
                        SectionHeader(
                            stringResource(Res.string.archived_routines_header), groups.archived.size, colors,
                            // While a search is on, the section is open and there is nothing to toggle
                            expanded = if (activeQuery.isEmpty()) archivedVisible else null,
                            onToggle = { archivedOpen = !archivedOpen }
                        )
                    }
                    if (archivedVisible) pageGroup(groups.archived, { "archived-${it.plan.id}" }, colors, inset = 76.dp, body = colors.rowBackground) { item ->
                        PlanRow(item, archived = true, colors) { onPlanSelected(item.plan.id) }
                    }
                }
            }
        }
    }
}

/** An empty workout to fill in by hand: an action, so it looks different from the routines listed under it. */
@Composable
private fun EmptyWorkoutRow(colors: RedesignColors, onClick: () -> Unit) = Row(
    Modifier.fillMaxWidth().redesignButton(RoundedCornerShape(28.dp), colors.track, onClick = onClick).padding(12.dp),
    horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically
) {
    PlanTile(colors.action) { Icon(Icons.Rounded.Add, contentDescription = null, tint = colors.onAction, modifier = Modifier.size(24.dp)) }
    Column(Modifier.weight(1f)) {
        Text(stringResource(Res.string.add_empty_workout), fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold, color = colors.on)
        Text(stringResource(Res.string.custom_workout), fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, color = colors.onVariant)
    }
}

@Composable
private fun PlanTile(body: Color, content: @Composable () -> Unit) =
    Box(Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(body), contentAlignment = Alignment.Center) { content() }

/**
 * Caption of a group of routines with how many there are. With [expanded] set it is a button that opens and
 * closes the group (a chevron says which); without it, it is just a label.
 */
@Composable
private fun SectionHeader(label: String, count: Int, colors: RedesignColors, expanded: Boolean? = null, onToggle: () -> Unit = {}) {
    val chevron by animateFloatAsState(if (expanded == true) 180f else 0f, tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth), label = "archive_chevron")
    val toggleLabel = stringResource(if (expanded == true) Res.string.hide_archived_routines else Res.string.show_archived_routines)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .then(if (expanded != null) Modifier.redesignPress(onClickLabel = toggleLabel, role = Role.Button, onClick = onToggle) else Modifier)
            .padding(start = 4.dp, end = 4.dp, top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = if (colors.material) colors.accent else colors.onVariant
        )
        SmallBadge("$count", colors)
        if (expanded != null) {
            Spacer(Modifier.weight(1f))
            Icon(Icons.Rounded.ExpandMore, contentDescription = null, tint = colors.onVariant, modifier = Modifier.size(24.dp).graphicsLayer { rotationZ = chevron })
        }
    }
}

@Composable
private fun PlanRow(item: AddWorkoutPlan, archived: Boolean, colors: RedesignColors, onClick: () -> Unit) = Row(
    Modifier.fillMaxWidth().redesignPress(role = Role.Button, onClick = onClick).padding(12.dp),
    horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically
) {
    val planImage = LocalPlanImage.current
    val imageUri = item.plan.imageUri
    PlanTile(if (archived) colors.track else colors.tile) {
        if (imageUri != null && planImage != null) planImage(imageUri, Modifier.fillMaxSize())
        else Icon(
            if (archived) Icons.Rounded.Archive else Icons.Rounded.FitnessCenter, contentDescription = null,
            tint = if (archived) colors.onVariant else colors.onTile, modifier = Modifier.size(22.dp)
        )
    }
    Column(Modifier.weight(1f)) {
        Text(
            item.plan.nome, fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold, color = colors.on, maxLines = 1, overflow = TextOverflow.Ellipsis
        )
        val details = planDetails(item)
        if (details.isNotEmpty()) Text(
            details, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, color = colors.onVariant, maxLines = 1, overflow = TextOverflow.Ellipsis
        )
        item.lastDone?.let {
            Text(
                stringResource(Res.string.add_workout_last_done, DateFormatter.formatShort(it)), fontSize = 13.sp, lineHeight = 17.sp,
                fontWeight = FontWeight.SemiBold, color = if (archived) colors.onVariant else colors.on
            )
        }
    }
}

/** "5 exercises · Legs, Arms": what the routine holds, empty when nothing is known about it. */
@Composable
private fun planDetails(item: AddWorkoutPlan): String {
    val count = item.summary?.exerciseCount ?: return ""
    val parts = buildList {
        add(pluralStringResource(Res.plurals.add_workout_exercise_count, count, count))
        if (item.muscleLabels.isNotEmpty()) add(item.muscleLabels.joinToString(", "))
    }
    return parts.joinToString(" · ")
}

@Composable
private fun EmptyMessage(text: String, colors: RedesignColors) = Text(
    text, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, color = colors.onVariant, modifier = Modifier.padding(horizontal = 4.dp, vertical = 12.dp)
)
