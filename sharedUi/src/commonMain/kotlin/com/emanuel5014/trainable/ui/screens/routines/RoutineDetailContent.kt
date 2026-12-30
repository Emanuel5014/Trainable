@file:OptIn(kotlin.uuid.ExperimentalUuidApi::class)

package com.emanuel5014.trainable.ui.screens.routines

import com.emanuel5014.trainable.ui.components.besideBarBottom
import dev.chrisbanes.haze.HazeState
import com.emanuel5014.trainable.ui.redesign.pivotItem
import com.emanuel5014.trainable.ui.redesign.PageColumns
import com.emanuel5014.trainable.ui.redesign.LocalPivotPage
import com.emanuel5014.trainable.ui.redesign.InRightColumn
import com.emanuel5014.trainable.ui.glass.CardGlassSource
import com.emanuel5014.trainable.ui.components.FloatingButtonRoom
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.WindowInsetsSides
import com.emanuel5014.trainable.ui.redesign.pagePadding
import com.emanuel5014.trainable.ui.components.scaffoldButtonBottom
import com.emanuel5014.trainable.ui.components.floatingButtonBottom
import dev.chrisbanes.haze.rememberHazeState
import dev.chrisbanes.haze.hazeSource
import com.emanuel5014.trainable.ui.redesign.FrostedPageButton
import com.emanuel5014.trainable.ui.redesign.PageButton
import androidx.compose.foundation.layout.Column
import com.emanuel5014.trainable.ui.redesign.redesignButton
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import com.emanuel5014.trainable.ui.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.data.local.relation.PlanExerciseWithDetails
import com.emanuel5014.trainable.data.local.relation.SessionWithPlanName
import com.emanuel5014.trainable.domain.exercise.ExerciseTypeMemory
import com.emanuel5014.trainable.domain.prescription.ResolvedPrescription
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.advanced_needs_block
import com.emanuel5014.trainable.sharedui.resources.ai_scan_empty_state_add_manual
import com.emanuel5014.trainable.sharedui.resources.ai_scan_empty_state_desc
import com.emanuel5014.trainable.sharedui.resources.ai_scan_empty_state_scan_button
import com.emanuel5014.trainable.sharedui.resources.ai_scan_empty_state_title
import com.emanuel5014.trainable.sharedui.resources.cancel
import com.emanuel5014.trainable.sharedui.resources.delete
import com.emanuel5014.trainable.sharedui.resources.delete_week_message
import com.emanuel5014.trainable.sharedui.resources.delete_week_title
import com.emanuel5014.trainable.sharedui.resources.edit_routine
import com.emanuel5014.trainable.sharedui.resources.exercise_add
import com.emanuel5014.trainable.sharedui.resources.existing_workout_message
import com.emanuel5014.trainable.sharedui.resources.no_exercises_in_routine
import com.emanuel5014.trainable.sharedui.resources.reset
import com.emanuel5014.trainable.sharedui.resources.reset_routine_content
import com.emanuel5014.trainable.sharedui.resources.reset_routine_content_message
import com.emanuel5014.trainable.sharedui.resources.resume_workout
import com.emanuel5014.trainable.sharedui.resources.routine_created
import com.emanuel5014.trainable.sharedui.resources.routine_details
import com.emanuel5014.trainable.sharedui.resources.routine_exercise_remove_message
import com.emanuel5014.trainable.sharedui.resources.routine_exercise_remove_title
import com.emanuel5014.trainable.sharedui.resources.routine_exercises_count
import com.emanuel5014.trainable.sharedui.resources.routine_exercises_section
import com.emanuel5014.trainable.sharedui.resources.routine_sets_count
import com.emanuel5014.trainable.sharedui.resources.start
import com.emanuel5014.trainable.sharedui.resources.tap_plus_to_add
import com.emanuel5014.trainable.sharedui.resources.week_short
import com.emanuel5014.trainable.ui.components.ExercisePickerBottomSheet
import com.emanuel5014.trainable.ui.components.GymLoadingIndicator
import com.emanuel5014.trainable.ui.components.LocalAdvancedProgramming
import com.emanuel5014.trainable.ui.components.LocalRoutineImagePicker
import com.emanuel5014.trainable.ui.components.LocalShowMessage
import com.emanuel5014.trainable.ui.components.RestoreExerciseDialog
import com.emanuel5014.trainable.ui.components.rememberPrescriptionLabels
import com.emanuel5014.trainable.ui.glass.actionGlass
import com.emanuel5014.trainable.ui.glass.actionGlassSource
import com.emanuel5014.trainable.ui.glass.rememberActionGlassSource
import com.emanuel5014.trainable.ui.guide.GuideTip
import com.emanuel5014.trainable.ui.guide.guideAnchor
import com.emanuel5014.trainable.ui.redesign.LocalCardGlass
import com.emanuel5014.trainable.ui.redesign.PageEmpty
import com.emanuel5014.trainable.ui.redesign.PageHeader
import com.emanuel5014.trainable.ui.redesign.PageTopBar
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignCard
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignConfirm
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.arrives
import com.emanuel5014.trainable.ui.redesign.rememberButtonsEntrance
import com.emanuel5014.trainable.ui.redesign.RedesignSnackbarHost
import com.emanuel5014.trainable.ui.redesign.RedesignText
import com.emanuel5014.trainable.ui.redesign.ScreenBackgroundLayer
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.TopAction
import com.emanuel5014.trainable.ui.redesign.TopActions
import com.emanuel5014.trainable.ui.redesign.TopBarProgress
import com.emanuel5014.trainable.ui.redesign.TopBarVeil
import com.emanuel5014.trainable.ui.redesign.redesignSurface
import com.emanuel5014.trainable.ui.redesign.rememberSectionLook
import com.emanuel5014.trainable.ui.redesign.sheet
import com.emanuel5014.trainable.ui.screens.history.displayText
import com.emanuel5014.trainable.ui.screens.history.title
import kotlin.uuid.Uuid
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** The routine beside the list of them, in the right column of a wide window: what it takes from the page it is in. */
class RoutinePane(internal val columns: PageColumns, internal val cardGlass: CardGlassSource?, internal val behind: HazeState)

/** One routine: what it is, the week it is on, and its exercises in the order they are done. */
@Composable
fun RoutineDetailContent(
    state: RoutineDetailState,
    languageCode: String,
    scan: RoutineScanUi,
    onNavigateBack: () -> Unit,
    /** Routine, workout to resume, week of a multi-week routine to train (null = its current week). */
    onStartWorkout: (Int, Int?, Int?) -> Unit,
    /** Beside the list instead of on a page of its own: without its background and the way back. */
    pane: RoutinePane? = null
) {
    val uiState by state.uiState.collectAsState()
    val details = uiState.planDetails
    val plan = details?.plan
    val themeMode by state.themeMode.collectAsState()
    val isDark = when (themeMode) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }
    val showMessage = LocalShowMessage.current
    val needsBlock = stringResource(Res.string.advanced_needs_block)

    val advancedOn = LocalAdvancedProgramming.current
    val weightUnit by state.weightUnit.collectAsState()
    val startingWeights by state.startingWeightEnabled.collectAsState()
    val oneRepMaxes by state.oneRepMaxes.collectAsState()
    val rememberedTypes by state.exerciseTypes.collectAsState()
    val headerExpanded = state.headerExpanded.collectAsState().value
    val labels = rememberPrescriptionLabels(weightUnit)

    val weeksCount = plan?.weeksCount ?: 1
    val currentWeek = plan?.currentWeek ?: 1
    var viewWeek by remember { mutableIntStateOf(1) }
    LaunchedEffect(plan?.id, currentWeek) { viewWeek = currentWeek }
    LaunchedEffect(weeksCount) { if (viewWeek > weeksCount) viewWeek = weeksCount }
    // Start trains the week on screen: null while it is the current one, so the workout takes the current week as before
    val startWeek = viewWeek.takeIf { advancedOn && weeksCount > 1 && it != currentWeek }

    val order = rememberExerciseOrder(details?.exercises)
    val exercises = order.items

    // What is open over the page
    var editingRoutine by remember { mutableStateOf(false) }
    var resetting by remember { mutableStateOf(false) }
    var weekToDelete by remember { mutableStateOf<Int?>(null) }
    var sessionToResume by remember { mutableStateOf<SessionWithPlanName?>(null) }
    var deletedTapped by remember { mutableStateOf<PlanExerciseWithDetails?>(null) }
    var form by remember { mutableStateOf<RoutineExerciseForm?>(null) }
    var exerciseSheet by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf(false) }

    fun addExercise() {
        form = RoutineExerciseForm(null, advancedOn, weeksCount, viewWeek, exercises.lastOrNull()?.planExercise?.recuperoTarget)
        picking = true
    }

    fun editExercise(item: PlanExerciseWithDetails) {
        form = RoutineExerciseForm(item, advancedOn, weeksCount, viewWeek, null)
        exerciseSheet = true
    }

    fun start() {
        val id = plan?.id ?: return
        val open = uiState.unfinishedSessions.find { it.session.planId == id }
        if (open != null) sessionToResume = open else onStartWorkout(id, null, startWeek)
    }

    // A routine just made from a workout can be taken back from here, once
    val created = remember { SnackbarHostState() }
    val createdText = stringResource(Res.string.routine_created)
    val undoText = stringResource(Res.string.cancel)
    LaunchedEffect(state) {
        // Collected, not keyed on the value: taking it back must not cancel the snackbar on screen
        RoutineFromWorkoutRequests.created.collect { made ->
            val result = made?.takeIf { state.wasCreatedBy(it) } ?: return@collect
            RoutineFromWorkoutRequests.consumeCreated()
            if (created.showSnackbar(createdText, actionLabel = undoText, duration = SnackbarDuration.Long) == SnackbarResult.ActionPerformed) {
                state.undoRoutineFromWorkout(result)
                onNavigateBack()
            }
        }
    }

    val background by state.background.collectAsState()
    val look = rememberSectionLook(background)
    val colors = look.colors
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val bar = remember(density, listState) {
        TopBarProgress {
            if (listState.firstVisibleItemIndex > 0) 1000f else with(density) { listState.firstVisibleItemScrollOffset.toDp().value }
        }
    }
    // The Start button shrinks to its icon once the list is scrolled away from the top
    val startExpanded by remember { derivedStateOf { !listState.canScrollBackward } }
    val actionGlass = rememberActionGlassSource()
    val ownBehind = rememberHazeState()
    val behind = pane?.behind ?: ownBehind
    val cardGlass = if (pane != null) pane.cardGlass else look.cardGlass
    val entrance = rememberButtonsEntrance(exercises.isNotEmpty())
    val page: @Composable () -> Unit = { Scaffold(
        // Recorded only for the blur of a running scan
        modifier = Modifier.fillMaxSize(),
        containerColor = if (pane != null) Color.Transparent else colors.page,
        // The column already keeps clear of what the system takes at the sides
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets.let { if (pane != null) it.only(WindowInsetsSides.Vertical) else it },
        snackbarHost = { RedesignSnackbarHost(created, look.solid) },
        floatingActionButton = {
            if (exercises.isNotEmpty()) PageButtons(besides = pane != null) {
                FrostedPageButton(
                    Icons.Rounded.Add, stringResource(Res.string.exercise_add), colors, behind, onClick = ::addExercise,
                    modifier = Modifier.arrives(entrance, after = 90), glass = actionGlass
                )
                // Another week shown than the current one: the button says which week it starts
                val label = stringResource(Res.string.start)
                PageButton(
                    Icons.Rounded.PlayArrow, startWeek?.let { "$label · ${stringResource(Res.string.week_short, it)}" } ?: label,
                    // It comes in as a circle and opens on its words, as the button of the bar does
                    expanded = startExpanded && entrance.opened,
                    colors = colors, onClick = ::start, glass = actionGlass,
                    modifier = Modifier.arrives(entrance).guideAnchor(GuideTip.DetailStart)
                )
            }
        }
    ) { paddingValues ->
        val top = paddingValues.calculateTopPadding()
        Box(Modifier.fillMaxSize().hazeSource(behind).actionGlassSource(actionGlass)) {
            if (pane == null) ScreenBackgroundLayer(
                background = look.background,
                colors = colors,
                photo = look.photo,
                modifier = Modifier.fillMaxSize().let { base -> look.cardGlass?.record(base) ?: base }
            )
            CompositionLocalProvider(
                LocalCardGlass provides cardGlass,
                LocalTextStyle provides LocalTextStyle.current.copy(letterSpacing = 0.sp)
            ) {
                // Drawn once the open or closed top is known, or it would close in front of whoever left it closed
                if (details == null || headerExpanded == null) Box(Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
                    if (uiState.isLoading) GymLoadingIndicator()
                    else Text(uiState.error.orEmpty(), fontSize = 15.sp, color = colors.onVariant, textAlign = TextAlign.Center)
                } else LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = pagePadding(
                        margin = 0.dp,
                        top = top + Redesign.TopBarHeight + 12.dp,
                        // The last exercise can be read over the two buttons
                        bottom = when {
                            exercises.isEmpty() -> paddingValues.calculateBottomPadding() + 100.dp
                            pane != null -> besideBarBottom() + FloatingButtonRoom
                            else -> floatingButtonBottom() + 152.dp
                        }
                    )
                ) {
                    // The photos run to the edges of the screen: every part keeps its own margin
                    val margin = Modifier.padding(horizontal = Redesign.Margin)
                    item(key = "header") {
                        PageHeader(stringResource(Res.string.routine_details), details.plan.nome, colors, bar, margin)
                    }
                    if (scan.showDraftBanner) item(key = "draft") { scan.DraftBanner(margin.padding(top = Redesign.Gap)) }
                    item(key = "photos") {
                        AnimatedVisibility(
                            visible = headerExpanded,
                            enter = fadeIn(tween(RedesignMotion.OPEN)) + expandVertically(tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth)),
                            exit = fadeOut(tween(RedesignMotion.CLOSE)) + shrinkVertically(tween(RedesignMotion.CLOSE, easing = RedesignMotion.Smooth))
                        ) {
                            LocalRoutineImagePicker.current(
                                details.images, { uri -> state.addPlanImage(uri) }, { image -> state.removePlanImage(image) },
                                Modifier.padding(top = Redesign.Gap)
                            )
                        }
                    }
                    item(key = "overview") {
                        RoutineOverviewCard(
                            plan = details.plan,
                            muscles = exercises.map { it.exercise.categoria }.distinct().filter { it.isNotBlank() }
                                .map { ExerciseTranslations.translateCategory(it, languageCode) },
                            expanded = headerExpanded,
                            onToggle = { state.setHeaderExpanded(!headerExpanded) },
                            colors = colors,
                            modifier = margin.padding(top = Redesign.Gap)
                        )
                    }
                    if (advancedOn && weeksCount > 1) item(key = "weeks") {
                        RoutineWeeksCard(
                            week = viewWeek,
                            weeksCount = weeksCount,
                            currentWeek = currentWeek,
                            onWeek = { viewWeek = it },
                            onSetCurrent = { state.setCurrentWeek(viewWeek) },
                            onDelete = { weekToDelete = viewWeek },
                            colors = colors,
                            modifier = margin.padding(top = Redesign.Gap),
                            strip = Modifier.guideAnchor(GuideTip.DetailWeek)
                        )
                    }
                    if (exercises.isEmpty()) item(key = "empty") {
                        if (scan.available) ScanCard(colors, onScan = scan::openSource, onAdd = ::addExercise, margin.padding(top = Redesign.Gap))
                        else PageEmpty(
                            icon = Icons.Rounded.FitnessCenter,
                            title = stringResource(Res.string.no_exercises_in_routine),
                            text = stringResource(Res.string.tap_plus_to_add),
                            colors = look.solid,
                            modifier = Modifier.padding(top = 56.dp)
                        ) {
                            SheetButton(
                                stringResource(Res.string.exercise_add), look.solid, icon = Icons.Rounded.Add, main = true, onClick = ::addExercise
                            )
                        }
                    } else {
                        item(key = "exercises_header") { ExercisesHeader(exercises, if (advancedOn) viewWeek else null, colors, margin) }
                        item(key = "exercises") {
                            RoutineExercisesCard(
                                order = order,
                                languageCode = languageCode,
                                week = viewWeek,
                                weeksCount = weeksCount,
                                labels = if (advancedOn) labels else null,
                                oneRepMaxes = oneRepMaxes,
                                colors = colors,
                                onOpen = { if (it.exercise.isDeleted) deletedTapped = it else editExercise(it) },
                                onReordered = { items -> state.updateExercisesOrder(items.map { it.planExercise }) },
                                modifier = margin
                            )
                        }
                    }
                }
            }

            TopBarVeil(top = top, alpha = { bar.veil }, colors = colors)
            RedesignText {
                PageTopBar(plan?.nome.orEmpty(), { bar.smallTitle }, colors, Modifier.padding(top = top), onBack = onNavigateBack.takeIf { pane == null }) {
                    if (details != null) TopActions(
                        listOf(
                            TopAction(Icons.Rounded.RestartAlt, stringResource(Res.string.reset), tint = MaterialTheme.colorScheme.error) { resetting = true },
                            TopAction(Icons.Rounded.Edit, stringResource(Res.string.edit_routine)) { editingRoutine = true }
                        ),
                        colors
                    )
                }
            }
        }
    } }
    // The change of tab moves it as one piece
    if (pane != null) InRightColumn(pane.columns, Modifier.fillMaxSize().pivotItem()) { CompositionLocalProvider(LocalPivotPage provides null, content = page) }
    else page()

    // What opens over the page

    if (editingRoutine && plan != null) EditRoutineSheet(
        plan = plan,
        maxWeeks = RoutineDetailState.MAX_WEEKS,
        colors = look.solid,
        onSave = { edited ->
            state.updatePlan(
                nome = edited.cleanName, note = edited.cleanNote, giorniSettimana = edited.daysCsv, dataInizio = edited.start, dataFine = edited.end,
                weeksCount = edited.weeks, currentWeek = edited.currentWeek, autoAdvanceWeek = edited.autoAdvance
            )
        },
        onDismiss = { editingRoutine = false }
    )

    val draft = form
    // Looked up on every composition: the copy the sheet opened on may be older than what the routine has now
    val index = draft?.editing?.let { order.indexOf(it.planExercise.id) } ?: -1
    val current = exercises.getOrNull(index)
    if (exerciseSheet && draft != null) {
        val next = if (current != null) exercises.getOrNull(index + 1) else null
        val superset = current?.planExercise?.supersetId
        val linked = superset != null && superset == next?.planExercise?.supersetId
        // It may be one deleted from the exercise list, which the list no longer has
        val exercise = draft.editing?.exercise?.takeIf { it.id == draft.exerciseId } ?: uiState.availableExercises.firstOrNull { it.id == draft.exerciseId }
        RoutineExerciseSheet(
            form = draft,
            exercise = exercise,
            languageCode = languageCode,
            weightUnit = weightUnit,
            startingWeights = startingWeights,
            advancedOn = advancedOn,
            planWeeks = weeksCount,
            currentWeek = currentWeek,
            linkedToNext = if (next != null) linked else null,
            colors = look.solid,
            onPickExercise = { picking = true },
            onSave = { cardio ->
                val saved = draft.save(state, current, cardio, exercise?.categoria ?: "Cardio")
                if (!saved) showMessage(needsBlock)
                saved
            },
            onRemove = { removing = true },
            onToggleLink = {
                if (current != null && next != null) {
                    val id = if (linked) null else superset ?: next.planExercise.supersetId ?: Uuid.random().toString()
                    // On screen at once, ahead of the saved list
                    exercises[index] = current.copy(planExercise = current.planExercise.copy(supersetId = id))
                    exercises[index + 1] = next.copy(planExercise = next.planExercise.copy(supersetId = id))
                    state.toggleSupersetWithNext(current.planExercise, id)
                }
            },
            onDeleteWeek = { week -> state.deleteWeek(week) },
            onDismiss = { exerciseSheet = false }
        )
    }
    if (removing && current != null) RedesignConfirm(
        title = stringResource(Res.string.routine_exercise_remove_title),
        text = stringResource(Res.string.routine_exercise_remove_message, ExerciseTranslations.translate(current.exercise.nome, languageCode)),
        confirmLabel = stringResource(Res.string.delete), colors = look.solid, danger = true, onDismiss = { removing = false }
    ) {
        removing = false
        exerciseSheet = false
        state.removeExercise(current.planExercise)
    }
    if (picking && draft != null) ExercisePickerBottomSheet(
        exercises = uiState.availableExercises,
        categories = uiState.categories,
        onExerciseSelected = { exercise ->
            // Adding opens on the type this exercise was last added with; editing keeps the type being edited
            draft.startWith(exercise.id, ExerciseTypeMemory.typeFor(rememberedTypes, exercise.id))
            picking = false
            exerciseSheet = true
        },
        onAddCustomExercise = { name, category, traits, onCreated -> state.addCustomExercise(name, category, traits, onCreated) },
        onDismiss = { picking = false },
        languageCode = languageCode
    )

    // Tapping an exercise deleted from the exercise list offers to add it back before editing it
    deletedTapped?.let { tapped ->
        RestoreExerciseDialog(
            exerciseNames = listOf(ExerciseTranslations.translate(tapped.exercise.nome, languageCode)),
            onRestore = {
                state.restoreExercise(tapped.exercise.id)
                deletedTapped = null
                editExercise(tapped)
            },
            onSkip = {
                deletedTapped = null
                editExercise(tapped)
            },
            onDismiss = { deletedTapped = null }
        )
    }

    weekToDelete?.let { week ->
        RedesignConfirm(
            stringResource(Res.string.delete_week_title, week), stringResource(Res.string.delete_week_message), stringResource(Res.string.delete),
            look.solid, onDismiss = { weekToDelete = null }, danger = true
        ) {
            state.deleteWeek(week)
            weekToDelete = null
        }
    }
    if (resetting) RedesignConfirm(
        stringResource(Res.string.reset_routine_content), stringResource(Res.string.reset_routine_content_message), stringResource(Res.string.reset),
        look.solid, onDismiss = { resetting = false }, danger = true
    ) {
        state.resetRoutineContent()
        resetting = false
    }
    // Read once: on iOS the dialog composes its content once more while closing, after the state is already null
    sessionToResume?.let { open ->
        RedesignConfirm(
            stringResource(Res.string.resume_workout), stringResource(Res.string.existing_workout_message, open.title.displayText()),
            stringResource(Res.string.resume_workout), look.solid, onDismiss = { sessionToResume = null }
        ) {
            sessionToResume = null
            onStartWorkout(open.session.planId, open.session.id, null)
        }
    }

    // The scan's own sheets, dialogs and overlay, over everything else
    scan.Overlays(isDark = isDark, viewWeek = viewWeek)
}

/** The two buttons of the page, one over the other; [besides] each other where the page is low and wide. */
@Composable
private fun PageButtons(besides: Boolean, buttons: @Composable () -> Unit) {
    if (besides) Row(Modifier.scaffoldButtonBottom(besideBarBottom()), horizontalArrangement = Arrangement.spacedBy(12.dp)) { buttons() }
    else Column(Modifier.scaffoldButtonBottom(), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(12.dp)) { buttons() }
}

/** "Exercises" and how much there is to do. [week] counts only what that week has. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExercisesHeader(exercises: List<PlanExerciseWithDetails>, week: Int?, colors: RedesignColors, modifier: Modifier) {
    var count = 0
    var sets = 0
    exercises.forEach { entry ->
        when (val resolved = if (week != null) entry.resolve(week) else ResolvedPrescription.Legacy) {
            is ResolvedPrescription.Excluded -> return@forEach
            is ResolvedPrescription.Blocks -> sets += resolved.blocks.sumOf { it.effectiveSets }
            is ResolvedPrescription.Legacy -> sets += entry.planExercise.serieTarget
        }
        count++
    }
    // The count drops under the title when a large font leaves no room beside it
    FlowRow(
        modifier = modifier.fillMaxWidth().padding(top = 24.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            stringResource(Res.string.routine_exercises_section), fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.Medium, color = colors.on,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            pluralStringResource(Res.plurals.routine_exercises_count, count, count) + " · " +
                pluralStringResource(Res.plurals.routine_sets_count, sets, sets),
            fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = colors.on,
            modifier = Modifier.redesignSurface(CircleShape, colors.cardMid).padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

/** A routine with nothing in it yet, where the sheet on paper can be read by the app. */
@Composable
private fun ScanCard(colors: RedesignColors, onScan: () -> Unit, onAdd: () -> Unit, modifier: Modifier) = RedesignCard(
    colors.cardMid, modifier.fillMaxWidth(), contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 28.dp, bottom = 18.dp)
) {
    Box(Modifier.align(Alignment.CenterHorizontally).size(72.dp).background(colors.tile, CircleShape), contentAlignment = Alignment.Center) {
        Icon(Icons.Rounded.DocumentScanner, contentDescription = null, tint = colors.onTile, modifier = Modifier.size(32.dp))
    }
    Text(
        stringResource(Res.string.ai_scan_empty_state_title), fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold, color = colors.on,
        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
    )
    Text(
        stringResource(Res.string.ai_scan_empty_state_desc), fontSize = 14.sp, lineHeight = 20.sp, color = colors.onVariant, textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 18.dp)
    )
    SheetButton(
        stringResource(Res.string.ai_scan_empty_state_scan_button), colors, Modifier.fillMaxWidth(), icon = Icons.Rounded.DocumentScanner, main = true,
        onClick = onScan
    )
    SheetButton(
        stringResource(Res.string.ai_scan_empty_state_add_manual), colors, Modifier.padding(top = 8.dp).fillMaxWidth(), icon = Icons.Rounded.Add,
        height = 52.dp, onClick = onAdd
    )
}
