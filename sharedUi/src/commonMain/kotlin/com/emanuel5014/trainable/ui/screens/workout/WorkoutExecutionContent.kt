package com.emanuel5014.trainable.ui.screens.workout

import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.WithPageSides
import com.emanuel5014.trainable.ui.redesign.benchFold
import com.emanuel5014.trainable.ui.redesign.rememberPageColumns
import com.emanuel5014.trainable.ui.redesign.windowSides
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalLayoutDirection
import com.emanuel5014.trainable.ui.redesign.pageSides
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.BlurEffect
import com.emanuel5014.trainable.ui.redesign.frostRadius
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import com.emanuel5014.trainable.ui.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.emanuel5014.trainable.domain.prescription.IntensityType
import com.emanuel5014.trainable.domain.prescription.PrescriptionFormatter
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.add_exercise
import com.emanuel5014.trainable.sharedui.resources.no_exercises_in_session
import com.emanuel5014.trainable.ui.components.GymLoadingIndicator
import com.emanuel5014.trainable.ui.navigation.PageGrowth
import com.emanuel5014.trainable.ui.components.LoadPercentChip
import com.emanuel5014.trainable.ui.components.LocalExercisePlatformUi
import com.emanuel5014.trainable.ui.components.PlateChip
import com.emanuel5014.trainable.ui.components.RpeSelector
import com.emanuel5014.trainable.ui.components.rememberHubSheetState
import com.emanuel5014.trainable.ui.components.rememberPrescriptionLabels
import com.emanuel5014.trainable.ui.redesign.PageEmpty
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.screens.onboarding.rememberReduceMotion
import com.emanuel5014.trainable.ui.screens.history.displayText
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/** Key of the large exercise media item in the sets list, used to read where the sets end. */
const val MEDIA_CARD_KEY = "exercise_media_card"

/** The large media card only appears when at least this much room is left under the sets. */
private val MEDIA_CARD_MIN_HEIGHT = 140.dp
/** How far the finger takes the page before it turns. */
private val SWIPE_THRESHOLD = 50.dp

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, kotlinx.coroutines.FlowPreview::class)
@Composable
fun WorkoutExecutionContent(
    onNavigateBack: () -> Unit,
    onNavigateToRoutine: (Int) -> Unit,
    viewModel: WorkoutModel
) {
    val state by viewModel.state.collectAsState()
    val languageCode by viewModel.languageCode.collectAsState(initial = "en")
    val availableExercises by viewModel.availableExercises.collectAsState()
    val categories by viewModel.categories.collectAsState()

    // Keep the screen on while a cardio or set timer is active (running or paused).
    // Released automatically when the timer finishes, is reset, or the screen is left.
    // An auto-advance chain keeps it on through the rests too: the next set must start while nobody touches the phone.
    val platform = LocalWorkoutScreenPlatform.current
    val keepScreenOn = (state.keepScreenOnCardioTimer && (state.cardioTimerRunning || state.cardioTimerPaused)) ||
        (state.keepScreenOnSetTimer && (state.setTimerRunning || state.setTimerPaused)) ||
        state.autoAdvanceChain
    platform.KeepScreenOn(keepScreenOn)
    val ui = rememberWorkoutScreenUiState(state.currentExerciseIndex, state.planName)
    // Exercises that use the plate calculator (Workout settings -> Plate calculator) and their bar weight in kg
    val plateExercises by viewModel.plateCalculatorExercises.collectAsState()
    // is open for, and the exercise whose list of changes is shown
    val usesEmomClock = { exercise: WorkoutExerciseState ->
        !exercise.isCardio && exercise.emomStartIndex != null && exercise.exercise.id !in ui.emomManualExercises
    }
    // The user's own image/GIF of each exercise (optional, see Workout settings -> Exercise media)
    val exerciseMedia by viewModel.exerciseMedia.collectAsState()
    var detailExerciseId by rememberSaveable { mutableStateOf<Int?>(null) }
    // Height of the bottom interaction hub, so the large media card only takes the room left above it
    var hubHeightPx by remember { mutableIntStateOf(0) }
    // The lifter drags the hub between open and a thin strip; it stays where it was left while the screen is open
    val tight = isTightWindow()
    val low = isLowWindow()
    val hubSheet = rememberHubSheetState(tight)
    val screenDensity = LocalDensity.current
    val exercisePlatform = LocalExercisePlatformUi.current
    val pickMedia = exercisePlatform.rememberMediaPicker { exerciseId, uri -> viewModel.setExerciseMedia(exerciseId, uri) }
    exercisePlatform.ImportMessages(viewModel.mediaMessages)
    val currentCardio = state.currentExercise?.takeIf { it.isCardio }
    // The set it was opened on: saved, it is no longer the one to do, and the sheet still has to close
    val cardioBeingDone = remember(ui.showCardioDoneSheet) { currentCardio?.takeIf { ui.showCardioDoneSheet && it.activeCardioSet != null } }
    if (cardioBeingDone != null) CardioDoneSheet(
        cardioBeingDone, if (state.cardioTimerRunning || state.cardioTimerPaused) state.cardioTimerSeconds else 0, languageCode,
        onDone = viewModel::completeCardio, onDismiss = { ui.showCardioDoneSheet = false }
    )

    WorkoutEarlyDialogs(
        state = state,
        ui = ui,
        viewModel = viewModel,
        languageCode = languageCode,
        exerciseMedia = exerciseMedia,
        pickMedia = pickMedia,
        detailExerciseId = detailExerciseId,
        onDetailDismiss = { detailExerciseId = null }
    )



    val prescriptionLabels = rememberPrescriptionLabels(state.weightUnit)



    val look = rememberWorkoutLook(state.pageGlow)
    val panelGlass = platform.rememberPanel()
    platform.ClearBottomBar(look.colors.dark)
    PageGrowth.Loading(state.isLoading)
    if (state.isLoading) {
        Box(modifier = Modifier.fillMaxSize()) {
            WorkoutBackground(look, resting = false)
            GymLoadingIndicator(Modifier.align(Alignment.Center))
        }
        return
    }

    val currentExState = state.currentExercise
    // The clocks of a cardio exercise and of an EMOM are screens of their own: only the sets go beside the hub
    val hasSets = !state.asksCardio && currentExState != null && !currentExState.isCardio && !usesEmomClock(currentExState)
    // On a bench the sets are over the fold and the hub under it
    val bench = benchFold?.takeIf { hasSets }
    val columns = rememberPageColumns()?.takeIf { hasSets && bench == null }
    /** The hub does not cover the sets. */
    val apart = columns != null || bench != null
    val activeSetIndex = remember(currentExState?.sets) {
        currentExState?.sets?.indexOfFirst { !it.isCompleted }?.takeIf { it != -1 } ?: ((currentExState?.sets?.size ?: 1) - 1)
    }
    val activeSet = remember(currentExState?.sets, activeSetIndex) {
        currentExState?.sets?.getOrNull(activeSetIndex)
    }
    val isExerciseCompleted = remember(activeSet) {
        activeSet == null || activeSet.isCompleted
    }
    val setBeingEdited = remember(currentExState?.sets, ui.editingSetIndex) {
        ui.editingSetIndex?.let { currentExState?.sets?.getOrNull(it) }
    }
    LaunchedEffect(setBeingEdited, activeSetIndex) {
        val editing = setBeingEdited
        when {
            // The set is gone (removed)
            editing == null -> ui.editingSetIndex = null
            // The set being edited came up next: it moves to the panel of the active set, which can also log it.
            // During a rest this is how the lifter prepares the next set; the countdown stays on the card.
            ui.editingSetIndex == activeSetIndex && !editing.isCompleted -> {
                ui.editingSetIndex = null
                ui.isEditingValues = true
            }
        }
    }
    // Kept so the hub still has something to show while it animates away
    LaunchedEffect(ui.editingSetIndex) {
        ui.editingSetIndex?.let { ui.lastEditedIndex = it }
    }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current

    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                viewModel.cancelCustomVibration()
                viewModel.restartCardioTimerIfNeeded()
                viewModel.restartSetTimerIfNeeded()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val coroutineScope = rememberCoroutineScope()

    // Prevent NavHost deadlocks by ensuring the screen has fully transitioned in before popping
    val safeNavigateBack: () -> Unit = {
        coroutineScope. launch {
            while (!lifecycleOwner.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) {
                kotlinx.coroutines.delay(50)
            }
            onNavigateBack()
        }
    }



    // Auto-collapse editing when a set is logged or timer starts
    LaunchedEffect(activeSetIndex, state.remainingRestSeconds > 0) {
        if (state.remainingRestSeconds > 0) {
            ui.isEditingValues = false
        }
    }

    val programCompleted = platform.rememberProgramCompletedNotifier()
    LaunchedEffect(Unit) {
        viewModel.navigationEvent.collect { event ->
            when (event) {
                is WorkoutModel.WorkoutNavEvent.NavigateBack -> safeNavigateBack()
                is WorkoutModel.WorkoutNavEvent.ProgramCompleted -> programCompleted()
            }
        }
    }

    // Holding the previous/next buttons shows every exercise of the workout over the screen; sliding the finger picks one
    val exerciseOverview = remember { ExerciseOverviewState() }
    val pageTurn = remember { PageTurn() }
    val stillPages = rememberReduceMotion()
    exerciseOverview.hapticEnabled = state.hapticEnabled
    exerciseOverview.onSelect = viewModel::goToExercise
    CompositionLocalProvider(LocalExerciseOverview provides exerciseOverview) {
        Box(modifier = Modifier.fillMaxSize()) {
            val underOverview = if (look.colors.frosted) frostRadius() else 0.dp
            Box(Modifier.fillMaxSize().graphicsLayer {
                val radius = underOverview.toPx() * exerciseOverview.presence
                renderEffect = if (radius > 0.5f) BlurEffect(radius, radius, TileMode.Clamp) else null
            }) {
            WorkoutBackground(
                look, resting = state.remainingRestSeconds > 0,
                Modifier.then(look.cardGlass?.record(Modifier) ?: Modifier).then(panelGlass?.recordPage(Modifier) ?: Modifier)
            )
            Scaffold(
                topBar = {
                    OnWorkoutPage(look) {
                        WorkoutTopBar(
                            state = state,
                            ui = ui,
                            onClose = safeNavigateBack,
                            onNavigateToRoutine = onNavigateToRoutine,
                            onSetDeload = viewModel::setDeload,
                            onSelectExercise = viewModel::goToExercise,
                            columns = columns,
                            tools = {
                                if (currentExState != null) ExerciseTools(
                                    currentExState, state.currentExerciseIndex, state, ui, viewModel, onOpenDetail = { detailExerciseId = it }
                                )
                            }
                        )
                    }
                },
                containerColor = Color.Transparent
            ) { paddingValues ->
                // Everything here runs under the system's bottom bar, as the panel does, and ends above it
                val bottomInset = paddingValues.calculateBottomPadding()
                // Beside the sets the hub does not cover them: they only end over the system's bar
                val coveredPx = if (bench != null) 1 else if (columns != null) with(screenDensity) { bottomInset.roundToPx() }.coerceAtLeast(1) else hubHeightPx
                // In two columns the hub starts right under the buttons, higher than what is under the name of the workout
                val top = Modifier.padding(top = paddingValues.calculateTopPadding())
                Box(modifier = Modifier.fillMaxSize().then(if (apart) Modifier else top)) {
                    if (state.asksCardio) {
                        LaunchedEffect(Unit) {
                            viewModel.loadQuickWorkoutHistory()
                            viewModel.loadCardioSuggestions()
                        }
                        val suggested by viewModel.cardioSuggestions.collectAsState()
                        val lastDone by viewModel.exerciseLastDone.collectAsState()
                        CardioStart(
                            suggested = suggested,
                            exercises = availableExercises,
                            lastDone = lastDone,
                            languageCode = languageCode,
                            onPick = viewModel::startCardio,
                            bottomInset = bottomInset
                        )
                    } else if (state.totalExercises == 0 && state.isQuickWorkout) {
                        // A new quick workout: add exercises, or start again from a past workout
                        LaunchedEffect(Unit) { viewModel.loadQuickWorkoutHistory() }
                        val repeatable by viewModel.repeatableWorkouts.collectAsState()
                        QuickWorkoutStart(
                            workouts = repeatable,
                            languageCode = languageCode,
                            onAddExercises = { ui.showAddExerciseSheet = true },
                            onRepeat = { viewModel.repeatWorkout(it.sessionId) }
                        )
                    } else if (state.totalExercises == 0) {
                        PageEmpty(
                            Icons.Rounded.FitnessCenter, state.title.displayText(), stringResource(Res.string.no_exercises_in_session), look.colors,
                            Modifier.fillMaxSize().padding(windowSides()).padding(bottom = bottomInset)
                        ) {
                            SheetButton(
                                stringResource(Res.string.add_exercise), look.colors, icon = Icons.Rounded.Add, main = true, height = 48.dp
                            ) { ui.showAddExerciseSheet = true }
                        }
                    } else if (currentExState != null) {
                        val targetIndex = state.currentExerciseIndex
                        pageTurn.show(targetIndex, still = stillPages)
                        LaunchedEffect(targetIndex) { pageTurn.run() }
                        // The bottom panel frosts this content
                        val besideRest = rememberBenchRest(bench, resting = state.remainingRestSeconds > 0)
                        if (bench != null) BenchRest(bench, besideRest, state, top)
                        Box(when {
                            columns != null -> top.padding(end = columns.left.calculateEndPadding(LocalLayoutDirection.current)).clipToBounds()
                            bench != null -> top.over(bench).then(besideRest.room()).fadesAtTheFold()
                            else -> Modifier
                        }.fillMaxSize().onSizeChanged { pageTurn.width = it.width }.then(panelGlass?.record(Modifier) ?: Modifier)) {
                        val sides = columns?.let { PaddingValues(start = it.left.calculateStartPadding(LocalLayoutDirection.current)) }
                        OnWorkoutPage(look) { WithPageSides(sides) { CompositionLocalProvider(LocalPageTurn provides pageTurn) {
                        key(targetIndex) {
                            val targetExState = state.exercises.getOrNull(targetIndex)
                            if (targetExState != null) {
                                val exerciseListState = rememberLazyListState()
                                val targetActiveSetIndex = remember(targetExState.sets) {
                                    targetExState.sets.indexOfFirst { !it.isCompleted }.takeIf { it != -1 } ?: ((targetExState.sets.size) - 1)
                                }
                                val targetActiveSet = remember(targetExState.sets, targetActiveSetIndex) {
                                    targetExState.sets.getOrNull(targetActiveSetIndex)
                                }
                                val targetIsExerciseCompleted = remember(targetActiveSet) {
                                    targetActiveSet == null || targetActiveSet.isCompleted
                                }

                                LaunchedEffect(targetActiveSetIndex) {
                                    if (targetActiveSetIndex != -1 && targetExState.sets.isNotEmpty()) {
                                        exerciseListState.bringAboveHub(targetActiveSetIndex, coveredPx)
                                    }
                                }

                                // On a bench the sets have little room, less with the rest over them: the one to do stays in it
                                LaunchedEffect(bench, state.remainingRestSeconds > 0) {
                                    if (bench == null || targetActiveSetIndex !in targetExState.sets.indices) return@LaunchedEffect
                                    delay(RedesignMotion.PAGE + 60L)
                                    exerciseListState.bringAboveHub(targetActiveSetIndex, coveredPx)
                                }

                                // Bring the set being edited above the hub that opens under it
                                LaunchedEffect(ui.editingSetIndex) {
                                    val editing = ui.editingSetIndex
                                    if (editing != null && targetIndex == state.currentExerciseIndex && editing in targetExState.sets.indices) {
                                        exerciseListState.bringAboveHub(editing, coveredPx)
                                    }
                                }

                                // The header of this exercise shrinks to one row while its sets are scrolled
                                val headerCollapse = rememberHeaderCollapseState(targetIndex, if (bench != null) true else if (columns == null) tight else low)

                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .nestedScroll(headerCollapse.connection)
                                        .then(
                                            if (state.swipeActionsEnabled) {
                                                Modifier
                                                    .graphicsLayer { translationX = pageTurn.drag }
                                                    .pointerInput(state.currentExerciseIndex) {
                                                        detectHorizontalDragGestures(
                                                            onDragEnd = {
                                                                val threshold = with(density) { SWIPE_THRESHOLD.toPx() }
                                                                if (pageTurn.drag > threshold && targetIndex > 0) viewModel.previousExercise()
                                                                else if (pageTurn.drag < -threshold && targetIndex < state.exercises.size - 1) viewModel.nextExercise()
                                                                // The next page starts from where the finger left this one, which goes back if it stays
                                                                coroutineScope.launch {
                                                                    if (abs(pageTurn.drag) > threshold) delay(120)
                                                                    if (pageTurn.page == targetIndex) animate(
                                                                        pageTurn.drag, 0f, animationSpec = tween(RedesignMotion.PAGE, easing = RedesignMotion.Enter)
                                                                    ) { value, _ -> if (pageTurn.page == targetIndex) pageTurn.drag = value }
                                                                }
                                                            },
                                                            onDragCancel = { pageTurn.drag = 0f },
                                                            onHorizontalDrag = { change, dragAmount ->
                                                                change.consume()
                                                                pageTurn.drag += dragAmount
                                                            }
                                                        )
                                                    }
                                            } else Modifier
                                        )
                                ) {
                                    if (targetExState.isCardio) {
                                        Column(Modifier.fillMaxSize().padding(pageSides())) { CardioExerciseContent(
                                            exerciseIndex = targetIndex,
                                            exerciseState = targetExState,
                                            languageCode = languageCode,
                                            state = state,
                                            ui = ui,
                                            viewModel = viewModel,
                                            onOpenDetail = { detailExerciseId = it },
                                            bottomPadding = with(screenDensity) { hubHeightPx.toDp() } + 8.dp,
                                            alonePadding = 16.dp + bottomInset
                                        ) }
                                    } else if (usesEmomClock(targetExState)) {
                                        val emomIdle = state.emomRun == null
                                        // The content stays above the hub, whatever step it is on
                                        val emomBottomPadding = if (emomIdle) with(screenDensity) { hubHeightPx.toDp() } + 16.dp else 32.dp + bottomInset
                                        Column(Modifier.fillMaxSize().padding(pageSides())) { EmomExerciseContent(
                                            exerciseIndex = targetIndex,
                                            exerciseState = targetExState,
                                            languageCode = languageCode,
                                            state = state,
                                            viewModel = viewModel,
                                            onSwap = { ui.showSwapExerciseSheet = true },
                                            onLogManually = { ui.emomManualExercises = ui.emomManualExercises + targetExState.exercise.id },
                                            bottomPadding = emomBottomPadding
                                        ) }
                                    } else {
                                        var expandedSetIndex by remember(targetIndex) { mutableStateOf<Int?>(targetActiveSetIndex) }
                                        LaunchedEffect(targetActiveSetIndex) {
                                            if (targetExState.isTimed) {
                                                expandedSetIndex = targetActiveSetIndex
                                            }
                                        }

                                        // Large exercise media: fills the room left between the last set and the hub, and
                                        // gives way (header thumbnail only) as soon as the sets or the hub need that room.
                                        val localDensity = LocalDensity.current
                                        val largeMediaFile = exerciseMedia[targetExState.exercise.id]
                                            ?.takeIf { state.exerciseMediaEnabled && state.exerciseMediaLarge }
                                        var freeMediaPx by remember(targetIndex) { mutableIntStateOf(0) }
                                        val largeMediaVisible = largeMediaFile != null &&
                                            freeMediaPx >= with(localDensity) { MEDIA_CARD_MIN_HEIGHT.roundToPx() }
                                        LaunchedEffect(largeMediaFile != null, apart) {
                                            if (largeMediaFile == null) {
                                                freeMediaPx = 0
                                                return@LaunchedEffect
                                            }
                                            val bottomGapPx = with(localDensity) { 16.dp.roundToPx() }
                                            snapshotFlow {
                                                val coveredNow = if (apart) coveredPx else hubHeightPx
                                                // While the list is scrolled the sets' position says nothing about free room: keep the last value
                                                if (coveredNow <= 0) {
                                                    0
                                                } else if (exerciseListState.firstVisibleItemIndex != 0 || exerciseListState.firstVisibleItemScrollOffset != 0) {
                                                    null
                                                } else {
                                                    val info = exerciseListState.layoutInfo
                                                    info.visibleItemsInfo.firstOrNull { it.key == MEDIA_CARD_KEY }
                                                        ?.let { card -> info.viewportSize.height - card.offset - coveredNow - bottomGapPx - headerCollapse.offsetPx.roundToInt() }
                                                        ?.coerceAtLeast(0)
                                                        ?: 0
                                                }
                                            }.collect { free -> if (free != null) freeMediaPx = free }
                                        }

                                        Box((if (bench != null) Modifier.givesWayTo(besideRest) else Modifier).padding(pageSides())) { ExerciseHeader(
                                            targetExState = targetExState,
                                            targetIndex = targetIndex,
                                            state = state,
                                            ui = ui,
                                            viewModel = viewModel,
                                            languageCode = languageCode,
                                            exerciseMedia = exerciseMedia,
                                            largeMediaVisible = largeMediaVisible,
                                            pickMedia = pickMedia,
                                            prescriptionLabels = prescriptionLabels,
                                            onOpenDetail = { detailExerciseId = it },
                                            collapse = headerCollapse,
                                            withTools = columns == null
                                        ) }

                                        // Only a list that does not fit on screen has anything to gain from a collapsed header
                                        headerCollapse.canCollapse = { exerciseListState.canScrollForward || exerciseListState.canScrollBackward }

                                        // A list moved by code (to the set being done) away from the top takes the header with it.
                                        // Each step runs to its end: a list that settles back while the header collapses must not
                                        // leave the header half way.
                                        LaunchedEffect(headerCollapse, exerciseListState) {
                                            snapshotFlow { exerciseListState.firstVisibleItemIndex > 0 || exerciseListState.firstVisibleItemScrollOffset > 0 }
                                                .filter { it }
                                                .collect { headerCollapse.snapTo(HeaderCollapse.snapTarget(listScrolled = true)) }
                                        }
                                        // Whatever leaves the header half way (a drag that stopped, a list that settled) ends at the nearer end
                                        LaunchedEffect(headerCollapse, exerciseListState) {
                                            snapshotFlow { headerCollapse.offsetPx }
                                                .debounce(400)
                                                .collect { if (!exerciseListState.isScrollInProgress) headerCollapse.settle() }
                                        }

                                        SetList(
                                            targetExState = targetExState,
                                            targetIndex = targetIndex,
                                            targetActiveSetIndex = targetActiveSetIndex,
                                            exerciseListState = exerciseListState,
                                            expandedSetIndex = expandedSetIndex,
                                            onExpandedSetIndexChange = { expandedSetIndex = it },
                                            largeMediaFile = largeMediaFile,
                                            largeMediaVisible = largeMediaVisible,
                                            freeMediaPx = freeMediaPx,
                                            hubHeightPx = coveredPx,
                                            isExerciseCompleted = isExerciseCompleted,
                                            state = state,
                                            ui = ui,
                                            viewModel = viewModel,
                                            languageCode = languageCode,
                                            prescriptionLabels = prescriptionLabels
                                        )
                                    }
                                }
                            }
                        }
                        } } }
                        }

                        // DYNAMIC INTERACTION HUB
                        val currentExState = state.currentExercise
                        platform.PanelProvider(panelGlass) {
                        WorkoutHub(
                            state = state,
                            ui = ui,
                            viewModel = viewModel,
                            currentExState = currentExState,
                            activeSet = activeSet,
                            activeSetIndex = activeSetIndex,
                            isExerciseCompleted = isExerciseCompleted,
                            setBeingEdited = setBeingEdited,
                            usesEmomClock = usesEmomClock,
                            hubSheet = hubSheet,
                            onHubHeightChanged = { hubHeightPx = it },
                            languageCode = languageCode,
                            plateExercises = plateExercises,
                            column = if (bench != null) underTheFold(bench, bottomInset) else columns?.let {
                                val direction = LocalLayoutDirection.current
                                PaddingValues(
                                    start = it.right.calculateStartPadding(direction) + Redesign.Margin, end = it.right.calculateEndPadding(direction) + Redesign.Margin,
                                    top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 7.dp + Redesign.TopBarHeight + 10.dp,
                                    bottom = maxOf(bottomInset, 8.dp) + 12.dp
                                )
                            }
                        )
                        }
                    }

                    if (state.isFinishing) {
                        Box(
                            modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.5f)),
                            contentAlignment = Alignment.Center
                        ) {
                            GymLoadingIndicator()
                        }
                    }
                }

                WorkoutDialogs(
                    state = state,
                    ui = ui,
                    viewModel = viewModel,
                    currentExState = currentExState,
                    activeSet = activeSet,
                    activeSetIndex = activeSetIndex,
                    plateExercises = plateExercises,
                    languageCode = languageCode,
                    availableExercises = availableExercises,
                    categories = categories,
                    safeNavigateBack = safeNavigateBack
                )
            }
            }
            ExerciseOverview(state = state, overview = exerciseOverview, languageCode = languageCode)
        }
    }
}



/** Scrolls to the set at [index], unless it is already whole on screen over the hub: the list and its header then stay still. */
private suspend fun LazyListState.bringAboveHub(index: Int, hubHeight: Int) {
    val row = layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }
    if (hubHeight > 0 && row != null && row.offset >= 0 && row.offset + row.size <= layoutInfo.viewportEndOffset - hubHeight) return
    animateScrollToItem(index)
}

/** The RPE selector of a set, with the scale the user chose; nothing while the RPE switch is off. */
@Composable
fun RpeInput(state: WorkoutState, value: Float?, onValueChange: (Float?) -> Unit) {
    if (state.rpeEnabled) RpeSelector(value = value, onValueChange = onValueChange, scale = state.rpeScale, hapticEnabled = state.hapticEnabled)
}

/** The way into the load editor for a set that asks for a %1RM and is still to do. */
@Composable
fun SetPercentChip(exercise: WorkoutExerciseState?, set: WorkoutSetState?, onClick: () -> Unit) {
    val prescription = set?.prescription ?: return
    if (exercise == null || set.isCompleted || set.isExtra || prescription.intensityType != IntensityType.PERCENT) return
    if (prescription.blockIndex !in ProgramEditing.percentBlocksToDo(exercise.sets, exercise.blocks)) return
    LoadPercentChip(
        percentText = PrescriptionFormatter.intensity(prescription.intensityType, prescription.intensityValue).orEmpty(),
        onClick = onClick
    )
}

/** The plate calculator line for the set about to be done, when this exercise uses the calculator. */
@Composable
fun ActiveSetPlateChip(
    exercise: WorkoutExerciseState?,
    set: WorkoutSetState?,
    state: WorkoutState,
    plateExercises: Map<Int, Float?>,
    onClick: () -> Unit
) {
    if (!state.plateCalculatorEnabled || exercise == null || set == null || set.isCompleted) return
    if (exercise.isTimed || exercise.isCardio || exercise.exercise.id !in plateExercises) return
    PlateChip(
        weightKg = set.weight,
        barKg = plateExercises[exercise.exercise.id],
        weightUnit = state.weightUnit,
        plates = state.availablePlates,
        onClick = onClick
    )
}
