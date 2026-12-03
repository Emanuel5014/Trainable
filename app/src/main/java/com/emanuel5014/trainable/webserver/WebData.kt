package com.emanuel5014.trainable.webserver

import android.content.Context
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.data.local.entity.ExerciseEntity
import com.emanuel5014.trainable.data.local.entity.SessionTagEntity
import com.emanuel5014.trainable.data.local.entity.WorkoutPlanEntity
import com.emanuel5014.trainable.data.local.entity.WorkoutSessionEntity
import com.emanuel5014.trainable.data.local.entity.isSystemPlan
import com.emanuel5014.trainable.data.local.entity.isInParts
import com.emanuel5014.trainable.data.local.relation.PlanWithDetails
import com.emanuel5014.trainable.data.local.relation.SessionWithDetails
import com.emanuel5014.trainable.data.local.relation.SessionWithPlanName
import com.emanuel5014.trainable.data.repository.AnalyticsRepository
import com.emanuel5014.trainable.data.repository.ExerciseMergeRepository
import com.emanuel5014.trainable.data.repository.ExerciseRepository
import com.emanuel5014.trainable.data.repository.OneRepMaxRepository
import com.emanuel5014.trainable.data.repository.PlanRepository
import com.emanuel5014.trainable.data.repository.UserPreferencesRepository
import com.emanuel5014.trainable.data.repository.UserRepository
import com.emanuel5014.trainable.data.repository.WorkoutRepository
import com.emanuel5014.trainable.domain.exercise.ExerciseHistory
import com.emanuel5014.trainable.domain.exercise.ExerciseTraits
import com.emanuel5014.trainable.domain.exercise.ProgressMetric
import com.emanuel5014.trainable.domain.exercise.RecordValue
import com.emanuel5014.trainable.domain.compare.Trend
import com.emanuel5014.trainable.domain.prescription.PrescriptionFormatter
import com.emanuel5014.trainable.domain.prescription.ResolvedPrescription
import com.emanuel5014.trainable.domain.session.WorkoutTitle
import com.emanuel5014.trainable.domain.weekStartMillis
import com.emanuel5014.trainable.ui.components.prescriptionLabels
import com.emanuel5014.trainable.ui.screens.dashboard.DashboardData
import com.emanuel5014.trainable.ui.screens.dashboard.DashboardState
import com.emanuel5014.trainable.ui.screens.dashboard.LiveWorkoutSnapshot
import com.emanuel5014.trainable.ui.screens.dashboard.RestButton
import com.emanuel5014.trainable.ui.screens.dashboard.firstDayOfWeek
import com.emanuel5014.trainable.ui.screens.exercise.ExerciseDetailState
import com.emanuel5014.trainable.ui.screens.history.historyRowSummary
import com.emanuel5014.trainable.ui.screens.history.title
import com.emanuel5014.trainable.ui.screens.routines.RoutineDetailState
import com.emanuel5014.trainable.ui.screens.routines.RoutinesState
import com.emanuel5014.trainable.util.AppLocaleManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withTimeout
import kotlin.time.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn
import javax.inject.Inject
import javax.inject.Singleton

/** What the pages read. An interface so the routes are tested with fake data. Null: no such item. */
interface WebDataSource {
    suspend fun overview(): WebOverview
    suspend fun exercises(): List<WebExercise>
    suspend fun exercise(id: Int): WebExerciseDetail?
    suspend fun routines(): WebRoutines
    suspend fun routine(id: Int): WebRoutineDetail?
}

/**
 * The app's data for the web pages, computed by the same shared code the app's screens use (their state holders,
 * run for the length of one request), so the page and the phone always show the same numbers.
 */
@Singleton
class AppWebData @Inject constructor(
    @ApplicationContext private val context: Context,
    private val workoutRepository: WorkoutRepository,
    private val exerciseRepository: ExerciseRepository,
    private val mergeRepository: ExerciseMergeRepository,
    private val analyticsRepository: AnalyticsRepository,
    private val userRepository: UserRepository,
    private val planRepository: PlanRepository,
    private val oneRepMaxRepository: OneRepMaxRepository,
    private val prefs: UserPreferencesRepository,
    private val locale: AppLocaleManager
) : WebDataSource {

    private val zone get() = TimeZone.currentSystemDefault()

    /** Runs [block] with a scope that lives only for this request: the state holders it starts stop with it. */
    private suspend fun <T> withRequestScope(block: suspend (CoroutineScope) -> T): T {
        val job = SupervisorJob()
        try {
            return withTimeout(15_000) { block(CoroutineScope(Dispatchers.Default + job)) }
        } finally {
            job.cancel()
        }
    }

    private suspend fun lang() = locale.getResolvedLanguage()

    // region Overview

    override suspend fun overview(): WebOverview = withRequestScope { scope ->
        val dashboard = DashboardState(
            data = object : DashboardData {
                override fun activePlans() = workoutRepository.getActivePlans()
                override fun allSessions() = workoutRepository.getAllSessions()
                override fun unfinishedSessions() = workoutRepository.getUnfinishedSessionsWithPlanName()
                override fun cardioSessionCountSince(sinceTimestamp: Long) = workoutRepository.getCardioSessionCountSince(sinceTimestamp)
                override suspend fun deleteSession(sessionId: Int) = Unit
                override suspend fun adjustRest(sessionId: Int, button: RestButton) = Unit
            },
            analyticsRepository = analyticsRepository,
            userRepository = userRepository,
            userPrefsRepository = prefs,
            scope = scope
        ).uiState.first { !it.isLoading }

        val lang = lang()
        val today = Clock.System.todayIn(zone)
        val weekStart = weekStartMillis(today, firstDayOfWeek(prefs.weekStartDay.first()), zone)
        val previousWeekStart = weekStart - 7 * DAY_MS
        val finished = workoutRepository.getAllSessionsWithDetails().first().filter { it.session.isFinished }

        val thisWeek = finished.filter { it.session.timestamp >= weekStart }
        val summaries = thisWeek.map { historyRowSummary(it) }
        val week = WebWeek(
            start = weekStart,
            goal = dashboard.weeklyGoal,
            done = dashboard.workoutsThisWeek,
            cardio = dashboard.cardioWorkoutsThisWeek,
            days = days(LocalDateFromMillis(weekStart), 7, finished),
            volumeKg = thisWeek.filter { !it.session.isDeload }.sumOf { historyRowSummary(it).volumeKg.toDouble() }.toFloat(),
            previousVolumeKg = finished
                .filter { it.session.timestamp in previousWeekStart until weekStart && !it.session.isDeload }
                .sumOf { historyRowSummary(it).volumeKg.toDouble() }.toFloat(),
            sets = summaries.sumOf { it.sets },
            durationMs = summaries.sumOf { it.durationMs ?: 0L }
        )

        WebOverview(
            username = dashboard.username,
            membershipExpiresAt = dashboard.gymMembershipExpiryDate,
            week = week,
            live = dashboard.liveSession?.let { live(it, dashboard.liveSnapshot) },
            calendar = days(today.minus(181, DateTimeUnit.DAY), 182, finished),
            records = dashboard.prSnapshots.map { WebRecordSnapshot(ExerciseTranslations.translate(it.exerciseName, lang), it.weightKg, it.isTrendingUp) },
            recent = finished.sortedByDescending { it.session.timestamp }.take(5).map { summary(it) },
            categories = analyticsRepository.getVolumeByCategory(weekStart).first()
                .filter { it.volume > 0f }
                .sortedByDescending { it.volume }
                .map { WebCategoryVolume(ExerciseTranslations.translateCategory(it.category, lang), it.volume) }
        )
    }

    @Suppress("FunctionName")
    private fun LocalDateFromMillis(millis: Long): LocalDate =
        kotlinx.datetime.Instant.fromEpochMilliseconds(millis).toLocalDateTime(zone).date

    /** [count] days from [from], each with the finished workouts done on it. */
    private fun days(from: LocalDate, count: Int, sessions: List<SessionWithDetails>): List<WebDay> {
        val byDay = sessions.groupBy { LocalDateFromMillis(it.session.timestamp) }
        return (0 until count).map { i ->
            val day = from.plus(i, DateTimeUnit.DAY)
            val list = byDay[day].orEmpty()
            WebDay(
                date = day.atStartOfDayIn(zone).toEpochMilliseconds(),
                workouts = list.size,
                deload = list.isNotEmpty() && list.all { it.session.isDeload }
            )
        }
    }

    private fun live(item: SessionWithPlanName, snapshot: LiveWorkoutSnapshot?): WebLive {
        val session: WorkoutSessionEntity = item.session
        val own = snapshot?.takeIf { it.sessionId == session.id }
        return WebLive(
            sessionId = session.id,
            title = item.title.web(),
            startedAt = session.timestamp,
            currentIndex = own?.currentIndex,
            exercises = own?.exercises.orEmpty().map { WebLiveExercise(it.name, it.done, it.total, it.detail) },
            nextExercise = own?.next?.exerciseName,
            nextSetNumber = own?.next?.setNumber,
            nextSetsInExercise = own?.next?.setsInExercise,
            nextDetail = own?.next?.let { it.text ?: it.detail },
            restEndsAt = session.restTimerEndTime,
            restTotalSeconds = session.totalRestSeconds
        )
    }

    // endregion

    private fun WorkoutTitle.web(): WebTitle = when (this) {
        is WorkoutTitle.Named -> WebTitle("named", name)
        WorkoutTitle.Quick -> WebTitle("quick")
        WorkoutTitle.Cardio -> WebTitle("cardio")
    }

    private fun SessionTagEntity.web() = WebTag(name, nameKey, colorIndex, customColor)

    private fun summary(details: SessionWithDetails): WebSessionSummary {
        val row = historyRowSummary(details)
        return WebSessionSummary(
            id = details.session.id,
            timestamp = details.session.timestamp,
            title = details.title.web(),
            routine = details.plan.nome.takeIf { !details.plan.isSystemPlan },
            week = details.session.programWeek,
            isDeload = details.session.isDeload,
            sets = row.sets,
            volumeKg = row.volumeKg,
            cardioKm = row.cardioKm,
            durationMs = row.durationMs,
            rating = details.session.rating,
            tags = details.tags.map { it.web() }
        )
    }

    // region Exercises

    private fun ExerciseEntity.web(lang: String, lastDone: Long?): WebExercise {
        val traits = ExerciseTraits.of(this)
        return WebExercise(
            id = id,
            name = ExerciseTranslations.translate(nome, lang),
            category = ExerciseTranslations.translateCategory(categoria, lang),
            equipment = traits.equipment?.key,
            muscles = traits.muscles.map { it.key },
            isCustom = id >= ExerciseEntity.FIRST_CUSTOM_ID,
            isFavorite = isFavorite,
            isHidden = isDeleted,
            lastDone = lastDone
        )
    }

    override suspend fun exercises(): List<WebExercise> {
        val lang = lang()
        val lastDone = workoutRepository.getExerciseLastDone().associate { it.exerciseId to it.timestamp }
        return exerciseRepository.getAllExercisesIncludingDeleted().first()
            .map { it.web(lang, lastDone[it.id]) }
            .sortedBy { it.name.lowercase() }
    }

    override suspend fun exercise(id: Int): WebExerciseDetail? = withRequestScope { scope ->
        val language: Flow<String> = flowOf(lang())
        val holder = ExerciseDetailState(exerciseRepository, workoutRepository, mergeRepository, prefs, language, scope)
        holder.load(id)
        val state = holder.state.first { it.exerciseId == id && !it.loading }
        val exercise = state.exercise ?: return@withRequestScope null
        val lang = state.languageCode
        val lastDone = workoutRepository.getExerciseLastDone().firstOrNull { it.exerciseId == id }?.timestamp
        // As the app's detail screen: cardio only when the exercise has cardio workouts
        val cardio = state.cardioHistory?.takeIf { it.performances.isNotEmpty() }
        if (cardio != null) {
            val r = cardio.records
            return@withRequestScope WebExerciseDetail(
                exercise = exercise.web(lang, lastDone),
                setupNote = exercise.setupNote,
                kind = "CARDIO",
                sessionCount = r.sessionCount,
                firstTimestamp = r.firstTimestamp,
                lastTimestamp = r.lastTimestamp,
                records = buildMap {
                    r.longestSession?.let { put("LONGEST", it.web()) }
                    r.farthestSession?.let { put("FARTHEST", it.web()) }
                    r.bestSpeed?.let { put("BEST_SPEED", it.web()) }
                },
                performances = cardio.performances.map { p ->
                    WebPerformance(
                        sessionId = p.sessionId,
                        timestamp = p.timestamp,
                        title = p.title.web(),
                        isDeload = p.isDeload,
                        records = r.bySession[p.sessionId].orEmpty().map { it.name },
                        cardioKm = p.totalKm,
                        cardioSeconds = p.totalSeconds
                    )
                }
            )
        }
        val history: ExerciseHistory = state.history ?: return@withRequestScope WebExerciseDetail(
            exercise = exercise.web(lang, lastDone), setupNote = exercise.setupNote, kind = "STRENGTH", sessionCount = 0
        )
        val r = history.records
        WebExerciseDetail(
            exercise = exercise.web(lang, lastDone),
            setupNote = exercise.setupNote,
            kind = history.kind.name,
            sessionCount = r.sessionCount,
            firstTimestamp = r.firstTimestamp,
            lastTimestamp = r.lastTimestamp,
            records = buildMap {
                r.heaviest?.let { put("HEAVIEST", WebRecord(it.set.pesoSollevato, it.timestamp, it.set.repsEffettive, it.set.sessionId)) }
                r.bestE1rm?.let { put("BEST_E1RM", it.web()) }
                r.bestVolume?.let { put("BEST_VOLUME", it.web()) }
                r.mostRepsInSet?.let { put("MOST_REPS_IN_SET", WebRecord(it.set.repsEffettive.toFloat(), it.timestamp, it.set.repsEffettive, it.set.sessionId)) }
                r.mostRepsInSession?.let { put("MOST_REPS_IN_SESSION", it.web()) }
                r.longestHold?.let { put("LONGEST_HOLD", WebRecord((it.set.durataSecondi ?: 0).toFloat(), it.timestamp, null, it.set.sessionId)) }
            },
            chart = ProgressMetric.entries.associate { metric ->
                metric.name to history.progressPoints(metric).map { WebPoint(it.timestamp, it.value) }
            }.filterValues { it.isNotEmpty() },
            performances = history.performances.map { p ->
                val groups = p.groups
                WebPerformance(
                    sessionId = p.sessionId,
                    timestamp = p.timestamp,
                    title = p.title.web(),
                    isDeload = p.isDeload,
                    trend = when (history.trends[p.sessionId]) {
                        Trend.UP -> "up"
                        Trend.DOWN -> "down"
                        Trend.SAME -> "same"
                        null -> null
                    },
                    records = r.bySession[p.sessionId].orEmpty().map { it.name },
                    sets = groups.flatMapIndexed { g, sets ->
                        sets.map { s ->
                            WebSet(
                                number = s.numeroSerie,
                                weightKg = s.pesoSollevato,
                                reps = s.repsEffettive,
                                durationSeconds = s.durataSecondi,
                                isWarmup = s.isWarmup,
                                rpe = s.rpe,
                                note = s.note?.takeIf { it.isNotBlank() },
                                inParts = s.isInParts,
                                assistedReps = s.assistedReps,
                                partialReps = s.partialReps,
                                group = g
                            )
                        }
                    }
                )
            }
        )
    }

    private fun RecordValue.web() = WebRecord(value, timestamp, null, sessionId.takeIf { it != RecordValue.NO_SESSION })

    // endregion

    // region Routines

    private fun PlanWithDetails.summary(lastDone: Long?) = WebRoutineSummary(
        id = plan.id,
        name = plan.nome,
        note = plan.note?.takeIf { it.isNotBlank() },
        groupId = plan.groupId,
        isActive = plan.isActive,
        exerciseCount = exercises.size,
        weeksCount = plan.weeksCount,
        currentWeek = plan.currentWeek,
        lastDone = lastDone
    )

    override suspend fun routines(): WebRoutines = withRequestScope { scope ->
        val state = RoutinesState(planRepository, prefs, scope).uiState.first { !it.isLoading }
        WebRoutines(
            groups = state.groups.map { WebGroup(it.id, it.name, it.colorRole, it.customColor) },
            routines = state.plans.map { it.summary(state.lastSessionTimes[it.plan.id]) },
            archived = state.archivedPlans.map { it.summary(state.lastSessionTimes[it.plan.id]) }
        )
    }

    override suspend fun routine(id: Int): WebRoutineDetail? = withRequestScope { scope ->
        if (workoutRepository.getPlanOnce(id) == null) return@withRequestScope null
        val state = RoutineDetailState(id, workoutRepository, exerciseRepository, prefs, oneRepMaxRepository, scope)
            .uiState.first { !it.isLoading }
        val details = state.planDetails ?: return@withRequestScope null
        val plan: WorkoutPlanEntity = details.plan
        val lang = lang()
        val advanced = prefs.advancedProgrammingEnabled.first()
        val labels = prescriptionLabels(context, prefs.weightUnit.first())
        val groups = workoutRepository.getAllSessionsWithDetails().first()
        val group = plan.groupId?.let { gid -> planRepository.getRoutineGroups().first().firstOrNull { it.id == gid } }
        val lastDone = groups.filter { it.session.planId == id && it.session.isFinished }.maxOfOrNull { it.session.timestamp }
        WebRoutineDetail(
            routine = details.summary(lastDone),
            group = group?.let { WebGroup(it.id, it.name, it.colorRole, it.customColor) },
            exercises = details.exercises.sortedBy { it.planExercise.ordine }.map { ex ->
                val pe = ex.planExercise
                val weeks = if (advanced && ex.isAdvanced) {
                    (1..plan.weeksCount.coerceAtLeast(1)).mapNotNull { w ->
                        when (val resolved = ex.resolve(w)) {
                            is ResolvedPrescription.Blocks -> w to PrescriptionFormatter.summary(resolved.blocks, labels)
                            else -> null
                        }
                    }.toMap()
                } else emptyMap()
                WebRoutineExercise(
                    id = pe.id,
                    exerciseId = ex.exercise.id,
                    name = ExerciseTranslations.translate(ex.exercise.nome, lang),
                    category = ExerciseTranslations.translateCategory(ex.exercise.categoria, lang),
                    equipment = ExerciseTraits.of(ex.exercise).equipment?.key,
                    type = pe.exerciseType,
                    sets = pe.serieTarget,
                    reps = pe.repsDisplay,
                    restSeconds = pe.recuperoTarget,
                    weightPresetKg = pe.weightPreset,
                    durationSeconds = pe.durataTargetSecondi,
                    distanceKm = pe.distanzaTargetKm,
                    supersetId = pe.supersetId,
                    weeks = weeks,
                    excludedWeeks = ex.excludedWeeks.sorted()
                )
            },
            estimatedMinutes = state.estimatedDurationMinutes,
            estimatedVolumeKg = state.estimatedVolumeKg,
            recent = groups.filter { it.session.planId == id && it.session.isFinished }
                .sortedByDescending { it.session.timestamp }.take(6).map { summary(it) }
        )
    }

    // endregion

    private companion object {
        const val DAY_MS = 86_400_000L
    }
}
