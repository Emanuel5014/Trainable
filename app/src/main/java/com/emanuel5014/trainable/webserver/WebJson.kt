package com.emanuel5014.trainable.webserver

import kotlinx.serialization.Serializable

// What the API v2 sends to the page. Weights are always in kg and times in epoch milliseconds: the page converts to the
// user's unit and formats dates in the app's language. Names (exercises, categories) arrive already translated.

/** How a workout is called: [kind] "named" with [name], or "quick"/"cardio", which the page words in its language. */
@Serializable
data class WebTitle(val kind: String, val name: String? = null)

@Serializable
data class WebTag(val name: String, val nameKey: String, val colorIndex: Int, val customColor: Int? = null)

/** One finished workout in a list. */
@Serializable
data class WebSessionSummary(
    val id: Int,
    val timestamp: Long,
    val title: WebTitle,
    /** The routine's name; null for the app's own plans (quick workouts). */
    val routine: String? = null,
    val week: Int? = null,
    val isDeload: Boolean = false,
    val sets: Int,
    val volumeKg: Float,
    val cardioKm: Float = 0f,
    val durationMs: Long? = null,
    val rating: Int? = null,
    val tags: List<WebTag> = emptyList()
)

@Serializable
data class WebDay(
    /** Midnight of the day, local time of the phone. */
    val date: Long,
    val workouts: Int,
    val deload: Boolean = false
)

@Serializable
data class WebWeek(
    val start: Long,
    val goal: Int,
    /** Counted as the app counts them (deload workouts only if the setting says so). */
    val done: Int,
    val cardio: Int,
    val days: List<WebDay>,
    val volumeKg: Float,
    val previousVolumeKg: Float,
    val sets: Int,
    val durationMs: Long
)

@Serializable
data class WebLiveExercise(val name: String, val done: Int, val total: Int, val detail: String? = null)

@Serializable
data class WebLive(
    val sessionId: Int,
    val title: WebTitle,
    val startedAt: Long,
    val currentIndex: Int? = null,
    val exercises: List<WebLiveExercise> = emptyList(),
    val nextExercise: String? = null,
    val nextSetNumber: Int? = null,
    val nextSetsInExercise: Int? = null,
    val nextDetail: String? = null,
    val restEndsAt: Long? = null,
    val restTotalSeconds: Int? = null
)

@Serializable
data class WebRecordSnapshot(val exerciseName: String, val weightKg: Float, val trendingUp: Boolean)

@Serializable
data class WebCategoryVolume(val category: String, val volumeKg: Float)

@Serializable
data class WebOverview(
    val username: String,
    val membershipExpiresAt: Long? = null,
    val week: WebWeek,
    val live: WebLive? = null,
    /** The last 26 weeks (182 days), oldest first, ending today. */
    val calendar: List<WebDay>,
    val records: List<WebRecordSnapshot>,
    val recent: List<WebSessionSummary>,
    val categories: List<WebCategoryVolume>
)

/** An exercise of the library. */
@Serializable
data class WebExercise(
    val id: Int,
    val name: String,
    val category: String,
    val equipment: String? = null,
    val muscles: List<String> = emptyList(),
    val isCustom: Boolean,
    val isFavorite: Boolean,
    val isHidden: Boolean,
    val lastDone: Long? = null
)

@Serializable
data class WebSet(
    val number: Int,
    val weightKg: Float,
    val reps: Int,
    val durationSeconds: Int? = null,
    val isWarmup: Boolean = false,
    val rpe: Float? = null,
    val note: String? = null,
    /** The set was done in parts (rest-pause, mini-sets): not an estimate of the 1RM. */
    val inParts: Boolean = false,
    val assistedReps: Int = 0,
    val partialReps: Int = 0,
    /** Which run of the exercise in the workout (an exercise done twice has two groups). */
    val group: Int = 0
)

@Serializable
data class WebPerformance(
    val sessionId: Int,
    val timestamp: Long,
    val title: WebTitle,
    val isDeload: Boolean,
    /** "up", "down", "same" or null: the headline figure against the time before in the same routine. */
    val trend: String? = null,
    /** Records this workout holds (HEAVIEST, BEST_E1RM, ...). */
    val records: List<String> = emptyList(),
    val sets: List<WebSet> = emptyList(),
    val cardioKm: Float? = null,
    val cardioSeconds: Int? = null
)

@Serializable
data class WebRecord(val value: Float, val timestamp: Long, val reps: Int? = null, val sessionId: Int? = null)

@Serializable
data class WebPoint(val t: Long, val v: Float)

@Serializable
data class WebExerciseDetail(
    val exercise: WebExercise,
    val setupNote: String? = null,
    /** STRENGTH, BODYWEIGHT, TIMED, TIME_AND_REPS or CARDIO. */
    val kind: String,
    val sessionCount: Int,
    val firstTimestamp: Long? = null,
    val lastTimestamp: Long? = null,
    /** By record kind (HEAVIEST, BEST_E1RM, BEST_VOLUME, MOST_REPS_IN_SET, MOST_REPS_IN_SESSION, LONGEST_HOLD, LONGEST, FARTHEST, BEST_SPEED). */
    val records: Map<String, WebRecord> = emptyMap(),
    /** Progress points by metric (E1RM, TOP_WEIGHT, VOLUME), oldest first; deload workouts left out. */
    val chart: Map<String, List<WebPoint>> = emptyMap(),
    /** Newest first. */
    val performances: List<WebPerformance> = emptyList()
)

@Serializable
data class WebGroup(val id: Int, val name: String, val colorRole: Int, val customColor: Int? = null)

@Serializable
data class WebRoutineSummary(
    val id: Int,
    val name: String,
    val note: String? = null,
    val groupId: Int? = null,
    val isActive: Boolean,
    val exerciseCount: Int,
    val weeksCount: Int,
    val currentWeek: Int,
    val lastDone: Long? = null
)

@Serializable
data class WebRoutines(val groups: List<WebGroup>, val routines: List<WebRoutineSummary>, val archived: List<WebRoutineSummary>)

@Serializable
data class WebRoutineExercise(
    val id: Int,
    val exerciseId: Int,
    val name: String,
    val category: String,
    val equipment: String? = null,
    /** strength, cardio, timed, time_and_reps... as the routine stores it. */
    val type: String,
    val sets: Int,
    val reps: String,
    val restSeconds: Int,
    val weightPresetKg: Float? = null,
    val durationSeconds: Int? = null,
    val distanceKm: Float? = null,
    val supersetId: String? = null,
    /** Week number → the prescription in the app's words, for exercises with a program by week. */
    val weeks: Map<Int, String> = emptyMap(),
    val excludedWeeks: List<Int> = emptyList()
)

@Serializable
data class WebRoutineDetail(
    val routine: WebRoutineSummary,
    val group: WebGroup? = null,
    val exercises: List<WebRoutineExercise>,
    val estimatedMinutes: Int,
    val estimatedVolumeKg: Float,
    val recent: List<WebSessionSummary>
)
