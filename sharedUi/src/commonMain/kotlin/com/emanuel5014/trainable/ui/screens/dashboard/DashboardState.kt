package com.emanuel5014.trainable.ui.screens.dashboard

import com.emanuel5014.trainable.domain.session.DeloadRules
import com.emanuel5014.trainable.data.local.entity.WorkoutPlanEntity
import com.emanuel5014.trainable.data.local.entity.WorkoutSessionEntity
import com.emanuel5014.trainable.data.local.relation.SessionWithPlanName
import com.emanuel5014.trainable.data.repository.AnalyticsRepository
import com.emanuel5014.trainable.data.repository.UserPreferencesRepository
import com.emanuel5014.trainable.data.repository.UserRepository
import com.emanuel5014.trainable.domain.suggestion.WorkoutSuggester
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import com.emanuel5014.trainable.domain.weekStartMillis
import com.emanuel5014.trainable.data.local.relation.PlanWithDetails
import com.emanuel5014.trainable.data.model.HomeWidget
import com.emanuel5014.trainable.domain.dashboard.WeekStrip
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock

/** The workouts and routines the Dashboard reads, and the one change to them it makes. */
interface DashboardData {
    fun activePlans(): Flow<List<WorkoutPlanEntity>>
    fun allSessions(): Flow<List<WorkoutSessionEntity>>
    fun unfinishedSessions(): Flow<List<SessionWithPlanName>>
    fun cardioSessionCountSince(sinceTimestamp: Long): Flow<Int>
    suspend fun deleteSession(sessionId: Int)
    /** A routine with its exercises, for what the suggested one holds. */
    fun routine(planId: Int): Flow<PlanWithDetails?> = flowOf(null)
    /** −/+/Skip on the rest (or warm-up) of [sessionId] with the workout screen closed; the platform moves its notification too. */
    suspend fun adjustRest(sessionId: Int, button: RestButton)
}

/** The day the week starts on for the app's language (Monday in Italy, Sunday in the US). */
expect fun firstDayOfWeek(): DayOfWeek

/** The week's first day for the weekly goal: the day the user chose ([setting] 1..7, ISO) or, with 0, the language's. */
fun firstDayOfWeek(setting: Int): DayOfWeek = if (setting in 1..7) DayOfWeek(setting) else firstDayOfWeek()

/**
 * The Dashboard's state, the same on every platform: each one gives it the data and its own lifetime ([scope]), plus
 * what it alone does when a membership expiry is set ([onMembershipSet], the reminder on Android).
 */
class DashboardState(
    private val data: DashboardData,
    private val analyticsRepository: AnalyticsRepository,
    userRepository: UserRepository,
    private val userPrefsRepository: UserPreferencesRepository,
    private val scope: CoroutineScope,
    private val onMembershipSet: () -> Unit = {},
    /** The app's language, for the exercise names the widgets show. */
    languageCodes: Flow<String> = flowOf("en")
) : DashboardActions {

    /** The day the dashboard is computed for; the state outlives midnight, so the screen refreshes it on resume. */
    private val today = MutableStateFlow(currentDay())

    private fun currentDay(): LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault())

    /** Every change in the data asks for this, and reading the time zone is slow on iOS: kept until the next [refreshToday]. */
    private var weekStartOfDay: Triple<LocalDate, Int, Long>? = null

    /** Midnight of the first day of [day]'s week; [setting] is the week-start choice (0 = the language's day). */
    private fun weekStartMillis(day: LocalDate, setting: Int): Long {
        weekStartOfDay?.takeIf { it.first == day && it.second == setting }?.let { return it.third }
        val millis = weekStartMillis(day, firstDayOfWeek(setting), TimeZone.currentSystemDefault())
        weekStartOfDay = Triple(day, setting, millis)
        return millis
    }

    /** The day the goal is counted for, with the week-start setting it is counted with. */
    private val dayAndWeekStart = combine(today, userPrefsRepository.weekStartDay) { day, setting -> day to setting }

    fun refreshToday() {
        // Back in the app after a trip: the same day may start at another moment
        weekStartOfDay = null
        today.value = currentDay()
    }

    private data class PreferencesData(
        val goal: Int,
        val expiry: Long?,
        val dynamic: Boolean,
        val palette: Int,
        val swipe: Boolean,
        val floating: Boolean,
        /** Deload workouts count for the weekly goal (setting, see DeloadRules). */
        val deloadCounts: Boolean = true
    )

    private data class SessionData(
        val all: List<WorkoutSessionEntity>,
        val unfinished: List<SessionWithPlanName>,
        val cardioCount: Int,
        val day: LocalDate,
        /** The week-start setting [cardioCount] was counted with: the workouts are counted from the same day. */
        val weekStartSetting: Int,
        val live: LiveData
    )

    private data class LiveData(val snapshot: LiveWorkoutSnapshot?, val workoutMode: Boolean, val buttons: RestButtons)

    /** The open workout's copy for the dashboard, the workout-mode switch and the rest buttons the timer settings allow. */
    private val liveData = combine(
        userPrefsRepository.liveWorkoutSnapshot,
        userPrefsRepository.dashboardWorkoutMode,
        combine(
            userPrefsRepository.timerAddSeconds,
            userPrefsRepository.timerSubtractSeconds,
            userPrefsRepository.timerAddEnabled,
            userPrefsRepository.timerSubtractEnabled,
            userPrefsRepository.timerShowTimeButtons
        ) { add, subtract, addOn, subtractOn, timeButtons -> listOf(add, subtract, addOn, subtractOn, timeButtons) },
        combine(userPrefsRepository.timerShowSkipButton, userPrefsRepository.timerShowNextSetButton) { skip, next -> skip to next }
    ) { snapshotText, mode, time, (skip, next) ->
        LiveData(
            snapshot = LiveWorkoutSnapshot.decode(snapshotText),
            workoutMode = mode,
            buttons = RestButtons(
                addSeconds = time[0] as Int,
                subtractSeconds = time[1] as Int,
                showAdd = time[4] as Boolean && time[2] as Boolean,
                showSubtract = time[4] as Boolean && time[3] as Boolean,
                showSkip = skip,
                showSetDone = next
            )
        )
    }

    private val _selectedSessionIds = MutableStateFlow<Set<Int>>(emptySet())

    private val widgetSource = HomeWidgetSource(analyticsRepository, userPrefsRepository, data.allSessions(), today, languageCodes)

    private data class RedesignData(
        val weekDays: List<com.emanuel5014.trainable.domain.dashboard.WeekDay>,
        val background: com.emanuel5014.trainable.data.model.ScreenBackground,
        val profile: com.emanuel5014.trainable.data.model.ProfileLook,
        val homeWidgets: List<HomeWidget>,
        val stats: com.emanuel5014.trainable.domain.dashboard.HomeWidgetStats,
        val weightUnit: String
    )

    /** What the redesigned Dashboard adds: the week's days, the background, the widgets and their figures. */
    private val redesignData = combine(
        combine(data.allSessions(), dayAndWeekStart, userPrefsRepository.deloadCountsForGoal) { sessions, (day, setting), deloadCounts ->
            WeekStrip.days(day, firstDayOfWeek(setting), sessions, TimeZone.currentSystemDefault(), deloadCounts)
        },
        combine(userPrefsRepository.screenBackground, userPrefsRepository.profileLook) { background, profile -> background to profile },
        userPrefsRepository.homeWidgets,
        widgetSource.stats(),
        userPrefsRepository.weightUnit
    ) { days, (background, profile), widgets, stats, unit -> RedesignData(days, background, profile, widgets, stats, unit) }

    /** The exercises of the one or two routines the Dashboard offers, by routine. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val offeredRoutines: Flow<Map<Int, PlanWithDetails>> =
        combine(data.activePlans(), data.allSessions(), today) { plans, sessions, day ->
            val (todayPlan, suggestedPlan) = WorkoutSuggester.suggest(plans, sessions, day)
            listOfNotNull(todayPlan?.id, suggestedPlan?.id).distinct()
        }.distinctUntilChanged().flatMapLatest { ids ->
            if (ids.isEmpty()) flowOf(emptyMap())
            else combine(ids.map { data.routine(it) }) { found -> found.filterNotNull().associateBy { it.plan.id } }
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<DashboardUiState> = combine(
        combine(
            data.activePlans(),
            analyticsRepository.getTotalVolume()
        ) { plans, volume -> plans to volume },
        userRepository.currentUser,
        combine(
            combine(
                userPrefsRepository.weeklyGoal,
                userPrefsRepository.gymMembershipExpiryDate,
                // "dynamic" here means the logo takes the theme colour (see ThemeSettings.tintsLogo)
                userPrefsRepository.themeSettings.map { it.tintsLogo(systemAvailable = true) },
                userPrefsRepository.themePalette,
                userPrefsRepository.swipeActionsEnabled
            ) { goal, expiry, dynamic, palette, swipe ->
                listOf(goal, expiry, dynamic, palette, swipe)
            },
            userPrefsRepository.floatingNavBar,
            userPrefsRepository.deloadCountsForGoal
        ) { prefsList, floating, deloadCounts ->
            PreferencesData(
                goal = prefsList[0] as Int,
                expiry = prefsList[1] as Long?,
                dynamic = prefsList[2] as Boolean,
                palette = prefsList[3] as Int,
                swipe = prefsList[4] as Boolean,
                floating = floating,
                deloadCounts = deloadCounts
            )
        },
        combine(
            data.allSessions(),
            data.unfinishedSessions(),
            dayAndWeekStart.flatMapLatest { (day, setting) ->
                data.cardioSessionCountSince(weekStartMillis(day, setting)).map { count -> count to (day to setting) }
            },
            liveData
        ) { all, unf, (cardioCount, dayAndSetting), live -> SessionData(all, unf, cardioCount, dayAndSetting.first, dayAndSetting.second, live) },
        _selectedSessionIds
    ) { planVolumePair, user, prefs, sessionData, selectedIds ->
        val (plans, volume) = planVolumePair
        val (goal, membershipExpiry, dynamic, palette, swipe, floating, deloadCounts) = prefs
        val (allSessions, unfinished, cardioCount, day, weekStartSetting, live) = sessionData
        val weekStart = weekStartMillis(day, weekStartSetting)
        val numWorkoutsThisWeek = allSessions.count { it.timestamp >= weekStart && DeloadRules.countsAsTrained(it, deloadCounts) }

        // Which routine to offer: see WorkoutSuggester (the sequence of routines, the days only shape the card)
        val (todayPlan, suggestedPlan) = WorkoutSuggester.suggest(plans, allSessions, day)

        DashboardUiState(
            username = user?.username ?: "Athlete",
            suggestedPlan = suggestedPlan,
            todayPlan = todayPlan,
            weeklyVolumeTons = (volume ?: 0f) / 1000f,
            weeklyGoal = goal,
            workoutsThisWeek = numWorkoutsThisWeek,
            cardioWorkoutsThisWeek = cardioCount,
            unfinishedSessions = unfinished,
            isLoading = false,
            gymMembershipExpiryDate = membershipExpiry,
            dynamicColor = dynamic,
            themePalette = palette,
            floatingNavBar = floating,
            swipeActionsEnabled = swipe,
            selectedSessionIds = selectedIds,
            liveSession = LiveWorkout.pick(unfinished, live.snapshot, Clock.System.now().toEpochMilliseconds()),
            liveSnapshot = live.snapshot,
            workoutMode = live.workoutMode,
            restButtons = live.buttons,
            isSelectionMode = selectedIds.isNotEmpty(),
            prSnapshots = listOf(
                PrSnapshot("BENCH PRESS", 120.0f, true),
                PrSnapshot("SQUAT", 160.5f, false)
            )
        )
    }.combine(redesignData) { state, extra ->
        state.copy(
            weekDays = extra.weekDays,
            background = extra.background,
            profile = extra.profile,
            homeWidgets = extra.homeWidgets,
            widgetStats = extra.stats,
            weightUnit = extra.weightUnit
        )
    }.combine(offeredRoutines) { state, routines -> state.copy(routines = routines) }.stateIn(
        scope = scope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DashboardUiState(isLoading = true)
    )

    override fun setGymMembershipExpiryDate(timestampMillis: Long?) {
        scope.launch {
            userPrefsRepository.setGymMembershipExpiryDate(timestampMillis)
            if (timestampMillis != null) {
                onMembershipSet()
            }
        }
    }

    override fun deleteSession(sessionId: Int) {
        scope.launch {
            data.deleteSession(sessionId)
        }
    }

    override fun toggleSelection(sessionId: Int) {
        val current = _selectedSessionIds.value.toMutableSet()
        if (current.contains(sessionId)) {
            current.remove(sessionId)
        } else {
            current.add(sessionId)
        }
        _selectedSessionIds.value = current
    }

    override fun adjustRest(sessionId: Int, button: RestButton) {
        scope.launch { data.adjustRest(sessionId, button) }
    }

    override fun setWidgetOnHome(widget: HomeWidget, onHome: Boolean) {
        scope.launch {
            val current = userPrefsRepository.homeWidgets.first()
            val next = if (onHome) (current - widget) + widget else current - widget
            userPrefsRepository.setHomeWidgets(next)
        }
    }

    override fun moveWidgets(order: List<HomeWidget>) {
        scope.launch {
            // Only an order of the same widgets: one added or taken away meanwhile is not undone
            val current = userPrefsRepository.homeWidgets.first()
            if (order.toSet() == current.toSet() && order != current) userPrefsRepository.setHomeWidgets(order)
        }
    }

    override fun clearSelection() {
        _selectedSessionIds.value = emptySet()
    }

    override fun deleteSelectedSessions() {
        scope.launch {
            _selectedSessionIds.value.forEach { sessionId ->
                data.deleteSession(sessionId)
            }
            clearSelection()
        }
    }
}
