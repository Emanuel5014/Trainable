package com.emanuel5014.trainable.ui.screens.analytics

import androidx.compose.ui.graphics.Color
import com.emanuel5014.trainable.ui.redesign.pivotItem
import com.emanuel5014.trainable.ui.redesign.pivotBackground
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.analytics_choose_exercises
import com.emanuel5014.trainable.sharedui.resources.analytics_subtitle
import com.emanuel5014.trainable.sharedui.resources.charts_empty
import com.emanuel5014.trainable.sharedui.resources.charts_pick_exercise
import com.emanuel5014.trainable.sharedui.resources.charts_yours
import com.emanuel5014.trainable.sharedui.resources.nav_settings
import com.emanuel5014.trainable.sharedui.resources.new_chart
import com.emanuel5014.trainable.sharedui.resources.tab_analytics
import com.emanuel5014.trainable.ui.components.BottomBarManager
import com.emanuel5014.trainable.ui.components.LocalAdvancedProgramming
import com.emanuel5014.trainable.ui.components.NavBarAction
import com.emanuel5014.trainable.ui.components.NavBarActionEffect
import com.emanuel5014.trainable.ui.components.NavBarPage
import com.emanuel5014.trainable.ui.components.navBarBottomClearance
import com.emanuel5014.trainable.ui.components.navBarCarriesActions
import com.emanuel5014.trainable.ui.components.rememberLazyListReorderState
import com.emanuel5014.trainable.ui.components.reorderGestures
import com.emanuel5014.trainable.ui.components.reorderableItem
import com.emanuel5014.trainable.ui.guide.GuideTip
import com.emanuel5014.trainable.ui.guide.guideAnchor
import com.emanuel5014.trainable.ui.redesign.LocalCardGlass
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignCard
import com.emanuel5014.trainable.ui.redesign.RedesignSwitch
import com.emanuel5014.trainable.ui.redesign.ScreenBackgroundLayer
import com.emanuel5014.trainable.ui.redesign.SectionHeader
import com.emanuel5014.trainable.ui.redesign.SectionTopBar
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.TopBarProgress
import com.emanuel5014.trainable.ui.redesign.TopBarVeil
import com.emanuel5014.trainable.ui.redesign.TopCircleButton
import com.emanuel5014.trainable.ui.redesign.rememberSectionLook
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/**
 * The Statistics page. On top what the app reads out of the workouts, over one period chosen for all of it: the
 * strength in an exercise, the sets per muscle, how the exercises are going. Under it the charts the user adds, each
 * with a period of its own, in the order they are dragged to.
 */
@Composable
fun AnalyticsContent(
    state: AnalyticsState,
    hapticEnabled: Boolean = true,
    onOpenSettings: () -> Unit = {},
    oneRepMaxesEntry: @Composable (Modifier) -> Unit = {}
) {
    val uiState by state.uiState.collectAsState()
    val overview by state.overview.collectAsState()
    val statWidgets by state.statWidgets.collectAsState()
    val background by state.background.collectAsState()
    val weekStart by state.weekStart.collectAsState()
    val equipment by state.equipment.collectAsState()
    val bottomClearance = navBarBottomClearance()
    val weightUnit = uiState.weightUnit

    var showGallery by rememberSaveable { mutableStateOf(false) }
    var pickStrength by remember { mutableStateOf(false) }
    var pickRecords by remember { mutableStateOf(false) }
    var pickChart by remember { mutableStateOf(false) }
    var logWeight by remember { mutableStateOf(false) }
    var addRoutine by remember { mutableStateOf(false) }
    var editRoutineId by remember { mutableStateOf<String?>(null) }
    val newChart = stringResource(Res.string.new_chart)
    NavBarActionEffect(
        page = NavBarPage.Analytics,
        action = NavBarAction.Click(Icons.Rounded.Add, newChart, GuideTip.AnalyticsReorder) { showGallery = true }
    )

    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val reorder = rememberLazyListReorderState(
        lazyListState = listState,
        keys = { uiState.widgets.map { it.id } },
        hapticEnabled = hapticEnabled,
        onCommit = { newOrder -> state.reorderWidgets(newOrder.filterIsInstance<String>()) }
    )
    val parts = AnalyticsParts(
        muscles = overview.muscles.isNotEmpty(),
        trends = overview.trends.any { it.points.size >= 2 },
        oneRepMaxes = LocalAdvancedProgramming.current,
        stats = statWidgets.widgets.isNotEmpty(),
        progressCards = uiState.showProgressCards
    )
    val keys by rememberUpdatedState(analyticsListKeys(parts, uiState.widgets.map { it.id }))

    val look = rememberSectionLook(background)
    val colors = look.colors
    val density = LocalDensity.current
    val bar = remember(density, listState) {
        TopBarProgress {
            if (listState.firstVisibleItemIndex > 0) 1000f else with(density) { listState.firstVisibleItemScrollOffset.toDp().value }
        }
    }
    // A part scrolled to stops under the top bar rather than behind it: the list's own top padding sees to that
    val scrollTo: suspend (String) -> Unit = { key -> keys.indexOf(key).takeIf { it >= 0 }?.let { listState.animateScrollToItem(it) } }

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
    DisposableEffect(reorder.isDragging) {
        if (reorder.isDragging) {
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
    val strengthId = overview.strengthExerciseId
    val strengthName = remember(strengthId, overview.trends, uiState.personalBests) {
        overview.strength?.name ?: uiState.personalBests.firstOrNull { it.exerciseId == strengthId }?.exerciseName
    }
    val side = Modifier.padding(horizontal = Redesign.Margin)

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
                // Items below are emitted in exactly analyticsListKeys(...) order (scroll-to relies on it)
                LazyColumn(
                    state = listState,
                    userScrollEnabled = !reorder.isDragging,
                    modifier = Modifier.fillMaxSize().reorderGestures(reorder),
                    contentPadding = PaddingValues(
                        top = top + Redesign.TopBarHeight + 12.dp,
                        bottom = paddingValues.calculateBottomPadding() + bottomClearance
                    )
                ) {
                    item(key = KEY_HEADER) {
                        Column(side.padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                            SectionHeader(
                                eyebrow = stringResource(Res.string.analytics_subtitle),
                                title = title,
                                next = stringResource(Res.string.nav_settings),
                                onNext = onOpenSettings,
                                colors = colors,
                                bar = bar
                            )
                            RedesignSwitch(
                                options = OverviewPeriod.entries.map { it to stringResource(it.label) },
                                selected = overview.period,
                                onSelect = state::selectOverviewPeriod,
                                colors = colors,
                                modifier = Modifier.pivotItem(),
                                onPage = true
                            )
                        }
                    }
                    item(key = KEY_STRENGTH) {
                        StrengthCard(overview, strengthName, weightUnit, colors, { pickStrength = true }, Modifier.pivotItem().then(side).fillMaxWidth().padding(bottom = 16.dp))
                    }
                    if (parts.muscles) item(key = KEY_MUSCLES) {
                        MusclesCard(overview.muscles, colors, Modifier.pivotItem().then(side).fillMaxWidth().padding(bottom = 16.dp))
                    }
                    if (parts.trends) item(key = KEY_TRENDS) {
                        TrendsSection(
                            ui = overview, weightUnit = weightUnit, colors = colors, note = look.note,
                            onSelect = { id ->
                                state.selectOverviewExercise(id)
                                scope.launch { scrollTo(KEY_HEADER) }
                            },
                            modifier = Modifier.pivotItem().then(side).padding(top = 12.dp, bottom = 16.dp)
                        )
                    }
                    if (parts.oneRepMaxes) item(key = KEY_ONE_REP_MAXES) { oneRepMaxesEntry(Modifier.pivotItem().then(side).padding(bottom = 16.dp)) }
                    // The statistics widgets that are not on the Dashboard live here
                    if (parts.stats) item(key = KEY_STATS) {
                        StatWidgetsSection(statWidgets, colors, state::moveWidgetToHome, Modifier.pivotItem().then(side).padding(top = 12.dp, bottom = 16.dp))
                    }
                    item(key = KEY_CHARTS) {
                        Column(Modifier.pivotItem().then(side).padding(top = 12.dp, bottom = 4.dp)) {
                            PartTitle(stringResource(Res.string.charts_yours), null, colors, look.note)
                            if (!uiState.isLoading && uiState.widgets.isEmpty() && !uiState.showProgressCards) RedesignCard(
                                body = colors.cardMid, modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
                            ) {
                                CardNote(stringResource(Res.string.charts_empty), colors)
                                SheetButton(newChart, look.solid, Modifier.fillMaxWidth(), icon = Icons.Rounded.Add) { showGallery = true }
                            }
                        }
                    }
                    if (parts.progressCards) item(key = KEY_PROGRESS_CARDS) {
                        RecordsSection(
                            exercises = uiState.personalBests.filter { it.exerciseId in uiState.selectedExerciseIds },
                            weightUnit = weightUnit,
                            colors = colors,
                            onEdit = { pickRecords = true },
                            onRemove = state::toggleProgressCards,
                            modifier = Modifier.pivotItem().padding(top = 4.dp, bottom = 8.dp)
                        )
                    }
                    items(reorder.ordered(uiState.widgets) { it.id }, key = { it.id }) { widget ->
                        val held = reorder.isDragged(widget.id) || reorder.isSettling(widget.id)
                        val remove = { state.removeWidget(widget.id) }
                        Box(
                            Modifier.pivotItem().then(reorderableItem(
                                state = reorder, key = widget.id, shape = RoundedCornerShape(Redesign.CardRadius),
                                ghostInsetX = Redesign.Margin, ghostInsetY = 8.dp
                            ).then(side).padding(vertical = 8.dp))
                        ) {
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
                    }
                }

                TopBarVeil(top, { bar.veil }, colors)
                SectionTopBar(title, { bar.smallTitle }, colors, Modifier.padding(top = top)) {
                    // The navbar's own button does this, unless the bar has none
                    if (!navBarCarriesActions()) Row(Modifier.align(Alignment.CenterEnd)) {
                        TopCircleButton(
                            Icons.Rounded.Add, newChart, colors, Modifier.guideAnchor(GuideTip.AnalyticsReorder), section = true
                        ) { showGallery = true }
                    }
                }
            }
        }
    }

    if (showGallery) ChartGallerySheet(
        entries = galleryEntries(uiState.widgets, uiState.showProgressCards),
        colors = look.solid,
        onPick = { type ->
            showGallery = false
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
        onShowPresent = { key ->
            showGallery = false
            scope.launch { scrollTo(key) }
        },
        onDismiss = { showGallery = false }
    )
    if (pickStrength) ChartExercisesSheet(
        title = stringResource(Res.string.charts_pick_exercise),
        exercises = uiState.personalBests,
        selectedIds = setOfNotNull(strengthId),
        colors = look.solid,
        onPick = state::selectOverviewExercise,
        onDismiss = { pickStrength = false }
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
