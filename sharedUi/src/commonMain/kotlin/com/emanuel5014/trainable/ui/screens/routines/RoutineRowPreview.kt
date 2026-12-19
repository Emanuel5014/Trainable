package com.emanuel5014.trainable.ui.screens.routines

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.domain.prescription.PrescriptionLabels
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.archive
import com.emanuel5014.trainable.sharedui.resources.dashboard_live_more_exercises
import com.emanuel5014.trainable.sharedui.resources.delete
import com.emanuel5014.trainable.sharedui.resources.edit
import com.emanuel5014.trainable.sharedui.resources.history_select
import com.emanuel5014.trainable.sharedui.resources.home_start_workout
import com.emanuel5014.trainable.sharedui.resources.routines_reorder
import com.emanuel5014.trainable.sharedui.resources.unarchive
import com.emanuel5014.trainable.ui.redesign.PreviewAction
import com.emanuel5014.trainable.ui.redesign.PreviewExercise
import com.emanuel5014.trainable.ui.redesign.PreviewExercises
import com.emanuel5014.trainable.ui.redesign.PreviewFinger
import com.emanuel5014.trainable.ui.redesign.PreviewSeparator
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RowPreview
import com.emanuel5014.trainable.ui.screens.dashboard.RoutineContents
import com.emanuel5014.trainable.ui.screens.dashboard.exerciseLine
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** The exercises listed before "+N": the actions need the room. */
private const val PREVIEW_EXERCISES = 3

/** What can be done with a held routine; null for what makes no sense on it. */
internal class RoutineRowActions(
    val start: (() -> Unit)?,
    val edit: () -> Unit,
    val select: () -> Unit,
    val reorder: (() -> Unit)?,
    val archive: () -> Unit,
    val delete: () -> Unit
)

/** A routine of the list held down: the row grows into its first exercises and the quick actions. */
@Composable
internal fun RoutineRowPreview(
    contents: RoutineContents,
    isArchived: Boolean,
    actions: RoutineRowActions,
    progress: Animatable<Float, AnimationVector1D>,
    from: () -> Rect?,
    languageCode: String,
    labels: PrescriptionLabels,
    colors: RedesignColors,
    line: @Composable () -> Unit,
    onClosed: () -> Unit,
    finger: PreviewFinger
) {
    RowPreview(
        progress = progress, from = from, colors = colors, line = line, onClosed = onClosed,
        // The row is as wide in the window as in its card, so nothing in it moves
        reach = 0.dp, headPadding = RoutineRowInset, finger = finger
    ) { close ->
        val exercises = contents.exercises
        if (exercises.isNotEmpty()) PreviewExercises(exercises.size.coerceAtMost(PREVIEW_EXERCISES)) { index ->
            val (exercise, plan) = exercises[index]
            PreviewExercise(
                number = index + 1,
                name = ExerciseTranslations.translate(exercise.exercise.nome, languageCode),
                meta = exerciseLine(exercise, plan, labels),
                colors = colors
            )
        }
        val more = exercises.size - PREVIEW_EXERCISES
        if (more > 0) Text(
            text = pluralStringResource(Res.plurals.dashboard_live_more_exercises, more, more),
            fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant,
            modifier = Modifier.padding(start = 24.dp, bottom = 12.dp)
        )
        PreviewSeparator(colors)
        if (isArchived) PreviewAction(Icons.Rounded.Unarchive, stringResource(Res.string.unarchive), colors, strong = true) { close(actions.archive) }
        else actions.start?.let { start ->
            PreviewAction(Icons.Rounded.PlayArrow, stringResource(Res.string.home_start_workout), colors, strong = true) { close(start) }
        }
        PreviewAction(Icons.Rounded.Edit, stringResource(Res.string.edit), colors) { close(actions.edit) }
        PreviewAction(Icons.Rounded.CheckCircle, stringResource(Res.string.history_select), colors) { close(actions.select) }
        actions.reorder?.let { reorder ->
            PreviewAction(Icons.Rounded.SwapVert, stringResource(Res.string.routines_reorder), colors) { close(reorder) }
        }
        if (!isArchived) PreviewAction(Icons.Rounded.Archive, stringResource(Res.string.archive), colors) { close(actions.archive) }
        PreviewAction(Icons.Rounded.Delete, stringResource(Res.string.delete), colors, tint = MaterialTheme.colorScheme.error) { close(actions.delete) }
    }
}
