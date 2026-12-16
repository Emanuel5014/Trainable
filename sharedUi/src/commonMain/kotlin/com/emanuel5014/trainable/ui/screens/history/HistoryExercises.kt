package com.emanuel5014.trainable.ui.screens.history

import androidx.compose.runtime.Composable
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.data.local.entity.CardioExerciseLogs
import com.emanuel5014.trainable.data.local.entity.ExerciseEntity
import com.emanuel5014.trainable.data.local.entity.SessionPrescriptionEditEntity
import com.emanuel5014.trainable.data.local.entity.forRun
import com.emanuel5014.trainable.data.local.entity.groupedByExercise
import com.emanuel5014.trainable.data.local.relation.SessionWithDetails
import com.emanuel5014.trainable.data.local.relation.SetWithExercise
import com.emanuel5014.trainable.domain.exercise.CardioNames
import com.emanuel5014.trainable.domain.session.WorkoutRecords
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.history_best_set
import com.emanuel5014.trainable.sharedui.resources.routine_sets_count
import com.emanuel5014.trainable.sharedui.resources.superset
import com.emanuel5014.trainable.ui.components.cardioSetValueText
import com.emanuel5014.trainable.ui.components.setValueText
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** One run of an exercise in a workout: the same exercise done again later is a run of its own. */
internal data class ExerciseWithSets(
    val exercise: ExerciseEntity,
    val sets: MutableList<SetWithExercise>
)

/** Exercise runs shown together: one run, or the runs of one superset. */
internal data class HistoryBlock(
    val supersetId: String?,
    val exercises: List<ExerciseWithSets>
)

/** A strength block or a cardio activity, in workout order. */
internal sealed interface UnifiedHistoryItem {
    val order: Int
    data class Strength(val block: HistoryBlock, override val order: Int) : UnifiedHistoryItem
    data class Cardio(val cardio: CardioExerciseLogs, override val order: Int) : UnifiedHistoryItem
}

/** What an opened workout shows: its exercise runs (for [forExerciseOf]) and the items in workout order. */
internal data class HistoryWorkoutItems(
    val runs: List<ExerciseWithSets>,
    val items: List<UnifiedHistoryItem>
)

/** The program edits made to one exercise of a session; an exercise done twice has the edits of each run on its own. */
internal fun List<SessionPrescriptionEditEntity>.forExerciseOf(block: ExerciseWithSets, all: List<ExerciseWithSets>) = forRun(
    exerciseId = block.exercise.id,
    order = block.sets.first().setLog.ordineEsercizio,
    runOrders = all.filter { it.exercise.id == block.exercise.id }.map { it.sets.first().setLog.ordineEsercizio }
)

/** Sets → exercise runs → superset blocks → items sorted together with the cardio activities. */
internal fun historyWorkoutItems(details: SessionWithDetails): HistoryWorkoutItems {
    val sortedSets = details.sets.sortedWith(
        compareBy(
            { it.setLog.ordineEsercizio },
            { it.setLog.numeroSerie }
        )
    )

    // 1. Group sets by exercise while preserving order
    val exercisesWithSets = mutableListOf<ExerciseWithSets>()
    sortedSets.forEach { setWithEx ->
        val existing = exercisesWithSets.find { it.exercise.id == setWithEx.exercise.id && it.sets.first().setLog.ordineEsercizio == setWithEx.setLog.ordineEsercizio }
        if (existing != null) {
            existing.sets.add(setWithEx)
        } else {
            exercisesWithSets.add(ExerciseWithSets(setWithEx.exercise, mutableListOf(setWithEx)))
        }
    }

    // 2. Group exercises into blocks by supersetId
    val blocks = mutableListOf<HistoryBlock>()
    var currentSupersetId: String? = null
    var currentBlock = mutableListOf<ExerciseWithSets>()

    exercisesWithSets.forEach { item ->
        val sid = item.sets.first().setLog.supersetId
        if (sid != null) {
            if (sid == currentSupersetId) {
                currentBlock.add(item)
            } else {
                if (currentBlock.isNotEmpty()) {
                    blocks.add(HistoryBlock(currentSupersetId, currentBlock.toList()))
                    currentBlock = mutableListOf()
                }
                currentSupersetId = sid
                currentBlock.add(item)
            }
        } else {
            if (currentBlock.isNotEmpty()) {
                blocks.add(HistoryBlock(currentSupersetId, currentBlock.toList()))
                currentBlock = mutableListOf()
            }
            currentSupersetId = null
            blocks.add(HistoryBlock(null, listOf(item)))
        }
    }
    if (currentBlock.isNotEmpty()) {
        blocks.add(HistoryBlock(currentSupersetId, currentBlock.toList()))
    }

    // 3. Strength blocks and cardio activities in workout order
    val unifiedItems = mutableListOf<UnifiedHistoryItem>()
    blocks.forEach { block ->
        val ord = block.exercises.firstOrNull()?.sets?.firstOrNull()?.setLog?.ordineEsercizio ?: 0
        unifiedItems.add(UnifiedHistoryItem.Strength(block, ord))
    }
    details.cardio.groupedByExercise().forEach { cardio ->
        unifiedItems.add(UnifiedHistoryItem.Cardio(cardio, cardio.order))
    }

    return HistoryWorkoutItems(runs = exercisesWithSets, items = unifiedItems.sortedBy { it.order })
}

/** One exercise of a workout as a single row: the preview and the workout sheet list these. */
internal class WorkoutExerciseLine(
    val name: String,
    val meta: String,
    /** The library exercise; null for a cardio activity linked to none. */
    val exerciseId: Int?,
    /** What the row stands for: one run of sets with the item it belongs to, or a cardio activity. */
    val run: ExerciseWithSets?,
    val cardio: CardioExerciseLogs?
)

/** The exercises of a workout in the order they were done, a superset as one row for each of its exercises. */
@Composable
internal fun workoutExerciseLines(
    workout: HistoryWorkoutItems,
    exercises: Map<Int, ExerciseEntity>,
    languageCode: String,
    weightUnit: String
): List<WorkoutExerciseLine> {
    val supersetLabel = stringResource(Res.string.superset)
    return workout.items.flatMap { item ->
        when (item) {
            is UnifiedHistoryItem.Strength -> item.block.exercises.map { run ->
                val count = pluralStringResource(Res.plurals.routine_sets_count, run.sets.size, run.sets.size)
                val best = WorkoutRecords.bestSet(run.sets.map { it.setLog })
                WorkoutExerciseLine(
                    name = ExerciseTranslations.translate(run.exercise.nome, languageCode),
                    meta = listOfNotNull(
                        supersetLabel.takeIf { item.block.supersetId != null && item.block.exercises.size > 1 },
                        count,
                        best?.let { stringResource(Res.string.history_best_set, setValueText(it, weightUnit)) }
                    ).joinToString(" · "),
                    exerciseId = run.exercise.id,
                    run = run,
                    cardio = null
                )
            }
            is UnifiedHistoryItem.Cardio -> listOf(
                WorkoutExerciseLine(
                    name = CardioNames.of(item.cardio.first, exercises, languageCode),
                    meta = if (item.cardio.sets.size > 1) pluralStringResource(Res.plurals.routine_sets_count, item.cardio.sets.size, item.cardio.sets.size)
                    else cardioSetValueText(item.cardio.first),
                    exerciseId = item.cardio.first.exerciseId,
                    run = null,
                    cardio = item.cardio
                )
            )
        }
    }
}
