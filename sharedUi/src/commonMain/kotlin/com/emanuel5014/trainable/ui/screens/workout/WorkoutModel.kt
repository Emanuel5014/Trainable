package com.emanuel5014.trainable.ui.screens.workout

import com.emanuel5014.trainable.domain.exercise.ExerciseTraits
import com.emanuel5014.trainable.domain.exercise.CardioHistory
import com.emanuel5014.trainable.domain.exercise.ExerciseHistory
import com.emanuel5014.trainable.ui.components.PastTime
import com.emanuel5014.trainable.domain.prescription.IntensityType
import com.emanuel5014.trainable.data.local.entity.ExerciseEquipmentEntity
import com.emanuel5014.trainable.domain.session.SessionName
import com.emanuel5014.trainable.data.local.entity.straightReps
import com.emanuel5014.trainable.data.local.entity.encodePerformed
import com.emanuel5014.trainable.data.local.entity.parts
import com.emanuel5014.trainable.data.local.entity.pauses
import com.emanuel5014.trainable.data.local.entity.performed
import com.emanuel5014.trainable.domain.prescription.SetPerformance
import com.emanuel5014.trainable.data.local.entity.SetLogKind
import com.emanuel5014.trainable.data.local.entity.TIME_AND_REPS
import com.emanuel5014.trainable.data.local.entity.kind
import com.emanuel5014.trainable.domain.prescription.TimeAndReps
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.data.local.entity.ExerciseEntity
import com.emanuel5014.trainable.data.local.entity.PlanExerciseEntity
import com.emanuel5014.trainable.data.local.entity.SessionExerciseSwapEntity
import com.emanuel5014.trainable.data.local.entity.SessionPrescriptionEditEntity
import com.emanuel5014.trainable.data.local.entity.SessionSetCountEntity
import com.emanuel5014.trainable.domain.session.SessionSetCounts
import com.emanuel5014.trainable.data.local.entity.forExercise
import com.emanuel5014.trainable.data.local.entity.forRun
import com.emanuel5014.trainable.data.local.entity.SetLogEntity
import com.emanuel5014.trainable.data.local.entity.CardioLogEntity
import com.emanuel5014.trainable.data.local.relation.PlanExerciseWithDetails
import com.emanuel5014.trainable.data.local.relation.SetWithExercise
import com.emanuel5014.trainable.data.local.entity.belongsTo
import com.emanuel5014.trainable.data.local.entity.exerciseIn
import com.emanuel5014.trainable.data.local.entity.exerciseKey
import com.emanuel5014.trainable.data.repository.ExerciseRepository
import com.emanuel5014.trainable.data.repository.JournalRepository
import com.emanuel5014.trainable.data.repository.OneRepMaxRepository
import com.emanuel5014.trainable.domain.journal.SessionJournal
import com.emanuel5014.trainable.data.local.entity.OneRepMaxEntity
import com.emanuel5014.trainable.data.local.entity.repsRange
import com.emanuel5014.trainable.data.local.entity.toPrescriptionBlocks
import com.emanuel5014.trainable.data.local.entity.wasPrescribedLike
import com.emanuel5014.trainable.data.local.entity.withRepsRange
import com.emanuel5014.trainable.domain.emom.EmomClock
import com.emanuel5014.trainable.domain.emom.EmomPhase
import com.emanuel5014.trainable.domain.prescription.DoubleProgression
import com.emanuel5014.trainable.domain.prescription.LegacyReps
import com.emanuel5014.trainable.domain.prescription.LoadCalculator
import com.emanuel5014.trainable.domain.prescription.PlannedSet
import com.emanuel5014.trainable.domain.prescription.PrescriptionBlock
import com.emanuel5014.trainable.domain.prescription.PrescriptionExpander
import com.emanuel5014.trainable.domain.prescription.PrescriptionFormatter
import com.emanuel5014.trainable.domain.prescription.LoadShift
import com.emanuel5014.trainable.domain.prescription.ProgramEditKind
import com.emanuel5014.trainable.domain.prescription.ProgramEditScope
import com.emanuel5014.trainable.domain.prescription.RepMode
import com.emanuel5014.trainable.domain.prescription.RepRange
import com.emanuel5014.trainable.domain.prescription.ResolvedPrescription
import com.emanuel5014.trainable.domain.prescription.Technique
import com.emanuel5014.trainable.domain.prescription.TechniqueCodec
import com.emanuel5014.trainable.data.repository.UserPreferencesRepository
import com.emanuel5014.trainable.data.repository.WorkoutRepository
import com.emanuel5014.trainable.ui.screens.history.sessionName
import com.emanuel5014.trainable.util.DistanceUnitConverter
import com.emanuel5014.trainable.util.WeightUnitConverter
import com.emanuel5014.trainable.util.notification.EmomNotificationAction
import com.emanuel5014.trainable.util.notification.EmomNotificationInfo
import com.emanuel5014.trainable.util.notification.WorkoutTimers
import com.emanuel5014.trainable.util.notification.TimerAction
import com.emanuel5014.trainable.util.notification.WarmupTimerAction
import com.emanuel5014.trainable.util.notification.EmomAction
import com.emanuel5014.trainable.util.notification.EmomCue
import com.emanuel5014.trainable.util.notification.NextSetKey
import com.emanuel5014.trainable.util.notification.RestNextSet
import com.emanuel5014.trainable.util.notification.LiveSegment
import com.emanuel5014.trainable.util.notification.LiveSetKind
import com.emanuel5014.trainable.util.notification.WorkoutLiveCard
import com.emanuel5014.trainable.domain.session.WorkoutTitle
import com.emanuel5014.trainable.data.repository.ExerciseMediaImport
import com.emanuel5014.trainable.util.sortedByKeys
import kotlinx.coroutines.IO
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import com.emanuel5014.trainable.ui.screens.dashboard.LiveExercise
import com.emanuel5014.trainable.ui.screens.dashboard.LiveSet
import com.emanuel5014.trainable.ui.screens.dashboard.LiveNextSet
import com.emanuel5014.trainable.ui.screens.dashboard.LiveWorkoutSnapshot
import com.emanuel5014.trainable.ui.screens.dashboard.SetKind

/** Workout execution state and actions shared by Android and iOS. The owner supplies its lifecycle scope. */
@OptIn(kotlin.uuid.ExperimentalUuidApi::class, kotlinx.coroutines.FlowPreview::class)
class WorkoutModel(
    private val workoutRepository: WorkoutRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val exerciseRepository: ExerciseRepository,
    private val workoutTimers: WorkoutTimers,
    private val workoutText: () -> WorkoutText,
    private val miniSetStore: WorkoutMiniSetStore,
    private val oneRepMaxRepository: OneRepMaxRepository,
    private val journalRepository: JournalRepository,
    private val languageCodes: kotlinx.coroutines.flow.Flow<String>,
    private val modelScope: kotlinx.coroutines.CoroutineScope,
    planId: Int? = null,
    sessionId: Int? = null,
    quickStart: Boolean = false,
    workoutName: String? = null,
    /** Token of the set the dashboard's "Serie fatta" asked for: ticked once the workout is resumed, if still the one to do. */
    logSetOnOpen: String? = null,
    /** Week of a multi-week routine to train instead of its current one (chosen in the routine detail). */
    private val requestedProgramWeek: Int? = null,
    /** With [quickStart]: the workout to copy the exercises of. */
    repeatSessionId: Int? = null,
    /** With [quickStart]: the workout starts by asking which cardio to do. */
    cardioStart: Boolean = false,
    private val nowMillis: () -> Long = { kotlin.time.Clock.System.now().toEpochMilliseconds() }
) {

    private val _state = MutableStateFlow(WorkoutState(cardioStart = cardioStart))
    val state: StateFlow<WorkoutState> = _state.asStateFlow()

    private val _navigationEvent = MutableSharedFlow<WorkoutNavEvent>()
    val navigationEvent: SharedFlow<WorkoutNavEvent> = _navigationEvent.asSharedFlow()

    sealed class WorkoutNavEvent {
        object NavigateBack : WorkoutNavEvent()
        object ProgramCompleted : WorkoutNavEvent()
    }

    /** Mirrors the "advanced programming" setting for code that can't suspend (e.g. finishing a workout). */
    private var advancedEnabled = false

    private companion object {
        /** Fetch every set of the previous session (advanced exercises match them per block). */
        const val ALL_SETS = 500

        /** Finished workouts read for the quick workout's "Repeat a workout", and how many of them it lists. */
        const val RECENT_WORKOUTS_SCANNED = 20
        const val RECENT_WORKOUTS_SHOWN = 8

        /** Wait after the last change before the dashboard's copy is written (a tick changes the state several times). */
        const val LIVE_SNAPSHOT_DEBOUNCE_MILLIS = 300L

        /** Wait after the last change before the live card is redrawn: a tick changes the state several times. */
        const val LIVE_CARD_DEBOUNCE_MILLIS = 120L

        /**
         * Serialises the creation of set rows so a set is never inserted twice (draft rows vs. completing it). Shared by
         * all models: the workout opened again waits here for what the screen just closed is still writing.
         */
        val setRowsLock = Mutex()
    }

    /** Runs [write] with [setRowsLock] held and to its end: once a tap was taken, closing the screen must not lose it. */
    private suspend fun <T> writingRows(write: suspend () -> T): T = withContext(NonCancellable) { setRowsLock.withLock { write() } }

    /**
     * Saves the changed [row] of a set. Its order and superset are read when it is written, not when it was built: a tick
     * or a link waiting before it may have moved the exercise, and the row must not go back to where it was.
     */
    private fun saveRow(row: SetLogEntity) {
        modelScope.launch {
            writingRows {
                val exercise = _state.value.exercises.firstOrNull { ex -> ex.sets.any { it.id == row.id } }
                workoutRepository.updateSet(if (exercise == null) row else row.copy(ordineEsercizio = exercise.executionOrder, supersetId = exercise.supersetId))
            }
        }
    }

    private val _languageCode = MutableStateFlow("en")
    val languageCode: StateFlow<String> = _languageCode.asStateFlow()

    /** The exercises the user can pick; the ones deleted from the library are only in [_allExercises]. */
    private val _availableExercises = MutableStateFlow<List<ExerciseEntity>>(emptyList())
    val availableExercises: StateFlow<List<ExerciseEntity>> = _availableExercises.asStateFlow()

    /** Every exercise, also the deleted ones a routine or a workout of the user still has (they keep working as before). */
    private val _allExercises = MutableStateFlow<List<ExerciseEntity>>(emptyList())

    /** Exercise id -> file name of the user's own image/GIF, for the exercises that have one. */
    val exerciseMedia: StateFlow<Map<Int, String>> = _allExercises
        .map { exercises -> exercises.mapNotNull { exercise -> exercise.mediaPath?.let { exercise.id to it } }.toMap() }
        .stateIn(modelScope, SharingStarted.Eagerly, emptyMap())

    /** Exercise id -> machine setup as typed, for the exercises that have one (issue #67). */
    val exerciseSetupNotes: StateFlow<Map<Int, String>> = _allExercises
        .map { exercises -> exercises.mapNotNull { e -> e.setupNote?.takeIf { it.isNotBlank() }?.let { e.id to it } }.toMap() }
        .stateIn(modelScope, SharingStarted.Eagerly, emptyMap())

    /** Saves the machine setup of the exercise; every run of it in the workout shows it through [exerciseSetupNotes]. */
    fun setExerciseSetup(exerciseId: Int, text: String?) {
        modelScope.launch { exerciseRepository.setSetupNote(exerciseId, text) }
    }

    /** Every piece of equipment of every exercise: the chip and the sheet of an exercise show its own. */
    val equipment: StateFlow<List<ExerciseEquipmentEntity>> = workoutRepository.getAllEquipment()
        .stateIn(modelScope, SharingStarted.Eagerly, emptyList())

    /** The equipment the exercise was last done on, if it still exists: the one a new run starts on. */
    private suspend fun defaultEquipmentFor(exerciseId: Int): Int? {
        val last = workoutRepository.getLastEquipmentForExercise(exerciseId) ?: return null
        return last.takeIf { id -> workoutRepository.getEquipmentFor(exerciseId).first().any { it.id == id } }
    }

    /** First time on [equipmentId] (nothing done on it yet): the last working set on another one, to start from. */
    private suspend fun equipmentStartFor(exerciseId: Int, equipmentId: Int?, previous: List<SetLogEntity>): EquipmentStart? {
        if (equipmentId == null || previous.isNotEmpty()) return null
        return workoutRepository.getLastWorkingSetOffEquipment(exerciseId, equipmentId)
            ?.let { EquipmentStart(it.equipmentId, it.pesoSollevato, it.repsEffettive) }
    }

    /** The last working set done on each piece of equipment of the exercise (for the sheet that picks one). */
    suspend fun lastSetsOnEquipment(exerciseId: Int): Map<Int, SetLogEntity> =
        workoutRepository.getEquipmentFor(exerciseId).first().mapNotNull { item ->
            QuickAddPlan.workingSets(workoutRepository.getLastWorkoutSetsOnEquipment(exerciseId, item.id))
                .filter { it.isCompleted && !it.isWarmup }
                .maxByOrNull { it.pesoSollevato }
                ?.let { item.id to it }
        }.toMap()

    /**
     * The exercise is done on [equipmentId] (null: no specific one) from now on: its rows move to it, and the sets still
     * to do take the weights of the last time on it (none yet: the start offered by [EquipmentStart], or the starting weight).
     */
    fun chooseEquipment(exerciseIndex: Int, equipmentId: Int?) {
        val current = _state.value
        val exState = current.exercises.getOrNull(exerciseIndex) ?: return
        if (exState.isCardio || exState.equipmentId == equipmentId) return
        val exerciseId = exState.exercise.id
        _state.update { curr ->
            val list = curr.exercises.toMutableList()
            val ex = list.getOrNull(exerciseIndex)?.takeIf { it.exercise.id == exerciseId } ?: return@update curr
            list[exerciseIndex] = ex.copy(equipmentId = equipmentId, equipmentStart = null)
            curr.copy(exercises = list)
        }
        modelScope.launch {
            current.sessionId?.let { workoutRepository.setInstanceEquipment(it, exerciseId, exState.executionOrder, equipmentId) }
            val outsideRoutine = exState.planDetails == null || exState.swappedExerciseId != null
            val previous = getPreviousSetsForExercise(current.planId, exerciseId, ALL_SETS, outsideRoutine, equipmentId = equipmentId)
            val start = equipmentStartFor(exerciseId, equipmentId, previous)
            val fallback = previous.firstOrNull { !it.isWarmup }?.pesoSollevato ?: previous.lastOrNull()?.pesoSollevato
                ?: workoutRepository.startingWeightFor(exState.planDetails, exerciseId, onEquipment = equipmentId != null)
            var changed: List<WorkoutSetState> = emptyList()
            _state.update { curr ->
                val list = curr.exercises.toMutableList()
                val ex = list.getOrNull(exerciseIndex)?.takeIf { it.exercise.id == exerciseId && it.equipmentId == equipmentId }
                    ?: return@update curr
                val sets = ex.sets.map { set ->
                    if (set.isCompleted || set.isWarmup) return@map set
                    // Set by set, as a new workout fills them (see initializeNewWorkout)
                    val prev = previous.getOrNull(set.setNumber - 1)
                    val keepsLoad = set.keepsLoadOnAnyEquipment
                    set.copy(
                        weight = if (keepsLoad) set.weight else prev?.pesoSollevato ?: fallback,
                        previousWeight = prev?.pesoSollevato,
                        previousReps = prev?.repsEffettive,
                        previousNote = prev?.note,
                        previousTimeSeconds = prev?.durataSecondi
                    )
                }
                changed = sets.filterIndexed { i, set -> set.id != null && set != ex.sets[i] }
                val range = sets.firstNotNullOfOrNull { it.repsRange }
                list[exerciseIndex] = ex.copy(
                    sets = sets,
                    previousPerformance = previousPerformanceText(previous, SetLogKind.ofExerciseType(ex.exerciseType)),
                    progression = if (range != null && ex.blocks.isEmpty()) {
                        progressionFor(ex.planDetails?.serieTarget ?: sets.size, range, previous, curr.weightUnit, curr.loadRoundingIncrement)
                    } else ex.progression,
                    progressionDismissed = false,
                    equipmentStart = start
                )
                curr.copy(exercises = list)
            }
            val sessionId = _state.value.sessionId ?: return@launch
            val ex = _state.value.exercises.getOrNull(exerciseIndex)?.takeIf { it.exercise.id == exerciseId } ?: return@launch
            changed.forEach { saveRow(it.toLogEntity(sessionId, ex, ex.executionOrder)) }
            if (_state.value.isDeload) rescaleForDeload(true, exerciseIndex)
        }
    }

    /** A load from the 1RM, a fixed one or a bodyweight one does not depend on the equipment; Time & Reps has no weight. */
    private val WorkoutSetState.keepsLoadOnAnyEquipment: Boolean
        get() = isTimeAndReps || prescription?.intensityType in setOf(IntensityType.PERCENT, IntensityType.WEIGHT, IntensityType.BODYWEIGHT)

    /** Adds a piece of equipment to the exercise and does the exercise on it. */
    fun addEquipmentAndChoose(exerciseIndex: Int, name: String) {
        val exState = _state.value.exercises.getOrNull(exerciseIndex) ?: return
        if (name.isBlank()) return
        modelScope.launch {
            val id = workoutRepository.addEquipment(exState.exercise.id, name)
            chooseEquipment(exerciseIndex, id)
        }
    }

    fun renameEquipment(id: Int, name: String) {
        if (name.isBlank()) return
        modelScope.launch { workoutRepository.renameEquipment(id, name) }
    }

    fun setEquipmentSetup(id: Int, text: String?) {
        modelScope.launch { workoutRepository.setEquipmentSetupNote(id, text) }
    }

    /** Deletes a piece of equipment; the runs of this workout on it go on with no specific one. */
    fun deleteEquipment(id: Int) {
        _state.update { curr ->
            curr.copy(exercises = curr.exercises.map { if (it.equipmentId == id) it.copy(equipmentId = null, equipmentStart = null) else it })
        }
        modelScope.launch { workoutRepository.deleteEquipment(id) }
    }

    /** The sets still to do start from the weight last used on the other equipment ([EquipmentStart]). */
    fun startFromOtherEquipment(exerciseIndex: Int) {
        val start = _state.value.exercises.getOrNull(exerciseIndex)?.equipmentStart ?: return
        var changed: List<WorkoutSetState> = emptyList()
        _state.update { curr ->
            val list = curr.exercises.toMutableList()
            val ex = list.getOrNull(exerciseIndex) ?: return@update curr
            val sets = ex.sets.map { set ->
                val keepsLoad = set.keepsLoadOnAnyEquipment
                if (set.isCompleted || set.isWarmup || keepsLoad) set else set.copy(weight = start.weightKg)
            }
            changed = sets.filterIndexed { i, set -> set.id != null && set != ex.sets[i] }
            list[exerciseIndex] = ex.copy(sets = sets, equipmentStart = null)
            curr.copy(exercises = list)
        }
        val sessionId = _state.value.sessionId ?: return
        val ex = _state.value.exercises.getOrNull(exerciseIndex) ?: return
        changed.forEach { saveRow(it.toLogEntity(sessionId, ex, ex.executionOrder)) }
    }

    fun dismissEquipmentStart(exerciseIndex: Int) {
        _state.update { curr ->
            val list = curr.exercises.toMutableList()
            val ex = list.getOrNull(exerciseIndex) ?: return@update curr
            list[exerciseIndex] = ex.copy(equipmentStart = null)
            curr.copy(exercises = list)
        }
    }

    /** Exercise id -> bar weight in kg (null = the default bar), for the exercises that use the plate calculator. */
    val plateCalculatorExercises: StateFlow<Map<Int, Float?>> = _allExercises
        .map { exercises -> exercises.filter { it.plateCalculator }.associate { it.id to it.plateBarKg } }
        .stateIn(modelScope, SharingStarted.Eagerly, emptyMap())

    fun setPlateCalculator(exerciseId: Int, enabled: Boolean, barKg: Float?) {
        modelScope.launch { exerciseRepository.setPlateCalculator(exerciseId, enabled, barKg) }
    }

    private val _mediaMessages = MutableSharedFlow<ExerciseMediaImport>(extraBufferCapacity = 1)
    val mediaMessages: SharedFlow<ExerciseMediaImport> = _mediaMessages.asSharedFlow()

    fun setExerciseMedia(exerciseId: Int, uri: String) {
        modelScope.launch {
            exerciseRepository.attachExerciseMedia(exerciseId, uri).takeUnless { it is ExerciseMediaImport.Saved }?.let { _mediaMessages.emit(it) }
        }
    }

    fun removeExerciseMedia(exerciseId: Int) {
        modelScope.launch { exerciseRepository.removeExerciseMedia(exerciseId) }
    }

    private val _categories = MutableStateFlow<List<String>>(emptyList())
    val categories: StateFlow<List<String>> = _categories.asStateFlow()

    /**
     * Exercise id -> when it was last done (cardio too), for the order and the notes of the quick workout picker. Read
     * once, on [loadQuickWorkoutHistory]: only finished workouts count, so nothing done during this one changes it.
     */
    private val _exerciseLastDone = MutableStateFlow<Map<Int, Long>>(emptyMap())
    val exerciseLastDone: StateFlow<Map<Int, Long>> = _exerciseLastDone.asStateFlow()

    /** The last finished workouts a quick workout can start from (its empty screen), read on [loadQuickWorkoutHistory]. */
    private val _repeatableWorkouts = MutableStateFlow<List<RepeatableWorkout>?>(null)
    val repeatableWorkouts: StateFlow<List<RepeatableWorkout>?> = _repeatableWorkouts.asStateFlow()

    private var quickHistoryLoaded = false

    /** Reads what the quick workout screen shows from the past, once per workout. */
    fun loadQuickWorkoutHistory() {
        if (quickHistoryLoaded) return
        quickHistoryLoaded = true
        modelScope.launch {
            _exerciseLastDone.value = workoutRepository.getExerciseLastDone().associate { it.exerciseId to it.timestamp }
        }
        modelScope.launch {
            val names = _allExercises.value.ifEmpty { exerciseRepository.getAllExercisesIncludingDeleted().first() }
                .associate { it.id to it.nome }
            val sessions = workoutRepository.getRecentSessionsWithDetails(RECENT_WORKOUTS_SCANNED).first()
            _repeatableWorkouts.value = RepeatableWorkout.of(sessions, names).take(RECENT_WORKOUTS_SHOWN)
        }
    }

    private val _cardioSuggestions = MutableStateFlow<List<SuggestedCardio>?>(null)

    /** The cardio to propose when the workout starts by asking for one: the ones done first, newest first. Null until read. */
    val cardioSuggestions: StateFlow<List<SuggestedCardio>?> = _cardioSuggestions.asStateFlow()

    fun loadCardioSuggestions() {
        if (_cardioSuggestions.value != null) return
        modelScope.launch {
            _cardioSuggestions.value = exerciseRepository.cardioSuggestions(workoutRepository.recentCardioExercises())
                .sortedByDescending { it.lastUsed ?: 0L }
                .map { SuggestedCardio(it.exercise, if (it.lastUsed == null) null else pastTimes(it.exercise).firstOrNull() as? PastTime.Cardio) }
        }
    }

    /** The cardio chosen at the start: as long as the last time it was done, with its clock already running. */
    fun startCardio(exercise: ExerciseEntity) {
        modelScope.launch {
            val last = pastTimes(exercise).firstOrNull() as? PastTime.Cardio
            val seconds = last?.sets?.first()?.let { it.durataTargetSecondi ?: it.durataSecondi }
            appendLock.withLock {
                // A second tap while the first one is being added
                if (_state.value.exercises.isNotEmpty()) return@withLock
                val index = appendExercise(
                    exercise, targetSets = 1, repsTarget = "1", restTimer = null,
                    cardioDurationMinutes = seconds?.let { ((it + 30) / 60).coerceAtLeast(1) },
                    exerciseType = "cardio", cardioSetsCount = last?.sets?.size ?: 1
                ) ?: return@withLock
                _state.update { it.copy(currentExerciseIndex = index) }
                startCardioTimer()
            }
        }
    }

    private var timerJob: Job? = null
    private var warmupTimerJob: Job? = null

    init {
        modelScope.launch {
            languageCodes.collect { code ->
                _languageCode.value = code
            }
        }

        // What the dashboard shows once this screen is closed: written a moment after each change that matters
        modelScope.launch {
            _state.map { liveSnapshotOf(it) }
                .distinctUntilChanged()
                .debounce(LIVE_SNAPSHOT_DEBOUNCE_MILLIS)
                .collect { snapshot ->
                    if (snapshot != null) userPreferencesRepository.setLiveWorkoutSnapshot(snapshot.copy(writtenAt = nowMillis()).encode())
                }
        }

        // The live card of the whole workout, when the setting is on: redrawn on every change of what it shows
        modelScope.launch {
            combine(_state, userPreferencesRepository.workoutLiveCard, userPreferencesRepository.workoutLiveCardSetDone) { state, on, setDone ->
                if (on && !liveCardClosed && state.timerNotificationsEnabled && workoutTimers.hasNotificationPermission()) liveCardOf(state, setDone) else null
            }
                .distinctUntilChanged()
                .debounce(LIVE_CARD_DEBOUNCE_MILLIS)
                .collect { card -> publishLiveCard(card) }
        }

        modelScope.launch {
            userPreferencesRepository.timerNotificationsEnabled.collect { enabled ->
                _state.update { it.copy(timerNotificationsEnabled = enabled) }
                if (!enabled) {
                    workoutTimers.cancelTimer()
                    workoutTimers.cancelWarmupTimer()
                    workoutTimers.cancelEmom()
                }
            }
        }

        modelScope.launch {
            workoutTimers.timerEvents.collect { action ->
                when (action) {
                    TimerAction.SKIP -> skipRestTimer()
                    TimerAction.ADD -> adjustRestTime(_state.value.timerAddSeconds)
                    TimerAction.SUBTRACT -> adjustRestTime(-_state.value.timerSubtractSeconds)
                    TimerAction.DISMISS -> workoutTimers.cancelTimer()
                    TimerAction.FINISHED -> handleTimerFinished()
                    // The notification shows what the model last announced (it is redrawn on every change)
                    TimerAction.NEXT_SET -> logAnnouncedSet(announcedNextSetKey)
                    TimerAction.MORE_REST -> extendRest()
                    TimerAction.LIVE_SET_DONE -> logLiveCardSet()
                }
            }
        }

        // The workout was deleted from another screen (dashboard, history) while this model still runs its clocks
        modelScope.launch {
            workoutRepository.deletedSessions.collect { id ->
                if (id == _state.value.sessionId) stopClocks()
            }
        }

        modelScope.launch {
            workoutTimers.emomEvents.collect { action ->
                when (action) {
                    EmomAction.BOUNDARY -> syncEmomClock()
                    EmomAction.DONE -> completeEmomRound()
                    EmomAction.PAUSE -> pauseEmom()
                    EmomAction.RESUME -> if (_state.value.emomRun != null) startEmom()
                    EmomAction.STOP -> stopEmom()
                }
            }
        }

        modelScope.launch {
            workoutTimers.warmupTimerEvents.collect { action ->
                when (action) {
                    WarmupTimerAction.SKIP -> skipWarmupTimer()
                    WarmupTimerAction.ADD -> adjustWarmupTime(_state.value.timerAddSeconds)
                    WarmupTimerAction.SUBTRACT -> adjustWarmupTime(-_state.value.timerSubtractSeconds)
                    WarmupTimerAction.DISMISS -> workoutTimers.cancelWarmupTimer()
                    WarmupTimerAction.FINISHED -> handleWarmupTimerFinished()
                }
            }
        }

        modelScope.launch {
            userPreferencesRepository.weightUnit.collect { unit ->
                _state.update { it.copy(weightUnit = unit) }
            }
        }

        modelScope.launch {
            userPreferencesRepository.distanceUnit.collect { unit ->
                _state.update { it.copy(distanceUnit = unit) }
            }
        }

        modelScope.launch {
            userPreferencesRepository.loadRoundingIncrement.collect { increment ->
                _state.update { it.copy(loadRoundingIncrement = increment) }
            }
        }

        modelScope.launch {
            combine(userPreferencesRepository.rpeEnabled, userPreferencesRepository.rpeScale) { enabled, scale ->
                enabled to scale
            }.collect { (enabled, scale) ->
                _state.update { it.copy(rpeEnabled = enabled, rpeScale = scale) }
            }
        }

        modelScope.launch {
            userPreferencesRepository.advancedProgrammingEnabled.collect { advancedEnabled = it }
        }

        modelScope.launch {
            userPreferencesRepository.swipeActionsEnabled.collect { enabled ->
                _state.update { it.copy(swipeActionsEnabled = enabled) }
            }
        }

        modelScope.launch {
            userPreferencesRepository.exerciseMediaEnabled.collect { enabled ->
                _state.update { it.copy(exerciseMediaEnabled = enabled) }
            }
        }

        modelScope.launch { userPreferencesRepository.musicControls.collect { on -> _state.update { it.copy(musicControls = on) } } }

        modelScope.launch {
            userPreferencesRepository.exerciseSetupVisible.collect { visible ->
                _state.update { it.copy(exerciseSetupVisible = visible) }
            }
        }

        modelScope.launch { userPreferencesRepository.compareReps.collect { on -> _state.update { it.copy(compareReps = on) } } }

        modelScope.launch {
            userPreferencesRepository.progressionSuggestionEnabled.collect { enabled ->
                _state.update { it.copy(progressionSuggestionEnabled = enabled) }
            }
        }

        modelScope.launch {
            userPreferencesRepository.exerciseMediaLarge.collect { large ->
                _state.update { it.copy(exerciseMediaLarge = large) }
            }
        }

        modelScope.launch {
            userPreferencesRepository.timerAddSeconds.collect { seconds ->
                _state.update { it.copy(timerAddSeconds = seconds) }
            }
        }

        modelScope.launch {
            userPreferencesRepository.timerSubtractSeconds.collect { seconds ->
                _state.update { it.copy(timerSubtractSeconds = seconds) }
            }
        }

        modelScope.launch {
            userPreferencesRepository.timerAddEnabled.collect { enabled ->
                _state.update { it.copy(timerAddEnabled = enabled) }
            }
        }

        modelScope.launch {
            userPreferencesRepository.timerSubtractEnabled.collect { enabled ->
                _state.update { it.copy(timerSubtractEnabled = enabled) }
            }
        }

        modelScope.launch {
            userPreferencesRepository.timerShowTimeButtons.collect { show ->
                _state.update { it.copy(timerShowTimeButtons = show) }
            }
        }

        modelScope.launch {
            userPreferencesRepository.timerShowSkipButton.collect { show ->
                _state.update { it.copy(timerShowSkipButton = show) }
            }
        }
        modelScope.launch {
            userPreferencesRepository.timerShowNextSetButton.collect { show ->
                _state.update { it.copy(timerShowNextSetButton = show) }
            }
        }

        modelScope.launch {
            userPreferencesRepository.plateCalculatorEnabled.collect { enabled ->
                _state.update { it.copy(plateCalculatorEnabled = enabled) }
            }
        }

        modelScope.launch {
            userPreferencesRepository.setPerformanceEnabled.collect { enabled ->
                _state.update { it.copy(setPerformanceEnabled = enabled, miniSetOffer = if (enabled) it.miniSetOffer else null) }
            }
        }

        modelScope.launch {
            userPreferencesRepository.journalEnabled.collect { enabled ->
                _state.update { it.copy(journalEnabled = enabled) }
            }
        }

        modelScope.launch {
            userPreferencesRepository.journalPromptAtFinish.collect { prompt ->
                _state.update { it.copy(journalPromptAtFinish = prompt) }
            }
        }

        modelScope.launch {
            userPreferencesRepository.plateCalculatorPlates.collect { plates ->
                _state.update { it.copy(availablePlates = plates) }
            }
        }

        modelScope.launch {
            userPreferencesRepository.warmupTimerEnabled.collect { enabled ->
                _state.update { it.copy(warmupTimerEnabled = enabled) }
            }
        }

        modelScope.launch {
            userPreferencesRepository.restTimerEnabled.collect { enabled ->
                _state.update { it.copy(restTimerEnabled = enabled) }
            }
        }

        modelScope.launch {
            userPreferencesRepository.lastWarmupSeconds.collect { seconds ->
                _state.update { it.copy(lastWarmupSeconds = seconds) }
            }
        }

        modelScope.launch {
            userPreferencesRepository.workoutGlowShown.collect { glow -> _state.update { it.copy(pageGlow = glow) } }
        }

        modelScope.launch {
            userPreferencesRepository.workoutTimerEnabled.collect { enabled ->
                _state.update { it.copy(workoutTimerEnabled = enabled) }
            }
        }

        modelScope.launch {
            userPreferencesRepository.deloadWeightPercent.collect { percent ->
                _state.update { it.copy(deloadPercent = percent) }
            }
        }

        modelScope.launch {
            userPreferencesRepository.inlineExerciseModificationsEnabled.collect { enabled ->
                _state.update { it.copy(inlineExerciseModificationsEnabled = enabled) }
            }
        }

        modelScope.launch {
            userPreferencesRepository.hapticEnabled.collect { enabled ->
                _state.update { it.copy(hapticEnabled = enabled) }
            }
        }

        modelScope.launch {
            userPreferencesRepository.autoStopCardioAtTarget.collect { enabled ->
                _state.update { it.copy(autoStopCardioAtTarget = enabled) }
            }
        }

        modelScope.launch {
            userPreferencesRepository.autoStopTimeWeightAtTarget.collect { enabled ->
                _state.update { it.copy(autoStopTimeWeightAtTarget = enabled) }
                if (!enabled) stopAutoAdvance()
            }
        }

        modelScope.launch {
            userPreferencesRepository.autoAdvanceTimedSets.collect { enabled ->
                _state.update { it.copy(autoAdvanceTimedSets = enabled) }
                if (!enabled) stopAutoAdvance()
            }
        }

        modelScope.launch {
            userPreferencesRepository.keepScreenOnCardioTimer.collect { enabled ->
                _state.update { it.copy(keepScreenOnCardioTimer = enabled) }
            }
        }

        modelScope.launch {
            userPreferencesRepository.keepScreenOnSetTimer.collect { enabled ->
                _state.update { it.copy(keepScreenOnSetTimer = enabled) }
            }
        }
        
        modelScope.launch {
            exerciseRepository.getAllExercisesIncludingDeleted().collect { exercises ->
                _allExercises.value = exercises
                _availableExercises.value = exercises.filter { !it.isDeleted }
            }
        }

        modelScope.launch {
            exerciseRepository.getCategories().collect { categories ->
                _categories.value = categories
            }
        }

        
        modelScope.launch {
            if (sessionId != null && sessionId != 0 && sessionId != -1) {
                resumeWorkout(sessionId)
                logSetOnOpen?.let { token -> NextSetKey.parse(token)?.let { logAnnouncedSet(it) } }
            } else if (quickStart) {
                initializeQuickWorkout(workoutName)
                if (repeatSessionId != null) repeatWorkout(repeatSessionId)
            } else if (planId != null && planId != -1 && planId != 0) {
                initializeNewWorkout(planId)
            } else {
                _state.update { it.copy(isLoading = false) }
            }
        }
    }

    /**
     * The sets of the last time the exercise was done. An exercise of the routine looks at the last workout of that
     * routine. [outsideRoutine] is for an exercise added or swapped in during the workout: the routine may never have
     * held it, so when it has no history there the last workout of any routine with the exercise counts, as in a quick
     * workout.
     */
    private suspend fun getPreviousSetsForExercise(
        planId: Int?,
        exerciseId: Int,
        limitSets: Int = 3,
        outsideRoutine: Boolean = false,
        /** The specific cable or machine chosen: only the sets done on it count (null: as before, on any). */
        equipmentId: Int? = null
    ): List<SetLogEntity> {
        if (equipmentId != null) {
            // The equipment matters more than the routine: its last time in the routine, else on it anywhere
            if (!_state.value.isQuickWorkout && planId != null && planId != 0 && planId != -1) {
                val inRoutine = workoutRepository.getLastSessionSetsOnEquipment(planId, exerciseId, equipmentId, limitSets)
                if (inRoutine.isNotEmpty()) return inRoutine
            }
            return QuickAddPlan.workingSets(workoutRepository.getLastWorkoutSetsOnEquipment(exerciseId, equipmentId)).take(limitSets)
        }
        // A quick workout has no routine of its own: the last time is the last workout of any routine with the exercise
        if (_state.value.isQuickWorkout) {
            return QuickAddPlan.workingSets(workoutRepository.getLastWorkoutSetsForExercise(exerciseId)).take(limitSets)
        }
        if (planId != null && planId != 0 && planId != -1) {
            val inRoutine = workoutRepository.getLastSessionSetsForExercise(planId, exerciseId, limitSets)
            if (inRoutine.isNotEmpty() || !outsideRoutine) return inRoutine
            return QuickAddPlan.workingSets(workoutRepository.getLastWorkoutSetsForExercise(exerciseId)).take(limitSets)
        }
        return emptyList()
    }

    private suspend fun resumeWorkout(sessionId: Int) {
        val sessionWithSets = setRowsLock.withLock { workoutRepository.getSessionWithSets(sessionId).firstOrNull() } ?: return
        val planId = sessionWithSets.session.planId
        val planWithDetails = workoutRepository.getPlanWithDetails(planId).firstOrNull() ?: return
        val planName = sessionName(sessionWithSets.session.noteSessione, planWithDetails.plan.nome)
        val ownName = sessionWithSets.session.noteSessione?.takeIf { it.isNotBlank() }
        
        val swaps = workoutRepository.getSwapsForSession(sessionId).firstOrNull()
        // Changes made to the prescription of an exercise during this workout: the last one is what it follows now
        val prescriptionEdits = workoutRepository.getPrescriptionEditsForSession(sessionId)
        // Sets removed from an exercise of the routine during the workout: the count it was left with, per block
        val setCounts = workoutRepository.getSetCountsForSession(sessionId)
        fun keptSets(planExerciseId: Int, blockIndex: Int): Int? =
            setCounts.firstOrNull { it.planExerciseId == planExerciseId && it.blockIndex == blockIndex }?.setCount
        val swapMap = swaps?.associate { it.originalExerciseId to it.replacementExerciseId } ?: emptyMap()
        val reverseSwapMap = swaps?.associate { it.replacementExerciseId to it.originalExerciseId } ?: emptyMap()

        // Load saved rest timer from session
        val savedEndTime = sessionWithSets.session.restTimerEndTime
        val savedTotalSeconds = sessionWithSets.session.totalRestSeconds
        val savedRemainingSeconds = savedEndTime?.let { 
            ((it - nowMillis()) / 1000).toInt().coerceAtLeast(0)
        } ?: 0

        // Load saved warmup timer from session
        val savedWarmupEndTime = sessionWithSets.session.warmupTimerEndTime
        val savedWarmupTotalSeconds = sessionWithSets.session.totalWarmupSeconds
        // One countdown at a time: a workout saved with both running (before that rule) resumes its rest only
        val savedWarmupRemainingSeconds = savedWarmupEndTime?.takeIf { savedRemainingSeconds <= 0 }?.let {
            ((it - nowMillis()) / 1000).toInt().coerceAtLeast(0)
        } ?: 0

        // Load saved cardio timer from session
        val savedCardioSeconds = sessionWithSets.session.cardioTimerSeconds
        val savedCardioRunning = sessionWithSets.session.cardioTimerRunning
        val savedCardioPaused = sessionWithSets.session.cardioTimerPaused
        val savedCardioStartedAt = sessionWithSets.session.cardioTimerStartedAt
        val restoredCardioSeconds = if (savedCardioRunning && savedCardioStartedAt != null) {
            savedCardioSeconds + ((nowMillis() - savedCardioStartedAt) / 1000).toInt().coerceAtLeast(0)
        } else {
            savedCardioSeconds
        }

        // Load saved set timer from session
        val savedSetSeconds = sessionWithSets.session.setTimerSeconds
        val savedSetRunning = sessionWithSets.session.setTimerRunning
        val savedSetPaused = sessionWithSets.session.setTimerPaused
        val savedSetStartedAt = sessionWithSets.session.setTimerStartedAt
        val restoredSetSeconds = if (savedSetRunning && savedSetStartedAt != null) {
            savedSetSeconds + ((nowMillis() - savedSetStartedAt) / 1000).toInt().coerceAtLeast(0)
        } else {
            savedSetSeconds
        }

        val planExercises = planWithDetails.exercises.sortedBy { it.planExercise.ordine }
        val resumePlan = planWithDetails.plan
        val resumeAdvanced = userPreferencesRepository.advancedProgrammingEnabled.first()
        val resumeRepsFromLast = userPreferencesRepository.repsFromLastWorkout.first()
        repsFromLastWorkout = resumeRepsFromLast
        _state.update { it.copy(repsFromLast = resumeRepsFromLast) }
        val resumeWeek = sessionWithSets.session.programWeek
            ?: resumePlan.currentWeek.coerceIn(1, resumePlan.weeksCount.coerceAtLeast(1))
        val resumeUnit = userPreferencesRepository.weightUnit.first()
        val resumeIncrement = userPreferencesRepository.loadRoundingIncrement.first()
        val resumeOneRepMaxes = oneRepMaxRepository.currentByExercise().first()
        
        val allAvailableExercises = _allExercises.value.ifEmpty {
            exerciseRepository.getAllExercisesIncludingDeleted().firstOrNull() ?: emptyList()
        }

        val cardioLogs = workoutRepository.getCardioLogsForSession(sessionId).firstOrNull() ?: emptyList()
        // Rows saved before exercises had an order all carry 0 for several exercises: those are matched by exercise id.
        // A single exercise at order 0 (the first one started) is a perfectly good order.
        val instanceCount = sessionWithSets.sets.map { it.ordineEsercizio to it.exerciseId }.distinct().size +
            cardioLogs.map { it.ordineEsercizio to it.exerciseKey() }.distinct().size
        val useOrdine = sessionWithSets.sets.any { it.ordineEsercizio > 0 } || cardioLogs.any { it.ordineEsercizio > 0 } || instanceCount <= 1

        suspend fun createExerciseState(exercise: ExerciseEntity, planDetail: PlanExerciseEntity?, exerciseIndex: Int, useOrdine: Boolean, executionOrder: Int): WorkoutExerciseState {
            val isSwapped = if (planDetail != null) swapMap[planDetail.id] != null else reverseSwapMap[exercise.id] != null
            // A plan cardio exercise swapped for a strength one is no longer cardio
            val isCardio = exercise.categoria.equals("Cardio", ignoreCase = true) || (planDetail?.exerciseType == "cardio" && !isSwapped)
            val exerciseCardioLogs = if (isCardio) {
                cardioLogs.filter {
                    if (useOrdine) it.ordineEsercizio == exerciseIndex && it.belongsTo(exercise)
                    else it.belongsTo(exercise)
                }
            } else emptyList()
            val cardioLog = exerciseCardioLogs.firstOrNull()

            // Load already completed or uncompleted sets for this session
            val loggedSets = if (useOrdine) {
                sessionWithSets.sets.filter { it.ordineEsercizio == exerciseIndex && it.exerciseId == exercise.id }
            } else {
                sessionWithSets.sets.filter { it.exerciseId == exercise.id }
            }
            // The equipment the run was done on (its rows), else the one the exercise was last done on
            val equipmentId = if (isCardio) null else loggedSets.firstNotNullOfOrNull { it.equipmentId }
                ?: if (loggedSets.isEmpty()) defaultEquipmentFor(exercise.id) else null

            val loggedTargetSeconds = loggedSets.firstOrNull { it.durataSecondi != null }?.durataSecondi
            // Every row is written with the superset the exercise was in at that moment, so the rows also tell a link
            // made or cut during the workout ("Organise exercises"); without rows the routine tells
            val resumedSupersetId = if (loggedSets.isNotEmpty()) loggedSets.first().supersetId else planDetail?.supersetId

            // The rows say how the exercise was done; without any, the plan does (a swapped-in one is plain)
            val setKind = when {
                isCardio -> SetLogKind.STRENGTH
                loggedSets.isNotEmpty() && loggedSets.kind != SetLogKind.STRENGTH -> loggedSets.kind
                isSwapped -> SetLogKind.STRENGTH
                planDetail != null && planDetail.exerciseType != "cardio" -> SetLogKind.ofExerciseType(planDetail.exerciseType)
                else -> SetLogKind.STRENGTH
            }
            val isTimeAndWeight = setKind == SetLogKind.TIME_AND_WEIGHT
            val isTimeAndReps = setKind == SetLogKind.TIME_AND_REPS
            val isTimed = setKind.isTimed
            val planTargetSeconds = if (!isSwapped) planDetail?.durataTargetSecondi else null

            val resolvedExerciseType = when {
                isCardio -> "cardio"
                isTimeAndWeight -> "time_and_weight"
                isTimeAndReps -> TIME_AND_REPS
                else -> "strength"
            }

            val resolvedTargetSeconds = when {
                isTimeAndWeight -> loggedTargetSeconds ?: planTargetSeconds ?: 45
                // The interval is the routine's: the reps are what changes from one workout to the next
                isTimeAndReps -> planTargetSeconds ?: loggedTargetSeconds ?: TimeAndReps.DEFAULT_SECONDS
                else -> null
            }

            val defaultTargetSeconds = resolvedTargetSeconds ?: 45
            val resumeOneRepMaxKg = resumeOneRepMaxes[exercise.id]?.weightKg
            val planDetailWithBlocks = planDetail?.let { pd -> planExercises.find { it.planExercise.id == pd.id } }
            val exerciseEdits = prescriptionEdits.forExercise(exercise.id).filter { planDetail != null && it.planExerciseId == planDetail.id }
            val resolvedBlocks = if (resumeAdvanced) {
                exerciseEdits.lastOrNull()?.after?.takeIf { it.isNotEmpty() }
                    ?: (planDetailWithBlocks?.resolve(resumeWeek) as? ResolvedPrescription.Blocks)?.blocks
            } else null
            if (resolvedBlocks != null && !isCardio && !isTimed && !isSwapped) {
                val previous = getPreviousSetsForExercise(planId, exercise.id, ALL_SETS, equipmentId = equipmentId)
                return WorkoutExerciseState(
                equipmentId = equipmentId,
                    exercise = exercise,
                    planDetails = planDetail,
                    executionOrder = executionOrder,
                    sets = buildAdvancedSets(
                        resolvedBlocks, loggedSets, previous, resumeOneRepMaxKg, resumeUnit, resumeIncrement,
                        keptInBlock = { block -> planDetail?.let { keptSets(it.id, block) } }
                    ),
                    previousPerformance = previous.maxByOrNull { it.pesoSollevato }?.let { "Last: ${it.pesoSollevato}kg × ${it.repsEffettive}" },
                    supersetId = resumedSupersetId,
                    exerciseType = "strength",
                    blocks = resolvedBlocks,
                    oneRepMaxKg = resumeOneRepMaxKg,
                    programEdits = exerciseEdits
                )
            }
            if (resumeAdvanced && !isCardio && !isTimed && loggedSets.any { it.blockIndex != null }) {
                // Quick workouts and swapped exercises have no plan blocks: rebuild them from the snapshots on the logged rows
                val rebuilt = loggedSets.toPrescriptionBlocks()
                if (rebuilt.isNotEmpty()) {
                    val previous = getPreviousSetsForExercise(planId, exercise.id, ALL_SETS, outsideRoutine = planDetail == null || isSwapped, equipmentId = equipmentId)
                    return WorkoutExerciseState(
                equipmentId = equipmentId,
                        exercise = exercise,
                        planDetails = planDetail,
                        executionOrder = executionOrder,
                        sets = buildAdvancedSets(rebuilt, loggedSets, previous, resumeOneRepMaxKg, resumeUnit, resumeIncrement),
                        previousPerformance = previous.maxByOrNull { it.pesoSollevato }?.let { "Last: ${it.pesoSollevato}kg × ${it.repsEffettive}" },
                        swappedExerciseId = planDetail?.id?.let { swapMap[it] } ?: if (isSwapped) exercise.id else null,
                        supersetId = resumedSupersetId,
                        customRestSeconds = loggedSets.firstOrNull()?.restTimerSeconds,
                        exerciseType = "strength",
                        blocks = rebuilt,
                        oneRepMaxKg = resumeOneRepMaxKg,
                        // A quick workout can hold the exercise twice: each run keeps the edits made to it
                        programEdits = prescriptionEdits.forRun(
                            exercise.id, executionOrder, sessionWithSets.sets.filter { it.exerciseId == exercise.id }.map { it.ordineEsercizio }.distinct()
                        )
                    )
                }
            }
            val outsideRoutine = planDetail == null || isSwapped
            val previousSets = getPreviousSetsForExercise(planId, exercise.id, planDetail?.serieTarget ?: 3, outsideRoutine, equipmentId = equipmentId)
            val prevPerfStr = previousPerformanceText(previousSets, setKind)
            
            // A swapped-in or added exercise has as many sets as it was given, not as many as the plan exercise it replaced
            // An exercise of the routine that had sets removed has as many as it was left with
            val targetSets = if ((planDetail == null || isSwapped) && loggedSets.isNotEmpty()) {
                loggedSets.size
            } else {
                planDetail?.takeIf { !isSwapped }?.let { keptSets(it.id, SessionSetCountEntity.PLAIN) }
                    ?: planDetail?.serieTarget ?: loggedSets.size.coerceAtLeast(3)
            }
            val defaultPrevWeight = if (isTimeAndReps) 0f else previousSets.firstOrNull()?.pesoSollevato ?: previousSets.lastOrNull()?.pesoSollevato
                ?: if (planDetail != null && !isSwapped && !isCardio) workoutRepository.startingWeightFor(planDetail, exercise.id, onEquipment = equipmentId != null) else 0f
            // The range the exercise was started with is on its rows: that is all a swapped-in or added exercise has to
            // go on. Rows saved without one (or before ranges existed) fall back to the plan's range.
            val rowsRange = if (isCardio || isTimed) null else loggedSets.firstNotNullOfOrNull { it.repsRange }
            val planRange = if (planDetail?.exerciseType == "strength" && !isSwapped && !isCardio && !isTimed) planDetail.repsRange else null
            val repsRange = rowsRange ?: planRange
            val progression = if (repsRange != null) {
                progressionFor(targetSets, repsRange, getPreviousSetsForExercise(planId, exercise.id, ALL_SETS, outsideRoutine, equipmentId = equipmentId), resumeUnit, resumeIncrement)
            } else null
            // The routine's reps win over last time's, unless the setting says last time's. An added or swapped-in
            // exercise has no routine reps of its own, and a range or a timed kind progresses by the reps: those always
            // start from the last workout.
            val repsList = LegacyReps.startingReps(
                planDetail?.repsTarget ?: "8",
                targetSets,
                previousSets.map { it.repsEffettive },
                repsProgress = resumeRepsFromLast || planDetail == null || isSwapped || setKind != SetLogKind.STRENGTH || repsRange != null
            )

            // While a workout runs, a weight typed on one set is copied to the following unlogged sets
            // (quick / custom exercises, or ones with no history). Those copies only live in memory, so
            // on resume the same rule is re-applied from the last logged set instead of falling back to 0.
            val carriesWeight = planDetail == null || isSwapped || prevPerfStr == null
            var carriedWeight: Float? = null
            val sets = if (isCardio) emptyList() else (1..SessionSetCounts.plainSets(targetSets, loggedSets.map { it.numeroSerie })).map { num ->
                val loggedSet = loggedSets.find { it.numeroSerie == num }
                val prevSet = previousSets.getOrNull(num - 1)
                val setDuration = when {
                    isTimeAndWeight -> loggedSet?.durataSecondi ?: prevSet?.durataSecondi ?: defaultTargetSeconds
                    isTimeAndReps -> loggedSet?.durataSecondi ?: defaultTargetSeconds
                    else -> loggedSet?.durataSecondi ?: prevSet?.durataSecondi
                }
                if (loggedSet != null) {
                    if (!loggedSet.isWarmup && loggedSet.pesoSollevato > 0f) carriedWeight = loggedSet.pesoSollevato
                    WorkoutSetState(
                        id = loggedSet.id,
                        setNumber = num,
                        weight = loggedSet.pesoSollevato,
                        reps = loggedSet.repsEffettive,
                        note = loggedSet.note,
                        previousNote = prevSet?.note,
                        previousReps = prevSet?.repsEffettive,
                        previousWeight = prevSet?.pesoSollevato,
                        isCompleted = loggedSet.isCompleted,
                        isWarmup = loggedSet.isWarmup,
                        timeSeconds = setDuration,
                        previousTimeSeconds = prevSet?.durataSecondi,
                        rpe = loggedSet.rpe,
                        isExtra = loggedSet.isExtra,
                        repsRange = repsRange,
                        isTimeAndReps = isTimeAndReps
                    ).withPerformanceOf(loggedSet)
                } else {
                    WorkoutSetState(
                        setNumber = num,
                        weight = if (isTimeAndReps) 0f else carriedWeight.takeIf { carriesWeight } ?: prevSet?.pesoSollevato ?: defaultPrevWeight,
                        reps = repsList.getOrElse(num - 1) { repsList.lastOrNull() ?: 8 },
                        previousNote = prevSet?.note,
                        previousReps = prevSet?.repsEffettive,
                        previousWeight = prevSet?.pesoSollevato,
                        timeSeconds = setDuration,
                        previousTimeSeconds = prevSet?.durataSecondi,
                        repsRange = repsRange,
                        isTimeAndReps = isTimeAndReps
                    )
                }
            }

            val restoredRestSeconds = if (planDetail == null) {
                loggedSets.firstOrNull()?.restTimerSeconds
            } else {
                null
            }

            return WorkoutExerciseState(
                equipmentId = equipmentId,
                exercise = exercise,
                planDetails = planDetail,
                executionOrder = executionOrder,
                sets = sets,
                previousPerformance = prevPerfStr,
                progression = progression,
                swappedExerciseId = planDetail?.id?.let { swapMap[it] } ?: if (isSwapped) exercise.id else null,
                supersetId = resumedSupersetId,
                customRestSeconds = restoredRestSeconds,
                isCardio = isCardio,
                cardioDurataTargetSeconds = cardioLog?.durataTargetSecondi ?: planDetail?.durataTargetSecondi,
                cardioDistanzaTargetKm = planDetail?.distanzaTargetKm,
                // A swapped-in or added cardio exercise has a log for every set it was given
                cardioSets = if (isCardio) cardioSetsFrom(exerciseCardioLogs, if (isSwapped || planDetail == null) 0 else planDetail.serieTarget) else emptyList(),
                exerciseType = resolvedExerciseType,
                timeTargetSeconds = resolvedTargetSeconds,
                oneRepMaxKg = resumeOneRepMaxKg,
                equipmentStart = equipmentStartFor(exercise.id, equipmentId, previousSets)
            )
        }

        val exerciseStates: List<WorkoutExerciseState>
        val activeIndex: Int
        val nextRank: Int

        if (useOrdine) {
            val planDetailByOrigIndex = planExercises.mapIndexed { index, detail ->
                index to detail
            }.toMap()

            // One entry per exercise on screen: its rows share the order and the exercise id, so two exercises that
            // happen to carry the same order (or the same exercise added twice) stay apart.
            val resumed = mutableListOf<Pair<Int, WorkoutExerciseState>>()
            val consumedPlanDetailIds = mutableSetOf<Int>()

            // The rows tell the exercise, not which one of the routine they are of when it is there more than once (or was
            // added again): the order each of those has in the workout was kept apart for that
            val keptOrders = setCounts.filter { it.blockIndex == SessionSetCountEntity.ORDER }.associate { it.planExerciseId to it.setCount }
            fun shownIn(plan: PlanExerciseWithDetails): Int = swapMap[plan.planExercise.id] ?: plan.exercise.id
            val runs = sessionWithSets.sets.map { it.ordineEsercizio to it.exerciseId } +
                cardioLogs.mapNotNull { log -> log.exerciseIn(allAvailableExercises)?.let { log.ordineEsercizio to it.id } }
            val withRunOfItsOwn = planExercises
                .filter { plan -> runs.any { (order, exerciseId) -> order == keptOrders[plan.planExercise.id] && exerciseId == shownIn(plan) } }
                .map { it.planExercise.id }.toSet()
            /** The exercise of the routine the rows of [exerciseId] with this [order] are of; null for one added during the workout. */
            fun planOf(order: Int, exerciseId: Int): PlanExerciseWithDetails? {
                val free = planExercises.filter { it.planExercise.id !in consumedPlanDetailIds && shownIn(it) == exerciseId }
                return free.find { keptOrders[it.planExercise.id] == order } ?: free.find { it.planExercise.id !in withRunOfItsOwn }
            }

            val setGroups = sessionWithSets.sets
                .groupBy { it.ordineEsercizio to it.exerciseId }
                .entries
                .sortedWith(compareBy({ it.key.first }, { entry -> entry.value.minOf { it.id } }))
            for (group in setGroups) {
                val (order, exerciseId) = group.key
                val exercise = allAvailableExercises.find { it.id == exerciseId } ?: continue
                val planDetail = planOf(order, exerciseId)
                resumed += order to createExerciseState(exercise, planDetail?.planExercise, order, true, order)
                if (planDetail != null) consumedPlanDetailIds.add(planDetail.planExercise.id)
            }

            val cardioGroups = cardioLogs
                .groupBy { it.ordineEsercizio to it.exerciseKey() }
                .entries
                .sortedWith(compareBy({ it.key.first }, { entry -> entry.value.minOf { it.id } }))
            for (group in cardioGroups) {
                val order = group.key.first
                val exercise = group.value.first().exerciseIn(allAvailableExercises) ?: continue
                val planDetail = planOf(order, exercise.id)
                resumed += order to createExerciseState(exercise, planDetail?.planExercise, order, true, order)
                if (planDetail != null) {
                    consumedPlanDetailIds.add(planDetail.planExercise.id)
                }
            }

            // Plan exercises with nothing logged yet get a placeholder order of their own
            var nextPlaceholder = (resumed.map { it.first }.filter { it >= PROVISIONAL_ORDER_BASE }.maxOrNull() ?: (PROVISIONAL_ORDER_BASE - 1)) + 1
            for ((_, detail) in planDetailByOrigIndex) {
                if (detail.planExercise.id in consumedPlanDetailIds) continue
                val swappedId = swapMap[detail.planExercise.id]
                val exercise = if (swappedId != null) {
                    allAvailableExercises.find { it.id == swappedId } ?: detail.exercise
                } else {
                    detail.exercise
                }
                val order = nextPlaceholder++
                resumed += order to createExerciseState(exercise, detail.planExercise, order, true, order)
            }

            // What was started comes first, in the order it was done; the rest follows the plan
            fun planPosition(exState: WorkoutExerciseState): Int =
                planExercises.indexOfFirst { it.planExercise.id == exState.planDetails?.id }.let { if (it < 0) Int.MAX_VALUE else it }
            val started = resumed.filter { it.first < PROVISIONAL_ORDER_BASE }.sortedBy { it.first }
            // Once the exercises were put in an order of the user's own, that order is the one on their rows
            val arranged = resumed.any { it.first >= ARRANGED_ORDER_BASE }
            val pending = resumed.filter { it.first >= PROVISIONAL_ORDER_BASE }
                .sortedWith(if (arranged) compareBy { it.first } else compareBy({ planPosition(it.second) }, { it.first }))
            exerciseStates = (started + pending).map { it.second }
            nextRank = (started.maxOfOrNull { it.first } ?: -1) + 1
            activeIndex = exerciseStates.indexOfFirst { exState ->
                if (exState.isCardio) !exState.isCardioCompleted
                else exState.sets.any { !it.isCompleted }
            }.coerceAtLeast(0)
        } else {
            // Rows without a usable order (sessions saved before it existed): exercises are matched by id
            fun orderOnRows(exercise: ExerciseEntity): Int? =
                sessionWithSets.sets.firstOrNull { it.exerciseId == exercise.id }?.ordineEsercizio
                    ?: cardioLogs.firstOrNull { it.belongsTo(exercise) }?.ordineEsercizio

            val planExerciseStates = planExercises.mapIndexed { index, detail ->
                val swappedId = swapMap[detail.planExercise.id]
                val exercise = if (swappedId != null) {
                    allAvailableExercises.find { it.id == swappedId } ?: detail.exercise
                } else {
                    detail.exercise
                }
                createExerciseState(exercise, detail.planExercise, index, false, orderOnRows(exercise) ?: (PROVISIONAL_ORDER_BASE + index))
            }

            val consumedExerciseIds = planExerciseStates.map { it.exercise.id }.toSet()
            val loggedExerciseIds = sessionWithSets.sets.map { it.exerciseId }.distinct()
            val cardioExerciseIds = cardioLogs.mapNotNull { log -> log.exerciseIn(allAvailableExercises)?.id }.distinct()
            val extraExerciseIds = (loggedExerciseIds + cardioExerciseIds).filter { it !in consumedExerciseIds }

            val extraExerciseStates = extraExerciseIds.mapIndexed { idx, exerciseId ->
                val exercise = allAvailableExercises.find { it.id == exerciseId } ?: return@mapIndexed null
                createExerciseState(exercise, null, planExercises.size + idx, false, orderOnRows(exercise) ?: (PROVISIONAL_ORDER_BASE + planExercises.size + idx))
            }.filterNotNull()

            exerciseStates = planExerciseStates + extraExerciseStates
            activeIndex = exerciseStates.indexOfFirst { exState ->
                if (exState.isCardio) !exState.isCardioCompleted
                else exState.sets.any { !it.isCompleted }
            }.coerceAtLeast(0)
            nextRank = (exerciseStates.map { it.executionOrder }.filter { it < PROVISIONAL_ORDER_BASE }.maxOrNull() ?: -1) + 1
        }

        val isQuick = planWithDetails.plan.note == "SYSTEM_PLAN" && (planWithDetails.plan.nome == "Quick Workout" || planWithDetails.plan.nome == "Allenamento Veloce")

        val finalActiveIndex = if (savedCardioRunning || savedCardioPaused) {
            val activeCardioLog = cardioLogs.find { !it.isCompleted }
            if (activeCardioLog != null) {
                val cardioIdx = exerciseStates.indexOfFirst { exState ->
                    exState.isCardio && !exState.isCardioCompleted && 
                    activeCardioLog.belongsTo(exState.exercise)
                }
                if (cardioIdx >= 0) cardioIdx else activeIndex
            } else {
                activeIndex
            }
        } else {
            activeIndex
        }

        _state.update {
            it.copy(
                isLoading = false,
                planId = planId,
                planName = planName,
                ownName = ownName,
                sessionId = sessionId,
                isDeload = sessionWithSets.session.isDeload,
                exercises = exerciseStates,
                currentExerciseIndex = finalActiveIndex,
                programWeek = sessionWithSets.session.programWeek.takeIf { resumeAdvanced },
                weeksCount = if (resumeAdvanced) resumePlan.weeksCount else 1,
                autoAdvanceWeek = resumePlan.autoAdvanceWeek && resumeAdvanced,
                exerciseSwaps = swapMap,
                remainingRestSeconds = savedRemainingSeconds,
                totalRestSeconds = savedTotalSeconds ?: 90,
                restTimerEndTime = if (savedRemainingSeconds > 0) savedEndTime else null,
                isQuickWorkout = isQuick,
                warmupTimerRemaining = savedWarmupRemainingSeconds,
                warmupTimerEndTime = if (savedWarmupRemainingSeconds > 0) savedWarmupEndTime else null,
                warmupTimerTotalSeconds = savedWarmupTotalSeconds ?: 0,
                nextExecutionOrder = nextRank,
                cardioTimerSeconds = restoredCardioSeconds,
                cardioTimerRunning = savedCardioRunning,
                cardioTimerPaused = savedCardioPaused,
                cardioTimerBaseSeconds = restoredCardioSeconds,
                setTimerSeconds = restoredSetSeconds,
                setTimerRunning = savedSetRunning,
                setTimerPaused = savedSetPaused,
                setTimerBaseSeconds = restoredSetSeconds,
                setTimerStartedAt = if (savedSetRunning) nowMillis() else null,
                sessionStartTime = sessionWithSets.session.timestamp
            )
        }
        writingRows { keepOrdersOfRepeated(sessionId) }

        // Resume timers if still valid
        if (savedRemainingSeconds > 0 && savedEndTime != null) {
            resumeRestTimer(savedEndTime)
        }
        restoreMiniSet()
        if (savedWarmupRemainingSeconds > 0 && savedWarmupEndTime != null) {
            resumeWarmupTimer(savedWarmupEndTime)
        } else if (savedWarmupEndTime != null && savedRemainingSeconds > 0) {
            workoutTimers.cancelWarmupTimer()
            clearWarmupTimerInSession()
        }
        if (savedCardioRunning || savedCardioPaused) {
            val cardioExState = exerciseStates.getOrNull(finalActiveIndex)
            if (cardioExState != null && cardioExState.isCardio && !cardioExState.isCardioCompleted) {
                if (savedCardioRunning) {
                    startCardioTimer()
                }
            } else {
                clearCardioTimerInSession()
            }
        }
        if (savedSetRunning || savedSetPaused) {
            val targetExState = exerciseStates.getOrNull(finalActiveIndex)
            if (targetExState != null && targetExState.isTimed) {
                if (savedSetRunning) {
                    startSetTimer()
                }
            } else if (targetExState?.emomStartIndex != null) {
                parkEmomRun(finalActiveIndex, targetExState)
            } else {
                clearSetTimerInSession()
            }
        }
    }

    private suspend fun initializeNewWorkout(planId: Int) {
        val planWithDetails = workoutRepository.getPlanWithDetails(planId).firstOrNull() ?: return
        val planName = planWithDetails.plan.nome

        val startTime = nowMillis()
        val sessionId = workoutRepository.startSession(planId, startTime).toInt()

        val plan = planWithDetails.plan
        val advanced = userPreferencesRepository.advancedProgrammingEnabled.first()
        val repsFromLast = userPreferencesRepository.repsFromLastWorkout.first()
        repsFromLastWorkout = repsFromLast
        _state.update { it.copy(repsFromLast = repsFromLast) }
        val week = if (advanced) (requestedProgramWeek ?: plan.currentWeek).coerceIn(1, plan.weeksCount.coerceAtLeast(1)) else 1
        val programWeek = if (advanced && plan.weeksCount > 1) week else null
        if (programWeek != null) workoutRepository.setSessionProgramWeek(sessionId, programWeek)
        val unit = userPreferencesRepository.weightUnit.first()
        val increment = userPreferencesRepository.loadRoundingIncrement.first()
        val oneRepMaxes = oneRepMaxRepository.currentByExercise().first()

        var nextPlaceholder = PROVISIONAL_ORDER_BASE
        val exerciseStates = planWithDetails.exercises.sortedBy { it.planExercise.ordine }.mapNotNull { detail ->
            val resolved = if (advanced) detail.resolve(week) else ResolvedPrescription.Legacy
            if (resolved is ResolvedPrescription.Excluded) return@mapNotNull null
            val placeholderOrder = nextPlaceholder++
            val oneRepMaxKg = oneRepMaxes[detail.exercise.id]?.weightKg
            val cardioDetail = detail.exercise.categoria.equals("Cardio", ignoreCase = true) || detail.planExercise.exerciseType == "cardio"
            // The cable or machine the exercise was last done on: its weights are the ones to start from
            val equipmentId = if (cardioDetail) null else defaultEquipmentFor(detail.exercise.id)
            if (resolved is ResolvedPrescription.Blocks && detail.planExercise.exerciseType == "strength") {
                val previous = getPreviousSetsForExercise(planId, detail.exercise.id, ALL_SETS, equipmentId = equipmentId)
                return@mapNotNull WorkoutExerciseState(
                    equipmentId = equipmentId,
                    exercise = detail.exercise,
                    planDetails = detail.planExercise,
                    executionOrder = placeholderOrder,
                    sets = buildAdvancedSets(resolved.blocks, emptyList(), previous, oneRepMaxKg, unit, increment),
                    previousPerformance = previous.maxByOrNull { it.pesoSollevato }?.let { "Last: ${it.pesoSollevato}kg × ${it.repsEffettive}" },
                    supersetId = detail.planExercise.supersetId,
                    exerciseType = "strength",
                    blocks = resolved.blocks,
                    oneRepMaxKg = oneRepMaxKg
                )
            }
            val previousSets = getPreviousSetsForExercise(planId, detail.exercise.id, detail.planExercise.serieTarget, equipmentId = equipmentId)
            val setKind = SetLogKind.ofExerciseType(detail.planExercise.exerciseType)
            val isTimeAndWeight = setKind == SetLogKind.TIME_AND_WEIGHT
            val isTimeAndReps = setKind == SetLogKind.TIME_AND_REPS
            val defaultTargetSeconds = detail.planExercise.durataTargetSecondi ?: 45
            val repsRange = detail.planExercise.repsRange?.takeIf { detail.planExercise.exerciseType == "strength" }
            val prevPerfStr = previousPerformanceText(previousSets, setKind)

            val targetSets = detail.planExercise.serieTarget
            val repsList = LegacyReps.startingReps(
                detail.planExercise.repsTarget,
                targetSets,
                previousSets.map { it.repsEffettive },
                repsProgress = repsFromLast || setKind != SetLogKind.STRENGTH || repsRange != null
            )
            // The first workouts of a routine have nothing to copy: start from the starting weight (if turned on)
            val defaultWeight = if (isTimeAndReps) 0f else previousSets.firstOrNull()?.pesoSollevato ?: previousSets.lastOrNull()?.pesoSollevato
                ?: workoutRepository.startingWeightFor(detail.planExercise, detail.exercise.id, onEquipment = equipmentId != null)

            val isCardio = detail.exercise.categoria.equals("Cardio", ignoreCase = true) || detail.planExercise.exerciseType == "cardio"
            val progression = if (repsRange != null && !isCardio) {
                // Every set of the last workout, not just the planned count: warm-ups would otherwise eat into it
                val lastWorkout = getPreviousSetsForExercise(planId, detail.exercise.id, ALL_SETS, equipmentId = equipmentId)
                progressionFor(detail.planExercise.serieTarget, repsRange, lastWorkout, unit, increment)
            } else null

            val initialSets = if (isCardio) emptyList() else (1..targetSets).map { num ->
                val prevSet = previousSets.getOrNull(num - 1)
                val setDuration = when {
                    isTimeAndWeight -> prevSet?.durataSecondi ?: defaultTargetSeconds
                    // The interval is the routine's, the reps start from last time's
                    isTimeAndReps -> defaultTargetSeconds
                    else -> prevSet?.durataSecondi
                }
                WorkoutSetState(
                    setNumber = num,
                    weight = if (isTimeAndReps) 0f else prevSet?.pesoSollevato ?: defaultWeight,
                    reps = repsList.getOrElse(num - 1) { repsList.lastOrNull() ?: 8 },
                    previousNote = prevSet?.note,
                    previousReps = prevSet?.repsEffettive,
                    previousWeight = prevSet?.pesoSollevato,
                    timeSeconds = setDuration,
                    previousTimeSeconds = prevSet?.durataSecondi,
                    repsRange = repsRange,
                    isTimeAndReps = isTimeAndReps
                )
            }

            WorkoutExerciseState(
                exercise = detail.exercise,
                planDetails = detail.planExercise,
                executionOrder = placeholderOrder,
                sets = initialSets,
                previousPerformance = prevPerfStr,
                supersetId = detail.planExercise.supersetId,
                progression = progression,
                isCardio = isCardio,
                cardioDurataTargetSeconds = detail.planExercise.durataTargetSecondi,
                cardioDistanzaTargetKm = detail.planExercise.distanzaTargetKm,
                cardioSets = if (isCardio) pendingCardioSets(detail.planExercise.serieTarget) else emptyList(),
                exerciseType = detail.planExercise.exerciseType,
                timeTargetSeconds = detail.planExercise.durataTargetSecondi,
                oneRepMaxKg = oneRepMaxKg,
                equipmentId = equipmentId,
                equipmentStart = equipmentStartFor(detail.exercise.id, equipmentId, previousSets)
            )
        }

        _state.update {
            it.copy(
                isLoading = false,
                planId = planId,
                planName = planName,
                sessionId = sessionId,
                isDeload = false,
                programWeek = programWeek,
                weeksCount = if (advanced) plan.weeksCount else 1,
                autoAdvanceWeek = plan.autoAdvanceWeek && advanced,
                exercises = exerciseStates,
                currentExerciseIndex = 0,
                nextExecutionOrder = 0,
                sessionStartTime = startTime,
                deletedExercises = exerciseStates.map { state -> state.exercise }.filter { exercise -> exercise.isDeleted }.distinctBy { exercise -> exercise.id }
            )
        }
        writingRows { keepOrdersOfRepeated(sessionId) }
    }

    /** The user chose to add the deleted exercises of this routine back to the exercise list. */
    fun restoreDeletedExercises() {
        val ids = _state.value.deletedExercises.map { it.id }
        _state.update { it.copy(deletedExercises = emptyList()) }
        modelScope.launch { exerciseRepository.restoreExercises(ids) }
    }

    /** The workout goes on with the deleted exercises as they are. */
    fun dismissDeletedExercises() {
        _state.update { it.copy(deletedExercises = emptyList()) }
    }

    private suspend fun initializeQuickWorkout(name: String?) {
        val startTime = nowMillis()
        // The same value as the saved session: iOS timer actions refuse a session whose start differs
        val sessionId = workoutRepository.startQuickWorkoutSession(startTime, name).toInt()
        val sessionWithSets = workoutRepository.getSessionWithSets(sessionId).firstOrNull()
        val planId = sessionWithSets?.session?.planId
        val displayName = name ?: workoutText().quickWorkout

        _state.update {
            it.copy(
                isLoading = false,
                planId = planId,
                planName = displayName,
                ownName = name?.takeIf { it.isNotBlank() },
                sessionId = sessionId,
                isDeload = false,
                exercises = emptyList(),
                currentExerciseIndex = 0,
                isQuickWorkout = true,
                sessionStartTime = startTime
            )
        }
    }

    private fun parseReps(repsTarget: String, targetSets: Int): List<Int> = LegacyReps.parse(repsTarget, targetSets)

    // --- Advanced (%1RM / blocks) prescriptions ---

    private fun SetLogEntity.withSnapshot(set: WorkoutSetState): SetLogEntity {
        val p = set.prescription
        return copy(
            rpe = set.rpe,
            isExtra = set.isExtra,
            targetPercent = p?.percent,
            targetRpe = p?.targetRpe,
            // Advanced sets carry their planned reps, plain ones the rep range (if any) they were done against
            targetReps = if (p != null) p.targetReps?.toString() ?: if (p.repMode == RepMode.AMRAP) "MAX" else null else set.repsRange?.text,
            repMode = p?.repMode?.code,
            blockIndex = p?.blockIndex,
            techniques = p?.let { TechniqueCodec.encode(it.techniques) },
            targetTotalReps = p?.totalReps,
            exerciseType = if (set.isTimeAndReps) TIME_AND_REPS else null,
            pesoSollevato = if (set.isTimeAndReps) 0f else pesoSollevato,
            repParts = SetPerformance.encodeParts(set.repParts),
            intraRests = SetPerformance.encodePauses(set.pauses).takeIf { set.repParts.size > 1 },
            assistedReps = set.assistedReps,
            partialReps = set.partialReps,
            performedTechniques = encodePerformed(set.performedTechniques)
        )
    }

    /** "Last: …" of the best set of the last workout; only its presence is used (it decides whether weights carry over). */
    private fun previousPerformanceText(previousSets: List<SetLogEntity>, kind: SetLogKind): String? {
        if (kind == SetLogKind.TIME_AND_REPS) {
            val best = previousSets.maxByOrNull { it.repsEffettive } ?: return null
            return "Last: ${best.durataSecondi ?: 0}s × ${best.repsEffettive}"
        }
        val bestSet = previousSets.maxByOrNull { it.pesoSollevato } ?: return null
        return if (kind == SetLogKind.TIME_AND_WEIGHT || bestSet.durataSecondi != null) {
            "Last: ${bestSet.pesoSollevato}kg × ${bestSet.durataSecondi ?: bestSet.repsEffettive}s"
        } else {
            "Last: ${bestSet.pesoSollevato}kg × ${bestSet.repsEffettive}"
        }
    }

    /** Rebuilds a planned set from the snapshot stored on a log row (used on resume). */
    private fun SetLogEntity.snapshotPrescription(fallback: PlannedSet?): PlannedSet? {
        val block = blockIndex ?: return null
        val mode = RepMode.fromCode(repMode)
        return (fallback ?: PlannedSet(blockIndex = block, indexInBlock = 0, targetReps = null, repMode = mode)).copy(
            blockIndex = block,
            repMode = mode,
            targetReps = targetReps?.toIntOrNull(),
            totalReps = targetTotalReps ?: fallback?.totalReps,
            techniques = if (techniques != null) TechniqueCodec.decode(techniques) else fallback?.techniques.orEmpty()
        ).let { planned ->
            when {
                targetPercent != null -> planned.copy(intensityType = com.emanuel5014.trainable.domain.prescription.IntensityType.PERCENT, intensityValue = targetPercent)
                targetRpe != null -> planned.copy(intensityType = com.emanuel5014.trainable.domain.prescription.IntensityType.RPE, intensityValue = targetRpe)
                else -> planned
            }
        }
    }

    /**
     * Builds the set list of an advanced exercise: planned sets expanded from the blocks,
     * merged with rows already logged in this session (resume) and with the ALSAP follow-up
     * sets / extra sets they may contain. Loads come from %×1RM when possible, otherwise from
     * the same block/position of the previous session.
     */
    private fun buildAdvancedSets(
        blocks: List<PrescriptionBlock>,
        logged: List<SetLogEntity>,
        previous: List<SetLogEntity>,
        oneRepMaxKg: Float?,
        unit: String,
        increment: Float,
        /** The sets a block of the routine was left with after some were removed during the workout, null if none were. */
        keptInBlock: (Int) -> Int? = { null }
    ): List<WorkoutSetState> {
        val planned = PrescriptionExpander.expand(blocks)
        val previousPlain = previous.filter { !it.isExtra }.sortedBy { it.numeroSerie }
        val previousByBlock = previousPlain.filter { it.blockIndex != null }.groupBy { it.blockIndex!! }
        // A session logged before the exercise had blocks has no block on its rows: match those by position instead
        val previousWithoutBlock = previousPlain.filter { it.blockIndex == null }
        // What was written on a set last time only follows it into a block that is prescribed exactly as it was then
        val plannedByBlock = planned.groupBy { it.blockIndex }
        val sameBlockAsLastTime = previousByBlock.mapValues { (blockIndex, rows) -> rows.wasPrescribedLike(plannedByBlock[blockIndex].orEmpty()) }
        val loggedSorted = logged.sortedBy { it.numeroSerie }
        val loggedByBlock = loggedSorted.filter { it.blockIndex != null && !it.isExtra }.groupBy { it.blockIndex!! }
        val result = mutableListOf<WorkoutSetState>()

        fun previousOf(p: PlannedSet): SetLogEntity? = previousByBlock[p.blockIndex]?.getOrNull(p.indexInBlock)
            ?: previousWithoutBlock.getOrNull(planned.count { it.blockIndex < p.blockIndex } + p.indexInBlock)

        fun plannedState(p: PlannedSet, lastWeightInBlock: Float?): WorkoutSetState {
            val prevBlock = previousByBlock[p.blockIndex]
            val prev = previousOf(p)
            val prevNote = prev?.note.takeIf { prevBlock == null || sameBlockAsLastTime[p.blockIndex] == true }
            val target = LoadCalculator.targetWeightKg(p, oneRepMaxKg, unit, increment)
            val reps = when (p.repMode) {
                RepMode.FIXED -> p.targetReps ?: prev?.repsEffettive ?: 5
                RepMode.AMRAP -> prev?.repsEffettive ?: 5
                RepMode.TOTAL -> (prev?.repsEffettive ?: p.targetReps ?: 5).coerceAtMost(p.targetReps ?: Int.MAX_VALUE)
            }
            return WorkoutSetState(
                setNumber = 0,
                // The load of the same set last time wins over the one just before it, so ramps keep their steps
                weight = target ?: prev?.pesoSollevato ?: lastWeightInBlock ?: 0f,
                reps = reps,
                previousNote = prevNote,
                previousReps = prev?.repsEffettive,
                previousWeight = prev?.pesoSollevato,
                prescription = p
            )
        }

        planned.groupBy { it.blockIndex }.sortedByKeys().forEach { (blockIndex, blockPlan) ->
            val loggedInBlock = loggedByBlock[blockIndex].orEmpty()
            var lastWeight: Float? = null
            loggedInBlock.forEachIndexed { i, row ->
                val fallback = blockPlan.getOrNull(i) ?: blockPlan.last().copy(indexInBlock = i)
                lastWeight = row.pesoSollevato
                // A workout taken up again still says what was done last time
                val prev = previousOf(fallback.copy(indexInBlock = i))
                result += WorkoutSetState(
                    id = row.id,
                    setNumber = 0,
                    weight = row.pesoSollevato,
                    reps = row.repsEffettive,
                    note = row.note,
                    isCompleted = row.isCompleted,
                    isWarmup = row.isWarmup,
                    timeSeconds = row.durataSecondi,
                    previousReps = prev?.repsEffettive,
                    previousWeight = prev?.pesoSollevato,
                    prescription = row.snapshotPrescription(fallback) ?: fallback,
                    rpe = row.rpe
                ).withPerformanceOf(row)
            }
            val template = blockPlan.first()
            if (template.repMode == RepMode.TOTAL) {
                val done = loggedInBlock.filter { it.isCompleted }.sumOf { it.repsEffettive }
                val remaining = (template.totalReps ?: 0) - done
                if (remaining > 0 && loggedInBlock.none { !it.isCompleted } &&
                    SessionSetCounts.totalBlockContinues(keptInBlock(blockIndex), loggedInBlock.size)) {
                    val next = template.copy(indexInBlock = loggedInBlock.size, targetReps = remaining)
                    result += plannedState(next, lastWeight).copy(reps = if (loggedInBlock.isEmpty()) plannedState(next, lastWeight).reps else remaining)
                }
            } else {
                val left = SessionSetCounts.plannedLeftInBlock(blockPlan.size, keptInBlock(blockIndex), loggedInBlock.size)
                blockPlan.drop(loggedInBlock.size).take(left).forEach { p ->
                    val state = plannedState(p, lastWeight)
                    lastWeight = state.weight
                    result += state
                }
            }
        }
        // Extra sets and rows without a block (e.g. added manually) keep their logged order at the end
        loggedSorted.filter { it.isExtra || it.blockIndex == null }.forEach { row ->
            result += WorkoutSetState(
                id = row.id,
                setNumber = 0,
                weight = row.pesoSollevato,
                reps = row.repsEffettive,
                note = row.note,
                isCompleted = row.isCompleted,
                isWarmup = row.isWarmup,
                timeSeconds = row.durataSecondi,
                // A set that lost its block when the prescription was changed still shows the load it was done at
                prescription = row.snapshotPrescription(null),
                rpe = row.rpe,
                isExtra = row.isExtra
            ).withPerformanceOf(row)
        }
        return result.mapIndexed { i, set -> set.copy(setNumber = i + 1) }
    }

    /** Creates and persists the rows of a freshly added advanced exercise (add / swap / quick workout). */
    private suspend fun createAdvancedRows(
        sessionId: Int,
        exerciseId: Int,
        order: Int,
        supersetId: String?,
        restTimer: Int?,
        blocks: List<PrescriptionBlock>,
        previous: List<SetLogEntity>,
        oneRepMaxKg: Float?
    ): List<WorkoutSetState> {
        val built = buildAdvancedSets(
            blocks = blocks,
            logged = emptyList(),
            previous = previous,
            oneRepMaxKg = oneRepMaxKg,
            unit = _state.value.weightUnit,
            increment = _state.value.loadRoundingIncrement
        )
        return built.map { set ->
            val id = workoutRepository.logSet(
                SetLogEntity(
                    sessionId = sessionId,
                    exerciseId = exerciseId,
                    pesoSollevato = set.weight,
                    repsEffettive = set.reps,
                    numeroSerie = set.setNumber,
                    isCompleted = false,
                    ordineEsercizio = order,
                    restTimerSeconds = restTimer,
                    supersetId = supersetId
                ).withSnapshot(set)
            )
            set.copy(id = id.toInt())
        }
    }

    private fun prescriptionDetail(set: WorkoutSetState?): String? {
        val p = set?.prescription ?: return if (set?.isExtra == true) workoutText().extra else null
        val words = workoutText()
        val labels = words.labels(_state.value.weightUnit)
        // The technique the set is being done with, when it was changed from the prescribed one
        val parts = listOfNotNull(PrescriptionFormatter.intensity(p.intensityType, p.intensityValue, labels)) +
            (set.performedTechniques ?: p.techniques).map { words.technique(it) }
        return parts.takeIf { it.isNotEmpty() }?.joinToString(" · ")
    }

    private fun repsLabelFor(set: WorkoutSetState?): String? = when {
        set?.isAmrap == true -> workoutText().max
        set?.repsRange != null -> set.repsRange!!.text
        else -> null
    }

    /**
     * Double progression for a plain exercise with a rep range: the working sets of the last workout of this
     * routine, numbered 1..n without the warm-ups so they line up with the sets of the new workout.
     */
    private fun progressionFor(
        plannedSets: Int,
        range: RepRange?,
        previousSets: List<SetLogEntity>,
        unit: String,
        increment: Float
    ): DoubleProgression.Suggestion? {
        if (range == null) return null
        val done = previousSets.filter { it.isCompleted && !it.isWarmup }.sortedBy { it.numeroSerie }
            // Reps after a pause (a set finished in parts) do not show the weight can go up
            .mapIndexed { i, set -> DoubleProgression.DoneSet(i + 1, set.pesoSollevato, set.straightReps) }
        return DoubleProgression.suggest(done, range, plannedSets, unit, increment)
    }

    /**
     * Creates the rows of a plain sets × reps exercise swapped in or added during the workout, and the sets that stand
     * for them. A rep range goes on every row as its snapshot, so the exercise keeps it when the workout is left and
     * re-entered. [repsTarget] is one number for every set or a per-set list ("8-6-4"); a range starts at its bottom.
     */
    private suspend fun createPlainRows(
        sessionId: Int,
        exerciseId: Int,
        executionOrder: Int,
        supersetId: String?,
        restTimer: Int?,
        targetSets: Int,
        repsTarget: String,
        repsRange: RepRange?,
        previousSets: List<SetLogEntity>,
        kind: SetLogKind,
        defaultTargetSeconds: Int,
        /** Start each set from the weight of the same set last time (the last one for sets beyond it), not from 0. */
        prefillWeights: Boolean = false
    ): List<WorkoutSetState> {
        val repsList = parseReps(repsTarget, targetSets)
        return (1..targetSets).map { num ->
            val prevSet = previousSets.getOrNull(num - 1)
            val startWeight = if (prefillWeights && kind != SetLogKind.TIME_AND_REPS) {
                (prevSet ?: previousSets.lastOrNull())?.pesoSollevato ?: 0f
            } else 0f
            val reps = repsList.getOrElse(num - 1) { repsList.lastOrNull() ?: 8 }
            val setDuration = when (kind) {
                SetLogKind.TIME_AND_WEIGHT -> prevSet?.durataSecondi ?: defaultTargetSeconds
                SetLogKind.TIME_AND_REPS -> defaultTargetSeconds
                SetLogKind.STRENGTH -> prevSet?.durataSecondi
            }
            val logId = workoutRepository.logSet(
                SetLogEntity(
                    sessionId = sessionId,
                    exerciseId = exerciseId,
                    pesoSollevato = startWeight,
                    repsEffettive = reps,
                    numeroSerie = num,
                    isCompleted = false,
                    ordineEsercizio = executionOrder,
                    restTimerSeconds = restTimer,
                    supersetId = supersetId,
                    durataSecondi = setDuration,
                    exerciseType = kind.rowType
                ).withRepsRange(repsRange)
            )
            WorkoutSetState(
                id = logId.toInt(),
                setNumber = num,
                weight = startWeight,
                reps = reps,
                isCompleted = false,
                previousNote = prevSet?.note,
                previousReps = prevSet?.repsEffettive,
                previousWeight = prevSet?.pesoSollevato,
                timeSeconds = setDuration,
                previousTimeSeconds = prevSet?.durataSecondi,
                repsRange = repsRange,
                isTimeAndReps = kind == SetLogKind.TIME_AND_REPS
            )
        }
    }

    /** The range a swapped-in or added exercise starts with: only plain strength exercises have one. */
    private fun rangeFor(exerciseType: String, repsTarget: String, repsMax: Int?): RepRange? =
        if (exerciseType == "strength") RepRange.of(repsTarget.trim().toIntOrNull(), repsMax) else null

    /**
     * Gives the exercise at [exerciseIndex] a new prescription for this workout. The sets already done stay as they were
     * done, the ones still to do follow [newBlocks]. With [ProgramEditScope.PLAN] the week of the routine the workout
     * follows takes the new prescription too; either way the change is written down with the one it replaces, so the
     * history and the report can tell it apart from what the routine says.
     */
    fun applyProgramEdit(
        exerciseIndex: Int,
        newBlocks: List<PrescriptionBlock>,
        scope: ProgramEditScope,
        kind: ProgramEditKind = ProgramEditKind.PROGRAM
    ) {
        val first = _state.value
        val sessionId = first.sessionId ?: return
        val startedWith = first.exercises.getOrNull(exerciseIndex) ?: return
        if (!startedWith.isAdvanced || startedWith.isCardio || startedWith.isTimed || newBlocks.isEmpty()) return

        modelScope.launch {
            // The percentages may have been edited against a 1RM that was changed in the editor meanwhile
            val oneRepMaxKg = oneRepMaxRepository.currentOnce(startedWith.exercise.id)?.weightKg ?: startedWith.oneRepMaxKg
            val previous = getPreviousSetsForExercise(first.planId, startedWith.exercise.id, ALL_SETS)
            val fresh = buildAdvancedSets(newBlocks, emptyList(), previous, oneRepMaxKg, first.weightUnit, first.loadRoundingIncrement)

            var applied: WorkoutExerciseState? = null
            var setsBefore = emptyList<WorkoutSetState>()
            var removedIds = emptyList<Int>()
            var edit: SessionPrescriptionEditEntity? = null
            val week = first.programWeek ?: 1
            writingRows {
                _state.update { curr ->
                    val exercise = curr.exercises.getOrNull(exerciseIndex) ?: return@update curr
                    if (exercise.exercise.id != startedWith.exercise.id || !exercise.isAdvanced) return@update curr
                    val loadsChanged = oneRepMaxKg != exercise.oneRepMaxKg
                    if (exercise.blocks == newBlocks && !loadsChanged) return@update curr
                    val result = ProgramEditing.apply(exercise.sets, fresh, exercise.blocks, newBlocks, loadsChanged)
                    setsBefore = exercise.sets
                    removedIds = result.removedIds
                    val plan = exercise.planDetails?.takeIf { exercise.swappedExerciseId == null }
                    if (exercise.blocks != newBlocks) {
                        edit = SessionPrescriptionEditEntity.of(
                            sessionId = sessionId,
                            exerciseId = exercise.exercise.id,
                            planExerciseId = plan?.id,
                            programWeek = curr.programWeek,
                            kind = kind,
                            // A change that cannot reach a routine (a swapped or added exercise) is a variation of the workout
                            scope = if (plan == null) ProgramEditScope.WORKOUT else scope,
                            before = exercise.blocks,
                            after = newBlocks,
                            order = exercise.executionOrder
                        )
                    }
                    val updated = exercise.copy(sets = result.sets, blocks = newBlocks, oneRepMaxKg = oneRepMaxKg)
                    applied = updated
                    val exercises = curr.exercises.toMutableList()
                    exercises[exerciseIndex] = updated
                    curr.copy(exercises = exercises)
                }
                val updated = applied ?: return@writingRows
                val before = setsBefore.associateBy { it.id }
                removedIds.forEach { id ->
                    workoutRepository.deleteSet(
                        SetLogEntity(id = id, sessionId = sessionId, exerciseId = updated.exercise.id, pesoSollevato = 0f, repsEffettive = 0, numeroSerie = 0)
                    )
                }
                updated.sets.filter { it.id != null && before[it.id] != it }.forEach { set ->
                    workoutRepository.updateSet(set.toLogEntity(sessionId, updated, updated.executionOrder))
                }
                // The sets still to do were made again from the prescription: a count kept from before no longer applies
                updated.planDetails?.let { workoutRepository.clearSetCounts(sessionId, it.id) }
                edit?.let { saved ->
                    val plan = updated.planDetails?.takeIf { updated.swappedExerciseId == null }
                    if (saved.editScope == ProgramEditScope.PLAN && plan != null) {
                        workoutRepository.replacePlanWeekBlocks(plan.id, week, newBlocks)
                    }
                    val id = workoutRepository.recordPrescriptionEdit(saved).toInt()
                    _state.update { curr ->
                        val exercises = curr.exercises.toMutableList()
                        val inner = exercises.getOrNull(exerciseIndex) ?: return@update curr
                        if (inner.exercise.id != updated.exercise.id) return@update curr
                        exercises[exerciseIndex] = inner.copy(programEdits = inner.programEdits + saved.copy(id = id))
                        curr.copy(exercises = exercises)
                    }
                }
            }
            // The sets the change added have no row yet; a workout that is left and re-entered rebuilds them from the rows
            persistPendingSets(exerciseIndex)
        }
    }

    /**
     * Moves the %1RM of the blocks at [blockIndices] by [delta] points ("-2.5" = 2.5 points lighter), for the sets still
     * to do of the exercise at [exerciseIndex]. It is a change of its prescription like any other, written down as such.
     */
    fun shiftLoad(exerciseIndex: Int, blockIndices: Set<Int>, delta: Float, scope: ProgramEditScope) {
        val exercise = _state.value.exercises.getOrNull(exerciseIndex) ?: return
        val shifted = LoadShift.shift(exercise.blocks, blockIndices, delta)
        if (shifted == exercise.blocks) return
        applyProgramEdit(exerciseIndex, shifted, scope, ProgramEditKind.LOAD)
    }

    /** Takes the weight suggested by double progression: heavier weight on the sets still to do, reps back to the bottom of the range. */
    fun applyProgression(exerciseIndex: Int) {
        val exState = _state.value.exercises.getOrNull(exerciseIndex) ?: return
        val suggestion = exState.progression ?: return
        var workingIndex = 0
        exState.sets.forEachIndexed { setIndex, set ->
            if (set.isWarmup) return@forEachIndexed
            workingIndex++
            val newWeight = suggestion.weightsKg[workingIndex] ?: return@forEachIndexed
            if (set.isCompleted) return@forEachIndexed
            updateSetWeight(exerciseIndex, setIndex, newWeight)
            updateSetReps(exerciseIndex, setIndex, suggestion.restartReps)
        }
    }

    /** Keeps the weight for this workout: the suggestion does not come back until the next one. */
    fun dismissProgression(exerciseIndex: Int) {
        _state.update { curr ->
            val exercises = curr.exercises.toMutableList()
            val exState = exercises.getOrNull(exerciseIndex) ?: return@update curr
            exercises[exerciseIndex] = exState.copy(progressionDismissed = true)
            curr.copy(exercises = exercises)
        }
    }

    /** Rest after a set: block override, EMOM (rest of the minute), then exercise / plan rest; none with the rest timer off. */
    private fun restSecondsAfter(exState: WorkoutExerciseState, set: WorkoutSetState): Int {
        if (!_state.value.restTimerEnabled) return 0
        val p = set.prescription
        if (p != null && Technique.Emom in p.techniques) {
            return (60 - set.reps * 3).coerceIn(20, 55)
        }
        return p?.restSeconds ?: exState.customRestSeconds ?: exState.planDetails?.recuperoTarget ?: 90
    }

    fun updateSetRpe(exerciseIndex: Int, setIndex: Int, rpe: Float?) {
        updateSetState(exerciseIndex, setIndex) { it.copy(rpe = rpe) }
    }

    /** Adds a set on top of the plan (e.g. top singles), prefilled with the last load and 1 rep. */
    fun addExtraSet(exerciseIndex: Int) {
        val currentState = _state.value
        val sessionId = currentState.sessionId ?: return
        val exState = currentState.exercises.getOrNull(exerciseIndex) ?: return
        val lastSet = exState.sets.lastOrNull { it.isCompleted } ?: exState.sets.lastOrNull()
        val newSet = WorkoutSetState(
            setNumber = exState.sets.size + 1,
            weight = lastSet?.weight ?: 0f,
            reps = 1,
            isExtra = true
        )
        modelScope.launch {
            val logId = writingRows {
                val executionOrder = _state.value.exercises.getOrNull(exerciseIndex)?.executionOrder ?: exState.executionOrder
                workoutRepository.logSet(
                    SetLogEntity(
                        sessionId = sessionId,
                        exerciseId = exState.exercise.id,
                        equipmentId = exState.equipmentId,
                        pesoSollevato = newSet.weight,
                        repsEffettive = newSet.reps,
                        numeroSerie = newSet.setNumber,
                        isCompleted = false,
                        ordineEsercizio = executionOrder,
                        supersetId = exState.supersetId,
                        restTimerSeconds = exState.customRestSeconds
                    ).withSnapshot(newSet)
                )
            }
            _state.update { curr ->
                val exercises = curr.exercises.toMutableList()
                val inner = exercises.getOrNull(exerciseIndex) ?: return@update curr
                exercises[exerciseIndex] = inner.copy(sets = inner.sets + newSet.copy(id = logId.toInt(), setNumber = inner.sets.size + 1))
                curr.copy(exercises = exercises)
            }
        }
    }

    /** The follow-up set a TOTAL (ALSAP) block needs after completing [setIndex], if any. */
    private fun totalFollowUpSet(exState: WorkoutExerciseState, setIndex: Int): WorkoutSetState? {
        val set = exState.sets.getOrNull(setIndex) ?: return null
        val p = set.prescription?.takeIf { it.repMode == RepMode.TOTAL } ?: return null
        val blockSets = exState.sets.filter { it.prescription?.blockIndex == p.blockIndex }
        if (blockSets.any { !it.isCompleted && it !== set }) return null
        val done = blockSets.filter { it.isCompleted || it === set }.sumOf { it.reps }
        val next = PrescriptionExpander.nextTotalRepsSet(p.copy(indexInBlock = blockSets.size - 1), done) ?: return null
        return WorkoutSetState(setNumber = set.setNumber + 1, weight = set.weight, reps = next.targetReps ?: 1, prescription = next)
    }

    /**
     * Keeps a TOTAL (ALSAP) block consistent with the reps done so far: adds the next set with the
     * remaining reps, updates it, or removes pending sets once the target is reached.
     */
    private fun reconcileTotalBlock(exerciseIndex: Int, blockIndex: Int) {
        val curr = _state.value
        val exState = curr.exercises.getOrNull(exerciseIndex) ?: return
        val blockEntries = exState.sets.withIndex().filter {
            it.value.prescription?.blockIndex == blockIndex && it.value.prescription?.repMode == RepMode.TOTAL
        }
        if (blockEntries.isEmpty()) return
        val template = blockEntries.first().value.prescription ?: return
        val total = template.totalReps ?: return
        val remaining = total - blockEntries.filter { it.value.isCompleted }.sumOf { it.value.reps }
        val pending = blockEntries.filter { !it.value.isCompleted }
        val sets = exState.sets.toMutableList()
        val toDelete = mutableListOf<WorkoutSetState>()

        when {
            remaining > 0 && pending.isEmpty() -> {
                val last = blockEntries.last()
                sets.add(
                    last.index + 1,
                    WorkoutSetState(
                        setNumber = 0,
                        weight = last.value.weight,
                        reps = remaining,
                        prescription = template.copy(indexInBlock = blockEntries.size, targetReps = remaining)
                    )
                )
            }
            remaining <= 0 && pending.isNotEmpty() -> {
                pending.sortedByDescending { it.index }.forEach { entry ->
                    sets.removeAt(entry.index)
                    if (entry.value.id != null) toDelete += entry.value
                }
            }
            remaining > 0 -> {
                val first = pending.first()
                sets[first.index] = first.value.copy(
                    reps = remaining,
                    prescription = first.value.prescription?.copy(targetReps = remaining)
                )
            }
            else -> return
        }

        val renumbered = sets.mapIndexed { i, set -> set.copy(setNumber = i + 1) }
        val changed = renumbered.filter { set -> set.id != null && exState.sets.none { it.id == set.id && it.setNumber == set.setNumber && it.reps == set.reps } }
        _state.update { state ->
            val exercises = state.exercises.toMutableList()
            val inner = exercises.getOrNull(exerciseIndex) ?: return@update state
            exercises[exerciseIndex] = inner.copy(sets = renumbered)
            state.copy(exercises = exercises)
        }
        val sessionId = curr.sessionId ?: return
        val executionOrder = exState.executionOrder
        modelScope.launch {
            writingRows {
                toDelete.forEach { set ->
                    workoutRepository.deleteSet(
                        SetLogEntity(
                            id = set.id!!, sessionId = sessionId, exerciseId = exState.exercise.id,
                            pesoSollevato = set.weight, repsEffettive = set.reps, numeroSerie = set.setNumber
                        )
                    )
                }
            }
            changed.forEach { set ->
                saveRow(
                    SetLogEntity(
                        id = set.id!!,
                        sessionId = sessionId,
                        exerciseId = exState.exercise.id,
                        equipmentId = exState.equipmentId,
                        pesoSollevato = set.weight,
                        repsEffettive = set.reps,
                        numeroSerie = set.setNumber,
                        isWarmup = set.isWarmup,
                        note = set.note,
                        supersetId = exState.supersetId,
                        isCompleted = set.isCompleted,
                        ordineEsercizio = executionOrder,
                        restTimerSeconds = exState.customRestSeconds,
                        durataSecondi = set.timeSeconds
                    ).withSnapshot(set)
                )
            }
        }
    }

    /** New-1RM candidates: a single above the current 1RM, or a low-rep set whose e1RM beats it by >2.5%. */
    private fun computeOneRepMaxSuggestions(): List<OneRepMaxSuggestion> =
        if (!advancedEnabled) emptyList() else _state.value.exercises.mapNotNull { ex ->
            val current = ex.oneRepMaxKg ?: return@mapNotNull null
            if (ex.isCardio || ex.isTimed) return@mapNotNull null
            val best = ex.sets
                .filter { it.isCompleted && !it.isWarmup && it.weight > 0f && it.straightReps in 1..5 }
                .maxByOrNull { LoadCalculator.epley(it.weight, it.straightReps) } ?: return@mapNotNull null
            val estimate = LoadCalculator.epley(best.weight, best.straightReps)
            val beats = if (best.straightReps == 1) best.weight > current else estimate > current * 1.025f
            if (!beats) return@mapNotNull null
            OneRepMaxSuggestion(
                exerciseId = ex.exercise.id,
                exerciseName = ExerciseTranslations.translate(ex.exercise.nome, _languageCode.value),
                weightKg = best.weight,
                reps = best.reps,
                currentKg = current,
                suggestedKg = if (best.reps == 1) best.weight else LoadCalculator.roundTo(estimate, 0.5f)
            )
        }

    /** Handles the first pending "new 1RM?" prompt; the session closes once none are left. */
    fun resolveOneRepMaxSuggestion(accept: Boolean) {
        val suggestion = _state.value.oneRepMaxSuggestions.firstOrNull() ?: return
        modelScope.launch {
            if (accept) {
                oneRepMaxRepository.add(
                    exerciseId = suggestion.exerciseId,
                    weightKg = suggestion.suggestedKg,
                    source = if (suggestion.reps == 1) OneRepMaxEntity.SOURCE_TESTED else OneRepMaxEntity.SOURCE_ESTIMATED
                )
            }
            val remaining = _state.value.oneRepMaxSuggestions.drop(1)
            _state.update { it.copy(oneRepMaxSuggestions = remaining) }
            if (remaining.isEmpty()) performFinish()
        }
    }

    fun updateSetWeight(exerciseIndex: Int, setIndex: Int, weight: Float) {
        _state.update { curr ->
            val mutableExercises = curr.exercises.toMutableList()
            val exState = mutableExercises.getOrNull(exerciseIndex) ?: return@update curr
            val mutableSets = exState.sets.toMutableList()
            val set = mutableSets.getOrNull(setIndex) ?: return@update curr
            
            if (set.isCompleted) return@update curr

            val oldWeight = set.weight
            // Update current set
            val updatedSet = set.copy(weight = weight)
            mutableSets[setIndex] = updatedSet
            
            if (updatedSet.id != null && curr.sessionId != null) {
                val executionOrder = exState.executionOrder
                saveRow(
                    SetLogEntity(
                        id = updatedSet.id!!,
                        sessionId = curr.sessionId!!,
                        exerciseId = exState.exercise.id,
                        equipmentId = exState.equipmentId,
                        pesoSollevato = updatedSet.weight,
                        repsEffettive = updatedSet.reps,
                        numeroSerie = updatedSet.setNumber,
                        isWarmup = updatedSet.isWarmup,
                        note = updatedSet.note,
                        supersetId = exState.supersetId,
                        isCompleted = updatedSet.isCompleted,
                        ordineEsercizio = executionOrder,
                        restTimerSeconds = exState.customRestSeconds,
                        durataSecondi = updatedSet.timeSeconds
                    ).withSnapshot(updatedSet)
                )
            }
            
            val isQuickOrCustom = curr.isQuickWorkout || exState.swappedExerciseId != null || exState.planDetails == null
            // A weight typed on a set is copied to the following sets that have no history to show. Advanced
            // exercises decide that per set and stay inside the block: a back-off block must not inherit the top sets.
            fun followsEdit(next: WorkoutSetState): Boolean = when {
                next.isCompleted -> false
                exState.isAdvanced ->
                    next.prescription?.blockIndex == set.prescription?.blockIndex && (isQuickOrCustom || next.previousWeight == null)
                else -> isQuickOrCustom || exState.previousPerformance == null
            }

            for (i in (setIndex + 1) until mutableSets.size) {
                if (followsEdit(mutableSets[i])) {
                    val propSet = mutableSets[i].copy(weight = weight)
                    mutableSets[i] = propSet
                    if (propSet.id != null && curr.sessionId != null) {
                        val executionOrder = exState.executionOrder
                        saveRow(
                            SetLogEntity(
                                id = propSet.id!!,
                                sessionId = curr.sessionId!!,
                                exerciseId = exState.exercise.id,
                                equipmentId = exState.equipmentId,
                                pesoSollevato = propSet.weight,
                                repsEffettive = propSet.reps,
                                numeroSerie = propSet.setNumber,
                                isWarmup = propSet.isWarmup,
                                note = propSet.note,
                                supersetId = exState.supersetId,
                                isCompleted = propSet.isCompleted,
                                ordineEsercizio = executionOrder,
                                restTimerSeconds = exState.customRestSeconds,
                                durataSecondi = propSet.timeSeconds
                            ).withSnapshot(propSet)
                        )
                    }
                }
            }
            
            mutableExercises[exerciseIndex] = exState.copy(sets = mutableSets)
            curr.copy(exercises = mutableExercises)
        }
        persistPendingSets(exerciseIndex)
    }

    /**
     * Plan sets only get a log row once they are completed, so a weight typed before that would be gone after
     * leaving and re-entering the workout. The first weight edit of an exercise therefore saves its pending sets
     * as uncompleted rows (finishing the workout drops them), which is what the resume rebuilds the sets from.
     */
    private fun persistPendingSets(exerciseIndex: Int) {
        val hasPending = _state.value.exercises.getOrNull(exerciseIndex)?.sets?.any { it.id == null } ?: false
        if (!hasPending) return
        modelScope.launch {
            writingRows {
                val curr = _state.value
                val sessionId = curr.sessionId ?: return@writingRows
                val exState = curr.exercises.getOrNull(exerciseIndex) ?: return@writingRows
                val pending = exState.sets.filter { it.id == null }
                if (exState.isCardio || pending.isEmpty()) return@writingRows
                val executionOrder = exState.executionOrder
                val inserted = pending.associate { set ->
                    set.setNumber to set.copy(id = workoutRepository.logSet(set.toLogEntity(sessionId, exState, executionOrder)).toInt())
                }
                _state.update { state ->
                    val exercises = state.exercises.toMutableList()
                    val inner = exercises.getOrNull(exerciseIndex) ?: return@update state
                    if (inner.exercise.id != exState.exercise.id) return@update state
                    exercises[exerciseIndex] = inner.copy(sets = inner.sets.map { set ->
                        if (set.id == null) inserted[set.setNumber]?.let { set.copy(id = it.id) } ?: set else set
                    })
                    state.copy(exercises = exercises)
                }
                // Weights typed while the rows were being inserted had no id to be saved with yet
                _state.value.exercises.getOrNull(exerciseIndex)?.sets?.forEach { set ->
                    val saved = inserted[set.setNumber] ?: return@forEach
                    if (set.id == saved.id && set != saved) {
                        workoutRepository.updateSet(set.toLogEntity(sessionId, exState, executionOrder))
                    }
                }
            }
        }
    }

    private fun WorkoutSetState.toLogEntity(sessionId: Int, exState: WorkoutExerciseState, executionOrder: Int): SetLogEntity =
        SetLogEntity(
            id = id ?: 0,
            sessionId = sessionId,
            exerciseId = exState.exercise.id,
            pesoSollevato = weight,
            repsEffettive = reps,
            numeroSerie = setNumber,
            isWarmup = isWarmup,
            note = note,
            supersetId = exState.supersetId,
            isCompleted = isCompleted,
            ordineEsercizio = executionOrder,
            restTimerSeconds = exState.customRestSeconds,
            durataSecondi = timeSeconds,
            equipmentId = exState.equipmentId
        ).withSnapshot(this)

    fun updateSetReps(exerciseIndex: Int, setIndex: Int, reps: Int) {
        _state.update { curr ->
            val mutableExercises = curr.exercises.toMutableList()
            val exState = mutableExercises.getOrNull(exerciseIndex) ?: return@update curr
            val mutableSets = exState.sets.toMutableList()
            val set = mutableSets.getOrNull(setIndex) ?: return@update curr

            if (set.isCompleted) return@update curr

            val updatedSet = set.withTotalReps(reps)
            mutableSets[setIndex] = updatedSet
            
            if (updatedSet.id != null && curr.sessionId != null) {
                val executionOrder = exState.executionOrder
                saveRow(
                    SetLogEntity(
                        id = updatedSet.id!!,
                        sessionId = curr.sessionId!!,
                        exerciseId = exState.exercise.id,
                        equipmentId = exState.equipmentId,
                        pesoSollevato = updatedSet.weight,
                        repsEffettive = updatedSet.reps,
                        numeroSerie = updatedSet.setNumber,
                        isWarmup = updatedSet.isWarmup,
                        note = updatedSet.note,
                        supersetId = exState.supersetId,
                        isCompleted = updatedSet.isCompleted,
                        ordineEsercizio = executionOrder,
                        restTimerSeconds = exState.customRestSeconds,
                        durataSecondi = updatedSet.timeSeconds
                    ).withSnapshot(updatedSet)
                )
            }
            
            mutableExercises[exerciseIndex] = exState.copy(sets = mutableSets)
            curr.copy(exercises = mutableExercises)
        }
    }

    fun updateSetNote(exerciseIndex: Int, setIndex: Int, note: String) {
        updateSetState(exerciseIndex, setIndex) { it.copy(note = note) }
        val currentState = _state.value
        val exState = currentState.exercises[exerciseIndex]
        val setState = exState.sets[setIndex]
        
        if (setState.isCompleted && setState.id != null) {
            val executionOrder = exState.executionOrder
            saveRow(
                SetLogEntity(
                    id = setState.id!!,
                    sessionId = currentState.sessionId ?: 0,
                    exerciseId = exState.exercise.id,
                    equipmentId = exState.equipmentId,
                    pesoSollevato = setState.weight,
                    repsEffettive = setState.reps,
                    numeroSerie = setState.setNumber,
                    isWarmup = setState.isWarmup,
                    note = note,
                    supersetId = exState.supersetId,
                    ordineEsercizio = executionOrder,
                    restTimerSeconds = exState.customRestSeconds,
                    durataSecondi = setState.timeSeconds
                ).withSnapshot(setState)
            )
        }
    }

    // ---- Editing a set that is already logged ----
    // These only rewrite the saved values of that one set. They never touch whether it is completed, the rest
    // timer, the order the sets were done in or the weights of the other sets, which is what unchecking a set,
    // editing it and checking it again used to disturb.

    fun editCompletedSetWeight(exerciseIndex: Int, setIndex: Int, weightKg: Float) =
        editCompletedSet(exerciseIndex, setIndex) { it.copy(weight = weightKg) }

    fun editCompletedSetReps(exerciseIndex: Int, setIndex: Int, reps: Int) {
        editCompletedSet(exerciseIndex, setIndex) { it.withTotalReps(reps) }
        // The reps of a logged set count towards a total-reps block, whose pending sets follow what is left to do
        _state.value.exercises.getOrNull(exerciseIndex)?.sets?.getOrNull(setIndex)?.prescription
            ?.takeIf { it.repMode == RepMode.TOTAL }
            ?.let { reconcileTotalBlock(exerciseIndex, it.blockIndex) }
    }

    fun editCompletedSetRpe(exerciseIndex: Int, setIndex: Int, rpe: Float?) =
        editCompletedSet(exerciseIndex, setIndex) { it.copy(rpe = rpe) }

    fun editCompletedSetSeconds(exerciseIndex: Int, setIndex: Int, seconds: Int) =
        editCompletedSet(exerciseIndex, setIndex) { it.copy(timeSeconds = seconds) }

    // Editing a set in place, whether it is done or still to do. A done set only rewrites its own values; a set
    // still to do goes through the same paths as the panel of the active set (a new weight also carries to the
    // sets after it that have nothing to go by).

    fun editSetWeight(exerciseIndex: Int, setIndex: Int, weightKg: Float) {
        if (isSetCompleted(exerciseIndex, setIndex)) editCompletedSetWeight(exerciseIndex, setIndex, weightKg)
        else updateSetWeight(exerciseIndex, setIndex, weightKg)
    }

    fun editSetReps(exerciseIndex: Int, setIndex: Int, reps: Int) {
        if (isSetCompleted(exerciseIndex, setIndex)) editCompletedSetReps(exerciseIndex, setIndex, reps)
        else updateSetReps(exerciseIndex, setIndex, reps)
    }

    fun editSetRpe(exerciseIndex: Int, setIndex: Int, rpe: Float?) {
        if (isSetCompleted(exerciseIndex, setIndex)) editCompletedSetRpe(exerciseIndex, setIndex, rpe)
        else updateSetRpe(exerciseIndex, setIndex, rpe)
    }

    fun editSetSeconds(exerciseIndex: Int, setIndex: Int, seconds: Int) {
        if (isSetCompleted(exerciseIndex, setIndex)) editCompletedSetSeconds(exerciseIndex, setIndex, seconds)
        else updateSetTimeSeconds(exerciseIndex, setIndex, seconds)
    }

    private fun isSetCompleted(exerciseIndex: Int, setIndex: Int): Boolean =
        _state.value.exercises.getOrNull(exerciseIndex)?.sets?.getOrNull(setIndex)?.isCompleted == true

    private fun editCompletedSet(exerciseIndex: Int, setIndex: Int, update: (WorkoutSetState) -> WorkoutSetState) {
        val set = _state.value.exercises.getOrNull(exerciseIndex)?.sets?.getOrNull(setIndex) ?: return
        if (!set.isCompleted) return
        updateSetState(exerciseIndex, setIndex) { update(it).copy(isCompleted = true) }
    }

    /** A placeholder order no exercise of [state] uses yet, for an exercise that has nothing done. */
    private fun nextPlaceholderOrder(state: WorkoutState): Int =
        (state.exercises.map { it.executionOrder }.filter { it >= PROVISIONAL_ORDER_BASE }.maxOrNull() ?: (PROVISIONAL_ORDER_BASE - 1)) + 1

    /**
     * Gives the exercise at [exerciseIndex] its real execution order when it only has a placeholder, and moves its
     * logged rows to it. Returns the order the exercise ends up with. Call it with [setRowsLock] held, so that no
     * draft row is saved under the placeholder while the rows are being moved.
     */
    private suspend fun assignExecutionRank(sessionId: Int, exerciseIndex: Int, exState: WorkoutExerciseState): Int {
        var order = exState.executionOrder
        var placeholder: Int? = null
        _state.update { curr ->
            val inner = curr.exercises.getOrNull(exerciseIndex)
            if (inner == null || inner.exercise.id != exState.exercise.id || inner.hasExecutionRank) {
                order = inner?.takeIf { it.exercise.id == exState.exercise.id }?.executionOrder ?: exState.executionOrder
                placeholder = null
                return@update curr
            }
            order = curr.nextExecutionOrder
            placeholder = inner.executionOrder
            val exercises = curr.exercises.toMutableList()
            exercises[exerciseIndex] = inner.copy(executionOrder = order)
            curr.copy(exercises = exercises, nextExecutionOrder = order + 1)
        }
        placeholder?.let { from ->
            workoutRepository.moveExerciseRows(sessionId, exState.exercise.id, from, order)
            if (exState.isCardio) workoutRepository.moveCardioRows(sessionId, exState.exercise.id, from, order)
            keepOrdersOfRepeated(sessionId)
        }
        return order
    }

    /**
     * Gives back the execution order of the exercise at [exerciseIndex] when none of its sets is done any more, apart from
     * [ignoringSetIndex] (the set being unticked or deleted): a set ticked by mistake must not move the exercise in the
     * running order, so it goes back to a placeholder and takes the order again only when a set of it is really done.
     * Cardio keeps its order (it is ranked when its timer starts). Returns the order the exercise ends up with. Call it
     * with [setRowsLock] held, like [assignExecutionRank].
     */
    private suspend fun releaseExecutionRank(sessionId: Int, exerciseIndex: Int, exState: WorkoutExerciseState, ignoringSetIndex: Int): Int {
        var order = exState.executionOrder
        var rank: Int? = null
        _state.update { curr ->
            val inner = curr.exercises.getOrNull(exerciseIndex)
            rank = null
            if (inner == null || inner.exercise.id != exState.exercise.id) return@update curr
            order = inner.executionOrder
            val stillDone = inner.sets.withIndex().any { (i, set) -> i != ignoringSetIndex && set.isCompleted }
            if (!inner.hasExecutionRank || inner.isCardio || stillDone) return@update curr
            rank = inner.executionOrder
            order = nextPlaceholderOrder(curr)
            val exercises = curr.exercises.toMutableList()
            exercises[exerciseIndex] = inner.copy(executionOrder = order)
            // The last order handed out is free again, so the next exercise started takes it
            val next = if (inner.executionOrder == curr.nextExecutionOrder - 1) inner.executionOrder else curr.nextExecutionOrder
            curr.copy(exercises = exercises, nextExecutionOrder = next)
        }
        rank?.let { from ->
            workoutRepository.moveExerciseRows(sessionId, exState.exercise.id, from, order)
            keepOrdersOfRepeated(sessionId)
        }
        return order
    }

    /**
     * Keeps the order of the exercises of the routine that are in the workout more than once ([joining]: also of the one
     * about to be added or swapped in again). Their rows tell the exercise and the order only, so without it a workout
     * opened again would give the rows of the second one, done first, to the first. Call it with [setRowsLock] held.
     */
    private suspend fun keepOrdersOfRepeated(sessionId: Int, joining: Int? = null) {
        val exercises = _state.value.exercises
        val repeated = exercises.groupingBy { it.exercise.id }.eachCount().filterValues { it > 1 }.keys
        exercises.forEach { ex ->
            val plan = ex.planDetails?.takeIf { ex.exercise.id in repeated || ex.exercise.id == joining } ?: return@forEach
            workoutRepository.keepSetCount(SessionSetCountEntity(sessionId, plan.id, SessionSetCountEntity.ORDER, ex.executionOrder))
        }
    }

    fun toggleSetComplete(exerciseIndex: Int, setIndex: Int) {
        val currentState = _state.value
        val exState = currentState.exercises.getOrNull(exerciseIndex) ?: return
        val setState = exState.sets.getOrNull(setIndex) ?: return
        
        val newIsCompleted = !setState.isCompleted
        // A set ticked or unticked is where the lifter is: the cards follow the screen again
        restFocus = null
        inRest = false
        // Unticking a set is the lifter taking over: an auto-advance chain stops there
        if (!newIsCompleted) stopAutoAdvance()
        // A set short of its reps can be finished after a short pause; unchecking it takes the offer back
        val missing = if (newIsCompleted && currentState.setPerformanceEnabled) SetPerformance.missingReps(miniSetTargetOf(exState, setState), setState.reps) else 0
        _state.update {
            it.copy(
                miniSetOffer = if (missing > 0) MiniSetOffer(exerciseIndex, setIndex, missing) else null,
                miniSet = null
            )
        }
        saveMiniSet(null)

        modelScope.launch {
            var newSetId = setState.id

            if (currentState.sessionId != null) {
                val logId = writingRows {
                    // The first set done of an exercise puts it in the running order of the workout. Done together with
                    // the row, so sets ticked in a quick burst are written in the order they were ticked
                    val executionOrder = if (newIsCompleted) assignExecutionRank(currentState.sessionId!!, exerciseIndex, exState)
                        else exState.executionOrder
                    // A draft row may have been saved for this set since the tap: reuse it instead of inserting another
                    val rowId = setState.id
                        ?: _state.value.exercises.getOrNull(exerciseIndex)?.sets?.getOrNull(setIndex)?.id
                    val id = workoutRepository.logSet(
                        SetLogEntity(
                            id = rowId ?: 0,
                            sessionId = currentState.sessionId!!,
                            exerciseId = exState.exercise.id,
                            equipmentId = exState.equipmentId,
                            pesoSollevato = setState.weight,
                            repsEffettive = setState.reps,
                            numeroSerie = setState.setNumber,
                            isWarmup = setState.isWarmup,
                            note = setState.note,
                            supersetId = exState.supersetId,
                            isCompleted = newIsCompleted,
                            ordineEsercizio = executionOrder,
                            restTimerSeconds = exState.customRestSeconds,
                            durataSecondi = setState.timeSeconds
                        ).withSnapshot(setState)
                    )
                    // Hand the id and the tick to the state before the lock is released, or a draft save could insert it
                    // again and a set deleted meanwhile, which writes the others, could take the tick back
                    _state.update { state ->
                        val exercises = state.exercises.toMutableList()
                        val inner = exercises.getOrNull(exerciseIndex) ?: return@update state
                        val sets = inner.sets.toMutableList()
                        val current = sets.getOrNull(setIndex) ?: return@update state
                        sets[setIndex] = current.copy(id = id.toInt(), isCompleted = newIsCompleted)
                        exercises[exerciseIndex] = inner.copy(sets = sets)
                        state.copy(exercises = exercises)
                    }
                    // Unticking the only set done (ticked by mistake) puts the exercise back in the routine's order
                    if (!newIsCompleted) releaseExecutionRank(currentState.sessionId!!, exerciseIndex, exState, setIndex)
                    id
                }
                // The screen was closed meanwhile: the set is saved, and no rest starts without it
                currentCoroutineContext().ensureActive()
                newSetId = logId.toInt()
                
                val isLastExercise = exerciseIndex == currentState.exercises.size - 1
                val isLastSet = setIndex == exState.sets.size - 1
                
                // An EMOM run on the minute clock already paces the rest: no rest timer on top of it.
                var shouldStartTimer = !(currentState.emomRun != null && setState.isEmom)
                if (exState.supersetId != null) {
                    val setNumber = setState.setNumber
                    val supersetId = exState.supersetId
                    val supersetExercises = currentState.exercises.filter { it.supersetId == supersetId }
                    val otherExercises = supersetExercises.filter { it.exercise.id != exState.exercise.id }
                    val allOthersCompleted = otherExercises.all { otherEx ->
                        val otherSet = otherEx.sets.find { it.setNumber == setNumber }
                        otherSet == null || otherSet.isCompleted
                    }
                    if (!allOthersCompleted) {
                        shouldStartTimer = false
                    }
                }
                
                val totalFollowUp = if (newIsCompleted) totalFollowUpSet(exState, setIndex) else null
                if (newIsCompleted) {
                    if (shouldStartTimer && (!(isLastExercise && isLastSet) || totalFollowUp != null)) {
                        val restTime = restSecondsAfter(exState, setState)
                        val nextSet = totalFollowUp ?: exState.sets.drop(setIndex + 1).firstOrNull { !it.isCompleted }
                        if (nextSet != null) {
                            val translatedName = ExerciseTranslations.translate(exState.exercise.nome, _languageCode.value)
                            val plannedReps = if (exState.isAdvanced) nextSet.prescription?.targetReps ?: nextSet.reps
                                else announcedRepsFor(exState, nextSet)
                            val repsLabel = repsLabelFor(nextSet)
                            val timedText = timedSetText(exState, nextSet)
                            startRestTimer(
                                restTime, translatedName, nextSet.setNumber, nextSet.weight, plannedReps, nextSet.previousReps, currentState.weightUnit,
                                nextSetRepsLabel = repsLabel,
                                nextSetDetail = prescriptionDetail(nextSet),
                                nextSetText = timedText,
                                nextSetKey = nextSetKeyOf(exState, nextSet, plannedReps, repsLabel, timedText, currentState, ticked = setState)
                            )
                        } else if (!isLastExercise) {
                            val nextExState = currentState.exercises.getOrNull(exerciseIndex + 1)
                            val firstSet = nextExState?.sets?.firstOrNull()
                            if (firstSet != null) {
                                val translatedName = ExerciseTranslations.translate(nextExState.exercise.nome, _languageCode.value)
                                val plannedReps = announcedRepsFor(nextExState, firstSet)
                                val repsLabel = repsLabelFor(firstSet)
                                val timedText = timedSetText(nextExState, firstSet)
                                startRestTimer(
                                    restTime, translatedName, firstSet.setNumber, firstSet.weight, plannedReps, firstSet.previousReps, currentState.weightUnit,
                                    nextSetRepsLabel = repsLabel,
                                    nextSetDetail = prescriptionDetail(firstSet),
                                    nextSetText = timedText,
                                    nextSetKey = nextSetKeyOf(nextExState, firstSet, plannedReps, repsLabel, timedText, currentState, ticked = setState)
                                )
                            } else {
                                // A cardio exercise has no weight sets: its next set is announced by its targets
                                startRestTimer(restTime, nextExState?.let { nextSetInfoOf(it) })
                            }
                        } else {
                            startRestTimer(restTime)
                        }
                    }
                } else {
                    stopRestTimer()
                }
            }

            updateSetState(exerciseIndex, setIndex) { 
                it.copy(isCompleted = newIsCompleted, id = newSetId) 
            }

            // A set done with no rest after it: the finished-rest card has nothing left to offer
            if (newIsCompleted && _state.value.restTimerEndTime == null) workoutTimers.cancelTimer()
            else if (newIsCompleted) republishRestCard()

            setState.prescription?.takeIf { it.repMode == RepMode.TOTAL }?.let { reconcileTotalBlock(exerciseIndex, it.blockIndex) }

            // --- AUTO-NAVIGATION FOR SUPERSETS ---
            if (newIsCompleted && exState.supersetId != null) {
                val exercises = _state.value.exercises
                val supersetId = exState.supersetId
                
                // Find all exercises in this superset block
                val supersetBlock = exercises.filter { it.supersetId == supersetId }
                if (supersetBlock.size > 1) {
                    // Find the next exercise in the block that has uncompleted sets
                    // We start looking from the exercise AFTER the current one, and wrap around
                    val blockIndices = exercises.indices.filter { exercises[it].supersetId == supersetId }
                    val currentPosInBlock = blockIndices.indexOf(exerciseIndex)
                    
                    for (i in 1 until blockIndices.size) {
                        val nextIndex = blockIndices[(currentPosInBlock + i) % blockIndices.size]
                        val nextEx = exercises[nextIndex]
                        if (nextEx.sets.any { !it.isCompleted }) {
                            // Found it! Navigate after a short delay to allow the user to see the completion
                            modelScope.launch {
                                delay(300)
                                _state.update { it.copy(currentExerciseIndex = nextIndex) }
                                republishRestCard()
                            }
                            break
                        }
                    }
                }
            }
        }
    }
    private fun updateSetState(exerciseIndex: Int, setIndex: Int, updateFun: (WorkoutSetState) -> WorkoutSetState) {
        _state.update { curr ->
            val mutableExercises = curr.exercises.toMutableList()
            val exState = mutableExercises[exerciseIndex]
            val mutableSets = exState.sets.toMutableList()
            val updatedSet = updateFun(mutableSets[setIndex])
            mutableSets[setIndex] = updatedSet
            
            if (updatedSet.id != null && curr.sessionId != null) {
                val executionOrder = exState.executionOrder
                saveRow(
                    SetLogEntity(
                        id = updatedSet.id!!,
                        sessionId = curr.sessionId!!,
                        exerciseId = exState.exercise.id,
                        equipmentId = exState.equipmentId,
                        pesoSollevato = updatedSet.weight,
                        repsEffettive = updatedSet.reps,
                        numeroSerie = updatedSet.setNumber,
                        isWarmup = updatedSet.isWarmup,
                        note = updatedSet.note,
                        supersetId = exState.supersetId,
                        isCompleted = updatedSet.isCompleted,
                        ordineEsercizio = executionOrder,
                        restTimerSeconds = exState.customRestSeconds,
                        durataSecondi = updatedSet.timeSeconds
                    ).withSnapshot(updatedSet)
                )
            }
            
            mutableExercises[exerciseIndex] = exState.copy(sets = mutableSets)
            curr.copy(exercises = mutableExercises)
        }
    }

    // Moving between exercises only changes the index shown: every tap counts, however fast.
    // Leaving the screen is guarded where it happens (popOnce), so there is no delay between taps.
    fun previousExercise() {
        if (_state.value.isFinishing || _state.value.emomRun != null) return
        _state.value.currentExerciseIndex.let { if (it > 0) noteBrowsing(it, it - 1) }
        _state.update { if (it.currentExerciseIndex > 0) it.copy(currentExerciseIndex = it.currentExerciseIndex - 1) else it }
    }

    fun nextExercise() {
        if (_state.value.isFinishing || _state.value.emomRun != null) return
        _state.value.let { if (it.currentExerciseIndex < it.exercises.size - 1) noteBrowsing(it.currentExerciseIndex, it.currentExerciseIndex + 1) }
        _state.update {
            if (it.currentExerciseIndex < it.exercises.size - 1) it.copy(currentExerciseIndex = it.currentExerciseIndex + 1) else it
        }
    }

    /** Straight to the exercise at [index] (chosen in the exercise list or on the progress strip). */
    fun goToExercise(index: Int) {
        if (_state.value.isFinishing || _state.value.emomRun != null) return
        _state.value.let { if (index in it.exercises.indices) noteBrowsing(it.currentExerciseIndex, index) }
        _state.update { if (index in it.exercises.indices && index != it.currentExerciseIndex) it.copy(currentExerciseIndex = index) else it }
    }

    private var oneRepMaxReviewDone = false

    fun finishWorkout() {
        // Already closing, or the "new 1RM?" prompts are open and will finish it themselves
        if (_state.value.isFinishing || _state.value.oneRepMaxSuggestions.isNotEmpty()) return
        if (!oneRepMaxReviewDone) {
            oneRepMaxReviewDone = true
            val suggestions = computeOneRepMaxSuggestions()
            if (suggestions.isNotEmpty()) {
                _state.update { it.copy(oneRepMaxSuggestions = suggestions) }
                return
            }
        }
        performFinish()
    }

    /** Keeps what is typed in the finish sheet (see [WorkoutState.journalDraft]). */
    fun updateJournalDraft(journal: SessionJournal) {
        _state.update { it.copy(journalDraft = journal) }
    }

    private fun performFinish() {
        if (_state.value.isFinishing) return
        _state.update { it.copy(isFinishing = true) }

        modelScope.launch {
            try {
                _state.value.sessionId?.let { id ->
                    val durationMs = if (_state.value.workoutTimerEnabled) {
                        _state.value.sessionStartTime?.let { nowMillis() - it }
                    } else null
                    // Nothing is written for an empty journal, and nothing at all when the journal is off
                    val journal = _state.value.journalDraft.cleaned().takeIf { _state.value.journalEnabled && !it.isEmpty }
                    withContext(Dispatchers.IO) {
                        workoutRepository.deleteUncompletedSetsForSession(id)
                        workoutRepository.deleteUncompletedCardioLogsForSession(id)
                        workoutRepository.setSessionFinished(id, durationMs)
                        // A journal that cannot be saved must never keep the workout from finishing
                        if (journal != null) runCatching { journalRepository.saveJournal(id, journal) }
                    }
                    // Back on the tabs, a quick workout can be kept as a routine
                    if (_state.value.isQuickWorkout) {
                        com.emanuel5014.trainable.ui.screens.routines.RoutineFromWorkoutRequests.quickWorkoutFinished(id)
                    }
                    advanceProgramWeek()
                    stopRestTimer()
                    stopWarmupTimer()
                    // The live card goes now: the screen closes right after, and its redraw (debounced) may never run
                    liveCardClosed = true
                    publishLiveCard(null)
                    cardioTimerJob?.cancel()
                    cardioTimerJob = null
                    clearCardioTimerInSession()
                    setTimerJob?.cancel()
                    setTimerJob = null
                    clearSetTimerInSession()
                    _state.update { it.copy(
                        isFinished = true, 
                        isFinishing = false, 
                        cardioTimerRunning = false, 
                        cardioTimerPaused = false, 
                        cardioTimerSeconds = 0, 
                        cardioTimerStartedAt = null, 
                        cardioTimerBaseSeconds = 0,
                        setTimerRunning = false,
                        setTimerPaused = false,
                        setTimerSeconds = 0,
                        setTimerStartedAt = null,
                        setTimerBaseSeconds = 0,
                        emomRun = null
                    ) }
                    _navigationEvent.emit(WorkoutNavEvent.NavigateBack)
                } ?: run {
                    _state.update { it.copy(isFinishing = false) }
                    _navigationEvent.emit(WorkoutNavEvent.NavigateBack)
                }
            } catch (e: Exception) {
                _state.update { it.copy(isFinishing = false) }
            }
        }
    }

    /**
     * Moves a periodized plan to the week after the one just trained. An earlier week picked in the routine (a week
     * repeated) never moves the program back: the current week stays where it was.
     */
    private suspend fun advanceProgramWeek() {
        val state = _state.value
        val week = state.programWeek ?: return
        val planId = state.planId ?: return
        if (!state.autoAdvanceWeek || state.weeksCount <= 1) return
        val current = workoutRepository.getPlanCurrentWeek(planId)
        if (current != null && week < current) return
        if (week < state.weeksCount) {
            workoutRepository.setPlanCurrentWeek(planId, week + 1)
        } else {
            _navigationEvent.emit(WorkoutNavEvent.ProgramCompleted)
        }
    }

    /**
     * "Set done" on the finished-rest card: ticks the announced set only if it is still exactly [shown], the set the
     * card showed, in whatever exercise it is (the screen may be on another one). A rest that ran out while the app
     * slept is closed first. Anything else logs nothing and redraws the card with what is true now.
     */
    fun logAnnouncedSet(shown: NextSetKey?) {
        val end = _state.value.restTimerEndTime
        if (end != null) {
            if (end > nowMillis()) return
            handleTimerFinished()
        }
        val target = shown?.let { key -> targetOf { it == key } }
        if (target != null && target.setIndex >= 0) {
            tickFromCard(target)
        } else if (_state.value.timerNotificationsEnabled && workoutTimers.hasNotificationPermission()) {
            publishRestFinished()
        }
    }

    /** "+s" on the rest card: more time on a running rest, or a new rest of that length once it is over. */
    fun extendRest() {
        // A rest that ran out while the app slept is closed first, so "+s" gives the whole extra rest
        _state.value.restTimerEndTime?.let { end -> if (end <= nowMillis()) handleTimerFinished(advance = false) }
        if (_state.value.restTimerEndTime != null) {
            adjustRestTime(_state.value.timerAddSeconds)
        } else {
            startRestTimer(_state.value.timerAddSeconds, buildNextSetLabel())
        }
    }

    /**
     * Redraws the running rest's card when the set that comes next is no longer the one it shows (a superset moved
     * to the partner, a set ticked out of order). iOS gets no per-second redraw, and its "Set done" carries what the
     * card shows.
     */
    private fun republishRestCard() {
        val state = _state.value
        val end = state.restTimerEndTime ?: return
        val remaining = ((end - nowMillis()) / 1000).toInt()
        if (remaining <= 0 || !state.timerNotificationsEnabled || !workoutTimers.hasNotificationPermission()) return
        val sessionId = state.sessionId ?: return
        val info = buildNextSetLabel()
        if (info?.key == announcedNextSetKey) return
        announcedNextSetKey = info?.key
        workoutTimers.startOrUpdateTimerNotification(
            remaining, sessionId,
            info?.exerciseName, info?.setNumber, info?.weight, info?.reps, info?.previousReps, info?.weightUnit,
            totalSeconds = state.totalRestSeconds,
            nextSetRepsLabel = info?.repsLabel,
            nextSetDetail = info?.detail,
            nextSetText = info?.text,
            nextSetKey = info?.key
        )
    }

    /** The set the card last announced, so a button press can only log that one. */
    private var announcedNextSetKey: NextSetKey? = null

    private fun publishRestFinished() {
        val next = restNextSet()
        announcedNextSetKey = next?.key
        workoutTimers.showRestFinished(next)
    }

    private fun startRestTimer(
        seconds: Int,
        exerciseName: String? = null,
        nextSetNumber: Int? = null,
        nextSetWeight: Float? = null,
        nextSetReps: Int? = null,
        previousReps: Int? = null,
        weightUnit: String? = null,
        nextSetRepsLabel: String? = null,
        nextSetDetail: String? = null,
        nextSetText: String? = null,
        nextSetKey: NextSetKey? = null
    ) {
        if (seconds <= 0) return
        stopRestTimer()
        inRest = true
        // One countdown at a time: the rest takes the place of a warmup, running or with its "finished" notice
        if (_state.value.warmupTimerEndTime != null) skipWarmupTimer() else workoutTimers.cancelWarmupTimer()
        val endTime = nowMillis() + (seconds * 1000L)
        _state.update { it.copy(remainingRestSeconds = seconds, totalRestSeconds = seconds, restTimerEndTime = endTime) }
        if (_state.value.timerNotificationsEnabled && workoutTimers.hasNotificationPermission()) {
            _state.value.sessionId?.let { sessionId ->
                announcedNextSetKey = nextSetKey
                workoutTimers.startOrUpdateTimerNotification(
                    seconds, sessionId, exerciseName, nextSetNumber, nextSetWeight, nextSetReps, previousReps, weightUnit,
                    totalSeconds = seconds,
                    nextSetRepsLabel = nextSetRepsLabel,
                    nextSetDetail = nextSetDetail,
                    nextSetText = nextSetText,
                    nextSetKey = nextSetKey
                )
            }
        }
        saveTimerToSession(endTime, seconds)
        startTimerJob()
    }

    /** "Starting reps: last workout": the sets opened at last time's reps, so that is what the rest announces. */
    private var repsFromLastWorkout = true

    /**
     * The reps the rest notification, the dashboard and "Set done" announce for [set]: the plan's, or the set's own
     * when the sets started from the last workout (the plan's would contradict the screen and hide "Set done").
     */
    private fun announcedRepsFor(exState: WorkoutExerciseState, set: WorkoutSetState): Int =
        if (repsFromLastWorkout && !exState.isAdvanced) set.reps
        else getPlannedRepsForSet(exState, set.setNumber) ?: set.reps

    private fun getPlannedRepsForSet(exState: WorkoutExerciseState?, setNumber: Int): Int? {
        if (exState?.isAdvanced == true) {
            val set = exState.sets.firstOrNull { it.setNumber == setNumber }
            return set?.prescription?.targetReps ?: set?.reps
        }
        // A swapped-in exercise only keeps the plan exercise it replaced for the record: its reps are its own sets'
        if (exState?.swappedExerciseId != null) return null
        val plan = exState?.planDetails ?: return null
        val repsList = parseReps(plan.repsTarget, plan.serieTarget)
        return repsList.getOrElse(setNumber - 1) { repsList.lastOrNull() }
    }

    /**
     * The set the finished-rest "Set done" button may log, or null wherever the button must not appear:
     * the switch is off, the set is not a plain weight × reps one, the card would show reps other than the ones
     * that get logged, or it is the last set left of the workout (logged in the app, with its RPE and notes).
     * [ticked] is a set being completed right now, which [state] may still hold as incomplete.
     */
    private fun nextSetKeyOf(exState: WorkoutExerciseState, set: WorkoutSetState, announcedReps: Int,
        repsLabel: String?, timedText: String?, state: WorkoutState, ticked: WorkoutSetState? = null): NextSetKey? {
        if (!state.timerShowNextSetButton) return null
        if (set.isCompleted || exState.isCardio || exState.isTimed || set.isEmom) return null
        if (repsLabel != null || timedText != null) return null
        if (state.miniSet != null) return null
        if (announcedReps != set.reps) return null
        val remaining = state.exercises.sumOf { ex -> ex.sets.count { !it.isCompleted && it !== ticked } }
        if (remaining < 2) return null
        return NextSetKey(exState.exercise.id, set.setNumber, set.weight, set.reps)
    }

    /**
     * The dashboard's copy of where this workout stands (see [LiveWorkoutSnapshot]); null while it loads. Its
     * [LiveWorkoutSnapshot.writtenAt] is left at 0 so that only real changes are written.
     */
    private fun liveSnapshotOf(state: WorkoutState): LiveWorkoutSnapshot? {
        val sessionId = state.sessionId ?: return null
        if (state.isLoading || state.isFinished || state.exercises.isEmpty()) return null
        val exercises = state.exercises.map { ex ->
            val name = ExerciseTranslations.translate(ex.exercise.nome, _languageCode.value)
            val detail = nextSetInfoOf(ex)?.let { info ->
                info.text ?: (WeightUnitConverter.formatWithUnit(WeightUnitConverter.convertDisplay(info.weight, info.weightUnit), info.weightUnit) +
                    " × " + (info.repsLabel ?: info.reps.toString()))
            }
            if (ex.isCardio) LiveExercise(
                name, ex.cardioSets.count { it.isCompleted }, ex.cardioSets.size.coerceAtLeast(1), detail,
                exerciseId = ex.exercise.id, supersetId = ex.supersetId, isCardio = true,
                sets = ex.cardioSets.map { s ->
                    LiveSet(
                        seconds = if (s.isCompleted) s.elapsedSeconds else ex.cardioDurataTargetSeconds ?: s.elapsedSeconds,
                        km = if (s.isCompleted) s.distanceKm else ex.cardioDistanzaTargetKm ?: s.distanceKm,
                        rpe = s.rpe, done = s.isCompleted
                    )
                }
            )
            else LiveExercise(
                name, ex.sets.count { it.isCompleted }, ex.sets.size, detail,
                exerciseId = ex.exercise.id, supersetId = ex.supersetId,
                sets = ex.sets.map { s ->
                    LiveSet(
                        weightKg = s.weight, reps = s.reps,
                        repsRange = s.repsRange?.text?.takeIf { !s.isCompleted },
                        seconds = s.timeSeconds, rpe = s.rpe, done = s.isCompleted, warmup = s.isWarmup
                    )
                }
            )
        }
        val target = nextSetTarget() ?: nextSetLeft()
        val next = target?.let { t ->
            val info = t.info
            val ex = state.exercises.getOrNull(t.exerciseIndex)
            val set = ex?.sets?.getOrNull(t.setIndex)
            val kind = when {
                ex?.isCardio == true -> SetKind.CARDIO
                set?.isEmom == true -> SetKind.EMOM
                ex?.isTimed == true -> SetKind.TIMED
                else -> SetKind.STRENGTH
            }
            // The run the EMOM set belongs to: the one on the clock, else the one it would start
            val emomStart = if (kind == SetKind.EMOM && ex != null) {
                state.emomRun?.takeIf { it.exerciseIndex == t.exerciseIndex }?.startSetIndex ?: ex.emomStartIndex ?: t.setIndex
            } else null
            val emomRounds = if (emomStart != null && ex != null) {
                state.emomRun?.takeIf { it.exerciseIndex == t.exerciseIndex }?.roundCount
                    ?: EmomClock.runLength(ex.sets.map { it.isEmom }, emomStart)
            } else null
            LiveNextSet(
                exerciseIndex = t.exerciseIndex,
                exerciseName = info.exerciseName,
                setNumber = info.setNumber,
                setsInExercise = exercises.getOrNull(t.exerciseIndex)?.total ?: info.setNumber,
                weight = info.weight,
                reps = info.reps,
                weightUnit = info.weightUnit,
                previousReps = info.previousReps,
                repsLabel = info.repsLabel,
                detail = info.detail,
                text = info.text,
                keyToken = info.key?.token(),
                kind = kind,
                targetSeconds = when (kind) {
                    SetKind.CARDIO -> ex?.cardioDurataTargetSeconds
                    SetKind.TIMED -> set?.timeSeconds ?: ex?.timeTargetSeconds
                    else -> null
                },
                targetKm = ex?.cardioDistanzaTargetKm?.takeIf { kind == SetKind.CARDIO },
                emomRound = emomStart?.let { t.setIndex - it + 1 },
                emomRounds = emomRounds
            )
        }
        return LiveWorkoutSnapshot(
            sessionId = sessionId,
            currentIndex = state.currentExerciseIndex,
            exercises = exercises,
            next = next,
            allDone = exercises.all { it.done >= it.total },
            cardioOnly = state.exercises.isNotEmpty() && state.exercises.all { it.isCardio },
            writtenAt = 0L
        )
    }

    /** Set once the session is gone: nothing may draw its live card again. */
    private var liveCardClosed = false

    /** The live card last sent, so a press on its "Set done" can only log the set it showed. */
    private var publishedLiveCard: WorkoutLiveCard? = null

    private fun publishLiveCard(card: WorkoutLiveCard?) {
        val shown = publishedLiveCard
        publishedLiveCard = card
        if (card != null) workoutTimers.showLiveCard(card)
        else if (shown != null) workoutTimers.endLiveCard(shown.sessionId)
    }

    /**
     * "Set done" on the live card during the set: ticks the set the card showed if it is still the one to do, as the tick
     * in the workout would. During a rest the card has no such button; anything else redraws the card with what is true.
     */
    fun logLiveCardSet() {
        val shown = publishedLiveCard ?: return
        if (_state.value.restTimerEndTime != null) return workoutTimers.showLiveCard(shown)
        val token = shown.setDoneToken
        val target = token?.let { targetOf { key -> key.token() == it } }
        if (target != null && target.setIndex >= 0) {
            tickFromCard(target)
        } else {
            workoutTimers.showLiveCard(shown)
        }
    }

    /**
     * What the live card shows of [state]: the set to do (the one the rest card announces) with the bar of its exercise,
     * of the whole block in a superset, or the bar of the exercises once every set is done. The timers are added by the
     * platform. [setDoneOnCard]: the "Set done during the set too" setting. Null when there is no workout to show.
     */
    private fun liveCardOf(state: WorkoutState, setDoneOnCard: Boolean): WorkoutLiveCard? {
        val sessionId = state.sessionId ?: return null
        if (state.isLoading || state.isFinished || state.exercises.isEmpty()) return null
        val startedAt = state.sessionStartTime ?: return null
        val language = _languageCode.value
        val nameOf = { ex: WorkoutExerciseState -> ExerciseTranslations.translate(ex.exercise.nome, language) }
        val doneOf = { ex: WorkoutExerciseState -> if (ex.isCardio) ex.cardioSets.count { it.isCompleted } else ex.sets.count { it.isCompleted } }
        val totalOf = { ex: WorkoutExerciseState -> if (ex.isCardio) ex.cardioSets.size.coerceAtLeast(1) else ex.sets.size }
        val title = state.title
        val base = WorkoutLiveCard(
            sessionId = sessionId,
            workoutName = (title as? WorkoutTitle.Named)?.name,
            cardioOnly = title is WorkoutTitle.Cardio,
            startedAtMillis = startedAt,
            exerciseCount = state.exercises.size,
            doneSets = state.exercises.sumOf { doneOf(it) },
            doneExercises = state.exercises.count { totalOf(it) > 0 && doneOf(it) >= totalOf(it) }
        )
        if (state.exercises.all { doneOf(it) >= totalOf(it) }) {
            val unit = state.weightUnit
            val volumeKg = state.exercises.filter { !it.isCardio }.sumOf { ex ->
                ex.sets.filter { it.isCompleted && !it.isWarmup }.sumOf { (it.weight * it.reps).toDouble() }
            }.toFloat()
            return base.copy(
                allDone = true,
                segments = List(state.exercises.size) { LiveSegment.DONE },
                volume = volumeKg.takeIf { it > 0f }?.let { WeightUnitConverter.formatWithUnit(WeightUnitConverter.convertDisplay(it, unit), unit) }
            )
        }
        // During the pause of a mini-set nothing is announced: the card keeps the exercise on screen
        val target = nextSetTarget()
        val index = target?.exerciseIndex ?: state.currentExerciseIndex
        val ex = state.exercises.getOrNull(index) ?: return base
        val info = target?.info
        val currentSet = when {
            target == null -> -1
            ex.isCardio -> ex.cardioSets.indexOfFirst { !it.isCompleted }
            else -> target.setIndex
        }
        val set = ex.sets.getOrNull(currentSet)
        val kind = when {
            ex.isCardio -> LiveSetKind.CARDIO
            set?.isEmom == true -> LiveSetKind.EMOM
            ex.isTimed -> LiveSetKind.TIMED
            else -> LiveSetKind.STRENGTH
        }
        val block = ex.supersetId?.let { id -> state.exercises.indices.filter { state.exercises[it].supersetId == id } }
            ?.takeIf { it.size > 1 }
        val segmentOf = { exIndex: Int, setIndex: Int ->
            val e = state.exercises[exIndex]
            val done = if (e.isCardio) e.cardioSets.getOrNull(setIndex)?.isCompleted == true else e.sets.getOrNull(setIndex)?.isCompleted == true
            when {
                done -> LiveSegment.DONE
                exIndex == index && setIndex == currentSet -> LiveSegment.CURRENT
                else -> LiveSegment.TODO
            }
        }
        val segments = if (block != null) {
            // A superset is done one set of each exercise at a time: the bar follows that order
            val rounds = block.maxOf { totalOf(state.exercises[it]) }
            (0 until rounds).flatMap { round -> block.filter { round < totalOf(state.exercises[it]) }.map { segmentOf(it, round) } }
        } else {
            List(totalOf(ex)) { segmentOf(index, it) }
        }
        val value = info?.let {
            it.text ?: (WeightUnitConverter.formatWithUnit(WeightUnitConverter.convertDisplay(it.weight, it.weightUnit), it.weightUnit) +
                " × " + (it.repsLabel ?: it.reps.toString()))
        }
        // A timed or cardio set on its clock, paused time taken out; its goal (if any) is when the clock ends
        val clockStart = when {
            ex.isCardio && state.cardioTimerRunning -> state.cardioTimerStartedAt?.let { it - state.cardioTimerBaseSeconds * 1000L }
            !ex.isCardio && state.setTimerRunning -> state.setTimerStartedAt?.let { it - state.setTimerBaseSeconds * 1000L }
            else -> null
        }
        val clockGoal = when {
            clockStart == null -> null
            ex.isCardio -> ex.cardioDurataTargetSeconds
            else -> set?.timeSeconds ?: ex.timeTargetSeconds
        }
        return base.copy(
            exerciseName = nameOf(ex),
            exerciseNumber = index + 1,
            setNumber = info?.setNumber,
            setsInExercise = totalOf(ex),
            value = value,
            previousReps = info?.previousReps?.takeIf { it != info.reps && info.repsLabel == null && info.text == null },
            detail = info?.detail,
            nextExerciseName = state.exercises.getOrNull((block?.last() ?: index) + 1)?.let(nameOf),
            startsExercise = currentSet == 0 && doneOf(ex) == 0,
            inSuperset = block != null,
            kind = kind,
            segments = segments,
            setDoneToken = info?.key?.token()?.takeIf { setDoneOnCard },
            clockStartedAtMillis = clockStart,
            clockEndsAtMillis = clockGoal?.takeIf { it > 0 }?.let { clockStart!! + it * 1000L }
        )
    }

    /**
     * "Set done" pressed on a card. The card may announce the first set of the exercise after the one on screen:
     * the workout then moves to that exercise first, so the screen is where the lifter is and not one exercise behind.
     */
    private fun tickFromCard(target: NextSetTarget) {
        if (target.exerciseIndex != _state.value.currentExerciseIndex) goToExercise(target.exerciseIndex)
        toggleSetComplete(target.exerciseIndex, target.setIndex)
    }

    /** Where the announced next set lives, so a button on the card can tick exactly that set. */
    private data class NextSetTarget(val exerciseIndex: Int, val setIndex: Int, val info: NextSetInfo)

    /** The set [buildNextSetLabel] announces, with its place in the workout; null during a mini-set pause. */
    private fun nextSetTarget(): NextSetTarget? {
        val state = _state.value
        if (state.miniSet?.takeIf { !it.awaitingReps } != null) return null
        val lifter = lifterExerciseIndex()
        for (index in listOf(lifter, lifter + 1)) {
            val exState = state.exercises.getOrNull(index) ?: continue
            val info = nextSetInfoOf(exState) ?: continue
            return NextSetTarget(index, exState.sets.indexOfFirst { !it.isCompleted }, info)
        }
        return null
    }

    /**
     * The first set left after the exercise of the lifter, then before it: what the pill of the workout shows when the
     * screen was closed on an exercise already done, with the one after it done too. Null during a mini-set pause.
     */
    private fun nextSetLeft(): NextSetTarget? {
        val state = _state.value
        if (state.miniSet?.takeIf { !it.awaitingReps } != null) return null
        val lifter = lifterExerciseIndex()
        val (before, after) = state.exercises.indices.partition { it < lifter }
        return (after + before).firstNotNullOfOrNull { index ->
            val exState = state.exercises[index]
            nextSetInfoOf(exState)?.let { NextSetTarget(index, exState.sets.indexOfFirst { set -> !set.isCompleted }, it) }
        }
    }

    /**
     * The set to do (the first one left of its exercise) whose key [matches] the one a card showed, wherever it is in
     * the workout, the exercise of the lifter first; null during a mini-set pause or when no such set is left.
     */
    private fun targetOf(matches: (NextSetKey) -> Boolean): NextSetTarget? {
        val state = _state.value
        if (state.miniSet?.takeIf { !it.awaitingReps } != null) return null
        val lifter = lifterExerciseIndex()
        for (index in listOf(lifter) + state.exercises.indices.filter { it != lifter }) {
            val exState = state.exercises.getOrNull(index) ?: continue
            val info = nextSetInfoOf(exState) ?: continue
            if (info.key?.let(matches) == true) return NextSetTarget(index, exState.sets.indexOfFirst { !it.isCompleted }, info)
        }
        return null
    }

    /**
     * The exercise the lifter is on when, during a rest, the screen went to look at another one (index, exercise id);
     * null when the screen is where the lifter is. The cards keep announcing the set of this exercise, so a look at
     * what comes next never turns "Set done" into a set of the next exercise.
     */
    private var restFocus: Pair<Int, Int>? = null

    /**
     * A rest was started by the last set ticked and not skipped: running, or over with its card still announcing the
     * next set. Moving the screen then is a look around, not a choice of exercise.
     */
    private var inRest = false

    /** The exercise the cards announce from: the one of [restFocus], or the one on screen. */
    private fun lifterExerciseIndex(): Int {
        val state = _state.value
        val (index, exerciseId) = restFocus ?: return state.currentExerciseIndex
        if (state.exercises.getOrNull(index)?.exercise?.id == exerciseId) return index
        // Exercises added, removed or moved since: the same exercise elsewhere, or the screen if it is gone
        return state.exercises.indexOfFirst { it.exercise.id == exerciseId }.takeIf { it >= 0 } ?: state.currentExerciseIndex
    }

    /**
     * The screen goes from exercise [from] to [to] by the lifter's hand. During a rest that is a look around: the
     * exercise left stays the lifter's ([restFocus]) until a set is ticked or the screen comes back to it.
     */
    private fun noteBrowsing(from: Int, to: Int) {
        if (from == to) return
        putCardioTimerAway(from, to)
        val state = _state.value
        if (restFocus != null) {
            if (to == lifterExerciseIndex()) restFocus = null
        } else if (inRest || state.restTimerEndTime != null) {
            state.exercises.getOrNull(from)?.let { restFocus = from to it.exercise.id }
        }
    }

    /** The log of the cardio set whose timer goes on while the lifter looks at another exercise. */
    private var cardioTimerLogId: Int? = null

    /**
     * There is one cardio timer. It goes on while the lifter looks at a strength exercise; on another cardio exercise
     * it would count for that one, so the time it has is left on its own set, which starts again from there.
     */
    private fun putCardioTimerAway(from: Int, to: Int) {
        val state = _state.value
        if (!state.cardioTimerRunning && !state.cardioTimerPaused) return
        state.exercises.getOrNull(from)?.takeIf { it.isCardio }?.let { cardioTimerLogId = it.cardioLogId }
        val logId = cardioTimerLogId ?: return
        val target = state.exercises.getOrNull(to)?.takeIf { it.isCardio } ?: return
        if (target.cardioLogId == logId) return
        val elapsed = state.cardioTimerStartedAt?.takeIf { state.cardioTimerRunning }
            ?.let { state.cardioTimerBaseSeconds + ((nowMillis() - it) / 1000).toInt().coerceAtLeast(0) } ?: state.cardioTimerSeconds
        cardioTimerJob?.cancel()
        cardioTimerJob = null
        cardioTimerLogId = null
        _state.update { s ->
            s.copy(
                exercises = s.exercises.map { ex -> if (ex.cardioLogId == logId) ex.withActiveCardioSet { it.copy(elapsedSeconds = elapsed) } else ex },
                cardioTimerRunning = false, cardioTimerPaused = false, cardioTimerSeconds = 0, cardioTimerStartedAt = null, cardioTimerBaseSeconds = 0
            )
        }
        clearCardioTimerInSession()
        state.exercises.firstNotNullOfOrNull { ex -> ex.cardioSets.firstOrNull { it.id == logId } }?.let { set ->
            modelScope.launch { writingRows { workoutRepository.updateCardioSetValues(logId, elapsed, set.distanceKm, set.note, set.rpe) } }
        }
    }

    /** What the finished-rest card announces, with the key of its "Set done" button. */
    private fun restNextSet(): RestNextSet? {
        val info = buildNextSetLabel() ?: return null
        return RestNextSet(info.exerciseName, info.setNumber, info.weight, info.reps, info.previousReps,
            info.weightUnit, info.repsLabel, info.detail, info.text, info.key)
    }

    /** What the rest notification announces for [exState]: its next set to do (a cardio one included), null when none is left. */
    private fun nextSetInfoOf(exState: WorkoutExerciseState): NextSetInfo? {
        val name = ExerciseTranslations.translate(exState.exercise.nome, _languageCode.value)
        val unit = _state.value.weightUnit
        if (exState.isCardio) {
            val set = exState.activeCardioSet ?: return null
            return NextSetInfo(exerciseName = name, setNumber = set.setNumber, weight = 0f, reps = 0, weightUnit = unit, text = cardioTargetText(exState))
        }
        val nextSet = exState.sets.firstOrNull { !it.isCompleted } ?: return null
        val plannedReps = announcedRepsFor(exState, nextSet)
        val repsLabel = repsLabelFor(nextSet)
        val timedText = timedSetText(exState, nextSet)
        return NextSetInfo(
            exerciseName = name,
            setNumber = nextSet.setNumber,
            weight = nextSet.weight,
            reps = plannedReps,
            weightUnit = unit,
            previousReps = nextSet.previousReps,
            repsLabel = repsLabel,
            detail = prescriptionDetail(nextSet),
            text = timedText,
            key = nextSetKeyOf(exState, nextSet, plannedReps, repsLabel, timedText, _state.value)
        )
    }

    /** The next set of the exercise on screen or, once it is all done, the first one of the exercise after it. */
    private fun buildNextSetLabel(): NextSetInfo? {
        val state = _state.value
        // During the pause of a mini-set, what comes next is the mini-set
        state.miniSet?.takeIf { !it.awaitingReps }?.let { run -> return miniSetInfo(run) }
        val lifter = lifterExerciseIndex()
        val currentEx = state.exercises.getOrNull(lifter) ?: return null
        return nextSetInfoOf(currentEx) ?: state.exercises.getOrNull(lifter + 1)?.let { nextSetInfoOf(it) }
    }

    /** A cardio set as the rest notification announces it: its targets ("5 min · 1.5 km"). */
    private fun cardioTargetText(exState: WorkoutExerciseState): String {
        val words = workoutText()
        val parts = listOfNotNull(
            exState.cardioDurataTargetSeconds?.takeIf { it >= 60 }?.let { words.cardioMinutes(it / 60) },
            exState.cardioDistanzaTargetKm?.takeIf { it > 0f }?.let { km ->
                val unit = _state.value.distanceUnit
                if (DistanceUnitConverter.isMiles(unit)) DistanceUnitConverter.format(km, unit) else words.cardioDistance(km.toString())
            }
        )
        return parts.joinToString(" · ").ifEmpty { words.cardioFreeForm }
    }

    private fun startRestTimer(seconds: Int, info: NextSetInfo?) {
        if (info == null) return startRestTimer(seconds)
        startRestTimer(
            seconds, info.exerciseName, info.setNumber, info.weight, info.reps, info.previousReps, info.weightUnit,
            nextSetRepsLabel = info.repsLabel,
            nextSetDetail = info.detail,
            nextSetText = info.text,
            nextSetKey = info.key
        )
    }

    /** A timed set as the rest notification writes it: "45s · 20 reps", "20 kg × 45s"; null for weight × reps sets. */
    private fun timedSetText(exState: WorkoutExerciseState?, set: WorkoutSetState?): String? {
        if (exState == null || set == null || !exState.isTimed) return null
        val seconds = set.timeSeconds ?: exState.timeTargetSeconds ?: 45
        if (exState.isTimeAndReps) return workoutText().timeReps(seconds, set.reps)
        val unit = _state.value.weightUnit
        return WeightUnitConverter.formatWithUnit(WeightUnitConverter.convertDisplay(set.weight, unit), unit) + " × ${seconds}s"
    }

    private fun resumeRestTimer(endTime: Long) {
        stopRestTimer()
        val remaining = ((endTime - nowMillis()) / 1000).toInt().coerceAtLeast(0)
        val totalSeconds = _state.value.totalRestSeconds
        _state.update { it.copy(remainingRestSeconds = remaining, restTimerEndTime = endTime) }
        if (remaining > 0) {
            if (_state.value.timerNotificationsEnabled && workoutTimers.hasNotificationPermission()) {
                _state.value.sessionId?.let { sessionId ->
                    val info = buildNextSetLabel()
                    announcedNextSetKey = info?.key
                    workoutTimers.startOrUpdateTimerNotification(
                        remaining, sessionId,
                        info?.exerciseName, info?.setNumber, info?.weight, info?.reps, info?.previousReps, info?.weightUnit,
                        totalSeconds = totalSeconds,
                        nextSetRepsLabel = info?.repsLabel,
                        nextSetDetail = info?.detail,
                        nextSetText = info?.text,
                        nextSetKey = info?.key
                    )
                }
            }
            startTimerJob()
        } else {
            clearTimerInSession()
        }
    }

    /** The rest is over. [advance] lets an auto-advance chain start the next set (not when "+s" gives more rest). */
    private fun handleTimerFinished(advance: Boolean = true) {
        val end = _state.value.restTimerEndTime
        if (end != null) {
            endMiniSetPause()
            _state.update { it.copy(remainingRestSeconds = 0, restTimerEndTime = null) }
            workoutTimers.cancelFinishAlarm()
            if (_state.value.timerNotificationsEnabled && workoutTimers.hasNotificationPermission()) {
                publishRestFinished()
            }
            clearTimerInSession()
            timerJob?.cancel()
            timerJob = null
            // Late when the app slept through the end of the rest: the next set keeps time with the clock
            if (advance && _state.value.autoAdvanceChain) startAutoAdvanceSet(lateMillis = nowMillis() - end)
        }
    }

    private fun startTimerJob() {
        timerJob = modelScope.launch {
            while (true) {
                delay(100L)
                val end = _state.value.restTimerEndTime ?: break
                val remaining = ((end - nowMillis()) / 1000).toInt().coerceAtLeast(0)
                
                if (remaining == 0) {
                    handleTimerFinished()
                    break
                }
                
                if (remaining != _state.value.remainingRestSeconds) {
                    _state.update { it.copy(remainingRestSeconds = remaining) }
                    // An auto-advance chain counts the lifter in: the next set starts when the rest ends
                    if (remaining <= AutoAdvance.LEAD_IN_SECONDS && _state.value.autoAdvanceChain && autoAdvanceTarget() != null) {
                        emomCue(EmomCue.TICK)
                    }
                    if (workoutTimers.isLiveNotificationSupported() && _state.value.timerNotificationsEnabled && workoutTimers.hasNotificationPermission()) {
                        _state.value.sessionId?.let { sessionId ->
                            val info = buildNextSetLabel()
                            announcedNextSetKey = info?.key
                            workoutTimers.startOrUpdateTimerNotification(
                                remainingSeconds = remaining,
                                sessionId = sessionId,
                                exerciseName = info?.exerciseName,
                                nextSetNumber = info?.setNumber,
                                nextSetWeight = info?.weight,
                                nextSetReps = info?.reps,
                                previousReps = info?.previousReps,
                                weightUnit = info?.weightUnit,
                                totalSeconds = _state.value.totalRestSeconds,
                                scheduleAlarm = false,
                                nextSetRepsLabel = info?.repsLabel,
                                nextSetDetail = info?.detail,
                                nextSetText = info?.text,
                                nextSetKey = info?.key
                            )
                        }
                    }
                }
            }
        }
    }

    private fun saveTimerToSession(endTime: Long?, totalSeconds: Int?) {
        modelScope.launch {
            _state.value.sessionId?.let { sessionId ->
                workoutRepository.updateRestTimer(sessionId, endTime, totalSeconds)
            }
        }
    }

    private fun clearTimerInSession() {
        saveTimerToSession(null, null)
    }

    /** Moves the rest countdown by [seconds] (negative takes time off); taking off all that is left ends it. */
    fun adjustRestTime(seconds: Int) {
        val currentEnd = _state.value.restTimerEndTime
        if (currentEnd != null) {
            val newEnd = currentEnd + (seconds * 1000L)
            val newRemaining = ((newEnd - nowMillis()) / 1000).toInt().coerceAtLeast(0)
            if (seconds < 0 && newRemaining <= 0) {
                skipRestTimer()
                return
            }
            val newTotal = (_state.value.totalRestSeconds + seconds).coerceAtLeast(newRemaining)
            _state.update { it.copy(restTimerEndTime = newEnd, remainingRestSeconds = newRemaining, totalRestSeconds = newTotal) }
            if (_state.value.timerNotificationsEnabled && workoutTimers.hasNotificationPermission()) {
                _state.value.sessionId?.let { sessionId ->
                    val info = buildNextSetLabel()
                    announcedNextSetKey = info?.key
                    workoutTimers.startOrUpdateTimerNotification(
                        newRemaining, sessionId,
                        info?.exerciseName, info?.setNumber, info?.weight, info?.reps, info?.previousReps, info?.weightUnit,
                        totalSeconds = newTotal,
                        nextSetRepsLabel = info?.repsLabel,
                        nextSetDetail = info?.detail,
                        nextSetText = info?.text,
                        nextSetKey = info?.key
                    )
                }
            }
            saveTimerToSession(newEnd, newTotal)
        }
    }

    fun skipRestTimer() {
        // Every way to skip a rest is the lifter's: an auto-advance chain stops there
        stopAutoAdvance()
        endMiniSetPause()
        stopRestTimer()
        clearTimerInSession()
    }

    // ---- Mini-sets, assisted and partial reps, technique as done ----

    /**
     * The reps a set is meant to reach, when it has a goal a mini-set can make up for: an advanced set with fixed
     * reps, the bottom of a range, the reps of the plan. AMRAP and total-reps sets, EMOM rounds, timed sets and cardio
     * have none.
     */
    private fun miniSetTargetOf(ex: WorkoutExerciseState, set: WorkoutSetState): Int? {
        if (ex.isCardio || ex.isTimed || set.isEmom) return null
        val p = set.prescription
        if (p != null) return p.targetReps.takeIf { p.repMode == RepMode.FIXED }
        set.repsRange?.let { return it.min }
        return getPlannedRepsForSet(ex, set.setNumber)
    }

    /** Starts the short pause of a mini-set on the done set at [setIndex]; its reps are asked for when the pause ends. */
    fun startMiniSet(exerciseIndex: Int, setIndex: Int) {
        val ex = _state.value.exercises.getOrNull(exerciseIndex) ?: return
        val set = ex.sets.getOrNull(setIndex)?.takeIf { it.isCompleted && !ex.isTimed && !ex.isCardio } ?: return
        val missing = SetPerformance.missingReps(miniSetTargetOf(ex, set), set.reps)
        val run = MiniSetRun(exerciseIndex, setIndex, missing, nowMillis())
        startRestTimer(SetPerformance.DEFAULT_PAUSE_SECONDS, miniSetInfo(run))
        _state.update { it.copy(miniSetOffer = null, miniSet = run) }
        saveMiniSet(run)
    }

    private fun saveMiniSet(run: MiniSetRun?) {
        val sessionId = _state.value.sessionId
        val setId = run?.let { _state.value.exercises.getOrNull(it.exerciseIndex)?.sets?.getOrNull(it.setIndex)?.id }
        if (run == null || sessionId == null || setId == null) {
            miniSetStore.clear()
            return
        }
        miniSetStore.save(
            PersistedMiniSet(sessionId, setId, run.missing, run.pauseStartedAt,
                _state.value.restTimerEndTime ?: 0L, run.pauseSeconds ?: -1)
        )
    }

    /** Brings back the mini-set the workout was in when it was left: still pausing, or asking for its reps. */
    private fun restoreMiniSet() {
        val state = _state.value
        val sessionId = state.sessionId ?: return
        if (miniSetStore.sessionId() != sessionId) return
        val setId = miniSetStore.setId()
        val exerciseIndex = state.exercises.indexOfFirst { ex -> ex.sets.any { it.id == setId } }
        val setIndex = state.exercises.getOrNull(exerciseIndex)?.sets?.indexOfFirst { it.id == setId } ?: -1
        if (exerciseIndex < 0 || setIndex < 0) {
            saveMiniSet(null)
            return
        }
        val startedAt = miniSetStore.startedAt(nowMillis())
        val savedPause = miniSetStore.pauseSeconds().takeIf { it >= 0 }
        // The pause ran out while the app was closed: it lasted what it was set to
        val pause = savedPause ?: if (state.remainingRestSeconds <= 0) {
            val endsAt = miniSetStore.endsAt().takeIf { it > startedAt } ?: nowMillis()
            ((endsAt - startedAt) / 1000).toInt()
        } else null
        _state.update {
            it.copy(miniSet = MiniSetRun(exerciseIndex, setIndex, miniSetStore.missing(), startedAt, pause), miniSetOffer = null)
        }
    }

    /** The rest notification during the pause of a mini-set: "Next: Bench - set 3: mini-set". */
    private fun miniSetInfo(run: MiniSetRun): NextSetInfo? {
        val ex = _state.value.exercises.getOrNull(run.exerciseIndex) ?: return null
        val set = ex.sets.getOrNull(run.setIndex) ?: return null
        return NextSetInfo(
            exerciseName = ExerciseTranslations.translate(ex.exercise.nome, _languageCode.value),
            setNumber = set.setNumber,
            weight = set.weight,
            reps = run.missing,
            weightUnit = _state.value.weightUnit,
            text = workoutText().miniSetNotification
        )
    }

    private fun endMiniSetPause() {
        val run = _state.value.miniSet ?: return
        if (run.awaitingReps) return
        val seconds = ((nowMillis() - run.pauseStartedAt) / 1000).toInt().coerceAtLeast(0)
        _state.update { it.copy(miniSet = run.copy(pauseSeconds = seconds)) }
        saveMiniSet(_state.value.miniSet)
    }

    /** Adds the [reps] of the mini-set to its set, then the normal rest starts (and offers another one if still short). */
    fun logMiniSet(reps: Int) {
        val run = _state.value.miniSet ?: return
        val ex = _state.value.exercises.getOrNull(run.exerciseIndex) ?: return
        val set = ex.sets.getOrNull(run.setIndex) ?: return
        if (reps > 0) {
            val parts = SetPerformance.withPart(set.repParts, set.reps, reps)
            updateSetState(run.exerciseIndex, run.setIndex) {
                it.copy(repParts = parts, reps = parts.sum(), pauses = it.pauses + (run.pauseSeconds ?: SetPerformance.DEFAULT_PAUSE_SECONDS))
            }
        }
        val updated = _state.value.exercises.getOrNull(run.exerciseIndex)?.sets?.getOrNull(run.setIndex) ?: set
        finishMiniSets(run.exerciseIndex, run.setIndex, updated)
    }

    /** No more mini-sets on this set: the normal rest starts. */
    fun endMiniSet() {
        val run = _state.value.miniSet ?: return
        val ex = _state.value.exercises.getOrNull(run.exerciseIndex) ?: return
        val set = ex.sets.getOrNull(run.setIndex) ?: return
        finishMiniSets(run.exerciseIndex, run.setIndex, set, offerAgain = false)
    }

    private fun finishMiniSets(exerciseIndex: Int, setIndex: Int, set: WorkoutSetState, offerAgain: Boolean = true) {
        val ex = _state.value.exercises.getOrNull(exerciseIndex) ?: return
        _state.update { it.copy(miniSet = null) }
        saveMiniSet(null)
        val missing = if (offerAgain && _state.value.setPerformanceEnabled) SetPerformance.missingReps(miniSetTargetOf(ex, set), set.reps) else 0
        val rest = restSecondsAfter(ex, set)
        if (rest > 0) startRestTimer(rest, buildNextSetLabel())
        _state.update { it.copy(miniSetOffer = if (missing > 0) MiniSetOffer(exerciseIndex, setIndex, missing) else null) }
    }

    fun dismissMiniSetOffer() = _state.update { it.copy(miniSetOffer = null) }

    // A set still to do keeps these through leaving the workout: its rows are saved like for a typed weight
    fun updateSetAssistedReps(exerciseIndex: Int, setIndex: Int, reps: Int) {
        updateSetState(exerciseIndex, setIndex) { it.copy(assistedReps = reps.coerceIn(0, 99)) }
        persistPendingSets(exerciseIndex)
    }

    fun updateSetPartialReps(exerciseIndex: Int, setIndex: Int, reps: Int) {
        updateSetState(exerciseIndex, setIndex) { it.copy(partialReps = reps.coerceIn(0, 99)) }
        persistPendingSets(exerciseIndex)
    }

    /**
     * The techniques a set was really done with ([techniques] null: as prescribed). With [applyToFollowing] the sets of
     * the same block still to do get them too: what could not be done once rarely can on the next set.
     */
    fun setPerformedTechniques(exerciseIndex: Int, setIndex: Int, techniques: List<Technique>?, applyToFollowing: Boolean) {
        val ex = _state.value.exercises.getOrNull(exerciseIndex) ?: return
        val set = ex.sets.getOrNull(setIndex) ?: return
        val planned = set.prescription?.techniques.orEmpty()
        // Back to the plan when nothing differs from it
        val performed = techniques?.takeIf { it != planned }
        val block = set.prescription?.blockIndex
        ex.sets.forEachIndexed { index, other ->
            val sameBlock = other.prescription?.blockIndex == block && other.isExtra == set.isExtra
            if (index == setIndex || (applyToFollowing && index > setIndex && !other.isCompleted && sameBlock)) {
                updateSetState(exerciseIndex, index) { it.copy(performedTechniques = performed) }
            }
        }
        persistPendingSets(exerciseIndex)
    }

    // ---- Warmup / General Timer ----

    /**
     * One countdown at a time: a rest still running ends here, as if skipped (the dialog said so), and a "rest
     * finished" card still on screen gives its place to the warmup.
     */
    fun startWarmupTimer(seconds: Int) {
        if (seconds <= 0) return
        modelScope.launch { userPreferencesRepository.setLastWarmupSeconds(seconds) }
        if (_state.value.restTimerEndTime != null) skipRestTimer() else workoutTimers.cancelTimer()
        stopWarmupTimer()
        val endTime = nowMillis() + (seconds * 1000L)
        _state.update { it.copy(warmupTimerRemaining = seconds, warmupTimerEndTime = endTime, warmupTimerTotalSeconds = seconds) }
        if (_state.value.timerNotificationsEnabled && workoutTimers.hasNotificationPermission()) {
            workoutTimers.startOrUpdateWarmupTimerNotification(seconds, totalSeconds = seconds)
        }
        saveWarmupTimerToSession(endTime, seconds)
        startWarmupTimerJob()
    }

    fun skipWarmupTimer() {
        stopWarmupTimer()
        clearWarmupTimerInSession()
    }

    /** Moves the warmup countdown by [seconds] (negative takes time off); taking off all that is left ends it. */
    fun adjustWarmupTime(seconds: Int) {
        val currentEnd = _state.value.warmupTimerEndTime
        if (currentEnd != null) {
            val newEnd = currentEnd + (seconds * 1000L)
            val newRemaining = ((newEnd - nowMillis()) / 1000).toInt().coerceAtLeast(0)
            if (seconds < 0 && newRemaining <= 0) {
                skipWarmupTimer()
                return
            }
            val newTotal = (_state.value.warmupTimerTotalSeconds + seconds).coerceAtLeast(newRemaining)
            _state.update { it.copy(warmupTimerEndTime = newEnd, warmupTimerRemaining = newRemaining, warmupTimerTotalSeconds = newTotal) }
            if (_state.value.timerNotificationsEnabled && workoutTimers.hasNotificationPermission()) {
                workoutTimers.startOrUpdateWarmupTimerNotification(newRemaining, totalSeconds = newTotal)
            }
            saveWarmupTimerToSession(newEnd, newTotal)
        }
    }

    private fun stopWarmupTimer() {
        warmupTimerJob?.cancel()
        warmupTimerJob = null
        workoutTimers.cancelWarmupTimer()
        _state.update { it.copy(warmupTimerRemaining = 0, warmupTimerEndTime = null, warmupTimerTotalSeconds = 0) }
    }

    private fun handleWarmupTimerFinished() {
        if (_state.value.warmupTimerEndTime != null) {
            _state.update { it.copy(warmupTimerRemaining = 0, warmupTimerEndTime = null, warmupTimerTotalSeconds = 0) }
            workoutTimers.cancelWarmupFinishAlarm()
            if (_state.value.timerNotificationsEnabled && workoutTimers.hasNotificationPermission()) {
                workoutTimers.showWarmupTimerFinished()
            }
            warmupTimerJob?.cancel()
            warmupTimerJob = null
            clearWarmupTimerInSession()
        }
    }

    private fun startWarmupTimerJob() {
        warmupTimerJob = modelScope.launch {
            while (true) {
                delay(100L)
                val end = _state.value.warmupTimerEndTime ?: break
                val remaining = ((end - nowMillis()) / 1000).toInt().coerceAtLeast(0)

                if (remaining == 0) {
                    handleWarmupTimerFinished()
                    break
                }

                if (remaining != _state.value.warmupTimerRemaining) {
                    _state.update { it.copy(warmupTimerRemaining = remaining) }
                    if (workoutTimers.isLiveNotificationSupported() && _state.value.timerNotificationsEnabled && workoutTimers.hasNotificationPermission()) {
                        workoutTimers.startOrUpdateWarmupTimerNotification(
                            remainingSeconds = remaining,
                            totalSeconds = _state.value.warmupTimerTotalSeconds,
                            scheduleAlarm = false
                        )
                    }
                }
            }
        }
    }

    private fun saveWarmupTimerToSession(endTime: Long?, totalSeconds: Int?) {
        modelScope.launch {
            _state.value.sessionId?.let { sessionId ->
                workoutRepository.updateWarmupTimer(sessionId, endTime, totalSeconds)
            }
        }
    }

    private fun clearWarmupTimerInSession() {
        saveWarmupTimerToSession(null, null)
    }

    private fun resumeWarmupTimer(endTime: Long) {
        val remaining = ((endTime - nowMillis()) / 1000).toInt().coerceAtLeast(0)
        // Read before stopping, which clears it: without the whole time the ring stays empty
        val totalSeconds = _state.value.warmupTimerTotalSeconds.coerceAtLeast(remaining)
        stopWarmupTimer()
        _state.update { it.copy(warmupTimerRemaining = remaining, warmupTimerEndTime = endTime, warmupTimerTotalSeconds = totalSeconds) }
        if (remaining > 0) {
            if (_state.value.timerNotificationsEnabled && workoutTimers.hasNotificationPermission()) {
                workoutTimers.startOrUpdateWarmupTimerNotification(remaining, totalSeconds = totalSeconds)
            }
            startWarmupTimerJob()
        } else {
            clearWarmupTimerInSession()
        }
    }

    fun swapExercise(
        exerciseIndex: Int,
        newExerciseId: Int,
        targetSets: Int,
        repsTarget: String,
        restTimer: Int? = null,
        exerciseType: String = "strength",
        durataTargetSecondi: Int? = null,
        blocks: List<PrescriptionBlock>? = null,
        /** Top of a rep range; [repsTarget] is then its bottom. */
        repsMax: Int? = null
    ) {
        val currentState = _state.value
        val sessionId = currentState.sessionId ?: return
        val exState = currentState.exercises.getOrNull(exerciseIndex) ?: return
        val originalExerciseId = exState.planDetails?.id

        val replacementExercise = _availableExercises.value.find { it.id == newExerciseId } ?: return

        modelScope.launch {
            // Delete any existing completed/saved sets of the old exercise from the database for this session
            removeExerciseRows(sessionId, exerciseIndex, exState)
            writeRowsOfSameExercise(sessionId, newExerciseId, swappedIndex = exerciseIndex)
            // The replacement has a row for each of its sets: what the exercise swapped out was left with no longer applies
            exState.planDetails?.let { workoutRepository.clearSetCounts(sessionId, it.id) }

            val advancedBlocks = blocks.orEmpty()
            val newOneRepMaxKg = if (advancedBlocks.isNotEmpty()) oneRepMaxRepository.currentOnce(newExerciseId)?.weightKg else null
            
            // The routine may never have held the replacement: its last time is then the last workout with it
            val equipmentId = defaultEquipmentFor(newExerciseId)
            val previousSets = getPreviousSetsForExercise(
                currentState.planId, newExerciseId, if (advancedBlocks.isNotEmpty()) ALL_SETS else targetSets, outsideRoutine = true,
                equipmentId = equipmentId
            )
            val setKind = SetLogKind.ofExerciseType(exerciseType)
            val defaultTargetSeconds = durataTargetSecondi ?: 45
            val prevPerfStr = previousPerformanceText(previousSets, setKind)

            val repsRange = rangeFor(exerciseType, repsTarget, repsMax)

            // The replacement takes the place of the old exercise in the running order
            val executionOrder = exState.executionOrder

            val initialSets = if (advancedBlocks.isNotEmpty()) {
                createAdvancedRows(sessionId, newExerciseId, executionOrder, exState.supersetId, restTimer, advancedBlocks, previousSets, newOneRepMaxKg)
            } else {
                createPlainRows(
                    sessionId, newExerciseId, executionOrder, exState.supersetId, restTimer,
                    targetSets, repsTarget, repsRange, previousSets, setKind, defaultTargetSeconds,
                    prefillWeights = true
                )
            }
            val progression = if (repsRange != null && advancedBlocks.isEmpty()) {
                progressionFor(
                    targetSets, repsRange,
                    getPreviousSetsForExercise(currentState.planId, newExerciseId, ALL_SETS, outsideRoutine = true, equipmentId = equipmentId),
                    currentState.weightUnit, currentState.loadRoundingIncrement
                )
            } else null

            if (equipmentId != null) workoutRepository.setInstanceEquipment(sessionId, newExerciseId, executionOrder, equipmentId)
            val equipmentStart = equipmentStartFor(newExerciseId, equipmentId, previousSets)
            if (originalExerciseId != null) {
                // One swap per plan exercise: a second swap replaces the first instead of piling up next to it
                workoutRepository.removeExerciseSwap(sessionId, originalExerciseId)
                workoutRepository.saveExerciseSwap(
                    SessionExerciseSwapEntity(
                        sessionId = sessionId,
                        originalExerciseId = originalExerciseId,
                        replacementExerciseId = newExerciseId
                    )
                )

                _state.update { curr ->
                    val mutableExercises = curr.exercises.toMutableList()
                    val mutableSwaps = curr.exerciseSwaps.toMutableMap()
                    mutableSwaps[originalExerciseId] = newExerciseId

                    mutableExercises[exerciseIndex] = exState.copy(
                        exercise = replacementExercise,
                        swappedExerciseId = newExerciseId,
                        sets = initialSets,
                        previousPerformance = prevPerfStr,
                        customRestSeconds = restTimer,
                        customRepsTarget = repsTarget,
                        customRepsMax = repsRange?.max,
                        progression = progression,
                        progressionDismissed = false,
                        exerciseType = exerciseType,
                        timeTargetSeconds = durataTargetSecondi,
                        blocks = advancedBlocks,
                        oneRepMaxKg = newOneRepMaxKg,
                        // The changes made to the prescription of the exercise swapped out do not belong to this one
                        programEdits = emptyList(),
                        isCardio = false,
                        cardioSets = emptyList(),
                        equipmentId = equipmentId,
                        equipmentStart = equipmentStart
                    )
                    curr.copy(exercises = mutableExercises, exerciseSwaps = mutableSwaps)
                }
            } else {
                _state.update { curr ->
                    val mutableExercises = curr.exercises.toMutableList()

                    mutableExercises[exerciseIndex] = exState.copy(
                        exercise = replacementExercise,
                        swappedExerciseId = newExerciseId,
                        sets = initialSets,
                        previousPerformance = prevPerfStr,
                        customRestSeconds = restTimer,
                        customRepsTarget = repsTarget,
                        customRepsMax = repsRange?.max,
                        progression = progression,
                        progressionDismissed = false,
                        exerciseType = exerciseType,
                        timeTargetSeconds = durataTargetSecondi,
                        blocks = advancedBlocks,
                        oneRepMaxKg = newOneRepMaxKg,
                        // The changes made to the prescription of the exercise swapped out do not belong to this one
                        programEdits = emptyList(),
                        isCardio = false,
                        cardioSets = emptyList(),
                        equipmentId = equipmentId,
                        equipmentStart = equipmentStart
                    )
                    curr.copy(exercises = mutableExercises)
                }
            }
            // A deload workout proposes its share of the last weights for the one swapped in too
            if (_state.value.isDeload) rescaleForDeload(true, exerciseIndex)
        }
    }

    /**
     * Drops the rows [exState] left in the session when it is swapped out. Rows are matched by exercise and order
     * so that another instance of the same exercise stays; a cardio exercise leaves a cardio log instead of sets.
     */
    private suspend fun removeExerciseRows(sessionId: Int, exerciseIndex: Int, exState: WorkoutExerciseState) {
        val sameExerciseElsewhere = _state.value.exercises.withIndex().any { (index, other) ->
            index != exerciseIndex && other.exercise.id == exState.exercise.id
        }
        if (sameExerciseElsewhere) {
            workoutRepository.deleteExerciseRows(sessionId, exState.exercise.id, exState.executionOrder)
        } else {
            workoutRepository.deleteExerciseFromSession(sessionId, exState.exercise.id)
        }
        if (exState.isCardio) workoutRepository.deleteCardioRows(sessionId, exState.exercise.id, exState.executionOrder)
    }

    /**
     * Gives every set of a cardio exercise swapped in or added during the workout its log right away: there is no plan
     * to tell how many sets it has when the workout is reopened.
     */
    private suspend fun createCardioRows(sessionId: Int, exercise: ExerciseEntity, order: Int, targetSeconds: Int?, count: Int): List<CardioSetState> =
        (1..count.coerceAtLeast(1)).map { number ->
            val id = workoutRepository.saveCardioLog(
                CardioLogEntity(
                    sessionId = sessionId,
                    categoria = exercise.nome,
                    distanza = 0f,
                    durataSecondi = 0,
                    timestamp = nowMillis(),
                    ordineEsercizio = order,
                    durataTargetSecondi = targetSeconds,
                    isCompleted = false,
                    numeroSerie = number,
                    exerciseId = exercise.id
                )
            ).toInt()
            CardioSetState(id = id, setNumber = number)
        }

    fun swapToCardioExercise(exerciseIndex: Int, newExerciseId: Int, durationMinutes: Int, restTimer: Int? = null, cardioSetsCount: Int = 1) {
        val currentState = _state.value
        val sessionId = currentState.sessionId ?: return
        val exState = currentState.exercises.getOrNull(exerciseIndex) ?: return
        val originalExerciseId = exState.planDetails?.id

        val replacementExercise = _availableExercises.value.find { it.id == newExerciseId } ?: return

        modelScope.launch {
            removeExerciseRows(sessionId, exerciseIndex, exState)
            writeRowsOfSameExercise(sessionId, newExerciseId, swappedIndex = exerciseIndex)
            val newCardioSets = createCardioRows(sessionId, replacementExercise, exState.executionOrder, durationMinutes * 60, cardioSetsCount)

            if (originalExerciseId != null) {
                workoutRepository.removeExerciseSwap(sessionId, originalExerciseId)
                workoutRepository.saveExerciseSwap(
                    SessionExerciseSwapEntity(
                        sessionId = sessionId,
                        originalExerciseId = originalExerciseId,
                        replacementExerciseId = newExerciseId
                    )
                )

                _state.update { curr ->
                    val mutableExercises = curr.exercises.toMutableList()
                    val mutableSwaps = curr.exerciseSwaps.toMutableMap()
                    mutableSwaps[originalExerciseId] = newExerciseId

                    mutableExercises[exerciseIndex] = exState.copy(
                        exercise = replacementExercise,
                        swappedExerciseId = newExerciseId,
                        sets = emptyList(),
                        previousPerformance = null,
                        customRestSeconds = restTimer,
                        customRepsTarget = null,
                        isCardio = true,
                        cardioDurataTargetSeconds = durationMinutes * 60,
                        cardioSets = newCardioSets,
                        exerciseType = "cardio",
                        timeTargetSeconds = null,
                        blocks = emptyList(),
                        programEdits = emptyList(),
                        oneRepMaxKg = null
                    )
                    curr.copy(exercises = mutableExercises, exerciseSwaps = mutableSwaps)
                }
            } else {
                _state.update { curr ->
                    val mutableExercises = curr.exercises.toMutableList()
                    mutableExercises[exerciseIndex] = exState.copy(
                        exercise = replacementExercise,
                        swappedExerciseId = newExerciseId,
                        sets = emptyList(),
                        previousPerformance = null,
                        customRestSeconds = restTimer,
                        customRepsTarget = null,
                        isCardio = true,
                        cardioDurataTargetSeconds = durationMinutes * 60,
                        cardioSets = newCardioSets,
                        exerciseType = "cardio",
                        timeTargetSeconds = null,
                        blocks = emptyList(),
                        programEdits = emptyList(),
                        oneRepMaxKg = null
                    )
                    curr.copy(exercises = mutableExercises)
                }
            }
        }
    }

    fun getSwappedExerciseId(originalExerciseId: Int): Int? {
        return _state.value.exerciseSwaps[originalExerciseId]
    }

    fun toggleSupersetWithNext(exerciseIndex: Int) {
        val currentState = _state.value
        val exercises = currentState.exercises
        if (exerciseIndex >= 0 && exerciseIndex < exercises.size - 1) {
            val currentEx = exercises[exerciseIndex]
            val nextEx = exercises[exerciseIndex + 1]

            val currentSid = currentEx.supersetId
            val nextSid = nextEx.supersetId

            val isLinked = currentSid != null && currentSid == nextSid

            val newSid = if (isLinked) {
                null
            } else {
                currentSid ?: nextSid ?: kotlin.uuid.Uuid.random().toString()
            }

            _state.update { curr ->
                val mutableExercises = curr.exercises.toMutableList()
                mutableExercises[exerciseIndex] = currentEx.copy(supersetId = newSid)
                mutableExercises[exerciseIndex + 1] = nextEx.copy(supersetId = newSid)
                curr.copy(exercises = mutableExercises)
            }
            // Written after the state changed: a row takes the superset its exercise is in by then (see saveRow)
            val sessionId = currentState.sessionId ?: return
            listOf(currentEx, nextEx).forEach { ex ->
                ex.sets.filter { it.id != null }.forEach { saveRow(it.toLogEntity(sessionId, ex, ex.executionOrder)) }
            }
        }
    }

    private fun stopRestTimer() {
        timerJob?.cancel()
        timerJob = null
        workoutTimers.cancelTimer()
        inRest = false
        _state.update { it.copy(remainingRestSeconds = 0, restTimerEndTime = null) }
    }

    fun cancelCustomVibration() {
        workoutTimers.cancelCustomVibration()
    }

    fun cancelWorkout(onComplete: () -> Unit) {
        modelScope.launch {
            _state.value.sessionId?.let { sessionId ->
                workoutRepository.deleteSession(sessionId)
            }
            stopClocks()
            onComplete()
        }
    }

    /** The session is gone: no countdown, notification or Live Activity of it may keep running. */
    private fun stopClocks() {
        stopRestTimer()
        stopWarmupTimer()
        workoutTimers.cancelEmom()
        liveCardClosed = true
        publishLiveCard(null)
        cardioTimerJob?.cancel()
        cardioTimerJob = null
        setTimerJob?.cancel()
        setTimerJob = null
    }

    fun addCustomExercise(nome: String, categoria: String, traits: ExerciseTraits = ExerciseTraits.EMPTY, onCreated: (ExerciseEntity) -> Unit = {}) {
        modelScope.launch {
            val newId = exerciseRepository.addCustomExercise(nome, categoria, traits = traits)
            // Read back: it carries the type of equipment chosen, and a hidden exercise of that name comes back as stored
            onCreated(exerciseRepository.getExercise(newId) ?: ExerciseEntity(id = newId, nome = nome, categoria = categoria))
        }
    }

    fun addExerciseToActiveSession(
        exercise: ExerciseEntity,
        targetSets: Int = 3,
        repsTarget: String = "8",
        restTimer: Int? = 90,
        cardioDurationMinutes: Int? = null,
        exerciseType: String = "strength",
        /** Sets of a cardio exercise. */
        cardioSetsCount: Int = 1,
        durataTargetSecondi: Int? = null,
        blocks: List<PrescriptionBlock>? = null,
        /** Top of a rep range; [repsTarget] is then its bottom. */
        repsMax: Int? = null
    ) {
        modelScope.launch {
            appendLock.withLock {
                val index = appendExercise(
                    exercise, targetSets, repsTarget, restTimer, cardioDurationMinutes, exerciseType,
                    cardioSetsCount, durataTargetSecondi, blocks, repsMax
                ) ?: return@withLock
                _state.update { it.copy(currentExerciseIndex = index) }
            }
        }
    }

    /**
     * Adds the exercises picked in the quick workout picker with one tap (or several with a long press), in that order,
     * each with the sets, reps, rest and weights of the last time it was done (see [QuickAddPlan]); the workout moves to
     * the first of them. [typeFor] gives the type an exercise was last added with, [fallbackRest] the rest last confirmed.
     */
    fun quickAddExercises(exercises: List<ExerciseEntity>, typeFor: (Int) -> String, fallbackRest: Int?) {
        if (exercises.isEmpty()) return
        modelScope.launch {
            appendLock.withLock {
                var first: Int? = null
                exercises.forEach { exercise ->
                    val isCardio = exercise.categoria.equals("Cardio", ignoreCase = true)
                    val index = if (isCardio) {
                        appendExercise(exercise, targetSets = 1, repsTarget = "1", restTimer = fallbackRest, exerciseType = "cardio")
                    } else {
                        val plan = QuickAddPlan.from(
                            workoutRepository.getLastWorkoutSetsForExercise(exercise.id),
                            fallbackType = typeFor(exercise.id),
                            fallbackRest = fallbackRest,
                            advanced = advancedEnabled
                        )
                        appendExercise(
                            exercise, targetSets = plan.sets, repsTarget = plan.repsTarget, restTimer = plan.restSeconds,
                            exerciseType = plan.exerciseType, durataTargetSecondi = plan.seconds,
                            blocks = plan.blocks.takeIf { it.isNotEmpty() }
                        )
                    }
                    if (first == null) first = index
                }
                first?.let { index -> _state.update { it.copy(currentExerciseIndex = index) } }
            }
        }
    }

    /** The last times [exercise] was done, newest first, for the picker's "Which time to repeat?". */
    suspend fun pastTimes(exercise: ExerciseEntity): List<PastTime> =
        if (exercise.categoria.equals("Cardio", ignoreCase = true)) {
            PastTime.ofCardio(CardioHistory.of(workoutRepository.getCardioHistoryForExercise(exercise.id).first()))
        } else {
            PastTime.ofStrength(ExerciseHistory.of(workoutRepository.getSetHistoryForExercise(exercise.id).first()))
        }

    /**
     * Adds [exercise] like the past [time] it was done, as [repeatWorkout] copies a whole workout: its sets, reps, rest and
     * weights (a cardio exercise its minutes and intervals). [fallbackType] and [fallbackRest] stand in for what the sets
     * cannot tell. The workout moves to it.
     */
    fun addExerciseFrom(exercise: ExerciseEntity, time: PastTime, fallbackType: String, fallbackRest: Int?) {
        modelScope.launch {
            appendLock.withLock {
                val index = when (time) {
                    is PastTime.Strength -> {
                        val sets = QuickAddPlan.workingSets(time.sets)
                        val plan = QuickAddPlan.from(time.sets, fallbackType = fallbackType, fallbackRest = fallbackRest, advanced = advancedEnabled)
                        appendExercise(
                            exercise, targetSets = plan.sets, repsTarget = plan.repsTarget, restTimer = plan.restSeconds,
                            exerciseType = plan.exerciseType, durataTargetSecondi = plan.seconds,
                            blocks = plan.blocks.takeIf { it.isNotEmpty() },
                            previousSetsOverride = sets
                        )
                    }
                    is PastTime.Cardio -> {
                        val head = time.sets.first()
                        val seconds = head.durataTargetSecondi ?: head.durataSecondi
                        appendExercise(
                            exercise, targetSets = 1, repsTarget = "1", restTimer = fallbackRest,
                            cardioDurationMinutes = ((seconds + 30) / 60).coerceAtLeast(1),
                            exerciseType = "cardio", cardioSetsCount = time.sets.size
                        )
                    }
                } ?: return@withLock
                _state.update { it.copy(currentExerciseIndex = index) }
            }
        }
    }

    /**
     * Copies the exercises of the finished workout [sessionId] into this one, in the order they were done, each with the
     * sets, reps, weights and rest done then; exercises done as a superset stay linked. The workout opens on the first.
     */
    fun repeatWorkout(sessionId: Int) {
        if (_state.value.sessionId == null) return
        modelScope.launch {
            val source = workoutRepository.getSessionWithDetails(sessionId).firstOrNull() ?: return@launch
            // Asked while the workout opens, the library may not have been read yet
            val exercisesById = _allExercises.value.ifEmpty { exerciseRepository.getAllExercisesIncludingDeleted().first() }.associateBy { it.id }
            // A new link for each superset of the old workout, so the copy is not tied to it
            val supersets = mutableMapOf<String, String>()
            // Strength and cardio exercises, each by the order it had in the old workout
            val strength = source.sets.groupBy { it.setLog.ordineEsercizio to it.setLog.exerciseId }.values.toList()
            val cardio = source.cardio.filter { it.isCompleted && it.exerciseId != null }
                .groupBy { it.ordineEsercizio to it.exerciseId }.values.toList()
            val steps = (strength.map { it.first().setLog.ordineEsercizio to it } + cardio.map { it.first().ordineEsercizio to it })
                .sortedBy { it.first }
            appendLock.withLock {
                var first: Int? = null
                steps.forEach { (_, rows) ->
                    val index = when (val head = rows.first()) {
                        is SetWithExercise -> {
                            val logged = rows.map { (it as SetWithExercise).setLog }
                            val sets = QuickAddPlan.workingSets(logged)
                            if (sets.isEmpty()) null else {
                                val plan = QuickAddPlan.from(logged, fallbackType = "strength", fallbackRest = null, advanced = advancedEnabled)
                                val supersetId = sets.first().supersetId?.let { old -> supersets.getOrPut(old) { kotlin.uuid.Uuid.random().toString() } }
                                appendExercise(
                                    head.exercise, targetSets = plan.sets, repsTarget = plan.repsTarget, restTimer = plan.restSeconds,
                                    exerciseType = plan.exerciseType, durataTargetSecondi = plan.seconds,
                                    blocks = plan.blocks.takeIf { it.isNotEmpty() },
                                    previousSetsOverride = sets, supersetId = supersetId
                                )
                            }
                        }
                        is CardioLogEntity -> exercisesById[head.exerciseId]?.let { exercise ->
                            val seconds = head.durataTargetSecondi ?: head.durataSecondi
                            appendExercise(
                                exercise, targetSets = 1, repsTarget = "1", restTimer = null,
                                cardioDurationMinutes = ((seconds + 30) / 60).coerceAtLeast(1),
                                exerciseType = "cardio", cardioSetsCount = rows.size
                            )
                        }
                        else -> null
                    }
                    if (first == null) first = index
                }
                first?.let { index -> _state.update { it.copy(currentExerciseIndex = index) } }
            }
        }
    }

    /**
     * Puts the exercises in a new order ("Organise exercises" of a quick workout): [order] lists every current index once,
     * the started exercises first in the order they were done (they keep their place in the history). The ones not
     * started take new placeholder orders in their new order, so the workout comes back the same way when reopened; a
     * superset split by the move is linked again only where its exercises still sit together.
     */
    fun reorderExercises(order: List<Int>) {
        val sessionId = _state.value.sessionId ?: return
        if (!_state.value.canOrganizeExercises) return
        modelScope.launch {
            appendLock.withLock {
                writingRows {
                    if (order.sorted() != _state.value.exercises.indices.toList()) return@writingRows
                    // The new order lives on the rows: in a routine every exercise still to do gets its rows now, and
                    // placeholders from the range that tells the resume to follow them instead of the routine
                    val routine = !_state.value.isQuickWorkout
                    if (routine) {
                        _state.value.exercises.indices.forEach { i ->
                            if (!_state.value.exercises[i].hasExecutionRank) writePendingRows(sessionId, i)
                        }
                    }
                    val curr = _state.value
                    val moved = order.map { curr.exercises[it] }
                    val ids = ExerciseOrganizer.keepSupersetsTogether(moved.map { it.supersetId }) { kotlin.uuid.Uuid.random().toString() }
                    var nextPlaceholder = nextPlaceholderOrder(curr).let { if (routine) maxOf(it, ARRANGED_ORDER_BASE) else it }
                    val renumbered = moved.mapIndexed { i, ex ->
                        val newOrder = if (ex.hasExecutionRank) ex.executionOrder else nextPlaceholder++
                        ex.copy(executionOrder = newOrder, supersetId = ids[i])
                    }
                    renumbered.forEachIndexed { i, ex ->
                        val before = moved[i]
                        if (ex.executionOrder != before.executionOrder) {
                            workoutRepository.moveExerciseRows(sessionId, ex.exercise.id, before.executionOrder, ex.executionOrder)
                            if (ex.isCardio) workoutRepository.moveCardioRows(sessionId, ex.exercise.id, before.executionOrder, ex.executionOrder)
                        }
                        if (ex.supersetId != before.supersetId) {
                            // A started exercise of a routine may still have sets without a row
                            if (routine) writePendingRows(sessionId, order[i])
                            workoutRepository.setExerciseSuperset(sessionId, ex.exercise.id, ex.executionOrder, ex.supersetId)
                        }
                    }
                    // The rows written above gave ids to sets and cardio logs
                    val withIds = _state.value.exercises
                    _state.update { s ->
                        s.copy(
                            exercises = renumbered.mapIndexed { i, ex ->
                                val saved = withIds.getOrNull(order[i]) ?: return@mapIndexed ex
                                ex.copy(sets = saved.sets, cardioSets = saved.cardioSets)
                            },
                            currentExerciseIndex = order.indexOf(s.currentExerciseIndex).coerceAtLeast(0),
                            miniSetOffer = null
                        )
                    }
                    keepOrdersOfRepeated(sessionId)
                }
            }
        }
    }

    /**
     * Takes the exercise at [index] out of the workout, with whatever was logged for it: any exercise of a quick workout,
     * only the ones added during the workout in a routine (see [canRemoveExercise]). A superset left with one exercise is
     * no superset any more; the workout stays on the exercise it showed (or the one after the removed one).
     */
    fun removeExercise(index: Int) {
        val sessionId = _state.value.sessionId ?: return
        if (!_state.value.canOrganizeExercises) return
        modelScope.launch {
            appendLock.withLock {
                writingRows {
                    val first = _state.value
                    val removed = first.exercises.getOrNull(index) ?: return@writingRows
                    if (!first.canRemoveExercise(removed)) return@writingRows
                    removeExerciseRows(sessionId, index, removed)
                    val linksBefore = first.exercises.filterIndexed { i, _ -> i != index }.map { it.supersetId }
                    val ids = ExerciseOrganizer.keepSupersetsTogether(linksBefore) { kotlin.uuid.Uuid.random().toString() }
                    // A link that changes is told by the rows: in a routine an exercise still to do may have none yet
                    if (!first.isQuickWorkout) {
                        first.exercises.indices.filter { it != index }.forEachIndexed { i, original ->
                            if (ids[i] != linksBefore[i]) writePendingRows(sessionId, original)
                        }
                    }
                    val curr = _state.value
                    val remaining = curr.exercises.filterIndexed { i, _ -> i != index }
                    val relinked = remaining.mapIndexed { i, ex -> if (ex.supersetId == ids[i]) ex else ex.copy(supersetId = ids[i]) }
                    relinked.forEachIndexed { i, ex ->
                        if (ex.supersetId != remaining[i].supersetId) {
                            workoutRepository.setExerciseSuperset(sessionId, ex.exercise.id, ex.executionOrder, ex.supersetId)
                        }
                    }
                    _state.update { s ->
                        val current = when {
                            s.currentExerciseIndex > index -> s.currentExerciseIndex - 1
                            else -> s.currentExerciseIndex
                        }.coerceIn(0, (relinked.size - 1).coerceAtLeast(0))
                        s.copy(exercises = relinked, currentExerciseIndex = current, miniSetOffer = null)
                    }
                }
            }
        }
    }

    /** Links the exercise at [index] with the next one as a superset ([linked] true) or cuts that link. */
    fun linkExerciseWithNext(index: Int, linked: Boolean) {
        val sessionId = _state.value.sessionId ?: return
        if (!_state.value.canOrganizeExercises) return
        modelScope.launch {
            appendLock.withLock {
                writingRows {
                    val first = _state.value
                    if (index !in 0 until first.exercises.size - 1) return@writingRows
                    val ids = ExerciseOrganizer.linkWithNext(first.exercises.map { it.supersetId }, index, linked) { kotlin.uuid.Uuid.random().toString() }
                    // The link is told by the rows: in a routine an exercise still to do may have none yet
                    if (!first.isQuickWorkout) {
                        first.exercises.forEachIndexed { i, ex -> if (ids[i] != ex.supersetId) writePendingRows(sessionId, i) }
                    }
                    val curr = _state.value
                    val relinked = curr.exercises.mapIndexed { i, ex -> if (ex.supersetId == ids[i]) ex else ex.copy(supersetId = ids[i]) }
                    relinked.forEachIndexed { i, ex ->
                        if (ex.supersetId != curr.exercises[i].supersetId) {
                            workoutRepository.setExerciseSuperset(sessionId, ex.exercise.id, ex.executionOrder, ex.supersetId)
                        }
                    }
                    _state.update { it.copy(exercises = relinked) }
                }
            }
        }
    }

    /**
     * Writes the rows the exercise at [exerciseIndex] still lacks: its sets to do and, for cardio, the logs of its sets.
     * A routine exercise gets rows only as it is done, and what "Organise exercises" changes (its place, its superset) is
     * kept on the rows. Finishing the workout drops the rows left undone. Call it with [setRowsLock] held.
     */
    private suspend fun writePendingRows(sessionId: Int, exerciseIndex: Int) {
        val exState = _state.value.exercises.getOrNull(exerciseIndex) ?: return
        val order = exState.executionOrder
        val setIds = if (exState.isCardio) emptyMap() else exState.sets.filter { it.id == null }.associate { set ->
            set.setNumber to workoutRepository.logSet(set.toLogEntity(sessionId, exState, order)).toInt()
        }
        val cardioIds = if (!exState.isCardio) emptyMap() else exState.cardioSets.filter { it.id == null }.associate { set ->
            set.setNumber to workoutRepository.saveCardioLog(
                CardioLogEntity(
                    sessionId = sessionId,
                    categoria = exState.exercise.nome,
                    distanza = set.distanceKm,
                    durataSecondi = set.elapsedSeconds,
                    timestamp = nowMillis(),
                    ordineEsercizio = order,
                    durataTargetSecondi = exState.cardioDurataTargetSeconds,
                    isCompleted = false,
                    numeroSerie = set.setNumber,
                    note = set.note,
                    rpe = set.rpe,
                    exerciseId = exState.exercise.id
                )
            ).toInt()
        }
        if (setIds.isEmpty() && cardioIds.isEmpty()) return
        _state.update { state ->
            val exercises = state.exercises.toMutableList()
            val inner = exercises.getOrNull(exerciseIndex) ?: return@update state
            if (inner.exercise.id != exState.exercise.id) return@update state
            exercises[exerciseIndex] = inner.copy(
                sets = inner.sets.map { set -> if (set.id == null) setIds[set.setNumber]?.let { set.copy(id = it) } ?: set else set },
                cardioSets = inner.cardioSets.map { set -> if (set.id == null) cardioIds[set.setNumber]?.let { set.copy(id = it) } ?: set else set }
            )
            state.copy(exercises = exercises)
        }
    }

    /**
     * Gives an exercise of the routine the rows it still lacks before a second run of it (added, or swapped in at
     * [swappedIndex]) joins the workout: without any, the rows of the new run would be taken for its own when the workout
     * is opened again, and one of the two would be gone.
     */
    private suspend fun writeRowsOfSameExercise(sessionId: Int, exerciseId: Int, swappedIndex: Int? = null) = setRowsLock.withLock {
        _state.value.exercises.forEachIndexed { index, other ->
            if (index != swappedIndex && other.exercise.id == exerciseId && other.planDetails != null) writePendingRows(sessionId, index)
        }
        keepOrdersOfRepeated(sessionId, joining = exerciseId)
    }

    /** One add at a time: each new exercise takes its placeholder order from the ones added before it. */
    private val appendLock = Mutex()

    /**
     * Puts [exercise] at the end of the workout and writes its rows; returns where it ended up, or null without a
     * session. [previousSetsOverride] are the sets to copy reps, weights and notes from instead of the last time's
     * (repeating a past workout); [supersetId] links it to the exercises with the same one.
     */
    private suspend fun appendExercise(
        exercise: ExerciseEntity,
        targetSets: Int = 3,
        repsTarget: String = "8",
        restTimer: Int? = 90,
        cardioDurationMinutes: Int? = null,
        exerciseType: String = "strength",
        cardioSetsCount: Int = 1,
        durataTargetSecondi: Int? = null,
        blocks: List<PrescriptionBlock>? = null,
        repsMax: Int? = null,
        previousSetsOverride: List<SetLogEntity>? = null,
        supersetId: String? = null
    ): Int? {
        val sessionId = _state.value.sessionId ?: return null
        val isCardio = exercise.categoria.equals("Cardio", ignoreCase = true) || exerciseType == "cardio"
        val setKind = SetLogKind.ofExerciseType(exerciseType)
        val targetDurationSeconds = if (isCardio) (cardioDurationMinutes ?: 15) * 60 else durataTargetSecondi
        val defaultTargetSeconds = durataTargetSecondi ?: 45
        val advancedBlocks = if (isCardio) emptyList() else blocks.orEmpty()

        writeRowsOfSameExercise(sessionId, exercise.id)
        val currentState = _state.value
        // A placeholder until the exercise is started, so it cannot clash with the order of one that already was
        val executionOrder = nextPlaceholderOrder(currentState)
        val newOneRepMaxKg = if (advancedBlocks.isNotEmpty()) oneRepMaxRepository.currentOnce(exercise.id)?.weightKg else null

        // Copied from a past time: on the equipment of that time (none, if it had none or it is gone), so weights and
        // equipment agree; otherwise on the last one used
        val equipmentId = when {
            isCardio -> null
            previousSetsOverride != null -> previousSetsOverride.firstNotNullOfOrNull { it.equipmentId }
                ?.takeIf { id -> workoutRepository.getEquipmentFor(exercise.id).first().any { it.id == id } }
            else -> defaultEquipmentFor(exercise.id)
        }
        val previousSets = when {
            isCardio -> emptyList()
            previousSetsOverride != null -> previousSetsOverride
            else -> getPreviousSetsForExercise(
                currentState.planId, exercise.id, if (advancedBlocks.isNotEmpty()) ALL_SETS else targetSets, outsideRoutine = true,
                equipmentId = equipmentId
            )
        }
        val prevPerfStr = previousPerformanceText(previousSets, setKind)

        val repsRange = rangeFor(exerciseType, repsTarget, repsMax)

        val newCardioSets = if (isCardio) createCardioRows(sessionId, exercise, executionOrder, targetDurationSeconds, cardioSetsCount) else emptyList()

        val initialSets = if (advancedBlocks.isNotEmpty()) {
            createAdvancedRows(sessionId, exercise.id, executionOrder, supersetId, restTimer, advancedBlocks, previousSets, newOneRepMaxKg)
        } else if (isCardio) emptyList() else {
            // An added exercise starts from the weights of last time, in a routine as in a quick workout
            createPlainRows(
                sessionId, exercise.id, executionOrder, supersetId, restTimer,
                targetSets, repsTarget, repsRange, previousSets, setKind, defaultTargetSeconds,
                prefillWeights = true
            )
        }
        val progression = if (repsRange != null && !isCardio && advancedBlocks.isEmpty()) {
            progressionFor(
                targetSets, repsRange,
                getPreviousSetsForExercise(currentState.planId, exercise.id, ALL_SETS, outsideRoutine = true, equipmentId = equipmentId),
                currentState.weightUnit, currentState.loadRoundingIncrement
            )
        } else null

        if (equipmentId != null) workoutRepository.setInstanceEquipment(sessionId, exercise.id, executionOrder, equipmentId)
        val equipmentStart = equipmentStartFor(exercise.id, equipmentId, previousSets)
        var actualIndex = 0
        _state.update { curr ->
            val mutableExercises = curr.exercises.toMutableList()
            actualIndex = mutableExercises.size

            mutableExercises.add(
                WorkoutExerciseState(
                    exercise = exercise,
                    planDetails = null,
                    executionOrder = executionOrder,
                    sets = initialSets,
                    previousPerformance = prevPerfStr,
                    customRestSeconds = restTimer,
                    customRepsTarget = repsTarget,
                    customRepsMax = repsRange?.max,
                    progression = progression,
                    isCardio = isCardio,
                    cardioDurataTargetSeconds = targetDurationSeconds,
                    cardioSets = newCardioSets,
                    exerciseType = exerciseType,
                    timeTargetSeconds = durataTargetSecondi,
                    blocks = advancedBlocks,
                    oneRepMaxKg = newOneRepMaxKg,
                    supersetId = supersetId,
                    equipmentId = equipmentId,
                    equipmentStart = equipmentStart
                )
            )
            curr.copy(exercises = mutableExercises)
        }
        if (_state.value.isDeload) rescaleForDeload(true, actualIndex)
        return actualIndex
    }

    fun addSetToExercise(exerciseIndex: Int) {
        val currentState = _state.value
        val sessionId = currentState.sessionId ?: return
        val exerciseId = currentState.exercises.getOrNull(exerciseIndex)?.exercise?.id ?: return

        modelScope.launch {
            writingRows {
                // An advanced exercise is rebuilt from its rows block by block: with the sets still to do left without
                // one, the added set would take the place of the first of them when the workout is opened again
                if (_state.value.exercises.getOrNull(exerciseIndex)?.isAdvanced == true) writePendingRows(sessionId, exerciseIndex)
                // Read here, not at the tap: a set ticked or added meanwhile changes the order and the number of the row
                val exState = _state.value.exercises.getOrNull(exerciseIndex)?.takeIf { it.exercise.id == exerciseId } ?: return@writingRows

                val lastSet = exState.sets.lastOrNull()
                // On advanced exercises a new set repeats the last one's prescription (same block)
                val prescription = lastSet?.prescription?.takeIf { it.repMode != RepMode.TOTAL }?.let { it.copy(indexInBlock = it.indexInBlock + 1) }
                val template = WorkoutSetState(
                    setNumber = (lastSet?.setNumber ?: 0) + 1,
                    weight = if (exState.isTimeAndReps) 0f else lastSet?.weight ?: 0f,
                    reps = lastSet?.reps ?: exState.repsGoal ?: 8,
                    isCompleted = false,
                    timeSeconds = if (exState.isTimed) (lastSet?.timeSeconds ?: exState.timeTargetSeconds ?: 45) else lastSet?.timeSeconds,
                    prescription = prescription,
                    isExtra = lastSet?.isExtra == true,
                    repsRange = lastSet?.repsRange,
                    isTimeAndReps = exState.isTimeAndReps
                )
                val newSet = template.copy(id = workoutRepository.logSet(template.toLogEntity(sessionId, exState, exState.executionOrder)).toInt())

                _state.update { curr ->
                    val mutableExercises = curr.exercises.toMutableList()
                    val innerExState = mutableExercises.getOrNull(exerciseIndex) ?: return@update curr
                    mutableExercises[exerciseIndex] = innerExState.copy(sets = innerExState.sets + newSet)
                    curr.copy(exercises = mutableExercises)
                }
            }
        }
    }

    fun removeSetFromExercise(exerciseIndex: Int, setIndex: Int) {
        val currentState = _state.value
        val exState = currentState.exercises.getOrNull(exerciseIndex) ?: return
        val setState = exState.sets.getOrNull(setIndex) ?: return

        modelScope.launch {
            writingRows {
                val sessionId = currentState.sessionId
                // Deleting the only set done (ticked by mistake) puts the exercise back in the routine's order
                if (setState.isCompleted && sessionId != null) releaseExecutionRank(sessionId, exerciseIndex, exState, setIndex)
                // Its row may have been written since the tap
                val rowId = setState.id ?: _state.value.exercises.getOrNull(exerciseIndex)?.sets?.getOrNull(setIndex)?.id
                rowId?.let { id -> workoutRepository.deleteSet(setState.toLogEntity(sessionId ?: 0, exState, exState.executionOrder).copy(id = id)) }
                // A set of the routine still to do has no row to delete: the count the exercise is left with keeps it out
                // when the workout is opened again
                if (sessionId != null) {
                    setCountAfterRemoving(sessionId, exState, setIndex)?.let { workoutRepository.keepSetCount(it) }
                }

                _state.update { curr ->
                    val mutableExercises = curr.exercises.toMutableList()
                    val innerExState = mutableExercises[exerciseIndex]
                    val mutableSets = innerExState.sets.toMutableList()
                    mutableSets.removeAt(setIndex)
                    // Re-number subsequent sets
                    mutableExercises[exerciseIndex] = innerExState.copy(sets = mutableSets.mapIndexed { idx, s -> s.copy(setNumber = idx + 1) })
                    curr.copy(exercises = mutableExercises)
                }

                // Update renumbered sets in database
                val left = _state.value.exercises[exerciseIndex]
                left.sets.filter { it.id != null }.forEach { workoutRepository.updateSet(it.toLogEntity(sessionId ?: 0, left, left.executionOrder)) }
            }
        }
    }

    /**
     * What an exercise of the routine is left with once the set at [setIndex] is removed: all its sets for a plain one,
     * the sets of that block for an advanced one. Null when its rows tell it all (swapped-in or added exercises, extra sets).
     */
    private fun setCountAfterRemoving(sessionId: Int, exState: WorkoutExerciseState, setIndex: Int): SessionSetCountEntity? {
        val plan = exState.planDetails?.takeIf { exState.swappedExerciseId == null && !exState.isCardio } ?: return null
        val removed = exState.sets.getOrNull(setIndex) ?: return null
        val left = exState.sets.filterIndexed { index, _ -> index != setIndex }
        if (!exState.isAdvanced) return SessionSetCountEntity(sessionId, plan.id, SessionSetCountEntity.PLAIN, left.size)
        val block = removed.prescription?.blockIndex?.takeIf { !removed.isExtra } ?: return null
        return SessionSetCountEntity(sessionId, plan.id, block, left.count { !it.isExtra && it.prescription?.blockIndex == block })
    }

    fun updateSessionName(newName: String) {
        val sessionId = _state.value.sessionId ?: return
        modelScope.launch {
            val session = workoutRepository.getSessionWithSets(sessionId).firstOrNull()?.session ?: return@launch
            val plan = workoutRepository.getPlanOnce(session.planId)
            // What the dialog was filled with (see WorkoutState.editableName)
            val shown = _state.value.editableName
            // The dialog comes filled with the current name: left as it is (or emptied), the workout keeps following its routine
            val note = plan?.let { SessionName.toSave(newName, shown, session.noteSessione, it.nome) }
                ?: newName.trim().ifEmpty { null }
            // Only the name: the timers of the running workout are written to the same row meanwhile
            workoutRepository.updateSessionName(sessionId, note)
            // Nothing of its own: the routine's name, or for a quick workout what it holds (WorkoutState.title)
            val planName = note ?: if (_state.value.isQuickWorkout) workoutText().quickWorkout else plan?.nome ?: _state.value.planName
            _state.update { it.copy(planName = planName, ownName = note) }
        }
    }

    /**
     * Marks the running workout as a deload, or back to a normal one (see DeloadRules): saved on the session at once,
     * and the weights still at the last normal workout's go to the deload share of it (and back).
     */
    fun setDeload(deload: Boolean) {
        val sessionId = _state.value.sessionId ?: return
        if (_state.value.isDeload == deload) return
        _state.update { it.copy(isDeload = deload) }
        modelScope.launch {
            workoutRepository.setSessionDeload(sessionId, deload)
        }
        rescaleForDeload(deload, null)
    }

    /** Applies [DeloadWeights] to every exercise (or the one at [onlyIndex]) and saves the sets it changed. */
    private fun rescaleForDeload(deload: Boolean, onlyIndex: Int?) {
        var changed: List<Int> = emptyList()
        _state.update { curr ->
            val result = DeloadWeights.apply(curr.exercises, deload, curr.deloadPercent, curr.weightUnit, curr.loadRoundingIncrement, onlyIndex)
            changed = result.changedIndices
            curr.copy(exercises = result.exercises)
        }
        val curr = _state.value
        val sessionId = curr.sessionId ?: return
        changed.forEach { index ->
            val exState = curr.exercises.getOrNull(index) ?: return@forEach
            val saved = exState.sets.filter { it.id != null && !it.isCompleted }
            saved.forEach { saveRow(it.toLogEntity(sessionId, exState, exState.executionOrder)) }
            // Sets with no row yet would be rebuilt at the normal weight on resume: give them one
            persistPendingSets(index)
        }
    }

    private var cardioTimerJob: Job? = null

    private fun saveCardioTimerToSession(seconds: Int, running: Boolean, paused: Boolean, startedAt: Long?) {
        val sessionId = _state.value.sessionId ?: return
        modelScope.launch { writingRows { workoutRepository.updateCardioTimer(sessionId, seconds, running, paused, startedAt) } }
    }

    private fun clearCardioTimerInSession() {
        saveCardioTimerToSession(0, false, false, null)
    }

    fun restartCardioTimerIfNeeded() {
        val state = _state.value
        if (state.cardioTimerRunning && !state.cardioTimerPaused && cardioTimerJob?.isActive != true) {
            val currentEx = state.currentExercise
            if (currentEx != null && currentEx.isCardio && !currentEx.isCardioCompleted) {
                val now = nowMillis()
                _state.update { it.copy(cardioTimerStartedAt = now) }
                saveCardioTimerToSession(state.cardioTimerBaseSeconds, true, false, now)
                startCardioTimer()
            }
        }
    }

    fun startCardioTimer() {
        val currState = _state.value
        val sessionId = currState.sessionId ?: return
        val currentEx = currState.currentExercise ?: return
        if (!currentEx.isCardio) return
        if (currentEx.isCardioCompleted) return

        val now = nowMillis()

        if (currState.cardioTimerPaused) {
            val baseSeconds = currState.cardioTimerSeconds
            _state.update { it.copy(cardioTimerRunning = true, cardioTimerPaused = false, cardioTimerStartedAt = now, cardioTimerBaseSeconds = baseSeconds) }
            saveCardioTimerToSession(baseSeconds, true, false, now)
        } else if (!currState.cardioTimerRunning) {
            val initialSeconds = currentEx.cardioElapsedSeconds
            modelScope.launch {
                writingRows {
                    val existingLogId = currentEx.activeCardioSet?.let { cardioLogIdOf(currState.currentExerciseIndex, it) }
                    val logId: Int
                    if (existingLogId != null && existingLogId > 0) {
                        logId = existingLogId
                        // An exercise added during the workout has its log from the start: starting it is what ranks it
                        assignExecutionRank(sessionId, currState.currentExerciseIndex, currentEx)
                    } else {
                        val order = assignExecutionRank(sessionId, currState.currentExerciseIndex, currentEx)
                        val newLog = com.emanuel5014.trainable.data.local.entity.CardioLogEntity(
                            sessionId = sessionId,
                            categoria = currentEx.exercise.nome,
                            distanza = currentEx.cardioDistanceKm,
                            durataSecondi = initialSeconds,
                            durataTargetSecondi = currentEx.cardioDurataTargetSeconds,
                            timestamp = nowMillis(),
                            ordineEsercizio = order,
                            isCompleted = false,
                            numeroSerie = currentEx.activeCardioSet?.setNumber ?: 1,
                            note = currentEx.activeCardioSet?.note,
                            exerciseId = currentEx.exercise.id
                        )
                        logId = workoutRepository.saveCardioLog(newLog).toInt()
                    }

                    _state.update { state ->
                        val updatedExercises = state.exercises.toMutableList()
                        val idx = state.currentExerciseIndex
                        if (idx in updatedExercises.indices) {
                            updatedExercises[idx] = updatedExercises[idx].withActiveCardioSet { it.copy(id = logId) }
                        }
                        state.copy(
                            exercises = updatedExercises,
                            cardioTimerSeconds = initialSeconds,
                            cardioTimerRunning = true,
                            cardioTimerPaused = false,
                            cardioTimerStartedAt = now,
                            cardioTimerBaseSeconds = initialSeconds
                        )
                    }
                    workoutRepository.updateCardioTimer(sessionId, initialSeconds, true, false, now)
                    writeCardioSets(currState.currentExerciseIndex)
                }
            }
        } else {
            val baseSeconds = currState.cardioTimerBaseSeconds
            _state.update { it.copy(cardioTimerStartedAt = now, cardioTimerBaseSeconds = baseSeconds) }
            saveCardioTimerToSession(baseSeconds, true, false, now)
            
            cardioTimerJob?.cancel()
            cardioTimerJob = modelScope.launch {
                while (true) {
                    delay(1000L)
                    val state = _state.value
                    if (state.cardioTimerRunning && !state.cardioTimerPaused) {
                        val startedAt = state.cardioTimerStartedAt ?: now
                        val elapsed = state.cardioTimerBaseSeconds + ((nowMillis() - startedAt) / 1000).toInt().coerceAtLeast(0)
                        if (maybeAutoPauseCardioAtTarget(elapsed)) break
                        _state.update { s ->
                            val updatedExercises = s.exercises.toMutableList()
                            val idx = s.currentExerciseIndex
                            if (idx in updatedExercises.indices) {
                                updatedExercises[idx] = updatedExercises[idx].withActiveCardioSet { it.copy(elapsedSeconds = elapsed) }
                            }
                            s.copy(
                                cardioTimerSeconds = elapsed,
                                exercises = updatedExercises
                            )
                        }
                    }
                }
            }
            return
        }

        cardioTimerJob?.cancel()
        cardioTimerJob = modelScope.launch {
            while (true) {
                delay(1000L)
                val state = _state.value
                if (state.cardioTimerRunning && !state.cardioTimerPaused) {
                    val startedAt = state.cardioTimerStartedAt ?: continue
                    val elapsed = state.cardioTimerBaseSeconds + ((nowMillis() - startedAt) / 1000).toInt().coerceAtLeast(0)
                    if (maybeAutoPauseCardioAtTarget(elapsed)) break
                    _state.update { s ->
                        val updatedExercises = s.exercises.toMutableList()
                        val idx = s.currentExerciseIndex
                        if (idx in updatedExercises.indices) {
                            updatedExercises[idx] = updatedExercises[idx].withActiveCardioSet { it.copy(elapsedSeconds = elapsed) }
                        }
                        s.copy(
                            cardioTimerSeconds = elapsed,
                            exercises = updatedExercises
                        )
                    }
                }
            }
        }
    }

    /**
     * If auto-stop at target is enabled and [elapsed] reached the cardio target,
     * clamp the timer to the target and pause it. Returns true when auto-paused.
     */
    private fun maybeAutoPauseCardioAtTarget(elapsed: Int): Boolean {
        val state = _state.value
        if (!state.autoStopCardioAtTarget) return false
        val target = state.currentExercise?.cardioDurataTargetSeconds?.takeIf { it > 0 } ?: return false
        if (elapsed < target) return false
        cardioTimerJob?.cancel()
        cardioTimerJob = null
        _state.update { s ->
            val updatedExercises = s.exercises.toMutableList()
            val idx = s.currentExerciseIndex
            if (idx in updatedExercises.indices) {
                updatedExercises[idx] = updatedExercises[idx].withActiveCardioSet { it.copy(elapsedSeconds = target) }
            }
            s.copy(
                cardioTimerSeconds = target,
                cardioTimerRunning = false,
                cardioTimerPaused = true,
                cardioTimerStartedAt = null,
                cardioTimerBaseSeconds = target,
                exercises = updatedExercises
            )
        }
        saveCardioTimerToSession(target, false, true, null)
        return true
    }

    fun pauseCardioTimer() {
        cardioTimerJob?.cancel()
        cardioTimerJob = null
        val elapsed = _state.value.cardioTimerSeconds
        _state.update { it.copy(cardioTimerRunning = false, cardioTimerPaused = true, cardioTimerStartedAt = null) }
        saveCardioTimerToSession(elapsed, false, true, null)
    }

    /** Marks the current cardio exercise as done without running its timer, logging [durationSeconds] and the distance. */
    fun completeCardio(distanzaKm: Float, durationSeconds: Int) = stopCardioTimer(distanzaKm, durationSeconds)

    /** Saves the cardio log with the time on the timer, or with [durationSeconds] when it is given. */
    fun stopCardioTimer(distanzaKm: Float, durationSeconds: Int? = null) {
        cardioTimerJob?.cancel()
        cardioTimerJob = null
        val currState = _state.value
        val sessionId = currState.sessionId ?: return
        val currentEx = currState.currentExercise ?: return
        val doneSet = currentEx.activeCardioSet ?: return

        val elapsed = durationSeconds ?: currState.cardioTimerSeconds
        _state.update { state ->
            val updatedExercises = state.exercises.toMutableList()
            val idx = state.currentExerciseIndex
            if (idx in updatedExercises.indices) {
                updatedExercises[idx] = updatedExercises[idx].withActiveCardioSet {
                    it.copy(elapsedSeconds = elapsed, distanceKm = distanzaKm, isCompleted = true)
                }
            }
            state.copy(
                cardioTimerRunning = false,
                cardioTimerPaused = false,
                cardioTimerSeconds = 0,
                cardioTimerStartedAt = null,
                cardioTimerBaseSeconds = 0,
                exercises = updatedExercises
            )
        }
        clearCardioTimerInSession()

        modelScope.launch {
            writingRows {
                val order = assignExecutionRank(sessionId, currState.currentExerciseIndex, currentEx)
                // Its log may have been written since the tap, by the start of the timer
                val logId = cardioLogIdOf(currState.currentExerciseIndex, doneSet)
                val cardioEntity = com.emanuel5014.trainable.data.local.entity.CardioLogEntity(
                    id = logId ?: 0,
                    sessionId = sessionId,
                    categoria = currentEx.exercise.nome,
                    distanza = distanzaKm,
                    durataSecondi = elapsed,
                    durataTargetSecondi = currentEx.cardioDurataTargetSeconds,
                    timestamp = nowMillis(),
                    ordineEsercizio = order,
                    isCompleted = true,
                    numeroSerie = doneSet.setNumber,
                    note = doneSet.note,
                    rpe = doneSet.rpe,
                    // Also on the update of an existing row: a fresh entity without it would clear the link
                    exerciseId = currentEx.exercise.id
                )
                if (logId != null && logId > 0) {
                    workoutRepository.updateCardioLog(cardioEntity)
                } else {
                    val newId = workoutRepository.saveCardioLog(cardioEntity).toInt()
                    setCardioSetId(currState.currentExerciseIndex, doneSet.setNumber, newId)
                }
                writeCardioSets(currState.currentExerciseIndex)
            }
        }

        val restSeconds = if (currState.restTimerEnabled) (currentEx.customRestSeconds ?: currentEx.planDetails?.recuperoTarget ?: 0) else 0
        if (restSeconds > 0) {
            // The next set of this exercise, or the first of the next one
            val info = buildNextSetLabel()
            if (info != null) {
                startRestTimer(restSeconds, info)
            } else {
                startRestTimer(restSeconds, exerciseName = ExerciseTranslations.translate(currentEx.exercise.nome, _languageCode.value))
            }
        }
    }

    // ---- Cardio sets ----

    private fun updateCardioSets(exerciseIndex: Int, update: (List<CardioSetState>) -> List<CardioSetState>) {
        _state.update { curr ->
            val ex = curr.exercises.getOrNull(exerciseIndex) ?: return@update curr
            val exercises = curr.exercises.toMutableList()
            exercises[exerciseIndex] = ex.copy(cardioSets = update(ex.cardioSets))
            curr.copy(exercises = exercises)
        }
    }

    private fun setCardioSetId(exerciseIndex: Int, setNumber: Int, id: Int) =
        updateCardioSets(exerciseIndex) { sets -> sets.map { if (it.setNumber == setNumber && it.id == null) it.copy(id = id) else it } }

    /** The log of [set] of the cardio exercise at [exerciseIndex], also when it was written after the tap that read [set]. */
    private fun cardioLogIdOf(exerciseIndex: Int, set: CardioSetState): Int? =
        set.id ?: _state.value.exercises.getOrNull(exerciseIndex)?.cardioSets?.firstOrNull { it.setNumber == set.setNumber }?.id

    /** Saves what changed of a cardio [set]; one that has no log yet takes it with it when it gets one. */
    private fun saveCardioSet(exerciseIndex: Int, set: CardioSetState, write: suspend (id: Int) -> Unit) {
        modelScope.launch { writingRows { cardioLogIdOf(exerciseIndex, set)?.let { write(it) } } }
    }

    private suspend fun persistCardioSets(exerciseIndex: Int) = writingRows { writeCardioSets(exerciseIndex) }

    /**
     * Gives every set of the cardio exercise that has none its log. Once one set of an exercise has a log they all
     * have one, so a workout that is reopened finds exactly the sets it had (sets added or removed included) instead
     * of the plan's count. Call it with [setRowsLock] held.
     */
    private suspend fun writeCardioSets(exerciseIndex: Int) {
        val state = _state.value
        val sessionId = state.sessionId ?: return
        val ex = state.exercises.getOrNull(exerciseIndex)?.takeIf { it.isCardio } ?: return
        ex.cardioSets.filter { it.id == null }.forEach { set ->
            val id = workoutRepository.saveCardioLog(
                CardioLogEntity(
                    sessionId = sessionId,
                    categoria = ex.exercise.nome,
                    distanza = set.distanceKm,
                    durataSecondi = set.elapsedSeconds,
                    timestamp = nowMillis(),
                    ordineEsercizio = ex.executionOrder,
                    durataTargetSecondi = ex.cardioDurataTargetSeconds,
                    isCompleted = false,
                    numeroSerie = set.setNumber,
                    note = set.note,
                    rpe = set.rpe,
                    exerciseId = ex.exercise.id
                )
            ).toInt()
            setCardioSetId(exerciseIndex, set.setNumber, id)
        }
    }

    /** One more set of the cardio exercise, with the same targets; a done exercise goes back to its timer. */
    fun addCardioSet(exerciseIndex: Int) {
        val ex = _state.value.exercises.getOrNull(exerciseIndex)?.takeIf { it.isCardio } ?: return
        updateCardioSets(exerciseIndex) { it + CardioSetState(setNumber = ex.cardioSets.size + 1) }
        modelScope.launch { persistCardioSets(exerciseIndex) }
    }

    /** Removes a cardio set (never the last one, nor the one whose timer is running) and numbers the rest again. */
    fun removeCardioSet(exerciseIndex: Int, setIndex: Int) {
        val state = _state.value
        val ex = state.exercises.getOrNull(exerciseIndex) ?: return
        if (ex.cardioSets.size <= 1) return
        val removed = ex.cardioSets.getOrNull(setIndex) ?: return
        val onTimer = setIndex == ex.activeCardioSetIndex && exerciseIndex == state.currentExerciseIndex &&
            (state.cardioTimerRunning || state.cardioTimerPaused)
        if (onTimer) return
        val remaining = ex.cardioSets.filterIndexed { i, _ -> i != setIndex }.mapIndexed { i, set -> set.copy(setNumber = i + 1) }
        updateCardioSets(exerciseIndex) { remaining }
        modelScope.launch {
            writingRows {
                removed.id?.let { id ->
                    state.sessionId?.let { sessionId ->
                        workoutRepository.deleteCardioLog(
                            CardioLogEntity(id = id, sessionId = sessionId, categoria = ex.exercise.nome, distanza = 0f, durataSecondi = 0, timestamp = 0L, exerciseId = ex.exercise.id)
                        )
                    }
                }
                remaining.forEach { set -> set.id?.let { workoutRepository.updateCardioSetNumber(it, set.setNumber) } }
                // A planned set removed before it had a log would otherwise come back with the plan's count
                writeCardioSets(exerciseIndex)
            }
        }
    }

    /** Corrects a cardio set that was already done. */
    fun editCardioSet(exerciseIndex: Int, setIndex: Int, seconds: Int, distanceKm: Float, note: String?, rpe: Float?) {
        val set = _state.value.exercises.getOrNull(exerciseIndex)?.cardioSets?.getOrNull(setIndex) ?: return
        val cleanNote = note?.trim()?.ifBlank { null }
        updateCardioSets(exerciseIndex) { sets ->
            sets.toMutableList().also { it[setIndex] = set.copy(elapsedSeconds = seconds, distanceKm = distanceKm, note = cleanNote, rpe = rpe) }
        }
        saveCardioSet(exerciseIndex, set) { workoutRepository.updateCardioSetValues(it, seconds, distanceKm, cleanNote, rpe) }
    }

    /** How hard a cardio set felt; one that has no log yet takes it with it when it gets one. */
    fun updateCardioSetRpe(exerciseIndex: Int, setIndex: Int, rpe: Float?) {
        val set = _state.value.exercises.getOrNull(exerciseIndex)?.cardioSets?.getOrNull(setIndex) ?: return
        updateCardioSets(exerciseIndex) { sets -> sets.toMutableList().also { it[setIndex] = set.copy(rpe = rpe) } }
        saveCardioSet(exerciseIndex, set) { workoutRepository.updateCardioRpe(it, rpe) }
    }

    /** The note of a cardio set; one that has no log yet takes it with it when it gets one. */
    fun updateCardioSetNote(exerciseIndex: Int, setIndex: Int, note: String) {
        val set = _state.value.exercises.getOrNull(exerciseIndex)?.cardioSets?.getOrNull(setIndex) ?: return
        // As typed while it is being written, so a space between two words is not lost; trimmed where it is stored
        updateCardioSets(exerciseIndex) { sets -> sets.toMutableList().also { it[setIndex] = set.copy(note = note.ifBlank { null }) } }
        saveCardioSet(exerciseIndex, set) { workoutRepository.updateCardioNote(it, note.trim().ifBlank { null }) }
    }

    private var setTimerJob: Job? = null

    private fun saveSetTimerToSession(seconds: Int, running: Boolean, paused: Boolean, startedAt: Long?) {
        modelScope.launch {
            _state.value.sessionId?.let { sessionId ->
                workoutRepository.updateSetTimer(sessionId, seconds, running, paused, startedAt)
            }
        }
    }

    private fun clearSetTimerInSession() {
        saveSetTimerToSession(0, false, false, null)
    }

    fun restartSetTimerIfNeeded() {
        val state = _state.value
        if (state.setTimerRunning && !state.setTimerPaused) {
            val now = nowMillis()
            val startedAt = state.setTimerStartedAt ?: now
            val elapsed = state.setTimerBaseSeconds + ((now - startedAt) / 1000).toInt().coerceAtLeast(0)
            _state.update { 
                it.copy(
                    setTimerSeconds = elapsed,
                    setTimerBaseSeconds = elapsed,
                    setTimerStartedAt = now
                ) 
            }
            saveSetTimerToSession(elapsed, true, false, now)
            val emomRun = _state.value.emomRun
            if (emomRun != null && handleEmomTick(emomRun, elapsed)) return
            if (setTimerJob?.isActive != true) {
                startSetTimer()
            }
        }
    }

    fun startSetTimer() {
        val currState = _state.value
        val now = nowMillis()
        val baseSeconds = currState.setTimerSeconds

        _state.update { 
            it.copy(
                setTimerRunning = true, 
                setTimerPaused = false, 
                setTimerStartedAt = now, 
                setTimerBaseSeconds = baseSeconds,
                setTimerSeconds = baseSeconds
            ) 
        }
        saveSetTimerToSession(baseSeconds, true, false, now)

        setTimerJob?.cancel()
        setTimerJob = modelScope.launch {
            while (true) {
                delay(setTimerTickDelay())
                val state = _state.value
                if (state.setTimerRunning && !state.setTimerPaused) {
                    val startedAt = state.setTimerStartedAt ?: continue
                    val elapsed = state.setTimerBaseSeconds + ((nowMillis() - startedAt) / 1000).toInt().coerceAtLeast(0)
                    if (maybeAutoPauseSetTimerAtTarget(elapsed)) break
                    _state.update { s ->
                        s.copy(setTimerSeconds = elapsed)
                    }
                    val emomRun = _state.value.emomRun
                    if (emomRun != null) {
                        if (handleEmomTick(emomRun, elapsed)) break
                        // The live bar fills second by second; older versions count down on their own.
                        if (workoutTimers.isLiveNotificationSupported() && emomLastNotifiedElapsed != elapsed) {
                            refreshEmomNotification(scheduleAlarm = false)
                        }
                    }
                }
            }
        }
    }

    /**
     * A plain one-second tick. An EMOM run needs its rounds to start on the dot, so its ticks
     * are aligned to the whole seconds of the clock instead.
     */
    private fun setTimerTickDelay(): Long {
        val state = _state.value
        val startedAt = state.setTimerStartedAt
        if (state.emomRun == null || startedAt == null) return 1000L
        val intoSecond = (nowMillis() - startedAt).mod(1000L)
        return 1000L - intoSecond + 5L
    }

    private fun activeTimeWeightTargetSeconds(): Int? {
        val ex = _state.value.currentExercise ?: return null
        if (!ex.isTimed) return null
        val activeSet = ex.sets.firstOrNull { !it.isCompleted } ?: return null
        return (activeSet.timeSeconds ?: ex.timeTargetSeconds)?.takeIf { it > 0 }
    }

    /**
     * If auto-stop at target is enabled and [elapsed] reached the active set target,
     * clamp the timer to the target and pause it. Returns true when auto-paused.
     */
    private fun maybeAutoPauseSetTimerAtTarget(elapsed: Int): Boolean {
        if (!_state.value.autoStopTimeWeightAtTarget) return false
        val target = activeTimeWeightTargetSeconds() ?: return false
        if (elapsed < target) return false
        if (autoAdvanceEnabled()) {
            // Auto-advance: the set is done at its target, logged with the reps it shows, and its rest starts
            val state = _state.value
            val exercise = state.currentExercise
            val setIndex = exercise?.sets?.indexOfFirst { !it.isCompleted } ?: -1
            if (exercise != null && setIndex >= 0) {
                _state.update { it.copy(setTimerSeconds = target) }
                finishSetTimer(state.currentExerciseIndex, setIndex, exercise.sets[setIndex].weight)
                return true
            }
        }
        setTimerJob?.cancel()
        setTimerJob = null
        _state.update {
            it.copy(
                setTimerRunning = false,
                setTimerPaused = true,
                setTimerSeconds = target,
                setTimerBaseSeconds = target,
                setTimerStartedAt = null
            )
        }
        saveSetTimerToSession(target, false, true, null)
        return true
    }

    fun pauseSetTimer() {
        stopAutoAdvance()
        setTimerJob?.cancel()
        setTimerJob = null
        val elapsed = _state.value.setTimerSeconds
        _state.update { it.copy(setTimerRunning = false, setTimerPaused = true, setTimerStartedAt = null, setTimerBaseSeconds = elapsed) }
        saveSetTimerToSession(elapsed, false, true, null)
    }

    /** The reset button: the lifter takes over, so an auto-advance chain stops too. */
    fun resetSetTimer() {
        stopAutoAdvance()
        clearSetTimer()
    }

    private fun clearSetTimer() {
        setTimerJob?.cancel()
        setTimerJob = null
        _state.update { it.copy(setTimerRunning = false, setTimerPaused = false, setTimerSeconds = 0, setTimerStartedAt = null, setTimerBaseSeconds = 0) }
        clearSetTimerInSession()
    }

    fun finishSetTimer(exerciseIndex: Int, setIndex: Int, weight: Float) {
        val elapsed = _state.value.setTimerSeconds
        val ex = _state.value.exercises.getOrNull(exerciseIndex)
        val set = ex?.sets?.getOrNull(setIndex)
        val targetSeconds = set?.timeSeconds ?: ex?.timeTargetSeconds ?: 45
        val finalDuration = if (elapsed > 0) elapsed else targetSeconds

        clearSetTimer()
        updateSetState(exerciseIndex, setIndex) { it.copy(weight = weight, timeSeconds = finalDuration) }
        toggleSetComplete(exerciseIndex, setIndex)
        // Done at the target or by the button, a timed set goes on to its rest and the next set by itself
        armAutoAdvance(exerciseIndex, setIndex)
    }

    fun skipTimerAndLogSet(exerciseIndex: Int, setIndex: Int, weight: Float, durationSeconds: Int) {
        clearSetTimer()
        updateSetState(exerciseIndex, setIndex) { it.copy(weight = weight, timeSeconds = durationSeconds) }
        toggleSetComplete(exerciseIndex, setIndex)
    }

    // ---- Auto-advance (issue #65) ----
    // A timed set done at its target (or by its button) is logged, its rest runs, and the next timed set starts
    // when the rest ends. With no rest in between (inside a superset round) a short get-ready comes first. The chain
    // stops wherever the lifter takes over (pause, reset, skipped rest, an unticked set) and before any set that does
    // not run on the set timer. AutoAdvance holds the decisions.

    private var autoAdvanceJob: Job? = null

    private fun autoAdvanceEnabled(): Boolean {
        val state = _state.value
        return state.autoStopTimeWeightAtTarget && state.autoAdvanceTimedSets && state.emomRun == null && !state.isFinishing
    }

    /** The set the chain would start now, or null where it stops. */
    private fun autoAdvanceTarget(): AutoAdvance.Target? {
        val state = _state.value
        val exercises = state.exercises.map { ex ->
            AutoAdvance.Exercise(
                runsOnSetTimer = ex.isTimed && !ex.isCardio,
                sets = ex.sets.map { AutoAdvance.Set(done = it.isCompleted, emom = it.isEmom) }
            )
        }
        return AutoAdvance.next(exercises, state.currentExerciseIndex)
    }

    private fun stopAutoAdvance() {
        autoAdvanceJob?.cancel()
        autoAdvanceJob = null
        if (_state.value.autoAdvanceChain) _state.update { it.copy(autoAdvanceChain = false) }
    }

    /** The set at [setIndex] was just finished on its timer: the chain goes on from it. */
    private fun armAutoAdvance(exerciseIndex: Int, setIndex: Int) {
        if (!autoAdvanceEnabled()) return
        _state.update { it.copy(autoAdvanceChain = true) }
        autoAdvanceJob?.cancel()
        autoAdvanceJob = modelScope.launch {
            // toggleSetComplete logs the set and starts its rest in a coroutine of its own: wait for it
            val logged = withTimeoutOrNull(5_000L) {
                _state.first { it.exercises.getOrNull(exerciseIndex)?.sets?.getOrNull(setIndex)?.isCompleted == true }
            }
            if (logged == null) return@launch stopAutoAdvance()
            // A superset moves on to its next exercise just after the tick
            delay(AutoAdvance.SETTLE_MILLIS)
            // A rest is running: its end takes the chain on (handleTimerFinished)
            if (_state.value.restTimerEndTime != null) return@launch
            if (autoAdvanceTarget() == null) return@launch stopAutoAdvance()
            repeat(AutoAdvance.LEAD_IN_SECONDS) {
                emomCue(EmomCue.TICK)
                delay(1000L)
            }
            emomCue(EmomCue.GO)
            startAutoAdvanceSet(lateMillis = 0L)
        }
    }

    /** Starts the chain's next set on the set timer, [lateMillis] after it was due. */
    private fun startAutoAdvanceSet(lateMillis: Long) {
        if (!_state.value.autoAdvanceChain) return
        if (!autoAdvanceEnabled()) return stopAutoAdvance()
        val state = _state.value
        // The lifter started the set already: the chain goes on when it reaches its target
        if (state.setTimerRunning) return
        if (state.setTimerPaused) return stopAutoAdvance()
        val target = autoAdvanceTarget() ?: return stopAutoAdvance()
        if (target.exerciseIndex != state.currentExerciseIndex) {
            restFocus = null
            _state.update { it.copy(currentExerciseIndex = target.exerciseIndex) }
        }
        val targetSeconds = activeTimeWeightTargetSeconds() ?: return stopAutoAdvance()
        val start = AutoAdvance.startSeconds(lateMillis, targetSeconds) ?: return stopAutoAdvance()
        _state.update { it.copy(setTimerSeconds = start, setTimerBaseSeconds = start) }
        startSetTimer()
    }

    // ---- EMOM ----
    // An EMOM run lives on the set timer: it counts up from EmomClock.START_ELAPSED (a get-ready
    // countdown) and every 60 s from zero a new round starts. Pause, resume, persistence and
    // keeping the screen on all come from the set timer; the run only adds what each minute means.
    // An ongoing notification (a live update from Android 16) counts down to the next round, and an
    // exact alarm per round keeps the run on time while the screen is off.

    /** Last minute of the clock whose boundary was handled; -1 is the lead-in. */
    private var emomLastMinute = EmomClock.minuteIndex(EmomClock.START_ELAPSED)
    private var emomLastCueElapsed: Int? = null
    private var emomLastNotifiedElapsed: Int? = null
    /** Sets of the run already sent to be logged, so a round is never logged twice. */
    private val emomRequested = mutableSetOf<Int>()

    /** Starts the EMOM run at the next set, or resumes a paused one. */
    fun startEmom() {
        val state = _state.value
        if (state.emomRun != null) {
            startSetTimer()
            refreshEmomNotification()
            return
        }
        val exerciseIndex = state.currentExerciseIndex
        val exercise = state.currentExercise ?: return
        val startIndex = exercise.emomStartIndex ?: return
        val rounds = EmomClock.runLength(exercise.sets.map { it.isEmom }, startIndex)
        stopAutoAdvance()
        stopRestTimer()
        resetEmomTracking()
        _state.update {
            it.copy(
                emomRun = EmomRun(exerciseIndex, startIndex, rounds),
                setTimerSeconds = EmomClock.START_ELAPSED,
                setTimerBaseSeconds = EmomClock.START_ELAPSED
            )
        }
        startSetTimer()
        refreshEmomNotification()
    }

    fun pauseEmom() {
        if (_state.value.emomRun == null) return
        pauseSetTimer()
        workoutTimers.cancelEmomBoundaryAlarm()
        refreshEmomNotification(scheduleAlarm = false)
    }

    /** Ends the run, leaving the sets not logged yet to do. */
    fun stopEmom() {
        if (_state.value.emomRun != null) endEmomRun(completed = false)
    }

    /** The lifter is done with the round on the clock: log it and rest until the next minute. */
    fun completeEmomRound() {
        val state = _state.value
        val run = state.emomRun ?: return
        if (!state.setTimerRunning) return
        val minute = EmomClock.minuteIndex(state.setTimerSeconds)
        if (minute !in 0 until run.roundCount) return
        logEmomSet(run, run.startSetIndex + minute)
        if (minute == run.roundCount - 1) {
            // Nothing is left to wait for after the last round.
            endEmomRun(completed = true, byClock = false)
        } else {
            refreshEmomNotification(phaseOverride = EmomPhase.Rest, scheduleAlarm = false)
        }
    }

    /**
     * After the workout is reopened an EMOM run that was on the clock comes back paused before the
     * next set, ready to start again with a fresh get-ready countdown.
     */
    private fun parkEmomRun(exerciseIndex: Int, exercise: WorkoutExerciseState) {
        val startIndex = exercise.emomStartIndex ?: return
        val rounds = EmomClock.runLength(exercise.sets.map { it.isEmom }, startIndex)
        resetEmomTracking()
        _state.update {
            it.copy(
                emomRun = EmomRun(exerciseIndex, startIndex, rounds),
                setTimerRunning = false,
                setTimerPaused = true,
                setTimerSeconds = EmomClock.START_ELAPSED,
                setTimerBaseSeconds = EmomClock.START_ELAPSED,
                setTimerStartedAt = null
            )
        }
        saveSetTimerToSession(EmomClock.START_ELAPSED, false, true, null)
    }

    private fun resetEmomTracking() {
        emomLastMinute = EmomClock.minuteIndex(EmomClock.START_ELAPSED)
        emomLastCueElapsed = null
        emomLastNotifiedElapsed = null
        emomRequested.clear()
    }

    /**
     * Applies what the clock reading [elapsed] means for the run: the minute that just ended gets
     * its round logged when the lifter did not, the next round is announced, and the last seconds
     * before a round tick. Returns true when the run is over.
     */
    private fun handleEmomTick(run: EmomRun, elapsed: Int): Boolean {
        val minute = EmomClock.minuteIndex(elapsed)
        var roundStarted = false
        while (emomLastMinute < minute) {
            emomLastMinute++
            if (emomLastMinute >= 1) logEmomSet(run, run.startSetIndex + emomLastMinute - 1)
            if (emomLastMinute >= run.roundCount) {
                endEmomRun(completed = true)
                return true
            }
            roundStarted = true
        }
        when {
            roundStarted -> {
                emomCue(EmomCue.GO)
                refreshEmomNotification()
            }
            EmomClock.isCountdownTick(elapsed) && elapsed != emomLastCueElapsed ->
                emomCue(EmomCue.TICK)
        }
        emomLastCueElapsed = elapsed
        return false
    }

    /**
     * Catches the run up with the wall clock, for when a round alarm wakes the app while the screen
     * is off and the one-second ticks are not running.
     */
    private fun syncEmomClock() {
        val state = _state.value
        val run = state.emomRun ?: return
        val startedAt = state.setTimerStartedAt ?: return
        if (!state.setTimerRunning || state.setTimerPaused) return
        // A little tolerance: the alarm may land a few milliseconds before the clock reads the boundary.
        val elapsed = state.setTimerBaseSeconds + ((nowMillis() - startedAt + 250L) / 1000).toInt().coerceAtLeast(0)
        _state.update { it.copy(setTimerSeconds = elapsed) }
        handleEmomTick(run, elapsed)
    }

    private fun logEmomSet(run: EmomRun, setIndex: Int) {
        val set = _state.value.exercises.getOrNull(run.exerciseIndex)?.sets?.getOrNull(setIndex) ?: return
        if (set.isCompleted || !emomRequested.add(setIndex)) return
        toggleSetComplete(run.exerciseIndex, setIndex)
    }

    /** Ends the run. [byClock] tells whether the minutes ran out, in which case the lifter is told in a notification. */
    private fun endEmomRun(completed: Boolean, byClock: Boolean = completed) {
        val state = _state.value
        val exercise = state.emomRun?.let { state.exercises.getOrNull(it.exerciseIndex) }
        resetEmomTracking()
        clearSetTimer()
        _state.update { it.copy(emomRun = null) }
        if (completed && byClock && exercise != null && emomNotificationsAllowed()) {
            val words = workoutText()
            workoutTimers.showEmomFinished(
                words.emomFinishedTitle,
                words.emomFinished(ExerciseTranslations.translate(exercise.exercise.nome, _languageCode.value))
            )
        } else {
            workoutTimers.cancelEmom()
        }
        if (completed) emomCue(EmomCue.DONE)
    }

    private fun emomCue(cue: EmomCue) {
        if (_state.value.hapticEnabled) workoutTimers.vibrateEmomCue(cue)
    }

    private fun emomNotificationsAllowed(): Boolean =
        _state.value.timerNotificationsEnabled && workoutTimers.hasNotificationPermission()

    /**
     * Posts the EMOM notification for the run as it stands and, unless told otherwise, schedules the
     * alarm for the next round. [phaseOverride] covers the instant after DONE, before the logged
     * set shows up in the state.
     */
    private fun refreshEmomNotification(phaseOverride: EmomPhase? = null, scheduleAlarm: Boolean = true) {
        if (!emomNotificationsAllowed()) return
        val state = _state.value
        val run = state.emomRun ?: return
        val exercise = state.exercises.getOrNull(run.exerciseIndex) ?: return
        val elapsed = state.setTimerSeconds
        emomLastNotifiedElapsed = elapsed

        val roundsLogged = (run.startSetIndex until run.startSetIndex + run.roundCount)
            .count { exercise.sets.getOrNull(it)?.isCompleted == true }
        val snapshot = EmomClock.snapshot(elapsed, started = true, roundsLogged = roundsLogged, totalRounds = run.roundCount)
        val phase = phaseOverride ?: snapshot.phase
        val paused = !state.setTimerRunning

        val words = workoutText()
        val unit = state.weightUnit
        val maxLabel = words.max
        val offset = EmomClock.focusOffset(snapshot.copy(phase = phase))
        val focus = exercise.sets.getOrNull(run.startSetIndex + offset)?.takeIf { offset < run.roundCount }
        val following = exercise.sets.getOrNull(run.startSetIndex + offset + 1)?.takeIf { offset + 1 < run.roundCount }
        val name = ExerciseTranslations.translate(exercise.exercise.nome, _languageCode.value)
        val round = (offset + 1).coerceIn(1, run.roundCount)

        val title = when {
            paused -> words.emomPaused(round, run.roundCount)
            phase == EmomPhase.LeadIn -> words.emomGetReady
            phase == EmomPhase.Rest -> words.emomRest(round, run.roundCount)
            else -> words.emomWork(round, run.roundCount)
        }
        val text = when {
            focus == null -> name
            phase == EmomPhase.Rest ->
                words.emomNext(name, focus.setNumber, focus.loadText(unit, maxLabel))
            else ->
                words.emomSet(name, focus.setNumber, focus.loadText(unit, maxLabel))
        }
        val detail = following?.let { words.emomThen(it.loadText(unit, maxLabel)) }

        fun button(action: EmomAction, label: String) =
            EmomNotificationAction(action, label)
        val actions = when {
            paused -> listOf(
                button(EmomAction.RESUME, words.emomResume),
                button(EmomAction.STOP, words.emomStop)
            )
            phase == EmomPhase.Work -> listOf(
                button(EmomAction.DONE, words.emomDone),
                button(EmomAction.PAUSE, words.emomPause)
            )
            else -> listOf(button(EmomAction.PAUSE, words.emomPause))
        }

        val startedAt = state.setTimerStartedAt
        val countdownEndsAt = if (paused || startedAt == null) null else {
            startedAt + (EmomClock.nextRoundAt(elapsed) - state.setTimerBaseSeconds) * 1000L
        }
        workoutTimers.showEmomNotification(
            EmomNotificationInfo(
                title = title,
                text = text,
                detail = detail,
                countdownEndsAt = countdownEndsAt,
                runElapsedSeconds = elapsed.coerceAtLeast(0),
                rounds = run.roundCount,
                actions = actions
            )
        )
        if (scheduleAlarm && countdownEndsAt != null) workoutTimers.scheduleEmomBoundaryAlarm(countdownEndsAt)
    }

    fun close() {
        // A run left behind no longer ticks, so its notification and round alarm must not outlive the screen.
        workoutTimers.cancelEmom()
    }

    fun updateSetTimeSeconds(exerciseIndex: Int, setIndex: Int, seconds: Int) {
        val exState = _state.value.exercises.getOrNull(exerciseIndex) ?: return
        val setState = exState.sets.getOrNull(setIndex) ?: return
        if (setState.id != null) {
            saveRow(
                SetLogEntity(
                    id = setState.id!!,
                    sessionId = _state.value.sessionId ?: 0,
                    exerciseId = exState.exercise.id,
                    equipmentId = exState.equipmentId,
                    pesoSollevato = setState.weight,
                    repsEffettive = setState.reps,
                    numeroSerie = setState.setNumber,
                    isWarmup = setState.isWarmup,
                    note = setState.note,
                    supersetId = exState.supersetId,
                    isCompleted = setState.isCompleted,
                    ordineEsercizio = exState.executionOrder,
                    restTimerSeconds = exState.customRestSeconds,
                    durataSecondi = seconds
                ).withSnapshot(setState)
            )
        }
        updateSetState(exerciseIndex, setIndex) { it.copy(timeSeconds = seconds) }
    }
}
