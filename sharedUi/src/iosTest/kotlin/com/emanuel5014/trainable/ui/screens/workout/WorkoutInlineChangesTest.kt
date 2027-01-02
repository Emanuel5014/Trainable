package com.emanuel5014.trainable.ui.screens.workout

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.emanuel5014.trainable.data.local.GymDatabase
import com.emanuel5014.trainable.data.local.entity.*
import com.emanuel5014.trainable.data.repository.*
import com.emanuel5014.trainable.domain.prescription.PrescriptionBlock
import com.emanuel5014.trainable.domain.prescription.PrescriptionLabels
import com.emanuel5014.trainable.domain.prescription.RepMode
import com.emanuel5014.trainable.domain.prescription.Technique
import com.emanuel5014.trainable.util.notification.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlin.random.Random
import kotlin.test.*
import kotlin.time.Duration.Companion.microseconds
import kotlin.time.TimeSource

/**
 * "Inline changes" turned on while a workout of a routine is already running: whatever is added, moved or linked from
 * then on, the workout must come back from the pill as it was left, with every set that was logged still logged.
 */
class WorkoutInlineChangesTest {

    private class MemoryStore : DataStore<Preferences> {
        private val values = MutableStateFlow(emptyPreferences())
        override val data: Flow<Preferences> = values
        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
            transform(values.value).also { values.value = it }
    }

    private object NoMiniSet : WorkoutMiniSetStore {
        override fun sessionId() = -1
        override fun setId() = -1
        override fun missing() = 0
        override fun startedAt(default: Long) = default
        override fun endsAt() = 0L
        override fun pauseSeconds() = -1
        override fun save(value: PersistedMiniSet) = Unit
        override fun clear() = Unit
    }

    private object Words : WorkoutText {
        override fun labels(weightUnit: String): PrescriptionLabels = PrescriptionLabels()
        override fun technique(technique: Technique) = technique.toString()
        override val quickWorkout = "Quick"
        override val extra = "Extra"
        override val max = "MAX"
        override fun cardioMinutes(minutes: Int) = "$minutes"
        override fun cardioDistance(distance: String) = distance
        override val cardioFreeForm = ""
        override fun timeReps(seconds: Int, reps: Int) = "$seconds $reps"
        override val miniSetNotification = ""
        override val emomFinishedTitle = ""
        override fun emomFinished(name: String) = ""
        override fun emomPaused(round: Int, rounds: Int) = ""
        override val emomGetReady = ""
        override fun emomRest(round: Int, rounds: Int) = ""
        override fun emomWork(round: Int, rounds: Int) = ""
        override fun emomNext(name: String, set: Int, load: String) = ""
        override fun emomSet(name: String, set: Int, load: String) = ""
        override fun emomThen(load: String) = ""
        override val emomResume = ""
        override val emomStop = ""
        override val emomDone = ""
        override val emomPause = ""
    }

    private object SilentTimers : WorkoutTimers {
        override val timerEvents = MutableSharedFlow<TimerAction>()
        override val warmupTimerEvents = MutableSharedFlow<WarmupTimerAction>()
        override val emomEvents = MutableSharedFlow<EmomAction>()
        override fun cancelCustomVibration() = Unit
        override fun cancelEmom() = Unit
        override fun cancelEmomBoundaryAlarm() = Unit
        override fun cancelFinishAlarm() = Unit
        override fun cancelTimer() = Unit
        override fun cancelWarmupFinishAlarm() = Unit
        override fun cancelWarmupTimer() = Unit
        override fun hasNotificationPermission() = false
        override fun isLiveNotificationSupported() = false
        override fun scheduleEmomBoundaryAlarm(triggerAtMillis: Long) = Unit
        override fun showEmomFinished(title: String, text: String) = Unit
        override fun showEmomNotification(info: EmomNotificationInfo) = Unit
        override fun showRestFinished(next: RestNextSet?) = Unit
        override fun showWarmupTimerFinished() = Unit
        override fun startOrUpdateTimerNotification(
            remainingSeconds: Int, sessionId: Int, exerciseName: String?, nextSetNumber: Int?, nextSetWeight: Float?, nextSetReps: Int?,
            previousReps: Int?, weightUnit: String?, totalSeconds: Int?, scheduleAlarm: Boolean, nextSetRepsLabel: String?,
            nextSetDetail: String?, nextSetText: String?, nextSetKey: NextSetKey?
        ) = Unit
        override fun startOrUpdateWarmupTimerNotification(remainingSeconds: Int, totalSeconds: Int?, scheduleAlarm: Boolean) = Unit
        override fun vibrateEmomCue(cue: EmomCue) = Unit
    }

    /** One exercise of the routine under test. */
    private class Planned(
        val exercise: Int, val superset: String? = null, val blocks: List<PrescriptionBlock> = emptyList(), val repsMax: Int? = null,
        val sets: Int = 3, val reps: String = "8"
    )

    private class Gym(private val scope: CoroutineScope) {
        val db = Room.inMemoryDatabaseBuilder<GymDatabase>().setDriver(BundledSQLiteDriver()).setQueryCoroutineContext(Dispatchers.IO).build()
        val settings = UserPreferencesRepository(MemoryStore())
        val repo = WorkoutRepository(db.workoutDao(), db.userDao(), db.exerciseDao(), db.oneRepMaxDao(), settings, IosWorkoutPlatform())
        var plan = 0
        var session = 0
        lateinit var model: WorkoutModel
        private val modelJobs = mutableListOf<Job>()
        val exercises get() = model.state.value.exercises

        suspend fun setUp(routine: List<Planned>, advanced: Boolean) {
            settings.setAdvancedProgrammingEnabled(advanced)
            settings.setRestTimerEnabled(false)
            settings.setInlineExerciseModificationsEnabled(false)
            db.userDao().insertUser(UserEntity(id = 1, username = "Fixture", dataIscrizione = 0L))
            (1..8).forEach { db.exerciseDao().insertExercise(ExerciseEntity(id = 1000 + it, nome = "Exercise $it", categoria = if (it == 8) "Cardio" else "Legs")) }
            plan = db.workoutDao().insertPlan(WorkoutPlanEntity(userId = 1, nome = "Routine", dataInizio = 0L)).toInt()
            routine.forEachIndexed { i, planned ->
                val id = db.workoutDao().insertPlanExercise(PlanExerciseEntity(
                    planId = plan, exerciseId = planned.exercise, serieTarget = planned.sets, repsTarget = planned.reps, repsMax = planned.repsMax,
                    recuperoTarget = 90, ordine = i, supersetId = planned.superset
                )).toInt()
                if (planned.blocks.isNotEmpty()) repo.savePlanExerciseBlocks(id, mapOf(1 to planned.blocks))
            }
        }

        suspend fun open(sessionId: Int? = null) {
            val job = SupervisorJob(scope.coroutineContext.job)
            modelJobs += job
            model = WorkoutModel(
                repo, settings, ExerciseRepository(db.exerciseDao(), IosExerciseMediaFiles()), SilentTimers, { Words }, NoMiniSet,
                OneRepMaxRepository(db.oneRepMaxDao()), JournalRepository(db.journalDao(), IosTransactionRunner(db)), flowOf("en"),
                CoroutineScope(scope.coroutineContext + job), planId = plan, sessionId = sessionId, nowMillis = { 1_000_000L }
            )
            withTimeout(10_000) { model.state.first { !it.isLoading } }
            session = requireNotNull(model.state.value.sessionId)
            settle()
        }

        suspend fun rows(): List<SetLogEntity> = repo.getSessionWithSets(session).first()!!.sets
        suspend fun cardio(): List<CardioLogEntity> = repo.getCardioLogsForSession(session).first()

        /** Waits until neither the workout nor its rows change any more. */
        suspend fun settle() {
            var last: Any? = null
            var same = 0
            withTimeout(10_000) {
                while (same < 3) {
                    delay(8)
                    val now = Triple(model.state.value, rows(), cardio())
                    if (now == last) same++ else same = 0
                    last = now
                }
            }
        }

        suspend fun act(action: WorkoutModel.() -> Unit) { model.action(); settle() }

        /** Out of the workout and back in through the pill, without waiting for what is still being written (as the app does). */
        suspend fun leaveAndComeBack() {
            model.close()
            modelJobs.last().cancel()
            open(session)
        }

        suspend fun turnInlineOn() {
            settings.setInlineExerciseModificationsEnabled(true)
            settle()
        }

        suspend fun close() {
            model.close()
            modelJobs.forEach { it.cancelAndJoin() }
            db.close()
        }
    }

    private fun gym(vararg routine: Planned, advanced: Boolean = false, block: suspend Gym.() -> Unit) = runBlocking {
        val gym = Gym(this)
        try {
            gym.setUp(routine.toList(), advanced)
            val planned = gym.repo.getPlanWithDetails(gym.plan).first()
            gym.open()
            gym.block()
            // Whatever is changed during the workout stays in the workout
            assertEquals(planned, gym.repo.getPlanWithDetails(gym.plan).first())
        } finally {
            gym.close()
        }
    }

    /** What the lifter sees of an exercise: done sets and sets to do with their values, and the superset it is in. */
    private fun WorkoutExerciseState.seen(): String =
        "${exercise.id} " + sets.joinToString(" ") {
            "${it.setNumber}${if (it.isCompleted) "x" else "-"}${it.weight}*${it.reps}/${it.prescription?.blockIndex}${if (it.isExtra) "e" else ""}"
        }

    private fun List<WorkoutExerciseState>.supersets(): List<List<Int>> =
        withIndex().filter { it.value.supersetId != null }.groupBy { it.value.supersetId }.values.map { group -> group.map { it.value.exercise.id } }

    private fun List<WorkoutExerciseState>.seen(): List<String> = map { it.seen() }

    /** The workout comes back as it was left: same exercises, same sets, same supersets. */
    private suspend fun Gym.assertComesBackTheSame() {
        val before = exercises
        leaveAndComeBack()
        // The done ones move to the top when a workout is opened again: the place is not compared
        assertEquals(before.seen().sorted(), exercises.seen().sorted())
        assertEquals(before.supersets().map { it.sorted() }.toSet(), exercises.supersets().map { it.sorted() }.toSet())
    }

    private fun WorkoutExerciseState.done(): List<Int> = sets.filter { it.isCompleted }.map { it.setNumber }

    private val sixSets = listOf(PrescriptionBlock(sets = 1, reps = "3"), PrescriptionBlock(sets = 3, reps = "5"), PrescriptionBlock(sets = 2, reps = "8"))

    // ---- "+ Serie" ----

    @Test
    fun aSetAddedToAnAdvancedExerciseComesBack() = gym(Planned(1001, blocks = sixSets), Planned(1002), advanced = true) {
        act { toggleSetComplete(0, 0) }
        act { toggleSetComplete(0, 1) }
        turnInlineOn()
        act { addSetToExercise(0) }
        assertEquals(7, exercises[0].sets.size)
        assertComesBackTheSame()
        assertEquals(7, exercises[0].sets.size)
        assertEquals(listOf(1, 2), exercises[0].done())
    }

    @Test
    fun aTickedSetAddedToAnAdvancedExerciseStaysTicked() = gym(Planned(1001, blocks = sixSets), Planned(1002), advanced = true) {
        act { toggleSetComplete(0, 0) }
        act { toggleSetComplete(0, 1) }
        turnInlineOn()
        act { addSetToExercise(0) }
        act { toggleSetComplete(0, 6) }
        assertComesBackTheSame()
        assertEquals(listOf(1, 2, 7), exercises[0].done())
    }

    @Test
    fun aSetAddedToAnExerciseNotStartedKeepsItsSuperset() = gym(Planned(1001), Planned(1002, superset = "s"), Planned(1003, superset = "s")) {
        act { toggleSetComplete(0, 0) }
        turnInlineOn()
        act { addSetToExercise(1) }
        assertComesBackTheSame()
        assertEquals(listOf(listOf(1002, 1003)), exercises.supersets())
    }

    @Test
    fun aSetTickedWhileAnotherIsAddedStaysInItsExercise() = gym(Planned(1001), Planned(1002)) {
        turnInlineOn()
        act { addSetToExercise(0); toggleSetComplete(0, 0) }
        assertComesBackTheSame()
        assertEquals(2, exercises.size)
        assertEquals(listOf(1), exercises[0].done())
    }

    @Test
    fun aSetTickedWhileAnExtraIsAddedStaysInItsExercise() = gym(Planned(1001, blocks = sixSets), Planned(1002), advanced = true) {
        act { addExtraSet(0); toggleSetComplete(0, 0) }
        assertComesBackTheSame()
        assertEquals(2, exercises.size)
    }

    @Test
    fun aSetTickedWhileAnotherIsDeletedStaysInItsExercise() = gym(Planned(1001), Planned(1002)) {
        // A weight typed gives every set a row
        act { updateSetWeight(0, 0, 40f) }
        act { toggleSetComplete(0, 0); removeSetFromExercise(0, 2) }
        assertComesBackTheSame()
        assertEquals(2, exercises.size)
        assertEquals(listOf(1), exercises[0].done())
    }

    @Test
    fun twoSetsAddedQuicklyBothComeBack() = gym(Planned(1001), Planned(1002)) {
        act { toggleSetComplete(0, 0) }
        turnInlineOn()
        act { addSetToExercise(0); addSetToExercise(0) }
        assertEquals(listOf(1, 2, 3, 4, 5), exercises[0].sets.map { it.setNumber })
        assertComesBackTheSame()
    }

    // ---- the same exercise twice ----

    @Test
    fun anExerciseAddedAgainDoesNotReplaceTheOneOfTheRoutine() = gym(Planned(1001), Planned(1002)) {
        act { toggleSetComplete(0, 0) }
        turnInlineOn()
        act { quickAddExercises(listOf(availableExercises.value.first { it.id == 1002 }), { "strength" }, 60) }
        assertEquals(listOf(1001, 1002, 1002), exercises.map { it.exercise.id })
        assertComesBackTheSame()
    }

    @Test
    fun anExerciseAddedAgainStaysWhenTheOnlyDoneSetOfTheOtherIsDeleted() = gym(Planned(1001), Planned(1002)) {
        act { toggleSetComplete(0, 0) }
        turnInlineOn()
        act { quickAddExercises(listOf(availableExercises.value.first { it.id == 1001 }), { "strength" }, 60) }
        act { removeSetFromExercise(0, 0) }
        assertComesBackTheSame()
        assertEquals(3, exercises.size)
    }

    @Test
    fun anExerciseSwappedForOneOfTheRoutineLeavesBoth() = gym(Planned(1001), Planned(1002), Planned(1003)) {
        act { toggleSetComplete(0, 0) }
        turnInlineOn()
        act { swapExercise(1, 1003, 3, "8", 60) }
        assertEquals(listOf(1001, 1003, 1003), exercises.map { it.exercise.id })
        assertComesBackTheSame()
    }

    // ---- logged sets ----

    @Test
    fun setsTickedInABurstComeBackTicked() = gym(Planned(1001), Planned(1002)) {
        act { toggleSetComplete(0, 0); toggleSetComplete(0, 1); toggleSetComplete(0, 2) }
        assertEquals(listOf(1, 2, 3), exercises[0].done())
        leaveAndComeBack()
        turnInlineOn()
        leaveAndComeBack()
        assertEquals(listOf(1, 2, 3), exercises[0].done())
        assertEquals(3, rows().size)
    }

    @Test
    fun setsLoggedBeforeAndAfterASwapComeBackTicked() = gym(Planned(1001, repsMax = 12), Planned(1002, repsMax = 12), Planned(1003), Planned(1004)) {
        act { toggleSetComplete(0, 0); toggleSetComplete(0, 1); toggleSetComplete(0, 2) }
        act { (0..2).forEach { toggleSetComplete(2, it) } }
        act { swapExercise(1, 1005, 3, "6", 0, repsMax = 8) }
        act { toggleSetComplete(1, 0) }
        leaveAndComeBack()
        turnInlineOn()
        assertComesBackTheSame()
        assertEquals(mapOf(1001 to 3, 1003 to 3, 1005 to 1, 1004 to 0), exercises.associate { it.exercise.id to it.done().size })
    }

    @Test
    fun turningTheSettingOnWithTheWorkoutOpenKeepsTheSets() = gym(Planned(1001), Planned(1002)) {
        act { toggleSetComplete(0, 0); toggleSetComplete(0, 1); toggleSetComplete(0, 2) }
        val before = exercises
        turnInlineOn()
        assertEquals(before, exercises)
    }

    /** The screen closed at every moment after [tap], from at once to well after everything is written. */
    private fun closedAtAnyMoment(
        vararg routine: Planned = arrayOf(Planned(1001), Planned(1002)),
        prepare: suspend Gym.() -> Unit = {}, tap: WorkoutModel.() -> Unit, check: suspend Gym.(String) -> Unit
    ) {
        (0..20).forEach { step ->
            gym(*routine) {
                prepare()
                val tapped = TimeSource.Monotonic.markNow()
                model.tap()
                // In the app what a tap launches starts at once (Main.immediate); here it takes one turn of the loop
                do yield() while (tapped.elapsedNow() < (step * 200).microseconds)
                leaveAndComeBack()
                turnInlineOn()
                check("left after ${step * 200} µs")
            }
        }
    }

    @Test
    fun setsTickedJustBeforeLeavingAreSaved() = closedAtAnyMoment(
        tap = { toggleSetComplete(0, 0); toggleSetComplete(0, 1); toggleSetComplete(0, 2) }
    ) { moment ->
        assertEquals(listOf(1001, 1002), exercises.map { it.exercise.id }, moment)
        assertEquals(listOf(1, 2, 3), exercises[0].done(), moment)
        // Written once each, in the order they were ticked, as the first exercise done
        assertEquals(listOf(1, 2, 3), rows().sortedBy { it.id }.map { it.numeroSerie }, moment)
        assertEquals(setOf(0), rows().map { it.ordineEsercizio }.toSet(), moment)
        // Ticking the other exercise afterwards still works on the same rows
        act { toggleSetComplete(1, 0) }
        assertEquals(listOf(0, 0, 0, 1), rows().map { it.ordineEsercizio }.sorted(), moment)
    }

    @Test
    fun aSetUntickedJustBeforeLeavingIsSaved() = closedAtAnyMoment(
        prepare = { act { toggleSetComplete(0, 0) } },
        tap = { toggleSetComplete(0, 0) }
    ) { moment ->
        assertEquals(listOf(1001, 1002), exercises.map { it.exercise.id }, moment)
        assertEquals(emptyList(), exercises[0].done(), moment)
        assertFalse(exercises[0].hasExecutionRank, moment)
    }

    @Test
    fun aWeightTypedJustBeforeLeavingIsSaved() = closedAtAnyMoment(
        prepare = { act { toggleSetComplete(0, 0) } },
        tap = { updateSetWeight(0, 1, 42f) }
    ) { moment -> assertEquals(42f, exercises[0].sets[1].weight, moment) }

    @Test
    fun aNoteTypedJustBeforeLeavingIsSaved() = closedAtAnyMoment(
        prepare = { act { toggleSetComplete(0, 0) } },
        tap = { updateSetNote(0, 0, "ok") }
    ) { moment ->
        assertEquals("ok", exercises[0].sets[0].note, moment)
        assertEquals(listOf(1), exercises[0].done(), moment)
    }

    @Test
    fun aSetAddedJustBeforeLeavingIsSaved() = closedAtAnyMoment(
        prepare = { act { toggleSetComplete(0, 0) } },
        tap = { addSetToExercise(0) }
    ) { moment -> assertEquals(listOf(1, 2, 3, 4), exercises[0].sets.map { it.setNumber }, moment) }

    @Test
    fun aSetDeletedJustBeforeLeavingStaysDeleted() = closedAtAnyMoment(
        prepare = { act { toggleSetComplete(0, 0) }; act { toggleSetComplete(0, 2) } },
        tap = { removeSetFromExercise(0, 1) }
    ) { moment ->
        assertEquals(listOf(1, 2), exercises[0].sets.map { it.setNumber }, moment)
        assertEquals(listOf(1, 2), exercises[0].done(), moment)
        assertEquals(listOf(1, 2), rows().map { it.numeroSerie }.sorted(), moment)
    }

    @Test
    fun aSetTickedWithAnotherDeletedJustBeforeLeavingIsSaved() = closedAtAnyMoment(
        prepare = { act { toggleSetComplete(0, 0) } },
        tap = { toggleSetComplete(0, 1); removeSetFromExercise(0, 2) }
    ) { moment ->
        assertEquals(listOf(1, 2), exercises[0].sets.map { it.setNumber }, moment)
        assertEquals(listOf(1, 2), exercises[0].done(), moment)
    }

    @Test
    fun exercisesReorderedJustBeforeLeavingStayInTheirNewOrder() = closedAtAnyMoment(
        Planned(1001), Planned(1002), Planned(1003),
        prepare = { turnInlineOn() },
        tap = { reorderExercises(listOf(2, 0, 1)) }
    ) { moment ->
        assertEquals(listOf(1003, 1001, 1002), exercises.map { it.exercise.id }, moment)
        assertEquals(List(3) { listOf(1, 2, 3) }, exercises.map { ex -> ex.sets.map { it.setNumber } }, moment)
    }

    @Test
    fun aCardioDoneJustBeforeLeavingIsSaved() = closedAtAnyMoment(
        Planned(1008), Planned(1001),
        tap = { completeCardio(5f, 1200) }
    ) { moment ->
        val cardio = exercises.single { it.exercise.id == 1008 }
        val first = cardio.cardioSets.first()
        assertEquals(Triple(true, 5f, 1200), Triple(first.isCompleted, first.distanceKm, first.elapsedSeconds), moment)
        assertEquals(cardio.cardioSets.size, cardio().size, moment)
    }

    @Test
    fun aCardioDoneRightAfterItsStartIsWrittenOnce() = closedAtAnyMoment(
        Planned(1008), Planned(1001),
        tap = { startCardioTimer(); completeCardio(5f, 1200) }
    ) { moment ->
        val cardio = exercises.single { it.exercise.id == 1008 }
        assertEquals(1, cardio().count { it.isCompleted }, moment)
        assertEquals(cardio.cardioSets.size, cardio().size, moment)
    }

    @Test
    fun aCardioStartedJustBeforeLeavingIsStillRunning() = closedAtAnyMoment(
        Planned(1008), Planned(1001),
        tap = { startCardioTimer() }
    ) { moment -> assertTrue(model.state.value.cardioTimerRunning, moment) }

    @Test
    fun theNoteAndEffortOfACardioTypedJustBeforeLeavingAreSaved() = closedAtAnyMoment(
        Planned(1008), Planned(1001),
        tap = { completeCardio(5f, 1200); updateCardioSetRpe(0, 0, 8f); updateCardioSetNote(0, 0, "ok") }
    ) { moment ->
        val first = exercises.single { it.exercise.id == 1008 }.cardioSets.first()
        assertEquals(Triple(true, 8f, "ok"), Triple(first.isCompleted, first.rpe, first.note), moment)
    }

    /** A set unticked and another ticked at once: the order given back by the first is taken again by the second. */
    @Test
    fun aSetTickedRightAfterUntickingTheOnlyOneStaysInItsExercise() = gym(Planned(1001), Planned(1002)) {
        act { toggleSetComplete(0, 0) }
        act { toggleSetComplete(0, 0); toggleSetComplete(0, 1) }
        assertComesBackTheSame()
        assertEquals(listOf(2), exercises.first { it.exercise.id == 1001 }.done())
    }

    // ---- The same exercise twice in the routine ----

    /** Which exercise of the routine has which sets (null for the ones added during the workout). */
    private fun List<WorkoutExerciseState>.byRun(): Map<Int?, List<String>> = groupBy { it.planDetails?.id }.mapValues { (_, runs) ->
        runs.map { ex -> ex.seen() + ex.supersetId.orEmpty() + ex.cardioSets.joinToString { "${it.setNumber}${it.isCompleted}${it.elapsedSeconds}" } }.sorted()
    }

    private suspend fun Gym.assertEveryRunComesBackTheSame(about: String = "") {
        val before = exercises.byRun()
        leaveAndComeBack()
        assertEquals(before, exercises.byRun(), about)
    }

    private val heavyThenLight = arrayOf(Planned(1001, sets = 5, reps = "5"), Planned(1002), Planned(1001, sets = 3, reps = "12"))

    @Test
    fun theSecondRunOfAnExerciseDoneFirstStaysTheSecond() = gym(*heavyThenLight) {
        act { toggleSetComplete(2, 0) }
        assertEveryRunComesBackTheSame("one set done")
        act { toggleSetComplete(0, 1) }
        assertEveryRunComesBackTheSame("once more")
    }

    @Test
    fun aSetRemovedFromTheFirstRunStaysRemovedFromIt() = gym(Planned(1001), Planned(1002), Planned(1001)) {
        act { toggleSetComplete(2, 0) }
        act { removeSetFromExercise(0, 2) }
        assertEveryRunComesBackTheSame()
        assertEquals(listOf(2, 3, 3), exercises.sortedBy { it.planDetails!!.ordine }.map { it.sets.size })
    }

    @Test
    fun theOnlySetOfTheSecondRunUntickedLeavesBothAsTheyWere() = gym(*heavyThenLight) {
        act { toggleSetComplete(2, 0) }
        act { updateSetWeight(2, 1, 20f) }
        act { toggleSetComplete(2, 0) }
        assertEveryRunComesBackTheSame()
    }

    @Test
    fun aWeightTypedOnTheSecondRunOnlyStaysOnIt() = gym(*heavyThenLight) {
        act { updateSetWeight(2, 0, 20f) }
        assertEveryRunComesBackTheSame()
    }

    @Test
    fun theSecondRunOfAnAdvancedExerciseDoneFirstStaysTheSecond() = gym(
        Planned(1001, blocks = sixSets), Planned(1002), Planned(1001, blocks = listOf(PrescriptionBlock(sets = 4, reps = "12"))), advanced = true
    ) {
        act { toggleSetComplete(2, 0) }
        act { removeSetFromExercise(0, 2) }
        assertEveryRunComesBackTheSame()
    }

    @Test
    fun runsOfTheSameExerciseReorderedComeBackInTheirNewOrder() = gym(*heavyThenLight) {
        turnInlineOn()
        act { reorderExercises(listOf(2, 0, 1)) }
        val order = exercises.map { it.planDetails?.id }
        assertEveryRunComesBackTheSame()
        assertEquals(order, exercises.map { it.planDetails?.id })
    }

    @Test
    fun anAddedRunDoneBeforeTheOneOfTheRoutineStaysAdded() = gym(Planned(1001, sets = 5, reps = "5"), Planned(1002)) {
        turnInlineOn()
        act { quickAddExercises(listOf(availableExercises.value.first { it.id == 1001 }), { "strength" }, 60) }
        act { toggleSetComplete(2, 0) }
        assertEveryRunComesBackTheSame()
    }

    @Test
    fun aRunSwappedWithTheOtherDoneFirstStaysSwapped() = gym(*heavyThenLight) {
        act { toggleSetComplete(2, 0) }
        act { swapExercise(0, 1003, 3, "8", 60) }
        assertEveryRunComesBackTheSame()
    }

    @Test
    fun aRunDoneBeforeTheOneSwappedForItStaysTheRoutines() = gym(Planned(1001, sets = 5, reps = "5"), Planned(1002), Planned(1003, sets = 4)) {
        act { swapExercise(0, 1003, 3, "8", 60) }
        act { toggleSetComplete(2, 0) }
        assertEveryRunComesBackTheSame()
    }

    /** Whatever is done to the runs, in any order and with the workout reopened now and then, each keeps its own sets. */
    @Test
    fun runsOfTheSameExerciseNeverMixUp() = (1..12).forEach { seed ->
        gym(Planned(1001, sets = 5, reps = "5"), Planned(1002), Planned(1001, sets = 3, reps = "12"), Planned(1001, sets = 4)) {
            val random = Random(seed)
            val steps = mutableListOf<String>()
            turnInlineOn()
            repeat(12) {
                val exercise = random.nextInt(exercises.size)
                val set = random.nextInt(exercises[exercise].sets.size.coerceAtLeast(1))
                when (random.nextInt(7)) {
                    0, 1, 2 -> { steps += "tick $exercise/$set"; act { toggleSetComplete(exercise, set) } }
                    3 -> if (exercises[exercise].sets.size > 1) { steps += "remove $exercise/$set"; act { removeSetFromExercise(exercise, set) } }
                    4 -> { steps += "add a set to $exercise"; act { addSetToExercise(exercise) } }
                    5 -> { steps += "weight $exercise/$set"; act { updateSetWeight(exercise, set, 10f + it) } }
                    6 -> {
                        val (started, waiting) = exercises.indices.partition { exercises[it].hasExecutionRank }
                        steps += "reorder"
                        act { reorderExercises(started + waiting.shuffled(random)) }
                    }
                }
                assertEveryRunComesBackTheSame("seed $seed: $steps")
            }
        }
    }

    @Test
    fun theSecondRunOfACardioDoneFirstStaysTheSecond() = gym(Planned(1008, sets = 1), Planned(1002), Planned(1008, sets = 3)) {
        act { goToExercise(2) }
        act { completeCardio(5f, 1200) }
        assertEveryRunComesBackTheSame()
    }

    @Test
    fun anExerciseSwappedForACardioOfTheRoutineLeavesBoth() = gym(Planned(1008, sets = 2), Planned(1002), Planned(1001)) {
        act { swapToCardioExercise(2, 1008, 20) }
        assertEveryRunComesBackTheSame("just swapped")
        act { goToExercise(2) }
        act { completeCardio(5f, 1200) }
        assertEveryRunComesBackTheSame("and done")
    }

    @Test
    fun aRunSwappedAndSwappedBackKeepsItsPlace() = gym(*heavyThenLight) {
        act { toggleSetComplete(2, 0) }
        act { swapExercise(0, 1003, 3, "8", 60) }
        act { swapExercise(0, 1001, 4, "6", 60) }
        assertEveryRunComesBackTheSame()
    }

    @Test
    fun aWarmupStillRunningKeepsItsWholeTime() = gym(Planned(1001)) {
        // 45 seconds left of two minutes
        repo.updateWarmupTimer(session, 1_045_000L, 120)
        leaveAndComeBack()
        assertEquals(45 to 120, model.state.value.run { warmupTimerRemaining to warmupTimerTotalSeconds })
        act { adjustWarmupTime(30) }
        assertEquals(75 to 150, model.state.value.run { warmupTimerRemaining to warmupTimerTotalSeconds })
        assertEquals(150, repo.getSessionWithSets(session).first()!!.session.totalWarmupSeconds)
    }
}
