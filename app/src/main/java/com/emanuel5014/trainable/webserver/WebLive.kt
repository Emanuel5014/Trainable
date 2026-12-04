package com.emanuel5014.trainable.webserver

import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

// The live screen of the web dashboard: the workout open on the phone, as the phone's dashboard follows it (the
// snapshot the open workout writes, and the timers on the session row). The page counts the timers down by itself
// from [WebLiveScreen.serverNow]; the stream sends a new state only when something changes.

@Serializable
data class WebLiveSet(
    val weightKg: Float = 0f,
    val reps: Int = 0,
    val repsRange: String? = null,
    val seconds: Int? = null,
    val km: Float? = null,
    val rpe: Float? = null,
    val done: Boolean = false,
    val warmup: Boolean = false
)

@Serializable
data class WebLiveItem(val name: String, val done: Int, val total: Int, val isCardio: Boolean = false, val supersetId: String? = null)

/** The set to do: weight in kg; [text] for a timed or cardio set that has no weight × reps. */
@Serializable
data class WebLiveNext(
    val exerciseIndex: Int,
    val exerciseName: String,
    val setNumber: Int,
    val setsInExercise: Int,
    /** STRENGTH, TIMED, CARDIO or EMOM. */
    val kind: String,
    val weightKg: Float = 0f,
    val reps: Int = 0,
    val repsLabel: String? = null,
    val text: String? = null,
    val targetSeconds: Int? = null,
    val targetKm: Float? = null,
    val emomRound: Int? = null,
    val emomRounds: Int? = null
)

@Serializable
data class WebLiveScreen(
    /** A workout is open on the phone. */
    val active: Boolean,
    /** The phone's clock when this was sent: the page counts from it, whatever its own clock says. */
    val serverNow: Long = 0L,
    val sessionId: Int? = null,
    val title: WebTitle? = null,
    /** The routine's name; null without one. */
    val routine: String? = null,
    val week: Int? = null,
    val startedAt: Long = 0L,
    /** As the app's live card: REST, WARMUP, SET_TIMER, CARDIO, EMOM, LIFTING, ALL_DONE (at [serverNow]). */
    val phase: String = "LIFTING",
    /** The end of the last rest, also once it is over ("rest over for 0:12"). */
    val restEndsAt: Long? = null,
    val restTotalSeconds: Int? = null,
    val warmupEndsAt: Long? = null,
    val warmupTotalSeconds: Int? = null,
    /** A set or cardio timer: seconds saved, and since when it runs (null: it stands still). */
    val timerSeconds: Int = 0,
    val timerStartedAt: Long? = null,
    val timerTarget: Int = 0,
    val currentIndex: Int = -1,
    val exercises: List<WebLiveItem> = emptyList(),
    val next: WebLiveNext? = null,
    /** The sets of the exercise on screen, done or to do. */
    val sets: List<WebLiveSet> = emptyList(),
    /** The same exercise in its last finished workout. */
    val lastTime: List<WebLiveSet> = emptyList(),
    /** What comes after the exercise on screen: one name, or the exercises of a superset. */
    val then: List<String> = emptyList(),
    val thenSuperset: Boolean = false,
    /** The workout is open but has not said where it stands yet (the workout screen was never opened). */
    val waiting: Boolean = false
)

/** What the live screen follows; [states] emits each time it changes (serverNow is set when it is sent). */
fun interface WebLiveSource {
    fun states(): Flow<WebLiveScreen>
}
