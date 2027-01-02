package com.emanuel5014.trainable.ui.screens.dashboard

import com.emanuel5014.trainable.ui.redesign.InLeftColumn
import com.emanuel5014.trainable.ui.redesign.InRightColumn
import com.emanuel5014.trainable.ui.redesign.pageSides
import com.emanuel5014.trainable.ui.redesign.rememberPageColumns
import androidx.compose.ui.graphics.vector.ImageVector
import com.emanuel5014.trainable.sharedui.resources.quick_name_field
import com.emanuel5014.trainable.sharedui.resources.quick_name_title
import com.emanuel5014.trainable.ui.components.NavBarAsk
import com.emanuel5014.trainable.sharedui.resources.cardio_cat_label
import com.emanuel5014.trainable.sharedui.resources.quick_menu_cardio_detail
import com.emanuel5014.trainable.sharedui.resources.quick_menu_normal_detail
import com.emanuel5014.trainable.sharedui.resources.quick_menu_normal
import com.emanuel5014.trainable.ui.components.NavBarMenuItem
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.local.entity.WorkoutPlanEntity
import com.emanuel5014.trainable.data.local.relation.SessionWithPlanName
import com.emanuel5014.trainable.data.model.AvatarStyle
import com.emanuel5014.trainable.data.model.CardDecoration
import com.emanuel5014.trainable.domain.guide.FirstStep
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.existing_workout_message
import com.emanuel5014.trainable.sharedui.resources.expiration_date
import com.emanuel5014.trainable.sharedui.resources.home_preview
import com.emanuel5014.trainable.sharedui.resources.home_quick_workout
import com.emanuel5014.trainable.sharedui.resources.nav_dashboard
import com.emanuel5014.trainable.sharedui.resources.nav_routines
import com.emanuel5014.trainable.sharedui.resources.resume_workout
import com.emanuel5014.trainable.sharedui.resources.start
import com.emanuel5014.trainable.sharedui.resources.week_short
import com.emanuel5014.trainable.ui.components.GymLoadingIndicator
import com.emanuel5014.trainable.ui.components.LivePill
import com.emanuel5014.trainable.ui.components.LivePillEffect
import com.emanuel5014.trainable.ui.components.NavBarAction
import com.emanuel5014.trainable.ui.components.NavBarActionEffect
import com.emanuel5014.trainable.ui.components.NavBarPage
import com.emanuel5014.trainable.ui.components.navBarBottomClearance
import com.emanuel5014.trainable.ui.components.rememberPrescriptionLabels
import com.emanuel5014.trainable.ui.guide.FirstStepsCard
import com.emanuel5014.trainable.ui.guide.GuideDestination
import com.emanuel5014.trainable.ui.guide.GuideTip
import com.emanuel5014.trainable.ui.guide.LocalGuide
import com.emanuel5014.trainable.ui.guide.guideAnchor
import com.emanuel5014.trainable.ui.guide.guideFirstStepsShown
import com.emanuel5014.trainable.ui.guide.guideStepDone
import com.emanuel5014.trainable.ui.profile.ProfilePhoto
import com.emanuel5014.trainable.ui.profile.rememberProfilePhoto
import com.emanuel5014.trainable.ui.redesign.DateWheelDialog
import com.emanuel5014.trainable.ui.redesign.LocalCardGlass
import com.emanuel5014.trainable.ui.redesign.previewBlur
import com.emanuel5014.trainable.ui.redesign.PreviewFinger
import com.emanuel5014.trainable.ui.redesign.IconButtonOrigin
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.navigation.PageGrowth
import com.emanuel5014.trainable.ui.navigation.pageOrigin
import com.emanuel5014.trainable.ui.redesign.RedesignCard
import com.emanuel5014.trainable.ui.redesign.RedesignConfirm
import com.emanuel5014.trainable.ui.redesign.RedesignText
import com.emanuel5014.trainable.ui.redesign.ScreenBackgroundLayer
import com.emanuel5014.trainable.ui.redesign.TopBarProgress
import com.emanuel5014.trainable.ui.redesign.TopBarVeil
import com.emanuel5014.trainable.ui.redesign.pivotBackground
import com.emanuel5014.trainable.ui.redesign.pivotItem
import com.emanuel5014.trainable.ui.redesign.previewFinger
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.redesign.rememberSectionLook
import com.emanuel5014.trainable.ui.screens.history.displayText
import com.emanuel5014.trainable.ui.screens.history.title
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn
import org.jetbrains.compose.resources.stringResource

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
    /** A workout with no routine, with the name it was given, if any; with `cardio` it starts by asking which one. */
    onNavigateToQuickWorkout: (cardio: Boolean, name: String?) -> Unit,
    onNavigateToPhysicalChecks: () -> Unit,
    /** The Profile page in Settings, where the membership card's look is chosen. */
    onNavigateToProfile: () -> Unit,
    /** "Serie fatta" on the pill of the workout in progress: open the workout, which ticks the set of [token] if it is still the one to do. */
    onLogSet: (planId: Int, sessionId: Int, token: String) -> Unit = { planId, sessionId, _ -> onNavigateToWorkout(planId, sessionId) }
) {
    val handleNavigateToPhysicalChecks = onNavigateToPhysicalChecks
    val advancedProgramming = com.emanuel5014.trainable.ui.components.LocalAdvancedProgramming.current
    var showMembershipSheet by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var existingSessionForPlan by remember { mutableStateOf<SessionWithPlanName?>(null) }
    var showWidgetsSheet by remember { mutableStateOf(false) }
    // The + of the widgets, which opens into their sheet
    var widgetsOrigin by remember { mutableStateOf<IconButtonOrigin?>(null) }

    val guide = LocalGuide.current
    // The Dashboard's less obvious corners are told once the first set is logged, not at the very first launch
    val pastFirstSet = guideStepDone(FirstStep.Set)
    // The quick workout lives in the navbar's own button, unless the bar has none. While a workout is in progress its
    // pill takes that place
    val inProgress = uiState.liveSession != null
    val bottomClearance = navBarBottomClearance()
    val quickWorkoutLabel = stringResource(Res.string.home_quick_workout)
    val normalLabel = stringResource(Res.string.quick_menu_normal)
    val normalDetail = stringResource(Res.string.quick_menu_normal_detail)
    val cardioLabel = stringResource(Res.string.cardio_cat_label)
    val cardioDetail = stringResource(Res.string.quick_menu_cardio_detail)
    val start = stringResource(Res.string.start)
    val nameQuestion = stringResource(Res.string.quick_name_title)
    val nameField = stringResource(Res.string.quick_name_field)
    fun quick(icon: ImageVector, label: String, detail: String, cardio: Boolean) = NavBarMenuItem(
        icon, label, detail, NavBarAsk(nameQuestion, nameField, start) { onNavigateToQuickWorkout(cardio, it) }
    ) { onNavigateToQuickWorkout(cardio, null) }
    NavBarActionEffect(
        page = NavBarPage.Dashboard,
        action = if (uiState.isLoading || inProgress) null else NavBarAction.Menu(
            icon = Icons.Rounded.Bolt, label = quickWorkoutLabel, tip = GuideTip.DashboardQuick,
            items = listOf(
                quick(Icons.Rounded.FitnessCenter, normalLabel, normalDetail, cardio = false),
                quick(Icons.AutoMirrored.Rounded.DirectionsRun, cardioLabel, cardioDetail, cardio = true)
            )
        )
    )

    val dialogColors = rememberRedesignColors()
    // Read once: on iOS the dialog composes its content once more while closing, after the state is already null
    existingSessionForPlan?.let { session ->
        val resume = stringResource(Res.string.resume_workout)
        RedesignConfirm(
            title = resume,
            text = stringResource(Res.string.existing_workout_message, session.title.displayText()),
            confirmLabel = resume,
            colors = dialogColors,
            onDismiss = { existingSessionForPlan = null }
        ) {
            existingSessionForPlan = null
            onNavigateToWorkout(session.session.planId, session.session.id)
        }
    }

    if (showDatePicker) {
        DateWheelDialog(
            title = stringResource(Res.string.expiration_date),
            initialMillis = uiState.gymMembershipExpiryDate ?: Clock.System.now().toEpochMilliseconds(),
            colors = dialogColors,
            onDismiss = { showDatePicker = false }
        ) {
            actions.setGymMembershipExpiryDate(it)
            showDatePicker = false
        }
    }

        if (uiState.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                GymLoadingIndicator()
            }
        } else {
            val weekPillFor: @Composable (WorkoutPlanEntity) -> String? = { plan ->
                if (advancedProgramming && plan.weeksCount > 1) {
                    stringResource(Res.string.week_short, plan.currentWeek) + "/" + plan.weeksCount
                } else null
            }
            val liveSession = uiState.liveSession

            val section = rememberSectionLook(uiState.background)
            val look = section.solid
            val colors = section.colors
            val cardGlass = section.cardGlass
            // The workout opens out of the routine that was tapped (PageGrowth)
            val startPlan: (WorkoutPlanEntity, Dp, Color) -> Unit = { plan, corner, fill ->
                val existing = unfinishedSessionForPlan(uiState, plan.id)
                if (existing != null) existingSessionForPlan = existing
                else {
                    PageGrowth.launch(homeRoutineKey(plan.id), corner, fill, colors.page, colors.material, closesBack = false, fills = true)
                    onNavigateToWorkout(plan.id, null)
                }
            }
            val scroll = rememberScrollState()
            val density = LocalDensity.current
            val bar = remember(density, scroll) { TopBarProgress { with(density) { scroll.value.toDp().value } } }
            val collapse by remember(bar) { derivedStateOf { bar.collapse } }
            val smallTitleAlpha by remember(bar) { derivedStateOf { bar.smallTitle } }
            val title = stringResource(Res.string.nav_dashboard)
            val today = uiState.weekDays.firstOrNull { it.isToday }?.date
                ?: Clock.System.todayIn(TimeZone.currentSystemDefault())
            val onMembershipClick = { showMembershipSheet = true }
            val profile = uiState.profile
            // Each photo is read only while it is in use
            val avatarPhoto = rememberProfilePhoto(ProfilePhoto.Avatar, if (profile.avatar == AvatarStyle.Photo) profile.avatarPhoto else 0L)

            // The week with the routine to do next, then the other routine on its own card. The workout in progress is the
            // pill over the bar, here as on every other tab
            val routineActions = dashboardActions(uiState).filter { it !is DashboardAction.Resume }
            val nextRoutine = routineActions.firstOrNull()

            // The routine held down, with its window; where its row is comes from the row itself
            val labels = rememberPrescriptionLabels(uiState.weightUnit)
            var previewed by remember { mutableStateOf<DashboardAction?>(null) }
            val previewProgress = remember { Animatable(0f) }
            val previewFinger = remember { PreviewFinger() }
            var pageArea by remember { mutableStateOf<LayoutCoordinates?>(null) }
            val rows = remember { mutableMapOf<Int, LayoutCoordinates>() }
            LivePillEffect(
                liveSession?.let { running ->
                    val id = running.session.id
                    LivePill(
                        session = running,
                        snapshot = uiState.liveSnapshot,
                        hiddenOnDashboard = previewed != null,
                        onOpen = { onNavigateToWorkout(running.session.planId, id) },
                        onSkipRest = { actions.adjustRest(id, RestButton.SKIP) },
                        onSetDone = { token -> onLogSet(running.session.planId, id, token) },
                        onDelete = { actions.deleteSession(id) }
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

            Scaffold(containerColor = Color.Transparent) { paddingValues ->
                val top = paddingValues.calculateTopPadding()
                val previewBlur = previewBlur()
                val columns = rememberPageColumns()
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .previewFinger(previewFinger)
                        .onGloballyPositioned { pageArea = it }
                        .graphicsLayer {
                            val radius = if (previewed == null) 0f else previewBlur.toPx() * previewProgress.value
                            renderEffect = if (radius > 0.5f) BlurEffect(radius, radius, TileMode.Clamp) else null
                        }
                ) {
                    ScreenBackgroundLayer(
                        background = section.background,
                        colors = colors,
                        photo = section.photo,
                        modifier = Modifier.fillMaxSize().pivotBackground().let { base -> cardGlass?.record(base) ?: base }
                    )
                    CompositionLocalProvider(
                        LocalCardGlass provides cardGlass,
                        LocalTextStyle provides LocalTextStyle.current.copy(letterSpacing = 0.sp)
                    ) {
                        val page: @Composable () -> Unit = {
                            DashboardHeader(
                                today = today, title = title, next = stringResource(Res.string.nav_routines), onNext = onOpenRoutines,
                                colors = colors, bar = bar
                            )

                            // The newcomer's six steps; the Dashboard knows the workout to pick up again
                            FirstStepsCard(colors, onStep = { step ->
                                val open = liveSession ?: uiState.unfinishedSessions.firstOrNull()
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

                            WeekCard(
                                colors = colors,
                                workoutsThisWeek = uiState.workoutsThisWeek,
                                weeklyGoal = uiState.weeklyGoal,
                                cardioThisWeek = uiState.cardioWorkoutsThisWeek,
                                days = uiState.weekDays,
                                // Its bubble opens over the first-steps card right above: the tip waits until that card is gone
                                modifier = Modifier.pivotItem().guideAnchor(GuideTip.DashboardWidgets, enabled = pastFirstSet && !guideFirstStepsShown()),
                                isActive = isActive,
                                bottom = when {
                                    nextRoutine != null -> {
                                        {
                                            nextRoutine.planOrNull?.let { plan ->
                                                routineLine(
                                                    nextRoutine, plan,
                                                    Modifier
                                                        .pageOrigin(homeRoutineKey(plan.id))
                                                        .redesignPress(
                                                            onClickLabel = stringResource(Res.string.start),
                                                            onLongClickLabel = stringResource(Res.string.home_preview),
                                                            onLongClick = { openPreview(nextRoutine) },
                                                            onClick = { startPlan(plan, Redesign.RowRadius, colors.cardHigh) }
                                                        )
                                                )
                                            }
                                        }
                                    }
                                    else -> {
                                        { NoRoutinesInvite(colors) }
                                    }
                                }
                            )

                            routineActions.drop(1).forEach { action ->
                                val plan = action.planOrNull ?: return@forEach
                                RedesignCard(
                                    body = colors.cardMid,
                                    onClick = { startPlan(plan, Redesign.CardRadius, colors.cardMid) },
                                    onLongClick = { openPreview(action) },
                                    modifier = Modifier.pivotItem().fillMaxWidth().pageOrigin(homeRoutineKey(plan.id))
                                ) { routineLine(action, plan, Modifier) }
                            }
                        }
                        val widgets: @Composable (Modifier) -> Unit = { modifier ->
                            WidgetsSection(
                                note = section.note,
                                widgets = uiState.homeWidgets,
                                stats = uiState.widgetStats,
                                weightUnit = uiState.weightUnit,
                                colors = colors,
                                openedInto = widgetsOrigin,
                                large = columns != null,
                                onMove = actions::moveWidgets,
                                onManage = {
                                    widgetsOrigin = it
                                    showWidgetsSheet = true
                                },
                                modifier = modifier.padding(top = 8.dp)
                            )
                        }
                        val pageTop = Modifier.padding(top = top + Redesign.TopBarHeight + 12.dp)
                        val pageBottom = Modifier.padding(bottom = paddingValues.calculateBottomPadding() + bottomClearance)
                        if (columns == null) Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(scroll)
                                .then(pageTop)
                                .padding(pageSides())
                                .padding(horizontal = Redesign.Margin)
                                .then(pageBottom),
                            verticalArrangement = Arrangement.spacedBy(Redesign.Gap)
                        ) {
                            page()
                            widgets(Modifier)
                        } else Box(Modifier.fillMaxSize().verticalScroll(scroll).then(pageTop).then(pageBottom)) {
                            // The two go up together: the numbers beside the week and its routine
                            InLeftColumn(columns) {
                                Column(Modifier.padding(horizontal = Redesign.Margin), verticalArrangement = Arrangement.spacedBy(Redesign.Gap)) { page() }
                            }
                            InRightColumn(columns) { widgets(Modifier.padding(horizontal = Redesign.Margin)) }
                        }
                    }

                    TopBarVeil(top = top, alpha = { bar.veil }, colors = colors)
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
                            onLogoTripleClick = handleNavigateToPhysicalChecks,
                            onMembershipClick = onMembershipClick,
                            columns = columns,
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
                                onStart = { startPlan(plan, Redesign.RowRadius, colors.cardHigh) },
                                onOpen = { onNavigateToRoutine(plan.id) },
                                onShare = { onShareRoutine(plan.id) },
                                onClosed = { previewed = null },
                                finger = previewFinger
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
                    origin = widgetsOrigin,
                    onDismiss = {
                        showWidgetsSheet = false
                        widgetsOrigin = null
                    }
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

/** What a routine on the Dashboard is marked with, for the workout that opens out of it. */
private fun homeRoutineKey(planId: Int) = "home-routine-$planId"
