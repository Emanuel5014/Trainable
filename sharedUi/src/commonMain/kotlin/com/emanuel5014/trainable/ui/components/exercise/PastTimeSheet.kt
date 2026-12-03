package com.emanuel5014.trainable.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import com.emanuel5014.trainable.ui.screens.history.displayText
import com.emanuel5014.trainable.ui.theme.OnPrimary
import com.emanuel5014.trainable.ui.theme.OnSurface
import com.emanuel5014.trainable.ui.theme.OnSurfaceVariant
import com.emanuel5014.trainable.ui.theme.Primary
import com.emanuel5014.trainable.ui.theme.SurfaceContainerHigh
import com.emanuel5014.trainable.ui.theme.SurfaceContainerHighest
import com.emanuel5014.trainable.ui.util.DateFormatter
import com.emanuel5014.trainable.ui.util.uppercaseUi
import org.jetbrains.compose.resources.stringResource
import com.emanuel5014.trainable.ui.theme.Surface as SurfaceColor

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
@OptIn(ExperimentalMaterial3Api::class)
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
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = SurfaceColor,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        // The list scrolls; the two buttons stay in sight under it
        Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 16.dp, end = 16.dp, bottom = 24.dp)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = exerciseName.uppercaseUi(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Black,
                        color = Primary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(Res.string.past_time_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = OnSurface
                    )
                }
                if (times == null) {
                    Box(modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Primary)
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(PickerRowGap)) {
                        times.forEachIndexed { index, time ->
                            PastTimeRow(
                                time = time,
                                isLast = index == 0,
                                weightUnit = weightUnit,
                                shape = pickerRowShape(index, times.size),
                                onClick = { onAdd(time) }
                            )
                        }
                    }
                }
            }
            Row(modifier = Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GymButton(
                    onClick = onNewSets,
                    modifier = Modifier.weight(1f),
                    containerColor = SurfaceContainerHigh,
                    contentColor = OnSurface,
                    height = 48
                ) {
                    Text(
                        stringResource(Res.string.past_time_new_sets).uppercaseUi(),
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                GymButton(
                    onClick = onDetails,
                    modifier = Modifier.weight(1f),
                    containerColor = SurfaceContainerHigh,
                    contentColor = Primary,
                    height = 48
                ) {
                    Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                    Box(modifier = Modifier.width(6.dp))
                    Text(
                        stringResource(Res.string.past_time_details).uppercaseUi(),
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun PastTimeRow(
    time: PastTime,
    isLast: Boolean,
    weightUnit: String,
    shape: androidx.compose.ui.graphics.Shape,
    onClick: () -> Unit
) {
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (isLast) SurfaceContainerHighest else SurfaceContainerHigh)
            .then(if (isLast) Modifier.border(BorderStroke(2.dp, Primary.copy(alpha = 0.45f)), shape) else Modifier)
            .clickable(role = Role.Button, onClickLabel = stringResource(Res.string.past_time_add), onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = DateFormatter.format(time.timestamp),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = OnSurface,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isLast) {
                    PrescriptionPill(
                        text = stringResource(Res.string.past_time_last).uppercaseUi(),
                        containerColor = Primary,
                        contentColor = OnPrimary,
                        emphasized = true
                    )
                }
                if (time.isDeload) DeloadBadge()
            }
            Text(
                text = time.title.displayText(),
                style = MaterialTheme.typography.labelSmall,
                color = Primary,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(text = setsLine, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = OnSurface)
            rpeLine?.let { Text(text = it, style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariant) }
            note?.let {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Notes,
                        contentDescription = null,
                        tint = OnSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = OnSurfaceVariant,
                        fontStyle = FontStyle.Italic,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(if (isLast) Primary else SurfaceColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, tint = if (isLast) OnPrimary else Primary)
        }
    }
}

/** A set on one line: the list breaks between sets ("67,5 kg × 4 · …"), never inside one. */
private fun String.keepTogether(): String = replace(' ', '\u00A0')
