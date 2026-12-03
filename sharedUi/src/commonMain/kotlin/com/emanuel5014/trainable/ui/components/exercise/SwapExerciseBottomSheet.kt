package com.emanuel5014.trainable.ui.components

import com.emanuel5014.trainable.domain.exercise.ExerciseTraits
import com.emanuel5014.trainable.domain.exercise.ExerciseForm
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.runtime.derivedStateOf
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.rememberLazyListState
import com.emanuel5014.trainable.data.local.entity.TIME_AND_REPS
import com.emanuel5014.trainable.domain.exercise.ExercisePickerFilter
import com.emanuel5014.trainable.domain.exercise.ExerciseTypeMemory
import com.emanuel5014.trainable.domain.exercise.TraitFilter
import com.emanuel5014.trainable.domain.prescription.TimeAndReps
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.verticalScroll
import com.emanuel5014.trainable.domain.prescription.PrescriptionBlock
import com.emanuel5014.trainable.domain.prescription.RepsDraft
import com.emanuel5014.trainable.domain.prescription.RepsTarget
import com.emanuel5014.trainable.ui.components.exercise.RepsEditor
import com.emanuel5014.trainable.ui.components.exercise.TimeAndRepsEditor
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import org.jetbrains.compose.resources.stringResource
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.current_badge
import com.emanuel5014.trainable.sharedui.resources.picker_same_category
import com.emanuel5014.trainable.sharedui.resources.add_n_exercises
import com.emanuel5014.trainable.sharedui.resources.all_exercises_header
import com.emanuel5014.trainable.sharedui.resources.cancel
import com.emanuel5014.trainable.sharedui.resources.quick_picker_hint
import com.emanuel5014.trainable.sharedui.resources.quick_picker_hint_selecting
import com.emanuel5014.trainable.sharedui.resources.quick_picker_title
import com.emanuel5014.trainable.sharedui.resources.recent_exercises
import org.jetbrains.compose.resources.pluralStringResource
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import com.emanuel5014.trainable.sharedui.resources.add_exercise
import com.emanuel5014.trainable.sharedui.resources.advanced_needs_block
import com.emanuel5014.trainable.sharedui.resources.all_categories
import com.emanuel5014.trainable.sharedui.resources.back
import com.emanuel5014.trainable.sharedui.resources.cardio_duration_slider
import com.emanuel5014.trainable.sharedui.resources.confirm
import com.emanuel5014.trainable.sharedui.resources.select_exercise
import com.emanuel5014.trainable.sharedui.resources.filter_custom
import com.emanuel5014.trainable.sharedui.resources.filter_favorites
import com.emanuel5014.trainable.sharedui.resources.keep_prescription_on_swap
import com.emanuel5014.trainable.sharedui.resources.new_exercise
import com.emanuel5014.trainable.sharedui.resources.rest_seconds
import com.emanuel5014.trainable.sharedui.resources.sets
import com.emanuel5014.trainable.sharedui.resources.swap_exercise
import com.emanuel5014.trainable.sharedui.resources.swap_exercise_message
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.data.local.entity.ExerciseEntity
import com.emanuel5014.trainable.ui.theme.Error
import com.emanuel5014.trainable.ui.theme.OnSurface
import com.emanuel5014.trainable.ui.theme.OnSurfaceVariant
import com.emanuel5014.trainable.ui.theme.Primary
import com.emanuel5014.trainable.ui.theme.ResponsiveSize
import com.emanuel5014.trainable.ui.theme.Shapes
import com.emanuel5014.trainable.ui.theme.Spacing
import com.emanuel5014.trainable.ui.theme.Surface
import com.emanuel5014.trainable.ui.theme.SurfaceContainer
import com.emanuel5014.trainable.ui.theme.SurfaceContainerHigh
import com.emanuel5014.trainable.ui.theme.SurfaceContainerHighest
import com.emanuel5014.trainable.ui.theme.rememberResponsiveSize
import com.emanuel5014.trainable.util.RestSeconds
import com.emanuel5014.trainable.ui.util.uppercaseUi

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

@OptIn(ExperimentalMaterial3Api::class)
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
    modifier: Modifier = Modifier,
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
    rememberResponsiveSize()

    var step by remember { mutableStateOf(1) }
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
            step = 2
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

    when (step) {
        1 -> {
            ModalBottomSheet(
                onDismissRequest = onDismiss,
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = Surface,
                contentWindowInsets = PickerSheetInsets,
                dragHandle = {
                    Box(
                        modifier = Modifier
                            .padding(vertical = 12.dp)
                            .size(width = 32.dp, height = 4.dp)
                            .clip(CircleShape)
                            .background(OnSurfaceVariant.copy(alpha = 0.4f))
                    )
                },
                modifier = modifier
            ) {
                val bottomInset = pickerBottomInset()
                Box {
                ExercisePickerSheetLayout(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ResponsiveSize.cardPadding),
                    header = {
                        Column {
                            // The title makes way for the list while the keyboard is up
                            AnimatedVisibility(visible = !imeVisible) {
                                Column {
                                    ExercisePickerHeader(
                                        eyebrow = stringResource(if (isAdding) Res.string.add_exercise else Res.string.swap_exercise),
                                        title = when {
                                            quickAdd != null -> stringResource(Res.string.quick_picker_title)
                                            // A list to pick from: the details come in the next step
                                            isAdding -> stringResource(Res.string.select_exercise)
                                            else -> stringResource(Res.string.swap_exercise_message)
                                        },
                                        hint = if (quickAdd == null) null else stringResource(
                                            if (picked.isEmpty()) Res.string.quick_picker_hint else Res.string.quick_picker_hint_selecting
                                        )
                                    )
                                    Spacer(modifier = Modifier.height(Spacing.medium))
                                }
                            }

                            ExerciseSearchWithTraitFilter(
                                query = searchQuery,
                                onQueryChange = { searchQuery = it },
                                traitFilter = traitFilter,
                                onTraitFilterChange = { traitFilter = it },
                                resultCount = filteredExercises.size,
                                languageCode = languageCode
                            )

                            AnimatedVisibility(visible = !imeVisible) {
                                Column {
                                    Spacer(modifier = Modifier.height(Spacing.small))
                                    ExerciseFilterBar(options = filterOptions)
                                }
                            }
                        }
                    },
                    list = {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxWidth().closeKeyboardOnTap(),
                            verticalArrangement = Arrangement.spacedBy(PickerRowGap),
                            contentPadding = PaddingValues(top = PickerListTop, bottom = if (picked.isEmpty()) bottomInset + PickerFabClearance else 0.dp)
                        ) {
                            @Composable
                            fun PickRow(exercise: ExerciseEntity, shape: Shape) {
                                if (quickAdd == null) {
                                    ExercisePickRow(
                                        exercise = exercise,
                                        languageCode = languageCode,
                                        onClick = { pick(exercise) },
                                        isSelected = exercise.id == selectedExercise?.id,
                                        isCurrent = exercise.id == currentExerciseId,
                                        showThumbnail = showThumbnails,
                                        onThumbnailClick = { exerciseMediaToView = exercise },
                                        onInfoClick = { detailExerciseId = exercise.id },
                                        shape = shape
                                    )
                                } else {
                                    val place = picked.indexOfFirst { it.id == exercise.id }
                                    ExercisePickRow(
                                        exercise = exercise,
                                        languageCode = languageCode,
                                        onClick = { quickTap(exercise) },
                                        onLongClick = { quickLongPress(exercise) },
                                        selectionNumber = (place + 1).takeIf { place >= 0 },
                                        showThumbnail = showThumbnails,
                                        onThumbnailClick = { exerciseMediaToView = exercise },
                                        onInfoClick = { detailExerciseId = exercise.id },
                                        // Only one done before has past times to repeat
                                        onPastTimesClick = if (picked.isEmpty() && exercise.id in quickAdd.lastDone) {
                                            { pastTimesFor = exercise }
                                        } else null,
                                        note = quickAdd.note(exercise.id),
                                        shape = shape
                                    )
                                }
                            }
                            val showRecent = quickAdd != null && recentExercises.isNotEmpty() && !narrowed
                            // Swapping: the exercise being replaced on top, then the others of its muscle group
                            val current = currentExercise.takeIf { !narrowed }
                            val sameCategory = if (current == null) emptyList() else filteredExercises
                                .filter { it.categoria == current.categoria && it.id != current.id }
                                .take(SAME_CATEGORY_SHOWN)
                            if (current != null) {
                                item(key = "current-header") { ExercisePickerSectionLabel(stringResource(Res.string.current_badge), first = true) }
                                pickerGroup(listOf(current), "current", { it.id }) { exercise, shape -> PickRow(exercise, shape) }
                            }
                            if (sameCategory.isNotEmpty() && current != null) {
                                item(key = "same-header") {
                                    ExercisePickerSectionLabel(
                                        stringResource(
                                            Res.string.picker_same_category,
                                            ExerciseTranslations.translateCategory(current.categoria, languageCode)
                                        )
                                    )
                                }
                                pickerGroup(sameCategory, "same", { it.id }) { exercise, shape -> PickRow(exercise, shape) }
                            }
                            if (showRecent) {
                                item(key = "recent-header") {
                                    ExercisePickerSectionLabel(stringResource(Res.string.recent_exercises), first = current == null)
                                }
                                pickerGroup(recentExercises, "recent", { it.id }) { exercise, shape -> PickRow(exercise, shape) }
                            }
                            if (current != null || showRecent) {
                                item(key = "all-header") { ExercisePickerSectionLabel(stringResource(Res.string.all_exercises_header)) }
                            }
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
                            pickerGroup(all, "all", { it.id }) { exercise, shape -> PickRow(exercise, shape) }
                        }
                    },
                    footer = {
                        // Picking several: the button that adds them takes the place of the custom-exercise one
                        if (quickAdd != null && picked.isNotEmpty()) {
                            Column(modifier = Modifier.padding(bottom = ResponsiveSize.cardPadding + bottomInset)) {
                                Spacer(modifier = Modifier.height(Spacing.medium))
                                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.medium), verticalAlignment = Alignment.CenterVertically) {
                                    GymButton(
                                        onClick = { picked = emptyList() },
                                        containerColor = SurfaceContainerHigh,
                                        contentColor = OnSurface
                                    ) {
                                        Text(stringResource(Res.string.cancel), fontWeight = FontWeight.ExtraBold)
                                    }
                                    GymButton(
                                        onClick = { addNow(picked) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null)
                                        Spacer(modifier = Modifier.width(Spacing.small))
                                        Text(
                                            pluralStringResource(Res.plurals.add_n_exercises, picked.size, picked.size).uppercaseUi(),
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }
                    }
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
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = ResponsiveSize.cardPadding, bottom = ResponsiveSize.cardPadding + bottomInset)
                )
                }
            }
        }
        2 -> {
            if (selectedExercise != null) {
                val isCardio = selectedExercise!!.categoria.equals("Cardio", ignoreCase = true)
                if (isCardio && onCardioExerciseSelected != null) {
                    SwapCardioConfigDialog(
                        exercise = selectedExercise!!,
                        languageCode = languageCode,
                        initialRestSeconds = rememberedRest ?: RestSeconds.DEFAULT,
                        onConfirm = { durationMinutes, rest, sets ->
                            rest?.let { memory.rememberRest(it) }
                            onCardioExerciseSelected(selectedExercise!!, durationMinutes, rest, sets)
                            onDismiss()
                        },
                        onBack = { step = 1 },
                        onDismiss = onDismiss,
                        isAdding = isAdding
                    )
                } else {
                    selectedExercise?.let { ex ->
                        SwapExerciseConfigSheet(
                            exercise = ex,
                            languageCode = languageCode,
                            initialSets = currentSets.toString(),
                            initialReps = currentReps,
                            initialRepsMax = currentRepsMax,
                            initialBlocks = initialBlocks,
                            advancedEnabled = onAdvancedExerciseSelected != null && LocalAdvancedProgramming.current,
                            initialType = ExerciseTypeMemory.typeFor(rememberedTypes, ex.id),
                            initialRestSeconds = rememberedRest ?: RestSeconds.DEFAULT,
                            onConfirm = { sets, reps, rest, exerciseType, durataTargetSec ->
                                rest?.let { memory.rememberRest(it) }
                                memory.rememberType(ex.id, exerciseType)
                                onExerciseSelected(ex, sets, reps, rest, exerciseType, durataTargetSec)
                                onDismiss()
                            },
                            onConfirmAdvanced = { blocks, rest ->
                                rest?.let { memory.rememberRest(it) }
                                onAdvancedExerciseSelected?.invoke(ex, blocks, rest)
                                onDismiss()
                            },
                            onBack = { step = 1 },
                            onDismiss = onDismiss,
                            isAdding = isAdding
                        )
                    }
                }
            }
        }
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
            showDescription = false,
            showEquipment = true,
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
 * Step 2 of adding / swapping an exercise: sets × reps, timed sets, or an advanced (%1RM) prescription.
 * A bottom sheet rather than a dialog so the advanced block editor has room to breathe.
 */
@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun SwapExerciseConfigSheet(
    exercise: ExerciseEntity,
    languageCode: String,
    initialSets: String,
    initialReps: String,
    initialRepsMax: Int?,
    initialBlocks: List<PrescriptionBlock>,
    advancedEnabled: Boolean,
    /** The type the selector opens on: the one this exercise was last added with. A swap that keeps a prescription opens on advanced. */
    initialType: String,
    /** The rest the slider opens on: the one confirmed last time. */
    initialRestSeconds: Int,
    onConfirm: (Int, RepsTarget, Int?, String, Int?) -> Unit,
    onConfirmAdvanced: (List<PrescriptionBlock>, Int?) -> Unit,
    onBack: () -> Unit,
    onDismiss: () -> Unit,
    isAdding: Boolean = false
) {
    var selectedExerciseType by remember {
        mutableStateOf(if (advancedEnabled && initialBlocks.isNotEmpty()) "advanced" else initialType)
    }
    var setsText by remember { mutableStateOf(initialSets) }
    // What the exercise had before ("45s" of a timed one is no reps: start from the usual 8)
    var repsDraft by remember { mutableStateOf(RepsDraft.from(initialReps, initialRepsMax).takeIf { it.isValid } ?: RepsDraft()) }
    var timeTargetSecondsText by remember { mutableStateOf("45") }
    var repsGoalText by remember { mutableStateOf(TimeAndReps.goalOf(initialReps).toString()) }
    var restText by remember { mutableStateOf(initialRestSeconds.toString()) }
    var advancedBlocks by remember { mutableStateOf(mapOf(1 to initialBlocks)) }

    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val hapticEnabled by LocalHapticsSetting.current.collectAsState(initial = true)
    val showMessage = LocalShowMessage.current
    val advancedNeedsBlock = stringResource(Res.string.advanced_needs_block)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Surface,
        contentColor = OnSurface,
        tonalElevation = 0.dp
    ) {
        SheetFormLayout {
            SheetFormBody(horizontalPadding = ResponsiveSize.cardPadding, spacing = Spacing.large) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.xtraSmall)) {
                    Text(
                        text = (if (isAdding) stringResource(Res.string.add_exercise) else stringResource(Res.string.swap_exercise)).uppercaseUi(),
                        style = MaterialTheme.typography.labelMedium,
                        color = Primary,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = ExerciseTranslations.translate(exercise.nome, languageCode),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = ResponsiveSize.responsiveFontSize(MaterialTheme.typography.headlineMedium.fontSize)
                        ),
                        color = OnSurface,
                        fontWeight = FontWeight.Black
                    )
                    if (!isAdding && initialBlocks.isNotEmpty() && advancedEnabled) {
                        Text(
                            text = stringResource(Res.string.keep_prescription_on_swap),
                            style = MaterialTheme.typography.bodySmall,
                            color = OnSurfaceVariant
                        )
                    }
                }

                ExerciseTypeSelector(
                    selectedType = selectedExerciseType,
                    showAdvanced = advancedEnabled,
                    onTypeSelected = { type ->
                        if (type == "advanced" && advancedBlocks[1].isNullOrEmpty()) {
                            // Carry the plain sets × reps over as a first free block
                            val sets = setsText.trim().toIntOrNull() ?: 3
                            val reps = repsDraft.target?.repsTarget ?: "5"
                            advancedBlocks = mapOf(1 to listOf(PrescriptionBlock(sets = sets, reps = reps)))
                        }
                        selectedExerciseType = type
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                when (selectedExerciseType) {
                    "advanced" -> AdvancedPrescriptionEditor(
                        blocksByWeek = advancedBlocks,
                        onBlocksByWeekChange = { advancedBlocks = it },
                        exerciseId = exercise.id,
                        exerciseName = ExerciseTranslations.translate(exercise.nome, languageCode)
                    )
                    "time_and_weight" -> {
                        GymInputField(
                            value = setsText,
                            onValueChange = { setsText = it },
                            label = stringResource(Res.string.sets),
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                        TargetSecondsSlider(
                            valueSeconds = timeTargetSecondsText.toIntOrNull() ?: 45,
                            onValueChange = { timeTargetSecondsText = it.toString() },
                            hapticEnabled = hapticEnabled,
                            haptic = haptic,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    TIME_AND_REPS -> TimeAndRepsEditor(
                        setsText = setsText,
                        onSetsChange = { setsText = it },
                        repsGoalText = repsGoalText,
                        onRepsGoalChange = { repsGoalText = it },
                        seconds = timeTargetSecondsText.toIntOrNull() ?: TimeAndReps.DEFAULT_SECONDS,
                        onSecondsChange = { timeTargetSecondsText = it.toString() },
                        hapticEnabled = hapticEnabled,
                        haptic = haptic,
                        modifier = Modifier.fillMaxWidth()
                    )
                    else -> RepsEditor(
                        draft = repsDraft,
                        onDraftChange = { repsDraft = it },
                        setsText = setsText,
                        onSetsChange = { setsText = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                RestSlider(
                    value = restText.toIntOrNull() ?: RestSeconds.DEFAULT,
                    onValueChange = { restText = it.toString() },
                    hapticEnabled = hapticEnabled,
                    haptic = haptic,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            SheetFormFooter(horizontalPadding = ResponsiveSize.cardPadding) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.medium)
                ) {
                    GymButton(
                        onClick = onBack,
                        modifier = Modifier.weight(1f),
                        containerColor = SurfaceContainerHigh,
                        contentColor = OnSurfaceVariant
                    ) {
                        Text(stringResource(Res.string.back).uppercaseUi(), fontWeight = FontWeight.ExtraBold)
                    }
                    GymButton(
                        onClick = {
                            val rest = restText.toIntOrNull()
                            when (selectedExerciseType) {
                                "advanced" -> {
                                    val blocks = advancedBlocks[1].orEmpty()
                                    if (blocks.isEmpty()) {
                                        showMessage(advancedNeedsBlock)
                                        return@GymButton
                                    }
                                    onConfirmAdvanced(blocks, rest)
                                }
                                "time_and_weight" -> {
                                    val sets = setsText.trim().toIntOrNull() ?: return@GymButton
                                    val targetSec = timeTargetSecondsText.trim().toIntOrNull() ?: 45
                                    onConfirm(sets, RepsTarget("${targetSec}s", null), rest, "time_and_weight", targetSec)
                                }
                                TIME_AND_REPS -> {
                                    val sets = setsText.trim().toIntOrNull() ?: return@GymButton
                                    val goal = TimeAndReps.parseGoal(repsGoalText) ?: return@GymButton
                                    val targetSec = timeTargetSecondsText.trim().toIntOrNull() ?: TimeAndReps.DEFAULT_SECONDS
                                    onConfirm(sets, RepsTarget(goal.toString(), null), rest, TIME_AND_REPS, targetSec)
                                }
                                else -> {
                                    val sets = setsText.trim().toIntOrNull() ?: return@GymButton
                                    val reps = repsDraft.target ?: return@GymButton
                                    onConfirm(sets, reps, rest, "strength", null)
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                        // Plain exercises need valid reps (a range with its top above its bottom, a list of numbers...)
                        enabled = when (selectedExerciseType) {
                            "strength" -> repsDraft.isValid
                            TIME_AND_REPS -> TimeAndReps.parseGoal(repsGoalText) != null
                            else -> true
                        }
                    ) {
                        Text(stringResource(Res.string.confirm).uppercaseUi(), fontWeight = FontWeight.Black)
                    }
                }
            }
        }
    }
}

@Composable
private fun SwapCardioConfigDialog(
    exercise: ExerciseEntity,
    languageCode: String,
    /** The rest the slider opens on: the one confirmed last time. */
    initialRestSeconds: Int,
    onConfirm: (minutes: Int, rest: Int?, sets: Int) -> Unit,
    onBack: () -> Unit,
    onDismiss: () -> Unit,
    isAdding: Boolean = false
) {
    var durationText by remember { mutableStateOf("20") }
    var setsText by remember { mutableStateOf("1") }
    var restText by remember { mutableStateOf(initialRestSeconds.toString()) }

    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val hapticEnabled by LocalHapticsSetting.current.collectAsState(initial = true)

    val durationSteps = listOf(5, 10, 15, 20, 25, 30, 45, 60, 90, 120)
    val durationMinutes = durationText.toIntOrNull() ?: 20
    val closestIndex = remember(durationMinutes) {
        durationSteps.indexOf(durationSteps.minByOrNull { kotlin.math.abs(it - durationMinutes) } ?: 20).coerceAtLeast(0)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Surface,
        title = {
            Text(
                text = if (isAdding) stringResource(Res.string.add_exercise) else stringResource(Res.string.swap_exercise),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    text = ExerciseTranslations.translate(exercise.nome, languageCode),
                    style = MaterialTheme.typography.titleMedium,
                    color = OnSurface
                )

                Text(
                    text = stringResource(Res.string.cardio_duration_slider),
                    style = MaterialTheme.typography.labelSmall,
                    color = OnSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${durationMinutes} min",
                        style = MaterialTheme.typography.titleMedium,
                        color = Primary,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                com.emanuel5014.trainable.ui.components.Slider(
                    value = closestIndex.toFloat(),
                    onValueChange = { rawValue ->
                        val index = kotlin.math.round(rawValue).toInt()
                        val clampedIndex = index.coerceIn(0, durationSteps.size - 1)
                        if (clampedIndex != closestIndex) {
                            if (hapticEnabled) haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                            durationText = durationSteps[clampedIndex].toString()
                        }
                    },
                    valueRange = 0f..(durationSteps.size - 1).toFloat(),
                    steps = durationSteps.size - 2,
                    colors = androidx.compose.material3.SliderDefaults.colors(
                        thumbColor = Primary,
                        activeTrackColor = Primary,
                        inactiveTrackColor = SurfaceContainerHighest
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                GymInputField(
                    value = setsText,
                    onValueChange = { setsText = it.filter { c -> c.isDigit() }.take(2) },
                    label = stringResource(Res.string.sets),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                RestSlider(
                    value = restText.toIntOrNull() ?: RestSeconds.DEFAULT,
                    onValueChange = { restText = it.toString() },
                    hapticEnabled = hapticEnabled,
                    haptic = haptic,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val duration = durationText.trim().toIntOrNull() ?: return@TextButton
                    val rest = restText.toIntOrNull()
                    onConfirm(duration, rest, (setsText.toIntOrNull() ?: 1).coerceIn(1, 20))
                }
            ) {
                Text(stringResource(Res.string.confirm), color = Primary, fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onBack) {
                Text(stringResource(Res.string.back), color = OnSurfaceVariant)
            }
        }
    )
}

@Composable
fun RestSlider(
    value: Int,
    onValueChange: (Int) -> Unit,
    hapticEnabled: Boolean,
    haptic: androidx.compose.ui.hapticfeedback.HapticFeedback,
    modifier: Modifier = Modifier,
    /** The values the slider moves through; the warmup leaves out 0. */
    steps: List<Int> = RestSeconds.EXERCISE_STEPS
) {
    val currentIndex = remember(value, steps) { steps.indexOf(value).coerceAtLeast(0) }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(Res.string.rest_seconds),
            style = MaterialTheme.typography.labelSmall,
            color = OnSurfaceVariant
        )
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${value}s",
                style = MaterialTheme.typography.titleMedium,
                color = Primary,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = formatRestTime(value),
                style = MaterialTheme.typography.labelSmall,
                color = OnSurfaceVariant
            )
        }
        
        com.emanuel5014.trainable.ui.components.Slider(
            value = currentIndex.toFloat(),
            onValueChange = { rawValue ->
                val index = kotlin.math.round(rawValue).toInt()
                val clampedIndex = index.coerceIn(0, steps.size - 1)
                if (clampedIndex != currentIndex) {
                    if (hapticEnabled) haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                    onValueChange(steps[clampedIndex])
                }
            },
            valueRange = 0f..(steps.size - 1).toFloat(),
            steps = steps.size - 2,
            colors = androidx.compose.material3.SliderDefaults.colors(
                thumbColor = Primary,
                activeTrackColor = Primary,
                inactiveTrackColor = SurfaceContainerHighest
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}
