package com.emanuel5014.trainable.ui.screens.exercises

import com.emanuel5014.trainable.ui.util.bodyPadding
import com.emanuel5014.trainable.ui.util.scrollEndInset
import com.emanuel5014.trainable.ui.util.plusBottom
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.all
import com.emanuel5014.trainable.sharedui.resources.back
import com.emanuel5014.trainable.sharedui.resources.cancel
import com.emanuel5014.trainable.sharedui.resources.exercise_media_count
import com.emanuel5014.trainable.sharedui.resources.exercise_media_desc
import com.emanuel5014.trainable.sharedui.resources.exercise_media_filter_hidden
import com.emanuel5014.trainable.sharedui.resources.exercise_media_filter_with
import com.emanuel5014.trainable.sharedui.resources.exercise_media_filter_without
import com.emanuel5014.trainable.sharedui.resources.exercise_media_large
import com.emanuel5014.trainable.sharedui.resources.exercise_media_large_desc
import com.emanuel5014.trainable.sharedui.resources.exercise_media_remove_all
import com.emanuel5014.trainable.sharedui.resources.exercise_media_remove_all_message
import com.emanuel5014.trainable.sharedui.resources.exercise_media_remove_all_title
import com.emanuel5014.trainable.sharedui.resources.exercise_media_show
import com.emanuel5014.trainable.sharedui.resources.exercises_title
import com.emanuel5014.trainable.sharedui.resources.filter_custom
import com.emanuel5014.trainable.sharedui.resources.filter_favorites
import com.emanuel5014.trainable.sharedui.resources.new_exercise
import com.emanuel5014.trainable.sharedui.resources.reset_exercise_names

import com.emanuel5014.trainable.ui.glass.actionGlass
import com.emanuel5014.trainable.ui.glass.actionGlassContainer
import com.emanuel5014.trainable.ui.glass.actionGlassElevation
import com.emanuel5014.trainable.ui.glass.actionGlassSource
import com.emanuel5014.trainable.ui.glass.rememberActionGlassSource
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.data.local.entity.ExerciseEntity
import com.emanuel5014.trainable.domain.exercise.ExerciseFilter
import com.emanuel5014.trainable.domain.exercise.ExerciseForm
import com.emanuel5014.trainable.domain.exercise.ExerciseListFilter
import com.emanuel5014.trainable.domain.exercise.ExerciseTraits
import com.emanuel5014.trainable.domain.exercise.TraitFilter
import com.emanuel5014.trainable.ui.components.exerciseRowEquipment
import com.emanuel5014.trainable.ui.components.ExerciseFormDialog
import com.emanuel5014.trainable.ui.components.ExerciseEmptyState
import com.emanuel5014.trainable.ui.components.closeKeyboardOnTap
import com.emanuel5014.trainable.ui.components.ExerciseFilterBar
import com.emanuel5014.trainable.ui.components.ExerciseFilterOption
import com.emanuel5014.trainable.ui.components.ExerciseSearchWithTraitFilter
import com.emanuel5014.trainable.ui.components.GymCard
import com.emanuel5014.trainable.ui.components.GymIconButton
import com.emanuel5014.trainable.ui.components.GymLoadingIndicator
import com.emanuel5014.trainable.ui.screens.settings.SettingsSwitch
import com.emanuel5014.trainable.ui.theme.Error
import com.emanuel5014.trainable.ui.theme.OnPrimary
import com.emanuel5014.trainable.ui.theme.OnSurface
import com.emanuel5014.trainable.ui.theme.OnSurfaceVariant
import com.emanuel5014.trainable.ui.theme.Primary
import com.emanuel5014.trainable.ui.theme.Shapes
import com.emanuel5014.trainable.ui.theme.Surface
import com.emanuel5014.trainable.ui.theme.SurfaceContainerHigh
import com.emanuel5014.trainable.ui.util.uppercaseUi

/**
 * Where the exercises are managed: the list with its filters, a way to create one, the media of each, and (further down)
 * the preset switch and the custom categories. Replaces the old media and customization screens.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalFoundationApi::class)
@Composable
fun ExercisesContent(
    onNavigateBack: () -> Unit,
    controller: ExercisesState
) {
    val exercises by controller.exercises.collectAsState()
    val categories by controller.categories.collectAsState()
    val namesInUse by controller.namesInUse.collectAsState()
    val mediaEnabled by controller.mediaEnabled.collectAsState()
    val largePreview by controller.largePreview.collectAsState()
    val languageCode by controller.languageCode.collectAsState()
    val editablePresets by controller.editablePresetExercises.collectAsState()
    val customCategories by controller.customCategories.collectAsState()

    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(ExerciseFilter.ALL) }
    var traitFilter by remember { mutableStateOf(TraitFilter.NONE) }
    var viewerExerciseId by rememberSaveable { mutableStateOf<Int?>(null) }
    var detailExerciseId by rememberSaveable { mutableStateOf<Int?>(null) }
    var showRemoveAll by remember { mutableStateOf(false) }
    var showNewExercise by remember { mutableStateOf(false) }
    // What the create form starts with: the search that found nothing, or empty from the + button
    var newExerciseName by remember { mutableStateOf("") }
    var showCategories by remember { mutableStateOf(false) }
    var showResetNames by remember { mutableStateOf(false) }
    val showMessage = com.emanuel5014.trainable.ui.components.LocalShowMessage.current
    val resetDoneText = stringResource(Res.string.reset_exercise_names)

    // A new exercise opens its detail, where the media is added
    LaunchedEffect(controller) { controller.createdExerciseId.collect { detailExerciseId = it } }

    val mediaUi = com.emanuel5014.trainable.ui.components.LocalExercisePlatformUi.current
    val pickMedia = mediaUi.rememberMediaPicker { exerciseId, uri -> controller.attach(exerciseId, uri) }
    mediaUi.ImportMessages(controller.messages)

    val all = exercises
    val library = remember(all) { all.orEmpty().filter { !it.isDeleted } }
    val hiddenCount = all.orEmpty().size - library.size
    val withMediaCount = library.count { it.mediaPath != null }
    val groups = remember(all, query, filter, languageCode, traitFilter) {
        ExerciseListFilter.groups(all.orEmpty(), query, filter, languageCode, traitFilter)
    }
    val listState = rememberLazyListState()
    // The button shrinks to its icon as soon as the list scrolls, like the start button of a routine
    val fabExpanded by remember { derivedStateOf { !listState.canScrollBackward } }

    viewerExerciseId?.let { exerciseId ->
        val exercise = all.orEmpty().firstOrNull { it.id == exerciseId }
        val mediaFile = exercise?.mediaPath
        // The file goes away when it is removed from the viewer: close it then
        LaunchedEffect(mediaFile) { if (mediaFile == null) viewerExerciseId = null }
        if (exercise != null && mediaFile != null) {
            mediaUi.MediaViewer(
                fileName = mediaFile,
                exerciseName = ExerciseTranslations.translate(exercise.nome, languageCode),
                onDismiss = { viewerExerciseId = null },
                onReplace = { pickMedia(exerciseId) },
                onRemove = { controller.remove(exerciseId) }
            )
        }
    }

    detailExerciseId?.let { exerciseId ->
        mediaUi.ExerciseDetail(exerciseId = exerciseId, onDismiss = { detailExerciseId = null })
    }

    if (showNewExercise) {
        ExerciseFormDialog(
            title = stringResource(Res.string.new_exercise),
            categories = categories,
            initial = ExerciseForm(name = newExerciseName),
            existingExercises = namesInUse,
            languageCode = languageCode,
            showTraits = true,
            onConfirm = { form ->
                showNewExercise = false
                controller.createExercise(form.name, form.category, form.description, ExerciseTraits(form.muscles, form.equipment))
            },
            onDismiss = { showNewExercise = false }
        )
    }

    if (showCategories) {
        CategoriesSheet(
            categories = customCategories,
            onAdd = controller::addCategory,
            onEdit = controller::updateCategory,
            onDelete = controller::deleteCategory,
            onDismiss = { showCategories = false }
        )
    }

    if (showResetNames) {
        ResetNamesDialog(
            onConfirm = {
                showResetNames = false
                controller.resetPresetExerciseNames {
                    showMessage(resetDoneText)
                }
            },
            onDismiss = { showResetNames = false }
        )
    }

    if (showRemoveAll) {
        AlertDialog(
            onDismissRequest = { showRemoveAll = false },
            containerColor = SurfaceContainerHigh,
            shape = Shapes.extraLarge,
            title = {
                Text(
                    stringResource(Res.string.exercise_media_remove_all_title),
                    fontWeight = FontWeight.ExtraBold,
                    color = OnSurface
                )
            },
            text = { Text(stringResource(Res.string.exercise_media_remove_all_message), color = OnSurfaceVariant) },
            confirmButton = {
                TextButton(onClick = {
                    showRemoveAll = false
                    controller.removeAll()
                }) {
                    Text(stringResource(Res.string.exercise_media_remove_all).uppercaseUi(), color = Error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveAll = false }) {
                    Text(stringResource(Res.string.cancel).uppercaseUi(), color = Primary)
                }
            }
        )
    }

    val actionGlass = rememberActionGlassSource()
    val newExerciseLabel = stringResource(Res.string.new_exercise)
    Scaffold(
        containerColor = Surface,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(Res.string.exercises_title),
                        fontWeight = FontWeight.Black,
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    Box(modifier = Modifier.padding(start = 8.dp)) {
                        GymIconButton(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            onClick = onNavigateBack,
                            containerColor = Color.Transparent,
                            contentColor = OnSurface,
                            description = stringResource(Res.string.back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Surface,
                    titleContentColor = OnSurface,
                    navigationIconContentColor = OnSurface
                )
            )
        },
        floatingActionButton = {
            // Not before the list is there: the name check of the form needs it
            if (all != null) ExtendedFloatingActionButton(
                onClick = {
                    newExerciseName = ""
                    showNewExercise = true
                },
                expanded = fabExpanded,
                // Shrunk to its icon, the button still says what it does
                icon = {
                    Icon(
                        Icons.Rounded.Add,
                        contentDescription = if (fabExpanded) null else stringResource(Res.string.new_exercise)
                    )
                },
                text = {
                    Text(
                        stringResource(Res.string.new_exercise),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                },
                containerColor = actionGlassContainer(actionGlass, Primary),
                contentColor = OnPrimary,
                shape = RoundedCornerShape(20.dp),
                elevation = actionGlassElevation(actionGlass),
                modifier = Modifier.actionGlass(actionGlass, Primary, cornerRadius = 20.dp)
                    .semantics { if (fabExpanded) contentDescription = newExerciseLabel }
            )
        }
    ) { paddingValues ->
        // On a wide screen the list keeps a readable width, centred
        Box(modifier = Modifier.fillMaxSize().actionGlassSource(actionGlass).padding(paddingValues.bodyPadding()), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxHeight()
                .imePadding()
                .closeKeyboardOnTap(),
            // Room at the bottom so the button never covers the last row
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 112.dp)
                .plusBottom(paddingValues.scrollEndInset()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "display_settings") {
                DisplaySettingsCard(
                    mediaEnabled = mediaEnabled,
                    largePreview = largePreview,
                    onMediaEnabledChange = controller::setMediaEnabled,
                    onLargePreviewChange = controller::setLargePreview,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            item(key = "personalization") {
                PersonalizationCard(
                    editablePresets = editablePresets,
                    onEditablePresetsChange = controller::setEditablePresetExercises,
                    onResetNames = { showResetNames = true },
                    onOpenCategories = { showCategories = true },
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            item(key = "summary") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(Res.string.exercise_media_count, withMediaCount, library.size),
                        style = MaterialTheme.typography.bodyMedium,
                        color = OnSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    if (withMediaCount > 0) {
                        TextButton(onClick = { showRemoveAll = true }) {
                            Text(
                                stringResource(Res.string.exercise_media_remove_all).uppercaseUi(),
                                color = Error,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            item(key = "search") {
                ExerciseSearchWithTraitFilter(
                    query = query,
                    onQueryChange = { query = it },
                    traitFilter = traitFilter,
                    onTraitFilterChange = { traitFilter = it },
                    resultCount = groups.sumOf { it.entries.size },
                    languageCode = languageCode
                )
            }

            item(key = "filters") {
                ExerciseFilterBar(
                    options = ExerciseListFilter.filtersToShow(hiddenCount, library.count { it.isFavorite }, filter).map { option ->
                        ExerciseFilterOption(label = stringResource(labelOf(option)), checked = option == filter) { filter = option }
                    },
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }

            if (all == null) {
                item(key = "loading") {
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp), contentAlignment = Alignment.Center) {
                        GymLoadingIndicator()
                    }
                }
            } else if (groups.isEmpty()) {
                item(key = "empty") {
                    ExerciseEmptyState(
                        onReset = if (traitFilter.isActive) ({ traitFilter = TraitFilter.NONE }) else null,
                        createName = query,
                        onCreate = {
                            newExerciseName = query.trim()
                            showNewExercise = true
                        }
                    )
                }
            }

            groups.forEach { group ->
                stickyHeader(key = "category_${group.category}") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Surface)
                            .padding(top = 12.dp, bottom = 6.dp)
                    ) {
                        Text(
                            text = group.category.uppercaseUi(),
                            style = MaterialTheme.typography.labelLarge,
                            color = Primary,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                items(group.entries, key = { it.exercise.id }) { entry ->
                    val exercise = entry.exercise
                    ExerciseListRow(
                        name = entry.name,
                        category = group.category,
                        mediaFile = exercise.mediaPath,
                        isCustom = exercise.id >= ExerciseEntity.FIRST_CUSTOM_ID,
                        isHidden = exercise.isDeleted,
                        onThumbnailClick = {
                            if (exercise.mediaPath != null) viewerExerciseId = exercise.id else pickMedia(exercise.id)
                        },
                        onClick = { detailExerciseId = exercise.id },
                        // A hidden exercise is not for picking media: its detail is where it is restored
                        mediaAction = filter != ExerciseFilter.HIDDEN,
                        isFavorite = exercise.isFavorite,
                        equipment = exerciseRowEquipment(exercise),
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
        }
    }
}

private fun labelOf(filter: ExerciseFilter): org.jetbrains.compose.resources.StringResource = when (filter) {
    ExerciseFilter.ALL -> Res.string.all
    ExerciseFilter.FAVORITES -> Res.string.filter_favorites
    ExerciseFilter.CUSTOM -> Res.string.filter_custom
    ExerciseFilter.WITH_MEDIA -> Res.string.exercise_media_filter_with
    ExerciseFilter.WITHOUT_MEDIA -> Res.string.exercise_media_filter_without
    ExerciseFilter.HIDDEN -> Res.string.exercise_media_filter_hidden
}

/** The two media display switches, moved here from the old media screen. */
@Composable
private fun DisplaySettingsCard(
    mediaEnabled: Boolean,
    largePreview: Boolean,
    onMediaEnabledChange: (Boolean) -> Unit,
    onLargePreviewChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    GymCard(modifier = modifier, containerColor = SurfaceContainerHigh) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Rounded.Collections,
                        contentDescription = null,
                        tint = Primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            stringResource(Res.string.exercise_media_show),
                            style = MaterialTheme.typography.titleMedium,
                            color = OnSurface,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            stringResource(Res.string.exercise_media_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = OnSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.width(16.dp))
                SettingsSwitch(checked = mediaEnabled, onCheckedChange = onMediaEnabledChange)
            }

            AnimatedVisibility(visible = mediaEnabled) {
                Column {
                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = Surface.copy(alpha = 0.5f))
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 40.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                stringResource(Res.string.exercise_media_large),
                                style = MaterialTheme.typography.titleMedium,
                                color = OnSurface,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                stringResource(Res.string.exercise_media_large_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = OnSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        SettingsSwitch(checked = largePreview, onCheckedChange = onLargePreviewChange)
                    }
                }
            }
        }
    }
}
