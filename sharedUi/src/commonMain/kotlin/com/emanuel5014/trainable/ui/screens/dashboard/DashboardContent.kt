package com.emanuel5014.trainable.ui.screens.dashboard

import com.emanuel5014.trainable.ui.guide.guideStepDone
import com.emanuel5014.trainable.ui.guide.guideFirstStepsShown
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.local.relation.SessionWithPlanName
import com.emanuel5014.trainable.data.model.NavBarStyle
import com.emanuel5014.trainable.ui.components.GymButton
import com.emanuel5014.trainable.ui.components.GymIconButton
import com.emanuel5014.trainable.ui.components.GymLoadingIndicator
import com.emanuel5014.trainable.ui.components.LocalNavBarStyle
import com.emanuel5014.trainable.ui.components.NavBarAction
import com.emanuel5014.trainable.ui.components.NavBarActionEffect
import com.emanuel5014.trainable.ui.components.NavBarPage
import com.emanuel5014.trainable.ui.components.navBarBottomClearance
import com.emanuel5014.trainable.ui.theme.Error
import com.emanuel5014.trainable.ui.theme.OnPrimary
import com.emanuel5014.trainable.ui.theme.OnSurface
import com.emanuel5014.trainable.ui.theme.OnSurfaceVariant
import com.emanuel5014.trainable.ui.theme.Primary
import com.emanuel5014.trainable.ui.theme.ResponsiveSize
import com.emanuel5014.trainable.ui.theme.Spacing
import com.emanuel5014.trainable.ui.theme.Surface
import com.emanuel5014.trainable.ui.theme.SurfaceContainerHigh
import com.emanuel5014.trainable.ui.util.DateFormatter
import com.emanuel5014.trainable.sharedui.resources.Res
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant
import com.emanuel5014.trainable.sharedui.resources.ic_app_logo
import com.emanuel5014.trainable.sharedui.resources.ic_app_logo_static
import com.emanuel5014.trainable.sharedui.resources.cancel
import com.emanuel5014.trainable.sharedui.resources.choose_custom_date
import com.emanuel5014.trainable.sharedui.resources.delete
import com.emanuel5014.trainable.sharedui.resources.delete_session
import com.emanuel5014.trainable.sharedui.resources.delete_session_message
import com.emanuel5014.trainable.sharedui.resources.existing_workout_message
import com.emanuel5014.trainable.sharedui.resources.gym_membership
import com.emanuel5014.trainable.sharedui.resources.month_1
import com.emanuel5014.trainable.sharedui.resources.months_3
import com.emanuel5014.trainable.sharedui.resources.months_6
import com.emanuel5014.trainable.sharedui.resources.nav_settings
import com.emanuel5014.trainable.sharedui.resources.quick_renewal
import com.emanuel5014.trainable.sharedui.resources.quick_workout
import com.emanuel5014.trainable.sharedui.resources.quick_workout_name_hint
import com.emanuel5014.trainable.sharedui.resources.remove_membership
import com.emanuel5014.trainable.sharedui.resources.resume_workout
import com.emanuel5014.trainable.sharedui.resources.save
import com.emanuel5014.trainable.sharedui.resources.selected
import com.emanuel5014.trainable.sharedui.resources.start
import com.emanuel5014.trainable.sharedui.resources.tap_to_set
import com.emanuel5014.trainable.sharedui.resources.valid_thru
import com.emanuel5014.trainable.sharedui.resources.week_short
import com.emanuel5014.trainable.sharedui.resources.year_1
import com.emanuel5014.trainable.ui.util.uppercaseUi
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalDensity
import com.emanuel5014.trainable.sharedui.resources.nav_dashboard
import com.emanuel5014.trainable.ui.glass.LocalPlatformGlass
import com.emanuel5014.trainable.ui.redesign.LocalCardGlass
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.ScreenBackgroundLayer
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
    onNavigateToSettings: () -> Unit,
    onNavigateToWorkout: (planId: Int?, sessionId: Int?) -> Unit,
    onNavigateToQuickWorkout: (name: String?) -> Unit,
    onNavigateToPhysicalChecks: () -> Unit,
    /** "Serie fatta" in workout mode: open the workout, which ticks the set of [token] if it is still the one to do. */
    onLogSet: (planId: Int, sessionId: Int, token: String) -> Unit = { planId, sessionId, _ -> onNavigateToWorkout(planId, sessionId) }
) {
    val handleNavigateToPhysicalChecks = onNavigateToPhysicalChecks
    val advancedProgramming = com.emanuel5014.trainable.ui.components.LocalAdvancedProgramming.current
    var showMembershipDialog by remember { mutableStateOf(false) }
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
    // With the expressive navbar the quick workout button lives next to it instead of under the actions here
    val showQuickButton = LocalNavBarStyle.current != NavBarStyle.Expressive
    val bottomClearance = navBarBottomClearance()
    val quickWorkoutLabel = stringResource(Res.string.quick_workout)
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

    if (showMembershipDialog) {
        AlertDialog(
            onDismissRequest = { showMembershipDialog = false },
            title = {
                Text(
                    text = stringResource(Res.string.gym_membership).uppercaseUi(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                    color = OnSurface
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val currentExpiry = uiState.gymMembershipExpiryDate
                    if (currentExpiry != null) {
                        Text(
                            text = "${stringResource(Res.string.valid_thru)} ${DateFormatter.format(currentExpiry)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = OnSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Text(
                            text = stringResource(Res.string.tap_to_set),
                            style = MaterialTheme.typography.bodyMedium,
                            color = OnSurfaceVariant
                        )
                    }
                    
                    Text(
                        text = stringResource(Res.string.quick_renewal).uppercaseUi(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Primary,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    )
                    
                    val options = listOf(
                        Pair(Res.string.month_1, 1),
                        Pair(Res.string.months_3, 3),
                        Pair(Res.string.months_6, 6),
                        Pair(Res.string.year_1, 12)
                    )
                    
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (i in 0 until options.size step 2) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                for (j in 0..1) {
                                    if (i + j < options.size) {
                                        val option = options[i + j]
                                            GymButton(
                                                onClick = {
                                                    val now = Clock.System.now().toEpochMilliseconds()
                                                    val baseTime = if (currentExpiry != null && currentExpiry > now) {
                                                        currentExpiry
                                                    } else {
                                                        now
                                                    }
                                                    val baseLocalDate = Instant.fromEpochMilliseconds(baseTime)
                                                        .toLocalDateTime(TimeZone.UTC)
                                                        .date
                                                    val newExpiry = baseLocalDate.plus(option.second, DateTimeUnit.MONTH)
                                                        .atStartOfDayIn(TimeZone.UTC)
                                                        .toEpochMilliseconds()
                                                    actions.setGymMembershipExpiryDate(newExpiry)
                                                    showMembershipDialog = false
                                                },
                                                containerColor = Primary,
                                                contentColor = OnPrimary,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                            ) {
                                            Text(
                                                text = "+ ${stringResource(option.first)}",
                                                fontWeight = FontWeight.Bold,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    
                    HorizontalDivider(color = Surface.copy(alpha = 0.5f))
                    
                    GymButton(
                        onClick = {
                            showMembershipDialog = false
                            showDatePicker = true
                        },
                        containerColor = Primary,
                        contentColor = OnPrimary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(
                            text = stringResource(Res.string.choose_custom_date).uppercaseUi(),
                            fontWeight = FontWeight.ExtraBold,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    
                    if (currentExpiry != null) {
                        GymButton(
                            onClick = {
                                actions.setGymMembershipExpiryDate(null)
                                showMembershipDialog = false
                            },
                            containerColor = Error.copy(alpha = 0.1f),
                            contentColor = Error,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(Res.string.remove_membership).uppercaseUi(),
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showMembershipDialog = false }) {
                    Text(stringResource(Res.string.cancel).uppercaseUi(), fontWeight = FontWeight.Bold)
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

            val colors = rememberRedesignColors()
            // A copy of the background for the cards to frost; null with the Card glass off (solid cards)
            val cardGlass = LocalPlatformGlass.current.rememberCardSource()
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
            val title = stringResource(Res.string.nav_dashboard)
            val today = uiState.weekDays.firstOrNull { it.isToday }?.date
                ?: Clock.System.todayIn(TimeZone.currentSystemDefault())
            val onMembershipClick = {
                if (uiState.gymMembershipExpiryDate == null) showDatePicker = true else showMembershipDialog = true
            }

            // Unfinished workouts first (the followed one as the live card), then the week with the routine to do
            // next, then the other routine on its own card
            val resumeActions = dashboardActionList.filterIsInstance<DashboardAction.Resume>().let { list ->
                if (workoutMode) list.filter { it.session.session.id != liveSession?.session?.id } else list
            }
            val routineActions = if (workoutMode) emptyList() else dashboardActionList.filter { it !is DashboardAction.Resume }
            val nextRoutine = routineActions.firstOrNull()

            Scaffold(containerColor = colors.page) { paddingValues ->
                val top = paddingValues.calculateTopPadding()
                Box(modifier = Modifier.fillMaxSize()) {
                    ScreenBackgroundLayer(
                        background = uiState.background,
                        colors = colors,
                        modifier = Modifier.fillMaxSize().let { base -> cardGlass?.record(base) ?: base }
                    )
                    CompositionLocalProvider(LocalCardGlass provides cardGlass) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(scroll)
                                .padding(top = top + Redesign.TopBarHeight + 12.dp)
                                .padding(horizontal = Redesign.Margin)
                                .padding(bottom = paddingValues.calculateBottomPadding() + bottomClearance),
                            verticalArrangement = Arrangement.spacedBy(Redesign.Gap)
                        ) {
                            DashboardHeader(today = today, title = title, colors = colors, titleAlpha = 1f - collapse)

                            if (workoutMode && liveUi != null && liveSession != null) {
                                // Workout mode: the live panel and the exercise list first, the rest under them
                                val open = { onNavigateToWorkout(liveSession.session.planId, liveSession.session.id) }
                                LiveWorkoutPanel(
                                    ui = liveUi,
                                    buttons = uiState.restButtons,
                                    isActive = isActive,
                                    onOpen = open,
                                    onRest = { actions.adjustRest(liveSession.session.id, it) },
                                    onSetDone = { token -> onLogSet(liveSession.session.planId, liveSession.session.id, token) },
                                    // The same confirmation as swiping a resume card away
                                    onDelete = { sessionToDelete = liveSession }
                                )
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
                                                LiveWorkoutCard(live, isActive, onClick, onLongClick)
                                            } else {
                                                DashboardActionCard(
                                                    action = action,
                                                    weekPill = null,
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
                                bottom = when {
                                    nextRoutine != null -> {
                                        {
                                            val plan = when (nextRoutine) {
                                                is DashboardAction.Today -> nextRoutine.plan
                                                is DashboardAction.Suggested -> nextRoutine.plan
                                                is DashboardAction.Resume -> null
                                            }
                                            DashboardActionLine(
                                                action = nextRoutine,
                                                weekPill = plan?.let { weekPillFor(it) },
                                                colors = colors,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(Redesign.TileRadius))
                                                    .clickable { plan?.let(startPlan) }
                                            )
                                        }
                                    }
                                    dashboardActionList.isEmpty() -> {
                                        { NoRoutinesInvite() }
                                    }
                                    else -> null
                                }
                            )

                            routineActions.drop(1).forEach { action ->
                                val plan = when (action) {
                                    is DashboardAction.Today -> action.plan
                                    is DashboardAction.Suggested -> action.plan
                                    is DashboardAction.Resume -> null
                                } ?: return@forEach
                                DashboardActionCard(
                                    action = action,
                                    weekPill = weekPillFor(plan),
                                    colors = colors,
                                    isSelected = false,
                                    isSelectionMode = false,
                                    onClick = { startPlan(plan) },
                                    onLongClick = null
                                )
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
                    DashboardTopBar(
                        collapse = collapse,
                        titleAlpha = smallTitleAlpha,
                        title = title,
                        colors = colors,
                        username = uiState.username,
                        expiryMillis = uiState.gymMembershipExpiryDate,
                        isSelectionMode = uiState.isSelectionMode,
                        selectedCount = uiState.selectedSessionIds.size,
                        onClearSelection = { actions.clearSelection() },
                        onDeleteSelection = { showBulkDeleteDialog = true },
                        onLogoTripleClick = handleNavigateToPhysicalChecks,
                        onMembershipClick = onMembershipClick,
                        onSettingsClick = onNavigateToSettings,
                        modifier = Modifier.padding(top = top)
                    )
                }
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
