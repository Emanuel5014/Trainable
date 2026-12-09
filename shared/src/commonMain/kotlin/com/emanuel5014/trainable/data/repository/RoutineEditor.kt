package com.emanuel5014.trainable.data.repository

import com.emanuel5014.trainable.data.local.entity.WorkoutPlanEntity
import com.emanuel5014.trainable.data.local.entity.isSystemPlan
import com.emanuel5014.trainable.data.local.relation.PlanWithDetails
import com.emanuel5014.trainable.domain.routine.DraftProblem
import com.emanuel5014.trainable.domain.routine.RoutineDraft
import com.emanuel5014.trainable.domain.routine.RoutineEditPlan
import com.emanuel5014.trainable.domain.routine.RoutineEditPlanner
import com.emanuel5014.trainable.domain.routine.RoutineFingerprint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** The routine as it was before a save, to put it back ([RoutineEditor.undo]). */
class RoutineSnapshot(val before: PlanWithDetails, val fingerprintAfter: String)

sealed interface RoutineEditResult {
    data class Saved(val fingerprint: String, val undo: RoutineSnapshot?) : RoutineEditResult

    /** The routine changed since it was read (on the phone, or from another browser). */
    data class Conflict(val fingerprint: String) : RoutineEditResult

    data class Invalid(val problems: List<DraftProblem>) : RoutineEditResult

    data object NotFound : RoutineEditResult
}

/**
 * Saves a whole routine at once for an editor outside the app (the web dashboard): the writes of
 * [RoutineEditPlanner] in one transaction, only over the routine the editor read ([RoutineFingerprint]), and the way
 * back to how it was. The app's own routine screen keeps its own step-by-step saves; both write the same rows the same
 * way (sets and reps of advanced exercises from the current week, supersets, order from 0).
 */
@OptIn(ExperimentalUuidApi::class)
class RoutineEditor(
    private val repository: WorkoutRepository,
    private val preferences: UserPreferencesRepository,
    private val transactions: TransactionRunner,
    private val newSupersetId: () -> String = { Uuid.random().toString() }
) {
    private val lock = Mutex()

    suspend fun read(planId: Int): PlanWithDetails? =
        repository.getPlanWithDetailsOnce(planId)?.takeIf { !it.plan.isSystemPlan }

    suspend fun save(planId: Int, baseFingerprint: String, draft: RoutineDraft): RoutineEditResult = lock.withLock {
        var plan: RoutineEditPlan? = null
        val result = transactions.run {
            val before = read(planId) ?: return@run RoutineEditResult.NotFound
            if (RoutineFingerprint.of(before) != baseFingerprint) return@run RoutineEditResult.Conflict(RoutineFingerprint.of(before))
            val edits = RoutineEditPlanner.plan(before, draft, newSupersetId)
            if (edits.problems.isNotEmpty()) return@run RoutineEditResult.Invalid(edits.problems)
            if (edits.isEmpty) return@run RoutineEditResult.Saved(baseFingerprint, null)
            write(edits)
            plan = edits
            val after = RoutineFingerprint.of(read(planId) ?: before)
            RoutineEditResult.Saved(after, RoutineSnapshot(before, after))
        }
        // As the app's editor: a new exercise's type is remembered for the next time it is added
        plan?.inserts?.forEach { preferences.rememberExerciseType(it.exerciseId, it.exerciseType) }
        result
    }

    private suspend fun write(plan: RoutineEditPlan) {
        plan.plan?.let { repository.updatePlan(it) }
        plan.deletes.forEach { repository.deletePlanExercise(it) }
        plan.inserts.forEach { repository.savePlanExercise(it) }
        if (plan.updates.isNotEmpty()) repository.savePlanExercises(plan.updates)
        plan.blocks.forEach { (id, byWeek) -> repository.savePlanExerciseBlocks(id, byWeek) }
    }

    /** Puts the routine back as it was before the save [snapshot] comes from, if nothing changed it since. */
    suspend fun undo(snapshot: RoutineSnapshot): RoutineEditResult = lock.withLock {
        transactions.run {
            val planId = snapshot.before.plan.id
            val current = read(planId) ?: return@run RoutineEditResult.NotFound
            if (RoutineFingerprint.of(current) != snapshot.fingerprintAfter) return@run RoutineEditResult.Conflict(RoutineFingerprint.of(current))
            val keep = snapshot.before.exercises.map { it.planExercise.id }.toSet()
            current.exercises.filter { it.planExercise.id !in keep }.forEach { repository.deletePlanExercise(it.planExercise) }
            repository.updatePlan(snapshot.before.plan)
            // Upsert with their ids: rows deleted by the save come back as they were (ids are never reused)
            repository.savePlanExercises(snapshot.before.exercises.map { it.planExercise })
            snapshot.before.exercises.forEach { repository.savePlanExerciseBlocks(it.planExercise.id, it.blocksByWeek) }
            RoutineEditResult.Saved(RoutineFingerprint.of(read(planId) ?: current), null)
        }
    }

    /** A new empty routine, last in the list as the app adds them; its id. */
    suspend fun create(name: String): Int = lock.withLock {
        val plans = repository.getAllPlans().first()
        val plan = WorkoutPlanEntity(
            userId = 1,
            nome = name.trim().take(RoutineEditPlanner.MAX_NAME),
            dataInizio = Clock.System.now().toEpochMilliseconds(),
            isActive = true,
            ordine = (plans.maxOfOrNull { it.ordine } ?: -1) + 1
        )
        repository.savePlan(plan).toInt()
    }

    /** Archives a routine or brings it back; false when there is no such routine. */
    suspend fun setArchived(planId: Int, archived: Boolean): Boolean = lock.withLock {
        val plan = repository.getPlanOnce(planId)?.takeIf { !it.isSystemPlan } ?: return@withLock false
        repository.setPlanActive(plan.id, !archived)
        true
    }
}
