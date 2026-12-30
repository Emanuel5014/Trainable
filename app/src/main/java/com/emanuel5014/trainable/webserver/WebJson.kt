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
    val tags: List<WebTag> = emptyList(),
    /** The muscle groups trained most, as the app's history row names them. */
    val muscles: List<String> = emptyList()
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
    val durationMs: Long,
    /** Workouts counted for the goal in each of the 8 weeks before this one, oldest first. */
    val history: List<Int> = emptyList(),
    /** Weeks in a row with the goal met, ending with this week if met, else with the last one. */
    val streak: Int = 0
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

/** Working sets done for a muscle group: what the app calls the group's volume ("sets per muscle"). */
@Serializable
data class WebCategoryVolume(val category: String, val sets: Int)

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
    val lastDone: Long? = null,
    /** In the Cardio category: logged as time and distance. */
    val isCardio: Boolean = false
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
    /** The form may change it (custom, or a preset with editable presets on; not merged away). */
    val canEdit: Boolean = false,
    /** The star and the machine setup may change (in the library, not merged away). */
    val canFavorite: Boolean = false,
    /** What the edit form starts with. */
    val form: WebExerciseForm? = null,
    /** The cables or machines it is done on, each with its own setup. */
    val pieces: List<WebEquipmentPiece> = emptyList(),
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
data class WebEquipmentPiece(val id: Int, val name: String, val setupNote: String? = null)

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
    val lastDone: Long? = null,
    /** When the routine starts (its "from" date in the app), for a group's "since" and period lines. */
    val startDate: Long = 0,
    /** How many photos the routine has (sheet scans, gym program...), asked one by one by index. */
    val photos: Int = 0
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

// region Workouts (Storico)

/** What the history list is narrowed to; every field null or empty means "any", as the app's filter sheet. */
data class WebWorkoutQuery(
    /** A routine id, or -1 for the workouts of no routine. */
    val planId: Int? = null,
    /** Every routine of this group; ignored when [planId] is set. */
    val groupId: Int? = null,
    /** Inclusive, epoch ms. */
    val from: Long? = null,
    /** Inclusive, epoch ms. */
    val to: Long? = null,
    val tagIds: Set<Int> = emptySet(),
    val matchAllTags: Boolean = false,
    /** LOW, MID, HIGH, UNRATED. */
    val ratings: Set<String> = emptySet(),
    val onlyWithNote: Boolean = false
)

@Serializable
data class WebTagOption(val id: Int, val name: String, val colorIndex: Int, val customColor: Int? = null, val uses: Int)

@Serializable
data class WebRoutineOption(
    val id: Int,
    val name: String,
    val archived: Boolean,
    val workouts: Int,
    /** First and last workout, sent only when another routine of the block has the same name: they tell them apart. */
    val from: Long? = null,
    val to: Long? = null,
    val groupId: Int? = null
)

/** A block of the routine filter: a group of routines, or the routines in no group ([group] null). */
@Serializable
data class WebRoutineBlock(val group: WebGroup? = null, val archived: Boolean = false, val routines: List<WebRoutineOption>)

@Serializable
data class WebMonth(val year: Int, val month: Int, val volumeKg: Float, val workouts: List<WebSessionSummary>)

@Serializable
data class WebWorkouts(
    /** Every finished workout. */
    val total: Int,
    /** The workouts the filters keep. */
    val shown: Int,
    /** The journal is on: its rating, tags and notes show and filter. */
    val journalEnabled: Boolean,
    val ratingEnabled: Boolean,
    val routineBlocks: List<WebRoutineBlock>,
    /** Workouts of no routine (quick, cardio, deleted routines) within the other filters. */
    val noRoutine: Int,
    val tags: List<WebTagOption>,
    /** The year of the first workout, null with none. */
    val firstYear: Int? = null,
    /** Newest first. */
    val months: List<WebMonth>
)

@Serializable
data class WebProgramEdit(
    /** "load" or "program". */
    val kind: String,
    /** "plan" (the routine was changed too) or "workout" (this workout only). */
    val scope: String,
    val week: Int? = null,
    val at: Long,
    /** One line per block that changed, in the app's words. */
    val lines: List<String>,
    /** The whole prescription after the change, when no single block can be told apart. */
    val after: String? = null
)

@Serializable
data class WebWorkoutExercise(
    val exerciseId: Int,
    val name: String,
    /** Hidden from the exercise list (deleted): still in the history. */
    val isHidden: Boolean = false,
    val edits: List<WebProgramEdit> = emptyList(),
    val sets: List<WebLoggedSet>,
    val category: String? = null,
    val equipment: String? = null,
    /** The exercise set a record in this workout; told once when it was done twice. */
    val isRecord: Boolean = false
)

@Serializable
data class WebLoggedSet(
    val number: Int,
    val weightKg: Float,
    val reps: Int,
    val durationSeconds: Int? = null,
    val isWarmup: Boolean = false,
    val rpe: Float? = null,
    val note: String? = null,
    /** What the set was done against and how it really went, in the app's words ("75%", "Mini-set 3+2+2"). */
    val badges: List<String> = emptyList()
)

@Serializable
data class WebCardioSet(val km: Float, val seconds: Int, val rpe: Float? = null, val note: String? = null)

/** One item of a workout in the order it was done: "strength" (one exercise, or a superset) or "cardio". */
@Serializable
data class WebWorkoutItem(
    val kind: String,
    val supersetId: String? = null,
    val exercises: List<WebWorkoutExercise> = emptyList(),
    val cardioName: String? = null,
    val cardioExerciseId: Int? = null,
    val cardio: List<WebCardioSet> = emptyList()
)

@Serializable
data class WebHeart(
    val avgBpm: Int? = null,
    val minBpm: Int? = null,
    val maxBpm: Int? = null,
    val activeKcal: Double? = null,
    val totalKcal: Double? = null
)

@Serializable
data class WebWorkoutDetail(
    val summary: WebSessionSummary,
    val routineId: Int? = null,
    /** Shown only with the journal on. */
    val note: String? = null,
    val journalEnabled: Boolean,
    val heart: WebHeart? = null,
    val items: List<WebWorkoutItem>
)

// endregion

// region Analytics (Statistiche)

/** One bar of the volume chart: a week, or a month for a year and longer. */
@Serializable
data class WebVolumeBucket(
    val start: Long,
    val volumeKg: Float,
    val workouts: Int,
    /** Only deload workouts in it: drawn apart and out of the averages. */
    val deload: Boolean = false
)

@Serializable
data class WebRoutineTonnage(
    val id: Int,
    val name: String,
    val points: List<WebPoint>,
    /** The routine's group (null: none), so routines with the same name in different groups read apart. */
    val groupId: Int? = null,
    /** Archived now (not in the active list on the phone). */
    val archived: Boolean = false,
    val weeksCount: Int = 1
)

@Serializable
data class WebPeriodMetrics(
    val workouts: Int,
    val volumeKg: Float,
    val sets: Int,
    val trainingDays: Int,
    /** Average of the workouts with a duration. */
    val avgDurationMs: Long? = null
)

@Serializable
data class WebExerciseCompare(
    val name: String,
    val e1rmKg: Float,
    val previousE1rmKg: Float? = null,
    val id: Int = 0,
    /** The best estimated 1RM of each workout in the period, oldest first. */
    val points: List<WebPoint> = emptyList(),
    /** Working sets done in the period. */
    val sets: Int = 0
)

@Serializable
data class WebAnalytics(
    /** 1m, 3m, 6m, 1y or all. */
    val period: String,
    val from: Long,
    val to: Long,
    /** "week" or "month". */
    val bucket: String,
    val current: WebPeriodMetrics,
    /** The period of the same length just before; null for "all". */
    val previous: WebPeriodMetrics? = null,
    val deloadWorkouts: Int,
    val weeklyGoal: Int,
    /** Workouts the weekly goal asked for over the period, and those done (deload ones only if they count for it). */
    val goalExpected: Int,
    val goalDone: Int,
    /** Workouts in the period that beat the exercise's best estimated 1RM so far, and in how many exercises. */
    val newRecords: Int,
    val newRecordExercises: Int,
    val buckets: List<WebVolumeBucket>,
    val categories: List<WebCategoryVolume>,
    val routines: List<WebRoutineTonnage>,
    val exercises: List<WebExerciseCompare>,
    /** Body weight in the period; null when this browser may not see body data. */
    val bodyWeight: List<WebPoint>? = null,
    /** The routine groups in the app's order, for [routines]. */
    val groups: List<WebGroup> = emptyList()
)

// endregion

// region Body (Corpo)

@Serializable
data class WebCheck(val id: Int, val timestamp: Long, val weightKg: Float? = null, val note: String? = null, val photos: Int)

@Serializable
data class WebBody(
    /** "vault" or "lock": the checks are protected on the phone and stay closed here. Null when open. */
    val locked: String? = null,
    /** Weight logs and the weights of the checks, oldest first. */
    val weights: List<WebPoint>,
    /** Newest first; empty while [locked]. */
    val checks: List<WebCheck>
)

// endregion
