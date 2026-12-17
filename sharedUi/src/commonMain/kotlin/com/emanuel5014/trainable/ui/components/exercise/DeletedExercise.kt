package com.emanuel5014.trainable.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.deleted_exercise_message
import com.emanuel5014.trainable.sharedui.resources.deleted_exercise_restore
import com.emanuel5014.trainable.sharedui.resources.deleted_exercise_title
import com.emanuel5014.trainable.sharedui.resources.deleted_exercises_message
import com.emanuel5014.trainable.sharedui.resources.exercise_deleted_badge
import com.emanuel5014.trainable.sharedui.resources.not_now
import com.emanuel5014.trainable.ui.redesign.DialogButtons
import com.emanuel5014.trainable.ui.redesign.RedesignDialog
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.theme.SurfaceContainerHigh
import org.jetbrains.compose.resources.stringResource

/** Marks an exercise the user deleted from the exercise list while a routine or a workout still has it. */
@Composable
fun DeletedExercisePill(modifier: Modifier = Modifier, containerColor: Color = SurfaceContainerHigh) {
    PrescriptionPill(text = stringResource(Res.string.exercise_deleted_badge), modifier = modifier, containerColor = containerColor)
}

/**
 * Offers to put [exerciseNames], exercises deleted from the list that a routine or workout still uses, back into the
 * exercise list. [onSkip] carries on without them, [onDismiss] drops whatever the user was doing.
 */
@Composable
fun RestoreExerciseDialog(
    exerciseNames: List<String>,
    onRestore: () -> Unit,
    onSkip: () -> Unit,
    onDismiss: () -> Unit,
    skipLabel: String = stringResource(Res.string.not_now)
) {
    val colors = rememberRedesignColors()
    RedesignDialog(
        title = stringResource(Res.string.deleted_exercise_title), colors = colors, onDismiss = onDismiss,
        text = if (exerciseNames.size == 1) stringResource(Res.string.deleted_exercise_message, exerciseNames.first())
        else stringResource(Res.string.deleted_exercises_message, exerciseNames.joinToString(", "))
    ) { DialogButtons(stringResource(Res.string.deleted_exercise_restore), colors, onDismiss = onSkip, onConfirm = onRestore, dismissLabel = skipLabel) }
}
