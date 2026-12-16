package com.emanuel5014.trainable.ui.screens.history

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.local.entity.CardioExerciseLogs
import com.emanuel5014.trainable.data.local.entity.ExerciseEntity
import com.emanuel5014.trainable.data.local.entity.SessionPrescriptionEditEntity
import com.emanuel5014.trainable.data.local.entity.isArchived
import com.emanuel5014.trainable.data.local.relation.SessionWithDetails
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.cancel
import com.emanuel5014.trainable.sharedui.resources.compare_exercises
import com.emanuel5014.trainable.sharedui.resources.deload_sheet_desc
import com.emanuel5014.trainable.sharedui.resources.deload_workout
import com.emanuel5014.trainable.sharedui.resources.distance
import com.emanuel5014.trainable.sharedui.resources.edit
import com.emanuel5014.trainable.sharedui.resources.exercise_history_pr
import com.emanuel5014.trainable.sharedui.resources.exercise_history_show_sets
import com.emanuel5014.trainable.sharedui.resources.history_hide_sets
import com.emanuel5014.trainable.sharedui.resources.history_save_as_routine
import com.emanuel5014.trainable.sharedui.resources.history_volume_vs
import com.emanuel5014.trainable.sharedui.resources.no_exercises_in_session_detail
import com.emanuel5014.trainable.sharedui.resources.physical_check_compare_cd
import com.emanuel5014.trainable.sharedui.resources.quick_repeat_workout
import com.emanuel5014.trainable.sharedui.resources.routine_archived_badge
import com.emanuel5014.trainable.sharedui.resources.set_number
import com.emanuel5014.trainable.sharedui.resources.sets
import com.emanuel5014.trainable.sharedui.resources.share
import com.emanuel5014.trainable.sharedui.resources.share_duration
import com.emanuel5014.trainable.sharedui.resources.volume
import com.emanuel5014.trainable.sharedui.resources.week_short
import com.emanuel5014.trainable.sharedui.resources.widget_record
import com.emanuel5014.trainable.ui.components.DeletedExercisePill
import com.emanuel5014.trainable.ui.components.LocalAdvancedProgramming
import com.emanuel5014.trainable.ui.components.LocalPrescriptionText
import com.emanuel5014.trainable.ui.components.LocalRpeSettings
import com.emanuel5014.trainable.ui.components.PrescriptionPill
import com.emanuel5014.trainable.ui.components.ProgramEditHistoryDialog
import com.emanuel5014.trainable.ui.components.ProgramEditPill
import com.emanuel5014.trainable.ui.components.RestoreExerciseDialog
import com.emanuel5014.trainable.ui.components.SetLogBadges
import com.emanuel5014.trainable.ui.components.cardioSetValueText
import com.emanuel5014.trainable.ui.components.deload.DeloadBadge
import com.emanuel5014.trainable.ui.components.distanceLocalText
import com.emanuel5014.trainable.ui.components.journal.JournalDetail
import com.emanuel5014.trainable.ui.components.setValueText
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetLabel
import com.emanuel5014.trainable.ui.redesign.SheetRoundButton
import com.emanuel5014.trainable.ui.redesign.SheetTitle
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.screens.settings.SettingsSwitch
import com.emanuel5014.trainable.ui.theme.OnSurface
import com.emanuel5014.trainable.ui.theme.OnSurfaceVariant
import com.emanuel5014.trainable.ui.theme.Primary
import com.emanuel5014.trainable.ui.theme.SurfaceContainerHighest
import com.emanuel5014.trainable.ui.util.clockTime
import com.emanuel5014.trainable.ui.util.fullDate
import com.emanuel5014.trainable.ui.util.shortMonthName
import com.emanuel5014.trainable.ui.util.uppercaseUi
import kotlin.math.roundToInt
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource

/**
 * The opened workout: its day, the numbers, every exercise (a tap shows its sets) and what can be done with it. The
 * heart rate, the journal and the deload switch come after the exercises.
 */
@Composable
internal fun WorkoutDetailSheet(
    sessionDetails: SessionWithDetails,
    planName: String,
    languageCode: String,
    exercises: Map<Int, ExerciseEntity>,
    weightUnit: String,
    colors: RedesignColors,
    /** The exercises that set a record in this workout. */
    records: Set<Int>,
    /** The workout of the same routine before this one, to say how the volume moved; null when there is none. */
    previous: SessionWithDetails?,
    showJournal: Boolean,
    onShare: (() -> Unit)?,
    onEdit: () -> Unit,
    /** Puts this workout beside another one; null leaves the button out. */
    onCompare: (() -> Unit)?,
    /** Does this workout again; null for one still running. */
    onRepeat: (() -> Unit)?,
    onEditJournal: () -> Unit,
    onTagClick: (Int) -> Unit,
    onRestoreExercise: (Int) -> Unit,
    onDismiss: () -> Unit,
    /** The heart-rate card; it draws nothing when there is nothing to say. */
    heartSection: (@Composable () -> Unit)? = null,
    /** Saves the workout as a routine; null when it already belongs to one (only quick workouts offer it). */
    onSaveAsRoutine: (() -> Unit)? = null,
    /** Marks the workout as a deload or back; null hides the switch (a workout still running). */
    onSetDeload: ((Boolean) -> Unit)? = null
) {
    val session = sessionDetails.session
    val summary = remember(sessionDetails) { historyRowSummary(sessionDetails) }
    val workout = remember(sessionDetails) { historyWorkoutItems(sessionDetails) }
    // What leaves the sheet happens once it has slid away
    var afterClose by remember { mutableStateOf<(() -> Unit)?>(null) }
    val footer: (@Composable RowScope.(close: () -> Unit) -> Unit)? = if (onRepeat == null && onShare == null) null else { close ->
        if (onRepeat != null) {
            SheetButton(
                stringResource(Res.string.quick_repeat_workout), colors, Modifier.weight(1f), icon = Icons.Rounded.Replay, main = true
            ) { afterClose = onRepeat; close() }
        }
        if (onShare != null) {
            if (onRepeat != null) SheetRoundButton(Icons.Rounded.Share, stringResource(Res.string.share), colors) { afterClose = onShare; close() }
            else SheetButton(stringResource(Res.string.share), colors, Modifier.weight(1f), icon = Icons.Rounded.Share, main = true) { afterClose = onShare; close() }
        }
    }

    RedesignSheet(
        colors = colors,
        onDismiss = {
            onDismiss()
            afterClose?.invoke()
        },
        header = { WorkoutSheetHeader(sessionDetails, planName, languageCode, summary.isCardioOnly, colors) },
        footer = footer,
        spacing = 16.dp
    ) { close ->
        fun leave(then: () -> Unit) {
            afterClose = then
            close()
        }
        WorkoutPills(sessionDetails)

        val durationLabel = stringResource(Res.string.share_duration)
        val distanceLabel = stringResource(Res.string.distance)
        val volumeLabel = stringResource(Res.string.volume)
        val setsLabel = stringResource(Res.string.sets)
        val recordLabel = stringResource(Res.string.widget_record)
        val recordUnit = stringResource(Res.string.exercise_history_pr)
        val distance = distanceLocalText(summary.cardioKm)
        val tiles = buildList {
            summary.durationMs?.let { add(StatTile(durationLabel, formatSessionDuration(it), "")) }
            if (summary.isCardioOnly) {
                if (summary.cardioKm > 0f) add(StatTile.of(distanceLabel, distance))
            } else {
                if (summary.volumeKg > 0f) add(StatTile.of(volumeLabel, formatVolume(summary.volumeKg, weightUnit)))
                if (summary.sets > 0) add(StatTile(setsLabel, summary.sets.toString(), ""))
                if (session.isFinished && !session.isDeload) add(StatTile(recordLabel, records.size.toString(), recordUnit))
            }
        }
        if (tiles.isNotEmpty()) WorkoutStatTiles(tiles, colors)

        val lines = workoutExerciseLines(workout, exercises, languageCode, weightUnit)
        if (lines.isEmpty()) {
            Text(
                text = stringResource(Res.string.no_exercises_in_session_detail),
                fontSize = 14.sp, lineHeight = 20.sp, color = colors.onVariant, modifier = Modifier.padding(horizontal = 6.dp)
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SheetLabel(
                    stringResource(Res.string.compare_exercises), colors, Modifier.padding(bottom = 2.dp),
                    trailing = volumeChange(sessionDetails, previous)?.let { (percent, since) ->
                        {
                            Text(
                                text = stringResource(Res.string.history_volume_vs, (if (percent > 0) "+" else "") + "$percent%", since),
                                fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold,
                                color = if (percent > 0) colors.accent else colors.onVariant,
                                maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                )
                // The same exercise done twice sets its record once: the pill goes on its first row
                val marked = mutableSetOf<Int>()
                lines.forEachIndexed { index, line ->
                    ExerciseLineCard(
                        number = index + 1,
                        line = line,
                        record = line.exerciseId != null && line.run != null && line.exerciseId in records && marked.add(line.exerciseId),
                        colors = colors,
                        isDeleted = line.run?.exercise?.isDeleted ?: (line.cardio?.first?.exerciseId?.let { exercises[it]?.isDeleted } == true),
                        onRestoreExercise = onRestoreExercise,
                        programEdits = line.run?.let { sessionDetails.prescriptionEdits.forExerciseOf(it, workout.runs) }.orEmpty(),
                        weightUnit = weightUnit
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SheetButton(stringResource(Res.string.edit), colors, Modifier.weight(1f), icon = Icons.Rounded.Edit) { leave(onEdit) }
            if (onCompare != null) {
                SheetButton(
                    stringResource(Res.string.physical_check_compare_cd), colors, Modifier.weight(1f), icon = Icons.AutoMirrored.Rounded.CompareArrows
                ) { leave(onCompare) }
            }
        }
        if (onSaveAsRoutine != null) {
            SheetButton(
                stringResource(Res.string.history_save_as_routine), colors, Modifier.fillMaxWidth(), icon = Icons.Rounded.LibraryAdd
            ) { leave(onSaveAsRoutine) }
        }

        heartSection?.invoke()
        if (showJournal) {
            JournalDetail(
                rating = session.rating,
                tags = sessionDetails.tags,
                note = session.journalNote,
                onTagClick = { tagId -> leave { onTagClick(tagId) } },
                onEdit = onEditJournal,
                shape = RowShape,
                containerColor = colors.rowBackground
            )
        }
        if (onSetDeload != null) DeloadSwitchCard(checked = session.isDeload, colors = colors, onCheckedChange = onSetDeload)
    }
}

private val RowShape = RoundedCornerShape(28.dp)

/** How much the volume moved from [previous], in whole percent, and its day; null when there is nothing to compare. */
@Composable
private fun volumeChange(details: SessionWithDetails, previous: SessionWithDetails?): Pair<Int, String>? {
    if (previous == null || details.session.isDeload || previous.session.isDeload) return null
    val percent = remember(details, previous) {
        val now = historyRowSummary(details).volumeKg
        val before = historyRowSummary(previous).volumeKg
        if (now <= 0f || before <= 0f) null else ((now / before - 1f) * 100f).roundToInt()
    } ?: return null
    val date = Instant.fromEpochMilliseconds(previous.session.timestamp).toLocalDateTime(TimeZone.currentSystemDefault())
    return percent to "${date.day} ${shortMonthName(date.month.number)}"
}

/** A tile with what kind of workout it was, the day and the time, and the name. */
@Composable
private fun WorkoutSheetHeader(details: SessionWithDetails, planName: String, languageCode: String, cardioOnly: Boolean, colors: RedesignColors) {
    Box(Modifier.size(44.dp).background(colors.tile, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
        Icon(
            if (cardioOnly) Icons.AutoMirrored.Rounded.DirectionsRun else Icons.Rounded.FitnessCenter,
            contentDescription = null, tint = colors.onTile, modifier = Modifier.size(22.dp)
        )
    }
    Column(Modifier.padding(start = 12.dp)) {
        val timestamp = details.session.timestamp
        Text(
            text = remember(timestamp, languageCode) { fullDate(timestamp) + " · " + clockTime(timestamp) },
            fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.accent,
            maxLines = 2, overflow = TextOverflow.Ellipsis
        )
        SheetTitle(planName, colors)
    }
}

/** The week of the program, the archived routine and the deload, when there is any of them. */
@Composable
private fun WorkoutPills(details: SessionWithDetails) {
    val week = details.session.programWeek?.takeIf { LocalAdvancedProgramming.current }
    if (week == null && !details.plan.isArchived && !details.session.isDeload) return
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(horizontal = 6.dp)) {
        if (week != null) {
            PrescriptionPill(
                text = stringResource(Res.string.week_short, week),
                containerColor = Primary.copy(alpha = 0.12f),
                contentColor = Primary,
                emphasized = true
            )
        }
        if (details.plan.isArchived) ArchivedRoutineBadge()
        if (details.session.isDeload) DeloadBadge()
    }
}

private class StatTile(val label: String, val value: String, val unit: String) {
    companion object {
        /** "6.1 t" as a big number with its unit after it. */
        fun of(label: String, text: String) = StatTile(label, text.substringBeforeLast(' '), text.substringAfterLast(' ', ""))
    }
}

/** The numbers of the workout, four in two rows. */
@Composable
private fun WorkoutStatTiles(tiles: List<StatTile>, colors: RedesignColors) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Three share one row: a lone one under two would stretch across the sheet
        tiles.chunked(if (tiles.size == 3) 3 else 2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { tile ->
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .background(colors.rowBackground, RoundedCornerShape(22.dp))
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = if (colors.material) tile.label else tile.label.uppercaseUi(),
                            fontSize = if (colors.material) 12.sp else 11.sp, lineHeight = 15.sp, fontWeight = FontWeight.Bold,
                            letterSpacing = if (colors.material) 0.1.sp else 0.6.sp, color = colors.onVariant, maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                tile.value, fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp,
                                color = colors.on, maxLines = 1, modifier = Modifier.alignByBaseline()
                            )
                            if (tile.unit.isNotEmpty()) Text(
                                tile.unit, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant,
                                maxLines = 1, modifier = Modifier.alignByBaseline()
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * One exercise of the workout: its number, the name, how many sets and the best one. A tap opens its sets under it,
 * with their badges and notes, what was changed in the program during the workout and, for an exercise deleted from
 * the library, the way to bring it back.
 */
@Composable
private fun ExerciseLineCard(
    number: Int,
    line: WorkoutExerciseLine,
    record: Boolean,
    colors: RedesignColors,
    isDeleted: Boolean,
    onRestoreExercise: (Int) -> Unit,
    /** Changes made to the prescription of this exercise during the workout, oldest first. */
    programEdits: List<SessionPrescriptionEditEntity>,
    weightUnit: String
) {
    var open by rememberSaveable { mutableStateOf(false) }
    var showRestoreDialog by remember { mutableStateOf(false) }
    if (showRestoreDialog && line.exerciseId != null) {
        RestoreExerciseDialog(
            exerciseNames = listOf(line.name),
            onRestore = {
                onRestoreExercise(line.exerciseId)
                showRestoreDialog = false
            },
            onSkip = { showRestoreDialog = false },
            onDismiss = { showRestoreDialog = false },
            skipLabel = stringResource(Res.string.cancel)
        )
    }
    var showProgramEdits by remember { mutableStateOf(false) }
    if (showProgramEdits) {
        ProgramEditHistoryDialog(
            exerciseName = line.name,
            edits = programEdits,
            weightUnit = weightUnit,
            onDismiss = { showProgramEdits = false }
        )
    }
    val turn by animateFloatAsState(if (open) 180f else 0f, tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth), label = "exerciseOpen")
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RowShape)
            .background(colors.rowBackground)
            .animateContentSize(tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .redesignPress(
                    role = Role.Button,
                    onClickLabel = stringResource(if (open) Res.string.history_hide_sets else Res.string.exercise_history_show_sets)
                ) { open = !open }
                .heightIn(min = 56.dp)
                .padding(start = 10.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(36.dp).background(colors.tile, CircleShape), contentAlignment = Alignment.Center) {
                Text("$number", fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.ExtraBold, color = colors.onTile)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    line.name, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold,
                    // Deleted from the exercise list: still in the history, greyed out
                    color = if (isDeleted) colors.onVariant.copy(alpha = 0.7f) else colors.on,
                    maxLines = if (open) 3 else 1, overflow = TextOverflow.Ellipsis
                )
                Text(
                    line.meta, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, color = colors.onVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
            if (record) RecordPill(colors = colors, trophy = true)
            Icon(
                Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = colors.onVariant,
                modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = turn }
            )
        }
        if (open) {
            Column(Modifier.fillMaxWidth().padding(start = 22.dp, end = 16.dp, bottom = 14.dp)) {
                if (isDeleted || programEdits.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 6.dp)) {
                        if (isDeleted) DeletedExercisePill(Modifier.clickable { showRestoreDialog = true })
                        programEdits.lastOrNull()?.let { edit -> ProgramEditPill(edit, Modifier.clickable { showProgramEdits = true }) }
                    }
                }
                line.run?.let { StrengthSets(it, weightUnit) }
                line.cardio?.let { CardioSets(it) }
            }
        }
    }
}

/** One line per set: number · value · badges (under the value only when the line is too short), the note under it. */
@Composable
private fun StrengthSets(exWithSets: ExerciseWithSets, weightUnit: String) {
    exWithSets.sets.sortedBy { it.setLog.numeroSerie }.forEach { setWithEx ->
        val set = setWithEx.setLog
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 3.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = set.numeroSerie.toString(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnSurfaceVariant,
                    // On the value's first line, also when taller badges centre the value on the line
                    modifier = Modifier.width(24.dp).alignByBaseline()
                )
                SetValueLine(
                    modifier = Modifier.weight(1f).alignByBaseline(),
                    value = {
                        Text(
                            text = setValueText(set, weightUnit),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = OnSurface
                        )
                    },
                    badges = { SetLogBadges(set = set) }
                )
            }
            if (!set.note.isNullOrBlank()) {
                Row(
                    modifier = Modifier.padding(top = 2.dp, start = 24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Notes,
                        contentDescription = null,
                        tint = OnSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = set.note.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = OnSurfaceVariant,
                        fontStyle = FontStyle.Italic
                    )
                }
            }
        }
    }
}

/** Where the parts of a set line go, in px: see [setLinePlacement]. */
data class SetLinePlacement(
    val width: Int,
    val height: Int,
    val valueY: Int,
    val badgesX: Int,
    val badgesY: Int,
    val badgesBelow: Boolean
)

/**
 * A set line: the value at its natural width on the left and the badges at the right end of the same line when
 * value + [gap] + badges fit in [maxWidth] (both centred on the line); otherwise the badges go under the value,
 * left-aligned, [wrapGap] below it. Never shrinks the value for the badges. No badges (width 0) → just the value.
 */
fun setLinePlacement(
    maxWidth: Int,
    valueWidth: Int,
    valueHeight: Int,
    badgesWidth: Int,
    badgesHeight: Int,
    gap: Int,
    wrapGap: Int
): SetLinePlacement {
    if (badgesWidth <= 0 || badgesHeight <= 0) {
        return SetLinePlacement(maxWidth, valueHeight, valueY = 0, badgesX = 0, badgesY = 0, badgesBelow = false)
    }
    return if (valueWidth + gap + badgesWidth <= maxWidth) {
        val height = maxOf(valueHeight, badgesHeight)
        SetLinePlacement(
            width = maxWidth,
            height = height,
            valueY = (height - valueHeight) / 2,
            badgesX = maxWidth - badgesWidth,
            badgesY = (height - badgesHeight) / 2,
            badgesBelow = false
        )
    } else {
        SetLinePlacement(
            width = maxWidth,
            height = valueHeight + wrapGap + badgesHeight,
            valueY = 0,
            badgesX = 0,
            badgesY = valueHeight + wrapGap,
            badgesBelow = true
        )
    }
}

/** Value and badges of one set, laid out by [setLinePlacement]; its first baseline is the value's. */
@Composable
private fun SetValueLine(
    value: @Composable () -> Unit,
    badges: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Layout(
        contents = listOf(value, badges),
        modifier = modifier
    ) { (valueMeasurables, badgeMeasurables), constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val valuePlaceable = valueMeasurables.firstOrNull()?.measure(loose)
        // SetLogBadges emits nothing when the set has no badges
        val badgesPlaceable = badgeMeasurables.firstOrNull()?.measure(loose)
        val valueWidth = valuePlaceable?.width ?: 0
        val valueHeight = valuePlaceable?.height ?: 0
        val badgesWidth = badgesPlaceable?.width ?: 0
        val gap = 8.dp.roundToPx()
        val maxWidth = if (constraints.hasBoundedWidth) constraints.maxWidth
        else valueWidth + gap + badgesWidth
        val placement = setLinePlacement(
            maxWidth = maxWidth,
            valueWidth = valueWidth,
            valueHeight = valueHeight,
            badgesWidth = badgesWidth,
            badgesHeight = badgesPlaceable?.height ?: 0,
            gap = gap,
            wrapGap = 4.dp.roundToPx()
        )
        val baseline = valuePlaceable?.get(FirstBaseline)?.takeIf { it != androidx.compose.ui.layout.AlignmentLine.Unspecified }
        layout(
            width = placement.width.coerceIn(constraints.minWidth, constraints.maxWidth),
            height = placement.height.coerceIn(constraints.minHeight, constraints.maxHeight),
            alignmentLines = baseline?.let { mapOf(FirstBaseline to placement.valueY + it) } ?: emptyMap()
        ) {
            valuePlaceable?.placeRelative(0, placement.valueY)
            badgesPlaceable?.placeRelative(placement.badgesX, placement.badgesY)
        }
    }
}

/** The icon of a cardio activity: bike, walk, or run for everything else. */
internal fun cardioIcon(categoria: String): ImageVector {
    val catLower = categoria.lowercase()
    return when {
        catLower.contains("bici") || catLower.contains("bike") || catLower.contains("cycling") || catLower.contains("cyclette") -> Icons.AutoMirrored.Rounded.DirectionsBike
        catLower.contains("camminata") || catLower.contains("walk") -> Icons.AutoMirrored.Rounded.DirectionsWalk
        else -> Icons.AutoMirrored.Rounded.DirectionsRun
    }
}

/** A cardio activity: one line (distance, time) or one line per set, with the notes. */
@Composable
private fun CardioSets(cardioLogs: CardioExerciseLogs) {
    val cardio = cardioLogs.first
    val cardioSets = cardioLogs.sets
    val rpeScale = LocalRpeSettings.current.scale
    val rpeText = LocalPrescriptionText.current
    fun rpeSuffix(rpe: Float?) = rpe?.let { " · " + rpeText.rpeBadge(it, rpeScale) }.orEmpty()
    if (cardioSets.size > 1) {
        // Several sets read like the sets of an exercise
        cardioSets.forEachIndexed { index, set ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp, horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(Res.string.set_number, index + 1),
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnSurfaceVariant
                )
                Text(
                    text = cardioSetValueText(set) + rpeSuffix(set.rpe),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = OnSurface
                )
            }
            set.note?.takeIf { it.isNotBlank() }?.let { CardioHistoryNote(it) }
        }
    } else Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = com.emanuel5014.trainable.ui.components.distanceLocalText(cardio.distanza),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = OnSurface
        )
        Text(
            text = run {
                val h = cardio.durataSecondi / 3600
                val m = (cardio.durataSecondi % 3600) / 60
                val s = cardio.durataSecondi % 60
                (if (h > 0) "${h}h ${m}m ${s}s" else "${m}m ${s}s") + rpeSuffix(cardio.rpe)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = OnSurfaceVariant
        )
    }
    if (cardioSets.size == 1) cardio.note?.takeIf { it.isNotBlank() }?.let { CardioHistoryNote(it) }
}

/** The note of a cardio set, under it. */
@Composable
private fun CardioHistoryNote(note: String) {
    Row(
        modifier = Modifier.padding(start = 4.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.AutoMirrored.Rounded.Notes, contentDescription = null, tint = OnSurfaceVariant, modifier = Modifier.size(12.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = note, style = MaterialTheme.typography.labelSmall, color = OnSurfaceVariant, fontStyle = FontStyle.Italic)
    }
}

/** "Deload workout": the switch that takes a workout out of statistics, records and autofill (see DeloadRules). */
@Composable
private fun DeloadSwitchCard(checked: Boolean, colors: RedesignColors, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RowShape)
            .background(colors.rowBackground)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(Icons.AutoMirrored.Rounded.TrendingDown, contentDescription = null, tint = colors.onVariant, modifier = Modifier.size(22.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(stringResource(Res.string.deload_workout), fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on)
            Text(stringResource(Res.string.deload_sheet_desc), fontSize = 12.sp, lineHeight = 16.sp, color = colors.onVariant)
        }
        SettingsSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/** Marks a workout whose routine has been archived since. */
@Composable
internal fun ArchivedRoutineBadge(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(SurfaceContainerHighest)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Archive,
            contentDescription = null,
            tint = OnSurfaceVariant,
            modifier = Modifier.size(12.dp)
        )
        Text(
            text = stringResource(Res.string.routine_archived_badge).uppercaseUi(),
            style = MaterialTheme.typography.labelSmall,
            color = OnSurfaceVariant,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.5.sp,
            maxLines = 1
        )
    }
}
