package com.emanuel5014.trainable.data.repository

import com.emanuel5014.trainable.data.local.dao.RunMove
import com.emanuel5014.trainable.data.local.relation.SessionWithDetails
import com.emanuel5014.trainable.data.local.relation.toJournal
import com.emanuel5014.trainable.domain.routine.DraftProblem
import com.emanuel5014.trainable.domain.session.WorkoutDraft
import com.emanuel5014.trainable.domain.session.WorkoutEditPlan
import com.emanuel5014.trainable.domain.session.WorkoutEditPlanner
import com.emanuel5014.trainable.domain.session.WorkoutFingerprint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** The workout as it was before a save, to put it back ([WorkoutEditor.undo]). */
class WorkoutSnapshot(val before: SessionWithDetails, val runMoves: List<RunMove>, val fingerprintAfter: String)

sealed interface WorkoutEditResult {
    data class Saved(val fingerprint: String, val undo: WorkoutSnapshot?) : WorkoutEditResult

    /** The workout changed since it was read (on the phone, or from another browser). */
    data class Conflict(val fingerprint: String) : WorkoutEditResult

    data class Invalid(val problems: List<DraftProblem>) : WorkoutEditResult

    /** No such workout, or it is still open: only a finished workout is edited this way. */
    data object NotFound : WorkoutEditResult
}

/**
 * Saves a whole past workout at once for an editor outside the app (the web dashboard): the writes of
 * [WorkoutEditPlanner] in one transaction, only over the workout the editor read ([WorkoutFingerprint]), and the way
 * back to how it was. The app's own edit screen keeps its step-by-step saves; both write the same rows the same way.
 */
@OptIn(ExperimentalUuidApi::class)
class WorkoutEditor(
    private val repository: WorkoutRepository,
    private val journal: JournalRepository,
    private val transactions: TransactionRunner,
    private val newSupersetId: () -> String = { Uuid.random().toString() }
) {
    private val lock = Mutex()

    /** A finished workout with everything in it; null for an open one. */
    suspend fun read(sessionId: Int): SessionWithDetails? =
        repository.getSessionWithDetails(sessionId).first()?.takeIf { it.session.isFinished }

    suspend fun save(sessionId: Int, baseFingerprint: String, draft: WorkoutDraft): WorkoutEditResult = lock.withLock {
        transactions.run {
            val before = read(sessionId) ?: return@run WorkoutEditResult.NotFound
            if (WorkoutFingerprint.of(before) != baseFingerprint) return@run WorkoutEditResult.Conflict(WorkoutFingerprint.of(before))
            val exercises = repository.getExercisesById().first()
            val edits = WorkoutEditPlanner.plan(before, draft, exercises, newSupersetId)
            if (edits.problems.isNotEmpty()) return@run WorkoutEditResult.Invalid(edits.problems)
            if (edits.isEmpty) return@run WorkoutEditResult.Saved(baseFingerprint, null)
            write(sessionId, edits)
            val after = WorkoutFingerprint.of(read(sessionId) ?: before)
            WorkoutEditResult.Saved(after, WorkoutSnapshot(before, edits.runMoves, after))
        }
    }

    private suspend fun write(sessionId: Int, plan: WorkoutEditPlan) {
        plan.details?.let { repository.updateSessionDetails(sessionId, it.name, it.timestamp, it.durationMs) }
        plan.deload?.let { repository.setSessionDeload(sessionId, it) }
        plan.journal?.let { journal.saveJournal(sessionId, it) }
        plan.setDeletes.forEach { repository.deleteSet(it) }
        plan.cardioDeletes.forEach { repository.deleteCardioLog(it) }
        // Orders and numbers first, so a new row finds the equipment its run is on (WorkoutRepository.logSet)
        if (plan.setUpdates.isNotEmpty()) repository.updateSetOrders(plan.setUpdates)
        plan.cardioUpdates.forEach { repository.updateCardioLog(it) }
        if (plan.runMoves.isNotEmpty()) repository.moveRunEdits(sessionId, plan.runMoves)
        plan.setInserts.forEach { repository.logSet(it) }
        plan.cardioInserts.forEach { repository.saveCardioLog(it) }
    }

    /** Puts the workout back as it was before the save [snapshot] comes from, if nothing changed it since. */
    suspend fun undo(snapshot: WorkoutSnapshot): WorkoutEditResult = lock.withLock {
        transactions.run {
            val sessionId = snapshot.before.session.id
            val current = read(sessionId) ?: return@run WorkoutEditResult.NotFound
            if (WorkoutFingerprint.of(current) != snapshot.fingerprintAfter) return@run WorkoutEditResult.Conflict(WorkoutFingerprint.of(current))
            val was = snapshot.before
            val s = was.session
            repository.updateSessionDetails(sessionId, s.noteSessione, s.timestamp, s.durationMs)
            if (current.session.isDeload != s.isDeload) repository.setSessionDeload(sessionId, s.isDeload)
            if (current.toJournal() != was.toJournal()) journal.saveJournal(sessionId, was.toJournal())

            val oldSets = was.sets.map { it.setLog }
            val keepSets = oldSets.map { it.id }.toSet()
            val nowSets = current.sets.map { it.setLog }
            nowSets.filter { it.id !in keepSets }.forEach { repository.deleteSet(it) }
            val presentSets = nowSets.map { it.id }.toSet()
            if (oldSets.any { it.id in presentSets }) repository.updateSetOrders(oldSets.filter { it.id in presentSets })
            // Rows the save deleted come back with their ids (ids are never reused: AUTOINCREMENT)
            oldSets.filter { it.id !in presentSets }.forEach { repository.logSet(it) }

            val keepCardio = was.cardio.map { it.id }.toSet()
            current.cardio.filter { it.id !in keepCardio }.forEach { repository.deleteCardioLog(it) }
            val presentCardio = current.cardio.map { it.id }.toSet()
            was.cardio.forEach { if (it.id in presentCardio) repository.updateCardioLog(it) else repository.saveCardioLog(it) }

            if (snapshot.runMoves.isNotEmpty()) {
                repository.moveRunEdits(sessionId, snapshot.runMoves.map { RunMove(it.exerciseId, it.to, it.from) })
            }
            WorkoutEditResult.Saved(WorkoutFingerprint.of(read(sessionId) ?: current), null)
        }
    }
}
