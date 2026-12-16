package com.emanuel5014.trainable.ui.screens.dashboard

import com.emanuel5014.trainable.data.local.entity.ExerciseEntity
import com.emanuel5014.trainable.data.local.entity.PlanExerciseBlockEntity
import com.emanuel5014.trainable.data.local.entity.PlanExerciseEntity
import com.emanuel5014.trainable.data.local.entity.WorkoutPlanEntity
import com.emanuel5014.trainable.data.local.relation.PlanExerciseWithDetails
import com.emanuel5014.trainable.data.local.relation.PlanWithDetails
import kotlin.test.Test
import kotlin.test.assertEquals

class RoutineContentsTest {
    private fun exercise(id: Int, sets: Int, order: Int, excluded: String? = null, blocks: List<PlanExerciseBlockEntity> = emptyList()) =
        PlanExerciseWithDetails(
            PlanExerciseEntity(id = id, planId = 1, exerciseId = id, serieTarget = sets, repsTarget = "8", recuperoTarget = 90, ordine = order, excludedWeeks = excluded),
            ExerciseEntity(id = id, nome = "E$id", categoria = "Chest"), blocks
        )

    private val routine = PlanWithDetails(
        WorkoutPlanEntity(id = 1, userId = 1, nome = "Upper", dataInizio = 0, weeksCount = 4, currentWeek = 2),
        listOf(
            exercise(1, sets = 3, order = 2),
            exercise(2, sets = 4, order = 0, excluded = "2"),
            exercise(3, sets = 5, order = 1, blocks = listOf(
                PlanExerciseBlockEntity(planExerciseId = 3, week = 2, ordine = 0, sets = 1, reps = "3"),
                PlanExerciseBlockEntity(planExerciseId = 3, week = 2, ordine = 1, sets = 2, reps = "5")
            ))
        )
    )

    @Test
    fun plainRoutinesCountEverythingInOrder() {
        val contents = RoutineContents.of(routine, advanced = false)
        assertEquals(listOf(2, 3, 1), contents.exercises.map { it.first.planExercise.id })
        assertEquals(12, contents.sets)
    }

    @Test
    fun advancedRoutinesCountTheWeekTheyAreAt() {
        val contents = RoutineContents.of(routine, advanced = true)
        assertEquals(listOf(3, 1), contents.exercises.map { it.first.planExercise.id })
        assertEquals(6, contents.sets)
    }
}
