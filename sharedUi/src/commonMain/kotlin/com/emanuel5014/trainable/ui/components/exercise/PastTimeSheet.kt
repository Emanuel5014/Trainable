package com.emanuel5014.trainable.ui.components

import androidx.compose.material.icons.outlined.Info
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.local.entity.CardioLogEntity
import com.emanuel5014.trainable.data.local.entity.SetLogEntity
import com.emanuel5014.trainable.domain.exercise.CardioHistory
import com.emanuel5014.trainable.domain.exercise.ExerciseHistory
import com.emanuel5014.trainable.domain.session.WorkoutTitle
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.past_time_add
import com.emanuel5014.trainable.sharedui.resources.past_time_details
import com.emanuel5014.trainable.sharedui.resources.past_time_last
import com.emanuel5014.trainable.sharedui.resources.past_time_new_sets
import com.emanuel5014.trainable.sharedui.resources.past_time_title
import com.emanuel5014.trainable.ui.components.deload.DeloadBadge
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetRowSeparator
import com.emanuel5014.trainable.ui.redesign.SheetRows
import com.emanuel5014.trainable.ui.redesign.SheetTitle
import com.emanuel5014.trainable.ui.redesign.SmallBadge
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.screens.history.displayText
import com.emanuel5014.trainable.ui.util.DateFormatter
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.merge
import org.jetbrains.compose.resources.stringResource

/**
 * A past time an exercise was done, one the quick workout picker can add it from: the sets of one run of it in a finished
 * workout (an exercise done twice in a workout gives two). Newest first, as [ofStrength] and [ofCardio] list them.
 */
sealed interface PastTime {
    val sessionId: Int
    val timestamp: Long
    val title: WorkoutTitle
    val isDeload: Boolean

    /** [sets]: the completed sets of the run, warm-ups included, in the order done. */
    data class Strength(
        override val sessionId: Int,
        override val timestamp: Long,
        override val title: WorkoutTitle,
        override val isDeload: Boolean,
        val sets: List<SetLogEntity>
    ) : PastTime {
        val workingSets: List<SetLogEntity> get() = sets.filterNot { it.isWarmup }
    }

    data class Cardio(
        override val sessionId: Int,
        override val timestamp: Long,
        override val title: WorkoutTitle,
        override val isDeload: Boolean,
        val sets: List<CardioLogEntity>
    ) : PastTime

    companion object {
        /** How many past times the sheet offers: enough to go back a few weeks without scrolling far. */
        const val SHOWN = 6

        fun ofStrength(history: ExerciseHistory): List<PastTime> = history.performances.asSequence()
            .flatMap { performance ->
                performance.groups.asSequence().map { run ->
                    Strength(performance.sessionId, performance.timestamp, performance.title, performance.isDeload, run)
                }
            }
            .filter { it.workingSets.isNotEmpty() }
            .take(SHOWN)
            .toList()

        fun ofCardio(history: CardioHistory): List<PastTime> = history.performances.asSequence()
            .flatMap { performance ->
                performance.runs.asSequence().map { run ->
                    Cardio(performance.sessionId, performance.timestamp, performance.title, performance.isDeload, run)
                }
            }
            .take(SHOWN)
            .toList()
    }
}

/**
 * "Which time to repeat?": the last times [exerciseName] was done, newest first, each with its sets, RPE and first note. A
 * tap adds the exercise like that time; [onNewSets] asks sets and reps as a tap on the row of the picker does, and
 * [onDetails] opens the exercise's page. [times] is null while it is read.
 */
@Composable
fun PastTimeSheet(
    exerciseName: String,
    times: List<PastTime>?,
    weightUnit: String,
    onAdd: (PastTime) -> Unit,
    onNewSets: () -> Unit,
    onDetails: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = rememberRedesignColors()
    RedesignSheet(
        colors = colors,
        onDismiss = onDismiss,
        header = { SheetTitle(exerciseName, stringResource(Res.string.past_time_title), colors) },
        footer = {
            SheetButton(stringResource(Res.string.past_time_details), colors, Modifier.weight(1f), icon = Icons.Outlined.Info, height = 56.dp, onClick = onDetails)
            SheetButton(stringResource(Res.string.past_time_new_sets), colors, Modifier.weight(1f), icon = Icons.Rounded.Add, height = 56.dp, onClick = onNewSets)
        }
    ) {
        if (times == null) Box(Modifier.fillMaxWidth().heightIn(min = 120.dp), contentAlignment = Alignment.Center) { GymLoadingIndicator() }
        else SheetRows(colors) {
            times.forEachIndexed { index, time ->
                if (index > 0) SheetRowSeparator(colors, inset = 16.dp)
                PastTimeRow(time, isLast = index == 0, weightUnit, colors) { onAdd(time) }
            }
        }
    }
}

@Composable
private fun PastTimeRow(time: PastTime, isLast: Boolean, weightUnit: String, colors: RedesignColors, onClick: () -> Unit) {
    val rpeScale = LocalRpeSettings.current.scale
    val rpeText = LocalPrescriptionText.current
    val (setsLine, rpes, note) = when (time) {
        is PastTime.Strength -> Triple(
            time.workingSets.map { setValueText(it, weightUnit).keepTogether() }.joinToString(" · "),
            time.workingSets.mapNotNull { it.rpe },
            time.sets.firstNotNullOfOrNull { it.note?.takeIf(String::isNotBlank) }
        )
        is PastTime.Cardio -> Triple(
            time.sets.map { cardioSetValueText(it).keepTogether() }.joinToString(" · "),
            time.sets.mapNotNull { it.rpe },
            time.sets.firstNotNullOfOrNull { it.note?.takeIf(String::isNotBlank) }
        )
    }
    val rpeLine = rpes.map { rpeText.rpeBadge(it, rpeScale) }.distinct().joinToString(" · ").takeIf { it.isNotEmpty() }
    val quiet = LocalTextStyle.current.merge(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, color = colors.onVariant)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isLast) colors.track else Color.Transparent)
            .redesignPress(role = Role.Button, onClickLabel = stringResource(Res.string.past_time_add), onClick = onClick)
            .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    DateFormatter.format(time.timestamp), fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = colors.onVariant,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isLast) SmallBadge(stringResource(Res.string.past_time_last), colors, strong = true)
                if (time.isDeload) DeloadBadge()
            }
            Text(
                time.title.displayText(), fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold, color = colors.on, maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(setsLine, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, color = colors.on)
            rpeLine?.let { Text(it, style = quiet) }
            note?.let {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Rounded.Notes, contentDescription = null, tint = colors.onVariant, modifier = Modifier.size(15.dp))
                    Text(it, style = quiet, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        Box(Modifier.size(40.dp).background(if (isLast) colors.action else colors.track, CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Add, contentDescription = null, tint = if (isLast) colors.onAction else colors.on, modifier = Modifier.size(22.dp))
        }
    }
}

/** A set on one line: the list breaks between sets ("67,5 kg × 4 · …"), never inside one. */
private fun String.keepTogether(): String = replace(' ', '\u00A0')
