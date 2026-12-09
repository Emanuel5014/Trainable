package com.emanuel5014.trainable.webserver

import com.emanuel5014.trainable.data.local.entity.SetLogEntity
import com.emanuel5014.trainable.data.local.relation.SessionWithPlanName
import com.emanuel5014.trainable.data.repository.UserPreferencesRepository
import com.emanuel5014.trainable.data.repository.WorkoutRepository
import com.emanuel5014.trainable.domain.session.WorkoutTitle
import com.emanuel5014.trainable.ui.screens.dashboard.LiveSet
import com.emanuel5014.trainable.ui.screens.dashboard.LiveWorkout
import com.emanuel5014.trainable.ui.screens.dashboard.LiveWorkoutSnapshot
import com.emanuel5014.trainable.ui.screens.dashboard.LiveWorkoutUi
import com.emanuel5014.trainable.ui.screens.history.title
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.mapLatest
import javax.inject.Inject
import javax.inject.Singleton

/** The live screen from the same sources as the phone's dashboard: the unfinished session rows and the live snapshot. */
@Singleton
class AndroidWebLive @Inject constructor(
    private val workoutRepository: WorkoutRepository,
    private val prefs: UserPreferencesRepository
) : WebLiveSource {

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun states(): Flow<WebLiveScreen> =
        combine(workoutRepository.getUnfinishedSessionsWithPlanName(), prefs.liveWorkoutSnapshot) { unfinished, raw ->
            unfinished to LiveWorkoutSnapshot.decode(raw)
        }
            .mapLatest { (unfinished, snapshot) -> screen(unfinished, snapshot, System.currentTimeMillis()) }
            .distinctUntilChanged()

    private suspend fun screen(unfinished: List<SessionWithPlanName>, snapshot: LiveWorkoutSnapshot?, now: Long): WebLiveScreen {
        val item = LiveWorkout.pick(unfinished, snapshot, now) ?: return WebLiveScreen(active = false)
        val session = item.session
        val own = snapshot?.takeIf { it.sessionId == session.id }
        val ui = LiveWorkoutUi.from(item, own, now)
        val index = ui.currentIndex
        val current = own?.exercises?.getOrNull(index)
        // What comes after the exercise on screen (and its superset partners): the next block with sets left
        val exercises = own?.exercises.orEmpty()
        var after = index + 1
        if (current?.supersetId != null) while (after < exercises.size && exercises[after].supersetId == current.supersetId) after++
        val firstLeft = (after until exercises.size).firstOrNull { exercises[it].done < exercises[it].total }
        val then = firstLeft?.let { start ->
            val sid = exercises[start].supersetId
            if (sid == null) listOf(exercises[start].name)
            else (start until exercises.size).takeWhile { exercises[it].supersetId == sid }.map { exercises[it].name }
        }.orEmpty()
        val timerRunning = session.setTimerRunning || session.setTimerPaused
        val last = current?.exerciseId?.let { id -> runCatching { workoutRepository.getLastWorkoutSetsForExercise(id) }.getOrNull() }.orEmpty()
        return WebLiveScreen(
            active = true,
            sessionId = session.id,
            title = when (val t = item.title) {
                is WorkoutTitle.Named -> WebTitle("named", t.name)
                WorkoutTitle.Quick -> if (own?.cardioOnly == true) WebTitle("cardio") else WebTitle("quick")
                WorkoutTitle.Cardio -> WebTitle("cardio")
            },
            routine = item.planNome.takeIf { !item.planIsSystem },
            week = session.programWeek,
            startedAt = session.timestamp,
            phase = ui.phase.name,
            restEndsAt = session.restTimerEndTime,
            restTotalSeconds = session.totalRestSeconds,
            warmupEndsAt = session.warmupTimerEndTime,
            warmupTotalSeconds = session.totalWarmupSeconds,
            timerSeconds = if (timerRunning) session.setTimerSeconds else session.cardioTimerSeconds,
            timerStartedAt = if (timerRunning) session.setTimerStartedAt.takeIf { session.setTimerRunning }
            else session.cardioTimerStartedAt.takeIf { session.cardioTimerRunning },
            timerTarget = ui.next?.targetSeconds ?: 0,
            currentIndex = index,
            exercises = exercises.map { WebLiveItem(it.name, it.done, it.total, it.isCardio, it.supersetId) },
            next = ui.next?.let { n ->
                WebLiveNext(
                    exerciseIndex = n.exerciseIndex,
                    exerciseName = n.exerciseName,
                    setNumber = n.setNumber,
                    setsInExercise = n.setsInExercise,
                    kind = n.kind.name,
                    weightKg = n.weight,
                    reps = n.reps,
                    repsLabel = n.repsLabel,
                    text = n.text,
                    targetSeconds = n.targetSeconds,
                    targetKm = n.targetKm,
                    emomRound = n.emomRound,
                    emomRounds = n.emomRounds
                )
            },
            sets = current?.sets.orEmpty().map { it.web() },
            lastTime = last.map { it.web() },
            then = then,
            thenSuperset = then.size > 1,
            waiting = own == null
        )
    }

    private fun LiveSet.web() = WebLiveSet(weightKg, reps, repsRange, seconds, km, rpe, done, warmup)

    private fun SetLogEntity.web() = WebLiveSet(
        weightKg = pesoSollevato, reps = repsEffettive, seconds = durataSecondi, rpe = rpe, done = true, warmup = isWarmup
    )
}
