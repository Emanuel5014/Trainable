package com.emanuel5014.trainable.ui.screens.history

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.foundation.BorderStroke
import com.emanuel5014.trainable.ui.redesign.redesignButton
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.local.entity.RoutineGroupEntity
import com.emanuel5014.trainable.data.local.entity.WorkoutPlanEntity
import com.emanuel5014.trainable.data.local.entity.isArchived
import com.emanuel5014.trainable.data.local.relation.TagWithUsage
import com.emanuel5014.trainable.domain.journal.JournalFilters
import com.emanuel5014.trainable.domain.journal.RatingBucket
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.active_routines
import com.emanuel5014.trainable.sharedui.resources.archived_routines_header
import com.emanuel5014.trainable.sharedui.resources.clear_date
import com.emanuel5014.trainable.sharedui.resources.csv_export_title
import com.emanuel5014.trainable.sharedui.resources.filters
import com.emanuel5014.trainable.sharedui.resources.history_filter_any_time
import com.emanuel5014.trainable.sharedui.resources.history_filter_count
import com.emanuel5014.trainable.sharedui.resources.history_filter_custom_range
import com.emanuel5014.trainable.sharedui.resources.history_filter_journal
import com.emanuel5014.trainable.sharedui.resources.history_filter_last_30_days
import com.emanuel5014.trainable.sharedui.resources.history_filter_next_year
import com.emanuel5014.trainable.sharedui.resources.history_filter_none_shown
import com.emanuel5014.trainable.sharedui.resources.history_filter_period
import com.emanuel5014.trainable.sharedui.resources.history_filter_previous_year
import com.emanuel5014.trainable.sharedui.resources.history_filter_reset
import com.emanuel5014.trainable.sharedui.resources.history_filter_routine
import com.emanuel5014.trainable.sharedui.resources.history_filter_show
import com.emanuel5014.trainable.sharedui.resources.history_filter_this_year
import com.emanuel5014.trainable.sharedui.resources.history_filter_whole_group
import com.emanuel5014.trainable.sharedui.resources.journal_bucket_high
import com.emanuel5014.trainable.sharedui.resources.journal_bucket_low
import com.emanuel5014.trainable.sharedui.resources.journal_bucket_mid
import com.emanuel5014.trainable.sharedui.resources.journal_filter_rating
import com.emanuel5014.trainable.sharedui.resources.journal_filter_with_note
import com.emanuel5014.trainable.sharedui.resources.journal_match_all
import com.emanuel5014.trainable.sharedui.resources.journal_match_any
import com.emanuel5014.trainable.sharedui.resources.journal_not_rated
import com.emanuel5014.trainable.sharedui.resources.journal_tags
import com.emanuel5014.trainable.sharedui.resources.no_results_filters
import com.emanuel5014.trainable.sharedui.resources.no_routine
import com.emanuel5014.trainable.sharedui.resources.routine_group_none
import com.emanuel5014.trainable.sharedui.resources.routine_group_routines
import com.emanuel5014.trainable.sharedui.resources.search_routines
import com.emanuel5014.trainable.ui.components.GymInputField
import com.emanuel5014.trainable.ui.components.journal.TagChip
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetLabel
import com.emanuel5014.trainable.ui.redesign.SheetRoundButton
import com.emanuel5014.trainable.ui.redesign.SheetTitle
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.screens.routines.GroupSwatch
import com.emanuel5014.trainable.ui.screens.routines.formatMonthRange
import com.emanuel5014.trainable.ui.screens.routines.routineGroupColors
import com.emanuel5014.trainable.ui.theme.Error
import com.emanuel5014.trainable.ui.theme.OnSurface
import com.emanuel5014.trainable.ui.theme.OnSurfaceVariant
import com.emanuel5014.trainable.ui.theme.Primary
import com.emanuel5014.trainable.ui.theme.SurfaceContainerHighest
import com.emanuel5014.trainable.ui.util.DateFormatter
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** From this many routines the picker gets a search field; below it the folded groups keep the list short. */
private const val SEARCH_MIN_ROUTINES = 20

/**
 * The history's filters on one page, in three parts: the routine (a whole group or one routine of it, or the workouts of
 * no routine), the period (a shortcut, a month of any year or a range from the calendar) and, with the journal on, tags,
 * rating and note. Every change applies at once; each choice shows how many workouts it leaves, and the button at the
 * bottom how many the list shows.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HistoryFilterBottomSheet(
    filters: HistoryFilters,
    counts: HistoryFilterCounts,
    availablePlans: List<WorkoutPlanEntity>,
    routineGroups: List<RoutineGroupEntity>,
    hasUnassignedSessions: Boolean,
    onFiltersChanged: (HistoryFilters) -> Unit,
    onCustomRangeClick: () -> Unit,
    onDismiss: () -> Unit,
    /** The workout journal is on: the tag, rating and note filters show. */
    journalEnabled: Boolean = false,
    ratingEnabled: Boolean = true,
    availableTags: List<TagWithUsage> = emptyList(),
    /** Saves the workouts the filters show as a CSV; null leaves the button out. */
    onExportCsv: (() -> Unit)? = null,
    /** A CSV is being written: the button waits. */
    exportingCsv: Boolean = false
) {
    val colors = rememberRedesignColors()
    RedesignSheet(
        colors = colors,
        onDismiss = onDismiss,
        header = {
            FilterHeader(
                shown = counts.shown,
                total = counts.total,
                canReset = filters.isActive(journalEnabled),
                colors = colors,
                onReset = { onFiltersChanged(HistoryFilters()) }
            )
        },
        footer = { close ->
            if (onExportCsv != null) {
                // Saves what the list shows, so it waits while the filters leave nothing
                SheetRoundButton(
                    Icons.Rounded.FileDownload, stringResource(Res.string.csv_export_title), colors,
                    enabled = counts.shown > 0, busy = exportingCsv, polygon = MaterialShapes.Cookie4Sided, onClick = onExportCsv
                )
            }
            SheetButton(
                label = if (counts.shown == 0) stringResource(Res.string.history_filter_none_shown)
                else pluralStringResource(Res.plurals.history_filter_show, counts.shown, counts.shown),
                colors = colors,
                modifier = Modifier.weight(1f),
                main = true,
                onClick = close
            )
        },
        spacing = 0.dp
    ) {
        RoutineSection(
            filters = filters,
            counts = counts,
            availablePlans = availablePlans,
            routineGroups = routineGroups,
            hasUnassignedSessions = hasUnassignedSessions,
            onFiltersChanged = onFiltersChanged
        )
        PeriodSection(
            filters = filters,
            counts = counts,
            onFiltersChanged = onFiltersChanged,
            onCustomRangeClick = onCustomRangeClick
        )
        if (journalEnabled) {
            JournalSection(
                journalFilters = filters.journal,
                ratingEnabled = ratingEnabled,
                availableTags = availableTags,
                onJournalFiltersChanged = { onFiltersChanged(filters.copy(journal = it)) }
            )
        }
    }
}

@Composable
private fun RowScope.FilterHeader(shown: Int, total: Int, canReset: Boolean, colors: RedesignColors, onReset: () -> Unit) {
    Column(modifier = Modifier.weight(1f)) {
        SheetTitle(stringResource(Res.string.filters), colors)
        Text(
            text = pluralStringResource(Res.plurals.history_filter_count, total, shown, total),
            fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
        )
    }
    if (canReset) {
        Box(
            modifier = Modifier
                .height(Redesign.TopControl)
                .clip(CircleShape)
                .redesignPress(role = Role.Button, onClick = onReset)
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(stringResource(Res.string.history_filter_reset), fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.ExtraBold, color = Error)
        }
    }
}

@Composable
internal fun SectionLabel(text: String) =
    SheetLabel(text, rememberRedesignColors(), Modifier.padding(top = 20.dp, bottom = 10.dp))

/** Corners of a row in a joined list: round at its ends, tight where rows touch. */
internal fun joinedShape(index: Int, count: Int): RoundedCornerShape {
    val top = if (index == 0) 24.dp else 8.dp
    val bottom = if (index == count - 1) 24.dp else 8.dp
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

// --- Routine -----------------------------------------------------------------------------------------------------

/**
 * What the routine picker has picked and how a tap changes it: one routine, one group or "no routine" in the history's
 * filters, any mix of them in the CSV export.
 */
internal interface RoutinePickerChoice {
    fun groupPicked(groupId: Int): Boolean
    fun routinePicked(planId: Int): Boolean
    val noRoutinePicked: Boolean
    fun toggleGroup(groupId: Int)
    fun toggleRoutine(planId: Int)
    fun toggleNoRoutine()
}

/** The history filters' choice: one routine, one group or "no routine", and picking one drops the others. */
private class SingleRoutineChoice(
    private val filters: HistoryFilters,
    private val onFiltersChanged: (HistoryFilters) -> Unit
) : RoutinePickerChoice {
    override fun groupPicked(groupId: Int) = filters.groupId == groupId
    override fun routinePicked(planId: Int) = filters.planId == planId
    override val noRoutinePicked get() = filters.planId == NO_ROUTINE_PLAN_ID
    override fun toggleGroup(groupId: Int) =
        onFiltersChanged(filters.anyRoutine().copy(groupId = if (groupPicked(groupId)) null else groupId))
    override fun toggleRoutine(planId: Int) =
        onFiltersChanged(filters.anyRoutine().copy(planId = if (routinePicked(planId)) null else planId))
    override fun toggleNoRoutine() =
        onFiltersChanged(filters.anyRoutine().copy(planId = if (noRoutinePicked) null else NO_ROUTINE_PLAN_ID))
}

/** One row of the routine list: a block's head, its open content, or "no routine". */
private sealed interface RoutineRow {
    data class Head(val block: RoutinePickerBlock, val open: Boolean) : RoutineRow
    data class Content(val block: RoutinePickerBlock, val routines: List<RoutinePickerItem>) : RoutineRow
    data object NoRoutine : RoutineRow
}

@Composable
private fun RoutineSection(
    filters: HistoryFilters,
    counts: HistoryFilterCounts,
    availablePlans: List<WorkoutPlanEntity>,
    routineGroups: List<RoutineGroupEntity>,
    hasUnassignedSessions: Boolean,
    onFiltersChanged: (HistoryFilters) -> Unit
) {
    val blocks = remember(availablePlans, routineGroups, counts) { routinePickerBlocks(availablePlans, routineGroups, counts) }
    val choice = SingleRoutineChoice(filters, onFiltersChanged)
    RoutinePickerSection(
        title = stringResource(Res.string.history_filter_routine),
        blocks = blocks,
        noRoutineWorkouts = if (hasUnassignedSessions || choice.noRoutinePicked) counts.noRoutine else null,
        choice = choice
    )
}

/**
 * The routines in blocks (the groups and the routines in none, or the active and the archived ones), each block folded
 * or open, with a search field from [SEARCH_MIN_ROUTINES] routines; [noRoutineWorkouts] null leaves "no routine" out.
 * [lead] goes between the title and the blocks.
 */
@Composable
internal fun RoutinePickerSection(
    title: String,
    blocks: List<RoutinePickerBlock>,
    noRoutineWorkouts: Int?,
    choice: RoutinePickerChoice,
    lead: (@Composable () -> Unit)? = null
) {
    var query by remember { mutableStateOf("") }
    // Blocks the lifter opened or closed; the others follow [RoutinePickerBlock.openByDefault] and the selection
    val toggled = remember { mutableStateMapOf<String, Boolean>() }
    val noRoutineLabel = stringResource(Res.string.no_routine)
    val routineCount = blocks.sumOf { it.routines.size }
    if (routineCount == 0 && noRoutineWorkouts == null) return
    val search = if (routineCount >= SEARCH_MIN_ROUTINES) query.trim() else ""

    val rows = buildList {
        blocks.forEach { block ->
            val routines = if (search.isEmpty()) block.routines else block.routines.filter { it.plan.nome.contains(search, ignoreCase = true) }
            if (routines.isEmpty()) return@forEach
            val holdsSelection = block.routines.any { choice.routinePicked(it.plan.id) } || (block.group != null && choice.groupPicked(block.group.id))
            val open = search.isNotEmpty() || (toggled[block.key] ?: (block.openByDefault || holdsSelection))
            add(RoutineRow.Head(block, open))
            if (open) add(RoutineRow.Content(block, routines))
        }
        if (noRoutineWorkouts != null && noRoutineLabel.contains(search, ignoreCase = true)) add(RoutineRow.NoRoutine)
    }

    Column {
        SectionLabel(title)
        lead?.invoke()
        if (routineCount >= SEARCH_MIN_ROUTINES) {
            GymInputField(
                value = query,
                onValueChange = { query = it },
                label = stringResource(Res.string.search_routines),
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = OnSurfaceVariant, modifier = Modifier.size(20.dp)) },
                trailingIcon = if (query.isNotEmpty()) {
                    {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = null, tint = OnSurfaceVariant, modifier = Modifier.size(18.dp))
                        }
                    }
                } else null,
                containerColor = rememberRedesignColors().track,
                modifier = Modifier.padding(bottom = 10.dp)
            )
        }
        if (rows.isEmpty()) {
            Text(
                text = stringResource(Res.string.no_results_filters),
                style = MaterialTheme.typography.bodyMedium,
                color = OnSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp)
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            rows.forEachIndexed { index, row ->
                val shape = joinedShape(index, rows.size)
                when (row) {
                    is RoutineRow.Head -> key(row.block.key) {
                        RoutineBlockHead(
                            block = row.block,
                            open = row.open,
                            choice = choice,
                            shape = shape,
                            onToggle = { toggled[row.block.key] = !row.open }
                        )
                    }
                    is RoutineRow.Content -> key(row.block.key + "-content") {
                        RoutineBlockContent(
                            block = row.block,
                            routines = row.routines,
                            choice = choice,
                            shape = shape
                        )
                    }
                    RoutineRow.NoRoutine -> key("no-routine") {
                        NoRoutineRow(
                            label = noRoutineLabel,
                            workouts = noRoutineWorkouts ?: 0,
                            selected = choice.noRoutinePicked,
                            shape = shape,
                            onClick = choice::toggleNoRoutine
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RoutineBlockHead(
    block: RoutinePickerBlock,
    open: Boolean,
    choice: RoutinePickerChoice,
    shape: RoundedCornerShape,
    onToggle: () -> Unit
) {
    val colors = rememberRedesignColors()
    val monthNames = remember { MonthCalendar.shortMonthNames() }
    val title = when (block.kind) {
        RoutineBlockKind.Group -> block.group?.name.orEmpty()
        RoutineBlockKind.Active -> stringResource(Res.string.active_routines)
        RoutineBlockKind.Archived -> stringResource(Res.string.archived_routines_header)
        RoutineBlockKind.Loose -> stringResource(Res.string.routine_group_none)
    }
    // What is picked inside the block, in the accent colour; otherwise how many routines and when they were used
    val picked = when {
        block.group != null && choice.groupPicked(block.group.id) -> stringResource(Res.string.history_filter_whole_group)
        else -> block.routines.filter { choice.routinePicked(it.plan.id) }.map { routineLabel(it, monthNames) }
            .takeIf { it.isNotEmpty() }?.joinToString(", ")
    }
    val summary = listOfNotNull(
        pluralStringResource(Res.plurals.routine_group_routines, block.routines.size, block.routines.size),
        block.period?.let { formatMonthRange(it.first, it.second, monthNames) }
    ).joinToString(" · ")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .redesignButton(shape, colors.rowBackground, onClick = onToggle)
            .heightIn(min = 64.dp)
            .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        when (block.kind) {
            RoutineBlockKind.Group -> GroupSwatch(block.group?.let { routineGroupColors(it).first }, size = 18)
            RoutineBlockKind.Loose -> GroupSwatch(null, size = 18)
            RoutineBlockKind.Active -> Icon(Icons.Rounded.FitnessCenter, contentDescription = null, tint = OnSurfaceVariant, modifier = Modifier.size(20.dp))
            RoutineBlockKind.Archived -> Icon(Icons.Rounded.Archive, contentDescription = null, tint = OnSurfaceVariant, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (block.kind == RoutineBlockKind.Loose) OnSurfaceVariant else OnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (block.kind == RoutineBlockKind.Group && block.archived) {
                    Icon(Icons.Rounded.Archive, contentDescription = null, tint = OnSurfaceVariant, modifier = Modifier.size(16.dp))
                }
            }
            Text(
                text = picked ?: summary,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (picked != null) FontWeight.Bold else FontWeight.Normal,
                color = if (picked != null) Primary else OnSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = block.workouts.toString(),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = OnSurfaceVariant
        )
        Icon(
            if (open) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
            contentDescription = null,
            tint = OnSurfaceVariant
        )
    }
}

/** The name of a routine, with its months when another routine of the block has the same name. */
private fun routineLabel(item: RoutinePickerItem, monthNames: List<String>): String {
    val period = item.period
    return if (item.showPeriod && period != null) "${item.plan.nome} · ${formatMonthRange(period.first, period.second, monthNames)}"
    else item.plan.nome
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoutineBlockContent(
    block: RoutinePickerBlock,
    routines: List<RoutinePickerItem>,
    choice: RoutinePickerChoice,
    shape: RoundedCornerShape
) {
    val monthNames = remember { MonthCalendar.shortMonthNames() }
    // No chip moves when one is picked: the counts are of the routines, not of the list
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(rememberRedesignColors().rowBackground)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val group = block.group
        if (group != null) {
            FilterOptionChip(
                label = stringResource(Res.string.history_filter_whole_group),
                count = block.workouts,
                selected = choice.groupPicked(group.id),
                onClick = { choice.toggleGroup(group.id) }
            )
        }
        routines.forEach { item ->
            key(item.plan.id) {
                FilterOptionChip(
                    label = routineLabel(item, monthNames),
                    count = item.workouts,
                    selected = choice.routinePicked(item.plan.id),
                    // A whole archived block needs no mark on each routine
                    leadingIcon = if (item.plan.isArchived && !block.archived) Icons.Rounded.Archive else null,
                    onClick = { choice.toggleRoutine(item.plan.id) }
                )
            }
        }
    }
}

@Composable
private fun NoRoutineRow(label: String, workouts: Int, selected: Boolean, shape: RoundedCornerShape, onClick: () -> Unit) {
    val colors = rememberRedesignColors()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .redesignButton(shape, if (selected) colors.accent.copy(alpha = 0.14f) else colors.rowBackground, role = Role.Checkbox, onClick = onClick)
            .semantics { this.selected = selected }
            .heightIn(min = 56.dp)
            .padding(start = 16.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(Icons.Rounded.LinkOff, contentDescription = null, tint = if (selected) Primary else OnSurfaceVariant, modifier = Modifier.size(20.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (selected) Primary else OnSurface,
            modifier = Modifier.weight(1f)
        )
        if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = Primary, modifier = Modifier.size(20.dp))
        Text(text = workouts.toString(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = OnSurfaceVariant)
    }
}

// --- Period ------------------------------------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PeriodSection(
    filters: HistoryFilters,
    counts: HistoryFilterCounts,
    onFiltersChanged: (HistoryFilters) -> Unit,
    onCustomRangeClick: () -> Unit
) {
    val colors = rememberRedesignColors()
    val zone = remember { TimeZone.currentSystemDefault() }
    val today = remember { Clock.System.todayIn(zone) }
    val currentYear = today.year
    val firstYear = minOf(counts.firstYear ?: currentYear, currentYear)
    val start = filters.startDate
    val end = filters.endDate
    val startDate = start?.let { Instant.fromEpochMilliseconds(it).toLocalDateTime(zone).date }

    val last30 = remember(today) { lastDaysRange(30, today, zone) }
    val thisYear = remember(currentYear) { yearRange(currentYear, zone) }
    val pickedMonth = if (start != null && end != null && startDate != null &&
        MonthCalendar.isWholeMonth(start, end, startDate.month.ordinal, startDate.year)
    ) startDate.year to startDate.month.ordinal else null
    val isLast30 = start == last30.first && end == last30.second
    val isThisYear = start == thisYear.first && end == thisYear.second
    val isCustom = start != null && pickedMonth == null && !isLast30 && !isThisYear

    var shownYear by remember { mutableStateOf((pickedMonth?.first ?: startDate?.year ?: currentYear).coerceIn(firstYear, currentYear)) }
    val monthNames = remember { MonthCalendar.shortMonthNames() }

    fun pick(range: Pair<Long, Long>?, selected: Boolean) {
        onFiltersChanged(if (range == null || selected) filters.anyDate() else filters.copy(startDate = range.first, endDate = range.second))
    }

    Column {
        SectionLabel(stringResource(Res.string.history_filter_period))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterOptionChip(stringResource(Res.string.history_filter_any_time), null, start == null) { pick(null, false) }
            FilterOptionChip(stringResource(Res.string.history_filter_last_30_days), null, isLast30) { pick(last30, isLast30) }
            FilterOptionChip(stringResource(Res.string.history_filter_this_year), null, isThisYear) { pick(thisYear, isThisYear) }
        }

        // The year whose months the grid shows
        Row(
            modifier = Modifier
                .padding(top = 8.dp, bottom = 8.dp)
                .fillMaxWidth()
                .background(colors.rowBackground, RoundedCornerShape(28.dp))
                .padding(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            YearButton(Icons.Rounded.ChevronLeft, stringResource(Res.string.history_filter_previous_year), shownYear > firstYear, colors) { shownYear-- }
            Text(
                text = shownYear.toString(),
                fontSize = 22.sp,
                lineHeight = 28.sp,
                fontWeight = FontWeight.Medium,
                color = colors.on,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center
            )
            YearButton(Icons.Rounded.ChevronRight, stringResource(Res.string.history_filter_next_year), shownYear < currentYear, colors) { shownYear++ }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (rowStart in 0 until 12 step 4) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (month in rowStart until rowStart + 4) {
                        val selected = pickedMonth == (shownYear to month)
                        MonthCell(
                            name = monthNames.getOrElse(month) { (month + 1).toString() },
                            workouts = counts.byMonth[shownYear to month] ?: 0,
                            selected = selected,
                            modifier = Modifier.weight(1f),
                            onClick = { pick(MonthCalendar.monthRange(month, shownYear), selected) }
                        )
                    }
                }
            }
        }

        CustomRangeRow(
            range = if (isCustom && start != null && end != null) "${DateFormatter.formatShort(start)} – ${DateFormatter.formatShort(end)}" else null,
            onClick = onCustomRangeClick,
            onClear = { onFiltersChanged(filters.anyDate()) }
        )
    }
}

@Composable
private fun YearButton(icon: ImageVector, label: String, enabled: Boolean, colors: RedesignColors, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .alpha(if (enabled) 1f else 0.35f)
            .size(Redesign.TopControl)
            .redesignButton(CircleShape, colors.track, enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Icon(icon, contentDescription = label, tint = colors.on, modifier = Modifier.size(22.dp)) }
}

@Composable
private fun MonthCell(name: String, workouts: Int, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = rememberRedesignColors()
    // A month without workouts cannot be picked: it would only empty the list
    val enabled = workouts > 0 || selected
    val ink = if (selected) colors.onAction else colors.on
    Column(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.35f)
            .redesignButton(RoundedCornerShape(22.dp), if (selected) colors.action else colors.rowBackground, role = Role.Checkbox, enabled = enabled, onClick = onClick)
            .semantics { this.selected = selected }
            .heightIn(min = 64.dp)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
    ) {
        Text(name, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = ink, maxLines = 1)
        Text(
            text = if (workouts > 0) workouts.toString() else "–",
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) ink.copy(alpha = 0.8f) else colors.onVariant
        )
    }
}

@Composable
internal fun CustomRangeRow(range: String?, onClick: () -> Unit, onClear: () -> Unit) {
    val colors = rememberRedesignColors()
    val active = range != null
    Row(
        modifier = Modifier
            .padding(top = 8.dp)
            .fillMaxWidth()
            .redesignButton(RoundedCornerShape(28.dp), if (active) colors.accent.copy(alpha = 0.14f) else colors.rowBackground, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(start = 18.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = if (active) colors.accent else colors.onVariant, modifier = Modifier.size(22.dp))
        Text(
            text = range ?: stringResource(Res.string.history_filter_custom_range),
            fontSize = 15.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Bold,
            color = if (active) colors.accent else colors.on,
            modifier = Modifier.weight(1f)
        )
        if (active) {
            val clearLabel = stringResource(Res.string.clear_date)
            IconButton(onClick = onClear, modifier = Modifier.semantics { contentDescription = clearLabel }) {
                Icon(Icons.Rounded.Close, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
            }
        } else {
            Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = colors.onVariant)
            }
        }
    }
}

// --- Journal -----------------------------------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun JournalSection(
    journalFilters: JournalFilters,
    ratingEnabled: Boolean,
    availableTags: List<TagWithUsage>,
    onJournalFiltersChanged: (JournalFilters) -> Unit
) {
    Column {
        SectionLabel(stringResource(Res.string.history_filter_journal))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (availableTags.isNotEmpty()) {
                ChipGroup(label = stringResource(Res.string.journal_tags)) {
                    availableTags.forEach { tag ->
                        key(tag.id) {
                            TagChip(
                                name = tag.name,
                                colorIndex = tag.colorIndex,
                                customColor = tag.customColor,
                                selected = tag.id in journalFilters.tagIds,
                                onClick = {
                                    val ids = journalFilters.tagIds
                                    onJournalFiltersChanged(journalFilters.copy(tagIds = if (tag.id in ids) ids - tag.id else ids + tag.id))
                                }
                            )
                        }
                    }
                }
                // Several tags: a workout needs at least one of them, or all
                if (journalFilters.tagIds.size > 1) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        listOf(false to Res.string.journal_match_any, true to Res.string.journal_match_all)
                            .forEachIndexed { index, (matchAll, label) ->
                                SegmentedButton(
                                    selected = journalFilters.matchAllTags == matchAll,
                                    onClick = { onJournalFiltersChanged(journalFilters.copy(matchAllTags = matchAll)) },
                                    shape = SegmentedButtonDefaults.itemShape(index, 2),
                                    icon = {},
                                    colors = SegmentedButtonDefaults.colors(
                                        activeContainerColor = Primary.copy(alpha = 0.15f),
                                        activeContentColor = Primary,
                                        activeBorderColor = Primary.copy(alpha = 0.3f),
                                        inactiveContainerColor = Color.Transparent,
                                        inactiveContentColor = OnSurfaceVariant,
                                        inactiveBorderColor = SurfaceContainerHighest
                                    ),
                                    label = { Text(stringResource(label)) }
                                )
                            }
                    }
                }
            }
            // Rating buckets and "with a note" in one row: both narrow by what was written about the workout
            ChipGroup(label = if (ratingEnabled) stringResource(Res.string.journal_filter_rating) else null) {
                if (ratingEnabled) {
                    RatingBucket.entries.forEach { bucket ->
                        val selected = bucket in journalFilters.ratingBuckets
                        FilterOptionChip(
                            label = stringResource(
                                when (bucket) {
                                    RatingBucket.LOW -> Res.string.journal_bucket_low
                                    RatingBucket.MID -> Res.string.journal_bucket_mid
                                    RatingBucket.HIGH -> Res.string.journal_bucket_high
                                    RatingBucket.UNRATED -> Res.string.journal_not_rated
                                }
                            ),
                            count = null,
                            selected = selected
                        ) {
                            val buckets = journalFilters.ratingBuckets
                            onJournalFiltersChanged(journalFilters.copy(ratingBuckets = if (selected) buckets - bucket else buckets + bucket))
                        }
                    }
                }
                FilterOptionChip(
                    label = stringResource(Res.string.journal_filter_with_note),
                    count = null,
                    selected = journalFilters.onlyWithNote
                ) { onJournalFiltersChanged(journalFilters.copy(onlyWithNote = !journalFilters.onlyWithNote)) }
            }
        }
    }
}

/** A wrapping row of chips with an optional small caption above it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ChipGroup(label: String?, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = OnSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp)
            )
        }
        // No vertical spacing: each chip brings its own
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { content() }
    }
}

/**
 * A filter chip; [count] (how many workouts it leaves) follows the label in its own circle. Ritmo's are pills filled
 * with the accent when picked; Material's keep their outline and take the secondary container.
 */
@Composable
internal fun FilterOptionChip(
    label: String,
    count: Int?,
    selected: Boolean,
    leadingIcon: ImageVector? = null,
    onClick: () -> Unit
) {
    val colors = rememberRedesignColors()
    val shape = if (colors.material) RoundedCornerShape(8.dp) else CircleShape
    val body = when {
        !selected -> if (colors.material) Color.Transparent else colors.track
        colors.material -> colors.done
        else -> colors.action
    }
    val ink = when {
        !selected -> colors.on
        colors.material -> colors.onDone
        else -> colors.onAction
    }
    Row(
        modifier = Modifier
            // The room between two lines of chips, whatever row they wrap in
            .padding(vertical = 4.dp)
            .redesignButton(
                shape, body, border = if (colors.material && !selected) BorderStroke(1.dp, colors.separator) else null,
                role = Role.Checkbox, onClick = onClick
            )
            .semantics { this.selected = selected }
            .height(if (colors.material) 40.dp else Redesign.TopControl)
            .padding(start = 16.dp, end = if (count != null) 10.dp else 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val icon = if (selected) Icons.Rounded.Check else leadingIcon
        if (icon != null) Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(18.dp))
        Text(
            label, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight(650), color = ink,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false)
        )
        if (count != null) {
            Box(
                modifier = Modifier.height(24.dp).widthIn(min = 24.dp).background(ink.copy(alpha = 0.12f), CircleShape).padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center
            ) { Text(count.toString(), fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = ink, maxLines = 1) }
        }
    }
}
