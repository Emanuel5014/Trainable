package com.emanuel5014.trainable.domain.session

import com.emanuel5014.trainable.data.local.dao.RunMove
import com.emanuel5014.trainable.data.local.entity.CardioLogEntity
import com.emanuel5014.trainable.data.local.entity.ExerciseEntity
import com.emanuel5014.trainable.data.local.entity.SetLogEntity
import com.emanuel5014.trainable.data.local.entity.SetLogKind
import com.emanuel5014.trainable.data.local.entity.WorkoutSessionEntity
import com.emanuel5014.trainable.data.local.entity.isSystemPlan
import com.emanuel5014.trainable.data.local.entity.isTimeAndReps
import com.emanuel5014.trainable.data.local.entity.nextSet
import com.emanuel5014.trainable.data.local.entity.repsRange
import com.emanuel5014.trainable.data.local.entity.withRepsRange
import com.emanuel5014.trainable.data.local.relation.SessionWithDetails
import com.emanuel5014.trainable.data.local.relation.toJournal
import com.emanuel5014.trainable.domain.csvimport.ResolvedExercise
import com.emanuel5014.trainable.domain.journal.SessionJournal
import com.emanuel5014.trainable.domain.routine.DraftProblem

// A past workout edited outside the app (the web dashboard): the whole workout as the editor holds it, and the writes
// that turn the workout as read into it. The rules are those of the app's edit screen (EditWorkoutModel): runs of an
// exercise told apart by their order, sets numbered from 1, a set added to an exercise repeating what the one before
// it was done against, supersets as neighbours sharing an id, the program edits of a run following it when it moves.

/** The workout as the editor wants it. Items are in the order they were done: strength runs and cardio together. */
data class WorkoutDraft(
    /** What the name field holds; it started from [WorkoutEditPlanner.shownName]. */
    val name: String,
    val timestamp: Long,
    val durationMs: Long?,
    val deload: Boolean,
    /** Null leaves the journal as it is (the journal is off, or the editor did not show it). */
    val journal: SessionJournal?,
    val items: List<WorkoutDraftItem>
)

sealed interface WorkoutDraftItem

/** One run of a strength exercise (weights, holds, time and reps). No sets left removes it. */
data class DraftRun(
    val exerciseId: Int,
    /** The order the run had when it was read; null for a run added in the editor. */
    val fromOrder: Int?,
    /** For a run added in the editor: strength, time_and_reps or time_and_weight. */
    val type: String = "strength",
    /** Neighbouring runs with the same key are a superset. */
    val supersetKey: String? = null,
    val sets: List<DraftSet>
) : WorkoutDraftItem

data class DraftSet(
    /** The row it was read from; null for a set added in the editor. */
    val id: Int?,
    val weightKg: Float,
    val reps: Int,
    /** Only for a timed set. */
    val durationSeconds: Int? = null,
    val rpe: Float? = null,
    val isWarmup: Boolean = false,
    val note: String? = null
)

/** One cardio exercise. No sets left removes it. */
data class DraftCardio(
    /** The exercise it is linked to; for one added in the editor it must be given. */
    val exerciseId: Int?,
    val sets: List<DraftCardioSet>
) : WorkoutDraftItem

data class DraftCardioSet(
    val id: Int?,
    val seconds: Int,
    val km: Float,
    val rpe: Float? = null,
    val note: String? = null
)

/** The name, date and duration the details row gets (only these columns are written). */
data class SessionDetailsChange(val name: String?, val timestamp: Long, val durationMs: Long?)

/** The writes a draft comes to. Nothing is written when [problems] is not empty. */
data class WorkoutEditPlan(
    val details: SessionDetailsChange? = null,
    val deload: Boolean? = null,
    val journal: SessionJournal? = null,
    val setUpdates: List<SetLogEntity> = emptyList(),
    val setInserts: List<SetLogEntity> = emptyList(),
    val setDeletes: List<SetLogEntity> = emptyList(),
    val cardioUpdates: List<CardioLogEntity> = emptyList(),
    val cardioInserts: List<CardioLogEntity> = emptyList(),
    val cardioDeletes: List<CardioLogEntity> = emptyList(),
    /** Runs that got a new order: their program edits go with them. */
    val runMoves: List<RunMove> = emptyList(),
    val problems: List<DraftProblem> = emptyList()
) {
    val isEmpty: Boolean
        get() = details == null && deload == null && journal == null && setUpdates.isEmpty() && setInserts.isEmpty() &&
            setDeletes.isEmpty() && cardioUpdates.isEmpty() && cardioInserts.isEmpty() && cardioDeletes.isEmpty() && runMoves.isEmpty()
}

object WorkoutEditPlanner {
    const val MAX_NAME = 100
    const val MAX_NOTE = 1000
    const val MAX_WEIGHT_KG = 2000f
    const val MAX_REPS = 9999
    const val MAX_SECONDS = 24 * 3600
    const val MAX_KM = 1000f
    const val MAX_DURATION_MS = 48L * 3600 * 1000

    /** What the name field starts with, as the app's details sheet: no routine and no name of its own leaves it empty. */
    fun shownName(details: SessionWithDetails): String =
        details.session.noteSessione?.takeIf { it.isNotBlank() } ?: if (details.plan.isSystemPlan) "" else details.plan.nome

    /**
     * The writes that turn [before] into [draft]. [exercises] has every exercise by id (a cardio row stores the name of
     * its exercise; a new run must be of a known, non-cardio one). Problems are given by item index (-1 for the workout
     * itself) and field, the field of a set as `s<k>.<name>` with k its place in the item.
     */
    fun plan(
        before: SessionWithDetails,
        draft: WorkoutDraft,
        exercises: Map<Int, ExerciseEntity>,
        newSupersetId: () -> String
    ): WorkoutEditPlan {
        val problems = mutableListOf<DraftProblem>()
        val session = before.session
        val beforeSets = before.sets.map { it.setLog }.associateBy { it.id }
        val beforeCardio = before.cardio.associateBy { it.id }

        // The workout itself
        if (draft.name.trim().length > MAX_NAME) problems += DraftProblem(-1, "name", "invalid")
        if (draft.timestamp <= 0L) problems += DraftProblem(-1, "timestamp", "invalid")
        if (draft.durationMs != null && draft.durationMs !in 0L..MAX_DURATION_MS) problems += DraftProblem(-1, "duration", "invalid")
        val name = SessionName.toSave(draft.name, shownName(before), session.noteSessione, before.plan.nome)
        val details = SessionDetailsChange(name, draft.timestamp, draft.durationMs)
            .takeIf { it.name != session.noteSessione || it.timestamp != session.timestamp || it.durationMs != session.durationMs }
        val deload = draft.deload.takeIf { it != session.isDeload }
        val journal = draft.journal?.cleaned()?.takeIf { it != before.toJournal().cleaned() }

        // Supersets: neighbouring runs with the same key; the id a group had is kept, a key used twice gets a new one
        val groupIds = arrayOfNulls<String>(draft.items.size)
        val usedIds = mutableSetOf<String>()
        var start = 0
        while (start < draft.items.size) {
            val key = (draft.items[start] as? DraftRun)?.takeIf { it.sets.isNotEmpty() }?.supersetKey
            var end = start + 1
            if (key != null) {
                while (end < draft.items.size) {
                    val next = draft.items[end] as? DraftRun ?: break
                    if (next.sets.isEmpty() || next.supersetKey != key) break
                    end++
                }
            }
            if (key != null && end - start >= 2) {
                val known = (start until end).flatMap { i ->
                    (draft.items[i] as DraftRun).sets.mapNotNull { s -> s.id?.let { beforeSets[it]?.supersetId } }
                }.toSet()
                val id = if (key in known && key !in usedIds) key else newSupersetId()
                usedIds += id
                for (i in start until end) groupIds[i] = id
            }
            start = end
        }

        val seenSets = mutableSetOf<Int>()
        val seenCardio = mutableSetOf<Int>()
        val setUpdates = mutableListOf<SetLogEntity>()
        val setInserts = mutableListOf<SetLogEntity>()
        val cardioUpdates = mutableListOf<CardioLogEntity>()
        val cardioInserts = mutableListOf<CardioLogEntity>()
        val runMoves = mutableListOf<RunMove>()

        draft.items.forEachIndexed { index, item ->
            when (item) {
                is DraftRun -> {
                    if (item.sets.isEmpty()) return@forEachIndexed
                    val exercise = exercises[item.exerciseId]
                    val runRows = item.fromOrder?.let { order ->
                        beforeSets.values.filter { it.exerciseId == item.exerciseId && it.ordineEsercizio == order }
                    }.orEmpty()
                    if (item.fromOrder == null) {
                        if (exercise == null) problems += DraftProblem(index, "exercise", "unknown")
                        else if (exercise.isCardio) problems += DraftProblem(index, "exercise", "cardio")
                    } else if (runRows.isEmpty()) {
                        problems += DraftProblem(index, "exercise", "gone")
                    }
                    if (item.fromOrder != null && item.fromOrder != index) runMoves += RunMove(item.exerciseId, item.fromOrder, index)
                    val supersetId = groupIds[index]
                    val newKind = SetLogKind.ofExerciseType(item.type)
                    // A set added after others repeats what the last one before it was done against
                    var template: SetLogEntity? = null
                    item.sets.forEachIndexed { k, d ->
                        checkSet(d, index, k, problems)
                        val number = k + 1
                        val id = d.id
                        if (id != null) {
                            val b = beforeSets[id]
                            if (b == null || b.exerciseId != item.exerciseId || b.ordineEsercizio != item.fromOrder || !seenSets.add(id)) {
                                problems += DraftProblem(index, "s$k", "gone")
                                return@forEachIndexed
                            }
                            template = b
                            val timed = b.durataSecondi != null || b.isTimeAndReps
                            val updated = b.copy(
                                pesoSollevato = if (b.isTimeAndReps) 0f else d.weightKg,
                                repsEffettive = d.reps,
                                durataSecondi = if (timed) d.durationSeconds ?: b.durataSecondi ?: 0 else null,
                                rpe = d.rpe,
                                isWarmup = d.isWarmup,
                                note = d.note?.trim()?.takeIf { it.isNotEmpty() },
                                numeroSerie = number,
                                ordineEsercizio = index,
                                supersetId = supersetId
                            )
                            if (updated != b) setUpdates += updated
                        } else {
                            setInserts += newSet(d, template, newKind, before.session.id, item.exerciseId, number, index, supersetId)
                        }
                    }
                }
                is DraftCardio -> {
                    if (item.sets.isEmpty()) return@forEachIndexed
                    var template: CardioLogEntity? = null
                    item.sets.forEachIndexed { k, d ->
                        checkCardio(d, index, k, problems)
                        val number = k + 1
                        val note = d.note?.trim()?.takeIf { it.isNotEmpty() }
                        val id = d.id
                        if (id != null) {
                            val b = beforeCardio[id]
                            if (b == null || b.exerciseId != item.exerciseId || !seenCardio.add(id)) {
                                problems += DraftProblem(index, "s$k", "gone")
                                return@forEachIndexed
                            }
                            template = b
                            val updated = b.copy(durataSecondi = d.seconds, distanza = d.km, rpe = d.rpe, note = note, numeroSerie = number, ordineEsercizio = index)
                            if (updated != b) cardioUpdates += updated
                        } else {
                            val from = template
                            val row = if (from != null) {
                                from.nextSet(number)
                            } else {
                                val exercise = item.exerciseId?.let { exercises[it] }
                                if (exercise == null || !exercise.isCardio) {
                                    problems += DraftProblem(index, "exercise", if (exercise == null) "unknown" else "not_cardio")
                                    return@forEachIndexed
                                }
                                CardioLogEntity(
                                    sessionId = before.session.id,
                                    categoria = exercise.nome,
                                    distanza = 0f,
                                    durataSecondi = 0,
                                    timestamp = draft.timestamp,
                                    exerciseId = exercise.id
                                )
                            }
                            cardioInserts += row.copy(
                                id = 0, durataSecondi = d.seconds, distanza = d.km, rpe = d.rpe, note = note,
                                numeroSerie = number, ordineEsercizio = index, isCompleted = true
                            )
                        }
                    }
                }
            }
        }

        if (problems.isNotEmpty()) return WorkoutEditPlan(problems = problems)
        return WorkoutEditPlan(
            details = details,
            deload = deload,
            journal = journal,
            setUpdates = setUpdates,
            setInserts = setInserts,
            setDeletes = beforeSets.values.filter { it.id !in seenSets }.sortedBy { it.id },
            cardioUpdates = cardioUpdates,
            cardioInserts = cardioInserts,
            cardioDeletes = beforeCardio.values.filter { it.id !in seenCardio }.sortedBy { it.id },
            runMoves = runMoves
        )
    }

    private val ExerciseEntity.isCardio: Boolean get() = categoria.trim().equals(ResolvedExercise.CARDIO, ignoreCase = true)

    /** A set added in the editor: after another set of the run, as the app's "add set"; in a new run, of [kind]. */
    private fun newSet(
        d: DraftSet,
        template: SetLogEntity?,
        kind: SetLogKind,
        sessionId: Int,
        exerciseId: Int,
        number: Int,
        order: Int,
        supersetId: String?
    ): SetLogEntity {
        val rowKind = when {
            template == null -> kind
            template.isTimeAndReps -> SetLogKind.TIME_AND_REPS
            template.durataSecondi != null -> SetLogKind.TIME_AND_WEIGHT
            else -> SetLogKind.STRENGTH
        }
        var row = SetLogEntity(
            sessionId = sessionId,
            exerciseId = exerciseId,
            pesoSollevato = if (rowKind == SetLogKind.TIME_AND_REPS) 0f else d.weightKg,
            repsEffettive = d.reps,
            numeroSerie = number,
            ordineEsercizio = order,
            supersetId = supersetId,
            rpe = d.rpe,
            isWarmup = d.isWarmup,
            note = d.note?.trim()?.takeIf { it.isNotEmpty() },
            durataSecondi = if (rowKind.isTimed) d.durationSeconds ?: template?.durataSecondi ?: 45 else null,
            exerciseType = template?.exerciseType ?: rowKind.rowType
        )
        if (template != null && template.blockIndex == null) {
            // A plain exercise done against a rep range keeps that range
            row = row.withRepsRange(template.repsRange)
        }
        if (template != null && template.blockIndex != null && template.repMode != "total") {
            // An advanced exercise repeats the prescription of the set before
            row = row.copy(
                targetPercent = template.targetPercent,
                targetRpe = template.targetRpe,
                targetReps = template.targetReps,
                repMode = template.repMode,
                blockIndex = template.blockIndex,
                techniques = template.techniques,
                isExtra = template.isExtra
            )
        }
        return row
    }

    private fun checkSet(d: DraftSet, index: Int, k: Int, problems: MutableList<DraftProblem>) {
        if (!d.weightKg.isFinite() || d.weightKg < 0f || d.weightKg > MAX_WEIGHT_KG) problems += DraftProblem(index, "s$k.weight", "invalid")
        if (d.reps !in 0..MAX_REPS) problems += DraftProblem(index, "s$k.reps", "invalid")
        if (d.durationSeconds != null && d.durationSeconds !in 0..MAX_SECONDS) problems += DraftProblem(index, "s$k.duration", "invalid")
        if (d.rpe != null && (!d.rpe.isFinite() || d.rpe < 0f || d.rpe > 10f)) problems += DraftProblem(index, "s$k.rpe", "invalid")
        if ((d.note?.length ?: 0) > MAX_NOTE) problems += DraftProblem(index, "s$k.note", "invalid")
    }

    private fun checkCardio(d: DraftCardioSet, index: Int, k: Int, problems: MutableList<DraftProblem>) {
        if (d.seconds !in 0..MAX_SECONDS) problems += DraftProblem(index, "s$k.duration", "invalid")
        if (!d.km.isFinite() || d.km < 0f || d.km > MAX_KM) problems += DraftProblem(index, "s$k.distance", "invalid")
        if (d.rpe != null && (!d.rpe.isFinite() || d.rpe < 0f || d.rpe > 10f)) problems += DraftProblem(index, "s$k.rpe", "invalid")
        if ((d.note?.length ?: 0) > MAX_NOTE) problems += DraftProblem(index, "s$k.note", "invalid")
    }
}

/** Tells two readings of a workout apart: a save over a workout that changed since it was read is refused. */
object WorkoutFingerprint {
    fun of(details: SessionWithDetails): String {
        val s: WorkoutSessionEntity = details.session
        val text = buildString {
            append(s.id).append('|').append(s.planId).append('|').append(s.timestamp).append('|').append(s.noteSessione).append('|')
                .append(s.isFinished).append('|').append(s.durationMs).append('|').append(s.programWeek).append('|')
                .append(s.journalNote).append('|').append(s.rating).append('|').append(s.isDeload).append('\n')
            details.tags.map { it.id }.sorted().forEach { append(it).append(',') }
            append('\n')
            details.sets.map { it.setLog }.sortedBy { it.id }.forEach { append(it.toString()).append('\n') }
            details.cardio.sortedBy { it.id }.forEach { append(it.toString()).append('\n') }
            details.prescriptionEdits.sortedBy { it.id }.forEach { append(it.id).append(':').append(it.exerciseId).append(':').append(it.order).append('\n') }
        }
        // FNV-1a, 64 bit, as RoutineFingerprint
        var hash = -0x340d631b7bdddcdbL
        for (byte in text.encodeToByteArray()) {
            hash = hash xor (byte.toLong() and 0xff)
            hash *= 0x100000001b3L
        }
        return hash.toULong().toString(16).padStart(16, '0')
    }
}
