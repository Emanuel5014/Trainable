package com.emanuel5014.trainable.ui.screens.routines

import com.emanuel5014.trainable.ui.components.floatingButtonBottom
import com.emanuel5014.trainable.ui.redesign.frostedUnder
import com.emanuel5014.trainable.ui.redesign.frostBehind
import com.emanuel5014.trainable.ui.redesign.redesignButton
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import com.emanuel5014.trainable.ui.redesign.offTheFold
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.data.ai.ScannedExerciseEntry
import com.emanuel5014.trainable.data.ai.hasValidReps
import com.emanuel5014.trainable.data.local.entity.ExerciseEntity
import com.emanuel5014.trainable.domain.exercise.ExerciseTraits
import com.emanuel5014.trainable.domain.prescription.RepsMode
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.ai_scan_add_count
import com.emanuel5014.trainable.sharedui.resources.ai_scan_add_missing_exercise
import com.emanuel5014.trainable.sharedui.resources.ai_scan_category_label
import com.emanuel5014.trainable.sharedui.resources.ai_scan_confirm_dialog_confirm
import com.emanuel5014.trainable.sharedui.resources.ai_scan_confirm_dialog_desc
import com.emanuel5014.trainable.sharedui.resources.ai_scan_confirm_dialog_review
import com.emanuel5014.trainable.sharedui.resources.ai_scan_confirm_dialog_title
import com.emanuel5014.trainable.sharedui.resources.ai_scan_custom_options_desc
import com.emanuel5014.trainable.sharedui.resources.ai_scan_custom_options_title
import com.emanuel5014.trainable.sharedui.resources.ai_scan_exercise_name_label
import com.emanuel5014.trainable.sharedui.resources.ai_scan_exercises_read
import com.emanuel5014.trainable.sharedui.resources.ai_scan_fullscreen_photo
import com.emanuel5014.trainable.sharedui.resources.ai_scan_original_sheet
import com.emanuel5014.trainable.sharedui.resources.ai_scan_removed
import com.emanuel5014.trainable.sharedui.resources.ai_scan_save_changes
import com.emanuel5014.trainable.sharedui.resources.ai_scan_save_image_to_routine
import com.emanuel5014.trainable.sharedui.resources.ai_scan_save_to_library_checkbox
import com.emanuel5014.trainable.sharedui.resources.ai_scan_select_from_catalog
import com.emanuel5014.trainable.sharedui.resources.ai_scan_to_check
import com.emanuel5014.trainable.sharedui.resources.ai_scan_zoom_hint
import com.emanuel5014.trainable.sharedui.resources.cancel
import com.emanuel5014.trainable.sharedui.resources.reps
import com.emanuel5014.trainable.sharedui.resources.sets
import com.emanuel5014.trainable.ui.components.ExercisePickerBottomSheet
import com.emanuel5014.trainable.ui.components.isKeyboardVisible
import com.emanuel5014.trainable.ui.redesign.FieldLabel
import com.emanuel5014.trainable.ui.redesign.RedesignChip
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignConfirm
import com.emanuel5014.trainable.ui.redesign.RedesignField
import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.RedesignSnackbarHost
import com.emanuel5014.trainable.ui.redesign.RedesignText
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetRows
import com.emanuel5014.trainable.ui.redesign.SheetToggleRow
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.redesign.sheet
import com.emanuel5014.trainable.ui.util.PlatformBackHandler
import com.emanuel5014.trainable.ui.util.fullscreenDialogProperties
import com.emanuel5014.trainable.ui.util.fullscreenDialogTopInset
import com.kyant.shapes.UnevenRoundedRectangle
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

class ZoomState(
    initialScale: Float = 1f,
    initialOffsetX: Float = 0f,
    initialOffsetY: Float = 0f
) {
    var scale by mutableFloatStateOf(initialScale)
    var offsetX by mutableFloatStateOf(initialOffsetX)
    var offsetY by mutableFloatStateOf(initialOffsetY)

    fun reset() {
        scale = 1f
        offsetX = 0f
        offsetY = 0f
    }
}

@Composable
fun rememberZoomState(): ZoomState {
    return remember { ZoomState() }
}

@OptIn(ExperimentalMaterial3Api::class, FlowPreview::class)
@Composable
fun AiScanPreviewSheet(
    imageUri: String? = null,
    /** Draws the photo of the sheet (Android: coil at full resolution). */
    photo: ScanPhotoUi,
    entries: List<ScannedExerciseEntry>,
    exercises: List<ExerciseEntity>,
    categories: List<String>,
    languageCode: String,
    onAddCustomExercise: (String, String, ExerciseTraits, (ExerciseEntity) -> Unit) -> Unit,
    onConfirm: (List<ScannedExerciseEntry>, Boolean) -> Unit,
    onDismiss: () -> Unit,
    /** Called (debounced) after every edit and when the sheet closes, so a draft can be kept. */
    onEntriesChanged: (List<ScannedExerciseEntry>) -> Unit = {}
) {
    val colors = rememberRedesignColors()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val editableEntries = remember { mutableStateListOf(*entries.toTypedArray()) }
    // Closing the sheet (swipe, back, cancel) keeps the scan as a draft instead of losing it
    val dismiss = {
        onEntriesChanged(editableEntries.toList())
        onDismiss()
    }
    LaunchedEffect(Unit) {
        snapshotFlow { editableEntries.toList() }
            .drop(1)
            .debounce(500)
            .collect { onEntriesChanged(it) }
    }
    var pickingIndex by remember { mutableStateOf<Int?>(null) }
    var customEditIndex by remember { mutableStateOf<Int?>(null) }
    var isAddingNewExercise by remember { mutableStateOf(false) }
    var saveImageToPlan by remember { mutableStateOf(imageUri != null) }
    var showFullscreenPhoto by remember { mutableStateOf(false) }
    var showConfirmDialog by remember { mutableStateOf(false) }
    // Rows carry a session-only id, so the open row, the checks and the swipe state follow their exercise when
    // rows are removed or put back. One row is open at a time.
    val rowIds = remember { mutableStateListOf<Long>().apply { addAll(editableEntries.indices.map { it.toLong() }) } }
    var nextRowId by remember { mutableLongStateOf(editableEntries.size.toLong()) }
    // Every row starts closed, flagged ones too: the "da controllare" chip leads to them
    var openId by remember { mutableStateOf<Long?>(null) }
    val seenIds = remember { mutableStateListOf<Long>() }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val panel = rememberScanPanelState()
    val snackbar = remember { SnackbarHostState() }
    var scrollJob by remember { mutableStateOf<Job?>(null) }
    // Typing needs the room: the panel goes up to Alto, a strip of the photo stays visible
    val keyboardOpen = isKeyboardVisible
    LaunchedEffect(keyboardOpen) { if (keyboardOpen) panel.expand() }
    /**
     * Only when a row is reached from elsewhere (the "da controllare" chip, Aggiungi, a new exercise): if it is off
     * screen, scroll just enough to show it. Opening a row by tapping it never moves the list.
     */
    fun revealRow(index: Int) {
        scrollJob?.cancel()
        scrollJob = scope.launch {
            // Let a row closing above finish first, then look where this one is (item 0 = header)
            delay(ROW_ANIMATION_SETTLE_MS)
            val info = listState.layoutInfo
            val item = info.visibleItemsInfo.firstOrNull { it.index == index + 1 }
            val inView = item != null && item.offset >= info.viewportStartOffset && item.offset < info.viewportEndOffset - item.size.coerceAtMost(200)
            if (!inView) listState.animateScrollToItem(index + 1)
        }
    }
    fun closeOpenRow() {
        openId?.let { if (it !in seenIds) seenIds.add(it) }
        openId = null
    }
    fun openRow(index: Int, reveal: Boolean) {
        val id = rowIds.getOrNull(index) ?: return
        if (openId != id) {
            closeOpenRow()
            openId = id
        }
        if (reveal) {
            panel.raise()
            revealRow(index)
        }
    }
    fun toggleRow(index: Int) {
        if (openId == rowIds.getOrNull(index)) closeOpenRow() else openRow(index, reveal = false)
    }
    val removedText = stringResource(Res.string.ai_scan_removed)
    val undoText = stringResource(Res.string.cancel)
    fun removeRow(index: Int) {
        val id = rowIds.getOrNull(index) ?: return
        val entry = editableEntries[index]
        val wasSeen = id in seenIds
        editableEntries.removeAt(index)
        rowIds.removeAt(index)
        seenIds.remove(id)
        if (openId == id) openId = null
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val name = ExerciseTranslations.translate(entry.matchedName ?: entry.rawName, languageCode)
            val result = snackbar.showSnackbar(removedText.replace("%1\$s", name), actionLabel = undoText, duration = SnackbarDuration.Long)
            if (result == SnackbarResult.ActionPerformed) {
                // Back where it was (or at the end if rows above were removed meanwhile)
                // A new id: under the old one the list would restore the swiped-away state and remove it again
                val at = index.coerceAtMost(editableEntries.size)
                val restoredId = nextRowId++
                editableEntries.add(at, entry)
                rowIds.add(at, restoredId)
                if (wasSeen) seenIds.add(restoredId)
            }
        }
    }
    fun addEntry(entry: ScannedExerciseEntry) {
        editableEntries.add(entry)
        rowIds.add(nextRowId++)
        openRow(editableEntries.lastIndex, reveal = true)
    }
    fun needsAttention(entry: ScannedExerciseEntry) = entry.needsReview || !entry.hasValidReps
    fun openNextToCheck() {
        if (editableEntries.isEmpty()) return
        val from = openId?.let { rowIds.indexOf(it) } ?: -1
        val next = (1..editableEntries.size).map { (from + it) % editableEntries.size }.firstOrNull { needsAttention(editableEntries[it]) }
        next?.let { openRow(it, reveal = true) }
    }
    fun confirm() {
        val invalid = editableEntries.indexOfFirst { !it.hasValidReps }
        if (invalid < 0) {
            showConfirmDialog = true
        } else {
            // Never save a row whose reps cannot be stored: show it instead
            openRow(invalid, reveal = true)
        }
    }

    // System BackHandler ensuring the back button always dismisses cleanly
    val isChildSheetOpen = pickingIndex != null || customEditIndex != null || showFullscreenPhoto || isAddingNewExercise || showConfirmDialog
    PlatformBackHandler(enabled = !isChildSheetOpen) {
        dismiss()
    }

    val apart = offTheFold()
    ModalBottomSheet(
        onDismissRequest = dismiss,
        modifier = Modifier.absolutePadding(
            left = apart?.calculateLeftPadding(LayoutDirection.Ltr) ?: 0.dp,
            top = maxOf(WindowInsets.statusBars.asPaddingValues().calculateTopPadding(), apart?.calculateTopPadding() ?: 0.dp) + 8.dp
        ),
        sheetState = sheetState,
        shape = UnevenRoundedRectangle(topStart = 44.dp, topEnd = 44.dp),
        containerColor = colors.sheet,
        contentColor = colors.on,
        tonalElevation = 0.dp,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        // The exercise panel inside is the thing to drag; the sheet itself does not move (no fighting over the finger,
        // no closing by accident). It closes with Annulla, back or a tap outside.
        sheetGesturesEnabled = false,
        dragHandle = null
    ) {
        val bottom = floatingButtonBottom()
        val frost = frostBehind()
        RedesignText { BoxWithConstraints(Modifier.fillMaxWidth().then(if (frost != null) Modifier.frostedUnder(frost) else Modifier).imePadding()) {
            val isWideScreen = maxWidth >= 600.dp
            val listContent: LazyListScope.() -> Unit = {
                scanReviewList(
                    entries = editableEntries,
                    rowIds = rowIds,
                    openId = openId,
                    seenIds = seenIds,
                    languageCode = languageCode,
                    colors = colors,
                    onToggle = { toggleRow(it) },
                    onUpdate = { index, updated -> editableEntries[index] = updated },
                    onRemove = { removeRow(it) },
                    onChangeExercise = { index ->
                        val entry = editableEntries.getOrNull(index)
                        if (entry?.exerciseId == null) customEditIndex = index else pickingIndex = index
                    },
                    onAddExerciseClick = { isAddingNewExercise = true },
                    // A one-time choice: at the end of the list instead of taking room under the photo
                    footer = if (imageUri != null) {
                        { SaveImageToggle(saveImageToPlan, colors) { saveImageToPlan = it } }
                    } else null
                )
            }
            val actions: @Composable () -> Unit = {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = bottom),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SheetButton(stringResource(Res.string.cancel), colors, Modifier.weight(1f), height = 56.dp, onClick = dismiss)
                    SheetButton(
                        stringResource(Res.string.ai_scan_add_count, editableEntries.size), colors, Modifier.weight(1f), main = true,
                        enabled = editableEntries.isNotEmpty()
                    ) { confirm() }
                }
            }
            val summary: @Composable () -> Unit = {
                ReviewSummary(editableEntries.size, editableEntries.count { needsAttention(it) }, colors) { openNextToCheck() }
            }
            // The list with the buttons floating over its end, where there is no panel to drag
            val review: @Composable (Modifier) -> Unit = { modifier ->
                val density = LocalDensity.current
                var footerPx by remember { mutableIntStateOf(0) }
                Column(modifier.padding(top = 20.dp)) {
                    summary()
                    Box(Modifier.weight(1f)) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fadeUnder { footerPx.toFloat() }.fillMaxSize(),
                            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = with(density) { footerPx.toDp() }),
                            content = listContent
                        )
                        Box(Modifier.align(Alignment.BottomCenter).onSizeChanged { footerPx = it.height }) { actions() }
                    }
                }
            }

            if (isWideScreen) {
                // Two columns on tablets and foldables: the sheet on the left, the exercises on the right
                Row(Modifier.fillMaxWidth().fillMaxHeight(0.95f)) {
                    if (imageUri != null) Box(Modifier.weight(1f).fillMaxHeight().padding(start = 20.dp, top = 20.dp, bottom = bottom)) {
                        ZoomablePhotoInspector(
                            imageUri = imageUri, photo = photo, zoomState = rememberZoomState(), modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(28.dp))
                        )
                        FullscreenButton(Modifier.align(Alignment.TopEnd).padding(10.dp)) { showFullscreenPhoto = true }
                    }
                    review(Modifier.weight(1.2f).fillMaxHeight())
                }
            } else if (imageUri == null) {
                // No photo to compare with: a plain list
                review(Modifier.fillMaxSize())
            } else {
                // Phone: the photo of the sheet behind, the exercises on a panel dragged over it (Alto / Metà / Basso)
                val zoomState = rememberZoomState()
                ScanPhotoPanel(
                    state = panel,
                    photo = { area, coveredPx ->
                        Box(modifier = area) {
                            ZoomablePhotoInspector(
                                imageUri = imageUri,
                                photo = photo,
                                zoomState = zoomState,
                                modifier = Modifier.fillMaxSize(),
                                coveredPx = coveredPx
                            )
                            FullscreenButton(Modifier.align(Alignment.TopEnd).padding(top = 20.dp, end = 20.dp)) { showFullscreenPhoto = true }
                        }
                    },
                    header = summary,
                    list = { covered ->
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = covered),
                            content = listContent
                        )
                    },
                    footer = actions,
                    colors = colors
                )
            }
            RedesignSnackbarHost(snackbar, colors, Modifier.align(Alignment.BottomCenter).padding(bottom = bottom + 60.dp))
        } }
    }

    if (showConfirmDialog) RedesignConfirm(
        title = stringResource(Res.string.ai_scan_confirm_dialog_title),
        text = stringResource(Res.string.ai_scan_confirm_dialog_desc, editableEntries.size),
        confirmLabel = stringResource(Res.string.ai_scan_confirm_dialog_confirm),
        dismissLabel = stringResource(Res.string.ai_scan_confirm_dialog_review),
        colors = colors,
        onDismiss = { showConfirmDialog = false }
    ) {
        showConfirmDialog = false
        onConfirm(editableEntries.toList(), saveImageToPlan)
    }

    // Fullscreen Image Dialog
    if (showFullscreenPhoto && imageUri != null) {
        FullscreenPhotoDialog(
            imageUri = imageUri,
            photo = photo,
            onDismiss = { showFullscreenPhoto = false }
        )
    }

    // Modal Edit Sheet for Custom / New Exercises
    customEditIndex?.let { index ->
        val entry = editableEntries.getOrNull(index)
        if (entry != null) {
            EditCustomExerciseSheet(
                entry = entry,
                categories = categories,
                languageCode = languageCode,
                onSave = { updatedEntry, saveToLibrary ->
                    if (saveToLibrary) {
                        onAddCustomExercise(updatedEntry.rawName, updatedEntry.suggestedCategory, ExerciseTraits.EMPTY) { created ->
                            editableEntries[index] = updatedEntry.copy(
                                exerciseId = created.id,
                                matchedName = created.nome,
                                suggestedCategory = created.categoria
                            )
                        }
                    } else {
                        editableEntries[index] = updatedEntry
                    }
                    customEditIndex = null
                },
                onSelectFromCatalog = {
                    customEditIndex = null
                    pickingIndex = index
                },
                onDismiss = { customEditIndex = null }
            )
        }
    }

    // Exercise Picker for changing an existing exercise or linking from catalog
    if (pickingIndex != null) {
        ExercisePickerBottomSheet(
            exercises = exercises,
            categories = categories,
            onExerciseSelected = { exercise ->
                val i = pickingIndex ?: return@ExercisePickerBottomSheet
                val entry = editableEntries.getOrNull(i) ?: return@ExercisePickerBottomSheet
                editableEntries[i] = entry.copy(
                    exerciseId = exercise.id,
                    matchedName = exercise.nome,
                    suggestedCategory = exercise.categoria
                )
                pickingIndex = null
            },
            onAddCustomExercise = { nome, categoria, traits, onCreated ->
                onAddCustomExercise(nome, categoria, traits) { created ->
                    onCreated(created)
                }
            },
            onDismiss = { pickingIndex = null },
            languageCode = languageCode,
        )
    }

    // Exercise Picker for adding a missing exercise
    if (isAddingNewExercise) {
        ExercisePickerBottomSheet(
            exercises = exercises,
            categories = categories,
            onExerciseSelected = { exercise ->
                val isCardio = exercise.categoria.equals("Cardio", ignoreCase = true)
                addEntry(
                    ScannedExerciseEntry(
                        rawName = exercise.nome,
                        exerciseId = exercise.id,
                        matchedName = exercise.nome,
                        suggestedCategory = exercise.categoria,
                        sets = if (isCardio) 1 else 3,
                        reps = if (isCardio) "1" else "8",
                        restSeconds = 120,
                        cardioMinutes = if (isCardio) 20 else null,
                        // A new strength exercise starts as a range, 8–12
                        repsMode = if (isCardio) null else RepsMode.RANGE,
                        repsMax = if (isCardio) null else 12
                    )
                )
                isAddingNewExercise = false
            },
            onAddCustomExercise = { nome, categoria, traits, onCreated ->
                onAddCustomExercise(nome, categoria, traits) { created ->
                    onCreated(created)
                }
            },
            onDismiss = { isAddingNewExercise = false },
            languageCode = languageCode,
        )
    }
}

/** The head of the list: how many exercises were read and, when some need the user, a chip that opens the next one. */
@Composable
private fun ReviewSummary(count: Int, toCheck: Int, colors: RedesignColors, onOpenNextToCheck: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(start = 28.dp, end = 20.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            pluralStringResource(Res.plurals.ai_scan_exercises_read, count, count), fontSize = 18.sp, lineHeight = 23.sp, fontWeight = FontWeight.Bold,
            color = colors.on, modifier = Modifier.weight(1f).semantics { heading() }
        )
        if (toCheck > 0) Row(
            modifier = Modifier
                .redesignButton(CircleShape, colors.tile, onClick = onOpenNextToCheck)
                .heightIn(min = 36.dp)
                .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                pluralStringResource(Res.plurals.ai_scan_to_check, toCheck, toCheck), fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold,
                color = colors.onTile
            )
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = colors.onTile, modifier = Modifier.size(18.dp))
        }
    }
}

/** Opens the photo full screen; it sits on the photo, so it brings its own ground. */
@Composable
private fun FullscreenButton(modifier: Modifier, onClick: () -> Unit) = Box(
    modifier.size(44.dp).redesignButton(CircleShape, Color.Black.copy(alpha = 0.55f), onClick = onClick),
    contentAlignment = Alignment.Center
) {
    Icon(
        Icons.Rounded.Fullscreen, contentDescription = stringResource(Res.string.ai_scan_fullscreen_photo), tint = Color.White, modifier = Modifier.size(24.dp)
    )
}

/** A one-time choice at the end of the list: keep the photo among those of the routine. */
@Composable
private fun SaveImageToggle(checked: Boolean, colors: RedesignColors, onCheckedChange: (Boolean) -> Unit) =
    SheetRows(colors) { SheetToggleRow(stringResource(Res.string.ai_scan_save_image_to_routine), null, checked, colors, onCheckedChange = onCheckedChange) }

@Composable
private fun ZoomablePhotoInspector(
    imageUri: String,
    photo: ScanPhotoUi,
    zoomState: ZoomState,
    modifier: Modifier = Modifier,
    /** Pixels of the photo's bottom hidden under the exercise panel: they can be dragged up into view. */
    coveredPx: () -> Float = { 0f }
) {
    var imageSize by remember { mutableStateOf(IntSize.Zero) }


    Box(
        modifier = modifier
            .clipToBounds()
            .background(Color(0xFF1A1715))
            .pointerInput(zoomState) {
                detectTapGestures(
                    onDoubleTap = { tapOffset ->
                        if (zoomState.scale > 1.1f) {
                            zoomState.reset()
                        } else {
                            val newScale = 2.5f
                            zoomState.scale = newScale
                            val diffX = (imageSize.width / 2f - tapOffset.x)
                            val diffY = (imageSize.height / 2f - tapOffset.y)
                            val maxX = ((imageSize.width * newScale) - imageSize.width) / 2f
                            val maxY = ((imageSize.height * newScale) - imageSize.height) / 2f
                            zoomState.offsetX = diffX.coerceIn(-maxX.coerceAtLeast(0f), maxX.coerceAtLeast(0f))
                            zoomState.offsetY = diffY.coerceIn(-maxY.coerceAtLeast(0f), maxY.coerceAtLeast(0f))
                        }
                    }
                )
            }
            .pointerInput(zoomState) {
                detectTransformGestures(panZoomLock = true) { _, pan, zoom, _ ->
                    val newScale = (zoomState.scale * zoom).coerceIn(1f, 5f)
                    zoomState.scale = newScale

                    val covered = coveredPx().coerceAtLeast(0f)
                    if (newScale <= 1f) {
                        // Not zoomed: only the part under the panel can be pulled up into view
                        zoomState.offsetX = 0f
                        zoomState.offsetY = (zoomState.offsetY + pan.y).coerceIn(-covered, 0f)
                    } else {
                        val maxX = ((imageSize.width * newScale) - imageSize.width) / 2f
                        val maxY = ((imageSize.height * newScale) - imageSize.height) / 2f

                        // 1:1 pan precision with finger movement
                        val newOffsetX = zoomState.offsetX + pan.x
                        val newOffsetY = zoomState.offsetY + pan.y

                        zoomState.offsetX = newOffsetX.coerceIn(-maxX.coerceAtLeast(0f), maxX.coerceAtLeast(0f))
                        zoomState.offsetY = newOffsetY.coerceIn(-maxY.coerceAtLeast(0f) - covered, maxY.coerceAtLeast(0f))
                    }
                }
            }
    ) {
        photo.SheetPhoto(
            uri = imageUri,
            contentDescription = stringResource(Res.string.ai_scan_original_sheet),
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { imageSize = it }
                .graphicsLayer {
                    scaleX = zoomState.scale
                    scaleY = zoomState.scale
                    translationX = zoomState.offsetX
                    // The panel going back down uncovers the photo: never leave it pulled up past what is hidden
                    val maxY = ((imageSize.height * zoomState.scale) - imageSize.height) / 2f
                    translationY = zoomState.offsetY.coerceIn(-maxY.coerceAtLeast(0f) - coveredPx().coerceAtLeast(0f), maxY.coerceAtLeast(0f))
                }
        )

        // Subtle Zoom hint at bottom when not zoomed in
        AnimatedVisibility(
            visible = zoomState.scale <= 1.05f,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 46.dp)
        ) {
            Text(
                text = stringResource(Res.string.ai_scan_zoom_hint), fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier
                    .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun FullscreenPhotoDialog(
    imageUri: String,
    photo: ScanPhotoUi,
    onDismiss: () -> Unit
) {
    val fullscreenZoomState = rememberZoomState()
    var imageSize by remember { mutableStateOf(IntSize.Zero) }


    Dialog(
        onDismissRequest = onDismiss,
        properties = fullscreenDialogProperties()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .pointerInput(fullscreenZoomState) {
                    detectTapGestures(
                        onDoubleTap = { tapOffset ->
                            if (fullscreenZoomState.scale > 1.1f) {
                                fullscreenZoomState.reset()
                            } else {
                                val newScale = 3f
                                fullscreenZoomState.scale = newScale
                                val diffX = (imageSize.width / 2f - tapOffset.x)
                                val diffY = (imageSize.height / 2f - tapOffset.y)
                                val maxX = ((imageSize.width * newScale) - imageSize.width) / 2f
                                val maxY = ((imageSize.height * newScale) - imageSize.height) / 2f
                                fullscreenZoomState.offsetX = diffX.coerceIn(-maxX.coerceAtLeast(0f), maxX.coerceAtLeast(0f))
                                fullscreenZoomState.offsetY = diffY.coerceIn(-maxY.coerceAtLeast(0f), maxY.coerceAtLeast(0f))
                            }
                        }
                    )
                }
                .pointerInput(fullscreenZoomState) {
                    detectTransformGestures(panZoomLock = true) { _, pan, zoom, _ ->
                        val newScale = (fullscreenZoomState.scale * zoom).coerceIn(1f, 6f)
                        fullscreenZoomState.scale = newScale

                        if (newScale <= 1f) {
                            fullscreenZoomState.offsetX = 0f
                            fullscreenZoomState.offsetY = 0f
                        } else {
                            val maxX = ((imageSize.width * newScale) - imageSize.width) / 2f
                            val maxY = ((imageSize.height * newScale) - imageSize.height) / 2f

                            val newOffsetX = fullscreenZoomState.offsetX + pan.x
                            val newOffsetY = fullscreenZoomState.offsetY + pan.y

                            fullscreenZoomState.offsetX = newOffsetX.coerceIn(-maxX.coerceAtLeast(0f), maxX.coerceAtLeast(0f))
                            fullscreenZoomState.offsetY = newOffsetY.coerceIn(-maxY.coerceAtLeast(0f), maxY.coerceAtLeast(0f))
                        }
                    }
                }
        ) {
            photo.SheetPhoto(
                uri = imageUri,
                contentDescription = stringResource(Res.string.ai_scan_original_sheet),
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { imageSize = it }
                    .graphicsLayer(
                        scaleX = fullscreenZoomState.scale,
                        scaleY = fullscreenZoomState.scale,
                        translationX = fullscreenZoomState.offsetX,
                        translationY = fullscreenZoomState.offsetY
                    )
            )

            // Top Bar Controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .fullscreenDialogTopInset()
                    .padding(16.dp)
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(Res.string.ai_scan_original_sheet),
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )

                    if (fullscreenZoomState.scale > 1.05f) {
                        Text(
                            text = "${(fullscreenZoomState.scale * 100).toInt()}%",
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (fullscreenZoomState.scale > 1.05f) {
                        IconButton(
                            onClick = { fullscreenZoomState.reset() },
                            modifier = Modifier.background(Color.Black.copy(alpha = 0.6f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = "Reset Zoom",
                                tint = Color.White
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.background(Color.Black.copy(alpha = 0.6f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(Res.string.cancel),
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}

/** What to do with a name that is not in the library: its name and category, keep it for later, or link it to an existing one. */
@Composable
private fun EditCustomExerciseSheet(
    entry: ScannedExerciseEntry,
    categories: List<String>,
    languageCode: String,
    onSave: (ScannedExerciseEntry, Boolean) -> Unit,
    onSelectFromCatalog: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = rememberRedesignColors()
    var nameText by remember(entry.rawName) { mutableStateOf(entry.matchedName ?: entry.rawName) }
    var selectedCat by remember(entry.suggestedCategory) {
        mutableStateOf(entry.suggestedCategory.ifBlank { categories.firstOrNull() ?: "Chest" })
    }
    var saveToLibrary by remember { mutableStateOf(false) }

    RedesignSheet(stringResource(Res.string.ai_scan_custom_options_title), colors, onDismiss) {
        Text(
            stringResource(Res.string.ai_scan_custom_options_desc), fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium,
            color = colors.onVariant, modifier = Modifier.padding(horizontal = 8.dp)
        )
        FieldLabel(stringResource(Res.string.ai_scan_exercise_name_label), colors)
        RedesignField(nameText, { nameText = it }, stringResource(Res.string.ai_scan_exercise_name_label), colors, placeholder = entry.rawName)
        FieldLabel(stringResource(Res.string.ai_scan_category_label), colors)
        Row(
            // From edge to edge of the sheet, like the filters of the exercises
            Modifier.bleed(20.dp).horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            categories.ifEmpty { listOf("Chest", "Back", "Legs", "Shoulders", "Arms", "Core", "Cardio") }.forEach { category ->
                RedesignChip(ExerciseTranslations.translateCategory(category, languageCode), category.equals(selectedCat, ignoreCase = true), colors) {
                    selectedCat = category
                }
            }
        }
        SheetRows(colors, Modifier.padding(top = 4.dp)) {
            SheetToggleRow(stringResource(Res.string.ai_scan_save_to_library_checkbox), null, saveToLibrary, colors) { saveToLibrary = it }
        }
        SheetButton(stringResource(Res.string.ai_scan_save_changes), colors, Modifier.fillMaxWidth().padding(top = 8.dp), main = true) {
            val isCardio = selectedCat.equals("Cardio", ignoreCase = true)
            onSave(
                entry.copy(
                    rawName = nameText.trim().ifBlank { entry.rawName },
                    matchedName = nameText.trim().ifBlank { entry.rawName },
                    suggestedCategory = selectedCat,
                    cardioMinutes = if (isCardio) (entry.cardioMinutes ?: 20) else null
                ),
                saveToLibrary
            )
        }
        SheetButton(
            stringResource(Res.string.ai_scan_select_from_catalog), colors, Modifier.fillMaxWidth(), icon = Icons.Rounded.Link, height = 56.dp,
            onClick = onSelectFromCatalog
        )
    }
}

/** Wider than its parent by [margin] on each side, the parent's own margin. */
private fun Modifier.bleed(margin: Dp) = layout { measurable, constraints ->
    val extra = margin.roundToPx()
    val placeable = measurable.measure(constraints.copy(minWidth = constraints.maxWidth + extra * 2, maxWidth = constraints.maxWidth + extra * 2))
    layout(constraints.maxWidth, placeable.height) { placeable.place(-extra, 0) }
}

/** The exercises of the review as one group, then "add a missing exercise" and the [footer]. */
private fun LazyListScope.scanReviewList(
    entries: List<ScannedExerciseEntry>,
    rowIds: List<Long>,
    openId: Long?,
    seenIds: List<Long>,
    languageCode: String,
    colors: RedesignColors,
    onToggle: (Int) -> Unit,
    onUpdate: (Int, ScannedExerciseEntry) -> Unit,
    onRemove: (Int) -> Unit,
    onChangeExercise: (Int) -> Unit,
    onAddExerciseClick: () -> Unit,
    footer: (@Composable () -> Unit)?
) {
    // The rows start at 1: what scrolls to one counts on it
    item(key = "header") { Spacer(Modifier.height(0.dp)) }
    itemsIndexed(entries, key = { index, _ -> rowIds.getOrElse(index) { -1L - index } }) { index, entry ->
        val id = rowIds.getOrNull(index)
        ScanReviewRow(
            entry = entry,
            number = index + 1,
            first = index == 0,
            last = index == entries.lastIndex,
            expanded = id != null && openId == id,
            seen = id != null && id in seenIds,
            languageCode = languageCode,
            colors = colors,
            onToggle = { onToggle(index) },
            onUpdate = { onUpdate(index, it) },
            onRemove = { onRemove(index) },
            onChangeExercise = { onChangeExercise(index) },
            modifier = Modifier.animateItem()
        )
    }
    item(key = "add") {
        Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
            SheetButton(stringResource(Res.string.ai_scan_add_missing_exercise), colors, icon = Icons.Rounded.Add, onClick = onAddExerciseClick)
        }
    }
    footer?.let { content -> item(key = "footer") { content() } }
}

/** Longer than a row's expand/collapse animation. */
private const val ROW_ANIMATION_SETTLE_MS = 350L
