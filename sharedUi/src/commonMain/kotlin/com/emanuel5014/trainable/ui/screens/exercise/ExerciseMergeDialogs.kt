package com.emanuel5014.trainable.ui.screens.exercise

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CallMerge
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.data.local.dao.MergePreview
import com.emanuel5014.trainable.data.local.dao.MergePreviewKind
import com.emanuel5014.trainable.domain.exercise.ExerciseMergeInfo
import com.emanuel5014.trainable.domain.exercise.ExerciseMergeState
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.cancel
import com.emanuel5014.trainable.sharedui.resources.exercise_action_delete
import com.emanuel5014.trainable.sharedui.resources.exercise_action_hide
import com.emanuel5014.trainable.sharedui.resources.exercise_manage_delete_message
import com.emanuel5014.trainable.sharedui.resources.exercise_manage_hide_message
import com.emanuel5014.trainable.sharedui.resources.exercise_manage_hide_title
import com.emanuel5014.trainable.sharedui.resources.exercise_merge_confirm
import com.emanuel5014.trainable.sharedui.resources.exercise_merge_footer
import com.emanuel5014.trainable.sharedui.resources.exercise_merge_n_maxes
import com.emanuel5014.trainable.sharedui.resources.exercise_merge_n_others
import com.emanuel5014.trainable.sharedui.resources.exercise_merge_n_routines
import com.emanuel5014.trainable.sharedui.resources.exercise_merge_n_sets
import com.emanuel5014.trainable.sharedui.resources.exercise_merge_n_workouts
import com.emanuel5014.trainable.sharedui.resources.exercise_merge_nothing
import com.emanuel5014.trainable.sharedui.resources.exercise_merge_preview_title
import com.emanuel5014.trainable.sharedui.resources.exercise_merge_shared_warning
import com.emanuel5014.trainable.sharedui.resources.exercise_merge_undo
import com.emanuel5014.trainable.sharedui.resources.exercise_merge_undo_blocked
import com.emanuel5014.trainable.sharedui.resources.exercise_merged_in_row
import com.emanuel5014.trainable.sharedui.resources.exercise_merged_into_row
import com.emanuel5014.trainable.ui.redesign.DialogButtons
import com.emanuel5014.trainable.ui.redesign.RedesignCard
import com.emanuel5014.trainable.ui.redesign.RedesignDialog
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.screens.settings.settingsColors
import com.emanuel5014.trainable.ui.util.DateFormatter
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Asks to merge [loserName] into [winnerName], telling what will move. [preview] is null while it is being counted: the
 * button appears once the user can see what the merge does.
 */
@Composable
fun MergePreviewDialog(
    loserName: String,
    winnerName: String,
    preview: MergePreview?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = rememberRedesignColors()
    RedesignDialog(
        stringResource(Res.string.exercise_merge_preview_title, loserName, winnerName), colors, onDismiss,
        text = preview?.let { mergePreviewText(it, loserName) },
        body = {
            if (preview == null) Waiting()
            else Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (preview.sharedWorkouts > 0) Row(
                    Modifier.fillMaxWidth().background(colors.track, RoundedCornerShape(22.dp)).padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = colors.on, modifier = Modifier.padding(top = 1.dp).size(16.dp))
                    Text(
                        pluralStringResource(Res.plurals.exercise_merge_shared_warning, preview.sharedWorkouts, preview.sharedWorkouts), fontSize = 13.sp,
                        lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, color = colors.on
                    )
                }
                Text(
                    stringResource(Res.string.exercise_merge_footer, loserName), fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium,
                    color = colors.onVariant, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
                )
            }
        }
    ) {
        if (preview == null) SheetButton(stringResource(Res.string.cancel), colors, Modifier.fillMaxWidth(), height = 48.dp, onClick = onDismiss)
        else DialogButtons(stringResource(Res.string.exercise_merge_confirm), colors, onDismiss = onDismiss, onConfirm = onConfirm)
    }
}

/** Something is being counted. */
@Composable
private fun Waiting() = Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
    val colors = rememberRedesignColors()
    CircularProgressIndicator(Modifier.size(32.dp), strokeWidth = 3.dp, color = colors.accent, trackColor = colors.track)
}

@Composable
private fun mergePreviewText(preview: MergePreview, loserName: String): String {
    if (preview.isEmpty) return stringResource(Res.string.exercise_merge_nothing, loserName)
    return preview.counts().map { (kind, count) ->
        val plural = when (kind) {
            MergePreviewKind.SETS -> Res.plurals.exercise_merge_n_sets
            MergePreviewKind.WORKOUTS -> Res.plurals.exercise_merge_n_workouts
            MergePreviewKind.ROUTINES -> Res.plurals.exercise_merge_n_routines
            MergePreviewKind.MAXES -> Res.plurals.exercise_merge_n_maxes
            MergePreviewKind.OTHERS -> Res.plurals.exercise_merge_n_others
        }
        pluralStringResource(plural, count, count)
    }.joinToString(", ")
}

/**
 * Asks to take an exercise out of the library. A preset, or an exercise something still uses, is only hidden and can be
 * restored; [willBeDeleted] says it will be gone for good, null while that is being found out (no button until then).
 */
@Composable
fun RemoveExerciseDialog(
    name: String,
    willBeDeleted: Boolean?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = rememberRedesignColors()
    val forGood = willBeDeleted == true
    RedesignDialog(
        if (forGood) stringResource(Res.string.exercise_action_delete) else stringResource(Res.string.exercise_manage_hide_title, name), colors, onDismiss,
        text = when (willBeDeleted) {
            null -> null
            true -> stringResource(Res.string.exercise_manage_delete_message, name)
            false -> stringResource(Res.string.exercise_manage_hide_message)
        },
        body = if (willBeDeleted == null) ({ Waiting() }) else null
    ) {
        if (willBeDeleted == null) SheetButton(stringResource(Res.string.cancel), colors, Modifier.fillMaxWidth(), height = 48.dp, onClick = onDismiss)
        else DialogButtons(
            stringResource(if (forGood) Res.string.exercise_action_delete else Res.string.exercise_action_hide), colors, onDismiss = onDismiss,
            onConfirm = onConfirm, danger = forGood
        )
    }
}

/** What was merged into this exercise, or what it was merged into, each with the way back. */
@Composable
fun MergeRows(
    state: ExerciseMergeState,
    languageCode: String,
    onUndo: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (state.asWinner.isEmpty() && state.asLoser == null) return
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        state.asWinner.forEach { info ->
            val name = ExerciseTranslations.translate(info.otherName, languageCode)
            MergeCard(stringResource(Res.string.exercise_merged_in_row, name, DateFormatter.format(info.timestamp)), info, onUndo)
        }
        state.asLoser?.let { info ->
            MergeCard(stringResource(Res.string.exercise_merged_into_row, ExerciseTranslations.translate(info.otherName, languageCode)), info, onUndo)
        }
    }
}

@Composable
private fun MergeCard(text: String, info: ExerciseMergeInfo, onUndo: (Int) -> Unit) {
    val colors = settingsColors()
    // The button goes under the text: beside it, on a small screen with a large font, it takes the width and squeezes the text
    RedesignCard(body = colors.cardHigh, modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(start = 18.dp, end = 12.dp, top = 18.dp, bottom = 12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.CallMerge, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
            Text(text, fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold, color = colors.on, modifier = Modifier.weight(1f))
        }
        if (info.canUndo) SheetButton(
            stringResource(Res.string.exercise_merge_undo), colors, Modifier.padding(top = 12.dp).align(Alignment.End)
        ) { onUndo(info.mergeId) }
        // A later merge builds on this one: without the line the button would just be missing
        else Text(
            stringResource(Res.string.exercise_merge_undo_blocked), fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, color = colors.onVariant,
            modifier = Modifier.padding(start = 32.dp, top = 6.dp, bottom = 6.dp)
        )
    }
}
