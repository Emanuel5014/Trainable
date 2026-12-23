package com.emanuel5014.trainable.ui.components

import androidx.compose.foundation.layout.navigationBars
import com.emanuel5014.trainable.ui.redesign.fadesUnderButtons
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.emanuel5014.trainable.ui.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.data.local.entity.ExerciseEntity
import com.emanuel5014.trainable.data.local.entity.TIME_AND_REPS
import com.emanuel5014.trainable.domain.exercise.ExerciseForm
import com.emanuel5014.trainable.domain.exercise.ExercisePickerFilter
import com.emanuel5014.trainable.domain.exercise.ExerciseTraits
import com.emanuel5014.trainable.domain.exercise.ExerciseTypeMemory
import com.emanuel5014.trainable.domain.exercise.TraitFilter
import com.emanuel5014.trainable.domain.prescription.PrescriptionBlock
import com.emanuel5014.trainable.domain.prescription.RepsDraft
import com.emanuel5014.trainable.domain.prescription.RepsTarget
import com.emanuel5014.trainable.domain.prescription.TimeAndReps
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.add_exercise
import com.emanuel5014.trainable.sharedui.resources.add_n_exercises
import com.emanuel5014.trainable.sharedui.resources.advanced_needs_block
import com.emanuel5014.trainable.sharedui.resources.all_categories
import com.emanuel5014.trainable.sharedui.resources.all_exercises_header
import com.emanuel5014.trainable.sharedui.resources.back
import com.emanuel5014.trainable.sharedui.resources.cancel
import com.emanuel5014.trainable.sharedui.resources.confirm
import com.emanuel5014.trainable.sharedui.resources.current_badge
import com.emanuel5014.trainable.sharedui.resources.exercise_type
import com.emanuel5014.trainable.sharedui.resources.filter_custom
import com.emanuel5014.trainable.sharedui.resources.filter_favorites
import com.emanuel5014.trainable.sharedui.resources.keep_prescription_on_swap
import com.emanuel5014.trainable.sharedui.resources.new_exercise
import com.emanuel5014.trainable.sharedui.resources.picker_same_category
import com.emanuel5014.trainable.sharedui.resources.quick_picker_hint
import com.emanuel5014.trainable.sharedui.resources.quick_picker_hint_selecting
import com.emanuel5014.trainable.sharedui.resources.quick_picker_title
import com.emanuel5014.trainable.sharedui.resources.recent_exercises
import com.emanuel5014.trainable.sharedui.resources.select_exercise
import com.emanuel5014.trainable.sharedui.resources.swap_exercise
import com.emanuel5014.trainable.sharedui.resources.swap_exercise_message
import com.emanuel5014.trainable.ui.redesign.FieldLabel
import com.emanuel5014.trainable.ui.redesign.RedesignChip
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetTitle
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.screens.routines.CardioFields
import com.emanuel5014.trainable.ui.screens.routines.RepsFields
import com.emanuel5014.trainable.ui.screens.routines.RestFields
import com.emanuel5014.trainable.ui.screens.routines.TimeAndRepsFields
import com.emanuel5014.trainable.ui.screens.routines.TimeFields
import com.emanuel5014.trainable.ui.screens.routines.TypeTiles
import com.emanuel5014.trainable.util.RestSeconds
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * How the picker adds exercises to a quick workout: a tap opens the usual sets, reps and rest, the clock of a row done
 * before opens "Which time to repeat?" (its last times, each added with one tap), and a long press starts picking several
 * (added together, in the order tapped, each as last time). Cardio keeps its own step (minutes and intervals).
 */
class QuickAddPicker(
    /** Exercise id -> when it was last done, cardio included: the most recent ones are listed first. */
    val lastDone: Map<Int, Long>,
    /** The note under an exercise ("4 days ago"); null for one never done. */
    val note: @Composable (exerciseId: Int) -> String?,
    /** Adds the exercises in this order; [typeFor] is the type each was last added with, the rest the last confirmed one. */
    val onAdd: (exercises: List<ExerciseEntity>, typeFor: (Int) -> String, restSeconds: Int?) -> Unit,
    /** The last times the exercise was done, newest first (see [PastTime]). */
    val pastTimes: suspend (ExerciseEntity) -> List<PastTime>,
    /** Adds the exercise like [time]; [type] and [restSeconds] stand in for what its sets cannot tell. */
    val onAddFrom: (exercise: ExerciseEntity, time: PastTime, type: String, restSeconds: Int?) -> Unit,
    /** The unit the past sets are written in. */
    val weightUnit: String
)

/** How many recently done exercises the quick workout picker lists on top. */
private const val RECENT_SHOWN = 6

/** How many exercises of the same muscle group the swap picker lists under the one being replaced. */
private const val SAME_CATEGORY_SHOWN = 6

@Composable
fun SwapExerciseBottomSheet(
    currentSets: Int,
    currentReps: String,
    availableExercises: List<ExerciseEntity>,
    languageCode: String,
    /** Receives the exercise, the sets, the reps (fixed, a range or one per set), the rest, the type and the target seconds. */
    onExerciseSelected: (ExerciseEntity, Int, RepsTarget, Int?, String, Int?) -> Unit,
    onAddCustomExercise: (String, String, ExerciseTraits, (ExerciseEntity) -> Unit) -> Unit,
    onDismiss: () -> Unit,
    isAdding: Boolean = false,
    categories: List<String>? = null,
    /** Receives the exercise, the minutes of each set, the rest in seconds and the number of sets. */
    onCardioExerciseSelected: ((ExerciseEntity, Int, Int?, Int) -> Unit)? = null,
    /** When set, an "Advanced" (%1RM / blocks) type is offered. Receives the blocks and the rest in seconds. */
    onAdvancedExerciseSelected: ((ExerciseEntity, List<PrescriptionBlock>, Int?) -> Unit)? = null,
    /** Prescription of the exercise being swapped, so the new one can keep it. */
    initialBlocks: List<PrescriptionBlock> = emptyList(),
    /** The exercise being replaced, marked in the list; none when an exercise is being added. */
    currentExerciseId: Int? = null,
    /** Top of the rep range of the exercise being replaced, so the new one starts from the same kind of reps. */
    currentRepsMax: Int? = null,
    /** Exercises that cannot be picked (the ones a screen that keys its list by exercise already has). */
    excludedExerciseIds: Set<Int> = emptySet(),
    /** When set, a picked cardio exercise is handed over at once (the sheet closes) instead of asking minutes and sets. */
    onCardioPicked: ((ExerciseEntity) -> Unit)? = null,
    /** When set, the picker adds to a quick workout with one tap (see [QuickAddPicker]). */
    quickAdd: QuickAddPicker? = null
) {
    val colors = rememberRedesignColors()
    // The exercise being set up, in a sheet over the list
    var settingUp by remember { mutableStateOf(false) }
    var selectedExercise by remember { mutableStateOf<ExerciseEntity?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }

    var showAddCustomDialog by remember { mutableStateOf(false) }
    // What the create form starts with: the search that found nothing, or empty from the + button
    var newExerciseName by remember { mutableStateOf("") }
    var showOnlyCustom by remember { mutableStateOf(false) }
    var showOnlyFavorites by remember { mutableStateOf(false) }
    var traitFilter by remember { mutableStateOf(TraitFilter.NONE) }
    var exerciseMediaToView by remember { mutableStateOf<ExerciseEntity?>(null) }
    var detailExerciseId by rememberSaveable { mutableStateOf<Int?>(null) }
    // The exercise whose "Which time to repeat?" is open
    var pastTimesFor by remember { mutableStateOf<ExerciseEntity?>(null) }

    fun pick(exercise: ExerciseEntity) {
        if (onCardioPicked != null && exercise.categoria.equals("Cardio", ignoreCase = true)) {
            onCardioPicked(exercise)
            onDismiss()
        } else {
            selectedExercise = exercise
            settingUp = true
        }
    }

    // The exercises picked together with a long press, in the order they were tapped
    var picked by remember { mutableStateOf(listOf<ExerciseEntity>()) }
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    fun ExerciseEntity.isCardioExercise() = categoria.equals("Cardio", ignoreCase = true)

    val filteredExercises = remember(
        availableExercises, searchQuery, selectedCategory, showOnlyCustom, showOnlyFavorites, languageCode, excludedExerciseIds, traitFilter
    ) {
        ExercisePickerFilter.apply(
            availableExercises, searchQuery, selectedCategory, showOnlyCustom, showOnlyFavorites, languageCode, excludedExerciseIds,
            traits = traitFilter
        )
    }

    val allCategories = categories ?: remember(availableExercises) {
        availableExercises.map { it.categoria }.distinct().sorted()
    }

    val showThumbnails = rememberShowExerciseThumbnails(availableExercises, excludedExerciseIds)

    // The rest last confirmed here; read while the lifter browses the list, so the slider of step 2 opens on it
    val memory = LocalExerciseAddMemory.current()
    val rememberedRest by memory.lastRestSeconds.collectAsState()
    // The type each exercise was last added with: step 2 opens the selector on it
    val rememberedTypes by memory.types.collectAsState()

    fun addNow(exercises: List<ExerciseEntity>) {
        quickAdd?.onAdd?.invoke(exercises, { id -> ExerciseTypeMemory.typeFor(rememberedTypes, id) }, rememberedRest)
        onDismiss()
    }

    /** A tap in the quick workout picker: asks the sets and reps, or (while picking several) puts it in or out of the pick. */
    fun quickTap(exercise: ExerciseEntity) {
        when {
            picked.isNotEmpty() -> if (!exercise.isCardioExercise()) {
                picked = if (picked.any { it.id == exercise.id }) picked.filterNot { it.id == exercise.id } else picked + exercise
            }
            else -> pick(exercise)
        }
    }

    fun quickLongPress(exercise: ExerciseEntity) {
        if (exercise.isCardioExercise()) return pick(exercise)
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        if (picked.none { it.id == exercise.id }) picked = picked + exercise
    }

    // Recently done exercises on top while nothing narrows the list
    val recentExercises = remember(quickAdd?.lastDone, availableExercises, excludedExerciseIds) {
        val lastDone = quickAdd?.lastDone.orEmpty()
        availableExercises.filter { it.id in lastDone && it.id !in excludedExerciseIds }
            .sortedByDescending { lastDone[it.id] }
            .take(RECENT_SHOWN)
    }

    val allLabel = stringResource(Res.string.all_categories)
    val favoritesLabel = stringResource(Res.string.filter_favorites)
    val customLabel = stringResource(Res.string.filter_custom)
    // A category can combine with the favorites or the custom ones, so each button is on by itself
    val filterOptions = buildList {
        add(
            ExerciseFilterOption(allLabel, selectedCategory == null && !showOnlyCustom && !showOnlyFavorites) {
                selectedCategory = null
                showOnlyCustom = false
                showOnlyFavorites = false
            }
        )
        if (ExercisePickerFilter.showFavoritesChip(availableExercises, excludedExerciseIds, showOnlyFavorites)) {
            add(ExerciseFilterOption(favoritesLabel, showOnlyFavorites) { showOnlyFavorites = !showOnlyFavorites })
        }
        add(ExerciseFilterOption(customLabel, showOnlyCustom) { showOnlyCustom = !showOnlyCustom })
        allCategories.forEach { category ->
            add(
                ExerciseFilterOption(ExerciseTranslations.translateCategory(category, languageCode), selectedCategory == category) {
                    selectedCategory = category
                }
            )
        }
    }

    val imeVisible = isKeyboardVisible
    val listState = rememberLazyListState()
    val fabExpanded by remember { derivedStateOf { !listState.canScrollBackward } }
    // Sections (current, same muscle, recent) only while nothing narrows the list
    val narrowed = searchQuery.isNotBlank() || selectedCategory != null || showOnlyCustom || showOnlyFavorites || traitFilter.isActive
    val currentExercise = remember(availableExercises, currentExerciseId, isAdding) {
        if (isAdding || currentExerciseId == null) null else availableExercises.firstOrNull { it.id == currentExerciseId }
    }
    // The recent ones load just after the sheet opens and go above the rows already shown: the list would stay on those
    // (rows keep their place by key), so it goes back to its top to show them
    val hasRecent = recentExercises.isNotEmpty()
    LaunchedEffect(hasRecent) { if (hasRecent) listState.scrollToItem(0) }

    RedesignSheet(
        colors = colors,
        onDismiss = onDismiss,
        header = {
            SheetTitle(
                stringResource(if (isAdding) Res.string.add_exercise else Res.string.swap_exercise),
                stringResource(if (quickAdd != null) Res.string.quick_picker_title else Res.string.select_exercise), colors
            )
        },
        scrolls = false
    ) {
        val navigation = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val hint = when {
            quickAdd != null -> stringResource(if (picked.isEmpty()) Res.string.quick_picker_hint else Res.string.quick_picker_hint_selecting)
            isAdding -> null
            else -> stringResource(Res.string.swap_exercise_message)
        }
        Box(Modifier.fillMaxSize()) {
            ExercisePickerSheetLayout(
                modifier = Modifier.fillMaxSize(),
                header = {
                    Column(Modifier.padding(bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // What is not the search makes way for the list while the keyboard is up
                        if (hint != null && !imeVisible) Text(
                            hint, fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium, color = colors.onVariant,
                            modifier = Modifier.padding(horizontal = 28.dp).animateContentSize(tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth))
                        )
                        PickerSearch(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            traitFilter = traitFilter,
                            onTraitFilterChange = { traitFilter = it },
                            resultCount = filteredExercises.size,
                            languageCode = languageCode,
                            colors = colors,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                        AnimatedVisibility(visible = !imeVisible) {
                            Row(
                                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) { filterOptions.forEach { RedesignChip(it.label, it.checked, colors, onClick = it.onClick) } }
                        }
                    }
                },
                list = {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxWidth().then(if (picked.isEmpty()) Modifier else Modifier.fadesUnderButtons(navigation)).closeKeyboardOnTap(),
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = navigation + PickerFabClearance)
                    ) {
                        @Composable
                        fun PickRow(exercise: ExerciseEntity) {
                            val place = picked.indexOfFirst { it.id == exercise.id }
                            PickerExerciseRow(
                                exercise = exercise,
                                languageCode = languageCode,
                                colors = colors,
                                showThumbnail = showThumbnails,
                                onThumbnailClick = { exerciseMediaToView = exercise },
                                onInfoClick = { detailExerciseId = exercise.id },
                                note = quickAdd?.note?.invoke(exercise.id),
                                mark = if (exercise.id == currentExerciseId) stringResource(Res.string.current_badge) else null,
                                // Only one done before has past times to repeat
                                onPastTimesClick = if (quickAdd != null && picked.isEmpty() && exercise.id in quickAdd.lastDone) {
                                    { pastTimesFor = exercise }
                                } else null,
                                selectionNumber = (place + 1).takeIf { place >= 0 },
                                onLongClick = if (quickAdd != null) ({ quickLongPress(exercise) }) else null
                            ) { if (quickAdd == null) pick(exercise) else quickTap(exercise) }
                        }
                        fun label(key: String, text: @Composable () -> String) = item(key = key) { FieldLabel(text(), colors, Modifier.padding(bottom = 8.dp)) }
                        val showRecent = quickAdd != null && recentExercises.isNotEmpty() && !narrowed
                        // Swapping: the exercise being replaced on top, then the others of its muscle group
                        val current = currentExercise.takeIf { !narrowed }
                        val sameCategory = if (current == null) emptyList() else filteredExercises
                            .filter { it.categoria == current.categoria && it.id != current.id }
                            .take(SAME_CATEGORY_SHOWN)
                        if (current != null) sheetGroup(listOf(current), "current", { it.id }, colors) { PickRow(it) }
                        if (sameCategory.isNotEmpty() && current != null) {
                            label("same-header") {
                                stringResource(Res.string.picker_same_category, ExerciseTranslations.translateCategory(current.categoria, languageCode))
                            }
                            sheetGroup(sameCategory, "same", { it.id }, colors) { PickRow(it) }
                        }
                        if (showRecent) {
                            label("recent-header") { stringResource(Res.string.recent_exercises) }
                            sheetGroup(recentExercises, "recent", { it.id }, colors) { PickRow(it) }
                        }
                        if (current != null || showRecent) label("all-header") { stringResource(Res.string.all_exercises_header) }
                        if (filteredExercises.isEmpty()) {
                            item(key = "empty") {
                                ExerciseEmptyState(
                                    onReset = if (traitFilter.isActive) ({ traitFilter = TraitFilter.NONE }) else null,
                                    createName = searchQuery,
                                    onCreate = {
                                        newExerciseName = searchQuery.trim()
                                        showAddCustomDialog = true
                                    }
                                )
                            }
                        }
                        // The exercise being replaced is already on top
                        val all = if (current == null) filteredExercises else filteredExercises.filter { it.id != current.id }
                        sheetGroup(all, "all", { it.id }, colors) { PickRow(it) }
                    }
                },
                footer = {}
            )
            PickerCreateFab(
                label = stringResource(Res.string.new_exercise),
                // Picking several, the add button at the bottom takes its place
                visible = !imeVisible && picked.isEmpty(),
                expanded = fabExpanded,
                onClick = {
                    newExerciseName = ""
                    showAddCustomDialog = true
                },
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = 16.dp + navigation)
            )
            androidx.compose.animation.AnimatedVisibility(
                picked.isNotEmpty(), Modifier.align(Alignment.BottomCenter),
                enter = fadeIn(tween(RedesignMotion.OPEN)) + slideInVertically(tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth)) { it / 2 },
                exit = fadeOut(tween(RedesignMotion.CLOSE)) + slideOutVertically(tween(RedesignMotion.CLOSE, easing = RedesignMotion.Smooth)) { it / 2 }
            ) {
                // Emptied, it goes away with the number it had
                var count by remember { mutableIntStateOf(1) }
                if (picked.isNotEmpty()) count = picked.size
                Row(
                    Modifier.fillMaxWidth().pointerInput(Unit) {}.padding(start = 20.dp, end = 20.dp, bottom = 16.dp + navigation),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SheetButton(stringResource(Res.string.cancel), colors, Modifier.weight(1f), height = 56.dp) { picked = emptyList() }
                    SheetButton(pluralStringResource(Res.plurals.add_n_exercises, count, count), colors, Modifier.weight(1.7f), main = true) { addNow(picked) }
                }
            }
        }
    }

    val setUp = selectedExercise
    if (settingUp && setUp != null) {
        val cardio = setUp.isCardioExercise() && onCardioExerciseSelected != null
        ExerciseSetupSheet(
            exercise = setUp,
            languageCode = languageCode,
            cardio = cardio,
            isAdding = isAdding,
            initialSets = if (cardio) 1 else currentSets,
            initialReps = currentReps,
            initialRepsMax = currentRepsMax,
            initialBlocks = initialBlocks,
            advancedOn = onAdvancedExerciseSelected != null && LocalAdvancedProgramming.current,
            initialType = ExerciseTypeMemory.typeFor(rememberedTypes, setUp.id),
            initialRest = rememberedRest ?: RestSeconds.DEFAULT,
            colors = colors,
            onCardio = { minutes, rest, sets ->
                memory.rememberRest(rest)
                onCardioExerciseSelected?.invoke(setUp, minutes, rest, sets)
                onDismiss()
            },
            onConfirm = { sets, reps, rest, type, seconds ->
                memory.rememberRest(rest)
                memory.rememberType(setUp.id, type)
                onExerciseSelected(setUp, sets, reps, rest, type, seconds)
                onDismiss()
            },
            onConfirmAdvanced = { blocks, rest ->
                memory.rememberRest(rest)
                onAdvancedExerciseSelected?.invoke(setUp, blocks, rest)
                onDismiss()
            },
            onDismiss = { settingUp = false }
        )
    }

    val platformUi = LocalExercisePlatformUi.current
    platformUi.MediaPeek(exerciseMediaToView, languageCode) { exerciseMediaToView = null }
    detailExerciseId?.let { platformUi.ExerciseDetail(exerciseId = it, onDismiss = { detailExerciseId = null }) }

    if (quickAdd != null) {
        pastTimesFor?.let { exercise ->
            val times by produceState<List<PastTime>?>(null, exercise.id) { value = quickAdd.pastTimes(exercise) }
            PastTimeSheet(
                exerciseName = ExerciseTranslations.translate(exercise.nome, languageCode),
                times = times,
                weightUnit = quickAdd.weightUnit,
                onAdd = { time ->
                    pastTimesFor = null
                    quickAdd.onAddFrom(exercise, time, ExerciseTypeMemory.typeFor(rememberedTypes, exercise.id), rememberedRest)
                    onDismiss()
                },
                onNewSets = {
                    pastTimesFor = null
                    pick(exercise)
                },
                onDetails = {
                    pastTimesFor = null
                    detailExerciseId = exercise.id
                },
                onDismiss = { pastTimesFor = null }
            )
        }
    }

    if (showAddCustomDialog) {
        ExerciseFormDialog(
            title = stringResource(Res.string.new_exercise),
            categories = allCategories,
            initial = ExerciseForm(name = newExerciseName, category = selectedCategory.orEmpty()),
            existingExercises = platformUi.namesInUse(),
            languageCode = languageCode,
            onConfirm = { form ->
                onAddCustomExercise(form.name, form.category, ExerciseTraits(equipment = form.equipment)) { createdExercise ->
                    when {
                        quickAdd == null || createdExercise.isCardioExercise() -> pick(createdExercise)
                        picked.isNotEmpty() -> picked = picked + createdExercise
                        else -> addNow(listOf(createdExercise))
                    }
                }
                showAddCustomDialog = false
            },
            onDismiss = { showAddCustomDialog = false }
        )
    }

}

/**
 * How the chosen exercise is done: sets and reps, timed sets or an advanced (%1RM) prescription, or the minutes of a
 * [cardio] one; and the rest. It opens over the list, which is still there when it closes.
 */
@Composable
private fun ExerciseSetupSheet(
    exercise: ExerciseEntity,
    languageCode: String,
    cardio: Boolean,
    isAdding: Boolean,
    initialSets: Int,
    initialReps: String,
    initialRepsMax: Int?,
    initialBlocks: List<PrescriptionBlock>,
    advancedOn: Boolean,
    /** The type the sheet opens on: the one this exercise was last added with. A swap that keeps a prescription opens on advanced. */
    initialType: String,
    /** The rest confirmed last time. */
    initialRest: Int,
    colors: RedesignColors,
    onCardio: (minutes: Int, rest: Int, sets: Int) -> Unit,
    onConfirm: (sets: Int, reps: RepsTarget, rest: Int, type: String, seconds: Int?) -> Unit,
    onConfirmAdvanced: (List<PrescriptionBlock>, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var type by remember { mutableStateOf(if (advancedOn && initialBlocks.isNotEmpty()) ADVANCED else initialType) }
    var sets by remember { mutableIntStateOf(initialSets.coerceAtLeast(1)) }
    // What the exercise had before ("45s" of a timed one is no reps: start from the usual 8)
    var reps by remember { mutableStateOf(RepsDraft.from(initialReps, initialRepsMax).takeIf { it.isValid } ?: RepsDraft()) }
    var seconds by remember { mutableIntStateOf(45) }
    var repsGoal by remember { mutableIntStateOf(TimeAndReps.goalOf(initialReps)) }
    var minutes by remember { mutableIntStateOf(20) }
    var rest by remember { mutableIntStateOf(initialRest) }
    var blocks by remember { mutableStateOf(mapOf(1 to initialBlocks)) }
    val name = ExerciseTranslations.translate(exercise.nome, languageCode)
    val showMessage = LocalShowMessage.current
    val needsBlock = stringResource(Res.string.advanced_needs_block)

    fun confirm() {
        when {
            cardio -> onCardio(minutes, rest, sets)
            type == ADVANCED -> blocks[1].orEmpty().let { if (it.isEmpty()) showMessage(needsBlock) else onConfirmAdvanced(it, rest) }
            type == TIME_AND_WEIGHT -> onConfirm(sets, RepsTarget("${seconds}s", null), rest, type, seconds)
            type == TIME_AND_REPS -> onConfirm(sets, RepsTarget(repsGoal.toString(), null), rest, type, seconds)
            else -> reps.target?.let { onConfirm(sets, it, rest, STRENGTH, null) }
        }
    }

    RedesignSheet(
        colors = colors,
        onDismiss = onDismiss,
        header = { SheetTitle(stringResource(if (isAdding) Res.string.add_exercise else Res.string.swap_exercise), name, colors) },
        footer = { close ->
            SheetButton(stringResource(Res.string.back), colors, Modifier.weight(1f), height = 56.dp, onClick = close)
            SheetButton(
                stringResource(Res.string.confirm), colors, Modifier.weight(1f), main = true, enabled = cardio || type != STRENGTH || reps.isValid,
                onClick = ::confirm
            )
        },
        spacing = 8.dp
    ) {
        if (!cardio) {
            if (!isAdding && initialBlocks.isNotEmpty() && advancedOn) Text(
                stringResource(Res.string.keep_prescription_on_swap), fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium,
                color = colors.onVariant, modifier = Modifier.padding(horizontal = 8.dp)
            )
            FieldLabel(stringResource(Res.string.exercise_type), colors)
            TypeTiles(type, advancedOn, colors) { to ->
                // The plain sets and reps become a first free block
                if (to == ADVANCED && blocks[1].isNullOrEmpty()) blocks = mapOf(1 to listOf(PrescriptionBlock(sets = sets, reps = reps.target?.repsTarget ?: "5")))
                type = to
            }
        }
        when {
            cardio -> CardioFields(minutes, sets, colors, onMinutes = { minutes = it }, onSets = { sets = it })
            type == ADVANCED -> AdvancedPrescriptionEditor(
                blocksByWeek = blocks, onBlocksByWeekChange = { blocks = it }, exerciseId = exercise.id, exerciseName = name, modifier = Modifier.padding(top = 8.dp)
            )
            type == TIME_AND_WEIGHT -> TimeFields(sets, seconds, colors, onSets = { sets = it }, onSeconds = { seconds = it })
            type == TIME_AND_REPS -> TimeAndRepsFields(
                sets, repsGoal, seconds, colors, onSets = { sets = it }, onReps = { repsGoal = it }, onSeconds = { seconds = it }
            )
            else -> RepsFields(reps, sets, colors, onReps = { reps = it }, onSets = { sets = it })
        }
        RestFields(rest, colors) { rest = it }
    }
}

private const val STRENGTH = "strength"
private const val TIME_AND_WEIGHT = "time_and_weight"
private const val ADVANCED = "advanced"
