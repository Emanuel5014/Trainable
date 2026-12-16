package com.emanuel5014.trainable.ui.screens.dashboard

import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.WindowInsets
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.redesign.RedesignCard
import com.emanuel5014.trainable.ui.components.rememberPrescriptionLabels
import com.emanuel5014.trainable.ui.components.navBarCarriesActions
import com.emanuel5014.trainable.ui.components.LivePillEffect
import com.emanuel5014.trainable.ui.components.LivePill
import com.emanuel5014.trainable.sharedui.resources.started
import com.emanuel5014.trainable.sharedui.resources.open_routine
import com.emanuel5014.trainable.sharedui.resources.nav_routines
import com.emanuel5014.trainable.sharedui.resources.home_quick_workout
import com.emanuel5014.trainable.sharedui.resources.home_preview
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.animation.core.Animatable
import com.emanuel5014.trainable.ui.guide.guideStepDone
import com.emanuel5014.trainable.domain.guide.FirstStep
import com.emanuel5014.trainable.ui.guide.LocalGuide
import com.emanuel5014.trainable.ui.guide.GuideDestination
import com.emanuel5014.trainable.ui.guide.FirstStepsCard
import com.emanuel5014.trainable.ui.guide.guideAnchor
import com.emanuel5014.trainable.ui.guide.GuideTip
import com.emanuel5014.trainable.ui.screens.history.title
import com.emanuel5014.trainable.ui.screens.history.displayText
import com.emanuel5014.trainable.sharedui.resources.bulk_delete_sessions_message
import com.emanuel5014.trainable.sharedui.resources.bulk_delete_sessions_title
import org.jetbrains.compose.resources.pluralStringResource
import com.emanuel5014.trainable.data.local.entity.WorkoutPlanEntity
import androidx.compose.runtime.key
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emanuel5014.trainable.data.local.relation.SessionWithPlanName
import com.emanuel5014.trainable.ui.components.GymButton
import com.emanuel5014.trainable.ui.components.GymLoadingIndicator
import com.emanuel5014.trainable.ui.components.NavBarAction
import com.emanuel5014.trainable.ui.components.NavBarActionEffect
import com.emanuel5014.trainable.ui.components.NavBarPage
import com.emanuel5014.trainable.ui.components.navBarBottomClearance
import com.emanuel5014.trainable.ui.theme.Error
import com.emanuel5014.trainable.ui.theme.OnPrimary
import com.emanuel5014.trainable.ui.theme.OnSurface
import com.emanuel5014.trainable.ui.theme.OnSurfaceVariant
import com.emanuel5014.trainable.ui.theme.Primary
import com.emanuel5014.trainable.ui.theme.SurfaceContainerHigh
import com.emanuel5014.trainable.ui.util.DateFormatter
import com.emanuel5014.trainable.sharedui.resources.Res
import org.jetbrains.compose.resources.stringResource
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant
import com.emanuel5014.trainable.sharedui.resources.cancel
import com.emanuel5014.trainable.sharedui.resources.delete
import com.emanuel5014.trainable.sharedui.resources.delete_session
import com.emanuel5014.trainable.sharedui.resources.delete_session_message
import com.emanuel5014.trainable.sharedui.resources.existing_workout_message
import com.emanuel5014.trainable.sharedui.resources.quick_workout
import com.emanuel5014.trainable.sharedui.resources.quick_workout_name_hint
import com.emanuel5014.trainable.sharedui.resources.resume_workout
import com.emanuel5014.trainable.sharedui.resources.save
import com.emanuel5014.trainable.sharedui.resources.selected
import com.emanuel5014.trainable.sharedui.resources.start
import com.emanuel5014.trainable.sharedui.resources.week_short
import com.emanuel5014.trainable.ui.util.uppercaseUi
import androidx.compose.foundation.background
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.ui.redesign.RedesignText
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalDensity
import com.emanuel5014.trainable.sharedui.resources.nav_dashboard
import com.emanuel5014.trainable.ui.glass.LocalPlatformGlass
import com.emanuel5014.trainable.ui.redesign.LocalCardGlass
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.ScreenBackgroundLayer
import com.emanuel5014.trainable.data.model.AvatarStyle
import com.emanuel5014.trainable.data.model.CardDecoration
import com.emanuel5014.trainable.data.model.ScreenBackgroundStyle
import com.emanuel5014.trainable.ui.profile.ProfilePhoto
import com.emanuel5014.trainable.ui.profile.rememberProfilePhoto
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import kotlinx.datetime.todayIn

/**
 * The Dashboard as both apps draw it. The platform owns the state and its changes ([uiState], [actions]); the
 * physical checks behind the triple tap on the logo are opened through [onNavigateToPhysicalChecks], which on Android
 * asks for the fingerprint first when the user wants it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardContent(
    uiState: DashboardUiState,
    actions: DashboardActions,
    isActive: Boolean = true,
    /** The app's language, for the names of the exercises in the preview of a routine. */
    languageCode: String,
    onNavigateToRoutine: (planId: Int) -> Unit,
    /** The next tab, whose name sits beside the title. */
    onOpenRoutines: () -> Unit,
    onShareRoutine: (planId: Int) -> Unit,
    onNavigateToWorkout: (planId: Int?, sessionId: Int?) -> Unit,
    onNavigateToQuickWorkout: (name: String?) -> Unit,
    onNavigateToPhysicalChecks: () -> Unit,
    /** The Profile page in Settings, where the membership card's look is chosen. */
    onNavigateToProfile: () -> Unit,
    /** "Serie fatta" in workout mode: open the workout, which ticks the set of [token] if it is still the one to do. */
    onLogSet: (planId: Int, sessionId: Int, token: String) -> Unit = { planId, sessionId, _ -> onNavigateToWorkout(planId, sessionId) }
) {
    val handleNavigateToPhysicalChecks = onNavigateToPhysicalChecks
    val advancedProgramming = com.emanuel5014.trainable.ui.components.LocalAdvancedProgramming.current
    var showMembershipSheet by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var sessionToDelete by remember { mutableStateOf<SessionWithPlanName?>(null) }
    var showBulkDeleteDialog by remember { mutableStateOf(false) }
    var showQuickWorkoutDialog by remember { mutableStateOf(false) }
    var quickWorkoutName by remember { mutableStateOf("") }
    var existingSessionForPlan by remember { mutableStateOf<SessionWithPlanName?>(null) }
    var showWidgetsSheet by remember { mutableStateOf(false) }

    val guide = LocalGuide.current
    // The Dashboard's less obvious corners are told once the first set is logged, not at the very first launch
    val pastFirstSet = guideStepDone(FirstStep.Set)
    // The quick workout lives in the navbar's own button, unless the bar has none
    val showQuickButton = !navBarCarriesActions()
    val bottomClearance = navBarBottomClearance()
    val quickWorkoutLabel = stringResource(Res.string.home_quick_workout)
    NavBarActionEffect(
        page = NavBarPage.Dashboard,
        action = if (uiState.isLoading) null else NavBarAction.Click(Icons.Rounded.Bolt, quickWorkoutLabel, GuideTip.DashboardQuick) {
            showQuickWorkoutDialog = true
        }
    )

    // Read once: on iOS the dialog composes its content once more while closing, after the state is already null
    existingSessionForPlan?.let { session ->
        AlertDialog(
            onDismissRequest = { existingSessionForPlan = null },
            title = { Text(stringResource(Res.string.resume_workout)) },
            text = { Text(stringResource(Res.string.existing_workout_message, session.title.displayText())) },
            confirmButton = {
                GymButton(
                    onClick = {
                        existingSessionForPlan?.let { current ->
                            onNavigateToWorkout(current.session.planId, current.session.id)
                        }
                        existingSessionForPlan = null
                    },
                    containerColor = Primary,
                    contentColor = OnPrimary,
                    modifier = Modifier.padding(horizontal = 8.dp).height(48.dp)
                ) {
                    Text(stringResource(Res.string.resume_workout), fontWeight = FontWeight.ExtraBold)
                }
            },
            dismissButton = {
                GymButton(
                    onClick = { existingSessionForPlan = null },
                    containerColor = Color.Transparent,
                    contentColor = OnSurfaceVariant,
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(stringResource(Res.string.cancel).uppercaseUi())
                }
            },
            containerColor = SurfaceContainerHigh,
            titleContentColor = OnSurface,
            textContentColor = OnSurfaceVariant
        )
    }

    if (showQuickWorkoutDialog) {
        AlertDialog(
            modifier = Modifier.imePadding(),
            onDismissRequest = { showQuickWorkoutDialog = false },
            title = { Text(stringResource(Res.string.quick_workout)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    com.emanuel5014.trainable.ui.components.GymInputField(
                        value = quickWorkoutName,
                        onValueChange = { quickWorkoutName = it },
                        label = stringResource(Res.string.quick_workout_name_hint),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                GymButton(
                    onClick = {
                        onNavigateToQuickWorkout(quickWorkoutName.takeIf { it.isNotBlank() })
                        showQuickWorkoutDialog = false
                        quickWorkoutName = ""
                    },
                    modifier = Modifier.padding(horizontal = 8.dp).height(48.dp)
                ) {
                    Text(stringResource(Res.string.start).uppercaseUi(), fontWeight = FontWeight.ExtraBold)
                }
            },
            dismissButton = {
                GymButton(
                    onClick = { showQuickWorkoutDialog = false },
                    containerColor = Color.Transparent,
                    contentColor = OnSurfaceVariant,
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(stringResource(Res.string.cancel).uppercaseUi())
                }
            },
            containerColor = SurfaceContainerHigh,
            titleContentColor = OnSurface,
            textContentColor = OnSurfaceVariant
        )
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = uiState.gymMembershipExpiryDate ?: Clock.System.now().toEpochMilliseconds()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let {
                        actions.setGymMembershipExpiryDate(it)
                    }
                    showDatePicker = false
                }) {
                    Text(stringResource(Res.string.save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(Res.string.cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (sessionToDelete != null) {
        AlertDialog(
            onDismissRequest = { sessionToDelete = null },
            title = { Text(stringResource(Res.string.delete_session)) },
            text = { Text(stringResource(Res.string.delete_session_message)) },
            confirmButton = {
                GymButton(
                    onClick = {
                        sessionToDelete?.let { actions.deleteSession(it.session.id) }
                        sessionToDelete = null
                    },
                    containerColor = Error.copy(alpha = 0.1f),
                    contentColor = Error,
                    modifier = Modifier.padding(horizontal = 8.dp).height(48.dp)
                ) {
                    Text(stringResource(Res.string.delete).uppercaseUi(), fontWeight = FontWeight.ExtraBold)
                }
            },
            dismissButton = {
                GymButton(
                    onClick = { sessionToDelete = null },
                    containerColor = Color.Transparent,
                    contentColor = OnSurfaceVariant,
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(stringResource(Res.string.cancel).uppercaseUi())
                }
            },
            containerColor = SurfaceContainerHigh,
            titleContentColor = OnSurface,
            textContentColor = OnSurfaceVariant
        )
    }

    if (showBulkDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showBulkDeleteDialog = false },
            title = { val n = uiState.selectedSessionIds.size; Text(pluralStringResource(Res.plurals.bulk_delete_sessions_title, n, n)) },
            text = { val n = uiState.selectedSessionIds.size; Text(pluralStringResource(Res.plurals.bulk_delete_sessions_message, n, n)) },
            confirmButton = {
                GymButton(
                    onClick = {
                        actions.deleteSelectedSessions()
                        showBulkDeleteDialog = false
                    },
                    containerColor = Error.copy(alpha = 0.1f),
                    contentColor = Error,
                    modifier = Modifier.padding(horizontal = 8.dp).height(48.dp)
                ) {
                    Text(stringResource(Res.string.delete).uppercaseUi(), fontWeight = FontWeight.ExtraBold)
                }
            },
            dismissButton = {
                GymButton(
                    onClick = { showBulkDeleteDialog = false },
                    containerColor = Color.Transparent,
                    contentColor = OnSurfaceVariant,
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(stringResource(Res.string.cancel).uppercaseUi())
                }
            },
            containerColor = SurfaceContainerHigh,
            titleContentColor = OnSurface,
            textContentColor = OnSurfaceVariant
        )
    }

        if (uiState.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                GymLoadingIndicator()
            }
        } else {
            val dashboardActionList = dashboardActions(uiState)
            val weekPillFor: @Composable (WorkoutPlanEntity) -> String? = { plan ->
                if (advancedProgramming && plan.weeksCount > 1) {
                    stringResource(Res.string.week_short, plan.currentWeek) + "/" + plan.weeksCount
                } else null
            }
            val startPlan: (WorkoutPlanEntity) -> Unit = { plan ->
                val existing = unfinishedSessionForPlan(uiState, plan.id)
                if (existing != null) existingSessionForPlan = existing else onNavigateToWorkout(plan.id, null)
            }
            // The workout the live card follows, read again every second while a timer counts
            val liveSession = uiState.liveSession
            val liveNow = rememberLiveNow(
                isActive = isActive && liveSession != null,
                counting = liveSession?.session?.let { s ->
                    val now = kotlin.time.Clock.System.now().toEpochMilliseconds()
                    (s.restTimerEndTime ?: 0L) > now || (s.warmupTimerEndTime ?: 0L) > now || s.setTimerRunning || s.cardioTimerRunning
                } == true
            )
            val liveUi = liveSession?.let { LiveWorkoutUi.from(it, uiState.liveSnapshot, liveNow) }
            val workoutMode = uiState.workoutMode && liveUi != null && !uiState.isSelectionMode

            val look = rememberRedesignColors()
            // Material draws nothing behind its tonal cards
            val background = if (look.material) uiState.background.copy(style = ScreenBackgroundStyle.None) else uiState.background
            // A copy of the background for the cards to frost: in glass with the Card glass on, otherwise just blurred,
            // and only when something is drawn there (solid cards without)
            val lens = LocalPlatformGlass.current.rememberCardSource()
            val frost = if (lens == null && background.style != ScreenBackgroundStyle.None) LocalPlatformGlass.current.rememberFrostSource() else null
            val cardGlass = lens ?: frost
            val colors = if (frost == null) look else remember(look) {
                look.copy(cardMid = look.cardVeil, cardHigh = look.cardVeil, tile = look.tile.copy(alpha = 0.86f))
            }
            val scroll = rememberScrollState()
            val density = LocalDensity.current
            // Three steps as the page scrolls, so nothing in the bar ever overlaps: the veil comes first (the date
            // goes under the bar after a few dp), then the chip shrinks, and the small title shows only once the
            // chip is out of its way and the big title has gone under the bar
            fun progress(from: Dp, length: Dp) =
                ((scroll.value - with(density) { from.toPx() }) / with(density) { length.toPx() }).coerceIn(0f, 1f)
            val veilAlpha by remember(density) { derivedStateOf { progress(0.dp, 16.dp) } }
            val collapse by remember(density) { derivedStateOf { progress(8.dp, 24.dp) } }
            val smallTitleAlpha by remember(density) { derivedStateOf { progress(28.dp, 12.dp) } }
            val bigTitleAlpha = { 1f - progress(10.dp, 28.dp) }
            val title = stringResource(Res.string.nav_dashboard)
            val today = uiState.weekDays.firstOrNull { it.isToday }?.date
                ?: Clock.System.todayIn(TimeZone.currentSystemDefault())
            val onMembershipClick = { showMembershipSheet = true }
            val profile = uiState.profile
            // Each photo is read only while it is in use
            val avatarPhoto = rememberProfilePhoto(ProfilePhoto.Avatar, if (profile.avatar == AvatarStyle.Photo) profile.avatarPhoto else 0L)
            val backgroundPhoto = rememberProfilePhoto(
                ProfilePhoto.Background,
                if (background.style == ScreenBackgroundStyle.Photo) background.photo else 0L
            )

            // Unfinished workouts first (the followed one as the live card), then the week with the routine to do
            // next, then the other routine on its own card
            val resumeActions = dashboardActionList.filterIsInstance<DashboardAction.Resume>().let { list ->
                if (workoutMode) list.filter { it.session.session.id != liveSession?.session?.id } else list
            }
            val routineActions = if (workoutMode) emptyList() else dashboardActionList.filter { it !is DashboardAction.Resume }
            val nextRoutine = routineActions.firstOrNull()

            // The routine held down, with its window; where its row is comes from the row itself
            val labels = rememberPrescriptionLabels(uiState.weightUnit)
            var previewed by remember { mutableStateOf<DashboardAction?>(null) }
            val previewProgress = remember { Animatable(0f) }
            var pageArea by remember { mutableStateOf<LayoutCoordinates?>(null) }
            val rows = remember { mutableMapOf<Int, LayoutCoordinates>() }
            // Whether the card of the workout in progress can be seen right now: the pill over the bar shows when it cannot
            var liveShown by remember { mutableStateOf(false) }
            val underBar = with(density) { (WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + Redesign.TopBarHeight).toPx() }
            val liveWatch = Modifier.onGloballyPositioned { at ->
                val box = at.boundsInRoot()
                liveShown = box.width > 0f && box.bottom - maxOf(box.top, underBar) > at.size.height * 0.4f
            }
            LivePillEffect(
                liveSession?.let { running ->
                    val id = running.session.id
                    LivePill(
                        session = running,
                        snapshot = uiState.liveSnapshot,
                        shownOnDashboard = liveShown || uiState.isSelectionMode || previewed != null,
                        onOpen = { onNavigateToWorkout(running.session.planId, id) },
                        onSkipRest = { actions.adjustRest(id, RestButton.SKIP) },
                        onSetDone = { token -> onLogSet(running.session.planId, id, token) }
                    )
                }
            )
            val contentsFor: @Composable (WorkoutPlanEntity) -> RoutineContents? = { plan ->
                val routine = uiState.routines[plan.id]
                remember(routine, advancedProgramming) { routine?.let { RoutineContents.of(it, advancedProgramming) } }
            }
            // "Week 2/4 · 4 exercises · 13 sets"
            val metaFor: @Composable (WorkoutPlanEntity) -> String? = { plan ->
                listOfNotNull(weekPillFor(plan), contentsFor(plan)?.summary()).joinToString(" \u00B7 ").ifEmpty { plan.note }
            }
            val routineLine: @Composable (DashboardAction, WorkoutPlanEntity, Modifier) -> Unit = { action, plan, modifier ->
                DashboardActionLine(
                    action = action,
                    meta = metaFor(plan),
                    colors = colors,
                    modifier = modifier
                        .onGloballyPositioned { rows[plan.id] = it }
                        // Its place is taken by the window while that is open
                        .graphicsLayer { alpha = if (previewed?.planOrNull?.id == plan.id) 0f else 1f }
                )
            }
            val haptics = LocalHapticFeedback.current
            val openPreview: (DashboardAction) -> Unit = { action ->
                if (action.planOrNull?.let { uiState.routines[it.id] } != null) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    previewed = action
                }
            }

            Scaffold(containerColor = colors.page) { paddingValues ->
                val top = paddingValues.calculateTopPadding()
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .onGloballyPositioned { pageArea = it }
                        .graphicsLayer {
                            val radius = if (previewed == null) 0f else PreviewBlur.toPx() * previewProgress.value
                            renderEffect = if (radius > 0.5f) BlurEffect(radius, radius, TileMode.Clamp) else null
                        }
                ) {
                    ScreenBackgroundLayer(
                        background = background,
                        colors = colors,
                        photo = backgroundPhoto,
                        modifier = Modifier.fillMaxSize().let { base -> cardGlass?.record(base) ?: base }
                    )
                    CompositionLocalProvider(
                        LocalCardGlass provides cardGlass,
                        LocalTextStyle provides LocalTextStyle.current.copy(letterSpacing = 0.sp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(scroll)
                                .padding(top = top + Redesign.TopBarHeight + 12.dp)
                                .padding(horizontal = Redesign.Margin)
                                .padding(bottom = paddingValues.calculateBottomPadding() + bottomClearance),
                            verticalArrangement = Arrangement.spacedBy(Redesign.Gap)
                        ) {
                            DashboardHeader(
                                today = today, title = title, next = stringResource(Res.string.nav_routines), onNext = onOpenRoutines,
                                colors = colors, titleAlpha = bigTitleAlpha
                            )

                            if (workoutMode && liveUi != null && liveSession != null) {
                                // Workout mode: the live panel and the exercise list first, the rest under them
                                val open = { onNavigateToWorkout(liveSession.session.planId, liveSession.session.id) }
                                Box(liveWatch) { LiveWorkoutPanel(
                                    ui = liveUi,
                                    buttons = uiState.restButtons,
                                    isActive = isActive,
                                    onOpen = open,
                                    onRest = { actions.adjustRest(liveSession.session.id, it) },
                                    onSetDone = { token -> onLogSet(liveSession.session.planId, liveSession.session.id, token) },
                                    // The same confirmation as swiping a resume card away
                                    onDelete = { sessionToDelete = liveSession }
                                ) }
                                LiveExerciseList(liveUi, onOpen = open)
                            }

                            // The newcomer's six steps; the Dashboard knows the workout to pick up again
                            if (!uiState.isSelectionMode) {
                                FirstStepsCard(onStep = { step ->
                                    val open = uiState.unfinishedSessions.firstOrNull()
                                    when (step) {
                                        FirstStep.Setup -> {}
                                        FirstStep.Routine, FirstStep.Workout -> guide?.navigate?.invoke(GuideDestination.Routines)
                                        FirstStep.Set ->
                                            if (open != null) onNavigateToWorkout(open.session.planId, open.session.id)
                                            else guide?.navigate?.invoke(GuideDestination.Routines)
                                        FirstStep.History -> guide?.navigate?.invoke(GuideDestination.History)
                                        FirstStep.Backup -> guide?.navigate?.invoke(GuideDestination.Settings)
                                    }
                                })
                            }

                            resumeActions.forEachIndexed { index, action ->
                                key(action.session.session.id) {
                                    val session = action.session
                                    val haptic = LocalHapticFeedback.current
                                    val selected = uiState.selectedSessionIds.contains(session.session.id)
                                    val onClick = {
                                        if (uiState.isSelectionMode) actions.toggleSelection(session.session.id)
                                        else onNavigateToWorkout(session.session.planId, session.session.id)
                                    }
                                    val onLongClick = {
                                        if (!uiState.swipeActionsEnabled || uiState.isSelectionMode) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            actions.toggleSelection(session.session.id)
                                        }
                                    }
                                    val live = liveUi?.takeIf {
                                        index == 0 && session.session.id == it.sessionId && !uiState.isSelectionMode && !workoutMode
                                    }
                                    Box(
                                        Modifier.guideAnchor(
                                            GuideTip.DashboardResume,
                                            enabled = index == 0 && uiState.swipeActionsEnabled && !uiState.isSelectionMode
                                        )
                                    ) {
                                        SessionSwipeToDelete(
                                            enabled = uiState.swipeActionsEnabled,
                                            onDeleteRequest = { sessionToDelete = session }
                                        ) {
                                            if (live != null) {
                                                Box(liveWatch) { LiveWorkoutCard(live, isActive, onClick, onLongClick) }
                                            } else {
                                                DashboardActionCard(
                                                    action = action,
                                                    meta = stringResource(Res.string.started, DateFormatter.format(session.session.timestamp)),
                                                    colors = colors,
                                                    isSelected = selected,
                                                    isSelectionMode = uiState.isSelectionMode,
                                                    onClick = onClick,
                                                    onLongClick = onLongClick
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            WeekCard(
                                colors = colors,
                                workoutsThisWeek = uiState.workoutsThisWeek,
                                weeklyGoal = uiState.weeklyGoal,
                                cardioThisWeek = uiState.cardioWorkoutsThisWeek,
                                days = uiState.weekDays,
                                modifier = Modifier.guideAnchor(GuideTip.DashboardWidgets, enabled = pastFirstSet),
                                isActive = isActive,
                                bottom = when {
                                    nextRoutine != null -> {
                                        {
                                            nextRoutine.planOrNull?.let { plan ->
                                                routineLine(
                                                    nextRoutine, plan,
                                                    Modifier.redesignPress(
                                                        onClickLabel = stringResource(Res.string.open_routine),
                                                        onLongClickLabel = stringResource(Res.string.home_preview),
                                                        onLongClick = { openPreview(nextRoutine) },
                                                        onClick = { onNavigateToRoutine(plan.id) }
                                                    )
                                                )
                                            }
                                        }
                                    }
                                    dashboardActionList.isEmpty() -> {
                                        { NoRoutinesInvite() }
                                    }
                                    else -> null
                                }
                            )

                            routineActions.drop(1).forEach { action ->
                                val plan = action.planOrNull ?: return@forEach
                                RedesignCard(
                                    body = colors.cardMid,
                                    onClick = { onNavigateToRoutine(plan.id) },
                                    onLongClick = { openPreview(action) },
                                    modifier = Modifier.fillMaxWidth()
                                ) { routineLine(action, plan, Modifier) }
                            }

                            if (showQuickButton && !workoutMode) {
                                QuickWorkoutButton(
                                    onClick = { showQuickWorkoutDialog = true },
                                    modifier = Modifier.guideAnchor(GuideTip.DashboardQuick)
                                )
                            }

                            WidgetsSection(
                                widgets = uiState.homeWidgets,
                                stats = uiState.widgetStats,
                                weightUnit = uiState.weightUnit,
                                colors = colors,
                                onManage = { showWidgetsSheet = true },
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    }

                    // The page comes back under the bar as the content scrolls beneath it: solid down to the bar's
                    // bottom edge, so the small title never sits on a card's text, then a short fade
                    val barBottom = top + Redesign.TopBarHeight + 8.dp
                    val veil = barBottom + 28.dp
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(veil)
                            .alpha(veilAlpha)
                            .background(
                                Brush.verticalGradient(
                                    0f to colors.page,
                                    barBottom / veil to colors.page,
                                    1f to Color.Transparent
                                )
                            )
                    )
                    RedesignText {
                        DashboardTopBar(
                            collapse = collapse,
                            titleAlpha = smallTitleAlpha,
                            title = title,
                            colors = colors,
                            username = uiState.username,
                            profile = profile,
                            avatarPhoto = avatarPhoto,
                            expiryMillis = uiState.gymMembershipExpiryDate,
                            isSelectionMode = uiState.isSelectionMode,
                            selectedCount = uiState.selectedSessionIds.size,
                            onClearSelection = { actions.clearSelection() },
                            onDeleteSelection = { showBulkDeleteDialog = true },
                            onLogoTripleClick = handleNavigateToPhysicalChecks,
                            onMembershipClick = onMembershipClick,
                            modifier = Modifier.padding(top = top)
                        )
                    }
                }

                previewed?.let { action ->
                    val plan = action.planOrNull ?: return@let
                    val contents = contentsFor(plan) ?: return@let
                    Box(Modifier.fillMaxSize()) {
                        RedesignText {
                            RoutinePreview(
                                contents = contents,
                                progress = previewProgress,
                                from = {
                                    val area = pageArea?.takeIf { it.isAttached }
                                    val row = rows[plan.id]?.takeIf { it.isAttached }
                                    if (area != null && row != null) area.localBoundingBoxOf(row, clipBounds = false) else null
                                },
                                languageCode = languageCode,
                                labels = labels,
                                colors = look,
                                line = { DashboardActionLine(action, metaFor(plan), look) },
                                onStart = { startPlan(plan) },
                                onOpen = { onNavigateToRoutine(plan.id) },
                                onShare = { onShareRoutine(plan.id) },
                                onClosed = { previewed = null }
                            )
                        }
                    }
                }
            }

            if (showMembershipSheet) {
                val cardPhoto = rememberProfilePhoto(
                    ProfilePhoto.Card,
                    if (profile.decoration == CardDecoration.Photo) profile.cardPhoto else 0L
                )
                MembershipSheet(
                    look = profile,
                    name = uiState.username,
                    expiryMillis = uiState.gymMembershipExpiryDate,
                    avatarPhoto = avatarPhoto,
                    cardPhoto = cardPhoto,
                    colors = colors,
                    onRenew = { months -> actions.setGymMembershipExpiryDate(renewedExpiry(uiState.gymMembershipExpiryDate, months)) },
                    onChooseDate = {
                        showMembershipSheet = false
                        showDatePicker = true
                    },
                    onRemove = { actions.setGymMembershipExpiryDate(null) },
                    onCustomize = {
                        showMembershipSheet = false
                        onNavigateToProfile()
                    },
                    onDismiss = { showMembershipSheet = false }
                )
            }

            if (showWidgetsSheet) {
                WidgetsSheet(
                    onHome = uiState.homeWidgets,
                    colors = colors,
                    onToggle = actions::setWidgetOnHome,
                    onDismiss = { showWidgetsSheet = false }
                )
            }
        }
}

private val DashboardAction.planOrNull: WorkoutPlanEntity?
    get() = when (this) {
        is DashboardAction.Today -> plan
        is DashboardAction.Suggested -> plan
        is DashboardAction.Resume -> null
    }

/**
 * The expiry after a quick renewal of [months]: counted from the current expiry while it still runs, from today
 * once it is over or was never set. Stored at the day's UTC midnight, as the date picker stores it.
 */
private fun renewedExpiry(current: Long?, months: Int): Long {
    val now = Clock.System.now().toEpochMilliseconds()
    val base = if (current != null && current > now) current else now
    return Instant.fromEpochMilliseconds(base)
        .toLocalDateTime(TimeZone.UTC)
        .date
        .plus(months, DateTimeUnit.MONTH)
        .atStartOfDayIn(TimeZone.UTC)
        .toEpochMilliseconds()
}
