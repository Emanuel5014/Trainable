package com.emanuel5014.trainable.ui.screens.history

import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.ColumnScope
import com.emanuel5014.trainable.ui.redesign.RedesignPanel
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SyncAlt
import androidx.compose.material3.Icon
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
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
import com.emanuel5014.trainable.ui.components.ProgramEditHistoryDialog
import com.emanuel5014.trainable.ui.components.ProgramEditPill
import com.emanuel5014.trainable.ui.components.RestoreExerciseDialog
import com.emanuel5014.trainable.ui.components.SetLogBadges
import com.emanuel5014.trainable.ui.components.cardioSetValueText
import com.emanuel5014.trainable.ui.components.deload.DeloadBadge
import com.emanuel5014.trainable.ui.components.distanceLocalText
import com.emanuel5014.trainable.ui.components.journal.JournalDetail
import com.emanuel5014.trainable.ui.components.setValueText
import com.emanuel5014.trainable.ui.redesign.NoteText
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.RedesignToggle
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetLabel
import com.emanuel5014.trainable.ui.redesign.SheetRoundButton
import com.emanuel5014.trainable.ui.redesign.SheetTitle
import com.emanuel5014.trainable.ui.redesign.SmallBadge
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.redesign.rememberRedesignPress
import com.emanuel5014.trainable.ui.util.clockTime
import com.emanuel5014.trainable.ui.util.fullDate
import com.emanuel5014.trainable.ui.util.shortMonthName
import com.emanuel5014.trainable.ui.util.uppercaseUi
import kotlin.math.roundToInt
import kotlin.time.Instant
import kotlinx.coroutines.flow.map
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
    onSetDeload: ((Boolean) -> Unit)? = null,
    /** Beside the list, on a wide window, instead of in a sheet: where it goes and what it is made of over a drawing. */
    panel: WorkoutPanel? = null
) {
    val session = sessionDetails.session
    val summary = remember(sessionDetails) { historyRowSummary(sessionDetails) }
    val workout = remember(sessionDetails) { historyWorkoutItems(sessionDetails) }
    // What leaves the sheet happens once it has slid away; the panel stays, and it happens at once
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

    val content: @Composable ColumnScope.(close: () -> Unit) -> Unit = { close ->
        fun leave(then: () -> Unit) {
            afterClose = then
            close()
        }
        WorkoutPills(sessionDetails, colors)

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
                    stringResource(Res.string.physical_check_compare_cd), colors, Modifier.weight(1f), icon = Icons.Rounded.SyncAlt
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
                onEdit = onEditJournal
            )
        }
        if (onSetDeload != null) DeloadSwitchCard(checked = session.isDeload, colors = colors, onCheckedChange = onSetDeload)
    }
    val header: @Composable RowScope.() -> Unit = { WorkoutSheetHeader(sessionDetails, planName, languageCode, summary.isCardioOnly, colors) }
    if (panel != null) {
        val now = {
            val then = afterClose
            afterClose = null
            then?.invoke()
            Unit
        }
        RedesignPanel(
            colors = colors,
            body = panel.body,
            modifier = panel.modifier,
            header = header,
            footer = footer?.let { buttons -> { buttons(now) } },
            spacing = 16.dp
        ) { content(now) }
    } else RedesignSheet(
        colors = colors,
        onDismiss = {
            onDismiss()
            afterClose?.invoke()
        },
        header = { header() },
        footer = footer,
        spacing = 16.dp,
        content = content
    )
}

/** Where the opened workout goes when it is beside the list, and the colour of its panel over a drawing. */
internal class WorkoutPanel(val modifier: Modifier, val body: Color)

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
private fun WorkoutPills(details: SessionWithDetails, colors: RedesignColors) {
    val week = details.session.programWeek?.takeIf { LocalAdvancedProgramming.current }
    if (week == null && !details.plan.isArchived && !details.session.isDeload) return
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(horizontal = 6.dp)) {
        if (week != null) {
            SmallBadge(stringResource(Res.string.week_short, week), colors, strong = true)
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
            if (record) RecordPill(colors)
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
                line.run?.let { StrengthSets(it, weightUnit, colors) }
                line.cardio?.let { CardioSets(it, colors) }
            }
        }
    }
}

/** One line per set: number · value · badges, the note under it. */
@Composable
private fun StrengthSets(exWithSets: ExerciseWithSets, weightUnit: String, colors: RedesignColors) {
    exWithSets.sets.map { it.setLog }.sortedBy { it.numeroSerie }.forEach { set ->
        SetRead(set.numeroSerie, setValueText(set, weightUnit), set.note, colors) { SetLogBadges(set) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SetRead(number: Int, value: String, note: String?, colors: RedesignColors, badges: @Composable () -> Unit = {}) =
    Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.padding(vertical = 5.dp)) {
        Row {
            Text("$number", fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, color = colors.onVariant, modifier = Modifier.width(26.dp))
            FlowRow(
                Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                Text(value, fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, color = colors.on)
                badges()
            }
        }
        if (!note.isNullOrBlank()) NoteText(note, colors, Modifier.padding(start = 26.dp, top = 4.dp))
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

/** A cardio activity: a line per set (time, distance, effort) with its note. */
@Composable
private fun CardioSets(cardio: CardioExerciseLogs, colors: RedesignColors) {
    val rpeScale = LocalRpeSettings.current.scale
    val text = LocalPrescriptionText.current
    cardio.sets.forEachIndexed { index, set ->
        SetRead(index + 1, cardioSetValueText(set), set.note, colors) {
            set.rpe?.let { SmallBadge(text.rpeBadge(it, rpeScale), colors, quiet = true) }
        }
    }
}

/** "Deload workout": the switch that takes a workout out of statistics, records and autofill (see DeloadRules). */
@Composable
private fun DeloadSwitchCard(checked: Boolean, colors: RedesignColors, onCheckedChange: (Boolean) -> Unit) {
    val press = rememberRedesignPress()
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RowShape)
            .background(colors.track)
            .toggleable(checked, interactionSource = press.interaction, indication = null, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(32.dp).background(colors.pick, CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.AutoMirrored.Rounded.TrendingDown, contentDescription = null, tint = colors.onPick, modifier = Modifier.size(18.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(stringResource(Res.string.deload_workout), fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on)
            Text(stringResource(Res.string.deload_sheet_desc), fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium, color = colors.onVariant)
        }
        RedesignToggle(checked, colors, press = press, onCheckedChange = onCheckedChange)
    }
}

/** Marks a workout whose routine has been archived since. */
@Composable
internal fun ArchivedRoutineBadge(modifier: Modifier = Modifier) {
    SmallBadge(stringResource(Res.string.routine_archived_badge), rememberRedesignColors(), modifier, quiet = true, icon = Icons.Rounded.Archive)
}
