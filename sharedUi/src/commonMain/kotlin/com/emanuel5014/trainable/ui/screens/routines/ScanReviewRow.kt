package com.emanuel5014.trainable.ui.screens.routines

import com.emanuel5014.trainable.ui.redesign.redesignPress
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.data.ai.ScannedExerciseEntry
import com.emanuel5014.trainable.data.ai.hasValidReps
import com.emanuel5014.trainable.data.ai.repsDraft
import com.emanuel5014.trainable.data.ai.typeId
import com.emanuel5014.trainable.data.ai.withRepsDraft
import com.emanuel5014.trainable.data.ai.withType
import com.emanuel5014.trainable.domain.prescription.PrescriptionBlock
import com.emanuel5014.trainable.domain.prescription.PrescriptionExpander
import com.emanuel5014.trainable.domain.prescription.RepRange
import com.emanuel5014.trainable.domain.prescription.TimeAndReps
import com.emanuel5014.trainable.domain.prescription.WeekShift
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.ai_scan_custom_badge
import com.emanuel5014.trainable.sharedui.resources.ai_scan_needs_review
import com.emanuel5014.trainable.sharedui.resources.ai_scan_new_will_be_created
import com.emanuel5014.trainable.sharedui.resources.ai_scan_read_as
import com.emanuel5014.trainable.sharedui.resources.ai_scan_remove_exercise
import com.emanuel5014.trainable.sharedui.resources.duration
import com.emanuel5014.trainable.sharedui.resources.exercise_rest_between
import com.emanuel5014.trainable.sharedui.resources.exercise_target_time
import com.emanuel5014.trainable.sharedui.resources.exercise_type
import com.emanuel5014.trainable.sharedui.resources.reps_goal_label
import com.emanuel5014.trainable.sharedui.resources.scan_one_rep_max_found
import com.emanuel5014.trainable.sharedui.resources.scan_programmed_hint
import com.emanuel5014.trainable.sharedui.resources.sets
import com.emanuel5014.trainable.ui.components.AdvancedPrescriptionEditor
import com.emanuel5014.trainable.ui.components.LocalAdvancedProgramming
import com.emanuel5014.trainable.ui.components.OneRepMaxBinding
import com.emanuel5014.trainable.ui.components.WeekEditing
import com.emanuel5014.trainable.ui.redesign.FieldLabel
import com.emanuel5014.trainable.ui.redesign.IntStrip
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetRowSeparator
import com.emanuel5014.trainable.ui.redesign.SheetRows
import com.emanuel5014.trainable.ui.redesign.danger
import com.emanuel5014.trainable.ui.redesign.sheet
import com.emanuel5014.trainable.util.sortedByKeys
import org.jetbrains.compose.resources.stringResource

/**
 * One exercise of the scan review: a compact line (number, name, "4 × 8–12 · 1:30", what to check) that opens in place
 * to edit it. Only one row is open at a time, so the photo of the sheet above stays in view. [first] and [last] round
 * the ends of the group.
 */
@Composable
fun ScanReviewRow(
    entry: ScannedExerciseEntry,
    number: Int,
    first: Boolean,
    last: Boolean,
    expanded: Boolean,
    seen: Boolean,
    languageCode: String,
    colors: RedesignColors,
    onToggle: () -> Unit,
    onUpdate: (ScannedExerciseEntry) -> Unit,
    onRemove: () -> Unit,
    onChangeExercise: () -> Unit,
    modifier: Modifier = Modifier
) {
    val title = ExerciseTranslations.translate(
        if (entry.exerciseId != null) entry.matchedName ?: entry.rawName else entry.rawName,
        languageCode
    )
    val flagged = entry.needsReview || !entry.hasValidReps
    val haptic = LocalHapticFeedback.current
    val dismissState = rememberSwipeToDismissBoxState()
    LaunchedEffect(dismissState.targetValue) {
        if (dismissState.targetValue == SwipeToDismissBoxValue.EndToStart) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onRemove()
        }
    }
    val top = if (first) 28.dp else 0.dp
    val bottom = if (last) 28.dp else 0.dp
    val (red, onRed) = colors.danger()

    // A closed row can be swiped left to remove it (an open one has its own button and strips to slide)
    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier.clip(RoundedCornerShape(top, top, bottom, bottom)),
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = !expanded,
        backgroundContent = {
            // Only while it is being swiped: the row over it is not opaque
            if (dismissState.dismissDirection == SwipeToDismissBoxValue.EndToStart) Box(
                modifier = Modifier.fillMaxSize().background(red).padding(horizontal = 24.dp), contentAlignment = Alignment.CenterEnd
            ) { Icon(Icons.Rounded.Delete, contentDescription = stringResource(Res.string.ai_scan_remove_exercise), tint = onRed) }
        }
    ) {
        Column(Modifier.fillMaxWidth().background(colors.sheet).background(colors.rowBackground)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .redesignPress(role = Role.Button, onClick = onToggle)
                    .heightIn(min = 60.dp)
                    .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val known = entry.exerciseId != null
                Box(Modifier.size(32.dp).background(if (known) colors.pick else colors.track, CircleShape), contentAlignment = Alignment.Center) {
                    Text(
                        "$number", fontSize = 15.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = if (known) colors.onPick else colors.on,
                        maxLines = 1
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            title, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on, maxLines = 1,
                            overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false)
                        )
                        if (!known) RowChip(stringResource(Res.string.ai_scan_custom_badge), colors.track, colors.on)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            scanEntrySummary(entry), fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant,
                            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false)
                        )
                        if (flagged) RowChip(stringResource(Res.string.ai_scan_needs_review), colors.tile, colors.onTile)
                    }
                }
                if (seen && !flagged) Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
                val turn by animateFloatAsState(if (expanded) 180f else 0f, tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth), label = "scan_chevron")
                Icon(
                    Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = colors.onVariant,
                    modifier = Modifier.size(22.dp).graphicsLayer { rotationZ = turn }
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth)) + fadeIn(tween(RedesignMotion.OPEN)),
                exit = shrinkVertically(tween(RedesignMotion.CLOSE, easing = RedesignMotion.Smooth)) + fadeOut(tween(RedesignMotion.CLOSE))
            ) {
                ScanEntryEditor(
                    entry = entry,
                    number = number,
                    title = title,
                    category = ExerciseTranslations.translateCategory(entry.suggestedCategory, languageCode),
                    colors = colors,
                    onUpdate = onUpdate,
                    onRemove = onRemove,
                    onChangeExercise = onChangeExercise
                )
            }
            if (!last) SheetRowSeparator(colors, inset = 56.dp)
        }
    }
}

/** "4 × 8–12 · 1:30": what the row holds, with "?" for reps that cannot be saved yet. */
internal fun scanEntrySummary(entry: ScannedExerciseEntry): String {
    val rest = " · ${clock(entry.restSeconds)}"
    return when {
        entry.isCardio -> "${entry.cardioMinutes ?: 20} min"
        entry.isAdvanced -> "${entry.sets} × ${entry.reps}$rest"
        entry.isTimeAndReps -> "${entry.sets} × ${entry.reps} · ${entry.timeSeconds ?: TimeAndReps.DEFAULT_SECONDS} s$rest"
        entry.isTimeAndWeight -> "${entry.sets} × ${entry.timeSeconds ?: entry.reps.filter { it.isDigit() }.toIntOrNull() ?: 45} s$rest"
        else -> {
            val target = entry.repsDraft().target
            val reps = target?.range?.let { "${it.min}–${it.max}" } ?: target?.repsTarget ?: "?"
            "${entry.sets} × $reps$rest"
        }
    }
}

@Composable
private fun RowChip(text: String, body: Color, ink: Color) = Text(
    text, fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold, color = ink, maxLines = 1,
    modifier = Modifier.background(body, CircleShape).padding(horizontal = 8.dp, vertical = 3.dp)
)

/** The open part of a row: which exercise it is, its type and its prescription, then the rest. */
@Composable
private fun ScanEntryEditor(
    entry: ScannedExerciseEntry,
    number: Int,
    title: String,
    /** The exercise's muscle group in the app's language (stored as the English key). */
    category: String,
    colors: RedesignColors,
    onUpdate: (ScannedExerciseEntry) -> Unit,
    onRemove: () -> Unit,
    onChangeExercise: () -> Unit
) {
    // The reps editor reports reps and then sets in one go: each change must build on the previous one,
    // not on the entry this composition was given
    val latest = remember { arrayOf(entry) }
    latest[0] = entry
    val update: (ScannedExerciseEntry) -> Unit = { latest[0] = it; onUpdate(it) }
    val setSets: (Int) -> Unit = { update(latest[0].copy(sets = it)) }
    val environment = com.emanuel5014.trainable.ui.components.LocalPrescriptionEnvironment.current()
    // While the row is open the editor keeps every mode's values (8–12 → Fisso → Intervallo gives 8–12 back);
    // they go when the row closes. A new type rebuilds it from the row.
    var repsDraft by remember(entry.rawName, number, entry.typeId) { mutableStateOf(entry.repsDraft()) }
    var advancedWeeksCount by remember(entry.rawName, number) { mutableIntStateOf(entry.blocksByWeek.keys.maxOrNull() ?: 1) }

    Column(
        modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Which exercise it is: tap to pick another
        ExerciseChoice(
            title = title,
            subtitle = if (entry.exerciseId == null) stringResource(Res.string.ai_scan_new_will_be_created) else category,
            tile = null, colors = colors, onClick = onChangeExercise
        )

        entry.readReps?.let { read ->
            // Red only while the row still needs the user; once fixed it is just a note
            Note(
                stringResource(Res.string.ai_scan_read_as, read),
                if (entry.needsReview || !entry.hasValidReps) MaterialTheme.colorScheme.error else colors.onVariant
            )
        }
        if (entry.isProgrammed && !entry.isAdvanced) Note(stringResource(Res.string.scan_programmed_hint), colors.onVariant)
        entry.oneRepMaxKg?.let { kg ->
            Note(stringResource(Res.string.scan_one_rep_max_found, com.emanuel5014.trainable.ui.components.formatWeight(kg, "kg")), colors.onVariant)
        }

        if (!entry.isCardio) {
            FieldLabel(stringResource(Res.string.exercise_type), colors)
            TypeTiles(entry.typeId, LocalAdvancedProgramming.current, colors) { type -> latest[0].withType(type)?.let(update) }
        }
        when {
            entry.isCardio -> SheetRows(colors) {
                Strip(Res.string.duration, entry.cardioMinutes ?: 20, 1..MaxCardioMinutes, colors, unit = "min", typeUpTo = 999) {
                    update(latest[0].copy(cardioMinutes = it))
                }
            }
            entry.isAdvanced -> {
                fun withBlocks(blocks: Map<Int, List<PrescriptionBlock>>): ScannedExerciseEntry {
                    val firstWeek = blocks.filterValues { it.isNotEmpty() }.sortedByKeys().values.firstOrNull()
                    val (sets, reps) = firstWeek?.let { PrescriptionExpander.legacyTargets(it) } ?: (latest[0].sets to latest[0].reps)
                    return latest[0].copy(blocksByWeek = blocks, sets = sets.coerceIn(1, 30), reps = reps)
                }
                AdvancedPrescriptionEditor(
                    blocksByWeek = entry.blocksByWeek,
                    onBlocksByWeekChange = { update(withBlocks(it)) },
                    exerciseId = entry.exerciseId,
                    exerciseName = title,
                    oneRepMax = OneRepMaxBinding(
                        kg = entry.oneRepMaxKg ?: entry.exerciseId?.let { environment.oneRepMaxes[it] },
                        estimatedKg = entry.exerciseId?.let { environment.estimatedOneRepMaxes[it] },
                        onChange = { kg, _ -> update(latest[0].copy(oneRepMaxKg = kg)) }
                    ),
                    weeks = WeekEditing(
                        weeksCount = advancedWeeksCount,
                        onWeeksCountChange = { advancedWeeksCount = it },
                        onDeleteWeek = { week ->
                            update(withBlocks(WeekShift.removeWeek(latest[0].blocksByWeek, week)))
                            advancedWeeksCount = (advancedWeeksCount - 1).coerceAtLeast(1)
                        },
                        persistedWeeksCount = 0
                    ),
                    // Each row scans on its own; the routine scan and its draft are untouched by this
                    aiScanKey = "program_scan_${number - 1}"
                )
            }
            entry.isTimeAndReps -> SheetRows(colors) {
                Strip(Res.string.sets, entry.sets, 1..MaxSets, colors, typeUpTo = 99, onPick = setSets)
                SheetRowSeparator(colors, inset = 16.dp)
                Strip(Res.string.reps_goal_label, TimeAndReps.goalOf(entry.reps), 1..RepRange.MAX_REPS, colors, typeUpTo = 999) {
                    update(latest[0].copy(reps = it.toString()))
                }
                SheetRowSeparator(colors, inset = 16.dp)
                Strip(Res.string.exercise_target_time, entry.timeSeconds ?: TimeAndReps.DEFAULT_SECONDS, 5..MaxSeconds, colors, unit = "s", step = 5, typeUpTo = 3600) {
                    update(latest[0].copy(timeSeconds = it))
                }
            }
            entry.isTimeAndWeight -> SheetRows(colors) {
                Strip(Res.string.sets, entry.sets, 1..MaxSets, colors, typeUpTo = 99, onPick = setSets)
                SheetRowSeparator(colors, inset = 16.dp)
                val seconds = entry.timeSeconds ?: entry.reps.filter { it.isDigit() }.toIntOrNull() ?: 45
                Strip(Res.string.exercise_target_time, seconds, 5..MaxSeconds, colors, unit = "s", step = 5, typeUpTo = 3600) {
                    update(latest[0].copy(timeSeconds = it, reps = "${it}s"))
                }
            }
            else -> RepsFields(
                repsDraft, entry.sets, colors,
                onReps = { draft ->
                    repsDraft = draft
                    update(latest[0].withRepsDraft(draft))
                },
                onSets = setSets
            )
        }

        SheetRows(colors) {
            IntStrip(
                stringResource(Res.string.exercise_rest_between), entry.restSeconds, 0..MaxSeconds, colors, step = 15, wide = true, typeUpTo = 3600,
                typedUnit = "s", format = ::clock
            ) { update(latest[0].copy(restSeconds = it)) }
        }
        // Set apart at the bottom, in red, so it is never mistaken for closing the row
        SheetButton(
            stringResource(Res.string.ai_scan_remove_exercise), colors, Modifier.fillMaxWidth(), icon = Icons.Rounded.Delete, danger = true, height = 48.dp,
            onClick = onRemove
        )
    }
}

@Composable
private fun Note(text: String, ink: Color) =
    Text(text, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, color = ink, modifier = Modifier.padding(horizontal = 8.dp))
