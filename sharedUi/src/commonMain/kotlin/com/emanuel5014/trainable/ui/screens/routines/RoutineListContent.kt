package com.emanuel5014.trainable.ui.screens.routines

import com.emanuel5014.trainable.ui.redesign.pivotItem
import com.emanuel5014.trainable.ui.redesign.pivotBackground
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.emanuel5014.trainable.data.local.entity.RoutineGroupEntity
import com.emanuel5014.trainable.data.local.entity.WorkoutPlanEntity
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
import com.emanuel5014.trainable.sharedui.resources.nav_history
import com.emanuel5014.trainable.sharedui.resources.nav_routines
import com.emanuel5014.trainable.sharedui.resources.new_routine_action
import com.emanuel5014.trainable.sharedui.resources.no_archived
import com.emanuel5014.trainable.sharedui.resources.no_routines
import com.emanuel5014.trainable.sharedui.resources.report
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
import com.emanuel5014.trainable.ui.components.LocalHapticsSetting
import com.emanuel5014.trainable.ui.components.NavBarAction
import com.emanuel5014.trainable.ui.components.NavBarActionEffect
import com.emanuel5014.trainable.ui.components.NavBarPage
import com.emanuel5014.trainable.ui.components.livePillRoom
import com.emanuel5014.trainable.ui.components.navBarBottomClearance
import com.emanuel5014.trainable.ui.components.navBarCarriesActions
import com.emanuel5014.trainable.ui.components.quickSwipeDanger
import com.emanuel5014.trainable.ui.components.quickSwipePrimary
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
import com.emanuel5014.trainable.ui.redesign.rememberSectionLook
import com.emanuel5014.trainable.ui.screens.history.MonthCalendar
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

    // The page stays composed behind the other tabs: without this the selection would outlive it
    LaunchedEffect(isVisible) { if (!isVisible) state.clearSelection() }
    DisposableEffect(Unit) { onDispose { state.clearSelection() } }
    // The app can stay in memory for days: the week must follow the calendar, not the launch
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { state.refreshToday() }

    val haptic = LocalHapticFeedback.current
    val hapticEnabled by LocalHapticsSetting.current.collectAsState(initial = true)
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
    NavBarActionEffect(
        page = NavBarPage.Routines,
        action = if (selecting) {
            NavBarAction.Click(Icons.Rounded.Share, shareLabel) { state.shareSelectedPlans(sharePlans) }
        } else {
            NavBarAction.Click(Icons.Rounded.Add, stringResource(Res.string.new_routine_action), GuideTip.RoutinesCreate) { creating = true }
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
    val rows: @Composable (RoutineSection, Boolean) -> Unit = { section, first ->
        section.plans.forEachIndexed { index, details ->
            key(details.plan.id) {
                val plan = details.plan
                // A fast flick changes tab; the actions need a real drag and fire when the finger is lifted
                val swipeOn = !selecting && swipeActionsEnabled
                RoutineRow(
                    planWithDetails = details,
                    number = index + 1,
                    cover = when {
                        !grouped -> colors.cover(routineCoverRole(index))
                        section.group != null -> routineGroupColors(section.group)
                        else -> colors.quietCover()
                    },
                    colors = colors,
                    languageCode = languageCode,
                    isToday = !shownArchived && today != null && today in scheduledDayIndexes(plan.giorniSettimana),
                    isArchived = shownArchived,
                    isSelectionMode = selecting,
                    isSelected = plan.id in uiState.selectedPlanIds,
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
                            state.togglePlanSelection(plan.id)
                        }
                    },
                    onMoveUp = section.plans.getOrNull(index - 1)?.let { other -> { state.swapPlans(plan.id, other.plan.id) } },
                    onMoveDown = section.plans.getOrNull(index + 1)?.let { other -> { state.swapPlans(plan.id, other.plan.id) } },
                    modifier = Modifier.pivotItem().slidesToPlace(index).then(
                        // The first routine of the list stands for all of them in the guide
                        if (first && index == 0 && !shownArchived && !selecting) Modifier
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
            if (showOwnFab) ExtendedFloatingActionButton(
                onClick = { if (selecting) state.shareSelectedPlans(sharePlans) else creating = true },
                expanded = selecting || fabExpanded,
                icon = {
                    Icon(
                        if (selecting) Icons.Rounded.Share else Icons.Rounded.Add,
                        // The button never reads its own text out: the icon speaks for it
                        contentDescription = if (selecting) shareLabel else stringResource(Res.string.create_routine)
                    )
                },
                text = {
                    Text(
                        if (selecting) shareLabel else stringResource(Res.string.create_routine),
                        fontSize = 15.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.sp
                    )
                },
                containerColor = actionGlassContainer(actionGlass, colors.action),
                contentColor = colors.onAction,
                shape = if (colors.material) RoundedCornerShape(20.dp) else CircleShape,
                elevation = actionGlassElevation(actionGlass),
                modifier = Modifier
                    .padding(bottom = 80.dp + livePillRoom())
                    .guideAnchor(GuideTip.RoutinesCreate, enabled = !selecting)
                    .actionGlass(actionGlass, colors.action, cornerRadius = if (colors.material) 20.dp else null)
            )
        }
    ) { paddingValues ->
        val top = paddingValues.calculateTopPadding()
        Box(Modifier.fillMaxSize().actionGlassSource(actionGlass)) {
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
                            if (selecting) PageHeader(stringResource(Res.string.training_plans), selectedTitle, colors, bar)
                            else SectionHeader(
                                eyebrow = stringResource(Res.string.training_plans),
                                title = title,
                                next = stringResource(Res.string.nav_history),
                                onNext = onOpenHistory,
                                colors = colors,
                                bar = bar
                            )
                            Shown(!selecting) {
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
                                Shown(hasWeek && !selecting) {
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
                                Shown(!selecting) {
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
                                        onMenu = if (selecting) null else { group -> groupMenu = group },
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
                } else SectionTopBar(title = title, titleAlpha = { bar.smallTitle }, colors = colors, modifier = Modifier.padding(top = top)) {}
            }
        }
    }

    // What opens over the page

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
