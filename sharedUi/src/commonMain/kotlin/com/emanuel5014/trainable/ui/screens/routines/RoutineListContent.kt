package com.emanuel5014.trainable.ui.screens.routines

import com.emanuel5014.trainable.ui.redesign.pivotItem
import com.emanuel5014.trainable.ui.redesign.pivotBackground
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.emanuel5014.trainable.data.local.entity.RoutineGroupEntity
import com.emanuel5014.trainable.data.local.entity.WorkoutPlanEntity
import com.emanuel5014.trainable.data.local.relation.SessionWithPlanName
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.active_routines_tab
import com.emanuel5014.trainable.sharedui.resources.archive
import com.emanuel5014.trainable.sharedui.resources.archive_routine
import com.emanuel5014.trainable.sharedui.resources.archive_routine_message
import com.emanuel5014.trainable.sharedui.resources.archived_appear_here
import com.emanuel5014.trainable.sharedui.resources.archived_routines_tab
import com.emanuel5014.trainable.sharedui.resources.bulk_archive_routines_message
import com.emanuel5014.trainable.sharedui.resources.bulk_archive_routines_title
import com.emanuel5014.trainable.sharedui.resources.bulk_delete_routines_message
import com.emanuel5014.trainable.sharedui.resources.bulk_delete_routines_title
import com.emanuel5014.trainable.sharedui.resources.bulk_unarchive_routines_message
import com.emanuel5014.trainable.sharedui.resources.bulk_unarchive_routines_title
import com.emanuel5014.trainable.sharedui.resources.close
import com.emanuel5014.trainable.sharedui.resources.create_routine
import com.emanuel5014.trainable.sharedui.resources.delete
import com.emanuel5014.trainable.sharedui.resources.delete_routine
import com.emanuel5014.trainable.sharedui.resources.delete_routine_message
import com.emanuel5014.trainable.sharedui.resources.done
import com.emanuel5014.trainable.sharedui.resources.existing_workout_message
import com.emanuel5014.trainable.sharedui.resources.nav_history
import com.emanuel5014.trainable.sharedui.resources.nav_routines
import com.emanuel5014.trainable.sharedui.resources.new_routine_action
import com.emanuel5014.trainable.sharedui.resources.no_archived
import com.emanuel5014.trainable.sharedui.resources.no_routines
import com.emanuel5014.trainable.sharedui.resources.report
import com.emanuel5014.trainable.sharedui.resources.resume_workout
import com.emanuel5014.trainable.sharedui.resources.routine_group_action
import com.emanuel5014.trainable.sharedui.resources.routine_group_archive
import com.emanuel5014.trainable.sharedui.resources.routine_group_archive_confirm
import com.emanuel5014.trainable.sharedui.resources.routine_group_archive_hint
import com.emanuel5014.trainable.sharedui.resources.routine_group_dissolve
import com.emanuel5014.trainable.sharedui.resources.routine_group_dissolve_confirm
import com.emanuel5014.trainable.sharedui.resources.routine_group_dissolve_message
import com.emanuel5014.trainable.sharedui.resources.routine_group_none
import com.emanuel5014.trainable.sharedui.resources.routine_group_restore
import com.emanuel5014.trainable.sharedui.resources.routine_group_restore_confirm
import com.emanuel5014.trainable.sharedui.resources.routine_group_restore_hint
import com.emanuel5014.trainable.sharedui.resources.routine_group_routines
import com.emanuel5014.trainable.sharedui.resources.routine_group_since
import com.emanuel5014.trainable.sharedui.resources.routines_reorder
import com.emanuel5014.trainable.sharedui.resources.routines_selected
import com.emanuel5014.trainable.sharedui.resources.share
import com.emanuel5014.trainable.sharedui.resources.share_option_maximums
import com.emanuel5014.trainable.sharedui.resources.share_option_maximums_desc
import com.emanuel5014.trainable.sharedui.resources.share_option_photos
import com.emanuel5014.trainable.sharedui.resources.share_option_photos_desc
import com.emanuel5014.trainable.sharedui.resources.share_options_title
import com.emanuel5014.trainable.sharedui.resources.tap_to_create
import com.emanuel5014.trainable.sharedui.resources.training_plans
import com.emanuel5014.trainable.sharedui.resources.unarchive
import com.emanuel5014.trainable.sharedui.resources.unarchive_routine
import com.emanuel5014.trainable.sharedui.resources.unarchive_routine_message
import com.emanuel5014.trainable.ui.components.GymLoadingIndicator
import com.emanuel5014.trainable.ui.components.LocalAdvancedProgramming
import com.emanuel5014.trainable.ui.components.LocalHapticsSetting
import com.emanuel5014.trainable.ui.components.NavBarAction
import com.emanuel5014.trainable.ui.components.NavBarActionEffect
import com.emanuel5014.trainable.ui.components.NavBarPage
import com.emanuel5014.trainable.ui.components.livePillRoom
import com.emanuel5014.trainable.ui.components.navBarBottomClearance
import com.emanuel5014.trainable.ui.components.navBarCarriesActions
import com.emanuel5014.trainable.ui.components.quickSwipeDanger
import com.emanuel5014.trainable.ui.components.quickSwipePrimary
import com.emanuel5014.trainable.ui.components.rememberPrescriptionLabels
import com.emanuel5014.trainable.ui.glass.actionGlass
import com.emanuel5014.trainable.ui.glass.actionGlassContainer
import com.emanuel5014.trainable.ui.glass.actionGlassElevation
import com.emanuel5014.trainable.ui.glass.actionGlassSource
import com.emanuel5014.trainable.ui.glass.rememberActionGlassSource
import com.emanuel5014.trainable.ui.guide.GuideTip
import com.emanuel5014.trainable.ui.guide.guideAnchor
import com.emanuel5014.trainable.ui.redesign.DialogButtons
import com.emanuel5014.trainable.ui.redesign.LocalCardGlass
import com.emanuel5014.trainable.ui.redesign.PageEmpty
import com.emanuel5014.trainable.ui.redesign.PageHeader
import com.emanuel5014.trainable.ui.redesign.PageTopBar
import com.emanuel5014.trainable.ui.redesign.PreviewBlur
import com.emanuel5014.trainable.ui.redesign.PreviewFinger
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignCard
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignConfirm
import com.emanuel5014.trainable.ui.redesign.RedesignDialog
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.RedesignSwitch
import com.emanuel5014.trainable.ui.redesign.RedesignText
import com.emanuel5014.trainable.ui.redesign.ScreenBackgroundLayer
import com.emanuel5014.trainable.ui.redesign.SectionHeader
import com.emanuel5014.trainable.ui.redesign.SectionTopBar
import com.emanuel5014.trainable.ui.redesign.SheetToggleRow
import com.emanuel5014.trainable.ui.redesign.TopAction
import com.emanuel5014.trainable.ui.redesign.TopActions
import com.emanuel5014.trainable.ui.redesign.TopBarProgress
import com.emanuel5014.trainable.ui.redesign.TopBarVeil
import com.emanuel5014.trainable.ui.redesign.previewFinger
import com.emanuel5014.trainable.ui.redesign.rememberRowOrder
import com.emanuel5014.trainable.ui.redesign.rememberSectionLook
import com.emanuel5014.trainable.ui.redesign.sheet
import com.emanuel5014.trainable.ui.screens.history.title
import com.emanuel5014.trainable.ui.screens.dashboard.RoutineContents
import com.emanuel5014.trainable.ui.screens.history.MonthCalendar
import com.emanuel5014.trainable.ui.screens.history.displayText
import com.emanuel5014.trainable.ui.util.PlatformBackHandler
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** The routines: active or archived, the week on top, and the rows in one card or in a card per group. */
@Composable
fun RoutineListContent(
    state: RoutinesState,
    languageCode: String,
    sharePlans: SharePlans,
    onNavigateToDetail: (Int) -> Unit,
    /** Routine, and the workout of it to resume (null = a new one). */
    onStartWorkout: (planId: Int, sessionId: Int?) -> Unit,
    /** The grey title beside "Routines": the next tab. */
    onOpenHistory: () -> Unit,
    onGenerateReport: (List<Int>) -> Unit = {},
    isVisible: Boolean = true
) {
    val uiState by state.uiState.collectAsState()
    val weekCollapsed by state.weekCollapsed.collectAsState()
    val exportPrompt by state.exportPrompt.collectAsState()
    val swipeActionsEnabled by state.swipeActionsEnabled.collectAsState(initial = true)
    val selecting = uiState.isSelectionMode
    var reordering by remember { mutableStateOf(false) }
    // The page is then only its rows
    val busy = selecting || reordering
    var previewedId by remember { mutableStateOf<Int?>(null) }

    // The page stays composed behind the other tabs: without this the selection would outlive it
    LaunchedEffect(isVisible) {
        if (!isVisible) {
            state.clearSelection()
            reordering = false
            previewedId = null
        }
    }
    PlatformBackHandler(enabled = reordering && isVisible) { reordering = false }
    DisposableEffect(Unit) { onDispose { state.clearSelection() } }
    // The app can stay in memory for days: the week must follow the calendar, not the launch
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { state.refreshToday() }

    val haptic = LocalHapticFeedback.current
    val hapticEnabled by LocalHapticsSetting.current.collectAsState(initial = true)
    val ticks by rememberUpdatedState(hapticEnabled)
    val listState = rememberLazyListState()

    // The tab chosen, and the one on screen: the list fades out before it becomes the other one
    var archivedTab by remember { mutableStateOf(false) }
    var shownArchived by remember { mutableStateOf(false) }
    val tabAlpha = remember { Animatable(1f) }
    LaunchedEffect(archivedTab) {
        if (archivedTab == shownArchived) return@LaunchedEffect
        tabAlpha.animateTo(0f, tween(90))
        shownArchived = archivedTab
        tabAlpha.animateTo(1f, tween(RedesignMotion.OPEN))
    }
    var creating by remember { mutableStateOf(false) }
    var confirmBulkDelete by remember { mutableStateOf(false) }
    var confirmBulkArchive by remember { mutableStateOf(false) }
    var planToDelete by remember { mutableStateOf<WorkoutPlanEntity?>(null) }
    var planToArchive by remember { mutableStateOf<WorkoutPlanEntity?>(null) }
    var grouping by remember { mutableStateOf(false) }
    var groupMenu by remember { mutableStateOf<RoutineGroupEntity?>(null) }
    var groupToRename by remember { mutableStateOf<RoutineGroupEntity?>(null) }
    var groupToRecolor by remember { mutableStateOf<RoutineGroupEntity?>(null) }
    // Archive, restore or ungroup picked from the group menu, waiting for the user's OK (archiving one routine asks too)
    var groupAction by remember { mutableStateOf<Pair<RoutineGroupEntity, GroupAction>?>(null) }

    // Only the classic navbar leaves the main action here: the others carry it themselves
    val showOwnFab = !navBarCarriesActions()
    val shareLabel = stringResource(Res.string.share)
    val doneLabel = stringResource(Res.string.done)
    NavBarActionEffect(
        page = NavBarPage.Routines,
        action = when {
            selecting -> NavBarAction.Click(Icons.Rounded.Share, shareLabel) { state.shareSelectedPlans(sharePlans) }
            reordering -> NavBarAction.Click(Icons.Rounded.Check, doneLabel) { reordering = false }
            else -> NavBarAction.Click(Icons.Rounded.Add, stringResource(Res.string.new_routine_action), GuideTip.RoutinesCreate) { creating = true }
        }
    )

    val look = rememberSectionLook(uiState.background)
    val colors = look.colors
    val density = LocalDensity.current
    val bar = remember(density, listState) {
        TopBarProgress {
            if (listState.firstVisibleItemIndex > 0) 1000f else with(density) { listState.firstVisibleItemScrollOffset.toDp().value }
        }
    }
    val fabExpanded by remember { derivedStateOf { !listState.canScrollBackward } }
    val bottomClearance = navBarBottomClearance()
    val title = stringResource(Res.string.nav_routines)
    val selectedTitle = pluralStringResource(Res.plurals.routines_selected, uiState.selectedPlanIds.size, uiState.selectedPlanIds.size)
    val reorderTitle = stringResource(Res.string.routines_reorder)
    // Which groups are folded (key -1 = the routines in no group): open on Active, folded on Archived, until tapped
    val folded = remember { mutableStateMapOf<Pair<Boolean, Int>, Boolean>() }
    val monthNames = remember { MonthCalendar.shortMonthNames() }

    val plans = if (shownArchived) uiState.archivedPlans else uiState.plans
    val sections = remember(plans, uiState.groups) { routineSections(plans, uiState.groups) }
    val grouped = sections.isGrouped()
    val today = uiState.weekDays.firstOrNull { it.isToday }?.date?.dayOfWeek?.ordinal
    val hasWeek = !shownArchived && hasAssignedDays(plans) && weekCollapsed != null && uiState.weekDays.isNotEmpty()

    val week: @Composable (Modifier) -> Unit = { modifier ->
        RoutineWeek(
            plans = plans,
            days = uiState.weekDays,
            collapsed = weekCollapsed == true,
            onToggle = { state.setWeekCollapsed(weekCollapsed != true) },
            onOpenPlan = onNavigateToDetail,
            colors = colors,
            modifier = modifier
        )
    }
    val coverFor: @Composable (RoutineSection, Int) -> Pair<Color, Color> = { section, index ->
        when {
            !grouped -> colors.cover(routineCoverRole(index))
            section.group != null -> routineGroupColors(section.group)
            else -> colors.quietCover()
        }
    }
    val isPlanToday: (WorkoutPlanEntity) -> Boolean = { plan ->
        !shownArchived && today != null && today in scheduledDayIndexes(plan.giorniSettimana)
    }

    // The routine held down, with its window; where its row is comes from the row itself
    val previewProgress = remember { Animatable(0f) }
    val previewFinger = remember { PreviewFinger() }
    var pageArea by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val rowPlaces = remember { mutableMapOf<Int, LayoutCoordinates>() }
    val previewed = previewedId?.let { id -> plans.firstOrNull { it.plan.id == id } }
    // A routine that left the list while held leaves nothing to preview
    LaunchedEffect(previewedId, previewed != null) { if (previewed == null) previewedId = null }
    val labels = rememberPrescriptionLabels(uiState.weightUnit)
    var sessionToResume by remember { mutableStateOf<SessionWithPlanName?>(null) }

    // The part of the page the rows are seen in: a row dragged near its ends scrolls the list
    val dragEdges by rememberUpdatedState(
        with(density) { (Redesign.TopBarHeight + 72.dp).toPx() to (bottomClearance + 48.dp).toPx() }
    )
    val rows: @Composable (RoutineSection, Boolean) -> Unit = { section, first ->
        val order = rememberRowOrder(section.plans, idOf = { it.plan.id })
        val reach = remember { RowReach() }
        LaunchedEffect(order.draggedId != null && !order.settling) {
            if (order.draggedId == null || order.settling) return@LaunchedEffect
            val step = with(density) { 12.dp.toPx() }
            while (true) {
                withFrameNanos { }
                val page = pageArea?.takeIf { it.isAttached }?.boundsInWindow() ?: continue
                val over = reach.speed(page.top + dragEdges.first, page.bottom - dragEdges.second, step)
                if (over != 0f) order.drag(listState.dispatchRawDelta(over))
            }
        }
        val shown = if (reordering) order.items else section.plans
        shown.forEachIndexed { index, details ->
            key(details.plan.id) {
                val plan = details.plan
                // A fast flick changes tab; the actions need a real drag and fire when the finger is lifted
                val swipeOn = !busy && swipeActionsEnabled
                val moving = reordering && order.draggedId == plan.id
                val lift by animateFloatAsState(
                    if (moving && !order.settling) 1f else 0f, tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth), label = "lift"
                )
                fun step(down: Boolean) {
                    if (!order.step(plan.id, down)) return
                    if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    state.reorderPlans(order.items.map { it.plan.id })
                }
                RoutineRow(
                    planWithDetails = details,
                    number = index + 1,
                    cover = coverFor(section, index),
                    colors = colors,
                    languageCode = languageCode,
                    isToday = isPlanToday(plan),
                    isArchived = shownArchived,
                    isSelectionMode = selecting,
                    isSelected = plan.id in uiState.selectedPlanIds,
                    isReordering = reordering,
                    startToEnd = if (swipeOn) quickSwipePrimary(
                        if (shownArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                        stringResource(if (shownArchived) Res.string.unarchive else Res.string.archive)
                    ) else null,
                    endToStart = if (swipeOn) quickSwipeDanger(Icons.Rounded.Delete, stringResource(Res.string.delete)) else null,
                    onSwiped = { direction ->
                        if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        when (direction) {
                            SwipeToDismissBoxValue.EndToStart -> planToDelete = plan
                            SwipeToDismissBoxValue.StartToEnd -> planToArchive = plan
                            SwipeToDismissBoxValue.Settled -> {}
                        }
                    },
                    onClick = { if (selecting) state.togglePlanSelection(plan.id) else onNavigateToDetail(plan.id) },
                    onLongClick = {
                        if (!selecting) {
                            if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            previewedId = plan.id
                        }
                    },
                    onMoveUp = if (index > 0) ({ step(down = false) }) else null,
                    onMoveDown = if (index < shown.lastIndex) ({ step(down = true) }) else null,
                    modifier = Modifier
                        .zIndex(if (moving) 1f else 0f)
                        .pivotItem()
                        .onSizeChanged { order.measured(plan.id, it.height) }
                        // The rows around slide to their new place; the one in the hand follows the finger instead
                        .slidesToPlace(index, enabled = !moving)
                        .graphicsLayer {
                            translationY = if (moving) order.offset else 0f
                            scaleX = 1f + 0.015f * lift
                            scaleY = scaleX
                        }
                        .onGloballyPositioned { rowPlaces[plan.id] = it }
                        .then(
                            if (!reordering) Modifier else Modifier
                                .background(
                                    colors.accent.copy(alpha = 0.14f).compositeOver(colors.sheet).copy(alpha = lift), RoundedCornerShape(26.dp)
                                )
                                .pointerInput(plan.id) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = {
                                            if (ticks) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            reach.finger = null
                                            order.lift(plan.id)
                                        },
                                        onDrag = { change, amount ->
                                            change.consume()
                                            reach.finger = rowPlaces[plan.id]?.takeIf { it.isAttached }?.localToWindow(change.position)?.y
                                            if (order.drag(amount.y) && ticks) haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                        },
                                        onDragEnd = {
                                            state.reorderPlans(order.items.map { it.plan.id })
                                            order.drop()
                                        },
                                        onDragCancel = {
                                            state.reorderPlans(order.items.map { it.plan.id })
                                            order.drop()
                                        }
                                    )
                                }
                        )
                        // Its place is taken by the window while that is open
                        .graphicsLayer { alpha = if (previewedId == plan.id) 0f else 1f }
                        .then(
                            // The first routine of the list stands for all of them in the guide
                            if (first && index == 0 && !shownArchived && !busy) Modifier
                                .guideAnchor(GuideTip.RoutinesRowHold)
                                .guideAnchor(GuideTip.RoutinesRowSwipe, enabled = swipeActionsEnabled)
                            else Modifier
                        )
                )
            }
        }
    }

    val actionGlass = rememberActionGlassSource()
    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            val label = if (selecting) shareLabel else if (reordering) doneLabel else stringResource(Res.string.create_routine)
            if (showOwnFab && previewed == null) ExtendedFloatingActionButton(
                onClick = { if (selecting) state.shareSelectedPlans(sharePlans) else if (reordering) reordering = false else creating = true },
                expanded = busy || fabExpanded,
                icon = {
                    Icon(
                        if (selecting) Icons.Rounded.Share else if (reordering) Icons.Rounded.Check else Icons.Rounded.Add,
                        // The button never reads its own text out: the icon speaks for it
                        contentDescription = label
                    )
                },
                text = {
                    Text(
                        label,
                        fontSize = 15.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.sp
                    )
                },
                containerColor = actionGlassContainer(actionGlass, colors.action),
                contentColor = colors.onAction,
                shape = if (colors.material) RoundedCornerShape(20.dp) else CircleShape,
                elevation = actionGlassElevation(actionGlass),
                modifier = Modifier
                    .padding(bottom = 80.dp + livePillRoom())
                    .guideAnchor(GuideTip.RoutinesCreate, enabled = !busy)
                    .actionGlass(actionGlass, colors.action, cornerRadius = if (colors.material) 20.dp else null)
            )
        }
    ) { paddingValues ->
        val top = paddingValues.calculateTopPadding()
        Box(
            Modifier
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
                        start = Redesign.Margin, end = Redesign.Margin,
                        top = top + Redesign.TopBarHeight + 12.dp,
                        bottom = paddingValues.calculateBottomPadding() + bottomClearance
                    )
                ) {
                    item(key = "header", contentType = "header") {
                        Column {
                            if (busy) PageHeader(stringResource(Res.string.training_plans), if (selecting) selectedTitle else reorderTitle, colors, bar)
                            else SectionHeader(
                                eyebrow = stringResource(Res.string.training_plans),
                                title = title,
                                next = stringResource(Res.string.nav_history),
                                onNext = onOpenHistory,
                                colors = colors,
                                bar = bar
                            )
                            Shown(!busy) {
                                RedesignSwitch(
                                    options = listOf(
                                        false to stringResource(Res.string.active_routines_tab), true to stringResource(Res.string.archived_routines_tab)
                                    ),
                                    selected = archivedTab,
                                    onSelect = { archivedTab = it },
                                    colors = colors,
                                    modifier = Modifier.pivotItem().padding(top = 18.dp),
                                    onPage = true
                                )
                            }
                        }
                    }

                    when {
                        uiState.isLoading && plans.isEmpty() -> item(key = "loading") {
                            Box(Modifier.fillMaxWidth().fillParentMaxHeight(0.5f), contentAlignment = Alignment.Center) { GymLoadingIndicator() }
                        }
                        plans.isEmpty() -> item(key = "empty") {
                            PageEmpty(
                                icon = if (shownArchived) Icons.Rounded.Archive else Icons.AutoMirrored.Rounded.Notes,
                                title = stringResource(if (shownArchived) Res.string.no_archived else Res.string.no_routines),
                                text = stringResource(if (shownArchived) Res.string.archived_appear_here else Res.string.tap_to_create),
                                colors = look.solid,
                                modifier = Modifier.pivotItem().fillParentMaxHeight(0.5f).graphicsLayer { alpha = tabAlpha.value }
                            )
                        }
                        !grouped -> item(key = "routines", contentType = "card") {
                            RedesignCard(
                                colors.cardMid,
                                modifier = Modifier.pivotItem().padding(top = Redesign.Gap).fillMaxWidth().graphicsLayer { alpha = tabAlpha.value },
                                contentPadding = PaddingValues(RoutineRowInset)
                            ) {
                                Shown(hasWeek && !busy) {
                                    Column {
                                        week(Modifier.padding(start = 8.dp, end = 8.dp, top = 8.dp))
                                        Box(
                                            Modifier
                                                .padding(start = 12.dp, end = 12.dp, top = 14.dp, bottom = 6.dp)
                                                .fillMaxWidth().height(1.dp).background(colors.separator)
                                        )
                                    }
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) { rows(sections.first(), true) }
                            }
                        }
                        else -> {
                            if (hasWeek) item(key = "week", contentType = "week") {
                                Shown(!busy) {
                                    RedesignCard(
                                        colors.cardMid,
                                        modifier = Modifier.pivotItem().padding(top = Redesign.Gap).fillMaxWidth().graphicsLayer { alpha = tabAlpha.value },
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
                                    ) { week(Modifier) }
                                }
                            }
                            sections.forEachIndexed { sectionIndex, section ->
                                val groupId = section.group?.id ?: -1
                                item(key = "group_${shownArchived}_$groupId", contentType = "group") {
                                    val foldKey = shownArchived to groupId
                                    RoutineGroupBlock(
                                        section = section,
                                        // While selecting every routine can be reached
                                        isFolded = folded[foldKey] ?: shownArchived,
                                        onFold = { folded[foldKey] = it },
                                        isArchived = shownArchived,
                                        lastSessionTimes = uiState.lastSessionTimes,
                                        monthNames = monthNames,
                                        colors = colors,
                                        note = look.note,
                                        onMenu = if (busy) null else { group -> groupMenu = group },
                                        modifier = Modifier.animateItem().graphicsLayer { alpha = tabAlpha.value }
                                    ) { rows(section, sectionIndex == 0) }
                                }
                            }
                        }
                    }
                }
            }

            TopBarVeil(top = top, alpha = { bar.veil }, colors = colors)
            RedesignText {
                if (selecting) PageTopBar(selectedTitle, { bar.smallTitle }, colors, Modifier.padding(top = top)) {
                    val red = MaterialTheme.colorScheme.error
                    TopActions(
                        buildList {
                            // With swipes off this is the only place to archive or delete
                            if (!swipeActionsEnabled) {
                                add(
                                    TopAction(
                                        if (shownArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                                        stringResource(if (shownArchived) Res.string.unarchive else Res.string.archive)
                                    ) { confirmBulkArchive = true }
                                )
                                add(TopAction(Icons.Rounded.Delete, stringResource(Res.string.delete), tint = red) { confirmBulkDelete = true })
                            }
                            add(TopAction(Icons.Rounded.CreateNewFolder, stringResource(Res.string.routine_group_action)) { grouping = true })
                            add(TopAction(Icons.Rounded.Assessment, stringResource(Res.string.report)) { onGenerateReport(uiState.selectedPlanIds.toList()) })
                            add(TopAction(Icons.Rounded.Close, stringResource(Res.string.close)) { state.clearSelection() })
                        },
                        colors
                    )
                } else if (reordering) PageTopBar(reorderTitle, { bar.smallTitle }, colors, Modifier.padding(top = top))
                else SectionTopBar(title = title, titleAlpha = { bar.smallTitle }, colors = colors, modifier = Modifier.padding(top = top)) {}
            }
        }

        previewed?.let { details ->
            val plan = details.plan
            val advanced = LocalAdvancedProgramming.current
            val contents = remember(details, advanced) { RoutineContents.of(details, advanced) }
            val section = sections.firstOrNull { group -> group.plans.any { it.plan.id == plan.id } } ?: return@let
            val index = section.plans.indexOfFirst { it.plan.id == plan.id }
            val cover = coverFor(section, index)
            Box(Modifier.fillMaxSize()) {
                RedesignText {
                    RoutineRowPreview(
                        contents = contents,
                        isArchived = shownArchived,
                        actions = RoutineRowActions(
                            start = {
                                val open = uiState.unfinishedSessions.firstOrNull { it.session.planId == plan.id }
                                if (open != null) sessionToResume = open else onStartWorkout(plan.id, null)
                            },
                            edit = { onNavigateToDetail(plan.id) },
                            select = { state.togglePlanSelection(plan.id) },
                            reorder = if (sections.any { it.plans.size > 1 }) ({ reordering = true }) else null,
                            archive = { planToArchive = plan },
                            delete = { planToDelete = plan }
                        ),
                        progress = previewProgress,
                        from = {
                            val area = pageArea?.takeIf { it.isAttached }
                            val row = rowPlaces[plan.id]?.takeIf { it.isAttached }
                            if (area != null && row != null) area.localBoundingBoxOf(row, clipBounds = false) else null
                        },
                        languageCode = languageCode,
                        labels = labels,
                        colors = look.solid,
                        line = {
                            RoutineRowContent(
                                details, index + 1, cover, look.solid, languageCode, isToday = isPlanToday(plan), isArchived = shownArchived
                            )
                        },
                        onClosed = { previewedId = null },
                        finger = previewFinger
                    )
                }
            }
        }
    }

    // What opens over the page

    // Read once: on iOS the dialog composes its content once more while closing, after the state is already null
    sessionToResume?.let { open ->
        RedesignConfirm(
            stringResource(Res.string.resume_workout), stringResource(Res.string.existing_workout_message, open.title.displayText()),
            stringResource(Res.string.resume_workout), look.solid, onDismiss = { sessionToResume = null }
        ) {
            sessionToResume = null
            onStartWorkout(open.session.planId, open.session.id)
        }
    }

    if (creating) NewRoutineSheet(
        colors = look.solid,
        onFromWorkout = {
            // Closed first: the list of quick workouts opens over the tabs
            creating = false
            RoutineFromWorkoutRequests.pick()
        },
        onCreate = { form ->
            state.createEmptyPlan(
                name = form.cleanName, note = form.cleanNote, giorniSettimana = form.daysCsv, dataInizio = form.start, dataFine = form.end
            )
        },
        onDismiss = { creating = false }
    )

    if (grouping) {
        val all = uiState.plans + uiState.archivedPlans
        val chosen = all.filter { it.plan.id in uiState.selectedPlanIds }
        val choices = uiState.groups.mapNotNull { group ->
            val members = all.filter { it.plan.groupId == group.id }
            when {
                members.isEmpty() -> null
                // Already all in it: nothing to move
                chosen.all { it.plan.groupId == group.id } -> null
                else -> GroupChoice(group, members.size, archived = members.none { it.plan.isActive })
            }
        }
        RoutineGroupSheet(
            selectedNames = chosen.map { it.plan.nome },
            choices = choices,
            canUngroup = chosen.any { it.plan.groupId != null },
            defaultColorRole = nextGroupColorRole(uiState.groups),
            colors = look.solid,
            onCreate = { name, role, custom ->
                state.groupSelectedPlans(name, role, custom)
                grouping = false
            },
            onMoveTo = { groupId ->
                state.moveSelectedPlansToGroup(groupId)
                grouping = false
            },
            onDismiss = { grouping = false }
        )
    }

    groupMenu?.let { group ->
        val all = uiState.plans + uiState.archivedPlans
        // Neighbours as this tab shows them, so "move up" never swaps with a group the tab does not show
        val neighbours = sections.mapNotNull { it.group }
        val index = neighbours.indexOfFirst { it.id == group.id }
        RoutineGroupMenuSheet(
            group = group,
            names = all.filter { it.plan.groupId == group.id }.joinToString(" · ") { it.plan.nome },
            archivedTab = shownArchived,
            canMoveUp = index > 0,
            canMoveDown = index >= 0 && index < neighbours.lastIndex,
            colors = look.solid,
            onRename = {
                groupMenu = null
                groupToRename = group
            },
            onChangeColor = {
                groupMenu = null
                groupToRecolor = group
            },
            onMove = { up ->
                neighbours.getOrNull(if (up) index - 1 else index + 1)?.let { state.swapGroups(group, it) }
                groupMenu = null
            },
            onArchive = {
                groupAction = group to if (shownArchived) GroupAction.RESTORE else GroupAction.ARCHIVE
                groupMenu = null
            },
            onDissolve = {
                groupAction = group to GroupAction.DISSOLVE
                groupMenu = null
            },
            onDismiss = { groupMenu = null }
        )
    }
    groupToRename?.let { group ->
        RoutineGroupRenameDialog(group.name, look.solid, onDismiss = { groupToRename = null }) { name ->
            state.renameGroup(group, name)
            groupToRename = null
        }
    }
    groupToRecolor?.let { group ->
        RoutineGroupColorDialog(group, look.solid, onDismiss = { groupToRecolor = null }) { role, custom ->
            state.setGroupColor(group, role, custom)
            groupToRecolor = null
        }
    }
    groupAction?.let { (group, action) ->
        RedesignConfirm(
            title = stringResource(action.title, group.name),
            text = stringResource(action.text),
            confirmLabel = stringResource(action.label),
            colors = look.solid,
            danger = action == GroupAction.DISSOLVE,
            onDismiss = { groupAction = null }
        ) {
            when (action) {
                GroupAction.ARCHIVE -> state.setGroupArchived(group, archived = true)
                GroupAction.RESTORE -> state.setGroupArchived(group, archived = false)
                GroupAction.DISSOLVE -> state.dissolveGroup(group)
            }
            groupAction = null
        }
    }

    val count = uiState.selectedPlanIds.size
    if (confirmBulkDelete) RedesignConfirm(
        title = pluralStringResource(Res.plurals.bulk_delete_routines_title, count, count),
        text = pluralStringResource(Res.plurals.bulk_delete_routines_message, count, count),
        confirmLabel = stringResource(Res.string.delete), colors = look.solid, danger = true, onDismiss = { confirmBulkDelete = false }
    ) {
        state.deleteSelectedPlans()
        confirmBulkDelete = false
    }
    if (confirmBulkArchive) RedesignConfirm(
        title = pluralStringResource(if (shownArchived) Res.plurals.bulk_unarchive_routines_title else Res.plurals.bulk_archive_routines_title, count, count),
        text = pluralStringResource(if (shownArchived) Res.plurals.bulk_unarchive_routines_message else Res.plurals.bulk_archive_routines_message, count, count),
        confirmLabel = stringResource(if (shownArchived) Res.string.unarchive else Res.string.archive), colors = look.solid,
        onDismiss = { confirmBulkArchive = false }
    ) {
        if (shownArchived) state.unarchiveSelectedPlans() else state.archiveSelectedPlans()
        confirmBulkArchive = false
    }
    planToDelete?.let { plan ->
        RedesignConfirm(
            stringResource(Res.string.delete_routine), stringResource(Res.string.delete_routine_message), stringResource(Res.string.delete),
            look.solid, onDismiss = { planToDelete = null }, danger = true
        ) {
            state.deletePlan(plan)
            planToDelete = null
        }
    }
    planToArchive?.let { plan ->
        RedesignConfirm(
            stringResource(if (plan.isActive) Res.string.archive_routine else Res.string.unarchive_routine),
            stringResource(if (plan.isActive) Res.string.archive_routine_message else Res.string.unarchive_routine_message),
            stringResource(if (plan.isActive) Res.string.archive else Res.string.unarchive),
            look.solid, onDismiss = { planToArchive = null }
        ) {
            state.toggleArchive(plan)
            planToArchive = null
        }
    }
    exportPrompt?.let { prompt ->
        ExportOptionsDialog(
            prompt = prompt,
            colors = look.solid,
            onConfirm = { images, maximums -> state.exportPromptedPlans(sharePlans, images, maximums) },
            onDismiss = { state.dismissExportPrompt() }
        )
    }
}

/** Where the finger that drags a row is, in the window. */
private class RowReach {
    var finger: Float? = null

    /** How much to scroll in a frame: more the further the finger is past [top] or [bottom], up to [most]. */
    fun speed(top: Float, bottom: Float, most: Float): Float {
        val at = finger ?: return 0f
        return when {
            at < top -> ((at - top) / 6f).coerceAtLeast(-most)
            at > bottom -> ((at - bottom) / 6f).coerceAtMost(most)
            else -> 0f
        }
    }
}

/** What opens and closes inside a card or the header, with the redesign's timing. */
@Composable
private fun Shown(visible: Boolean, content: @Composable () -> Unit) = AnimatedVisibility(
    visible = visible,
    enter = fadeIn(tween(RedesignMotion.OPEN)) + expandVertically(tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth)),
    exit = fadeOut(tween(RedesignMotion.CLOSE)) + shrinkVertically(tween(RedesignMotion.CLOSE, easing = RedesignMotion.Smooth))
) { content() }

/** One group of the list: its head over a card with its [rows], or one card with its covers stacked while folded. */
@Composable
private fun RoutineGroupBlock(
    section: RoutineSection,
    isFolded: Boolean,
    onFold: (Boolean) -> Unit,
    isArchived: Boolean,
    lastSessionTimes: Map<Int, Long>,
    monthNames: List<String>,
    colors: RedesignColors,
    note: Color,
    onMenu: ((RoutineGroupEntity) -> Unit)?,
    modifier: Modifier = Modifier,
    rows: @Composable () -> Unit
) {
    val group = section.group
    val count = section.plans.size
    val countText = pluralStringResource(Res.plurals.routine_group_routines, count, count)
    val subtitle = when {
        group == null -> countText
        isArchived -> routineGroupPeriod(section.plans, lastSessionTimes)
            ?.let { (start, end) -> formatMonthRange(start, end, monthNames) + " · " + countText }
            ?: countText
        else -> countText + " · " + stringResource(
            Res.string.routine_group_since, formatMonthYear(section.plans.minOf { it.plan.dataInizio }, monthNames)
        )
    }
    val title = group?.name ?: stringResource(Res.string.routine_group_none)
    val cover = if (group != null) routineGroupColors(group) else colors.quietCover()
    AnimatedContent(
        targetState = isFolded,
        transitionSpec = { fadeIn(tween(RedesignMotion.OPEN)) togetherWith fadeOut(tween(RedesignMotion.CLOSE)) },
        label = "group",
        modifier = modifier
    ) { closed ->
        if (closed) RoutineGroupFoldedCard(
            title = title, subtitle = subtitle, names = section.plans.joinToString(" · ") { it.plan.nome }, count = count, cover = cover,
            named = group != null, colors = colors, onExpand = { onFold(false) }, modifier = Modifier.pivotItem().padding(top = Redesign.Gap)
        ) else Column {
            RoutineGroupHeader(
                title = title, subtitle = subtitle, swatch = if (group != null) cover.first else null, colors = colors, note = note,
                onToggle = { onFold(true) },
                onMenu = if (group != null && onMenu != null) ({ onMenu(group) }) else null,
                modifier = Modifier.pivotItem().padding(top = 22.dp, bottom = 10.dp)
            )
            RedesignCard(colors.cardMid, Modifier.pivotItem().fillMaxWidth(), contentPadding = PaddingValues(RoutineRowInset)) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) { rows() }
            }
        }
    }
}

/** Asks what to put in the shared file besides the routine itself. */
@Composable
private fun ExportOptionsDialog(
    prompt: RoutinesState.ExportPrompt,
    colors: RedesignColors,
    onConfirm: (includeImages: Boolean, includeMaximums: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var includeImages by remember { mutableStateOf(prompt.hasImages) }
    var includeMaximums by remember { mutableStateOf(false) }
    RedesignDialog(
        title = stringResource(Res.string.share_options_title), colors = colors, onDismiss = onDismiss,
        body = {
            if (prompt.hasImages) SheetToggleRow(
                stringResource(Res.string.share_option_photos), stringResource(Res.string.share_option_photos_desc), includeImages, colors, inset = 6.dp
            ) { includeImages = it }
            if (prompt.hasMaximums) SheetToggleRow(
                stringResource(Res.string.share_option_maximums), stringResource(Res.string.share_option_maximums_desc), includeMaximums, colors, inset = 6.dp
            ) { includeMaximums = it }
        }
    ) {
        DialogButtons(stringResource(Res.string.share), colors, onDismiss = onDismiss, onConfirm = {
            onConfirm(includeImages && prompt.hasImages, includeMaximums && prompt.hasMaximums)
        })
    }
}

/** What the group menu asks to do to a whole group, confirmed by the user first. */
private enum class GroupAction(
    val title: StringResource,
    val text: StringResource,
    val label: StringResource
) {
    ARCHIVE(Res.string.routine_group_archive_confirm, Res.string.routine_group_archive_hint, Res.string.routine_group_archive),
    RESTORE(Res.string.routine_group_restore_confirm, Res.string.routine_group_restore_hint, Res.string.routine_group_restore),
    DISSOLVE(Res.string.routine_group_dissolve_confirm, Res.string.routine_group_dissolve_message, Res.string.routine_group_dissolve)
}
