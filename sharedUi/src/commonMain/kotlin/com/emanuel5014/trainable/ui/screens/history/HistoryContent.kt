package com.emanuel5014.trainable.ui.screens.history

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.ListAlt
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.FilterListOff
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SyncAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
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
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.emanuel5014.trainable.data.local.entity.WorkoutSessionEntity
import com.emanuel5014.trainable.data.local.entity.isArchived
import com.emanuel5014.trainable.data.local.entity.isSystemPlan
import com.emanuel5014.trainable.data.local.relation.SessionWithDetails
import com.emanuel5014.trainable.data.local.relation.toJournal
import com.emanuel5014.trainable.domain.csvimport.HistoryCsvFileName
import com.emanuel5014.trainable.domain.guide.FirstStep
import com.emanuel5014.trainable.domain.session.WorkoutRecords
import com.emanuel5014.trainable.domain.session.WorkoutTitle
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.add
import com.emanuel5014.trainable.sharedui.resources.add_cardio
import com.emanuel5014.trainable.sharedui.resources.add_workout
import com.emanuel5014.trainable.sharedui.resources.bulk_delete_sessions_message
import com.emanuel5014.trainable.sharedui.resources.bulk_delete_sessions_title
import com.emanuel5014.trainable.sharedui.resources.clear_filters
import com.emanuel5014.trainable.sharedui.resources.close
import com.emanuel5014.trainable.sharedui.resources.dashboard_live_more_exercises
import com.emanuel5014.trainable.sharedui.resources.delete
import com.emanuel5014.trainable.sharedui.resources.delete_session
import com.emanuel5014.trainable.sharedui.resources.delete_session_message
import com.emanuel5014.trainable.sharedui.resources.edit
import com.emanuel5014.trainable.sharedui.resources.edit_session
import com.emanuel5014.trainable.sharedui.resources.edit_session_message
import com.emanuel5014.trainable.sharedui.resources.filters
import com.emanuel5014.trainable.sharedui.resources.history_log
import com.emanuel5014.trainable.sharedui.resources.history_open_summary
import com.emanuel5014.trainable.sharedui.resources.history_select
import com.emanuel5014.trainable.sharedui.resources.nav_history
import com.emanuel5014.trainable.sharedui.resources.no_history_description_screen
import com.emanuel5014.trainable.sharedui.resources.no_history_yet
import com.emanuel5014.trainable.sharedui.resources.no_results_filters
import com.emanuel5014.trainable.sharedui.resources.no_routine
import com.emanuel5014.trainable.sharedui.resources.physical_check_compare_cd
import com.emanuel5014.trainable.sharedui.resources.select_plan_to_add
import com.emanuel5014.trainable.sharedui.resources.share
import com.emanuel5014.trainable.sharedui.resources.tab_analytics
import com.emanuel5014.trainable.sharedui.resources.try_adjust_filters
import com.emanuel5014.trainable.ui.components.CardioAddFlow
import com.emanuel5014.trainable.ui.components.CardioEntryMode
import com.emanuel5014.trainable.ui.components.GymLoadingIndicator
import com.emanuel5014.trainable.ui.components.LocalHapticsSetting
import com.emanuel5014.trainable.ui.components.NavBarAction
import com.emanuel5014.trainable.ui.components.NavBarActionEffect
import com.emanuel5014.trainable.ui.components.NavBarMenuItem
import com.emanuel5014.trainable.ui.components.NavBarPage
import com.emanuel5014.trainable.ui.components.journal.JournalSheet
import com.emanuel5014.trainable.ui.components.livePillRoom
import com.emanuel5014.trainable.ui.components.navBarBottomClearance
import com.emanuel5014.trainable.ui.components.navBarCarriesActions
import com.emanuel5014.trainable.ui.components.quickSwipeDanger
import com.emanuel5014.trainable.ui.components.quickSwipePrimary
import com.emanuel5014.trainable.ui.glass.GlassSource
import com.emanuel5014.trainable.ui.glass.LocalPlatformGlass
import com.emanuel5014.trainable.ui.glass.actionGlass
import com.emanuel5014.trainable.ui.glass.actionGlassContainer
import com.emanuel5014.trainable.ui.glass.actionGlassSource
import com.emanuel5014.trainable.ui.glass.rememberActionGlassSource
import com.emanuel5014.trainable.ui.guide.GuideTip
import com.emanuel5014.trainable.ui.guide.LocalGuide
import com.emanuel5014.trainable.ui.guide.guideAnchor
import com.emanuel5014.trainable.ui.navigation.WorkoutExecution
import com.emanuel5014.trainable.ui.redesign.LocalCardGlass
import com.emanuel5014.trainable.ui.redesign.PageEmpty
import com.emanuel5014.trainable.ui.redesign.PreviewAction
import com.emanuel5014.trainable.ui.redesign.PreviewBlur
import com.emanuel5014.trainable.ui.redesign.PreviewExercise
import com.emanuel5014.trainable.ui.redesign.PreviewExercises
import com.emanuel5014.trainable.ui.redesign.PreviewFinger
import com.emanuel5014.trainable.ui.redesign.PreviewSeparator
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignConfirm
import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.RedesignText
import com.emanuel5014.trainable.ui.redesign.RowPreview
import com.emanuel5014.trainable.ui.redesign.ScreenBackgroundLayer
import com.emanuel5014.trainable.ui.redesign.SectionHeader
import com.emanuel5014.trainable.ui.redesign.SectionTopBar
import com.emanuel5014.trainable.ui.redesign.SelectionTopBar
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetTitle
import com.emanuel5014.trainable.ui.redesign.TopBarProgress
import com.emanuel5014.trainable.ui.redesign.TopBarVeil
import com.emanuel5014.trainable.ui.redesign.TopCircleButton
import com.emanuel5014.trainable.ui.redesign.pivotBackground
import com.emanuel5014.trainable.ui.redesign.pivotItem
import com.emanuel5014.trainable.ui.redesign.pressShrink
import com.emanuel5014.trainable.ui.redesign.previewFinger
import com.emanuel5014.trainable.ui.redesign.redesignClick
import com.emanuel5014.trainable.ui.redesign.rememberRedesignPress
import com.emanuel5014.trainable.ui.redesign.rememberSectionLook
import com.emanuel5014.trainable.ui.screens.history.export.HistoryCsvQuickExport
import com.emanuel5014.trainable.ui.theme.Error
import com.emanuel5014.trainable.ui.theme.Surface
import com.emanuel5014.trainable.ui.theme.SurfaceContainerHighest
import com.emanuel5014.trainable.ui.util.PlatformBackHandler
import kotlin.time.Clock
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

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
    val errorColor = Error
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
    val previewFinger = remember { PreviewFinger() }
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
            containerColor = Color.Transparent,
            floatingActionButton = {
                if (showOwnFab && !uiState.isSelectionMode) {
                    FloatingActionButtonMenu(
                        modifier = Modifier.padding(bottom = 60.dp + livePillRoom()).offset(x = 12.dp).zIndex(10f)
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
                    .previewFinger(previewFinger)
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
                    modifier = Modifier.fillMaxSize().pivotBackground().let { base -> look.cardGlass?.record(base) ?: base }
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
                                    bar = bar,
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
                                PageEmpty(
                                    icon = Icons.Rounded.History,
                                    title = stringResource(Res.string.no_history_yet),
                                    text = stringResource(Res.string.no_history_description_screen),
                                    colors = look.solid,
                                    modifier = Modifier.pivotItem().fillParentMaxHeight(0.55f)
                                )
                            }
                            uiState.filteredSessions.isEmpty() -> item(key = "no-results") {
                                PageEmpty(
                                    icon = Icons.Rounded.FilterListOff,
                                    title = stringResource(Res.string.no_results_filters),
                                    text = stringResource(Res.string.try_adjust_filters),
                                    colors = look.solid,
                                    modifier = Modifier.pivotItem().fillParentMaxHeight(0.55f)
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
                                            .pivotItem()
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
                                            .pivotItem()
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
                                    Icons.Rounded.SyncAlt, stringResource(Res.string.physical_check_compare_cd), colors, tint = colors.accent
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
                                section = true,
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
                            linePadding = Redesign.CardPadding,
                            finger = previewFinger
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
            val n = uiState.selectedSessionIds.size
            RedesignConfirm(
                pluralStringResource(Res.plurals.bulk_delete_sessions_title, n, n), pluralStringResource(Res.plurals.bulk_delete_sessions_message, n, n),
                stringResource(Res.string.delete), look.solid, onDismiss = { showBulkDeleteDialog = false }, danger = true
            ) {
                state.deleteSelectedSessions()
                showBulkDeleteDialog = false
            }
        }

        sessionToDelete?.let { session ->
            RedesignConfirm(
                stringResource(Res.string.delete_session), stringResource(Res.string.delete_session_message), stringResource(Res.string.delete), look.solid,
                onDismiss = { sessionToDelete = null }, danger = true
            ) {
                state.deleteSession(session.id)
                sessionToDelete = null
            }
        }

        sessionToEdit?.let { details ->
            RedesignConfirm(
                stringResource(Res.string.edit_session), stringResource(Res.string.edit_session_message), stringResource(Res.string.edit), look.solid,
                onDismiss = { sessionToEdit = null }
            ) {
                openSessionId = null
                onEditSession(details.session.id)
                sessionToEdit = null
            }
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

/** The add button of the history menu in Liquid Glass: tinted glass that turns its plus into a cross when open. */
@Composable
private fun GlassMenuToggle(expanded: Boolean, onClick: () -> Unit, glass: GlassSource) {
    val tint = if (expanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer
    val content = if (expanded) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer
    val rotation by animateFloatAsState(if (expanded) 45f else 0f, label = "menuToggleRotation")
    val press = rememberRedesignPress()
    Box(
        modifier = Modifier
            .size(56.dp)
            .pressShrink(press)
            .actionGlass(glass, tint, cornerRadius = 16.dp)
            .clip(RoundedCornerShape(16.dp))
            .redesignClick(press, Role.Button, onClick = onClick),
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
