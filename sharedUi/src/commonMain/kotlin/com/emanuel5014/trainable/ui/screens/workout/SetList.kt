package com.emanuel5014.trainable.ui.screens.workout

import com.emanuel5014.trainable.ui.redesign.pagePadding
import com.emanuel5014.trainable.ui.components.SetCardRadius
import com.emanuel5014.trainable.ui.redesign.ProgressLine
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.redesignSurface
import com.emanuel5014.trainable.ui.redesign.LocalCardGlass
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.zIndex
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.withoutVisualEffect
import androidx.compose.foundation.overscroll
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.domain.prescription.IntensityType
import com.emanuel5014.trainable.domain.prescription.PrescriptionFormatter
import com.emanuel5014.trainable.domain.prescription.PrescriptionLabels
import com.emanuel5014.trainable.domain.prescription.RepMode
import com.emanuel5014.trainable.domain.prescription.TimeAndReps
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.add_extra_set
import com.emanuel5014.trainable.sharedui.resources.block_header
import com.emanuel5014.trainable.sharedui.resources.delete
import com.emanuel5014.trainable.sharedui.resources.deload_last_normal
import com.emanuel5014.trainable.sharedui.resources.extra_badge
import com.emanuel5014.trainable.sharedui.resources.load_sheet_title
import com.emanuel5014.trainable.sharedui.resources.max_label
import com.emanuel5014.trainable.sharedui.resources.organize_exercises
import com.emanuel5014.trainable.sharedui.resources.quick_add_exercise
import com.emanuel5014.trainable.sharedui.resources.quick_add_set
import com.emanuel5014.trainable.sharedui.resources.remove_set
import com.emanuel5014.trainable.sharedui.resources.remove_set_confirm
import com.emanuel5014.trainable.sharedui.resources.reps_done_label
import com.emanuel5014.trainable.sharedui.resources.starting_reps_last_workout
import com.emanuel5014.trainable.sharedui.resources.starting_reps_routine
import com.emanuel5014.trainable.sharedui.resources.time_weight_finish_set
import com.emanuel5014.trainable.sharedui.resources.time_weight_reset_timer
import com.emanuel5014.trainable.sharedui.resources.total_reps_progress
import com.emanuel5014.trainable.ui.components.GroupPosition
import com.emanuel5014.trainable.ui.components.LocalExercisePlatformUi
import com.emanuel5014.trainable.ui.components.LocalPrescriptionText
import com.emanuel5014.trainable.ui.components.SegmentedShapes
import com.emanuel5014.trainable.ui.components.SetLogRow
import com.emanuel5014.trainable.ui.components.motion.WorkoutMotion
import com.emanuel5014.trainable.ui.guide.GuideTip
import com.emanuel5014.trainable.ui.guide.guideAnchor
import com.emanuel5014.trainable.ui.redesign.IntStrip
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignConfirm
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetRoundButton
import com.emanuel5014.trainable.ui.redesign.TimerRing
import com.emanuel5014.trainable.ui.redesign.redesignButton
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.screens.onboarding.rememberReduceMotion
import com.emanuel5014.trainable.ui.theme.ResponsiveSize
import com.emanuel5014.trainable.ui.util.uppercaseUi
import com.emanuel5014.trainable.util.WeightUnitConverter
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import org.jetbrains.compose.resources.stringResource

/** Between the card of a block and the one before it. */
private val BlockGap = 18.dp

/** The sets of a strength or timed exercise, one card per block, with the large media card and the room for the hub below. */
@Composable
fun ColumnScope.SetList(
    targetExState: WorkoutExerciseState,
    targetIndex: Int,
    targetActiveSetIndex: Int,
    exerciseListState: LazyListState,
    expandedSetIndex: Int?,
    onExpandedSetIndexChange: (Int?) -> Unit,
    largeMediaFile: String?,
    largeMediaVisible: Boolean,
    freeMediaPx: Int,
    hubHeightPx: Int,
    isExerciseCompleted: Boolean,
    state: WorkoutState,
    ui: WorkoutScreenUiState,
    viewModel: WorkoutModel,
    languageCode: String,
    prescriptionLabels: PrescriptionLabels
) {
    val colors = rememberRedesignColors()
    val localDensity = LocalDensity.current
    val prescriptionText = LocalPrescriptionText.current
    val haptic = LocalHapticFeedback.current
    // The sets of a block are one card: where each stands in its block decides its corners
    val positions = remember(targetExState.sets, targetExState.isAdvanced) {
        SegmentedShapes.positions(
            targetExState.sets.map { if (targetExState.isAdvanced) it.isExtra to it.prescription?.blockIndex else null }
        )
    }
    val editable = remember(targetExState.sets, targetExState.blocks) { ProgramEditing.percentBlocksToDo(targetExState.sets, targetExState.blocks) }
    // Once the sets have come in, those scrolled into view later do not
    val turn = LocalPageTurn.current
    // Taking the place of another exercise they come in from the side with it instead
    val still = rememberReduceMotion() || remember(targetIndex) { turn?.turned == true }
    var entered by remember(targetIndex) { mutableStateOf(still) }
    LaunchedEffect(targetIndex) {
        delay(STAGGERED_ROWS * STAGGER_MS + 450)
        entered = true
    }
    var removing by remember(targetIndex) { mutableStateOf<Int?>(null) }
    removing?.let { index ->
        RedesignConfirm(
            stringResource(Res.string.remove_set), stringResource(Res.string.remove_set_confirm), stringResource(Res.string.delete), colors,
            { removing = null }, danger = true
        ) {
            ui.editingSetIndex = null
            viewModel.removeSetFromExercise(targetIndex, index)
            removing = null
        }
    }
    val page = workoutColors()
    val frosted = LocalCardGlass.current != null
    // How tall the title over the first set of each block is: the card of the block starts under it
    val titles = remember(targetIndex) { mutableStateMapOf<Int, Int>() }
    // The cards are behind the list, not in it: what it does past its ends takes them too
    val overscroll = rememberOverscrollEffect()
    Box(Modifier.weight(1f).fillMaxWidth().turning(2).clipToBounds().overscroll(overscroll)) {
        LazyColumn(
            state = exerciseListState,
            modifier = Modifier.fillMaxSize(),
            overscrollEffect = overscroll?.withoutVisualEffect(),
            contentPadding = pagePadding(top = 0.dp, bottom = 24.dp)
        ) {
            itemsIndexed(targetExState.sets) { index, set ->
                val isActive = index == targetActiveSetIndex && !set.isCompleted
                val position = positions.getOrNull(index) ?: GroupPosition(0, 1)
                // The first sets of an exercise come in one after the other, a little apart, when it appears
                val animateIn = remember { !entered }
                val enter = remember { Animatable(if (animateIn && index < STAGGERED_ROWS) 0f else 1f) }
                LaunchedEffect(Unit) {
                    if (enter.value < 1f) {
                        delay(index * STAGGER_MS)
                        enter.animateTo(1f, WorkoutMotion.spatial())
                    }
                }
                Column(
                    modifier = Modifier.graphicsLayer {
                        translationY = (1f - enter.value) * 24.dp.toPx()
                        alpha = enter.value.coerceIn(0f, 1f)
                    }
                ) {
                    val isExpanded = targetExState.isTimed && (expandedSetIndex == index) && !set.isCompleted
                    val plan = set.prescription
                    val compared = if (state.compareReps) targetExState.comparedRepsOf(set, state.repsFromLast) else null
                    if (targetExState.isAdvanced && position.index == 0) BlockTitle(
                        targetExState, set, prescriptionLabels, colors, Modifier.onSizeChanged { titles[index] = it.height }.padding(top = if (index == 0) 0.dp else BlockGap, bottom = 8.dp),
                        // The load of a block that still has sets to do can be moved from its title
                        onEditLoad = plan?.blockIndex?.takeIf { it in editable }?.let { block -> { ui.loadSheetFor = targetIndex to block } }
                    )
                    SetLogRow(
                        onCard = frosted,
                        comparedReps = compared?.reps,
                        comparedRepsLabel = compared?.let { stringResource(if (it.fromRoutine) Res.string.starting_reps_routine else Res.string.starting_reps_last_workout) },
                        modifier = Modifier.guideAnchor(GuideTip.WorkoutSetRow, enabled = index == 0 && targetIndex == state.currentExerciseIndex),
                        position = position,
                        previousDone = position.index > 0 && targetExState.sets.getOrNull(index - 1)?.isCompleted == true,
                        nextLit = targetExState.sets.getOrNull(index + 1)?.let { next ->
                            (index + 1 == targetActiveSetIndex && !next.isCompleted) || (ui.editingSetIndex == index + 1 && targetIndex == state.currentExerciseIndex)
                        } == true,
                        repsLabel = if (set.isAmrap) stringResource(Res.string.max_label) else null,
                        intensityBadge = plan?.let { PrescriptionFormatter.intensity(it.intensityType, it.intensityValue, prescriptionLabels) }
                            ?.takeIf { plan.intensityType == IntensityType.PERCENT || plan.intensityType == IntensityType.RPE },
                        badges = buildList {
                            // The goal of a rep range stays visible until the set is done
                            if (!set.isCompleted) set.repsRange?.let { add(it.text) }
                            if (set.isAmrap && set.isCompleted) add(stringResource(Res.string.max_label))
                            plan?.techniques?.forEach { add(prescriptionText.technique(it)) }
                            set.rpe?.let { add(prescriptionText.rpeBadge(it, state.rpeScale)) }
                            if (set.isExtra) add(stringResource(Res.string.extra_badge))
                            // A deload set at its share of last time: what the last normal workout did, on the set to do now
                            val normalKg = set.previousWeight
                            if (state.isDeload && isActive && normalKg != null && normalKg > 0f && normalKg != set.weight) {
                                val load = WeightUnitConverter.formatWithUnit(WeightUnitConverter.convertDisplay(normalKg, state.weightUnit), state.weightUnit)
                                add(stringResource(Res.string.deload_last_normal, load + set.previousReps?.let { " × $it" }.orEmpty()))
                            }
                            // How the set really went: parts after short pauses, help, partials, technique as done
                            addAll(prescriptionText.performanceBadges(set.repParts, set.pauses, set.assistedReps, set.partialReps, set.performedTechniques))
                        },
                        setNumber = set.setNumber,
                        weight = set.weight,
                        reps = set.reps,
                        note = set.note,
                        isWarmup = set.isWarmup,
                        isCompleted = set.isCompleted,
                        onToggleComplete = {
                            if (set.isAmrap && !set.isCompleted && index == targetActiveSetIndex) {
                                // AMRAP: reps must be entered before logging
                                ui.isEditingValues = true
                            } else if (targetExState.isTimed && !set.isCompleted) {
                                viewModel.skipTimerAndLogSet(targetIndex, index, set.weight, set.timeSeconds ?: targetExState.timeTargetSeconds ?: 45)
                            } else {
                                viewModel.toggleSetComplete(targetIndex, index)
                            }
                        },
                        onNoteChange = { viewModel.updateSetNote(targetIndex, index, it) },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            removing = index
                        },
                        onEditValues = {
                            ui.editingSetIndex = null
                            ui.isEditingValues = !ui.isEditingValues
                        },
                        // A tap on the row edits that set in place, done or still to do; the circle
                        // on the right is what checks and unchecks it
                        onEdit = {
                            ui.editingSetIndex = if (ui.editingSetIndex == index) null else index
                            ui.isEditingValues = false
                        },
                        isEditing = ui.editingSetIndex == index && targetIndex == state.currentExerciseIndex,
                        isActive = isActive,
                        weightUnit = state.weightUnit,
                        previousNote = set.previousNote,
                        timeSeconds = set.timeSeconds,
                        isExpanded = isExpanded,
                        isTimeAndReps = set.isTimeAndReps,
                        onToggleExpanded = if (targetExState.isTimed && !set.isCompleted) {
                            { onExpandedSetIndexChange(if (expandedSetIndex == index) null else index) }
                        } else null,
                        expandedContent = if (isExpanded) {
                            { SetTimerPanel(targetExState, targetIndex, index, set, index == targetActiveSetIndex, state, viewModel, colors) }
                        } else null
                    )
                }
            }
            if (targetExState.isAdvanced || state.allowsExerciseChanges) item(key = "set_actions") {
                // Short labels side by side, and the way to organise the exercises: the same in a quick workout and in a
                // routine with inline changes on
                Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (targetExState.isAdvanced) ListButton(Icons.Rounded.Add, stringResource(Res.string.add_extra_set), page, Modifier.fillMaxWidth()) {
                        viewModel.addExtraSet(targetIndex)
                    }
                    if (state.allowsExerciseChanges) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ListButton(Icons.Rounded.Add, stringResource(Res.string.quick_add_set), page, Modifier.weight(1f)) { viewModel.addSetToExercise(targetIndex) }
                        // A dumbbell, so it never reads as the "+" of a set next to it
                        ListButton(Icons.Rounded.FitnessCenter, stringResource(Res.string.quick_add_exercise), page, Modifier.weight(1f)) {
                            ui.showAddExerciseSheet = true
                        }
                        ListButton(Icons.Rounded.SwapVert, null, page, Modifier.size(44.dp), stringResource(Res.string.organize_exercises)) {
                            ui.showOrganizeSheet = true
                        }
                    }
                }
            }
            if (largeMediaFile != null) {
                item(key = MEDIA_CARD_KEY) {
                    val targetHeight = if (largeMediaVisible) with(localDensity) { freeMediaPx.toDp() } else 0.dp
                    val cardHeight by animateDpAsState(targetHeight, label = "exerciseMediaCardHeight")
                    if (cardHeight > 0.dp) {
                        LocalExercisePlatformUi.current.MediaCard(
                            fileName = largeMediaFile,
                            onOpen = {
                                ui.mediaViewer = targetExState.exercise.id to
                                    ExerciseTranslations.translate(targetExState.exercise.nome, languageCode)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(cardHeight)
                        )
                    }
                }
            }
            item(key = "hub_spacer") {
                // The list ends above the hub, whatever step it is on: with the large media card
                // exactly above it, otherwise with a little air
                val hubSpacer = when {
                    largeMediaVisible -> with(localDensity) { hubHeightPx.toDp() }
                    hubHeightPx > 0 -> with(localDensity) { hubHeightPx.toDp() } + 16.dp
                    ResponsiveSize.isShortHeight -> 220.dp
                    else -> 280.dp
                }
                Spacer(modifier = Modifier.height(hubSpacer)) // Space for the dynamic hub
            }
        }
        if (frosted) positions.forEachIndexed { index, position ->
            if (position.index == 0) BlockCard(exerciseListState, index, index + position.count - 1, { titles[index] ?: 0 }, page.cardMid, still)
        }
    }
}

/**
 * The card of a block behind its sets, from the one at [first] to the one at [last], frosted whole: frosting each row
 * would show where they meet. Placed after the list, so it is measured knowing where the list has put them.
 */
@Composable
private fun BlockCard(list: LazyListState, first: Int, last: Int, title: () -> Int, body: Color, still: Boolean) {
    val enter = remember { Animatable(if (still) 1f else 0f) }
    LaunchedEffect(Unit) { if (enter.value < 1f) enter.animateTo(1f, WorkoutMotion.spatial()) }
    val sides = pagePadding(top = 0.dp, bottom = 0.dp)
    Box(
        Modifier
            .zIndex(-1f)
            .layout { measurable, constraints ->
                val info = list.layoutInfo
                val start = info.visibleItemsInfo.firstOrNull { it.index == first }
                val end = info.visibleItemsInfo.firstOrNull { it.index == last }
                // Past the edges of the list as far as its corners cannot be seen
                val beyond = SetCardRadius.roundToPx() * 2
                val top = start?.let { it.offset + title() } ?: -beyond
                val bottom = end?.let { it.offset + it.size } ?: (info.viewportEndOffset + beyond)
                val left = sides.calculateLeftPadding(layoutDirection).roundToPx()
                val right = sides.calculateRightPadding(layoutDirection).roundToPx()
                if (bottom <= top || info.visibleItemsInfo.none { it.index in first..last }) return@layout layout(0, 0) {}
                val card = measurable.measure(Constraints.fixed(constraints.maxWidth - left - right, bottom - top))
                layout(0, 0) { card.place(left, top) }
            }
            .graphicsLayer {
                translationY = (1f - enter.value) * 24.dp.toPx()
                alpha = enter.value.coerceIn(0f, 1f)
            }
            .redesignSurface(RoundedCornerShape(SetCardRadius), body)
    )
}

/** The title over the card of a block: what it prescribes, how far its total reps are, and its note. */
@Composable
private fun BlockTitle(
    exercise: WorkoutExerciseState,
    set: WorkoutSetState,
    labels: PrescriptionLabels,
    colors: RedesignColors,
    modifier: Modifier,
    onEditLoad: (() -> Unit)?
) {
    val text = LocalPrescriptionText.current
    val index = set.prescription?.blockIndex
    val block = index?.let { exercise.blocks.getOrNull(it) }
    val title = when {
        block != null -> stringResource(
            Res.string.block_header, index + 1,
            (listOf(PrescriptionFormatter.headline(block, labels)) + block.techniques.map { text.technique(it) }).joinToString(" · ")
        )
        set.isExtra -> stringResource(Res.string.extra_badge)
        else -> return
    }
    Column(modifier.padding(start = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = if (onEditLoad != null) Modifier.redesignPress(role = Role.Button, onClick = onEditLoad).heightIn(min = 40.dp) else Modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                if (colors.material) title else title.uppercaseUi(), fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.ExtraBold,
                letterSpacing = if (colors.material) 0.1.sp else 0.8.sp, color = colors.onVariant, modifier = Modifier.weight(1f, fill = false)
            )
            if (onEditLoad != null) Box(Modifier.size(28.dp).background(colors.cardHigh, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Tune, contentDescription = stringResource(Res.string.load_sheet_title), tint = colors.on, modifier = Modifier.size(16.dp))
            }
        }
        if (block?.repMode == RepMode.TOTAL) {
            val total = block.totalReps ?: 0
            val done = exercise.sets.filter { it.prescription?.blockIndex == index && it.isCompleted }.sumOf { it.reps }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.weight(1f)) {
                    val fraction by animateFloatAsState(if (total > 0) done.toFloat() / total else 0f, tween(RedesignMotion.PAGE), label = "totalReps")
                    ProgressLine({ fraction }, colors, moving = false, height = 6.dp)
                }
                Text(
                    stringResource(Res.string.total_reps_progress, done, total), fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.ExtraBold,
                    color = colors.on
                )
            }
        }
        block?.note?.let { Text(it, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, color = colors.onVariant) }
    }
}

/** The clock of a timed set, opened under its row: the ring with the button in it, the reps done in it, and the way to end it. */
@Composable
private fun SetTimerPanel(
    exercise: WorkoutExerciseState,
    exerciseIndex: Int,
    index: Int,
    set: WorkoutSetState,
    isActive: Boolean,
    state: WorkoutState,
    viewModel: WorkoutModel,
    colors: RedesignColors
) {
    val haptic = LocalHapticFeedback.current
    val buzz = { if (state.hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
    val target = set.timeSeconds ?: exercise.timeTargetSeconds ?: 45
    val seconds = if (isActive) state.setTimerSeconds else 0
    val running = isActive && state.setTimerRunning
    val reached = target > 0 && seconds >= target
    Column(
        modifier = Modifier.fillMaxWidth().background(colors.track, RoundedCornerShape(20.dp)).padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TimerRing(if (target > 0) seconds.toFloat() / target else 0f, 132.dp, 8.dp, colors, Modifier.padding(top = 4.dp), moving = running) {
            if (state.autoStopTimeWeightAtTarget && reached) Box(Modifier.size(80.dp).background(colors.done, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.ThumbUp, contentDescription = null, tint = colors.onDone, modifier = Modifier.size(34.dp))
            } else TimerToggle(running, {
                buzz()
                if (running) viewModel.pauseSetTimer() else viewModel.startSetTimer()
            }, colors)
        }
        Row {
            Text(
                workoutTime(seconds / 60, seconds % 60, paddedMinutes = true), fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.ExtraBold,
                style = LocalTextStyle.current.merge(fontFeatureSettings = "tnum"), color = colors.on, modifier = Modifier.alignByBaseline()
            )
            Text(
                " / " + workoutTime(target / 60, target % 60, paddedMinutes = true), fontSize = 17.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold,
                color = colors.onVariant, modifier = Modifier.alignByBaseline()
            )
        }
        // What was done in the interval: counted while the clock runs, fixed up once it stops
        if (set.isTimeAndReps) IntStrip(stringResource(Res.string.reps_done_label), set.reps, 0..TimeAndReps.MAX_REPS, colors) {
            viewModel.updateSetReps(exerciseIndex, index, it)
        }
        if (running || (isActive && state.setTimerPaused) || seconds > 0) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SheetRoundButton(Icons.Rounded.Replay, stringResource(Res.string.time_weight_reset_timer), colors, size = 48.dp) {
                viewModel.resetSetTimer()
            }
            SheetButton(stringResource(Res.string.time_weight_finish_set), colors, Modifier.weight(1f), icon = Icons.Rounded.Check, main = true, height = 48.dp) {
                viewModel.finishSetTimer(exerciseIndex, index, set.weight)
            }
        }
    }
}

/** A quiet pill under the sets; without a [label] only its icon. */
@Composable
internal fun ListButton(icon: ImageVector, label: String?, colors: RedesignColors, modifier: Modifier, description: String? = null, onClick: () -> Unit) = Row(
    modifier = modifier.heightIn(min = 44.dp).redesignButton(CircleShape, colors.cardHigh, frosted = true, onClick = onClick).padding(horizontal = 10.dp),
    horizontalArrangement = Arrangement.Center,
    verticalAlignment = Alignment.CenterVertically
) {
    Icon(icon, contentDescription = description, tint = colors.on, modifier = Modifier.size(20.dp))
    if (label != null) Text(
        label, fontSize = 15.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold, color = colors.on, maxLines = 1, overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(start = 8.dp)
    )
}

/** How many sets come in one after the other, and how long each one waits for the one before. */
private const val STAGGERED_ROWS = 6
private const val STAGGER_MS = 25L
