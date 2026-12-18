package com.emanuel5014.trainable.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.data.local.entity.ExerciseEntity
import com.emanuel5014.trainable.domain.exercise.ExerciseForm
import com.emanuel5014.trainable.domain.exercise.ExercisePickerFilter
import com.emanuel5014.trainable.domain.exercise.ExerciseTraits
import com.emanuel5014.trainable.domain.exercise.SuggestedExercise
import com.emanuel5014.trainable.domain.exercise.TraitFilter
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.all_cardio
import com.emanuel5014.trainable.sharedui.resources.all_categories
import com.emanuel5014.trainable.sharedui.resources.all_exercises_header
import com.emanuel5014.trainable.sharedui.resources.choose_from_library
import com.emanuel5014.trainable.sharedui.resources.create_cardio_exercise
import com.emanuel5014.trainable.sharedui.resources.days_ago
import com.emanuel5014.trainable.sharedui.resources.filter_custom
import com.emanuel5014.trainable.sharedui.resources.filter_favorites
import com.emanuel5014.trainable.sharedui.resources.new_exercise
import com.emanuel5014.trainable.sharedui.resources.select_activity
import com.emanuel5014.trainable.sharedui.resources.select_exercise
import com.emanuel5014.trainable.sharedui.resources.suggested
import com.emanuel5014.trainable.sharedui.resources.today
import com.emanuel5014.trainable.sharedui.resources.which_cardio
import com.emanuel5014.trainable.ui.redesign.FieldLabel
import com.emanuel5014.trainable.ui.redesign.RedesignChip
import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.SheetTitle
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import kotlin.time.Clock
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExercisePickerBottomSheet(
    exercises: List<ExerciseEntity>,
    categories: List<String>,
    onExerciseSelected: (ExerciseEntity) -> Unit,
    onAddCustomExercise: (String, String, ExerciseTraits, (ExerciseEntity) -> Unit) -> Unit = { _, _, _, _ -> },
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    languageCode: String = "en",
    /** Only to choose one: no way to add, edit, delete or open the details of an exercise (e.g. picking what to merge into). */
    pickOnly: Boolean = false,
    /** Replaces the line under the title, e.g. to say what the choice is for. */
    hint: String? = null,
    /** Lists only this category (ignoring case), hides the category chips and fixes it in the create form. */
    lockedCategory: String? = null,
    /** Shown on top while the search is empty; only meant for the cardio entry. */
    suggested: List<SuggestedExercise> = emptyList(),
    /**
     * Asked before a new exercise is created from the form: a message refuses the name, and the form stays open with it
     * under the name until the name changes. Null creates at once.
     */
    refuseNewExercise: (suspend (name: String) -> String?)? = null
) {
    val platformUi = LocalExercisePlatformUi.current

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var showOnlyCustom by remember { mutableStateOf(false) }
    var showOnlyFavorites by remember { mutableStateOf(false) }
    var traitFilter by remember { mutableStateOf(TraitFilter.NONE) }
    var showAddCustomDialog by remember { mutableStateOf(false) }
    // What the create form starts with: the search that found nothing, or empty from the + button
    var newExerciseName by remember { mutableStateOf("") }
    // The name refused by [refuseNewExercise] and why, while the form is open; checking blocks a second confirm meanwhile
    var refusedName by remember { mutableStateOf<Pair<String, String>?>(null) }
    var checkingNewName by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var exerciseMediaToView by remember { mutableStateOf<ExerciseEntity?>(null) }
    var detailExerciseId by rememberSaveable { mutableStateOf<Int?>(null) }

    val locked = lockedCategory != null
    val filteredExercises = remember(exercises, searchQuery, selectedCategory, showOnlyCustom, showOnlyFavorites, languageCode, traitFilter, lockedCategory) {
        ExercisePickerFilter.apply(
            exercises, searchQuery, selectedCategory, showOnlyCustom, showOnlyFavorites, languageCode, traits = traitFilter
        ).filter { lockedCategory == null || it.categoria.equals(lockedCategory, ignoreCase = true) }
    }
    val shownSuggestions = if (searchQuery.isBlank()) suggested else emptyList()
    val nowMillis = remember { Clock.System.now().toEpochMilliseconds() }

    val showThumbnails = rememberShowExerciseThumbnails(exercises)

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
        if (ExercisePickerFilter.showFavoritesChip(exercises, emptySet(), showOnlyFavorites)) {
            add(ExerciseFilterOption(favoritesLabel, showOnlyFavorites) { showOnlyFavorites = !showOnlyFavorites })
        }
        if (!pickOnly) add(ExerciseFilterOption(customLabel, showOnlyCustom) { showOnlyCustom = !showOnlyCustom })
        if (!locked) categories.forEach { category ->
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
    // Favorites in a group of their own while nothing narrows the list (the filter puts them first anyway)
    val narrowed = searchQuery.isNotBlank() || selectedCategory != null || showOnlyCustom || showOnlyFavorites || traitFilter.isActive
    val favorites = if (narrowed || locked) emptyList() else filteredExercises.filter { it.isFavorite }
    val others = if (favorites.isEmpty()) filteredExercises else filteredExercises.filterNot { it.isFavorite }
    // Suggestions can arrive just after the sheet opens, above the rows already shown: back to the top to show them
    val hasSuggestions = shownSuggestions.isNotEmpty()
    LaunchedEffect(hasSuggestions) { if (hasSuggestions) listState.scrollToItem(0) }

    val colors = rememberRedesignColors()
    RedesignSheet(
        colors = colors,
        onDismiss = onDismiss,
        header = {
            SheetTitle(
                stringResource(if (locked) Res.string.select_activity else Res.string.select_exercise),
                stringResource(if (locked) Res.string.which_cardio else Res.string.choose_from_library), colors
            )
        },
        scrolls = false
    ) {
        val navigation = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        // As tall as the screen lets it, however few the results: the sheet must not jump while searching
        Box(Modifier.fillMaxSize()) {
            ExercisePickerSheetLayout(
                modifier = Modifier.fillMaxSize(),
                header = {
                    Column(Modifier.padding(bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // What is not the search makes way for the list while the keyboard is up
                        if (hint != null && !imeVisible) Text(
                            hint, fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium, color = colors.onVariant,
                            modifier = Modifier.padding(horizontal = 28.dp)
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
                        // Locked to one category there is nothing to filter by category: only favorites remain
                        AnimatedVisibility(visible = !imeVisible && (!locked || filterOptions.size > 1)) {
                            Row(
                                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) { filterOptions.forEach { RedesignChip(it.label, it.checked, colors, onClick = it.onClick) } }
                        }
                    }
                },
                list = {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxWidth().closeKeyboardOnTap(),
                        contentPadding = PaddingValues(
                            start = 20.dp, end = 20.dp, top = 8.dp, bottom = navigation + if (pickOnly) 20.dp else PickerFabClearance
                        )
                    ) {
                        @Composable
                        fun PickRow(exercise: ExerciseEntity, note: String? = null) = PickerExerciseRow(
                            exercise = exercise,
                            languageCode = languageCode,
                            colors = colors,
                            showThumbnail = showThumbnails,
                            onThumbnailClick = { exerciseMediaToView = exercise },
                            onInfoClick = if (pickOnly || !platformUi.hasExerciseDetail) null else { { detailExerciseId = exercise.id } },
                            note = note
                        ) {
                            onExerciseSelected(exercise)
                            onDismiss()
                        }
                        fun label(key: String, text: StringResource) =
                            item(key = key) { FieldLabel(stringResource(text), colors, Modifier.padding(bottom = 8.dp)) }
                        if (shownSuggestions.isNotEmpty()) {
                            label("suggested-header", Res.string.suggested)
                            sheetGroup(shownSuggestions, "suggested", { it.exercise.id }, colors) { s ->
                                val days = s.lastUsed?.let { daysBetween(it, nowMillis) }
                                PickRow(
                                    s.exercise,
                                    note = days?.let { if (it <= 0) stringResource(Res.string.today) else pluralStringResource(Res.plurals.days_ago, it, it) }
                                )
                            }
                            if (locked) label("all-header", Res.string.all_cardio)
                        }
                        if (favorites.isNotEmpty()) {
                            label("favorites-header", Res.string.filter_favorites)
                            sheetGroup(favorites, "favorite", { it.id }, colors) { PickRow(it) }
                            if (others.isNotEmpty()) label("others-header", Res.string.all_exercises_header)
                        }
                        if (filteredExercises.isEmpty()) {
                            item(key = "empty") {
                                ExerciseEmptyState(
                                    onReset = if (traitFilter.isActive) ({ traitFilter = TraitFilter.NONE }) else null,
                                    createName = searchQuery,
                                    onCreate = if (pickOnly) null else ({
                                        newExerciseName = searchQuery.trim()
                                        showAddCustomDialog = true
                                    })
                                )
                            }
                        }
                        sheetGroup(others, "all", { it.id }, colors) { PickRow(it) }
                    }
                },
                footer = {}
            )
            PickerCreateFab(
                label = stringResource(if (locked) Res.string.create_cardio_exercise else Res.string.new_exercise),
                visible = !imeVisible && !pickOnly,
                expanded = fabExpanded,
                onClick = {
                    newExerciseName = ""
                    showAddCustomDialog = true
                },
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = 16.dp + navigation)
            )
        }
    }

    if (showAddCustomDialog) {
        ExerciseFormDialog(
            title = stringResource(Res.string.new_exercise),
            categories = if (lockedCategory != null) listOf(lockedCategory) else categories,
            initial = ExerciseForm(name = newExerciseName, category = lockedCategory ?: selectedCategory.orEmpty()),
            existingExercises = platformUi.namesInUse(),
            languageCode = languageCode,
            nameRefusal = { typed -> refusedName?.takeIf { it.first == typed }?.second },
            onConfirm = { form ->
                fun create() {
                    onAddCustomExercise(form.name, form.category, ExerciseTraits(equipment = form.equipment)) { createdExercise ->
                        onExerciseSelected(createdExercise)
                        onDismiss()
                    }
                    refusedName = null
                    showAddCustomDialog = false
                }
                val check = refuseNewExercise
                if (check == null) create()
                else if (!checkingNewName) {
                    checkingNewName = true
                    scope.launch {
                        val refusal = try { check(form.name) } finally { checkingNewName = false }
                        if (refusal != null) refusedName = form.name to refusal else create()
                    }
                }
            },
            onDismiss = {
                refusedName = null
                showAddCustomDialog = false
            }
        )
    }

    platformUi.MediaPeek(exerciseMediaToView, languageCode) { exerciseMediaToView = null }
    detailExerciseId?.let { platformUi.ExerciseDetail(exerciseId = it, onDismiss = { detailExerciseId = null }) }

}

private const val DAY_MILLIS = 24L * 60 * 60 * 1000

private fun daysBetween(from: Long, to: Long): Int = ((to - from) / DAY_MILLIS).toInt()
