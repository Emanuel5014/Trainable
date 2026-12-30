package com.emanuel5014.trainable.ui.screens.analytics

import com.emanuel5014.trainable.ui.redesign.rememberPageColumns
import com.emanuel5014.trainable.ui.redesign.InRightColumn
import com.emanuel5014.trainable.ui.redesign.InLeftColumn
import com.emanuel5014.trainable.ui.redesign.GridPage
import com.emanuel5014.trainable.ui.redesign.GridColumn
import com.emanuel5014.trainable.ui.redesign.CardGridState
import com.emanuel5014.trainable.ui.redesign.CardGrid
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.Alignment
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Column
import com.emanuel5014.trainable.ui.redesign.pagePadding
import androidx.compose.ui.graphics.Color
import com.emanuel5014.trainable.ui.redesign.pivotItem
import com.emanuel5014.trainable.ui.redesign.pivotBackground
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import com.emanuel5014.trainable.ui.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.analytics_choose_exercises
import com.emanuel5014.trainable.sharedui.resources.analytics_subtitle
import com.emanuel5014.trainable.sharedui.resources.charts_empty
import com.emanuel5014.trainable.sharedui.resources.charts_pick_exercise
import com.emanuel5014.trainable.sharedui.resources.nav_settings
import com.emanuel5014.trainable.sharedui.resources.new_chart
import com.emanuel5014.trainable.sharedui.resources.tab_analytics
import com.emanuel5014.trainable.ui.components.BottomBarManager
import com.emanuel5014.trainable.ui.components.LocalAdvancedProgramming
import com.emanuel5014.trainable.ui.components.NavBarAction
import com.emanuel5014.trainable.ui.components.NavBarActionEffect
import com.emanuel5014.trainable.ui.components.NavBarPage
import com.emanuel5014.trainable.ui.components.navBarBottomClearance
import com.emanuel5014.trainable.ui.components.rememberLazyListReorderState
import com.emanuel5014.trainable.ui.components.reorderGestures
import com.emanuel5014.trainable.ui.components.reorderableItem
import com.emanuel5014.trainable.ui.guide.GuideTip
import com.emanuel5014.trainable.ui.redesign.LocalCardGlass
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignCard
import com.emanuel5014.trainable.ui.redesign.ScreenBackgroundLayer
import com.emanuel5014.trainable.ui.redesign.SectionHeader
import com.emanuel5014.trainable.ui.redesign.SectionTopBar
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.TopBarProgress
import com.emanuel5014.trainable.ui.redesign.TopBarVeil
import com.emanuel5014.trainable.ui.redesign.rememberSectionLook
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/**
 * The Statistics page. It starts empty: the user adds the charts to follow one at a time, each with a period of its
 * own, and drags them into order.
 */
@Composable
fun AnalyticsContent(
    state: AnalyticsState,
    hapticEnabled: Boolean = true,
    onOpenSettings: () -> Unit = {},
    oneRepMaxesEntry: @Composable (Modifier) -> Unit = {}
) {
    val uiState by state.uiState.collectAsState()
    val background by state.background.collectAsState()
    val weekStart by state.weekStart.collectAsState()
    val equipment by state.equipment.collectAsState()
    val bottomClearance = navBarBottomClearance()
    val weightUnit = uiState.weightUnit

    var showGallery by rememberSaveable { mutableStateOf(false) }
    // Opened by the button over the bar, the gallery grows out of it
    var galleryFromBar by rememberSaveable { mutableStateOf(false) }
    var pickRecords by remember { mutableStateOf(false) }
    var pickChart by remember { mutableStateOf(false) }
    var logWeight by remember { mutableStateOf(false) }
    var addRoutine by remember { mutableStateOf(false) }
    var editRoutineId by remember { mutableStateOf<String?>(null) }
    val newChart = stringResource(Res.string.new_chart)
    NavBarActionEffect(
        page = NavBarPage.Analytics,
        action = NavBarAction.Click(Icons.Rounded.Add, newChart, GuideTip.AnalyticsReorder) {
            galleryFromBar = true
            showGallery = true
        }
    )

    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val reorder = rememberLazyListReorderState(
        lazyListState = listState,
        keys = { uiState.widgets.map { it.id } },
        hapticEnabled = hapticEnabled,
        onCommit = { newOrder -> state.reorderWidgets(newOrder.filterIsInstance<String>()) }
    )
    // On a wide window the charts are in two columns, in a page that is not a list: each as tall as it needs
    val columns = rememberPageColumns()
    val wide = columns != null
    val scroll = rememberScrollState()
    val grid = remember { CardGridState<String>() }
    var headHeight by remember { mutableIntStateOf(0) }
    val isDragging = reorder.isDragging || grid.isDragging
    val showOneRepMaxes = LocalAdvancedProgramming.current
    val isEmpty = uiState.widgets.isEmpty() && !uiState.showProgressCards
    val keys by rememberUpdatedState(analyticsListKeys(showOneRepMaxes, uiState.showProgressCards, uiState.widgets.map { it.id }))

    val look = rememberSectionLook(background)
    val colors = look.colors
    val density = LocalDensity.current
    val bar = remember(density, listState, wide) {
        TopBarProgress {
            if (wide) with(density) { scroll.value.toDp().value }
            else if (listState.firstVisibleItemIndex > 0) 1000f else with(density) { listState.firstVisibleItemScrollOffset.toDp().value }
        }
    }
    // A part scrolled to stops under the top bar rather than behind it: the list's own top padding sees to that
    val scrollTo: suspend (String) -> Unit = { key ->
        if (wide) {
            // A chart just added has no place yet
            repeat(2) { withFrameNanos { } }
            scroll.animateScrollTo(grid.topOf(key)?.let { headHeight + it } ?: 0)
        } else keys.indexOf(key).takeIf { it >= 0 }?.let { listState.animateScrollToItem(it) }
    }

    // Widget count when an add was requested; the list scrolls to the newest widget only if it grew
    var sizeAtAdd by remember { mutableStateOf<Int?>(null) }
    var scrollToRecords by remember { mutableStateOf(false) }
    LaunchedEffect(uiState.widgets.size, uiState.showProgressCards) {
        val target = when {
            scrollToRecords && uiState.showProgressCards -> KEY_PROGRESS_CARDS
            shouldScrollToNewWidget(sizeAtAdd, uiState.widgets.size) -> uiState.widgets.lastOrNull()?.id
            else -> null
        }
        // Any change of the list ends a pending add, also one that added nothing
        if (sizeAtAdd != uiState.widgets.size) sizeAtAdd = null
        scrollToRecords = false
        if (target != null) scrollTo(target)
    }

    // Hide the navbar and lock the tab pager while a chart is being dragged
    DisposableEffect(isDragging) {
        if (isDragging) {
            BottomBarManager.isVisibleOverride = false
            BottomBarManager.swipeLocked = true
        }
        onDispose {
            BottomBarManager.isVisibleOverride = true
            BottomBarManager.swipeLocked = false
        }
    }
    LaunchedEffect(reorder.isDragging) { if (reorder.isDragging) reorder.driveWhileDragging() }

    val title = stringResource(Res.string.tab_analytics)
    val side = Modifier.padding(horizontal = Redesign.Margin)

    // The parts of the page, the same in one column and in two
    val header: @Composable () -> Unit = {
        SectionHeader(
            eyebrow = stringResource(Res.string.analytics_subtitle),
            title = title,
            next = stringResource(Res.string.nav_settings),
            onNext = onOpenSettings,
            colors = colors,
            bar = bar,
            modifier = side.padding(bottom = 16.dp)
        )
    }
    val empty: @Composable () -> Unit = {
        // Nothing while the saved charts are still being read
        if (!uiState.isLoading) RedesignCard(body = colors.cardMid, modifier = Modifier.pivotItem().then(side).fillMaxWidth()) {
            CardNote(stringResource(Res.string.charts_empty), colors)
            SheetButton(newChart, look.solid, Modifier.fillMaxWidth(), icon = Icons.Rounded.Add) {
                galleryFromBar = false
                showGallery = true
            }
        }
    }
    val records: @Composable (place: Modifier, room: Modifier) -> Unit = { place, room ->
        RecordsSection(
            exercises = uiState.personalBests.filter { it.exerciseId in uiState.selectedExerciseIds },
            weightUnit = weightUnit,
            colors = colors,
            onEdit = { pickRecords = true },
            onRemove = state::toggleProgressCards,
            modifier = place.pivotItem().then(room)
        )
    }
    val chart: @Composable (AnalyticsWidget, Boolean) -> Unit = { widget, held ->
        val remove = { state.removeWidget(widget.id) }
        when (widget) {
            is AnalyticsWidget.BodyWeight ->
                BodyWeightCard(widget, weightUnit, colors, held, { logWeight = true }, remove, state::updateBodyWeightChart)
            is AnalyticsWidget.Calendar -> CalendarCard(widget.workoutDates, weekStart, colors, held, remove)
            is AnalyticsWidget.Exercise -> ExerciseChartCard(
                widget = widget, weightUnit = weightUnit,
                equipmentOptions = remember(equipment, widget.exerciseId) { equipment.filter { it.exerciseId == widget.exerciseId } },
                colors = colors, held = held, onRemove = remove,
                onPeriodChange = { state.updateExerciseChart(widget.id, it) },
                onEquipmentChange = { state.updateExerciseChartEquipment(widget.id, it) }
            )
            is AnalyticsWidget.Volume -> VolumeChartCard(
                widget, weightUnit, colors, held, onEdit = { editRoutineId = widget.id }, onRemove = remove,
                onPeriodChange = { state.updateVolumeChart(widget.id, widget.planId, it) }
            )
            is AnalyticsWidget.CategoryVolume -> MusclesChartCard(widget, colors, held, remove, state::updateCategoryVolumeChart)
            is AnalyticsWidget.TimePeriodComparison ->
                ComparisonCard(widget, weightUnit, colors, held, remove, state::updateTimePeriodComparison)
        }
    }

    Scaffold(containerColor = Color.Transparent) { paddingValues ->
        val top = paddingValues.calculateTopPadding()
        Box(Modifier.fillMaxSize()) {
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
                if (columns != null) {
                    var area by remember { mutableStateOf<LayoutCoordinates?>(null) }
                    val bottom = paddingValues.calculateBottomPadding() + bottomClearance
                    Column(
                        Modifier.fillMaxSize().onGloballyPositioned { area = it }.verticalScroll(scroll, enabled = !grid.isDragging)
                            .padding(top = top + Redesign.TopBarHeight + 12.dp, bottom = bottom)
                    ) {
                        Box(Modifier.fillMaxWidth().onSizeChanged { headHeight = it.height }, contentAlignment = Alignment.BottomStart) {
                            InLeftColumn(columns) { header() }
                            if (showOneRepMaxes) InRightColumn(columns) { oneRepMaxesEntry(Modifier.pivotItem().then(side).padding(bottom = 16.dp)) }
                        }
                        if (isEmpty) InLeftColumn(columns) { empty() }
                        else {
                            val direction = LocalLayoutDirection.current
                            val byId = uiState.widgets.associateBy { it.id }
                            CardGrid(
                                cards = uiState.widgets.map { it.id },
                                onMove = state::reorderWidgets,
                                state = grid,
                                gap = Redesign.Gap,
                                hapticEnabled = hapticEnabled,
                                page = remember(scroll, top) { GridPage(scroll, top = top + Redesign.TopBarHeight + 72.dp, bottom = 72.dp) { area } },
                                columns = { width ->
                                    listOf(columns.left, columns.right).map { column ->
                                        val left = (column.calculateLeftPadding(direction) + Redesign.Margin).roundToPx()
                                        val right = (column.calculateRightPadding(direction) + Redesign.Margin).roundToPx()
                                        GridColumn(left, (width - left - right).coerceAtLeast(0))
                                    }
                                },
                                // Its row runs to the edges of the column, over the margins
                                first = if (uiState.showProgressCards) ({ records(Modifier.overMargins(), Modifier) }) else null
                            ) { id, place ->
                                Box(place.pivotItem()) { byId[id]?.let { chart(it, grid.drag.held == id) } }
                            }
                        }
                    }
                }
                // Items below are emitted in exactly analyticsListKeys(...) order (scroll-to relies on it)
                else LazyColumn(
                    state = listState,
                    userScrollEnabled = !reorder.isDragging,
                    modifier = Modifier.fillMaxSize().reorderGestures(reorder),
                    contentPadding = pagePadding(
                        margin = 0.dp,
                        top = top + Redesign.TopBarHeight + 12.dp,
                        bottom = paddingValues.calculateBottomPadding() + bottomClearance
                    )
                ) {
                    item(key = KEY_HEADER) {
                        header()
                    }
                    // The charts keep half of the gap above themselves
                    if (showOneRepMaxes) item(key = KEY_ONE_REP_MAXES) { oneRepMaxesEntry(Modifier.pivotItem().then(side).padding(bottom = if (isEmpty) 16.dp else 8.dp)) }
                    if (isEmpty) item(key = KEY_EMPTY) {
                        empty()
                    }
                    if (uiState.showProgressCards) item(key = KEY_PROGRESS_CARDS) {
                        records(Modifier, Modifier.padding(top = 4.dp, bottom = 8.dp))
                    }
                    items(reorder.ordered(uiState.widgets) { it.id }, key = { it.id }) { widget ->
                        val held = reorder.isDragged(widget.id) || reorder.isSettling(widget.id)
                        Box(
                            Modifier.pivotItem().then(reorderableItem(
                                state = reorder, key = widget.id, shape = RoundedCornerShape(Redesign.CardRadius),
                                ghostInsetX = Redesign.Margin, ghostInsetY = 8.dp
                            ).then(side).padding(vertical = 8.dp))
                        ) {
                            chart(widget, held)
                        }
                    }
                }

                TopBarVeil(top, { bar.veil }, colors)
                InLeftColumn(columns) { SectionTopBar(title, { bar.smallTitle }, colors, Modifier.padding(top = top)) {} }
            }
        }
    }

    if (showGallery) ChartGallerySheet(
        entries = galleryEntries(uiState.widgets, uiState.showProgressCards),
        colors = look.solid,
        fromButton = galleryFromBar,
        onPick = { type ->
            sizeAtAdd = uiState.widgets.size
            when (type) {
                GalleryWidget.Calendar -> state.addCalendarChart()
                GalleryWidget.BodyWeight -> state.addBodyWeightChart()
                GalleryWidget.ProgressCards -> {
                    scrollToRecords = true
                    state.toggleProgressCards()
                }
                GalleryWidget.PeriodComparison -> state.addTimePeriodComparison(AnalyticsTimeRange.OneMonth)
                GalleryWidget.CategoryVolume -> state.addCategoryVolumeChart(AnalyticsTimeRange.OneWeek)
                GalleryWidget.Volume -> addRoutine = true
                GalleryWidget.ExerciseChart -> pickChart = true
            }
        },
        onShowPresent = { key -> scope.launch { scrollTo(key) } },
        onDismiss = { showGallery = false }
    )
    if (pickChart) {
        val charts = uiState.widgets.filterIsInstance<AnalyticsWidget.Exercise>()
        ChartExercisesSheet(
            title = stringResource(Res.string.charts_pick_exercise),
            exercises = uiState.personalBests,
            selectedIds = charts.mapTo(HashSet()) { it.exerciseId },
            colors = look.solid,
            onPick = { id ->
                // An exercise has one chart: picking it again goes to it
                val present = charts.firstOrNull { it.exerciseId == id }
                if (present != null) scope.launch { scrollTo(present.id) }
                else {
                    sizeAtAdd = uiState.widgets.size
                    state.addExerciseChart(id)
                }
            },
            onDismiss = { pickChart = false }
        )
    }
    if (pickRecords) ChartExercisesSheet(
        title = stringResource(Res.string.analytics_choose_exercises),
        exercises = uiState.personalBests,
        selectedIds = uiState.selectedExerciseIds,
        colors = look.solid,
        onPick = state::toggleExerciseSelection,
        onClear = state::clearExerciseSelection,
        onDismiss = { pickRecords = false }
    )
    if (logWeight) {
        val log by state.weightLog.collectAsState()
        BodyWeightSheet(
            input = uiState.bodyWeightInput, log = log, weightUnit = weightUnit, colors = look.solid,
            onInputChange = state::onBodyWeightInputChanged, onSave = state::submitWeight, onDelete = state::deleteWeightLog,
            onDismiss = { logWeight = false }
        )
    }
    if (addRoutine) RoutineChartSheet(
        plans = uiState.allPlans,
        planId = (uiState.allPlans.find { it.nome == uiState.activePlanName } ?: uiState.allPlans.firstOrNull())?.id ?: -1,
        period = AnalyticsTimeRange.OneMonth,
        isNew = true,
        colors = look.solid,
        onDismiss = { addRoutine = false },
        onConfirm = { plan, range ->
            sizeAtAdd = uiState.widgets.size
            state.addVolumeChart(plan, range)
        }
    )
    (uiState.widgets.firstOrNull { it.id == editRoutineId } as? AnalyticsWidget.Volume)?.let { widget ->
        RoutineChartSheet(
            plans = uiState.allPlans, planId = widget.planId, period = widget.timeRange, isNew = false, colors = look.solid,
            onDismiss = { editRoutineId = null },
            onConfirm = { plan, range -> state.updateVolumeChart(widget.id, plan, range) }
        )
    }
}

/** As wide as the column with its margins, where the column keeps them for what is in it. */
private fun Modifier.overMargins(): Modifier = layout { measurable, constraints ->
    val margin = Redesign.Margin.roundToPx()
    val wide = measurable.measure(constraints.copy(minWidth = constraints.maxWidth + 2 * margin, maxWidth = constraints.maxWidth + 2 * margin))
    layout(constraints.maxWidth, wide.height) { wide.place(-margin, 0) }
}
