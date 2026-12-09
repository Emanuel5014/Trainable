package com.emanuel5014.trainable.webserver

import kotlinx.serialization.Serializable

// Edits from the web dashboard besides routines: a past workout (its editor, the draft it saves back) and the
// exercises (star, machine setup, custom ones). What the server asks of the app is in [WebWorkoutEdits] and
// [WebExerciseEdits], so the routes are tested without Android.

// region Past workout

@Serializable
data class WebEditSet(
    val id: Int,
    val weightKg: Float,
    val reps: Int,
    val durationSeconds: Int? = null,
    val rpe: Float? = null,
    val isWarmup: Boolean = false,
    val note: String? = null,
    /** What the set was done against and how it went, in the app's words: shown, not edited here. */
    val badges: List<String> = emptyList()
)

@Serializable
data class WebEditRun(
    val exerciseId: Int,
    /** The order the run has now: the draft sends it back as fromOrder. */
    val order: Int,
    val name: String,
    val category: String,
    val equipment: String? = null,
    /** The specific cable or machine it was done on. */
    val equipmentPiece: String? = null,
    /** strength, time_and_reps or time_and_weight. */
    val kind: String,
    val supersetId: String? = null,
    val isHidden: Boolean = false,
    /** It was done against an advanced program: added sets repeat it, and it changes only on the phone. */
    val advanced: Boolean = false,
    val sets: List<WebEditSet>
)

@Serializable
data class WebEditCardioSet(val id: Int, val seconds: Int, val km: Float, val rpe: Float? = null, val note: String? = null)

@Serializable
data class WebEditCardio(val exerciseId: Int? = null, val name: String, val sets: List<WebEditCardioSet>)

/** One item of the workout in the order it was done: kind "run" or "cardio". */
@Serializable
data class WebEditItem(val kind: String, val run: WebEditRun? = null, val cardio: WebEditCardio? = null)

@Serializable
data class WebJournalJson(val rating: Int? = null, val note: String? = null, val tagIds: List<Int> = emptyList())

@Serializable
data class WebWorkoutEdit(
    val id: Int,
    val fingerprint: String,
    /** What the name field starts with (empty: it follows its routine, or what it holds without one). */
    val name: String,
    /** The routine's name, shown when the field is empty; null for a workout without a routine. */
    val routineName: String? = null,
    val timestamp: Long,
    val durationMs: Long? = null,
    val deload: Boolean,
    val programWeek: Int? = null,
    val journalEnabled: Boolean,
    val ratingEnabled: Boolean,
    val journal: WebJournalJson = WebJournalJson(),
    val tags: List<WebTagOption> = emptyList(),
    val rpeEnabled: Boolean,
    /** The values the RPE scale chosen in the app offers. */
    val rpeValues: List<Float> = emptyList(),
    val undoAvailable: Boolean,
    val items: List<WebEditItem>
)

@Serializable
data class WebDraftSetJson(
    val id: Int? = null,
    val weightKg: Float = 0f,
    val reps: Int = 0,
    val durationSeconds: Int? = null,
    val rpe: Float? = null,
    val isWarmup: Boolean = false,
    val note: String? = null
)

@Serializable
data class WebDraftCardioSetJson(val id: Int? = null, val seconds: Int = 0, val km: Float = 0f, val rpe: Float? = null, val note: String? = null)

/** kind "run": exerciseId, fromOrder (null for a new one), type, supersetKey, sets; kind "cardio": exerciseId, cardio. */
@Serializable
data class WebDraftItemJson(
    val kind: String,
    val exerciseId: Int? = null,
    val fromOrder: Int? = null,
    val type: String = "strength",
    val supersetKey: String? = null,
    val sets: List<WebDraftSetJson> = emptyList(),
    val cardio: List<WebDraftCardioSetJson> = emptyList()
)

@Serializable
data class WebWorkoutSave(
    val fingerprint: String,
    val name: String,
    val timestamp: Long,
    val durationMs: Long? = null,
    val deload: Boolean,
    /** Null leaves the journal as it is. */
    val journal: WebJournalJson? = null,
    val items: List<WebDraftItemJson>
)

interface WebWorkoutEdits {
    /** Null for no such workout, or one still open on the phone. */
    suspend fun workout(id: Int): WebWorkoutEdit?
    suspend fun save(id: Int, save: WebWorkoutSave): WebSaveResult

    /** Takes the last save from the web of workout [id] back. */
    suspend fun undo(id: Int): WebSaveResult
}

// endregion

// region Exercises

@Serializable
data class WebOption(val key: String, val label: String)

@Serializable
data class WebMuscleGroup(val label: String, val muscles: List<WebOption>)

/** What the exercise form offers: categories (the app's and the user's), muscles by zone, equipment. */
@Serializable
data class WebExerciseFormOptions(
    val categories: List<WebOption>,
    val muscleGroups: List<WebMuscleGroup>,
    val equipment: List<WebOption>,
    val maxMuscles: Int
)

@Serializable
data class WebExerciseForm(
    val name: String,
    /** The stored category key (as the options give it). */
    val category: String,
    val description: String? = null,
    val muscles: List<String> = emptyList(),
    val equipment: String? = null
)

@Serializable
data class WebSetupRequest(val text: String? = null, val equipmentId: Int? = null)

@Serializable
data class WebFavoriteRequest(val favorite: Boolean)

/** What an exercise edit came to: saved (with the id), or why not (taken, has_cardio, has_sets, not_allowed, invalid). */
@Serializable
data class WebExerciseResult(val state: String, val id: Int? = null)

interface WebExerciseEdits {
    suspend fun formOptions(): WebExerciseFormOptions
    suspend fun create(form: WebExerciseForm): WebExerciseResult
    suspend fun update(id: Int, form: WebExerciseForm): WebExerciseResult
    suspend fun setFavorite(id: Int, favorite: Boolean): WebExerciseResult
    suspend fun setSetup(id: Int, request: WebSetupRequest): WebExerciseResult
}

// endregion
