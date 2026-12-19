package com.emanuel5014.trainable.ui.screens.dashboard

import com.emanuel5014.trainable.ui.redesign.PreviewFinger
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ListAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Rect
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.data.local.entity.TIME_AND_REPS
import com.emanuel5014.trainable.data.local.relation.PlanExerciseWithDetails
import com.emanuel5014.trainable.data.local.relation.PlanWithDetails
import com.emanuel5014.trainable.domain.prescription.PrescriptionFormatter
import com.emanuel5014.trainable.domain.prescription.PrescriptionLabels
import com.emanuel5014.trainable.domain.prescription.ResolvedPrescription
import com.emanuel5014.trainable.domain.prescription.TimeAndReps
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.cardio_free_form
import com.emanuel5014.trainable.sharedui.resources.cardio_min_format
import com.emanuel5014.trainable.sharedui.resources.home_rest
import com.emanuel5014.trainable.sharedui.resources.home_start_workout
import com.emanuel5014.trainable.sharedui.resources.open_routine
import com.emanuel5014.trainable.sharedui.resources.routine_exercises_count
import com.emanuel5014.trainable.sharedui.resources.routine_sets_count
import com.emanuel5014.trainable.sharedui.resources.share
import com.emanuel5014.trainable.sharedui.resources.time_reps_value
import com.emanuel5014.trainable.ui.components.distanceTargetText
import com.emanuel5014.trainable.ui.redesign.PreviewAction
import com.emanuel5014.trainable.ui.redesign.PreviewExercise
import com.emanuel5014.trainable.ui.redesign.PreviewExercises
import com.emanuel5014.trainable.ui.redesign.PreviewSeparator
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RowPreview
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** What a routine holds in the week it is at: its exercises, without the ones that week skips, and its sets. */
internal class RoutineContents(val exercises: List<Pair<PlanExerciseWithDetails, ResolvedPrescription>>) {
    val sets: Int = exercises.sumOf { (exercise, plan) ->
        if (plan is ResolvedPrescription.Blocks) plan.blocks.sumOf { it.effectiveSets } else exercise.planExercise.serieTarget
    }

    companion object {
        /** [advanced] as in the routine's page: without advanced programming the weeks and their blocks do not count. */
        fun of(routine: PlanWithDetails, advanced: Boolean): RoutineContents = RoutineContents(
            routine.exercises.sortedBy { it.planExercise.ordine }
                .map { it to if (advanced) it.resolve(routine.plan.currentWeek) else ResolvedPrescription.Legacy }
                .filter { it.second !is ResolvedPrescription.Excluded }
        )
    }
}

/** "4 exercises · 13 sets". */
@Composable
internal fun RoutineContents.summary(): String =
    pluralStringResource(Res.plurals.routine_exercises_count, exercises.size, exercises.size) + " · " +
        pluralStringResource(Res.plurals.routine_sets_count, sets, sets)

/** "4 × 8 · Rest 90 s", or what the exercise's type counts instead of the reps. */
@Composable
internal fun exerciseLine(item: PlanExerciseWithDetails, plan: ResolvedPrescription, labels: PrescriptionLabels): String {
    val exercise = item.planExercise
    val rest = stringResource(Res.string.home_rest, exercise.recuperoTarget)
    if (plan is ResolvedPrescription.Blocks) {
        return PrescriptionFormatter.summary(plan.blocks, labels) + " · " + rest
    }
    val sets = "${exercise.serieTarget} × "
    return when (exercise.exerciseType) {
        "cardio" -> {
            val minutes = exercise.durataTargetSecondi?.let { it / 60 }?.takeIf { it > 0 }
            val distance = exercise.distanzaTargetKm?.takeIf { it > 0f }
            val target = listOfNotNull(
                minutes?.let { stringResource(Res.string.cardio_min_format, it) },
                distance?.let { distanceTargetText(it) }
            ).joinToString(" · ").ifEmpty { stringResource(Res.string.cardio_free_form) }
            if (exercise.serieTarget > 1) sets + target else target
        }
        "time_and_weight" -> {
            val seconds = exercise.durataTargetSecondi ?: exercise.repsTarget.filter { it.isDigit() }.toIntOrNull() ?: 45
            "$sets$seconds s · $rest"
        }
        TIME_AND_REPS -> sets + stringResource(
            Res.string.time_reps_value,
            exercise.durataTargetSecondi ?: TimeAndReps.DEFAULT_SECONDS,
            TimeAndReps.goalOf(exercise.repsTarget)
        ) + " · " + rest
        else -> "$sets${exercise.repsDisplay} · $rest"
    }
}

/** The suggested routine held down: its exercises and Start, Open and Share. */
@Composable
internal fun RoutinePreview(
    contents: RoutineContents,
    progress: Animatable<Float, AnimationVector1D>,
    from: () -> Rect?,
    languageCode: String,
    labels: PrescriptionLabels,
    colors: RedesignColors,
    line: @Composable () -> Unit,
    onStart: () -> Unit,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onClosed: () -> Unit,
    finger: PreviewFinger
) {
    RowPreview(progress = progress, from = from, colors = colors, line = line, onClosed = onClosed, finger = finger) { close ->
        PreviewExercises(contents.exercises.size) { index ->
            val (exercise, plan) = contents.exercises[index]
            PreviewExercise(
                number = index + 1,
                name = ExerciseTranslations.translate(exercise.exercise.nome, languageCode),
                meta = exerciseLine(exercise, plan, labels),
                colors = colors
            )
        }
        PreviewSeparator(colors)
        PreviewAction(Icons.Rounded.PlayArrow, stringResource(Res.string.home_start_workout), colors, strong = true) { close(onStart) }
        PreviewAction(Icons.AutoMirrored.Rounded.ListAlt, stringResource(Res.string.open_routine), colors) { close(onOpen) }
        PreviewAction(Icons.Rounded.Share, stringResource(Res.string.share), colors) { close(onShare) }
    }
}
