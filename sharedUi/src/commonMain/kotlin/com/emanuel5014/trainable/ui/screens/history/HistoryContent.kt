package com.emanuel5014.trainable.ui.screens.history

import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.SheetTitle
import com.emanuel5014.trainable.sharedui.resources.select_plan_to_add
import com.emanuel5014.trainable.data.local.entity.isArchived
import com.emanuel5014.trainable.domain.session.WorkoutTitle
import com.emanuel5014.trainable.domain.session.WorkoutRecords
import com.emanuel5014.trainable.domain.guide.FirstStep
import com.emanuel5014.trainable.ui.guide.LocalGuide
import com.emanuel5014.trainable.ui.guide.guideAnchor
import com.emanuel5014.trainable.ui.guide.GuideTip
import com.emanuel5014.trainable.domain.csvimport.HistoryCsvFileName
import com.emanuel5014.trainable.ui.screens.history.export.HistoryCsvQuickExport
import com.emanuel5014.trainable.sharedui.resources.remove_set_confirm
import com.emanuel5014.trainable.sharedui.resources.cardio_remove_set
import com.emanuel5014.trainable.ui.components.dialogs.ConfirmDeleteDialog
import com.emanuel5014.trainable.sharedui.resources.bulk_delete_sessions_message
import com.emanuel5014.trainable.sharedui.resources.bulk_delete_sessions_title
import org.jetbrains.compose.resources.pluralStringResource
import com.emanuel5014.trainable.ui.glass.LocalPlatformGlass
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.util.WeightUnitConverter
import com.emanuel5014.trainable.sharedui.resources.add
import com.emanuel5014.trainable.sharedui.resources.add_cardio
import com.emanuel5014.trainable.sharedui.resources.add_workout
import com.emanuel5014.trainable.sharedui.resources.assisted_reps_label
import com.emanuel5014.trainable.sharedui.resources.cancel
import com.emanuel5014.trainable.sharedui.resources.clear_filters
import com.emanuel5014.trainable.sharedui.resources.close
import com.emanuel5014.trainable.sharedui.resources.delete
import com.emanuel5014.trainable.sharedui.resources.delete_session
import com.emanuel5014.trainable.sharedui.resources.delete_session_message
import com.emanuel5014.trainable.sharedui.resources.edit
import com.emanuel5014.trainable.sharedui.resources.edit_exercise_title
import com.emanuel5014.trainable.sharedui.resources.edit_session
import com.emanuel5014.trainable.sharedui.resources.edit_session_message
import com.emanuel5014.trainable.sharedui.resources.mini_set_parts_label
import com.emanuel5014.trainable.sharedui.resources.no_history_description_screen
import com.emanuel5014.trainable.sharedui.resources.no_history_yet
import com.emanuel5014.trainable.sharedui.resources.no_results_filters
import com.emanuel5014.trainable.sharedui.resources.no_routine
import com.emanuel5014.trainable.sharedui.resources.partial_reps_label
import com.emanuel5014.trainable.sharedui.resources.parts_error
import com.emanuel5014.trainable.sharedui.resources.pause_field_hint
import com.emanuel5014.trainable.sharedui.resources.pause_field_label
import com.emanuel5014.trainable.sharedui.resources.performed_technique_badge
import com.emanuel5014.trainable.sharedui.resources.performed_technique_none
import com.emanuel5014.trainable.sharedui.resources.performed_technique_title
import com.emanuel5014.trainable.sharedui.resources.reps
import com.emanuel5014.trainable.sharedui.resources.routine_notes
import com.emanuel5014.trainable.sharedui.resources.save
import com.emanuel5014.trainable.sharedui.resources.set_duration_label
import com.emanuel5014.trainable.sharedui.resources.try_adjust_filters
import com.emanuel5014.trainable.sharedui.resources.weight_label_unit
import com.emanuel5014.trainable.ui.components.LocalHapticsSetting
import com.emanuel5014.trainable.ui.components.LocalPrescriptionText
import com.emanuel5014.trainable.ui.components.quickSwipeDanger
import com.emanuel5014.trainable.ui.components.quickSwipePrimary
import com.emanuel5014.trainable.ui.glass.GlassSource
import com.emanuel5014.trainable.ui.util.PlatformBackHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.rotate
import androidx.compose.animation.core.animateFloatAsState
import com.emanuel5014.trainable.ui.glass.actionGlass
import com.emanuel5014.trainable.ui.glass.actionGlassContainer
import com.emanuel5014.trainable.ui.glass.actionGlassSource
import com.emanuel5014.trainable.ui.glass.rememberActionGlassSource
import com.emanuel5014.trainable.data.local.entity.encodePerformed
import com.emanuel5014.trainable.data.local.entity.parts
import com.emanuel5014.trainable.data.local.entity.pauses
import com.emanuel5014.trainable.data.local.entity.performed
import com.emanuel5014.trainable.data.local.entity.isInParts
import com.emanuel5014.trainable.domain.prescription.SetPerformance
import com.emanuel5014.trainable.data.local.entity.SetLogKind
import com.emanuel5014.trainable.data.local.entity.TIME_AND_REPS
import com.emanuel5014.trainable.data.local.entity.TIME_AND_WEIGHT
import com.emanuel5014.trainable.data.local.entity.asKind
import com.emanuel5014.trainable.data.local.entity.kind
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.FilterListOff
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.material3.ToggleFloatingActionButtonDefaults.animateIcon
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.emanuel5014.trainable.data.local.entity.SetLogEntity
import com.emanuel5014.trainable.data.local.relation.toJournal
import com.emanuel5014.trainable.ui.components.journal.JournalSheet
import com.emanuel5014.trainable.data.local.entity.WorkoutSessionEntity
import com.emanuel5014.trainable.data.local.entity.isSystemPlan
import com.emanuel5014.trainable.data.local.relation.SessionWithDetails
import com.emanuel5014.trainable.ui.components.CardioAddFlow
import com.emanuel5014.trainable.ui.components.CardioEntryMode
import com.emanuel5014.trainable.ui.components.ExerciseTypeSelector
import com.emanuel5014.trainable.ui.components.GymButton
import com.emanuel5014.trainable.ui.components.GymInputField
import com.emanuel5014.trainable.ui.components.GymLoadingIndicator
import com.emanuel5014.trainable.ui.components.NavBarAction
import com.emanuel5014.trainable.ui.components.NavBarActionEffect
import com.emanuel5014.trainable.ui.components.NavBarMenuItem
import com.emanuel5014.trainable.ui.components.NavBarPage
import com.emanuel5014.trainable.ui.components.navBarBottomClearance
import com.emanuel5014.trainable.ui.components.navBarCarriesActions
import com.emanuel5014.trainable.ui.theme.Error
import com.emanuel5014.trainable.ui.theme.OnSurface
import com.emanuel5014.trainable.ui.theme.OnSurfaceVariant
import com.emanuel5014.trainable.ui.theme.Primary
import com.emanuel5014.trainable.ui.theme.Spacing
import com.emanuel5014.trainable.ui.theme.Surface
import com.emanuel5014.trainable.ui.theme.SurfaceContainerHigh
import com.emanuel5014.trainable.ui.theme.SurfaceContainerHighest
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock
import com.emanuel5014.trainable.ui.util.uppercaseUi

import com.emanuel5014.trainable.ui.redesign.LocalCardGlass
import com.emanuel5014.trainable.ui.redesign.PreviewAction
import com.emanuel5014.trainable.ui.redesign.PreviewBlur
import com.emanuel5014.trainable.ui.redesign.PreviewExercise
import com.emanuel5014.trainable.ui.redesign.PreviewExercises
import com.emanuel5014.trainable.ui.redesign.PreviewSeparator
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignText
import com.emanuel5014.trainable.ui.redesign.RowPreview
import com.emanuel5014.trainable.ui.redesign.ScreenBackgroundLayer
import com.emanuel5014.trainable.ui.redesign.SectionHeader
import com.emanuel5014.trainable.ui.redesign.SectionTopBar
import com.emanuel5014.trainable.ui.redesign.SelectionTopBar
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.TopBarProgress
import com.emanuel5014.trainable.ui.redesign.TopBarVeil
import com.emanuel5014.trainable.ui.redesign.TopCircleButton
import com.emanuel5014.trainable.ui.redesign.rememberSectionLook
import com.emanuel5014.trainable.sharedui.resources.nav_history
import com.emanuel5014.trainable.sharedui.resources.tab_analytics
import com.emanuel5014.trainable.sharedui.resources.history_log
import com.emanuel5014.trainable.sharedui.resources.history_open_summary
import com.emanuel5014.trainable.sharedui.resources.history_select
import com.emanuel5014.trainable.sharedui.resources.share
import com.emanuel5014.trainable.sharedui.resources.filters
import com.emanuel5014.trainable.sharedui.resources.physical_check_compare_cd
import com.emanuel5014.trainable.sharedui.resources.dashboard_live_more_exercises
import com.emanuel5014.trainable.ui.navigation.WorkoutExecution
import androidx.compose.animation.core.Animatable
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material.icons.automirrored.rounded.ListAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Share


/** The exercises a workout's preview lists before "+N". */
private const val PREVIEW_EXERCISES = 3

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HistoryContent(
    state: HistoryState,
    languageCode: String,
    share: HistoryShareUi,
    onEditSession: (sessionId: Int) -> Unit,
    onCompareSessions: (sessionId1: Int, sessionId2: Int) -> Unit,
    /** Starts a workout (repeating one of the history). */
    onOpenWorkout: (WorkoutExecution) -> Unit,
    /** The grey title beside "History": the next tab. */
    onOpenAnalytics: () -> Unit,
    isVisible: Boolean = true,
    /** Saves the workouts the filters show as a CSV (the filter sheet's button); null leaves the button out. */
    csvExport: HistoryCsvQuickExport? = null
) {
    val uiState by state.uiState.collectAsState()
    val advancedProgramming = com.emanuel5014.trainable.ui.components.LocalAdvancedProgramming.current
    // When each routine was last done, to tell routines apart in the add-workout sheet
    val lastDoneByPlan = remember(uiState.sessions) {
        AddWorkoutPlans.lastDoneByPlan(
            uiState.sessions.filter { it.session.isFinished }.map { it.session.planId to it.session.timestamp }
        )
    }

    // The workout sheet that is open, if any (its session id)
    var openSessionId by remember { mutableStateOf<Int?>(null) }
    // The workout held down, with its window; where its card is comes from the card itself
    var previewedId by remember { mutableStateOf<Int?>(null) }
    // La pagina resta composta quando si cambia tab (beyondViewportPageCount),
    // quindi la selezione sopravvivrebbe allo spostamento: la si resetta qui,
    // sia al cambio tab che all'uscita verso le schermate di dettaglio.
    LaunchedEffect(isVisible) {
        if (!isVisible) {
            state.clearSelection()
            openSessionId = null
            previewedId = null
        }
    }
    DisposableEffect(Unit) {
        onDispose { state.clearSelection() }
    }
    
    val listState = rememberLazyListState()

    // Quando si completa un workout la query è ORDER BY timestamp DESC,
    // quindi il più recente è in cima (index 0): se la lista cresce,
    // torna in cima automaticamente invece di costringere a scrollare a mano.
    var previousListSize by remember { mutableStateOf<Int?>(null) }
    val newestSessionId = uiState.filteredSessions.firstOrNull()?.session?.id
    LaunchedEffect(uiState.filteredSessions.size, newestSessionId) {
        val currentSize = uiState.filteredSessions.size
        val prevSize = previousListSize
        if (prevSize != null && currentSize > prevSize) {
            if (listState.firstVisibleItemIndex > 6) {
                listState.scrollToItem(0)
            } else {
                listState.animateScrollToItem(0)
            }
        }
        previousListSize = currentSize
    }

    // The list's months (computed from the filtered list, so their totals follow the filters)
    val months = remember(uiState.filteredSessions) {
        historyMonths(uiState.filteredSessions, TimeZone.currentSystemDefault())
    }
    val currentYear = remember(months) { Clock.System.todayIn(TimeZone.currentSystemDefault()).year }

    // Resolve colors at the top of the Composable
    val surfaceColor = Surface
    val onSurfaceColor = OnSurface
    val onSurfaceVariantColor = OnSurfaceVariant
    val primaryColor = Primary
    val errorColor = Error
    val surfaceContainerHighColor = SurfaceContainerHigh
    val surfaceContainerHighestColor = SurfaceContainerHighest

    var sessionToEdit by remember { mutableStateOf<SessionWithDetails?>(null) }
    var sessionToDelete by remember { mutableStateOf<WorkoutSessionEntity?>(null) }
    var showBulkDeleteDialog by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val hapticEnabled by LocalHapticsSetting.current.collectAsState(initial = true)

    val swipeActionsEnabled by state.swipeActionsEnabled.collectAsState(initial = true)

    var showCardioDialog by remember { mutableStateOf(false) }
    var showAddWorkoutSheet by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }
    val noRoutineFileLabel = stringResource(Res.string.no_routine)
    var sessionToJournal by remember { mutableStateOf<SessionWithDetails?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    LaunchedEffect(state.navigationEvent) {
        state.navigationEvent.collect { sessionId ->
            onEditSession(sessionId)
        }
    }

    LaunchedEffect(state.compareNavigationEvent) {
        state.compareNavigationEvent.collect { (sessionId1, sessionId2) ->
            onCompareSessions(sessionId1, sessionId2)
        }
    }

    var fabMenuExpanded by rememberSaveable { mutableStateOf(false) }

    val scope = rememberCoroutineScope()

    val fabVisible by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex == 0 || !listState.canScrollForward
        }
    }

    PlatformBackHandler(fabMenuExpanded) { fabMenuExpanded = false }

    // Only the classic navbar leaves the add menu here: the others carry it themselves
    val showOwnFab = !navBarCarriesActions()
    val bottomClearance = navBarBottomClearance()
    val addLabel = stringResource(Res.string.add)
    val addCardioLabel = stringResource(Res.string.add_cardio)
    val addWorkoutLabel = stringResource(Res.string.add_workout)
    NavBarActionEffect(
        page = NavBarPage.History,
        action = if (uiState.isSelectionMode) null else NavBarAction.Menu(
            icon = Icons.Rounded.Add,
            label = addLabel,
            items = listOf(
                NavBarMenuItem(Icons.AutoMirrored.Rounded.DirectionsRun, addCardioLabel) { showCardioDialog = true },
                NavBarMenuItem(Icons.AutoMirrored.Rounded.Assignment, addWorkoutLabel) { showAddWorkoutSheet = true }
            ),
            tip = GuideTip.HistoryAdd
        )
    )

    // The newcomer's "look at it in the History" step: done once a workout is there to see
    val guide = LocalGuide.current
    val hasWorkouts = uiState.sessions.isNotEmpty()
    LaunchedEffect(guide, isVisible, hasWorkouts) {
        if (isVisible && hasWorkouts) guide?.markStep(FirstStep.History)
    }

    val look = rememberSectionLook(uiState.background)
    val colors = look.colors
    val density = LocalDensity.current
    val bar = remember(density, listState) {
        TopBarProgress {
            // Past the header the bar is always in its scrolled state
            if (listState.firstVisibleItemIndex > 0) 1000f else with(density) { listState.firstVisibleItemScrollOffset.toDp().value }
        }
    }
    val title = stringResource(Res.string.nav_history)
    val noRoutineLabel = stringResource(Res.string.no_routine)
    val previewProgress = remember { Animatable(0f) }
    var pageArea by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val rows = remember { mutableMapOf<Int, LayoutCoordinates>() }
    val previewed = previewedId?.let { id -> uiState.filteredSessions.firstOrNull { it.session.id == id } }
    // A workout that left the list while held leaves nothing to preview
    LaunchedEffect(previewedId, previewed != null) { if (previewed == null) previewedId = null }

    val openSession: (Int) -> Unit = { id ->
        openSessionId = id
        state.loadSessionDetails(id)
    }
    val shareSession: (SessionWithDetails, String) -> Unit = { details, planName ->
        scope.launch {
            val planExercises = state.loadPlanExercises(details.session.planId)
            share.share(details, planName, planExercises, state.shareHeart(details.session.id))
        }
    }
    // Named after what it holds when it has no routine and no name of its own (#75)
    val sessionLine: @Composable (SessionWithDetails, RedesignColors, Boolean) -> Unit = { details, lineColors, tagsFilter ->
        HistoryRowLine(
            sessionDetails = details,
            planName = details.title.displayText(),
            summary = remember(details) { historyRowSummary(details) },
            records = uiState.records[details.session.id]?.size ?: 0,
            colors = lineColors,
            weightUnit = uiState.weightUnit,
            languageCode = languageCode,
            exercises = uiState.exercises,
            showJournal = uiState.journalEnabled,
            onTagClick = if (tagsFilter) state::filterByTag else null
        )
    }

    val actionGlass = rememberActionGlassSource()
    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = colors.page,
            floatingActionButton = {
                if (showOwnFab && !uiState.isSelectionMode) {
                    FloatingActionButtonMenu(
                        modifier = Modifier.padding(bottom = 60.dp).offset(x = 12.dp).zIndex(10f)
                            .guideAnchor(GuideTip.HistoryAdd, enabled = !fabMenuExpanded),
                        expanded = fabMenuExpanded,
                        button = {
                            TooltipBox(
                                positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                                    if (fabMenuExpanded) TooltipAnchorPosition.Start else TooltipAnchorPosition.Above
                                ),
                                tooltip = { PlainTooltip { LocalPlatformGlass.current.NotAnOverlay(); Text(stringResource(if (fabMenuExpanded) Res.string.close else Res.string.add)) } },
                                state = rememberTooltipState()
                            ) {
                                val onToggle = {
                                    if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    fabMenuExpanded = !fabMenuExpanded
                                }
                                if (actionGlass != null) {
                                    // Material's toggle button casts a shadow of its morphing shape through a clear
                                    // fill, so the glass gets a plain button of its own
                                    GlassMenuToggle(
                                        expanded = fabMenuExpanded,
                                        onClick = onToggle,
                                        glass = actionGlass
                                    )
                                } else {
                                    ToggleFloatingActionButton(
                                        checked = fabMenuExpanded,
                                        onCheckedChange = { onToggle() }
                                    ) {
                                        val imageVector by remember {
                                            derivedStateOf {
                                                if (checkedProgress > 0.5f) Icons.Rounded.Close else Icons.Rounded.Add
                                            }
                                        }
                                        Icon(
                                            painter = rememberVectorPainter(imageVector),
                                            contentDescription = stringResource(if (fabMenuExpanded) Res.string.close else Res.string.add),
                                            modifier = Modifier.animateIcon({ checkedProgress })
                                        )
                                    }
                                }
                            }
                        }
                    ) {
                        FloatingActionButtonMenuItem(
                            onClick = { 
                                if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                fabMenuExpanded = false
                                showCardioDialog = true
                            },
                            modifier = Modifier.actionGlass(actionGlass, MaterialTheme.colorScheme.primaryContainer),
                            containerColor = actionGlassContainer(actionGlass, MaterialTheme.colorScheme.primaryContainer),
                            icon = { Icon(Icons.AutoMirrored.Rounded.DirectionsRun, contentDescription = null) },
                            text = { Text(text = stringResource(Res.string.add_cardio)) }
                        )
                        FloatingActionButtonMenuItem(
                            onClick = { 
                                if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                fabMenuExpanded = false
                                showAddWorkoutSheet = true
                            },
                            modifier = Modifier.actionGlass(actionGlass, MaterialTheme.colorScheme.primaryContainer),
                            containerColor = actionGlassContainer(actionGlass, MaterialTheme.colorScheme.primaryContainer),
                            icon = { Icon(Icons.AutoMirrored.Rounded.Assignment, contentDescription = null) },
                            text = { Text(text = stringResource(Res.string.add_workout)) }
                        )
                    }
                }
            }
        ) { paddingValues ->
            val top = paddingValues.calculateTopPadding()
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .actionGlassSource(actionGlass)
                    .onGloballyPositioned { pageArea = it }
                    .graphicsLayer {
                        val radius = if (previewedId == null) 0f else PreviewBlur.toPx() * previewProgress.value
                        renderEffect = if (radius > 0.5f) BlurEffect(radius, radius, TileMode.Clamp) else null
                    }
            ) {
                ScreenBackgroundLayer(
                    background = look.background,
                    colors = colors,
                    photo = look.photo,
                    modifier = Modifier.fillMaxSize().let { base -> look.cardGlass?.record(base) ?: base }
                )
                CompositionLocalProvider(
                    LocalCardGlass provides look.cardGlass,
                    LocalTextStyle provides LocalTextStyle.current.copy(letterSpacing = 0.sp)
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            top = top + Redesign.TopBarHeight + 12.dp,
                            bottom = paddingValues.calculateBottomPadding() + bottomClearance
                        )
                    ) {
                        item(key = "header", contentType = "header") {
                            Column(Modifier.padding(bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                                SectionHeader(
                                    eyebrow = stringResource(Res.string.history_log),
                                    title = title,
                                    next = stringResource(Res.string.tab_analytics),
                                    onNext = onOpenAnalytics,
                                    colors = colors,
                                    titleAlpha = { bar.bigTitle },
                                    modifier = Modifier.padding(horizontal = Redesign.Margin)
                                )
                                ActiveFiltersBar(
                                    filters = uiState.filters,
                                    planName = uiState.filters.groupId?.let { id -> uiState.routineGroups.firstOrNull { it.id == id }?.name }
                                        ?: uiState.filters.planId?.let { id ->
                                            if (id == NO_ROUTINE_PLAN_ID) noRoutineLabel
                                            else uiState.availablePlans.firstOrNull { it.id == id }?.nome ?: noRoutineLabel
                                        },
                                    tags = uiState.availableTags,
                                    journalEnabled = uiState.journalEnabled,
                                    onFiltersChange = state::setFilters,
                                    colors = look.solid
                                )
                            }
                        }

                        when {
                            uiState.isLoading && uiState.sessions.isEmpty() -> item(key = "loading") {
                                Box(Modifier.fillMaxWidth().fillParentMaxHeight(0.5f), contentAlignment = Alignment.Center) { GymLoadingIndicator() }
                            }
                            uiState.sessions.isEmpty() -> item(key = "empty") {
                                HistoryEmpty(
                                    icon = Icons.Rounded.History,
                                    title = stringResource(Res.string.no_history_yet),
                                    text = stringResource(Res.string.no_history_description_screen),
                                    colors = look.solid,
                                    modifier = Modifier.fillParentMaxHeight(0.55f)
                                )
                            }
                            uiState.filteredSessions.isEmpty() -> item(key = "no-results") {
                                HistoryEmpty(
                                    icon = Icons.Rounded.FilterListOff,
                                    title = stringResource(Res.string.no_results_filters),
                                    text = stringResource(Res.string.try_adjust_filters),
                                    colors = look.solid,
                                    modifier = Modifier.fillParentMaxHeight(0.55f)
                                ) {
                                    SheetButton(stringResource(Res.string.clear_filters), look.solid, main = true, height = 48.dp) {
                                        state.setFilters(HistoryFilters())
                                    }
                                }
                            }
                            else -> months.forEachIndexed { monthIndex, month ->
                                item(key = "m-${month.year}-${month.month}", contentType = "month") {
                                    HistoryMonthHeader(
                                        month = month, weightUnit = uiState.weightUnit, currentYear = currentYear, languageCode = languageCode,
                                        colors = colors,
                                        note = look.note,
                                        modifier = Modifier
                                            .padding(horizontal = Redesign.Margin)
                                            .padding(top = if (monthIndex > 0) 18.dp else 0.dp, bottom = 12.dp)
                                    )
                                }
                                itemsIndexed(month.sessions, key = { _, s -> s.session.id }, contentType = { _, _ -> "row" }) { index, sessionDetails ->
                                    val session = sessionDetails.session
                                    // A fast flick changes tab; the actions need a real drag and fire when the finger is lifted
                                    val swipeOn = swipeActionsEnabled && !uiState.isSelectionMode
                                    HistoryCard(
                                        colors = colors,
                                        startToEnd = if (swipeOn) quickSwipePrimary(Icons.Rounded.Edit, stringResource(Res.string.edit)) else null,
                                        endToStart = if (swipeOn) quickSwipeDanger(Icons.Rounded.Delete, stringResource(Res.string.delete)) else null,
                                        onSwiped = { direction ->
                                            if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            when (direction) {
                                                SwipeToDismissBoxValue.EndToStart -> sessionToDelete = session
                                                SwipeToDismissBoxValue.StartToEnd -> sessionToEdit = sessionDetails
                                                SwipeToDismissBoxValue.Settled -> {}
                                            }
                                        },
                                        isSelectionMode = uiState.isSelectionMode,
                                        isSelected = session.id in uiState.selectedSessionIds,
                                        onClick = {
                                            if (uiState.isSelectionMode) state.toggleSessionSelection(session.id) else openSession(session.id)
                                        },
                                        onLongClick = {
                                            if (!uiState.isSelectionMode) {
                                                if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                previewedId = session.id
                                            }
                                        },
                                        modifier = Modifier
                                            .padding(horizontal = Redesign.Margin)
                                            .padding(bottom = 10.dp)
                                            .onGloballyPositioned { rows[session.id] = it }
                                            // Its place is taken by the window while that is open
                                            .graphicsLayer { alpha = if (previewedId == session.id) 0f else 1f }
                                            .then(
                                                // The newest workout stands for all of them in the guide
                                                if (monthIndex == 0 && index == 0) Modifier
                                                    .guideAnchor(GuideTip.HistoryRowSwipe, enabled = swipeOn)
                                                    .guideAnchor(GuideTip.HistoryCompare, enabled = !uiState.isSelectionMode && uiState.sessions.size > 1)
                                                else Modifier
                                            )
                                    ) { sessionLine(sessionDetails, colors, true) }
                                }
                            }
                        }
                    }
                }

                TopBarVeil(top = top, alpha = { bar.veil }, colors = colors)
                RedesignText {
                    if (uiState.isSelectionMode) {
                        SelectionTopBar(
                            count = uiState.selectedSessionIds.size,
                            colors = colors,
                            onClear = { state.clearSelection() },
                            modifier = Modifier.padding(top = top)
                        ) {
                            if (uiState.selectedSessionIds.size == 2) {
                                TopCircleButton(
                                    Icons.AutoMirrored.Rounded.CompareArrows, stringResource(Res.string.physical_check_compare_cd), colors, tint = colors.accent
                                ) { state.compareSelectedSessions() }
                            }
                            TopCircleButton(Icons.Rounded.DeleteSweep, stringResource(Res.string.delete), colors, tint = errorColor) { showBulkDeleteDialog = true }
                        }
                    } else {
                        val activeFilters = uiState.filters.activeCount(uiState.journalEnabled)
                        SectionTopBar(title = title, titleAlpha = { bar.smallTitle }, colors = colors, modifier = Modifier.padding(top = top)) {
                            TopCircleButton(
                                icon = Icons.Rounded.FilterList,
                                description = stringResource(Res.string.filters),
                                colors = colors,
                                badge = activeFilters,
                                modifier = Modifier.align(Alignment.CenterEnd),
                                onClick = { showFilterSheet = true }
                            )
                        }
                    }
                }
            }

            previewed?.let { details ->
                Box(Modifier.fillMaxSize()) {
                    RedesignText {
                        val planName = details.title.displayText()
                        val workout = remember(details) { historyWorkoutItems(details) }
                        val lines = workoutExerciseLines(workout, uiState.exercises, languageCode, uiState.weightUnit)
                        val canShare = share.available && details.sets.isNotEmpty()
                        RowPreview(
                            progress = previewProgress,
                            from = {
                                val area = pageArea?.takeIf { it.isAttached }
                                val row = rows[details.session.id]?.takeIf { it.isAttached }
                                if (area != null && row != null) area.localBoundingBoxOf(row, clipBounds = false) else null
                            },
                            colors = look.solid,
                            line = { sessionLine(details, look.solid, false) },
                            onClosed = { previewedId = null },
                            reach = 0.dp,
                            linePadding = Redesign.CardPadding
                        ) { close ->
                            PreviewExercises(lines.size.coerceAtMost(PREVIEW_EXERCISES)) { index ->
                                PreviewExercise(number = index + 1, name = lines[index].name, meta = lines[index].meta, colors = look.solid)
                            }
                            val more = lines.size - PREVIEW_EXERCISES
                            if (more > 0) {
                                Text(
                                    text = pluralStringResource(Res.plurals.dashboard_live_more_exercises, more, more),
                                    fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = look.solid.onVariant,
                                    modifier = Modifier.padding(start = 24.dp, bottom = 12.dp)
                                )
                            }
                            PreviewSeparator(look.solid)
                            PreviewAction(Icons.AutoMirrored.Rounded.ListAlt, stringResource(Res.string.history_open_summary), look.solid, strong = true) {
                                close { openSession(details.session.id) }
                            }
                            PreviewAction(Icons.Rounded.Edit, stringResource(Res.string.edit), look.solid) { close { onEditSession(details.session.id) } }
                            PreviewAction(Icons.Rounded.CheckCircle, stringResource(Res.string.history_select), look.solid) {
                                close { state.toggleSessionSelection(details.session.id) }
                            }
                            if (canShare) {
                                PreviewAction(Icons.Rounded.Share, stringResource(Res.string.share), look.solid) { close { shareSession(details, planName) } }
                            }
                            PreviewAction(Icons.Rounded.Delete, stringResource(Res.string.delete), look.solid, tint = errorColor) {
                                close { sessionToDelete = details.session }
                            }
                        }
                    }
                }
            }
        }

        // Preparing and previewing the image of a shared workout, where the platform can share one
        share.Overlay(
            languageCode, uiState.weightUnit, advancedProgramming, uiState.exercises,
            includeHeart = uiState.shareIncludeHeart,
            onIncludeHeartChange = state::setShareIncludeHeart
        )

        // The opened workout. It closes when its workout leaves the shown list (deleted or filtered out), when
        // selection starts or when the page is left. Composed before the dialogs and the journal sheet so they
        // open over it.
        val openDetails = openSessionId?.let { id -> uiState.filteredSessions.firstOrNull { it.session.id == id } }
        LaunchedEffect(openSessionId, openDetails != null) {
            if (openSessionId != null && openDetails == null) openSessionId = null
        }
        LaunchedEffect(uiState.isSelectionMode) {
            if (uiState.isSelectionMode) openSessionId = null
        }
        if (openDetails != null) {
            val openPlanName = openDetails.title.displayText()
            val openId = openDetails.session.id
            // Read again on its own: the changes made to the program during the workout come with it
            val details = uiState.selectedSession?.takeIf { it.session.id == openId } ?: openDetails
            val previousWorkout = remember(openId, uiState.sessions) { WorkoutRecords.previousOfRoutine(uiState.sessions, openDetails) }
            WorkoutDetailSheet(
                sessionDetails = details,
                planName = openPlanName,
                languageCode = languageCode,
                exercises = uiState.exercises,
                weightUnit = uiState.weightUnit,
                colors = look.solid,
                records = uiState.records[openId].orEmpty(),
                previous = previousWorkout,
                showJournal = uiState.journalEnabled,
                onShare = if (!share.available || details.sets.isEmpty()) null else {
                    { shareSession(details, openPlanName) }
                },
                onEdit = { onEditSession(openId) },
                // Beside the last one of the same routine, this one first: the differences are read from the first.
                // Without one, the other is picked from the list
                onCompare = if (uiState.sessions.size < 2) null else {
                    {
                        if (previousWorkout != null) onCompareSessions(openId, previousWorkout.session.id)
                        else state.toggleSessionSelection(openId)
                    }
                },
                onRepeat = if (!openDetails.session.isFinished || (openDetails.sets.isEmpty() && openDetails.cardio.isEmpty())) null else {
                    { onOpenWorkout(repeatRoute(openDetails, uiState.sessions)) }
                },
                onEditJournal = { sessionToJournal = openDetails },
                onTagClick = state::filterByTag,
                onRestoreExercise = state::restoreExercise,
                onDismiss = { openSessionId = null },
                // Only a finished workout: a running one is marked from its own screen
                onSetDeload = if (openDetails.session.isFinished) { deload -> state.setDeload(openId, deload) } else null,
                // A quick or custom workout can become a routine; one of a routine already is one
                onSaveAsRoutine = if (!openDetails.plan.isSystemPlan || !openDetails.session.isFinished ||
                    (openDetails.sets.isEmpty() && openDetails.cardio.isEmpty())) null else {
                    { com.emanuel5014.trainable.ui.screens.routines.RoutineFromWorkoutRequests.save(openId) }
                },
                heartSection = {
                    HistoryHeartSection(
                        state = state,
                        session = details.session,
                        enabled = uiState.heartRateEnabled,
                        maxHeartRate = uiState.maxHeartRate
                    )
                }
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
                            state.deleteSelectedSessions()
                            showBulkDeleteDialog = false
                        },
                        containerColor = errorColor.copy(alpha = 0.1f),
                        contentColor = errorColor
                    ) {
                        Text(stringResource(Res.string.delete).uppercaseUi(), fontWeight = FontWeight.ExtraBold)
                    }
                },
                dismissButton = {
                    GymButton(
                        onClick = { showBulkDeleteDialog = false },
                        containerColor = Color.Transparent,
                        contentColor = onSurfaceVariantColor
                    ) {
                        Text(stringResource(Res.string.cancel).uppercaseUi())
                    }
                },
                containerColor = surfaceContainerHighColor,
                titleContentColor = onSurfaceColor,
                textContentColor = onSurfaceVariantColor
            )
        }

        if (sessionToDelete != null) {
            AlertDialog(
                onDismissRequest = { sessionToDelete = null },
                title = { Text(stringResource(Res.string.delete_session)) },
                text = { Text(stringResource(Res.string.delete_session_message)) },
                confirmButton = {
                    GymButton(
                        onClick = {
                            sessionToDelete?.let { state.deleteSession(it.id) }
                            sessionToDelete = null
                        },
                        containerColor = errorColor.copy(alpha = 0.1f),
                        contentColor = errorColor
                    ) {
                        Text(stringResource(Res.string.delete).uppercaseUi(), fontWeight = FontWeight.ExtraBold)
                    }
                },
                dismissButton = {
                    GymButton(
                        onClick = { sessionToDelete = null },
                        containerColor = Color.Transparent,
                        contentColor = onSurfaceVariantColor
                    ) {
                        Text(stringResource(Res.string.cancel).uppercaseUi())
                    }
                },
                containerColor = surfaceContainerHighColor,
                titleContentColor = onSurfaceColor,
                textContentColor = onSurfaceVariantColor
            )
        }

        if (sessionToEdit != null) {
            AlertDialog(
                onDismissRequest = { 
                    sessionToEdit = null
                },
                title = { Text(stringResource(Res.string.edit_session)) },
                text = { Text(stringResource(Res.string.edit_session_message)) },
                confirmButton = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.small),
                        modifier = Modifier.padding(bottom = Spacing.small)
                    ) {
                        GymButton(
                            onClick = { sessionToEdit = null },
                            containerColor = surfaceContainerHighColor,
                            contentColor = onSurfaceVariantColor
                        ) {
                            Text(stringResource(Res.string.cancel).uppercaseUi(), fontWeight = FontWeight.ExtraBold)
                        }
                        GymButton(
                            onClick = {
                                sessionToEdit?.let { details ->
                                    openSessionId = null
                                    onEditSession(details.session.id)
                                }
                                sessionToEdit = null
                            },
                            containerColor = primaryColor.copy(alpha = 0.15f),
                            contentColor = primaryColor
                        ) {
                            Text(stringResource(Res.string.edit).uppercaseUi(), fontWeight = FontWeight.ExtraBold)
                        }
                    }
                },
                dismissButton = {},
                containerColor = surfaceContainerHighColor,
                titleContentColor = onSurfaceColor,
                textContentColor = onSurfaceVariantColor
            )
        }

        sessionToJournal?.let { target ->
            JournalSheet(
                initial = target.toJournal(),
                onSave = {
                    state.saveJournal(target.session.id, it)
                    sessionToJournal = null
                },
                onDismiss = { sessionToJournal = null },
                hapticEnabled = hapticEnabled
            )
        }

        if (showFilterSheet) {
            HistoryFilterBottomSheet(
                filters = uiState.filters,
                counts = uiState.filterCounts,
                availablePlans = uiState.availablePlans,
                routineGroups = uiState.routineGroups,
                hasUnassignedSessions = uiState.sessions.any { it.plan.isSystemPlan },
                onFiltersChanged = state::setFilters,
                onCustomRangeClick = { showDatePicker = true },
                onDismiss = { showFilterSheet = false },
                journalEnabled = uiState.journalEnabled,
                ratingEnabled = uiState.journalRatingEnabled,
                availableTags = uiState.availableTags,
                onExportCsv = csvExport?.let { export ->
                    {
                        val filters = uiState.filters
                        // The file is named after the routine or group picked and the days of its first and last workout
                        val scope = listOfNotNull(
                            filters.groupId?.let { id -> uiState.routineGroups.firstOrNull { it.id == id }?.name }
                                ?: filters.planId?.let { id ->
                                    if (id == NO_ROUTINE_PLAN_ID) noRoutineFileLabel else uiState.availablePlans.firstOrNull { it.id == id }?.nome
                                }
                        )
                        val sessions = uiState.filteredSessions
                        val span = HistoryCsvFileName.span(sessions)
                        val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
                        export.export(sessions, HistoryCsvFileName.of(scope, span?.first, span?.second, today))
                    }
                },
                exportingCsv = csvExport?.exporting == true
            )
        }
        if (showDatePicker) {
            HistoryDateRangeDialog(
                onDismiss = { showDatePicker = false },
                onPicked = { from, to -> state.setFilters(uiState.filters.copy(startDate = from, endDate = to)) }
            )
        }

    if (showAddWorkoutSheet) {
        RedesignSheet(
            colors = look.solid,
            onDismiss = { showAddWorkoutSheet = false },
            header = {
                Column {
                    SheetTitle(stringResource(Res.string.add_workout), look.solid)
                    Text(stringResource(Res.string.select_plan_to_add), fontSize = 13.sp, lineHeight = 17.sp, color = look.solid.onVariant)
                }
            },
            scrolls = false
        ) {
            AddWorkoutSheetContent(
                plans = uiState.availablePlans,
                summaries = uiState.planSummaries,
                lastDoneByPlan = lastDoneByPlan,
                languageCode = languageCode,
                onPlanSelected = { planId ->
                    state.addManualWorkout(planId)
                    showAddWorkoutSheet = false
                },
                onEmptyWorkoutClick = {
                    state.addEmptyWorkout()
                    showAddWorkoutSheet = false
                }
            )
        }
    }

    if (showCardioDialog) {
        // Picker (cardio only) then the entry sheet; the workout lands on the day and time chosen there
        CardioAddFlow(
            mode = CardioEntryMode.ADD_FROM_HISTORY,
            exercises = uiState.exercises.values.toList(),
            languageCode = languageCode,
            loadSuggestions = { state.cardioSuggestions() },
            onAddCustomExercise = { name, category, traits, onCreated -> state.addCustomExercise(name, category, traits, onCreated) },
            isNameOfHiddenNonCardio = { state.isNameOfHiddenNonCardio(it) },
            onSave = { exercise, entry ->
                state.saveCardioWorkout(
                    exercise,
                    entry.distanceKm,
                    entry.seconds,
                    entry.timestamp ?: Clock.System.now().toEpochMilliseconds(),
                    entry.note
                )
                showCardioDialog = false
            },
            onDismiss = { showCardioDialog = false }
        )
    }
}
}

/**
 * How a workout is done again: one of a routine still in use opens that routine (or its workout left half done); any
 * other starts a quick workout with the same exercises, sets and weights, under the same name.
 */
internal fun repeatRoute(details: SessionWithDetails, sessions: List<SessionWithDetails>): WorkoutExecution =
    if (!details.plan.isSystemPlan && !details.plan.isArchived) {
        val running = sessions.filter { it.session.planId == details.plan.id && !it.session.isFinished }.maxByOrNull { it.session.timestamp }
        WorkoutExecution(planId = details.plan.id, sessionId = running?.session?.id)
    } else {
        WorkoutExecution(quickStart = true, workoutName = (details.title as? WorkoutTitle.Named)?.name, repeatSessionId = details.session.id)
    }

/** Nothing to list: why, and what to do about it. */
@Composable
private fun HistoryEmpty(
    icon: ImageVector,
    title: String,
    text: String,
    colors: RedesignColors,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(Modifier.size(64.dp).background(colors.track, CircleShape), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = colors.on, modifier = Modifier.size(28.dp))
        }
        Text(
            title, fontSize = 19.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, color = colors.on, textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 16.dp)
        )
        Text(
            text, fontSize = 14.sp, lineHeight = 20.sp, color = colors.onVariant, textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp)
        )
        if (action != null) Box(Modifier.padding(top = 20.dp)) { action() }
    }
}

@Composable
fun EditSetDialog(
    set: SetLogEntity,
    weightUnit: String = "kg",
    isNewSet: Boolean = false,
    setPerformanceEnabled: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (SetLogEntity) -> Unit,
    onDelete: (SetLogEntity) -> Unit
) {
    // Deleting a set asks first, as it does in the open workout
    var confirmDelete by remember { mutableStateOf(false) }
    if (confirmDelete) {
        ConfirmDeleteDialog(
            title = stringResource(Res.string.cardio_remove_set),
            message = stringResource(Res.string.remove_set_confirm),
            onConfirm = {
                confirmDelete = false
                onDelete(set)
            },
            onDismiss = { confirmDelete = false }
        )
    }
    var weight by remember {
        mutableStateOf(
            if (isNewSet) ""
            else WeightUnitConverter.convertDisplay(set.pesoSollevato, weightUnit).toString()
        )
    }
    var reps by remember { mutableStateOf(set.repsEffettive.toString()) }
    var seconds by remember { mutableStateOf(set.durataSecondi?.toString() ?: "45") }
    var note by remember { mutableStateOf(set.note ?: "") }
    var kind by remember { mutableStateOf(set.kind) }
    var rpe by remember { mutableStateOf(set.rpe) }
    // How the set really went
    var partsText by remember { mutableStateOf(set.parts.joinToString("+")) }
    // The pause (seconds) after each part but the last, kept as typed so a half-typed parts field loses nothing
    var pauseTexts by remember { mutableStateOf(set.pauses.map { it.toString() }) }
    var assisted by remember { mutableStateOf(set.assistedReps.takeIf { it > 0 }?.toString().orEmpty()) }
    var partial by remember { mutableStateOf(set.partialReps.takeIf { it > 0 }?.toString().orEmpty()) }
    var performed by remember { mutableStateOf(set.performed) }
    var showTechniqueDialog by remember { mutableStateOf(false) }
    val plannedTechniques = remember(set) { com.emanuel5014.trainable.domain.prescription.TechniqueCodec.decode(set.techniques) }
    val parsedParts = partsText.takeIf { it.isNotBlank() }?.let { SetPerformance.parseParts(it) }
    val partsInvalid = partsText.isNotBlank() && parsedParts == null
    // With the setting off a set carries only its note, but one saved with these details can still fix them
    val showExtras = remember(set) {
        setPerformanceEnabled || set.isInParts || set.assistedReps > 0 || set.partialReps > 0 || set.performedTechniques != null
    }
    if (showTechniqueDialog) {
        com.emanuel5014.trainable.ui.screens.workout.PerformedTechniqueDialog(
            planned = plannedTechniques,
            performed = performed,
            onDismiss = { showTechniqueDialog = false },
            onSave = { techniques, _ ->
                performed = techniques
                showTechniqueDialog = false
            },
            showApplyToFollowing = false
        )
    }

    // A Time & Reps set has no weight to fill in
    val isValid = !partsInvalid && (kind == SetLogKind.TIME_AND_REPS || weight.isNotBlank()) && when (kind) {
        SetLogKind.STRENGTH -> reps.isNotBlank()
        SetLogKind.TIME_AND_WEIGHT -> seconds.isNotBlank()
        SetLogKind.TIME_AND_REPS -> seconds.isNotBlank() && reps.isNotBlank()
    }

    AlertDialog(
        modifier = Modifier.imePadding(),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.edit_exercise_title)) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ExerciseTypeSelector(
                    selectedType = when (kind) {
                        SetLogKind.STRENGTH -> "strength"
                        SetLogKind.TIME_AND_WEIGHT -> TIME_AND_WEIGHT
                        SetLogKind.TIME_AND_REPS -> TIME_AND_REPS
                    },
                    onTypeSelected = { type ->
                        kind = SetLogKind.ofExerciseType(type)
                        if (kind.isTimed && seconds.isBlank()) seconds = "45"
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                if (kind != SetLogKind.TIME_AND_REPS) GymInputField(
                    value = weight,
                    onValueChange = { newValue ->
                        weight = newValue.replace(",", ".")
                    },
                    label = stringResource(Res.string.weight_label_unit, weightUnit),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    trailingIcon = if (!isNewSet && weight.isNotEmpty()) {
                        {
                            IconButton(onClick = { weight = "" }) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = "Clear",
                                    tint = OnSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    } else null
                )
                if (kind.isTimed) {
                    GymInputField(
                        value = seconds,
                        onValueChange = { seconds = it.filter { char -> char.isDigit() } },
                        label = stringResource(Res.string.set_duration_label),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
                if (kind == SetLogKind.TIME_AND_REPS) {
                    GymInputField(
                        value = reps,
                        onValueChange = { reps = it.filter { char -> char.isDigit() } },
                        label = stringResource(Res.string.reps),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                } else if (!kind.isTimed) {
                    GymInputField(
                        value = reps,
                        onValueChange = { reps = it },
                        label = stringResource(Res.string.reps),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        // A set in parts has their sum as its reps
                        enabled = (parsedParts?.size ?: 0) < 2
                    )
                    if (showExtras) {
                        GymInputField(
                            value = partsText,
                            onValueChange = { text ->
                                partsText = text.filter { it.isDigit() || it == '+' || it == ' ' }
                                SetPerformance.parseParts(partsText)?.takeIf { it.size > 1 }?.let { reps = it.sum().toString() }
                            },
                            label = stringResource(Res.string.mini_set_parts_label),
                            supportingText = if (partsInvalid) stringResource(Res.string.parts_error) else null,
                            isError = partsInvalid
                        )
                        if (parsedParts != null && parsedParts.size > 1) {
                            PartPausesFields(
                                parts = parsedParts,
                                texts = pauseTexts,
                                onTextChange = { index, value ->
                                    val gaps = parsedParts.size - 1
                                    pauseTexts = List(gaps) { i -> if (i == index) value else pauseTexts.getOrElse(i) { "" } }
                                }
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
                            GymInputField(
                                value = assisted,
                                onValueChange = { assisted = it.filter { c -> c.isDigit() }.take(2) },
                                label = stringResource(Res.string.assisted_reps_label),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            GymInputField(
                                value = partial,
                                onValueChange = { partial = it.filter { c -> c.isDigit() }.take(2) },
                                label = stringResource(Res.string.partial_reps_label),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (plannedTechniques.isNotEmpty()) {
                            val techniqueText = LocalPrescriptionText.current
                            androidx.compose.material3.TextButton(onClick = { showTechniqueDialog = true }) {
                                Text(
                                    text = performed?.let { list ->
                                        if (list.isEmpty()) stringResource(Res.string.performed_technique_none)
                                        else stringResource(
                                            Res.string.performed_technique_badge,
                                            list.joinToString(" · ") { techniqueText.technique(it) }
                                        )
                                    } ?: stringResource(Res.string.performed_technique_title),
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
                com.emanuel5014.trainable.ui.components.editableRpeScale(hasValue = set.rpe != null)?.let { scale ->
                    com.emanuel5014.trainable.ui.components.RpeSelector(value = rpe, onValueChange = { rpe = it }, scale = scale)
                }
                GymInputField(
                    value = note,
                    onValueChange = { note = it },
                    label = stringResource(Res.string.routine_notes),
                    singleLine = false
                )
            }
        },
        confirmButton = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.small)
            ) {
                if (!isNewSet) {
                    GymButton(
                        onClick = { confirmDelete = true },
                        containerColor = Error.copy(alpha = 0.15f),
                        contentColor = Error,
                        height = 48,
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(20.dp))
                    }
                }
                GymButton(
                    onClick = onDismiss,
                    containerColor = SurfaceContainerHigh,
                    contentColor = OnSurfaceVariant,
                    height = 48,
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        stringResource(Res.string.cancel).uppercaseUi(),
                        fontWeight = FontWeight.ExtraBold,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                GymButton(
                    onClick = {
                        if (!isValid) return@GymButton
                        val displayWeight = weight.toFloatOrNull() ?: 0f
                        val storageWeight = WeightUnitConverter.convertStorage(displayWeight, weightUnit)
                        val updatedSet = set.copy(
                            pesoSollevato = storageWeight,
                            repsEffettive = if (kind == SetLogKind.TIME_AND_WEIGHT) 0 else (reps.toIntOrNull() ?: 0),
                            durataSecondi = if (kind.isTimed) (seconds.toIntOrNull() ?: 45) else null,
                            note = note.ifBlank { null },
                            rpe = rpe
                        ).asKind(kind).let { edited ->
                            if (kind.isTimed) edited.copy(repParts = null, intraRests = null, assistedReps = 0, partialReps = 0)
                            else {
                                val parts = parsedParts?.takeIf { it.size > 1 }
                                edited.copy(
                                    repParts = parts?.let { SetPerformance.encodeParts(it) },
                                    repsEffettive = parts?.sum() ?: edited.repsEffettive,
                                    intraRests = parts?.let { SetPerformance.encodePauses(SetPerformance.pausesFromInput(pauseTexts, it.size - 1)) },
                                    assistedReps = assisted.toIntOrNull() ?: 0,
                                    partialReps = partial.toIntOrNull() ?: 0,
                                    performedTechniques = encodePerformed(performed)
                                )
                            }
                        }
                        onConfirm(updatedSet)
                    },
                    enabled = isValid,
                    height = 48,
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        stringResource(Res.string.save).uppercaseUi(),
                        fontWeight = FontWeight.Black,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        dismissButton = {},
        containerColor = SurfaceContainerHigh,
        titleContentColor = OnSurface,
        textContentColor = OnSurfaceVariant
    )
}

/** One field per pause between the parts of a set done in mini-sets, in seconds (empty = not recorded). */
@Composable
private fun PartPausesFields(parts: List<Int>, texts: List<String>, onTextChange: (Int, String) -> Unit) {
    // One or two pauses get the width of the dialog; more of them go three to a row
    val gaps = parts.size - 1
    val columns = if (gaps <= 2) gaps else 3
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        (0 until gaps).chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
                row.forEach { index ->
                    GymInputField(
                        value = texts.getOrElse(index) { "" },
                        onValueChange = { onTextChange(index, it.filter { c -> c.isDigit() }.take(4)) },
                        label = stringResource(Res.string.pause_field_label, index + 1),
                        supportingText = stringResource(Res.string.pause_field_hint, parts[index], parts[index + 1]),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                // A short last row keeps the fields as wide as the full ones
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** The add button of the history menu in Liquid Glass: tinted glass that turns its plus into a cross when open. */
@Composable
private fun GlassMenuToggle(expanded: Boolean, onClick: () -> Unit, glass: GlassSource) {
    val tint = if (expanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer
    val content = if (expanded) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer
    val rotation by animateFloatAsState(if (expanded) 45f else 0f, label = "menuToggleRotation")
    Box(
        modifier = Modifier
            .size(56.dp)
            .actionGlass(glass, tint, cornerRadius = 16.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = stringResource(if (expanded) Res.string.close else Res.string.add),
            tint = content,
            modifier = Modifier.rotate(rotation)
        )
    }
}
