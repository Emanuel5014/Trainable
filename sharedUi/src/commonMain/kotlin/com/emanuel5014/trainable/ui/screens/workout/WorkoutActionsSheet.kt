package com.emanuel5014.trainable.ui.screens.workout

import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ListAlt
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DesignServices
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.Role
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.add_exercise
import com.emanuel5014.trainable.sharedui.resources.cancel_workout
import com.emanuel5014.trainable.sharedui.resources.edit_program
import com.emanuel5014.trainable.sharedui.resources.exercise_detail_open
import com.emanuel5014.trainable.sharedui.resources.live_card_exercise_of
import com.emanuel5014.trainable.sharedui.resources.organize_exercises
import com.emanuel5014.trainable.sharedui.resources.swap_exercise
import com.emanuel5014.trainable.sharedui.resources.warmup_timer
import com.emanuel5014.trainable.sharedui.resources.workout_exercise_list
import com.emanuel5014.trainable.sharedui.resources.workout_link_next
import com.emanuel5014.trainable.sharedui.resources.workout_more_actions
import com.emanuel5014.trainable.sharedui.resources.workout_overview_summary
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.SheetRow
import com.emanuel5014.trainable.ui.redesign.SheetRows
import com.emanuel5014.trainable.ui.redesign.SheetTitle
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.screens.history.displayText
import org.jetbrains.compose.resources.stringResource

/** What the three dots open: what can be done with the exercise on screen, then with the workout. */
@Composable
internal fun WorkoutActionsSheet(
    state: WorkoutState,
    ui: WorkoutScreenUiState,
    viewModel: WorkoutModel,
    languageCode: String,
    colors: RedesignColors,
    onOpenDetail: (Int) -> Unit
) {
    val index = state.currentExerciseIndex
    val exercise = state.currentExercise
    // The clock of an EMOM keeps its exercise and its place
    val still = state.emomRun == null
    RedesignSheet(
        colors, { ui.showActionsSheet = false },
        header = {
            if (exercise == null) SheetTitle(stringResource(Res.string.workout_more_actions), colors)
            else SheetTitle(
                stringResource(Res.string.live_card_exercise_of, index + 1, state.exercises.size),
                ExerciseTranslations.translate(exercise.exercise.nome, languageCode), colors
            )
        }
    ) { close ->
        fun then(action: () -> Unit): () -> Unit = {
            close()
            action()
        }
        if (exercise != null) SheetRows(colors) {
            if (still) SheetRow(Icons.Rounded.SwapHoriz, stringResource(Res.string.swap_exercise), colors, onClick = then { ui.showSwapExerciseSheet = true })
            val next = state.exercises.getOrNull(index + 1)
            if (next != null && !exercise.isCardio) {
                val linked = exercise.supersetId != null && exercise.supersetId == next.supersetId
                SheetRow(
                    if (linked) Icons.Rounded.LinkOff else Icons.Rounded.Link, stringResource(Res.string.workout_link_next), colors,
                    hint = ExerciseTranslations.translate(next.exercise.nome, languageCode), filled = linked,
                    onClick = then { viewModel.toggleSupersetWithNext(index) }
                )
            }
            if (exercise.canEditProgram) SheetRow(
                Icons.Rounded.DesignServices, stringResource(Res.string.edit_program), colors, onClick = then { ui.programEditFor = index }
            )
            SheetRow(Icons.Outlined.Info, stringResource(Res.string.exercise_detail_open), colors, onClick = then { onOpenDetail(exercise.exercise.id) })
        }
        val canAdd = state.allowsExerciseChanges
        val canList = state.exercises.size > 1 && still
        if (canAdd || canList || state.warmupTimerEnabled) SheetRows(colors) {
            if (canAdd) SheetRow(Icons.Rounded.Add, stringResource(Res.string.add_exercise), colors, onClick = then { ui.showAddExerciseSheet = true })
            if (canAdd && exercise != null) SheetRow(
                Icons.Rounded.SwapVert, stringResource(Res.string.organize_exercises), colors, onClick = then { ui.showOrganizeSheet = true }
            )
            if (canList) SheetRow(
                Icons.AutoMirrored.Rounded.ListAlt, stringResource(Res.string.workout_exercise_list), colors, onClick = then { ui.showExerciseList = true }
            )
            if (state.warmupTimerEnabled) SheetRow(Icons.Rounded.Timer, stringResource(Res.string.warmup_timer), colors, onClick = then {
                ui.warmupTimerDuration = state.lastWarmupSeconds
                ui.showWarmupTimerDialog = true
            })
        }
        SheetRows(colors) {
            SheetRow(Icons.Rounded.DeleteOutline, stringResource(Res.string.cancel_workout), colors, danger = true, onClick = then { ui.showCancelDialog = true })
        }
    }
}

/** Every exercise of the workout with how far along it is; a tap goes to it. */
@Composable
internal fun ExerciseListSheet(state: WorkoutState, languageCode: String, colors: RedesignColors, onSelect: (Int) -> Unit, onDismiss: () -> Unit) {
    RedesignSheet(
        colors, onDismiss,
        header = {
            SheetTitle(
                stringResource(
                    Res.string.workout_overview_summary, state.completedExercises, state.totalExercises,
                    state.exercises.sumOf { it.setsDone() }, state.exercises.sumOf { it.setsTotal() }
                ),
                state.title.displayText(), colors
            )
        }
    ) { close ->
        SheetRows(colors) {
            state.exercises.forEachIndexed { index, exercise ->
                OverviewRow(
                    index, exercise, index == state.currentExerciseIndex, languageCode, colors,
                    Modifier.redesignPress(role = Role.Button) {
                        onSelect(index)
                        close()
                    }
                )
            }
        }
    }
}
