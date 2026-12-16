package com.emanuel5014.trainable.ui.screens.history

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.data.local.entity.ExerciseEntity
import com.emanuel5014.trainable.data.local.entity.isArchived
import com.emanuel5014.trainable.data.local.relation.SessionWithDetails
import com.emanuel5014.trainable.domain.exercise.CardioNames
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.exercise_history_pr
import com.emanuel5014.trainable.sharedui.resources.history_deload_count
import com.emanuel5014.trainable.sharedui.resources.history_pr_count
import com.emanuel5014.trainable.sharedui.resources.home_preview
import com.emanuel5014.trainable.sharedui.resources.import_history_workouts_count
import com.emanuel5014.trainable.sharedui.resources.routine_sets_count
import com.emanuel5014.trainable.sharedui.resources.week_short
import com.emanuel5014.trainable.ui.components.LocalAdvancedProgramming
import com.emanuel5014.trainable.ui.components.PrescriptionPill
import com.emanuel5014.trainable.ui.components.QuickSwipeAction
import com.emanuel5014.trainable.ui.components.ShrinkSwipeBox
import com.emanuel5014.trainable.ui.components.deload.DeloadBadge
import com.emanuel5014.trainable.ui.components.distanceLocalText
import com.emanuel5014.trainable.ui.components.journal.JournalSummaryLine
import com.emanuel5014.trainable.ui.components.journal.journalHasContent
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.pressShrink
import com.emanuel5014.trainable.ui.redesign.redesignSurface
import com.emanuel5014.trainable.ui.util.fullDate
import com.emanuel5014.trainable.ui.util.monthName
import com.emanuel5014.trainable.ui.util.shortDayName
import com.kyant.shapes.RoundedRectangle
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

/** A workout of the history as its own card: a drag edits or deletes it, holding it opens its preview. */
@Composable
internal fun HistoryCard(
    colors: RedesignColors,
    startToEnd: QuickSwipeAction?,
    endToStart: QuickSwipeAction?,
    onSwiped: (SwipeToDismissBoxValue) -> Unit,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    line: @Composable () -> Unit
) {
    val shape = RoundedRectangle(Redesign.CardRadius)
    val interaction = remember { MutableInteractionSource() }
    val body = if (isSelected) colors.action.copy(alpha = 0.16f).compositeOver(colors.cardMid) else colors.cardMid
    ShrinkSwipeBox(
        startToEnd = startToEnd,
        endToStart = endToStart,
        onSwiped = onSwiped,
        radius = Redesign.CardRadius,
        modifier = modifier.fillMaxWidth().pressShrink(interaction, enabled = !colors.material),
        surface = { Box(Modifier.fillMaxSize().redesignSurface(shape, body)) }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .combinedClickable(
                    interactionSource = interaction,
                    indication = if (colors.material) LocalIndication.current else null,
                    onLongClickLabel = if (isSelectionMode) null else stringResource(Res.string.home_preview),
                    onLongClick = onLongClick,
                    onClick = onClick
                )
                .then(if (isSelectionMode) Modifier.semantics { selected = isSelected } else Modifier)
                .padding(Redesign.CardPadding),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.weight(1f)) { line() }
            if (isSelectionMode) SelectionMark(isSelected, colors)
        }
    }
}

@Composable
private fun SelectionMark(isSelected: Boolean, colors: RedesignColors) {
    Box(
        modifier = Modifier
            .size(26.dp)
            .background(if (isSelected) colors.action else Color.Transparent, CircleShape)
            .border(2.dp, if (isSelected) colors.action else colors.onVariant.copy(alpha = 0.6f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (isSelected) Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.onAction, modifier = Modifier.size(18.dp))
    }
}

/**
 * What a workout's card says: the day in a tile, the name with its records, the numbers and the journal or the
 * muscles. The preview window starts from the same line.
 */
@Composable
internal fun HistoryRowLine(
    sessionDetails: SessionWithDetails,
    planName: String,
    summary: HistoryRowSummary,
    records: Int,
    colors: RedesignColors,
    weightUnit: String,
    languageCode: String,
    exercises: Map<Int, ExerciseEntity>,
    showJournal: Boolean,
    onTagClick: ((Int) -> Unit)?,
    modifier: Modifier = Modifier
) {
    val session = sessionDetails.session
    val advancedProgramming = LocalAdvancedProgramming.current
    val cardioCategory = remember(sessionDetails.cardio, exercises) {
        // The name of the exercise the first cardio row is linked to (it only picks the icon)
        sessionDetails.cardio.minByOrNull { it.ordineEsercizio }?.let { CardioNames.of(it, exercises, "en") }
    }
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        DayTile(session.timestamp, languageCode, colors, Modifier.alpha(if (session.isDeload) 0.55f else 1f))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (summary.isCardioOnly && cardioCategory != null) {
                    Icon(cardioIcon(cardioCategory), contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                }
                Text(
                    text = planName,
                    fontSize = 17.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.on,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                val programWeek = session.programWeek
                if (advancedProgramming && programWeek != null) {
                    PrescriptionPill(
                        text = stringResource(Res.string.week_short, programWeek),
                        containerColor = colors.track,
                        contentColor = colors.on,
                        emphasized = true
                    )
                }
                if (records > 0) RecordPill(stringResource(Res.string.history_pr_count, records), colors)
            }
            val stats = workoutNumbers(summary, weightUnit)
            if (stats.isNotEmpty()) {
                Text(
                    text = stats,
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.on,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (showJournal && journalHasContent(session.rating, sessionDetails.tags, session.journalNote)) {
                JournalSummaryLine(
                    rating = session.rating,
                    tags = sessionDetails.tags,
                    note = session.journalNote,
                    onTagClick = onTagClick ?: {},
                    modifier = Modifier.padding(top = 2.dp)
                )
            } else if (summary.muscles.isNotEmpty()) {
                Text(
                    text = summary.muscles.joinToString(" · ") { ExerciseTranslations.translateCategory(it, languageCode) },
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    color = colors.onVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (sessionDetails.plan.isArchived || session.isDeload) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 2.dp)) {
                    if (sessionDetails.plan.isArchived) ArchivedRoutineBadge()
                    if (session.isDeload) DeloadBadge()
                }
            }
        }
    }
}

/** "52 min · 13 sets · 6.1 t", or the distance of a cardio workout. */
@Composable
internal fun workoutNumbers(summary: HistoryRowSummary, weightUnit: String): String = buildList {
    summary.durationMs?.let { add(formatSessionDuration(it)) }
    if (summary.isCardioOnly) {
        if (summary.cardioKm > 0f) add(distanceLocalText(summary.cardioKm))
    } else {
        if (summary.sets > 0) add(pluralStringResource(Res.plurals.routine_sets_count, summary.sets, summary.sets))
        if (summary.volumeKg > 0f) add(formatVolume(summary.volumeKg, weightUnit))
    }
}.joinToString(" · ")

/** The day of a workout: the number over the short weekday; a screen reader hears the full date. */
@Composable
internal fun DayTile(timestamp: Long, languageCode: String, colors: RedesignColors, modifier: Modifier = Modifier) {
    val date = remember(timestamp) { Instant.fromEpochMilliseconds(timestamp).toLocalDateTime(TimeZone.currentSystemDefault()) }
    val dayName = remember(date.dayOfWeek, languageCode) { shortDayName(date.dayOfWeek) }
    val description = remember(timestamp, languageCode) { fullDate(timestamp) }
    Column(
        modifier = modifier
            .size(width = 60.dp, height = 64.dp)
            .background(colors.rowBackground, RoundedCornerShape(Redesign.TileRadius))
            .clearAndSetSemantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(date.day.toString(), fontSize = 26.sp, lineHeight = 30.sp, fontWeight = FontWeight.Medium, letterSpacing = (-0.5).sp, color = colors.on, maxLines = 1)
        Text(dayName, fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant, maxLines = 1)
    }
}

/** A record of a workout ("2 PR") or, with [trophy], of one exercise of it. */
@Composable
internal fun RecordPill(
    text: String = stringResource(Res.string.exercise_history_pr),
    colors: RedesignColors,
    trophy: Boolean = false,
    height: Dp = if (trophy) 26.dp else 22.dp
) {
    val ink = if (colors.material) colors.onDone else colors.accent
    Row(
        modifier = Modifier
            .height(height)
            .background(if (colors.material) colors.done else colors.accent.copy(alpha = 0.14f), CircleShape)
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (trophy) Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = ink, modifier = Modifier.size(14.dp))
        Text(text, fontSize = 12.sp, lineHeight = 14.sp, fontWeight = FontWeight.ExtraBold, color = ink, maxLines = 1)
    }
}

/** The head of a month: its name (with the year when not this year) and, on the right, its workouts and volume. */
@Composable
internal fun HistoryMonthHeader(
    month: HistoryMonth,
    weightUnit: String,
    currentYear: Int,
    languageCode: String,
    colors: RedesignColors,
    modifier: Modifier = Modifier,
    note: Color = colors.onVariant
) {
    val name = remember(month.month, languageCode) { monthName(month.month) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { heading() }
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = name + if (month.year != currentYear) " ${month.year}" else "",
            fontSize = 27.sp,
            lineHeight = 32.sp,
            fontWeight = FontWeight.Normal,
            letterSpacing = (-0.5).sp,
            color = colors.on,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).alignByBaseline()
        )
        val count = month.sessions.size
        val deloads = month.sessions.count { it.session.isDeload }
        Text(
            text = pluralStringResource(Res.plurals.import_history_workouts_count, count, count) +
                (if (deloads > 0) " · " + stringResource(Res.string.history_deload_count, deloads) else "") +
                if (month.volumeKg > 0f) " · " + formatVolume(month.volumeKg, weightUnit) else "",
            fontSize = 13.sp,
            lineHeight = 17.sp,
            fontWeight = FontWeight.SemiBold,
            color = note,
            maxLines = 1,
            modifier = Modifier.alignByBaseline()
        )
    }
}
