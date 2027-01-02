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
import com.emanuel5014.trainable.data.repository.HeartRateRepository
import com.emanuel5014.trainable.data.repository.JournalRepository
import com.emanuel5014.trainable.data.repository.PhysicalCheckRepository
import com.emanuel5014.trainable.data.local.entity.SessionPrescriptionEditEntity
import com.emanuel5014.trainable.data.local.entity.SetLogEntity
import com.emanuel5014.trainable.data.local.entity.forRun
import com.emanuel5014.trainable.data.local.entity.groupedByExercise
import com.emanuel5014.trainable.data.local.entity.isArchived
import com.emanuel5014.trainable.data.local.relation.SetWithExercise
import com.emanuel5014.trainable.di.AndroidReportText
import com.emanuel5014.trainable.domain.exercise.CardioNames
import com.emanuel5014.trainable.domain.journal.JournalFilters
import com.emanuel5014.trainable.domain.journal.RatingBucket
import com.emanuel5014.trainable.ui.screens.history.HistoryFilters
import com.emanuel5014.trainable.ui.screens.history.historyFilterCounts
import com.emanuel5014.trainable.ui.screens.history.historyMonths
import com.emanuel5014.trainable.ui.screens.history.routinePickerBlocks
import com.emanuel5014.trainable.domain.exercise.ExerciseHistory
import com.emanuel5014.trainable.domain.exercise.ExerciseTraits
import com.emanuel5014.trainable.domain.exercise.ExerciseNames
import com.emanuel5014.trainable.domain.exercise.estimatedOneRepMaxKg
import com.emanuel5014.trainable.domain.exercise.ProgressMetric
import com.emanuel5014.trainable.domain.exercise.RecordValue
import com.emanuel5014.trainable.domain.compare.Trend
import com.emanuel5014.trainable.domain.prescription.PrescriptionFormatter
import com.emanuel5014.trainable.domain.prescription.ResolvedPrescription
import com.emanuel5014.trainable.domain.session.WorkoutRecords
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
import kotlinx.coroutines.withContext
import com.emanuel5014.trainable.util.UriMigrationHelper
import java.io.File
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withTimeout
import kotlin.time.Clock
import kotlinx.datetime.DateTimeUnit
import com.emanuel5014.trainable.domain.session.DeloadRules
import kotlinx.datetime.LocalDate
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn
import javax.inject.Inject
import kotlin.math.roundToInt
import javax.inject.Singleton

/** What the pages read. An interface so the routes are tested with fake data. Null: no such item. */
interface WebDataSource {
    suspend fun overview(): WebOverview
    suspend fun exercises(): List<WebExercise>
    suspend fun exercise(id: Int): WebExerciseDetail?
    suspend fun routines(): WebRoutines
    suspend fun routine(id: Int): WebRoutineDetail?
    suspend fun workouts(query: WebWorkoutQuery): WebWorkouts
    suspend fun workout(id: Int): WebWorkoutDetail?

    /** [period]: 1m, 3m, 6m, 1y or all. [withBody]: the body weight is sent too (the browser may see body data). */
    suspend fun analytics(period: String, withBody: Boolean): WebAnalytics
    suspend fun body(): WebBody

    /** The [index]-th photo of a check; null when there is none or the checks are protected on the phone. */
    suspend fun bodyPhoto(checkId: Int, index: Int): ByteArray?

    /** The [index]-th photo of a routine, in the app's order; null when there is none or its file is gone. */
    suspend fun routinePhoto(planId: Int, index: Int): ByteArray? = null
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
    private val locale: AppLocaleManager,
    private val journalRepository: JournalRepository,
    private val heartRateRepository: HeartRateRepository,
    private val physicalCheckRepository: PhysicalCheckRepository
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
        val deloadCounts = prefs.deloadCountsForGoal.first()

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
            durationMs = summaries.sumOf { it.durationMs ?: 0L },
            history = (8 downTo 1).map { back -> goalWeek(finished, weekStart, back, deloadCounts) },
            streak = goalStreak(finished, weekStart, dashboard.weeklyGoal, dashboard.workoutsThisWeek, deloadCounts)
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
                .map { WebCategoryVolume(ExerciseTranslations.translateCategory(it.category, lang), it.volume.roundToInt()) }
        )
    }

    /**
     * The workouts counted for the goal (as the app counts this week's) in the week [back] weeks before the one
     * starting at [weekStart]. Weeks are counted from the week-start day on the calendar, so a summer-time change
     * does not shift them.
     */
    private fun goalWeek(sessions: List<SessionWithDetails>, weekStart: Long, back: Int, deloadCounts: Boolean): Int {
        val start = LocalDateFromMillis(weekStart).minus(back * 7, DateTimeUnit.DAY).atStartOfDayIn(zone).toEpochMilliseconds()
        val end = LocalDateFromMillis(weekStart).minus((back - 1) * 7, DateTimeUnit.DAY).atStartOfDayIn(zone).toEpochMilliseconds()
        return sessions.count { it.session.timestamp in start until end && DeloadRules.countsAsTrained(it.session, deloadCounts) }
    }

    /** Weeks in a row with the goal met (today's goal: the app keeps no history of it), this week included if met. */
    private fun goalStreak(sessions: List<SessionWithDetails>, weekStart: Long, goal: Int, doneNow: Int, deloadCounts: Boolean): Int {
        if (goal <= 0) return 0
        val first = sessions.minOfOrNull { it.session.timestamp } ?: return if (doneNow >= goal) 1 else 0
        var streak = if (doneNow >= goal) 1 else 0
        var back = 1
        while (back <= 520) {
            val start = LocalDateFromMillis(weekStart).minus(back * 7, DateTimeUnit.DAY).atStartOfDayIn(zone).toEpochMilliseconds()
            if (start + 7 * DAY_MS <= first) break
            if (goalWeek(sessions, weekStart, back, deloadCounts) < goal) break
            streak++
            back++
        }
        return streak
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

    private suspend fun summary(details: SessionWithDetails): WebSessionSummary {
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
            tags = details.tags.map { it.web() },
            muscles = lang().let { lang -> row.muscles.map { ExerciseTranslations.translateCategory(it, lang) } }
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
            lastDone = lastDone,
            isCardio = categoria.trim().equals("Cardio", ignoreCase = true)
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
        val actions = state.actions
        val traits = ExerciseTraits.of(exercise)
        val form = WebExerciseForm(
            name = ExerciseNames.shownName(exercise, lang),
            category = exercise.categoria,
            description = exercise.descrizione,
            muscles = traits.muscles.map { it.key },
            equipment = traits.equipment?.key
        )
        val pieces = state.equipment.map { WebEquipmentPiece(it.id, it.name, it.setupNote) }
        // As the app's detail screen: cardio only when the exercise has cardio workouts
        val cardio = state.cardioHistory?.takeIf { it.performances.isNotEmpty() }
        if (cardio != null) {
            val r = cardio.records
            return@withRequestScope WebExerciseDetail(
                exercise = exercise.web(lang, lastDone),
                setupNote = exercise.setupNote,
                canEdit = actions.canEdit, canFavorite = actions.canFavorite, form = form, pieces = pieces,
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
            exercise = exercise.web(lang, lastDone), setupNote = exercise.setupNote, kind = "STRENGTH", sessionCount = 0,
            canEdit = actions.canEdit, canFavorite = actions.canFavorite, form = form, pieces = pieces
        )
        val r = history.records
        WebExerciseDetail(
            exercise = exercise.web(lang, lastDone),
            setupNote = exercise.setupNote,
            canEdit = actions.canEdit, canFavorite = actions.canFavorite, form = form, pieces = pieces,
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
        lastDone = lastDone,
        startDate = plan.dataInizio,
        photos = photoUris().size
    )

    /** The routine's photos as the app lists them: the images in their order, else the old single image. */
    private fun PlanWithDetails.photoUris(): List<String> =
        images.sortedBy { it.ordine }.map { it.imageUri }.ifEmpty { listOfNotNull(plan.imageUri) }

    override suspend fun routinePhoto(planId: Int, index: Int): ByteArray? = withContext(Dispatchers.IO) {
        val details = workoutRepository.getPlanWithDetailsOnce(planId) ?: return@withContext null
        val uri = details.photoUris().getOrNull(index) ?: return@withContext null
        val fixed = UriMigrationHelper.fixPath(uri, context) ?: return@withContext null
        runCatching {
            if (fixed.startsWith("content://")) {
                context.contentResolver.openInputStream(android.net.Uri.parse(fixed))?.use { it.readBytes() }
            } else {
                File(fixed.removePrefix("file://")).takeIf { it.isFile }?.readBytes()
            }
        }.getOrNull()
    }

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

    // region Workouts


    private fun WebWorkoutQuery.toFilters() = HistoryFilters(
        planId = planId,
        groupId = groupId.takeIf { planId == null },
        startDate = from,
        endDate = to,
        journal = JournalFilters(
            tagIds = tagIds,
            matchAllTags = matchAllTags,
            ratingBuckets = ratings.mapNotNull { r -> RatingBucket.entries.firstOrNull { it.name == r } }.toSet(),
            onlyWithNote = onlyWithNote
        )
    )

    /** Every finished workout, newest first, as the app's history lists them. */
    private suspend fun finishedSessions(): List<SessionWithDetails> =
        workoutRepository.getAllSessionsWithDetails().first()
            .filter { it.session.isFinished }
            .sortedByDescending { it.session.timestamp }

    override suspend fun workouts(query: WebWorkoutQuery): WebWorkouts {
        val journal = prefs.journalEnabled.first()
        val all = finishedSessions()
        val filters = query.toFilters()
        val counts = historyFilterCounts(all, filters, journal, zone)
        val shown = filters.apply(all, journal)
        val blocks = routinePickerBlocks(workoutRepository.getAllPlans().first(), planRepository.getRoutineGroups().first(), counts)
            .map { block ->
                WebRoutineBlock(
                    group = block.group?.let { WebGroup(it.id, it.name, it.colorRole, it.customColor) },
                    archived = block.archived,
                    routines = block.routines.map {
                        WebRoutineOption(
                            it.plan.id, it.plan.nome, it.plan.isArchived, it.workouts,
                            from = it.period?.first?.takeIf { _ -> it.showPeriod },
                            to = it.period?.second?.takeIf { _ -> it.showPeriod }
                        )
                    }
                )
            }
        return WebWorkouts(
            total = counts.total,
            shown = counts.shown,
            journalEnabled = journal,
            ratingEnabled = prefs.journalRatingEnabled.first(),
            routineBlocks = blocks,
            noRoutine = counts.noRoutine,
            tags = if (journal) journalRepository.tags.first().map { WebTagOption(it.id, it.name, it.colorIndex, it.customColor, it.uses) } else emptyList(),
            firstYear = counts.firstYear,
            months = historyMonths(shown, zone).map { m -> WebMonth(m.year, m.month, m.volumeKg, m.sessions.map { summary(it) }) }
        )
    }

    override suspend fun workout(id: Int): WebWorkoutDetail? {
        val details = workoutRepository.getSessionWithDetails(id).first() ?: return null
        if (!details.session.isFinished) return null
        val lang = lang()
        val journal = prefs.journalEnabled.first()
        val unit = prefs.weightUnit.first()
        val text = AndroidReportText(locale.localizedContext())
        val exercisesById = workoutRepository.getExercisesById().first()

        fun edit(e: SessionPrescriptionEditEntity): WebProgramEdit {
            val lines = text.programChangeLines(unit, e.before, e.after)
            return WebProgramEdit(
                kind = e.kind,
                scope = e.scope,
                week = e.programWeek,
                at = e.createdAt,
                lines = lines,
                after = if (lines.isEmpty() && e.after.isNotEmpty()) PrescriptionFormatter.summary(e.after, text.labels(unit)) else null
            )
        }

        fun loggedSet(s: SetLogEntity) = WebLoggedSet(
            number = s.numeroSerie,
            weightKg = s.pesoSollevato,
            reps = s.repsEffettive,
            durationSeconds = s.durataSecondi,
            isWarmup = s.isWarmup,
            rpe = s.rpe,
            note = s.note?.takeIf { it.isNotBlank() },
            badges = text.setPrescriptionBadges(s) + text.setPerformanceBadges(s)
        )

        // As the app's workout sheet: sets → runs of an exercise (the same exercise done again later is a run of its
        // own) → superset blocks → sorted together with the cardio activities
        val sorted = details.sets.sortedWith(compareBy({ it.setLog.ordineEsercizio }, { it.setLog.numeroSerie }))
        val records = WorkoutRecords.bySession(workoutRepository.getAllSessionsWithDetails().first())[id].orEmpty()
        val marked = mutableSetOf<Int>()
        val runs: List<List<SetWithExercise>> = sorted.groupBy { it.exercise.id to it.setLog.ordineEsercizio }.values.toList()
        fun runExercise(run: List<SetWithExercise>): WebWorkoutExercise {
            val exercise = run.first().exercise
            val order = run.first().setLog.ordineEsercizio
            val runOrders = runs.filter { it.first().exercise.id == exercise.id }.map { it.first().setLog.ordineEsercizio }
            return WebWorkoutExercise(
                exerciseId = exercise.id,
                name = ExerciseTranslations.translate(exercise.nome, lang),
                isHidden = exercise.isDeleted,
                edits = details.prescriptionEdits.forRun(exercise.id, order, runOrders).map(::edit),
                sets = run.sortedBy { it.setLog.numeroSerie }.map { loggedSet(it.setLog) },
                category = ExerciseTranslations.translateCategory(exercise.categoria, lang),
                equipment = ExerciseTraits.of(exercise).equipment?.key,
                isRecord = exercise.id in records && marked.add(exercise.id)
            )
        }
        val items = mutableListOf<Pair<Int, WebWorkoutItem>>()
        var block = mutableListOf<List<SetWithExercise>>()
        var blockSuperset: String? = null
        fun closeBlock() {
            if (block.isEmpty()) return
            items += block.first().first().setLog.ordineEsercizio to WebWorkoutItem("strength", blockSuperset, block.map(::runExercise))
            block = mutableListOf()
        }
        for (run in runs) {
            val sid = run.first().setLog.supersetId
            if (sid == null || sid != blockSuperset) closeBlock()
            blockSuperset = sid
            block += run
            if (sid == null) closeBlock()
        }
        closeBlock()
        details.cardio.groupedByExercise().forEach { c ->
            items += c.order to WebWorkoutItem(
                kind = "cardio",
                cardioName = CardioNames.of(c.exerciseId, c.categoria, exercisesById, lang),
                cardioExerciseId = c.exerciseId,
                cardio = c.sets.map { WebCardioSet(it.distanza, it.durataSecondi, it.rpe, it.note?.takeIf { n -> n.isNotBlank() }) }
            )
        }

        // Heart rate saved for the workout, shown as the app does: only with the heart-rate switch on
        val heart = if (prefs.heartRateEnabled.first()) {
            heartRateRepository.saved(id)
                ?.takeIf { it.avgBpm != null || it.activeKcal != null || it.totalKcal != null }
                ?.let { WebHeart(it.avgBpm, it.minBpm, it.maxBpm, it.activeKcal, it.totalKcal) }
        } else null

        return WebWorkoutDetail(
            summary = summary(details),
            routineId = details.plan.id.takeIf { !details.plan.isSystemPlan },
            note = details.session.journalNote?.takeIf { journal && it.isNotBlank() },
            journalEnabled = journal,
            heart = heart,
            items = items.sortedBy { it.first }.map { it.second }
        )
    }

    // endregion

    // region Analytics

    private fun startOfDay(date: LocalDate) = date.atStartOfDayIn(zone).toEpochMilliseconds()

    /** The estimated 1RM of a working set the way Analytics computes it; null for a set that says nothing of it. */
    private fun e1rm(s: SetLogEntity): Float? {
        if (s.pesoSollevato <= 0f) return null
        return s.estimatedOneRepMaxKg().takeIf { it > 0f }
    }

    override suspend fun analytics(period: String, withBody: Boolean): WebAnalytics {
        val now = Clock.System.now().toEpochMilliseconds()
        val today = Clock.System.todayIn(zone)
        val lang = lang()
        val deloadCounts = prefs.deloadCountsForGoal.first()
        val goal = prefs.weeklyGoal.first()
        val sessions = finishedSessions().reversed() // oldest first
        val days = when (period) {
            "1m" -> 30
            "3m" -> 91
            "6m" -> 182
            "1y" -> 365
            else -> null
        }
        val from = days?.let { startOfDay(today.minus(it - 1, DateTimeUnit.DAY)) }
            ?: sessions.firstOrNull()?.let { startOfDay(LocalDateFromMillis(it.session.timestamp)) }
            ?: startOfDay(today)
        val previousFrom = days?.let { startOfDay(today.minus(2 * it - 1, DateTimeUnit.DAY)) }

        fun inRange(s: SessionWithDetails, a: Long, b: Long) = s.session.timestamp in a..b
        val current = sessions.filter { inRange(it, from, now) }
        val previous = previousFrom?.let { pf -> sessions.filter { inRange(it, pf, from - 1) } }

        // As the app's period comparison: volume and sets of the workouts that count (deload ones never do), workouts
        // and days trained with the deload ones only when they count for the weekly goal
        fun metrics(list: List<SessionWithDetails>): WebPeriodMetrics {
            val counted = list.filter { deloadCounts || !it.session.isDeload }
            val real = list.filter { !it.session.isDeload }
            val rows = real.map { historyRowSummary(it) }
            val durations = rows.mapNotNull { it.durationMs }
            return WebPeriodMetrics(
                workouts = counted.size,
                volumeKg = rows.sumOf { it.volumeKg.toDouble() }.toFloat(),
                sets = rows.sumOf { it.sets },
                trainingDays = counted.map { LocalDateFromMillis(it.session.timestamp) }.distinct().size,
                avgDurationMs = if (durations.isEmpty()) null else durations.sum() / durations.size
            )
        }

        // Bars: weeks up to six months, months for longer
        val byMonth = days == null || days > 182
        val firstDay = firstDayOfWeek(prefs.weekStartDay.first())
        val starts = mutableListOf<LocalDate>()
        var cursor = if (byMonth) LocalDateFromMillis(from).let { LocalDate(it.year, it.month, 1) }
        else LocalDateFromMillis(weekStartMillis(LocalDateFromMillis(from), firstDay, zone))
        while (startOfDay(cursor) <= now) {
            starts += cursor
            cursor = if (byMonth) cursor.plus(DatePeriod(months = 1)) else cursor.plus(7, DateTimeUnit.DAY)
        }
        val buckets = starts.mapIndexed { i, start ->
            val a = startOfDay(start)
            val b = starts.getOrNull(i + 1)?.let { startOfDay(it) - 1 } ?: now
            val list = current.filter { inRange(it, a, b) }
            WebVolumeBucket(
                start = a,
                volumeKg = list.filter { !it.session.isDeload }.sumOf { historyRowSummary(it).volumeKg.toDouble() }.toFloat(),
                workouts = list.size,
                deload = list.isNotEmpty() && list.all { it.session.isDeload }
            )
        }

        // New records: a workout beating the best estimated 1RM the exercise had before it (the first time does not count)
        val best = mutableMapOf<Int, Float>()
        var newRecords = 0
        val recordExercises = mutableSetOf<Int>()
        for (s in sessions) {
            if (s.session.isDeload) continue
            val top = s.sets.mapNotNull { set -> e1rm(set.setLog)?.let { set.exercise.id to it } }
                .groupBy({ it.first }, { it.second }).mapValues { it.value.max() }
            for ((exerciseId, value) in top) {
                val before = best[exerciseId]
                if (before != null && value > before + 0.01f && s.session.timestamp >= from) {
                    newRecords++
                    recordExercises += exerciseId
                }
                if (before == null || value > before) best[exerciseId] = value
            }
        }

        // The exercises trained most in the period, with their best estimated 1RM against the period before
        fun bestE1rm(list: List<SessionWithDetails>): Map<Int, Float> = list.filter { !it.session.isDeload }
            .flatMap { s -> s.sets.mapNotNull { set -> e1rm(set.setLog)?.let { set.exercise.id to it } } }
            .groupBy({ it.first }, { it.second }).mapValues { it.value.max() }
        val currentBest = bestE1rm(current)
        val previousBest = previous?.let { bestE1rm(it) }.orEmpty()
        val setsByExercise = current.filter { !it.session.isDeload }.flatMap { s -> s.sets.filter { e1rm(it.setLog) != null } }
            .groupBy { it.exercise.id }
        val exercises = setsByExercise.entries.sortedByDescending { it.value.size }.take(6).mapNotNull { (id, sets) ->
            val value = currentBest[id] ?: return@mapNotNull null
            val points = current.filter { !it.session.isDeload }.mapNotNull { s ->
                s.sets.filter { it.exercise.id == id }.mapNotNull { e1rm(it.setLog) }.maxOrNull()?.let { WebPoint(s.session.timestamp, it) }
            }
            WebExerciseCompare(ExerciseTranslations.translate(sets.first().exercise.nome, lang), value, previousBest[id], id, points, sets.size)
        }

        // Tonnage of each routine trained in the period, workout by workout; the page shows them by group
        val routines = current.filter { !it.session.isDeload && !it.plan.isSystemPlan }
            .groupBy { it.plan.id }
            .values
            .sortedByDescending { list -> list.maxOf { it.session.timestamp } }
            .map { list ->
                val plan = list.first().plan
                WebRoutineTonnage(
                    id = plan.id,
                    name = plan.nome,
                    points = list.map { WebPoint(it.session.timestamp, historyRowSummary(it).volumeKg) },
                    groupId = plan.groupId,
                    archived = !plan.isActive,
                    weeksCount = plan.weeksCount
                )
            }
        val groups = planRepository.getRoutineGroups().first().map { WebGroup(it.id, it.name, it.colorRole, it.customColor) }

        val weeks = ((now - from).toFloat() / (7 * DAY_MS)).coerceAtLeast(1f)
        return WebAnalytics(
            period = period,
            from = from,
            to = now,
            bucket = if (byMonth) "month" else "week",
            current = metrics(current),
            previous = previous?.let { metrics(it) },
            deloadWorkouts = current.count { it.session.isDeload },
            weeklyGoal = goal,
            goalExpected = (goal * weeks).roundToInt().coerceAtLeast(1),
            goalDone = current.count { deloadCounts || !it.session.isDeload },
            newRecords = newRecords,
            newRecordExercises = recordExercises.size,
            buckets = buckets,
            categories = analyticsRepository.getVolumeByCategory(from).first()
                .filter { it.volume > 0f }
                .sortedByDescending { it.volume }
                .map { WebCategoryVolume(ExerciseTranslations.translateCategory(it.category, lang), it.volume.roundToInt()) },
            routines = routines,
            groups = groups,
            exercises = exercises,
            bodyWeight = if (withBody) analyticsRepository.getWeightHistory(from).first().sortedBy { it.timestamp }.map { WebPoint(it.timestamp, it.pesoCorporeo) } else null
        )
    }

    // endregion

    // region Body

    /** Why the checks stay closed here: the vault, or the fingerprint/PIN lock the web cannot ask for. */
    private suspend fun bodyLock(): String? = when {
        prefs.physicalCheckEncryptionEnabled.first() -> "vault"
        prefs.physicalCheckBiometricEnabled.first() -> "lock"
        else -> null
    }

    override suspend fun body(): WebBody {
        val locked = bodyLock()
        val checks = if (locked == null) physicalCheckRepository.getAllPhysicalChecks().first() else emptyList()
        return WebBody(
            locked = locked,
            weights = analyticsRepository.getWeightHistory(0L).first().sortedBy { it.timestamp }.map { WebPoint(it.timestamp, it.pesoCorporeo) },
            checks = checks.sortedByDescending { it.timestamp }.map { c ->
                WebCheck(
                    id = c.id,
                    timestamp = c.timestamp,
                    weightKg = c.peso,
                    note = c.note?.takeIf { it.isNotBlank() },
                    photos = photoNames(c.fotoFilenames).size
                )
            }
        )
    }

    private fun photoNames(names: String) = names.split(",").filter { it.isNotBlank() }

    override suspend fun bodyPhoto(checkId: Int, index: Int): ByteArray? {
        if (bodyLock() != null) return null
        val check = physicalCheckRepository.getPhysicalCheckById(checkId) ?: return null
        val name = photoNames(check.fotoFilenames).getOrNull(index) ?: return null
        return physicalCheckRepository.getPhotoBytes(name)
    }

    // endregion

    private companion object {
        const val DAY_MS = 86_400_000L
    }
}
