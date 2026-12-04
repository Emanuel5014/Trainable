package com.emanuel5014.trainable.webserver

import kotlinx.serialization.Serializable

// The routine editor of the web dashboard: a routine as the editor shows it, the draft it saves back, and what the
// save comes to. What the server asks of the app is in [WebEditOps], so the routes are tested without Android.

/** A block of an advanced exercise: the numbers the editor may change, and the rest in the app's words. */
@Serializable
data class WebEditBlock(
    val sets: Int,
    val reps: String,
    val totalReps: Int? = null,
    /** none, percent, rpe, weight (kg). */
    val intensityType: String,
    val intensityValue: Float? = null,
    val restSeconds: Int? = null,
    /** fixed, amrap, total. */
    val repMode: String,
    /** The whole block as the app writes it ("3 × 5 @ 75%, pause 2″"). */
    val text: String
)

@Serializable
data class WebEditExercise(
    val planExerciseId: Int,
    val exerciseId: Int,
    val name: String,
    val category: String,
    val equipment: String? = null,
    /** strength, cardio, time_and_reps, time_and_weight. */
    val type: String,
    val sets: Int,
    val reps: String,
    val restSeconds: Int,
    val weightPresetKg: Float? = null,
    val durationSeconds: Int? = null,
    val distanceKm: Float? = null,
    val supersetId: String? = null,
    val excludedWeeks: List<Int> = emptyList(),
    /** Week → blocks, for an exercise with a program by week; empty for a plain one. */
    val blocks: Map<Int, List<WebEditBlock>> = emptyMap()
)

@Serializable
data class WebRoutineEdit(
    val id: Int,
    /** The routine as it was read: a save over a routine that changed since is refused. */
    val fingerprint: String,
    val name: String,
    val note: String? = null,
    val weeksCount: Int,
    val currentWeek: Int,
    val archived: Boolean,
    val group: WebGroup? = null,
    /** A workout with this routine is open on the phone. */
    val workoutRunning: Boolean,
    /** The last save from the web can be taken back. */
    val undoAvailable: Boolean,
    /** Starting weights are on in the app (the column shows only then). */
    val startingWeights: Boolean,
    val exercises: List<WebEditExercise>
)

@Serializable
data class WebDraftBlock(val sets: Int, val reps: String, val totalReps: Int? = null, val intensityValue: Float? = null, val restSeconds: Int? = null)

@Serializable
data class WebDraftExercise(
    val planExerciseId: Int? = null,
    val exerciseId: Int,
    val type: String = "strength",
    val sets: Int,
    val reps: String = "",
    val restSeconds: Int,
    val weightPresetKg: Float? = null,
    val durationSeconds: Int? = null,
    val distanceKm: Float? = null,
    val supersetKey: String? = null,
    val blocks: Map<Int, List<WebDraftBlock>>? = null
)

@Serializable
data class WebRoutineSave(
    val fingerprint: String,
    val name: String,
    val note: String? = null,
    val currentWeek: Int,
    val exercises: List<WebDraftExercise>,
    /** Saved even though a workout with this routine is open on the phone. */
    val confirmRunning: Boolean = false
)

@Serializable
data class WebProblem(val index: Int, val field: String, val code: String)

@Serializable
data class WebSaveResult(
    /** saved, conflict (changed since it was read), running (a workout is open: confirm), invalid, not_found. */
    val state: String,
    val fingerprint: String? = null,
    val problems: List<WebProblem> = emptyList()
)

interface WebEditOps {
    suspend fun routine(id: Int): WebRoutineEdit?
    suspend fun save(id: Int, save: WebRoutineSave): WebSaveResult

    /** Takes the last save from the web of routine [id] back. */
    suspend fun undo(id: Int): WebSaveResult

    /** A new empty routine; its id. */
    suspend fun create(name: String): Int

    /** False when there is no such routine. */
    suspend fun setArchived(id: Int, archived: Boolean): Boolean
}
